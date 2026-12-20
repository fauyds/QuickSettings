package com.example.ui.overlay

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val TILT_FLUID_SHADER_TAG = "TiltFluidAGSL"

/**
 * High-performance 2D Position-Based Fluids (PBF / SPH — Macklin & Müller) hydrodynamics engine
 * with user-adjustable [particleSize] (`0f` = Fine 64 small particles .. `1f` = Large 24 big particles).
 *
 * Key properties:
 * - True 360° 2D gravity pouring (bottom, sides, corners, upside-down ceiling) + shake jolts +
 *   directional 2D tap splashes.
 * - Symmetric Verlet neighbor-pair list built once per substep (`j > i`) with cached kernel
 *   gradients (`pairGx`, `pairGy`, `pairSCorr`) so the PBF correction pass performs zero
 *   `sqrt()`, division, or kernel recomputations.
 * - Strictly zero per-frame heap allocations (flat primitive buffers, inlined wall bounce).
 * - Smoothly adjusts [activeParticleCount] and [metaballRadius] as the user drags the Water
 *   Particle Size slider while preserving total fluid volume cleanly without resetting.
 */
class TiltFluidWaterSim {
    /** Active simulated particle count in `[MIN_PARTICLE_COUNT..MAX_PARTICLE_COUNT]`. */
    var particleCount: Int = DEFAULT_ACTIVE_COUNT
        private set

    /** Particle positions in metric container space (`x in [0, aspect]`, `y in [0, 1]`). */
    val px: FloatArray = FloatArray(MAX_PARTICLE_COUNT)
    val py: FloatArray = FloatArray(MAX_PARTICLE_COUNT)
    val vx: FloatArray = FloatArray(MAX_PARTICLE_COUNT)
    val vy: FloatArray = FloatArray(MAX_PARTICLE_COUNT)

    // Pre-allocated solver scratch buffers (zero GC pressure at 60–120fps)
    private val predX = FloatArray(MAX_PARTICLE_COUNT)
    private val predY = FloatArray(MAX_PARTICLE_COUNT)
    private val rho = FloatArray(MAX_PARTICLE_COUNT)
    private val gradIx = FloatArray(MAX_PARTICLE_COUNT)
    private val gradIy = FloatArray(MAX_PARTICLE_COUNT)
    private val sumGradSq = FloatArray(MAX_PARTICLE_COUNT)
    private val lambda = FloatArray(MAX_PARTICLE_COUNT)
    private val corrX = FloatArray(MAX_PARTICLE_COUNT)
    private val corrY = FloatArray(MAX_PARTICLE_COUNT)
    private val xsphX = FloatArray(MAX_PARTICLE_COUNT)
    private val xsphY = FloatArray(MAX_PARTICLE_COUNT)

    // Symmetric active neighbor-pair buffers (max N*(N-1)/2 = 2016 pairs)
    private val pairI = IntArray(MAX_PAIRS)
    private val pairJ = IntArray(MAX_PAIRS)
    private val pairGx = FloatArray(MAX_PAIRS)
    private val pairGy = FloatArray(MAX_PAIRS)
    private val pairSCorr = FloatArray(MAX_PAIRS)

    /**
     * Packed `float4[MAX_PARTICLE_COUNT / 2]` uniform buffer uploaded directly to AGSL.
     * Active coordinates are pre-scaled by `invMetaballRadius` (`px * invR, py * invR`);
     * inactive slots are parked far off-screen (`-1000f`).
     */
    val packedParticles: FloatArray = FloatArray(MAX_PARTICLE_COUNT * 2)

    /** Tight fluid AABB `[minX, minY, maxX, maxY]` in metric space expanded by `metaballRadius`. */
    val fluidBounds: FloatArray = FloatArray(4)

    var aspectRatio: Float = 2.0f
        private set
    var cornerRadiusNorm: Float = 0.30f
        private set
    var fillFraction: Float = 0.55f
        private set
    var particleSize: Float = DEFAULT_PARTICLE_SIZE
        private set
    var smoothingRadius: Float = 0.21f
        private set
    var metaballRadius: Float = 0.16f
        private set
    var invMetaballRadius: Float = 1f / 0.16f
        private set

    var gravityX: Float = 0f
        private set
    var gravityY: Float = 1f
        private set
    var sloshEnergy: Float = 0f
        private set
    var elapsedSec: Float = 0f
        private set

    private var initialized: Boolean = false
    private var prevAspectRatio: Float = -1f

    /**
     * Arranges [particleCount] particles in a settled hexagonal lattice filling the bottom
     * [fill] fraction of the container with exact rounded-corner containment.
     */
    fun resetParticles(
        aspect: Float,
        cornerNorm: Float,
        fill: Float,
        particleSize: Float = this.particleSize
    ) {
        val safeAspect = aspect.coerceIn(MIN_ASPECT, MAX_ASPECT)
        val minDim = min(safeAspect, 1f)
        val safeCorner = cornerNorm.coerceIn(0.02f, minDim * 0.49f)
        val safeFill = fill.coerceIn(0.08f, 0.94f)
        val safeSize = particleSize.coerceIn(0f, 1f)

        aspectRatio = safeAspect
        cornerRadiusNorm = safeCorner
        fillFraction = safeFill
        this.particleSize = safeSize
        prevAspectRatio = safeAspect
        particleCount = activeCountForParticleSize(safeSize)
        recomputeScaleParameters()

        val wallMargin = (smoothingRadius * 0.18f).coerceIn(0.008f, minDim * 0.14f)
        val safeMargin = wallMargin.coerceAtMost(min(safeAspect * 0.5f, 0.5f) * 0.38f)
        val innerR = (safeCorner - safeMargin).coerceIn(0.004f, min(safeAspect * 0.5f - safeMargin, 0.5f - safeMargin))
        val halfW = safeAspect * 0.5f
        val halfH = 0.5f
        val boxX = (halfW - safeMargin - innerR).coerceAtLeast(0f)
        val boxY = (halfH - safeMargin - innerR).coerceAtLeast(0f)
        val maxX = halfW - safeMargin
        val maxY = halfH - safeMargin

        val usableW = (safeAspect - safeMargin * 2f).coerceAtLeast(minDim * 0.45f)
        val usableH = (safeFill * (1f - safeMargin * 2f)).coerceAtLeast(0.06f)

        val count = particleCount
        // Seed particles row-by-row using the true horizontal chord width of the rounded capsule
        // so corner rows are NEVER crushed onto neighboring particles.
        val d0 = smoothingRadius / 1.78f
        val rowSpacing = (d0 * 0.88f).coerceAtLeast(0.012f)
        var idx = 0
        var r = 0
        while (idx < count && r < count * 3) {
            val y = (1f - safeMargin - (r + 0.5f) * rowSpacing).coerceIn(safeMargin, 1f - safeMargin)
            val ly = y - halfH
            val qy = (abs(ly) - boxY).coerceAtLeast(0f)
            val chordHalfW = if (qy > 0f) {
                boxX + sqrt((innerR * innerR - qy * qy).coerceAtLeast(0f))
            } else {
                maxX
            }
            val rowLeft = (halfW - chordHalfW).coerceAtLeast(safeMargin)
            val rowRight = (halfW + chordHalfW).coerceAtMost(safeAspect - safeMargin)
            val rowW = (rowRight - rowLeft).coerceAtLeast(0.01f)
            val maxCols = max(1, ((rowW / d0) + 0.15f).toInt())
            val remaining = count - idx
            val cols = min(maxCols, remaining)
            val dx = rowW / cols.toFloat()
            val rowShift = if (r % 2 == 1 && cols > 1) dx * 0.18f else 0f

            for (c in 0 until cols) {
                if (idx >= count) break
                val x = (rowLeft + (c + 0.5f) * dx + rowShift).coerceIn(rowLeft, rowRight)
                px[idx] = x
                py[idx] = y
                vx[idx] = 0f
                vy[idx] = 0f
                constrainFast(idx, px, py, halfW, halfH, maxX, maxY, boxX, boxY, innerR)
                idx += 1
            }
            r += 1
        }
        // Fallback safety in case container is extraordinarily tight
        while (idx < count) {
            val t = (idx + 0.5f) / count.toFloat()
            px[idx] = halfW + (if (idx % 2 == 0) -0.005f else 0.005f) * minDim
            py[idx] = (1f - safeMargin - t * usableH).coerceIn(safeMargin, 1f - safeMargin)
            vx[idx] = 0f
            vy[idx] = 0f
            constrainFast(idx, px, py, halfW, halfH, maxX, maxY, boxX, boxY, innerR)
            idx += 1
        }

        // Run 6 zero-velocity position-only relaxation passes so initial density starts in
        // calm hydrostatic equilibrium with zero corner-overlap popping on frame 1.
        val h = smoothingRadius
        val h2 = h * h
        val h4 = h2 * h2
        val poly6Factor = 4f / (PI.toFloat() * h4 * h4)
        val spikyGradFactor = -30f / (PI.toFloat() * h4 * h)
        val ring1 = (h2 - d0 * d0).coerceAtLeast(0f)
        val ring1W = poly6Factor * ring1 * ring1 * ring1
        val selfW = poly6Factor * h4 * h2
        val rho0 = (selfW + 5.5f * ring1W).coerceAtLeast(1e-4f)
        val invRho0 = 1f / rho0
        val spikyInvRho0 = spikyGradFactor * invRho0
        val relaxCfm = (2.4f / h2.coerceAtLeast(1e-4f)) * (1f + (1f - minDim) * 0.85f)
        val relaxMaxStep = min(d0 * 0.28f, minDim * 0.09f)

        repeat(6) {
            for (i in 0 until count) {
                rho[i] = selfW
                gradIx[i] = 0f
                gradIy[i] = 0f
                sumGradSq[i] = 0f
                corrX[i] = 0f
                corrY[i] = 0f
            }
            for (i in 0 until count) {
                for (j in i + 1 until count) {
                    val dx = px[i] - px[j]
                    val dy = py[i] - py[j]
                    val r2 = dx * dx + dy * dy
                    if (r2 < h2) {
                        val diff = h2 - r2
                        val w = poly6Factor * diff * diff * diff
                        rho[i] += w
                        rho[j] += w
                        val dist = sqrt(if (r2 > 1e-8f) r2 else 1e-8f)
                        val hr = h - dist
                        val gMag = spikyInvRho0 * hr * hr / dist
                        val gx = gMag * dx
                        val gy = gMag * dy
                        gradIx[i] += gx
                        gradIy[i] += gy
                        gradIx[j] -= gx
                        gradIy[j] -= gy
                        val g2 = gx * gx + gy * gy
                        sumGradSq[i] += g2
                        sumGradSq[j] += g2
                    }
                }
            }
            for (i in 0 until count) {
                val cI = max(rho[i] * invRho0 - 1f, 0f)
                lambda[i] = if (cI > 0f) {
                    -cI / (sumGradSq[i] + gradIx[i] * gradIx[i] + gradIy[i] * gradIy[i] + relaxCfm)
                } else 0f
            }
            for (i in 0 until count) {
                for (j in i + 1 until count) {
                    val dx = px[i] - px[j]
                    val dy = py[i] - py[j]
                    val r2 = dx * dx + dy * dy
                    if (r2 < h2) {
                        val dist = sqrt(if (r2 > 1e-8f) r2 else 1e-8f)
                        val hr = h - dist
                        val gMag = spikyInvRho0 * hr * hr / dist
                        val f = lambda[i] + lambda[j]
                        val dpx = f * gMag * dx
                        val dpy = f * gMag * dy
                        corrX[i] += dpx
                        corrY[i] += dpy
                        corrX[j] -= dpx
                        corrY[j] -= dpy
                    }
                }
            }
            for (i in 0 until count) {
                val cx = corrX[i]
                val cy = corrY[i]
                val cLenSq = cx * cx + cy * cy
                if (cLenSq > relaxMaxStep * relaxMaxStep) {
                    val sc = relaxMaxStep / sqrt(cLenSq)
                    px[i] += cx * sc
                    py[i] += cy * sc
                } else {
                    px[i] += cx
                    py[i] += cy
                }
                constrainFast(idx = i, xs = px, ys = py, halfW = halfW, halfH = halfH, maxX = maxX, maxY = maxY, boxX = boxX, boxY = boxY, innerR = innerR)
            }
        }

        // Prevent unused warning while keeping fill check explicit
        if (usableW < 0f) return

        sloshEnergy = 0f
        packParticleBuffer()
        initialized = true
    }

    private fun activeCountForParticleSize(size: Float): Int {
        val p = size.coerceIn(0f, 1f)
        return (MAX_PARTICLE_COUNT - p * (MAX_PARTICLE_COUNT - MIN_PARTICLE_COUNT))
            .roundToInt()
            .coerceIn(MIN_PARTICLE_COUNT, MAX_PARTICLE_COUNT)
    }

    private fun recomputeScaleParameters() {
        val minDim = min(aspectRatio, 1f)
        val r = cornerRadiusNorm.coerceAtMost(minDim * 0.49f)
        val boxArea = (aspectRatio - (4f - PI.toFloat()) * r * r).coerceAtLeast(aspectRatio * 0.55f)
        val fluidArea = (boxArea * fillFraction).coerceAtLeast(0.02f)
        val areaPerParticle = fluidArea / particleCount.toFloat()
        // Hexagonal rest spacing d0 conserves exact fill area across every aspect ratio & particleSize
        val d0 = sqrt(areaPerParticle / 0.8660254f)
        // Lower floor to 0.032f so even narrow 1x4 tiles at 20% fill never hit clamp over-density
        smoothingRadius = (d0 * 1.78f).coerceIn(0.032f, 0.72f)
        // Visual droplet metaball multiplier scales smoothly from Fine (1.18) to Large (1.52)
        val metaballMult = 1.18f + particleSize * 0.34f
        metaballRadius = (d0 * metaballMult).coerceIn(0.026f, 0.58f)
        invMetaballRadius = 1f / metaballRadius
    }

    /**
     * Advances the 2D Position-Based Fluids simulation by [dtSec] under true 2D gravity
     * `(gravityX, gravityY)` and inertial shake jolts `(joltX, joltY)`.
     */
    fun step(
        dtSec: Float,
        gravityX: Float = 0f,
        gravityY: Float = 1f,
        joltX: Float = 0f,
        joltY: Float = 0f,
        sloshiness: Float = 0.52f,
        aspectRatio: Float = this.aspectRatio,
        cornerRadiusNorm: Float = this.cornerRadiusNorm,
        fillFraction: Float = this.fillFraction,
        particleSize: Float = this.particleSize
    ) {
        val safeAspect = aspectRatio.coerceIn(MIN_ASPECT, MAX_ASPECT)
        val minDim = min(safeAspect, 1f)
        val safeCorner = cornerRadiusNorm.coerceIn(0.02f, minDim * 0.49f)
        val safeFill = fillFraction.coerceIn(0.08f, 0.94f)
        val safeSize = particleSize.coerceIn(0f, 1f)

        // Initialize directly at the container's true aspect ratio, and cleanly re-layout if
        // aspect changes dramatically (e.g. switching between horizontal and vertical tiles) so
        // particles are never crushed horizontally into an over-density explosion.
        val aspectChangeRatio = if (prevAspectRatio > 0.05f) {
            max(safeAspect / prevAspectRatio, prevAspectRatio / safeAspect)
        } else {
            1f
        }
        if (!initialized || aspectChangeRatio > 1.35f) {
            resetParticles(safeAspect, safeCorner, safeFill, safeSize)
        } else {
            if (abs(safeAspect - prevAspectRatio) > 0.02f && prevAspectRatio > 0.05f) {
                val ratio = safeAspect / prevAspectRatio
                for (i in 0 until particleCount) {
                    px[i] = (px[i] * ratio).coerceIn(0.015f, safeAspect - 0.015f)
                }
                prevAspectRatio = safeAspect
            }

            // Smoothly activate/deactivate particles in-place when user drags Particle Size slider
            val targetCount = activeCountForParticleSize(safeSize)
            if (targetCount > particleCount) {
                val oldCount = particleCount.coerceAtLeast(1)
                val spawnJitter = min(0.012f, minDim * 0.04f)
                for (i in oldCount until targetCount) {
                    val src = i % oldCount
                    val jitterAngle = i * 2.39996f
                    val jxOff = cos(jitterAngle) * spawnJitter
                    val jyOff = kotlin.math.sin(jitterAngle) * spawnJitter
                    px[i] = (px[src] + jxOff).coerceIn(0.015f, safeAspect - 0.015f)
                    py[i] = (py[src] + jyOff).coerceIn(0.015f, 0.985f)
                    vx[i] = vx[src] * 0.5f
                    vy[i] = vy[src] * 0.5f
                }
            }
            particleCount = targetCount

            this.aspectRatio = safeAspect
            this.cornerRadiusNorm = safeCorner
            this.fillFraction = safeFill
            this.particleSize = safeSize
            recomputeScaleParameters()
        }

        val count = particleCount
        val safeDt = dtSec.coerceIn(0.002f, 0.026f)
        val s = sloshiness.coerceIn(0f, 1f)
        elapsedSec += safeDt

        this.gravityX = gravityX.coerceIn(-1.5f, 1.5f)
        this.gravityY = gravityY.coerceIn(-1.5f, 1.5f)

        val h = smoothingRadius
        val h2 = h * h
        val searchR = h * 1.12f
        val searchR2 = searchR * searchR

        // 2D Poly6 and Spiky kernel normalization constants
        val h4 = h2 * h2
        val poly6Factor = 4f / (PI.toFloat() * h4 * h4)
        val spikyGradFactor = -30f / (PI.toFloat() * h4 * h)

        // Calibrate rest density rho0 analytically on a 2D hex lattice at spacing d0 = h / 1.78
        val d0 = h / 1.78f
        val d0Sq = d0 * d0
        val ring1 = (h2 - d0Sq).coerceAtLeast(0f)
        val ring1W = poly6Factor * ring1 * ring1 * ring1
        val selfW = poly6Factor * h4 * h2
        val rho0 = (selfW + 5.5f * ring1W).coerceAtLeast(1e-4f)
        val invRho0 = 1f / rho0
        val spikyInvRho0 = spikyGradFactor * invRho0

        // Tensile cohesion reference kernel W(0.28 * h)
        val qDist = 0.28f * h
        val qTerm = (h2 - qDist * qDist).coerceAtLeast(1e-6f)
        val wDq = poly6Factor * qTerm * qTerm * qTerm
        val invWDq = 1f / wDq.coerceAtLeast(1e-6f)

        val wallMargin = (d0 * 0.28f).coerceIn(0.012f, minDim * 0.14f)
        val wallDetectMargin = wallMargin + min(0.004f, minDim * 0.01f)

        // Precompute rounded-capsule geometry constants once per frame
        val halfW = safeAspect * 0.5f
        val halfH = 0.5f
        val safeMargin = wallMargin.coerceAtMost(min(halfW, halfH) * 0.38f)
        val innerR = (safeCorner - safeMargin).coerceIn(0.005f, min(halfW - safeMargin, halfH - safeMargin))
        val boxX = (halfW - safeMargin - innerR).coerceAtLeast(0f)
        val boxY = (halfH - safeMargin - innerR).coerceAtLeast(0f)
        val maxX = halfW - safeMargin
        val maxY = halfH - safeMargin

        val detMargin = wallDetectMargin.coerceAtMost(min(halfW, halfH) * 0.38f)
        val detInnerR = (safeCorner - detMargin).coerceIn(0.005f, min(halfW - detMargin, halfH - detMargin))
        val detBoxX = (halfW - detMargin - detInnerR).coerceAtLeast(0f)
        val detBoxY = (halfH - detMargin - detInnerR).coerceAtLeast(0f)

        // Physics parameters modulated by user Calm <-> Bouncy sloshiness slider
        val gravityScale = 5.6f + s * 2.2f
        val joltScale = 6.0f + s * 5.2f
        val xsphViscosity = 0.16f - s * 0.115f
        val linearDrag = 0.994f - (1f - s) * 0.016f
        val wallRestitution = 0.05f + s * 0.20f
        val wallTangentialKeep = 0.88f + s * 0.10f
        val maxSpeed = (5.4f + s * 2.4f) * (0.55f + 0.45f * minDim)
        // Clamp per-iteration PBF displacement to particle spacing & container width to stop popping
        val maxCorrStep = min(d0 * 0.30f, minDim * 0.10f)

        val extAx = this.gravityX * gravityScale + joltX.coerceIn(-3f, 3f) * joltScale
        val extAy = this.gravityY * gravityScale + joltY.coerceIn(-3f, 3f) * joltScale

        val substeps = 2
        val subDt = safeDt / substeps.toFloat()
        val invSubDt = 1f / subDt
        val solverIters = 2
        // Scale-invariant CFM relaxation (higher in narrow channels to eliminate wall-pinch jitter)
        val cfmEps = (2.3f / h2.coerceAtLeast(1e-4f)) * (1f + (1f - minDim) * 0.90f)

        repeat(substeps) {
            // 1. Apply 2D gravity + shake acceleration & predict positions
            for (i in 0 until count) {
                val nvx = ((vx[i] + extAx * subDt) * linearDrag).coerceIn(-maxSpeed, maxSpeed)
                val nvy = ((vy[i] + extAy * subDt) * linearDrag).coerceIn(-maxSpeed, maxSpeed)
                vx[i] = nvx
                vy[i] = nvy
                predX[i] = px[i] + nvx * subDt
                predY[i] = py[i] + nvy * subDt
                constrainFast(i, predX, predY, halfW, halfH, maxX, maxY, boxX, boxY, innerR)
            }

            // 2. Build symmetric Verlet neighbor-pair list ONCE per substep (only j > i)
            var pairCount = 0
            for (i in 0 until count) {
                val xi = predX[i]
                val yi = predY[i]
                for (j in i + 1 until count) {
                    val dx = xi - predX[j]
                    val dy = yi - predY[j]
                    if (dx * dx + dy * dy < searchR2) {
                        pairI[pairCount] = i
                        pairJ[pairCount] = j
                        pairCount += 1
                    }
                }
            }

            // 3. PBF Incompressibility constraint projection iterations over active pairs only
            repeat(solverIters) {
                for (i in 0 until count) {
                    rho[i] = selfW
                    gradIx[i] = 0f
                    gradIy[i] = 0f
                    sumGradSq[i] = 0f
                    corrX[i] = 0f
                    corrY[i] = 0f
                }

                // 3a. Symmetric density, pressure gradient, and cached tensile cohesion
                for (k in 0 until pairCount) {
                    val i = pairI[k]
                    val j = pairJ[k]
                    val dx = predX[i] - predX[j]
                    val dy = predY[i] - predY[j]
                    val r2 = dx * dx + dy * dy
                    if (r2 < h2) {
                        val diff = h2 - r2
                        val w = poly6Factor * diff * diff * diff
                        rho[i] += w
                        rho[j] += w

                        val r = sqrt(if (r2 > 1e-8f) r2 else 1e-8f)
                        val hr = h - r
                        val gMag = spikyInvRho0 * hr * hr / r
                        val gx = gMag * dx
                        val gy = gMag * dy

                        gradIx[i] += gx
                        gradIy[i] += gy
                        gradIx[j] -= gx
                        gradIy[j] -= gy
                        val g2 = gx * gx + gy * gy
                        sumGradSq[i] += g2
                        sumGradSq[j] += g2

                        val ratio = w * invWDq
                        val r2Ratio = ratio * ratio
                        pairGx[k] = gx
                        pairGy[k] = gy
                        pairSCorr[k] = -0.0010f * (r2Ratio * r2Ratio)
                    } else {
                        pairGx[k] = 0f
                        pairGy[k] = 0f
                        pairSCorr[k] = 0f
                    }
                }

                // 3b. Lagrange multipliers lambda_i (compression-only so free surface moves freely)
                for (i in 0 until count) {
                    val cI = max(rho[i] * invRho0 - 1f, 0f)
                    if (cI > 0f) {
                        val gix = gradIx[i]
                        val giy = gradIy[i]
                        lambda[i] = -cI / (sumGradSq[i] + gix * gix + giy * giy + cfmEps)
                    } else {
                        lambda[i] = 0f
                    }
                }

                // 3c. Zero-sqrt symmetric position deltas using cached gradients
                for (k in 0 until pairCount) {
                    val gx = pairGx[k]
                    val gy = pairGy[k]
                    if (gx != 0f || gy != 0f) {
                        val i = pairI[k]
                        val j = pairJ[k]
                        val f = lambda[i] + lambda[j] + pairSCorr[k]
                        val dpx = f * gx
                        val dpy = f * gy
                        corrX[i] += dpx
                        corrY[i] += dpy
                        corrX[j] -= dpx
                        corrY[j] -= dpy
                    }
                }

                // 3d. Apply clamped corrections & project inside rounded capsule walls
                for (i in 0 until count) {
                    val cx = corrX[i]
                    val cy = corrY[i]
                    val cLenSq = cx * cx + cy * cy
                    if (cLenSq > maxCorrStep * maxCorrStep) {
                        val scale = maxCorrStep / sqrt(cLenSq)
                        predX[i] += cx * scale
                        predY[i] += cy * scale
                    } else {
                        predX[i] += cx
                        predY[i] += cy
                    }
                    constrainFast(i, predX, predY, halfW, halfH, maxX, maxY, boxX, boxY, innerR)
                }
            }

            // 4. Derive velocities + inlined zero-allocation wall bounce/slip
            for (i in 0 until count) {
                var nvx = ((predX[i] - px[i]) * invSubDt).coerceIn(-maxSpeed, maxSpeed)
                var nvy = ((predY[i] - py[i]) * invSubDt).coerceIn(-maxSpeed, maxSpeed)

                val x = predX[i]
                val y = predY[i]
                val lx = x - halfW
                val ly = y - halfH
                val qx = abs(lx) - detBoxX
                val qy = abs(ly) - detBoxY

                var nx = 0f
                var ny = 0f
                var touching = false

                if (qx > 0f && qy > 0f) {
                    val dist = sqrt(qx * qx + qy * qy)
                    if (dist >= detInnerR - 0.002f && dist > 1e-6f) {
                        val invD = 1f / dist
                        nx = (if (lx >= 0f) -qx else qx) * invD
                        ny = (if (ly >= 0f) -qy else qy) * invD
                        touching = true
                    }
                } else {
                    if (x <= detMargin + 0.002f) {
                        nx = 1f; touching = true
                    } else if (x >= safeAspect - detMargin - 0.002f) {
                        nx = -1f; touching = true
                    }
                    if (y <= detMargin + 0.002f) {
                        ny = 1f; touching = true
                    } else if (y >= 1f - detMargin - 0.002f) {
                        ny = -1f; touching = true
                    }
                }

                if (touching) {
                    val nLen = sqrt(nx * nx + ny * ny)
                    if (nLen > 1e-5f) {
                        val invN = 1f / nLen
                        nx *= invN
                        ny *= invN
                        val vn = nvx * nx + nvy * ny
                        if (vn < 0f) {
                            val tx = -ny
                            val ty = nx
                            val vt = (nvx * tx + nvy * ty) * wallTangentialKeep
                            val bouncedVn = -vn * wallRestitution
                            nvx = nx * bouncedVn + tx * vt
                            nvy = ny * bouncedVn + ty * vt
                        }
                    }
                }

                vx[i] = nvx
                vy[i] = nvy
                px[i] = x
                py[i] = y
                xsphX[i] = 0f
                xsphY[i] = 0f
            }

            // 5. Symmetric XSPH coherent viscosity over active neighbor pairs only
            val xsphPoly6 = xsphViscosity * poly6Factor * invRho0
            for (k in 0 until pairCount) {
                val i = pairI[k]
                val j = pairJ[k]
                val dx = px[i] - px[j]
                val dy = py[i] - py[j]
                val r2 = dx * dx + dy * dy
                if (r2 < h2) {
                    val diff = h2 - r2
                    val w = xsphPoly6 * diff * diff * diff
                    val dvx = (vx[j] - vx[i]) * w
                    val dvy = (vy[j] - vy[i]) * w
                    xsphX[i] += dvx
                    xsphY[i] += dvy
                    xsphX[j] -= dvx
                    xsphY[j] -= dvy
                }
            }
            for (i in 0 until count) {
                vx[i] = (vx[i] + xsphX[i]).coerceIn(-maxSpeed, maxSpeed)
                vy[i] = (vy[i] + xsphY[i]).coerceIn(-maxSpeed, maxSpeed)
            }
        }

        // Compute live kinetic slosh energy using fast sqrt
        var speedSum = 0f
        for (i in 0 until count) {
            val vxi = vx[i]
            val vyi = vy[i]
            speedSum += sqrt(vxi * vxi + vyi * vyi)
        }
        val avgSpeed = speedSum / count.toFloat()
        val instantEnergy = (avgSpeed * 0.42f).coerceIn(0f, 1.5f)
        sloshEnergy = sloshEnergy * 0.82f + instantEnergy * 0.18f

        packParticleBuffer()
    }

    /**
     * Applies a real 2D radial splash impulse centered at normalized container coordinates
     * `([normalizedX], [normalizedY])` in `[0, 1] x [0, 1]`, launching nearby water particles
     * outward and upward opposite the current gravity direction.
     */
    fun splashAt(
        normalizedX: Float = 0.5f,
        normalizedY: Float = 0.65f,
        strength: Float = 1.0f
    ) {
        val count = particleCount
        val cx = normalizedX.coerceIn(0.05f, 0.95f) * aspectRatio
        val cy = normalizedY.coerceIn(0.05f, 0.95f)
        val amp = strength.coerceIn(0.3f, 2.0f)

        val gMag = sqrt(gravityX * gravityX + gravityY * gravityY).coerceAtLeast(0.1f)
        val upX = -gravityX / gMag
        val upY = -gravityY / gMag
        val blastRadius = min(max(smoothingRadius * 2.5f, 0.22f), max(aspectRatio, 0.6f) * 0.72f)
        val invBlast = 1f / blastRadius

        for (i in 0 until count) {
            val dx = px[i] - cx
            val dy = py[i] - cy
            val dist = sqrt(dx * dx + dy * dy)
            val falloff = (1f - dist * invBlast).coerceIn(0f, 1f)
            if (falloff > 0.01f) {
                val f2 = falloff * falloff
                val safeDist = if (dist > 0.03f) dist else 0.03f
                val invDist = 1f / safeDist
                val rx = dx * invDist
                val ry = dy * invDist
                val impulse = (3.4f * amp) * (0.35f + 0.65f * f2)
                vx[i] = (vx[i] + (rx * 0.85f + upX * 1.15f) * impulse).coerceIn(-8.5f, 8.5f)
                vy[i] = (vy[i] + (ry * 0.85f + upY * 1.15f) * impulse).coerceIn(-8.5f, 8.5f)
            }
        }
        sloshEnergy = (sloshEnergy + 0.72f * amp).coerceAtMost(1.5f)
    }

    /** Mean horizontal position of all active fluid particles in `[0, aspectRatio]`. */
    fun centerOfMassX(): Float {
        var sum = 0f
        for (i in 0 until particleCount) sum += px[i]
        return sum / particleCount.toFloat()
    }

    /** Mean vertical position of all active fluid particles in `[0, 1]`. */
    fun centerOfMassY(): Float {
        var sum = 0f
        for (i in 0 until particleCount) sum += py[i]
        return sum / particleCount.toFloat()
    }

    private fun constrainToRoundedContainer(
        idx: Int,
        xs: FloatArray,
        ys: FloatArray,
        aspect: Float,
        corner: Float,
        margin: Float
    ) {
        val halfW = aspect * 0.5f
        val halfH = 0.5f
        val safeMargin = margin.coerceAtMost(min(halfW, halfH) * 0.38f)
        val innerR = (corner - safeMargin).coerceIn(0.005f, min(halfW - safeMargin, halfH - safeMargin))
        val boxX = (halfW - safeMargin - innerR).coerceAtLeast(0f)
        val boxY = (halfH - safeMargin - innerR).coerceAtLeast(0f)
        constrainFast(idx, xs, ys, halfW, halfH, halfW - safeMargin, halfH - safeMargin, boxX, boxY, innerR)
    }

    private fun constrainFast(
        idx: Int,
        xs: FloatArray,
        ys: FloatArray,
        halfW: Float,
        halfH: Float,
        maxX: Float,
        maxY: Float,
        boxX: Float,
        boxY: Float,
        innerR: Float
    ) {
        var lx = xs[idx] - halfW
        var ly = ys[idx] - halfH

        if (lx > maxX) lx = maxX else if (lx < -maxX) lx = -maxX
        if (ly > maxY) ly = maxY else if (ly < -maxY) ly = -maxY

        val qx = abs(lx) - boxX
        val qy = abs(ly) - boxY
        if (qx > 0f && qy > 0f) {
            val dist = sqrt(qx * qx + qy * qy)
            if (dist > innerR && dist > 1e-6f) {
                val scale = innerR / dist
                val clampedX = boxX + qx * scale
                val clampedY = boxY + qy * scale
                lx = if (lx >= 0f) clampedX else -clampedX
                ly = if (ly >= 0f) clampedY else -clampedY
            }
        }

        xs[idx] = lx + halfW
        ys[idx] = ly + halfH
    }

    private fun packParticleBuffer() {
        val count = particleCount
        val invR = invMetaballRadius
        val pad = metaballRadius * 1.08f
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        for (i in 0 until count) {
            val x = px[i]
            val y = py[i]
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y

            val base = i * 2
            packedParticles[base] = x * invR
            packedParticles[base + 1] = y * invR
        }
        // Park inactive particle slots safely off-screen so GPU skips them
        for (i in count until MAX_PARTICLE_COUNT) {
            val base = i * 2
            packedParticles[base] = -1000f
            packedParticles[base + 1] = -1000f
        }

        fluidBounds[0] = minX - pad
        fluidBounds[1] = minY - pad
        fluidBounds[2] = maxX + pad
        fluidBounds[3] = maxY + pad
    }

    companion object {
        const val MIN_ASPECT = 0.20f
        const val MAX_ASPECT = 5.0f
        const val MIN_PARTICLE_COUNT = 24
        const val MAX_PARTICLE_COUNT = 64
        const val PARTICLE_COUNT = MAX_PARTICLE_COUNT
        const val DEFAULT_PARTICLE_SIZE = 0.35f
        private const val DEFAULT_ACTIVE_COUNT = 50
        private const val MAX_PAIRS = MAX_PARTICLE_COUNT * (MAX_PARTICLE_COUNT - 1) / 2
    }
}

/**
 * Clean, flat Material 3 Expressive Android 13+ (API 33+) GPU AGSL [RuntimeShader] rendering
 * the real 2D Position-Based Fluids particle simulation as a crisp, flat-shaded liquid silhouette.
 *
 * Visual style:
 * - Restores the original flat Material 3 water aesthetic (clean solid / 2-color vertical gradient
 *   fill with a crisp anti-aliased surface edge, subtle flat top-surface rim accent, and clean
 *   flat charging bubbles — no 3D glossy specular highlights, caustics, or glass bevel shadows).
 *
 * GPU Performance Optimizations:
 * - Tight `uFluidBounds` AABB early-out immediately returns transparent on empty air pixels.
 * - Pre-scaled unit-radius particles (`ps = p * uInvRadius`) with `uActivePairs` early loop break.
 * - Zero `exp`, `pow`, `mod`, `smoothstep`, or `min(int, int)` calls anywhere in the shader.
 */
const val TILT_FLUID_AGSL_SHADER: String = """
uniform float2 uResolution;
uniform float uCornerRadiusPx;
uniform float uTime;
uniform float uRadius;
uniform float uInvRadius;
uniform float uActivePairs;
uniform float uCharging;
uniform float2 uGravityDir;
uniform float4 uFluidBounds;
layout(color) uniform half4 uColorTop;
layout(color) uniform half4 uColorBottom;
uniform float4 uParticles[32];

float sstep(float e0, float e1, float x) {
    float t = clamp((x - e0) / max(e1 - e0, 0.0001), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

// Signed distance to inner capsule boundary (negative inside, 0 at wall)
float sdCapsule(float2 p, float2 halfSize, float radius) {
    float r = clamp(radius, 0.0, min(halfSize.x, halfSize.y));
    float2 q = abs(p) - (halfSize - float2(r, r));
    return length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;
    float2 p = float2(uv.x * aspect, uv.y);

    // Fast GPU AABB early-out: skip the particle loop completely on empty air pixels
    if (p.x < uFluidBounds.x || p.x > uFluidBounds.z || p.y < uFluidBounds.y || p.y > uFluidBounds.w) {
        return half4(0.0, 0.0, 0.0, 0.0);
    }

    // Evaluate quadratic C1 metaball scalar field F(p) and gradient length for crisp AA
    float2 ps = p * uInvRadius;
    float field = 0.0;
    float2 grad = float2(0.0, 0.0);

    for (int i = 0; i < 32; i++) {
        if (float(i) >= uActivePairs) {
            break;
        }
        float4 pair = uParticles[i];

        float2 d0 = ps - pair.xy;
        float r20 = dot(d0, d0);
        if (r20 < 1.0) {
            float w = 1.0 - r20;
            field += w * w;
            grad += w * d0;
        }

        float2 d1 = ps - pair.zw;
        float r21 = dot(d1, d1);
        if (r21 < 1.0) {
            float w = 1.0 - r21;
            field += w * w;
            grad += w * d1;
        }
    }

    if (field <= 0.04) {
        return half4(0.0, 0.0, 0.0, 0.0);
    }

    // Capillary wall wetting keeps flat liquid cleanly flush against the rounded pill corners
    float2 halfBox = float2(aspect * 0.5, 0.5);
    float cornerNorm = clamp(uCornerRadiusPx / res.y, 0.0, min(halfBox.x, halfBox.y));
    float wallDistIn = max(-sdCapsule(p - halfBox, halfBox, cornerNorm), 0.0);
    float nearWall = 1.0 - sstep(0.0, uRadius * 0.58, wallDistIn);
    field += field * nearWall * 0.72;

    float threshold = 0.56;
    float rawGradLen = sqrt(dot(grad, grad) + 0.0001);
    float aa = clamp(max(rawGradLen * (5.2 * uInvRadius / res.y), 0.032), 0.028, 0.14);
    float liquidMask = sstep(threshold - aa, threshold + aa, field);

    if (liquidMask <= 0.001) {
        return half4(0.0, 0.0, 0.0, 0.0);
    }

    // Flat Material 3 vertical color fill (pure flat solid or clean 2-color vertical gradient)
    float3 liquidCol = mix(float3(uColorTop.rgb), float3(uColorBottom.rgb), clamp(uv.y, 0.0, 1.0));

    // Clean, subtle flat surface edge highlight along the free-air crest (matches original flat look)
    float depthRaw = max(field - threshold, 0.0);
    float airRim = (1.0 - sstep(0.0, 0.13, depthRaw)) * sstep(0.015, 0.065, wallDistIn);
    liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), airRim * 0.24);

    // Subtle flat translucent bubbles when battery is charging (rising opposite gravity)
    if (uCharging > 0.5 && depthRaw > 0.10) {
        float2 upDir = -uGravityDir;
        float2 rightDir = float2(-upDir.y, upDir.x);
        float insideMask = sstep(0.10, 0.28, depthRaw);
        for (int b = 0; b < 4; b++) {
            float fb = float(b);
            float phase = fract(uTime * (0.28 + fb * 0.055) + fb * 0.27);
            float lane = ((fb + 0.5) / 4.0 - 0.5) * max(aspect, 1.0) * 0.78;
            float sway = sin(uTime * 2.6 + fb * 2.1) * 0.035;
            float travel = (phase - 0.5) * max(aspect, 1.0);
            float2 bPos = halfBox + rightDir * (lane + sway) + upDir * travel;
            float bRad = 0.022 + (fb - 2.0 * floor(fb * 0.5)) * 0.009;
            float d = length(p - bPos);
            float bCircle = 1.0 - sstep(max(bRad - 0.005, 0.001), bRad + 0.005, d);
            float vis = bCircle * insideMask * (1.0 - phase * 0.72) * 0.34;
            liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), vis);
        }
    }

    float outAlpha = liquidMask * 0.94;
    float3 premul = liquidCol * outAlpha;
    return half4(half(premul.r), half(premul.g), half(premul.b), half(outAlpha));
}
"""

/**
 * Safely creates a compiled AGSL [RuntimeShader] on Android 13+ (API 33+).
 * Logs any shader compilation failure explicitly instead of failing silently.
 * Returns `null` on API < 33 or JVM test runners where native AGSL isn't linked.
 */
fun createTiltFluidRuntimeShader(): RuntimeShader? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    return try {
        RuntimeShader(TILT_FLUID_AGSL_SHADER)
    } catch (t: Throwable) {
        Log.e(TILT_FLUID_SHADER_TAG, "Failed to compile AGSL 2D fluid shader: ${t.message}", t)
        null
    }
}

/**
 * Uploads all live 2D particle hydrodynamics uniforms to the flat AGSL [RuntimeShader].
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun updateTiltFluidShaderUniforms(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    sim: TiltFluidWaterSim,
    topColor: Color,
    bottomColor: Color,
    isCharging: Boolean
) {
    val gMag = sqrt(sim.gravityX * sim.gravityX + sim.gravityY * sim.gravityY).coerceAtLeast(0.01f)
    val activePairs = ((sim.particleCount + 1) / 2).toFloat()
    shader.setFloatUniform("uResolution", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
    shader.setFloatUniform("uCornerRadiusPx", cornerRadiusPx.coerceAtLeast(0f))
    shader.setFloatUniform("uTime", sim.elapsedSec)
    shader.setFloatUniform("uRadius", sim.metaballRadius)
    shader.setFloatUniform("uInvRadius", sim.invMetaballRadius)
    shader.setFloatUniform("uActivePairs", activePairs)
    shader.setFloatUniform("uCharging", if (isCharging) 1f else 0f)
    shader.setFloatUniform("uGravityDir", sim.gravityX / gMag, sim.gravityY / gMag)
    shader.setFloatUniform(
        "uFluidBounds",
        sim.fluidBounds[0],
        sim.fluidBounds[1],
        sim.fluidBounds[2],
        sim.fluidBounds[3]
    )
    shader.setColorUniform("uColorTop", topColor.toArgb())
    shader.setColorUniform("uColorBottom", bottomColor.toArgb())
    shader.setFloatUniform("uParticles", sim.packedParticles)
}

/**
 * Clean, flat, zero-allocation Canvas fallback for API < 33 or JVM test environments, driven by
 * the exact same 2D Position-Based Fluids simulation [TiltFluidWaterSim].
 */
fun DrawScope.drawTiltFluidFallbackCanvas(
    sim: TiltFluidWaterSim,
    topColor: Color,
    bottomColor: Color,
    isCharging: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val scaleX = w / sim.aspectRatio.coerceAtLeast(0.1f)
    val scaleY = h
    val blobR = (sim.metaballRadius * h * 0.68f).coerceIn(5f, max(w, h) * 0.45f)

    // Flat Material 3 liquid silhouette matching vertical top->bottom gradient
    for (i in 0 until sim.particleCount) {
        val depthT = sim.py[i].coerceIn(0f, 1f)
        val coreColor = lerp(topColor, bottomColor, depthT)
        drawCircle(
            color = coreColor.copy(alpha = 0.94f),
            radius = blobR,
            center = Offset(sim.px[i] * scaleX, sim.py[i] * scaleY)
        )
    }

    if (isCharging) {
        val gMag = sqrt(sim.gravityX * sim.gravityX + sim.gravityY * sim.gravityY).coerceAtLeast(0.01f)
        val upX = -sim.gravityX / gMag
        val upY = -sim.gravityY / gMag
        val bubbleR = (blobR * 0.16f).coerceIn(2f, 5f)
        for (b in 0..3) {
            val phase = ((sim.elapsedSec * (0.28f + b * 0.055f)) + b * 0.27f) % 1f
            val bx = w * (0.20f + b * 0.20f) + upX * (phase - 0.5f) * h * 0.6f + cos(sim.elapsedSec * 2.5f + b) * 3.5f
            val by = h * 0.55f + upY * (phase - 0.5f) * h * 0.65f
            drawCircle(
                color = Color.White.copy(alpha = 0.34f * (1f - phase)),
                radius = bubbleR,
                center = Offset(bx, by)
            )
        }
    }
}

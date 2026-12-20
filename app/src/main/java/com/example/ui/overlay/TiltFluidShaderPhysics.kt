package com.example.ui.overlay

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private const val TILT_FLUID_SHADER_TAG = "TiltFluidAGSL"

/**
 * High-performance 2D Position-Based Fluids (PBF / SPH — Macklin & Müller) hydrodynamics engine
 * tuned for fine, smaller water particles and ultra-low CPU/GPU overhead.
 *
 * Key optimizations:
 * - [PARTICLE_COUNT] (64) smaller particles with tighter smoothing & metaball radii for crisp
 *   droplets, fine splashes, and detailed wave crests.
 * - Symmetric Verlet neighbor-pair list built once per substep (`j > i`) with cached kernel
 *   gradients (`pairGx`, `pairGy`, `pairSCorr`) so the PBF correction pass performs **zero**
 *   `sqrt()`, division, or kernel recomputations.
 * - Strictly zero per-frame heap allocations (flat primitive `FloatArray`/`IntArray` buffers,
 *   inlined rounded-capsule wall reflection, fast `sqrt` instead of `hypot`).
 * - Uploads pre-scaled unit-radius particle coordinates (`px / R, py / R`) and a tight 2D
 *   bounding box (`fluidBounds`) so the GPU AGSL shader early-exits empty air pixels immediately.
 */
class TiltFluidWaterSim {
    val particleCount: Int = PARTICLE_COUNT

    /** Particle positions in metric container space (`x in [0, aspect]`, `y in [0, 1]`). */
    val px: FloatArray = FloatArray(PARTICLE_COUNT)
    val py: FloatArray = FloatArray(PARTICLE_COUNT)
    val vx: FloatArray = FloatArray(PARTICLE_COUNT)
    val vy: FloatArray = FloatArray(PARTICLE_COUNT)

    // Pre-allocated solver scratch buffers (zero GC pressure at 60–120fps)
    private val predX = FloatArray(PARTICLE_COUNT)
    private val predY = FloatArray(PARTICLE_COUNT)
    private val rho = FloatArray(PARTICLE_COUNT)
    private val gradIx = FloatArray(PARTICLE_COUNT)
    private val gradIy = FloatArray(PARTICLE_COUNT)
    private val sumGradSq = FloatArray(PARTICLE_COUNT)
    private val lambda = FloatArray(PARTICLE_COUNT)
    private val corrX = FloatArray(PARTICLE_COUNT)
    private val corrY = FloatArray(PARTICLE_COUNT)
    private val xsphX = FloatArray(PARTICLE_COUNT)
    private val xsphY = FloatArray(PARTICLE_COUNT)

    // Symmetric active neighbor-pair buffers (max N*(N-1)/2 = 2016 pairs)
    private val pairI = IntArray(MAX_PAIRS)
    private val pairJ = IntArray(MAX_PAIRS)
    private val pairGx = FloatArray(MAX_PAIRS)
    private val pairGy = FloatArray(MAX_PAIRS)
    private val pairSCorr = FloatArray(MAX_PAIRS)

    /**
     * Packed `float4[PARTICLE_COUNT / 2]` uniform buffer uploaded directly to AGSL.
     * Coordinates are pre-scaled by `invMetaballRadius` (`px * invR, py * invR`) so the GPU
     * fragment inner loop tests `dot(d, d) < 1.0` with zero per-particle divisions.
     */
    val packedParticles: FloatArray = FloatArray(PARTICLE_COUNT * 2)

    /** Tight fluid AABB `[minX, minY, maxX, maxY]` in metric space expanded by `metaballRadius`. */
    val fluidBounds: FloatArray = FloatArray(4)

    var aspectRatio: Float = 2.0f
        private set
    var cornerRadiusNorm: Float = 0.30f
        private set
    var fillFraction: Float = 0.55f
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
    private var prevFillFraction: Float = -1f
    private var prevAspectRatio: Float = -1f

    init {
        resetParticles(aspect = 2.0f, cornerNorm = 0.30f, fill = 0.55f)
    }

    /**
     * Arranges [PARTICLE_COUNT] fine particles in a settled hexagonal lattice filling the bottom
     * [fill] fraction of the container with exact rounded-corner containment.
     */
    fun resetParticles(aspect: Float, cornerNorm: Float, fill: Float) {
        val safeAspect = aspect.coerceIn(0.45f, 4.5f)
        val safeCorner = cornerNorm.coerceIn(0.02f, min(safeAspect, 1f) * 0.49f)
        val safeFill = fill.coerceIn(0.08f, 0.94f)

        aspectRatio = safeAspect
        cornerRadiusNorm = safeCorner
        fillFraction = safeFill
        prevFillFraction = safeFill
        prevAspectRatio = safeAspect
        recomputeScaleParameters()

        val wallMargin = (smoothingRadius * 0.20f).coerceIn(0.016f, 0.10f)
        val usableW = (safeAspect - wallMargin * 2f).coerceAtLeast(0.12f)
        val usableH = (safeFill * (1f - wallMargin * 2f)).coerceAtLeast(0.08f)

        val poolAspect = (usableW / usableH).coerceIn(0.35f, 6.0f)
        val cols = sqrt(PARTICLE_COUNT * poolAspect).toInt().coerceIn(4, PARTICLE_COUNT)
        val rows = ceil(PARTICLE_COUNT.toFloat() / cols.toFloat()).toInt().coerceAtLeast(1)
        val dx = usableW / cols.toFloat()
        val dy = usableH / rows.toFloat()

        var idx = 0
        for (r in 0 until rows) {
            val rowOffset = if (r % 2 == 1) dx * 0.35f else -dx * 0.15f
            for (c in 0 until cols) {
                if (idx >= PARTICLE_COUNT) break
                val x = (wallMargin + (c + 0.5f) * dx + rowOffset).coerceIn(wallMargin, safeAspect - wallMargin)
                val y = (1f - wallMargin - (r + 0.5f) * dy).coerceIn(wallMargin, 1f - wallMargin)
                px[idx] = x
                py[idx] = y
                vx[idx] = 0f
                vy[idx] = 0f
                constrainToRoundedContainer(idx, px, py, safeAspect, safeCorner, wallMargin)
                idx += 1
            }
        }
        packParticleBuffer()
        initialized = true
    }

    private fun recomputeScaleParameters() {
        val r = cornerRadiusNorm
        val boxArea = (aspectRatio - (4f - PI.toFloat()) * r * r).coerceAtLeast(0.25f)
        val fluidArea = (boxArea * fillFraction).coerceAtLeast(0.05f)
        val areaPerParticle = fluidArea / PARTICLE_COUNT.toFloat()
        // Hexagonal rest spacing d0 for exact area coverage with 64 smaller particles
        val d0 = sqrt(areaPerParticle / 0.8660254f)
        // Tighter PBF smoothing radius h ~ 1.78 * d0 keeps particles crisp and fast
        smoothingRadius = (d0 * 1.78f).coerceIn(0.085f, 0.52f)
        // Smaller metaball kernel radius creates finer droplets & sharper wave crests while fusing cleanly at rest
        metaballRadius = (d0 * 1.32f).coerceIn(0.072f, 0.44f)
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
        fillFraction: Float = this.fillFraction
    ) {
        val safeAspect = aspectRatio.coerceIn(0.45f, 4.5f)
        val safeCorner = cornerRadiusNorm.coerceIn(0.02f, min(safeAspect, 1f) * 0.49f)
        val safeFill = fillFraction.coerceIn(0.08f, 0.94f)

        if (!initialized) {
            resetParticles(safeAspect, safeCorner, safeFill)
        } else {
            if (abs(safeAspect - prevAspectRatio) > 0.04f && prevAspectRatio > 0.1f) {
                val ratio = safeAspect / prevAspectRatio
                for (i in 0 until PARTICLE_COUNT) {
                    px[i] = (px[i] * ratio).coerceIn(0.02f, safeAspect - 0.02f)
                }
                prevAspectRatio = safeAspect
            }
            this.aspectRatio = safeAspect
            this.cornerRadiusNorm = safeCorner
            this.fillFraction = safeFill
            if (abs(safeFill - prevFillFraction) > 0.004f) {
                prevFillFraction = safeFill
            }
            recomputeScaleParameters()
        }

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

        val wallMargin = (d0 * 0.30f).coerceIn(0.016f, 0.10f)
        val wallDetectMargin = wallMargin + 0.004f

        // Precompute rounded-capsule geometry constants ONCE per frame (zero recompute per particle!)
        val halfW = safeAspect * 0.5f
        val halfH = 0.5f
        val safeMargin = wallMargin.coerceAtMost(min(halfW, halfH) * 0.45f)
        val innerR = (safeCorner - safeMargin).coerceIn(0.005f, min(halfW - safeMargin, halfH - safeMargin))
        val boxX = (halfW - safeMargin - innerR).coerceAtLeast(0f)
        val boxY = (halfH - safeMargin - innerR).coerceAtLeast(0f)
        val maxX = halfW - safeMargin
        val maxY = halfH - safeMargin

        val detMargin = wallDetectMargin.coerceAtMost(min(halfW, halfH) * 0.45f)
        val detInnerR = (safeCorner - detMargin).coerceIn(0.005f, min(halfW - detMargin, halfH - detMargin))
        val detBoxX = (halfW - detMargin - detInnerR).coerceAtLeast(0f)
        val detBoxY = (halfH - detMargin - detInnerR).coerceAtLeast(0f)

        // Physics parameters modulated by user Calm <-> Bouncy sloshiness slider
        val gravityScale = 5.6f + s * 2.2f
        val joltScale = 6.0f + s * 5.2f
        val xsphViscosity = 0.15f - s * 0.115f
        val linearDrag = 0.995f - (1f - s) * 0.015f
        val wallRestitution = 0.08f + s * 0.25f
        val wallTangentialKeep = 0.88f + s * 0.10f
        val maxSpeed = 6.4f + s * 3.0f
        val maxCorrStep = h * 0.44f

        val extAx = this.gravityX * gravityScale + joltX.coerceIn(-3f, 3f) * joltScale
        val extAy = this.gravityY * gravityScale + joltY.coerceIn(-3f, 3f) * joltScale

        val substeps = 2
        val subDt = safeDt / substeps.toFloat()
        val invSubDt = 1f / subDt
        val solverIters = 2
        val cfmEps = 1.25f / h2.coerceAtLeast(1e-4f)

        repeat(substeps) {
            // 1. Apply 2D gravity + shake acceleration & predict positions
            for (i in 0 until PARTICLE_COUNT) {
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
            for (i in 0 until PARTICLE_COUNT) {
                val xi = predX[i]
                val yi = predY[i]
                for (j in i + 1 until PARTICLE_COUNT) {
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
                for (i in 0 until PARTICLE_COUNT) {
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
                        pairSCorr[k] = -0.0016f * (r2Ratio * r2Ratio)
                    } else {
                        pairGx[k] = 0f
                        pairGy[k] = 0f
                        pairSCorr[k] = 0f
                    }
                }

                // 3b. Lagrange multipliers lambda_i (compression-only so free surface moves freely)
                for (i in 0 until PARTICLE_COUNT) {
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
                for (i in 0 until PARTICLE_COUNT) {
                    predX[i] += corrX[i].coerceIn(-maxCorrStep, maxCorrStep)
                    predY[i] += corrY[i].coerceIn(-maxCorrStep, maxCorrStep)
                    constrainFast(i, predX, predY, halfW, halfH, maxX, maxY, boxX, boxY, innerR)
                }
            }

            // 4. Derive velocities + inlined zero-allocation wall bounce/slip
            for (i in 0 until PARTICLE_COUNT) {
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
            for (i in 0 until PARTICLE_COUNT) {
                vx[i] = (vx[i] + xsphX[i]).coerceIn(-maxSpeed, maxSpeed)
                vy[i] = (vy[i] + xsphY[i]).coerceIn(-maxSpeed, maxSpeed)
            }
        }

        // Compute live kinetic slosh energy using fast sqrt
        var speedSum = 0f
        for (i in 0 until PARTICLE_COUNT) {
            val vxi = vx[i]
            val vyi = vy[i]
            speedSum += sqrt(vxi * vxi + vyi * vyi)
        }
        val avgSpeed = speedSum / PARTICLE_COUNT.toFloat()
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
        val cx = normalizedX.coerceIn(0.05f, 0.95f) * aspectRatio
        val cy = normalizedY.coerceIn(0.05f, 0.95f)
        val amp = strength.coerceIn(0.3f, 2.0f)

        val gMag = sqrt(gravityX * gravityX + gravityY * gravityY).coerceAtLeast(0.1f)
        val upX = -gravityX / gMag
        val upY = -gravityY / gMag
        val blastRadius = max(smoothingRadius * 2.5f, 0.40f)
        val invBlast = 1f / blastRadius

        for (i in 0 until PARTICLE_COUNT) {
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

    /** Mean horizontal position of all fluid particles in `[0, aspectRatio]`. */
    fun centerOfMassX(): Float {
        var sum = 0f
        for (i in 0 until PARTICLE_COUNT) sum += px[i]
        return sum / PARTICLE_COUNT.toFloat()
    }

    /** Mean vertical position of all fluid particles in `[0, 1]`. */
    fun centerOfMassY(): Float {
        var sum = 0f
        for (i in 0 until PARTICLE_COUNT) sum += py[i]
        return sum / PARTICLE_COUNT.toFloat()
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
        val safeMargin = margin.coerceAtMost(min(halfW, halfH) * 0.45f)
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
        val invR = invMetaballRadius
        val pad = metaballRadius * 1.08f
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        for (i in 0 until PARTICLE_COUNT) {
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

        fluidBounds[0] = minX - pad
        fluidBounds[1] = minY - pad
        fluidBounds[2] = maxX + pad
        fluidBounds[3] = maxY + pad
    }

    companion object {
        const val PARTICLE_COUNT = 64
        const val PACKED_VEC4_COUNT = PARTICLE_COUNT / 2
        private const val MAX_PAIRS = PARTICLE_COUNT * (PARTICLE_COUNT - 1) / 2
    }
}

/**
 * High-speed, strictly AGSL / SkSL-compliant Android 13+ (API 33+) GPU [RuntimeShader] rendering
 * the live 64-particle 2D Position-Based Fluids simulation as a crisp, fine-droplet volumetric
 * liquid isosurface.
 *
 * GPU Performance Optimizations:
 * - Tight `uFluidBounds` AABB early-out immediately skips the 64-particle loop on empty air pixels.
 * - Pre-scaled unit-radius particles (`ps = p * uInvRadius`) reduce each particle check to 1 `dot`
 *   and 1 quadratic `(1 - r2)^2` accumulation with zero divisions or `invR2` multiplies inside the loop.
 * - Zero `exp()`, `pow()`, `mod()`, `smoothstep()`, or `min(int, int)` calls anywhere in the shader.
 * - Streamlined 3-`sin` underwater caustics and 4-bubble charging loop, evaluated strictly inside liquid.
 */
const val TILT_FLUID_AGSL_SHADER: String = """
uniform float2 uResolution;
uniform float uCornerRadiusPx;
uniform float uTime;
uniform float uRadius;
uniform float uInvRadius;
uniform float uSloshEnergy;
uniform float uCharging;
uniform float2 uGravityDir;
uniform float4 uFluidBounds;
uniform float4 uColorTop;
uniform float4 uColorBottom;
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

// Fast 3-wave refracted underwater caustic filament network
float causticField(float2 p, float t) {
    float2 q = p * 6.0 + float2(t * 0.85, -t * 0.55);
    float w1 = sin(q.x + sin(q.y * 1.25 + t * 0.90));
    float w2 = sin(q.y - q.x * 0.72 + t * 0.78);
    float ridge = clamp(1.0 - abs(w1 + w2) * 0.5, 0.0, 1.0);
    float r2 = ridge * ridge;
    return r2 * r2;
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;
    float2 p = float2(uv.x * aspect, uv.y);

    // Subtle curved top glass highlight (fast polynomial falloff, no transcendental ops)
    float topBand = 1.0 - sstep(0.0, 0.24, uv.y);
    float topGlass = topBand * topBand * clamp(1.0 - abs(uv.x - 0.5) * 1.45, 0.0, 1.0) * 0.11;

    // Fast GPU AABB early-out: skip the entire 64-particle loop on empty air pixels!
    if (p.x < uFluidBounds.x || p.x > uFluidBounds.z || p.y < uFluidBounds.y || p.y > uFluidBounds.w) {
        if (topGlass <= 0.001) {
            return half4(0.0, 0.0, 0.0, 0.0);
        }
        float a = clamp(topGlass * 1.4, 0.0, 1.0);
        float pm = topGlass * a;
        return half4(half(pm), half(pm), half(pm), half(a));
    }

    // Evaluate quadratic C1 metaball scalar field F(p) and outward gradient in unit-radius space
    float2 ps = p * uInvRadius;
    float field = 0.0;
    float2 grad = float2(0.0, 0.0);

    for (int i = 0; i < 32; i++) {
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

    // Early-out if pixel is outside every nearby droplet's influence radius
    if (field <= 0.02) {
        if (topGlass <= 0.001) {
            return half4(0.0, 0.0, 0.0, 0.0);
        }
        float a = clamp(topGlass * 1.4, 0.0, 1.0);
        float pm = topGlass * a;
        return half4(half(pm), half(pm), half(pm), half(a));
    }

    // Distance inward from rounded container walls (for capillary glass-wall meniscus wetting)
    float2 halfBox = float2(aspect * 0.5, 0.5);
    float cornerNorm = clamp(uCornerRadiusPx / res.y, 0.0, min(halfBox.x, halfBox.y));
    float wallDistIn = max(-sdCapsule(p - halfBox, halfBox, cornerNorm), 0.0);

    // Capillary wetting pulls fine edge droplets cleanly flush against the rounded glass rim
    float nearWall = 1.0 - sstep(0.0, uRadius * 0.58, wallDistIn);
    field += field * nearWall * 0.70;

    // Fine living surface micro-ripple modulation along the liquid boundary
    float surfaceRipple = (
        sin(p.x * 28.0 + uTime * 5.2 + p.y * 10.0) * 0.015 +
        sin(p.x * 44.0 - uTime * 7.0 - p.y * 14.0) * 0.009
    ) * (0.25 + uSloshEnergy * 0.85);
    float fShaped = field + surfaceRipple * sstep(0.24, 0.72, field);

    float threshold = 0.56;
    float rawGradLen = sqrt(dot(grad, grad) + 0.0001);
    float aa = clamp(max(rawGradLen * (6.0 * uInvRadius / res.y), 0.036), 0.032, 0.15);
    float liquidMask = sstep(threshold - aa, threshold + aa, fShaped);

    float3 col = float3(0.0, 0.0, 0.0);
    float outAlpha = 0.0;

    // Subtle translucent outer halo / meniscus shadow right outside the liquid surface
    float outerSheen = sstep(threshold - 0.16, threshold, fShaped) * (1.0 - liquidMask);
    if (outerSheen > 0.001) {
        col = min(uColorTop.rgb * 1.25 + float3(0.18, 0.22, 0.26), float3(1.0, 1.0, 1.0));
        outAlpha = outerSheen * 0.22;
    }

    if (liquidMask > 0.001) {
        float depthRaw = max(fShaped - threshold, 0.0);
        float interiorDepth = clamp(depthRaw / 1.45, 0.0, 1.0);

        // Outward 3D dome surface normal from analytical metaball gradient
        float2 n2 = (grad / (rawGradLen + 0.16)) * (1.0 - interiorDepth * 0.46);
        float nz = sqrt(max(1.0 - dot(n2, n2), 0.10));
        float3 N = normalize(float3(n2.x, n2.y, nz));

        // Gravity-aligned pool depth factor (deepest toward gravity side, brightest at free surface)
        float2 gDir = uGravityDir;
        float gravProj = clamp(dot(p - halfBox, gDir) / max(min(halfBox.x, halfBox.y), 0.35) * 0.5 + 0.5, 0.0, 1.0);
        float combinedDepth = clamp(interiorDepth * 0.70 + gravProj * 0.38, 0.0, 1.0);

        // Rational Beer-Lambert light absorption (fast mobile-GPU approximation)
        float absorb = 1.0 - (1.0 / (1.0 + combinedDepth * 2.85));
        float3 shallowCol = min(uColorTop.rgb * 1.22 + float3(0.05, 0.09, 0.12), float3(1.0, 1.0, 1.0));
        float3 liquidCol = mix(shallowCol, uColorBottom.rgb, clamp(absorb, 0.0, 1.0));

        // Refracted GPU caustic network warped by the live 3D liquid dome normal
        if (interiorDepth > 0.03) {
            float2 causticUv = p * 1.38 + N.xy * (0.26 + interiorDepth * 0.22);
            float caustic = causticField(causticUv, uTime);
            float causticMask = sstep(0.03, 0.30, interiorDepth) * (1.0 - combinedDepth * 0.45);
            float3 causticTint = mix(uColorTop.rgb * 0.30 + float3(0.70, 0.70, 0.70), float3(1.0, 1.0, 1.0), 0.65);
            liquidCol += causticTint * caustic * causticMask * (0.35 + uSloshEnergy * 0.26);
        }

        // Fresnel rim & translucent edge highlight hugging the free surface and fine flying droplets
        float edgeBand = 1.0 - sstep(0.0, 0.34, depthRaw);
        float fresnelBase = clamp(1.0 - N.z, 0.0, 1.0);
        float fresnel = fresnelBase * fresnelBase;
        float3 rimHighlight = min(uColorTop.rgb * 1.35 + float3(0.24, 0.28, 0.32), float3(1.0, 1.0, 1.0));
        liquidCol = mix(liquidCol, rimHighlight, clamp(edgeBand * 0.42 + fresnel * 0.30, 0.0, 0.68));

        // Crisp Blinn-Phong specular glint on curved crests and fine droplets
        float3 lightDir = normalize(float3(-0.42, -0.58, 0.70));
        float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));
        float ndh = clamp(dot(N, halfVec), 0.0, 1.0);
        float ndh2 = ndh * ndh;
        float ndh4 = ndh2 * ndh2;
        float spec = ndh4 * ndh4 * (0.45 + edgeBand * 0.55 + uSloshEnergy * 0.25);
        liquidCol += float3(1.0, 1.0, 1.0) * clamp(spec, 0.0, 0.88);

        // Razor-crisp bright meniscus rim on the free-air boundary (suppressed where flush to wall)
        float airBoundary = (1.0 - sstep(0.0, 0.11, depthRaw)) * sstep(0.014, 0.07, wallDistIn);
        liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), airBoundary * (0.48 + uSloshEnergy * 0.24));

        // Aerated white foam shimmer on energetic splashing crests
        if (uSloshEnergy > 0.18) {
            float foamNoise = sin(p.x * 38.0 + uTime * 7.2) * sin(p.y * 38.0 - uTime * 6.4);
            float foam = airBoundary * sstep(0.22, 0.85, foamNoise) * clamp((uSloshEnergy - 0.18) * 0.65, 0.0, 0.50);
            liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), foam);
        }

        // Gravity-aware buoyant 3D micro-bubbles rising opposite uGravityDir
        float bubbleGain = max(uCharging, clamp((uSloshEnergy - 0.20) * 0.70, 0.0, 0.58));
        if (bubbleGain > 0.05 && depthRaw > 0.09) {
            float2 upDir = -gDir;
            float2 rightDir = float2(-upDir.y, upDir.x);
            float insideBubbleMask = sstep(0.09, 0.30, depthRaw);
            for (int b = 0; b < 4; b++) {
                float fb = float(b);
                float phase = fract(uTime * (0.28 + fb * 0.055) + fb * 0.27);
                float lane = ((fb + 0.5) / 4.0 - 0.5) * max(aspect, 1.0) * 0.80;
                float sway = sin(uTime * 2.8 + fb * 2.3) * 0.04;
                float travel = (phase - 0.5) * max(aspect, 1.0);
                float2 bPos = halfBox + rightDir * (lane + sway) + upDir * travel;
                float2 delta = p - bPos;
                float bRad = 0.022 + (fb - 2.0 * floor(fb * 0.5)) * 0.010;
                float d = length(delta);
                float bEdge = 1.0 - sstep(max(bRad - 0.004, 0.001), bRad + 0.007, d);
                float bRim = (1.0 - sstep(bRad * 0.52, bRad, d)) * sstep(bRad * 0.16, bRad * 0.52, d);
                float bGlint = 1.0 - sstep(0.0, bRad * 0.44, length(delta + float2(bRad * 0.26, bRad * 0.26)));
                float vis = bEdge * insideBubbleMask * (1.0 - phase * 0.75) * bubbleGain;
                liquidCol = mix(
                    liquidCol,
                    float3(1.0, 1.0, 1.0),
                    clamp((bRim * 0.45 + bGlint * 0.70) * vis, 0.0, 0.78)
                );
            }
        }

        // Subtle cylindrical glass depth shadow right next to the capsule rim
        float edgeGlassShade = (1.0 - sstep(0.0, 0.075, wallDistIn)) * 0.14;
        liquidCol *= (1.0 - edgeGlassShade);

        col = mix(col, liquidCol, liquidMask);
        outAlpha = max(outAlpha, liquidMask * 0.96);
    }

    col = clamp(col + float3(topGlass, topGlass, topGlass), 0.0, 1.0);
    outAlpha = clamp(max(outAlpha, topGlass * 1.4), 0.0, 1.0);

    float3 premul = col * outAlpha;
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
 * Uploads all live 2D particle hydrodynamics uniforms to the AGSL [RuntimeShader].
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
    shader.setFloatUniform("uResolution", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
    shader.setFloatUniform("uCornerRadiusPx", cornerRadiusPx.coerceAtLeast(0f))
    shader.setFloatUniform("uTime", sim.elapsedSec)
    shader.setFloatUniform("uRadius", sim.metaballRadius)
    shader.setFloatUniform("uInvRadius", sim.invMetaballRadius)
    shader.setFloatUniform("uSloshEnergy", sim.sloshEnergy)
    shader.setFloatUniform("uCharging", if (isCharging) 1f else 0f)
    shader.setFloatUniform("uGravityDir", sim.gravityX / gMag, sim.gravityY / gMag)
    shader.setFloatUniform(
        "uFluidBounds",
        sim.fluidBounds[0],
        sim.fluidBounds[1],
        sim.fluidBounds[2],
        sim.fluidBounds[3]
    )
    shader.setFloatUniform("uColorTop", topColor.red, topColor.green, topColor.blue, topColor.alpha)
    shader.setFloatUniform("uColorBottom", bottomColor.red, bottomColor.green, bottomColor.blue, bottomColor.alpha)
    shader.setFloatUniform("uParticles", sim.packedParticles)
}

/**
 * Zero-allocation Canvas fallback for API < 33 or JVM test environments, driven by the exact
 * same 64-particle 2D Position-Based Fluids simulation [TiltFluidWaterSim].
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
    val blobR = (sim.metaballRadius * h * 0.66f).coerceIn(5.5f, max(w, h) * 0.42f)
    val haloColor = topColor.copy(alpha = 0.34f)
    val haloR = blobR * 1.15f
    val coreR = blobR * 0.72f

    // Pass 1: Soft cohesion envelope (solid translucent circles, zero Brush allocations)
    for (i in 0 until sim.particleCount) {
        drawCircle(
            color = haloColor,
            radius = haloR,
            center = Offset(sim.px[i] * scaleX, sim.py[i] * scaleY)
        )
    }

    // Pass 2: Crisp smaller liquid body cores
    for (i in 0 until sim.particleCount) {
        val depthT = sim.py[i].coerceIn(0f, 1f)
        val coreColor = lerp(topColor, bottomColor, depthT)
        drawCircle(
            color = coreColor.copy(alpha = 0.94f),
            radius = coreR,
            center = Offset(sim.px[i] * scaleX, sim.py[i] * scaleY)
        )
    }

    // Pass 3: Subtle specular highlights + charging bubbles
    val sheenColor = Color.White.copy(alpha = ((0.26f + sim.sloshEnergy * 0.22f).coerceAtMost(0.58f)) * 0.45f)
    val sheenR = blobR * 0.22f
    val sheenOffX = blobR * 0.16f
    val sheenOffY = blobR * 0.18f
    for (i in 0 until sim.particleCount step 3) {
        drawCircle(
            color = sheenColor,
            radius = sheenR,
            center = Offset(sim.px[i] * scaleX - sheenOffX, sim.py[i] * scaleY - sheenOffY)
        )
    }

    if (isCharging) {
        val gMag = sqrt(sim.gravityX * sim.gravityX + sim.gravityY * sim.gravityY).coerceAtLeast(0.01f)
        val upX = -sim.gravityX / gMag
        val upY = -sim.gravityY / gMag
        val bubbleR = (blobR * 0.15f).coerceIn(2f, 5f)
        for (b in 0..3) {
            val phase = ((sim.elapsedSec * (0.28f + b * 0.055f)) + b * 0.27f) % 1f
            val bx = w * (0.20f + b * 0.20f) + upX * (phase - 0.5f) * h * 0.6f + cos(sim.elapsedSec * 2.5f + b) * 3.5f
            val by = h * 0.55f + upY * (phase - 0.5f) * h * 0.65f
            drawCircle(
                color = Color.White.copy(alpha = 0.48f * (1f - phase)),
                radius = bubbleR,
                center = Offset(bx, by)
            )
        }
    }
}

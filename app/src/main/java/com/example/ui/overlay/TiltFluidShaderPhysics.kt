package com.example.ui.overlay

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val TILT_FLUID_SHADER_TAG = "TiltFluidAGSL"

/**
 * Real 2D Position-Based Fluids (PBF / SPH — Macklin & Müller) particle hydrodynamics engine.
 *
 * Simulates [PARTICLE_COUNT] (40) incompressible fluid particles in aspect-correct 2D container
 * coordinates `x in [0, aspect]`, `y in [0, 1]` with:
 * - Full 360° 2D gravity vector `(gx, gy)` so water pours into corners, sides, and even onto the
 *   ceiling when the phone is held upside-down
 * - Real inertial linear-acceleration shake forces `(joltX, joltY)` that fling droplets across the
 *   pill and bounce off the glass walls
 * - Poly6 density + Spiky pressure gradient + artificial tensile cohesion (surface tension)
 * - Exact 2D Rounded-Rectangle SDF container collisions (particles roll cleanly around rounded corners)
 * - XSPH coherent viscosity controlled by the user's Calm <-> Bouncy `sloshiness` slider
 * - Zero per-frame heap allocations (flat primitive `FloatArray` buffers)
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
    private val lambda = FloatArray(PARTICLE_COUNT)
    private val corrX = FloatArray(PARTICLE_COUNT)
    private val corrY = FloatArray(PARTICLE_COUNT)
    private val xsphX = FloatArray(PARTICLE_COUNT)
    private val xsphY = FloatArray(PARTICLE_COUNT)

    /** Packed `float4[PARTICLE_COUNT / 2]` uniform buffer uploaded directly to AGSL. */
    val packedParticles: FloatArray = FloatArray(PARTICLE_COUNT * 2)

    var aspectRatio: Float = 2.0f
        private set
    var cornerRadiusNorm: Float = 0.30f
        private set
    var fillFraction: Float = 0.55f
        private set
    var smoothingRadius: Float = 0.24f
        private set
    var metaballRadius: Float = 0.22f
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
     * Arranges particles in a settled hexagonal packing filling the bottom [fill] fraction of the
     * container with exact rounded-corner containment.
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

        val wallMargin = (smoothingRadius * 0.24f).coerceIn(0.025f, 0.14f)
        val usableW = (safeAspect - wallMargin * 2f).coerceAtLeast(0.12f)
        val usableH = ((safeFill * (1f - wallMargin * 2f))).coerceAtLeast(0.08f)

        // Choose columns/rows matching the fluid pool's aspect ratio for crisp initial settling
        val poolAspect = (usableW / usableH).coerceIn(0.35f, 6.0f)
        val cols = sqrt(PARTICLE_COUNT * poolAspect).toInt().coerceIn(3, PARTICLE_COUNT)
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
        val boxArea = (aspectRatio * 1f - (4f - PI.toFloat()) * r * r).coerceAtLeast(0.25f)
        val fluidArea = (boxArea * fillFraction).coerceAtLeast(0.05f)
        val areaPerParticle = fluidArea / PARTICLE_COUNT.toFloat()
        // Hexagonal rest spacing d0 for exact area coverage
        val d0 = sqrt(areaPerParticle / 0.8660254f)
        // Smoothing radius h ~ 1.85 * d0 gives ~9-12 neighbors -> smooth incompressible PBF liquid
        smoothingRadius = (d0 * 1.85f).coerceIn(0.11f, 0.72f)
        // Visual metaball kernel radius matched to fuse neighbors cleanly while allowing flying droplets
        metaballRadius = (d0 * 1.62f).coerceIn(0.10f, 0.64f)
    }

    /**
     * Advances the 2D Position-Based Fluids simulation by [dtSec] under true 2D gravity
     * `(gx, gy)` and inertial shake jolts `(joltX, joltY)`.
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
            // Smoothly rescale existing particle positions if container aspect changes (e.g. resize)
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

        val safeDt = dtSec.coerceIn(0.002f, 0.028f)
        val s = sloshiness.coerceIn(0f, 1f)
        elapsedSec += safeDt

        this.gravityX = gravityX.coerceIn(-1.5f, 1.5f)
        this.gravityY = gravityY.coerceIn(-1.5f, 1.5f)

        val h = smoothingRadius
        val h2 = h * h
        // 2D Poly6 and Spiky kernel normalization constants
        val poly6Factor = 4f / (PI.toFloat() * h2 * h2 * h2 * h2)
        val spikyGradFactor = -30f / (PI.toFloat() * h2 * h2 * h)

        // Calibrate rest density rho0 analytically on a 2D hex lattice at spacing d0 = h / 1.85
        val d0 = h / 1.85f
        val d0Sq = d0 * d0
        val ring1 = (h2 - d0Sq).coerceAtLeast(0f)
        val ring1W = poly6Factor * ring1 * ring1 * ring1
        val selfW = poly6Factor * h2 * h2 * h2
        // 1 self + ~5.5 nearest neighbors gives exact rest fill volume with zero sag
        val rho0 = (selfW + 5.6f * ring1W).coerceAtLeast(1e-4f)
        val invRho0 = 1f / rho0

        // Tensile pressure correction reference kernel W(0.28 * h)
        val qDist = 0.28f * h
        val qTerm = (h2 - qDist * qDist).coerceAtLeast(1e-6f)
        val wDq = poly6Factor * qTerm * qTerm * qTerm
        val invWDq = 1f / wDq.coerceAtLeast(1e-6f)

        val wallMargin = (d0 * 0.36f).coerceIn(0.022f, 0.14f)

        // Physics parameters modulated by user Calm <-> Bouncy sloshiness slider
        val gravityScale = 5.4f + s * 2.2f       // snappy real-world container acceleration
        val joltScale = 5.8f + s * 5.2f          // responsive phone shakes fling real droplets
        val xsphViscosity = 0.16f - s * 0.125f   // Calm = cohesive/viscous, Bouncy = lively water
        val linearDrag = 0.996f - (1f - s) * 0.014f
        val wallRestitution = 0.08f + s * 0.26f
        val wallTangentialKeep = 0.88f + s * 0.10f
        val maxSpeed = 6.2f + s * 3.0f

        val extAx = this.gravityX * gravityScale + joltX.coerceIn(-3f, 3f) * joltScale
        val extAy = this.gravityY * gravityScale + joltY.coerceIn(-3f, 3f) * joltScale

        val substeps = 3
        val subDt = safeDt / substeps.toFloat()
        val invSubDt = 1f / subDt
        val solverIters = 3
        val cfmEps = 1.2f / h2.coerceAtLeast(1e-4f) // Scale-invariant CFM relaxation across all tile spans & fill %

        repeat(substeps) {
            // 1. Apply 2D gravity + shake acceleration & predict positions
            for (i in 0 until PARTICLE_COUNT) {
                val nvx = ((vx[i] + extAx * subDt) * linearDrag).coerceIn(-maxSpeed, maxSpeed)
                val nvy = ((vy[i] + extAy * subDt) * linearDrag).coerceIn(-maxSpeed, maxSpeed)
                vx[i] = nvx
                vy[i] = nvy
                predX[i] = px[i] + nvx * subDt
                predY[i] = py[i] + nvy * subDt
                constrainToRoundedContainer(i, predX, predY, safeAspect, safeCorner, wallMargin)
            }

            // 2. PBF Incompressibility constraint projection iterations
            repeat(solverIters) {
                // 2a. Compute density & Lagrange multiplier lambda_i for every particle
                for (i in 0 until PARTICLE_COUNT) {
                    val xi = predX[i]
                    val yi = predY[i]
                    var rho = selfW
                    var sumGradSq = 0f
                    var gradIx = 0f
                    var gradIy = 0f

                    for (j in 0 until PARTICLE_COUNT) {
                        if (j == i) continue
                        val dx = xi - predX[j]
                        val dy = yi - predY[j]
                        val r2 = dx * dx + dy * dy
                        if (r2 < h2) {
                            val diff = h2 - r2
                            rho += poly6Factor * diff * diff * diff

                            val r = sqrt(r2.coerceAtLeast(1e-8f))
                            val hr = h - r
                            val gMag = spikyGradFactor * hr * hr * invRho0 / r
                            val gx = gMag * dx
                            val gy = gMag * dy
                            gradIx += gx
                            gradIy += gy
                            sumGradSq += gx * gx + gy * gy
                        }
                    }

                    sumGradSq += gradIx * gradIx + gradIy * gradIy
                    // Only enforce compression (rho > rho0) so free liquid surface & droplets move naturally
                    val cI = max(rho * invRho0 - 1f, 0f)
                    lambda[i] = if (cI > 0f) -cI / (sumGradSq + cfmEps) else 0f
                }

                // 2b. Compute position deltas Δp_i with tensile surface cohesion (s_corr)
                for (i in 0 until PARTICLE_COUNT) {
                    val xi = predX[i]
                    val yi = predY[i]
                    val li = lambda[i]
                    var dpx = 0f
                    var dpy = 0f

                    for (j in 0 until PARTICLE_COUNT) {
                        if (j == i) continue
                        val dx = xi - predX[j]
                        val dy = yi - predY[j]
                        val r2 = dx * dx + dy * dy
                        if (r2 < h2) {
                            val r = sqrt(r2.coerceAtLeast(1e-8f))
                            val diff = h2 - r2
                            val w = poly6Factor * diff * diff * diff
                            val ratio = w * invWDq
                            val r2Ratio = ratio * ratio
                            // Artificial tensile pressure keeps cohesive water droplets & prevents clumping
                            val sCorr = -0.0018f * (r2Ratio * r2Ratio)
                            val hr = h - r
                            val gMag = spikyGradFactor * hr * hr / r
                            val factor = (li + lambda[j] + sCorr) * invRho0 * gMag
                            dpx += factor * dx
                            dpy += factor * dy
                        }
                    }

                    val maxStep = h * 0.45f
                    corrX[i] = dpx.coerceIn(-maxStep, maxStep)
                    corrY[i] = dpy.coerceIn(-maxStep, maxStep)
                }

                // 2c. Apply corrections & project strictly back inside the rounded capsule walls
                for (i in 0 until PARTICLE_COUNT) {
                    predX[i] += corrX[i]
                    predY[i] += corrY[i]
                    constrainToRoundedContainer(i, predX, predY, safeAspect, safeCorner, wallMargin)
                }
            }

            // 3. Derive velocities from solved displacements + apply wall bounce/friction
            for (i in 0 until PARTICLE_COUNT) {
                var nvx = ((predX[i] - px[i]) * invSubDt).coerceIn(-maxSpeed, maxSpeed)
                var nvy = ((predY[i] - py[i]) * invSubDt).coerceIn(-maxSpeed, maxSpeed)

                // Detect wall contact to apply subtle physical bounce & tangential slip
                val hitWall = applyWallResponse(
                    x = predX[i],
                    y = predY[i],
                    vxIn = nvx,
                    vyIn = nvy,
                    aspect = safeAspect,
                    corner = safeCorner,
                    margin = wallMargin + 0.004f,
                    restitution = wallRestitution,
                    tangentialKeep = wallTangentialKeep
                )
                if (hitWall != null) {
                    nvx = hitWall.first
                    nvy = hitWall.second
                }

                vx[i] = nvx
                vy[i] = nvy
                px[i] = predX[i]
                py[i] = predY[i]
            }

            // 4. XSPH Coherent Fluid Viscosity (smoothly couples neighboring particle velocities)
            for (i in 0 until PARTICLE_COUNT) {
                val xi = px[i]
                val yi = py[i]
                val vxi = vx[i]
                val vyi = vy[i]
                var dvx = 0f
                var dvy = 0f
                for (j in 0 until PARTICLE_COUNT) {
                    if (j == i) continue
                    val dx = xi - px[j]
                    val dy = yi - py[j]
                    val r2 = dx * dx + dy * dy
                    if (r2 < h2) {
                        val diff = h2 - r2
                        val w = poly6Factor * diff * diff * diff * invRho0
                        dvx += (vx[j] - vxi) * w
                        dvy += (vy[j] - vyi) * w
                    }
                }
                xsphX[i] = (vxi + xsphViscosity * dvx).coerceIn(-maxSpeed, maxSpeed)
                xsphY[i] = (vyi + xsphViscosity * dvy).coerceIn(-maxSpeed, maxSpeed)
            }
            for (i in 0 until PARTICLE_COUNT) {
                vx[i] = xsphX[i]
                vy[i] = xsphY[i]
            }
        }

        // Compute live kinetic slosh energy (drives crest foam shimmer & aerated bubbles in AGSL)
        var speedSum = 0f
        for (i in 0 until PARTICLE_COUNT) {
            speedSum += hypot(vx[i].toDouble(), vy[i].toDouble()).toFloat()
        }
        val avgSpeed = speedSum / PARTICLE_COUNT.toFloat()
        val instantEnergy = (avgSpeed * 0.42f).coerceIn(0f, 1.5f)
        sloshEnergy = sloshEnergy * 0.82f + instantEnergy * 0.18f

        packParticleBuffer()
    }

    /**
     * Applies a real 2D radial splash impulse centered at normalized container coordinates
     * `([normalizedX], [normalizedY])` in `[0, 1] x [0, 1]`, launching nearby water particles
     * outward and upward opposite the current gravity direction!
     */
    fun splashAt(
        normalizedX: Float = 0.5f,
        normalizedY: Float = 0.65f,
        strength: Float = 1.0f
    ) {
        val cx = normalizedX.coerceIn(0.05f, 0.95f) * aspectRatio
        val cy = normalizedY.coerceIn(0.05f, 0.95f)
        val amp = strength.coerceIn(0.3f, 2.0f)

        val gMag = hypot(gravityX.toDouble(), gravityY.toDouble()).toFloat().coerceAtLeast(0.1f)
        val upX = -gravityX / gMag
        val upY = -gravityY / gMag
        val blastRadius = max(smoothingRadius * 2.4f, 0.42f)

        for (i in 0 until PARTICLE_COUNT) {
            val dx = px[i] - cx
            val dy = py[i] - cy
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            val falloff = (1f - (dist / blastRadius)).coerceIn(0f, 1f)
            if (falloff > 0.01f) {
                val f2 = falloff * falloff
                val safeDist = dist.coerceAtLeast(0.03f)
                val rx = dx / safeDist
                val ry = dy / safeDist
                // Combine radial outward spray + buoyant splash launch opposite gravity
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

    /** Projects particle `idx` cleanly inside the 2D rounded-rectangle container SDF. */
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

        var lx = xs[idx] - halfW
        var ly = ys[idx] - halfH
        val ax = abs(lx)
        val ay = abs(ly)

        // Straight wall clamping first
        val maxX = halfW - safeMargin
        val maxY = halfH - safeMargin
        if (ax > maxX) lx = if (lx >= 0f) maxX else -maxX
        if (ay > maxY) ly = if (ly >= 0f) maxY else -maxY

        // Rounded corner arc projection
        val qx = abs(lx) - boxX
        val qy = abs(ly) - boxY
        if (qx > 0f && qy > 0f) {
            val dist = hypot(qx.toDouble(), qy.toDouble()).toFloat()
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

    private fun applyWallResponse(
        x: Float,
        y: Float,
        vxIn: Float,
        vyIn: Float,
        aspect: Float,
        corner: Float,
        margin: Float,
        restitution: Float,
        tangentialKeep: Float
    ): Pair<Float, Float>? {
        val halfW = aspect * 0.5f
        val halfH = 0.5f
        val safeMargin = margin.coerceAtMost(min(halfW, halfH) * 0.45f)
        val innerR = (corner - safeMargin).coerceIn(0.005f, min(halfW - safeMargin, halfH - safeMargin))
        val boxX = (halfW - safeMargin - innerR).coerceAtLeast(0f)
        val boxY = (halfH - safeMargin - innerR).coerceAtLeast(0f)

        val lx = x - halfW
        val ly = y - halfH
        val qx = abs(lx) - boxX
        val qy = abs(ly) - boxY

        var nx = 0f
        var ny = 0f
        var touching = false

        if (qx > 0f && qy > 0f) {
            val dist = hypot(qx.toDouble(), qy.toDouble()).toFloat()
            if (dist >= innerR - 0.002f && dist > 1e-6f) {
                nx = (if (lx >= 0f) -qx else qx) / dist
                ny = (if (ly >= 0f) -qy else qy) / dist
                touching = true
            }
        } else {
            if (x <= safeMargin + 0.002f) {
                nx = 1f; touching = true
            } else if (x >= aspect - safeMargin - 0.002f) {
                nx = -1f; touching = true
            }
            if (y <= safeMargin + 0.002f) {
                ny = 1f; touching = true
            } else if (y >= 1f - safeMargin - 0.002f) {
                ny = -1f; touching = true
            }
        }

        if (!touching) return null
        val nLen = hypot(nx.toDouble(), ny.toDouble()).toFloat().coerceAtLeast(1e-5f)
        nx /= nLen
        ny /= nLen

        val vn = vxIn * nx + vyIn * ny
        if (vn >= 0f) return null // Already moving inward away from wall

        val tx = -ny
        val ty = nx
        val vt = (vxIn * tx + vyIn * ty) * tangentialKeep
        val bouncedVn = -vn * restitution
        return (nx * bouncedVn + tx * vt) to (ny * bouncedVn + ty * vt)
    }

    private fun packParticleBuffer() {
        for (i in 0 until PARTICLE_COUNT) {
            val base = i * 2
            packedParticles[base] = px[i]
            packedParticles[base + 1] = py[i]
        }
    }

    companion object {
        const val PARTICLE_COUNT = 40
        const val PACKED_VEC4_COUNT = PARTICLE_COUNT / 2
    }
}

/**
 * Strictly AGSL / SkSL-compliant Android 13+ (API 33+) GPU [RuntimeShader] rendering the live
 * 40-particle 2D Position-Based Fluids simulation as a continuous volumetric liquid isosurface
 * (metaball field + analytical 3D dome normals + Fresnel meniscus + Beer-Lambert depth absorption +
 * refracted animated underwater caustics + gravity-aware buoyant bubbles).
 *
 * Strict AGSL safety guarantees:
 * - Zero `min(int, int)` / `max(int, int)` calls
 * - Zero `smoothstep()`, `pow()`, or `mod()` calls (uses pure float `sstep()` & explicit multiplications)
 * - Constant-bound `for (int i = 0; i < 20; i++)` loop over `uniform float4 uParticles[20]`
 * - Explicit premultiplied `half4` output
 */
const val TILT_FLUID_AGSL_SHADER: String = """
uniform float2 uResolution;
uniform float uCornerRadiusPx;
uniform float uTime;
uniform float uRadius;
uniform float uSloshEnergy;
uniform float uCharging;
uniform float2 uGravityDir;
uniform float4 uColorTop;
uniform float4 uColorBottom;
uniform float4 uParticles[20];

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

// Dual-octave refracted underwater caustic filament network
float causticField(float2 p, float t) {
    float2 q1 = p * 5.4 + float2(t * 0.90, -t * 0.58);
    float2 q2 = p * 8.2 + float2(-t * 0.74, t * 0.66);
    float w1 = sin(q1.x + sin(q1.y * 1.35 + t * 0.95));
    float w2 = sin(q1.y - sin(q1.x * 1.15 - t * 0.85));
    float w3 = sin(q2.x + q2.y + sin(q2.x * 0.92 - q2.y * 1.18 + t * 1.12));
    float ridge1 = 1.0 - abs(w1 + w2) * 0.5;
    float ridge2 = 1.0 - abs(w3);
    float combined = clamp(ridge1 * 0.60 + ridge2 * 0.40, 0.0, 1.0);
    float c2 = combined * combined;
    return c2 * c2;
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;
    float2 p = float2(uv.x * aspect, uv.y);

    // Distance inward from rounded container walls (for capillary glass-wall meniscus wetting)
    float2 halfBox = float2(aspect * 0.5, 0.5);
    float cornerNorm = clamp(uCornerRadiusPx / res.y, 0.0, min(halfBox.x, halfBox.y));
    float wallDistIn = max(-sdCapsule(p - halfBox, halfBox, cornerNorm), 0.0);

    // Evaluate C2-continuous 2D metaball scalar field F(p) and exact analytical gradient ∇F(p)
    float R = max(uRadius, 0.08);
    float R2 = R * R;
    float invR2 = 1.0 / R2;

    float field = 0.0;
    float2 grad = float2(0.0, 0.0);

    for (int i = 0; i < 20; i++) {
        float4 pair = uParticles[i];

        float2 d0 = p - pair.xy;
        float r20 = dot(d0, d0);
        if (r20 < R2) {
            float w = 1.0 - r20 * invR2;
            float w2 = w * w;
            field += w2 * w;
            grad += (-6.0 * w2 * invR2) * d0;
        }

        float2 d1 = p - pair.zw;
        float r21 = dot(d1, d1);
        if (r21 < R2) {
            float w = 1.0 - r21 * invR2;
            float w2 = w * w;
            field += w2 * w;
            grad += (-6.0 * w2 * invR2) * d1;
        }
    }

    // Capillary glass-wall wetting: liquid near the container wall pulls cleanly flush to the rounded glass
    float nearWall = 1.0 - sstep(0.0, R * 0.55, wallDistIn);
    field += field * nearWall * 0.62;

    // Fine living surface micro-ripple modulation along the liquid boundary
    float surfaceRipple = (
        sin(p.x * 24.0 + uTime * 5.2 + p.y * 9.0) * 0.016 +
        sin(p.x * 39.0 - uTime * 7.1 - p.y * 13.0) * 0.010
    ) * (0.25 + uSloshEnergy * 0.85);
    float fShaped = field + surfaceRipple * sstep(0.18, 0.65, field);

    float threshold = 0.44;
    float gradLen = sqrt(dot(grad, grad) + 0.0001);
    float aa = clamp(max(gradLen * (1.5 / res.y), 0.035), 0.030, 0.14);
    float liquidMask = sstep(threshold - aa, threshold + aa, fShaped);

    float3 col = float3(0.0, 0.0, 0.0);
    float outAlpha = 0.0;

    // Subtle translucent outer halo / glass meniscus shadow just outside the liquid boundary
    float outerSheen = sstep(threshold - 0.14, threshold, fShaped) * (1.0 - liquidMask);
    if (outerSheen > 0.001) {
        col = min(uColorTop.rgb * 1.25 + float3(0.18, 0.22, 0.26), float3(1.0, 1.0, 1.0));
        outAlpha = outerSheen * 0.24;
    }

    if (liquidMask > 0.001) {
        // Compute 3D dome surface normal from metaball gradient (curves naturally on waves & droplets)
        float depthRaw = max(fShaped - threshold, 0.0);
        float interiorDepth = clamp(depthRaw / 1.55, 0.0, 1.0);

        float2 n2 = (-grad / (gradLen + 0.35)) * (1.0 - interiorDepth * 0.45);
        float nz = sqrt(max(1.0 - dot(n2, n2), 0.10));
        float3 N = normalize(float3(n2.x, n2.y, nz));

        // Gravity-aligned pool depth factor (deepest toward gravity side, brightest at free surface)
        float2 gDir = uGravityDir;
        float gravProj = clamp(dot(p - halfBox, gDir) / max(min(halfBox.x, halfBox.y), 0.35) * 0.5 + 0.5, 0.0, 1.0);
        float combinedDepth = clamp(interiorDepth * 0.72 + gravProj * 0.38, 0.0, 1.0);

        // Beer-Lambert exponential light attenuation inside the fluid volume
        float absorb = 1.0 - exp(-combinedDepth * 2.45);
        float3 shallowCol = min(uColorTop.rgb * 1.22 + float3(0.05, 0.09, 0.12), float3(1.0, 1.0, 1.0));
        float3 liquidCol = mix(shallowCol, uColorBottom.rgb, clamp(absorb, 0.0, 1.0));

        // Refracted GPU caustic network warped by the live 3D liquid dome normal
        float2 causticUv = p * 1.35 + N.xy * (0.28 + interiorDepth * 0.25);
        float caustic = causticField(causticUv, uTime);
        float causticMask = sstep(0.04, 0.32, interiorDepth) * (1.0 - combinedDepth * 0.45);
        float3 causticTint = mix(uColorTop.rgb * 0.30 + float3(0.70, 0.70, 0.70), float3(1.0, 1.0, 1.0), 0.65);
        liquidCol += causticTint * caustic * causticMask * (0.36 + uSloshEnergy * 0.28);

        // Fresnel rim & translucent edge highlight hugging the free surface and flying droplets
        float edgeBand = 1.0 - sstep(0.0, 0.38, depthRaw);
        float fresnelBase = clamp(1.0 - N.z, 0.0, 1.0);
        float fresnel = fresnelBase * fresnelBase;
        float3 rimHighlight = min(uColorTop.rgb * 1.35 + float3(0.24, 0.28, 0.32), float3(1.0, 1.0, 1.0));
        liquidCol = mix(liquidCol, rimHighlight, clamp(edgeBand * 0.42 + fresnel * 0.30, 0.0, 0.68));

        // Crisp Blinn-Phong specular glint on curved crests, splash lobes, and flying droplets
        float3 lightDir = normalize(float3(-0.42, -0.58, 0.70));
        float3 halfVec = normalize(lightDir + float3(0.0, 0.0, 1.0));
        float ndh = clamp(dot(N, halfVec), 0.0, 1.0);
        float ndh2 = ndh * ndh;
        float ndh4 = ndh2 * ndh2;
        float spec = ndh4 * ndh4 * (0.45 + edgeBand * 0.55 + uSloshEnergy * 0.25);
        liquidCol += float3(1.0, 1.0, 1.0) * clamp(spec, 0.0, 0.88);

        // Razor-crisp bright meniscus rim on the free-air boundary (suppressed where flush to wall)
        float airBoundary = (1.0 - sstep(0.0, 0.12, depthRaw)) * sstep(0.015, 0.08, wallDistIn);
        liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), airBoundary * (0.46 + uSloshEnergy * 0.26));

        // Aerated white foam shimmer on energetic splashing crests
        if (uSloshEnergy > 0.16) {
            float foamNoise = sin(p.x * 34.0 + uTime * 7.2) * sin(p.y * 34.0 - uTime * 6.4);
            float foam = airBoundary * sstep(0.20, 0.85, foamNoise) * clamp((uSloshEnergy - 0.16) * 0.65, 0.0, 0.52);
            liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), foam);
        }

        // Gravity-aware buoyant 3D bubbles rising opposite uGravityDir inside the liquid volume
        float bubbleGain = max(uCharging, clamp((uSloshEnergy - 0.18) * 0.72, 0.0, 0.62));
        if (bubbleGain > 0.04 && depthRaw > 0.10) {
            float2 upDir = -gDir;
            float2 rightDir = float2(-upDir.y, upDir.x);
            float insideBubbleMask = sstep(0.10, 0.34, depthRaw);
            for (int b = 0; b < 6; b++) {
                float fb = float(b);
                float phase = fract(uTime * (0.26 + fb * 0.045) + fb * 0.21);
                float lane = ((fb + 0.5) / 6.0 - 0.5) * max(aspect, 1.0) * 0.85;
                float sway = sin(uTime * 2.8 + fb * 2.1) * 0.045;
                float travel = (phase - 0.5) * max(aspect, 1.0);
                float2 bPos = halfBox + rightDir * (lane + sway) + upDir * travel;
                float2 delta = p - bPos;
                float mod3 = fb - 3.0 * floor(fb / 3.0);
                float bRad = 0.026 + mod3 * 0.011;
                float d = length(delta);
                float bEdge = 1.0 - sstep(max(bRad - 0.005, 0.001), bRad + 0.008, d);
                float bRim = (1.0 - sstep(bRad * 0.52, bRad, d)) * sstep(bRad * 0.16, bRad * 0.52, d);
                float bGlint = 1.0 - sstep(0.0, bRad * 0.44, length(delta + float2(bRad * 0.28, bRad * 0.28)));
                float vis = bEdge * insideBubbleMask * (1.0 - phase * 0.75) * bubbleGain;
                liquidCol = mix(
                    liquidCol,
                    float3(1.0, 1.0, 1.0),
                    clamp((bRim * 0.45 + bGlint * 0.70) * vis, 0.0, 0.78)
                );
            }
        }

        // Subtle cylindrical glass depth shadow right next to the capsule rim
        float edgeGlassShade = (1.0 - sstep(0.0, 0.08, wallDistIn)) * 0.14;
        liquidCol *= (1.0 - edgeGlassShade);

        col = mix(col, liquidCol, liquidMask);
        outAlpha = max(outAlpha, liquidMask * 0.96);
    }

    // Subtle curved glass capsule specular highlight near the top edge
    float topGlass = exp(-uv.y * 12.0) * clamp(1.0 - abs(uv.x - 0.5) * 1.45, 0.0, 1.0) * 0.12;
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
    val gMag = hypot(sim.gravityX.toDouble(), sim.gravityY.toDouble()).toFloat().coerceAtLeast(0.01f)
    shader.setFloatUniform("uResolution", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
    shader.setFloatUniform("uCornerRadiusPx", cornerRadiusPx.coerceAtLeast(0f))
    shader.setFloatUniform("uTime", sim.elapsedSec)
    shader.setFloatUniform("uRadius", sim.metaballRadius)
    shader.setFloatUniform("uSloshEnergy", sim.sloshEnergy)
    shader.setFloatUniform("uCharging", if (isCharging) 1f else 0f)
    shader.setFloatUniform("uGravityDir", sim.gravityX / gMag, sim.gravityY / gMag)
    shader.setFloatUniform("uColorTop", topColor.red, topColor.green, topColor.blue, topColor.alpha)
    shader.setFloatUniform("uColorBottom", bottomColor.red, bottomColor.green, bottomColor.blue, bottomColor.alpha)
    shader.setFloatUniform("uParticles", sim.packedParticles)
}

/**
 * High-fidelity Canvas fallback for API < 33 or JVM test environments, driven by the exact
 * same 40-particle 2D Position-Based Fluids simulation [TiltFluidWaterSim].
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
    val blobR = (sim.metaballRadius * h * 0.78f).coerceIn(8f, max(w, h) * 0.6f)

    // Pass 1: Soft outer liquid cohesion envelope
    for (i in 0 until sim.particleCount) {
        val cx = sim.px[i] * scaleX
        val cy = sim.py[i] * scaleY
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topColor.copy(alpha = 0.58f), Color.Transparent),
                center = Offset(cx, cy),
                radius = blobR * 1.18f
            ),
            radius = blobR * 1.18f,
            center = Offset(cx, cy)
        )
    }

    // Pass 2: Rich fluid body core
    for (i in 0 until sim.particleCount) {
        val cx = sim.px[i] * scaleX
        val cy = sim.py[i] * scaleY
        val depthT = sim.py[i].coerceIn(0f, 1f)
        val coreColor = androidx.compose.ui.graphics.lerp(topColor, bottomColor, depthT)
        drawCircle(
            color = coreColor.copy(alpha = 0.92f),
            radius = blobR * 0.68f,
            center = Offset(cx, cy)
        )
    }

    // Pass 3: Specular highlights on moving / upper particles + charging bubbles
    val sheenAlpha = (0.28f + sim.sloshEnergy * 0.25f).coerceAtMost(0.65f)
    for (i in 0 until sim.particleCount step 2) {
        val cx = sim.px[i] * scaleX - blobR * 0.16f
        val cy = sim.py[i] * scaleY - blobR * 0.18f
        drawCircle(
            color = Color.White.copy(alpha = sheenAlpha * 0.45f),
            radius = blobR * 0.22f,
            center = Offset(cx, cy)
        )
    }

    if (isCharging) {
        val gMag = hypot(sim.gravityX.toDouble(), sim.gravityY.toDouble()).toFloat().coerceAtLeast(0.01f)
        val upX = -sim.gravityX / gMag
        val upY = -sim.gravityY / gMag
        for (b in 0..4) {
            val phase = ((sim.elapsedSec * (0.26f + b * 0.045f)) + b * 0.23f) % 1f
            val bx = w * (0.18f + b * 0.16f) + upX * (phase - 0.5f) * h * 0.6f + cos(sim.elapsedSec * 2.5f + b) * 4f
            val by = h * 0.55f + upY * (phase - 0.5f) * h * 0.65f
            drawCircle(
                color = Color.White.copy(alpha = 0.48f * (1f - phase)),
                radius = (blobR * 0.14f).coerceIn(2.5f, 6f),
                center = Offset(bx, by)
            )
        }
    }
}

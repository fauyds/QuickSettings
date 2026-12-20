package com.example.ui.overlay

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

/**
 * Real coupled 1D shallow-water heightfield simulation with reflective container walls,
 * volume conservation, inertial tilt/jolt slosh forcing, and traveling tap-splash waves.
 *
 * Feeds 16 live height samples directly into the AGSL [RuntimeShader] (and the API < 33 fallback).
 */
class TiltFluidWaterSim {
    val columnCount: Int = COLUMN_COUNT

    /** Surface vertical displacement in normalized tile height units (-0.35..+0.35, + = downward). */
    val heights: FloatArray = FloatArray(COLUMN_COUNT)
    private val velocities: FloatArray = FloatArray(COLUMN_COUNT)
    private val nextHeights: FloatArray = FloatArray(COLUMN_COUNT)

    /** Dynamic effective gravity angle (radians) driven by tilt + inertial jolt. */
    var tiltAngleRad: Float = 0f
        private set
    var tiltAngularVel: Float = 0f
        private set
    var sloshEnergy: Float = 0f
        private set
    var elapsedSec: Float = 0f
        private set

    private var prevTiltX: Float = 0f

    /**
     * Advances the shallow-water wave equation by [dtSec] using 2 substeps for unconditional stability.
     *
     * @param dtSec Frame delta in seconds.
     * @param targetTiltX Normalized horizontal device tilt in [-1f, 1f].
     * @param joltX High-pass lateral acceleration impulse in [-2.5f, 2.5f].
     * @param sloshiness User feel slider: `0f` = Calm (viscous), `1f` = Bouncy (lively waves).
     */
    fun step(
        dtSec: Float,
        targetTiltX: Float,
        joltX: Float = 0f,
        sloshiness: Float = 0.52f
    ) {
        val safeDt = dtSec.coerceIn(0.002f, 0.032f)
        val s = sloshiness.coerceIn(0f, 1f)
        elapsedSec += safeDt

        // Compute lateral tilt-rate jolt even when hardware linear acceleration is absent
        val tiltRate = ((targetTiltX - prevTiltX) / safeDt).coerceIn(-6f, 6f)
        prevTiltX = targetTiltX

        // Two integration substeps keep wave propagation crisp and rock-stable at 60-120Hz
        val substeps = 2
        val subDt = safeDt / substeps

        // Physical parameters tuned by sloshiness (Calm <-> Bouncy)
        val tiltStiffness = 18f + s * 28f
        val tiltDamping = 6.8f - s * 4.4f
        val waveSpeedSq = 120f + s * 220f       // c^2 in 1D wave equation (columns^2 / s^2)
        val restoringK = 14f + s * 16f          // gravity restoring force back to tilted plane
        val waveDamping = 4.6f - s * 3.15f      // viscous fluid damping
        val lateralForcing = (joltX * 0.42f + tiltRate * 0.14f) * (0.45f + s * 0.85f)

        val targetAngle = (targetTiltX * 0.72f).coerceIn(-0.78f, 0.78f)

        repeat(substeps) {
            // 1. Inertial spring-pendulum update for bulk fluid tilt angle
            val angleAccel = (targetAngle - tiltAngleRad) * tiltStiffness -
                tiltAngularVel * tiltDamping +
                lateralForcing * 3.4f
            tiltAngularVel = (tiltAngularVel + angleAccel * subDt).coerceIn(-8f, 8f)
            tiltAngleRad = (tiltAngleRad + tiltAngularVel * subDt).coerceIn(-0.92f, 0.92f)

            // 2. Coupled 1D shallow-water wave equation across N columns with reflective walls
            //    dh/dt = v
            //    dv/dt = c^2 * (h[i-1] - 2*h[i] + h[i+1]) - k*h[i] - gamma*v[i] + inertialSlopeForce(i)
            val wallShear = (tiltAngularVel * (0.045f + s * 0.075f) + lateralForcing * 0.055f)
            for (i in 0 until COLUMN_COUNT) {
                val left = if (i == 0) heights[0] else heights[i - 1]
                val right = if (i == COLUMN_COUNT - 1) heights[COLUMN_COUNT - 1] else heights[i + 1]
                val laplacian = (left + right - 2f * heights[i])

                // Normalized horizontal coordinate u in [-1, +1]
                val u = (i.toFloat() / (COLUMN_COUNT - 1).toFloat()) * 2f - 1f
                val drive = u * wallShear * (1f + 0.35f * abs(u))

                val accel = waveSpeedSq * laplacian -
                    restoringK * heights[i] -
                    waveDamping * velocities[i] +
                    drive

                val nextV = (velocities[i] + accel * subDt).coerceIn(-2.8f, 2.8f)
                velocities[i] = nextV
                nextHeights[i] = (heights[i] + nextV * subDt).coerceIn(-0.34f, 0.34f)
            }

            // 3. Enforce strict volume conservation so mean liquid level stays exact
            var mean = 0f
            for (i in 0 until COLUMN_COUNT) {
                mean += nextHeights[i]
            }
            mean /= COLUMN_COUNT.toFloat()
            for (i in 0 until COLUMN_COUNT) {
                heights[i] = (nextHeights[i] - mean).coerceIn(-0.34f, 0.34f)
            }
        }

        // Compute total kinetic wave energy for crest specular foam shimmer
        var energySum = 0f
        for (i in 0 until COLUMN_COUNT) {
            energySum += abs(velocities[i]) + abs(heights[i]) * 2.2f
        }
        val instantEnergy = (energySum / COLUMN_COUNT.toFloat() + abs(tiltAngularVel) * 0.25f)
            .coerceIn(0f, 1.5f)
        sloshEnergy = sloshEnergy * 0.85f + instantEnergy * 0.15f
    }

    /**
     * Applies a realistic localized Gaussian splash downward impulse at normalized horizontal
     * position [normalizedX] in `[0f, 1f]`, launching twin waves that travel outward and
     * reflect off the pill walls.
     */
    fun splashAt(normalizedX: Float = 0.5f, strength: Float = 1.0f) {
        val center = normalizedX.coerceIn(0.08f, 0.92f)
        val amp = strength.coerceIn(0.25f, 1.8f)
        val sigma = 0.14f
        for (i in 0 until COLUMN_COUNT) {
            val x = i.toFloat() / (COLUMN_COUNT - 1).toFloat()
            val d = (x - center) / sigma
            val g = exp((-0.5f * d * d).toDouble()).toFloat()
            // Downward push in the splash trough + slight upward rim collar
            val rim = exp((-0.5f * ((abs(x - center) - 0.19f) / 0.10f).let { it * it }).toDouble()).toFloat()
            velocities[i] = (velocities[i] + (1.35f * g - 0.42f * rim) * amp).coerceIn(-2.8f, 2.8f)
            heights[i] = (heights[i] + (0.045f * g - 0.018f * rim) * amp).coerceIn(-0.34f, 0.34f)
        }
        // Small asymmetric angular kick so the bulk liquid also rocks slightly
        tiltAngularVel = (tiltAngularVel + (center - 0.5f) * 2.4f * amp).coerceIn(-8f, 8f)
        sloshEnergy = (sloshEnergy + 0.55f * amp).coerceAtMost(1.5f)
    }

    /** Smoothly samples the simulated wave heightfield + bulk tilt slope at `u` in `[0f, 1f]`. */
    fun sampleCombinedOffset(u: Float, aspectRatio: Float = 2f): Float {
        val clampedU = u.coerceIn(0f, 1f)
        val scaled = clampedU * (COLUMN_COUNT - 1)
        val i0 = scaled.toInt().coerceIn(0, COLUMN_COUNT - 1)
        val i1 = (i0 + 1).coerceIn(0, COLUMN_COUNT - 1)
        val frac = scaled - i0
        val waveH = heights[i0] * (1f - frac) + heights[i1] * frac
        val slope = tan(tiltAngleRad.toDouble()).toFloat().coerceIn(-1.25f, 1.25f)
        val tiltShift = slope * (clampedU - 0.5f) * (aspectRatio * 0.42f).coerceIn(0.32f, 1.05f)
        return (tiltShift + waveH).coerceIn(-0.46f, 0.46f)
    }

    companion object {
        const val COLUMN_COUNT = 16
    }
}

/**
 * Android 13+ (API 33+) AGSL [RuntimeShader] rendering physically simulated liquid driven by
 * the 16-column coupled wave-equation heightfield (`uHeight0..uHeight3`), with:
 * - Cubic-interpolated real fluid surface + glass wall meniscus curvature
 * - Analytical surface normal & Fresnel specular crest highlight
 * - Translucent parallax back-wave layer for 3D vessel depth
 * - Beer-Lambert depth color absorption + refracted underwater caustic ribbons
 * - Rising refracting charging bubbles & subtle curved glass capsule reflection
 */
const val TILT_FLUID_AGSL_SHADER: String = """
uniform float2 uResolution;
uniform float uFill;
uniform float uTime;
uniform float uTiltSlope;
uniform float uSloshEnergy;
uniform float uCharging;
uniform float4 uHeight0;
uniform float4 uHeight1;
uniform float4 uHeight2;
uniform float4 uHeight3;
uniform float4 uColorTop;
uniform float4 uColorBottom;
uniform float4 uBgColor;

float fetchColumn(int idx) {
    if (idx <= 0) return uHeight0.x;
    if (idx == 1) return uHeight0.y;
    if (idx == 2) return uHeight0.z;
    if (idx == 3) return uHeight0.w;
    if (idx == 4) return uHeight1.x;
    if (idx == 5) return uHeight1.y;
    if (idx == 6) return uHeight1.z;
    if (idx == 7) return uHeight1.w;
    if (idx == 8) return uHeight2.x;
    if (idx == 9) return uHeight2.y;
    if (idx == 10) return uHeight2.z;
    if (idx == 11) return uHeight2.w;
    if (idx == 12) return uHeight3.x;
    if (idx == 13) return uHeight3.y;
    if (idx == 14) return uHeight3.z;
    return uHeight3.w;
}

float sampleWave(float u) {
    float f = clamp(u, 0.0, 1.0) * 15.0;
    int i1 = int(floor(f));
    float t = fract(f);
    int i0 = max(i1 - 1, 0);
    int i2 = min(i1 + 1, 15);
    int i3 = min(i1 + 2, 15);

    float p0 = fetchColumn(i0);
    float p1 = fetchColumn(i1);
    float p2 = fetchColumn(i2);
    float p3 = fetchColumn(i3);

    // Catmull-Rom cubic interpolation for silky-smooth physical wave curves
    float t2 = t * t;
    float t3 = t2 * t;
    return 0.5 * (
        (2.0 * p1) +
        (-p0 + p2) * t +
        (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 +
        (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
    );
}

float frontSurfaceY(float u, float aspect) {
    float baseY = 1.0 - uFill;
    float tiltScale = clamp(aspect * 0.42, 0.32, 1.05);
    float tiltOffset = uTiltSlope * (u - 0.5) * tiltScale;
    float simWave = sampleWave(u);

    // Fine capillary ripples driven by live slosh energy
    float capillary = (
        sin(u * 21.0 + uTime * 5.2) * 0.0055 +
        sin(u * 35.0 - uTime * 7.1) * 0.0032
    ) * (0.28 + uSloshEnergy * 0.95);

    // Subtle upward glass-wall meniscus adhesion at x = 0 and x = 1
    float edgeDist = min(u, 1.0 - u);
    float meniscus = -0.024 * exp(-edgeDist * 26.0);

    return clamp(baseY + tiltOffset + simWave + capillary + meniscus, -0.14, 1.14);
}

float backSurfaceY(float u, float aspect) {
    float baseY = 1.0 - uFill - 0.016;
    float tiltScale = clamp(aspect * 0.36, 0.28, 0.92);
    float tiltOffset = uTiltSlope * (u - 0.5) * tiltScale;
    // Slight phase-mirrored wave for realistic back wall depth parallax
    float simWave = sampleWave(1.0 - u) * 0.58;
    float ripple = sin(u * 14.0 - uTime * 3.8 + 1.4) * 0.007 * (0.35 + uSloshEnergy * 0.75);
    return clamp(baseY + tiltOffset + simWave + ripple, -0.14, 1.14);
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;
    float pxY = 1.0 / res.y;
    float aa = max(pxY * 1.45, 0.008);

    // Compute front and back physical wave surfaces + analytical surface slope for normal lighting
    float yFront = frontSurfaceY(uv.x, aspect);
    float yFrontL = frontSurfaceY(max(uv.x - 0.012, 0.0), aspect);
    float yFrontR = frontSurfaceY(min(uv.x + 0.012, 1.0), aspect);
    float dYdX = (yFrontR - yFrontL) / 0.024;
    float2 surfaceNormal = normalize(float2(-dYdX, 1.0));

    float yBack = backSurfaceY(uv.x, aspect);

    // Start with container glass backdrop
    float3 col = uBgColor.rgb;
    float outAlpha = uBgColor.a;

    // 1. Back-wall translucent liquid parallax layer (gives 3D depth inside the capsule)
    float backMask = smoothstep(yBack - aa, yBack + aa, uv.y);
    if (backMask > 0.001) {
        float backDepth = clamp((uv.y - yBack) / max(uFill + 0.15, 0.25), 0.0, 1.0);
        float3 backTint = mix(uColorTop.rgb * 1.12, uColorBottom.rgb * 0.92, backDepth);
        float backBlend = backMask * 0.44;
        col = mix(col, backTint, backBlend);
        outAlpha = max(outAlpha, backBlend);
    }

    // 2. Primary front liquid volume with Beer-Lambert depth absorption + refracted caustics
    float frontMask = smoothstep(yFront - aa, yFront + aa, uv.y);
    if (frontMask > 0.001) {
        float depth = clamp((uv.y - yFront) / max(uFill + 0.12, 0.22), 0.0, 1.0);
        // Beer-Lambert exponential light attenuation with depth
        float absorb = 1.0 - exp(-depth * 2.15);
        float3 liquidCol = mix(uColorTop.rgb, uColorBottom.rgb, clamp(absorb, 0.0, 1.0));

        // Dual-layer underwater caustics bent by live wave surface normal
        float refrX = uv.x * aspect + surfaceNormal.x * depth * 0.28;
        float c1 = sin(refrX * 10.5 + uTime * 2.1 + depth * 5.0);
        float c2 = sin(refrX * 16.0 - uTime * 2.7 - depth * 7.5 + sin(refrX * 5.0 + uTime));
        float caustic = pow(clamp((c1 * c2) * 0.5 + 0.5, 0.0, 1.0), 3.2);
        float causticFade = (1.0 - depth * 0.72) * smoothstep(0.0, 0.12, depth);
        liquidCol += float3(1.0, 1.0, 1.0) * caustic * causticFade * (0.14 + uSloshEnergy * 0.10);

        // Soft subsurface scattering glow right beneath the wave crest
        float subsurface = exp(-abs(uv.y - yFront) * 14.0);
        liquidCol = mix(liquidCol, min(uColorTop.rgb * 1.28 + float3(0.08), float3(1.0)), subsurface * 0.34);

        // Crisp Fresnel specular meniscus rim hugging the exact curved surface
        float distSurface = abs(uv.y - yFront);
        float rimBand = smoothstep(aa * 2.8 + 0.016, 0.0, distSurface);
        float lightAlign = clamp(dot(surfaceNormal, normalize(float2(-0.42, 0.90))), 0.0, 1.0);
        float specular = rimBand * (0.38 + 0.42 * pow(lightAlign, 3.0) + uSloshEnergy * 0.22);
        liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), clamp(specular, 0.0, 0.78));

        // Rising refracting charging bubbles clipped strictly inside the liquid body
        if (uCharging > 0.5) {
            for (int b = 0; b < 5; b++) {
                float fb = float(b);
                float phase = fract(uTime * (0.26 + fb * 0.045) + fb * 0.23);
                float bx = (0.16 + fb * 0.17) + sin(uTime * 2.6 + fb * 1.9) * 0.032;
                float by = mix(1.03, yFront + 0.04, phase);
                float2 delta = float2((uv.x - bx) * aspect, uv.y - by);
                float radius = 0.028 + mod(fb, 3.0) * 0.011;
                float d = length(delta);
                float bubbleEdge = smoothstep(radius + 0.008, radius - 0.005, d);
                float bubbleRim = smoothstep(radius, radius * 0.55, d) * (1.0 - smoothstep(radius * 0.55, radius * 0.2, d));
                float glint = smoothstep(radius * 0.42, 0.0, length(delta + float2(radius * 0.28, radius * 0.28)));
                float vis = bubbleEdge * (1.0 - phase * 0.85) * smoothstep(yFront, yFront + 0.04, by);
                liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), clamp((bubbleRim * 0.35 + glint * 0.55) * vis, 0.0, 0.65));
            }
        }

        // Gentle bottom ambient darkening for cylindrical glass capsule depth
        float bottomShade = smoothstep(0.75, 1.0, uv.y) * 0.14;
        liquidCol *= (1.0 - bottomShade);

        col = mix(col, liquidCol, frontMask);
        outAlpha = max(outAlpha, frontMask);
    }

    // 3. Subtle upper curved glass capsule specular highlight
    float topGlass = exp(-uv.y * 12.0) * (1.0 - abs(uv.x - 0.5) * 1.45);
    col += float3(1.0, 1.0, 1.0) * clamp(topGlass, 0.0, 1.0) * 0.11;

    float finalA = clamp(outAlpha, 0.0, 1.0);
    return half4(half3(clamp(col, 0.0, 1.0) * finalA), half(finalA));
}
"""

/**
 * Safely creates a compiled AGSL [RuntimeShader] on Android 13+ (API 33+).
 * Returns `null` on older API levels or JVM test runners where native AGSL isn't linked.
 */
fun createTiltFluidRuntimeShader(): RuntimeShader? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    return runCatching { RuntimeShader(TILT_FLUID_AGSL_SHADER) }.getOrNull()
}

/**
 * Updates all uniforms on the AGSL [RuntimeShader] from the live [TiltFluidWaterSim] state.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun updateTiltFluidShaderUniforms(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    fillFraction: Float,
    sim: TiltFluidWaterSim,
    topColor: Color,
    bottomColor: Color,
    bgColor: Color,
    isCharging: Boolean
) {
    val h = sim.heights
    val slope = tan(sim.tiltAngleRad.toDouble()).toFloat().coerceIn(-1.25f, 1.25f)
    shader.setFloatUniform("uResolution", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
    shader.setFloatUniform("uFill", fillFraction.coerceIn(0.06f, 0.95f))
    shader.setFloatUniform("uTime", sim.elapsedSec)
    shader.setFloatUniform("uTiltSlope", slope)
    shader.setFloatUniform("uSloshEnergy", sim.sloshEnergy)
    shader.setFloatUniform("uCharging", if (isCharging) 1f else 0f)
    shader.setFloatUniform("uHeight0", h[0], h[1], h[2], h[3])
    shader.setFloatUniform("uHeight1", h[4], h[5], h[6], h[7])
    shader.setFloatUniform("uHeight2", h[8], h[9], h[10], h[11])
    shader.setFloatUniform("uHeight3", h[12], h[13], h[14], h[15])
    shader.setFloatUniform("uColorTop", topColor.red, topColor.green, topColor.blue, topColor.alpha)
    shader.setFloatUniform("uColorBottom", bottomColor.red, bottomColor.green, bottomColor.blue, bottomColor.alpha)
    shader.setFloatUniform("uBgColor", bgColor.red, bgColor.green, bgColor.blue, bgColor.alpha)
}

/**
 * High-fidelity Canvas fallback for API < 33 or non-AGSL environments, driven by the exact
 * same 16-column [TiltFluidWaterSim] coupled shallow-water wave heightfield.
 */
fun DrawScope.drawTiltFluidFallbackCanvas(
    sim: TiltFluidWaterSim,
    fillFraction: Float,
    topColor: Color,
    bottomColor: Color,
    isCharging: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val aspect = (w / h).coerceIn(0.5f, 4f)
    val baseSurfaceY = h * (1f - fillFraction)
    val samples = 24

    // Back parallax wave
    val backPath = Path().apply {
        for (i in 0..samples) {
            val u = i.toFloat() / samples.toFloat()
            val y = (baseSurfaceY - h * 0.016f + sim.sampleCombinedOffset(1f - u, aspect * 0.85f) * h * 0.62f)
                .coerceIn(-h * 0.14f, h * 1.14f)
            if (i == 0) moveTo(0f, y) else lineTo(u * w, y)
        }
        lineTo(w, h + 4f)
        lineTo(0f, h + 4f)
        close()
    }
    drawPath(path = backPath, color = topColor.copy(alpha = 0.42f))

    // Front wave surface + meniscus specular stroke
    val frontPath = Path()
    val rimPath = Path()
    for (i in 0..samples) {
        val u = i.toFloat() / samples.toFloat()
        val edgeDist = minOf(u, 1f - u)
        val meniscus = -h * 0.022f * exp((-edgeDist * 26f).toDouble()).toFloat()
        val y = (baseSurfaceY + sim.sampleCombinedOffset(u, aspect) * h + meniscus)
            .coerceIn(-h * 0.14f, h * 1.14f)
        val x = u * w
        if (i == 0) {
            frontPath.moveTo(x, y)
            rimPath.moveTo(x, y)
        } else {
            frontPath.lineTo(x, y)
            rimPath.lineTo(x, y)
        }
    }
    frontPath.lineTo(w, h + 4f)
    frontPath.lineTo(0f, h + 4f)
    frontPath.close()

    drawPath(
        path = frontPath,
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = (baseSurfaceY - h * 0.2f).coerceAtLeast(0f),
            endY = h
        )
    )
    drawPath(
        path = rimPath,
        color = Color.White.copy(alpha = (0.42f + sim.sloshEnergy * 0.24f).coerceAtMost(0.75f)),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )

    if (isCharging) {
        val liquidHeight = (h - baseSurfaceY).coerceAtLeast(10f)
        for (b in 0..4) {
            val phase = ((sim.elapsedSec * (0.26f + b * 0.045f)) + b * 0.23f) % 1f
            val bx = w * (0.16f + b * 0.17f) + sin(sim.elapsedSec * 2.6f + b * 1.9f) * (w * 0.032f)
            val by = h - phase * liquidHeight
            if (by > baseSurfaceY + 5f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.42f * (1f - phase)),
                    radius = (2.2f + (b % 3) * 1.1f).dp.toPx().coerceAtMost(5.dp.toPx()),
                    center = Offset(bx, by)
                )
            }
        }
    }
}

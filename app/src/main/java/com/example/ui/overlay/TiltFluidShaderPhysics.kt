package com.example.ui.overlay

import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

private const val TILT_FLUID_SHADER_TAG = "TiltFluidAGSL"

/**
 * Real coupled 1D shallow-water heightfield simulation with reflective container walls,
 * strict volume conservation, inertial tilt/jolt slosh forcing, and traveling tap-splash waves.
 *
 * Feeds 16 live height samples + tap ripple telemetry directly into the Android 13+ AGSL
 * [RuntimeShader] (and the API < 33 fallback).
 */
class TiltFluidWaterSim {
    val columnCount: Int = COLUMN_COUNT

    /** Surface vertical displacement in normalized tile height units (-0.34..+0.34, + = downward). */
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

    /** Most recent tap splash wave state forwarded to the GPU AGSL shader for concentric ripples. */
    var lastSplashX: Float = 0.5f
        private set
    var lastSplashAgeSec: Float = 10f
        private set
    var lastSplashStrength: Float = 0f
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
        lastSplashAgeSec = (lastSplashAgeSec + safeDt).coerceAtMost(10f)

        // Compute lateral tilt-rate jolt even when hardware linear acceleration is absent
        val tiltRate = ((targetTiltX - prevTiltX) / safeDt).coerceIn(-6f, 6f)
        prevTiltX = targetTiltX

        // Two integration substeps keep wave propagation crisp and rock-stable at 60-120Hz
        val substeps = 2
        val subDt = safeDt / substeps

        // Physical parameters tuned by sloshiness (Calm <-> Bouncy)
        val tiltStiffness = 20f + s * 30f
        val tiltDamping = 6.6f - s * 4.3f
        val waveSpeedSq = 135f + s * 235f       // c^2 in 1D wave equation (columns^2 / s^2)
        val restoringK = 14f + s * 16f          // gravity restoring force back to tilted plane
        val waveDamping = 4.4f - s * 3.05f      // viscous fluid damping
        val lateralForcing = (joltX * 0.48f + tiltRate * 0.16f) * (0.48f + s * 0.88f)

        val targetAngle = (targetTiltX * 0.78f).coerceIn(-0.82f, 0.82f)

        repeat(substeps) {
            // 1. Inertial spring-pendulum update for bulk fluid tilt angle
            val angleAccel = (targetAngle - tiltAngleRad) * tiltStiffness -
                tiltAngularVel * tiltDamping +
                lateralForcing * 3.6f
            tiltAngularVel = (tiltAngularVel + angleAccel * subDt).coerceIn(-8.5f, 8.5f)
            tiltAngleRad = (tiltAngleRad + tiltAngularVel * subDt).coerceIn(-0.95f, 0.95f)

            // 2. Coupled 1D shallow-water wave equation across N columns with reflective walls
            //    dh/dt = v
            //    dv/dt = c^2 * (h[i-1] - 2*h[i] + h[i+1]) - k*h[i] - gamma*v[i] + inertialSlopeForce(i)
            val wallShear = (tiltAngularVel * (0.050f + s * 0.082f) + lateralForcing * 0.062f)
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

                val nextV = (velocities[i] + accel * subDt).coerceIn(-3.0f, 3.0f)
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

        // Compute total kinetic wave energy for crest specular foam shimmer & bubbles
        var energySum = 0f
        for (i in 0 until COLUMN_COUNT) {
            energySum += abs(velocities[i]) + abs(heights[i]) * 2.3f
        }
        val instantEnergy = (energySum / COLUMN_COUNT.toFloat() + abs(tiltAngularVel) * 0.28f)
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
            velocities[i] = (velocities[i] + (1.45f * g - 0.45f * rim) * amp).coerceIn(-3.0f, 3.0f)
            heights[i] = (heights[i] + (0.048f * g - 0.019f * rim) * amp).coerceIn(-0.34f, 0.34f)
        }
        // Small asymmetric angular kick so the bulk liquid also rocks slightly
        tiltAngularVel = (tiltAngularVel + (center - 0.5f) * 2.6f * amp).coerceIn(-8.5f, 8.5f)
        sloshEnergy = (sloshEnergy + 0.62f * amp).coerceAtMost(1.5f)
        lastSplashX = center
        lastSplashAgeSec = 0f
        lastSplashStrength = amp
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
 * Strictly AGSL / SkSL-compliant Android 13+ (API 33+) [RuntimeShader] rendering volumetric
 * physically simulated water driven by the 16-column coupled wave-equation heightfield
 * (`uHeight0..uHeight3`) and live tap-splash impulses (`uSplash`).
 *
 * Strict AGSL safety guarantees:
 * - 100% pure `float` math (zero `min(int, int)` / `max(int, int)` calls which fail SkSL ES2 compilation)
 * - Custom `sstep(e0, e1, x)` helper (zero inverted `smoothstep(hi, lo, x)` UB)
 * - Zero `pow(0, y)` or `mod()` calls
 * - Explicit premultiplied `half4` output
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
uniform float4 uSplash;
uniform float4 uColorTop;
uniform float4 uColorBottom;
uniform float4 uBgColor;

float sstep(float e0, float e1, float x) {
    float t = clamp((x - e0) / max(e1 - e0, 0.0001), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

float fetchColumn(float idx) {
    if (idx < 0.5) return uHeight0.x;
    if (idx < 1.5) return uHeight0.y;
    if (idx < 2.5) return uHeight0.z;
    if (idx < 3.5) return uHeight0.w;
    if (idx < 4.5) return uHeight1.x;
    if (idx < 5.5) return uHeight1.y;
    if (idx < 6.5) return uHeight1.z;
    if (idx < 7.5) return uHeight1.w;
    if (idx < 8.5) return uHeight2.x;
    if (idx < 9.5) return uHeight2.y;
    if (idx < 10.5) return uHeight2.z;
    if (idx < 11.5) return uHeight2.w;
    if (idx < 12.5) return uHeight3.x;
    if (idx < 13.5) return uHeight3.y;
    if (idx < 14.5) return uHeight3.z;
    return uHeight3.w;
}

float sampleWave(float u) {
    float f = clamp(u, 0.0, 1.0) * 15.0;
    float i1 = floor(f);
    float t = fract(f);
    float i0 = max(i1 - 1.0, 0.0);
    float i2 = min(i1 + 1.0, 15.0);
    float i3 = min(i1 + 2.0, 15.0);

    float p0 = fetchColumn(i0);
    float p1 = fetchColumn(i1);
    float p2 = fetchColumn(i2);
    float p3 = fetchColumn(i3);

    // Catmull-Rom cubic interpolation for smooth continuous fluid curvature
    float t2 = t * t;
    float t3 = t2 * t;
    return 0.5 * (
        (2.0 * p1) +
        (-p0 + p2) * t +
        (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 +
        (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
    );
}

float splashRipple(float u) {
    float age = uSplash.y;
    float strength = uSplash.z;
    if (age > 2.2 || strength <= 0.01) return 0.0;
    float dist = abs(u - uSplash.x);
    float waveFront = age * 0.92;
    float env = exp(-age * 2.3) * exp(-abs(dist - waveFront) * 14.0);
    return sin((dist - waveFront) * 42.0) * env * 0.022 * strength;
}

float frontSurfaceY(float u, float aspect) {
    float baseY = 1.0 - uFill;
    float tiltScale = clamp(aspect * 0.42, 0.32, 1.05);
    float tiltOffset = uTiltSlope * (u - 0.5) * tiltScale;
    float simWave = sampleWave(u);

    // Multi-harmonic capillary ripples driven by live kinetic slosh energy
    float capillary = (
        sin(u * 19.0 + uTime * 4.8) * 0.0052 +
        sin(u * 33.0 - uTime * 6.9) * 0.0030
    ) * (0.30 + uSloshEnergy * 0.95);

    // Capillary glass-wall adhesion meniscus at left and right walls
    float edgeDist = min(u, 1.0 - u);
    float meniscus = -0.028 * exp(-edgeDist * 24.0);

    return clamp(baseY + tiltOffset + simWave + capillary + splashRipple(u) + meniscus, -0.14, 1.14);
}

float backSurfaceY(float u, float aspect) {
    // Slightly elevated back-wall waterline creates a visible 3D perspective water surface ribbon
    float perspectiveLift = clamp(0.052 / max(aspect * 0.55, 0.85), 0.028, 0.068);
    float baseY = 1.0 - uFill - perspectiveLift;
    float tiltScale = clamp(aspect * 0.35, 0.28, 0.90);
    float tiltOffset = uTiltSlope * (u - 0.5) * tiltScale;
    float simWave = sampleWave(1.0 - u) * 0.54;
    float ripple = sin(u * 15.0 - uTime * 3.6 + 1.3) * 0.0075 * (0.35 + uSloshEnergy * 0.80);
    float edgeDist = min(u, 1.0 - u);
    float meniscus = -0.018 * exp(-edgeDist * 22.0);
    return clamp(baseY + tiltOffset + simWave + ripple + meniscus, -0.14, 1.14);
}

// Dual-octave refracted underwater caustic filament network
float causticField(float2 p, float t) {
    float2 q1 = p * 5.2 + float2(t * 0.85, -t * 0.55);
    float2 q2 = p * 7.8 + float2(-t * 0.72, t * 0.64);
    float w1 = sin(q1.x + sin(q1.y * 1.3 + t * 0.9));
    float w2 = sin(q1.y - sin(q1.x * 1.1 - t * 0.8));
    float w3 = sin(q2.x + q2.y + sin(q2.x * 0.9 - q2.y * 1.2 + t * 1.1));
    float ridge1 = 1.0 - abs(w1 + w2) * 0.5;
    float ridge2 = 1.0 - abs(w3);
    float combined = clamp(ridge1 * 0.62 + ridge2 * 0.38, 0.0, 1.0);
    float c2 = combined * combined;
    return c2 * c2;
}

half4 main(float2 fragCoord) {
    float2 res = max(uResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;
    float pxY = 1.0 / res.y;
    float aa = max(pxY * 1.5, 0.008);

    // Physical wave heightfield + analytical surface normal
    float yFront = frontSurfaceY(uv.x, aspect);
    float yFrontL = frontSurfaceY(max(uv.x - 0.012, 0.0), aspect);
    float yFrontR = frontSurfaceY(min(uv.x + 0.012, 1.0), aspect);
    float dYdX = (yFrontR - yFrontL) / 0.024;
    float invLen = inversesqrt(dYdX * dYdX + 1.0);
    float2 surfaceNormal = float2(-dYdX * invLen, invLen);

    float yBack = backSurfaceY(uv.x, aspect);

    // Start with container glass backdrop
    float3 col = uBgColor.rgb;
    float outAlpha = uBgColor.a;

    // 1. 3D Perspective Top Water Surface (between back waterline and front waterline)
    float backMask = sstep(yBack - aa, yBack + aa, uv.y);
    if (backMask > 0.001) {
        float topPlaneT = clamp((uv.y - yBack) / max(yFront - yBack, 0.02), 0.0, 1.0);
        float planeRipple = sin(uv.x * aspect * 14.0 + uTime * 3.4 - topPlaneT * 5.0) * 0.5 + 0.5;
        float3 skyReflect = min(uColorTop.rgb * 1.26 + float3(0.16, 0.20, 0.24), float3(1.0, 1.0, 1.0));
        float3 topSurfaceCol = mix(skyReflect, uColorTop.rgb * 1.06, topPlaneT * 0.65);
        topSurfaceCol += float3(1.0, 1.0, 1.0) * planeRipple * (0.08 + uSloshEnergy * 0.12);

        // Soft highlight along the far back waterline edge
        float backRim = 1.0 - sstep(0.0, aa * 2.2 + 0.010, abs(uv.y - yBack));
        topSurfaceCol = mix(topSurfaceCol, float3(1.0, 1.0, 1.0), backRim * 0.32);

        float backBlend = backMask * (0.64 + topPlaneT * 0.22);
        col = mix(col, topSurfaceCol, backBlend);
        outAlpha = max(outAlpha, backBlend);
    }

    // 2. Primary Volumetric Liquid Body (Beer-Lambert absorption + GPU caustics + Fresnel crest + bubbles)
    float frontMask = sstep(yFront - aa, yFront + aa, uv.y);
    if (frontMask > 0.001) {
        float depth = clamp((uv.y - yFront) / max(uFill + 0.12, 0.22), 0.0, 1.0);

        // Beer-Lambert exponential light attenuation with depth
        float absorb = 1.0 - exp(-depth * 2.35);
        float3 shallowTint = min(uColorTop.rgb * 1.16 + float3(0.03, 0.06, 0.08), float3(1.0, 1.0, 1.0));
        float3 liquidCol = mix(shallowTint, uColorBottom.rgb, clamp(absorb, 0.0, 1.0));

        // Cylindrical glass edge depth shading (subtle refraction darkening near left/right/bottom walls)
        float wallX = abs(uv.x - 0.5) * 2.0;
        float wallShade = sstep(0.68, 1.0, wallX) * 0.16;
        float bottomShade = sstep(0.72, 1.0, uv.y) * 0.16;
        liquidCol *= (1.0 - wallShade - bottomShade);

        // Refracted GPU caustic network warped by live surface normal
        float2 causticUv = float2(
            uv.x * aspect + surfaceNormal.x * depth * 0.42,
            (uv.y - yFront) * 1.65 + surfaceNormal.y * 0.15
        );
        float caustic = causticField(causticUv, uTime);
        float causticFade = (1.0 - depth * 0.68) * sstep(0.0, 0.10, depth);
        float3 causticTint = mix(uColorTop.rgb * 0.35 + float3(0.65, 0.65, 0.65), float3(1.0, 1.0, 1.0), 0.65);
        liquidCol += causticTint * caustic * causticFade * (0.34 + uSloshEnergy * 0.24);

        // Subsurface translucent glow right beneath the wave crest
        float distSurface = abs(uv.y - yFront);
        float subsurface = exp(-distSurface * 16.0);
        liquidCol = mix(
            liquidCol,
            min(uColorTop.rgb * 1.32 + float3(0.10, 0.12, 0.14), float3(1.0, 1.0, 1.0)),
            subsurface * 0.42
        );

        // Crisp Fresnel specular meniscus rim hugging the exact curved surface
        float rimWidth = aa * 2.6 + 0.015;
        float rimBand = 1.0 - sstep(0.0, rimWidth, distSurface);
        float lightDot = clamp(surfaceNormal.x * (-0.42) + surfaceNormal.y * 0.907, 0.0, 1.0);
        float lightPow3 = lightDot * lightDot * lightDot;
        float specular = rimBand * (0.46 + 0.46 * lightPow3 + uSloshEnergy * 0.24);
        liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), clamp(specular, 0.0, 0.88));

        // Aerated white micro-foam sparkle on energetic sloshing / tapped crests
        if (uSloshEnergy > 0.12) {
            float foamWave = sin(uv.x * aspect * 28.0 + uTime * 6.5) * sin(uv.x * aspect * 43.0 - uTime * 8.0);
            float foamMask = (1.0 - sstep(0.0, 0.045, distSurface)) * sstep(0.25, 0.85, foamWave);
            float foamStrength = clamp((uSloshEnergy - 0.12) * 0.55, 0.0, 0.45);
            liquidCol = mix(liquidCol, float3(1.0, 1.0, 1.0), foamMask * foamStrength);
        }

        // Rising refracting 3D bubbles (prominent while charging, subtle micro-bubbles when sloshing)
        float bubbleVisGain = max(uCharging, clamp((uSloshEnergy - 0.20) * 0.65, 0.0, 0.55));
        if (bubbleVisGain > 0.04) {
            for (int b = 0; b < 6; b++) {
                float fb = float(b);
                float phase = fract(uTime * (0.24 + fb * 0.042) + fb * 0.19);
                float bx = (0.14 + fb * 0.145) + sin(uTime * 2.5 + fb * 1.85) * 0.030;
                float by = mix(1.03, yFront + 0.04, phase);
                float2 delta = float2((uv.x - bx) * aspect, uv.y - by);
                float mod3 = fb - 3.0 * floor(fb / 3.0);
                float radius = 0.025 + mod3 * 0.010;
                float d = length(delta);
                float bubbleEdge = 1.0 - sstep(max(radius - 0.005, 0.001), radius + 0.008, d);
                float rimOuter = 1.0 - sstep(radius * 0.52, radius, d);
                float rimInner = sstep(radius * 0.18, radius * 0.52, d);
                float bubbleRim = rimOuter * rimInner;
                float glint = 1.0 - sstep(0.0, radius * 0.42, length(delta + float2(radius * 0.28, radius * 0.28)));
                float vis = bubbleEdge * (1.0 - phase * 0.82) * sstep(yFront, yFront + 0.04, by) * bubbleVisGain;
                liquidCol = mix(
                    liquidCol,
                    float3(1.0, 1.0, 1.0),
                    clamp((bubbleRim * 0.42 + glint * 0.65) * vis, 0.0, 0.72)
                );
            }
        }

        // Inner glass-wall specular highlight streak along left edge of the liquid
        float leftGlassSheen = (1.0 - sstep(0.0, 0.07, uv.x)) * (1.0 - depth * 0.4) * 0.18;
        liquidCol += float3(1.0, 1.0, 1.0) * leftGlassSheen;

        col = mix(col, liquidCol, frontMask);
        outAlpha = max(outAlpha, frontMask);
    }

    // 3. Subtle upper curved glass capsule reflection
    float topGlass = exp(-uv.y * 11.5) * clamp(1.0 - abs(uv.x - 0.5) * 1.4, 0.0, 1.0);
    col += float3(1.0, 1.0, 1.0) * topGlass * 0.13;

    float finalA = clamp(outAlpha, 0.0, 1.0);
    float3 premul = clamp(col, 0.0, 1.0) * finalA;
    return half4(half(premul.r), half(premul.g), half(premul.b), half(finalA));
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
        Log.e(TILT_FLUID_SHADER_TAG, "Failed to compile AGSL water shader: ${t.message}", t)
        null
    }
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
    shader.setFloatUniform("uSplash", sim.lastSplashX, sim.lastSplashAgeSec, sim.lastSplashStrength, 0f)
    shader.setFloatUniform("uColorTop", topColor.red, topColor.green, topColor.blue, topColor.alpha)
    shader.setFloatUniform("uColorBottom", bottomColor.red, bottomColor.green, bottomColor.blue, bottomColor.alpha)
    shader.setFloatUniform("uBgColor", bgColor.red, bgColor.green, bgColor.blue, bgColor.alpha)
}

/**
 * High-fidelity Canvas fallback for API < 33 or JVM unit-test environments, driven by the exact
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
            val y = (baseSurfaceY - h * 0.042f + sim.sampleCombinedOffset(1f - u, aspect * 0.85f) * h * 0.62f)
                .coerceIn(-h * 0.14f, h * 1.14f)
            if (i == 0) moveTo(0f, y) else lineTo(u * w, y)
        }
        lineTo(w, h + 4f)
        lineTo(0f, h + 4f)
        close()
    }
    drawPath(path = backPath, color = topColor.copy(alpha = 0.45f))

    // Front wave surface + meniscus specular stroke
    val frontPath = Path()
    val rimPath = Path()
    for (i in 0..samples) {
        val u = i.toFloat() / samples.toFloat()
        val edgeDist = minOf(u, 1f - u)
        val meniscus = -h * 0.024f * exp((-edgeDist * 24f).toDouble()).toFloat()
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
        color = Color.White.copy(alpha = (0.46f + sim.sloshEnergy * 0.24f).coerceAtMost(0.80f)),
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
                    color = Color.White.copy(alpha = 0.44f * (1f - phase)),
                    radius = (2.2f + (b % 3) * 1.1f).dp.toPx().coerceAtMost(5.dp.toPx()),
                    center = Offset(bx, by)
                )
            }
        }
    }
}

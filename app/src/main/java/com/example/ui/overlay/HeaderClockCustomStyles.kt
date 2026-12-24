package com.example.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Tall narrow continuous-stroke rounded-corner geometric digital clock
 * ("21:52" tubular architectural style with lower-anchored colon dots).
 */
@Composable
internal fun HeaderTallWireClock(
    hours: String,
    minutes: String,
    amPm: String,
    is24Hour: Boolean,
    isPreview: Boolean,
    s: Float,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val timeChars = "$hours:$minutes"
    val spokenTime = if (is24Hour || amPm.isBlank()) timeChars else "$timeChars $amPm"
    val heightDp = if (isPreview) 26f else 32f * s

    // Compute exact proportional width from the rendered characters so spacing is balanced
    val charWidthUnits = timeChars.map { ch ->
        when (ch) {
            '1' -> 0.14f
            ':' -> 0.14f
            else -> 0.36f
        }
    }
    var totalUnits = 0f
    charWidthUnits.forEachIndexed { idx, w ->
        totalUnits += w
        if (idx < charWidthUnits.lastIndex) {
            val cur = timeChars[idx]
            val next = timeChars[idx + 1]
            totalUnits += if (cur == ':' || next == ':') 0.08f else 0.12f
        }
    }
    // Small horizontal stroke margin on both sides
    val widthDp = (heightDp * (totalUnits + 0.12f)).coerceAtLeast(heightDp * 0.6f)

    Canvas(
        modifier = modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .semantics { contentDescription = spokenTime }
    ) {
        val h = size.height
        val sw = (h * 0.082f).coerceAtLeast(1.4.dp.toPx())
        val padY = sw * 0.58f
        val top = padY
        val bottom = (h - padY).coerceAtLeast(top + 4f)
        val innerH = (bottom - top).coerceAtLeast(4f)
        val midY = top + innerH * 0.43f

        val strokeStyle = Stroke(
            width = sw,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        var cursorX = sw * 0.72f
        timeChars.forEachIndexed { idx, ch ->
            val cellW = h * charWidthUnits[idx]
            val left = cursorX
            val right = cursorX + cellW
            val cx = (left + right) * 0.5f
            val cornerR = minOf(cellW * 0.30f, innerH * 0.10f)

            when (ch) {
                ':' -> {
                    val dotR = sw * 0.56f
                    // Upper dot near vertical midpoint, lower dot aligned cleanly with bottom baseline
                    drawCircle(
                        color = textColor,
                        radius = dotR,
                        center = Offset(cx, top + innerH * 0.52f)
                    )
                    drawCircle(
                        color = textColor,
                        radius = dotR,
                        center = Offset(cx, bottom - dotR * 0.15f)
                    )
                }

                '0' -> {
                    val path = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(left, top),
                            Offset(right, top),
                            Offset(right, bottom),
                            Offset(left, bottom)
                        ),
                        cornerRadius = cornerR,
                        closed = true
                    )
                    drawPath(path = path, color = textColor, style = strokeStyle)
                }

                '1' -> {
                    drawLine(
                        color = textColor,
                        start = Offset(cx, top),
                        end = Offset(cx, bottom),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }

                '2' -> {
                    val path = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(left, top),
                            Offset(right, top),
                            Offset(right, midY),
                            Offset(left, midY),
                            Offset(left, bottom),
                            Offset(right, bottom)
                        ),
                        cornerRadius = cornerR
                    )
                    drawPath(path = path, color = textColor, style = strokeStyle)
                }

                '3' -> {
                    val outer = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(left, top),
                            Offset(right, top),
                            Offset(right, bottom),
                            Offset(left, bottom)
                        ),
                        cornerRadius = cornerR
                    )
                    drawPath(path = outer, color = textColor, style = strokeStyle)
                    drawLine(
                        color = textColor,
                        start = Offset(left + cellW * 0.14f, midY),
                        end = Offset(right, midY),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }

                '4' -> {
                    val leftHook = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(left, top),
                            Offset(left, midY),
                            Offset(right, midY)
                        ),
                        cornerRadius = cornerR
                    )
                    drawPath(path = leftHook, color = textColor, style = strokeStyle)
                    drawLine(
                        color = textColor,
                        start = Offset(right, top),
                        end = Offset(right, bottom),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }

                '5' -> {
                    val path = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(right, top),
                            Offset(left, top),
                            Offset(left, midY),
                            Offset(right, midY),
                            Offset(right, bottom),
                            Offset(left, bottom)
                        ),
                        cornerRadius = cornerR
                    )
                    drawPath(path = path, color = textColor, style = strokeStyle)
                }

                '6' -> {
                    val path = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(right, top),
                            Offset(left, top),
                            Offset(left, bottom),
                            Offset(right, bottom),
                            Offset(right, midY),
                            Offset(left, midY)
                        ),
                        cornerRadius = cornerR
                    )
                    drawPath(path = path, color = textColor, style = strokeStyle)
                }

                '7' -> {
                    val path = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(left, top),
                            Offset(right, top),
                            Offset(right, bottom)
                        ),
                        cornerRadius = cornerR
                    )
                    drawPath(path = path, color = textColor, style = strokeStyle)
                }

                '8' -> {
                    val outer = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(left, top),
                            Offset(right, top),
                            Offset(right, bottom),
                            Offset(left, bottom)
                        ),
                        cornerRadius = cornerR,
                        closed = true
                    )
                    drawPath(path = outer, color = textColor, style = strokeStyle)
                    drawLine(
                        color = textColor,
                        start = Offset(left, midY),
                        end = Offset(right, midY),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }

                '9' -> {
                    val path = buildRoundedOrthogonalPath(
                        points = listOf(
                            Offset(right, midY),
                            Offset(left, midY),
                            Offset(left, top),
                            Offset(right, top),
                            Offset(right, bottom),
                            Offset(left, bottom)
                        ),
                        cornerRadius = cornerR
                    )
                    drawPath(path = path, color = textColor, style = strokeStyle)
                }
            }

            cursorX += cellW
            if (idx < timeChars.lastIndex) {
                val next = timeChars[idx + 1]
                cursorX += h * (if (ch == ':' || next == ':') 0.08f else 0.12f)
            }
        }
    }
}

/**
 * Minimalist outlined rounded-square analog dial (N95 Analog) featuring:
 * - Thin 3dp rounded-square border
 * - Compact 12-o'clock vertical tick flush with the top border
 * - 3-o'clock accent dot
 * - Hollow circular center hub
 * - Shorter bold hour hand & longer slender minute hand radiating from the hub outer rim
 */
@Composable
internal fun HeaderSquareFrameAnalogDial(
    hours: String,
    minutes: String,
    s: Float,
    textColor: Color,
    dialModifier: Modifier
) {
    val hourInt = (hours.toIntOrNull() ?: 12) % 12
    val minuteInt = (minutes.toIntOrNull() ?: 0).coerceIn(0, 59)
    val hourAngleRad = Math.toRadians(((hourInt + minuteInt / 60.0) * 30.0) - 90.0)
    val minuteAngleRad = Math.toRadians((minuteInt * 6.0) - 90.0)

    Canvas(modifier = dialModifier) {
        val minDim = size.minDimension
        val borderStroke = (1.5f * s).dp.toPx()
        val tickHalfLen = (minDim * 0.075f).coerceAtLeast(1.8.dp.toPx())
        val frameInset = maxOf((1.0f * s).dp.toPx(), tickHalfLen)
        val frameSide = (minDim - borderStroke - frameInset * 2f).coerceAtLeast(8f)
        val frameLeft = (size.width - frameSide) * 0.5f
        val frameTop = (size.height - frameSide) * 0.5f
        val dialCenter = Offset(frameLeft + frameSide * 0.5f, frameTop + frameSide * 0.5f)
        val halfSide = frameSide * 0.5f

        // 1. Outlined rounded-square frame with 3dp corner radius
        val cornerPx = (3f * s).dp.toPx().coerceAtMost(frameSide * 0.35f)
        val corner = CornerRadius(cornerPx, cornerPx)
        drawRoundRect(
            color = textColor.copy(alpha = 0.86f),
            topLeft = Offset(frameLeft, frameTop),
            size = Size(frameSide, frameSide),
            cornerRadius = corner,
            style = Stroke(width = borderStroke)
        )

        // 2. Compact 12-o'clock tick centered vertically across the top border line
        drawLine(
            color = textColor.copy(alpha = 0.90f),
            start = Offset(dialCenter.x, frameTop - tickHalfLen),
            end = Offset(dialCenter.x, frameTop + tickHalfLen),
            strokeWidth = (1.5f * s).dp.toPx(),
            cap = StrokeCap.Round
        )

        // 3. 3-o'clock circular marker dot
        drawCircle(
            color = textColor,
            radius = (1.85f * s).dp.toPx(),
            center = Offset(dialCenter.x + halfSide * 0.56f, dialCenter.y)
        )

        // 4. Hour & minute hands radiating from the outer rim of the hollow center hub
        val hubRadius = (2.4f * s).dp.toPx()
        val hubStroke = (1.45f * s).dp.toPx()
        val handStartOffset = hubRadius + hubStroke * 0.25f

        val hourCos = cos(hourAngleRad).toFloat()
        val hourSin = sin(hourAngleRad).toFloat()
        val hourEndLen = (halfSide * 0.52f).coerceAtLeast(handStartOffset + 1f)
        drawLine(
            color = textColor,
            start = Offset(
                dialCenter.x + handStartOffset * hourCos,
                dialCenter.y + handStartOffset * hourSin
            ),
            end = Offset(
                dialCenter.x + hourEndLen * hourCos,
                dialCenter.y + hourEndLen * hourSin
            ),
            strokeWidth = (2.35f * s).dp.toPx(),
            cap = StrokeCap.Round
        )

        val minCos = cos(minuteAngleRad).toFloat()
        val minSin = sin(minuteAngleRad).toFloat()
        val minEndLen = (halfSide * 0.80f).coerceAtLeast(handStartOffset + 1f)
        drawLine(
            color = textColor,
            start = Offset(
                dialCenter.x + handStartOffset * minCos,
                dialCenter.y + handStartOffset * minSin
            ),
            end = Offset(
                dialCenter.x + minEndLen * minCos,
                dialCenter.y + minEndLen * minSin
            ),
            strokeWidth = (1.45f * s).dp.toPx(),
            cap = StrokeCap.Round
        )

        // 5. Hollow center ring hub (unfilled interior)
        drawCircle(
            color = textColor,
            radius = hubRadius,
            center = dialCenter,
            style = Stroke(width = hubStroke)
        )
    }
}

private fun buildRoundedOrthogonalPath(
    points: List<Offset>,
    cornerRadius: Float,
    closed: Boolean = false
): Path {
    val path = Path()
    if (points.size < 2) return path

    fun moveAlong(from: Offset, to: Offset, dist: Float): Offset {
        val len = hypot(to.x - from.x, to.y - from.y)
        if (len <= 0.0001f) return from
        val t = (dist / len).coerceIn(0f, 0.48f)
        return Offset(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t)
    }

    if (closed) {
        val n = points.size
        val firstPrev = points[n - 1]
        val first = points[0]
        val firstNext = points[1]
        val startPt = moveAlong(first, firstNext, cornerRadius)
        path.moveTo(startPt.x, startPt.y)
        for (i in 1..n) {
            val prev = points[(i - 1) % n]
            val curr = points[i % n]
            val next = points[(i + 1) % n]
            val before = moveAlong(curr, prev, cornerRadius)
            val after = moveAlong(curr, next, cornerRadius)
            path.lineTo(before.x, before.y)
            path.quadraticTo(curr.x, curr.y, after.x, after.y)
        }
        path.close()
    } else {
        path.moveTo(points.first().x, points.first().y)
        for (i in 1 until points.lastIndex) {
            val prev = points[i - 1]
            val curr = points[i]
            val next = points[i + 1]
            val before = moveAlong(curr, prev, cornerRadius)
            val after = moveAlong(curr, next, cornerRadius)
            path.lineTo(before.x, before.y)
            path.quadraticTo(curr.x, curr.y, after.x, after.y)
        }
        path.lineTo(points.last().x, points.last().y)
    }
    return path
}

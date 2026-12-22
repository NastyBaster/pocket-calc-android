package com.nastybaster.pocketcalc.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.nastybaster.pocketcalc.SoundMode

/**
 * The three sound-mode marks, drawn once and used everywhere.
 *
 * The family is rounded bars with nothing outlined and nothing chunky, so it sits
 * with the keys and the display rather than looking borrowed from an icon set:
 *
 *  - Sound: three bars rising, an equaliser;
 *  - Silence: the same three bars with a rule through them;
 *  - Vibrate: one bar shaking, an arc either side.
 *
 * The header button and the menu rows both draw from here, so the mark that says
 * which mode is on is the same mark wherever it appears.
 */
@Composable
internal fun SoundGlyph(mode: SoundMode, ink: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        when (mode) {
            SoundMode.SOUND -> bars(ink, LEVELS)
            SoundMode.SILENCE -> {
                // The rule goes on first and the bars over it, so the bars stay
                // crisp and the rule reads as cutting through them rather than as a
                // scratch lying on top.
                drawLine(
                    color = ink,
                    start = Offset(size.width * 0.26f, size.height * 0.5f),
                    end = Offset(size.width * 0.74f, size.height * 0.5f),
                    strokeWidth = size.width * 0.045f
                )
                bars(ink, LEVELS)
            }
            SoundMode.VIBRO -> {
                centreBar(ink)
                vibrationWaves(ink, size.width * 0.05f)
            }
        }
    }
}

/** The three bar heights, as fractions of the glyph box. Rising, so it reads as level. */
private val LEVELS = floatArrayOf(0.24f, 0.38f, 0.52f)

private fun DrawScope.bars(ink: Color, heights: FloatArray) {
    val w = size.width
    val h = size.height
    val barWidth = w * 0.085f
    val gap = w * 0.07f
    val total = heights.size * barWidth + (heights.size - 1) * gap
    var x = (w - total) / 2f
    for (fraction in heights) {
        val barHeight = h * fraction
        drawRoundRect(
            color = ink,
            topLeft = Offset(x, (h - barHeight) / 2f),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barWidth / 2f)
        )
        x += barWidth + gap
    }
}

private fun DrawScope.centreBar(ink: Color) {
    val w = size.width
    val h = size.height
    val barWidth = w * 0.09f
    val barHeight = h * 0.42f
    drawRoundRect(
        color = ink,
        topLeft = Offset((w - barWidth) / 2f, (h - barHeight) / 2f),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(barWidth / 2f)
    )
}

private fun DrawScope.vibrationWaves(ink: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val cy = h * 0.5f
    val radius = w * 0.145f
    val half = w * 0.045f
    drawArc(
        color = ink,
        startAngle = -50f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(w * 0.5f + half - radius, cy - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = stroke)
    )
    drawArc(
        color = ink,
        startAngle = 130f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(w * 0.5f - half - radius, cy - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = stroke)
    )
}

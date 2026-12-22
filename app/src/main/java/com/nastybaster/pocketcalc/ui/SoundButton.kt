package com.nastybaster.pocketcalc.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.SplashSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * How the app sounds: one control, three states.
 *
 * A tap moves through Sound, Silence and Vibrate. One button rather than three,
 * because the header is already the tightest row on the screen and it has run out
 * of room once already.
 *
 * ## The icons
 *
 * Drawn here rather than taken from an icon set, and deliberately not the speaker
 * cone that every app on the phone uses. The family is rounded bars with nothing
 * outlined and nothing solid-and-chunky, so it sits with the keys and the display
 * rather than looking borrowed:
 *
 *  - Sound: three bars rising, an equaliser;
 *  - Silence: the same three bars with a slash through them;
 *  - Vibrate: one bar shaking, an arc either side.
 *
 * A long press runs the diagnostic instead of cycling: it reports whether the clip
 * decoded, what the play call returned, the ringer, the media volume, and what the
 * phone says about its own motor, and it does what the current mode does so the
 * report matches what the phone actually did.
 */
@Composable
internal fun SoundButton(
    palette: CalcPalette,
    mode: SoundMode,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when (mode) {
        SoundMode.SOUND -> "Sound on: launch sound and key clicks. Tap for silence."
        SoundMode.SILENCE -> "Silence: no sound and no vibration. Tap for vibrate."
        SoundMode.VIBRO -> "Vibrate: keys vibrate, no sound. Tap for sound."
    }
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    Canvas(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .pointerInput(mode) {
                detectTapGestures(
                    onTap = { onCycle() },
                    onLongPress = {
                        scope.launch {
                            val message = withContext(Dispatchers.IO) {
                                SplashSound.diagnose(context, mode, view)
                            }
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                )
            }
            .semantics { contentDescription = label }
    ) {
        val ink = if (mode == SoundMode.SILENCE) palette.inkFaint else palette.inkDim
        when (mode) {
            SoundMode.SOUND -> bars(ink, LEVELS)
            SoundMode.SILENCE -> {
                // A rule through the bars, not a slash across them: a diagonal over
                // three separate bars reads as a scribble at this size, while a
                // horizontal rule reads as a level that has been taken away. The
                // rule goes on first so the bars stay crisp on top of it.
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

/** Three rounded bars: an equaliser rather than a speaker cone. */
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

/** One bar, taller than the equaliser's middle: the thing that is shaking. */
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

/** One thin arc each side of the bar: it is shaking. */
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

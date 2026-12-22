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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
 * The icon has to say which of the three it is without a label:
 *
 *  - Sound: a speaker with waves;
 *  - Silence: the same speaker with a slash through it;
 *  - Vibrate: a phone with waves either side, the shape Android uses for it.
 *
 * A long press plays the diagnostic instead: it reports whether the clip decoded,
 * what the play call returned, the ringer and the media volume, and it does what
 * the current mode does (play, vibrate or nothing) so the report matches what the
 * phone actually did.
 *
 * Drawn rather than an icon font, so it matches the rest of the app: the app has no
 * icon dependency, and these are a few shapes and arcs.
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
                                SplashSound.diagnose(context, mode)
                            }
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                )
            }
            .semantics { contentDescription = label }
    ) {
        val ink = if (mode == SoundMode.SILENCE) palette.inkFaint else palette.inkDim
        val stroke = size.width * 0.055f
        when (mode) {
            SoundMode.SOUND -> {
                speaker(ink)
                waves(ink, stroke)
            }
            SoundMode.SILENCE -> {
                // The slash goes on first and the speaker over it, so the speaker
                // stays solid: a slash drawn on top swallows the cone and the whole
                // thing reads as a diagonal line with a stub beside it.
                drawLine(
                    color = ink,
                    start = Offset(size.width * 0.32f, size.height * 0.33f),
                    end = Offset(size.width * 0.68f, size.height * 0.67f),
                    strokeWidth = stroke
                )
                speaker(ink)
            }
            SoundMode.VIBRO -> {
                handset(ink, stroke)
                vibrationWaves(ink, stroke)
            }
        }
    }
}

/** The speaker cone, shared by Sound and Silence. */
private fun DrawScope.speaker(ink: Color) {
    val w = size.width
    val h = size.height
    val bodyLeft = w * 0.30f
    val bodyTop = h * 0.42f
    val bodySize = Size(w * 0.10f, h * 0.16f)
    drawRect(color = ink, topLeft = Offset(bodyLeft, bodyTop), size = bodySize)
    val cone = Path().apply {
        moveTo(bodyLeft + bodySize.width, bodyTop)
        lineTo(w * 0.47f, h * 0.34f)
        lineTo(w * 0.47f, h * 0.66f)
        lineTo(bodyLeft + bodySize.width, bodyTop + bodySize.height)
        close()
    }
    drawPath(cone, ink)
}

/** The two arcs that make a speaker look like it is making a sound. */
private fun DrawScope.waves(ink: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawArc(
        color = ink,
        startAngle = -50f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(w * 0.40f, h * 0.36f),
        size = Size(w * 0.20f, h * 0.28f),
        style = Stroke(width = stroke)
    )
    drawArc(
        color = ink,
        startAngle = -50f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(w * 0.36f, h * 0.28f),
        size = Size(w * 0.32f, h * 0.44f),
        style = Stroke(width = stroke)
    )
}

/** A phone, upright, in outline: the middle of the vibrate glyph. */
private fun DrawScope.handset(ink: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.435f, h * 0.33f),
        size = Size(w * 0.13f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.035f),
        style = Stroke(width = stroke)
    )
}

/** Waves either side of the handset: it is ringing, and you can feel it. */
private fun DrawScope.vibrationWaves(ink: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val cy = h * 0.5f
    val rightEdge = w * 0.565f
    val leftEdge = w * 0.435f
    for (radius in floatArrayOf(w * 0.085f, w * 0.16f)) {
        drawArc(
            color = ink,
            startAngle = -50f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(rightEdge - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = stroke)
        )
        drawArc(
            color = ink,
            startAngle = 130f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(leftEdge - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = stroke)
        )
    }
}

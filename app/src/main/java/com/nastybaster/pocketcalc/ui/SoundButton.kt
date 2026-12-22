package com.nastybaster.pocketcalc.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nastybaster.pocketcalc.SplashSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The launch sound switch: a speaker, with a slash through it when the sound is off.
 *
 * It sits in the header next to the privacy button, because that is the only row of
 * the screen that is not arithmetic. One tap turns the launch sound off and on
 * again, and the choice is remembered.
 *
 * Drawn rather than an icon font, so it matches the rest of the app: the app has no
 * icon dependency, and this is two shapes and two arcs.
 */
@Composable
internal fun SoundButton(
    palette: CalcPalette,
    on: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = if (on) "Launch sound on. Tap to turn it off." else "Launch sound off. Tap to turn it on."
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Canvas(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            // Tap switches the launch sound. A long press plays the clip on the
            // spot and says what happened, which is how a silent launch can be
            // told apart from a quiet phone without a cable and a logcat.
            .pointerInput(on) {
                detectTapGestures(
                    onTap = { onToggle() },
                    onLongPress = {
                        scope.launch {
                            val message = withContext(Dispatchers.IO) { SplashSound.diagnose(context) }
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                )
            }
            .semantics { contentDescription = label }
    ) {
        val w = size.width
        val h = size.height
        val ink = if (on) palette.inkDim else palette.inkFaint
        val stroke = w * 0.055f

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

        if (on) {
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
        } else {
            drawLine(
                color = ink,
                start = Offset(w * 0.34f, h * 0.34f),
                end = Offset(w * 0.66f, h * 0.66f),
                strokeWidth = stroke
            )
        }
    }
}

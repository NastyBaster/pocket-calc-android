package com.nastybaster.pocketcalc.ui.launch

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext

/**
 * Whether the launch animation plays, and the promise that it plays once.
 *
 * The rules, which are the user's:
 *
 *  - a cold start only: the first time the calculator screen is created in a
 *    process, so an app that was in the background and is tapped again opens on
 *    the calculator with nothing in the way;
 *  - never on a rotation: turning the tablet does not re-create the activity (the
 *    manifest handles orientation itself), and if something does re-create it,
 *    [shouldPlay] sees the saved state and says no.
 *
 * Kept as an instance rather than a static flag so a test can make a fresh one
 * and see the rules hold without reaching into global state.
 */
class LaunchGate {

    private var played = false

    /**
     * True the first time in this process, and never again.
     *
     * [isRecreated] is true when Android is re-creating a screen that already
     * existed, which is what a rotation or a process restart with saved state
     * looks like. The animation is for a cold start, so that case gets nothing.
     */
    fun shouldPlay(isRecreated: Boolean): Boolean {
        if (isRecreated) return false
        if (played) return false
        played = true
        return true
    }
}

/** The one gate the app uses: one per process, which is exactly the rule. */
object LaunchSplash {

    private val gate = LaunchGate()

    fun shouldPlay(isRecreated: Boolean): Boolean = gate.shouldPlay(isRecreated)

    /**
     * Some people switch animations off, and a launch screen is an animation.
     * Respecting that is one line and it is the difference between an app that
     * listens and an app that performs at you.
     */
    fun animationsAllowed(context: Context): Boolean {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE)
        }.getOrDefault(1f)
        return scale > 0f
    }
}

/**
 * The animation, playing over whatever is already on screen.
 *
 * It draws on top of the calculator rather than in front of it, so the screen
 * underneath is laid out and drawn in the same first frame: the animation costs
 * its own 500 milliseconds and not a millisecond more.
 */
@Composable
fun LaunchSplashOverlay(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    var tMs by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        var startNanos = -1L
        while (true) {
            val now = withFrameNanos { it }
            if (startNanos < 0L) startNanos = now
            val elapsed = ((now - startNanos) / 1_000_000L).toInt()
            tMs = elapsed.coerceAtMost(GlitchRenderer.DURATION_MS)
            if (elapsed >= GlitchRenderer.DURATION_MS) break
        }
        onFinished()
    }

    GlitchOverlay(
        tMs = tMs,
        modifier = modifier
            .alpha(fadeAlpha(tMs))
            // For as long as it is on screen it keeps the taps to itself: a key
            // pressed under a splash is a key pressed by accident.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
    )
}

/**
 * The last frames fade the whole thing out, so the calculator is revealed rather
 * than switched to. It happens inside the 500 milliseconds, not after them.
 */
fun fadeAlpha(tMs: Int): Float {
    val fadeStart = GlitchRenderer.DURATION_MS - FADE_MS
    if (tMs <= fadeStart) return 1f
    return (1f - (tMs - fadeStart).toFloat() / FADE_MS).coerceIn(0f, 1f)
}

private const val FADE_MS = 90f

/**
 * One frame of the animation at [tMs], and nothing else: no clock, no state, so
 * the preview tests can ask for any moment of it and get the frame the app would
 * have drawn.
 */
@Composable
fun GlitchOverlay(tMs: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val renderer = remember(context) { GlitchRenderer(context) }
    Canvas(modifier.fillMaxSize()) {
        renderer.draw(this, tMs)
    }
}

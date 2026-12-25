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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.nastybaster.pocketcalc.KeyFeedback
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.SplashSound
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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
fun LaunchSplashOverlay(
    onFinished: () -> Unit,
    mode: SoundMode = SoundMode.SOUND,
    modifier: Modifier = Modifier
) {
    var tMs by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val view = LocalView.current

    LaunchedEffect(Unit) {
        // Wait for the clip before starting, off the main thread, with a ceiling.
        //
        // SoundPool plays nothing at all if the clip has not finished loading, and
        // 8.8 called play a few milliseconds after asking for the load. The window
        // behind this overlay is already showing the clean mark, so a wait of a few
        // hundred milliseconds costs nothing visible; and if the clip never arrives
        // the animation starts anyway, without it, so the splash can never hang.
        // What the chosen mode means right now. A phone on silent turns Sound into
        // Vibrate, so the launch buzzes instead of making noise.
        val effective = KeyFeedback.effective(mode, context)

        if (effective == SoundMode.SOUND) {
            // Normally the trampoline already asked for the decode and this is a
            // no-op. It is here so a start that did not go through the launcher
            // icon - a deep link, a test - still gets a sound instead of a play
            // call against a pool that has nothing in it.
            SplashSound.preload(context)
            val ready = withContext(Dispatchers.IO) { SplashSound.awaitLoaded(LOAD_TIMEOUT_MS) }
            if (ready) SplashSound.play(context, true)
        }
        // The pulse lands with frame zero, on the same tick as the sound: one event,
        // not a picture and then a buzz.
        KeyFeedback.launch(view, context, mode)

        var startNanos = -1L
        while (true) {
            val now = withFrameNanos { it }
            if (startNanos < 0L) startNanos = now
            val elapsed = ((now - startNanos) / 1_000_000L).toInt()
            tMs = elapsed.coerceAtMost(SplashFrames.DURATION_MS)
            if (elapsed >= SplashFrames.DURATION_MS) break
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
    val fadeStart = SplashFrames.DURATION_MS - FADE_MS
    if (tMs <= fadeStart) return 1f
    return (1f - (tMs - fadeStart).toFloat() / FADE_MS).coerceIn(0f, 1f)
}

private const val FADE_MS = 90f

/**
 * How long the launch will wait for the sound before starting without it.
 *
 * Left where it was. It looks like a launch cost and it is not one: the trampoline asks
 * for the decode before the splash, so on a normal cold start the clip is already there
 * and the wait returns at once. Shortening the ceiling would only change the case where
 * the decode is slow - the one case where the sound would then be missing, on a cold
 * first launch. The launch sound is a feature he chose, and a missing one is noticed
 * long before a hundred milliseconds of splash is.
 */
private const val LOAD_TIMEOUT_MS = 400L

/**
 * One frame of the animation at [tMs], and nothing else: no clock, no state, so
 * the preview tests can ask for any moment of it and get the frame the app would
 * have drawn.
 */
@Composable
fun GlitchOverlay(tMs: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val frames = remember(context) { SplashFrames(context) }
    val frame = frames.frame(SplashFrames.frameAt(tMs))

    Canvas(modifier.fillMaxSize()) {
        drawRect(Color(SplashFrames.Background), size = size)
        if (frame != null) {
            // The pack drew the mark inside a square frame, so the frame is scaled
            // to whatever makes the mark inside it MARK_WIDTH_DP wide. That is the
            // one size rule: the mark is the same physical size on a phone and on a
            // tablet, and the same size as the mark the window shows before the
            // animation starts, so the handover has nothing to jump.
            val side = (SplashFrames.MARK_WIDTH_DP.dp.toPx() / SplashFrames.MARK_IN_FRAME)
                .coerceAtMost(max(size.width, size.height))
            val left = (size.width - side) / 2f
            val top = (size.height - side) / 2f
            drawImage(
                image = frame,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(frame.width, frame.height),
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(side.roundToInt(), side.roundToInt()),
                filterQuality = FilterQuality.Medium
            )
        }
    }
}

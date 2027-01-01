package com.nastybaster.pocketcalc.ui.launch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import com.nastybaster.pocketcalc.KeyFeedback
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.SplashSound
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
 * The first frame can draw before Compose starts. Post the calculator setup out of
 * the draw pass, then let the wall clock pick the next frame even on a slow phone.
 */
internal class LaunchSplashView(
    context: Context,
    private val mode: SoundMode,
    private val onPrepareCalculator: () -> Unit,
    private val onFinished: (View) -> Unit
) : View(context) {
    private val frames = SplashFrames(context)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val destination = Rect()
    private var startMs = -1L
    private var pendingSound = false
    private var preparationPosted = false

    init {
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val side = (SplashFrames.MARK_WIDTH_DP * resources.displayMetrics.density /
            SplashFrames.MARK_IN_FRAME).roundToInt().coerceAtMost(maxOf(w, h))
        val x = (w - side) / 2
        val y = (h - side) / 2
        destination.set(x, y, x + side, y + side)
    }

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (startMs < 0L) {
            startMs = now
            post {
                if (isAttachedToWindow) {
                    pendingSound = KeyFeedback.effective(mode, context) == SoundMode.SOUND
                    playIfReady()
                    KeyFeedback.launch(this, context, mode)
                }
            }
        }
        val elapsed = (now - startMs).coerceAtMost(SplashFrames.DURATION_MS.toLong()).toInt()
        // Leave the opening burst and the SoundPool callback clear of the first
        // Compose traversal. Use the quieter tail to lay out the calculator.
        if (pendingSound && elapsed < SOUND_WINDOW_MS) playIfReady()
        if (!preparationPosted && elapsed >= PREPARE_MS) {
            preparationPosted = true
            post { if (isAttachedToWindow) onPrepareCalculator() }
        }
        if (elapsed >= SplashFrames.DURATION_MS) {
            post { if (isAttachedToWindow) onFinished(this) }
            return
        }
        canvas.drawColor(SplashFrames.Background)
        frames.frame(SplashFrames.frameAt(elapsed))?.let {
            canvas.drawBitmap(it, null, destination, paint)
        }
        alpha = fadeAlpha(elapsed)
        postInvalidateOnAnimation()
    }

    private fun playIfReady() {
        if (pendingSound && SplashSound.isReady()) {
            pendingSound = false
            SplashSound.play(context, true)
        }
    }
}

fun fadeAlpha(tMs: Int): Float {
    val fadeStart = SplashFrames.DURATION_MS - FADE_MS
    if (tMs <= fadeStart) return 1f
    return (1f - (tMs - fadeStart).toFloat() / FADE_MS).coerceIn(0f, 1f)
}

private const val SOUND_WINDOW_MS = 400
private const val PREPARE_MS = 600
private const val FADE_MS = 90f

package com.nastybaster.pocketcalc

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi

/**
 * What a key does when it is pressed, given the mode the user picked.
 *
 * The ringer rule lives here too: a phone on silent turns Sound into Vibrate
 * rather than making noise. That is the one case where the app overrides the
 * chosen mode, and it overrides it in the quiet direction, which is the only
 * direction that is never rude.
 *
 * ## The two kinds of motor
 *
 * A tablet or a modern phone has a linear actuator (LRA), which moves the moment
 * it is told to: 14 ms is a perfectly good tap there. An older phone has a rotary
 * motor with an off-centre weight, and a rotary motor needs roughly 20 to 30 ms to
 * come up to speed. Below that the shaft barely turns and the phone does not move
 * at all, so a 14 ms pulse that feels crisp on a tablet is silence on a phone.
 * That is what 8.10 did, and it is why the pulses here are longer.
 *
 * The API does not say which kind of motor a device has, so the durations are
 * chosen to work on both: long enough for a rotary motor to produce a real tick,
 * short enough that a linear actuator still reads it as a key rather than an
 * alert.
 */
object KeyFeedback {

    /**
     * The view haptic the keys and the launch use.
     *
     * VIRTUAL_KEY, not KEYBOARD_TAP. They are different effect ids, and a vendor maps
     * each one to whatever it likes: on the Oppo A91 with ColorOS, KEYBOARD_TAP is
     * accepted and produces nothing at all, while VIRTUAL_KEY actually moves the
     * phone. Measured, not guessed: he ran the probe and reported which entries he
     * could feel, and this was one of them.
     */
    private const val VIEW_CONSTANT = HapticFeedbackConstants.VIRTUAL_KEY

    /**
     * A key. 24 ms is the short end of the rotary motor's spin-up, and still a
     * tap rather than a buzz on an actuator.
     */
    private const val KEY_MS = 24L

    /**
     * The launch, on the same tick as the glitch and the sound. A little longer
     * than a key: it is one event rather than a run of them, and it should register
     * in the hand without becoming the notification it is not.
     */
    private const val LAUNCH_MS = 30L

    /**
     * A key, in one place: the hand first, the ear immediately after.
     *
     * The order used to be the other way round, and it did not matter either way: the
     * gap Anton felt was not the order of the two calls, it was the media path's
     * output latency behind the click. Both calls return in well under a millisecond;
     * the sound then spent tens of milliseconds reaching the speaker while the motor
     * was already moving.
     *
     * The click is now on the platform's UI-sound path (see KeySound), which is the
     * low-latency one, so the two land together. The haptic is asked for first so that
     * the motor's spin-up overlaps the audio being mixed rather than following it.
     */
    fun press(view: View, context: Context, mode: SoundMode) {
        val started = System.nanoTime()
        var route: ClickRoute? = null
        when (effective(mode, context)) {
            // Sound is Vibrate plus audio: the finger feels the key and the ear
            // hears it. Silence is the only mode with no feedback at all.
            SoundMode.SOUND -> {
                haptic(view, context, KEY_MS)
                route = click(view, context)
            }
            SoundMode.VIBRO -> haptic(view, context, KEY_MS)
            SoundMode.SILENCE -> Unit
        }
        // Debug builds only: how long the two calls themselves took, and which road the
        // click took, so the next report about a silent key carries a log line instead of
        // an ear. Nothing is shown on screen, and a release build does not compile it.
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            Log.d(
                "KeyFeedback",
                "press dispatched in ${(System.nanoTime() - started) / 1000} us, " +
                    "click ${route?.name ?: "none"} (system sound effects " +
                    "${if (soundEffectsEnabled(context)) "on" else "off"}, view " +
                    "${if (view.isSoundEffectsEnabled) "on" else "off"}, clip " +
                    "${if (KeySound.isReady()) "ready" else "loading"})"
            )
        }
    }

    /**
     * The click, on the platform's own key-click path.
     *
     * This is what the system keyboard does: the view asks the platform for
     * SoundEffectConstants.CLICK and the system plays it from a track it already has
     * open. It is the shortest route a key sound can take through this app, and it is
     * the one that has been tuned by the vendor for its own dialer and keyboard.
     *
     * The SoundPool it replaces was preloaded and cheap to call, but every click still
     * crossed into the media audio stack and waited there, which is why the hand felt
     * the key before the ear heard it.
     *
     * Silence is honoured before this is reached - [press] reads the mode first - so
     * this never makes a sound the user turned off. The trade, and it is real: the
     * click now also follows the phone's own touch-sound setting and the system's
     * effect volume, because that is the track it plays on. A phone with touch sounds
     * switched off system-wide will not click even in Sound mode.
     */
    private fun click(view: View, context: Context): ClickRoute? {
        if (!AppAudio.isAudible(context)) return null
        val route = clickRoute(
            soundEffectsEnabled = soundEffectsEnabled(context),
            // The view has a switch of its own, and it can be off while the system
            // setting reads on: then playSoundEffect does nothing at all.
            viewSoundEffectsEnabled = view.isSoundEffectsEnabled,
            // A press that lands before the clip is decoded takes the platform road
            // instead of going silent while the pool finishes loading.
            clipReady = KeySound.isReady()
        )
        when (route) {
            ClickRoute.PLATFORM -> view.playSoundEffect(SoundEffectConstants.CLICK)
            ClickRoute.APP_CLIP -> KeySound.play(context)
        }
        return route
    }

    /**
     * Whether the platform will actually play a sound effect on this phone.
     *
     * This is the setting that made a key silent while the splash and the vibration
     * still worked: playSoundEffect hands the click to the platform's touch-sound
     * track, and the platform plays nothing on that track when sound effects are
     * switched off. Read fresh on every press, because it can be changed while the
     * app is open. Missing or unreadable means "on", which is the platform default.
     */
    private fun soundEffectsEnabled(context: Context): Boolean = runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SOUND_EFFECTS_ENABLED,
            1
        ) == 1
    }.getOrDefault(true)

    /**
     * One pulse for the launch.
     *
     * One short pulse, not a pattern and not a double tap: a pattern at app open
     * reads as a notification, which is the one thing this is not.
     */
    fun launch(view: View, context: Context, mode: SoundMode) {
        if (effective(mode, context) == SoundMode.SILENCE) return
        haptic(view, context, LAUNCH_MS)
    }

    /**
     * The system's own haptic path first, the motor second.
     *
     * A view's haptic feedback goes through the window manager, the same road the
     * system keyboard takes for vibrate-on-touch, and it is the road a phone that
     * blocks direct motor access - ColorOS, for one - still allows. The Vibrator
     * API is the fallback for the case where that path is refused: a device with no
     * haptic implementation behind it, or a view that is not attached.
     *
     * ## Which road first depends on the Android version
     *
     * Below Android 13 the view is asked first, with
     * [HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING]: Vibrate is an explicit
     * choice, and that flag lets it stand even when the user has touch vibration off
     * system-wide. From Android 13 (API 33) the platform ignores that flag for
     * ordinary apps - only privileged apps may override the user's touch-feedback
     * setting - so there the motor is the primary road and the view is the fallback.
     */
    fun haptic(view: View, context: Context, millis: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val motor = try {
                attempt(context, millis)
                true
            } catch (refused: RuntimeException) {
                false
            }
            if (!motor) viewHaptic(view, ignoreGlobalSetting = false)
            return
        }
        if (!viewHaptic(view, ignoreGlobalSetting = true)) vibrate(context, millis)
    }

    /** The keyboard's road. Returns whether the window manager accepted the request. */
    private fun viewHaptic(view: View, ignoreGlobalSetting: Boolean): Boolean {
        val flags = if (ignoreGlobalSetting) {
            @Suppress("DEPRECATION")
            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
        } else {
            0
        }
        return try {
            view.performHapticFeedback(VIEW_CONSTANT, flags)
        } catch (refused: RuntimeException) {
            false
        }
    }

    /** The mode as it actually applies right now. */
    fun effective(mode: SoundMode, context: Context): SoundMode =
        if (mode == SoundMode.SOUND && !AppAudio.isAudible(context)) SoundMode.VIBRO else mode

    /**
     * Vibrate once, directly through the Vibrator API: the fallback road.
     *
     * This is what runs when the view refuses, and the primary road on Android 13
     * and later, where the platform will not let an ordinary app ignore the user's
     * touch-feedback setting. It is also the only road that works at all on a phone
     * that accepts the view's haptics and quietly maps them to nothing.
     *
     * On a motor with amplitude control the pulse is a short waveform that ramps up
     * through five steps, so a rotary motor has something to build on instead of
     * being told "full power" for a few milliseconds and asked to be finished. On a
     * motor without amplitude control the plain vibrate(ms) call is used: an effect
     * carrying amplitudes that the device cannot honour is exactly the kind of thing
     * some OEM builds drop on the floor.
     */
    fun vibrate(context: Context, millis: Long) {
        try {
            attempt(context, millis)
        } catch (refused: RuntimeException) {
            // A motor the system will not let us use is not worth crashing over.
        }
    }

    /** The call itself, allowed to throw, so the diagnostic can report what happened. */
    private fun attempt(context: Context, millis: Long) {
        val vibrator = vibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O -> {
                @Suppress("DEPRECATION")
                vibrator.vibrate(millis)
            }
            vibrator.hasAmplitudeControl() -> vibrator.vibrate(ramped(millis))
            else -> {
                @Suppress("DEPRECATION")
                vibrator.vibrate(millis)
            }
        }
    }

    /**
     * Ask the system to play one of its own effects, through the motor.
     *
     * `VibrationEffect.createPredefined` is the Vibrator API's way of saying "do
     * what you do for a click", rather than "run the motor for n milliseconds". If a
     * vendor maps its prebaked effects to real patterns, this is the road that
     * reaches them.
     */
    fun predefined(context: Context, effect: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val vibrator = vibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createPredefined(effect))
    }

    /**
     * Five steps from a third of full power to full, over [millis].
     *
     * The amplitudes rise so the motor is never asked for its maximum from a
     * standstill; the durations are all non-zero, so on a device that ignores
     * amplitudes the whole thing is simply one continuous pulse.
     */
    @RequiresApi(Build.VERSION_CODES.O)
    private fun ramped(millis: Long): VibrationEffect {
        val step = (millis / 5).coerceAtLeast(1L)
        return VibrationEffect.createWaveform(
            longArrayOf(0, step, step, step, step, step),
            intArrayOf(0, 80, 140, 200, 255, 255),
            -1
        )
    }

    /**
     * What the phone says about its own motor, and what happened when we used it.
     *
     * Written for the long-press diagnostic, to be read off the screen by someone
     * holding the phone. It answers the question the code cannot: whether the app
     * can reach a motor at all. If this says there is a vibrator, it has amplitude
     * control and the call went through, and the phone still does not move, then the
     * app is not the problem - the system is dropping it.
     */
    fun describe(context: Context): String {
        val device = "${Build.MANUFACTURER} ${Build.MODEL}, API ${Build.VERSION.SDK_INT}"
        val vibrator = vibrator(context) ?: return "No vibrator service. $device"
        val amplitude = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()
        val id = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { vibrator.id }.getOrDefault(-1)
        } else {
            -1
        }
        return "Vibrator ${if (vibrator.hasVibrator()) "present" else "missing"}, " +
            "amplitude ${if (amplitude) "yes" else "no"}, id $id. $device"
    }

    /**
     * The same two roads as [haptic], reported instead of taken silently.
     *
     * This is the line that settles a phone like the Oppo: if the view path accepts
     * the request, the app has done everything a system keyboard does and the rest
     * is the phone. If it refuses and the motor fallback goes through, the phone is
     * blocking one road and not the other.
     */
    fun hapticAndReport(view: View, context: Context, millis: Long): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val motor = try {
                attempt(context, millis)
                "motor accepted ${millis}ms"
            } catch (refused: RuntimeException) {
                "motor threw ${refused.javaClass.simpleName}"
            }
            val fallback = if (motor.startsWith("motor accepted")) {
                ""
            } else {
                val accepted = viewHaptic(view, ignoreGlobalSetting = false)
                if (accepted) ", view accepted" else ", view refused too"
            }
            return "Haptic: $motor$fallback. ${describe(context)}"
        }
        return if (viewHaptic(view, ignoreGlobalSetting = true)) {
            "VIRTUAL_KEY view accepted ${millis}ms. ${describe(context)}"
        } else {
            "Haptic: view refused, fallback. ${buzzAndReport(context, millis)}"
        }
    }

    /**
     * Fire the production haptic once and describe it, for the long press.
     *
     * One press, one line: which mode is on, which mode it actually resolves to, what
     * the view answered, and what the phone says about its motor. Enough to diagnose
     * a silent phone in one gesture, without shipping a twelve-entry sweep in a
     * production build.
     */
    fun pressReport(view: View, context: Context, mode: SoundMode): String {
        val effective = effective(mode, context)
        if (effective == SoundMode.SILENCE) {
            return "Mode Silence: nothing fires by design. ${describe(context)}"
        }
        val change = if (effective == mode) "" else " (ringer silent, so Vibrate)"
        return "Mode ${mode.label}$change. " + hapticAndReport(view, context, KEY_MS)
    }

    /** [describe], then use the motor once and say whether the call went through. */
    fun buzzAndReport(context: Context, millis: Long): String {
        val facts = describe(context)
        if (facts.startsWith("Vibrator missing") || facts.startsWith("No vibrator")) return facts
        val result = try {
            attempt(context, millis)
            "Buzzed ${millis}ms."
        } catch (refused: RuntimeException) {
            "Call threw ${refused.javaClass.simpleName}."
        }
        return "$facts $result"
    }

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
}

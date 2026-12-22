package com.nastybaster.pocketcalc

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * What a key does when it is pressed, given the mode the user picked.
 *
 * The ringer rule lives here too: a phone on silent turns Sound into Vibrate
 * rather than making noise. That is the one case where the app overrides the
 * chosen mode, and it overrides it in the quiet direction, which is the only
 * direction that is never rude.
 */
object KeyFeedback {

    /** Short enough to feel like a key, long enough to register. */
    private const val VIBRATION_MS = 14L

    /**
     * The pulse that goes with the glitch. A little longer than a key, because the
     * launch is one event rather than a run of them, and a single 14 ms pulse at app
     * open is easy to miss in the hand.
     */
    private const val LAUNCH_MS = 18L

    fun press(context: Context, mode: SoundMode) {
        when (effective(mode, context)) {
            // Sound is Vibrate plus audio: the finger feels the key and the ear
            // hears it. Silence is the only mode with no feedback at all.
            SoundMode.SOUND -> {
                KeySound.play(context)
                vibrate(context, VIBRATION_MS)
            }
            SoundMode.VIBRO -> vibrate(context, VIBRATION_MS)
            SoundMode.SILENCE -> Unit
        }
    }

    /**
     * One pulse for the launch, on the same tick as the glitch and the sound.
     *
     * One short pulse, not a pattern and not a double tap: a pattern at app open
     * reads as a notification, which is the one thing this is not.
     */
    fun launch(context: Context, mode: SoundMode) {
        if (effective(mode, context) == SoundMode.SILENCE) return
        vibrate(context, LAUNCH_MS)
    }

    /** The mode as it actually applies right now. */
    fun effective(mode: SoundMode, context: Context): SoundMode =
        if (mode == SoundMode.SOUND && !AppAudio.isAudible(context)) SoundMode.VIBRO else mode

    /**
     * Vibrate once, directly through the Vibrator API.
     *
     * Not HapticFeedbackConstants.KEYBOARD_TAP: that goes through the view's
     * haptics, which the system can suppress (touch vibration off, battery saver,
     * some keyboards), and Vibro here is an explicit choice by the user rather
     * than a decoration the system is allowed to drop.
     *
     * VibrationEffect is API 26; below that the deprecated vibrate(ms) is the same
     * thing without an amplitude.
     */
    fun vibrate(context: Context, millis: Long = VIBRATION_MS) {
        val vibrator = vibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(millis)
        }
    }

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
}

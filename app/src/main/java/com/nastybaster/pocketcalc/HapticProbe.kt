package com.nastybaster.pocketcalc

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * The measuring stick for a phone that says yes and does nothing.
 *
 * The Oppo A91 reports that the haptic request was accepted and then produces no
 * vibration at all, while the phone's own touch feedback buzzes. ColorOS logs the
 * request it accepted as `Prebaked{mEffectId=0}`: accepted, routed, and very
 * plausibly mapped to no effect at all.
 *
 * The haptic constants are not one feature. They are a list of effect ids, and the
 * vendor decides what each one plays - so one of them may be a real vibration on
 * this phone while another is nothing. The same is true of the predefined effects,
 * which are the system's own click sounds in vibration form.
 *
 * So instead of guessing, this fires one entry per long press and says on screen
 * which one it just fired and what the call answered. He presses until something
 * moves; that name is the answer, and it becomes the one the keys use.
 */
object HapticProbe {

    private const val RAW = 0
    private const val CONSTANT = 1
    private const val PREDEFINED = 2

    private class Probe(val name: String, val kind: Int, val id: Int)

    private fun probes(): List<Probe> = buildList {
        add(Probe("KEYBOARD_TAP", CONSTANT, HapticFeedbackConstants.KEYBOARD_TAP))
        add(Probe("VIRTUAL_KEY", CONSTANT, HapticFeedbackConstants.VIRTUAL_KEY))
        add(Probe("CLOCK_TICK", CONSTANT, HapticFeedbackConstants.CLOCK_TICK))
        add(Probe("CONTEXT_CLICK", CONSTANT, HapticFeedbackConstants.CONTEXT_CLICK))
        add(Probe("LONG_PRESS", CONSTANT, HapticFeedbackConstants.LONG_PRESS))
        add(Probe("TEXT_HANDLE_MOVE", CONSTANT, HapticFeedbackConstants.TEXT_HANDLE_MOVE))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(Probe("CONFIRM", CONSTANT, HapticFeedbackConstants.CONFIRM))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Probe("GESTURE_END", CONSTANT, HapticFeedbackConstants.GESTURE_END))
        }
        // The system's own click effects: the closest thing to "play what the
        // keyboard plays" that the Vibrator API can ask for.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Probe("PREDEFINED_CLICK", PREDEFINED, VibrationEffect.EFFECT_CLICK))
            add(Probe("PREDEFINED_HEAVY_CLICK", PREDEFINED, VibrationEffect.EFFECT_HEAVY_CLICK))
            add(Probe("PREDEFINED_DOUBLE_CLICK", PREDEFINED, VibrationEffect.EFFECT_DOUBLE_CLICK))
            add(Probe("PREDEFINED_TICK", PREDEFINED, VibrationEffect.EFFECT_TICK))
        }
        add(Probe("VIBRATOR 60ms", RAW, 0))
    }

    private var index = 0

    /**
     * Fire the next entry and describe it.
     *
     * Called on the main thread from the long press, so the call happens where a
     * view expects it. The mode is in the line on purpose: it proves on every
     * screenshot that the app was not in Silence, which is the other way a press can
     * produce nothing.
     */
    fun fire(view: View, context: Context, mode: SoundMode): String {
        val list = probes()
        val current = index % list.size
        val probe = list[current]
        val next = list[(current + 1) % list.size]
        val result = when (probe.kind) {
            RAW -> KeyFeedback.buzzAndReport(context, 60L)
            PREDEFINED -> predefined(context, probe.id)
            else -> constant(view, probe.id)
        }
        index = (current + 1) % list.size
        return "Mode ${mode.label}. ${current + 1}/${list.size} ${probe.name}: $result. " +
            "Hold again: ${next.name}."
    }

    private fun constant(view: View, id: Int): String {
        val accepted = try {
            @Suppress("DEPRECATION")
            view.performHapticFeedback(id, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
        } catch (refused: RuntimeException) {
            false
        }
        return if (accepted) "accepted" else "refused"
    }

    private fun predefined(context: Context, effect: Int): String = try {
        KeyFeedback.predefined(context, effect)
        "called"
    } catch (refused: RuntimeException) {
        "threw ${refused.javaClass.simpleName}"
    }
}

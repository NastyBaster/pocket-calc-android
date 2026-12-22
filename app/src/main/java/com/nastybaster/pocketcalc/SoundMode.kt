package com.nastybaster.pocketcalc

/**
 * How the app sounds, chosen by the user with one cycling control.
 *
 * Three states rather than a switch, because "off" was never one thing: a phone
 * that should stay quiet and a phone that should answer your thumb are different
 * wishes, and the second one is what people mean when they mute a game but still
 * want to feel it.
 */
enum class SoundMode {

    /** Launch sound and key clicks. */
    SOUND,

    /** Nothing. No sound and no vibration. */
    SILENCE,

    /** No sound, and every key gives a short vibration. */
    VIBRO;

    /** The next mode in the cycle: Sound, Silence, Vibrate, Sound. */
    fun next(): SoundMode = when (this) {
        SOUND -> SILENCE
        SILENCE -> VIBRO
        VIBRO -> SOUND
    }

    /** For the accessibility label and the diagnostic. */
    val label: String
        get() = when (this) {
            SOUND -> "Sound"
            SILENCE -> "Silence"
            VIBRO -> "Vibrate"
        }
}

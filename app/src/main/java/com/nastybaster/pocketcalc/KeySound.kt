package com.nastybaster.pocketcalc

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import kotlin.random.Random

/**
 * The click the keys make.
 *
 * ## Why this is shaped the way it is
 *
 * A key sound lives or dies on latency. Two things decide it:
 *
 *  - the clip is decoded before the first press, not on it. [preload] is called
 *    from the trampoline and again from the calculator screen, so by the time a
 *    finger lands the sample is already in memory and [play] only hands it to the
 *    mixer;
 *  - the sound starts on press-down, not on release. Waiting for the tap to
 *    complete would add the whole press duration to what the ear hears as lag.
 *
 * [MAX_STREAMS] is well above what one thumb can produce: at 32 ms per click,
 * eight streams is eight clicks on top of each other, so a fast run of digits
 * overlaps the tails instead of cutting the previous click off.
 *
 * Each press is played at a slightly different rate, [PITCH_LOW] to
 * [PITCH_LOW] + [PITCH_SPAN]. One sample repeated ten times sounds like a machine;
 * the same sample at ten near-identical pitches sounds like a keyboard. The range
 * is narrow on purpose - wider and it starts to sound like a slot machine.
 */
object KeySound {

    private const val TAG = "KeySound"

    /** Clicks that can overlap. One thumb, 32 ms each: eight is generous. */
    private const val MAX_STREAMS = 8

    /** Lowest playback rate, and how far above it a press can land. */
    private const val PITCH_LOW = 0.94f
    private const val PITCH_SPAN = 0.12f

    @Volatile
    private var pool: SoundPool? = null

    @Volatile
    private var soundId = 0

    @Volatile
    private var loaded = false

    private val random = Random(System.nanoTime())

    /** Decode the click now, so the first press has nothing to wait for. */
    @Synchronized
    fun preload(context: Context) {
        if (pool != null) return
        // USAGE_ASSISTANCE_SONIFICATION, not USAGE_MEDIA.
        //
        // A key click is a UI sound, and the platform treats it as one: this usage is
        // eligible for the fast audio path and is mixed with the rest of the system's
        // interface sounds, which is a fraction of the output latency of the media
        // path. That latency is the whole reason this changed - a click on the media
        // path lands tens of milliseconds after the finger, while the haptic it is
        // supposed to land with is already there, which is exactly the "vibrating
        // before the sound" Anton reported.
        //
        // The consequence, and it is the right one: the click now follows the system's
        // UI-sound volume rather than the media volume. A phone with its touch sounds
        // turned down is a phone that does not want key clicks.
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val soundPool = SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(attributes)
            .build()
        soundPool.setOnLoadCompleteListener { _, _, status ->
            loaded = status == 0
            Log.i(TAG, "load complete, status=$status")
        }
        soundId = soundPool.load(context.applicationContext, R.raw.key_click, 1)
        pool = soundPool
    }

    /**
     * Play one click, if the phone is not silent.
     *
     * Called from the press-down handler, so it does as little as it can: the
     * app's switch is read by the caller, the ringer check is one local read, and
     * the clip is already decoded.
     */
    /**
     * True when a press can be played right now: the pool exists and its clip has
     * finished decoding. False in the first moments of a cold start, which is the
     * window where the caller takes the platform click instead of going silent.
     */
    fun isReady(): Boolean = pool != null && loaded

    fun play(context: Context) {
        if (!AppAudio.isAudible(context)) return
        val soundPool = pool
        if (soundPool == null) {
            // Nothing decoded yet: this press is lost, but the next one will not be.
            preload(context)
            return
        }
        if (!loaded) return
        val rate = PITCH_LOW + random.nextFloat() * PITCH_SPAN
        soundPool.play(soundId, 1f, 1f, 1, 0, rate)
    }
}

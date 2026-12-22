package com.nastybaster.pocketcalc

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.view.View
import android.util.Log
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * The short sound that goes with the launch animation.
 *
 * ## Why this is shaped the way it is
 *
 * SoundPool loads asynchronously and [SoundPool.play] on a clip that has not
 * finished loading does not throw: it returns 0 and plays nothing. Version 8.8
 * called play a few milliseconds after preload and heard silence on both of the
 * user's devices, which is exactly what that failure looks like.
 *
 * Worse, the "loaded" flag was a plain Boolean written from SoundPool's callback
 * thread and read on the main thread. Without any synchronisation the main thread
 * is allowed to keep seeing the old value forever, so the sound could stay silent
 * even when the load had long finished.
 *
 * So: a [CountDownLatch] carries the signal between the threads, the flag is
 * volatile as well, and [awaitLoaded] lets the caller wait for the clip instead of
 * guessing. The caller waits off the main thread with a timeout, and starts the
 * animation whether or not the sound is ready, so a slow or broken decode can
 * never hold the app on its splash.
 *
 * ## The other decisions
 *
 *  - SoundPool, not MediaPlayer: the clip is decoded once and played from memory,
 *    so pressing the icon does not pay for a decoder starting up.
 *  - Media volume with a sonification content type, and no audio focus request:
 *    it plays at the volume the user expects media at, and mixes over music
 *    instead of ducking it.
 *  - On silent it does not play at all.
 */
object SplashSound {

    private const val TAG = "SplashSound"

    @Volatile
    private var pool: SoundPool? = null

    @Volatile
    private var soundId = 0

    @Volatile
    private var loaded = false

    @Volatile
    private var lastStatus = Int.MIN_VALUE

    private var latch = CountDownLatch(1)

    /** Decode the clip now, so the first play has nothing to wait for. */
    @Synchronized
    fun preload(context: Context) {
        if (pool != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val soundPool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(attributes)
            .build()
        val newLatch = CountDownLatch(1)
        soundPool.setOnLoadCompleteListener { _, _, status ->
            loaded = status == 0
            lastStatus = status
            newLatch.countDown()
            Log.i(TAG, "load complete, status=$status")
        }
        latch = newLatch
        soundId = soundPool.load(context.applicationContext, R.raw.splash_glitch, 1)
        pool = soundPool
        Log.i(TAG, "preload started, soundId=$soundId")
    }

    /**
     * Wait for the clip to be ready, off the main thread.
     *
     * Returns true if it loaded within [timeoutMs]. The caller uses this to start
     * the animation and the sound on the same tick, and to start the animation
     * alone if the sound is never going to arrive.
     */
    fun awaitLoaded(timeoutMs: Long): Boolean {
        if (loaded) return true
        val ready = try {
            latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
        Log.i(TAG, "awaitLoaded(${timeoutMs}ms) -> ready=$ready loaded=$loaded")
        return ready && loaded
    }

    /**
     * Play it, if the user wants it and the phone is not on silent.
     *
     * Returns the SoundPool stream id, which is 0 when nothing started. The id is
     * logged so a silent launch can be told apart from a launch that never tried.
     */
    fun play(context: Context, enabled: Boolean): Boolean {
        if (!enabled) {
            Log.i(TAG, "not playing: switched off")
            return false
        }
        if (!isAudible(context)) {
            Log.i(TAG, "not playing: ringer is silent")
            return false
        }
        preload(context)
        val stream = pool?.play(soundId, 1f, 1f, 1, 0, 1f) ?: 0
        Log.i(TAG, "play -> stream=$stream (soundId=$soundId, loaded=$loaded)")
        return stream != 0
    }

    /**
     * Play it and say what happened, for the long-press on the sound button.
     *
     * This is the answer to a launch that stays silent: it reports whether the clip
     * decoded at all, what [SoundPool.play] returned, the mode the user picked, and
     * the two settings that can swallow a sound that did play - the ringer and the
     * media volume. It is meant to be read off the screen by someone holding the
     * phone, with no computer and no logcat in the way.
     *
     * It does what the current mode does, not more: Sound plays, Vibrate buzzes,
     * Silence stays quiet. A test that broke the rule it is testing would be worse
     * than no test.
     */
    fun diagnose(context: Context, mode: SoundMode, view: View): String {
        preload(context)
        val ready = awaitLoaded(1500L)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val volume = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: -1
        val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: -1
        val ringer = when (audio?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "silent"
            AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
            AudioManager.RINGER_MODE_NORMAL -> "normal"
            else -> "unknown"
        }
        val settings = "Mode ${mode.label}. Media volume $volume/$max, ringer $ringer."
        if (!ready) {
            val status = if (lastStatus == Int.MIN_VALUE) "no callback" else lastStatus.toString()
            return "Clip did not decode (load status $status). $settings"
        }
        return when (KeyFeedback.effective(mode, context)) {
            SoundMode.SILENCE ->
                "Clip decoded, nothing played. $settings ${KeyFeedback.describe(context)}"
            SoundMode.VIBRO ->
                "Clip decoded. $settings ${KeyFeedback.hapticAndReport(view, context, 60L)}"
            SoundMode.SOUND -> {
                val stream = pool?.play(soundId, 1f, 1f, 1, 0, 1f) ?: 0
                Log.i(TAG, "diagnose -> stream=$stream volume=$volume/$max ringer=$ringer")
                val sound = if (stream == 0) {
                    "Clip decoded but play returned 0."
                } else {
                    "Clip decoded, playing (stream $stream)."
                }
                "$sound $settings ${KeyFeedback.hapticAndReport(view, context, 60L)}"
            }
        }
    }

    /** Silent ringer mode means silent: no launch sound, whatever the setting says. */
    fun isAudible(context: Context): Boolean = AppAudio.isAudible(context)

    /** Give the memory back once the launch is over. */
    @Synchronized
    fun release() {
        pool?.release()
        pool = null
        loaded = false
        soundId = 0
        latch = CountDownLatch(1)
    }
}

package com.nastybaster.pocketcalc

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool

/**
 * The short sound that goes with the launch animation.
 *
 * Three decisions worth knowing about, because each of them is a way this could
 * annoy someone:
 *
 *  - It is a [SoundPool] stream, not a MediaPlayer. SoundPool decodes the clip
 *    once, at [preload], and plays it from memory, so pressing the icon does not
 *    pay for a decoder starting up. MediaPlayer would.
 *  - The attributes are media volume with a sonification content type, and no
 *    audio focus is ever requested. It plays at the volume the user expects media
 *    at, and it mixes over whatever is already playing instead of ducking it. A
 *    launch sound that pauses someone's music is a bug.
 *  - It obeys the ringer mode. On silent it does not play at all, which is the one
 *    case where a sound is not a flourish but an interruption.
 *
 * The sound is a singleton because the two things that touch it live in different
 * activities: the trampoline preloads it, the calculator plays it.
 */
object SplashSound {

    private var pool: SoundPool? = null
    private var soundId = 0
    private var loaded = false

    /** Decode the clip now, so the first play has nothing to wait for. */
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
        soundPool.setOnLoadCompleteListener { _, _, status -> loaded = status == 0 }
        soundId = soundPool.load(context.applicationContext, R.raw.splash_glitch, 1)
        pool = soundPool
    }

    /**
     * Play it, if the user wants it and the phone is not on silent.
     *
     * Returns false when nothing was played, so "played" and "did not" can be told
     * apart rather than guessed at.
     */
    fun play(context: Context, enabled: Boolean): Boolean {
        if (!enabled) return false
        if (!isAudible(context)) return false
        preload(context)
        if (!loaded) return false
        return pool?.play(soundId, 1f, 1f, 1, 0, 1f)?.let { it != 0 } ?: false
    }

    /** Silent ringer mode means silent: no launch sound, whatever the setting says. */
    fun isAudible(context: Context): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        return audio.ringerMode != AudioManager.RINGER_MODE_SILENT
    }

    /** Give the memory back once the launch is over. */
    fun release() {
        pool?.release()
        pool = null
        loaded = false
        soundId = 0
    }
}

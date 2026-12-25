package com.nastybaster.pocketcalc

import android.content.Context
import android.media.AudioManager

/**
 * The one rule every sound in the app follows.
 *
 * Silent means silent: a phone on silent does not make a launch sting or a key
 * click, whatever the app's own switch says. Vibrate is not silent, so it plays.
 *
 * Kept in one place so the launch sound and the keys cannot drift apart: two
 * copies of this check would eventually disagree, and the disagreement would be
 * audible.
 */
internal object AppAudio {

    /**
     * The AudioManager, looked up once.
     *
     * This is read on every key press, in the same breath as the click it guards, so
     * the service lookup is not worth repeating - only the ringer mode itself has to
     * be read fresh, because it can change between one press and the next.
     */
    @Volatile
    private var audio: AudioManager? = null

    fun isAudible(context: Context): Boolean {
        val manager = audio ?: (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
            ?.also { audio = it }
            ?: return true
        return manager.ringerMode != AudioManager.RINGER_MODE_SILENT
    }
}

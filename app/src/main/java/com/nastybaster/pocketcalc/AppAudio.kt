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

    fun isAudible(context: Context): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        return audio.ringerMode != AudioManager.RINGER_MODE_SILENT
    }
}

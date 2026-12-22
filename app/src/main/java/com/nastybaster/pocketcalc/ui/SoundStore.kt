package com.nastybaster.pocketcalc.ui

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import com.nastybaster.pocketcalc.SoundMode

/**
 * How the app sounds. Same preferences file as the theme, a different key, so the
 * app still has one place on the phone where its settings live.
 *
 * ## The migration
 *
 * Up to 8.9 this was a boolean: launch sound on or off. It is now three modes.
 * Anyone who had it on becomes Sound and anyone who had it off becomes Silence,
 * which is what they chose; nobody is quietly moved into a mode that makes noise.
 * The old key is left in the file rather than removed, so a downgrade still finds
 * a setting it understands.
 */
class SoundStore(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): SoundMode {
        val stored = prefs.getString(KEY_MODE, null)
        if (stored != null) {
            SoundMode.values().firstOrNull { it.name == stored }?.let { return it }
        }
        val migrated = if (prefs.getBoolean(KEY_LAUNCH_SOUND, true)) SoundMode.SOUND else SoundMode.SILENCE
        save(migrated)
        return migrated
    }

    fun save(mode: SoundMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }

    private companion object {
        const val KEY_MODE = "sound_mode"

        /** 8.9 and earlier. Read once, for the migration above. */
        const val KEY_LAUNCH_SOUND = "launch_sound"
    }
}

/**
 * The mode as it applies to anything that draws a key.
 *
 * The keys fire their own feedback from inside themselves, so the mode has to
 * reach them without being threaded through every layout and every key type. One
 * provider at the top of the screen, one read at the key, and adding a key never
 * means remembering to pass it along.
 */
val LocalSoundMode = compositionLocalOf { SoundMode.SOUND }

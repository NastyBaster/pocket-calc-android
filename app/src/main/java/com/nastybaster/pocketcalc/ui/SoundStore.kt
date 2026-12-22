package com.nastybaster.pocketcalc.ui

import android.content.Context

/**
 * Whether the launch sound is on. On by default: it is part of the launch, and a
 * switch that starts off would never be found.
 *
 * Same preferences file as the theme, a different key, so the app still has one
 * place on the phone where its settings live.
 */
class SoundStore(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): Boolean = prefs.getBoolean(KEY_LAUNCH_SOUND, true)

    fun save(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LAUNCH_SOUND, enabled).apply()
    }

    private companion object {
        const val KEY_LAUNCH_SOUND = "launch_sound"
    }
}

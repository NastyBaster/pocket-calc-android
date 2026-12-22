package com.nastybaster.pocketcalc.ui

import android.content.Context

/**
 * Whether the status bar stays hidden.
 *
 * On by default, because that is what he asked for: the calculator is the whole
 * screen, and nothing on it needs the clock or the battery. Same preferences file as
 * the theme and the sound mode, so the app still has one place on the phone where its
 * settings live.
 *
 * The navigation bar is deliberately not part of this. His phone uses the three
 * buttons, and hiding those turns leaving the app into a swipe, which is a cost a
 * calculator he opens all day should not pay.
 */
class FullScreenStore(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): Boolean = prefs.getBoolean(KEY_FULL_SCREEN, true)

    fun save(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FULL_SCREEN, enabled).apply()
    }

    private companion object {
        const val KEY_FULL_SCREEN = "full_screen"
    }
}

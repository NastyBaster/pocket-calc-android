package com.nastybaster.pocketcalc.ui

import android.content.Context

/**
 * Remembers which theme the user picked.
 *
 * SharedPreferences is the simplest thing Android has for a few small values: a
 * named file of key/value pairs, private to this app, kept by the system until
 * the app is uninstalled. One string in, one string out.
 *
 * The name of the theme is what gets stored ("MATRIX"), not its position in the
 * list, so adding a theme later does not shuffle everyone's choice.
 */
class ThemeStore(context: Context) {

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** The saved theme, or Amber the first time the app runs. */
    fun load(): CalcTheme = CalcTheme.fromName(prefs.getString(KEY_THEME, null))

    /** Save the choice. apply() writes in the background, so the button never waits. */
    fun save(theme: CalcTheme) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
    }

    private companion object {
        const val FILE_NAME = "settings"
        const val KEY_THEME = "theme"
    }
}

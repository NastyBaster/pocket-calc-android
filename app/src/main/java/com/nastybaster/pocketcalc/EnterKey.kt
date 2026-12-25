package com.nastybaster.pocketcalc

import android.view.KeyEvent

/**
 * Decides whether Enter on a hardware keyboard means "=" or "press what is focused".
 *
 * The first focusable thing on the page is the menu button, and Android hands it the
 * focus as soon as a keyboard is used. So Enter after 2 + 3 opened the menu. But
 * someone who moves around with Tab or the arrows needs Enter to press the key they
 * moved to. The rule is what they did last: typing makes Enter "=", moving the focus
 * makes it a press.
 */
class EnterKey {
    private var movingFocus = false

    /** Note a key press, and say whether it should calculate. */
    fun isEquals(keyCode: Int): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> return !movingFocus
            KeyEvent.KEYCODE_TAB,
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> movingFocus = true
            // Shift on its own is half of Shift+Tab or of a "+", so it says nothing.
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> Unit
            else -> movingFocus = false
        }
        return false
    }
}

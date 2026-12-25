package com.nastybaster.pocketcalc

import android.view.KeyEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterKeyTest {

    private val enter = EnterKey()

    @Test
    fun `enter after typing is equals`() {
        enter.isEquals(KeyEvent.KEYCODE_3)
        assertTrue(enter.isEquals(KeyEvent.KEYCODE_ENTER))
        assertTrue(enter.isEquals(KeyEvent.KEYCODE_NUMPAD_ENTER))
    }

    @Test
    fun `enter after moving the focus presses what is focused`() {
        enter.isEquals(KeyEvent.KEYCODE_3)
        enter.isEquals(KeyEvent.KEYCODE_TAB)
        enter.isEquals(KeyEvent.KEYCODE_SHIFT_LEFT)
        assertFalse(enter.isEquals(KeyEvent.KEYCODE_ENTER))
    }

    @Test
    fun `typing again makes it equals again`() {
        enter.isEquals(KeyEvent.KEYCODE_DPAD_DOWN)
        enter.isEquals(KeyEvent.KEYCODE_3)
        assertTrue(enter.isEquals(KeyEvent.KEYCODE_ENTER))
    }
}

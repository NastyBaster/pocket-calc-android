package com.nastybaster.pocketcalc

import com.nastybaster.pocketcalc.ui.twoColumnsFit
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A percent result too long to write out is shown with an exponent. */
class DisplayHugePercentTest {

    /** The sequence from the audit: twenty "=" to 1e294, then + 900000000000000 %. */
    private fun hugeShare(): CalcState {
        var state = CalcState()
        fun type(digits: String) = digits.forEach { state = state.reduce(CalcAction.Digit(it)) }
        type("100000000000000")
        state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
        type("100000000000000")
        repeat(20) { state = state.reduce(CalcAction.Equals) }
        state = state.reduce(CalcAction.Op(Operator.ADD))
        type("900000000000000")
        return state.reduce(CalcAction.Percent)
    }

    @Test
    fun `the audit sequence gives the finite share in exponent form`() {
        val state = hugeShare()
        assertEquals(9e306, state.current, 1e292)
        assertEquals("9e306", Display.value(state))
    }

    @Test
    fun `changing its sign keeps the exponent form`() {
        assertEquals("\u22129e306", Display.value(hugeShare().reduce(CalcAction.ToggleSign)))
    }

    @Test
    fun `delete clears it, and typing starts a new number`() {
        val cleared = hugeShare().reduce(CalcAction.Backspace)
        assertEquals("0", Display.value(cleared))
        assertEquals("5", Display.value(cleared.reduce(CalcAction.Digit('5'))))
    }

    @Test
    fun `two menu columns need room for the text`() {
        // His phone on its side, less the navigation bar and the margins.
        assertTrue(twoColumnsFit(720.dp, fontScale = 1f))
        // A phone held upright, whatever the text size.
        assertFalse(twoColumnsFit(328.dp, fontScale = 1f))
        assertFalse(twoColumnsFit(328.dp, fontScale = 2f))
        assertFalse(twoColumnsFit(720.dp, fontScale = 2f))
    }
}

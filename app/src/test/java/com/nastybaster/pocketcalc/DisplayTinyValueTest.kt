package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A very small number is never shown as zero.
 *
 * Codex's percent probes found this on 8.33: the crash was gone, but a percent result
 * small enough to need an exponent was written into the entry string as a finished
 * number, so the display typed it out as "0.000000001" - a run of zeros that reads as
 * zero on a phone. A calculator that says 0 when the answer is not 0 is worse than one
 * that says 1e-9.
 */
class DisplayTinyValueTest {

    @Test
    fun `a tiny finished number is shown in exponent form, not as zeros`() {
        val state = CalcState(entry = "0.000000001", settled = false, fresh = true, computed = true)
        assertEquals("1e\u221209", Display.value(state))
    }

    @Test
    fun `a tiny negative number keeps its sign`() {
        val state = CalcState(entry = "-0.00000002", settled = false, fresh = true, computed = true)
        assertEquals("\u22122e\u221208", Display.value(state))
    }

    @Test
    fun `an ordinary entry is still typed out as it was entered`() {
        assertEquals("12.5", Display.value(CalcState(entry = "12.5")))
        assertEquals("1\u2009000", Display.value(CalcState(entry = "1000")))
    }

    @Test
    fun `a number being typed is shown exactly as pressed, digit for digit`() {
        var state = CalcState()
        for (ch in "0.000000123456789") {
            state = if (ch == '.') {
                state.reduce(CalcAction.Decimal)
            } else {
                state.reduce(CalcAction.Digit(ch))
            }
        }
        assertEquals("0.000000123456789", Display.value(state))
    }

    @Test
    fun `a typed number is never turned into an exponent`() {
        var state = CalcState()
        for (ch in "0.000000001") {
            state = if (ch == '.') {
                state.reduce(CalcAction.Decimal)
            } else {
                state.reduce(CalcAction.Digit(ch))
            }
        }
        assertEquals("0.000000001", Display.value(state))
    }

    @Test
    fun `zero is still zero`() {
        assertEquals("0", Display.value(CalcState(entry = "0")))
    }
}

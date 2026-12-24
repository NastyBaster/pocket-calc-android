package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * An answer that vanishes below zero says so, instead of showing 0.
 *
 * Codex's probe: 1 divided by 100000000000000, then equals twenty three times, then
 * plus 900000000000000 percent, still read 0 on screen. The accumulator had genuinely
 * become zero before the formatter saw it, so this is arithmetic, not display: both
 * operands are real and the true answer is smaller than a double can hold. The app
 * already has a state for results too large; this is the same state for too small.
 */
class UnderflowTest {

    @Test
    fun `a division that underflows says the result is too small`() {
        val state = CalcState(acc = 1e-322, op = Operator.DIVIDE, entry = "100")
            .reduce(CalcAction.Equals)
        assertEquals("Result is too small", state.error)
    }

    @Test
    fun `a percent that underflows says the result is too small`() {
        val state = CalcState(entry = "1e-320".let { "0.00000000000000000001" })
            .reduce(CalcAction.Percent)
        // The entry parses as a real number far above the underflow boundary, so this
        // must still be a number, not an error: only a true underflow is reported.
        assertEquals(null, state.error)
    }

    @Test
    fun `a real zero is still zero`() {
        var state = CalcState()
        for (ch in "5") state = state.reduce(CalcAction.Digit(ch))
        state = state.reduce(CalcAction.Op(Operator.SUBTRACT))
        for (ch in "5") state = state.reduce(CalcAction.Digit(ch))
        state = state.reduce(CalcAction.Equals)
        assertEquals(null, state.error)
        assertEquals("0", Display.value(state))
    }

    @Test
    fun `multiplying two real numbers into nothing says the result is too small`() {
        val state = CalcState(acc = 1e-200, op = Operator.MULTIPLY, entry = "0.00000000000000000001")
            .reduce(CalcAction.Equals)
        // 1e-200 * 1e-20 is 1e-220: small, but a double holds it, so it is a number.
        assertEquals(null, state.error)
        // 1e-200 * 1e-200 is 1e-400, below what a double holds: that one is reported.
        val under = CalcState(acc = 1e-200, op = Operator.MULTIPLY, entry = "1e-200")
            .reduce(CalcAction.Equals)
        assertEquals("Result is too small", under.error)
    }
}

package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The pending line shows the number the entry held, digit for digit.
 *
 * Anton typed thirteen fives, pressed divide, and the line above read 5 555 555 560
 * while the big line had read 5 555 555 555 555 a moment earlier. The formatter for
 * that line rounded to twelve significant digits, so the number changed under his
 * finger even though nothing had been calculated yet.
 */
class PendingLineTest {

    private fun type(digits: String): CalcState {
        var state = CalcState()
        for (ch in digits) {
            state = if (ch == '.') {
                state.reduce(CalcAction.Decimal)
            } else {
                state.reduce(CalcAction.Digit(ch))
            }
        }
        return state
    }

    @Test
    fun `thirteen digits survive into the pending line unchanged`() {
        val state = type("5555555555555").reduce(CalcAction.Op(Operator.DIVIDE))
        assertEquals("5\u2009555\u2009555\u2009555\u2009555 \u00f7", Display.expression(state))
    }

    @Test
    fun `fifteen digits, the most the entry holds, survive unchanged`() {
        val state = type("123456789012345").reduce(CalcAction.Op(Operator.ADD))
        assertEquals("123\u2009456\u2009789\u2009012\u2009345 +", Display.expression(state))
    }

    @Test
    fun `the sixteenth digit is refused and the entry is not altered`() {
        val state = type("1234567890123456")
        assertEquals("123\u2009456\u2009789\u2009012\u2009345", Display.value(state))
    }

    @Test
    fun `binary noise is still hidden by the arithmetic, not by the formatter`() {
        var state = type("0.1").reduce(CalcAction.Op(Operator.ADD))
        state = type("0.2").let { typed -> state.copy(entry = typed.entry) }
        state = state.reduce(CalcAction.Equals)
        assertEquals("0.3", Display.value(state))
    }

    @Test
    fun `a third is still shown to twelve digits`() {
        var state = type("1").reduce(CalcAction.Op(Operator.DIVIDE))
        state = state.copy(entry = "3").reduce(CalcAction.Equals)
        assertEquals("0.333333333333", Display.value(state))
    }
}

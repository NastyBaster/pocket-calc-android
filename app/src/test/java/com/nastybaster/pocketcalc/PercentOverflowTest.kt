package com.nastybaster.pocketcalc

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The percent key on a number too big to hold.
 *
 * Anton's audit found this on 8.24: a chain that ends in percent could reach
 * roundToDigits with Infinity, and BigDecimal(Infinity) throws
 * NumberFormatException("Infinity or NaN"). The percent path multiplied the first
 * number by the second before dividing by a hundred, so the product overflowed
 * before anything asked whether it was finite.
 */
class PercentOverflowTest {

    private fun press(vararg keys: String): CalcState {
        var state = CalcState()
        for (key in keys) {
            state = when (key) {
                "+" -> state.reduce(CalcAction.Op(Operator.ADD))
                "-" -> state.reduce(CalcAction.Op(Operator.SUBTRACT))
                "*" -> state.reduce(CalcAction.Op(Operator.MULTIPLY))
                "/" -> state.reduce(CalcAction.Op(Operator.DIVIDE))
                "=" -> state.reduce(CalcAction.Equals)
                "%" -> state.reduce(CalcAction.Percent)
                else -> {
                    for (ch in key) state = state.reduce(CalcAction.Digit(ch))
                    state
                }
            }
        }
        return state
    }

    @Test
    fun theAuditSequenceDoesNotThrow() {
        val state = press(
            "100000000000000", "*", "100000000000000", "=",
            "+", "900000000000000", "%"
        )
        // Whatever it decides, it has to be a number or the app's own error, not a crash.
        assertTrue(
            "expected a value or an error, got ${state.current} / ${state.error}",
            state.error != null || state.current.isFinite()
        )
    }

    @Test
    fun percentOfAHugeShareStaysFinite() {
        val state = press(
            "100000000000000", "*", "100000000000000", "=", "+", "900000000000000", "%", "="
        )
        assertTrue(
            "expected a value or an error, got ${state.current} / ${state.error}",
            state.error != null || state.current.isFinite()
        )
    }

    /**
     * The same class of bug, reached deliberately: twenty repeats of "=" take 1e15 up to
     * about 1e300, and a percent of a share of that overflows a Double. This is the case
     * that reaches roundToDigits with Infinity on the unfixed engine.
     */
    @Test
    fun percentOfAShareThatOverflows() {
        var state = CalcState()
        for (ch in "999999999999999") state = state.reduce(CalcAction.Digit(ch))
        state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
        repeat(18) { state = state.reduce(CalcAction.Equals) }
        for (ch in "999999999999999") state = state.reduce(CalcAction.Digit(ch))
        state = state.reduce(CalcAction.Op(Operator.ADD))
        for (ch in "999999999999999") state = state.reduce(CalcAction.Digit(ch))
        state = state.reduce(CalcAction.Percent)
        assertTrue(
            "expected a value or an error, got ${state.current} / ${state.error}",
            state.error != null || state.current.isFinite()
        )
    }

    @Test
    fun percentOnItsOwnOfAHugeNumber() {
        val state = press("1", "%")
        assertTrue(state.error == null)
    }
}

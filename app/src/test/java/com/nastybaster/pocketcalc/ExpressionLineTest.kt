package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The upper line holds the whole expression, the lower line the answer, live.
 *
 * Anton's father found the old behaviour: type 12, press +, and the line above said
 * "12 +" while the next number went to the big line. Three or four numbers in, the ones
 * already typed were nowhere on the screen even though the calculator still had them,
 * and after "=" the result sat on the big line looking exactly like a number waiting to
 * be typed.
 *
 * What is checked here: every operand and operator stays on the line, the lower line is
 * the answer that "=" will give while the expression is still being typed, and the two
 * keys that can follow "=" do different, visible things.
 */
class ExpressionLineTest {

    private fun press(keys: String): CalcState {
        var state = CalcState()
        for (key in keys) {
            state = state.reduce(
                when (key) {
                    in '0'..'9' -> CalcAction.Digit(key)
                    '.' -> CalcAction.Decimal
                    '+' -> CalcAction.Op(Operator.ADD)
                    '-' -> CalcAction.Op(Operator.SUBTRACT)
                    '*' -> CalcAction.Op(Operator.MULTIPLY)
                    '/' -> CalcAction.Op(Operator.DIVIDE)
                    '=' -> CalcAction.Equals
                    '%' -> CalcAction.Percent
                    'n' -> CalcAction.ToggleSign
                    '<' -> CalcAction.Backspace
                    'C' -> CalcAction.Clear
                    else -> error("no key for $key")
                }
            )
        }
        return state
    }

    // ---------------------------------------------------------------- the whole line

    @Test
    fun `four numbers stay on the line while the fourth is being typed`() {
        val state = press("12+34+56+7")
        assertEquals("12 + 34 + 56 + 7", Display.expression(state))
    }

    @Test
    fun `the operators are on the line too`() {
        assertEquals("12 + 34 \u00d7 2", Display.expression(press("12+34*2")))
    }

    @Test
    fun `the first operator starts the line`() {
        val state = press("12+")
        assertEquals("12 +", Display.expression(state))
        assertEquals("12", Display.lower(state))
    }

    @Test
    fun `nothing is written on the line before the first operator`() {
        val state = press("12")
        assertEquals("", Display.expression(state))
        assertEquals("12", Display.lower(state))
        assertEquals(Display.Emphasis.TYPED, Display.emphasis(state))
    }

    // ---------------------------------------------------------------- the live answer

    @Test
    fun `the lower line is the answer so far, dimmed`() {
        val state = press("12+34+")
        assertEquals("46", Display.lower(state))
        assertEquals(Display.Emphasis.PREVIEW, Display.emphasis(state))
    }

    @Test
    fun `the answer changes as the number under the finger changes`() {
        assertEquals("15", Display.lower(press("12+3")))
        assertEquals("46", Display.lower(press("12+34")))
        assertEquals("51", Display.lower(press("12+34+5")))
    }

    @Test
    fun `the live answer is the answer equals gives`() {
        val typing = press("12+34*2")
        val answered = press("12+34*2=")
        assertEquals(Display.lower(typing), Display.value(answered))
    }

    @Test
    fun `a sum that cannot be worked out yet says nothing rather than something wrong`() {
        assertEquals("", Display.lower(press("8/0")))
        assertEquals("Can\u2019t divide by zero", Display.value(press("8/0=")))
    }

    // ---------------------------------------------------------------- after equals

    @Test
    fun `equals keeps the whole expression and puts the answer below it`() {
        val state = press("12+34=")
        assertEquals("12 + 34 =", Display.expression(state))
        assertEquals("46", Display.lower(state))
        assertEquals(Display.Emphasis.SETTLED, Display.emphasis(state))
    }

    @Test
    fun `a digit after equals starts a new expression, not a longer one`() {
        val state = press("12+34=9")
        assertEquals("", Display.expression(state))
        assertEquals("9", Display.lower(state))
        assertEquals(Display.Emphasis.TYPED, Display.emphasis(state))
    }

    @Test
    fun `an operator after equals carries on the visible expression`() {
        val state = press("12+34=+")
        // The sum he can see is the sum being continued: nothing is carried over in
        // secret, and the running total on the lower line is visibly the total above it.
        assertEquals("12 + 34 +", Display.expression(state))
        assertEquals("46", Display.lower(state))
        assertEquals(Display.Emphasis.PREVIEW, Display.emphasis(state))
    }

    @Test
    fun `equals twice repeats the sum it shows`() {
        val once = press("7*8=")
        assertEquals("7 \u00d7 8 =", Display.expression(once))
        val twice = press("7*8==")
        assertEquals("56 \u00d7 8 =", Display.expression(twice))
        assertEquals("448", Display.value(twice))
    }

    @Test
    fun `backspace after equals clears the finished expression with it`() {
        val state = press("12+34=<")
        assertEquals("", Display.expression(state))
        assertEquals("0", Display.lower(state))
    }

    @Test
    fun `clear clears the line`() {
        val state = press("12+34+5C")
        assertEquals("", Display.expression(state))
        assertEquals("0", Display.lower(state))
    }

    // ---------------------------------------------------------------- percent

    @Test
    fun `percent shows the share it worked out on the line`() {
        val state = press("200+10%")
        assertEquals("200 + 20", Display.expression(state))
        assertEquals("220", Display.lower(state))
        assertEquals("200 + 20 =", Display.expression(press("200+10%=")))
    }

    // ---------------------------------------------------------------- errors

    @Test
    fun `an error clears the line`() {
        val state = press("8/0=")
        assertEquals("", Display.expression(state))
    }
}

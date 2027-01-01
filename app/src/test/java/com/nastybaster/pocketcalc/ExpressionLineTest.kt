package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The upper line holds the whole expression, the lower line the answer, live.
 *
 * Anton's father found the old behaviour: type 12, press +, and the line above said
 * "12 +" while the next number went to the big line. Three or four numbers in, the ones
 * already typed were nowhere on the screen even though the calculator still had them.
 *
 * Anton then corrected two things, and both are checked here: the number being typed
 * lives on the lower line only and leaves it for the upper one when an operator is
 * pressed (never in both rows at once), and "=" ends the expression and puts its result
 * back on the lower line as the first number of the next one.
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
    fun `the first operator starts the line and empties the lower one`() {
        val state = press("12+")
        assertEquals("12 +", Display.expression(state))
        // The 12 is on the upper line now. It is not on the lower line as well.
        assertEquals("", Display.lower(state))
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
        val state = press("12+34+5")
        assertEquals("51", Display.lower(state))
        assertEquals(Display.Emphasis.PREVIEW, Display.emphasis(state))
    }

    @Test
    fun `the answer changes as the number under the finger changes`() {
        assertEquals("15", Display.lower(press("12+3")))
        assertEquals("46", Display.lower(press("12+34")))
        assertEquals("51", Display.lower(press("12+34+5")))
    }

    @Test
    fun `an operator empties the lower line again`() {
        assertEquals("51", Display.lower(press("12+34+5")))
        assertEquals("", Display.lower(press("12+34+5+")))
        assertEquals("12 + 34 + 5 +", Display.expression(press("12+34+5+")))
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
    fun `equals keeps the sum on the line with its answer below`() {
        val state = press("12+34=")
        // The finished sum stays where it is, in its own colour below: it is the answer,
        // not a number being typed, and it stays until an operator or AC ends it.
        assertEquals("12 + 34 =", Display.expression(state))
        assertEquals("46", Display.lower(state))
        assertEquals(Display.Emphasis.RESULT, Display.emphasis(state))
    }

    @Test
    fun `the result continues into the next expression when an operator follows`() {
        val state = press("12+34=+")
        assertEquals("46 +", Display.expression(state))
        assertEquals("", Display.lower(state))
        assertEquals("51", Display.lower(press("12+34=+5")))
    }

    @Test
    fun `a digit after equals starts a new expression, not a longer one`() {
        val state = press("12+34=9")
        assertEquals("", Display.expression(state))
        assertEquals("9", Display.lower(state))
        assertEquals(Display.Emphasis.TYPED, Display.emphasis(state))
    }

    @Test
    fun `equals twice repeats the operation on the number on the line`() {
        assertEquals("56", Display.value(press("7*8=")))
        val twice = press("7*8==")
        assertEquals("448", Display.value(twice))
        assertEquals("56 \u00d7 8 =", Display.expression(twice))
    }

    @Test
    fun `backspace after equals clears the finished result`() {
        val state = press("12+34=<")
        assertEquals("", Display.expression(state))
        assertEquals("0", Display.lower(state))
    }

    @Test
    fun `the answer keeps its own colour while it is only a preview`() {
        assertEquals(Display.Emphasis.PREVIEW, Display.emphasis(press("12+34+5")))
        assertEquals(Display.Emphasis.RESULT, Display.emphasis(press("12+34+5=")))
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
    }

    // ---------------------------------------------------------------- errors

    @Test
    fun `an error clears the line`() {
        val state = press("8/0=")
        assertEquals("", Display.expression(state))
    }
}

package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The arithmetic cases a calculator can lie about, pinned one by one.
 *
 * Every expectation here was produced by the engine and then checked by hand: the
 * sweep that found them is in the report, and the ones that are a judgement rather
 * than a fact are marked as such in the comments and left as they are.
 */
class ArithmeticTruthTest {

    private fun type(keys: String): CalcState {
        var s = CalcState()
        for (ch in keys) {
            s = when {
                ch.isDigit() -> s.reduce(CalcAction.Digit(ch))
                ch == '.' -> s.reduce(CalcAction.Decimal)
                ch == '+' -> s.reduce(CalcAction.Op(Operator.ADD))
                ch == '-' -> s.reduce(CalcAction.Op(Operator.SUBTRACT))
                ch == '*' -> s.reduce(CalcAction.Op(Operator.MULTIPLY))
                ch == '/' -> s.reduce(CalcAction.Op(Operator.DIVIDE))
                ch == '=' -> s.reduce(CalcAction.Equals)
                ch == '%' -> s.reduce(CalcAction.Percent)
                ch == '~' -> s.reduce(CalcAction.ToggleSign)
                ch == '<' -> s.reduce(CalcAction.Backspace)
                else -> s
            }
        }
        return s
    }

    private fun screen(keys: String) = Display.value(type(keys))

    @Test
    fun `a fifteen digit answer survives whole`() {
        assertEquals("111\u2009111\u2009111\u2009111\u2009111", screen("555555555555555/5="))
    }

    @Test
    fun `binary noise is still cut`() {
        assertEquals("0.3", screen("0.1+0.2="))
        assertEquals("267.5", screen("2.675*100="))
        assertEquals("0.1", screen("1-0.9="))
        assertEquals("0.8", screen("0.1+0.7="))
    }

    @Test
    fun `a third times three is honest, not rounded up to one`() {
        // Judgement, left as it is: the answer really is 0.999999999999999 once each
        // step keeps fifteen digits. Showing 1 would be a nicer lie.
        assertEquals("0.999999999999999", screen("1/3*3="))
    }

    @Test
    fun `a huge result keeps its digits instead of collapsing to 1e30`() {
        assertEquals("9.99999999999998e29", screen("999999999999999*999999999999999="))
    }

    @Test
    fun `zero is never negative`() {
        assertEquals("0", screen("0~"))
        assertEquals("\u22125", screen("0~5"))
        assertEquals("0", screen("0*1~="))
    }

    @Test
    fun `dividing by zero says so, including zero by zero`() {
        assertEquals("Can\u2019t divide by zero", screen("5/0="))
        assertEquals("Can\u2019t divide by zero", screen("0/0="))
    }

    @Test
    fun `percent in each position`() {
        assertEquals("0.5", screen("50%"))
        assertEquals("0.005", screen("50%%"))
        assertEquals("220", screen("200+10%="))
        assertEquals("20", screen("200*10%="))
    }

    @Test
    fun `repeated equals repeats the last operation`() {
        assertEquals("5", screen("2+3="))
        assertEquals("8", screen("2+3=="))
        assertEquals("11", screen("2+3==="))
    }

    @Test
    fun `the decimal point is forgiving`() {
        assertEquals("1.5", screen("1..5"))
        assertEquals("0.5", screen(".5"))
        assertEquals("7", screen("0007"))
    }

    @Test
    fun `underflow and overflow both have a state`() {
        val under = type("1/999999999999999==============")
        assertNull("a small but real answer is still an answer", under.error)
        val overflow = type("999999999999999*999999999999999===============")
        assertNull("1e240 is large, not infinite", overflow.error)
    }
}

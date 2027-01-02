package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for the calculator brain. They run on the computer, not on a phone,
 * because CalcEngine.kt has no Android code in it.
 *
 * Run them with:  ./gradlew test
 */
class CalcEngineTest {

    /** Press a string of keys, one character each, then return the state. */
    private fun press(keys: String, start: CalcState = CalcState()): CalcState {
        var state = start
        for (key in keys) {
            val action = when (key) {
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
                else -> error("unknown key $key")
            }
            state = state.reduce(action)
        }
        return state
    }

    private fun screen(keys: String): String = Display.value(press(keys))

    @Test
    fun adds() = assertEquals("5", screen("2+3="))

    @Test
    fun subtracts() = assertEquals("7", screen("9-2="))

    @Test
    fun multiplies() = assertEquals("56", screen("7*8="))

    @Test
    fun divides() = assertEquals("2.5", screen("5/2="))

    @Test
    fun hidesFloatingPointNoise() = assertEquals("0.3", screen("0.1+0.2="))

    @Test
    fun reportsDivisionByZero() {
        val state = press("5/0=")
        assertEquals("Can\u2019t divide by zero", state.error)
        assertEquals("Can\u2019t divide by zero", Display.value(state))
    }

    @Test
    fun percentTakesAShareOfTheFirstNumber() = assertEquals("220", screen("200+10%="))

    @Test
    fun percentOnItsOwnDividesByAHundred() = assertEquals("0.5", screen("50%"))

    @Test
    fun equalsRepeatsTheLastOperation() = assertEquals("448", screen("7*8=="))

    @Test
    fun chainedOperatorsShowTheRunningTotal() {
        val state = press("2+3+")
        assertEquals("5", Display.value(state))
        // The line above keeps the sum that produced the 5. It used to say "5 +", which
        // is the running total written down as if it were something he had typed.
        assertEquals("2 + 3 +", Display.expression(state))
        assertEquals(Operator.ADD, Display.armedOperator(state))
    }

    @Test
    fun signTogglesTheNumberBeingTyped() = assertEquals("\u22125", screen("5n"))

    @Test
    fun groupsThousandsWithThinSpaces() = assertEquals("1\u2009234\u2009567", screen("1234567"))

    @Test
    fun ignoresASecondDecimalPoint() = assertEquals("1.5", screen("1..5"))

    @Test
    fun keepsATrailingPointVisible() = assertEquals("1.", screen("1."))

    @Test
    fun stopsAtFifteenDigits() = assertEquals("123\u2009456\u2009789\u2009012\u2009345", screen("1234567890123456"))

    @Test
    fun roundsToFifteenSignificantDigits() = assertEquals("0.333333333333333", screen("1/3="))

    @Test
    fun backspaceRemovesOneCharacterAtATime() {
        assertEquals("1", screen("12<"))
        assertEquals("0", screen("12<<"))
    }

    @Test
    fun clearResetsEverything() {
        val state = press("12+34C")
        assertEquals("0", Display.value(state))
        assertEquals("", Display.expression(state))
        assertEquals(null, state.error)
    }

    @Test
    fun aDigitAfterEqualsStartsANewNumber() = assertEquals("9", screen("2+3=9"))

    /** Changing your mind about the operator keeps the first number, and "=" agrees with the preview. */
    @Test
    fun replacingTheOperatorKeepsTheFirstNumber() {
        val expected = mapOf(
            "5+-3" to "2",
            "8+*2" to "16",
            "8/*2" to "16",
            "7-+1" to "8",
            "5--3" to "2",
            "8+<-3" to "5",
            "5+-*/2" to "2.5",
            "2+3+-4" to "1",
            "2+3=+-4" to "1"
        )
        for ((keys, answer) in expected) {
            assertEquals("$keys preview", answer, Display.preview(press(keys)))
            assertEquals("$keys=", answer, screen("$keys="))
        }
    }

    /** Presses the on-screen number pad the way the key itself does, so the point is covered too. */
    private fun pad(keys: String): CalcState =
        keys.fold(CalcState()) { state, key -> state.reduce(keypadAction(key)) }

    @Test
    fun theNumberPadIgnoresASecondPoint() {
        assertEquals("1.23", Display.value(pad("1.2.3")))
        assertEquals("1.2", Display.value(pad("1.2.")))
        assertEquals("0.5", Display.value(pad(".5")))
        assertEquals("2.2", Display.value(press("+1=", pad("1.2."))))
    }
}

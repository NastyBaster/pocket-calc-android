package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The number on the display survives Android rebuilding the screen. */
class SavedCalcTest {

    @Test
    fun `every field comes back`() {
        val state = CalcState(
            entry = "-12.50", acc = 1e294, op = Operator.MULTIPLY, lastOp = Operator.SUBTRACT,
            lastOperand = 0.1, settled = true, fresh = true, error = "Result is too large",
            current = 9e306, computed = true
        )
        assertEquals(state, restoreCalc(state.save()))
    }

    @Test
    fun `an empty calculator comes back empty`() {
        assertEquals(CalcState(), restoreCalc(CalcState().save()))
    }

    @Test
    fun `restoring the first operator keeps the lower row empty`() {
        val waiting = CalcState().reduce(CalcAction.Digit('5')).reduce(CalcAction.Op(Operator.ADD))
        assertEquals(waiting, restoreCalc(waiting.save()))
        assertEquals(waiting, restoreCalc(waiting.save().copyOf(11)))
    }

    @Test
    fun `nothing saved, or something unreadable, is ignored`() {
        assertNull(restoreCalc(null))
        assertNull(restoreCalc(arrayOf("1", "2")))
        assertNull(restoreCalc(arrayOfNulls(10)))
    }
}

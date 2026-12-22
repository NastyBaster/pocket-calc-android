package com.nastybaster.pocketcalc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The trampoline's exit rule. No Android here: the rule is the state machine, and the
 * activity only asks it.
 *
 * Run them with:  ./gradlew test
 */
class TrampolineStateTest {

    @Test
    fun aTrampolineThatHasNotStartedTheCalculatorNeverFinishes() {
        val state = TrampolineState()
        assertFalse("not stopped yet", state.shouldFinish(stopped = false))
        assertFalse("stopped, but nothing was started", state.shouldFinish(stopped = true))
    }

    @Test
    fun aStartedCalculatorIsNotEnoughOnItsOwn() {
        val state = TrampolineState()
        state.calculatorStarted()
        assertFalse(
            "the calculator has been asked for but this window is still on screen",
            state.shouldFinish(stopped = false)
        )
    }

    @Test
    fun itFinishesOnceTheCalculatorIsUpAndThisWindowIsBehindIt() {
        val state = TrampolineState()
        state.calculatorStarted()
        assertTrue(state.shouldFinish(stopped = true))
    }

    @Test
    fun aSecondStopDoesNotFinishItAgain() {
        val state = TrampolineState()
        state.calculatorStarted()
        assertTrue(state.shouldFinish(stopped = true))
        assertFalse(state.shouldFinish(stopped = true))
        assertFalse(state.shouldFinish(stopped = false))
    }

    @Test
    fun aStopBeforeTheStartDoesNotPoisonTheLaterOne() {
        val state = TrampolineState()
        assertFalse("stopped before the calculator was asked for", state.shouldFinish(stopped = true))
        state.calculatorStarted()
        assertTrue("the real stop still finishes it", state.shouldFinish(stopped = true))
    }
}

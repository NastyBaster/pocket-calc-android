package com.nastybaster.pocketcalc.launch

import com.nastybaster.pocketcalc.ui.launch.SplashFrames
import com.nastybaster.pocketcalc.ui.launch.LaunchGate
import com.nastybaster.pocketcalc.ui.launch.fadeAlpha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The three rules the user set for when the launch animation is allowed to play.
 * They are the whole reason the gate is a class rather than a flag inside the
 * activity: a rule about a cold start is worth a test.
 */
class LaunchGateTest {

    @Test
    fun `a cold start plays`() {
        assertTrue(LaunchGate().shouldPlay(isRecreated = false))
    }

    @Test
    fun `the second start in the same process does not play`() {
        val gate = LaunchGate()
        assertTrue(gate.shouldPlay(isRecreated = false))
        assertFalse(gate.shouldPlay(isRecreated = false))
        assertFalse(gate.shouldPlay(isRecreated = false))
    }

    @Test
    fun `a re-created screen never plays, even the first time`() {
        assertFalse(LaunchGate().shouldPlay(isRecreated = true))
    }

    @Test
    fun `the animation holds its mark at the end`() {
        assertEquals(0.0f, fadeAlpha(SplashFrames.DURATION_MS), 0.001f)
        assertEquals(1.0f, fadeAlpha(0), 0.001f)
        assertEquals(1.0f, fadeAlpha(700), 0.001f)
    }

    @Test
    fun `every frame of the pack is reachable and the last one holds`() {
        assertEquals(0, SplashFrames.frameAt(0))
        assertEquals(29, SplashFrames.frameAt(SplashFrames.DURATION_MS))
        assertEquals(29, SplashFrames.frameAt(5000))
        assertEquals(15, SplashFrames.frameAt(500))
    }
}

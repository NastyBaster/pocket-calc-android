package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Which road a key click takes.
 *
 * The regression this guards: on 8.29 the key was silent on both of Anton's devices
 * while the splash and the vibration still worked, because the click had been handed
 * to the platform's touch-sound track and that track is off when the phone's sound
 * effects are off. The rule that fixes it is small enough to state as a table, so it
 * is tested as one.
 */
class ClickRouteTest {

    @Test
    fun `sound effects on takes the platform click`() {
        assertEquals(ClickRoute.PLATFORM, clickRoute(soundEffectsEnabled = true))
    }

    @Test
    fun `sound effects off falls back to our own clip`() {
        assertEquals(ClickRoute.APP_CLIP, clickRoute(soundEffectsEnabled = false))
    }
}

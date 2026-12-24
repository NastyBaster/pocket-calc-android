package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Which road a key click takes.
 *
 * Two regressions are guarded here. On 8.29 the key was silent on both of Anton's
 * devices while the splash and the vibration still worked, because the click had been
 * handed to the platform's touch-sound track and that track is off when the phone's
 * sound effects are off. On 8.32 Codex found the second switch: a view can have its
 * own sound effects disabled while the system setting reads on, and then the platform
 * click is silent too.
 *
 * The rule is small enough to state as a table, so it is tested as one: every
 * combination of the two switches, with and without the clip decoded.
 */
class ClickRouteTest {

    @Test
    fun `both switches on takes the platform click`() {
        assertEquals(
            ClickRoute.PLATFORM,
            clickRoute(soundEffectsEnabled = true, viewSoundEffectsEnabled = true, clipReady = true)
        )
    }

    @Test
    fun `a view with its own sound effects off falls back to our clip`() {
        assertEquals(
            ClickRoute.APP_CLIP,
            clickRoute(soundEffectsEnabled = true, viewSoundEffectsEnabled = false, clipReady = true)
        )
    }

    @Test
    fun `the system setting off falls back to our clip`() {
        assertEquals(
            ClickRoute.APP_CLIP,
            clickRoute(soundEffectsEnabled = false, viewSoundEffectsEnabled = true, clipReady = true)
        )
    }

    @Test
    fun `both switches off falls back to our clip`() {
        assertEquals(
            ClickRoute.APP_CLIP,
            clickRoute(soundEffectsEnabled = false, viewSoundEffectsEnabled = false, clipReady = true)
        )
    }

    @Test
    fun `a press before the clip is decoded takes the platform click, not silence`() {
        assertEquals(
            ClickRoute.PLATFORM,
            clickRoute(soundEffectsEnabled = true, viewSoundEffectsEnabled = true, clipReady = false)
        )
        assertEquals(
            ClickRoute.PLATFORM,
            clickRoute(soundEffectsEnabled = true, viewSoundEffectsEnabled = false, clipReady = false)
        )
        assertEquals(
            ClickRoute.PLATFORM,
            clickRoute(soundEffectsEnabled = false, viewSoundEffectsEnabled = true, clipReady = false)
        )
        assertEquals(
            ClickRoute.PLATFORM,
            clickRoute(soundEffectsEnabled = false, viewSoundEffectsEnabled = false, clipReady = false)
        )
    }
}

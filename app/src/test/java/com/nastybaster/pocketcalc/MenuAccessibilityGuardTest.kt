package com.nastybaster.pocketcalc

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A guard, not a proof.
 *
 * The menu's controls used to be raw pointer handlers: they worked for a finger and
 * nothing else. A screen reader could not reach the theme swatches or the sound rows,
 * a keyboard could not activate them, and the privacy button swallowed its own failure.
 *
 * This test reads the source and refuses the shapes that caused that. It cannot prove
 * what TalkBack says - that needs a running device or Robolectric, neither of which is
 * in this project - but it does stop the raw handlers coming back unnoticed.
 */
class MenuAccessibilityGuardTest {

    private val menu = File("src/main/java/com/nastybaster/pocketcalc/ui/MenuOverlay.kt")
        .takeIf { it.exists() }
        ?: File("app/src/main/java/com/nastybaster/pocketcalc/ui/MenuOverlay.kt")

    @Test
    fun theMenuHasNoRawTapHandlersLeft() {
        val source = menu.readText()
        // One is allowed and wanted: the page's own touch sink, which stops a tap on the
        // menu falling through to the calculator underneath. A control is not a sink.
        val raw = Regex("detectTapGestures").findAll(source).count()
        assertTrue(
            "MenuOverlay still has $raw raw tap handlers; only the page's touch sink may remain",
            raw <= 1
        )
    }

    @Test
    fun theChoicesAreSelectableWithARole() {
        val source = menu.readText()
        assertTrue("theme swatches are not selectable", source.contains("selectable(selected = selected, role = Role.RadioButton"))
        assertTrue("sound rows lost their role", source.contains("role = Role.RadioButton"))
        assertTrue("the privacy link is not a button", source.contains("clickable(role = Role.Button) { openPrivacy("))
        assertTrue("the close control is not a button", source.contains("clickable(role = Role.Button, onClick = onClick)"))
    }

    @Test
    fun thePrivacyLinkSaysSomethingWhenNoBrowserExists() {
        val source = menu.readText()
        assertTrue(
            "the privacy link can fail silently again",
            source.contains("resolveActivity") && source.contains("No browser on this device")
        )
    }
}

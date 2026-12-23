package com.nastybaster.pocketcalc

import com.nastybaster.pocketcalc.ui.CalcTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * When the launcher icon is allowed to change, and how the change is applied.
 *
 * The rule: only on the way out of the app, never while the screen is in use.
 * That makes three things worth guarding, and none of them is arithmetic: the
 * two decisions, the batched write on Android 13, and the fact that the screen
 * writes the icon only from its leaving callbacks.
 */
class IconTimingTest {

    // ---- leaving by the user's own action ------------------------------------

    @Test
    fun theLeaveHintWritesTheIcon() {
        assertTrue(
            "home, the app switcher and the back key all raise onUserLeaveHint, " +
                "and that is the earliest safe moment to write",
            LauncherIcon.shouldApplyOnLeaveHint(isChangingConfigurations = false)
        )
    }

    @Test
    fun aConfigurationChangeNeverWritesFromTheLeaveHint() {
        assertFalse(LauncherIcon.shouldApplyOnLeaveHint(isChangingConfigurations = true))
    }

    // ---- stopping ------------------------------------------------------------

    @Test
    fun finishingWritesTheIcon() {
        assertTrue(
            "the back key finishing the activity is still the user leaving",
            LauncherIcon.shouldApplyOnStop(isChangingConfigurations = false, isFinishing = true)
        )
    }

    @Test
    fun stoppingForAnyReasonWritesTheIcon() {
        assertTrue(
            "the icon is written when the app stops being on screen: home, the app " +
                "switcher, another app taking over, and the back key finishing it",
            LauncherIcon.shouldApplyOnStop(isChangingConfigurations = false, isFinishing = false)
        )
    }

    @Test
    fun aRotationNeverWritesFromStop() {
        assertFalse(
            LauncherIcon.shouldApplyOnStop(isChangingConfigurations = true, isFinishing = false)
        )
    }

    // ---- one atomic write on Android 13 --------------------------------------

    @Test
    fun aSwitchIsBatchedOnlyWhereTheApiExists() {
        assertTrue("Android 13 can apply both writes at once", LauncherIcon.canBatch(33, 2))
        assertTrue(LauncherIcon.canBatch(34, 5))
        assertFalse("Android 12 has no batched call", LauncherIcon.canBatch(32, 2))
        assertFalse("a single write needs no batching", LauncherIcon.canBatch(33, 1))
    }

    // ---- the recents icon ----------------------------------------------------

    @Test
    fun everyThemeHasItsOwnSwitcherIcon() {
        val ids = CalcTheme.entries.map { LauncherIcon.iconResId(it) }
        assertTrue("every theme needs an icon", ids.none { it == 0 })
        assertEquals("the five icons must be different resources", 5, ids.toSet().size)
        assertEquals(android.R.mipmap.sym_def_app_icon != ids[0], true)
    }

    // ---- the shape of the code ----------------------------------------------

    @Test
    fun theScreenWritesTheIconOnlyOnTheWayOut() {
        val source = source("MainActivity.kt")
        val stop = source.indexOf("override fun onStop")
        val hint = source.indexOf("override fun onUserLeaveHint")

        assertTrue("MainActivity has no onStop", stop > 0)
        assertEquals(
            "the icon is written once, and it is written from onStop",
            1,
            Regex("LauncherIcon\\.apply").findAll(source).count()
        )
        assertTrue(
            "the write belongs to onStop",
            source.substring(stop).contains("LauncherIcon.apply")
        )
        assertFalse(
            "nothing may be written from the leave hint: it fires while the switcher " +
                "is drawing our card",
            hint > 0 && source.substring(hint, stop).contains("LauncherIcon.apply")
        )
    }

    @Test
    fun theTrampolineLeavesTheIconAlone() {
        val source = source("TrampolineActivity.kt")

        assertFalse(
            "the trampoline must not name the launcher icon at all: switching an alias " +
                "off while our task is being created is what can take the task down",
            source.contains("LauncherIcon")
        )
    }

    @Test
    fun theTrampolineFinishesOnlyOnceItHasStopped() {
        val source = source("TrampolineActivity.kt")
        val stop = source.indexOf("override fun onStop")

        assertTrue("the trampoline has no onStop", stop > 0)
        assertFalse(
            "the trampoline must not finish inside onCreate: that leaves the task " +
                "momentarily empty, and an empty task leaves the app switcher",
            source.substring(0, stop).contains("finish()")
        )
        assertTrue(
            "the finish belongs in onStop, behind the state machine",
            source.substring(stop).contains("shouldFinish") &&
                source.substring(stop).contains("finish()")
        )
    }

    /** Unit tests run in the app module, but try the repository root too. */
    private fun source(name: String): String {
        val candidates = listOf(
            File("src/main/java/com/nastybaster/pocketcalc/$name"),
            File("app/src/main/java/com/nastybaster/pocketcalc/$name")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("could not find $name from ${File(".").absolutePath}")
        return file.readText()
    }
}

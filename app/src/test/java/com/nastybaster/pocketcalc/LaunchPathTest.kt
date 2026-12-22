package com.nastybaster.pocketcalc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The launch path must not touch the launcher icon.
 *
 * Switching an activity-alias off is the one thing known to take a window down on
 * ColorOS, and on the launch path it can take the whole task with it. The trampoline
 * therefore does not name [LauncherIcon] at all; the icon is written one screen later,
 * from [MainActivity] on the way out.
 *
 * There is no Android runtime in a unit test to watch an Activity's side effects, so
 * this reads the compiled class instead: a reference to another class is a string in
 * the constant pool, and if that string is not there, the call is not there either.
 */
class LaunchPathTest {

    private fun classBytes(cls: Class<*>): String {
        val path = "/" + cls.name.replace('.', '/') + ".class"
        val stream = cls.getResourceAsStream(path) ?: error("no class file at $path")
        return stream.use { String(it.readBytes(), Charsets.ISO_8859_1) }
    }

    @Test
    fun theTrampolineDoesNotTouchTheLauncherIcon() {
        val bytes = classBytes(TrampolineActivity::class.java)
        assertFalse(
            "the trampoline names LauncherIcon; the alias switch must not run while a task is being created",
            bytes.contains("LauncherIcon")
        )
    }

    @Test
    fun theCalculatorStillWritesTheIconOnTheWayOut() {
        // The other half of the rule: moving the write off the launch path is only
        // safe because it still happens somewhere.
        val bytes = classBytes(MainActivity::class.java)
        assertTrue(
            "MainActivity no longer writes the icon; the safety net is gone",
            bytes.contains("LauncherIcon")
        )
    }
}

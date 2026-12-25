package com.nastybaster.pocketcalc

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The trampoline actually starts the calculator.
 *
 * 8.22 shipped without the `startActivity(intent)` call in [TrampolineActivity] and the
 * app stopped opening: the trampoline stayed resumed, its own window on screen, which is
 * the same mark on the same background as the launch splash. Nothing failed to compile,
 * no test failed, and the freeze looked like a splash that would not animate.
 *
 * This is the test that would have caught it, and it asks the compiled class rather than
 * the source: a method call that does not exist leaves no name in the class's constant
 * pool, so the file itself is the evidence. It cannot be satisfied by a comment, and it
 * cannot be satisfied by an import.
 */
class TrampolineLaunchTest {

    @Test
    fun theTrampolineStartsTheCalculator() {
        val constants = classConstants("com/nastybaster/pocketcalc/TrampolineActivity.class")
        assertTrue(
            "TrampolineActivity must call startActivity: without it the calculator is " +
                "never started and the app shows the trampoline's window for ever",
            constants.contains("startActivity")
        )
        assertTrue(
            "TrampolineActivity must name MainActivity, the screen it starts",
            constants.contains("MainActivity")
        )
    }

    /**
     * The readable names a class file carries: every method, field and class it refers to.
     *
     * Read as Latin-1 on purpose - the constant pool is length-prefixed UTF-8, and this
     * only needs to know whether a name is in there at all.
     */
    private fun classConstants(path: String): String {
        val stream = javaClass.classLoader?.getResourceAsStream(path)
            ?: error("class file not found on the test classpath: $path")
        return stream.use { String(it.readBytes(), Charsets.ISO_8859_1) }
    }
}

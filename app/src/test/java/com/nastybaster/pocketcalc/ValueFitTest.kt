package com.nastybaster.pocketcalc

import com.nastybaster.pocketcalc.ui.largestFittingSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The search that decides how big the number is drawn.
 *
 * It is the piece that keeps an ellipsis off the display: if it ever returned a size
 * that does not fit, the string would be cut. So it is tested against a pretend
 * measurer whose answer is a straight line, which is what a text measurer looks like
 * from the outside: a bigger size is wider text, until it runs out of room.
 */
class ValueFitTest {

    /** A measurer that says a size fits while `size * widthPerPoint` is inside `room`. */
    private fun line(room: Float, widthPerPoint: Float = 6f): (Float) -> Boolean =
        { size -> size * widthPerPoint <= room }

    @Test
    fun picksTheLargestSizeThatFits() {
        val room = 600f
        val size = largestFittingSize(floor = 12f, ceiling = 200f, fits = line(room))
        assertTrue("$size should fit", size * 6f <= room)
        assertTrue("$size leaves more than a point unused", (size + 0.5f) * 6f > room)
    }

    @Test
    fun usesTheCeilingWhenEverythingFits() {
        assertEquals(200f, largestFittingSize(12f, 200f) { true }, 0f)
    }

    @Test
    fun fallsBackToTheFloorWhenNothingFits() {
        assertEquals(12f, largestFittingSize(12f, 200f) { false }, 0f)
    }

    @Test
    fun aLongerStringGetsASmallerSize() {
        val short = largestFittingSize(12f, 200f, line(600f))
        val long = largestFittingSize(12f, 200f, line(300f))
        assertTrue("a longer string must not be drawn larger", long < short)
    }
}

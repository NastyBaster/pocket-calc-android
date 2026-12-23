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
        val floor = 12f
        val ceiling = 200f
        val size = largestFittingSize(floor = floor, ceiling = ceiling, fits = line(room))
        assertTrue("$size should fit", size * 6f <= room)
        // Eight halvings over the range, so the answer is within one step of the true
        // maximum: half a point on a display-sized range, which is finer than a pixel.
        // This is the precision the search promises, and it is the thing to hold it to.
        val step = (ceiling - floor) / 256f
        val best = room / 6f
        assertTrue("$size is more than one step below the true maximum $best", size >= best - step - 0.01f)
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

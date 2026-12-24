package com.nastybaster.pocketcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.DataInputStream
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The mark on the system splash.
 *
 * Anton saw a black frame between the trampoline's mark and our own animation. The
 * cause was in the theme: the calculator's `windowSplashScreenAnimatedIcon` was a
 * fully transparent shape, so its starting window drew a blank #111114 plate. It now
 * draws the mark, and the trampoline keeps the empty one - its window background
 * already shows the mark at 260 dp, and a second copy at 192 dp before it would be
 * the same mistake in the other direction.
 *
 * These tests can prove the theme says that and that the artwork is there at every
 * density. They cannot prove a window comes up on a ColorOS phone: there is no
 * Android runtime here, and the failure they guard against is a missing resource,
 * not a lifecycle.
 */
class SplashMarkIconTest {

    @Test
    fun theCalculatorSplashDrawsTheMark() {
        assertEquals(
            "Theme.PocketCalc must draw the mark on its starting window; an empty icon " +
                "is the blank plate Anton saw between the logo and the animation",
            "@drawable/$MARK_ICON",
            styleItem(CALCULATOR_STYLE, SPLASH_ICON)
        )
    }

    @Test
    fun theTrampolineSplashStaysEmpty() {
        assertEquals(
            "the trampoline's window background already carries the mark at 260 dp; its " +
                "starting window must stay empty or the mark steps 192 -> 260 -> 192",
            "@drawable/$EMPTY_ICON",
            styleItem(TRAMPOLINE_STYLE, SPLASH_ICON)
        )
    }

    @Test
    fun theIconShipsAtEveryDensityAtThePlatformSize() {
        for ((bucket, side) in DENSITIES) {
            val file = File(res(), "drawable-$bucket/$MARK_ICON.png")
            assertTrue("no $MARK_ICON.png in drawable-$bucket", file.isFile)
            val (width, height) = pngSize(file)
            assertEquals(
                "the splash icon is drawn at 192 dp, so drawable-$bucket must be $side px",
                side,
                width
            )
            assertEquals("drawable-$bucket must be square", width, height)
        }
    }

    // ---- reading the theme and the artwork ----------------------------------

    private fun styleItem(style: String, item: String): String? =
        styles().firstOrNull { it.getAttribute("name") == style }
            ?.childElements("item")
            ?.firstOrNull { it.getAttribute("name") == item }
            ?.textContent
            ?.trim()

    private fun styles(): List<Element> {
        val file = File(res(), "values-v31/themes.xml")
        assertTrue("no values-v31/themes.xml at ${file.absolutePath}", file.isFile)
        val document: Document = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(file)
        val nodes = document.getElementsByTagName("style")
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun Element.childElements(tag: String): List<Element> =
        (0 until childNodes.length)
            .mapNotNull { childNodes.item(it) as? Element }
            .filter { it.tagName == tag }

    /** Width and height straight out of the PNG header: no image library needed. */
    private fun pngSize(file: File): Pair<Int, Int> =
        DataInputStream(file.inputStream().buffered()).use { input ->
            val signature = ByteArray(8)
            input.readFully(signature)
            require(signature.contentEquals(PNG_SIGNATURE)) {
                "${file.name} is not a PNG"
            }
            input.readInt() // chunk length
            input.readFully(ByteArray(4)) // "IHDR"
            Pair(input.readInt(), input.readInt())
        }

    private fun res(): File {
        val candidates = listOf(File("src/main/res"), File("app/src/main/res"))
        return candidates.firstOrNull { it.isDirectory }
            ?: error("could not find res/ from ${File(".").absolutePath}")
    }

    private companion object {
        const val CALCULATOR_STYLE = "Theme.PocketCalc"
        const val TRAMPOLINE_STYLE = "Theme.PocketCalc.Trampoline"
        const val SPLASH_ICON = "android:windowSplashScreenAnimatedIcon"
        const val MARK_ICON = "splash_mark_icon"
        const val EMPTY_ICON = "splash_system_icon"
        val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(),
            0x0D, 0x0A, 0x1A, 0x0A
        )
        // The canvas, not the mark: 288 dp per density, with the mark at 192 dp
        // wide inside it so the icon mask keeps the central two thirds.
        val DENSITIES = listOf(
            "mdpi" to 288,
            "hdpi" to 432,
            "xhdpi" to 576,
            "xxhdpi" to 864,
            "xxxhdpi" to 1152
        )
    }
}

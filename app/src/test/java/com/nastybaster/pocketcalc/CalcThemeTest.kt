package com.nastybaster.pocketcalc

import androidx.compose.ui.graphics.luminance
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.darkSystemBarIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the theme list. No Android here either: a theme is just data.
 *
 * Run them with:  ./gradlew test
 */
class CalcThemeTest {

    @Test
    fun thereAreFiveThemes() = assertEquals(5, CalcTheme.entries.size)

    @Test
    fun theButtonVisitsEveryThemeOnceAndComesBack() {
        var theme = CalcTheme.AMBER
        val seen = mutableListOf(theme)
        repeat(CalcTheme.entries.size) {
            theme = theme.next()
            seen += theme
        }
        // Five taps from Amber: four other themes, then Amber again.
        assertEquals(CalcTheme.AMBER, theme)
        assertEquals(CalcTheme.entries.size, seen.distinct().size)
    }

    @Test
    fun everyThemeHasItsOwnColours() {
        val accents = CalcTheme.entries.map { it.palette.accent }
        assertEquals(CalcTheme.entries.size, accents.distinct().size)
    }

    @Test
    fun displayColoursAreReadableAndTheFinalResultHasTheStrongestAnswerColour() {
        for (theme in CalcTheme.entries) {
            val palette = theme.palette
            val background = palette.display.luminance()
            val colours = mapOf(
                "entry" to palette.ink,
                "expression" to palette.expression,
                "preview" to palette.preview,
                "result" to palette.result,
                "error" to palette.danger
            )
            val contrast = colours.mapValues { (_, colour) ->
                assertEquals("${theme.name}: display text is opaque", 1f, colour.alpha, 0f)
                val ink = colour.luminance()
                (maxOf(background, ink) + 0.05f) / (minOf(background, ink) + 0.05f)
            }
            for ((role, ratio) in contrast) {
                assertTrue("${theme.name}: $role contrast was $ratio", ratio >= 4.5f)
            }
            val result = contrast.getValue("result")
            assertTrue("${theme.name}: preview is softer than the result", result > contrast.getValue("preview"))
            assertTrue("${theme.name}: expression differs from the result", result > contrast.getValue("expression"))
        }
    }

    @Test
    fun theActiveOperatorIsLighterThanEqualsAndItsSymbolStaysReadable() {
        for (theme in CalcTheme.entries) {
            val palette = theme.palette
            val fill = palette.armedOperatorFill.luminance()
            assertTrue("${theme.name}: active operator is lighter than equals", fill > palette.eqTop.luminance())
            val ink = palette.armedOperatorInk.luminance()
            assertTrue("${theme.name}: active operator symbol has contrast", (fill + 0.05f) / (ink + 0.05f) >= 4.5f)
        }
    }

    @Test
    fun namesSurviveBeingSaved() {
        for (theme in CalcTheme.entries) {
            assertEquals(theme, CalcTheme.fromName(theme.name))
        }
    }

    @Test
    fun anUnknownSavedNameFallsBackToAmber() {
        assertEquals(CalcTheme.AMBER, CalcTheme.fromName(null))
        assertEquals(CalcTheme.AMBER, CalcTheme.fromName("SEPIA"))
    }

    @Test
    fun onlyPaperIsLight() {
        assertTrue(CalcTheme.PAPER.palette.isLight)
        assertEquals(1, CalcTheme.entries.count { it.palette.isLight })
    }

    /**
     * Every theme. Since the menu is drawn from the theme's own palette, the same
     * surface is behind the bars whether the menu is open or not.
     */
    @Test
    fun theBarIconsFollowTheSurfaceBehindThem() {
        for (theme in CalcTheme.entries) {
            assertEquals(
                "${theme.name}: only a light surface wants dark icons",
                theme.palette.isLight,
                darkSystemBarIcons(theme)
            )
        }
        assertTrue(darkSystemBarIcons(CalcTheme.PAPER))
        assertFalse(darkSystemBarIcons(CalcTheme.AMBER))
    }
}

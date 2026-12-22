package com.nastybaster.pocketcalc

import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.darkNavigationBarIcons
import com.nastybaster.pocketcalc.ui.darkStatusBarIcons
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
     * Every theme, both states of the screen. Both bars sit over the menu while it is
     * open - the menu covers the window, and the navigation bar is painted its colour -
     * and over the page when it is not. Only Paper's page is light.
     */
    @Test
    fun theBarIconsFollowWhatIsBehindThem() {
        for (theme in CalcTheme.entries) {
            assertFalse(
                "${theme.name}: the menu is dark in every theme",
                darkStatusBarIcons(theme, menuOpen = true)
            )
            assertEquals(
                "${theme.name}: with the menu closed the status bar sits over the page",
                theme.palette.isLight,
                darkStatusBarIcons(theme, menuOpen = false)
            )
            assertFalse(
                "${theme.name}: the bar is the menu's background while the menu is open",
                darkNavigationBarIcons(theme, menuOpen = true)
            )
            assertEquals(
                "${theme.name}: with the menu closed the bar sits over the page",
                theme.palette.isLight,
                darkNavigationBarIcons(theme, menuOpen = false)
            )
        }
        // Named, so a future change to the palettes shows up as this failing:
        assertTrue(darkNavigationBarIcons(CalcTheme.PAPER, menuOpen = false))
        assertFalse(darkNavigationBarIcons(CalcTheme.AMBER, menuOpen = false))
    }
}

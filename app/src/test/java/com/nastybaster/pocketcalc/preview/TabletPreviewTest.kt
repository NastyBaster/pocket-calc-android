package com.nastybaster.pocketcalc.preview

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcAction
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.Operator
import com.nastybaster.pocketcalc.reduce
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The two tablet shapes, drawn at 160 dpi so one dp is one pixel and the picture
 * is the same size as the window a tablet reports: 1280 by 800 held sideways,
 * 800 by 1280 held upright.
 *
 * The landscape one is the regression test for the bug a tablet found: a wide
 * window on its side must get the rails layout, not the portrait layout
 * stretched across the screen.
 */

/** 48 500 x 3 = 145 500, then a fresh multiply, so both display lines are in use. */
private fun sampleState(): CalcState {
    var state = CalcState()
    for (digit in "48500") state = state.reduce(CalcAction.Digit(digit))
    state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
    state = state.reduce(CalcAction.Digit('3'))
    state = state.reduce(CalcAction.Equals)
    return state.reduce(CalcAction.Op(Operator.MULTIPLY))
}

/** A 10 inch tablet on its side: 1280 by 800 dp. Must be the rails layout. */
class TabletLandscapeTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1280,
            screenHeight = 800,
            xdpi = 160,
            ydpi = 160,
            density = Density.MEDIUM,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun landscape() {
        paparazzi.snapshot(name = "tablet-landscape") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(state = sampleState(), theme = CalcTheme.AMBER, onAction = {}, onCycleTheme = {})
            }
        }
    }
}

/** The same tablet upright: 800 by 1280 dp. Keeps the column layout, grown. */
class TabletPortraitTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 800,
            screenHeight = 1280,
            xdpi = 160,
            ydpi = 160,
            density = Density.MEDIUM,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun portrait() {
        paparazzi.snapshot(name = "tablet-portrait") {
            PocketCalcTheme(CalcTheme.PAPER) {
                CalcScreen(state = sampleState(), theme = CalcTheme.PAPER, onAction = {}, onCycleTheme = {})
            }
        }
    }
}

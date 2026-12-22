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
 * The two pictures the store listing needs: one phone held upright and one held
 * sideways, both 16:9 at a size Play accepts.
 *
 * These are renders of [CalcScreen] itself, not drawings of it, so what they
 * show is what the app draws. Record them with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*StoreShot*'
 *
 * and the files land in app/src/test/snapshots/images.
 *
 * One rule per class: Paparazzi is a JUnit rule, and two of them on one class
 * would take turns reconfiguring the same renderer.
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

/** 1080 by 1920, a phone upright, amber theme. */
class StoreShotPortraitTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 1920,
            xdpi = 420,
            ydpi = 420,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun portrait() {
        paparazzi.snapshot(name = "store-portrait") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(state = sampleState(), theme = CalcTheme.AMBER, onAction = {}, onCycleTheme = {})
            }
        }
    }
}

/** 1920 by 1080, a phone on its side, paper theme, so the rails are visible. */
class StoreShotLandscapeTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1920,
            screenHeight = 1080,
            xdpi = 420,
            ydpi = 420,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun landscape() {
        paparazzi.snapshot(name = "store-landscape") {
            PocketCalcTheme(CalcTheme.PAPER) {
                CalcScreen(state = sampleState(), theme = CalcTheme.PAPER, onAction = {}, onCycleTheme = {})
            }
        }
    }
}

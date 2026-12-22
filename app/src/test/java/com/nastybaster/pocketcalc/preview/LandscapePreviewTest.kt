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
 * The landscape screen, rendered off-device at 914 by 411 dp.
 *
 * Not a mock-up: this is CalcScreen itself, so the rails, the keys, the display
 * and the theme key are the ones the app draws. Run it with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*LandscapePreviewTest'
 *
 * and the picture lands in app/src/test/snapshots/images.
 */
class LandscapePreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 2742,
            screenHeight = 1233,
            xdpi = 480,
            ydpi = 480,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun landscape() {
        val state = sampleState()
        paparazzi.snapshot(name = "landscape-rails") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(state = state, theme = CalcTheme.AMBER, onAction = {}, onCycleTheme = {})
            }
        }
    }

    /** 48 500 x 3 = 145 500, then a fresh multiply, so both display lines are in use. */
    private fun sampleState(): CalcState {
        var state = CalcState()
        for (digit in "48500") state = state.reduce(CalcAction.Digit(digit))
        state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
        state = state.reduce(CalcAction.Digit('3'))
        state = state.reduce(CalcAction.Equals)
        return state.reduce(CalcAction.Op(Operator.MULTIPLY))
    }
}

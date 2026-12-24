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
 * The top of the app, drawn by the app, for the store's feature graphic.
 *
 * The banner itself is composed outside this render: this file only produces the real
 * top edge at real proportions, and the crop and the widened ground are done to the
 * PNG afterwards. Nothing here is redrawn for the store.
 *
 * The sum is the engine's: 128 x 64, pressed through the same reduce() the keys call,
 * so the small line carries the operation and the big line carries 8 192.
 */
class FeatureGraphicTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1646,
            screenHeight = 2926,
            xdpi = 420,
            ydpi = 420,
            density = Density.XXXHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun topOfTheApp() {
        var state = CalcState()
        for (digit in "128") state = state.reduce(CalcAction.Digit(digit))
        state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
        for (digit in "64") state = state.reduce(CalcAction.Digit(digit))
        state = state.reduce(CalcAction.Equals)
        // The engine clears the small line on equals: it only ever carries a pending
        // operation. So the result stays on the big line and a fresh multiply puts a
        // pending operation back above it - the same shape the store screenshots use.
        state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
        val sum = state
        paparazzi.snapshot(name = "feature-top") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(state = sum, theme = CalcTheme.AMBER, onAction = {}, onOpenMenu = {})
            }
        }
    }
}

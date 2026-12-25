package com.nastybaster.pocketcalc.preview

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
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
 * The screen in windows too small for it, which is where the layout used to give up.
 *
 * The store listing promises every key is at least 48 dp. That promise is what these
 * pictures check: at 200 per cent text in a 320 by 480 window, in landscape, and in a
 * split-screen half. The order of concessions is fixed - the display gives up its blank
 * space first, the keys keep their floor, and the pad scrolls only as the last resort.
 */
private fun scaledDensity(fontScale: Float) = object : Density {
    override val density: Float = 2.625f
    override val fontScale: Float = fontScale
}

private fun sum(): CalcState {
    var state = CalcState()
    for (digit in "128") state = state.reduce(CalcAction.Digit(digit))
    state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
    for (digit in "64") state = state.reduce(CalcAction.Digit(digit))
    return state
}

class SmallWindowTest {

    private fun paparazzi(width: Int, height: Int, landscape: Boolean) = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = width,
            screenHeight = height,
            xdpi = 420,
            ydpi = 420,
            density = AndroidDensity.XXHIGH,
            orientation = if (landscape) ScreenOrientation.LANDSCAPE else ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @get:Rule
    val paparazzi = paparazzi(840, 1260, landscape = false)

    private fun shot(name: String, fontScale: Float) {
        paparazzi.snapshot(name = name) {
            CompositionLocalProvider(LocalDensity provides scaledDensity(fontScale)) {
                PocketCalcTheme(CalcTheme.AMBER) {
                    CalcScreen(state = sum(), theme = CalcTheme.AMBER, onAction = {}, onOpenMenu = {})
                }
            }
        }
    }

    /** 320 by 480 dp, the window the audit clipped the result in, at 200 per cent text. */
    @Test
    fun smallWindowAtTwoHundredPercent() = shot("small-320x480-font2", 2f)

}

/** Split screen: 320 by 300 dp, the half a window gets when another app shares it. */
class SplitScreenTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 840,
            screenHeight = 788,
            xdpi = 420,
            ydpi = 420,
            density = AndroidDensity.XXHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun splitScreen() {
        paparazzi.snapshot(name = "small-split-320x300") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(state = sum(), theme = CalcTheme.AMBER, onAction = {}, onOpenMenu = {})
            }
        }
    }
}

/** 480 by 320 dp, a phone on its side, at 200 per cent text. */
class SmallWindowLandscapeTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1260,
            screenHeight = 840,
            xdpi = 420,
            ydpi = 420,
            density = AndroidDensity.XXHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun landscapeAtTwoHundredPercent() {
        paparazzi.snapshot(name = "small-landscape-480x320-font2") {
            CompositionLocalProvider(LocalDensity provides scaledDensity(2f)) {
                PocketCalcTheme(CalcTheme.AMBER) {
                    CalcScreen(state = sum(), theme = CalcTheme.AMBER, onAction = {}, onOpenMenu = {})
                }
            }
        }
    }
}

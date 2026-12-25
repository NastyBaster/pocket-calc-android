package com.nastybaster.pocketcalc.preview

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * His phone's window, 411 dp wide, one pixel per dp-third: 1233 by 2664 at xxhdpi.
 *
 * Two pictures, the page and the open menu, so the MENU button and the close X can be
 * measured off the same window and compared rather than reasoned about.
 */
class AnchorMeasureTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1233,
            screenHeight = 2664,
            xdpi = 480,
            ydpi = 480,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun thePage() = paparazzi.snapshot(name = "anchor-page-411") {
        PocketCalcTheme(CalcTheme.AMBER) {
            CalcScreen(state = CalcState(), theme = CalcTheme.AMBER, onAction = {}, onOpenMenu = {})
        }
    }

    @Test
    fun theMenu() = paparazzi.snapshot(name = "anchor-menu-411") {
        PocketCalcTheme(CalcTheme.AMBER) {
            CalcScreen(
                state = CalcState(),
                theme = CalcTheme.AMBER,
                onAction = {},
                onOpenMenu = {},
                menuOpen = true,
                menuInitialTimeMs = 500
            )
        }
    }
}

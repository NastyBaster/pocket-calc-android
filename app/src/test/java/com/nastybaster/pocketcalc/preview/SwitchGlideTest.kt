package com.nastybaster.pocketcalc.preview

import androidx.compose.runtime.CompositionLocalProvider
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.LocalSwitchGlide
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The full screen switch caught halfway.
 *
 * The glide cannot be photographed from a still unless the still is told where to
 * stand, so LocalSwitchGlide pins it at half. Compare with the settled menu: the thumb
 * should be in the middle with the track a blend of its two colours, not snapped to
 * either end.
 */
class SwitchGlideTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2280,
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
    fun halfway() = paparazzi.snapshot(name = "switch-halfway") {
        CompositionLocalProvider(LocalSwitchGlide provides 0.5f) {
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

    @Test
    fun settledOff() = paparazzi.snapshot(name = "switch-off") {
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

    @Test
    fun settledOn() = paparazzi.snapshot(name = "switch-on") {
        PocketCalcTheme(CalcTheme.AMBER) {
            CalcScreen(
                state = CalcState(),
                theme = CalcTheme.AMBER,
                onAction = {},
                onOpenMenu = {},
                menuOpen = true,
                fullScreen = true,
                menuInitialTimeMs = 500
            )
        }
    }
}

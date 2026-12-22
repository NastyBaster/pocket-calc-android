package com.nastybaster.pocketcalc.preview

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The calculator and the menu at the same density, so the header rows can be compared.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*MenuAlignment*'
 */
class MenuAlignmentTest {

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

    private fun shot(name: String, theme: CalcTheme, menu: Boolean) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(theme) {
                CalcScreen(
                    state = CalcState(),
                    theme = theme,
                    onAction = {},
                    onOpenMenu = {},
                    soundMode = SoundMode.SOUND,
                    menuOpen = menu,
                    fullScreen = true,
                    menuInitialTimeMs = 500
                )
            }
        }
    }

    @Test
    fun calculatorAmber() = shot("align-calc-amber", CalcTheme.AMBER, menu = false)

    @Test
    fun menuAmber() = shot("align-menu-amber", CalcTheme.AMBER, menu = true)

    @Test
    fun menuPaper() = shot("align-menu-paper", CalcTheme.PAPER, menu = true)

    @Test
    fun calculatorPaper() = shot("align-calc-paper", CalcTheme.PAPER, menu = false)
}

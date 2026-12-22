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
 * The menu in all five themes, at his phone's window size.
 *
 * The menu is drawn from the theme's own palette, so Paper's menu is cream with dark
 * text and the four dark themes stay dark. His window is 1170 by 2532 pixels at 2.75,
 * which is 425 by 921 dp; the render is set to that dp size so the page lays out the
 * way it does on the phone.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*MenuThemeShots*'
 */
class MenuThemeShotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1275,
            screenHeight = 2763,
            xdpi = 480,
            ydpi = 480,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    private fun shot(name: String, theme: CalcTheme) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(theme) {
                CalcScreen(
                    state = CalcState(),
                    theme = theme,
                    onAction = {},
                    onOpenMenu = {},
                    soundMode = SoundMode.SOUND,
                    menuOpen = true,
                    fullScreen = true,
                    menuInitialTimeMs = 500
                )
            }
        }
    }

    @Test
    fun amber() = shot("theme-amber", CalcTheme.AMBER)

    @Test
    fun matrix() = shot("theme-matrix", CalcTheme.MATRIX)

    @Test
    fun grayscale() = shot("theme-grayscale", CalcTheme.GRAYSCALE)

    @Test
    fun ocean() = shot("theme-ocean", CalcTheme.OCEAN)

    @Test
    fun paper() = shot("theme-paper", CalcTheme.PAPER)
}

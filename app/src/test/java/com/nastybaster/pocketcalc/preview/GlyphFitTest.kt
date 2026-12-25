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
 * Every theme, both orientations, at the size the keys are drawn.
 *
 * The glyphs are now a share of the key they sit in rather than a letter size chosen
 * once, so the thing to check is that no theme's font makes one of them spill over the
 * edge of its key. The monospace theme is the one to watch: its characters are all the
 * same width, and the three character labels are the widest thing on the pad.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*GlyphFit*'
 */
class GlyphFitPortraitTest {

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
    fun everyTheme() {
        for (theme in CalcTheme.entries) {
            paparazzi.snapshot(name = "glyphs-portrait-${theme.name.lowercase()}") {
                PocketCalcTheme(theme) {
                    CalcScreen(state = CalcState(), theme = theme, onAction = {}, onOpenMenu = {})
                }
            }
        }
    }
}

class GlyphFitLandscapeTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 2280,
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
    fun everyTheme() {
        for (theme in CalcTheme.entries) {
            paparazzi.snapshot(name = "glyphs-landscape-${theme.name.lowercase()}") {
                PocketCalcTheme(theme) {
                    CalcScreen(state = CalcState(), theme = theme, onAction = {}, onOpenMenu = {})
                }
            }
        }
    }
}

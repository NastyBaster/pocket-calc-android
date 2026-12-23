package com.nastybaster.pocketcalc.preview

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.Operator
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The screen with the system text size turned up.
 *
 * The key glyphs are a fraction of the key they sit in and the display lines are
 * measured to fit, so both should be immune to the font scale setting - but that is a
 * claim about code, and this is the picture that proves it. Render with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*FontScaleTest'
 */
private fun scaled(fontScale: Float) = object : Density {
    override val density: Float = 3f
    override val fontScale: Float = fontScale
}

class FontScalePortraitTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2280,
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
    fun atThirteen() = shot("fontscale-portrait-1.3", 1.3f)

    @Test
    fun atOne() = shot("fontscale-portrait-1.0", 1.0f)

    @Test
    fun atEightyFive() = shot("fontscale-portrait-0.85", 0.85f)

    @Test
    fun atTwenty() = shot("fontscale-portrait-2.0", 2.0f)

    private fun shot(name: String, fontScale: Float) {
        paparazzi.snapshot(name = name) {
            CompositionLocalProvider(LocalDensity provides scaled(fontScale)) {
                PocketCalcTheme(CalcTheme.PAPER) {
                    CalcScreen(
                        state = CalcState(entry = "0.000000123456", acc = 48500.0, op = Operator.MULTIPLY),
                        theme = CalcTheme.PAPER,
                        onAction = {},
                        onOpenMenu = {}
                    )
                }
            }
        }
    }
}

class FontScaleLandscapeTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 2280,
            screenHeight = 1080,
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
    fun atThirteen() = shot("fontscale-landscape-1.3", 1.3f)

    @Test
    fun atOne() = shot("fontscale-landscape-1.0", 1.0f)

    @Test
    fun atEightyFive() = shot("fontscale-landscape-0.85", 0.85f)

    @Test
    fun atTwenty() = shot("fontscale-landscape-2.0", 2.0f)

    private fun shot(name: String, fontScale: Float) {
        paparazzi.snapshot(name = name) {
            CompositionLocalProvider(LocalDensity provides scaled(fontScale)) {
                PocketCalcTheme(CalcTheme.AMBER) {
                    CalcScreen(
                        state = CalcState(entry = "0.000000123456", acc = 48500.0, op = Operator.MULTIPLY),
                        theme = CalcTheme.AMBER,
                        onAction = {},
                        onOpenMenu = {}
                    )
                }
            }
        }
    }
}

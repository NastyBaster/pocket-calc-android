package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.Header
import com.nastybaster.pocketcalc.ui.LocalCalcPalette
import com.nastybaster.pocketcalc.ui.MenuGlyphKind
import com.nastybaster.pocketcalc.ui.Metrics
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The two candidate menu buttons, in the real header, at real size, in Amber.
 *
 * The header is the app's own composable, so what these show is what the screen draws:
 * the title, and the button on the right. Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*MenuButtonShots*'
 */
class MenuButtonShotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 240,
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
    fun skipBars() = render("menu-button-skip") {
        Header(
            palette = LocalCalcPalette.current,
            metrics = Metrics.of(1f),
            onOpenMenu = {},
            menuGlyph = MenuGlyphKind.SKIP
        )
    }

    @Test
    fun tearAtRest() = render("menu-button-tear-rest") {
        Header(
            palette = LocalCalcPalette.current,
            metrics = Metrics.of(1f),
            onOpenMenu = {},
            menuGlyph = MenuGlyphKind.TEAR,
            menuTear = 0f
        )
    }

    @Test
    fun tearMidTear() = render("menu-button-tear-mid") {
        Header(
            palette = LocalCalcPalette.current,
            metrics = Metrics.of(1f),
            onOpenMenu = {},
            menuGlyph = MenuGlyphKind.TEAR,
            menuTear = 0.7f
        )
    }

    private fun render(name: String, content: @Composable () -> Unit) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(CalcTheme.AMBER) {
                val palette = LocalCalcPalette.current
                Box(Modifier.fillMaxSize().background(palette.paper)) {
                    content()
                }
            }
        }
    }
}

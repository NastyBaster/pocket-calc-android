package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.LocalCalcPalette
import com.nastybaster.pocketcalc.ui.MenuButton
import com.nastybaster.pocketcalc.ui.MenuGlyphKind
import com.nastybaster.pocketcalc.ui.MenuMorphButton
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The menu mark and the close mark, side by side at real size, at device density.
 *
 * No downscaling on the way out: a small render hid a stroke weight difference once
 * already, and this is the picture that has to show it.
 */
class MenuGlyphCompareTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 480,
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
    fun marks() {
        paparazzi.snapshot(name = "menu-glyphs") {
            PocketCalcTheme(CalcTheme.AMBER) {
                val palette = LocalCalcPalette.current
                Box(
                    Modifier.fillMaxSize().background(palette.paper),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(40.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MenuButton(ink = palette.inkDim, onClick = {}, glyph = MenuGlyphKind.SKIP)
                        MenuMorphButton(ink = palette.inkDim, morph = 1f, onClick = {})
                    }
                }
            }
        }
    }
}

package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.LocalCalcPalette
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import com.nastybaster.pocketcalc.ui.SoundGlyph
import org.junit.Rule
import org.junit.Test

/**
 * The three states of the sound button, side by side at the size the header draws
 * them.
 *
 * The whole point of the control is that the icon alone says which mode is on, so
 * the only way to check it is to look at it. Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*SoundModeShots*'
 */
class SoundModeShotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 640,
            screenHeight = 300,
            orientation = ScreenOrientation.LANDSCAPE,
            xdpi = 420,
            ydpi = 420,
            density = Density.XXHIGH,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun threeModes() {
        paparazzi.snapshot(name = "sound-modes") {
            PocketCalcTheme(CalcTheme.AMBER) {
                val palette = LocalCalcPalette.current
                Box(
                    Modifier.fillMaxSize().background(palette.paper),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (mode in SoundMode.values()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SoundGlyph(mode = mode, ink = palette.inkDim, modifier = Modifier.size(44.dp))
                                Text(
                                    text = mode.label,
                                    color = palette.inkDim,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

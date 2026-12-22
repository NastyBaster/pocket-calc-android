package com.nastybaster.pocketcalc.preview

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.MenuOverlay
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The menu, settled, at phone size.
 *
 * The glitch is a moving thing and a still frame cannot judge it, but the page it
 * settles into can be judged, and that is what this records. Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*MenuShot*'
 */
class MenuShotTest {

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

    @Test
    fun menu() {
        paparazzi.snapshot(name = "menu") {
            PocketCalcTheme(CalcTheme.AMBER) {
                MenuOverlay(
                    theme = CalcTheme.AMBER,
                    soundMode = SoundMode.SOUND,
                    fullScreen = true,
                    onPickTheme = {},
                    onPickSound = {},
                    onToggleFullScreen = {},
                    onClosed = {},
                    initialTimeMs = 500
                )
            }
        }
    }
}

package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.MenuOverlay
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import com.nastybaster.pocketcalc.ui.launch.SplashFrames
import org.junit.Rule
import org.junit.Test

/**
 * The bottom of the menu, with the navigation bar where the phone puts it.
 *
 * The menu's background runs to the bottom of the window, but its content keeps clear
 * of the band the navigation buttons live in. The band is painted here the way the
 * system bar will paint it - the page's own colour, opaque - so the crop shows what the
 * phone shows, minus the buttons themselves, which belong to the system and cannot be
 * drawn in a render.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*MenuBottom*'
 */
class MenuBottomTest {

    /** The navigation bar on his phone, in dp. Three buttons, so the taller bar. */
    private val navBar = 48.dp

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            // His phone's window in dp: 1170 by 2532 pixels at 2.75, which is 425 by
            // 921 dp. The dp size is what decides the layout, so the render is set to
            // that size and not to a smaller window that would hide a squeeze.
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

    private fun shot(name: String, theme: CalcTheme, withBar: Boolean) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(theme) {
                BoxWithConstraints(Modifier.fillMaxSize().background(theme.palette.paper)) {
                    println("WINDOW-DP " + maxWidth.value + " x " + maxHeight.value)
                    MenuOverlay(
                        theme = theme,
                        soundMode = SoundMode.SOUND,
                        fullScreen = true,
                        onPickTheme = {},
                        onPickSound = {},
                        onToggleFullScreen = {},
                        onClosed = {},
                        headerTop = 24.dp,
                        contentPadding = 16.dp,
                        bottomInset = navBar,
                        initialTimeMs = 500
                    )
                    if (withBar) {
                        // The bar the system draws over the app: opaque, the colour of
                        // what sits above it, with the three buttons on it.
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(navBar)
                                .background(androidx.compose.ui.graphics.Color(SplashFrames.Background))
                        )
                    }
                }
            }
        }
    }

    @Test
    fun amberWithBar() = shot("bottom-amber-bar", CalcTheme.AMBER, withBar = true)

    @Test
    fun amberWithoutBar() = shot("bottom-amber-bare", CalcTheme.AMBER, withBar = false)

    @Test
    fun paperWithBar() = shot("bottom-paper-bar", CalcTheme.PAPER, withBar = true)
}

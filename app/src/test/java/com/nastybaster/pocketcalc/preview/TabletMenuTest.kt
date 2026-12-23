package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import org.junit.Rule
import org.junit.Test

/**
 * The menu on his tablet, on its side, where the single column already fits.
 *
 * 1156 by 723 dp is the window his tablet screenshots come out at: the crest in them is
 * 56 dp tall and 62 pixels, so the picture is 1.107 pixels to the dp, and 1280 by 800
 * pixels is that divided by 1.107. Rendering the dp size is what makes the layout
 * decision comparable: the rule under test is "does the single column fit", and it is
 * decided in dp.
 *
 * The tablet uses gesture navigation, so the only system bar on the side is the pill at
 * the bottom, and that is what is painted here.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*TabletMenuTest'
 */
class TabletMenuTest {

    /** The gesture navigation area at the bottom, in dp. */
    private val gestureBar = 24.dp

    /** The status bar, in dp. Present unless full screen is on. */
    private val statusBar = 24.dp

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 2312,
            screenHeight = 1446,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    private fun shot(name: String, fullScreen: Boolean) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(CalcTheme.AMBER) {
                BoxWithConstraints(Modifier.fillMaxSize().background(CalcTheme.AMBER.palette.paper)) {
                    val outer = (minOf(maxWidth, maxHeight) * 0.045f).coerceIn(14.dp, 40.dp)
                    val top = (if (fullScreen) 0.dp else statusBar) + outer + 4.dp
                    println("TABLET-DP " + maxWidth.value + " x " + maxHeight.value +
                        " outer=" + outer.value + " headerTop=" + top.value)
                    MenuOverlay(
                        theme = CalcTheme.AMBER,
                        soundMode = SoundMode.SOUND,
                        fullScreen = fullScreen,
                        onPickTheme = {},
                        onPickSound = {},
                        onToggleFullScreen = {},
                        onClosed = {},
                        headerTop = top,
                        contentPadding = outer,
                        bottomInset = gestureBar,
                        initialTimeMs = 500
                    )
                    if (!fullScreen) {
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(statusBar)
                                .background(CalcTheme.AMBER.palette.paper)
                        )
                    }
                    // The gesture bar: the pill, on the colour of what sits above it.
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(gestureBar)
                            .background(CalcTheme.AMBER.palette.paper)
                    ) {
                        Canvas(Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                            val pillWidth = size.width * 0.12f
                            drawRoundRect(
                                color = CalcTheme.AMBER.palette.ink.copy(alpha = 0.8f),
                                topLeft = androidx.compose.ui.geometry.Offset(
                                    (size.width - pillWidth) / 2f,
                                    size.height / 2f - size.height * 0.12f
                                ),
                                size = androidx.compose.ui.geometry.Size(pillWidth, size.height * 0.24f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height * 0.12f)
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun withTheStatusBar() = shot("tablet-menu-status", fullScreen = false)

    @Test
    fun inFullScreen() = shot("tablet-menu-fullscreen", fullScreen = true)
}

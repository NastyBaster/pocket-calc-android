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
import org.junit.Rule
import org.junit.Test

/**
 * Anton's phone on its side, at the size it actually reports.
 *
 * His 8.31 screenshots are 1280 by 576 pixels with the mark 25 dp tall, which puts
 * the window at about 948 by 427 dp - not the 800 by 360 the older renders model.
 * That is the geometry the two-column page has to fit in with the status bar over
 * it, so it is rendered here at exactly that size.
 */
class PhoneLandscapeMenuTest {

    private val statusBar = 18.5.dp

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            // Pixels, not dp: 948 by 427 dp at XHIGH is 1896 by 854 pixels.
            screenWidth = 1896,
            screenHeight = 854,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun withTheStatusBar() = shot("phone-landscape-status", fullScreen = false)

    @Test
    fun inFullScreen() = shot("phone-landscape-fullscreen", fullScreen = true)

    private fun shot(name: String, fullScreen: Boolean) {
        paparazzi.snapshot(name = name) {
            val theme = CalcTheme.AMBER
            PocketCalcTheme(theme) {
                BoxWithConstraints(Modifier.fillMaxSize().background(theme.palette.paper)) {
                    val outer = (minOf(maxWidth, maxHeight) * 0.045f).coerceIn(14.dp, 40.dp)
                    val top = (if (fullScreen) 0.dp else statusBar) + outer + 4.dp
                    println(
                        "PHONE-DP window=" + maxWidth.value + "x" + maxHeight.value +
                            " outer=" + outer.value + " headerTop=" + top.value +
                            " topInset=" + (if (fullScreen) 0f else statusBar.value)
                    )
                    MenuOverlay(
                        theme = theme,
                        soundMode = SoundMode.SOUND,
                        fullScreen = fullScreen,
                        onPickTheme = {},
                        onPickSound = {},
                        onToggleFullScreen = {},
                        onClosed = {},
                        headerTop = top,
                        contentPadding = outer,
                        bottomInset = 0.dp,
                        startInset = 0.dp,
                        endInset = 48.dp,
                        topInset = if (fullScreen) 0.dp else statusBar,
                        initialTimeMs = 500
                    )
                    if (!fullScreen) {
                        Box(
                            Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .height(statusBar)
                                .background(theme.palette.paper)
                        )
                    }
                }
            }
        }
    }
}

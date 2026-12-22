package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcAction
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.Operator
import com.nastybaster.pocketcalc.reduce
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import com.nastybaster.pocketcalc.ui.launch.GlitchOverlay
import com.nastybaster.pocketcalc.ui.launch.GlitchRenderer
import com.nastybaster.pocketcalc.ui.launch.fadeAlpha
import org.junit.Rule
import org.junit.Test

/**
 * The launch animation, drawn by the code the app runs, one frame at a time.
 *
 * This is not a mock-up of the animation: [GlitchOverlay] is the composable the
 * launch screen draws, and [fadeAlpha] is the fade the launch screen applies, so
 * a picture from here is a picture of a frame the phone would have shown. The
 * calculator underneath is the real [CalcScreen], so the reveal at the end is the
 * real reveal.
 *
 * Run it with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*SplashPreviewTest*'
 *
 * and the frames land in app/src/test/snapshots/images.
 */

/** 50 milliseconds apart, so the twelve pictures make a half-second animation. */
private val FRAMES = listOf(0, 50, 100, 150, 200, 250, 300, 350, 400, 450, 500)

private fun state(): CalcState {
    var s = CalcState()
    for (digit in "48500") s = s.reduce(CalcAction.Digit(digit))
    s = s.reduce(CalcAction.Op(Operator.MULTIPLY))
    s = s.reduce(CalcAction.Digit('3'))
    return s.reduce(CalcAction.Equals)
}

private fun frame(tMs: Int): @androidx.compose.runtime.Composable () -> Unit = {
    PocketCalcTheme(CalcTheme.AMBER) {
        Box(Modifier.fillMaxSize()) {
            CalcScreen(state = state(), theme = CalcTheme.AMBER, onAction = {}, onCycleTheme = {})
            GlitchOverlay(tMs = tMs, modifier = Modifier.alpha(fadeAlpha(tMs)))
        }
    }
}

/** His phone: 1080 by 2400, upright. */
class SplashPhoneTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2400,
            xdpi = 440,
            ydpi = 440,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun launch() {
        for (t in FRAMES) {
            paparazzi.snapshot(name = "phone-%03d".format(t), composable = frame(t))
        }
    }
}

/** His tablet: 1280 by 800, on its side. The layout must survive the animation. */
class SplashTabletTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1280,
            screenHeight = 800,
            xdpi = 160,
            ydpi = 160,
            density = Density.MEDIUM,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun launch() {
        for (t in FRAMES) {
            paparazzi.snapshot(name = "tablet-%03d".format(t), composable = frame(t))
        }
    }
}

/** The last frame must be the clean mark, on both shapes. */
class SplashSettledTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 800,
            screenHeight = 1280,
            xdpi = 160,
            ydpi = 160,
            density = Density.MEDIUM,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun settled() {
        paparazzi.snapshot(name = "mark-only") {
            PocketCalcTheme(CalcTheme.AMBER) {
                GlitchOverlay(tMs = GlitchRenderer.SETTLE_MS.toInt())
            }
        }
    }
}

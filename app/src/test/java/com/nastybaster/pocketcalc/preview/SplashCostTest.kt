package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.ui.launch.SplashFrames
import org.junit.Rule
import org.junit.Test

/**
 * What the frames cost to decode, measured rather than assumed.
 *
 * The launch screen decodes a frame only when it needs it, into one reused
 * bitmap. This measures that path with the app's own [SplashFrames] class: the
 * first frame from cold, and the other twenty-nine reusing the buffer.
 *
 * The numbers come from the JVM harness (layoutlib and Skia on a desktop CPU), so
 * they are a lower bound for a phone, not a substitute for one. They answer the
 * design question: is decoding a frame cheap enough to do inside a frame, or does
 * it have to happen ahead of time?
 */
class SplashCostTest {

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
    fun decodeCost() {
        paparazzi.snapshot(name = "decode-cost") { Measure() }
    }

    @Composable
    private fun Measure() {
        val context = LocalContext.current
        Box(Modifier.fillMaxSize()) {
            val frames = SplashFrames(context)
            var t0 = System.nanoTime()
            frames.frame(0)
            val first = (System.nanoTime() - t0) / 1_000_000.0

            t0 = System.nanoTime()
            for (i in 1 until SplashFrames.FRAMES) frames.frame(i)
            val rest = (System.nanoTime() - t0) / 1_000_000.0

            println(
                "SPLASH-COST first-frame=" + "%.1f".format(first) +
                    " ms, remaining-" + (SplashFrames.FRAMES - 1) + "=" + "%.1f".format(rest) +
                    " ms, per-frame=" + "%.2f".format(rest / (SplashFrames.FRAMES - 1)) + " ms"
            )
        }
    }
}

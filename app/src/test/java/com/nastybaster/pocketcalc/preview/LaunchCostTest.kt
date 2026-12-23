package com.nastybaster.pocketcalc.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.R
import com.nastybaster.pocketcalc.ui.launch.SplashFrames
import org.junit.Rule
import org.junit.Test

/**
 * What the two things that left the launch path used to cost.
 *
 * Both are drawn here with the app's own code - the theme's launcher icon into the
 * bitmap the app switcher is handed, and the first frame of the launch animation - so
 * the numbers are the real path and not an estimate of it. They come from this JVM
 * harness (layoutlib and Skia on a desktop CPU), which makes them a lower bound for a
 * phone rather than a substitute for one: they answer the design question, which is
 * whether these belong between the tap and the first frame.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*LaunchCostTest'
 */
class LaunchCostTest {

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
    fun switcherIconCost() {
        paparazzi.snapshot(name = "launch-cost") { MeasureSwitcherIcon() }
    }

    @Composable
    private fun MeasureSwitcherIcon() {
        val context = LocalContext.current
        Box(Modifier.fillMaxSize()) {
            val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher_amber)
            // Warm: the drawable class and the canvas are already loaded by the time the
            // app does this, so the cold first call is measured separately.
            repeat(2) { drawSwitcherIcon(drawable!!) }
            val cold = time { drawSwitcherIcon(drawable!!) }
            val warm = (1..10).map { time { drawSwitcherIcon(drawable!!) } }.average()
            println(
                "SWITCHER-ICON-COST first=" + "%.2f".format(cold) + " ms, mean-of-10=" +
                    "%.2f".format(warm) + " ms, bitmap=" + (256 * 256 * 4 / 1024) + " KB"
            )
            val frames = SplashFrames(context)
            val first = time { frames.frame(0) }
            println("SPLASH-FIRST-FRAME-COST " + "%.2f".format(first) + " ms")
        }
    }

    private fun drawSwitcherIcon(drawable: android.graphics.drawable.Drawable) {
        val bitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, 256, 256)
        drawable.draw(canvas)
    }

    private inline fun time(block: () -> Unit): Double {
        val t0 = System.nanoTime()
        block()
        return (System.nanoTime() - t0) / 1_000_000.0
    }
}

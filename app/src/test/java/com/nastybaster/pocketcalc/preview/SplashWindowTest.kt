package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.R
import org.junit.Rule
import org.junit.Test

/**
 * The window background, which is the first thing on screen after a cold-start tap.
 *
 * It is inflated from the app's own resource and drawn by Android, so this is the
 * picture the window manager puts up while the process is still starting. If the
 * mark were missing or off-centre here, that is what the user would see before the
 * animation begins.
 */
class SplashWindowTest {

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
    fun windowBackground() {
        paparazzi.snapshot(name = "splash-window") { Drawable() }
    }

    @Composable
    private fun Drawable() {
        val context = LocalContext.current
        Canvas(Modifier.fillMaxSize()) {
            ContextCompat.getDrawable(context, R.drawable.splash_window)?.let {
                it.setBounds(0, 0, size.width.toInt(), size.height.toInt())
                it.draw(drawContext.canvas.nativeCanvas)
            }
        }
    }
}

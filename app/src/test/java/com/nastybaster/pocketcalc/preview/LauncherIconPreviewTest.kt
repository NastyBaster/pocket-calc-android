package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.R
import org.junit.Rule
import org.junit.Test

/**
 * The launcher icon, drawn by Android from the app's own adaptive-icon resources
 * and masked the way a launcher masks it.
 *
 * This is not a drawing of the icon: [R.mipmap.ic_launcher_rsn] is the resource
 * the manifest points at, inflated into an AdaptiveIconDrawable and drawn by
 * Android's own code. The three masks are the shapes launchers use. What this
 * cannot show is a particular launcher's shadow, label and grid, so the frames sit
 * on plain panels instead of pretending to be a home screen.
 */
private fun mask(name: String, side: Float): Path = Path().apply {
    when (name) {
        "circle" -> addOval(Rect(0f, 0f, side, side))
        "squircle" -> addRoundRect(RoundRect(0f, 0f, side, side, CornerRadius(side * 0.30f)))
        else -> addRoundRect(RoundRect(0f, 0f, side, side, CornerRadius(side * 0.18f)))
    }
}

@Composable
private fun IconAt(size: Dp, maskName: String) {
    val context = LocalContext.current
    val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher_rsn)
    Canvas(Modifier.size(size)) {
        val side = this.size.minDimension
        clipPath(mask(maskName, side)) {
            drawIntoCanvas { canvas ->
                drawable?.let {
                    it.setBounds(0, 0, side.toInt(), side.toInt())
                    it.draw(canvas.nativeCanvas)
                }
            }
        }
    }
}

@Composable
private fun Panel(background: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().background(background).padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconAt(48.dp, "circle")
        IconAt(48.dp, "squircle")
        IconAt(48.dp, "rounded")
        IconAt(72.dp, "squircle")
        IconAt(108.dp, "squircle")
    }
}

class LauncherIconPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 720,
            screenHeight = 420,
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
    fun icons() {
        paparazzi.snapshot(name = "launcher-icon") {
            Column(Modifier.fillMaxSize()) {
                Panel(Color(0xFF1B1B1D))
                Panel(Color(0xFFEDEDED))
            }
        }
    }
}

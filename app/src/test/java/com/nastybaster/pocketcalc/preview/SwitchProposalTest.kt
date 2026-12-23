package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * A proposed full screen switch, drawn only here.
 *
 * Nothing in this file is in the app: it exists so Anton can look at the idea at real
 * size before anything is changed. The shape follows the app's own language - the keys'
 * corner family on the track, and a knob that is a small rounded square rather than a
 * circle, so it reads as a key that slid to the other end of its slot.
 */
private fun proposalSwitch(theme: CalcTheme, on: Boolean, glide: Float = if (on) 1f else 0f) =
    @Composable {
        val p = theme.palette
        // Both colours ride the same fraction as the knob, so a still caught halfway
        // shows a track part-way between its two states, the way the real one does.
        val track = Brush.verticalGradient(
            listOf(
                lerp(p.utilHigh, p.eqTop, glide),
                lerp(p.util, p.accent, glide)
            )
        )
        Canvas(Modifier.size(width = 38.dp, height = 22.dp)) {
            val corner = 7.dp.toPx()
            drawRoundRect(
                brush = track,
                cornerRadius = CornerRadius(corner, corner),
                topLeft = Offset.Zero,
                size = Size(size.width, size.height)
            )
            val knob = 16.dp.toPx()
            val inset = 3.dp.toPx()
            val travel = size.width - knob - 2f * inset
            drawRoundRect(
                color = lerp(p.inkDim, p.paper, glide),
                topLeft = Offset(inset + travel * glide, inset),
                size = Size(knob, knob),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
        }
    }

class SwitchProposalTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1200,
            screenHeight = 400,
            xdpi = 420,
            ydpi = 420,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    private fun strip(theme: CalcTheme, name: String) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(theme) {
                Box(
                    modifier = Modifier.fillMaxSize().background(theme.palette.paper),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Box(Modifier.size(38.dp, 22.dp)) { proposalSwitch(theme, false)() }
                        Box(Modifier.size(38.dp, 22.dp)) { proposalSwitch(theme, true, 0.5f)() }
                        Box(Modifier.size(38.dp, 22.dp)) { proposalSwitch(theme, true)() }
                    }
                }
            }
        }
    }

    @Test
    fun amber() = strip(CalcTheme.AMBER, "switch-proposal-amber")

    @Test
    fun paper() = strip(CalcTheme.PAPER, "switch-proposal-paper")
}

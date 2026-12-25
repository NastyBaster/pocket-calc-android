package com.nastybaster.pocketcalc.preview

import androidx.compose.runtime.CompositionLocalProvider
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.LocalSwitchGlide
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The full screen mark, photographed across its throw.
 *
 * The control is in the app now: the four corner brackets on a key-shaped container,
 * and the press is the mark opening. A still cannot catch that unless it is told where
 * to stand, so LocalSwitchGlide pins the fraction and this file takes six frames - the
 * two rests and four through the middle.
 */
class SwitchDirectionTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2280,
            xdpi = 420,
            ydpi = 420,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    /** The frames Anton asked to see, as fractions of the throw. */
    private val frames = listOf(
        "rest-off" to 0f,
        "mid-1" to 0.20f,
        "mid-2" to 0.40f,
        "mid-3" to 0.60f,
        "mid-4" to 0.80f,
        "rest-on" to 1f
    )

    private fun theme(theme: CalcTheme) {
        val tone = if (theme == CalcTheme.AMBER) "amber" else "paper"
        for ((name, t) in frames) {
            paparazzi.snapshot(name = "mark-$tone-$name") {
                CompositionLocalProvider(LocalSwitchGlide provides t) {
                    PocketCalcTheme(theme) {
                        CalcScreen(
                            state = CalcState(),
                            theme = theme,
                            onAction = {},
                            onOpenMenu = {},
                            menuOpen = true,
                            fullScreen = t >= 0.5f,
                            menuInitialTimeMs = 500
                        )
                    }
                }
            }
        }
    }

    @Test
    fun markAmber() = theme(CalcTheme.AMBER)

    @Test
    fun markPaper() = theme(CalcTheme.PAPER)
}

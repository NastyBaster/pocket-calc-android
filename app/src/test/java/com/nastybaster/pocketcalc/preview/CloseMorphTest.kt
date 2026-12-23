package com.nastybaster.pocketcalc.preview

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The menu sixty milliseconds in, when the close control is still folding.
 *
 * This is the frame Anton circled on his phone held sideways: the bars half folded
 * into the X, with the tear running through it. The two-column page has no fold now,
 * so this picture is a clean X; the portrait one below still shows the fold, which is
 * the animation he asked to keep.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*CloseMorphTest'
 */
class CloseMorphLandscapeTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 2280,
            screenHeight = 1080,
            xdpi = 420,
            ydpi = 420,
            density = Density.XXHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun sixtyMillisecondsIn() = paparazzi.snapshot(name = "close-morph-landscape-60ms") {
        PocketCalcTheme(CalcTheme.AMBER) {
            CalcScreen(
                state = CalcState(),
                theme = CalcTheme.AMBER,
                onAction = {},
                onOpenMenu = {},
                menuOpen = true,
                menuInitialTimeMs = 60
            )
        }
    }
}

class CloseMorphPortraitTest {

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

    @Test
    fun sixtyMillisecondsIn() = paparazzi.snapshot(name = "close-morph-portrait-60ms") {
        PocketCalcTheme(CalcTheme.AMBER) {
            CalcScreen(
                state = CalcState(),
                theme = CalcTheme.AMBER,
                onAction = {},
                onOpenMenu = {},
                menuOpen = true,
                menuInitialTimeMs = 60
            )
        }
    }
}

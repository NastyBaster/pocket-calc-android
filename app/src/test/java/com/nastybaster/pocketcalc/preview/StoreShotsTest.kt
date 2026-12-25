package com.nastybaster.pocketcalc.preview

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
import org.junit.Rule
import org.junit.Test

/**
 * The pictures the store listing needs.
 *
 * These are renders of [CalcScreen] itself, not drawings of it, so what they show is
 * what the app draws. The numbers come from the engine, through the same reduce() the
 * keys call, so nothing here is invented: the sum is 48500 x 3 = 145500 and the
 * pending line is a real multiply waiting for its second number.
 *
 * Sizes are Play's, not the phone's: 1080 by 1920 is 16:9, and Play rejects a
 * screenshot whose long side is more than twice its short side, which his 1080 by 2400
 * phone is. Each side is well inside Play's 320 to 3840 range. The PNGs are flattened
 * to RGB before they go up, because Play wants no alpha channel.
 *
 * Paparazzi writes the snapshot at 1.367 px per dp whatever density is configured, so
 * a 411 by 731 dp screen lands as 562 by 1000 px. Raising the dpi does not change it;
 * only a wider dp layout would, and that would change the app's proportions. The PNGs
 * are therefore upscaled to 1080 by 1920 outside the render when a bigger file is
 * wanted, and the layout stays the phone's.
 *
 * Record them with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*StoreShot*'
 *
 * and the files land in app/src/test/snapshots/images.
 *
 * One rule per class: Paparazzi is a JUnit rule, and two of them on one class would
 * take turns reconfiguring the same renderer.
 */

/** 48 500 x 3 = 145 500, then a fresh multiply, so both display lines are in use. */
private fun sampleState(): CalcState {
    var state = CalcState()
    for (digit in "48500") state = state.reduce(CalcAction.Digit(digit))
    state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
    state = state.reduce(CalcAction.Digit('3'))
    state = state.reduce(CalcAction.Equals)
    return state.reduce(CalcAction.Op(Operator.MULTIPLY))
}

/** 1080 by 1920, a phone upright. */
class StoreShotPortraitTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 1920,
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
    fun amber() {
        paparazzi.snapshot(name = "store-1-amber") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(state = sampleState(), theme = CalcTheme.AMBER, onAction = {}, onOpenMenu = {})
            }
        }
    }

    @Test
    fun paper() {
        paparazzi.snapshot(name = "store-2-paper") {
            PocketCalcTheme(CalcTheme.PAPER) {
                CalcScreen(state = sampleState(), theme = CalcTheme.PAPER, onAction = {}, onOpenMenu = {})
            }
        }
    }

    @Test
    fun menu() {
        paparazzi.snapshot(name = "store-3-menu") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(
                    state = sampleState(),
                    theme = CalcTheme.AMBER,
                    onAction = {},
                    onOpenMenu = {},
                    menuOpen = true,
                    menuInitialTimeMs = 500
                )
            }
        }
    }

    @Test
    fun fullScreenMark() {
        paparazzi.snapshot(name = "store-4-fullscreen") {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(
                    state = sampleState(),
                    theme = CalcTheme.AMBER,
                    onAction = {},
                    onOpenMenu = {},
                    menuOpen = true,
                    fullScreen = true,
                    menuInitialTimeMs = 500
                )
            }
        }
    }
}

/** 1920 by 1080, a phone on its side, paper theme, so the rails are visible. */
class StoreShotLandscapeTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1920,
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
    fun landscape() {
        paparazzi.snapshot(name = "store-5-landscape") {
            PocketCalcTheme(CalcTheme.PAPER) {
                CalcScreen(state = sampleState(), theme = CalcTheme.PAPER, onAction = {}, onOpenMenu = {})
            }
        }
    }
}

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
 * The two lines, in the three states that matter.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*TwoRowShot*'
 *
 * Every state here is built by pressing keys through reduce(), the same way a finger
 * does, so nothing in these pictures is drawn by hand.
 */
class TwoRowShotTest {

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

    private fun press(state: CalcState, keys: String): CalcState {
        var next = state
        for (key in keys) {
            next = next.reduce(
                when (key) {
                    in '0'..'9' -> CalcAction.Digit(key)
                    '+' -> CalcAction.Op(Operator.ADD)
                    '-' -> CalcAction.Op(Operator.SUBTRACT)
                    '*' -> CalcAction.Op(Operator.MULTIPLY)
                    '/' -> CalcAction.Op(Operator.DIVIDE)
                    '=' -> CalcAction.Equals
                    else -> error("no key for $key")
                }
            )
        }
        return next
    }

    private fun shot(name: String, state: CalcState, atomProgress: Float? = null) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(CalcTheme.AMBER) {
                CalcScreen(
                    state = state,
                    theme = CalcTheme.AMBER,
                    onAction = {},
                    onOpenMenu = {},
                    atomProgress = atomProgress
                )
            }
        }
    }

    /** 12, then plus: the expression has just started, nothing typed after it yet. */
    @Test
    fun expressionJustStarted() = shot("two-rows-1-expression-started", press(CalcState(), "12+"))

    /** Four numbers, the fourth still under the finger, and the answer so far below. */
    @Test
    fun fourOperandsMidTyping() =
        shot("two-rows-2-four-operands-typing", press(CalcState(), "12+34+56+7"))

    /** Equals: the whole sum above, the answer below, and neither is an input. */
    @Test
    fun afterEquals() = shot("two-rows-3-after-equals", press(CalcState(), "12+34="))

    /**
     * The atoms at the moment they cross the gap, frozen at 45 per cent.
     *
     * The same state as the first picture, with the flight held halfway: the number has
     * broken up on the lower line and has not yet landed on the upper one.
     */
    @Test
    fun atomsMidFlight() =
        shot("two-rows-4-atoms-mid-flight", press(CalcState(), "12+"), atomProgress = 0.3f)

    /** The same flight a moment later, with the pixels landing on the upper line. */
    @Test
    fun atomsLanding() =
        shot("two-rows-5-atoms-landing", press(CalcState(), "12+"), atomProgress = 0.7f)
}

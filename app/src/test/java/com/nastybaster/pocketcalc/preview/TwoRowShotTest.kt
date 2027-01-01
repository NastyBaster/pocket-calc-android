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
 * The two lines, in the states that matter, and the top-to-bottom wipe in three moments.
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

    private fun shot(
        name: String,
        state: CalcState,
        atomProgress: Float? = null,
        theme: CalcTheme = CalcTheme.AMBER
    ) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(theme) {
                CalcScreen(
                    state = state,
                    theme = theme,
                    onAction = {},
                    onOpenMenu = {},
                    atomProgress = atomProgress
                )
            }
        }
    }

    /** 12, then plus: the first operand is settled above the empty lower row. */
    @Test
    fun expressionJustStarted() = shot("two-rows-1-expression-started", press(CalcState(), "12+"))

    /** Four numbers, the fourth still under the finger, and the answer so far below. */
    @Test
    fun fourOperandsMidTyping() =
        shot("two-rows-2-four-operands-typing", press(CalcState(), "12+34+56+7"))

    /** Equals: the sum ends, and its result is the first number of the next expression. */
    @Test
    fun afterEquals() = shot("two-rows-3-after-equals", press(CalcState(), "12+34="))

    /** Frame zero: the departing number is whole before the upper line is revealed. */
    @Test
    fun flightStart() = shot("two-rows-3b-flight-start", press(CalcState(), "12+"), atomProgress = 0f)

    /** Three frames later: still nothing above, the wipe has barely begun. */
    @Test
    fun flightFirstFrame() =
        shot("two-rows-3c-flight-first-frame", press(CalcState(), "12+"), atomProgress = 0.02f)

    /** The first blocks depart from the top of the number. */
    @Test
    fun wipeEarly() = shot("two-rows-4-wipe-early", press(CalcState(), "12+"), atomProgress = 0.08f)

    /** A third of the way down: a band of blocks, the lower part of the digit untouched. */
    @Test
    fun wipeBlocks() = shot("two-rows-5-wipe-blocks", press(CalcState(), "12+"), atomProgress = 0.18f)

    /** Halfway: more blocks are leaving the number. */
    @Test
    fun wipeMiddle() = shot("two-rows-6-wipe-middle", press(CalcState(), "12+"), atomProgress = 0.32f)

    /** The last rows leaving while the first blocks are already in the air. */
    @Test
    fun wipeLate() = shot("two-rows-7-wipe-late", press(CalcState(), "12+"), atomProgress = 0.5f)

    /** Above the lower line: the blocks are on their way to the operand. */
    @Test
    fun flight() = shot("two-rows-8-flight", press(CalcState(), "12+"), atomProgress = 0.72f)

    /** Landing: the blocks arrive on the first operand of the expression. */
    @Test
    fun landing() = shot("two-rows-9-landing", press(CalcState(), "12+"), atomProgress = 0.9f)

    /** After =: the sum stays above, the answer sits below in its own colour. */
    @Test
    fun afterEqualsKeepsTheSum() =
        shot("two-rows-10-after-equals-sum-stays", press(CalcState(), "12+34="))

    /** The answer in every theme, so the colour can be judged on each one. */
    @Test
    fun answerInAmber() = shot("two-rows-11-answer-amber", press(CalcState(), "12+34="), theme = CalcTheme.AMBER)

    @Test
    fun answerInMatrix() = shot("two-rows-12-answer-matrix", press(CalcState(), "12+34="), theme = CalcTheme.MATRIX)

    @Test
    fun answerInGrayscale() = shot("two-rows-13-answer-grayscale", press(CalcState(), "12+34="), theme = CalcTheme.GRAYSCALE)

    @Test
    fun answerInOcean() = shot("two-rows-14-answer-ocean", press(CalcState(), "12+34="), theme = CalcTheme.OCEAN)

    @Test
    fun answerInPaper() = shot("two-rows-15-answer-paper", press(CalcState(), "12+34="), theme = CalcTheme.PAPER)

    @Test
    fun liveAnswerInEveryTheme() {
        val state = press(CalcState(), "12+34")
        for (theme in CalcTheme.entries) {
            shot("two-rows-preview-${theme.name.lowercase()}", state, theme = theme)
        }
    }
}

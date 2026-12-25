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
 * The display and the keypad at the sizes that used to break: a long decimal being
 * typed, a long integer with grouping, a negative, and the exponent form.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*DisplayFitTest'
 *
 * The point of these pictures is that the number is the largest thing on the screen
 * and that not one of them is cut off with an ellipsis, in either theme and in either
 * orientation.
 */
class DisplayFitTest {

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

    /** The digits of a long decimal, still being typed: the case that was cut off. */
    private fun longDecimal() = CalcState(entry = "0.000000123456")

    /** A long integer with a fractional part, so the grouping spaces are in play. */
    private fun longInteger() = CalcState(entry = "1234567890.12")

    /** A negative with grouping. */
    private fun negative() = CalcState(entry = "-1234567.89")

    /** A finished number small enough for the exponent form. */
    private fun exponent() = CalcState(current = 2.0e-11)

    /** A plain small decimal, the range the old exponent threshold left out in full. */
    private fun smallDecimal() = CalcState(current = 0.0001234)

    private fun shot(name: String, theme: CalcTheme, state: CalcState) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(theme) {
                CalcScreen(state = state, theme = theme, onAction = {}, onOpenMenu = {})
            }
        }
    }

    @Test
    fun longDecimalAmber() = shot("display-long-decimal-amber", CalcTheme.AMBER, longDecimal())

    @Test
    fun longDecimalPaper() = shot("display-long-decimal-paper", CalcTheme.PAPER, longDecimal())

    @Test
    fun longIntegerAmber() = shot("display-long-integer-amber", CalcTheme.AMBER, longInteger())

    @Test
    fun longIntegerPaper() = shot("display-long-integer-paper", CalcTheme.PAPER, longInteger())

    @Test
    fun negativeAmber() = shot("display-negative-amber", CalcTheme.AMBER, negative())

    @Test
    fun exponentPaper() = shot("display-exponent-paper", CalcTheme.PAPER, exponent())

    @Test
    fun smallDecimalAmber() = shot("display-small-decimal-amber", CalcTheme.AMBER, smallDecimal())

    /** A short number: this is the case that shows how big the number can be. */
    private fun shortNumber(): CalcState {
        var state = CalcState()
        for (digit in "48500") state = state.reduce(CalcAction.Digit(digit))
        state = state.reduce(CalcAction.Op(Operator.MULTIPLY))
        return state.reduce(CalcAction.Digit('3'))
    }

    /**
     * The longest string the engine can put on the display: fifteen digits, a sign and
     * the grouping spaces. If this one fits, the fit cannot be beaten by anything he
     * can type.
     */
    private fun longest() = CalcState(entry = "-123456789012345")

    @Test
    fun longestAmber() = shot("display-longest-amber", CalcTheme.AMBER, longest())

    @Test
    fun longestPaper() = shot("display-longest-paper", CalcTheme.PAPER, longest())

    /** A long pending operation, to prove the small line is not cut off either. */
    private fun longExpression(): CalcState {
        var state = CalcState()
        for (digit in "1234567890") state = state.reduce(CalcAction.Digit(digit))
        state = state.reduce(CalcAction.Op(Operator.ADD))
        return state.reduce(CalcAction.Digit('5'))
    }

    /**
     * The longest number on screen with an operation pending, which is the case where the
     * two sizes could cross: the number is squeezed by the width, so the small line has to
     * give way to keep the number the bigger of the two.
     */
    private fun longestWithExpression() = CalcState(
        entry = "123456789012345",
        acc = 1.0,
        op = Operator.ADD
    )

    @Test
    fun longExpressionAmber() = shot("display-long-expression-amber", CalcTheme.AMBER, longExpression())

    @Test
    fun longExpressionPaper() = shot("display-long-expression-paper", CalcTheme.PAPER, longExpression())

    @Test
    fun longestWithExpressionAmber() =
        shot("display-longest-with-expression-amber", CalcTheme.AMBER, longestWithExpression())

    @Test
    fun shortNumberAmber() = shot("display-short-number-amber", CalcTheme.AMBER, shortNumber())

    @Test
    fun shortNumberPaper() = shot("display-short-number-paper", CalcTheme.PAPER, shortNumber())
}

/**
 * The same display on a phone held sideways, where the panel is short and wide, and
 * on a tablet, where the keys are large: the two places a fixed letter size looked
 * smallest inside its key.
 */
class DisplayFitLandscapeTest {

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
    fun longDecimalAmber() = paparazzi.snapshot(name = "display-landscape-long-decimal-amber") {
        PocketCalcTheme(CalcTheme.AMBER) {
            CalcScreen(
                state = CalcState(entry = "0.000000123456"),
                theme = CalcTheme.AMBER,
                onAction = {},
                onOpenMenu = {}
            )
        }
    }

    @Test
    fun pendingOperationAmber() = paparazzi.snapshot(name = "display-landscape-pending-amber") {
        PocketCalcTheme(CalcTheme.AMBER) {
            CalcScreen(
                state = CalcState(entry = "3", acc = 48500.0, op = Operator.MULTIPLY),
                theme = CalcTheme.AMBER,
                onAction = {},
                onOpenMenu = {}
            )
        }
    }

    @Test
    fun longIntegerPaper() = paparazzi.snapshot(name = "display-landscape-long-integer-paper") {
        PocketCalcTheme(CalcTheme.PAPER) {
            CalcScreen(
                state = CalcState(entry = "1234567890.12"),
                theme = CalcTheme.PAPER,
                onAction = {},
                onOpenMenu = {}
            )
        }
    }
}

/** A tablet, where the keys are biggest and the gap between key and glyph was widest. */
class DisplayFitTabletTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1600,
            screenHeight = 2560,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            orientation = ScreenOrientation.PORTRAIT,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    @Test
    fun tabletLongIntegerPaper() = paparazzi.snapshot(name = "display-tablet-long-integer-paper") {
        PocketCalcTheme(CalcTheme.PAPER) {
            CalcScreen(
                state = CalcState(entry = "1234567890.12"),
                theme = CalcTheme.PAPER,
                onAction = {},
                onOpenMenu = {}
            )
        }
    }
}

package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpF
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.LocalSwitchControl
import com.nastybaster.pocketcalc.ui.LocalSwitchGlide
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The full screen control as the full screen mark, photographed mid-flight.
 *
 * Anton's ruling: it can show what it does - full screen - without being a switch. So
 * the control is the row's own four corner brackets, sitting on a key-shaped container,
 * and the press is the mark opening: the corners travel out along their diagonals, turn
 * a quarter turn as they go, arrive on a stagger with a small overshoot, and the
 * container fills behind them.
 *
 * Nothing here is in the app. [LocalSwitchControl] is null on the phone, so the app
 * draws the switch it has always drawn; this file pins the hook for one render.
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
        "early" to 0.20f,
        "middle" to 0.50f,
        "late" to 0.80f,
        "rest-on" to 1f
    )

    private fun theme(theme: CalcTheme) {
        val tone = if (theme == CalcTheme.AMBER) "amber" else "paper"
        for ((name, t) in frames) {
            paparazzi.snapshot(name = "corners-$tone-$name") {
                CompositionLocalProvider(
                    LocalSwitchGlide provides t,
                    LocalSwitchControl provides cornerBars(theme)
                ) {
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
    fun cornerBarsAmber() = theme(CalcTheme.AMBER)

    @Test
    fun cornerBarsPaper() = theme(CalcTheme.PAPER)
}

/**
 * Direction A, with the motion built in.
 *
 * The container is a 30 dp rounded square in the keys' corner family, filled with the
 * keys' raised surface. It is 30 dp rather than the switch's 38x22 because the mark
 * wants to be square: the corners travel along the diagonals, and a square container is
 * the only box where "out along the diagonal" and "to the corners of the container" are
 * the same instruction. The row does not grow for it - its text block is already taller
 * than 30 dp - so the title and description keep their place.
 *
 * Four corners, each with its own beat: top left leaves first, then bottom right, then
 * top right, then bottom left, 60 ms apart across a 240 ms throw. Each corner travels
 * out, turns a quarter turn as it goes, and lands with a small overshoot (about 5 per
 * cent past its mark, settled by the end). The fill lags the corners by design: it only
 * starts a third of the way in and is still arriving when the last corner lands, so the
 * colour follows the shape instead of announcing it.
 *
 * The middle frame is a pinwheel: the leading pair is most of the way out and half
 * turned, the trailing pair is still near the middle with a slight tilt, and the four
 * bars no longer form either shape - a closed square has opened into a turning cross on
 * a container that is only just beginning to warm up.
 */
private fun cornerBars(theme: CalcTheme): @androidx.compose.runtime.Composable (Boolean, Float, Float) -> Unit =
    { _, alpha, t ->
        val p = theme.palette
        Canvas(Modifier.size(width = 34.dp, height = 34.dp)) {
            // The fill follows the bars: it only starts once they are on their way and
            // is still arriving when the last one lands.
            val fill = smooth(clamp01((t - 0.40f) / 0.55f))
            drawRoundRect(
                color = lerpColor(p.utilHigh, p.accent, fill).copy(alpha = alpha),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            )
            // The bars keep their muted ink until late, so the middle frame stays legible
            // against a container that is still grey; the inversion lands at the end.
            val ink = lerpColor(p.inkDim, p.paper, smooth(clamp01((t - 0.55f) / 0.40f))).copy(alpha = alpha)
            val stroke = 2.dp.toPx()
            // Top left leads; the other three follow within 21 ms, so the middle frame is
            // still one shape and not four separate errands.
            val corners = listOf(
                Triple(-1, -1, 0.00f),
                Triple(1, 1, 0.03f),
                Triple(1, -1, 0.06f),
                Triple(-1, 1, 0.09f)
            )
            for ((sx, sy, delay) in corners) {
                val u = clamp01((t - delay) / (1f - delay))
                val travel = overshoot(u)
                val arm = lerpF(3.2.dp.toPx(), 5.dp.toPx(), clamp01(travel))
                val r = lerpF(4.5.dp.toPx(), 11.dp.toPx(), travel)
                // A lean that swells through the middle and is gone by the end: the four
                // brackets turn as they travel, so the middle frame is a turning square
                // rather than a small copy of either end. It has to be back to zero at
                // rest, or the arms would point out past the container's own edge.
                val turn = (26f * PI.toFloat() / 180f) * sin(PI.toFloat() * u)
                val cx = size.width / 2f + sx * r
                val cy = size.height / 2f + sy * r
                for ((bx, by) in listOf(-sx.toFloat() to 0f, 0f to -sy.toFloat())) {
                    val dx = bx * cos(turn) - by * sin(turn)
                    val dy = bx * sin(turn) + by * cos(turn)
                    drawLine(
                        color = ink,
                        start = Offset(cx, cy),
                        end = Offset(cx + dx * arm, cy + dy * arm),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }

private fun clamp01(v: Float) = v.coerceIn(0f, 1f)

private fun smooth(v: Float) = v * v * (3f - 2f * v)

/** Eases out and settles about 4 per cent past the mark, so the arrival has some life. */
private fun overshoot(u: Float): Float {
    val c = 0.7f
    val w = u - 1f
    return 1f + (c + 1f) * w * w * w + c * w * w
}

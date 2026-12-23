package com.nastybaster.pocketcalc.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.nastybaster.pocketcalc.SoundMode
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.MenuOverlay
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import org.junit.Rule
import org.junit.Test

/**
 * The menu on his phone, on its side, with the system bars where the phone puts them.
 *
 * The window is 800 by 360 dp: his phone is 2400 by 1080 pixels at 480 dpi, so this
 * renders the dp size his phone reports and the pictures are the shape of his
 * screenshots.
 *
 * The bars cannot be drawn by a render - they belong to the system - so they are painted
 * here the way the system paints them: an opaque band the colour of what sits under it,
 * with the three navigation glyphs on it. What that buys is the one thing worth
 * checking: whether anything the page draws ends up underneath a bar. Both rotations
 * are rendered, because which side the bar lands on depends on which way the phone is
 * turned, and the fault appeared on one side in one rotation and the other side in the
 * other.
 *
 * Record with
 *
 *   ./gradlew :app:recordPaparazziDebug --tests '*LandscapeMenuTest'
 */
class LandscapeMenuTest {

    /** The navigation bar on his phone, in dp. Three buttons, so the taller bar. */
    private val navBar = 48.dp

    /** The status bar, in dp. Present unless full screen is on. */
    private val statusBar = 24.dp

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            // His phone's window in dp: 800 by 360, which is a 2400 by 1080 screen at
            // 480 dpi. Rendered at 2x and scaled down for the report, so the pictures
            // can be put next to his screenshots at the same size.
            screenWidth = 1600,
            screenHeight = 720,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar.Fullscreen",
        showSystemUi = false
    )

    private enum class NavSide { LEFT, RIGHT }

    private fun shot(
        name: String,
        side: NavSide,
        fullScreen: Boolean,
        theme: CalcTheme = CalcTheme.AMBER
    ) {
        paparazzi.snapshot(name = name) {
            PocketCalcTheme(theme) {
                BoxWithConstraints(Modifier.fillMaxSize().background(theme.palette.paper)) {
                    // The same two numbers CalcScreen hands the menu: the margin the
                    // rails layout uses, and the header position it would have had.
                    val outer = (minOf(maxWidth, maxHeight) * 0.045f).coerceIn(14.dp, 40.dp)
                    val top = (if (fullScreen) 0.dp else statusBar) + outer + 4.dp
                    println("WINDOW-DP " + maxWidth.value + " x " + maxHeight.value +
                        " outer=" + outer.value + " headerTop=" + top.value)
                    MenuOverlay(
                        theme = theme,
                        soundMode = SoundMode.SOUND,
                        fullScreen = fullScreen,
                        onPickTheme = {},
                        onPickSound = {},
                        onToggleFullScreen = {},
                        onClosed = {},
                        headerTop = top,
                        contentPadding = outer,
                        bottomInset = 0.dp,
                        startInset = if (side == NavSide.LEFT) navBar else 0.dp,
                        endInset = if (side == NavSide.RIGHT) navBar else 0.dp,
                        initialTimeMs = 500
                    )
                    if (!fullScreen) {
                        SystemBar(
                            theme = theme,
                            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(statusBar)
                        ) {
                            Text(
                                text = "16:15",
                                color = theme.palette.ink,
                                fontSize = 10.sp,
                                modifier = Modifier.align(Alignment.CenterStart)
                                    .fillMaxWidth(0.06f)
                            )
                        }
                    }
                    SystemBar(
                        theme = theme,
                        modifier = Modifier
                            .align(if (side == NavSide.LEFT) Alignment.CenterStart else Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(navBar)
                    ) {
                        NavigationGlyphs(theme.palette.ink)
                    }
                }
            }
        }
    }

    @Test
    fun navOnTheRightWithTheStatusBar() = shot("landscape-nav-right-status", NavSide.RIGHT, false)

    @Test
    fun navOnTheRightInFullScreen() = shot("landscape-nav-right-fullscreen", NavSide.RIGHT, true)

    @Test
    fun navOnTheLeftWithTheStatusBar() = shot("landscape-nav-left-status", NavSide.LEFT, false)

    @Test
    fun navOnTheLeftInFullScreen() = shot("landscape-nav-left-fullscreen", NavSide.LEFT, true)

    @Test
    fun navOnTheRightOnPaper() =
        shot("landscape-nav-right-paper", NavSide.RIGHT, false, CalcTheme.PAPER)

    /** A system bar: an opaque band the colour of what is behind it. */
    @Composable
    private fun SystemBar(
        theme: CalcTheme,
        modifier: Modifier,
        content: @Composable () -> Unit
    ) {
        Box(modifier.background(theme.palette.paper)) { content() }
    }

    /**
     * The three navigation buttons, at the sizes the system draws them.
     *
     * Only their position matters here: they mark the band the page must not draw
     * under, and a crop of the close mark either clears them or does not.
     */
    @Composable
    private fun NavigationGlyphs(ink: Color) {
        Canvas(Modifier.fillMaxSize()) {
            val glyph = size.width * 0.38f
            val centreX = size.width / 2f
            val top = size.height * 0.18f
            val gap = (size.height * 0.64f - glyph * 3f) / 2f
            navGlyphs(ink.copy(alpha = 0.75f), glyph, centreX, top, gap)
        }
    }

    private fun DrawScope.navGlyphs(ink: Color, glyph: Float, centreX: Float, top: Float, gap: Float) {
        val stroke = glyph * 0.12f
        // Back: a triangle pointing the way it points.
        val back = Path().apply {
            moveTo(centreX + glyph * 0.35f, top)
            lineTo(centreX - glyph * 0.35f, top + glyph / 2f)
            lineTo(centreX + glyph * 0.35f, top + glyph)
            close()
        }
        drawPath(back, ink)
        // Home: a rounded square.
        drawRoundRect(
            color = ink,
            topLeft = Offset(centreX - glyph / 2f, top + glyph + gap),
            size = Size(glyph, glyph),
            cornerRadius = CornerRadius(glyph * 0.25f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
        // Recents: a square.
        drawRect(
            color = ink,
            topLeft = Offset(centreX - glyph / 2f, top + (glyph + gap) * 2f),
            size = Size(glyph, glyph),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
    }
}

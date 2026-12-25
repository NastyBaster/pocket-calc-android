package com.nastybaster.pocketcalc.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.util.lerp as lerpF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nastybaster.pocketcalc.KeyFeedback
import com.nastybaster.pocketcalc.R
import com.nastybaster.pocketcalc.SoundMode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Everything the header used to carry, on one full-screen page.
 *
 * The header had four things in a row above a keypad: a title, a sound control, an
 * info button and a theme chip. That is furniture. So the header keeps the title and
 * one button, and this holds the rest - all five themes, all three sound modes, full
 * screen, and the about text - every one of them visible at once. Nothing here opens
 * a second page: the screen is tall, and hiding four options behind four taps would
 * be a waste of it.
 *
 * ## The arrival
 *
 * It glitches in with the same language as the app opening, and out in reverse: the
 * same 500 ms, the same settle at 330 ms, the same horizontal slices sliding at their
 * own rates, the same tear lines and interference. What it does not do is replay the
 * thirty pre-rendered frames of the mark - those are a picture of the logo, and
 * drawing them over a menu would put the logo on top of the menu. The ingredients and
 * the timing come from the launch renderer; they are applied to the page instead of to
 * the mark.
 */
/**
 * The menu's own colours, taken from the active theme.
 *
 * The menu used to be one fixed dark palette whatever the theme was, which made it the
 * only dark thing in a light app. It is drawn from the theme now, the same palette the
 * page uses: the page's paper is its surface, the page's ink its text, the page's dim
 * its secondary text, the page's accent its switch and its selected marks. Paper gets a
 * cream menu with dark text; the four dark themes stay dark.
 */
private data class MenuInk(
    val surface: Color,
    val ink: Color,
    val dim: Color,
    val accent: Color,
    val accentInk: Color
) {
    /** A border or a hairline: the text colour, faint. */
    fun line(alpha: Float): Color = ink.copy(alpha = alpha)

    /** A selected row's wash: the text colour, fainter still. */
    fun wash(alpha: Float): Color = ink.copy(alpha = alpha)
}

private fun menuInk(theme: CalcTheme): MenuInk {
    val p = theme.palette
    return MenuInk(
        surface = p.paper,
        ink = p.ink,
        dim = p.inkDim,
        accent = p.accent,
        accentInk = p.accentInk
    )
}

private val LocalMenuInk = staticCompositionLocalOf { menuInk(CalcTheme.AMBER) }

/**
 * Pins the full screen switch halfway, for a render.
 *
 * A still picture cannot catch an animation that starts when a finger taps, so the one
 * way to show the halfway state is to say what it is. Null everywhere except in the
 * render that asks for it, so the app never sees this.
 */
internal val LocalSwitchGlide = androidx.compose.runtime.compositionLocalOf<Float?> { null }


@Composable
fun MenuOverlay(
    theme: CalcTheme,
    soundMode: SoundMode,
    fullScreen: Boolean,
    onPickTheme: (CalcTheme) -> Unit,
    onPickSound: (SoundMode) -> Unit,
    onToggleFullScreen: () -> Unit,
    onClosed: () -> Unit,
    modifier: Modifier = Modifier,
    headerTop: Dp = 24.dp,
    contentPadding: Dp = 26.dp,
    /**
     * The height of the navigation bar, which the page's content keeps clear of.
     *
     * The page's background still covers the whole window - the menu is one surface,
     * and a strip of calculator under it at the bottom looked like a mistake - but
     * nothing the page says may sit in the band the navigation buttons live in. On
     * the device the last row ran under those buttons: the button's text showed the
     * navigation glyphs through it, and the version label sat inside the bar.
     */
    bottomInset: Dp = 0.dp,
    /**
     * How much of the window's top the system bar occupies.
     *
     * The page's content is pushed down by it (through [headerTop]), but the layout was
     * still measuring against the whole window, so the page believed it had that strip
     * to draw in and came up short by exactly the inset. On his phone held sideways that
     * was the last row of the menu, three dp under the bottom edge.
     */
    topInset: Dp = 0.dp,
    /**
     * The width of the system bar when it sits on an edge rather than the bottom.
     *
     * A phone held sideways puts the navigation bar down one side, and which side
     * depends on which way the phone is turned: turning it one way put the bar over
     * the close mark, the other way over the crest and the section labels. The page's
     * content keeps clear of both edges, so neither rotation draws anything under a
     * bar. The page's background still covers the whole window.
     */
    startInset: Dp = 0.dp,
    endInset: Dp = 0.dp,
    initialTimeMs: Int = 0
) {
    var tMs by remember { mutableIntStateOf(initialTimeMs.coerceIn(0, GLITCH_MS)) }
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(closing) {
        val from = if (closing) GLITCH_MS else tMs
        val to = if (closing) 0 else GLITCH_MS
        val span = abs(to - from)
        if (span > 0) {
            var startNanos = -1L
            while (true) {
                val now = withFrameNanos { it }
                if (startNanos < 0L) startNanos = now
                val elapsed = ((now - startNanos) / 1_000_000L).toInt()
                val progress = (elapsed.toFloat() / span).coerceIn(0f, 1f)
                tMs = (from + (to - from) * progress).roundToInt()
                if (progress >= 1f) break
            }
        }
        tMs = to
        if (closing) onClosed()
    }

    // Back closes the menu, which is what a full-screen overlay should do. Guarded
    // because a render harness composes this without an activity behind it.
    if (LocalOnBackPressedDispatcherOwner.current != null) {
        // Enabled for the whole time the page is up, including the half second it
        // takes to leave: a second press during the closing animation used to fall
        // through to the activity and close the app behind the menu.
        BackHandler { if (!closing) closing = true }
    }

    val decay = glitchDecay(tMs)
    val alpha = 0.35f + 0.65f * (1f - decay)
    val m = menuInk(theme)

    CompositionLocalProvider(LocalMenuInk provides m) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(m.surface)
            .drawBehind { interference(decay, m.ink) }
            // The page is a surface, not a picture of one: a touch anywhere on it -
            // the gaps between the rows, the space around the crest, the body below
            // the last row - is a touch on the menu and stops here. Without this the
            // empty parts of the page were transparent to touch and the calculator's
            // keys typed numbers behind the open menu. Consumed in the main pass, so
            // the controls on the page have already had their turn at the event.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
    ) {
        // Which of the two pages is drawn is decided by measuring one of them, not by a
        // breakpoint.
        //
        // The single column is what the tablet shows, and it is right there: all four
        // sections fit its height. On his phone on its side they do not - four sections
        // in a 360 dp window is the mess he reported - and there the page is two columns.
        // So the single column is measured first, at the width it would have and with no
        // height limit, and the two columns are used only when that measurement does not
        // fit the height there is. The rule is "does it fit", so it holds on any device
        // and at any system font size, which a "is it landscape" test never would.
        //
        // Two columns also need the width for two. A phone held upright with the system
        // text at its largest is too short for one column as well, and splitting its
        // 360 dp in half left the labels one or two letters wide. There the page stays
        // one column and scrolls.
        SubcomposeLayout(modifier = Modifier.fillMaxSize()) { constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            // The page has the whole window to draw in: the strip the system bar sits
            // in is already taken by the header's own top padding (headerTop), which is
            // part of the height this page measures. Subtracting the inset again here
            // counted it twice, and the two-column page came up one status bar short -
            // on Anton's phone the privacy button and the version label were cut by
            // exactly that strip when the bar was visible, and fit when it was not.
            val usable = height

            // The page as one column, at its natural height: what it needs, not what it
            // was given.
            val compact = subcompose(COMPACT_SLOT) {
                SingleColumnPage(
                    tall = false,
                    theme = theme,
                    soundMode = soundMode,
                    fullScreen = fullScreen,
                    alpha = alpha,
                    tMs = tMs,
                    headerTop = headerTop,
                    contentPadding = contentPadding,
                    startInset = startInset,
                    endInset = endInset,
                    bottomInset = bottomInset,
                    onPickTheme = onPickTheme,
                    onPickSound = onPickSound,
                    onToggleFullScreen = onToggleFullScreen,
                    onClose = { closing = true }
                )
            }.map { it.measure(Constraints(maxWidth = width)) }
            val needed = compact.maxOfOrNull { it.height } ?: 0

            if (needed <= usable) {
                // It fits. The same page, given the height it has, so the sections spread
                // over it instead of leaving a band of nothing underneath.
                val spread = subcompose(SPREAD_SLOT) {
                    SingleColumnPage(
                        tall = true,
                        theme = theme,
                        soundMode = soundMode,
                        fullScreen = fullScreen,
                        alpha = alpha,
                        tMs = tMs,
                        headerTop = headerTop,
                        contentPadding = contentPadding,
                        startInset = startInset,
                        endInset = endInset,
                        bottomInset = bottomInset,
                        onPickTheme = onPickTheme,
                        onPickSound = onPickSound,
                        onToggleFullScreen = onToggleFullScreen,
                        onClose = { closing = true }
                    )
                }.map { it.measure(Constraints(maxWidth = width, maxHeight = usable)) }
                layout(width, height) { spread.forEach { it.place(0, 0) } }
            } else if (!twoColumnsFit(
                    contentWidth = width.toDp() - contentPadding * 2 - startInset - endInset,
                    fontScale = fontScale
                )
            ) {
                val scrolling = subcompose(SCROLL_SLOT) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        SingleColumnPage(
                            tall = false,
                            drawCrest = true,
                            sectionGap = ScrollingSectionGap,
                            theme = theme,
                            soundMode = soundMode,
                            fullScreen = fullScreen,
                            alpha = alpha,
                            tMs = tMs,
                            headerTop = headerTop,
                            contentPadding = contentPadding,
                            startInset = startInset,
                            endInset = endInset,
                            bottomInset = bottomInset,
                            onPickTheme = onPickTheme,
                            onPickSound = onPickSound,
                            onToggleFullScreen = onToggleFullScreen,
                            onClose = { closing = true }
                        )
                    }
                }.map { it.measure(Constraints(maxWidth = width, maxHeight = usable)) }
                layout(width, height) { scrolling.forEach { it.place(0, 0) } }
            } else {
                // It does not fit: THEME and SOUND on the left, SCREEN and ABOUT on the
                // right, and everything on screen at once. Scrollable only so that a very
                // large system font scrolls the last row into reach instead of cutting it
                // off; at the sizes this is drawn for, the page does not move.
                val two = subcompose(TWO_SLOT) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        TwoColumnPage(
                            theme = theme,
                            soundMode = soundMode,
                            fullScreen = fullScreen,
                            alpha = alpha,
                            tMs = tMs,
                            headerTop = headerTop,
                            contentPadding = contentPadding,
                            startInset = startInset,
                            endInset = endInset,
                            bottomInset = bottomInset,
                            onPickTheme = onPickTheme,
                            onPickSound = onPickSound,
                            onToggleFullScreen = onToggleFullScreen,
                            onClose = { closing = true }
                        )
                    }
                }.map { it.measure(Constraints(maxWidth = width, maxHeight = usable)) }
                layout(width, height) { two.forEach { it.place(0, 0) } }
            }
        }
    }
    }
}

/** How far apart the two columns of a landscape page sit. */
private val ColumnGap = 32.dp

/** The gap between two sections in one column of a landscape page. */
private val SectionGap = 8.dp

/** The gap between two sections when the single column is too tall and scrolls. */
private val ScrollingSectionGap = 16.dp

/** The narrowest a column of the two-column page may be, at the default text size. */
private val MinColumnWidth = 250.dp

/**
 * Whether [contentWidth] holds two readable columns.
 *
 * The floor grows with the system text size, because the text in the columns does.
 */
internal fun twoColumnsFit(contentWidth: Dp, fontScale: Float): Boolean =
    (contentWidth - ColumnGap) / 2 >= MinColumnWidth * fontScale

/** Slot ids for the measured layouts. */
private const val COMPACT_SLOT = "menu-compact"
private const val SPREAD_SLOT = "menu-spread"
private const val TWO_SLOT = "menu-two-columns"
private const val SCROLL_SLOT = "menu-scroll"

/**
 * The page as one column of sections.
 *
 * [tall] is the difference between the two uses of it: measured with no height limit,
 * the gaps are ordinary ones and the column wraps its content; given the window's
 * height, the gaps are weights and the sections spread over it.
 */
@Composable
private fun SingleColumnPage(
    tall: Boolean,
    drawCrest: Boolean = tall,
    sectionGap: Dp = 0.dp,
    theme: CalcTheme,
    soundMode: SoundMode,
    fullScreen: Boolean,
    alpha: Float,
    tMs: Int,
    headerTop: Dp,
    contentPadding: Dp,
    startInset: Dp,
    endInset: Dp,
    bottomInset: Dp,
    onPickTheme: (CalcTheme) -> Unit,
    onPickSound: (SoundMode) -> Unit,
    onToggleFullScreen: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = (if (tall) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            // The system bars are not always a band at the top and the bottom. On a
            // phone held sideways the navigation bar is a band down one side, and which
            // side depends on which way the phone is turned, so all four edges are kept
            // clear of it. The page's own background is drawn by the box outside this
            // padding and still covers the whole window.
            .padding(start = contentPadding + startInset, end = contentPadding + endInset)
            .padding(bottom = bottomInset)
    ) {
        MenuHeader(
            theme = theme,
            tMs = tMs,
            alpha = alpha,
            headerTop = headerTop,
            closeMorph = (tMs / 180f).coerceIn(0f, 1f),
            drawCrest = drawCrest,
            // 25 dp in both pages. The old square frame drew the mark at 31 dp here and
            // at 14 dp on the two-column page; the first crop drew it at the full box
            // (56 and 36); Anton settled on 25 in landscape and asked portrait to match
            // it, so the mark is one size wherever the menu is opened.
            crestHeight = if (tall) 25.dp else 25.dp,
            onClose = onClose
        )
        ThemeSection(theme, alpha, tMs, onPickTheme)
        SectionBreak(weight = 0.5f, spread = tall, gap = sectionGap)
        SoundSection(soundMode, alpha, tMs, onPickSound)
        SectionBreak(weight = 0.4f, spread = tall, gap = sectionGap)
        ScreenSection(fullScreen, alpha, tMs, onToggleFullScreen)
        SectionBreak(weight = 0.6f, spread = tall, gap = sectionGap)
        AboutSection(alpha, tMs)
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * The page as two columns: THEME and SOUND on the left, SCREEN and ABOUT on the right.
 *
 * This is the page for a window too short for one column - a phone on its side - where
 * the single column had SCREEN, ABOUT and the privacy button below the fold.
 */
@Composable
private fun TwoColumnPage(
    theme: CalcTheme,
    soundMode: SoundMode,
    fullScreen: Boolean,
    alpha: Float,
    tMs: Int,
    headerTop: Dp,
    contentPadding: Dp,
    startInset: Dp,
    endInset: Dp,
    bottomInset: Dp,
    onPickTheme: (CalcTheme) -> Unit,
    onPickSound: (SoundMode) -> Unit,
    onToggleFullScreen: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = contentPadding + startInset, end = contentPadding + endInset)
            .padding(bottom = bottomInset)
    ) {
        MenuHeader(
            theme = theme,
            tMs = tMs,
            alpha = alpha,
            headerTop = headerTop,
            // Already an X: no fold on the two-column page, at any moment.
            closeMorph = 1f,
            crestHeight = 25.dp,
            onClose = onClose
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ColumnGap)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(SectionGap)
            ) {
                // Tighter rows than the portrait page: the budget is the window minus
                // the strip the status bar sits in - 336 dp on his phone, not 360 - and
                // the two columns have to land inside it rather than scroll. The rows are
                // content-sized, so rowMin is a floor and not the height; measured at
                // 800x336 this page still comes out about 24 dp too tall and the last
                // row is reachable only by scrolling. The fix is a design choice: a
                // smaller crest, tighter section gaps, or two lines of ABOUT copy.
                ThemeSection(theme, alpha, tMs, onPickTheme, rowMin = 72.dp)
                SoundSection(soundMode, alpha, tMs, onPickSound, rowMin = 72.dp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(SectionGap)
            ) {
                ScreenSection(fullScreen, alpha, tMs, onToggleFullScreen)
                AboutSection(alpha, tMs, lineHeight = 17.sp)
            }
        }
    }
}

/**
 * The crest's width over its height, from the cropped master (494x342).
 *
 * The header gives the crest a height and lets the width follow, so this is what
 * keeps the measuring pass and the drawn image the same box.
 */
private const val CrestAspect = 494f / 342f

/**
 * The top row: the crest, the word MENU, and the control that closes the page.
 *
 * One composable rather than a block inside the page so the two layouts - one column
 * and two - share exactly the same header, and the close mark cannot drift between
 * them.
 */
@Composable
private fun MenuHeader(
    theme: CalcTheme,
    tMs: Int,
    alpha: Float,
    headerTop: Dp,
    /**
     * How far the close control has folded from the bars into the X.
     *
     * Portrait gets the fold as the page arrives. The two-column page does not: on a
     * phone held sideways the header is already tight and the fold read as a flicker
     * in the corner of the eye rather than as the page opening, so there the control
     * is simply the X from the first frame.
     */
    closeMorph: Float,
    drawCrest: Boolean = true,
    crestHeight: Dp = 56.dp,
    onClose: () -> Unit
) {
    val m = LocalMenuInk.current
    GlitchRow(index = 0, tMs = tMs) {
        // Top aligned, not centred: the crest is taller than the 44 dp control,
        // and centring would push the control down by half the difference. The
        // calculator's header row is exactly as tall as its button, so the two
        // rows put the button at the same height only if this one is top aligned.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = headerTop, end = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (!drawCrest) {
                // The measuring pass only needs the crest's box, not its pixels: the
                // image is a fixed height and 1.444 of that in width, and drawing it
                // twice in one pass is what the harness showed as a crest at half size.
                Spacer(Modifier.height(crestHeight).width(crestHeight * CrestAspect))
            } else Image(
                // Cropped to the mark's own bounds and shipped at five densities.
                //
                // This used to be splash_hold, the splash's 864 px square frame with the
                // mark at 482/864 of it: a 56 dp box then drew the mark at 31 dp, and the
                // device had to resample 864 px down to 56 on a low density screen. That
                // resample is what broke the thin RSN outlines on the tablet while the
                // same mark survived on the phone, which draws it in more pixels. The
                // cropped master is 494x342, and each density bucket carries it at the
                // size it is actually drawn, so a device at 1x draws 1x pixels and
                // nothing is resampled. It cannot be a vector: the pen-skip breaks are a
                // stroke dash pattern in the artwork, which VectorDrawable cannot express.
                painter = painterResource(R.drawable.menu_crest),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                // The crest is a picture of the splash's last frame: an opaque
                // dark plate with the mark on it, not a white drawing on
                // transparency, so a tint would turn it into a solid block. On a
                // light page it is inverted instead - the plate becomes the
                // page's colour and the mark becomes the page's ink - and on the
                // dark themes it is left exactly as it is.
                colorFilter = if (theme.palette.isLight) {
                    ColorFilter.colorMatrix(
                        ColorMatrix(
                            floatArrayOf(
                                -1f, 0f, 0f, 0f, 255f,
                                0f, -1f, 0f, 0f, 255f,
                                0f, 0f, -1f, 0f, 255f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                } else {
                    null
                },
                modifier = Modifier.height(crestHeight)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "MENU",
                color = m.ink.copy(alpha = alpha),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.sp,
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically)
            )
            // The same control that opened the page, in the same place: the
            // pen-skip bars fold into the pen-skip close as the page arrives,
            // and unfold as it leaves.
            MenuMorphButton(
                ink = m.ink.copy(alpha = alpha),
                morph = closeMorph,
                onClick = onClose
            )
        }
    }
}

@Composable
private fun ThemeSection(
    theme: CalcTheme,
    alpha: Float,
    tMs: Int,
    onPickTheme: (CalcTheme) -> Unit,
    rowMin: Dp = 96.dp
) {
    Column {
        SectionLabel("THEME", alpha)
        // All five in a row while every name fits its cell, and wrapped onto more rows
        // when the system text is large enough that one would be cut.
        val measurer = rememberTextMeasurer()
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val widestName = CalcTheme.entries.maxOf {
                measurer.measure(themeName(it), ThemeNameStyle, maxLines = 1).size.width
            }
            val gap = with(LocalDensity.current) { 6.dp.toPx() }
            val perRow = ((constraints.maxWidth + gap) / (widestName + gap)).toInt()
                .coerceIn(1, CalcTheme.entries.size)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in CalcTheme.entries.withIndex().chunked(perRow)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = rowMin),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for ((index, option) in row) {
                            GlitchRow(index = index + 1, tMs = tMs, modifier = Modifier.weight(1f)) {
                                ThemeSwatch(
                                    theme = option,
                                    selected = option == theme,
                                    alpha = alpha,
                                    modifier = Modifier.fillMaxWidth()
                                ) { onPickTheme(option) }
                            }
                        }
                        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundSection(
    soundMode: SoundMode,
    alpha: Float,
    tMs: Int,
    onPickSound: (SoundMode) -> Unit,
    rowMin: Dp = 96.dp
) {
    Column {
        SectionLabel("SOUND", alpha)
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = rowMin),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for ((index, option) in SoundMode.values().withIndex()) {
                GlitchRow(index = index + 7, tMs = tMs, modifier = Modifier.weight(1f)) {
                    SoundOption(
                        mode = option,
                        selected = option == soundMode,
                        alpha = alpha,
                        modifier = Modifier.fillMaxWidth(),
                        onPick = { onPickSound(option) },
                        // The long-press haptic report used to live here. It printed the
                        // phone's own name and a haptic trace in a toast, which is a
                        // diagnostic rather than something a person should meet while
                        // changing the sound mode. KeyFeedback.pressReport and
                        // KeyFeedback.describe are still in the codebase for the next time
                        // the question "can this phone reach its motor at all" comes up;
                        // hooking them to a long press again is how to ask it.
                        onLongPress = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenSection(
    fullScreen: Boolean,
    alpha: Float,
    tMs: Int,
    onToggleFullScreen: () -> Unit
) {
    Column {
        SectionLabel("SCREEN", alpha)
        GlitchRow(index = 11, tMs = tMs) {
            // Capped: a switch 500 dp away from its label reads as a stretched bar,
            // not as a setting. On a phone the cap never comes into play.
            FullScreenRow(fullScreen, alpha, onToggleFullScreen, Modifier.widthIn(max = 420.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutSection(alpha: Float, tMs: Int, lineHeight: androidx.compose.ui.unit.TextUnit = 19.sp) {
    val context = LocalContext.current
    val privacyUrl = stringResource(R.string.privacy_url)
    Column {
        SectionLabel("ABOUT", alpha)
        GlitchRow(index = 12, tMs = tMs) {
            Column(Modifier.widthIn(max = 420.dp)) {
                Text(
                    // Two lines, not three: on a phone held sideways the two-column
                    // page has 336 dp to land in and this paragraph was the row that
                    // pushed the privacy button off the bottom. The sentence that
                    // matters - what the app asks for - stays; "works offline" is
                    // already said in the listing and in the policy.
                    text = "Collects nothing and asks the phone for vibration only. " +
                        "The full policy is one page long.",
                    color = LocalMenuInk.current.dim.copy(alpha = alpha),
                    fontSize = 13.sp,
                    lineHeight = lineHeight
                )
                Spacer(Modifier.height(10.dp))
                // Wraps, so large text puts the version under the button, not in a sliver
                // beside it.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Open the privacy policy",
                        color = LocalMenuInk.current.ink.copy(alpha = alpha),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, LocalMenuInk.current.line(0.18f), RoundedCornerShape(10.dp))
                            // A real click action, so TalkBack, a keyboard and a switch
                            // device can all reach it, not just a finger.
                            .clickable(role = Role.Button) { openPrivacy(context, privacyUrl) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                    Text(
                        text = "v${versionName(context)}",
                        color = LocalMenuInk.current.dim.copy(alpha = alpha),
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(start = 12.dp)
                    )
                }
            }
        }
    }
}

private fun themeName(theme: CalcTheme): String =
    theme.name.lowercase().replaceFirstChar { it.uppercase() }

private val ThemeNameStyle = TextStyle(fontSize = 11.sp)

@Composable
private fun ThemeSwatch(
    theme: CalcTheme,
    selected: Boolean,
    alpha: Float,
    modifier: Modifier,
    onPick: () -> Unit
) {
    val m = LocalMenuInk.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) m.wash(0.06f) else Color.Transparent)
            // A choice, not an action: selected state and radio role, so a screen
            // reader says "Theme Amber, selected" rather than just "Theme Amber".
            .selectable(selected = selected, role = Role.RadioButton, onClick = onPick)
            .semantics { contentDescription = "Theme ${theme.name}" }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                Box(
                    Modifier
                        .size(40.dp)
                        .border(1.dp, m.line(0.55f * alpha), CircleShape)
                )
            }
            Box(Modifier.size(26.dp).background(theme.palette.accent, CircleShape))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = themeName(theme),
            color = (if (selected) m.ink else m.dim).copy(alpha = alpha),
            fontSize = 11.sp,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SoundOption(
    mode: SoundMode,
    selected: Boolean,
    alpha: Float,
    modifier: Modifier,
    onPick: () -> Unit,
    onLongPress: () -> Unit
) {
    val m = LocalMenuInk.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) m.wash(0.06f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, m.line(0.20f * alpha), RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
            // Click action and role for accessibility; the long press stays as a
            // pointer gesture because it is a shortcut, not the way in.
            .combinedClickable(
                role = Role.RadioButton,
                onClick = onPick,
                onLongClick = onLongPress
            )
            .semantics {
                contentDescription = "Sound ${mode.label}"
                this.selected = selected
            }
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SoundGlyph(
            mode = mode,
            ink = (if (selected) m.ink else m.dim).copy(alpha = alpha),
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = mode.label,
            color = (if (selected) m.ink else m.dim).copy(alpha = alpha),
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun FullScreenRow(
    on: Boolean,
    alpha: Float,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m = LocalMenuInk.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(m.wash(0.05f))
            // The row is the control: it carries the toggle role and the on/off state,
            // so TalkBack announces one switch and can activate it, and the touch target
            // is the whole row rather than the 34 dp mark. The row's own text is merged
            // into that node, so a screen reader still hears what the setting does.
            .toggleable(value = on, role = Role.Switch, onValueChange = { onToggle() })
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FullScreenGlyph(ink = m.ink.copy(alpha = alpha), modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        // The gap before the switch. Without it the subtitle wraps to the switch's own
        // edge and, at a slightly different width, runs under it.
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Text(text = "Full screen", color = m.ink.copy(alpha = alpha), fontSize = 15.sp)
            Text(
                text = "Hides the status bar. The navigation buttons stay.",
                color = m.dim.copy(alpha = alpha),
                fontSize = 11.sp
            )
        }
        // 48 dp of target around a 34 dp mark: the minimum a finger can be asked to hit.
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            FullScreenMark(on = on, alpha = alpha)
        }
    }
}

/**
 * The space between two sections: a share of the window when the page is given its
 * height, and nothing at all when the page is only being measured.
 *
 * Nothing, because the measurement answers one question - do the sections themselves
 * fit - and the space between them is the first thing the spread gives up when the
 * answer is nearly yes. Counting it in the measurement made a page that fits with
 * tighter gaps read as one that does not, which is exactly the portrait window.
 */
@Composable
private fun ColumnScope.SectionBreak(weight: Float, spread: Boolean, gap: Dp) {
    if (spread) Spacer(Modifier.weight(weight)) else Spacer(Modifier.height(gap))
}

@Composable
private fun SectionLabel(text: String, alpha: Float) {
    Text(
        text = text,
        color = LocalMenuInk.current.dim.copy(alpha = alpha),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(start = 2.dp, top = 2.dp, bottom = 6.dp)
    )
}

@Composable
private fun GlitchRow(
    index: Int,
    tMs: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val decay = glitchDecay(tMs)
    val shift = rowJitter(index) * 16f * decay
    Box(modifier.offset(x = shift.dp)) { content() }
}

/**
 * The full screen control: the row's own corner brackets on a key-shaped container.
 *
 * It is not a switch, and it does not report a state by sliding a knob along a track.
 * It is the full screen mark, and the press is the mark opening: the four corners
 * travel out along their diagonals to the corners of the container, each leaning as it
 * goes, each landing on its own beat with a small overshoot, and the container fills
 * behind them - the same inversion the equals key uses, surface to accent, mark to the
 * ground colour.
 *
 * Four beats 25 ms apart over 240 ms. Close enough that the mark still reads as one
 * thing, wide enough that the eye can follow them landing one after another. The fill
 * lags on purpose: it starts at 40 per cent of the throw and is still arriving when the
 * last corner lands, so the colour follows the shape instead of announcing it.
 *
 * animateFloatAsState is interruptible by construction, so a second tap mid-throw
 * retargets the same animation from wherever the corners have got to.
 */
@Composable
private fun FullScreenMark(on: Boolean, alpha: Float) {
    val m = LocalMenuInk.current
    val p = LocalCalcPalette.current
    val animated by animateFloatAsState(
        targetValue = if (on) 1f else 0f,
        animationSpec = tween(durationMillis = MarkThrowMs, easing = FastOutSlowInEasing),
        label = "fullScreenMark"
    )
    val t = LocalSwitchGlide.current ?: animated
    // Paper's raised grey is barely a shade off the ground, so the container nearly
    // disappeared there; one step deeper keeps it a thing you can see and press.
    val rest = if (p.isLight) p.util else p.utilHigh
    Canvas(Modifier.size(MarkSize)) {
        val fill = markSmooth(markClamp((t - 0.40f) / 0.55f))
        drawRoundRect(
            color = lerp(rest, m.accent, fill).copy(alpha = alpha),
            cornerRadius = CornerRadius(MarkCorner.toPx(), MarkCorner.toPx())
        )
        // The bars stay muted until late, so the middle frame is legible against a
        // container that is still grey; the inversion lands at the end.
        val ink = lerp(m.dim, m.surface, markSmooth(markClamp((t - 0.55f) / 0.40f))).copy(alpha = alpha)
        val stroke = 2.dp.toPx()
        // Top left leads; the rest follow a beat apart.
        val corners = listOf(
            Triple(-1, -1, 0f),
            Triple(1, 1, 25f / MarkThrowMs),
            Triple(1, -1, 50f / MarkThrowMs),
            Triple(-1, 1, 75f / MarkThrowMs)
        )
        for ((sx, sy, delay) in corners) {
            val u = markClamp((t - delay) / (1f - delay))
            val travel = markOvershoot(u)
            val arm = lerpF(3.2.dp.toPx(), 5.dp.toPx(), markClamp(travel))
            val r = lerpF(4.5.dp.toPx(), 11.dp.toPx(), travel)
            // A lean that swells through the middle and is gone by the end: the four
            // brackets turn as they travel, so the middle frame is a turning frame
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

/** How long the full screen mark takes to open. */
private const val MarkThrowMs = 240

/** The container: the keys' corner family, and no taller than the row's text block. */
private val MarkSize = 34.dp
private val MarkCorner = 9.dp

private fun markClamp(v: Float) = v.coerceIn(0f, 1f)

private fun markSmooth(v: Float) = v * v * (3f - 2f * v)

/** Eases out and settles about 4 per cent past the mark, so the arrival has some life. */
private fun markOvershoot(u: Float): Float {
    val c = 0.7f
    val w = u - 1f
    return 1f + (c + 1f) * w * w * w + c * w * w
}

@Composable
private fun CloseButton(alpha: Float, onClick: () -> Unit) {
    val ink = LocalMenuInk.current.ink.copy(alpha = alpha)
    Canvas(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Close the menu" }
    ) {
        val stroke = size.width * 0.06f
        val inset = size.width * 0.32f
        drawLine(
            color = ink,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = stroke
        )
        drawLine(
            color = ink,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = stroke
        )
    }
}

private fun DrawScope.fullScreenGlyph(ink: Color) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.07f
    val arm = w * 0.26f
    val inset = w * 0.14f
    val lines = listOf(
        Offset(inset, inset) to Offset(inset + arm, inset),
        Offset(inset, inset) to Offset(inset, inset + arm),
        Offset(w - inset, inset) to Offset(w - inset - arm, inset),
        Offset(w - inset, inset) to Offset(w - inset, inset + arm),
        Offset(inset, h - inset) to Offset(inset + arm, h - inset),
        Offset(inset, h - inset) to Offset(inset, h - inset - arm),
        Offset(w - inset, h - inset) to Offset(w - inset - arm, h - inset),
        Offset(w - inset, h - inset) to Offset(w - inset, h - inset - arm)
    )
    for ((start, end) in lines) {
        drawLine(color = ink, start = start, end = end, strokeWidth = stroke)
    }
}

@Composable
private fun FullScreenGlyph(ink: Color, modifier: Modifier) {
    Canvas(modifier) { fullScreenGlyph(ink) }
}

/**
 * Open the privacy policy, or say so if there is nothing on this device that can.
 *
 * The old code wrapped startActivity in runCatching and threw the result away, so a
 * phone with no browser got a tap that did nothing at all: no page, no message, no
 * hint that anything was meant to happen. A dead tap reads as a broken app.
 */
private fun openPrivacy(context: android.content.Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    // No resolveActivity pre-check. From Android 11 a package query only sees other
    // apps the manifest declares in <queries>, so the check answered "no browser" on
    // a phone that had one - the tap said so while adb opened the same URL. The
    // platform's own advice is to start the intent and catch the failure, which is
    // also the only answer that is true at the moment of the tap.
    try {
        context.startActivity(intent)
    } catch (missing: ActivityNotFoundException) {
        Toast.makeText(context, "No browser on this device to open $url", Toast.LENGTH_LONG).show()
    }
}

private fun versionName(context: android.content.Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull() ?: ""

private fun DrawScope.interference(decay: Float, ink: Color) {
    if (decay <= 0.001f) return
    for (i in 0 until TEARS) {
        drawRect(
            color = ink.copy(alpha = 0.30f * decay * tearBias(i)),
            topLeft = Offset(0f, size.height * tearRow(i)),
            size = Size(size.width, if (i % 3 == 0) 2f else 1f)
        )
    }
    var y = 0f
    while (y < size.height) {
        drawRect(
            color = ink.copy(alpha = 0.035f * decay),
            topLeft = Offset(0f, y),
            size = Size(size.width, 1f)
        )
        y += 3f
    }
}

private const val GLITCH_MS = 500
private const val SETTLE_MS = 330f
private const val TEARS = 7

private fun glitchDecay(tMs: Int): Float {
    val t = tMs.coerceIn(0, GLITCH_MS).toFloat()
    return (1f - (t / SETTLE_MS).coerceIn(0f, 1f)).let { it * it }
}

private fun rowJitter(index: Int): Float {
    var x = index * 1103515245 + 12345
    x = x xor (x shr 13)
    val n = (x * 2654435761u.toInt()) and 0xFFFF
    return (n / 65535f) * 2f - 1f
}

private fun tearRow(i: Int): Float = ((rowJitter(i + 40) + 1f) / 2f).coerceIn(0.05f, 0.95f)

private fun tearBias(i: Int): Float = 0.5f + ((rowJitter(i + 80) + 1f) / 2f)

package com.nastybaster.pocketcalc.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.nastybaster.pocketcalc.KeyFeedback
import com.nastybaster.pocketcalc.SoundMode
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap
import android.graphics.Typeface
import android.provider.Settings
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.random.Random
import com.nastybaster.pocketcalc.CalcAction
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.Display
import com.nastybaster.pocketcalc.ExprPart
import com.nastybaster.pocketcalc.Operator

/**
 * The width at which the screen stops being a phone and starts being a tablet.
 * Android's own breakpoint for that is 600dp, so it is the same one here.
 */
private val WideScreen = 600.dp

/** The widest the calculator gets on a phone-shaped window. */
private val MaxPhoneWidth = 600.dp

/**
 * The widest it gets on a tablet. Wide screens get a wide keypad rather than a
 * stretched one: past this the keys would be doormats, and the eye has to travel
 * too far between them.
 */
private val MaxWideWidth = 900.dp

/**
 * How much of the window the display panel may take. The keypad gets everything
 * else, so a taller screen means bigger keys, not a taller empty display.
 */
private const val DisplayShare = 0.26f

/** The height every key keeps, whatever the window does. The listing promises it. */
private val KeyFloor = 48.dp

/** How many rows the portrait keypad has. */
private const val KeyRows = 5

/** What the display needs at font scale 1.0 to show both lines, before the scale is applied. */
private const val DisplayFloorDp = 92f

/** Rough height of the header row, used only to decide whether the pad must scroll. */
private const val HeaderRoomDp = 56f

/**
 * The smallest the big number is ever drawn. A fifteen digit number at this size still
 * fits a phone's display, so this floor is only reached by a string nobody types.
 */
private const val SmallestValueSp = 12f

/**
 * How much of the display's text box the small line above the number may take when
 * there is something on it.
 *
 * It used to be a fixed 14.4 sp, which on a phone is a line you have to look for: he
 * could not read the pending operation at all. The box is tall and the number is drawn
 * to fit whatever is left, so the small line can have real room and the number pays for
 * it - which is the trade he asked for.
 */
private const val SecondaryShare = 0.30f

/**
 * How much bigger the number stays than the line above it, at every size.
 *
 * Without this the two sizes could cross: a long value is width-limited, so it can be
 * forced smaller than a short expression, and then the label would be the biggest thing
 * on the display. When they would cross, the small line gives way.
 */
private const val MainOverSecondary = 1.7f

/** The smallest the small line is ever drawn. Below this it stops being readable. */
private const val SmallestSecondarySp = 11f

/**
 * Whether the page's own controls answer touches.
 *
 * False while the menu is over the page. The menu covers the window, so nothing on the
 * page can be seen, and nothing on the page may be felt either: a tap on the menu's
 * empty body used to reach the keypad behind it and type a number. The menu stops
 * touches at its own surface as well; this is the second lock on the same door.
 */
val LocalPageInputEnabled = compositionLocalOf { true }

/**
 * The short side of the key a glyph is being drawn in.
 *
 * A key's size is not known until it has been measured, and it is not one number: the
 * pad's keys, the landscape rails' keys and a tablet's keys are three different sizes,
 * and within one layout the bottom row is shorter than the rest. A glyph drawn at a
 * fixed letter size therefore looks smaller the bigger its key gets, which is what
 * Anton saw - small digits floating in large keys.
 *
 * So [Key] publishes its own short side here and every glyph asks for a share of it.
 */
internal val LocalKeySide = compositionLocalOf { 0.dp }

/**
 * The calculator screen.
 *
 * It is "dumb" on purpose: it draws whatever [state] says and reports button
 * presses through [onAction]. All the arithmetic lives in CalcEngine.kt, which
 * is why this file has no maths in it at all.
 *
 * The screen fills the whole window: no card, no border, no margin around it.
 * The display takes a fixed share of the height, the keypad takes the rest, and
 * both stretch to whatever the device gives them.
 *
 * ## Phones and tablets
 *
 * One screen serves both, and [Metrics] is how. On a phone everything is at its
 * base size. On anything wider than 600dp the calculator uses the width it is
 * given (up to [MaxWideWidth]) and every key, gap, corner and letter grows with
 * it, because the point of this app is keys you can hit without looking. What
 * does *not* grow with the screen is the display panel: it is capped at a share
 * of the height, so on a tablet the extra room goes to the keys instead of to
 * empty space above the number.
 */

@Composable
fun CalcScreen(
    state: CalcState,
    theme: CalcTheme,
    onAction: (CalcAction) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    soundMode: SoundMode = SoundMode.SOUND,
    menuOpen: Boolean = false,
    fullScreen: Boolean = false,
    onPickTheme: (CalcTheme) -> Unit = {},
    onPickSound: (SoundMode) -> Unit = {},
    onToggleFullScreen: () -> Unit = {},
    onCloseMenu: () -> Unit = {},
    /** For renders: pins the menu's clock so a still frame can show a settled page. */
    menuInitialTimeMs: Int = 0,
    /** For renders: freezes the atoms at one moment of their flight, 0 to 1. */
    atomProgress: Float? = null
) {
    val palette = theme.palette
    val armed = Display.armedOperator(state)
    val density = LocalDensity.current
    val view = LocalView.current
    val notch = WindowInsets.displayCutout.getTop(density)
    val bar = WindowInsets.statusBars.getTop(density)
    // The navigation bar is never hidden, so the menu's content has to stay above it
    // even though the menu's own background runs to the bottom of the window.
    val navBar = with(density) { WindowInsets.safeDrawing.getBottom(density).toDp() }
    // ... and on a phone held sideways the same bar is a band down one side instead,
    // which side depending on which way the phone is turned. The menu keeps clear of
    // both edges rather than only the bottom, so the crest, the section labels and the
    // close mark are never drawn under a bar in either rotation.
    val layoutDirection = LocalLayoutDirection.current
    val navStart = with(density) {
        WindowInsets.safeDrawing.getLeft(density, layoutDirection).toDp()
    }
    val navEnd = with(density) {
        WindowInsets.safeDrawing.getRight(density, layoutDirection).toDp()
    }

    // Where the camera is decides whether the page may run up into the cutout.
    //
    // A centred notch sits over the middle of the header row, where there is nothing
    // but space between the title and the button, so the page can start at the very top
    // and use that height. A corner camera would be over the title itself, and then the
    // cutout height is padding, not space.
    val notchIsCentred = remember(view, notch) { notchIsCentred(view) }
    // One step up, not all the way: with the bar hidden the page keeps a visible strip
    // of air above the title - enough to read as breathing room rather than as content
    // crowding the top edge - and gives the rest of the notch's height to the display.
    // A camera in a corner still gets its full height as padding, because there it
    // would be sitting over the title.
    val breathing = with(density) { 16.dp.roundToPx() }
    val wanted = if (notchIsCentred) maxOf(bar, breathing) else maxOf(notch, bar)
    val topInset by animateDpAsState(
        targetValue = with(density) { wanted.toDp() },
        animationSpec = tween(durationMillis = 220),
        label = "topInset"
    )
    // What the page gained by not padding for the notch. It goes to the display, which
    // is the emptiest thing on the screen, so the keys stay exactly the size they are.
    val recovered = with(density) { (maxOf(notch, bar) - wanted).coerceAtLeast(0).toDp() }

    // The menu, drawn over the whole window, with its header laid out at the position of
    // the header button it replaced. The geometry comes from whichever layout is showing
    // underneath, so it is handed in rather than guessed.
    val menu: @Composable (Dp, Dp) -> Unit = { headerTop, headerPadding ->
        MenuOverlay(
            theme = theme,
            soundMode = soundMode,
            fullScreen = fullScreen,
            onPickTheme = onPickTheme,
            onPickSound = onPickSound,
            onToggleFullScreen = onToggleFullScreen,
            onClosed = onCloseMenu,
            headerTop = headerTop,
            contentPadding = headerPadding,
            bottomInset = navBar,
            topInset = if (fullScreen) 0.dp else topInset,
            startInset = navStart,
            endInset = navEnd,
            initialTimeMs = menuInitialTimeMs
        )
    }
    // Two boxes: the outer one is the whole window, the inner one is the page inside the
    // insets. The menu is drawn in the outer one so it covers everything - including the
    // strip the status bar and the notch occupy - and it is given the header's geometry
    // so its own control lands exactly where the header button was.
    val menuHeaderTop = remember { mutableStateOf(24.dp) }
    val menuPadding = remember { mutableStateOf(16.dp) }

    Box(modifier = modifier.fillMaxSize()) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Flat paper, with a soft glow at the top like the web page.
                drawRect(palette.paper)
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(palette.glow, Color.Transparent),
                        center = Offset(size.width / 2f, -0.10f * size.height),
                        radius = size.maxDimension * 0.95f
                    )
                )
            }
            // The top is animated rather than taken straight from the insets: in
            // full screen the status bar inset goes to zero, and snapping the header
            // up by its height would read as a jump. A 220 ms slide is the same
            // change, done on purpose. The notch is honoured either way, so nothing
            // is ever clipped by it.
            .padding(top = topInset)
            // The sides and the bottom still come from the safe area, because the
            // navigation bar is never hidden.
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        CompositionLocalProvider(LocalPageInputEnabled provides !menuOpen) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            // A window on its side gets the rails: a phone held sideways and a
            // tablet held sideways alike. The old test also demanded a short
            // window (height under 600dp), which is why a 1280 by 800 tablet fell
            // through to the portrait layout and stretched four wide columns
            // across the screen. Width and orientation decide now, not height.
            if (maxWidth > maxHeight && maxWidth >= WideScreen) {
                // The margin is a share of the short side, so a phone on its side
                // gets a thumb's width of air and a tablet gets a deliberate one,
                // rather than the phone's padding stretched over a 1280dp screen.
                val outer = (minOf(maxWidth, maxHeight) * 0.045f).coerceIn(14.dp, 40.dp)
                RailsLayout(
                    state = state,
                    metrics = Metrics.of(minOf(maxWidth.value / 800f, maxHeight.value / 400f)),
                    outer = outer,
                    onAction = onAction,
                    onOpenMenu = onOpenMenu
                )
                menuHeaderTop.value = topInset + outer + 4.dp
                menuPadding.value = outer
                return@BoxWithConstraints
            }

            val wide = maxWidth >= WideScreen
            val contentWidth = if (wide) {
                (maxWidth - 32.dp).coerceAtMost(MaxWideWidth)
            } else {
                maxWidth.coerceAtMost(MaxPhoneWidth)
            }
            // A tall window can afford bigger letters; a short one (a phone held
            // sideways) cannot, however wide it is.
            val scale = minOf(contentWidth.value / 400f, maxHeight.value / 800f)
            val metrics = Metrics.of(scale)

            // The display is a fixed slice of the window, not a weight, so the
            // keypad is the thing that grows on a big screen. On a window too
            // short for that to leave the keypad any room, fall back to the old
            // proportional split, which at least keeps five usable rows.
            // The floor the store listing promises: every key is at least 48 dp tall,
            // and the result never disappears. The order of concessions is fixed - the
            // display gives up its blank space first, the keys keep their floor, and the
            // keypad scrolls only when even that does not fit. A key that shrinks to ten
            // dp because the window is short is a key that cannot be pressed.
            val keypadFloor = KeyFloor * KeyRows + metrics.gap * (KeyRows - 1)
            val displayFloor = metrics.dp(DisplayFloorDp) * LocalDensity.current.fontScale.coerceIn(1f, 2f)
            val headerRoom = metrics.dp(HeaderRoomDp)
            val scrollKeys = maxHeight < displayFloor + keypadFloor + headerRoom
            val roomForKeys = !scrollKeys
            // A tablet does not need a taller display, it needs a bigger keypad:
            // the panel keeps a smaller share of a big screen and stops growing
            // earlier, so the empty space above the number does not grow with it.
            val displayHeight = if (scrollKeys) {
                // Tight window: the display gives up its blank space and keeps only what
                // the two lines need at this text size.
                displayFloor + recovered
            } else if (wide) {
                (maxHeight * 0.19f).coerceIn(displayFloor, 260.dp) + recovered
            } else {
                (maxHeight * DisplayShare).coerceIn(displayFloor, 300.dp) + recovered
            }

            Column(
                modifier = Modifier
                    .widthIn(max = contentWidth)
                    .fillMaxSize()
                    // A tablet's portrait layout gets the same deliberate margin
                    // as the wide one; a phone keeps the 14dp it always had.
                    .padding(
                        horizontal = metrics.dp(12f).coerceIn(14.dp, 32.dp),
                        vertical = metrics.dp(8f).coerceIn(8.dp, 20.dp)
                    )
            ) {
                val displayModifier = Modifier.fillMaxWidth().height(displayHeight)

                Header(palette, metrics, onOpenMenu)

                DisplayPanel(state = state, metrics = metrics, modifier = displayModifier, atomProgress = atomProgress)

                Spacer(Modifier.height(metrics.gap + 2.dp))

                if (scrollKeys) {
                    // Last resort: the keys keep their 48 dp and the pad scrolls. A cut
                    // row alone reads as a drawing fault, not as "there is more below",
                    // so when the pad really does overflow its bottom edge fades into
                    // the page. A gradient over the content, not a bar and not a handle:
                    // nothing you could mistake for a control.
                    val padScroll = rememberScrollState()
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(padScroll)
                        ) {
                            Keypad(
                                armed = armed,
                                metrics = metrics,
                                onAction = onAction,
                                modifier = Modifier.fillMaxWidth().height(keypadFloor)
                            )
                        }
                        if (padScroll.canScrollForward) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, palette.paper)
                                        )
                                    )
                            )
                        }
                    }
                } else {
                    Keypad(
                        armed = armed,
                        metrics = metrics,
                        onAction = onAction,
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }
            }
            menuHeaderTop.value = topInset + metrics.dp(8f).coerceIn(8.dp, 20.dp) + 4.dp
            menuPadding.value = metrics.dp(12f).coerceIn(14.dp, 32.dp)
        }
        }
    }

        if (menuOpen) menu(menuHeaderTop.value, menuPadding.value)
    }
}

/**
 * The sizes the screen is drawn at, worked out once from the width it has.
 *
 * Every length and letter size below is a base number times [scale], so a phone
 * and a tablet run exactly the same drawing code and only differ in this object.
 */
internal data class Metrics(
    val scale: Float,
    val gap: Dp,
    val corner: Dp,
    val displayCorner: Dp
) {
    /** A base letter size, grown for a bigger screen. */
    fun sp(base: Float): TextUnit = (base * scale).sp

    /** A base length, grown for a bigger screen. */
    fun dp(base: Float): Dp = (base * scale).dp

    companion object {
        /** The screen the base numbers were drawn for: a 400 by 800 phone. */
        fun of(scale: Float): Metrics {
            val scale = scale.coerceIn(1f, 1.8f)
            return Metrics(
                scale = scale,
                gap = (8f * scale).coerceAtMost(12f).dp,
                corner = (18f * scale).coerceAtMost(28f).dp,
                displayCorner = (18f * scale).coerceAtMost(26f).dp
            )
        }
    }
}

/**
 * The top line: the app's name, and one button.
 *
 * It used to carry four things - the title, the sound control, an info button and the
 * theme chip - which is a lot of furniture above a keypad. Everything but the title
 * and the menu button now lives in the menu.
 */
@Composable
internal fun Header(
    palette: CalcPalette,
    metrics: Metrics,
    onOpenMenu: () -> Unit,
    menuGlyph: MenuGlyphKind = MenuGlyphKind.SKIP,
    menuTear: Float? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            // The title follows the system text size, but only so far: past the cap it
            // stops growing, and if it still does not fit the space it is drawn smaller
            // rather than cut off with an ellipsis. At 2.0 it used to read
            // "POCKET CALCULAT..." beside the menu button.
            Text(
                text = "POCKET CALCULATOR",
                color = palette.inkDim,
                fontSize = titleSize(maxWidth),
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.09.em,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth()
            )
        }
        MenuButton(ink = palette.inkDim, onClick = onOpenMenu, glyph = menuGlyph, tearPhase = menuTear)
    }
}

/**
 * The size the title is drawn at.
 *
 * It used to be a plain 12 sp, which meant the system text size setting doubled it at
 * 2.0 and the label was truncated to "POCKET CALCULAT..." beside the menu button.
 *
 * Now it grows with the setting up to [TitleFontScaleCap] and no further, and it is
 * measured into the width it actually has, so a narrow window draws it smaller instead
 * of cutting it. Converting through dp and back is what applies the cap: the dp value
 * carries the growth, and toSp divides the real font scale back out.
 */
@Composable
private fun titleSize(maxWidth: Dp): TextUnit {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val capped = density.fontScale.coerceAtMost(TitleFontScaleCap)
    val ceiling = with(density) { (TitleBaseDp * capped).toSp().value }
    val floor = with(density) { (TitleFloorDp * capped).toSp().value }
    val widthPx = with(density) { (maxWidth * 0.99f).roundToPx() }
    return remember(widthPx, ceiling, floor, density) {
        val style = TextStyle(fontWeight = FontWeight.Medium, letterSpacing = 0.09f.em)
        fun fits(size: Float): Boolean = !measurer.measure(
            text = AnnotatedString(Title),
            style = style.copy(fontSize = size.sp),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            constraints = Constraints(maxWidth = widthPx)
        ).didOverflowWidth
        largestFittingSize(floor, ceiling, ::fits).sp
    }
}

private const val Title = "POCKET CALCULATOR"

/** The title's size on a 400 by 800 phone, before the system text size is applied. */
private val TitleBaseDp = 12.dp

/** How small the title may be drawn before it is better to let it run out of space. */
private val TitleFloorDp = 8.dp

/** How far the title follows the system text size. Past this it stops growing. */
private const val TitleFontScaleCap = 1.3f

@Composable
internal fun DisplayPanel(
    state: CalcState,
    metrics: Metrics,
    modifier: Modifier = Modifier,
    /** For renders: freezes the atoms at one moment of their flight, 0 to 1. */
    atomProgress: Float? = null
) {
    val palette = LocalCalcPalette.current
    // The lower line is not always the number being typed any more: while an expression
    // is being built it is the answer so far, and after "=" it is the answer. Which one
    // it is decides how bright it is drawn.
    val lower = Display.lower(state)
    val expression = Display.expression(state)
    val emphasis = Display.emphasis(state)
    val isError = state.error != null
    val shape = RoundedCornerShape(metrics.displayCorner)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()

    // The upper line is scrolled to its end, not clipped at its start: with four numbers
    // in, the number he is typing is the rightmost thing on the line, and that is the one
    // that must stay visible. Started at the end so the first frame of a restored
    // expression is already right, and kept there as the line grows.
    val expressionScroll = rememberScrollState(initial = Int.MAX_VALUE)
    LaunchedEffect(expression) { expressionScroll.scrollTo(expressionScroll.maxValue) }

    // The atoms. The moment the first operator turns the number into an expression, the
    // number he just typed breaks into dots on the lower line and reassembles as the
    // first operand of the upper one. It runs once per expression, costs one Canvas and
    // a fixed list of thirty dots, and never delays the text: both lines are drawn at
    // their final size and place from the first frame, so typing over it cannot lag.
    val hasExpression = state.parts.isNotEmpty()
    val atoms = remember { Animatable(1f) }
    var wasTyping by remember { mutableStateOf(false) }
    var burstId by remember { mutableStateOf(0) }
    val animate = rememberAnimationsAllowed()
    LaunchedEffect(hasExpression) {
        if (hasExpression && wasTyping && animate && state.error == null) {
            burstId += 1
            atoms.snapTo(0f)
            atoms.animateTo(1f, tween(AtomMillis, easing = LinearEasing))
        }
        wasTyping = !hasExpression
    }
    val atomMoment = atomProgress ?: when {
        atoms.isRunning -> atoms.value
        // The frame the operator is pressed, before the animation has started running.
        // Without this the expression was drawn whole for one frame and hidden on the
        // next, which is the flash of letters he saw before the animation began.
        hasExpression && wasTyping && atoms.value >= 1f -> 0f
        else -> null
    }

    // The number that has just left the lower line. While the atoms fly, it is still
    // drawn there at a fading alpha - that is the pixels leaving - and the expression
    // above comes up as they arrive. Afterwards the line is empty, and the ghost is
    // only what gives the line its width so the atoms have somewhere to start from.
    val ghostText = (state.parts.firstOrNull() as? ExprPart.Number)?.text ?: ""
    val shownLower = if (lower.isEmpty()) ghostText else lower
    val ghostVisible = lower.isEmpty() && ghostText.isNotEmpty()
    val ghostAlpha = if (ghostVisible && atomMoment != null) 1f else if (lower.isNotEmpty()) 1f else 0f
    // The wipe: the number is eaten from its top down, at the same speed its pixels
    // leave. What the wipe has not reached is still the number, drawn at full strength.
    val wipe = atomMoment?.let { (it / AtomWipeShare).coerceIn(0f, 1f) }
    val ghostClip = if (wipe != null && ghostVisible) {
        Modifier.drawWithContent {
            clipRect(top = wipe * size.height) { this@drawWithContent.drawContent() }
        }
    } else {
        Modifier
    }
    // The upper line is not faded in as a whole: it is built from its top down, in step
    // with the blocks arriving, so the two rows read as one transfer rather than a new
    // line appearing while the old one goes.
    val expressionReveal = atomMoment?.let {
        ((it - AtomWipeShare) / (1f - AtomWipeShare)).coerceIn(0f, 1f)
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(palette.display)
            .border(1.dp, palette.displayEdge, shape)
            .padding(
                start = metrics.dp(16f),
                end = metrics.dp(16f),
                top = metrics.dp(14f),
                bottom = metrics.dp(18f)
            ),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End
    ) {
        // The two lines are sized together, not separately.
        //
        // The upper line gets a real share of the box, because an expression he cannot
        // read is the same as no expression. The number then takes what is left, and if
        // that would make the number smaller than 1.7 times the line above it, the line
        // shrinks instead - the number is never the smaller of the two, at any length.
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.BottomEnd
        ) {
            val sizes = fittedPair(
                secondary = expression,
                primary = shownLower,
                font = palette.font,
                primaryWeight = if (isError) FontWeight.Normal else FontWeight.Light,
                primaryTrackingEm = if (isError) 0f else -0.02f,
                gap = metrics.dp(6f),
                emptySecondaryHeight = metrics.dp(18f),
                maxWidth = maxWidth,
                maxHeight = maxHeight
            )
            val gapPx = with(density) { metrics.dp(6f).roundToPx() }
            // The first operand of the expression: where the pixels have to end up.
            val firstOperandText = ghostText
            val firstOperandWidthPx = remember(firstOperandText, sizes.secondary, palette.font, measurer) {
                if (firstOperandText.isEmpty()) {
                    0f
                } else {
                    measurer.measure(
                        text = AnnotatedString(firstOperandText),
                        style = TextStyle(
                            fontFamily = palette.font,
                            fontSize = sizes.secondary,
                            letterSpacing = 0.em
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.width.toFloat()
                }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                if (sizes.secondaryOverflows) {
                    // Too long for the line at the smallest size it may be drawn at, so
                    // it runs off the left edge and the line scrolls: what he is typing
                    // is on the right, and the older operands are still there to reach.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(expressionScroll),
                        horizontalArrangement = Arrangement.End
                    ) {
                        ExpressionLine(
                            expression,
                            sizes.secondary,
                            palette,
                            reveal = expressionReveal
                        )
                    }
                } else {
                    ExpressionLine(
                        text = expression.ifEmpty { " " },
                        size = sizes.secondary,
                        palette = palette,
                        reveal = expressionReveal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = shownLower,
                    color = when {
                        isError -> palette.danger
                        // A number that has left the line: it is only the shape the atoms
                        // start from, so it is drawn at the alpha the flight gives it -
                        // and at zero once the flight is over.
                        lower.isEmpty() && ghostText.isNotEmpty() -> palette.ink.copy(alpha = ghostAlpha)
                        // The answer has its own colour. Live, it is that colour held
                        // back, so it never competes with the number being typed; once
                        // the sum is finished it is that colour at full strength.
                        emphasis == Display.Emphasis.PREVIEW -> palette.result.copy(alpha = 0.5f)
                        emphasis == Display.Emphasis.RESULT -> palette.result
                        else -> palette.ink
                    },
                    fontFamily = palette.font,
                    fontSize = sizes.primary,
                    fontWeight = if (isError) FontWeight.Normal else FontWeight.Light,
                    letterSpacing = if (isError) 0.em else (-0.02).em,
                    maxLines = 1,
                    softWrap = false,
                    // Nothing is hidden behind an ellipsis any more: the sizes above are
                    // the largest the measurement says fit, so this clip never bites.
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = metrics.dp(6f))
                        .then(ghostClip)
                )
            }
            val moment = atomMoment
            if (moment != null) {
                val widthPx = with(density) { maxWidth.roundToPx() }.toFloat()
                val heightPx = with(density) { maxHeight.roundToPx() }.toFloat()
                val fromRect = Rect(
                    left = widthPx - sizes.primaryWidthPx,
                    top = heightPx - sizes.primaryHeightPx,
                    right = widthPx,
                    bottom = heightPx
                )
                val toRect = Rect(
                    left = widthPx - sizes.secondaryWidthPx,
                    top = heightPx - sizes.primaryHeightPx - gapPx - sizes.secondaryHeightPx,
                    right = widthPx - sizes.secondaryWidthPx + firstOperandWidthPx,
                    bottom = heightPx - sizes.primaryHeightPx - gapPx
                )
                // The particles are the number's own pixels and the operand's own pixels,
                // read out of two small bitmaps once, when the flight starts. Nothing is
                // computed per frame: the flight is a list of dots with a start, an end
                // and the colour the pixel had.
                val flight = remember(burstId, ghostText, firstOperandText, sizes) {
                    buildFlight(
                        from = ghostText,
                        fromWidthPx = sizes.primaryWidthPx,
                        fromHeightPx = sizes.primaryHeightPx,
                        fromSizePx = with(density) { sizes.primary.toPx() },
                        to = firstOperandText,
                        toWidthPx = firstOperandWidthPx,
                        toHeightPx = sizes.secondaryHeightPx,
                        toSizePx = with(density) { sizes.secondary.toPx() },
                        mono = palette.mono,
                        ink = palette.ink
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawFlight(
                        progress = moment,
                        flight = flight,
                        from = fromRect,
                        to = toRect,
                        charge = palette.accent,
                        settled = palette.inkFaint
                    )
                }
            }
        }
    }
}

/** The upper line: the whole expression, faint so it never competes with the number. */
@Composable
private fun ExpressionLine(
    text: String,
    size: TextUnit,
    palette: CalcPalette,
    modifier: Modifier = Modifier,
    /** Null normally; while the blocks land, how much of the line has been built, 0 to 1. */
    reveal: Float? = null
) {
    val building = if (reveal != null && reveal < 1f) {
        Modifier.drawWithContent {
            clipRect(bottom = reveal * this@drawWithContent.size.height) { this@drawWithContent.drawContent() }
        }
    } else {
        Modifier
    }
    Text(
        text = text,
        color = palette.inkFaint,
        fontFamily = palette.font,
        fontSize = size,
        // Explicit, not inherited: Material's body style carries a little letter
        // spacing, and the drawn line would then be wider than the one that was
        // measured to fit.
        letterSpacing = 0.em,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        textAlign = TextAlign.End,
        modifier = modifier.then(building)
    )
}

/** The two letter sizes the display draws its two lines at, and how big each came out. */
private data class PairSizes(
    val primary: TextUnit,
    val secondary: TextUnit,
    /** Pixels the number takes, so the atoms can start where it was drawn. */
    val primaryWidthPx: Float,
    val primaryHeightPx: Float,
    /** Pixels the expression takes, and whether it had to be given more room. */
    val secondaryWidthPx: Float,
    val secondaryHeightPx: Float,
    val secondaryOverflows: Boolean
)

/**
 * The sizes of the number and of the line above it, measured to fit and to stay ordered.
 *
 * It used to be two unrelated numbers: the small line at a fixed 14.4 sp, the number at
 * one of five fixed sizes picked by counting characters. The first was too small to read
 * and the second cut long numbers off with an ellipsis.
 *
 * Both are measured now. The small line is given [SecondaryShare] of the box and takes
 * the largest size that fits it; the number takes the largest size that fits what is
 * left, width and height both. Then the two are held in order: if the number came out
 * less than [MainOverSecondary] times the small line - which happens when a long value
 * is squeezed by the width - the small line drops to a size that restores the ratio, and
 * the number gets the freed height back. Three passes are enough; the loop settles
 * because every pass can only make the small line smaller and the number bigger.
 *
 * The empty small line keeps a fixed, modest height instead of taking its share, so a
 * calculator with nothing pending looks exactly as it did before this change.
 */
@Composable
private fun fittedPair(
    secondary: String,
    primary: String,
    font: FontFamily,
    primaryWeight: FontWeight,
    primaryTrackingEm: Float,
    gap: Dp,
    emptySecondaryHeight: Dp,
    maxWidth: Dp,
    maxHeight: Dp
): PairSizes {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widthPx = with(density) { maxWidth.roundToPx() }
    val heightPx = with(density) { maxHeight.roundToPx() }
    val gapPx = with(density) { gap.roundToPx() }
    val emptyPx = with(density) { emptySecondaryHeight.roundToPx() }
    val pxPerSp = density.density * density.fontScale
    val hasSecondary = secondary.isNotEmpty()
    val secondaryText = if (hasSecondary) secondary else " "

    return remember(
        secondary, primary, font, primaryWeight, primaryTrackingEm,
        widthPx, heightPx, gapPx, emptyPx, pxPerSp
    ) {
        // Measured inside the same width the line will be drawn in, and asked whether it
        // had to overflow it. Comparing an unconstrained width against the box was not
        // the same question: the draw is clipped to the box, so a string that measured a
        // hair too wide was silently cut at the edge instead of being shrunk.
        fun layoutOf(
            text: String,
            size: Float,
            weight: FontWeight,
            trackingEm: Float,
            /** False to measure the whole string, however wide it is. */
            clipToBox: Boolean = true
        ) =
            measurer.measure(
                text = AnnotatedString(text),
                style = TextStyle(
                    fontFamily = font,
                    fontWeight = weight,
                    fontSize = size.sp,
                    letterSpacing = trackingEm.em
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                // A hair narrower than the line is drawn in: the last thing that should
                // ever happen is a glyph losing its right edge to a rounding difference.
                constraints = if (clipToBox) {
                    Constraints(maxWidth = (widthPx * 0.99f).toInt())
                } else {
                    Constraints()
                }
            )

        /** How wide the line really is, not how much of it the box lets through. */
        fun widthOf(text: String, size: Float, weight: FontWeight, trackingEm: Float): Float =
            layoutOf(text, size, weight, trackingEm, clipToBox = false).size.width.toFloat()

        fun lineHeight(text: String, size: Float, weight: FontWeight, trackingEm: Float): Int =
            layoutOf(text, size, weight, trackingEm).size.height

        fun fit(
            text: String,
            weight: FontWeight,
            trackingEm: Float,
            height: Int,
            floorSp: Float
        ): Float {
            fun fits(size: Float): Boolean {
                val layout = layoutOf(text, size, weight, trackingEm)
                return !layout.didOverflowWidth && layout.size.height <= height
            }
            return largestFittingSize(floorSp, height / pxPerSp, ::fits)
        }

        val secondaryBudget = if (hasSecondary) (heightPx * SecondaryShare).toInt() else emptyPx
        var secondarySize = fit(secondaryText, FontWeight.Normal, 0f, secondaryBudget, SmallestSecondarySp)
        var primarySize = fit(
            primary, primaryWeight, primaryTrackingEm,
            heightPx - lineHeight(secondaryText, secondarySize, FontWeight.Normal, 0f) - gapPx,
            SmallestValueSp
        )
        repeat(3) {
            val allowed = primarySize / MainOverSecondary
            if (secondarySize > allowed) {
                secondarySize = allowed
                primarySize = fit(
                    primary, primaryWeight, primaryTrackingEm,
                    heightPx - lineHeight(secondaryText, secondarySize, FontWeight.Normal, 0f) - gapPx,
                    SmallestValueSp
                )
            }
        }
        PairSizes(
            primary = primarySize.sp,
            secondary = secondarySize.sp,
            primaryWidthPx = widthOf(primary, primarySize, primaryWeight, primaryTrackingEm),
            primaryHeightPx = lineHeight(primary, primarySize, primaryWeight, primaryTrackingEm).toFloat(),
            secondaryWidthPx = widthOf(secondaryText, secondarySize, FontWeight.Normal, 0f),
            secondaryHeightPx = lineHeight(secondaryText, secondarySize, FontWeight.Normal, 0f).toFloat(),
            // Asked of the drawn string at the size it will be drawn at, so a line that
            // still does not fit at its smallest size is the one that scrolls.
            secondaryOverflows = hasSecondary &&
                layoutOf(secondaryText, secondarySize, FontWeight.Normal, 0f).didOverflowWidth
        )
    }
}

/**
 * The largest size in [floor]..[ceiling] that [fits] says fits.
 *
 * Eight halvings of the range, which lands within about half a point of the answer for
 * any range a display can ask for - below what the eye or a pixel can tell. Twelve was
 * finer than anything the screen can show, and every extra step is another text
 * measurement on the frame that draws it, which is a cost paid on every keypress.
 * Pulled out of the composable so it can be tested on its own, without a screen: the
 * search is the part that must not be wrong, because a wrong answer here is the
 * ellipsis coming back.
 */
internal fun largestFittingSize(floor: Float, ceiling: Float, fits: (Float) -> Boolean): Float {
    if (fits(ceiling)) return ceiling
    var small = floor
    var large = ceiling
    repeat(8) {
        val mid = (small + large) / 2f
        if (fits(mid)) small = mid else large = mid
    }
    return small
}

@Composable
internal fun Keypad(
    armed: Operator?,
    metrics: Metrics,
    onAction: (CalcAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(metrics.gap)) {
        KeyRow(metrics) {
            UtilKey("AC", "Clear", CalcAction.Clear, Modifier.weight(1f), metrics, onAction)
            UtilKey("+/−", "Change sign", CalcAction.ToggleSign, Modifier.weight(1f), metrics, onAction)
            UtilKey("%", "Percent", CalcAction.Percent, Modifier.weight(1f), metrics, onAction)
            OperatorKey("÷", Operator.DIVIDE, armed, Modifier.weight(1f), metrics, onAction, "Divide")
        }
        KeyRow(metrics) {
            DigitKey('7', Modifier.weight(1f), metrics, onAction)
            DigitKey('8', Modifier.weight(1f), metrics, onAction)
            DigitKey('9', Modifier.weight(1f), metrics, onAction)
            OperatorKey("×", Operator.MULTIPLY, armed, Modifier.weight(1f), metrics, onAction, "Multiply")
        }
        KeyRow(metrics) {
            DigitKey('4', Modifier.weight(1f), metrics, onAction)
            DigitKey('5', Modifier.weight(1f), metrics, onAction)
            DigitKey('6', Modifier.weight(1f), metrics, onAction)
            OperatorKey("−", Operator.SUBTRACT, armed, Modifier.weight(1f), metrics, onAction, "Subtract")
        }
        KeyRow(metrics) {
            DigitKey('1', Modifier.weight(1f), metrics, onAction)
            DigitKey('2', Modifier.weight(1f), metrics, onAction)
            DigitKey('3', Modifier.weight(1f), metrics, onAction)
            OperatorKey("+", Operator.ADD, armed, Modifier.weight(1f), metrics, onAction, "Add")
        }
        KeyRow(metrics) {
            DigitKey('0', Modifier.weight(1f), metrics, onAction)
            DigitKey('.', Modifier.weight(1f), metrics, onAction)
            Key(
                KeyStyle.Util,
                metrics,
                Modifier.weight(1f),
                description = "Delete last digit, hold to clear",
                onClick = { onAction(CalcAction.Backspace) },
                // Held, it does what AC does: the screen is empty and he starts again.
                onLongClick = { onAction(CalcAction.Clear) }
            ) {
                Icon(
                    imageVector = BackspaceIcon,
                    contentDescription = "Delete last digit",
                    tint = LocalCalcPalette.current.utilInk,
                    modifier = Modifier.size(LocalKeySide.current * BackspaceGlyph)
                )
            }
            Key(
                KeyStyle.Equals,
                metrics,
                Modifier.weight(1f),
                description = "Equals",
                onClick = { onAction(CalcAction.Equals) }
            ) {
                KeyText("=", EqualsGlyph, FontWeight.Medium, LocalCalcPalette.current.accentInk)
            }
        }
    }
}

/** One row of keys. Every row is the same height, so the pad fills the screen evenly. */
@Composable
internal fun ColumnScope.KeyRow(metrics: Metrics, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        horizontalArrangement = Arrangement.spacedBy(metrics.gap),
        content = content
    )
}

@Composable
internal fun DigitKey(
    digit: Char,
    modifier: Modifier,
    metrics: Metrics,
    onAction: (CalcAction) -> Unit
) {
    Key(KeyStyle.Digit, metrics, modifier, description = digit.toString(), onClick = { onAction(CalcAction.Digit(digit)) }) {
        KeyText(digit.toString(), DigitGlyph, FontWeight.Normal, LocalCalcPalette.current.keyInk)
    }
}

@Composable
internal fun UtilKey(
    label: String,
    description: String,
    action: CalcAction,
    modifier: Modifier,
    metrics: Metrics,
    onAction: (CalcAction) -> Unit
) {
    Key(KeyStyle.Util, metrics, modifier, description = description, onClick = { onAction(action) }) {
        KeyText(label, UtilGlyph, FontWeight.Medium, LocalCalcPalette.current.utilInk)
    }
}

@Composable
internal fun OperatorKey(
    symbol: String,
    operator: Operator,
    armed: Operator?,
    modifier: Modifier,
    metrics: Metrics,
    onAction: (CalcAction) -> Unit,
    contentDescription: String
) {
    val palette = LocalCalcPalette.current
    val isArmed = armed == operator
    Key(
        KeyStyle.Op,
        metrics,
        modifier,
        armed = isArmed,
        description = contentDescription,
        onClick = { onAction(CalcAction.Op(operator)) }
    ) {
        KeyText(
            symbol,
            OperatorGlyph,
            FontWeight.Normal,
            if (isArmed) palette.accentInk else palette.accent
        )
    }
}

@Composable
internal fun KeyText(text: String, fraction: Float, weight: FontWeight, color: Color) {
    val density = LocalDensity.current
    // toSp, not sp: the key's side is a length on the screen, and this turns it into
    // the letter size that fills that length, whatever the phone's font scale is.
    val size = with(density) { (LocalKeySide.current * fraction).toSp() }
    Text(
        text = text,
        fontSize = size,
        fontWeight = weight,
        color = color,
        fontFamily = LocalCalcPalette.current.font,
        maxLines = 1
    )
}

internal enum class KeyStyle { Digit, Util, Op, Equals }

/**
 * How much of a key's short side each kind of glyph takes.
 *
 * Measured from the drawings, not from taste: a digit at 0.44 of the short side sits
 * inside its key with the same margin on every side that the web version has, and the
 * operator symbols are a shade larger because they carry less ink. A utility label
 * like "+/−" is three characters and has to stay narrower than the key, which is why
 * it takes the smallest share. The backspace drawing is a glyph like the rest, so it
 * is sized the same way rather than in dp.
 */
private const val DigitGlyph = 0.44f
private const val OperatorGlyph = 0.46f
private const val UtilGlyph = 0.34f
private const val EqualsGlyph = 0.50f
private const val BackspaceGlyph = 0.40f

/**
 * One key. The shape, colours and press animation are the same for all of them;
 * the style decides the colours and the caller decides what goes inside.
 *
 * The key has no fixed size: the row it sits in gives it a width and a height,
 * so the pad stretches to fill whatever space the device has.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun Key(
    style: KeyStyle,
    metrics: Metrics,
    modifier: Modifier = Modifier,
    armed: Boolean = false,
    description: String? = null,
    clickSound: Boolean = true,
    onClick: () -> Unit,
    /**
     * A second thing the key can do if it is held.
     *
     * Held means held: [combinedClickable] reports the long press and swallows the tap,
     * so a held delete key does not also delete one character underneath the long
     * press. Null for every key that has only one job, which is all of them but delete.
     */
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalCalcPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val soundMode = LocalSoundMode.current

    // The click is fired on press-down, not on release.
    //
    // The finger landing is the event the ear expects a sound for. Waiting for the
    // tap to complete would add the whole press to what feels like lag, and a slow
    // press would sound like a late one. PressInteraction.Press is emitted the
    // moment the key goes down, so this is the earliest point the app can play it.
    LaunchedEffect(interaction, soundMode, clickSound) {
        if (!clickSound) return@LaunchedEffect
        interaction.interactions.collect { event ->
            if (event is PressInteraction.Press) KeyFeedback.press(view, context, soundMode)
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "keyScale"
    )
    val shape = RoundedCornerShape(metrics.corner)

    val background: Brush = when {
        style == KeyStyle.Op && armed -> SolidColor(palette.accent)
        style == KeyStyle.Op -> Brush.verticalGradient(listOf(palette.opKeyHigh, palette.opKey))
        style == KeyStyle.Equals -> Brush.verticalGradient(listOf(palette.eqTop, palette.accent))
        style == KeyStyle.Util -> Brush.verticalGradient(listOf(palette.utilHigh, palette.util))
        else -> Brush.verticalGradient(listOf(palette.keyHigh, palette.key))
    }
    val edge = if (style == KeyStyle.Op && armed || style == KeyStyle.Equals) {
        Color.Transparent
    } else {
        palette.displayEdge
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(background)
            .drawBehind {
                if (pressed) drawRect(Color(0x14FFFFFF))
            }
            .border(1.dp, edge, shape)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        enabled = LocalPageInputEnabled.current,
                        interactionSource = interaction,
                        indication = null,
                        onLongClick = onLongClick,
                        onClick = onClick
                    )
                } else {
                    Modifier.clickable(
                        enabled = LocalPageInputEnabled.current,
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalKeySide provides minOf(maxWidth, maxHeight)) {
            content()
        }
    }
}

/**
 * The landscape screen: a rail of rare keys down each edge, the display across
 * the top of the middle, and the digits in the middle where either thumb
 * reaches them.
 *
 * This is Anton's own layout. The point of the rails is that AC, the sign, the
 * percent, backspace and the theme are pressed once in a while, so they get their own
 * column instead of stretching the number keys into bars across a short window.
 */
@Composable
private fun RailsLayout(
    state: CalcState,
    metrics: Metrics,
    outer: Dp,
    onAction: (CalcAction) -> Unit,
    onOpenMenu: () -> Unit
) {
    val palette = LocalCalcPalette.current
    val armed = Display.armedOperator(state)

    Row(
        modifier = Modifier
            .widthIn(max = 1400.dp)
            .fillMaxSize()
            .padding(horizontal = outer, vertical = outer)
    ) {
        Rail(metrics, width = metrics.dp(128f)) {
            UtilKey("AC", "Clear", CalcAction.Clear, Modifier.fillMaxWidth().weight(1f), metrics, onAction)
            UtilKey("+/−", "Change sign", CalcAction.ToggleSign, Modifier.fillMaxWidth().weight(1f), metrics, onAction)
            UtilKey("%", "Percent", CalcAction.Percent, Modifier.fillMaxWidth().weight(1f), metrics, onAction)
            Key(
                KeyStyle.Util,
                metrics,
                Modifier.fillMaxWidth().weight(1f),
                description = "Delete last digit, hold to clear",
                onClick = { onAction(CalcAction.Backspace) },
                // Held, it does what AC does, in the rail as well as the pad.
                onLongClick = { onAction(CalcAction.Clear) }
            ) {
                Icon(
                    imageVector = BackspaceIcon,
                    contentDescription = "Delete last digit",
                    tint = palette.utilInk,
                    modifier = Modifier.size(LocalKeySide.current * BackspaceGlyph)
                )
            }
            MenuKey(metrics, Modifier.fillMaxWidth().weight(1f), palette, onOpenMenu)
        }

        Spacer(Modifier.width(metrics.dp(14f)))

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Box(modifier = Modifier.fillMaxWidth().height(metrics.dp(138f))) {
                DisplayPanel(
                    state = state,
                    metrics = metrics,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(metrics.dp(10f)))
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(metrics.dp(10f))
            ) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(metrics.gap)
                ) {
                    KeyRow(metrics) {
                        DigitKey('7', Modifier.weight(1f), metrics, onAction)
                        DigitKey('8', Modifier.weight(1f), metrics, onAction)
                        DigitKey('9', Modifier.weight(1f), metrics, onAction)
                    }
                    KeyRow(metrics) {
                        DigitKey('4', Modifier.weight(1f), metrics, onAction)
                        DigitKey('5', Modifier.weight(1f), metrics, onAction)
                        DigitKey('6', Modifier.weight(1f), metrics, onAction)
                    }
                    KeyRow(metrics) {
                        DigitKey('1', Modifier.weight(1f), metrics, onAction)
                        DigitKey('2', Modifier.weight(1f), metrics, onAction)
                        DigitKey('3', Modifier.weight(1f), metrics, onAction)
                    }
                }
                Column(
                    modifier = Modifier.width(metrics.dp(146f)).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(metrics.gap)
                ) {
                    DigitKey('.', Modifier.fillMaxWidth().weight(1f), metrics, onAction)
                    DigitKey('0', Modifier.fillMaxWidth().weight(2f), metrics, onAction)
                }
            }
        }

        Spacer(Modifier.width(metrics.dp(14f)))

        Rail(metrics, width = metrics.dp(140f)) {
            OperatorKey("÷", Operator.DIVIDE, armed, Modifier.fillMaxWidth().weight(1f), metrics, onAction, "Divide")
            OperatorKey("×", Operator.MULTIPLY, armed, Modifier.fillMaxWidth().weight(1f), metrics, onAction, "Multiply")
            OperatorKey("−", Operator.SUBTRACT, armed, Modifier.fillMaxWidth().weight(1f), metrics, onAction, "Subtract")
            OperatorKey("+", Operator.ADD, armed, Modifier.fillMaxWidth().weight(1f), metrics, onAction, "Add")
            Key(
                KeyStyle.Equals,
                metrics,
                Modifier.fillMaxWidth().weight(1f),
                description = "Equals",
                onClick = { onAction(CalcAction.Equals) }
            ) {
                KeyText("=", EqualsGlyph, FontWeight.Medium, palette.accentInk)
            }
        }
    }
}

/** One rail: a rounded container down an edge with its keys stacked inside. */
@Composable
private fun Rail(metrics: Metrics, width: Dp, content: @Composable () -> Unit) {
    val palette = LocalCalcPalette.current
    val shape = RoundedCornerShape(metrics.corner + 6.dp)
    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clip(shape)
            .background(palette.display)
            .border(1.dp, palette.inkFaint.copy(alpha = 0.22f), shape)
            .padding(metrics.dp(8f)),
        verticalArrangement = Arrangement.spacedBy(metrics.gap)
    ) {
        content()
    }
}

/**
 * The menu key, in the rail where the theme key used to be.
 *
 * A phone on its side has no header row, so the menu lives in the rail with the other
 * once-in-a-while keys. Same glyph as the header button, so it is the same idea in
 * both layouts.
 */
@Composable
private fun MenuKey(metrics: Metrics, modifier: Modifier, palette: CalcPalette, onOpenMenu: () -> Unit) {
    Key(
        style = KeyStyle.Util,
        metrics = metrics,
        modifier = modifier,
        description = "Menu: themes, sound, full screen, about",
        // Opening a menu is not arithmetic: it gets no key click.
        clickSound = false,
        onClick = onOpenMenu
    ) {
        // Both parts are a share of the key they sit in, like every other glyph, so the
        // column cannot grow out of a short key: at fontScale 2.0 the word used to be
        // pushed through the bottom edge of the rail's last key.
        val side = LocalKeySide.current
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MenuButton(
                ink = palette.utilInk,
                onClick = onOpenMenu,
                modifier = Modifier.size(side * 0.42f)
            )
            Spacer(Modifier.height(side * 0.06f))
            Text(
                text = "MENU",
                color = palette.inkDim,
                // dp, not sp: this label lives inside a key whose height is fixed, and
                // at 2.0 the word grew out of the bottom of it. The line height has to be
                // said out loud too - left to the text style it is in sp and doubles with
                // the setting, which pushes the word out of the key even when the glyphs
                // themselves have stopped growing.
                fontSize = with(LocalDensity.current) { (side * 0.14f).toSp() },
                lineHeight = with(LocalDensity.current) { (side * 0.14f).toSp() },
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.1.em,
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D0F13, widthDp = 400, heightDp = 800)
@Composable
private fun CalcScreenPreview() {
    PocketCalcTheme(CalcTheme.AMBER) {
        CalcScreen(state = CalcState(), theme = CalcTheme.AMBER, onAction = {}, onOpenMenu = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2EFE8, widthDp = 400, heightDp = 800)
@Composable
private fun CalcScreenPaperPreview() {
    PocketCalcTheme(CalcTheme.PAPER) {
        CalcScreen(state = CalcState(), theme = CalcTheme.PAPER, onAction = {}, onOpenMenu = {})
    }
}

/** A ten inch tablet, portrait. The keys grow, the display does not. */
@Preview(showBackground = true, backgroundColor = 0xFF0D0F13, widthDp = 800, heightDp = 1280)
@Composable
private fun CalcScreenTabletPreview() {
    PocketCalcTheme(CalcTheme.OCEAN) {
        CalcScreen(state = CalcState(), theme = CalcTheme.OCEAN, onAction = {}, onOpenMenu = {})
    }
}

/**
 * Whether the camera sits in the middle of the top edge.
 *
 * A centred notch is over the gap between the title and the button, so the page can
 * start at the very top and use that height for the display. A camera in a corner would
 * be over the title, and then the cutout is padding rather than space.
 */
private fun notchIsCentred(view: android.view.View): Boolean {
    val cutout = androidx.core.view.ViewCompat.getRootWindowInsets(view)?.displayCutout
        ?: return true
    val top = cutout.boundingRects.filter { it.top <= 0 && it.height() > 0 }
    if (top.isEmpty()) return true
    val width = view.width.takeIf { it > 0 } ?: return true
    return top.all { rect -> rect.centerX() in (width * 0.2f).toInt()..(width * 0.8f).toInt() }
}

/**
 * The atoms.
 *
 * Anton asked for the first number to leave the lower line the way a thing breaks up
 * and teleports: "crushes to atoms (smallest pixels)" and reappears on the upper line.
 * So each dot starts on the number, is crushed to a single pixel as it crosses the gap
 * between the two lines, and comes back to full size as the expression's first operand.
 *
 * Thirty dots, one Canvas, no allocation per frame and no work on the key path: the two
 * lines are laid out and drawn at their final place from the first frame, and this is
 * painted over them. A finger typing faster than the animation only ever changes the
 * text underneath it - it never waits for a frame of this.
 */
private const val AtomMillis = 420

/** How big a dot is at the ends of its flight, in pixels. */
private const val AtomSize = 7f

/**
 * How much of the flight the top-to-bottom wipe takes.
 *
 * The number is eaten line by line from the top; by this share of the way through, the
 * bottom line of it has left. The pixels then spend the rest of the flight landing.
 */
private const val AtomWipeShare = 0.55f

/**
 * Whether the phone is willing to show an animation.
 *
 * The system's animator scale is 0 when animations are switched off, in the developer
 * options or by an accessibility setting. The effect is decoration, so it is the first
 * thing that should go rather than the last: with animations off, the expression simply
 * appears, which is what the calculator did before this existed.
 */
@Composable
private fun rememberAnimationsAllowed(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}

/**
 * One particle: the pixel it starts as, the pixel it lands as, and its colour.
 *
 * The coordinates are inside the box each line was drawn in, so the flight is worked out
 * once and only shifted into place when it is painted.
 */
internal class Particle(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val color: Color,
    val delay: Float
)

/** A whole flight: the particles and how big each dot is drawn. */
internal class Flight(val particles: List<Particle>, val dot: Float)

/**
 * The number's own pixels, and the operand's own pixels, read out of two bitmaps.
 *
 * This is the part no particle library does: the same glyphs that are on the screen are
 * rasterised, sampled on a grid, and each sample becomes a particle with the colour it
 * had. The dots that leave the lower line are literally the number, and the dots that
 * arrive are literally the first operand of the expression.
 *
 * It runs once per flight, off the key path, on two bitmaps the size of a line of text.
 */
internal fun buildFlight(
    from: String,
    fromWidthPx: Float,
    fromHeightPx: Float,
    fromSizePx: Float,
    to: String,
    toWidthPx: Float,
    toHeightPx: Float,
    toSizePx: Float,
    mono: Boolean,
    ink: Color
): Flight {
    val sources = sampleText(from, fromWidthPx, fromHeightPx, fromSizePx, mono, rightAligned = true, ink = ink)
    val targets = sampleText(to, toWidthPx, toHeightPx, toSizePx, mono, rightAligned = false, ink = ink)
    val sourcePixels = sources.pixels
    val targetPixels = targets.pixels
    if (sourcePixels.isEmpty() || targetPixels.isEmpty()) return Flight(emptyList(), AtomSize)
    val random = Random(20270101)
    val particles = sourcePixels.mapIndexed { index, pixel ->
        // Both lists are read row by row, so pairing by position keeps the top of the
        // number going to the top of the operand and the bottom to the bottom.
        val target = targetPixels[(index * targetPixels.size) / sourcePixels.size]
        Particle(
            fromX = pixel.x,
            fromY = pixel.y,
            toX = target.x,
            toY = target.y,
            color = ink,
            delay = (
                AtomWipeShare * (pixel.y / fromHeightPx.coerceAtLeast(1f)) +
                    random.nextFloat() * 0.02f
                ).coerceIn(0f, 0.85f)
        )
    }
    // Almost the whole grid cell: the blocks have to touch, or the number reads as
    // dust instead of as a pixelated number.
    return Flight(particles, dot = (sources.stepFactor * 0.9f).coerceIn(2f, 14f))
}

/** One opaque pixel of a rendered line, in the bitmap's own coordinates. */
private class SampledPixel(val x: Float, val y: Float)

/** The samples of one line, and how far apart they were taken. */
private class Samples(val pixels: List<SampledPixel>, val stepFactor: Float)

/**
 * Draws [text] into a small bitmap and returns the opaque pixels it found.
 *
 * About five hundred samples per line: enough for the shape of a digit to read at phone
 * size, few enough that the whole flight is five hundred rectangles a frame.
 */
private fun sampleText(
    text: String,
    widthPx: Float,
    heightPx: Float,
    sizePx: Float,
    mono: Boolean,
    rightAligned: Boolean,
    ink: Color
): Samples {
    if (text.isEmpty() || widthPx < 1f || heightPx < 1f || sizePx < 1f) return Samples(emptyList(), 1f)
    val w = widthPx.toInt().coerceIn(1, 2000)
    val h = heightPx.toInt().coerceIn(1, 400)
    val step = ceil(sqrt(w.toFloat() * h / 700f)).toInt().coerceAtLeast(3)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    return try {
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = sizePx
            typeface = if (mono) Typeface.MONOSPACE else Typeface.DEFAULT
            textAlign = if (rightAligned) android.graphics.Paint.Align.RIGHT else android.graphics.Paint.Align.LEFT
        }
        val baseline = h / 2f - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(text, if (rightAligned) w.toFloat() else 0f, baseline, paint)
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val found = ArrayList<SampledPixel>(640)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val alpha = (pixels[y * w + x] ushr 24) and 0xFF
                if (alpha > 120) found += SampledPixel(x.toFloat(), y.toFloat())
                x += step
            }
            y += step
        }
        Samples(found, step.toFloat())
    } catch (error: Throwable) {
        // A device that will not give us a bitmap is a device without the effect, not a
        // device without a calculator.
        Samples(emptyList(), 1f)
    } finally {
        bitmap.recycle()
    }
}

/**
 * Paints the flight at [progress], from the lower line's box to the operand's box.
 *
 * Each dot is crushed to a single pixel as it crosses the gap and comes back to its own
 * size as it lands, which is what reads as the number breaking up and reforming.
 */
internal fun DrawScope.drawFlight(
    progress: Float,
    flight: Flight,
    from: Rect,
    to: Rect,
    /** The theme's accent: what a block is charged with on the way across. */
    charge: Color,
    /** The colour of the line it is joining: what it settles into on landing. */
    settled: Color
) {
    if (progress <= 0f || progress >= 1f) return
    val half = flight.dot / 2f
    for (particle in flight.particles) {
        val startX = from.left + particle.fromX
        val startY = from.top + particle.fromY
        if (progress < particle.delay) {
            // The wipe has not reached this block yet: it is still the number, but the
            // number as a mosaic - squares the size of the sample grid, touching, so the
            // digit reads as a pixelated digit for a beat before it leaves.
            drawRect(
                color = particle.color,
                topLeft = Offset(startX - half, startY - half),
                size = Size(flight.dot, flight.dot)
            )
            continue
        }
        val local = ((progress - particle.delay) / (1f - particle.delay)).coerceIn(0f, 1f)
        val eased = local * local * (3f - 2f * local)
        val endX = to.left + particle.toX
        val endY = to.top + particle.toY
        val x = startX + (endX - startX) * eased
        val y = startY + (endY - startY) * eased
        val crush = Math.pow(abs(1f - 2f * local).toDouble(), 0.5).toFloat()
        val size = (flight.dot * (0.22f + 0.78f * crush)).coerceAtLeast(1.5f)
        // The colour runs with the block: the number's own ink leaves, the theme's accent
        // is what it is charged with in the middle, and it settles into the faint ink of
        // the line it joins. One accent, not a rainbow: the display is one ink on one
        // background, and a hue cycle would look like a different app.
        val colour = if (local < 0.5f) {
            lerp(particle.color, charge, local * 2f)
        } else {
            lerp(charge, settled, (local - 0.5f) * 2f)
        }
        drawRect(
            color = colour.copy(alpha = 0.95f),
            topLeft = Offset(x - size / 2f, y - size / 2f),
            size = Size(size, size)
        )
    }
}

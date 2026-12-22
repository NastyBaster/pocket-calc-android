package com.nastybaster.pocketcalc.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.nastybaster.pocketcalc.KeyFeedback
import com.nastybaster.pocketcalc.SoundMode
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.nastybaster.pocketcalc.CalcAction
import com.nastybaster.pocketcalc.CalcState
import com.nastybaster.pocketcalc.Display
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
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    soundMode: SoundMode = SoundMode.SOUND,
    onCycleSound: () -> Unit = {}
) {
    val palette = theme.palette
    val armed = Display.armedOperator(state)
    Box(
        modifier = modifier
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
            // Keep the keys clear of the status bar, the notch and the gesture bar.
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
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
                    soundMode = soundMode,
                    onCycleSound = onCycleSound,
                    state = state,
                    metrics = Metrics.of(minOf(maxWidth.value / 800f, maxHeight.value / 400f)),
                    outer = outer,
                    onAction = onAction,
                    onCycleTheme = onCycleTheme
                )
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
            val roomForKeys = maxHeight >= 500.dp
            // A tablet does not need a taller display, it needs a bigger keypad:
            // the panel keeps a smaller share of a big screen and stops growing
            // earlier, so the empty space above the number does not grow with it.
            val displayHeight = if (wide) {
                (maxHeight * 0.19f).coerceIn(120.dp, 260.dp)
            } else {
                (maxHeight * DisplayShare).coerceIn(120.dp, 300.dp)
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
                val displayModifier = if (roomForKeys) {
                    Modifier.fillMaxWidth().height(displayHeight)
                } else {
                    Modifier.fillMaxWidth().weight(0.72f)
                }
                val keypadModifier = if (roomForKeys) {
                    Modifier.fillMaxWidth().weight(1f)
                } else {
                    Modifier.fillMaxWidth().weight(1.9f)
                }

                Header(palette, metrics, onCycleTheme, soundMode, onCycleSound)

                DisplayPanel(state = state, metrics = metrics, modifier = displayModifier)

                Spacer(Modifier.height(metrics.gap + 2.dp))

                Keypad(
                    armed = armed,
                    metrics = metrics,
                    onAction = onAction,
                    modifier = keypadModifier
                )
            }
        }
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
 * The top line: the app's name, and the theme button on the right.
 *
 * The theme button is the only control up here. One tap moves to the next
 * theme; the choice is saved, so the app opens in it next time.
 */
@Composable
internal fun Header(
    palette: CalcPalette,
    metrics: Metrics,
    onCycleTheme: () -> Unit,
    soundMode: SoundMode = SoundMode.SOUND,
    onCycleSound: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "POCKET CALCULATOR",
            color = palette.inkDim,
            fontSize = metrics.sp(12f),
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.09.em,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        SoundButton(palette, soundMode, onCycleSound)
        PrivacyButton(palette)
        ThemeButton(palette, metrics, onCycleTheme)
    }
}

/** A small pill: the theme's own colour as a dot, then its name. Tap to change. */
@Composable
internal fun ThemeButton(palette: CalcPalette, metrics: Metrics, onCycleTheme: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "themeButtonScale"
    )

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(palette.util)
            .border(1.dp, palette.displayEdge, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onCycleTheme
            )
            .semantics { contentDescription = "Theme: ${palette.name}. Tap to change." }
            .padding(
                start = metrics.dp(9f),
                end = metrics.dp(12f),
                top = metrics.dp(7f),
                bottom = metrics.dp(7f)
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The dot, with a soft halo around it, exactly like the web version's.
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(metrics.dp(12f))) {
            Box(Modifier.size(metrics.dp(12f)).background(palette.accentGlow, CircleShape))
            Box(Modifier.size(metrics.dp(6f)).background(palette.accent, CircleShape))
        }
        Spacer(Modifier.size(metrics.dp(6f)))
        Text(
            text = palette.name.uppercase(),
            color = palette.inkDim,
            fontSize = metrics.sp(10.5f),
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.12.em,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun DisplayPanel(state: CalcState, metrics: Metrics, modifier: Modifier = Modifier) {
    val palette = LocalCalcPalette.current
    val value = Display.value(state)
    val expression = Display.expression(state)
    val isError = state.error != null
    val shape = RoundedCornerShape(metrics.displayCorner)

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
        Text(
            text = expression.ifEmpty { " " },
            color = palette.inkFaint,
            fontFamily = palette.font,
            fontSize = metrics.sp(14.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = metrics.dp(18f))
        )
        Text(
            text = value,
            color = if (isError) palette.danger else palette.ink,
            fontFamily = palette.font,
            fontSize = if (isError) metrics.sp(23.2f) else valueSize(value.length, metrics),
            fontWeight = if (isError) FontWeight.Normal else FontWeight.Light,
            letterSpacing = if (isError) 0.em else (-0.02).em,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = metrics.dp(6f))
        )
    }
}

/** The big number shrinks as it gets longer, so it never runs off the screen. */
internal fun valueSize(length: Int, metrics: Metrics): TextUnit = metrics.sp(
    when {
        length > 20 -> 30f
        length > 16 -> 36f
        length > 12 -> 44f
        length > 9 -> 54f
        else -> 66f
    }
)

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
                description = "Delete last digit",
                onClick = { onAction(CalcAction.Backspace) }
            ) {
                Icon(
                    imageVector = BackspaceIcon,
                    contentDescription = "Delete last digit",
                    tint = LocalCalcPalette.current.utilInk,
                    modifier = Modifier.size(metrics.dp(24f))
                )
            }
            Key(
                KeyStyle.Equals,
                metrics,
                Modifier.weight(1f),
                description = "Equals",
                onClick = { onAction(CalcAction.Equals) }
            ) {
                KeyText("=", metrics.sp(24f), FontWeight.Medium, LocalCalcPalette.current.accentInk)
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
        KeyText(digit.toString(), metrics.sp(22f), FontWeight.Normal, LocalCalcPalette.current.keyInk)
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
        KeyText(label, metrics.sp(18f), FontWeight.Medium, LocalCalcPalette.current.utilInk)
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
            metrics.sp(24f),
            FontWeight.Normal,
            if (isArmed) palette.accentInk else palette.accent
        )
    }
}

@Composable
internal fun KeyText(text: String, size: TextUnit, weight: FontWeight, color: Color) {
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
 * One key. The shape, colours and press animation are the same for all of them;
 * the style decides the colours and the caller decides what goes inside.
 *
 * The key has no fixed size: the row it sits in gives it a width and a height,
 * so the pad stretches to fill whatever space the device has.
 */
@Composable
internal fun Key(
    style: KeyStyle,
    metrics: Metrics,
    modifier: Modifier = Modifier,
    armed: Boolean = false,
    description: String? = null,
    clickSound: Boolean = true,
    onClick: () -> Unit,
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

    Box(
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
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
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
    onCycleTheme: () -> Unit,
    soundMode: SoundMode,
    onCycleSound: () -> Unit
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
                description = "Delete last digit",
                onClick = { onAction(CalcAction.Backspace) }
            ) {
                Icon(
                    imageVector = BackspaceIcon,
                    contentDescription = "Delete last digit",
                    tint = palette.utilInk,
                    modifier = Modifier.size(metrics.dp(24f))
                )
            }
            ThemeKey(metrics, Modifier.fillMaxWidth().weight(1f), palette, onCycleTheme)
        }

        Spacer(Modifier.width(metrics.dp(14f)))

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Box(modifier = Modifier.fillMaxWidth().height(metrics.dp(138f))) {
                DisplayPanel(
                    state = state,
                    metrics = metrics,
                    modifier = Modifier.fillMaxSize()
                )
                Row(modifier = Modifier.align(Alignment.TopStart)) {
                    PrivacyButton(palette)
                    SoundButton(palette, soundMode, onCycleSound)
                }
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
                KeyText("=", metrics.sp(24f), FontWeight.Medium, palette.accentInk)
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
 * The theme key: the theme's own dot, and its name underneath, so it reads as
 * the theme button it is. Tap it and the colours change at once; the launcher
 * icon follows when the app is left, exactly as it does in portrait.
 */
@Composable
private fun ThemeKey(metrics: Metrics, modifier: Modifier, palette: CalcPalette, onCycleTheme: () -> Unit) {
    Key(
        style = KeyStyle.Util,
        metrics = metrics,
        modifier = modifier,
        description = "Theme: ${palette.name}. Tap to change.",
        // Changing the theme is not arithmetic: it gets no key click.
        clickSound = false,
        onClick = onCycleTheme
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(metrics.dp(12f))) {
                Box(Modifier.size(metrics.dp(12f)).background(palette.accentGlow, CircleShape))
                Box(Modifier.size(metrics.dp(6f)).background(palette.accent, CircleShape))
            }
            Spacer(Modifier.height(metrics.dp(5f)))
            Text(
                text = palette.name.uppercase(),
                color = palette.inkDim,
                fontSize = metrics.sp(8.5f),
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
        CalcScreen(state = CalcState(), theme = CalcTheme.AMBER, onAction = {}, onCycleTheme = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2EFE8, widthDp = 400, heightDp = 800)
@Composable
private fun CalcScreenPaperPreview() {
    PocketCalcTheme(CalcTheme.PAPER) {
        CalcScreen(state = CalcState(), theme = CalcTheme.PAPER, onAction = {}, onCycleTheme = {})
    }
}

/** A ten inch tablet, portrait. The keys grow, the display does not. */
@Preview(showBackground = true, backgroundColor = 0xFF0D0F13, widthDp = 800, heightDp = 1280)
@Composable
private fun CalcScreenTabletPreview() {
    PocketCalcTheme(CalcTheme.OCEAN) {
        CalcScreen(state = CalcState(), theme = CalcTheme.OCEAN, onAction = {}, onCycleTheme = {})
    }
}

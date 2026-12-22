package com.nastybaster.pocketcalc.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    headerTop: androidx.compose.ui.unit.Dp = 24.dp,
    contentPadding: androidx.compose.ui.unit.Dp = 26.dp,
    /**
     * The height of the navigation bar, which the page's content keeps clear of.
     *
     * The page's background still covers the whole window - the menu is one surface,
     * and a strip of calculator under it at the bottom looked like a mistake - but
     * nothing the page says may sit in the band the navigation buttons live in. On
     * the device the last row ran under those buttons: the button's text showed the
     * navigation glyphs through it, and the version label sat inside the bar.
     */
    bottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    initialTimeMs: Int = 0
) {
    val context = LocalContext.current
    val view = LocalView.current
    val privacyUrl = stringResource(R.string.privacy_url)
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
        // On a tall window the sections are spread over the whole height, because a
        // page with four rows at the top and a band of nothing underneath looks
        // unfinished. On a short window - a phone on its side - the same page scrolls
        // instead, and the gaps become ordinary ones.
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val tall = maxHeight >= 560.dp
            val gaps = tall
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (tall) Modifier else Modifier.verticalScroll(rememberScrollState()))
                    .padding(horizontal = contentPadding)
                    .padding(bottom = bottomInset)
            ) {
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
                    Image(
                        painter = painterResource(R.drawable.splash_hold),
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
                        modifier = Modifier.height(56.dp)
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
                        morph = (tMs / 180f).coerceIn(0f, 1f),
                        onClick = { closing = true }
                    )
                }
            }

            PageGap(weight = 0.5f, tall = gaps)

            SectionLabel("THEME", alpha)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for ((index, option) in CalcTheme.entries.withIndex()) {
                    GlitchRow(index = index + 1, tMs = tMs, modifier = Modifier.weight(1f)) {
                        ThemeSwatch(
                            theme = option,
                            selected = option == theme,
                            alpha = alpha,
                            modifier = Modifier.fillMaxWidth()
                        ) { onPickTheme(option) }
                    }
                }
            }

            PageGap(weight = 0.4f, tall = gaps)

            SectionLabel("SOUND", alpha)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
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
                            onLongPress = {
                                Toast.makeText(
                                    context,
                                    KeyFeedback.pressReport(view, context, option),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    }
                }
            }

            PageGap(weight = 0.4f, tall = gaps)

            SectionLabel("SCREEN", alpha)
            GlitchRow(index = 11, tMs = tMs) {
                FullScreenRow(fullScreen, alpha, onToggleFullScreen)
            }

            PageGap(weight = 0.6f, tall = gaps)

            SectionLabel("ABOUT", alpha)
            GlitchRow(index = 12, tMs = tMs) {
                Column {
                    Text(
                        text = "Collects nothing, asks the phone for vibration only, and " +
                            "works offline. The privacy policy is one page and says the " +
                            "same thing in more words.",
                        color = m.dim.copy(alpha = alpha),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Open the privacy policy",
                            color = m.ink.copy(alpha = alpha),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, m.line(0.18f), RoundedCornerShape(10.dp))
                                .pointerInput(privacyUrl) {
                                    detectTapGestures {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl))
                                            )
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "v${versionName(context)}",
                            color = m.dim.copy(alpha = alpha),
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            }
        }
    }
    }
}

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
            .pointerInput(theme) { detectTapGestures { onPick() } }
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
            text = theme.name.lowercase().replaceFirstChar { it.uppercase() },
            color = (if (selected) m.ink else m.dim).copy(alpha = alpha),
            fontSize = 11.sp,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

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
            .pointerInput(mode) {
                detectTapGestures(onTap = { onPick() }, onLongPress = { onLongPress() })
            }
            .semantics { contentDescription = "Sound ${mode.label}" }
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
private fun FullScreenRow(on: Boolean, alpha: Float, onToggle: () -> Unit) {
    val m = LocalMenuInk.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(m.wash(0.05f))
            .pointerInput(on) { detectTapGestures { onToggle() } }
            .semantics { contentDescription = "Full screen, ${if (on) "on" else "off"}" }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FullScreenGlyph(ink = m.ink.copy(alpha = alpha), modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(text = "Full screen", color = m.ink.copy(alpha = alpha), fontSize = 15.sp)
            Text(
                text = "Hides the status bar. The navigation buttons stay.",
                color = m.dim.copy(alpha = alpha),
                fontSize = 11.sp
            )
        }
        Switch(on = on, alpha = alpha)
    }
}

/**
 * A gap that spreads the page on a tall window and is an ordinary gap on a short one.
 *
 * Weights inside a scrolling column are not allowed - the height would be infinite -
 * so the two cases cannot share one modifier.
 */
@Composable
private fun ColumnScope.PageGap(weight: Float, tall: Boolean) {
    if (tall) {
        Spacer(Modifier.weight(weight))
    } else {
        Spacer(Modifier.height((24 * weight).dp))
    }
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

@Composable
private fun Switch(on: Boolean, alpha: Float) {
    val m = LocalMenuInk.current
    Canvas(Modifier.size(width = 38.dp, height = 22.dp)) {
        val r = size.height / 2f
        drawRoundRect(
            color = if (on) m.accent.copy(alpha = alpha) else m.line(0.16f * alpha),
            cornerRadius = CornerRadius(r)
        )
        val knob = r * 0.78f
        drawCircle(
            color = if (on) m.accentInk else m.line(0.75f * alpha),
            radius = knob,
            center = Offset(if (on) size.width - r else r, r)
        )
    }
}

@Composable
private fun CloseButton(alpha: Float, onClick: () -> Unit) {
    val ink = LocalMenuInk.current.ink.copy(alpha = alpha)
    Canvas(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .pointerInput(Unit) { detectTapGestures { onClick() } }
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


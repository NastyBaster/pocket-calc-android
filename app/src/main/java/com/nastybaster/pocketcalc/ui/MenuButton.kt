package com.nastybaster.pocketcalc.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The two candidates for the menu button's mark. */
internal enum class MenuGlyphKind { SKIP, TEAR }

/**
 * The one button the header keeps.
 *
 * Two candidates, because he asked for a button that is not the usual three lines and
 * the choice is his:
 *
 *  - [MenuGlyphKind.SKIP]: three bars, each carrying the pen-skip break the RSN letters
 *    have, in a different place on each bar. A menu at a glance, his mark on a second
 *    look.
 *  - [MenuGlyphKind.TEAR]: three bars that tear briefly every few seconds, in the same
 *    language as the splash. At rest it is a plain menu; once every three seconds it
 *    comes apart for a moment and settles again.
 */
@Composable
internal fun MenuButton(
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: MenuGlyphKind = MenuGlyphKind.SKIP,
    /** Forces the tear, for a render. Null lets the glyph animate itself. */
    tearPhase: Float? = null
) {
    val phase = tearPhase ?: rememberTearPhase(enabled = glyph == MenuGlyphKind.TEAR)
    Canvas(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .semantics { contentDescription = "Menu: themes, sound, full screen, about" }
    ) {
        when (glyph) {
            MenuGlyphKind.SKIP -> skipBars(ink)
            MenuGlyphKind.TEAR -> tearBars(ink, phase)
        }
    }
}

/**
 * A short tear every three seconds, the rest of the time nothing.
 *
 * 0 at rest, up to 1 for about 200 ms, back to 0: the same shape as the splash's
 * glitch, scaled down to a 20 dp mark and slowed down so it reads as a tic rather
 * than as a flicker.
 */
@Composable
private fun rememberTearPhase(enabled: Boolean): Float {
    if (!enabled) return 0f
    val transition = rememberInfiniteTransition(label = "menuTear")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3000
                0f at 0 using LinearEasing
                0f at 2400 using LinearEasing
                1f at 2620 using LinearEasing
                0f at 2800 using LinearEasing
                0f at 3000 using LinearEasing
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "menuTearPhase"
    )
    return phase
}

/** Three bars, each broken once, the break in a different place on each. */
private fun DrawScope.skipBars(ink: Color) {
    val barHeight = size.height * 0.062f
    val gap = size.height * 0.14f
    val left = size.width * 0.22f
    val width = size.width * 0.56f
    val top = (size.height - (barHeight * 3 + gap * 2)) / 2f
    val breaks = floatArrayOf(0.38f, 0.66f, 0.52f)
    // A hairline break. The two halves are drawn with rounded ends, so the break a
    // reader sees is wider than the gap itself: keep the gap tiny or each bar reads as
    // two dashes instead of one line with a fault in it.
    val skip = width * 0.02f
    val radius = CornerRadius(barHeight / 2f)
    for (i in 0 until 3) {
        val y = top + i * (barHeight + gap)
        val breakAt = left + width * breaks[i]
        drawRoundRect(
            color = ink,
            topLeft = Offset(left, y),
            size = Size(breakAt - skip / 2f - left, barHeight),
            cornerRadius = radius
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(breakAt + skip / 2f, y),
            size = Size(left + width - (breakAt + skip / 2f), barHeight),
            cornerRadius = radius
        )
    }
}

/** The same three bars, shifted apart by [phase], with the tear line that goes with it. */
private fun DrawScope.tearBars(ink: Color, phase: Float) {
    val p = phase.coerceIn(0f, 1f)
    val barHeight = size.height * 0.062f
    val gap = size.height * 0.14f
    val left = size.width * 0.22f
    val width = size.width * 0.56f
    val top = (size.height - (barHeight * 3 + gap * 2)) / 2f
    val shifts = floatArrayOf(-1f, 0.7f, 1f)
    for (i in 0 until 3) {
        val dx = shifts[i] * size.width * 0.13f * p
        drawRoundRect(
            color = ink,
            topLeft = Offset(left + dx, top + i * (barHeight + gap)),
            size = Size(width, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f)
        )
    }
    if (p > 0.01f) {
        drawRect(
            color = Color.White.copy(alpha = 0.5f * p),
            topLeft = Offset(left, size.height * (0.34f + 0.12f * p)),
            size = Size(width, 1.5f)
        )
    }
}

/**
 * The one control, in its two states: the pen-skip bars, and the pen-skip close.
 *
 * [morph] is 0 for the bars and 1 for the close mark. In between the bars draw
 * themselves in towards the centre and fade while the two diagonals of the close mark
 * grow out from the centre, so the change reads as one shape becoming another rather
 * than as two icons swapping places.
 */
@Composable
internal fun MenuMorphButton(
    ink: Color,
    morph: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m = morph.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .semantics { contentDescription = "Close the menu" }
    ) {
        if (m < 1f) {
            scale(1f - 0.25f * m, pivot = center) {
                skipBars(ink.copy(alpha = 1f - m))
            }
        }
        if (m > 0f) {
            scale(0.7f + 0.3f * m, pivot = center) {
                skipClose(ink.copy(alpha = m))
            }
        }
    }
}

/** The close mark in the same language: two diagonals, each with the pen skip in it. */
private fun DrawScope.skipClose(ink: Color) {
    val barHeight = size.height * 0.062f
    val inset = size.width * 0.30f
    val skip = size.width * 0.05f
    val radius = CornerRadius(barHeight / 2f)
    rotate(45f, pivot = center) {
        drawSkippedBar(ink, inset, size.height * 0.5f - barHeight / 2f, size.width - inset * 2f, barHeight, skip, radius)
    }
    rotate(-45f, pivot = center) {
        drawSkippedBar(ink, inset, size.height * 0.5f - barHeight / 2f, size.width - inset * 2f, barHeight, skip, radius)
    }
}

/** One bar with the pen skip in the middle of it. */
private fun DrawScope.drawSkippedBar(
    ink: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    skip: Float,
    radius: CornerRadius
) {
    val mid = left + width / 2f
    drawRoundRect(
        color = ink,
        topLeft = Offset(left, top),
        size = Size(mid - skip / 2f - left, height),
        cornerRadius = radius
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(mid + skip / 2f, top),
        size = Size(left + width - (mid + skip / 2f), height),
        cornerRadius = radius
    )
}

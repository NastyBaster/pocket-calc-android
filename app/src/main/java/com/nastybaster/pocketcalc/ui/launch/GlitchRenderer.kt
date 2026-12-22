package com.nastybaster.pocketcalc.ui.launch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import com.nastybaster.pocketcalc.R
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * One frame of the launch animation, drawn from a time in milliseconds.
 *
 * The animation is the glitch the user picked from the four the designer made:
 * the mark is cut into horizontal slices, each slice slides sideways, the three
 * colour channels come apart, and all of it decays to nothing by the time the
 * mark has to be readable. Grain sits over the whole frame and dies away with
 * it.
 *
 * Nothing here reads a clock. [draw] is a pure function of its arguments, which
 * is what lets the preview tests render frame 0, 7 and 14 of the real drawing
 * code instead of a mock-up of it.
 *
 * The drawing is done from two bitmaps and no vectors, because a vector path
 * this complex drawn sixteen times per frame, sixty times a second, is work a
 * launch screen should not be doing on the way in. The mark is rasterised once,
 * at more pixels than any phone or tablet will ask for, and the grain is one
 * small tile drawn repeatedly.
 */
class GlitchRenderer(context: Context) {

    private val mark: ImageBitmap = rasteriseMark(context)
    private val grain: ImageBitmap = grainTile()

    /** One source of randomness for the whole frame layout, seeded, so every launch looks the same. */
    private val random = Random(SEED)

    /** A fixed, repeatable arrangement of slices, so every launch looks the same. */
    private val sliceShift = FloatArray(SLICES) { random.nextFloat() * 2f - 1f }
    private val sliceBias = FloatArray(SLICES) { 0.55f + random.nextFloat() * 0.9f }
    private val tearRows = FloatArray(TEARS) { random.nextFloat() }
    private val tearAlphas = FloatArray(TEARS) { 0.15f + random.nextFloat() * 0.5f }

    /**
     * Draw the frame at [tMs] into [scope].
     *
     * [tMs] runs from 0 to [DURATION_MS]. After [SETTLE_MS] the mark is whole and
     * stays whole: the last third of the animation is the hold, which is what
     * makes it land instead of just stopping.
     */
    fun draw(scope: DrawScope, tMs: Int) {
        val t = tMs.coerceIn(0, DURATION_MS).toFloat()
        val w = scope.size.width
        val h = scope.size.height

        scope.drawRect(Color(Background), size = scope.size)

        // 1 at the first frame, 0 by SETTLE_MS, squared so it lets go quickly at
        // the end rather than creeping.
        val decay = (1f - (t / SETTLE_MS).coerceIn(0f, 1f)).let { it * it }

        val markW = min(w, h) * MARK_SHARE
        val markH = markW * MARK_ASPECT
        val left = (w - markW) / 2f
        val top = (h - markH) / 2f

        val split = markW * SPLIT_SHARE * decay
        val slide = markW * SLIDE_SHARE * decay

        // The mark, one horizontal slice at a time. Each slice moves by its own
        // amount, so the cut edges land on different columns and the word looks
        // torn rather than skewed.
        for (i in 0 until SLICES) {
            val sliceTop = h * i / SLICES
            val sliceBottom = h * (i + 1) / SLICES
            val dx = sliceShift[i] * slide * sliceBias[i]
            scope.clipRect(top = sliceTop, bottom = sliceBottom, right = w) {
                scope.translate(dx, 0f) {
                    drawChannels(left, top, markW, markH, split)
                }
            }
        }

        // The tear lines: the bright hairline rows that make a digital fault look
        // like a fault rather than a wobble. They go first, with the glitch.
        if (decay > 0f) {
            for (i in 0 until TEARS) {
                val y = h * tearRows[i]
                scope.drawRect(
                    color = Color.White.copy(alpha = tearAlphas[i] * decay),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, y),
                    size = androidx.compose.ui.geometry.Size(w, if (i % 3 == 0) 2f else 1f)
                )
            }
        }

        drawGrain(scope, w, h, t)
    }

    /** The mark three times over, once per colour channel, added together. */
    private fun DrawScope.drawChannels(left: Float, top: Float, w: Float, h: Float, split: Float) {
        val dst = IntOffset(left.roundToInt(), top.roundToInt())
        val size = IntSize(w.roundToInt(), h.roundToInt())
        for (i in 0 until 3) {
            val channel = when (i) {
                0 -> Color.Red
                1 -> Color.Green
                else -> Color.Blue
            }
            val dx = when (i) {
                0 -> -split
                2 -> split
                else -> 0f
            }
            translate(dx, 0f) {
                drawImage(
                    image = mark,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(mark.width, mark.height),
                    dstOffset = dst,
                    dstSize = size,
                    colorFilter = ColorFilter.tint(channel, BlendMode.SrcIn),
                    blendMode = BlendMode.Plus,
                    filterQuality = FilterQuality.Medium
                )
            }
        }
    }

    /**
     * Grain over everything, thinning out to nothing by the last frame.
     *
     * It is one tile drawn over and over with a different offset every frame, so
     * the noise moves: a still image of noise reads as a dirty screen, moving
     * noise reads as film.
     */
    private fun drawGrain(scope: DrawScope, w: Float, h: Float, t: Float) {
        val strength = (1f - t / DURATION_MS).coerceIn(0f, 1f)
        val alpha = GRAIN_ALPHA * strength * strength
        if (alpha <= 0.001f) return

        val step = t.toInt()
        val offsetX = (randomFor(step) * GRAIN_TILE).toInt()
        val offsetY = (randomFor(step + 7) * GRAIN_TILE).toInt()
        val tile = grain.width.toFloat()

        var y = -tile + offsetY
        while (y < h) {
            var x = -tile + offsetX
            while (x < w) {
                scope.drawImage(
                    image = grain,
                    dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                    alpha = alpha,
                    blendMode = BlendMode.Plus
                )
                x += tile
            }
            y += tile
        }
    }

    /** A cheap, repeatable per-frame number, so the grain moves but never repeats. */
    private fun randomFor(frame: Int): Float {
        var x = frame * 1103515245 + 12345
        x = x xor (x shr 13)
        return ((x * 2654435761u.toInt()) and 0xFFFF) / 65536f
    }

    companion object {
        /** How long the whole thing runs. The user asked for half a second. */
        const val DURATION_MS = 500

        /** When the mark is whole. The rest of the animation is the hold. */
        const val SETTLE_MS = 330f

        /** The dark the animation was designed on. */
        val Background = 0xFF111114

        private const val SLICES = 16
        private const val TEARS = 7
        private const val SEED = 0x52534E30 // "RSN0"

        /** The mark's width as a share of the shorter side of the window. */
        private const val MARK_SHARE = 0.68f

        /** The mark is 738 by 500 units of artwork. */
        private const val MARK_ASPECT = 500f / 738f

        /** Widest colour split, as a share of the mark's width. */
        private const val SPLIT_SHARE = 0.014f

        /** Furthest a slice travels, as a share of the mark's width. */
        private const val SLIDE_SHARE = 0.075f

        private const val GRAIN_ALPHA = 0.55f
        private const val GRAIN_TILE = 384

        /** Wide enough for the mark on any phone or tablet, at 1:1 or better. */
        private const val MARK_PX = 1024

        private fun rasteriseMark(context: Context): ImageBitmap {
            val width = MARK_PX
            val height = (width * MARK_ASPECT).roundToInt()
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_rsn007) ?: return bitmap.asImageBitmap()
            drawable.setBounds(0, 0, width, height)
            drawable.draw(Canvas(bitmap))
            return bitmap.asImageBitmap()
        }

        /**
         * One square of white noise. White, not grey: it is added to the frame,
         * so the dark background lifts towards the same grey the design agent
         * rendered the animation on.
         */
        private fun grainTile(): ImageBitmap {
            val random = Random(SEED + 1)
            val count = GRAIN_TILE * GRAIN_TILE
            val pixels = IntArray(count)
            for (i in 0 until count) {
                val a = random.nextInt(0, 256)
                // Bias towards the faint end: a few bright specks, a lot of dust.
                val alpha = (a * a / 255)
                pixels[i] = (alpha shl 24) or 0x00FFFFFF
            }
            val bitmap = Bitmap.createBitmap(GRAIN_TILE, GRAIN_TILE, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, GRAIN_TILE, 0, 0, GRAIN_TILE, GRAIN_TILE)
            return bitmap.asImageBitmap()
        }
    }
}

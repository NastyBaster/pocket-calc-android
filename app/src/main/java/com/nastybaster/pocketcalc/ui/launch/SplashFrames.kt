package com.nastybaster.pocketcalc.ui.launch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nastybaster.pocketcalc.R

/**
 * The launch animation, as the thirty frames the brand pack ships.
 *
 * This is the glitch the user chose, rendered by the designer at 864 pixels (288
 * dp at xxhdpi) and 30 frames a second for one second, not a re-creation of it.
 * The frames are WebP, which is 367 KB for the lot: the same animation as video
 * would need a decoder started during a cold start, and the same animation as
 * PNGs would be several megabytes.
 *
 * Decoding is the one thing that has to be careful here. Thirty frames at 864
 * square are 2.9 MB each if they are all held, and 87 MB of garbage if each one
 * is allocated fresh, which on a cold start is a garbage collection in the middle
 * of the animation. So there is one bitmap, allocated once, and every frame is
 * decoded into it. One frame is on screen at a time and drawing finishes before
 * the next decode begins, so a single buffer is enough.
 */
class SplashFrames(private val context: Context) {

    private var buffer: Bitmap? = null
    private var loadedIndex = -1

    /** The frame at [index], or null if the platform will not decode it. */
    fun frame(index: Int): ImageBitmap? {
        val i = index.coerceIn(0, FRAMES - 1)
        if (i == loadedIndex) return buffer?.asImageBitmap()

        val bitmap = decodeInto(i)
        if (bitmap != null) {
            buffer = bitmap
            loadedIndex = i
        }
        return bitmap?.asImageBitmap()
    }

    private fun decodeInto(index: Int): Bitmap? {
        val reuse = buffer
        if (reuse != null && !reuse.isRecycled) {
            val options = BitmapFactory.Options().apply {
                inBitmap = reuse
                inMutable = true
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            runCatching { BitmapFactory.decodeResource(context.resources, RES_IDS[index], options) }
                .getOrNull()
                ?.let { return it }
        }
        // First frame, or a platform that would not decode into the buffer.
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, RES_IDS[index], options)
        }.getOrNull()
    }

    companion object {
        /** How long the animation runs. The pack is one second, and so is this. */
        const val DURATION_MS = 1000

        const val FRAMES = 30

        /**
         * The mark's width on screen, in dp, the same on every device.
         *
         * A splash mark is a brand element, not a layout: Android's own splash icon
         * is a fixed 192 dp on a phone and on a tablet alike. Sizing it as a share
         * of the window instead made it 219 dp on his phone and 446 dp on his
         * tablet, which is why the static mark and the animation looked different
         * sizes.
         */
        const val MARK_WIDTH_DP = 260f

        /**
         * Where the mark sits inside the pack's 864 px frame: 482 px wide, measured
         * from the frames themselves (alpha bounds of the settled frame, 482/864).
         * The frame is drawn at MARK_WIDTH_DP / this, so the mark inside it lands at
         * exactly MARK_WIDTH_DP.
         */
        const val MARK_IN_FRAME = 0.5579f

        /** The background the pack rendered the animation on. */
        val Background = 0xFF111114

        private val RES_IDS = intArrayOf(
            R.raw.splash_00, R.raw.splash_01, R.raw.splash_02, R.raw.splash_03,
            R.raw.splash_04, R.raw.splash_05, R.raw.splash_06, R.raw.splash_07,
            R.raw.splash_08, R.raw.splash_09, R.raw.splash_10, R.raw.splash_11,
            R.raw.splash_12, R.raw.splash_13, R.raw.splash_14, R.raw.splash_15,
            R.raw.splash_16, R.raw.splash_17, R.raw.splash_18, R.raw.splash_19,
            R.raw.splash_20, R.raw.splash_21, R.raw.splash_22, R.raw.splash_23,
            R.raw.splash_24, R.raw.splash_25, R.raw.splash_26, R.raw.splash_27,
            R.raw.splash_28, R.raw.splash_29
        )

        /** Which frame belongs at [tMs]. */
        fun frameAt(tMs: Int): Int {
            val t = tMs.coerceIn(0, DURATION_MS)
            return (t * FRAMES / DURATION_MS).coerceIn(0, FRAMES - 1)
        }
    }
}

package com.nastybaster.pocketcalc.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The delete key's icon: a keycap outline with an X inside.
 *
 * It is drawn here as a vector path instead of shipping an image, so it stays
 * sharp at any size and costs a few lines. The shape is the same SVG the web
 * version uses. The stroke colour is a placeholder; Icon() tints it.
 */
val BackspaceIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Backspace",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Keycap: flat top, pointed left side.
            moveTo(21f, 5.5f)
            lineTo(9.4f, 5.5f)
            lineTo(3f, 12f)
            lineTo(9.4f, 18.5f)
            lineTo(21f, 18.5f)
            close()
            // The X.
            moveTo(17f, 9.5f)
            lineTo(12f, 14.5f)
            moveTo(12f, 9.5f)
            lineTo(17f, 14.5f)
        }
    }.build()
}

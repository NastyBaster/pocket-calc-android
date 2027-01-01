package com.nastybaster.pocketcalc.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily

/**
 * The colours of one theme.
 *
 * Every colour the app paints comes from here, so a theme is nothing more than
 * one of these objects. Nothing else in the app knows the name of a colour.
 *
 * The first theme, [Amber], is copied one for one from the CSS variables of the
 * web version, so the phone app still looks like the web page.
 */
data class CalcPalette(
    val name: String,
    val isLight: Boolean,      // true for light themes: the system bars need dark icons
    val mono: Boolean,         // true to draw numbers and keys in a monospace font
    val paper: Color,          // the window behind everything
    val glow: Color,           // the soft light at the top of the window
    val display: Color,        // the sunken screen the numbers sit on
    val displayEdge: Color,    // its thin border
    val key: Color,            // a digit key, bottom of its gradient
    val keyHigh: Color,        // a digit key, top of its gradient
    val keyInk: Color,         // the digit itself
    val util: Color,           // AC, +/-, %, backspace, bottom
    val utilHigh: Color,       // the same, top
    val utilInk: Color,        // their labels
    val opKey: Color,          // a divide/multiply/subtract/add key, bottom
    val opKeyHigh: Color,      // the same, top
    val accent: Color,         // the theme's signature colour: operators, equals, the dot
    val accentInk: Color,      // text drawn on top of the accent colour
    val eqTop: Color,          // the equals key, top of its gradient
    val accentGlow: Color,     // the halo around the dot in the header
    val ink: Color,            // the big number
    val inkDim: Color,         // the header text and the theme button
    val inkFaint: Color,       // quiet details outside the display
    val expression: Color,     // the upper display row
    val preview: Color,        // the lower display row while calculating
    val result: Color,         // the final answer
    val danger: Color          // an error message
) {
    val armedOperatorFill: Color get() = lerp(eqTop, Color.White, 0.35f)
    val armedOperatorInk: Color get() = if (isLight) keyInk else accentInk

    /** Monospace for the matrix theme, the phone's own font for the rest. */
    val font: FontFamily get() = if (mono) FontFamily.Monospace else FontFamily.Default
}

/** Amber: the original dark palette. */
val AmberPalette = CalcPalette(
    name = "Amber",
    isLight = false,
    mono = false,
    paper = Color(0xFF0D0F13),
    glow = Color(0xFF1D2129),
    display = Color(0xFF0B0D11),
    displayEdge = Color(0x0BFFFFFF),
    key = Color(0xFF21252E),
    keyHigh = Color(0xFF2A2F3A),
    keyInk = Color(0xFFECEBE7),
    util = Color(0xFF1D222A),
    utilHigh = Color(0xFF262B35),
    utilInk = Color(0xFF8D919C),
    opKey = Color(0xFF232326),
    opKeyHigh = Color(0xFF2A2A2C),
    accent = Color(0xFFE8A75C),
    accentInk = Color(0xFF1B1305),
    eqTop = Color(0xFFF0B26B),
    accentGlow = Color(0x24E8A75C),
    ink = Color(0xFFF4F2EE),
    inkDim = Color(0xFF8D919C),
    inkFaint = Color(0xFF5D616B),
    expression = Color(0xFF9299A7),
    preview = Color(0xFFAF9774),
    result = Color(0xFFF3C88F),
    danger = Color(0xFFE2705F)
)

/** Matrix: phosphor green on near-black, in a monospace font. */
val MatrixPalette = CalcPalette(
    name = "Matrix",
    isLight = false,
    mono = true,
    paper = Color(0xFF040806),
    glow = Color(0xFF0B1A10),
    display = Color(0xFF020604),
    displayEdge = Color(0x1400FF66),
    key = Color(0xFF0C1710),
    keyHigh = Color(0xFF122119),
    keyInk = Color(0xFFB8FFCB),
    util = Color(0xFF09120C),
    utilHigh = Color(0xFF0F1E14),
    utilInk = Color(0xFF4F9C6B),
    opKey = Color(0xFF0E1B12),
    opKeyHigh = Color(0xFF132518),
    accent = Color(0xFF35E07A),
    accentInk = Color(0xFF02150A),
    eqTop = Color(0xFF5CF39A),
    accentGlow = Color(0x2635E07A),
    ink = Color(0xFFC8FFD8),
    inkDim = Color(0xFF5FA97B),
    inkFaint = Color(0xFF3C6E4F),
    expression = Color(0xFF8DA99A),
    preview = Color(0xFF7CA991),
    result = Color(0xFF7CF7A6),
    danger = Color(0xFFFF6B5E)
)

/** Grayscale: no colour at all, so the numbers are the only thing that stands out. */
val GrayscalePalette = CalcPalette(
    name = "Grayscale",
    isLight = false,
    mono = false,
    paper = Color(0xFF0C0C0D),
    glow = Color(0xFF1E1E20),
    display = Color(0xFF08080A),
    displayEdge = Color(0x0FFFFFFF),
    key = Color(0xFF212123),
    keyHigh = Color(0xFF2B2B2E),
    keyInk = Color(0xFFEDEDED),
    util = Color(0xFF1B1B1D),
    utilHigh = Color(0xFF262628),
    utilInk = Color(0xFF8F8F92),
    opKey = Color(0xFF232325),
    opKeyHigh = Color(0xFF2C2C2F),
    accent = Color(0xFFD8D8D8),
    accentInk = Color(0xFF101012),
    eqTop = Color(0xFFEFEFEF),
    accentGlow = Color(0x26D8D8D8),
    ink = Color(0xFFF5F5F5),
    inkDim = Color(0xFF9A9A9E),
    inkFaint = Color(0xFF66666A),
    expression = Color(0xFF9A9A9A),
    preview = Color(0xFFBCBCBC),
    result = Color(0xFFFFFFFF),
    danger = Color(0xFFE9E9E9)
)

/** Ocean: deep navy with a cyan accent, for people who like the shape but not the amber. */
val OceanPalette = CalcPalette(
    name = "Ocean",
    isLight = false,
    mono = false,
    paper = Color(0xFF070B14),
    glow = Color(0xFF12203A),
    display = Color(0xFF050911),
    displayEdge = Color(0x0F7FD8FF),
    key = Color(0xFF101826),
    keyHigh = Color(0xFF16202F),
    keyInk = Color(0xFFE6EEF8),
    util = Color(0xFF0C1320),
    utilHigh = Color(0xFF131E2E),
    utilInk = Color(0xFF7E90A8),
    opKey = Color(0xFF101A2A),
    opKeyHigh = Color(0xFF172538),
    accent = Color(0xFF4FC3F7),
    accentInk = Color(0xFF04121C),
    eqTop = Color(0xFF7FD9FF),
    accentGlow = Color(0x264FC3F7),
    ink = Color(0xFFEAF2FB),
    inkDim = Color(0xFF8698B0),
    inkFaint = Color(0xFF556A85),
    expression = Color(0xFF91A4BD),
    preview = Color(0xFF77A8BF),
    result = Color(0xFF7FE0FF),
    danger = Color(0xFFFF7A6B)
)

/** Paper: warm paper with charcoal ink. The one light theme in the set. */
val PaperPalette = CalcPalette(
    name = "Paper",
    isLight = true,
    mono = false,
    paper = Color(0xFFF2EFE8),
    glow = Color(0xFFFFFFFF),
    display = Color(0xFFFBF9F4),
    displayEdge = Color(0x14000000),
    key = Color(0xFFE7E2D8),
    keyHigh = Color(0xFFEFEBE3),
    keyInk = Color(0xFF2A2D33),
    util = Color(0xFFDCD6CA),
    utilHigh = Color(0xFFE5E0D6),
    utilInk = Color(0xFF6E6A62),
    opKey = Color(0xFFE2DCD0),
    opKeyHigh = Color(0xFFEBE6DC),
    accent = Color(0xFFC2622F),
    accentInk = Color(0xFFFFF8F2),
    eqTop = Color(0xFFD2763F),
    accentGlow = Color(0x33C2622F),
    ink = Color(0xFF24262A),
    inkDim = Color(0xFF6B6C70),
    inkFaint = Color(0xFF94918A),
    expression = Color(0xFF656A72),
    preview = Color(0xFF4C6687),
    result = Color(0xFF154C8B),
    danger = Color(0xFFB4341F)
)

/**
 * The five themes, in the order the button cycles them: dark, dark, dark, dark,
 * then the light one, then back to the start.
 *
 * The name of the enum value is what gets saved on the phone, so do not rename
 * these without a plan for the theme people already chose.
 */
enum class CalcTheme(val palette: CalcPalette) {
    AMBER(AmberPalette),
    MATRIX(MatrixPalette),
    GRAYSCALE(GrayscalePalette),
    OCEAN(OceanPalette),
    PAPER(PaperPalette);

    /** The theme the button goes to next. */
    fun next(): CalcTheme = entries[(ordinal + 1) % entries.size]

    companion object {
        /** A theme by its saved name, or Amber if the name is not one we know. */
        fun fromName(name: String?): CalcTheme =
            entries.firstOrNull { it.name == name } ?: AMBER
    }
}

/**
 * The palette of the theme in use, available to every composable below the
 * theme without passing it down by hand.
 */
val LocalCalcPalette = staticCompositionLocalOf { AmberPalette }

/**
 * Wraps the app in one theme: it makes the palette available through
 * [LocalCalcPalette] and tells Material the same colours, so anything Material
 * draws matches.
 */
@Composable
fun PocketCalcTheme(theme: CalcTheme, content: @Composable () -> Unit) {
    val p = theme.palette
    val scheme = if (p.isLight) {
        lightColorScheme(
            primary = p.accent,
            onPrimary = p.accentInk,
            background = p.paper,
            onBackground = p.ink,
            surface = p.key,
            onSurface = p.ink
        )
    } else {
        darkColorScheme(
            primary = p.accent,
            onPrimary = p.accentInk,
            background = p.paper,
            onBackground = p.ink,
            surface = p.key,
            onSurface = p.ink
        )
    }
    CompositionLocalProvider(LocalCalcPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

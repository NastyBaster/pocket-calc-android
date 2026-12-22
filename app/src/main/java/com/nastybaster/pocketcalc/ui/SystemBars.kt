package com.nastybaster.pocketcalc.ui

/**
 * Whether the system bar icons have to be drawn dark.
 *
 * The bars are transparent, so the answer comes from what the window paints behind
 * them. Since 8.20 the menu is drawn from the theme's own palette, so its surface is
 * the page's paper: the same surface is behind both bars whether the menu is open or
 * not, and one rule covers every case. Only Paper is a light surface, and it is the
 * only theme that wants dark icons.
 *
 * Deriving this from the accent colour, which is what the first attempt did, is what
 * put dark icons over the dark menu on Paper. [CalcThemeTest] walks every theme, so a
 * sixth theme cannot arrive without this being decided for it.
 */
fun darkSystemBarIcons(theme: CalcTheme): Boolean = theme.palette.isLight

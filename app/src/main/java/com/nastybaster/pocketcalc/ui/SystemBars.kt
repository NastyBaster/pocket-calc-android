package com.nastybaster.pocketcalc.ui

/**
 * Whether the system bar icons have to be drawn dark.
 *
 * The bars are transparent: what shows behind them is whatever the window paints
 * there. Two different things paint there, and they are not the same colour in the
 * same theme, so the answer cannot come from the theme alone.
 *
 * - With the menu open, the menu's own background covers the window in every theme,
 *   and it is dark in all five. The icons have to be the light ones. Deriving this
 *   from the theme turned them dark in Paper, on a dark menu, and that is what he
 *   saw as "Paper flips the system bars to light".
 * - With the calculator showing, the page is the theme's paper. Only Paper is a
 *   light page (#F2EFE8); the other four are dark. Dark icons on Paper, light icons
 *   on the rest.
 *
 * [CalcThemeTest] walks every theme through both states, so a sixth theme cannot
 * arrive without this being decided for it.
 */
fun darkSystemBarIcons(theme: CalcTheme, menuOpen: Boolean): Boolean =
    !menuOpen && theme.palette.isLight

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
/**
 * Whether the status bar icons have to be drawn dark.
 *
 * The bars are transparent, so the answer comes from what the window paints behind
 * them, and the two bars do not have the same thing behind them.
 *
 * The status bar sits over the top of the window, and with the menu open that is the
 * menu's own background - dark in all five themes - so the icons have to be the light
 * ones. With the menu closed it sits over the page, and only Paper is a light page.
 */
fun darkStatusBarIcons(theme: CalcTheme, menuOpen: Boolean): Boolean =
    !menuOpen && theme.palette.isLight

/**
 * Whether the navigation bar icons have to be drawn dark.
 *
 * The navigation bar is opaque now, and it is painted with whatever sits above it:
 * the menu's own background while the menu is open (dark in all five themes), the
 * page's paper otherwise. So the icons follow the same rule as the status bar's, and
 * only Paper's page is light.
 *
 * [CalcThemeTest] walks every theme through both states, so a sixth theme cannot
 * arrive without this being decided for it.
 */
fun darkNavigationBarIcons(theme: CalcTheme, menuOpen: Boolean): Boolean =
    !menuOpen && theme.palette.isLight

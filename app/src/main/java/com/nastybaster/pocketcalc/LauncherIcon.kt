package com.nastybaster.pocketcalc

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.nastybaster.pocketcalc.ui.CalcTheme

/**
 * Keeps the launcher icon in step with the theme.
 *
 * Android has no call that says "change this app's icon now". What it does have
 * is activity-alias: extra manifest entries that all point at the same activity
 * but can each carry their own icon and label. Five aliases means the app is
 * listed five times, and only one of them is enabled at a time. The home screen
 * shows whichever one is enabled, so switching themes is really switching which
 * alias is on.
 *
 * Every alias points at [TrampolineActivity], never at [MainActivity]. That is
 * not tidiness: on ColorOS, switching off the alias an app was started through
 * removes the window that alias opened, so a screen that is itself an alias's
 * target closes on the first theme change. The trampoline is invisible and gone
 * by the time this runs, so the screen is never the component being switched.
 *
 * Enabled state is remembered by Android itself, per component, for as long as
 * the app stays installed. That is why [apply] runs on every launch as well as
 * on every tap of the theme button: the saved theme and the enabled alias can
 * drift apart, and the icon is the thing people notice when they do.
 *
 * ## Order matters
 *
 * The home screen notices two different things, and only one of them is under
 * our control.
 *
 * The one that is: for as long as the writes are in progress, the app must never
 * have zero enabled launcher entries. If the old alias is switched off first,
 * there is a window in which the package has no launcher component at all, and
 * a launcher that reacts inside that window has nothing to show. So [plan] puts
 * the enable of the new alias first and every disable after it.
 *
 * The one that is not: the home screen item is pinned to a *component name*, and
 * switching themes necessarily moves it to a different one. A launcher that
 * treats "this component went away" as "delete the item" will delete it, however
 * careful the ordering is. The new alias then shows up in the app drawer, not on
 * the home screen, because it is a component the launcher has never placed.
 * That is a property of the launcher, not of this code.
 */
object LauncherIcon {

    /**
     * The manifest entry for a theme: "MainActivity" plus the theme's name, so
     * MainActivityAmber, MainActivityMatrix, and so on. Derived from the enum
     * rather than kept in a list of strings, so the two cannot drift apart.
     */
    fun aliasName(theme: CalcTheme): String =
        "MainActivity" + theme.name.lowercase().replaceFirstChar { it.uppercase() }

    /** The manifest alias lives in the activity namespace even in a debug install. */
    fun className(theme: CalcTheme): String =
        "${MainActivity::class.java.name.substringBeforeLast('.')}.${aliasName(theme)}"

    /** The installed application ID and the manifest component name are separate. */
    fun componentName(packageName: String, theme: CalcTheme): ComponentName =
        ComponentName(packageName, className(theme))

    /**
     * The one alias `AndroidManifest.xml` declares with `android:enabled="true"`,
     * so a fresh install has an icon before the app has ever been opened. The
     * manifest test in LauncherIconTest holds the two together.
     */
    val manifestDefault: CalcTheme = CalcTheme.AMBER

    /** One write: put [theme]'s alias into [state]. */
    data class Write(val theme: CalcTheme, val state: State)

    /**
     * What to ask the PackageManager for.
     *
     * [DEFAULT] is not "off": it means "whatever the manifest says". Writing it
     * whenever the manifest already agrees with us keeps the number of overrides
     * Android is storing to the minimum, so a later version of the app that
     * changes which alias the manifest enables is not fighting an override the
     * user's phone has remembered since an old install.
     */
    enum class State { ENABLED, DISABLED, DEFAULT }

    /**
     * The writes needed to make [active] the only enabled alias, in the order
     * they must happen. Pure, so the ordering can be tested without a device.
     *
     * [isEnabled] answers "is this alias enabled right now", which on a phone
     * means asking the PackageManager and falling back to the manifest default.
     * Nothing is written when the state is already right: every set() call makes
     * Android re-read the package and tell the launcher about it, which is wasted
     * work on the common path of launching the app in the theme you already had.
     */
    fun plan(active: CalcTheme, isEnabled: (CalcTheme) -> Boolean): List<Write> {
        val writes = ArrayList<Write>(CalcTheme.entries.size)

        // 1. The new one on first, so the app is never without a launcher entry.
        if (!isEnabled(active)) writes += Write(active, stateFor(active, enabled = true))

        // 2. And only then the old one off. Exactly one of these can be due when
        //    the two states are in step; more than one means something drifted.
        for (theme in CalcTheme.entries) {
            if (theme != active && isEnabled(theme)) {
                writes += Write(theme, stateFor(theme, enabled = false))
            }
        }
        return writes
    }

    /** The state that produces [enabled] with the fewest stored overrides. */
    private fun stateFor(theme: CalcTheme, enabled: Boolean): State {
        val manifestEnabled = theme == manifestDefault
        return when {
            enabled && manifestEnabled -> State.DEFAULT
            !enabled && !manifestEnabled -> State.DEFAULT
            enabled -> State.ENABLED
            else -> State.DISABLED
        }
    }

    /**
     * Bring the enabled alias in line with [active].
     *
     * DONT_KILL_APP matters: without it, disabling a component can take the
     * process that owns it with it. The screen no longer runs under an alias, so
     * this is belt and braces now, but a theme tap that restarts the app is not
     * a risk worth taking to save a flag.
     */
    fun apply(context: Context, active: CalcTheme) {
        val pm = context.packageManager
        val writes = plan(active) { theme -> isEnabled(pm, context.packageName, theme) }
        if (writes.isEmpty()) return

        // The version is spelled out as well, because lint cannot see inside canBatch.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            canBatch(Build.VERSION.SDK_INT, writes.size)
        ) {
            // Android 13 and later: one call, one package update. The launcher is
            // told about the change once, after all of it has happened, so it
            // never observes a moment with two entries or with none, and does not
            // rebuild its task list half way through. Below 13 the same writes
            // have to be made one at a time, in the order plan() gives them.
            val settings = writes.map { write ->
                PackageManager.ComponentEnabledSetting(
                    componentName(context.packageName, write.theme),
                    write.state.toPackageManagerState(),
                    PackageManager.DONT_KILL_APP
                )
            }
            pm.setComponentEnabledSettings(settings)
            return
        }

        for (write in writes) {
            pm.setComponentEnabledSetting(
                componentName(context.packageName, write.theme),
                write.state.toPackageManagerState(),
                PackageManager.DONT_KILL_APP
            )
        }
    }

    /**
     * Whether the writes can go in one atomic call.
     *
     * `PackageManager.setComponentEnabledSettings` arrived in Android 13 (API 33).
     * A single write needs no batching, so this only matters when a theme switch
     * turns one alias on and another off.
     */
    fun canBatch(sdkInt: Int, writeCount: Int): Boolean =
        sdkInt >= Build.VERSION_CODES.TIRAMISU && writeCount > 1

    /**
     * The launcher icon of a theme, as a drawable resource.
     *
     * Used for the task description, which is what the app switcher draws next to
     * the app's name. Written out rather than looked up by name, so a renamed or
     * missing icon is a compile error instead of a blank square.
     */
    fun iconResId(theme: CalcTheme): Int = when (theme) {
        CalcTheme.AMBER -> R.mipmap.ic_launcher_amber
        CalcTheme.MATRIX -> R.mipmap.ic_launcher_matrix
        CalcTheme.GRAYSCALE -> R.mipmap.ic_launcher_grayscale
        CalcTheme.OCEAN -> R.mipmap.ic_launcher_ocean
        CalcTheme.PAPER -> R.mipmap.ic_launcher_paper
    }

    /**
     * Whether leaving by the user's own action should write the icon.
     *
     * `Activity.onUserLeaveHint` fires when the user chooses to go elsewhere: the
     * home button or gesture, the app switcher, the back key. It comes before the
     * window is torn down, which is why the icon is written there rather than in
     * onStop: the launcher has not finished drawing the home screen yet. If the
     * device objects to the switch at that moment, the user is already on the way
     * out, so the worst case is an abrupt exit animation, not a closed app.
     */
    fun shouldApplyOnLeaveHint(isChangingConfigurations: Boolean): Boolean =
        !isChangingConfigurations

    /**
     * Whether a stop should write the icon.
     *
     * Every real stop, and never a configuration change. It used to be only the stops
     * that were finishing, with the leave hint covering the rest - but the leave hint
     * fires the instant he presses recents, which is the one moment the system is
     * drawing our card, so the write moved here and the leave hint was emptied. The
     * write itself is cheap and idempotent: plan() is empty when the icon is already in
     * step, so a screen-off costs one package query and no write.
     */
    fun shouldApplyOnStop(isChangingConfigurations: Boolean, isFinishing: Boolean): Boolean =
        !isChangingConfigurations

    /** True when that alias is enabled right now. */
    private fun isEnabled(pm: PackageManager, packageName: String, theme: CalcTheme): Boolean =
        when (pm.getComponentEnabledSetting(componentName(packageName, theme))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            // DEFAULT means "whatever the manifest says", which is only ever
            // enabled for the theme whose alias the manifest enables.
            else -> theme == manifestDefault
        }

    private fun State.toPackageManagerState(): Int = when (this) {
        State.ENABLED -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        State.DISABLED -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        State.DEFAULT -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
    }
}

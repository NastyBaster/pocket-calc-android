package com.nastybaster.pocketcalc

import com.nastybaster.pocketcalc.LauncherIcon.State
import com.nastybaster.pocketcalc.LauncherIcon.Write
import com.nastybaster.pocketcalc.ui.CalcTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The icon switch has one failure mode that no amount of arithmetic testing
 * catches: the Kotlin side and the manifest drifting apart. Rename an alias in
 * one place and the app still runs, it just quietly never changes the icon. So
 * the last test here reads AndroidManifest.xml and checks the names for real.
 */
class LauncherIconTest {

    @Test
    fun everyThemeHasItsOwnAlias() {
        val names = CalcTheme.entries.map { LauncherIcon.aliasName(it) }
        assertEquals(
            listOf(
                "MainActivityAmber",
                "MainActivityMatrix",
                "MainActivityGrayscale",
                "MainActivityOcean",
                "MainActivityPaper"
            ),
            names
        )
        assertEquals("every theme needs a distinct alias", names.size, names.toSet().size)
    }

    @Test
    fun aliasUsesTheActivityNamespaceEvenWhenTheInstalledIdHasASuffix() {
        assertEquals(
            "com.nastybaster.pocketcalc.MainActivityOcean",
            LauncherIcon.className(CalcTheme.OCEAN)
        )
    }

    @Test
    fun manifestDeclaresOneLauncherAliasPerTheme() {
        val manifest = manifestFile().readText()

        for (theme in CalcTheme.entries) {
            val alias = LauncherIcon.aliasName(theme)
            assertTrue(
                "AndroidManifest.xml has no <activity-alias> called .$alias",
                manifest.contains("android:name=\".$alias\"")
            )
            assertTrue(
                "the alias for $theme points at the wrong icon",
                manifest.contains("android:icon=\"@mipmap/ic_launcher_${theme.name.lowercase()}\"")
            )
        }

        // Exactly one alias may start out enabled: the default theme, so a
        // fresh install has an icon before the app has ever been opened.
        val enabledCount = Regex("android:enabled=\"true\"").findAll(manifest).count()
        assertEquals("exactly one alias may be enabled in the manifest", 1, enabledCount)
        assertTrue(
            "the alias enabled in the manifest must be the default theme, Amber",
            manifest.contains("android:name=\".MainActivityAmber\"")
        )
    }

    // ---- the order the writes happen in -------------------------------------

    /**
     * The whole point of the reordering: when the theme changes, the new alias
     * has to be on before the old one goes off. If it is the other way round
     * there is a moment when the app has no launcher entry at all, and a
     * launcher that looks during that moment has nothing to draw.
     */
    @Test
    fun theNewAliasIsEnabledBeforeTheOldOneIsDisabled() {
        val writes = LauncherIcon.plan(CalcTheme.MATRIX) { it == CalcTheme.AMBER }

        assertEquals(
            listOf(
                Write(CalcTheme.MATRIX, State.ENABLED),
                Write(CalcTheme.AMBER, State.DISABLED)
            ),
            writes
        )
    }

    /** The same order holds for every pair of themes, not just Amber to Matrix. */
    @Test
    fun theEnableComesFirstForEverySwitch() {
        for (from in CalcTheme.entries) {
            for (to in CalcTheme.entries) {
                if (from == to) continue
                val writes = LauncherIcon.plan(to) { it == from }
                assertEquals("$from -> $to", 2, writes.size)
                assertEquals("$from -> $to must enable $to first", to, writes[0].theme)
                // Enabling the alias the manifest already enables is done by
                // clearing the override rather than recording one; both mean on.
                assertEquals(
                    "$from -> $to must leave $to on",
                    if (to == LauncherIcon.manifestDefault) State.DEFAULT else State.ENABLED,
                    writes[0].state
                )
                assertEquals("$from -> $to must then disable $from", from, writes[1].theme)
                assertEquals(
                    "$from -> $to must leave $from off",
                    if (from == LauncherIcon.manifestDefault) State.DISABLED else State.DEFAULT,
                    writes[1].state
                )
            }
        }
    }

    /**
     * Opening the app in the theme you already had must not touch the package at
     * all. Every write makes Android re-read the app and tell the launcher about
     * it, and on a launcher that reacts badly to that, a launch is exactly when
     * you do not want a needless one.
     */
    @Test
    fun nothingIsWrittenWhenTheIconAlreadyMatches() {
        for (theme in CalcTheme.entries) {
            assertEquals(
                "opening the app in $theme should write nothing",
                emptyList<Write>(),
                LauncherIcon.plan(theme) { it == theme }
            )
        }
    }

    /**
     * Two aliases can end up enabled together (an older version of this app, a
     * half-finished switch, a restore from backup). The repair still enables the
     * wanted one first, and then turns off every other one that is on.
     */
    @Test
    fun driftIsRepairedWithTheWantedAliasFirst() {
        // Everything on except the theme we want: the wanted one has to be
        // switched on before any of the four is switched off.
        val writes = LauncherIcon.plan(CalcTheme.OCEAN) { it != CalcTheme.OCEAN }

        assertEquals(CalcTheme.OCEAN, writes.first().theme)
        assertEquals(State.ENABLED, writes.first().state)
        assertEquals(
            listOf(CalcTheme.AMBER, CalcTheme.MATRIX, CalcTheme.GRAYSCALE, CalcTheme.PAPER),
            writes.drop(1).map { it.theme }
        )
        assertTrue("every other alias must end up off", writes.drop(1).none { it.state == State.ENABLED })
    }

    /**
     * A fresh install has Amber on and the rest off. Amber's alias is the one the
     * manifest enables, so asking for it means clearing any override rather than
     * recording a new one.
     */
    @Test
    fun theManifestDefaultIsEnabledByClearingTheOverride() {
        assertEquals(
            listOf(Write(CalcTheme.AMBER, State.DEFAULT)),
            LauncherIcon.plan(CalcTheme.AMBER) { false }
        )
        // And the other four, when they are switched off, need no override either.
        val writes = LauncherIcon.plan(CalcTheme.MATRIX) { it == CalcTheme.AMBER }
        assertEquals(State.ENABLED, writes[0].state)
        assertEquals(State.DISABLED, writes[1].state)
    }

    /** Whatever the state, the plan never leaves the app with nothing to launch. */
    @Test
    fun theAppIsNeverLeftWithoutALauncherEntry() {
        val states = listOf<(CalcTheme) -> Boolean>(
            { false },                                   // nothing enabled
            { true },                                    // everything enabled
            { it == CalcTheme.AMBER },                   // the normal case
            { it == CalcTheme.PAPER }                    // drifted from a saved theme
        )
        for (active in CalcTheme.entries) {
            for (isEnabled in states) {
                val enabledAfter = CalcTheme.entries.filter(isEnabled).toMutableSet()
                for (write in LauncherIcon.plan(active, isEnabled)) {
                    val on = when (write.state) {
                        State.ENABLED -> true
                        State.DISABLED -> false
                        State.DEFAULT -> write.theme == LauncherIcon.manifestDefault
                    }
                    if (on) enabledAfter.add(write.theme) else enabledAfter.remove(write.theme)
                }
                assertEquals(
                    "after the plan, $active should be the only alias on",
                    setOf(active),
                    enabledAfter
                )
            }
        }
    }

    /** Unit tests run in the app module, but try the repository root too. */
    private fun manifestFile(): File {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("could not find AndroidManifest.xml from ${File(".").absolutePath}")
    }
}

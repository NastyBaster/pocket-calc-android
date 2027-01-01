package com.nastybaster.pocketcalc

import com.nastybaster.pocketcalc.ui.CalcTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Which activity each launcher entry really runs.
 *
 * 4.0 had the right icon logic and still closed the app on the first theme
 * change, because the aliases pointed at the screen itself: on ColorOS,
 * switching off the alias the app was started through removes the window it
 * opened. No test of the icon maths could catch that, so these tests read
 * `AndroidManifest.xml` and check the shape of the app instead.
 */
class LauncherStructureTest {

    @Test
    fun theCalculatorIsNotALauncherEntry() {
        val main = activity(MAIN_ACTIVITY)
        assertNotNull("AndroidManifest.xml has no <activity> called $MAIN_ACTIVITY", main)
        assertTrue(
            "$MAIN_ACTIVITY must not carry a MAIN/LAUNCHER filter: the window that " +
                "stays on screen must never belong to a component the app switches off",
            !main!!.isLauncherEntry()
        )
    }

    @Test
    fun everyAliasRunsTheTrampoline() {
        val aliases = elements("activity-alias")
        assertEquals("one launcher alias per theme", CalcTheme.entries.size, aliases.size)

        for (alias in aliases) {
            val name = alias.android("name")
            assertEquals(
                "alias $name must run $TRAMPOLINE, not the calculator itself",
                TRAMPOLINE,
                alias.android("targetActivity")
            )
            assertTrue("alias $name must be a launcher entry", alias.isLauncherEntry())
        }
    }

    @Test
    fun theTrampolineIsReachableOnlyThroughTheAliases() {
        val trampoline = activity(TRAMPOLINE)
        assertNotNull("AndroidManifest.xml has no <activity> called $TRAMPOLINE", trampoline)
        assertTrue(
            "$TRAMPOLINE must not be a launcher entry of its own: the five aliases are " +
                "the only entries, and each carries its own theme icon",
            !trampoline!!.isLauncherEntry()
        )
    }

    @Test
    fun eachInstalledVariantHasASeparateLaunchTaskOutsideRecents() {
        val trampoline = requireNotNull(activity(TRAMPOLINE))
        assertEquals("\${applicationId}.trampoline", trampoline.android("taskAffinity"))
        assertEquals("true", trampoline.android("excludeFromRecents"))
    }

    @Test
    fun exactlyTheFiveAliasesAreLauncherEntries() {
        val entries = (elements("activity") + elements("activity-alias"))
            .filter { it.isLauncherEntry() }
            .map { it.android("name") }
            .sorted()

        assertEquals(
            "only the five theme aliases may appear in the launcher",
            CalcTheme.entries.map { ".${LauncherIcon.aliasName(it)}" }.sorted(),
            entries
        )
    }

    // ---- reading the manifest -----------------------------------------------

    private fun document(): Document =
        DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(manifestFile())

    private fun elements(tag: String): List<Element> {
        val nodes = document().getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun activity(name: String): Element? =
        elements("activity").firstOrNull { it.android("name") == name }

    private fun Element.android(attribute: String): String =
        getAttributeNS(ANDROID_NS, attribute)

    /** True when this element declares an intent filter that a launcher lists. */
    private fun Element.isLauncherEntry(): Boolean =
        childElements("intent-filter").any { filter ->
            filter.childElements("action").any { it.android("name") == ACTION_MAIN } &&
                filter.childElements("category").any { it.android("name") == CATEGORY_LAUNCHER }
        }

    private fun Element.childElements(tag: String): List<Element> {
        val nodes = childNodes
        return (0 until nodes.length)
            .mapNotNull { nodes.item(it) as? Element }
            .filter { it.tagName == tag }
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

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
        const val ACTION_MAIN = "android.intent.action.MAIN"
        const val CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER"
        const val MAIN_ACTIVITY = ".MainActivity"
        const val TRAMPOLINE = ".TrampolineActivity"
    }
}

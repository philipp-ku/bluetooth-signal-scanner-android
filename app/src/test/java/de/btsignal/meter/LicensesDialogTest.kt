package de.btsignal.meter

import android.app.AlertDialog
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import de.btsignal.meter.ui.LicensesDialog
import de.btsignal.meter.ui.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The license notices required by the Apache License 2.0 must be reachable and complete in both languages. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LicensesDialogTest {

    private fun texts(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun allTexts(): String = texts(LicensesDialog.createContent(RuntimeEnvironment.getApplication())).joinToString("\n")

    private fun assertCommonEntries(text: String) {
        listOf("AndroidX", "Kotlin standard library", "kotlinx-coroutines", "JetBrains annotations", "Guava listenablefuture")
            .forEach { assertTrue("missing $it", text.contains(it)) }
        assertTrue(text.contains("Philipp Küfner"))
        assertTrue(text.contains("Copyright Bluetooth SIG, Inc."))
        assertTrue(text.contains("Apache License"))
        assertTrue("full license text", text.contains("TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION"))
    }

    @Test
    @Config(qualifiers = "en")
    fun `shows all notices in English`() {
        val text = allTexts()
        assertCommonEntries(text)
        assertTrue(text.contains("This app"))
        assertTrue(text.contains("is not covered by the Apache License"))
    }

    @Test
    @Config(qualifiers = "de")
    fun `shows all notices in German`() {
        val text = allTexts()
        assertCommonEntries(text)
        assertTrue(text.contains("Diese App"))
        assertTrue(text.contains("fallen nicht unter die Apache License"))
    }

    @Test
    @Config(qualifiers = "en")
    fun `link at the bottom of the main screen opens the dialog`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        fun find(v: View): TextView? = if (v is TextView && v.text == "Open-source licenses") {
            v
        } else {
            (v as? ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { find(g.getChildAt(it)) } }
        }
        val link = find(activity.window.decorView)
        assertNotNull(link)
        link!!.performClick()
        val dialog = shadowOf(org.robolectric.shadows.ShadowDialog.getLatestDialog() as AlertDialog)
        assertEquals("Open-source licenses", dialog.title.toString())
    }
}

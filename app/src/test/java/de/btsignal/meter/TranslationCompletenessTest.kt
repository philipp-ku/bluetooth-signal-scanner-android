package de.btsignal.meter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Ensures that every supported language translates exactly the translatable texts of the
 * default (English) resources, so that no screen is shown half-translated.
 */
class TranslationCompletenessTest {

    // Unit tests run with the module directory app/ as working directory
    private val resourceDirectory = File("src/main/res")

    @Test
    fun `german translation is complete and contains no extra or untranslatable strings`() {
        val default = readStrings("values")
        val german = readStrings("values-de")
        assertTrue("default resources must contain texts", default.translatable.isNotEmpty())
        assertEquals(default.translatable, german.translatable)
        assertTrue("values-de must not override untranslatable strings", german.untranslatable.isEmpty())
    }

    @Test
    fun `locale config lists every translated language`() {
        val config = File(resourceDirectory, "xml/locales_config.xml").readText()
        val offered = Regex("""android:name="([^"]+)"""").findAll(config).map { it.groupValues[1] }.toSet()
        val translated = resourceDirectory.listFiles()!!
            .map { it.name }
            .filter { it.startsWith("values-") && File(resourceDirectory, "$it/strings.xml").exists() }
            .map { it.removePrefix("values-") }
            .toSet()
        assertEquals(translated + "en", offered)
    }

    private class Strings(val translatable: Set<String>, val untranslatable: Set<String>)

    private fun readStrings(folder: String): Strings {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(resourceDirectory, "$folder/strings.xml"))
        val entries = listOf("string", "plurals").flatMap { tag ->
            val nodes = document.getElementsByTagName(tag)
            (0 until nodes.length).map { nodes.item(it) as Element }
        }
        val (translatable, untranslatable) = entries.partition { it.getAttribute("translatable") != "false" }
        return Strings(
            translatable = translatable.map { it.getAttribute("name") }.toSet(),
            untranslatable = untranslatable.map { it.getAttribute("name") }.toSet(),
        )
    }
}

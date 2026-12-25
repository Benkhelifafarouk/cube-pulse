package com.cubepulse.app.domain

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Verifies full string parity between the English, German and Arabic resources
 * without needing an Android device. Also guards RTL and per-app locale wiring.
 */
class LocaleParityTest {

    private val placeholderRegex = Regex("""%(?:\d+\$)?[a-zA-Z]""")

    private fun strings(localeDir: String): Map<String, String> {
        val file = TestFiles.resolve("src/main/res/$localeDir/strings.xml")
        assertTrue("Missing strings file: ${file.path}", file.exists())
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        val result = LinkedHashMap<String, String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            val name = element.getAttribute("name")
            result[name] = element.textContent.trim()
        }
        return result
    }

    private fun placeholders(value: String): List<String> =
        placeholderRegex.findAll(value).map { it.value }.sorted().toList()

    @Test
    fun `all three locales define the exact same string keys`() {
        val english = strings("values")
        val german = strings("values-de")
        val arabic = strings("values-ar")

        assertTrue("English resources should not be empty", english.size > 80)
        assertEquals("German keys differ from English", english.keys, german.keys)
        assertEquals("Arabic keys differ from English", english.keys, arabic.keys)
    }

    @Test
    fun `no translation is blank and format placeholders match English`() {
        val english = strings("values")
        for (locale in listOf("values-de", "values-ar")) {
            val translated = strings(locale)
            for ((key, englishValue) in english) {
                val value = translated.getValue(key)
                assertTrue("$locale:$key is blank", value.isNotBlank())
                assertEquals(
                    "Placeholder mismatch for $locale:$key",
                    placeholders(englishValue),
                    placeholders(value)
                )
            }
        }
    }

    @Test
    fun `arabic and german contain real translated values`() {
        val english = strings("values")
        val german = strings("values-de")
        val arabic = strings("values-ar")
        assertTrue(german.getValue("app_name") == english.getValue("app_name")) // brand name stays unchanged
        assertTrue(german.getValue("action_start") != english.getValue("action_start"))
        assertTrue(arabic.getValue("action_start") != english.getValue("action_start"))
        // Arabic strings contain Arabic script.
        assertTrue(Regex("[\u0600-\u06FF]").containsMatchIn(arabic.getValue("settings_title")))
    }

    @Test
    fun `locale config lists english german and arabic`() {
        val config = TestFiles.resolve("src/main/res/xml/locales_config.xml").readText()
        assertTrue(config.contains("android:name=\"en\""))
        assertTrue(config.contains("android:name=\"de\""))
        assertTrue(config.contains("android:name=\"ar\""))
    }

    @Test
    fun `manifest declares rtl support and locale config`() {
        val manifest = TestFiles.resolve("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:supportsRtl=\"true\""))
        assertTrue(manifest.contains("android:localeConfig=\"@xml/locales_config\""))
    }

    @Test
    fun `language tags resolve and unsupported tags fall back to english`() {
        assertEquals(listOf("en", "de", "ar"), AppLanguage.supportedTags)
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromTag("de-DE"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromTag("ar_EG"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(null))
        assertNull(AppLanguage.matchOrNull("fr"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.matchOrNull("ar"))
        assertTrue(AppLanguage.ARABIC.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertFalse(AppLanguage.GERMAN.isRtl)
    }
}

internal object TestFiles {
    /** Gradle runs unit tests with the module directory as working directory. */
    fun resolve(relativePath: String): File {
        val fromModule = File(relativePath)
        if (fromModule.exists()) return fromModule
        return File("app", relativePath)
    }
}

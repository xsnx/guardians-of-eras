package com.example.tower_game

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class LanguageTest {
    @Test fun regionsUseTheirBaseLanguageAndUnsupportedLocalesUseEnglish() {
        for (tag in listOf("en-GB", "ru-RU", "fr-CA", "es-MX", "de-AT", "ja-JP", "zh-Hant-TW")) {
            val system = Locale.forLanguageTag(tag)
            assertEquals(system.language, Languages.resolve("", system))
        }
        assertEquals("en", Languages.resolve("", Locale.ITALY))
        assertEquals("en", Languages.resolve("", Locale.ROOT))
        assertEquals("ja", Languages.resolve("ja", Locale.FRANCE))
        assertEquals("en", Languages.resolve("unknown", Locale.FRANCE))
    }

    @Test fun savedRewardsAreLanguageIndependentAndReadOlderMessages() {
        for ((message, expected) in mapOf(
            "+30 монет" to WaveReward(30),
            "+75 монет  ·  Задача выполнена" to WaveReward(75, "done"),
            "+30 монет  ·  Замок +2" to WaveReward(30, "repair", 2),
            "+50 монет  ·  Задача сорвана" to WaveReward(50, "failed"),
            "Открыты волны 31–50" to WaveReward(0, "extended")
        )) {
            assertEquals(expected, WaveReward.read(message))
            assertEquals(expected, WaveReward.read(expected.encode()))
        }
        assertNull(WaveReward.read(""))
    }

    @Test fun translationsCoverEveryStringWithTheSameFormatArguments() {
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val placeholders = Regex("%[0-9]+[$]s")
        fun messages(qualifier: String): Map<String, List<String>> {
            val file = File("src/main/res/values$qualifier/strings.xml")
            val list = parser.parse(file).getElementsByTagName("string")
            val entries = mutableMapOf<String, List<String>>()
            for (i in 0 until list.length) {
                val element = list.item(i) as Element
                val name = element.getAttribute("name")
                val text = element.textContent
                assertTrue("$file $name", text.isNotBlank())
                val args = placeholders.findAll(text).map { it.value }.sorted().toList()
                assertNull("$file $name", entries.put(name, args))
                if (args.isNotEmpty()) {
                    assertFalse("$file $name", placeholders.replace(text, "").replace("%%", "").contains('%'))
                }
            }
            return entries
        }
        val original = messages("")
        for (code in Languages.names.keys - "en") {
            val translated = messages("-$code")
            assertEquals(code, original.keys, translated.keys)
            for ((key, args) in original) assertEquals("$code $key", args, translated[key])
        }
    }
}

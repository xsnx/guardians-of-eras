package com.example.tower_game

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppIdentityTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun applicationKeepsItsPackageAndLocalizedTitles() {
        assertEquals("com.example.tower_game", context.packageName)
        val titles = mapOf(
            "en" to "Guardians of Eras", "ru" to "Стражи эпох", "de" to "Hüter der Epochen",
            "es" to "Guardianes de Eras", "fr" to "Gardiens des Ères",
            "zh" to "时代守卫者", "ja" to "時代の守護者"
        )
        assertEquals(titles.keys, Languages.names.keys)
        for ((language, title) in titles) {
            val labels = object : GameLabels {
                override val strings = Languages.resources(context, language)
            }
            with(labels) {
                assertEquals(title, tr(R.string.app_name))
                assertEquals(language, strings.configuration.locales[0].language)
                assertFalse(tr(R.string.wave_counter, 28, 50).contains("%"))
                assertTrue(tr(R.string.bonus_damage, 15).contains("15%"))
                assertTrue(tr(R.string.difficulty_stats, 125, 85, 88).contains("85%"))
                val modes = Difficulty.entries.map { it.title }
                assertTrue(modes.all { it.isNotBlank() })
                assertEquals(4, modes.distinct().size)
                assertTrue(coinsLabel(21).contains("21"))
                for (tower in Tower.entries) {
                    assertTrue(tower.title.isNotBlank())
                    assertTrue(attackText(Fort(tower, 0), Condition.RAIN).isNotBlank())
                }
                assertTrue(Mob.entries.all { it.title.isNotBlank() && it.tip.isNotBlank() })
                assertTrue(Field.entries.all { it.title.isNotBlank() })
            }
        }
        assertEquals("Guardians of Eras", Languages.resources(context, "it").getString(R.string.app_name))
    }

    @Test fun coinFormsAndLaserTargetCountAreLocalized() {
        val labels = object : GameLabels {
            override val strings = Languages.resources(context, "ru")
        }
        with(labels) {
            assertEquals("21 монета", coinsLabel(21))
            assertEquals("22 монеты", coinsLabel(22))
            assertEquals("11 монет", coinsLabel(11))
            val laser = Fort(Tower.LASER, 0, 3, skills = Skills(pierce = 2))
            assertTrue(attackText(laser, Condition.CLEAR).contains("7 целей"))
        }
    }
}

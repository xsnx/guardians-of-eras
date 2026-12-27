package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class NewCampaignTest {
    @Test fun everyCampaignStartsWithOneArcherAndNoBonuses() {
        for (field in Field.entries) for (mode in Difficulty.entries) {
            val game = Battle(field, mode)
            assertEquals(Phase.READY, game.phase)
            assertEquals(1, game.wave)
            assertEquals(MAX_LIVES, game.lives)
            assertEquals(field.treasury, game.coins)
            assertFalse(game.hasBonuses)
            assertEquals(1, game.forts.count { it != null })
            assertEquals(Tower.ARCHER, game.forts[field.firstSlot]?.type)
            assertTrue(game.enemies.isEmpty())
        }
    }
}

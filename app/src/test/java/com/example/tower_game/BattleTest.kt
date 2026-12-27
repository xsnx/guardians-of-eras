package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class BattleTest {
    private fun play(game: Battle) {
        game.start()
        repeat(4800) {
            if (game.phase != Phase.FIGHT) return
            game.tick(1f / 60)
        }
        fail("Wave stalled")
    }

    @Test fun purchasesAndLocks() {
        val game = Battle()
        assertFalse(game.build(1, Tower.CROSSBOW))
        assertTrue(game.build(1, Tower.ARCHER))
        assertFalse(game.build(1, Tower.ARCHER))
        assertTrue(game.upgrade(1))
        assertFalse(game.upgrade(1))
        assertEquals(0, game.coins)
        assertTrue(game.sell(1))
        assertFalse(game.sell(1))
        assertEquals(84, game.coins)
    }

    @Test fun undefendedCastleFalls() {
        val game = Battle()
        game.sell(4)
        play(game)
        play(game)
        assertEquals(Phase.LOST, game.phase)
        assertEquals(0, game.lives)
        game.start()
        assertEquals(Phase.LOST, game.phase)
    }

    @Test fun restoreDuringFight() {
        val game = Battle()
        game.build(2, Tower.ARCHER)
        game.start()
        repeat(240) { game.tick(1f / 60) }
        assertTrue(game.enemies.isNotEmpty())
        val copy = Battle.load(game.save())
        assertArrayEquals(game.save(), copy.save())
        play(game)
        play(copy)
        assertArrayEquals(game.save(), copy.save())
    }

    @Test fun discoveriesPersistAndCanOnlyBeChosenOnce() {
        val game = Battle()
        game.build(3, Tower.ARCHER)
        game.build(5, Tower.ARCHER)
        for (slot in listOf(4,5,3)) {
            play(game)
            assertTrue(game.upgrade(slot))
        }
        play(game)
        assertEquals(Phase.DISCOVER, game.phase)
        assertFalse(game.build(1, Tower.CROSSBOW))
        for (bonus in Discovery.entries) {
            val copy = Battle.load(game.save())
            copy.research(bonus)
            copy.research(bonus)
            val restored = Battle.load(copy.save())
            assertEquals(1, restored.bonuses.sum())
            assertEquals(Phase.READY, restored.phase)
            val fort = restored.forts[4]!!
            when (bonus) {
                Discovery.GOLD -> {
                    assertEquals(game.coins + 160, restored.coins)
                    assertEquals(game.bonus + 20, restored.bonus)
                }
                Discovery.POWER -> assertTrue(restored.damage(fort) > game.damage(fort))
                Discovery.RANGE -> assertTrue(restored.range(fort) > game.range(fort))
            }
            assertTrue(restored.build(1, Tower.CROSSBOW))
            assertFalse(restored.build(2, Tower.TESLA))
        }
    }

    @Test fun campaign() {
        var game = Battle()
        val slots = listOf(4,5,3,6,2,7,0,1,8,9)
        for (wave in 1..LAST_WAVE) {
            assertEquals(wave, game.wave)
            if (game.phase == Phase.DISCOVER) {
                game = Battle.load(game.save())
                game.research(Discovery.POWER)
            }
            val newest = Tower.entries[game.era]
            val desired = when (game.era) { 0 -> 3; 1 -> 5; 2 -> 7; else -> 10 }
            for (slot in slots.take(desired)) {
                if (game.forts[slot] == null) game.build(slot, newest)
            }
            val upgrades = if (wave > 40) 4 else if (wave > 30) 3 else 2
            for (level in 1..upgrades) for (slot in slots) {
                val fort = game.forts[slot] ?: continue
                if (fort.level == level && fort.type == newest) game.upgrade(slot)
            }
            if (game.lives < MAX_LIVES) game.selectObjective(Objective.REPAIR)
            play(game)
            assertNotEquals("Lost wave $wave", Phase.LOST, game.phase)
        }
        assertEquals(Phase.WON, game.phase)
    }
}

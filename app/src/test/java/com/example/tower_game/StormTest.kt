package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class StormTest {
    private val map = Field.STORMGATE

    @Test fun attacksRotateAndFinaleCoversAllRoads() {
        assertTrue(map.fromTop(1))
        assertTrue(map.roads[1].size < minOf(map.roads[0].size,map.roads[2].size))
        for (wave in 1..LAST_WAVE) {
            val plan = map.invasion(wave)
            val counts = plan.filterNot { it.mob == Mob.GOLEM }.groupingBy { it.lane }.eachCount()
            assertEquals(3,counts.size)
            assertEquals((wave-1)%3,counts.maxBy { it.value }.key)
            assertEquals(map.bossesAt(wave), plan.count { it.mob == Mob.GOLEM })
        }
        for (wave in listOf(30, 50)) {
            assertEquals(Condition.TRIO,map.conditionAt(wave))
            assertEquals(Arrival(Mob.GOLEM,1),map.invasion(wave).last())
        }
    }

    @Test fun defendStormgate() {
        for (difficulty in Difficulty.entries) defend(difficulty)
    }

    private fun defend(difficulty: Difficulty) {
        var game = Battle(map, difficulty)
        val slots = listOf(9,8,15,16,2,5,11,12,7,10,4,6,0,3,13,14,1)
        for (wave in 1..LAST_WAVE) {
            assertEquals(wave, game.wave)
            assertEquals(map.invasion(wave, difficulty), game.arrivals)
            if (game.phase == Phase.DISCOVER) game.research(when (wave) {
                5 -> Discovery.GOLD
                9 -> Discovery.RANGE
                else -> Discovery.POWER
            })
            val type = listOf(Tower.ARCHER,Tower.CROSSBOW,Tower.TESLA,Tower.LASER)[game.era]
            if (wave >= FUTURE_WAVE) for (slot in slots.take(3)) {
                val fort = game.forts[slot] ?: continue
                if (fort.type == Tower.ARCHER && game.coins + fort.refund >= type.cost) {
                    game.sell(slot)
                    game.build(slot,type)
                }
            }
            for (slot in slots.take(listOf(3,5,7,9)[game.era])) {
                if (game.forts[slot] == null) game.build(slot,type)
            }
            val upgrades = when {
                wave <= 30 -> 2
                wave <= 40 || difficulty == Difficulty.EASY -> 3
                difficulty == Difficulty.NORMAL -> 4
                else -> MAX_UPGRADES
            }
            for (level in 1..upgrades) for (slot in slots) {
                val fort = game.forts[slot] ?: continue
                if (fort.type == type && fort.level == level) game.upgrade(slot)
            }
            if (wave >= 20) for (slot in slots) if (game.forts[slot] == null) game.build(slot,Tower.PLASMA)
            game.selectObjective(if (game.lives < MAX_LIVES) Objective.REPAIR else Objective.WALL)
            game.start()
            for (step in 0..7200) {
                if (game.phase != Phase.FIGHT) break
                if (wave == LAST_WAVE && step == 640) {
                    assertEquals(Condition.TRIO,game.condition)
                    game = Battle.load(game.save())
                    assertEquals(map,game.field)
                    assertEquals(difficulty,game.difficulty)
                    assertEquals(map.invasion(wave,difficulty),game.arrivals)
                }
                if (step == (if (wave%4 == 0) 1050 else 680)) game.command(Order.RALLY)
                game.tick(1f/60)
            }
            assertNotEquals("Stalled $difficulty $wave",Phase.FIGHT,game.phase)
            assertNotEquals("Lost $difficulty $wave",Phase.LOST,game.phase)
        }
        assertEquals(Phase.WON,game.phase)
    }
}

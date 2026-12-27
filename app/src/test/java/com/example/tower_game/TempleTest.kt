package com.example.tower_game

import kotlin.math.roundToInt
import org.junit.Assert.*
import org.junit.Test

class TempleTest {
    private val map = Field.TEMPLE

    @Test fun twoApproachesPassThroughNineCentralPads() {
        val game = Battle(map)
        assertEquals(2, map.roads.size)
        assertTrue(map.fromLeft(0))
        assertFalse(map.fromLeft(1))
        assertEquals(30, map.pads.distinct().size)
        assertEquals(1, game.forts.count { it != null })
        assertEquals(Terrain.PLAIN, map.terrain(map.firstSlot))
        val pads = map.pads.indices.groupBy { map.terrain(it) }
        assertEquals(21, pads.getValue(Terrain.PLAIN).size)
        assertEquals(3, pads.getValue(Terrain.ALTAR).size)
        assertEquals(6, pads.getValue(Terrain.TERRACE).size)
        for (i in pads.getValue(Terrain.ALTAR) + pads.getValue(Terrain.TERRACE)) {
            val p = map.pads[i]
            assertNull(game.forts[i])
            assertTrue(p.x/map.width in 0.33f..0.67f && p.y/map.height in 0.35f..0.65f)
            if (map.terrain(i) == Terrain.ALTAR) {
                for (road in map.roads) assertTrue(road.any { it.distance(p) < Tower.PULSE.radius })
            }
        }
        for (wave in 1..LAST_WAVE) assertEquals(setOf(0,1),map.invasion(wave).map { it.lane }.toSet())
    }

    @Test fun damageDependsOnTheSiteForEveryTowerAndBranch() {
        val game = Battle(map)
        game.bonuses[Discovery.POWER.ordinal] = 2
        for (slot in map.pads.indices) {
            val multiplier = when (map.terrain(slot)) {
                Terrain.ALTAR -> 1.30f
                Terrain.TERRACE -> 1.20f
                else -> 1f
            }
            for (type in Tower.entries) for (branch in Branch.entries) {
                val tower = Fort(type, slot, MAX_LEVEL, map, branch)
                assertEquals((type.damage * multiplier * 1.30f * tower.power).roundToInt(), game.damage(tower))
                assertEquals(game.range(tower, Terrain.PLAIN),game.range(tower))
            }
        }
    }

    @Test fun fillEveryPadAndDefendBothRoadsThroughTheFinale() {
        var battle = Battle(map)
        val slots = listOf(0,4,5,6,7,8,9,2,1,3,15,25,17,27,19,29,14,24,16,26,13,23,12,22,18,28,11,21,10,20)
        val types = listOf(Tower.ARCHER,Tower.SLINGER,Tower.SNARE,Tower.FROST,Tower.POISON,
            Tower.TESLA,Tower.PULSE,Tower.LASER,Tower.GRAVITY,Tower.PLASMA,Tower.RAIL,Tower.CROSSBOW)
        for (wave in 1..LAST_WAVE) {
            assertEquals(wave, battle.wave)
            if (battle.phase == Phase.DISCOVER) battle.research(when (wave) {
                5,13 -> Discovery.GOLD
                9 -> Discovery.RANGE
                else -> Discovery.POWER
            })
            val limit = when {
                wave < FUTURE_WAVE -> minOf(3 + 2*battle.era,7)
                wave < 19 -> types.size
                else -> slots.size
            }
            for (i in 0 until limit) {
                if (battle.forts[slots[i]] == null) battle.build(slots[i],types[i % types.size])
            }
            if (wave >= FUTURE_WAVE) for (i in listOf(2,3,1,8,9)) {
                val tower = battle.forts[i] ?: continue
                while (!tower.maxed && battle.coins >= tower.upgradeCost) assertTrue(battle.upgrade(i))
            }
            val maxLevel = if (wave < FUTURE_WAVE) 3 else if (wave < 19) 2 else MAX_LEVEL
            for (level in 1 until maxLevel) for (i in slots) {
                val tower = battle.forts[i] ?: continue
                if (wave < FUTURE_WAVE && tower.type.era != battle.era) continue
                if (tower.level == level) battle.upgrade(i)
            }
            battle.selectObjective(if (battle.lives < MAX_LIVES) Objective.REPAIR else Objective.WALL)
            battle.start()
            for (frame in 0..6000) {
                if (battle.phase != Phase.FIGHT) break
                if (frame == 800) battle.command(Order.REACH)
                if (wave == LAST_WAVE && frame == 850) {
                    battle = Battle.load(battle.save())
                    assertEquals(30, battle.forts.count { it != null })
                    assertEquals(Tower.entries.toSet(), battle.forts.map { it!!.type }.toSet())
                }
                battle.tick(1f/60)
            }
            assertNotEquals("Wave $wave",Phase.LOST,battle.phase)
        }
        assertEquals(Phase.WON,battle.phase)
    }

    @Test fun bonusesSurviveSalesUpgradesAndReloads() {
        for (i in map.pads.indices) {
            val game = Battle(map)
            if (i == map.firstSlot) assertTrue(game.sell(i))
            assertTrue(game.build(i,Tower.ARCHER))
            val expected = when (map.terrain(i)) {
                Terrain.ALTAR -> 14
                Terrain.TERRACE -> 13
                else -> 11
            }
            assertEquals(expected, game.damage(game.forts[i]!!))
            assertTrue(game.upgrade(i, Branch.PIERCE))
            val before = game.damage(game.forts[i]!!)
            val restored = Battle.load(game.save())
            assertEquals(map, restored.field)
            assertEquals(before, restored.damage(restored.forts[i]!!))
            assertTrue(restored.sell(i))
            assertTrue(restored.build(i,Tower.ARCHER))
            assertEquals(expected, restored.damage(restored.forts[i]!!))
        }
    }
}

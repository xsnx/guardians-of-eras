package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class RegionTest {
    @Test fun twelveDifferentBattlefields() {
        assertEquals(12,Field.entries.distinctBy { it.roads }.size)
        assertEquals(6,Field.entries.count { it.dual })
        assertEquals(1,Field.entries.count { it.roads.size == 3 })
        val issues = mutableListOf<String>()
        for (map in Field.entries) {
            val game = Battle(map)
            assertNotNull(game.forts[map.firstSlot])
            for (lane in map.roads.indices) {
                val road = map.roads[lane]
                assertTrue(road.first().x !in 0f..map.width || road.first().y < 0)
                assertTrue(road.zipWithNext().all { (a,b) -> a.distance(b) < 1.1f })
                assertTrue(road.last().distance(map.roads.first().last()) < 2)
            }
            for ((i,p) in map.pads.withIndex()) {
                assertTrue(p.x in 85f..map.width-85 && p.y in 150f..map.height-70)
                val range = game.range(Fort(Tower.PULSE,i,field=map))
                val distance = map.roads.minOf { road -> road.minOf { p.distance(it) } }
                if (distance >= range || distance < 70) issues.add("$map slot $i at $distance / $range")
                if (map.pads.take(i).any { it.distance(p)<170 }) issues.add("$map overlap at $i")
            }
        }
        assertTrue(issues.joinToString(),issues.isEmpty())
    }

    @Test fun restoreEveryBattleInProgress() {
        for (field in Field.entries) {
            val game = Battle(field)
            game.start()
            repeat(120) { game.tick(1f/60) }
            val saved = game.save()
            val restored = Battle.load(saved)
            assertEquals(field,restored.field)
            assertEquals(Phase.FIGHT,restored.phase)
            assertArrayEquals(saved,restored.save())
            for (enemy in restored.enemies) assertSame(field.roads[enemy.lane],enemy.road)
        }
    }

    @Test fun completeOneAndTwoRoadMapsOnEveryDifficulty() {
        val plans = mapOf(
            Field.VALLEY to listOf(4,5,3,6,2,7,0,1,8,9),
            Field.FORK to listOf(10,11,13,9,14,15,5,8,16,6,7,18),
            Field.AUTUMN to listOf(4,5,7,2,6,9,3,8,1,0,10),
            Field.ICE to listOf(6,5,7,2,10,3,4,0,9,8,1,11,12),
            Field.DUNES to listOf(4,0,2,6,8,1,3,5,7,9,12,11,10),
            Field.AMETHYST to listOf(5,6,8,11,1,7,4,9,10,2,3,12,13,0),
            Field.LAGOON to listOf(7,8,5,10,4,6,1,2,9,12,0,3,11,13),
            Field.EMBER to listOf(4,8,7,5,1,2,6,10,9,0,3,11),
            Field.SAKURA to listOf(6,8,4,5,12,7,13,9,10,11,1,2,3,0,14),
            Field.MOON to listOf(12,13,10,11,7,8,4,5,14,15,1,2,0,3,6,9),
            Field.TEMPLE to listOf(0, 4, 5, 6, 7, 8, 9, 2, 1, 3, 15, 25, 17, 27, 19, 29)
        )
        val failures = mutableListOf<String>()
        for (difficulty in Difficulty.entries) for ((map,slots) in plans) {
            val game = Battle(map, difficulty)
            for (wave in 1..LAST_WAVE) {
                assertEquals(wave, game.wave)
                assertEquals(map.invasion(wave, difficulty), game.arrivals)
                if (game.phase == Phase.DISCOVER) game.research(when (wave) {
                    5 -> Discovery.GOLD
                    9 -> Discovery.RANGE
                    else -> Discovery.POWER
                })
                val type = listOf(Tower.ARCHER,Tower.CROSSBOW,Tower.TESLA,Tower.LASER)[game.era]
                for (i in slots.take(if (game.era == 3) slots.size else 3+game.era*2)) {
                    if (game.forts[i] == null) game.build(i,type)
                    // Keep the opening choke points useful against Nightmare's late waves.
                    if (difficulty == Difficulty.NIGHTMARE && type == Tower.LASER &&
                        game.forts[i]?.type == Tower.ARCHER) game.evolve(i, Tower.LASER)
                }
                // Spend late-wave income on stronger towers as more titans arrive.
                val upgrades = when {
                    wave <= 30 -> 2
                    wave <= 40 || difficulty == Difficulty.EASY -> 3
                    difficulty == Difficulty.NORMAL -> 4
                    else -> MAX_UPGRADES
                }
                for (level in 1..upgrades) for (i in slots) {
                    val fort = game.forts[i] ?: continue
                    if (fort.type == type && fort.level == level) game.upgrade(i)
                }
                game.selectObjective(if (game.lives < MAX_LIVES) Objective.REPAIR else Objective.WALL)
                game.start()
                for (step in 0..7200) {
                    if (game.phase != Phase.FIGHT) break
                    if (step == 790) game.command(Order.REACH)
                    game.tick(1f/60)
                }
                assertNotEquals("$difficulty $map stalled at $wave",Phase.FIGHT,game.phase)
                if (game.phase == Phase.LOST) break
            }
            if (game.phase != Phase.WON) failures.add("$difficulty $map wave ${game.wave}")
        }
        assertTrue(failures.joinToString(),failures.isEmpty())
    }
}

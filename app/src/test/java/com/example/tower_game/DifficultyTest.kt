package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class DifficultyTest {
    private val dt = 1f / 60

    @Test fun allModesHaveSeparateCampaignsAndResumeMidWave() {
        val keys = mutableSetOf<String>()
        for (field in Field.entries) for (mode in Difficulty.entries) {
            assertTrue(keys.add(mode.saveKey(field)))
            if (mode == Difficulty.NORMAL) assertEquals("campaign.${field.name}", mode.saveKey(field))
            val game = Battle(field, mode)
            game.start()
            repeat(101) { game.tick(dt) }
            val saved = game.save()
            val copy = Battle.load(saved)
            assertEquals(mode, copy.difficulty)
            assertEquals(field, copy.field)
            assertEquals(game.arrivals, copy.arrivals)
            assertArrayEquals(saved, copy.save())
            repeat(240) {
                game.tick(dt)
                copy.tick(dt)
            }
            assertArrayEquals(game.save(), copy.save())
        }
        assertEquals(48, keys.size)
    }

    @Test fun saveOrdinalsStayCompatibleWhenAddingNightmare() {
        assertEquals(listOf(Difficulty.EASY, Difficulty.NORMAL, Difficulty.HARD, Difficulty.NIGHTMARE),
            Difficulty.entries)
        assertEquals("campaign.VALLEY.NIGHTMARE", Difficulty.NIGHTMARE.saveKey(Field.VALLEY))
    }

    @Test fun increasingDifficultyChangesRealHealthAndSpawnTimes() {
        val games = Difficulty.entries.map { Battle(Field.VALLEY, it).apply { start() } }
        for (g in games) {
            g.tick(dt)
            assertEquals(waveSpec(1).health(Mob.GOBLIN, g.difficulty), g.enemies.single().hp)
        }
        assertEquals(listOf(21,26,33,42), games.map { it.enemies.single().hp })
        repeat(44) { games.forEach { it.tick(dt) } }
        assertEquals(listOf(1,1,1,2), games.map { it.spawned })
        repeat(11) { games.forEach { it.tick(dt) } }
        assertEquals(listOf(1,1,2,2), games.map { it.spawned })
        repeat(9) { games.forEach { it.tick(dt) } }
        assertEquals(listOf(1,2,2,2), games.map { it.spawned })
        assertEquals(listOf(67,76,85,94), Difficulty.entries.map { troopCount(50, it) })
    }

    @Test fun everyRoadHasTheRightBossesAndSpecialistsAcrossAllModes() {
        assertEquals(8, Mob.entries.size)
        for (field in Field.entries) for (mode in Difficulty.entries) {
            val first = mutableMapOf<Mob,Int>()
            var previous = 0
            for (wave in 1..LAST_WAVE) {
                val plan = field.invasion(wave, mode)
                val regulars = troopCount(wave, mode)
                assertTrue(regulars > previous)
                previous = regulars
                assertEquals(regulars + field.bossesAt(wave), plan.size)
                assertEquals(field.roads.indices.toSet(), plan.map { it.lane }.toSet())
                val bosses = plan.filter { it.mob == Mob.GOLEM }
                assertEquals(field.bossesAt(wave), bosses.size)
                if (bosses.size > 1) assertEquals(field.roads.indices.toSet(), bosses.map { it.lane }.toSet())
                for (entry in plan) first.putIfAbsent(entry.mob, wave)
                if (wave > 1) {
                    // Temporary armor buffs are separate from base health progression.
                    assertTrue(waveSpec(wave).hp > waveSpec(wave-1).hp)
                    assertTrue(waveSpec(wave).health(Mob.GOBLIN, mode) > waveSpec(wave-1).health(Mob.GOBLIN, mode))
                }
                if (wave == LAST_WAVE) assertEquals(Mob.entries.toSet(), plan.map { it.mob }.toSet())
            }
            assertEquals(Mob.entries.associateWith { it.firstWave }, first)
        }
    }

    @Test fun shamanAuraRespectsRangePoisonAndTheSavedPulse() {
        val bytes = checkNotNull(javaClass.getResourceAsStream("/legacy-saves/won30legacy.bin")).use { it.readBytes() }
        val game = Battle.load(bytes)
        assertEquals(Difficulty.NORMAL, game.difficulty)
        game.research(Discovery.POWER)
        game.forts.fill(null)
        game.start()
        repeat(100) { game.tick(dt) }
        fun unit(id: Int, kind: Mob, dist: Float) = Enemy(id, kind, 1000, 500, dist, field = game.field)
        game.enemies.addAll(listOf(
            unit(20, Mob.SHAMAN, 500f), unit(21, Mob.SHAMAN, 510f),
            unit(22, Mob.ORC, 545f), unit(23, Mob.BEETLE, 550f), unit(24, Mob.GOLEM, 850f)))
        fun pulse(poisonHealers: Boolean): Battle {
            val restored = Battle.load(game.save())
            for (e in restored.enemies) if (e.id == 23 || (poisonHealers && e.kind == Mob.SHAMAN)) {
                e.poisonTicks = 4
                e.poisonTimer = .5f
            }
            repeat(22) { restored.tick(dt) }
            return restored
        }
        val healed = pulse(false).enemies.associateBy { it.id }
        assertEquals(550, healed.getValue(22).hp)
        assertEquals(500, healed.getValue(23).hp)
        assertEquals(500, healed.getValue(24).hp)
        assertEquals(500, pulse(true).enemies.first { it.id == 22 }.hp)
    }
}

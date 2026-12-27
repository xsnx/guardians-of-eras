package com.example.tower_game

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.*
import org.junit.Test

class CampaignTest {
    private val dt = 1f/60

    private fun finish(game: Battle) {
        game.start()
        repeat(5400) {
            if (game.phase != Phase.FIGHT) return
            game.tick(dt)
        }
        fail("Wave stalled")
    }

    private fun defended(): Battle = Battle().apply {
        build(3,Tower.ARCHER)
        build(5,Tower.ARCHER)
    }

    @Test fun allWavesHaveValidRulesAndForecast() {
        assertEquals(50,LAST_WAVE)
        for (wave in 1..LAST_WAVE) {
            val spec = waveSpec(wave)
            assertTrue(Tower.quickBar[eraAt(wave)].isNotEmpty())
            for (field in Field.entries) {
                val plan = field.invasion(wave)
                for ((i,arrival) in plan.withIndex()) {
                    assertTrue(spec.interval(i,wave) > 0)
                    assertTrue(spec.health(arrival.mob) > 0)
                    assertTrue(arrival.lane in field.roads.indices)
                }
                assertEquals(troopCount(wave) + field.bossesAt(wave), plan.size)
                assertEquals(field.bossesAt(wave), plan.count { it.mob == Mob.GOLEM })
                if (wave == 30 || wave == LAST_WAVE) {
                    val bosses = plan.filter { it.mob == Mob.GOLEM }
                    assertEquals(if (field == Field.STORMGATE) 3 else 2,bosses.size)
                    assertEquals(field.roads.indices.toSet(),bosses.map { it.lane }.toSet())
                }
            }
        }
        val conditions = Field.entries.flatMap { field -> (1..LAST_WAVE).map { field.conditionAt(it) } }
        assertEquals(Condition.entries.toSet(),conditions.toSet())
    }

    @Test fun laterWavesMatchTheirScoutingReports() {
        for (field in Field.entries) {
            for (wave in listOf(33, 39, 47)) {
                assertEquals(Condition.VANGUARD,field.conditionAt(wave))
                val group = field.invasion(wave).map { it.mob }
                assertEquals(listOf(Mob.ORC, Mob.GOBLIN, Mob.FOX), group.distinct())
                assertTrue(group.take(group.size/3).all { it == Mob.ORC })
                assertTrue(group.takeLast(group.size/3).all { it == Mob.FOX })
            }
            for (wave in listOf(36, 44)) {
                assertEquals(Condition.RAM,field.conditionAt(wave))
                assertEquals(Mob.GOLEM,field.invasion(wave).first().mob)
                assertEquals(1,field.bossesAt(wave))
            }
        }
        for (wave in listOf(35, 40, 49)) {
            val spec = waveSpec(wave)
            assertEquals(Condition.SURGE, spec.condition)
            val start = troopCount(wave) * 2 / 3
            assertEquals(spec.interval(0, wave), spec.interval(start - 2, wave), 0f)
            assertEquals(spec.interval(0, wave) / 2, spec.interval(start - 1, wave), 0f)
        }
        for (wave in 31..50) assertTrue(waveSpec(wave).hp > waveSpec(wave-1).hp)
    }

    // Both samples come from the same Ice Canyon campaign, before and after the win.
    @Test fun wave30WinAndInProgressSaveContinueWithTheSameReward() {
        fun legacy(name: String) = Battle.load(
            checkNotNull(javaClass.getResourceAsStream("/legacy-saves/$name.bin")).use { it.readBytes() })
        val won = legacy("won30legacy")
        val active = Battle.load(legacy("mid30legacy").save())
        assertEquals(30, active.wave)
        assertEquals(Phase.FIGHT, active.phase)
        assertEquals(40, active.arrivals.size)
        assertEquals(2, active.arrivals.count { it.mob == Mob.GOLEM })
        finish(active)
        for (game in listOf(won, active)) {
            assertEquals(Field.ICE, game.field)
            assertEquals(31, game.wave)
            assertEquals(Difficulty.NORMAL, game.difficulty)
            assertEquals(Field.ICE.invasion(31), game.arrivals)
            assertTrue(game.arrivals.any { it.mob == Mob.TITAN })
            assertEquals(Phase.DISCOVER, game.phase)
            assertEquals(543, game.coins)
            assertEquals(15, game.lives)
            assertEquals(0, game.spawned)
            assertEquals(12, game.forts.count { it != null })
            assertArrayEquals(intArrayOf(5,1,1),game.bonuses)
            game.research(Discovery.POWER)
            val copy = Battle.load(game.save())
            assertEquals(Phase.READY, copy.phase)
            assertEquals(90, copy.bonusTotal(Discovery.POWER))
            assertEquals(543, copy.coins)
            finish(copy)
            assertEquals(32, copy.wave)
        }
    }

    @Test fun goalsAreOptionalAndPaidOnce() {
        val reference = defended()
        finish(reference)
        for (goal in Objective.entries) {
            val game = defended()
            game.selectObjective(goal)
            game.start()
            game.selectObjective(Objective.SILENCE)
            assertEquals(goal,game.objective)
            val restored = Battle.load(game.save())
            finish(restored)
            assertEquals(reference.coins + goal.coins, restored.coins)
            assertEquals(MAX_LIVES,restored.lives)
            assertEquals(2,restored.wave)
            assertNull(restored.objective)
            val after = Battle.load(restored.save())
            after.tick(dt)
            assertEquals(restored.coins,after.coins)
        }
    }

    @Test fun failedGoalDoesNotBlockCommandsOrPurchases() {
        val game = defended()
        game.selectObjective(Objective.SILENCE)
        game.start()
        assertTrue(game.command(Order.FREEZE))
        assertTrue(Battle.load(game.save()).failed)
        finish(game)
        val reference = defended()
        finish(reference)
        assertEquals(reference.coins,game.coins)
        game.selectObjective(Objective.REPAIR)
        game.start()
        assertFalse(game.build(4,Tower.ARCHER))
        assertFalse(game.failed)
        assertTrue(game.upgrade(4))
        assertTrue(game.failed)
        assertTrue(game.sell(4))
    }

    @Test fun wallRequiresNoLeaksAndRepairOnlyAppliesOnSurvival() {
        fun unguarded(goal: Objective): Battle {
            val game = Battle()
            game.sell(4)
            game.selectObjective(goal)
            finish(game)
            return game
        }
        val wall = unguarded(Objective.WALL)
        val repair = unguarded(Objective.REPAIR)
        assertEquals(6,wall.lives)
        assertEquals(8,repair.lives)
        assertEquals(wall.coins,repair.coins)
        repair.selectObjective(Objective.REPAIR)
        finish(repair)
        assertEquals(Phase.LOST,repair.phase)
        assertEquals(0,repair.lives)
    }

    // Early campaigns stored a win after wave 16, with its reward already credited.
    private fun oldVictory(): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(3)
            out.writeInt(Field.FORK.ordinal)
            out.writeInt(-1)
            out.writeFloat(0f)
            for (value in listOf(7,350,16,Phase.WON.ordinal,25)) out.writeInt(value)
            out.writeFloat(-1f)
            repeat(3) { out.writeInt(1) }
            repeat(19) { out.writeInt(-1) }
            out.writeInt(Tower.LASER.ordinal)
            out.writeInt(3)
            out.writeFloat(.1f)
            out.writeInt(22)
            out.writeInt(3)
            out.writeInt(Priority.FAST.ordinal)
            out.writeInt(0)
        }
        return bytes.toByteArray()
    }

    @Test fun oldVictoryExtendsSameCampaignWithoutRepaying() {
        val game = Battle.load(oldVictory())
        assertEquals(17,game.wave)
        assertEquals(Phase.DISCOVER,game.phase)
        assertEquals(0,game.spawned)
        assertEquals(Priority.FAST,game.forts[19]!!.priority)
        assertEquals(350,game.coins)
        assertEquals(7,game.lives)
        game.research(Discovery.POWER)
        val copy = Battle.load(game.save())
        assertEquals(Phase.READY,copy.phase)
        assertEquals(17,copy.wave)
        assertEquals(4,copy.bonuses.sum())
    }

    @Test fun healingIsSuppressedByPoisonAndTimerSurvivesSaving() {
        val game = Battle.load(oldVictory())
        game.research(Discovery.RANGE)
        game.start()
        assertEquals(Condition.HEAL,game.condition)
        repeat(90) { game.tick(dt) }
        assertTrue(game.enemies.size >= 2)
        for (e in game.enemies.take(2)) e.hp = 100
        game.enemies[1].apply {
            poisonTicks = 2
            poisonDamage = 5
            poisonTimer = .25f
        }
        val saved = Battle.load(game.save())
        repeat(32) { saved.tick(dt) }
        assertTrue(saved.enemies[0].hp > 100)
        assertEquals(95,saved.enemies[1].hp)
    }
}

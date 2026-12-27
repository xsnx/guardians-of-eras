package com.example.tower_game

import kotlin.math.roundToInt
import org.junit.Assert.*
import org.junit.Test

class BonusTest {
    @Test fun bonusesSurviveAllFollowingWavesAndReloads() {
        var battle = Battle()
        // Keep the focus on rewards and round transitions, including the final wave.
        // Leave the starting tower intact and reserve a pad for a later purchase.
        for (i in battle.forts.indices) {
            if (i != 2 && battle.forts[i] == null) {
                battle.forts[i] = Fort(Tower.LASER, i, MAX_LEVEL, branch = Branch.PIERCE)
            }
        }
        val picks = mapOf(5 to Discovery.GOLD, 9 to Discovery.RANGE, 13 to Discovery.POWER,
            17 to Discovery.GOLD, 21 to Discovery.RANGE, 25 to Discovery.POWER, 29 to Discovery.GOLD,
            31 to Discovery.POWER, 33 to Discovery.RANGE, 37 to Discovery.GOLD,
            41 to Discovery.POWER, 45 to Discovery.RANGE, 49 to Discovery.GOLD)
        var income = 0
        var optics = 0
        var power = 0
        for (wave in 1..LAST_WAVE) {
            assertEquals(wave, battle.wave)
            battle = Battle.load(battle.save())
            val choice = picks[wave]
            if (choice != null) {
                assertEquals(Phase.DISCOVER, battle.phase)
                val before = battle.coins
                battle.research(choice)
                when (choice) {
                    Discovery.GOLD -> income += 20
                    Discovery.RANGE -> optics += 10
                    Discovery.POWER -> power += 15
                }
                battle = Battle.load(battle.save())
                battle.research(choice) // A reload cannot duplicate the choice or the cash grant.
                assertEquals(before + if (choice == Discovery.GOLD) 160 else 0, battle.coins)
            }
            if (wave == 14) {
                assertTrue(battle.build(2,Tower.ARCHER))
                assertTrue(battle.upgrade(2,Branch.AREA))
            }
            assertEquals(Phase.READY,battle.phase)
            assertEquals(wave >= 5,battle.hasBonuses)
            assertEquals(30+income,battle.bonus)
            assertEquals(power,battle.bonusTotal(Discovery.POWER))
            assertEquals(optics,battle.bonusTotal(Discovery.RANGE))
            assertEquals(income,battle.bonusTotal(Discovery.GOLD))
            val before = battle.coins
            val bounty = battle.arrivals.sumOf { battle.bounty(it.mob) }
            battle.start()
            for (slot in listOf(4,2)) {
                val fort = battle.forts[slot] ?: continue
                val visible = if (battle.condition == Condition.FOG) .88f else 1f
                val radius = 252f * (1f + .06f*fort.rank) * (1f + optics/100f) * visible
                assertEquals(radius.roundToInt(),battle.range(fort))
                assertEquals((11f * (1f + power/100f) * fort.power).roundToInt(),battle.damage(fort))
            }
            for (frame in 0..5400) {
                if (battle.phase != Phase.FIGHT) break
                battle.tick(1f/60)
                if (frame == 150) battle = Battle.load(battle.save())
            }
            assertEquals(MAX_LIVES,battle.lives)
            assertEquals("Wave $wave",before+bounty+30+income,battle.coins)
        }
        assertEquals(Phase.WON,battle.phase)
        assertEquals(100,battle.bonusTotal(Discovery.GOLD))
        assertEquals(60,battle.bonusTotal(Discovery.POWER))
        assertEquals(40,battle.bonusTotal(Discovery.RANGE))
        val won = Battle.load(battle.save())
        assertEquals(50, won.wave)
        assertEquals(Phase.WON, won.phase)
        assertEquals(battle.coins, won.coins)
        assertFalse(Battle().hasBonuses)
        assertFalse(Battle(Field.ICE).hasBonuses)
    }
}

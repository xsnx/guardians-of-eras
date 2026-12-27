package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class TowerTest {
    private val dt = 1f / 60

    // Place a group on the first straight and use the real combat loop.
    private fun fight(type: Tower, vararg foes: Enemy): Battle {
        val game = Battle()
        game.forts[4] = null
        game.forts[0] = Fort(type, 0)
        game.start()
        game.enemies.addAll(foes)
        game.tick(dt)
        return game
    }

    private fun mob(distance: Int, kind: Mob = Mob.GOBLIN, health: Int = 1000) =
        Enemy(distance, kind, health, distance = distance.toFloat())

    @Test fun shellResistsOrdinaryImpactsButPiercingAndPoisonBypassIt() {
        val armored = mob(440, Mob.BEETLE)
        fight(Tower.SLINGER, armored)
        assertEquals(979, armored.hp)
        val pierced = mob(440, Mob.BEETLE)
        fight(Tower.ARCHER, pierced)
        assertEquals(989, pierced.hp)
        val poisoned = mob(440, Mob.BEETLE)
        val game = fight(Tower.POISON, poisoned)
        game.forts[0] = null
        assertEquals(988, poisoned.hp)
        repeat(125) { game.tick(dt) }
        assertEquals(988 - 4*Tower.POISON.damage, poisoned.hp)
    }

    @Test fun resistantEnemiesStillHaveCounters() {
        val wolf = mob(440, Mob.WOLF)
        val game = fight(Tower.FROST, wolf)
        assertEquals(20, wolf.slowPercent)
        val start = wolf.distance
        game.tick(dt)
        assertEquals(start + .8f*Mob.WOLF.speed*dt, wolf.distance, .01f)
        assertTrue(game.command(Order.FREEZE))
        val frozen = wolf.distance
        game.tick(dt)
        assertEquals(frozen, wolf.distance, 0f)
        val titan = mob(440, Mob.TITAN)
        fight(Tower.GRAVITY, titan)
        assertTrue(titan.distance > 440f)
        assertTrue(titan.hp < titan.maxHp && titan.chill > 0f)
    }

    @Test fun areaAndPulseHaveDifferentCenters() {
        for (tower in listOf(Tower.SLINGER, Tower.PULSE)) {
            val a = mob(580)
            val b = mob(520)
            val c = mob(310)
            val far = mob(80)
            fight(tower, a, b, c, far)
            assertEquals(1000 - tower.damage, a.hp)
            assertEquals(a.hp, b.hp)
            assertEquals(if (tower == Tower.PULSE) a.hp else 1000, c.hp)
            assertEquals(1000, far.hp)
        }
    }

    @Test fun plasmaPrefersStrongEnemiesAndDoublesBossDamage() {
        val a = mob(580)
        val boss = mob(420, Mob.GOLEM, 3000)
        fight(Tower.PLASMA, a, boss)
        assertEquals(1000, a.hp)
        assertEquals(3000 - 2*Tower.PLASMA.damage, boss.hp)
    }

    @Test fun gravityCannotPermanentlyTrapTargets() {
        val boss = mob(440, Mob.GOLEM)
        val a = mob(460)
        val game = fight(Tower.GRAVITY, a, boss)
        assertTrue(a.distance in 348f..352f)
        assertTrue(boss.distance in 395f..399f)
        val saved = Battle.load(game.save())
        saved.forts[0]!!.cooldown = 0f
        saved.tick(dt)
        assertTrue(saved.enemies.first().distance > a.distance)
    }

    @Test fun poisonAndIceOutlastTowerAndSurviveSave() {
        val a = mob(410)
        val b = mob(460)
        val game = fight(Tower.FROST, a, b)
        assertTrue(a.chill > 0 && b.chill > 0)
        game.forts[0] = Fort(Tower.POISON, 0)
        game.tick(dt)
        assertEquals(4, b.poisonTicks)
        game.forts[0] = null
        val copy = Battle.load(game.save())
        val victim = copy.enemies[1]
        val pos = victim.distance
        copy.tick(dt)
        assertEquals(pos + dt*Mob.GOBLIN.speed*.6f, victim.distance, .01f)
        repeat(130) { copy.tick(dt) }
        assertEquals(0f, victim.chill, 0f)
        assertEquals(0, victim.poisonTicks)
        assertEquals(1000 - Tower.FROST.damage - 5*Tower.POISON.damage, victim.hp)
    }

    @Test fun buildTheEntireArsenalDuringOneCampaign() {
        val game=Battle(Field.ICE)
        assertEquals(12,Tower.catalog.distinct().size)
        assertEquals(12,Tower.catalog.map { it.sprite }.distinct().size)
        val slots=listOf(6,5,7,2,10,3,4,0,9,8,1,11,12)
        val order=listOf(Tower.ARCHER)+Tower.catalog.filter { it!=Tower.ARCHER }
        for(wave in 1..LAST_WAVE) {
            assertEquals(wave,game.wave)
            if(game.phase==Phase.DISCOVER) game.research(if(wave<=13) Discovery.GOLD else Discovery.POWER)
            for((i,type) in order.withIndex()) {
                if(game.forts[slots[i]]!=null) continue
                val allowed=type.unlockWave<=wave && game.coins>=type.cost
                assertEquals(allowed,game.build(slots[i],type))
            }
            // Save for Helios instead of spending its next upgrade on cheap towers.
            if(wave>=17) for(slot in listOf(11,6,0)) {
                val fort=game.forts[slot] ?: continue
                while(!fort.maxed && game.coins>=fort.upgradeCost) {
                    assertTrue(game.upgrade(slot,fort.type.role))
                }
            }
            val limit=when {
                wave<13 -> 3
                wave<17 || game.forts[11]?.maxed!=true -> 1
                else -> MAX_LEVEL
            }
            for(level in 1 until limit) for(i in slots) {
                val fort=game.forts[i] ?: continue
                if(fort.level!=level) continue
                if(wave<13 && fort.type.era!=game.era) continue
                game.upgrade(i,fort.type.role)
            }
            game.selectObjective(if(game.lives<MAX_LIVES) Objective.REPAIR else Objective.WALL)
            game.start()
            for(frame in 0..5400) {
                if(game.phase!=Phase.FIGHT) break
                if(frame==790) game.command(Order.REACH)
                game.tick(dt)
            }
            assertNotEquals("Lost wave $wave",Phase.LOST,game.phase)
        }
        assertEquals(Tower.entries.toSet(),game.forts.mapNotNull { it?.type }.toSet())
        assertTrue(game.forts.filterNotNull().any { it.type==Tower.LASER && it.maxed })
        assertEquals(Phase.WON,game.phase)
    }
}

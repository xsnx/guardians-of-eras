package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class TacticsTest {
    private val dt = 1f/60

    @Test fun roadsMeetAndAllPadsCoverTheRoad() {
        val map = Field.FORK
        assertEquals(20, map.pads.size)
        val (west,east) = map.roads
        assertTrue(west.first().x < 0 && east.first().x > map.width)
        assertEquals(west.takeLast(1200), east.takeLast(1200))
        val game = Battle(map)
        for ((i,p) in map.pads.withIndex()) {
            val radius = game.range(Fort(Tower.PULSE,i,field = map))
            assertTrue("No road near $p", map.roads.any { road -> road.any { it.distance(p) < radius } })
        }
        for (wave in 1..LAST_WAVE) {
            val arrivals = map.invasion(wave)
            assertEquals(setOf(0,1), arrivals.map { it.lane }.toSet())
            assertEquals(if (wave == 30 || wave == 50) 2 else if (wave%4 == 0) 1 else 0, arrivals.count { it.mob == Mob.GOLEM })
        }
    }

    @Test fun saveDuringFreeze() {
        val game = Battle(Field.FORK)
        assertFalse(game.command(Order.FREEZE))
        game.build(19, Tower.ARCHER)
        game.forts[19]!!.priority = Priority.FAST
        game.start()
        repeat(155) { game.tick(dt) }
        assertTrue(game.command(Order.FREEZE))
        assertFalse(game.command(Order.REACH))
        repeat(30) { game.tick(dt) }
        val copy = Battle.load(game.save())
        assertArrayEquals(game.save(),copy.save())
        assertEquals(Field.FORK,copy.field)
        assertEquals(Priority.FAST,copy.forts[19]!!.priority)
        val dist = copy.enemies[0].distance
        repeat(90) { copy.tick(dt) }
        assertEquals(dist,copy.enemies[0].distance,0f)
        repeat(150) { copy.tick(dt) }
        assertTrue(copy.enemies[0].distance > dist)
        assertNull(copy.activeOrder)
        assertFalse(copy.command(Order.RALLY))
    }

    @Test fun priorityChangesTarget() {
        for ((priority,expected) in mapOf(Priority.STRONG to 1, Priority.WEAK to 2,
            Priority.FAST to 3, Priority.FIRST to 4)) {
            val game = Battle()
            game.sell(4)
            game.build(0,Tower.ARCHER)
            val fort = game.forts[0]!!
            fort.priority = priority
            game.start()
            for (id in 1..4) game.enemies.add(Enemy(id,
                if (id == 3) Mob.FOX else Mob.GOBLIN, listOf(0,500,40,130,100)[id],
                distance = 320f+id*40))
            game.tick(dt)
            assertEquals(expected,fort.focus)
        }
    }

    @Test fun frozenTargetsTakeExtraStoneDamage() {
        for (frozen in listOf(false, true)) {
            val game = Battle()
            game.build(0,Tower.SLINGER)
            game.start()
            val foe = Enemy(20,Mob.ORC,1000,distance=420f)
            game.enemies.add(foe)
            if (frozen) game.command(Order.FREEZE)
            game.tick(dt)
            assertEquals(if (frozen) 955 else 970,foe.hp)
        }
    }

    @Test fun highGroundAndOrders() {
        val game = Battle(Field.FORK)
        assertTrue(game.build(2,Tower.ARCHER))
        assertTrue(game.build(3,Tower.ARCHER))
        assertTrue(game.damage(game.forts[2]!!) > game.damage(game.forts[10]!!))
        val lookout = game.forts[3]!!
        val normal = game.range(lookout)
        assertTrue(normal > game.range(game.forts[10]!!))
        game.start()
        assertTrue(game.command(Order.REACH))
        assertEquals(1.5f * normal, game.range(lookout).toFloat(), 1f)
        repeat(550) { game.tick(dt) }
        assertEquals(normal,game.range(lookout))
    }

    @Test fun mergedDefense() = campaign(false)
    @Test fun splitDefense() = campaign(true)

    private fun campaign(split: Boolean) {
        val game = Battle(Field.FORK)
        val slots = if (split) listOf(10,2,4,13,5,8,11,14,9,3,0,1)
                    else listOf(10,11,13,9,14,15,5,8,16,6,7,18)
        for (wave in 1..LAST_WAVE) {
            if (game.phase == Phase.DISCOVER) game.research(
                if (wave == 5) Discovery.GOLD else if (wave == 9) Discovery.RANGE else Discovery.POWER)
            val type = listOf(Tower.ARCHER,Tower.CROSSBOW,Tower.TESLA,Tower.LASER)[game.era]
            for (i in 0 until (if (split && game.era == 0) 4 else 3+game.era*3)) {
                val slot = slots[i]
                if (game.forts[slot] == null) game.build(slot,if (i == 3 && !split) Tower.FROST else type)
            }
            // Budget for the second group of titans after wave 40.
            val targetLevel = when {
                split && wave > 45 -> MAX_LEVEL
                wave > 40 -> 5
                wave > 30 -> 4
                else -> 3
            }
            for (level in 1 until targetLevel) for (slot in slots) {
                val f = game.forts[slot] ?: continue
                if (f.level == level && f.type == type) game.upgrade(slot)
            }
            if (split && game.lives < MAX_LIVES) game.selectObjective(Objective.REPAIR)
            if (split && wave >= 26) game.build(if (wave % 2 == 0) 6 else 7,Tower.PLASMA)
            game.start()
            for (step in 0..7200) {
                if (game.phase != Phase.FIGHT) break
                if (step == (if (split) 630 else 960)) assertTrue(game.command(if (split) Order.REACH else Order.RALLY))
                game.tick(dt)
            }
            assertNotEquals("Stalled $wave",Phase.FIGHT,game.phase)
            assertNotEquals("Lost $wave",Phase.LOST,game.phase)
        }
        assertEquals(Phase.WON,game.phase)
    }
}

package com.example.tower_game

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.*
import org.junit.Test

class ArsenalTest {
    // Legacy save with one existing archer on a late wave and a banked treasury.
    private fun oldSave(level:Int=1): Battle {
        val bytes=ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(4)
            out.writeInt(-1)
            out.writeBoolean(false)
            out.writeFloat(2f)
            out.writeUTF("")
            out.writeInt(Field.VALLEY.ordinal)
            out.writeInt(-1)
            out.writeFloat(0f)
            for(v in listOf(15,10000,13,Phase.READY.ordinal,0)) out.writeInt(v)
            out.writeFloat(0f)
            repeat(3) { out.writeInt(0) }
            out.writeInt(Tower.ARCHER.ordinal)
            out.writeInt(level)
            out.writeFloat(.2f)
            out.writeInt(-1)
            out.writeInt(0)
            out.writeInt(Priority.FAST.ordinal)
            repeat(9) { out.writeInt(-1) }
            out.writeInt(0)
        }
        return Battle.load(bytes.toByteArray())
    }

    @Test fun eachEraUnlocksThreeDifferentRoles() {
        repeat(4) { era ->
            val trio=Tower.quickBar[era]
            assertEquals(Branch.entries,trio.map { it.role })
            assertTrue(trio.all { it.unlockWave==1+4*era })
        }
    }

    @Test fun fivePurchasesSurviveReloadAndAnUnspentPointCanGoElsewhere() {
        for(tower in Tower.entries) for(branch in Branch.entries) {
            var game=oldSave()
            assertTrue(game.build(1,tower))
            var cost=tower.cost
            for(rank in 1..5) {
                val original=game.forts[1]!!
                val before=game.damage(original)
                val range=game.range(original)
                val delay=original.delay
                cost+=original.upgradeCost
                assertTrue(game.upgrade(1,branch))
                assertEquals(10000-cost,game.coins)
                val saved=game.save()
                game=Battle.load(saved)
                val upgraded=game.forts[1]!!
                assertEquals(rank,upgraded.rank)
                assertEquals(branch,upgraded.branch)
                assertTrue(game.damage(upgraded)>before)
                assertTrue(game.range(upgraded)>range)
                assertTrue(upgraded.delay<delay)
                val alternate=Battle.load(saved)
                val other=Branch.entries.first { it!=branch }
                assertEquals(rank < MAX_UPGRADES,alternate.upgrade(1,other))
                assertEquals(rank,alternate.forts[1]!!.skills[branch])
                assertEquals(if(rank==MAX_UPGRADES) 0 else 1,alternate.forts[1]!!.skills[other])
                assertArrayEquals(saved,game.save())
            }
            assertEquals(6,game.forts[1]!!.level)
            assertFalse(game.upgrade(1,branch))
            assertTrue(game.sell(1))
            assertEquals(10000-cost+cost*7/10,game.coins)
        }
    }

    @Test fun oldUpgradesKeepTheirLevelAndHaveAnOpenChoice() {
        val game=Battle.load(oldSave(3).save())
        val fort=game.forts[0]!!
        assertEquals(Priority.FAST,fort.priority)
        assertEquals(3,fort.level)
        assertNull(fort.branch)
        assertTrue(game.upgrade(0,Branch.AREA))
        assertEquals(3,fort.rank)
        assertEquals(Branch.AREA,fort.branch)
    }

    private fun fire(type:Tower,path:Branch?,vararg foes:Enemy):Battle {
        val game=Battle()
        game.forts.fill(null)
        game.forts[0]=Fort(type,0,if(path==null) 1 else MAX_LEVEL,branch=path)
        game.start()
        game.enemies.addAll(foes)
        game.tick(1f/60)
        return game
    }
    private fun enemy(d:Int)=Enemy(d,Mob.GOBLIN,50000,distance=d.toFloat())

    @Test fun blastCanHitOutsideTheShootingLine() {
        val main=enemy(560)
        val side=enemy(355)
        val game=fire(Tower.ARCHER,Branch.AREA,main,side)
        val power=game.damage(game.forts[0]!!)
        assertEquals(50000-2*power,main.hp)
        assertEquals(50000-power,side.hp)
    }

    @Test fun slowAndPiercingCombineAndPersist() {
        val main=enemy(501)
        val line=enemy(478)
        val side=enemy(320)
        val game=fire(Tower.RAIL,Branch.SLOW,main,line,side)
        assertEquals(main.hp,line.hp)
        assertTrue(line.hp<line.maxHp)
        assertEquals(side.maxHp,side.hp)
        assertEquals(70,main.slowPercent)
        val copy=Battle.load(game.save())
        val victim=copy.enemies[1]
        assertEquals(3f,victim.chill,.001f)
        val before=victim.distance
        copy.tick(1f/60)
        assertEquals(before+Mob.GOBLIN.speed*.3f/60,victim.distance,.01f)
    }

    @Test fun pierceAddsTargetsAndEveryEraCanSlowAtLevelOne() {
        for(type in Tower.catalog.filter { it.role==Branch.SLOW }) {
            val victim=enemy(455)
            fire(type,null,victim)
            assertTrue(victim.chill>0)
            assertEquals(type.slow,victim.slowPercent)
        }
        for(branch in listOf(null,Branch.PIERCE)) {
            val line=(0..4).map { enemy(480+it*8) }
            fire(Tower.ARCHER,branch,*line.toTypedArray())
            assertEquals(if(branch==null) 2 else 5,line.count { it.hp<it.maxHp })
        }
    }

    @Test fun choiceCannotSpendTwiceOrBreakRepairWhenUnaffordable() {
        val game=Battle()
        game.build(1,Tower.ARCHER)
        game.upgrade(1,Branch.SLOW)
        game.selectObjective(Objective.REPAIR)
        game.start()
        assertFalse(game.upgrade(1,Branch.SLOW))
        assertFalse(game.failed)
        assertEquals(0,game.coins)
    }
}

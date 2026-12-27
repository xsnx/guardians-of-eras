package com.example.tower_game

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.math.roundToInt
import org.junit.Assert.*
import org.junit.Test

class TrainingTest {
    // The old skills format stored one branch ordinal even for five paid upgrades.
    private fun campaign(type: Tower = Tower.ARCHER, wave: Int = 13, rank: Int = 0,
                         path: Branch = type.role, coins: Int = 5000,
                         phase: Phase = Phase.READY, map: Field = Field.VALLEY,
                         mode: Difficulty = Difficulty.NORMAL): Battle {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(6)
            out.writeInt(mode.ordinal)
            out.writeBoolean(false)
            out.writeInt(-1)
            out.writeBoolean(false)
            out.writeFloat(2f)
            out.writeUTF("")
            out.writeInt(map.ordinal)
            out.writeInt(-1)
            out.writeFloat(0f)
            listOf(15,coins,wave,phase.ordinal,0).forEach(out::writeInt)
            out.writeFloat(0f)
            repeat(3) { out.writeInt(0) }
            out.writeInt(type.ordinal)
            out.writeInt(rank+1)
            out.writeInt(if (rank > 0) path.ordinal else -1)
            out.writeFloat(.41f)
            out.writeInt(3)
            out.writeInt(4)
            out.writeInt(Priority.FAST.ordinal)
            repeat(map.pads.size-1) { out.writeInt(-1) }
            out.writeInt(0)
        }
        return Battle.load(bytes.toByteArray())
    }

    @Test fun allLineagesWorkThroughEachEraAndDoNotDependOnSkillChoice() {
        val lines = listOf(
            listOf(Tower.ARCHER,Tower.CROSSBOW,Tower.RAIL,Tower.LASER),
            listOf(Tower.SLINGER,Tower.POISON,Tower.PULSE,Tower.PLASMA),
            listOf(Tower.SNARE,Tower.FROST,Tower.TESLA,Tower.GRAVITY)
        )
        for (line in lines) for (path in Branch.entries) for (rank in 0..MAX_UPGRADES) {
            var game = campaign(line.first(), rank=rank, path=path)
            val oneStep = Battle.load(game.save())
            val before = game.forts[0]!!
            assertEquals(line, before.type.lineage)
            assertEquals(rank, before.skills[path])
            for (target in line.drop(1)) {
                assertEquals(target,game.forts[0]!!.type.successor)
                assertTrue(game.evolve(0,target))
                game = Battle.load(game.save())
                val fort=game.forts[0]!!
                assertEquals(target,fort.type)
                assertEquals(before.skills,fort.skills)
                assertEquals(before.level,fort.level)
                assertEquals(before.priority,fort.priority)
                assertEquals(before.cooldown,fort.cooldown,0f)
                assertSame(before.pos,fort.pos)
                assertEquals(-1,fort.focus)
                assertEquals(0,fort.heat)
            }
            assertNull(game.forts[0]!!.type.successor)
            assertTrue(oneStep.evolve(0,line.last()))
            assertArrayEquals(oneStep.save(),game.save())
            assertEquals(5000 - before.evolutionCost(line.last()), game.coins)
            assertTrue(game.sell(0))
            assertEquals(oneStep.coins + line.last().invested(rank+1)*7/10,game.coins)
        }
    }

    @Test fun eraGatesAndRepairAreAtomic() {
        for (target in Tower.catalog.filter { it.era>0 }) {
            val source=target.lineage[target.era-1]
            val price=target.cost-source.cost
            for (wave in target.unlockWave-1..target.unlockWave) {
                val game=campaign(source,wave)
                val available=wave==target.unlockWave
                assertEquals(available,game.build(1,target))
                assertEquals(available,game.evolve(0,target))
            }
            val game=campaign(source,target.unlockWave,coins=price)
            game.selectObjective(Objective.REPAIR)
            game.start()
            val untouched=game.save()
            for (wrong in Tower.catalog.filter { it!=target }) assertFalse(game.evolve(0,wrong))
            assertFalse(game.evolve(-1,target))
            assertFalse(game.evolve(1,target))
            assertArrayEquals(untouched,game.save())
            assertTrue(game.evolve(0,target))
            assertTrue(game.failed)
            assertEquals(0, game.coins)
            assertFalse(game.evolve(0,target))
            val poor=campaign(source,coins=price-1)
            poor.selectObjective(Objective.REPAIR)
            poor.start()
            val saved=poor.save()
            assertFalse(poor.evolve(0,target))
            assertArrayEquals(saved,poor.save())
        }
        for (phase in listOf(Phase.WON,Phase.LOST,Phase.DISCOVER)) {
            val game=campaign(phase=phase)
            val saved=game.save()
            assertFalse(game.evolve(0,Tower.CROSSBOW))
            assertArrayEquals(saved,game.save())
        }
    }

    @Test fun mixedSkillsCarryAcrossMapsAndTheTimingOfPurchasesDoesNotChangeTheCost() {
        val orders=listOf(Branch.AREA,Branch.SLOW,Branch.PIERCE,Branch.SLOW,Branch.PIERCE)
        for(map in Field.entries) for(mode in Difficulty.entries) {
            val game=campaign(map=map,mode=mode)
            val other=Battle.load(game.save())
            assertTrue(other.evolve(0,Tower.LASER))
            for (choice in orders) {
                assertTrue(game.upgrade(0,choice))
                assertTrue(other.upgrade(0,choice))
            }
            assertTrue(game.evolve(0,Tower.LASER))
            assertArrayEquals(other.save(),game.save())
            val restored=Battle.load(game.save())
            assertEquals(Skills(area=1,slow=2,pierce=2),restored.forts[0]!!.skills)
            assertEquals(map.terrain(0),restored.forts[0]!!.terrain)
            assertFalse(restored.upgrade(0,Branch.AREA))
            assertArrayEquals(game.save(),restored.save())
        }
    }

    @Test fun freeReassignmentIsAtomicAndOnlyBetweenWaves() {
        val game=campaign(rank=5,coins=0)
        val before=game.save()
        val tower=game.forts[0]!!
        assertFalse(game.redistribute(0,Skills(2,1,1)))
        assertFalse(game.redistribute(0,tower.skills))
        assertFalse(game.redistribute(1,Skills(1,2,2)))
        assertArrayEquals(before,game.save())
        assertTrue(game.redistribute(0,Skills(1,2,2)))
        assertEquals(0,game.coins)
        assertEquals(MAX_LEVEL,tower.level)
        assertEquals(Skills(1,2,2),Battle.load(game.save()).forts[0]!!.skills)
        game.start()
        val inBattle=game.save()
        assertFalse(game.redistribute(0,Skills(3,1,1)))
        assertArrayEquals(inBattle,game.save())
    }

    @Test fun firstArcherReachesTheFutureWithRealWaveIncome() {
        val game=Battle()
        val slot=game.field.firstSlot
        assertTrue(game.upgrade(slot,Branch.PIERCE))
        assertTrue(game.build(3,Tower.ARCHER))
        for (wave in 1..13) {
            assertEquals(wave,game.wave)
            if(game.phase==Phase.DISCOVER) game.research(Discovery.GOLD)
            val next=game.forts[slot]!!.type.successor
            if(next!=null && next.unlockWave==wave) {
                assertTrue(game.evolve(slot,next))
                assertTrue(game.build(when(wave) { 5->5; 9->6; else->7 },Tower.quickBar[game.era][1]))
            }
            if(wave==2) assertTrue(game.upgrade(slot,Branch.AREA))
            game.selectObjective(Objective.SILENCE)
            game.start()
            for(frame in 0..5400) {
                if(game.phase!=Phase.FIGHT) break
                game.tick(1f/60)
            }
            assertTrue("Wave $wave",game.phase==Phase.READY || game.phase==Phase.DISCOVER)
        }
        val veteran=game.forts[slot]!!
        assertEquals(Tower.LASER,veteran.type)
        assertEquals(Skills(area=1,pierce=1),veteran.skills)
        assertEquals(Tower.GRAVITY,game.forts[7]!!.type)
    }

    @Test fun evolutionReplacesTheDisplayedWeaponAndRetainsMuzzleFlashes() {
        val game=campaign(rank=2)
        val stage=Stage()
        val enemy=Enemy(20,Mob.GOBLIN,500,distance=440f)
        stage.aim(game.forts[0]!!,enemy,1f)
        assertTrue(game.evolve(0,Tower.LASER))
        val laser=game.forts[0]!!
        stage.aim(laser,enemy,2f)
        val painted=stage.actors(game,2f,emptyList(),true)
        assertTrue(painted.any { it.id==PAINTED_BASE+Tower.LASER.ordinal && it.hit>0f })
        val models=stage.actors(game,2f,emptyList(),false)
        assertTrue(models.any { it.id==HEAD+Tower.LASER.ordinal })
        assertTrue(laser.attackText(game.condition).contains("7 целей"))
    }

    @Test fun eachRankWeakensShellAndIncreasesDamageAgainstHeavyArmor() {
        for(rank in 0..MAX_UPGRADES) for(kind in listOf(Mob.BEETLE,Mob.TITAN,Mob.ORC)) {
            val game=campaign(Tower.SLINGER,rank=rank,path=Branch.PIERCE)
            val fort=game.forts[0]!!
            assertEquals(20*rank,fort.armorPenetration)
            val target=Enemy(20,kind,10000,distance=440f)
            game.start()
            game.enemies.add(target)
            game.tick(1f/60)
            val factor=if(kind==Mob.BEETLE) .7f+.06f*rank else 1f+.05f*rank
            assertEquals((game.damage(fort)*factor).roundToInt(),10000-target.hp)
        }
    }

    @Test fun allThreeSkillsAffectTheSameVolleyAfterReload() {
        val original=campaign(wave=5)
        for (path in Branch.entries) assertTrue(original.upgrade(0,path))
        assertTrue(original.evolve(0,Tower.CROSSBOW))
        val game=Battle.load(original.save())
        val fort=game.forts[0]!!
        val main=Enemy(20,Mob.GOBLIN,10000,distance=525f)
        val side=Enemy(21,Mob.GOBLIN,10000,distance=430f)
        val line=List(3) { Enemy(22+it,Mob.GOBLIN,10000,distance=515f-it*7) }
        game.start()
        game.enemies.addAll(line+main+side)
        game.tick(1f/60)
        val dmg=game.damage(fort)
        val splash=(dmg*.4f).roundToInt()
        assertEquals(splash,10000-side.hp)
        for(enemy in line+main) assertEquals(dmg+splash,10000-enemy.hp)
        for(enemy in line+main+side) {
            assertEquals(30,enemy.slowPercent)
            assertEquals(1.8f,enemy.chill,.001f)
        }
        assertArrayEquals(game.save(),Battle.load(game.save()).save())
    }
}

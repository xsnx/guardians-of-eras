package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class GraphicsTest {
    private fun verify(build: Sculpt.() -> Unit) {
        val mesh = Sculpt().apply(build).buffer()
        assertTrue(mesh.remaining() > 0)
        assertEquals(0, mesh.remaining() % 33)
        while (mesh.hasRemaining()) assertTrue(mesh.get().isFinite())
    }

    @Test fun allModelsHaveFiniteTriangles() {
        verify { island() }
        verify { padModel() }
        for (tower in Tower.entries) {
            for (level in 1..MAX_LEVEL) verify { towerBase(tower,level) }
            verify { turret(tower) }
        }
        val ids=mutableSetOf<Int>()
        for(tower in Tower.entries) {
            for(level in 1..MAX_LEVEL) assertTrue(ids.add(bodyId(tower,level)))
            assertTrue(ids.add(HEAD+tower.ordinal))
        }
        for(path in Branch.entries) for(rank in 1..MAX_UPGRADES) {
            assertTrue(ids.add(crestId(path,rank)))
            verify { crest(path,rank) }
        }
        for (kind in Mob.entries) verify { invader(kind) }
    }

    @Test fun paintingsCoverAllUnitsAndKeepOriginalCombatState() {
        assertEquals((0..11).toSet(),Tower.entries.map { it.plate }.toSet())
        assertEquals(12,Scenery.entries.size)
        assertTrue(PAINTED_BASE > crestId(Branch.entries.last(),MAX_UPGRADES))
        for (tower in Tower.entries) verify { paintTower(tower) }
        for (prop in Scenery.entries) verify { paintProp(prop,120f,135f,30f) }
        val game=Battle(Field.TEMPLE)
        for ((slot,tower) in Tower.entries.withIndex()) game.forts[slot]=Fort(tower,slot,field=game.field)
        game.start()
        repeat(30) { game.tick(1f/60) }
        val state=game.save()
        val stage=Stage()
        val ink=stage.actors(game,2f,emptyList(),painted=true)
        assertEquals(18,ink.count { it.id==PAINTED_PAD })
        for (fort in game.forts.filterNotNull()) {
            assertTrue(ink.any { it.id==PAINTED_BASE+fort.type.ordinal && it.x==fort.pos.x && it.z==fort.pos.y })
            assertTrue(fort.emitter().distance(fort.pos)<165f)
        }
        val full=stage.actors(game,2f,emptyList(),painted=false)
        assertEquals(full.filter { it.id in INVADER until BASE },ink.filter { it.id in INVADER until BASE })
        assertArrayEquals(state,game.save())
    }

    @Test fun everyRoadIsAlignedWithTheWorld() {
        for (map in Field.entries) {
            assertTrue(map.pads.all { it.y+map.headroom>245f })
            val land = Landscape(map)
            verify { land.decorate(this,painted=true) }
            assertTrue(land.contact.any { it.toInt()!=0 })
            verify { Landscape(map).decorate(this,painted=false) }
            for (road in map.roads) for (p in road) {
                val x=(p.x/map.width*land.size).toInt()
                val z=(p.y/map.height*land.size).toInt()
                if (x in 0 until land.size && z in 0 until land.size) {
                    assertTrue("Track drift on $map",land.distance[z*land.size+x] < 12)
                }
            }
        }
    }

    @Test fun galleryShowsEveryModelAndSupportsRotation() {
        val gallery=Gallery()
        val models=mutableSetOf<Int>()
        repeat(gallery.count) {
            gallery.go(it,1f)
            val still=gallery.models(1f)
            models.add(still.last().id)
            gallery.grab(52f,1f)
            gallery.turn(108f,1.1f)
            assertNotEquals(still.first().angle,gallery.models(1.1f).first().angle)
        }
        assertEquals(Tower.entries.size+Mob.entries.size,models.size)
        gallery.go(-1,2f)
        assertEquals(Mob.entries.last(),gallery.enemy)
        gallery.go(gallery.count,3f)
        assertEquals(Tower.catalog.first(),gallery.tower)
    }

    @Test fun snapshotFreezesAndDoesNotAdvanceTheBattle() {
        val game=Battle(Field.STORMGATE)
        val stage=Stage()
        game.start()
        repeat(210) { game.tick(1f/60) }
        assertTrue(game.enemies.isNotEmpty())
        val save=game.save()
        val first=stage.actors(game,3f,emptyList())
        val next=stage.actors(game,3f,emptyList())
        assertEquals(first,next)
        assertArrayEquals(save,game.save())
        assertEquals(game.enemies.size,next.count { it.id in INVADER until BASE })
        for ((slot,p) in game.field.pads.withIndex()) {
            assertTrue(first.any { it.x==p.x && it.z==p.y &&
                (if (game.forts[slot]==null) it.id==PAD else it.id in BASE until HEAD) })
        }
    }
}

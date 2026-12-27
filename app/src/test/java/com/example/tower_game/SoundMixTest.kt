package com.example.tower_game

import org.junit.Assert.*
import org.junit.Test

class SoundMixTest {
    // Drive the same deadlines as Handler.postAtTime, without relying on host timing.
    private val due = mutableMapOf<Sfx, Long>()
    private val played = mutableListOf<Pair<Long, SoundMix.Play>>()
    private val mix = SoundMix { cue, time -> assertNull("duplicate timer for $cue", due.put(cue,time)) }
    private fun load() = Sfx.entries.forEach { mix.loaded(it,0) }
    private fun runTo(t: Long) {
        while (true) {
            val job = due.minByOrNull { it.value } ?: return
            val time = job.value
            if (time > t) return
            val cue = job.key
            due.remove(cue)
            val play = mix.take(cue,time)
            if (play != null) played.add(time to play)
        }
    }
    private fun times(cue: Sfx) = played.filter { it.second.sound==cue }.map { it.first }

    @Test fun rapidFireLetsBothWeaponsThroughWithoutDuplicatingEachHit() {
        load()
        for (frame in 0L until 30L) {
            val now = frame * 1000 / 30
            runTo(now)
            repeat(10) { mix.play(Sfx.SPARK, now) }
            if (frame % 3 == 0L) mix.play(Sfx.BOLT, now)
            if (frame == 0L) mix.play(Sfx.MARCH, now)
        }
        runTo(999)
        assertTrue(times(Sfx.SPARK).size in 16..18)
        assertEquals(10,times(Sfx.BOLT).size)
        assertEquals(1,times(Sfx.MARCH).size)
        assertTrue(Sfx.MARCH.priority > Sfx.SPARK.priority)
    }

    @Test fun simultaneousBreachesOnlyTriggerOneAlarmEvenUnderFire() {
        load()
        repeat(5) { mix.play(Sfx.ALARM,100) }
        repeat(100) {
            mix.play(Sfx.SPARK,100)
            mix.play(Sfx.BOLT,100)
        }
        runTo(200)
        mix.play(Sfx.ALARM,200)
        runTo(405)
        mix.play(Sfx.ALARM,405)
        runTo(500)
        assertEquals(listOf(100L,405L),times(Sfx.ALARM))
        assertEquals(3,times(Sfx.SPARK).size)
        assertEquals(3,times(Sfx.BOLT).size)
        assertTrue(due.isEmpty())
    }

    @Test fun asynchronousLoadKeepsOnlyFreshRequests() {
        mix.play(Sfx.SPARK,0)
        mix.play(Sfx.BUILD,5)
        mix.play(Sfx.BUILD,75)
        assertTrue(due.isEmpty())
        mix.loaded(Sfx.SPARK,120)
        mix.loaded(Sfx.BUILD,160)
        runTo(160)
        assertEquals(Sfx.BUILD,played.single().second.sound)
        assertEquals(75 + Sfx.BUILD.maxAgeMs,played.single().second.deadline)
        mix.play(Sfx.SPARK,165)
        runTo(165)
        assertEquals(Sfx.SPARK,played.last().second.sound)
    }

    @Test fun muteCancelsLoadsTailsAndRetriesAndResumeCanPlayImmediately() {
        mix.loaded(Sfx.BOLT,0)
        mix.play(Sfx.MARCH,3)
        repeat(20) { mix.play(Sfx.BOLT,4) }
        runTo(4)
        val first = played.single().second
        assertTrue(mix.fresh(first,5))
        assertNotNull(due[Sfx.BOLT])
        mix.reset()
        due.clear()
        assertFalse(mix.fresh(first,6))
        mix.loaded(Sfx.MARCH,7)
        mix.play(Sfx.BOLT,10)
        runTo(1000)
        assertEquals(listOf(4L,10L),times(Sfx.BOLT))
        assertTrue(times(Sfx.MARCH).isEmpty())
    }

    @Test fun panIsLimitedEvenOnAZoomedMapAndCenterIsBalanced() {
        load()
        for(i in 0..2) {
            val t=i*100L
            mix.play(Sfx.SPARK,t,listOf(-3f,3f,0f)[i])
            runTo(t)
        }
        val (left,right,center)=played.map { it.second }
        assertTrue(left.left > left.right && left.right > 0)
        assertEquals(left.left,right.right,0f)
        assertEquals(left.right,right.left,0f)
        assertEquals(center.left,center.right,0f)
        assertEquals(center.left,(left.left+right.left)/2f,.00001f)
        assertEquals(200+Sfx.SPARK.maxAgeMs,center.deadline)
    }

    @Test fun thirtyTowersAtEightFramesPerSecondStayAudibleBetweenFrames() {
        load()
        repeat(80) { frame ->
            val t=125L*frame
            runTo(t)
            repeat(30) { i ->
                mix.play(Sfx.SPARK,t,if(i%2==0) -1f else 1f)
            }
            assertEquals(1,due.size)
        }
        runTo(11000)
        val at=times(Sfx.SPARK)
        assertEquals(0L,at.first())
        assertTrue(at.last() in 9875L..9999L)
        assertTrue(at.zipWithNext().all { (a,b) -> b-a in Sfx.SPARK.gapMs..75L })
        assertTrue(played.all { (_,p) -> p.left in 0.1f..0.25f && p.right in 0.1f..0.25f })
        assertEquals(played.first().second.left,played.first().second.right,.0001f)
        assertTrue(due.isEmpty())
    }

    @Test fun delayedWorkerPlaysRecentVolleyOnceWithoutCatchingUpStaleAudio() {
        load()
        repeat(20) { mix.play(Sfx.BOLT,0) }
        due.remove(Sfx.BOLT)
        val first=checkNotNull(mix.take(Sfx.BOLT,85))
        assertTrue(mix.fresh(first,85))
        assertFalse(mix.fresh(first,120))
        assertTrue(due.isEmpty())
        repeat(20) { mix.play(Sfx.SPARK,100) }
        due.remove(Sfx.SPARK)
        assertNull(mix.take(Sfx.SPARK,360))
        assertTrue(due.isEmpty())
        mix.play(Sfx.SPARK,361)
        runTo(1000)
        assertEquals(listOf(361L),times(Sfx.SPARK))
    }

    @Test fun aSecondShotInsideTheGapIsPlayedEvenWithoutAnotherFrame() {
        load()
        mix.play(Sfx.BOLT,0)
        runTo(20)
        mix.play(Sfx.BOLT,20)
        runTo(1000)
        assertEquals(listOf(0L,Sfx.BOLT.gapMs),times(Sfx.BOLT))
    }
}

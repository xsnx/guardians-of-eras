package com.example.tower_game

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class GameAudioStreamTest {
    private val clips = Array(Sfx.entries.size) { i ->
        val sfx = Sfx.entries[i].name.lowercase()
        pcmClip(File("src/main/res/raw/$sfx.wav").readBytes())
    }
    private fun play(cue: Sfx) = SoundMix.Play(cue,cue.gain,cue.gain,120,0)

    private class Sink(var limit: Int = 960, var frozen: Boolean = false) : StereoOutput {
        override var position = 0
        var output = 0
        var peak = 0
        var closed = false
        override fun write(data: ShortArray, offset: Int): Int {
            check(!closed)
            val n = minOf(data.size-offset,limit)
            for (i in offset until offset+n) {
                peak = maxOf(peak,kotlin.math.abs(data[i].toInt()))
            }
            if (!frozen) position += n/2
            output += n
            return n
        }
        override fun close() { closed=true }
    }

    @Test fun allBundledCuesPlayThroughFiftyWavesAndIdleGaps() {
        val sinks = mutableListOf<Sink>()
        var time = 0L
        val engine=GameAudioStream(EffectMixer(clips), { Sink().also { sinks.add(it) } }, { throw it })
        fun cue(sound: Sfx) {
            val sink=sinks.lastOrNull()
            if (sink!=null) sink.peak=0
            engine.add(play(sound))
            for (t in 1..13) {
                assertNotNull(engine.pump(time))
                time+=80
            }
            assertTrue("$sound produced silence",sinks.last().peak>0)
        }
        repeat(50) { wave ->
            cue(Sfx.MARCH)
            cue(Sfx.BOLT)
            cue(Sfx.SPARK)
            cue(Sfx.ALARM)
            cue(Sfx.ADVANCE)
            if ((wave+1)%4==0) cue(Sfx.BUILD)
            time+=2000
            assertNull(engine.pump(time))
            assertTrue(sinks.last().closed)
        }
        assertEquals(50,sinks.size)
    }

    @Test fun stalledDeviceIsReopenedEvenWhenWritesStillSucceed() {
        val dead = Sink(frozen=true)
        val restored = Sink()
        var opens=0
        var errors=0
        val engine = GameAudioStream(EffectMixer(clips),{ if (opens++==0) dead else restored },{ errors++ })
        for (now in 0L..1000L step 50L) {
            engine.add(play(Sfx.SPARK))
            engine.pump(now)
        }
        assertEquals(1,errors)
        assertTrue(dead.closed)
        assertTrue(restored.peak>0)
        assertEquals(2,opens)
        engine.stop()
        assertTrue(restored.closed)
    }

    @Test fun fullBufferRecoversWithoutAnotherCueOrRestartingTheGame() {
        val stuck = Sink(limit = 0, frozen = true)
        val restored = Sink()
        var resets = 0
        val engine = GameAudioStream(EffectMixer(clips), {
            if (stuck.closed) restored else stuck
        }, { resets++ })
        engine.add(play(Sfx.MARCH))
        for (now in 0L until 600L step 5L) {
            assertEquals(5L, engine.pump(now))
        }
        assertFalse(stuck.closed)
        assertEquals(40L, engine.pump(600L))
        assertTrue(stuck.closed)
        assertEquals(1, resets)
        assertEquals(5L, engine.pump(640L))
        assertTrue(restored.peak > 0)
        engine.stop()
        assertTrue(restored.closed)
    }

    @Test fun shortWriteThenDeviceLossPreservesUnwrittenSamples() {
        val expected = ShortArray(BLOCK_FRAMES*2)
        EffectMixer(clips).apply { add(play(Sfx.MARCH)); render(expected) }
        val received = mutableListOf<Short>()
        var opens=0
        var errors=0
        val engine = GameAudioStream(EffectMixer(clips), {
            val index=opens++
            object : StereoOutput {
                override val position=0
                override fun write(data: ShortArray,offset: Int): Int {
                    if (index==0 && offset>0) return -6
                    if (received.size==expected.size) return 0
                    val count = if(index==0) 126 else data.size-offset
                    for(i in offset until offset+count) received.add(data[i])
                    return count
                }
                override fun close() {}
            }
        }, { errors++ })
        engine.add(play(Sfx.MARCH))
        assertEquals(40L,engine.pump(0))
        assertEquals(5L,engine.pump(40))
        assertEquals(1,errors)
        assertEquals(2,opens)
        assertArrayEquals(expected,received.toShortArray())
    }

    @Test fun openingFailuresBackOffAndFutureCuesCanStillStart() {
        val sink=Sink()
        var tries=0
        val engine=GameAudioStream(EffectMixer(clips),{
            if (++tries<=3) error("test failure")
            sink
        },{})
        engine.add(play(Sfx.BOLT))
        assertEquals(40L,engine.pump(0))
        assertEquals(80L,engine.pump(40))
        assertNull(engine.pump(120))
        engine.add(play(Sfx.MARCH))
        assertEquals(5L,engine.pump(500))
        assertTrue(sink.peak>0)
    }

    @Test fun muteClearsVoicesAndPartialBlocks() {
        val mixer=EffectMixer(clips)
        val first=Sink(limit=32)
        val next=Sink(limit=32)
        val engine=GameAudioStream(mixer,{ if (first.closed) next else first },{ throw it })
        engine.add(play(Sfx.ADVANCE))
        engine.pump(0)
        assertTrue(mixer.active)
        engine.stop()
        assertFalse(mixer.active)
        assertTrue(first.closed)
        engine.add(SoundMix.Play(Sfx.BOLT,0f,0f,120,0))
        engine.pump(20)
        assertTrue(next.output>0)
        assertEquals(0,next.peak)
    }
}

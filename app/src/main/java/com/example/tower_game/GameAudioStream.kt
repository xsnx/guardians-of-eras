package com.example.tower_game

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal const val SAMPLE_RATE = 48000
internal const val BLOCK_FRAMES = SAMPLE_RATE / 100 // 10 ms

// The six bundled clips are mono, little-endian 16-bit PCM. Validate the
// packaged format so that a new asset cannot be played as raw header bytes.
internal fun pcmClip(bytes: ByteArray): ShortArray {
    val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    require(bytes.size >= 44 && data.getInt(0)==0x46464952 && data.getInt(8)==0x45564157)
    require(data.getInt(12)==0x20746d66 && data.getInt(16)==16 && data.getShort(20).toInt()==1)
    require(data.getShort(22).toInt()==1 && data.getInt(24)==SAMPLE_RATE && data.getShort(34).toInt()==16)
    val size = data.getInt(40)
    require(data.getInt(36)==0x61746164 && size in 2..bytes.size-44 && size%2==0)
    data.position(44)
    return ShortArray(size/2).also { data.asShortBuffer().get(it) }
}

// All voices share one stereo output. No allocations in the per-sample loop.
internal class EffectMixer(private val clips: Array<ShortArray>) {
    private class Voice {
        var clip = ShortArray(0)
        var at = 0
        var left = 0f
        var right = 0f
        var priority = 0
        var order = 0L
        val playing get() = at < clip.size
    }
    private var sequence = 0L
    private val voices = Array(16) { Voice() }
    private val sum = FloatArray(BLOCK_FRAMES*2)
    val active get() = voices.any { it.playing }

    fun add(play: SoundMix.Play) {
        var slot = voices.first()
        for (voice in voices) {
            if (!voice.playing) {
                slot = voice
                break
            }
            if (voice.priority < slot.priority ||
                voice.priority == slot.priority && voice.order < slot.order) slot = voice
        }
        if (slot.playing && slot.priority > play.sound.priority) return
        slot.clip = clips[play.sound.ordinal]
        slot.at = 0
        slot.left = play.left
        slot.right = play.right
        slot.priority = play.sound.priority
        slot.order = ++sequence
    }

    fun render(out: ShortArray) {
        sum.fill(0f)
        for (v in voices) {
            val count = minOf(BLOCK_FRAMES, v.clip.size-v.at)
            for (i in 0 until count) {
                val mono = v.clip[v.at++].toFloat()
                sum[i*2] += mono*v.left
                sum[i*2+1] += mono*v.right
            }
        }
        // Lift quiet attacks gently. Round off only the loudest simultaneous peaks.
        for (i in out.indices) {
            val x = sum[i] * 1.7f
            val excess = kotlin.math.abs(x) - 24576f
            val v = if (excess <= 0f) x else {
                val peak = 24576f + 8191f * (excess / (8191f+excess))
                if (x > 0) peak else -peak
            }
            out[i] = v.toInt().toShort()
        }
    }

    fun clear() {
        for (voice in voices) voice.at = voice.clip.size
    }
}

// Short counts (not bytes or frames). A non-blocking write can accept only
// part of a block, return zero, or report a lost Android audio service.
internal interface StereoOutput : AutoCloseable {
    val position: Int
    fun write(data: ShortArray, offset: Int): Int
}

internal class GameAudioStream(
    private val mixer: EffectMixer,
    private val connect: () -> StereoOutput,
    private val failure: (Exception) -> Unit
) {
    private val block = ShortArray(BLOCK_FRAMES*2)
    private var offset = block.size
    private var output: StereoOutput? = null
    private var lastSound = 0L
    private var lastMovement = 0L
    private var lastPosition = 0
    private var failures = 0

    fun add(play: SoundMix.Play) = mixer.add(play)

    // Called only on the audio thread. Returning null parks the thread until
    // the next cue. A small fixed work limit also gives mute and pause a turn.
    fun pump(now: Long): Long? {
        if (!mixer.active && now-lastSound > 1250L) {
            stop()
            return null
        }
        try {
            val sink = output ?: connect().also {
                output = it
                lastMovement = now
                lastPosition = it.position
            }
            val head = sink.position
            if (head != lastPosition) {
                lastPosition = head
                lastMovement = now
                failures = 0
            } else if (now-lastMovement >= 600L) {
                throw IllegalStateException("Audio playback head stalled")
            }
            repeat(8) {
                if (offset == block.size) {
                    if (mixer.active) lastSound = now
                    mixer.render(block)
                    offset = 0
                }
                val accepted = sink.write(block,offset)
                check(accepted in 0..block.size-offset) { "Audio write failed ($accepted)" }
                if (accepted == 0) return 5L
                offset += accepted
            }
            return 5L
        } catch (e: Exception) {
            disconnect()
            failure(e)
            failures++
            if (failures >= 3) {
                stop()
                return null
            }
            // Keep the unwritten suffix on transient device errors.
            return 40L * failures
        }
    }

    private fun disconnect() {
        val old = output ?: return
        output = null
        try { old.close() } catch (e: Exception) { failure(e) }
    }

    fun stop() {
        disconnect()
        mixer.clear()
        offset = block.size
        failures = 0
    }
}

package com.example.tower_game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log

// Separate limits keep a volley from masking a different weapon or a warning.
internal enum class Sfx(val raw: Int, val gain: Float, val gapMs: Long, val priority: Int) {
    BOLT(R.raw.bolt, .19f, 54, 1),
    SPARK(R.raw.spark, .16f, 56, 1),
    BUILD(R.raw.build, .50f, 90, 2),
    MARCH(R.raw.march, .54f, 160, 2),
    ALARM(R.raw.alarm, .60f, 300, 3),
    ADVANCE(R.raw.advance, .47f, 350, 3);

    val weapon get() = this == BOLT || this == SPARK
    val maxAgeMs get() = if (weapon) 120L else 150L
}

// The game may simulate several combat steps in one frame. Keep one wake-up
// per cue and let the audio thread space actual attacks out in wall-clock time.
internal class SoundMix(private val schedule: (Sfx, Long) -> Unit) {
    internal data class Play(val sound: Sfx, val left: Float, val right: Float,
                             val deadline: Long, val generation: Int)

    private class Channel {
        var ready = false
        var next = 0L
        var last = 0L
        var count = 0
        var pan = 0f
        var scheduled = false
    }
    private val channels = Array(Sfx.entries.size) { Channel() }
    @Volatile private var generation = 0

    @Synchronized fun play(sound: Sfx, now: Long, pan: Float = 0f) {
        val ch = channels[sound.ordinal]
        if (!sound.weapon && now < ch.next) return
        val bias = pan.coerceIn(-1f, 1f)
        if (!sound.weapon || now - ch.last >= sound.maxAgeMs) ch.count = 0
        ch.last = now
        ch.count++
        ch.pan += (bias - ch.pan) / ch.count
        wake(ch, sound, now)
    }

    private fun wake(ch: Channel, sound: Sfx, now: Long) {
        if (!ch.ready || ch.scheduled || ch.count == 0) return
        ch.scheduled = true
        schedule(sound, maxOf(now, ch.next))
    }

    @Synchronized fun loaded(sound: Sfx, now: Long) {
        val ch = channels[sound.ordinal]
        ch.ready = true
        if (now - ch.last >= sound.maxAgeMs) ch.count = 0
        wake(ch, sound, now)
    }

    // Only the worker calls take. Do not hold this lock while writing audio.
    @Synchronized fun take(sound: Sfx, now: Long): Play? {
        val ch = channels[sound.ordinal]
        ch.scheduled = false
        if (now - ch.last >= sound.maxAgeMs) ch.count = 0
        if (ch.count == 0) return null
        if (now < ch.next) {
            wake(ch, sound, now)
            return null
        }
        val bias = ch.pan * .22f
        val gain = sound.gain * (1f + .06f * minOf(3, ch.count - 1))
        ch.next = now + sound.gapMs
        // At most two more accents for a dense volley. Never invent a repeat
        // for a single shot, or replay a backlog after a stall.
        ch.count = if (sound.weapon) minOf(2, ch.count-1) else 0
        if (ch.next >= ch.last + sound.maxAgeMs) ch.count = 0
        wake(ch, sound, now)
        return Play(sound, gain*(1f-bias), gain*(1f+bias), ch.last+sound.maxAgeMs, generation)
    }

    fun fresh(play: Play, now: Long) = generation == play.generation && now < play.deadline

    @Synchronized fun reset() {
        generation++
        for (ch in channels) {
            ch.count = 0
            ch.next = 0L
            ch.scheduled = false
        }
    }
}

private class AndroidOutput : StereoOutput {
    private val track: AudioTrack

    init {
        val channels = AudioFormat.CHANNEL_OUT_STEREO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minimum = AudioTrack.getMinBufferSize(SAMPLE_RATE,channels,encoding)
        val audio = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(SAMPLE_RATE)
                .setChannelMask(channels).setEncoding(encoding).build())
            .setBufferSizeInBytes(maxOf(minimum, BLOCK_FRAMES * 4 * 5))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        try {
            check(audio.state == AudioTrack.STATE_INITIALIZED)
            audio.play()
            track = audio
        } catch (e: Exception) {
            audio.release()
            throw e
        }
    }

    override val position get() = track.playbackHeadPosition

    override fun write(data: ShortArray, offset: Int) =
        track.write(data,offset,data.size-offset,AudioTrack.WRITE_NON_BLOCKING)

    override fun close() {
        try {
            track.pause()
            track.flush()
        } finally {
            track.release()
        }
    }
}

internal class Sounds(context: Context) {
    private val thread = HandlerThread("GameSounds", android.os.Process.THREAD_PRIORITY_AUDIO).apply { start() }
    private val worker = Handler(thread.looper)
    private val jobs = Array(Sfx.entries.size) { index ->
        Runnable { drain(Sfx.entries[index]) }
    }
    private val mix: SoundMix = SoundMix { sound, at -> worker.postAtTime(jobs[sound.ordinal], at) }
    private lateinit var stream: GameAudioStream
    private var pumping = false
    private var released = false
    var enabled = true
        set(value) {
            field = value
            if (!value) silence()
        }

    init {
        val res = context.resources
        // Posted before any other job. Pause must never cancel this initial load.
        worker.post {
            val clips = Array(Sfx.entries.size) { i ->
                res.openRawResource(Sfx.entries[i].raw).use { pcmClip(it.readBytes()) }
            }
            stream = GameAudioStream(EffectMixer(clips), ::AndroidOutput) {
                Log.w("GameSounds", "Resetting audio output", it)
            }
            for (sound in Sfx.entries) mix.loaded(sound, SystemClock.uptimeMillis())
        }
    }

    private val pump = object : Runnable {
        override fun run() {
            val delay = stream.pump(SystemClock.uptimeMillis())
            if (delay == null) pumping = false else worker.postDelayed(this, delay)
        }
    }

    private fun drain(sound: Sfx) {
        val play = mix.take(sound, SystemClock.uptimeMillis()) ?: return
        if (!mix.fresh(play,SystemClock.uptimeMillis())) return
        stream.add(play)
        if (!pumping) {
            pumping = true
            worker.post(pump)
        }
    }

    fun play(sound: Sfx, pan: Float = 0f) {
        if (enabled && !released) mix.play(sound, SystemClock.uptimeMillis(), pan)
    }

    private fun stopOutput(quit: Boolean) {
        mix.reset()
        jobs.forEach { worker.removeCallbacks(it) }
        worker.post {
            worker.removeCallbacks(pump)
            pumping = false
            stream.stop()
            if (quit) thread.quitSafely()
        }
    }

    fun silence() {
        if (!released) stopOutput(false)
    }

    fun release() {
        if (released) return
        released = true
        stopOutput(true)
    }
}

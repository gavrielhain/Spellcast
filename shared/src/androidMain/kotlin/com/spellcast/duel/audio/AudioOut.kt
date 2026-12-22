package com.spellcast.duel.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.max

/** The phone's sound output: one streaming float AudioTrack fed by a thread that runs the mixer. */
internal object AudioOut {
    private var thread: Thread? = null

    /** On the phone everything runs in this process: nothing is sent elsewhere. */
    @Suppress("UNUSED_PARAMETER")
    fun forward(c: SoundEngine.Cmd, a: Float = 0f, b: Float = 0f, x: Float = 0f, y: Float = 0f) = false
    @Suppress("UNUSED_PARAMETER")
    fun build(job: SoundEngine.Job, id: Int) = false

    fun start() {
        if (thread != null) return
        val t = Thread({ run() }, "spellcast-audio")
        t.priority = Thread.MAX_PRIORITY
        thread = t
        t.start()
    }

    private fun run() {
        SoundEngine.prepare()
        val rate = SoundEngine.RATE
        val block = SoundEngine.BLOCK
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(max(minBuf, block * 2 * 4 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        } catch (_: Throwable) {
            return
        }
        val out = FloatArray(block * 2)
        var playing = false
        while (true) {
            if (SoundEngine.paused) {
                if (playing) { track.pause(); track.flush(); playing = false }
                try { Thread.sleep(40) } catch (_: InterruptedException) {}
                continue
            }
            try {
                if (!playing) { track.play(); playing = true }
            } catch (e: Throwable) {
                com.spellcast.duel.diag.ErrorLog.recovered("audio play", e)
            }
            SoundEngine.nextBlock(out)
            try {
                track.write(out, 0, block * 2, AudioTrack.WRITE_BLOCKING)
            } catch (e: Throwable) {
                com.spellcast.duel.diag.ErrorLog.recovered("audio write", e)
                try { Thread.sleep(40) } catch (_: InterruptedException) {}
            }
        }
    }
}

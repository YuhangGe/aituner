package com.aituner.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.Executors

internal class MetronomeAudio {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var active: Session? = null
    @Volatile var settings = MetronomeSettings()

    fun start(onBeat: (Int) -> Unit, onError: () -> Unit) {
        val session = Session()
        active = session
        worker.execute {
            if (active !== session) return@execute
            try {
                play(session, onBeat)
            } catch (error: Exception) {
                Log.w("AITuner", "Metronome audio failed", error)
                main.post {
                    if (active === session) onError()
                }
            }
        }
    }

    fun stop() {
        active = null
    }

    fun close() {
        stop()
        worker.shutdown()
    }

    private fun play(session: Session, onBeat: (Int) -> Unit) {
        val pcm = AudioFormat.ENCODING_PCM_16BIT
        val channels = AudioFormat.CHANNEL_OUT_MONO
        val block = ShortArray(SAMPLE_RATE / 100)
        val minimum = AudioTrack.getMinBufferSize(SAMPLE_RATE, channels, pcm)
        check(minimum > 0) { "Unsupported metronome output format" }
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build())
            .setAudioFormat(AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(channels)
                .setEncoding(pcm)
                .build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minimum, block.size * Short.SIZE_BYTES * 3))
            .build()

        try {
            check(track.state == AudioTrack.STATE_INITIALIZED)
            val pulse = MetronomePulse(SAMPLE_RATE)
            val pending = ArrayDeque<Beat>()
            var previousHead = 0L
            var headWrap = 0L
            while (active === session) {
                pulse.fill(block, settings) { frame, index -> pending.addLast(Beat(frame, index)) }
                var written = 0
                while (written < block.size && active === session) {
                    val count = track.write(block, written, block.size - written, AudioTrack.WRITE_BLOCKING)
                    check(count > 0) { "AudioTrack.write returned $count" }
                    written += count
                }
                if (active !== session) break
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) track.play()

                // Follow the playback head rather than the write position, which is buffered ahead.
                val head = track.playbackHeadPosition.toLong() and 0xFFFF_FFFFL
                if (head < previousHead) headWrap += 1L shl 32
                previousHead = head
                while (pending.firstOrNull()?.let { it.frame <= head + headWrap } == true) {
                    val beat = pending.removeFirst()
                    main.post {
                        if (active === session) onBeat(beat.index)
                    }
                }
            }
        } finally {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                }
            } finally {
                track.release()
            }
        }
    }

    private data class Beat(val frame: Long, val index: Int)
    private class Session

    private companion object {
        const val SAMPLE_RATE = 48_000
    }
}

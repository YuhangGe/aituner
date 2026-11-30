package com.aituner.app

import android.Manifest
import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresPermission
import java.util.concurrent.Executors

internal class Microphone(private val audioManager: AudioManager) {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    @Volatile private var active: Session? = null
    @Volatile var mode: Mode = Mode.Guitar

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun start(onPitch: (Double?) -> Unit, onError: () -> Unit) {
        val session = Session()
        active = session
        worker.execute {
            if (active !== session) return@execute
            try {
                capture(session, onPitch)
            } catch (error: Exception) {
                Log.w("AITuner", "Microphone capture failed", error)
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

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    private fun capture(session: Session, onPitch: (Double?) -> Unit) {
        val recorder = openRecorder(session) ?: return
        try {
            val sampleRate = recorder.sampleRate
            val hop = sampleRate / 50
            val samples = ShortArray(4096)
            val guitarSamples = ShortArray(2048)
            val guitarDetector = YinDetector(sampleRate, guitarSamples.size)
            val pianoDetector = YinDetector(sampleRate, samples.size, minHertz = 26, maxHertz = 4500)
            var recentMode = mode
            var sampleCount = 0
            var previous: Double? = null
            var older: Double? = null

            while (active === session) {
                // Keep one rolling window. The guitar uses its newest half and starts as soon as that half is filled.
                samples.copyInto(samples, startIndex = hop)
                var offset = samples.size - hop
                while (offset < samples.size && active === session) {
                    val count = recorder.read(samples, offset, samples.size - offset, AudioRecord.READ_BLOCKING)
                    check(count >= 0) { "AudioRecord.read returned $count" }
                    offset += count
                    sampleCount = (sampleCount + count).coerceAtMost(samples.size)
                }
                if (active !== session) break
                val currentMode = mode
                if (currentMode != recentMode) {
                    previous = null
                    older = null
                    recentMode = currentMode
                }
                val current = when {
                    currentMode == Mode.Pitch && sampleCount == samples.size -> pianoDetector.detect(samples)
                    currentMode == Mode.Guitar && sampleCount >= guitarSamples.size -> {
                        samples.copyInto(guitarSamples, startIndex = samples.size - guitarSamples.size)
                        guitarDetector.detect(guitarSamples)
                    }
                    else -> null
                }
                val pitch = if (current != null && previous != null && older != null) {
                    // A three-frame median removes isolated octave jumps.
                    maxOf(minOf(older, previous), minOf(maxOf(older, previous), current))
                } else {
                    current
                }
                older = if (current == null) null else previous
                previous = current
                main.post {
                    if (active === session && mode == currentMode) onPitch(pitch)
                }
            }
        } finally {
            recorder.release()
        }
    }

    @SuppressLint("MissingPermission")
    private fun openRecorder(session: Session): AudioRecord? {
        val sources = buildList {
            if (audioManager.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true") {
                add(MediaRecorder.AudioSource.UNPROCESSED)
            }
            add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            add(MediaRecorder.AudioSource.MIC)
        }
        val mono = AudioFormat.CHANNEL_IN_MONO
        val pcm = AudioFormat.ENCODING_PCM_16BIT
        for (source in sources) {
            for (rate in intArrayOf(48_000, 44_100)) {
                if (active !== session) return null
                val minimum = AudioRecord.getMinBufferSize(rate, mono, pcm)
                if (minimum <= 0) continue
                val recorder = try {
                    AudioRecord(source, rate, mono, pcm, maxOf(minimum, rate / 5))
                } catch (_: IllegalArgumentException) {
                    continue
                }
                var started = false
                try {
                    if (recorder.state != AudioRecord.STATE_INITIALIZED) continue
                    recorder.startRecording()
                    started = recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING
                    if (started) return recorder
                } catch (_: IllegalStateException) {
                    // Try the next source or sampling rate.
                } finally {
                    if (!started) recorder.release()
                }
            }
        }
        error("No working microphone audio format")
    }

    private class Session
}

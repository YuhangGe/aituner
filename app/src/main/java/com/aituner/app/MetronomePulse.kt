package com.aituner.app

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToLong
import kotlin.math.sin

internal const val MIN_BPM = 30
internal const val MAX_BPM = 240

internal data class MetronomeSettings(val bpm: Int = 120, val beatsPerBar: Int = 4) {
    init {
        require(bpm in MIN_BPM..MAX_BPM && beatsPerBar in 2..4)
    }
}

internal data class MetronomeState(
    val settings: MetronomeSettings = MetronomeSettings(),
    val playing: Boolean = false,
    val beat: Int? = null,
    val failed: Boolean = false,
)

/** Schedules beats on the PCM sample clock so fractional frames do not accumulate drift. */
internal class MetronomePulse(private val sampleRate: Int) {
    private val beats = click(1050.0, 9500)
    private val accents = click(1650.0, 14_000)
    private var frame = 0L
    private var nextBeatFrame = 0.0
    private var nextBeatIndex = 0
    private var beatsPerBar = 0
    private var playingClick = beats
    private var clickOffset = playingClick.size

    fun fill(output: ShortArray, settings: MetronomeSettings, onBeat: (Long, Int) -> Unit) {
        if (beatsPerBar != settings.beatsPerBar) {
            beatsPerBar = settings.beatsPerBar
            nextBeatIndex = 0
        }
        val interval = sampleRate * 60.0 / settings.bpm
        var onset = nextBeatFrame.roundToLong()
        for (index in output.indices) {
            if (frame == onset) {
                playingClick = if (nextBeatIndex == 0) accents else beats
                clickOffset = 0
                onBeat(frame, nextBeatIndex)
                nextBeatIndex = (nextBeatIndex + 1) % beatsPerBar
                nextBeatFrame += interval
                onset = nextBeatFrame.roundToLong()
            }
            output[index] = if (clickOffset < playingClick.size) playingClick[clickOffset++] else 0
            frame++
        }
    }

    private fun click(frequency: Double, amplitude: Int): ShortArray =
        ShortArray(sampleRate * 48 / 1000) { index ->
            val seconds = index.toDouble() / sampleRate
            val attack = (seconds / .001).coerceAtMost(1.0)
            (amplitude * attack * exp(-110.0 * seconds) * sin(2.0 * PI * frequency * seconds)).toInt().toShort()
        }
}

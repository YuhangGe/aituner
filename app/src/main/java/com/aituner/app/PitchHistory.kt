package com.aituner.app

internal const val LOWEST_PIANO_NOTE = 21  // A0
internal const val HIGHEST_PIANO_NOTE = 108  // C8
internal const val PIANO_KEY_COUNT = HIGHEST_PIANO_NOTE - LOWEST_PIANO_NOTE + 1
internal const val PITCH_HISTORY_MILLIS = 60_000L

internal fun pianoPitch(hertz: Double): Float? = Note.position(hertz).toFloat()
    .takeIf { it in (LOWEST_PIANO_NOTE - 0.5f)..(HIGHEST_PIANO_NOTE + 0.5f) }

internal data class PitchSample(val timeMillis: Long, val position: Float?)

internal data class PitchTrace(
    val endMillis: Long = 0,
    val durationMillis: Long = 0,
    val samples: List<PitchSample> = emptyList(),
)

internal class PitchHistory {
    private val samples = ArrayDeque<PitchSample>()
    private var startMillis: Long? = null
    val recording: Boolean get() = startMillis != null

    fun start(timeMillis: Long): PitchTrace {
        samples.clear()
        startMillis = timeMillis
        return PitchTrace(endMillis = timeMillis)
    }

    fun record(timeMillis: Long, hertz: Double?): PitchTrace? {
        if (!recording) return null
        val sample = PitchSample(timeMillis, hertz?.let(::pianoPitch))
        val last = samples.lastOrNull()
        // Keep transitions to and from silence even if they occur between regular samples.
        if (last != null && timeMillis - last.timeMillis < 40 &&
            (sample.position == null) == (last.position == null)
        ) return null
        samples.addLast(sample)
        return snapshot(timeMillis)
    }

    fun stop(timeMillis: Long): PitchTrace? {
        if (!recording) return null
        val trace = snapshot(timeMillis)
        startMillis = null
        samples.clear()
        return trace
    }

    private fun snapshot(timeMillis: Long): PitchTrace {
        while (samples.firstOrNull()?.let { timeMillis - it.timeMillis > PITCH_HISTORY_MILLIS } == true) {
            samples.removeFirst()
        }
        return PitchTrace(
            endMillis = timeMillis,
            durationMillis = (timeMillis - checkNotNull(startMillis)).coerceIn(0, PITCH_HISTORY_MILLIS),
            samples = samples.toList(),
        )
    }
}

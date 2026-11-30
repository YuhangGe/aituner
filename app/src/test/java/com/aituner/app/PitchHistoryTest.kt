package com.aituner.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class PitchHistoryTest {
    @Test
    fun freezesMostRecentMinuteAndResetsOnNewRecording() {
        val history = PitchHistory()
        history.start(1000)
        for (time in 1000L..80_000L step 40) {
            history.record(time, if (time < 79_990) 440.0 else null)
        }
        val frozen = checkNotNull(history.stop(80_100))
        assertEquals(60_000L, frozen.durationMillis)
        assertEquals(80_100L, frozen.endMillis)
        assertTrue(frozen.samples.all { frozen.endMillis - it.timeMillis <= 60_000 })
        assertNull(frozen.samples.last().position)
        assertNull(history.record(80_200, 220.0))
        assertTrue(history.start(90_000).samples.isEmpty())
        assertEquals(57f, history.record(90_040, 220.0)?.samples?.single()?.position)
    }

    @Test
    fun preservesSilenceBoundariesAndMapsPianoEndpoints() {
        val history = PitchHistory()
        history.start(1000)
        history.record(1000, 440.0)
        history.record(1020, null)
        val trace = checkNotNull(history.record(1040, 220.0))
        assertEquals(listOf(69f, null, 57f), trace.samples.map { it.position })
        assertEquals(21f, pianoPitch(Note(21).frequency))
        assertEquals(108f, pianoPitch(Note(108).frequency))
        assertNull(pianoPitch(20.0))
        assertNull(pianoPitch(5000.0))
    }

    @Test
    fun estimatesBothEndsOfPianoRangeAtEitherCaptureRate() {
        for (rate in listOf(44_100, 48_000)) {
            for (midi in listOf(21, 108)) {
                val target = Note(midi)
                val samples = ShortArray(4096) { index ->
                    (8000 * sin(2 * PI * target.frequency * index / rate)).toInt().toShort()
                }
                val pitch = checkNotNull(YinDetector(rate, samples.size, minHertz = 26, maxHertz = 4500).detect(samples))
                assertTrue(abs(target.centsFrom(pitch)) < 12, "Wrong pitch for ${target.label}: $pitch Hz")
            }
        }
    }
}

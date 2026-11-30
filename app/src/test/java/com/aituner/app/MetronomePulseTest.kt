package com.aituner.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.math.roundToLong

class MetronomePulseTest {
    @Test
    fun emitsAccentsAndRegularBeatsOnTheSampleClock() {
        val rate = 48_000
        val output = ShortArray(rate * 3)
        val events = mutableListOf<Pair<Long, Int>>()
        MetronomePulse(rate).fill(output, MetronomeSettings(120, 3)) { frame, index ->
            events.add(frame to index)
        }

        assertEquals(listOf(0L, 24_000, 48_000, 72_000, 96_000, 120_000), events.map { it.first })
        assertEquals(listOf(0, 1, 2, 0, 1, 2), events.map { it.second })
        val downbeat = (0 until 2000).maxOf { abs(output[it].toInt()) }
        val offbeat = (24_000 until 26_000).maxOf { abs(output[it].toInt()) }
        assertTrue(downbeat > offbeat)
        assertTrue(output.sliceArray(2400 until 24_000).all { it == 0.toShort() })
    }

    @Test
    fun roundsEachBeatPositionWithoutAccumulatingDriftAcrossBuffers() {
        val rate = 48_000
        val pulse = MetronomePulse(rate)
        val settings = MetronomeSettings(137, 4)
        val buffer = ShortArray(427)
        val frames = mutableListOf<Long>()
        repeat(7000) {
            pulse.fill(buffer, settings) { frame, _ -> frames.add(frame) }
        }
        assertTrue(frames.size > 130)
        frames.forEachIndexed { index, frame ->
            assertEquals((index * rate * 60.0 / settings.bpm).roundToLong(), frame)
        }
    }
}

package com.aituner.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class PitchTest {
    @Test
    fun detectsAllSixStringsAndDetuningAtBothCaptureRates() {
        for (rate in listOf(44_100, 48_000)) {
            for (string in Note.guitar) {
                for (cents in listOf(-15.0, 0.0, 15.0)) {
                    val hertz = string.frequency * 2.0.pow(cents / 1200.0)
                    val samples = ShortArray(2048) { index ->
                        val phase = 2 * PI * hertz * index / rate
                        val envelope = exp(-index.toDouble() / rate * 3)
                        val signal = 0.45 * sin(phase) + 0.7 * sin(2 * phase) + 0.32 * sin(3 * phase)
                        (8000 * envelope * signal).toInt().toShort()
                    }
                    val pitch = checkNotNull(YinDetector(rate, samples.size).detect(samples))
                    assertTrue(
                        abs(string.centsFrom(pitch) - cents) < 3,
                        "${string.label}: expected $cents cents, got ${string.centsFrom(pitch)}",
                    )
                }
            }
        }
    }

    @Test
    fun rejectsSilenceDcAndWhiteNoise() {
        val detector = YinDetector(48_000, 2048)
        val noise = Random(42)
        assertNull(detector.detect(ShortArray(2048)))
        assertNull(detector.detect(ShortArray(2048) { 1000 }))
        assertNull(detector.detect(ShortArray(2048) { noise.nextInt(-4000, 4000).toShort() }))
    }

    @Test
    fun mapsPitchToNearestChromaticNote() {
        assertEquals("A4", Note.nearest(440.0).label)
        assertEquals("C♯4", Note.nearest(277.18).label)
    }
}

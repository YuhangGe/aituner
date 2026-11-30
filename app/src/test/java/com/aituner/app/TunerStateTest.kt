package com.aituner.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.pow

class TunerStateTest {
    @Test
    fun defaultsToHighEAndClearsAllSixReadingsAfterStopping() {
        var state = TunerState(capture = CaptureStatus.Listening)
        assertEquals("E4", state.selectedString.label)
        for (string in Note.guitar) {
            state = state.copy(selectedString = string).withPitch(string.frequency)
        }
        assertEquals(Note.guitar.associateWith { Tuning.InTune }, state.stringTuning)
        val stopped = state.afterCapture(CaptureStatus.Idle)
        assertNull(stopped.pitch)
        assertTrue(stopped.stringTuning.isEmpty())
        assertEquals(state.selectedString, stopped.selectedString)
    }

    @Test
    fun recordsOnlyTheSelectedStringAndKeepsItsLastReadingDuringSilence() {
        val lowE = Note.guitar.first()
        val highE = Note.guitar.last()
        var state = TunerState(capture = CaptureStatus.Listening).withPitch(highE.frequency)
        state = state.copy(selectedString = lowE)
            .withPitch(lowE.frequency * 2.0.pow(-15.0 / 1200))
            .withPitch(null)
            .withPitch(highE.frequency)
        assertEquals(mapOf(highE to Tuning.InTune, lowE to Tuning.Flat), state.stringTuning)

        state = state.withPitch(lowE.frequency * 2.0.pow(15.0 / 1200))
        assertEquals(mapOf(highE to Tuning.InTune, lowE to Tuning.Sharp), state.stringTuning)

        state = state.copy(mode = Mode.Pitch).withPitch(lowE.frequency)
        assertEquals(Tuning.Sharp, state.stringTuning[lowE])
    }
}

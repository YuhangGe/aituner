package com.aituner.app

import kotlin.math.abs

internal enum class Mode { Guitar, Pitch, Metronome }
internal enum class PermissionStatus { Granted, Request, Settings }
internal enum class CaptureStatus { Idle, Listening, Error }

internal enum class Tuning(val label: Int) {
    Flat(R.string.flat),
    InTune(R.string.center),
    Sharp(R.string.sharp);

    companion object {
        fun fromCents(cents: Double): Tuning = when {
            cents < -5.0 -> Flat
            cents > 5.0 -> Sharp
            else -> InTune
        }
    }
}

internal data class TunerState(
    val mode: Mode = Mode.Guitar,
    val selectedString: Note = Note.guitar.last(),
    val permission: PermissionStatus = PermissionStatus.Request,
    val capture: CaptureStatus = CaptureStatus.Idle,
    val pitch: Double? = null,
    val stringTuning: Map<Note, Tuning> = emptyMap(),
) {
    fun afterCapture(status: CaptureStatus): TunerState =
        copy(capture = status, pitch = null, stringTuning = emptyMap())

    fun withPitch(frequency: Double?): TunerState {
        if (mode != Mode.Guitar || capture != CaptureStatus.Listening || frequency == null) {
            return copy(pitch = frequency)
        }
        val cents = selectedString.centsFrom(frequency)
        // A note well outside the selected string's range should not spoil its last reading.
        if (abs(cents) > 150.0) return copy(pitch = frequency)

        val tuning = Tuning.fromCents(cents)
        val updated = if (stringTuning[selectedString] == tuning) stringTuning else stringTuning + (selectedString to tuning)
        return copy(pitch = frequency, stringTuning = updated)
    }
}

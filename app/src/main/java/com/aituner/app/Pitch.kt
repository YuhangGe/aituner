package com.aituner.app

import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

internal data class Note(val midi: Int) {
    val frequency: Double get() = 440.0 * 2.0.pow((midi - 69) / 12.0)
    val label: String get() = "${names[midi % 12]}${midi / 12 - 1}"

    fun centsFrom(hertz: Double): Double = 1200.0 * log2(hertz / frequency)

    companion object {
        private val names = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
        val guitar = listOf(40, 45, 50, 55, 59, 64).map(::Note)

        fun position(hertz: Double): Double = 69 + 12 * log2(hertz / 440)

        fun nearest(hertz: Double): Note = Note(position(hertz).roundToInt())
    }
}

internal class YinDetector(
    private val sampleRate: Int,
    private val windowSize: Int,
    minHertz: Int = 55,
    maxHertz: Int = 1500,
) {
    private val comparisonSize = windowSize / 2
    private val minLag = sampleRate / maxHertz
    private val maxLag = minOf(sampleRate / minHertz, windowSize - comparisonSize - 1)
    private val difference = DoubleArray(maxLag + 2)

    fun detect(samples: ShortArray): Double? {
        require(samples.size == windowSize)

        var sum = 0.0
        var energy = 0.0
        for (sample in samples) {
            val value = sample.toDouble()
            sum += value
            energy += value * value
        }
        val mean = sum / windowSize
        if (energy / windowSize - mean * mean < 24.0 * 24.0) return null

        // YIN's cumulative mean normalized difference, including shorter lags
        // outside the search range so that the normalization remains valid.
        difference[0] = 1.0
        var runningSum = 0.0
        for (lag in 1..maxLag + 1) {
            var squareSum = 0.0
            for (index in 0 until comparisonSize) {
                val delta = samples[index].toInt() - samples[index + lag]
                squareSum += delta.toDouble() * delta
            }
            runningSum += squareSum
            difference[lag] = if (runningSum == 0.0) 1.0 else lag * squareSum / runningSum
            val candidate = lag - 1
            if (candidate < minLag) continue
            val left = difference[candidate - 1]
            val center = difference[candidate]
            val right = difference[lag]
            if (center >= 0.15 || center > left || center >= right) continue

            val offset = 0.5 * (left - right) / (left - 2.0 * center + right)
            return sampleRate / (candidate + offset)
        }
        return null
    }
}

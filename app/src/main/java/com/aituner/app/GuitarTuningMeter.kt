package com.aituner.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp

private const val TRAIL_LIFETIME_NANOS = 720_000_000L
private const val SAMPLE_INTERVAL_NANOS = 32_000_000L

private data class TrailPoint(val position: Float, val time: Long)

private data class MeterFrame(
    val position: Float = 0f,
    val tuning: Tuning? = null,
    val time: Long = 0L,
    val trail: List<TrailPoint> = emptyList(),
)

@Composable
internal fun GuitarTuningMeter(note: Note, cents: Double?, listening: Boolean) {
    val latestCents by rememberUpdatedState(cents)
    var frame by remember(note, listening) { mutableStateOf(MeterFrame()) }

    LaunchedEffect(note, listening, cents != null) {
        if (!listening) return@LaunchedEffect
        val trail = ArrayDeque(frame.trail)
        var position = frame.position
        var previous = frame.time

        while (true) {
            val now = withFrameNanos { it }
            val reading = latestCents
            val tuning = reading?.let(Tuning::fromCents)
            val destination = if (tuning == Tuning.InTune) 0f else (reading ?: 0.0).coerceIn(-50.0, 50.0).toFloat()
            val elapsed = if (previous == 0L) 16_000_000L else now - previous
            val easing = (1.0 - exp(-elapsed / 58_000_000.0)).toFloat()
            position += (destination - position) * easing
            if (abs(destination - position) < .18f) position = destination

            while (trail.firstOrNull()?.let { now - it.time >= TRAIL_LIFETIME_NANOS } == true) {
                trail.removeFirst()
            }
            val lastPoint = trail.lastOrNull()
            if (reading != null && (lastPoint == null || now - lastPoint.time >= SAMPLE_INTERVAL_NANOS)) {
                trail.addLast(TrailPoint(position, now))
            }
            frame = MeterFrame(position, tuning, now, trail.toList())
            if (reading == null && trail.isEmpty() && position == 0f) break
            previous = now
        }
    }

    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val flat = if (dark) Color(0xFF9ACFFF) else Color(0xFF286BA4)
    val sharp = if (dark) Color(0xFFFFCA77) else Color(0xFF975C14)
    val inTune = tuningSuccessColor()

    Canvas(Modifier.fillMaxWidth().height(86.dp).clearAndSetSemantics {}) {
        val reading = frame
        val cursorY = 15.dp.toPx()
        val bottom = size.height - 4.dp.toPx()
        val edge = 9.dp.toPx()
        fun x(cents: Float) = edge + ((cents + 50f) / 100f) * (size.width - 2 * edge)
        fun trailPosition(point: TrailPoint): Offset {
            val age = (reading.time - point.time).toFloat() / TRAIL_LIFETIME_NANOS
            return Offset(x(point.position), cursorY + age * (bottom - cursorY))
        }

        val centered = reading.tuning == Tuning.InTune && reading.position == 0f
        val ink = when (reading.tuning) {
            Tuning.Flat -> flat
            Tuning.Sharp -> sharp
            Tuning.InTune -> inTune
            null -> colors.onSurfaceVariant
        }
        val grid = colors.onSurfaceVariant.copy(alpha = .17f)
        drawRect(
            color = inTune.copy(alpha = if (centered) .14f else .06f),
            topLeft = Offset(x(-5f), 3.dp.toPx()),
            size = Size(x(5f) - x(-5f), bottom - 3.dp.toPx()),
        )
        for (tick in -50..50 step 10) {
            val lineX = x(tick.toFloat())
            drawLine(
                color = if (tick == 0) inTune.copy(alpha = if (centered) .8f else .55f) else grid,
                start = Offset(lineX, 3.dp.toPx()),
                end = Offset(lineX, bottom),
                strokeWidth = if (tick == 0) 1.5.dp.toPx() else 1.dp.toPx(),
            )
        }
        for (line in 1..3) {
            val y = cursorY + (bottom - cursorY) * line / 3
            drawLine(grid, Offset(edge, y), Offset(size.width - edge, y), strokeWidth = 1.dp.toPx())
        }

        var last = Offset(x(reading.position), cursorY)
        for (point in reading.trail.asReversed()) {
            val next = trailPosition(point)
            val fade = (1f - (reading.time - point.time).toFloat() / TRAIL_LIFETIME_NANOS).coerceIn(0f, 1f)
            drawLine(ink.copy(alpha = .65f * fade * fade), last, next, 2.5.dp.toPx(), StrokeCap.Round)
            last = next
        }

        val cursor = Offset(x(reading.position), cursorY)
        if (reading.tuning == null) {
            drawCircle(ink.copy(alpha = .7f), radius = 5.dp.toPx(), center = cursor, style = Stroke(1.5.dp.toPx()))
        } else {
            if (centered) drawCircle(ink.copy(alpha = .19f), radius = 12.dp.toPx(), center = cursor)
            drawCircle(ink, radius = 7.dp.toPx(), center = cursor)
            drawCircle(colors.surfaceContainer, radius = 2.dp.toPx(), center = cursor)
        }
    }
}

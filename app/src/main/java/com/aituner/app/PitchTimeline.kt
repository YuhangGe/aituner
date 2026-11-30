package com.aituner.app

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val KeyWidth = 26.dp
private val TimeGutter = 43.dp
private val TimeSpacing = 22.dp
private val TimeOrigin = 16.dp

@Composable
internal fun PitchTimeline(trace: PitchTrace, livePitch: Double?, listening: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val chartDescription = stringResource(R.string.pitch_chart)
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = colors.onSurfaceVariant)
    val livePosition = livePitch?.let(::pianoPitch)
    val liveCursor = animateFloatAsState(
        targetValue = livePosition ?: trace.samples.lastOrNull { it.position != null }?.position ?: 69f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "Pitch cursor",
    )

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val viewportWidthPx = with(density) { (maxWidth - TimeGutter).toPx().coerceAtLeast(1f) }
            val keyPx = with(density) { KeyWidth.toPx() }
            val sidePaddingPx = viewportWidthPx / 2
            val pianoWidth = KeyWidth * PIANO_KEY_COUNT + with(density) { (sidePaddingPx * 2).toDp() }
            fun pitchOffset(position: Float) = (position - LOWEST_PIANO_NOTE + 0.5f) * keyPx
            val horizontal = rememberScrollState(pitchOffset(69f).roundToInt())
            val vertical = rememberScrollState()
            val following = listening && livePosition != null
            // Use the same animated position for the cursor, the keys, and the trace.
            fun chartOffset() = if (following) pitchOffset(liveCursor.value) else horizontal.value.toFloat()
            LaunchedEffect(following, keyPx, viewportWidthPx) {
                if (!following) return@LaunchedEffect
                snapshotFlow { liveCursor.value }.collect { pitch ->
                    val target = pitchOffset(pitch).roundToInt().coerceIn(0, horizontal.maxValue)
                    if (horizontal.value != target) horizontal.scrollTo(target)
                }
            }
            LaunchedEffect(listening) {
                if (listening) vertical.scrollTo(0)
            }

            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.width(TimeGutter).height(44.dp))
                    Canvas(Modifier.weight(1f).height(44.dp).clipToBounds()) {
                        val scroll = chartOffset()
                        for (midi in LOWEST_PIANO_NOTE..HIGHEST_PIANO_NOTE) {
                            val x = sidePaddingPx + (midi - LOWEST_PIANO_NOTE) * keyPx - scroll
                            if (x + keyPx < 0 || x > size.width) continue
                            val sharp = isBlackKey(midi)
                            val sounding = livePosition?.roundToInt() == midi && listening
                            val fill = when {
                                sounding -> colors.primaryContainer
                                sharp -> colors.inverseSurface
                                else -> colors.surface
                            }
                            drawRect(fill, Offset(x, 0f), Size(keyPx - 1.dp.toPx(), size.height - 1.dp.toPx()))
                            if (!sharp || sounding) {
                                val keyLabel = textMeasurer.measure(Note(midi).label, labelStyle.copy(
                                    color = if (sounding) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                ))
                                drawText(keyLabel, topLeft = Offset(x + (keyPx - keyLabel.size.width) / 2, size.height - keyLabel.size.height - 6.dp.toPx()))
                            }
                        }
                        drawLine(colors.outlineVariant, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f))
                    }
                }

                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val historyHeight = maxOf(maxHeight, TimeOrigin + TimeSpacing * (trace.durationMillis / 1000f) + 20.dp)
                    Row(Modifier.fillMaxSize()) {
                        Canvas(Modifier.width(TimeGutter).fillMaxHeight().clipToBounds()) {
                            val origin = TimeOrigin.toPx() - vertical.value
                            for (seconds in 0..60 step 5) {
                                if (seconds * 1000L > trace.durationMillis) break
                                val y = origin + seconds * TimeSpacing.toPx()
                                if (y < -15.dp.toPx() || y > size.height + 15.dp.toPx()) continue
                                val label = textMeasurer.measure(
                                    "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
                                    labelStyle,
                                )
                                drawText(label, topLeft = Offset((size.width - label.size.width) / 2, y - label.size.height / 2f))
                            }
                            drawLine(colors.outlineVariant, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height))
                        }
                        Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
                            Spacer(
                                Modifier.fillMaxSize()
                                    .semantics { contentDescription = chartDescription }
                                    .horizontalScroll(horizontal, enabled = !listening)
                                    .width(pianoWidth)
                                    .verticalScroll(vertical)
                                    .height(historyHeight),
                            )
                            Canvas(Modifier.matchParentSize().clipToBounds()) {
                                val scroll = chartOffset()
                                val timeOffset = vertical.value
                                val origin = TimeOrigin.toPx() - timeOffset
                                val timeScale = TimeSpacing.toPx() / 1000f
                                fun x(midi: Float) = sidePaddingPx + pitchOffset(midi) - scroll
                                fun y(age: Long) = origin + age * timeScale

                                for (midi in LOWEST_PIANO_NOTE..HIGHEST_PIANO_NOTE) {
                                    val left = x(midi.toFloat()) - keyPx / 2
                                    if (left + keyPx < 0 || left > size.width) continue
                                    if (isBlackKey(midi)) {
                                        drawRect(colors.surfaceContainerHigh, Offset(left, 0f), Size(keyPx, size.height))
                                    }
                                    drawLine(
                                        colors.outlineVariant.copy(alpha = if (midi % 12 == 0) .85f else .4f),
                                        Offset(left, 0f), Offset(left, size.height),
                                    )
                                }
                                for (seconds in 0..60) {
                                    if (seconds * 1000L > trace.durationMillis) break
                                    val tickY = y(seconds * 1000L)
                                    if (tickY !in 0f..size.height) continue
                                    drawLine(
                                        colors.outlineVariant.copy(alpha = if (seconds % 5 == 0) .9f else .4f),
                                        Offset(0f, tickY), Offset(size.width, tickY),
                                    )
                                }

                                var previous: Offset? = null
                                var previousTime = Long.MAX_VALUE
                                for (index in trace.samples.indices.reversed()) {
                                    val sample = trace.samples[index]
                                    val age = trace.endMillis - sample.timeMillis
                                    val currentY = y(age)
                                    if (currentY > size.height + 12.dp.toPx()) break
                                    val position = sample.position
                                    if (position == null || currentY < -12.dp.toPx()) {
                                        previous = null
                                        continue
                                    }
                                    val point = Offset(x(position), currentY)
                                    val ink = colors.primary.copy(alpha = if (age < 1000) .9f else .65f)
                                    val last = previous
                                    if (last != null && previousTime - sample.timeMillis <= 200) {
                                        drawLine(ink, last, point, 2.5.dp.toPx(), StrokeCap.Round)
                                    } else {
                                        drawCircle(ink, 2.5.dp.toPx(), point)
                                    }
                                    previous = point
                                    previousTime = sample.timeMillis
                                }

                                if (listening && livePosition != null && origin >= 0f) {
                                    val cursor = Offset(x(liveCursor.value), origin)
                                    val newest = trace.samples.lastOrNull()?.position
                                    if (newest != null) {
                                        drawLine(colors.primary, cursor, Offset(x(newest), y(trace.endMillis - trace.samples.last().timeMillis)), 2.dp.toPx(), StrokeCap.Round)
                                    }
                                    drawCircle(colors.primary.copy(alpha = .2f), 10.dp.toPx(), cursor)
                                    drawCircle(colors.primary, 5.dp.toPx(), cursor)
                                    drawCircle(colors.onPrimary, 1.5.dp.toPx(), cursor)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isBlackKey(midi: Int): Boolean = when (midi % 12) {
    1, 3, 6, 8, 10 -> true
    else -> false
}

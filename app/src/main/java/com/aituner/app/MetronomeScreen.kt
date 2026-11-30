package com.aituner.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun MetronomeControls(state: MetronomeState, onSettings: (MetronomeSettings) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val settings = state.settings
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = { onSettings(settings.copy(bpm = settings.bpm - 1)) },
                    enabled = settings.bpm > MIN_BPM,
                ) {
                    Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.tempo_decrease))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(settings.bpm.toString(), style = MaterialTheme.typography.displayLarge)
                    Text(
                        stringResource(R.string.bpm),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(
                    onClick = { onSettings(settings.copy(bpm = settings.bpm + 1)) },
                    enabled = settings.bpm < MAX_BPM,
                ) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.tempo_increase))
                }
            }
            val slider = remember { SliderState(trackRange = MIN_BPM.toFloat()..MAX_BPM.toFloat()) }
            slider.value = settings.bpm.toFloat()
            Slider(
                state = slider,
                modifier = Modifier.fillMaxWidth(),
                onValueChange = { onSettings(settings.copy(bpm = it.roundToInt().coerceIn(MIN_BPM, MAX_BPM))) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(settings.beatsPerBar) { beat ->
                    val sounding = state.beat == beat
                    Box(
                        modifier = Modifier.size(44.dp).background(
                            color = when {
                                sounding -> colors.primary
                                beat == 0 -> colors.primaryContainer
                                else -> colors.surfaceContainerHighest
                            },
                            shape = CircleShape,
                        ).semantics { selected = sounding },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (beat + 1).toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = when {
                                sounding -> colors.onPrimary
                                beat == 0 -> colors.onPrimaryContainer
                                else -> colors.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.time_signature),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (beats in 2..4) {
                FilterChip(
                    selected = settings.beatsPerBar == beats,
                    onClick = { onSettings(settings.copy(beatsPerBar = beats)) },
                    label = { Text("$beats/4") },
                )
            }
        }
    }
    if (state.failed) {
        Text(stringResource(R.string.metronome_error), color = colors.error)
    }
}

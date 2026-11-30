package com.aituner.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun TunerScreen(
    state: TunerState,
    pitchTrace: PitchTrace,
    metronome: MetronomeState,
    onMetronomeSettings: (MetronomeSettings) -> Unit,
    onMode: (Mode) -> Unit,
    onString: (Note) -> Unit,
    onPermission: () -> Unit,
    onToggle: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                for (mode in Mode.entries) {
                    NavigationBarItem(
                        selected = state.mode == mode,
                        onClick = { onMode(mode) },
                        icon = {
                            Icon(painterResource(when (mode) {
                                Mode.Guitar -> R.drawable.ic_tune
                                Mode.Pitch -> R.drawable.ic_wave
                                Mode.Metronome -> R.drawable.ic_metronome
                            }), contentDescription = null)
                        },
                        label = { Text(stringResource(modeTitle(mode))) },
                    )
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.mode != Mode.Metronome && state.permission != PermissionStatus.Granted) {
                PermissionBanner(state.permission, onPermission)
            }
            Box(
                Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.TopCenter,
            ) {
                key(state.mode) {
                    val content = Modifier.widthIn(max = 520.dp).fillMaxWidth()
                    val listening = state.capture == CaptureStatus.Listening
                    when (state.mode) {
                        Mode.Guitar -> Column(
                            modifier = content.verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            TunerHeading(Mode.Guitar, listening, onToggle)
                            ReadingCard(state)
                            GuitarHeadstock(state.selectedString, state.stringTuning, onString)
                        }
                        Mode.Pitch -> Column(
                            modifier = content.fillMaxHeight().padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TunerHeading(Mode.Pitch, listening, onToggle)
                            PitchReading(state)
                            PitchTimeline(pitchTrace, state.pitch, listening, Modifier.weight(1f).fillMaxWidth())
                            Text(
                                stringResource(R.string.pitch_chart_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Mode.Metronome -> Column(
                            modifier = content.verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            TunerHeading(Mode.Metronome, metronome.playing, onToggle)
                            MetronomeControls(metronome, onMetronomeSettings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TunerHeading(mode: Mode, active: Boolean, onToggle: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(modeTitle(mode)),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            FilledIconButton(onClick = onToggle) {
                Icon(
                    painterResource(if (active) R.drawable.ic_stop else R.drawable.ic_play),
                    contentDescription = stringResource(if (active) R.string.stop else when (mode) {
                        Mode.Guitar -> R.string.start_tuning
                        Mode.Pitch -> R.string.start_detection
                        Mode.Metronome -> R.string.start_metronome
                    }),
                )
            }
        }
        val subtitle = when (mode) {
            Mode.Guitar -> R.string.standard_tuning
            Mode.Pitch -> R.string.chromatic_pitch
            Mode.Metronome -> null
        }
        if (subtitle != null) {
            Text(
                stringResource(subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun modeTitle(mode: Mode): Int = when (mode) {
    Mode.Guitar -> R.string.guitar_tab
    Mode.Pitch -> R.string.pitch_tab
    Mode.Metronome -> R.string.metronome_tab
}

@Composable
private fun PermissionBanner(permission: PermissionStatus, onPermission: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onPermission,
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp)
            .heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.tertiaryContainer,
            contentColor = colors.onTertiaryContainer,
        ),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = null)
            Text(stringResource(
                if (permission == PermissionStatus.Settings) R.string.permission_settings else R.string.permission_warning,
            ))
        }
    }
}

@Composable
private fun ReadingCard(state: TunerState) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val pitch = state.pitch
    val target = state.selectedString
    val cents = pitch?.let(target::centsFrom)
    val status = when {
        state.capture == CaptureStatus.Error -> R.string.audio_error
        state.capture == CaptureStatus.Idle -> R.string.idle
        cents == null -> R.string.waiting_guitar
        else -> Tuning.fromCents(cents).label
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurface),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.target_string, target.label, target.frequency),
                style = typography.labelLarge,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(target.label, style = typography.displayLarge)
            Text(
                if (pitch == null) stringResource(R.string.empty_frequency) else stringResource(R.string.current_frequency, pitch),
                style = typography.titleMedium,
                color = colors.onSurfaceVariant,
            )
            GuitarTuningMeter(
                note = target,
                cents = cents,
                listening = state.capture == CaptureStatus.Listening,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (tick in listOf("−50", "0", "+50")) {
                    Text(tick, style = typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            Text(
                if (cents == null) stringResource(R.string.empty_note) else stringResource(R.string.deviation, cents),
                modifier = Modifier.padding(top = 8.dp),
                style = typography.titleMedium,
            )
            Text(
                stringResource(status),
                style = typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = when {
                    status == R.string.center -> tuningSuccessColor()
                    status == R.string.audio_error -> colors.error
                    else -> colors.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun PitchReading(state: TunerState) {
    val pitch = state.pitch
    val status = when (state.capture) {
        CaptureStatus.Error -> R.string.audio_error
        CaptureStatus.Idle -> R.string.idle
        CaptureStatus.Listening -> R.string.waiting_pitch
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(pitch?.let { Note.nearest(it).label } ?: stringResource(R.string.empty_note),
            style = MaterialTheme.typography.headlineMedium)
        Text(
            text = if (pitch == null) stringResource(status) else stringResource(R.string.current_frequency, pitch),
            style = MaterialTheme.typography.bodyLarge,
            color = if (state.capture == CaptureStatus.Error) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CueSoundType
import com.example.ui.components.PendulumMetronomeCanvas
import com.example.ui.components.QuickMixerBottomSheet
import com.example.viewmodel.MeditationUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetronomeScreen(
    uiState: MeditationUiState,
    onSetBpm: (Int) -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onSetMetronomeSound: (CueSoundType) -> Unit,
    onPreviewCue: (CueSoundType) -> Unit,
    onSetAccentEvery: (Int) -> Unit,
    onToggleMetronome: () -> Unit,
    onSetBreathCueVolume: (Float) -> Unit,
    onToggleBreathCuesMute: () -> Unit,
    onSetMetronomeVolume: (Float) -> Unit,
    onToggleMetronomeMute: () -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onToggleAmbientMute: () -> Unit,
    onTestMix: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val settings = uiState.settings
    val metro = uiState.metronome
    var showSoundPicker by remember { mutableStateOf(false) }
    var showQuickMixer by remember { mutableStateOf(false) }

    val secondsPerBeat = 60.0 / settings.metronomeBpm.coerceAtLeast(10)
    val tempoCharacterRes = when {
        settings.metronomeBpm <= 18 -> R.string.metronome_tempo_deep
        settings.metronomeBpm <= 32 -> R.string.metronome_tempo_very_slow
        settings.metronomeBpm <= 54 -> R.string.metronome_tempo_slow
        settings.metronomeBpm <= 84 -> R.string.metronome_tempo_moderate
        else -> R.string.metronome_tempo_active
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Screen Title + Quick 3-Bus Mixer Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.metronome_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = { showQuickMixer = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("metronome_quick_mixer_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_open_mixer),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sculptural Pendulum Visual Container
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 16.dp, start = 12.dp, end = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PendulumMetronomeCanvas(
                        pendulumAngleNormalized = metro.pendulumAngle,
                        bpm = settings.metronomeBpm,
                        isRunning = metro.isRunning,
                        beatPulseStrength = metro.beatPulseStrength,
                        lastBeatWasAccent = metro.lastBeatWasAccent,
                        accentEvery = settings.metronomeAccentEvery,
                        currentBeatIndex = metro.currentBeatIndex,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Large Serif BPM Readout
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = settings.metronomeBpm.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 56.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.metronome_bpm_unit),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }

                    Text(
                        text = "${stringResource(tempoCharacterRes)} · ${
                            stringResource(
                                R.string.metronome_interval_format,
                                String.format(Locale("ru"), "%.2f", secondsPerBeat),
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Start / Stop + Tap Tempo Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onToggleMetronome,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(56.dp)
                        .testTag("metronome_play_stop_button"),
                ) {
                    Icon(
                        imageVector = if (metro.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (metro.isRunning) R.string.metronome_stop else R.string.metronome_start,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                OutlinedButton(
                    onClick = onTapTempo,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("metronome_tap_tempo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.metronome_tap_tempo),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Fine BPM Adjustment Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Slider(
                        value = settings.metronomeBpm.toFloat(),
                        onValueChange = { onSetBpm(it.roundToInt()) },
                        valueRange = 10f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("metronome_bpm_slider"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BpmStepButton(
                            label = "−5",
                            onClick = { onAdjustBpm(-5) },
                            tag = "bpm_dec_5",
                            modifier = Modifier.weight(1f),
                        )
                        BpmStepButton(
                            label = "−1",
                            onClick = { onAdjustBpm(-1) },
                            tag = "bpm_dec_1",
                            modifier = Modifier.weight(1f),
                        )
                        BpmStepButton(
                            label = "+1",
                            onClick = { onAdjustBpm(1) },
                            tag = "bpm_inc_1",
                            modifier = Modifier.weight(1f),
                        )
                        BpmStepButton(
                            label = "+5",
                            onClick = { onAdjustBpm(5) },
                            tag = "bpm_inc_5",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = stringResource(R.string.metronome_quick_tempos),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val quickTempos = listOf(12, 20, 30, 40, 60, 80)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickTempos.forEach { presetBpm ->
                            val isSelected = settings.metronomeBpm == presetBpm
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSetBpm(presetBpm) },
                                label = { Text("$presetBpm") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("quick_bpm_$presetBpm"),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sound & Accent Configuration Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Sound Picker Row
                    Surface(
                        onClick = { showSoundPicker = true },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("metronome_sound_picker_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.metronome_sound_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = stringResource(settings.metronomeSound.titleRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onPreviewCue(settings.metronomeSound) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("metronome_preview_sound_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_preview_sound),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    // Measure Accent Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.metronome_accent_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val accentOptions = listOf(0, 2, 3, 4, 6, 8)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            accentOptions.forEach { count ->
                                val selected = settings.metronomeAccentEvery == count
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetAccentEvery(count) },
                                    label = {
                                        Text(
                                            text = if (count == 0) {
                                                stringResource(R.string.metronome_accent_none)
                                            } else {
                                                stringResource(R.string.metronome_accent_every_format, count)
                                            },
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("accent_chip_$count"),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showSoundPicker) {
        ModalBottomSheet(
            onDismissRequest = { showSoundPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            CueSoundPickerSheetContent(
                selectedSound = settings.metronomeSound,
                onSelect = {
                    onSetMetronomeSound(it)
                    showSoundPicker = false
                },
                onPreview = onPreviewCue,
            )
        }
    }

    if (showQuickMixer) {
        QuickMixerBottomSheet(
            settings = settings,
            busLevels = uiState.busLevels,
            onSetBreathCueVolume = onSetBreathCueVolume,
            onToggleBreathCuesMute = onToggleBreathCuesMute,
            onSetMetronomeVolume = onSetMetronomeVolume,
            onToggleMetronomeMute = onToggleMetronomeMute,
            onSetAmbientVolume = onSetAmbientVolume,
            onToggleAmbientMute = onToggleAmbientMute,
            onTestMix = onTestMix,
            onDismiss = { showQuickMixer = false },
        )
    }
}

@Composable
private fun BpmStepButton(
    label: String,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(vertical = 12.dp),
        modifier = modifier
            .height(48.dp)
            .testTag(tag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

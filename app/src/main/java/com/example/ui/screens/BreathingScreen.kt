package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AmbientSoundType
import com.example.model.BreathingPhase
import com.example.model.BreathingPresetId
import com.example.model.SessionDurationOption
import com.example.model.formatHalfSecond
import com.example.ui.components.BreathingVisualCanvas
import com.example.ui.components.DailyProgressBottomSheet
import com.example.ui.components.DailyProgressSummaryCard
import com.example.ui.components.QuickMixerBottomSheet
import com.example.viewmodel.MeditationUiState
import com.example.widget.BreathingAppWidgetProvider
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreathingScreen(
    uiState: MeditationUiState,
    onSelectPreset: (BreathingPresetId) -> Unit,
    onAdjustPhase: (BreathingPhase, Float) -> Unit,
    onResetPresetDefaults: () -> Unit,
    onSetSessionDuration: (SessionDurationOption) -> Unit,
    onToggleBreathing: () -> Unit,
    onResetBreathing: () -> Unit,
    onToggleAmbientQuick: () -> Unit,
    onSetBreathCueVolume: (Float) -> Unit,
    onToggleBreathCuesMute: () -> Unit,
    onSetMetronomeVolume: (Float) -> Unit,
    onToggleMetronomeMute: () -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onToggleAmbientMute: () -> Unit,
    onTestMix: () -> Unit,
    onSetDailyGoalMinutes: (Int) -> Unit,
    onOpenSoundsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = uiState.settings
    val breathing = uiState.breathing
    var showPracticeSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showQuickMixer by remember { mutableStateOf(false) }
    var showDailyProgressSheet by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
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

            // Top Sanctuary Bar: Title + Quick Timer & Ambient Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(settings.selectedPreset.titleRes),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.breathing_cycle_duration_format,
                            formatHalfSecond(settings.totalCycleSec),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Session Timer Pill
                    Surface(
                        onClick = { showTimerSheet = true },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("session_timer_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = stringResource(R.string.breathing_timer_label),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            val timerText = when {
                                breathing.sessionRemainingSec != null && (breathing.isRunning || breathing.completedCycles > 0) -> {
                                    formatCountdown(breathing.sessionRemainingSec)
                                }
                                settings.sessionDuration.minutes != null -> {
                                    stringResource(R.string.breathing_timer_minutes_format, settings.sessionDuration.minutes)
                                }
                                else -> "∞"
                            }
                            Text(
                                text = timerText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    // Quick Ambient Toggle Button
                    val ambientActive = settings.ambientSound != AmbientSoundType.NONE &&
                        (settings.ambientAlwaysOn || uiState.isAmbientStandalonePlaying || breathing.isRunning)
                    FilledTonalIconButton(
                        onClick = onToggleAmbientQuick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("quick_ambient_toggle"),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (ambientActive) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            contentColor = if (ambientActive) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = if (settings.ambientSound == AmbientSoundType.NONE) {
                                Icons.Outlined.VolumeOff
                            } else {
                                Icons.Rounded.WaterDrop
                            },
                            contentDescription = stringResource(R.string.cd_toggle_ambient),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Horizontal Preset Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BreathingPresetId.entries.forEach { preset ->
                    val selected = settings.selectedPreset == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPreset(preset) },
                        label = {
                            Text(
                                text = stringResource(preset.titleRes),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier.testTag("preset_chip_${preset.name.lowercase()}"),
                    )
                }
                IconButton(
                    onClick = { showPracticeSheet = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_practice_details_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_select_practice),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Breathing Lotus / Box Centerpiece Visual
            BreathingVisualCanvas(
                phase = breathing.currentPhase,
                phaseProgress = breathing.phaseProgress,
                phaseRemainingSec = breathing.phaseRemainingSec,
                isRunning = breathing.isRunning,
                isCompleted = breathing.isCompleted,
                isBoxVisual = settings.selectedPreset.isBoxVisual,
                completedCycles = breathing.completedCycles,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Play / Pause + Reset Action Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = onResetBreathing,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("breathing_reset_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_practice),
                    )
                }

                Button(
                    onClick = onToggleBreathing,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 34.dp, vertical = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("breathing_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (breathing.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            breathing.isRunning -> stringResource(R.string.breathing_pause)
                            breathing.completedCycles > 0 && !breathing.isCompleted -> stringResource(R.string.breathing_resume)
                            else -> stringResource(R.string.breathing_start)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                FilledTonalIconButton(
                    onClick = { showQuickMixer = true },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("breathing_quick_mixer_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_open_mixer),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 0.5-Second Precision Phase Timing Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.breathing_fine_tune),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(
                            onClick = onResetPresetDefaults,
                            modifier = Modifier.testTag("reset_preset_defaults_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.breathing_reset_preset),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PhaseDurationStepper(
                            phase = BreathingPhase.INHALE,
                            durationSec = settings.inhaleSec,
                            isCurrentActive = breathing.isRunning && breathing.currentPhase == BreathingPhase.INHALE,
                            onStep = { onAdjustPhase(BreathingPhase.INHALE, it) },
                            modifier = Modifier.weight(1f),
                        )
                        PhaseDurationStepper(
                            phase = BreathingPhase.HOLD_IN,
                            durationSec = settings.holdInSec,
                            isCurrentActive = breathing.isRunning && breathing.currentPhase == BreathingPhase.HOLD_IN,
                            onStep = { onAdjustPhase(BreathingPhase.HOLD_IN, it) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PhaseDurationStepper(
                            phase = BreathingPhase.EXHALE,
                            durationSec = settings.exhaleSec,
                            isCurrentActive = breathing.isRunning && breathing.currentPhase == BreathingPhase.EXHALE,
                            onStep = { onAdjustPhase(BreathingPhase.EXHALE, it) },
                            modifier = Modifier.weight(1f),
                        )
                        PhaseDurationStepper(
                            phase = BreathingPhase.HOLD_OUT,
                            durationSec = settings.holdOutSec,
                            isCurrentActive = breathing.isRunning && breathing.currentPhase == BreathingPhase.HOLD_OUT,
                            onStep = { onAdjustPhase(BreathingPhase.HOLD_OUT, it) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active Audio Summary Pill (Inhale / Exhale / Ambient)
            Surface(
                onClick = onOpenSoundsTab,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audio_summary_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.phase_inhale)}: ${stringResource(settings.inhaleCueSound.titleRes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${stringResource(R.string.phase_exhale)}: ${stringResource(settings.exhaleCueSound.titleRes)} · ${stringResource(settings.ambientSound.titleRes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.nav_sounds),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Daily Breathwork Progress Summary Card (backed by local DataStore)
            DailyProgressSummaryCard(
                summary = uiState.dailyProgress,
                liveExtraSeconds = uiState.liveUnflushedPracticeSec,
                onClick = { showDailyProgressSheet = true },
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 1-Tap Pin Home Screen Widget Action
            val context = LocalContext.current
            val unsupportedMsg = stringResource(R.string.widget_pin_unsupported)
            Surface(
                onClick = {
                    val pinned = BreathingAppWidgetProvider.requestPinWidget(context)
                    if (!pinned) {
                        Toast.makeText(context, unsupportedMsg, Toast.LENGTH_LONG).show()
                    }
                },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_home_widget_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.widget_pin_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showPracticeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPracticeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.breathing_choose_practice),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                BreathingPresetId.entries.forEach { preset ->
                    val isSelected = settings.selectedPreset == preset
                    Surface(
                        onClick = {
                            onSelectPreset(preset)
                            showPracticeSheet = false
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_preset_${preset.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(preset.titleRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(preset.descriptionRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = formatPresetPattern(preset),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTimerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimerSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.breathing_timer_label),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                SessionDurationOption.entries.forEach { option ->
                    val selected = settings.sessionDuration == option
                    Surface(
                        onClick = {
                            onSetSessionDuration(option)
                            showTimerSheet = false
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timer_option_${option.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (option.minutes == null) {
                                    stringResource(R.string.breathing_timer_infinite)
                                } else {
                                    stringResource(R.string.breathing_timer_minutes_format, option.minutes)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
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

    if (showDailyProgressSheet) {
        DailyProgressBottomSheet(
            summary = uiState.dailyProgress,
            liveExtraSeconds = uiState.liveUnflushedPracticeSec,
            onSetDailyGoalMinutes = onSetDailyGoalMinutes,
            onDismiss = { showDailyProgressSheet = false },
        )
    }
}

@Composable
private fun PhaseDurationStepper(
    phase: BreathingPhase,
    durationSec: Float,
    isCurrentActive: Boolean,
    onStep: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isCurrentActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrentActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(phase.labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = { onStep(-0.5f) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("phase_dec_${phase.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease_duration),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val valueText = if (durationSec <= 0f) {
                        stringResource(R.string.breathing_skip_phase)
                    } else {
                        formatHalfSecond(durationSec)
                    }
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (durationSec <= 0f) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    if (durationSec > 0f) {
                        Text(
                            text = stringResource(R.string.breathing_sec_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = { onStep(0.5f) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("phase_inc_${phase.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase_duration),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

private fun formatPresetPattern(preset: BreathingPresetId): String {
    val parts = listOf(
        preset.defaultInhaleSec,
        preset.defaultHoldInSec,
        preset.defaultExhaleSec,
        preset.defaultHoldOutSec,
    ).filter { it > 0f }.map { formatHalfSecond(it) }
    return parts.joinToString("–")
}

private fun formatCountdown(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%d:%02d", m, s)
}

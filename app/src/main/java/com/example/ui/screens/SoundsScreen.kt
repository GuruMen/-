package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AmbientSoundType
import com.example.model.BreathingCueMode
import com.example.model.CueSoundType
import com.example.model.ThemeMode
import com.example.ui.components.AudioMixerPanel
import com.example.viewmodel.MeditationUiState
import kotlin.math.roundToInt

private enum class CuePickerTarget {
    INHALE, EXHALE, HOLD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundsScreen(
    uiState: MeditationUiState,
    onSetInhaleCue: (CueSoundType) -> Unit,
    onSetExhaleCue: (CueSoundType) -> Unit,
    onSetHoldCue: (CueSoundType) -> Unit,
    onPreviewCue: (CueSoundType, Boolean) -> Unit,
    onSetPitchShift: (Int) -> Unit,
    onPreviewPitch: () -> Unit,
    onSetCueMode: (BreathingCueMode) -> Unit,
    onSetAmbientSound: (AmbientSoundType) -> Unit,
    onSetSecondaryAmbientSound: (AmbientSoundType) -> Unit,
    onSetSecondaryAmbientMix: (Float) -> Unit,
    onSetAmbientAlwaysOn: (Boolean) -> Unit,
    onToggleAmbientPreview: () -> Unit,
    onSetBreathCueVolume: (Float) -> Unit,
    onToggleBreathCuesMute: () -> Unit,
    onSetMetronomeVolume: (Float) -> Unit,
    onToggleMetronomeMute: () -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onToggleAmbientMute: () -> Unit,
    onTestMix: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val settings = uiState.settings
    var activePicker by remember { mutableStateOf<CuePickerTarget?>(null) }

    val isAmbientPlayingNow = (
        settings.ambientSound != AmbientSoundType.NONE ||
            settings.secondaryAmbientSound != AmbientSoundType.NONE
        ) && !settings.isAmbientMuted && (
        settings.ambientAlwaysOn ||
            uiState.isAmbientStandalonePlaying ||
            uiState.breathing.isRunning ||
            uiState.metronome.isRunning
        )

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Sanctuary Atmosphere Hero Banner Card
            Surface(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sanctuary_banner_1795861442646),
                        contentDescription = stringResource(R.string.cd_sanctuary_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x660D1318),
                                        Color(0xD80D1318),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.sounds_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color(0xFFF3EEE4),
                            )
                            Text(
                                text = stringResource(R.string.sounds_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC2CCD4),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val ambientHeaderText = if (settings.secondaryAmbientSound != AmbientSoundType.NONE) {
                                    "${stringResource(settings.ambientSound.titleRes)} + ${stringResource(settings.secondaryAmbientSound.titleRes)}"
                                } else {
                                    stringResource(settings.ambientSound.titleRes)
                                }
                                Text(
                                    text = ambientHeaderText,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFEDD09B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(settings.ambientSound.descriptionRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB4C1CB),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            FilledTonalButton(
                                onClick = onToggleAmbientPreview,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sounds_ambient_preview_button"),
                            ) {
                                Icon(
                                    imageVector = if (isAmbientPlayingNow) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (isAmbientPlayingNow) {
                                            R.string.sounds_ambient_preview_stop
                                        } else {
                                            R.string.sounds_ambient_preview_play
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            // Independent 3-Bus Volume Mixer Card (Bells / Metronome / Ambient)
            SectionCard(title = stringResource(R.string.sounds_mixer_section)) {
                AudioMixerPanel(
                    settings = settings,
                    busLevels = uiState.busLevels,
                    onSetBreathCueVolume = onSetBreathCueVolume,
                    onToggleBreathCuesMute = onToggleBreathCuesMute,
                    onSetMetronomeVolume = onSetMetronomeVolume,
                    onToggleMetronomeMute = onToggleMetronomeMute,
                    onSetAmbientVolume = onSetAmbientVolume,
                    onToggleAmbientMute = onToggleAmbientMute,
                    onTestMix = onTestMix,
                )
            }

            // Breathing Phase Cues & Buddhist Bells Card
            SectionCard(title = stringResource(R.string.sounds_breathing_section)) {
                CueSelectionRow(
                    label = stringResource(R.string.sounds_inhale_cue),
                    sound = settings.inhaleCueSound,
                    onClick = { activePicker = CuePickerTarget.INHALE },
                    onPreview = { onPreviewCue(settings.inhaleCueSound, false) },
                    tag = "pick_inhale_sound",
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                CueSelectionRow(
                    label = stringResource(R.string.sounds_exhale_cue),
                    sound = settings.exhaleCueSound,
                    onClick = { activePicker = CuePickerTarget.EXHALE },
                    onPreview = { onPreviewCue(settings.exhaleCueSound, true) },
                    tag = "pick_exhale_sound",
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                CueSelectionRow(
                    label = stringResource(R.string.sounds_hold_cue),
                    sound = settings.holdCueSound,
                    onClick = { activePicker = CuePickerTarget.HOLD },
                    onPreview = { onPreviewCue(settings.holdCueSound, false) },
                    tag = "pick_hold_sound",
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                // Bell Pitch / Tonality Tuning Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.sounds_pitch_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val signPrefix = if (settings.cuePitchShiftSemitones > 0) "+" else ""
                        Text(
                            text = stringResource(
                                R.string.sounds_pitch_semitones_format,
                                "$signPrefix${settings.cuePitchShiftSemitones}",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    FilledTonalButton(
                        onClick = onPreviewPitch,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pitch_preview_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.sounds_pitch_test),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Slider(
                    value = settings.cuePitchShiftSemitones.toFloat(),
                    onValueChange = { onSetPitchShift(it.roundToInt()) },
                    onValueChangeFinished = onPreviewPitch,
                    valueRange = -6f..6f,
                    steps = 11,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bell_pitch_slider"),
                )
            }

            // Breathing Cue Mode Selector
            SectionCard(title = stringResource(R.string.sounds_cue_mode_section)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BreathingCueMode.entries.forEach { mode ->
                        val selected = settings.breathingCueMode == mode
                        Surface(
                            onClick = { onSetCueMode(mode) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cue_mode_${mode.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(mode.titleRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(mode.descriptionRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ambient Nature Soundscapes Grid Card
            SectionCard(title = stringResource(R.string.sounds_ambient_section)) {
                val ambients = AmbientSoundType.entries
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ambients.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { ambient ->
                                AmbientTile(
                                    type = ambient,
                                    selected = settings.ambientSound == ambient,
                                    onClick = { onSetAmbientSound(ambient) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )

                    // Optional Secondary Ambient Layer Mixer (e.g. Ocean + Rain)
                    Text(
                        text = stringResource(R.string.sounds_ambient_secondary_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AmbientSoundType.entries
                            .filter { it == AmbientSoundType.NONE || it != settings.ambientSound }
                            .forEach { layer ->
                                val selected = settings.secondaryAmbientSound == layer
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetSecondaryAmbientSound(layer) },
                                    label = { Text(stringResource(layer.titleRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    modifier = Modifier.testTag("secondary_ambient_${layer.name.lowercase()}"),
                                )
                            }
                    }

                    if (settings.secondaryAmbientSound != AmbientSoundType.NONE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.sounds_ambient_secondary_balance),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${(settings.secondaryAmbientMix * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Slider(
                            value = settings.secondaryAmbientMix,
                            onValueChange = onSetSecondaryAmbientMix,
                            valueRange = 0.05f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secondary_ambient_mix_slider"),
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.sounds_ambient_always_on),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.sounds_ambient_always_on_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.ambientAlwaysOn,
                            onCheckedChange = onSetAmbientAlwaysOn,
                            modifier = Modifier.testTag("ambient_always_on_switch"),
                        )
                    }
                }
            }

            // Theme Appearance Card
            SectionCard(title = stringResource(R.string.sounds_theme_section)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val icon = when (mode) {
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.SYSTEM -> Icons.Outlined.PhoneAndroid
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSetThemeMode(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(mode.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_chip_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    val currentPicker = activePicker
    if (currentPicker != null) {
        val currentSelection = when (currentPicker) {
            CuePickerTarget.INHALE -> settings.inhaleCueSound
            CuePickerTarget.EXHALE -> settings.exhaleCueSound
            CuePickerTarget.HOLD -> settings.holdCueSound
        }
        val isExhale = currentPicker == CuePickerTarget.EXHALE
        ModalBottomSheet(
            onDismissRequest = { activePicker = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            CueSoundPickerSheetContent(
                selectedSound = currentSelection,
                onSelect = { chosen ->
                    when (currentPicker) {
                        CuePickerTarget.INHALE -> onSetInhaleCue(chosen)
                        CuePickerTarget.EXHALE -> onSetExhaleCue(chosen)
                        CuePickerTarget.HOLD -> onSetHoldCue(chosen)
                    }
                    activePicker = null
                },
                onPreview = { sound -> onPreviewCue(sound, isExhale) },
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun VolumeSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    tag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag),
        )
    }
}

@Composable
private fun CueSelectionRow(
    label: String,
    sound: CueSoundType,
    onClick: () -> Unit,
    onPreview: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(sound.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(sound.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onPreview,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tag}_preview"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.cd_preview_sound),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun AmbientTile(
    type: AmbientSoundType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = when (type) {
        AmbientSoundType.NONE -> Icons.Outlined.VolumeOff
        AmbientSoundType.OCEAN_WAVES -> Icons.Rounded.Waves
        AmbientSoundType.SOFT_RAIN -> Icons.Rounded.WaterDrop
        AmbientSoundType.MOUNTAIN_WIND -> Icons.Rounded.Air
        AmbientSoundType.FOREST_STREAM -> Icons.Outlined.Water
        AmbientSoundType.OM_DRONE -> Icons.Outlined.SelfImprovement
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier
            .height(92.dp)
            .testTag("ambient_tile_${type.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column {
                Text(
                    text = stringResource(type.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(type.descriptionRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CueSoundPickerSheetContent(
    selectedSound: CueSoundType,
    onSelect: (CueSoundType) -> Unit,
    onPreview: (CueSoundType) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.sounds_pick_dialog_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(420.dp),
        ) {
            items(CueSoundType.entries, key = { it.name }) { sound ->
                val isSelected = sound == selectedSound
                Surface(
                    onClick = { onSelect(sound) },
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
                        .testTag("cue_option_${sound.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = when (sound) {
                                CueSoundType.NONE -> Icons.Outlined.VolumeOff
                                CueSoundType.SOFT_BREATH_TONE -> Icons.Outlined.Air
                                CueSoundType.METRONOME_CLICK -> Icons.Rounded.GraphicEq
                                CueSoundType.MOKUGYO_LOW, CueSoundType.MOKUGYO_HIGH -> Icons.Rounded.CloudQueue
                                else -> Icons.Rounded.MusicNote
                            },
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(sound.titleRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = sound.pitchTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(sound.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (sound != CueSoundType.NONE) {
                            IconButton(
                                onClick = { onPreview(sound) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("cue_preview_${sound.name.lowercase()}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_preview_sound),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

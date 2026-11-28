package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioBusLevels
import com.example.model.MeditationSettings
import kotlin.math.roundToInt

/**
 * Independent 3-channel audio mixer console with per-bus volume sliders,
 * instant mute buttons, live peak signal meters, and a mix audition trigger.
 */
@Composable
fun AudioMixerPanel(
    settings: MeditationSettings,
    busLevels: AudioBusLevels,
    onSetBreathCueVolume: (Float) -> Unit,
    onToggleBreathCuesMute: () -> Unit,
    onSetMetronomeVolume: (Float) -> Unit,
    onToggleMetronomeMute: () -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onToggleAmbientMute: () -> Unit,
    onTestMix: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MixerChannelRow(
            icon = Icons.Outlined.NotificationsActive,
            label = stringResource(R.string.sounds_breath_cues_volume),
            volume = settings.breathCueVolume,
            muted = settings.isBreathCuesMuted,
            liveLevel = busLevels.breathCues,
            accentColor = MaterialTheme.colorScheme.primary,
            onVolumeChange = onSetBreathCueVolume,
            onToggleMute = onToggleBreathCuesMute,
            sliderTag = "breath_cue_volume_slider",
            muteTag = "breath_cue_mute_button",
        )

        MixerChannelRow(
            icon = Icons.Outlined.Speed,
            label = stringResource(R.string.sounds_metronome_volume),
            volume = settings.metronomeVolume,
            muted = settings.isMetronomeMuted,
            liveLevel = busLevels.metronome,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onVolumeChange = onSetMetronomeVolume,
            onToggleMute = onToggleMetronomeMute,
            sliderTag = "metronome_volume_slider",
            muteTag = "metronome_mute_button",
        )

        MixerChannelRow(
            icon = Icons.Rounded.Waves,
            label = stringResource(R.string.sounds_ambient_volume),
            volume = settings.ambientVolume,
            muted = settings.isAmbientMuted,
            liveLevel = busLevels.ambient,
            accentColor = MaterialTheme.colorScheme.secondary,
            onVolumeChange = onSetAmbientVolume,
            onToggleMute = onToggleAmbientMute,
            sliderTag = "ambient_volume_slider",
            muteTag = "ambient_mute_button",
        )

        Spacer(modifier = Modifier.height(2.dp))

        FilledTonalButton(
            onClick = onTestMix,
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("mixer_test_balance_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.mixer_test_mix),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun MixerChannelRow(
    icon: ImageVector,
    label: String,
    volume: Float,
    muted: Boolean,
    liveLevel: Float,
    accentColor: Color,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    sliderTag: String,
    muteTag: String,
) {
    val activeColor = if (muted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else accentColor

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(muteTag),
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Rounded.VolumeOff else icon,
                        contentDescription = stringResource(
                            if (muted) R.string.mixer_unmute else R.string.mixer_mute,
                        ),
                        tint = activeColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (muted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Subtle live real-time bus level meter bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)),
                    ) {
                        val meterFraction = if (muted) 0f else liveLevel.coerceIn(0f, 1f)
                        if (meterFraction > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(meterFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(accentColor),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (muted) "0%" else "${(volume * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = activeColor,
            )
        }

        Slider(
            value = if (muted) 0f else volume,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .testTag(sliderTag),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickMixerBottomSheet(
    settings: MeditationSettings,
    busLevels: AudioBusLevels,
    onSetBreathCueVolume: (Float) -> Unit,
    onToggleBreathCuesMute: () -> Unit,
    onSetMetronomeVolume: (Float) -> Unit,
    onToggleMetronomeMute: () -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onToggleAmbientMute: () -> Unit,
    onTestMix: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.mixer_quick_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            AudioMixerPanel(
                settings = settings,
                busLevels = busLevels,
                onSetBreathCueVolume = onSetBreathCueVolume,
                onToggleBreathCuesMute = onToggleBreathCuesMute,
                onSetMetronomeVolume = onSetMetronomeVolume,
                onToggleMetronomeMute = onToggleMetronomeMute,
                onSetAmbientVolume = onSetAmbientVolume,
                onToggleAmbientMute = onToggleAmbientMute,
                onTestMix = onTestMix,
            )
        }
    }
}

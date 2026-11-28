package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppTab
import com.example.model.AudioBus
import com.example.ui.screens.BreathingScreen
import com.example.ui.screens.MetronomeScreen
import com.example.ui.screens.SoundsScreen
import com.example.ui.theme.DykhanieTheme
import com.example.ui.theme.LocalIsDarkSanctuary
import com.example.viewmodel.MeditationUiState
import com.example.viewmodel.MeditationViewModel

@Composable
fun DykhanieApp(
    viewModel: MeditationViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Keep screen awake gently while breathing session or pendulum metronome is actively running
    val view = LocalView.current
    val keepAwake = uiState.breathing.isRunning || uiState.metronome.isRunning
    DisposableEffect(view, keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose {
            view.keepScreenOn = false
        }
    }

    DykhanieTheme(themeMode = uiState.settings.themeMode) {
        val isDark = LocalIsDarkSanctuary.current
        val atmosphereBrush = Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.surface,
                    MaterialTheme.colorScheme.background,
                )
            } else {
                listOf(
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    MaterialTheme.colorScheme.background,
                )
            }
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(atmosphereBrush),
        ) {
            val useNavigationRail = maxWidth >= 600.dp

            if (useNavigationRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                    ) {
                        Spacer(modifier = Modifier.height(20.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                            )
                        }
                    }

                    Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        modifier = Modifier.weight(1f),
                    ) { innerPadding ->
                        TabContentHost(
                            uiState = uiState,
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    TabContentHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContentHost(
    uiState: MeditationUiState,
    viewModel: MeditationViewModel,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (uiState.activeTab) {
            AppTab.BREATHING -> BreathingScreen(
                uiState = uiState,
                onSelectPreset = viewModel::selectPreset,
                onAdjustPhase = viewModel::adjustPhaseDuration,
                onResetPresetDefaults = viewModel::resetCurrentPresetDefaults,
                onSetSessionDuration = viewModel::setSessionDuration,
                onToggleBreathing = viewModel::toggleBreathing,
                onResetBreathing = viewModel::resetBreathing,
                onToggleAmbientQuick = viewModel::toggleAmbientStandalonePreview,
                onSetBreathCueVolume = viewModel::setBreathCueVolume,
                onToggleBreathCuesMute = viewModel::toggleBreathCuesMute,
                onSetMetronomeVolume = viewModel::setMetronomeVolume,
                onToggleMetronomeMute = viewModel::toggleMetronomeMute,
                onSetAmbientVolume = viewModel::setAmbientVolume,
                onToggleAmbientMute = viewModel::toggleAmbientMute,
                onTestMix = viewModel::testAudioMix,
                onSetDailyGoalMinutes = viewModel::setDailyGoalMinutes,
                onOpenSoundsTab = { viewModel.selectTab(AppTab.SOUNDS) },
            )
            AppTab.METRONOME -> MetronomeScreen(
                uiState = uiState,
                onSetBpm = viewModel::setMetronomeBpm,
                onAdjustBpm = viewModel::adjustMetronomeBpm,
                onTapTempo = viewModel::tapTempo,
                onSetMetronomeSound = viewModel::setMetronomeSound,
                onPreviewCue = { sound -> viewModel.previewCueSound(sound = sound, bus = AudioBus.METRONOME) },
                onSetAccentEvery = viewModel::setMetronomeAccentEvery,
                onToggleMetronome = viewModel::toggleMetronome,
                onSetBreathCueVolume = viewModel::setBreathCueVolume,
                onToggleBreathCuesMute = viewModel::toggleBreathCuesMute,
                onSetMetronomeVolume = viewModel::setMetronomeVolume,
                onToggleMetronomeMute = viewModel::toggleMetronomeMute,
                onSetAmbientVolume = viewModel::setAmbientVolume,
                onToggleAmbientMute = viewModel::toggleAmbientMute,
                onTestMix = viewModel::testAudioMix,
                onNavigateBack = { viewModel.selectTab(AppTab.BREATHING) },
            )
            AppTab.SOUNDS -> SoundsScreen(
                uiState = uiState,
                onSetInhaleCue = viewModel::setInhaleCueSound,
                onSetExhaleCue = viewModel::setExhaleCueSound,
                onSetHoldCue = viewModel::setHoldCueSound,
                onPreviewCue = { sound, isExhale ->
                    viewModel.previewCueSound(
                        sound = sound,
                        bus = AudioBus.BREATH_CUES,
                        isExhaleTone = isExhale,
                    )
                },
                onSetPitchShift = viewModel::setCuePitchShift,
                onPreviewPitch = viewModel::previewCurrentPitch,
                onSetCueMode = viewModel::setBreathingCueMode,
                onSetAmbientSound = viewModel::setAmbientSound,
                onSetSecondaryAmbientSound = viewModel::setSecondaryAmbientSound,
                onSetSecondaryAmbientMix = viewModel::setSecondaryAmbientMix,
                onSetAmbientAlwaysOn = viewModel::setAmbientAlwaysOn,
                onToggleAmbientPreview = viewModel::toggleAmbientStandalonePreview,
                onSetBreathCueVolume = viewModel::setBreathCueVolume,
                onToggleBreathCuesMute = viewModel::toggleBreathCuesMute,
                onSetMetronomeVolume = viewModel::setMetronomeVolume,
                onToggleMetronomeMute = viewModel::toggleMetronomeMute,
                onSetAmbientVolume = viewModel::setAmbientVolume,
                onToggleAmbientMute = viewModel::toggleAmbientMute,
                onTestMix = viewModel::testAudioMix,
                onSetThemeMode = viewModel::setThemeMode,
                onNavigateBack = { viewModel.selectTab(AppTab.BREATHING) },
            )
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.BREATHING -> if (selected) Icons.Filled.SelfImprovement else Icons.Outlined.SelfImprovement
    AppTab.METRONOME -> if (selected) Icons.Filled.Speed else Icons.Outlined.Speed
    AppTab.SOUNDS -> if (selected) Icons.Filled.GraphicEq else Icons.Outlined.GraphicEq
}

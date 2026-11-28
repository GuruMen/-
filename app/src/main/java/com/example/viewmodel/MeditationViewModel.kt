package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.model.AmbientSoundType
import com.example.model.AppTab
import com.example.model.AudioBus
import com.example.model.AudioBusLevels
import com.example.model.BreathingCueMode
import com.example.model.BreathingPhase
import com.example.model.BreathingPresetId
import com.example.model.CueSoundType
import com.example.model.DailyProgressSummary
import com.example.model.MeditationSettings
import com.example.model.SessionDurationOption
import com.example.model.ThemeMode
import com.example.session.BreathworkSessionRegistry
import kotlinx.coroutines.flow.StateFlow

data class BreathingRuntimeState(
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
    val currentPhase: BreathingPhase = BreathingPhase.INHALE,
    val phaseProgress: Float = 0f,
    val phaseRemainingSec: Float = 5.0f,
    val completedCycles: Int = 0,
    val sessionRemainingSec: Int? = null,
)

data class MetronomeRuntimeState(
    val isRunning: Boolean = false,
    val pendulumAngle: Float = 0f, // -1f (left apex) .. +1f (right apex)
    val currentBeatIndex: Int = 0, // 0-based beat index within measure
    val totalBeats: Long = 0L,
    val beatPulseStrength: Float = 0f, // 1f at beat impact, decays to 0f
    val lastBeatWasAccent: Boolean = false,
)

data class MeditationUiState(
    val activeTab: AppTab = AppTab.BREATHING,
    val settings: MeditationSettings = MeditationSettings(),
    val breathing: BreathingRuntimeState = BreathingRuntimeState(),
    val metronome: MetronomeRuntimeState = MetronomeRuntimeState(),
    val isAmbientStandalonePlaying: Boolean = false,
    val busLevels: AudioBusLevels = AudioBusLevels(),
    val dailyProgress: DailyProgressSummary = DailyProgressSummary(),
    val liveUnflushedPracticeSec: Int = 0,
)

class MeditationViewModel(application: Application) : AndroidViewModel(application) {

    private val session = BreathworkSessionRegistry.get(application)
    val uiState: StateFlow<MeditationUiState> = session.uiState

    fun selectTab(tab: AppTab) = session.selectTab(tab)

    fun selectPreset(preset: BreathingPresetId) = session.selectPreset(preset)
    fun adjustPhaseDuration(phase: BreathingPhase, deltaSec: Float) = session.adjustPhaseDuration(phase, deltaSec)
    fun resetCurrentPresetDefaults() = session.resetCurrentPresetDefaults()
    fun setSessionDuration(option: SessionDurationOption) = session.setSessionDuration(option)
    fun toggleBreathing() = session.toggleBreathing()
    fun startBreathing() = session.startBreathing()
    fun pauseBreathing() = session.pauseBreathing()
    fun resetBreathing() = session.resetBreathing()
    fun setDailyGoalMinutes(minutes: Int) = session.setDailyGoalMinutes(minutes)

    fun setMetronomeBpm(bpm: Int) = session.setMetronomeBpm(bpm)
    fun adjustMetronomeBpm(delta: Int) = session.adjustMetronomeBpm(delta)
    fun tapTempo() = session.tapTempo()
    fun setMetronomeSound(sound: CueSoundType) = session.setMetronomeSound(sound)
    fun setMetronomeAccentEvery(beats: Int) = session.setMetronomeAccentEvery(beats)
    fun toggleMetronome() = session.toggleMetronome()
    fun startMetronome() = session.startMetronome()
    fun stopMetronome() = session.stopMetronome()

    fun setInhaleCueSound(sound: CueSoundType) = session.setInhaleCueSound(sound)
    fun setExhaleCueSound(sound: CueSoundType) = session.setExhaleCueSound(sound)
    fun setHoldCueSound(sound: CueSoundType) = session.setHoldCueSound(sound)
    fun setCuePitchShift(semitones: Int) = session.setCuePitchShift(semitones)
    fun previewCurrentPitch() = session.previewCurrentPitch()
    fun previewCueSound(
        sound: CueSoundType,
        bus: AudioBus = AudioBus.BREATH_CUES,
        isAccent: Boolean = true,
        isExhaleTone: Boolean = false,
    ) = session.previewCueSound(sound, bus, isAccent, isExhaleTone)

    fun testAudioMix() = session.testAudioMix()
    fun setBreathingCueMode(mode: BreathingCueMode) = session.setBreathingCueMode(mode)
    fun setAmbientSound(ambient: AmbientSoundType) = session.setAmbientSound(ambient)
    fun setSecondaryAmbientSound(ambient: AmbientSoundType) = session.setSecondaryAmbientSound(ambient)
    fun setSecondaryAmbientMix(mix: Float) = session.setSecondaryAmbientMix(mix)
    fun setAmbientAlwaysOn(alwaysOn: Boolean) = session.setAmbientAlwaysOn(alwaysOn)
    fun toggleAmbientStandalonePreview() = session.toggleAmbientStandalonePreview()

    fun setBreathCueVolume(volume: Float) = session.setBreathCueVolume(volume)
    fun setMetronomeVolume(volume: Float) = session.setMetronomeVolume(volume)
    fun setAmbientVolume(volume: Float) = session.setAmbientVolume(volume)
    fun toggleBreathCuesMute() = session.toggleBreathCuesMute()
    fun toggleMetronomeMute() = session.toggleMetronomeMute()
    fun toggleAmbientMute() = session.toggleAmbientMute()
    fun setThemeMode(mode: ThemeMode) = session.setThemeMode(mode)
}

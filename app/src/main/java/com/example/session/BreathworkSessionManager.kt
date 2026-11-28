package com.example.session

import android.content.Context
import android.os.SystemClock
import com.example.audio.MeditationAudioEngine
import com.example.data.DailyProgressRepository
import com.example.data.SettingsRepository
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
import com.example.service.BreathworkForegroundService
import com.example.viewmodel.BreathingRuntimeState
import com.example.viewmodel.MeditationUiState
import com.example.viewmodel.MetronomeRuntimeState
import com.example.widget.BreathingAppWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Application-scoped singleton registry ensuring the Jetpack Compose UI,
 * the home screen AppWidget, and the Foreground Service share a single
 * authoritative breathing session, audio mixer, and local DataStore state.
 */
object BreathworkSessionRegistry {
    @Volatile
    private var instance: BreathworkSessionManager? = null

    fun get(context: Context): BreathworkSessionManager {
        return instance ?: synchronized(this) {
            instance ?: BreathworkSessionManager(context.applicationContext).also {
                instance = it
            }
        }
    }
}

class BreathworkSessionManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val repository = SettingsRepository(appContext)
    private val dailyProgressRepository = DailyProgressRepository(appContext)
    private val audioEngine = MeditationAudioEngine(appContext)

    private val _uiState = MutableStateFlow(MeditationUiState())
    val uiState: StateFlow<MeditationUiState> = _uiState.asStateFlow()

    private var breathingJob: Job? = null
    private var metronomeJob: Job? = null
    private var persistJob: Job? = null
    private var meterJob: Job? = null

    private var unflushedPracticeMs: Long = 0L
    private var unflushedCycles: Int = 0
    private var currentRunTotalSec: Int = 0
    private var currentRunSessionLogged: Boolean = false
    private var lastWidgetPushAtMs: Long = 0L

    private val tapTimestamps = ArrayDeque<Long>()

    init {
        scope.launch {
            val saved = repository.settingsFlow.first()
            _uiState.update { state ->
                state.copy(
                    settings = saved,
                    breathing = BreathingRuntimeState(
                        currentPhase = saved.activePhases().first(),
                        phaseRemainingSec = saved.durationFor(saved.activePhases().first()),
                        sessionRemainingSec = saved.sessionDuration.minutes?.times(60),
                    ),
                )
            }
            pushBusVolumes(saved)
            syncAmbientPlayback()
            pushWidgetUpdateNow()
        }
        scope.launch {
            dailyProgressRepository.progressFlow.collect { summary ->
                _uiState.update { it.copy(dailyProgress = summary) }
                pushWidgetUpdateNow()
            }
        }
        startMeterLoop()
    }

    private fun startMeterLoop() {
        meterJob?.cancel()
        meterJob = scope.launch {
            while (isActive) {
                delay(50L)
                val levels = audioEngine.getBusLevels()
                val current = _uiState.value.busLevels
                if (levels != current) {
                    _uiState.update { it.copy(busLevels = levels) }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    // region Breathing Controls

    fun selectPreset(preset: BreathingPresetId) {
        val wasRunning = _uiState.value.breathing.isRunning
        stopBreathingInternal(resetProgress = true)
        updateSettings {
            it.copy(
                selectedPreset = preset,
                inhaleSec = preset.defaultInhaleSec,
                holdInSec = preset.defaultHoldInSec,
                exhaleSec = preset.defaultExhaleSec,
                holdOutSec = preset.defaultHoldOutSec,
            )
        }
        resetBreathingStateOnly()
        if (wasRunning) {
            startBreathing()
        } else {
            pushWidgetUpdateNow()
        }
    }

    fun adjustPhaseDuration(phase: BreathingPhase, deltaSec: Float) {
        updateSettings { current ->
            val minVal = if (phase == BreathingPhase.INHALE || phase == BreathingPhase.EXHALE) 1.0f else 0.0f
            val maxVal = 20.0f
            val updatedVal = roundHalf((current.durationFor(phase) + deltaSec).coerceIn(minVal, maxVal))
            when (phase) {
                BreathingPhase.INHALE -> current.copy(inhaleSec = updatedVal)
                BreathingPhase.HOLD_IN -> current.copy(holdInSec = updatedVal)
                BreathingPhase.EXHALE -> current.copy(exhaleSec = updatedVal)
                BreathingPhase.HOLD_OUT -> current.copy(holdOutSec = updatedVal)
            }
        }
        if (!_uiState.value.breathing.isRunning) {
            resetBreathingStateOnly()
        }
        pushWidgetUpdateNow()
    }

    fun resetCurrentPresetDefaults() {
        val preset = _uiState.value.settings.selectedPreset
        selectPreset(preset)
    }

    fun setSessionDuration(option: SessionDurationOption) {
        updateSettings { it.copy(sessionDuration = option) }
        if (!_uiState.value.breathing.isRunning) {
            _uiState.update {
                it.copy(
                    breathing = it.breathing.copy(
                        sessionRemainingSec = option.minutes?.times(60),
                        isCompleted = false,
                    )
                )
            }
            pushWidgetUpdateNow()
        }
    }

    fun toggleBreathing() {
        if (_uiState.value.breathing.isRunning) {
            pauseBreathing()
        } else {
            startBreathing()
        }
    }

    fun startBreathing() {
        if (_uiState.value.breathing.isRunning) return
        if (_uiState.value.metronome.isRunning) {
            stopMetronome()
        }

        val currentSettings = _uiState.value.settings
        val phases = currentSettings.activePhases()

        val wasCompleted = _uiState.value.breathing.isCompleted
        val startPhase = if (wasCompleted) phases.first() else _uiState.value.breathing.currentPhase
            .takeIf { it in phases } ?: phases.first()
        val startRemainingSec = if (wasCompleted || _uiState.value.breathing.phaseProgress <= 0.001f) {
            currentSettings.durationFor(startPhase)
        } else {
            _uiState.value.breathing.phaseRemainingSec.coerceAtLeast(0.1f)
        }
        val initialSessionRemaining = if (wasCompleted || _uiState.value.breathing.sessionRemainingSec == null) {
            currentSettings.sessionDuration.minutes?.times(60)
        } else {
            _uiState.value.breathing.sessionRemainingSec
        }

        _uiState.update {
            it.copy(
                breathing = it.breathing.copy(
                    isRunning = true,
                    isCompleted = false,
                    currentPhase = startPhase,
                    phaseRemainingSec = startRemainingSec,
                    completedCycles = if (wasCompleted) 0 else it.breathing.completedCycles,
                    sessionRemainingSec = initialSessionRemaining,
                )
            )
        }
        syncAmbientPlayback()
        syncForegroundService()
        triggerPhaseCue(startPhase)
        pushWidgetUpdateNow()

        if (wasCompleted) {
            currentRunTotalSec = 0
            currentRunSessionLogged = false
        }

        breathingJob?.cancel()
        breathingJob = scope.launch {
            var phase = startPhase
            var phaseTotalMs = (currentSettings.durationFor(phase) * 1000f).toLong().coerceAtLeast(500L)
            var phaseElapsedMs = (phaseTotalMs - (startRemainingSec * 1000f).toLong()).coerceIn(0L, phaseTotalMs)
            var lastTickAt = SystemClock.elapsedRealtime()
            var lastSecondMark = (phaseElapsedMs / 1000L).toInt()
            var sessionElapsedAccumMs = 0L

            while (isActive) {
                delay(16L)
                val now = SystemClock.elapsedRealtime()
                val dtMs = (now - lastTickAt).coerceIn(0L, 120L)
                lastTickAt = now

                val liveSettings = _uiState.value.settings
                val livePhases = liveSettings.activePhases()
                phaseTotalMs = (liveSettings.durationFor(phase) * 1000f).toLong().coerceAtLeast(500L)
                phaseElapsedMs += dtMs
                unflushedPracticeMs += dtMs

                if (unflushedPracticeMs >= 15_000L) {
                    flushPracticeProgressAsync(markSessionIfEligible = false)
                }

                var sessionRemaining = _uiState.value.breathing.sessionRemainingSec
                if (sessionRemaining != null) {
                    sessionElapsedAccumMs += dtMs
                    if (sessionElapsedAccumMs >= 1000L) {
                        val dec = (sessionElapsedAccumMs / 1000L).toInt()
                        sessionElapsedAccumMs %= 1000L
                        sessionRemaining = (sessionRemaining - dec).coerceAtLeast(0)
                        if (sessionRemaining == 0) {
                            completeBreathingSession()
                            break
                        }
                    }
                }

                if (liveSettings.breathingCueMode == BreathingCueMode.WITH_SECOND_TICK) {
                    val currentSecMark = (phaseElapsedMs / 1000L).toInt()
                    if (currentSecMark > lastSecondMark && phaseElapsedMs < phaseTotalMs - 150L) {
                        lastSecondMark = currentSecMark
                        audioEngine.playSoftSecondTick(liveSettings.cuePitchShiftSemitones)
                    }
                }

                var completedCycles = _uiState.value.breathing.completedCycles
                var phaseJustChanged = false

                if (phaseElapsedMs >= phaseTotalMs) {
                    val idx = livePhases.indexOf(phase)
                    val nextIdx = if (idx < 0 || idx + 1 >= livePhases.size) {
                        completedCycles += 1
                        unflushedCycles += 1
                        0
                    } else {
                        idx + 1
                    }
                    phase = livePhases[nextIdx]
                    phaseTotalMs = (liveSettings.durationFor(phase) * 1000f).toLong().coerceAtLeast(500L)
                    phaseElapsedMs = 0L
                    lastSecondMark = 0
                    phaseJustChanged = true
                    triggerPhaseCue(phase)
                }

                val progress = (phaseElapsedMs.toFloat() / phaseTotalMs.toFloat()).coerceIn(0f, 1f)
                val remainingSec = ((phaseTotalMs - phaseElapsedMs).coerceAtLeast(0L) / 1000f)

                if (liveSettings.breathingCueMode == BreathingCueMode.CONTINUOUS_TONE) {
                    audioEngine.updateContinuousBreathPad(
                        enabled = true,
                        phase = phase,
                        phaseProgress = progress,
                        pitchShiftSemitones = liveSettings.cuePitchShiftSemitones,
                    )
                } else {
                    audioEngine.stopContinuousBreathPad()
                }

                _uiState.update { state ->
                    state.copy(
                        breathing = state.breathing.copy(
                            isRunning = true,
                            currentPhase = phase,
                            phaseProgress = progress,
                            phaseRemainingSec = remainingSec,
                            completedCycles = completedCycles,
                            sessionRemainingSec = sessionRemaining,
                        ),
                        liveUnflushedPracticeSec = (unflushedPracticeMs / 1000L).toInt(),
                    )
                }

                // Update home screen widget smoothly (~4 fps) and immediately on phase change
                if (phaseJustChanged || now - lastWidgetPushAtMs >= 250L) {
                    lastWidgetPushAtMs = now
                    pushWidgetUpdateNow()
                }
            }
        }
    }

    fun pauseBreathing() {
        stopBreathingInternal(resetProgress = false)
        pushWidgetUpdateNow()
    }

    fun resetBreathing() {
        stopBreathingInternal(resetProgress = true)
        pushWidgetUpdateNow()
    }

    private fun stopBreathingInternal(resetProgress: Boolean) {
        breathingJob?.cancel()
        breathingJob = null
        audioEngine.stopContinuousBreathPad()
        flushPracticeProgressAsync(markSessionIfEligible = true)
        if (resetProgress) {
            currentRunTotalSec = 0
            currentRunSessionLogged = false
            resetBreathingStateOnly()
        } else {
            _uiState.update { it.copy(breathing = it.breathing.copy(isRunning = false)) }
        }
        syncAmbientPlayback()
        syncForegroundService()
    }

    private fun completeBreathingSession() {
        breathingJob?.cancel()
        breathingJob = null
        audioEngine.stopContinuousBreathPad()
        flushPracticeProgressAsync(forceCountCompletedSession = true)
        currentRunTotalSec = 0
        currentRunSessionLogged = false
        audioEngine.playCue(
            bus = AudioBus.BREATH_CUES,
            type = CueSoundType.TEMPLE_GONG,
            pitchShiftSemitones = _uiState.value.settings.cuePitchShiftSemitones,
        )
        _uiState.update { state ->
            state.copy(
                breathing = state.breathing.copy(
                    isRunning = false,
                    isCompleted = true,
                    phaseProgress = 0f,
                    sessionRemainingSec = 0,
                ),
                liveUnflushedPracticeSec = 0,
            )
        }
        syncAmbientPlayback()
        syncForegroundService()
        pushWidgetUpdateNow()
    }

    fun setDailyGoalMinutes(minutes: Int) {
        scope.launch {
            dailyProgressRepository.setDailyGoalMinutes(minutes)
        }
    }

    private fun flushPracticeProgressAsync(
        markSessionIfEligible: Boolean = false,
        forceCountCompletedSession: Boolean = false,
    ) {
        val secToFlush = (unflushedPracticeMs / 1000L).toInt()
        val cyclesToFlush = unflushedCycles
        if (secToFlush > 0) {
            unflushedPracticeMs -= secToFlush * 1000L
            currentRunTotalSec += secToFlush
        }
        unflushedCycles = 0

        val shouldCountSession = !currentRunSessionLogged && (
            forceCountCompletedSession ||
                (markSessionIfEligible && (currentRunTotalSec >= 15 || cyclesToFlush > 0))
            )
        if (shouldCountSession) {
            currentRunSessionLogged = true
        }

        _uiState.update { it.copy(liveUnflushedPracticeSec = (unflushedPracticeMs / 1000L).toInt()) }

        if (secToFlush > 0 || cyclesToFlush > 0 || shouldCountSession) {
            scope.launch {
                dailyProgressRepository.recordBreathworkProgress(
                    durationSeconds = secToFlush,
                    cyclesCompleted = cyclesToFlush,
                    countAsCompletedSession = shouldCountSession,
                )
            }
        }
    }

    private fun resetBreathingStateOnly() {
        val s = _uiState.value.settings
        val firstPhase = s.activePhases().first()
        _uiState.update {
            it.copy(
                breathing = BreathingRuntimeState(
                    isRunning = false,
                    isCompleted = false,
                    currentPhase = firstPhase,
                    phaseProgress = 0f,
                    phaseRemainingSec = s.durationFor(firstPhase),
                    completedCycles = 0,
                    sessionRemainingSec = s.sessionDuration.minutes?.times(60),
                )
            )
        }
    }

    private fun triggerPhaseCue(phase: BreathingPhase) {
        val s = _uiState.value.settings
        when (phase) {
            BreathingPhase.INHALE -> audioEngine.playCue(
                bus = AudioBus.BREATH_CUES,
                type = s.inhaleCueSound,
                pitchShiftSemitones = s.cuePitchShiftSemitones,
                isAccent = true,
                isExhaleTone = false,
            )
            BreathingPhase.EXHALE -> audioEngine.playCue(
                bus = AudioBus.BREATH_CUES,
                type = s.exhaleCueSound,
                pitchShiftSemitones = s.cuePitchShiftSemitones,
                isAccent = false,
                isExhaleTone = true,
            )
            BreathingPhase.HOLD_IN, BreathingPhase.HOLD_OUT -> audioEngine.playCue(
                bus = AudioBus.BREATH_CUES,
                type = s.holdCueSound,
                pitchShiftSemitones = s.cuePitchShiftSemitones,
                isAccent = false,
                isExhaleTone = false,
                relativeGain = 0.72f,
            )
        }
    }

    // endregion

    // region Pendulum Metronome Controls

    fun setMetronomeBpm(bpm: Int) {
        val clamped = bpm.coerceIn(10, 120)
        updateSettings { it.copy(metronomeBpm = clamped) }
    }

    fun adjustMetronomeBpm(delta: Int) {
        setMetronomeBpm(_uiState.value.settings.metronomeBpm + delta)
    }

    fun tapTempo() {
        val now = SystemClock.elapsedRealtime()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 6500L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        while (tapTimestamps.size > 5) {
            tapTimestamps.removeFirst()
        }
        if (tapTimestamps.size >= 2) {
            val intervals = tapTimestamps.zipWithNext { a, b -> b - a }
            val avgMs = intervals.average()
            if (avgMs > 100.0) {
                val calculatedBpm = (60_000.0 / avgMs).roundToInt().coerceIn(10, 120)
                setMetronomeBpm(calculatedBpm)
            }
        }
    }

    fun setMetronomeSound(sound: CueSoundType) {
        updateSettings { it.copy(metronomeSound = sound) }
        previewCueSound(sound = sound, bus = AudioBus.METRONOME)
    }

    fun setMetronomeAccentEvery(beats: Int) {
        updateSettings { it.copy(metronomeAccentEvery = beats) }
    }

    fun toggleMetronome() {
        if (_uiState.value.metronome.isRunning) {
            stopMetronome()
        } else {
            startMetronome()
        }
    }

    fun startMetronome() {
        if (_uiState.value.metronome.isRunning) return
        if (_uiState.value.breathing.isRunning) {
            pauseBreathing()
        }

        _uiState.update {
            it.copy(
                metronome = it.metronome.copy(
                    isRunning = true,
                    currentBeatIndex = 0,
                    beatPulseStrength = 1f,
                )
            )
        }
        syncAmbientPlayback()
        syncForegroundService()

        metronomeJob?.cancel()
        metronomeJob = scope.launch {
            var accumulatedCycles = 0.0
            var lastBeatFloor = -1L
            var beatCount = 0L
            var pulseStrength = 1f
            var lastWasAccent = true
            var lastFrameTime = SystemClock.elapsedRealtime()

            val initSettings = _uiState.value.settings
            val initAccent = initSettings.metronomeAccentEvery > 0
            audioEngine.playCue(
                bus = AudioBus.METRONOME,
                type = initSettings.metronomeSound,
                pitchShiftSemitones = initSettings.cuePitchShiftSemitones,
                isAccent = initAccent,
            )
            lastBeatFloor = 0L

            while (isActive) {
                delay(16L)
                val now = SystemClock.elapsedRealtime()
                val dtSec = ((now - lastFrameTime).coerceIn(0L, 100L)) / 1000.0
                lastFrameTime = now

                val s = _uiState.value.settings
                val beatsPerSec = s.metronomeBpm / 60.0
                accumulatedCycles += dtSec * beatsPerSec

                val angle = (-cos(PI * accumulatedCycles)).toFloat()

                val currentBeatFloor = accumulatedCycles.toLong()
                if (currentBeatFloor > lastBeatFloor) {
                    lastBeatFloor = currentBeatFloor
                    beatCount += 1
                    val accentEvery = s.metronomeAccentEvery
                    val beatInMeasure = if (accentEvery > 0) (beatCount % accentEvery).toInt() else 0
                    val isAccent = accentEvery > 0 && beatInMeasure == 0
                    lastWasAccent = isAccent
                    pulseStrength = 1f

                    audioEngine.playCue(
                        bus = AudioBus.METRONOME,
                        type = s.metronomeSound,
                        pitchShiftSemitones = s.cuePitchShiftSemitones,
                        isAccent = isAccent,
                    )
                } else {
                    pulseStrength = (pulseStrength - dtSec.toFloat() * 2.8f).coerceAtLeast(0f)
                }

                val accentEvery = s.metronomeAccentEvery
                val beatIndexDisplay = if (accentEvery > 0) (beatCount % accentEvery).toInt() else 0

                _uiState.update { state ->
                    state.copy(
                        metronome = MetronomeRuntimeState(
                            isRunning = true,
                            pendulumAngle = angle,
                            currentBeatIndex = beatIndexDisplay,
                            totalBeats = beatCount + 1,
                            beatPulseStrength = pulseStrength,
                            lastBeatWasAccent = lastWasAccent,
                        )
                    )
                }
            }
        }
    }

    fun stopMetronome() {
        metronomeJob?.cancel()
        metronomeJob = null
        _uiState.update {
            it.copy(
                metronome = it.metronome.copy(
                    isRunning = false,
                    pendulumAngle = 0f,
                    beatPulseStrength = 0f,
                )
            )
        }
        syncAmbientPlayback()
        syncForegroundService()
    }

    // endregion

    // region 3-Bus Mixer, Sound Studio & Preferences

    fun setInhaleCueSound(sound: CueSoundType) {
        updateSettings { it.copy(inhaleCueSound = sound) }
        previewCueSound(sound = sound, bus = AudioBus.BREATH_CUES, isExhaleTone = false)
    }

    fun setExhaleCueSound(sound: CueSoundType) {
        updateSettings { it.copy(exhaleCueSound = sound) }
        previewCueSound(sound = sound, bus = AudioBus.BREATH_CUES, isExhaleTone = true)
    }

    fun setHoldCueSound(sound: CueSoundType) {
        updateSettings { it.copy(holdCueSound = sound) }
        previewCueSound(sound = sound, bus = AudioBus.BREATH_CUES, isAccent = false)
    }

    fun setCuePitchShift(semitones: Int) {
        val clamped = semitones.coerceIn(-6, 6)
        updateSettings { it.copy(cuePitchShiftSemitones = clamped) }
    }

    fun previewCurrentPitch() {
        val s = _uiState.value.settings
        val soundToTest = s.inhaleCueSound.takeIf { it != CueSoundType.NONE } ?: CueSoundType.RIN_BELL
        previewCueSound(sound = soundToTest, bus = AudioBus.BREATH_CUES)
    }

    fun previewCueSound(
        sound: CueSoundType,
        bus: AudioBus = AudioBus.BREATH_CUES,
        isAccent: Boolean = true,
        isExhaleTone: Boolean = false,
    ) {
        audioEngine.playCue(
            bus = bus,
            type = sound,
            pitchShiftSemitones = _uiState.value.settings.cuePitchShiftSemitones,
            isAccent = isAccent,
            isExhaleTone = isExhaleTone,
        )
    }

    fun testAudioMix() {
        val s = _uiState.value.settings
        val bell = s.inhaleCueSound.takeIf { it != CueSoundType.NONE } ?: CueSoundType.RIN_BELL
        val metro = s.metronomeSound.takeIf { it != CueSoundType.NONE } ?: CueSoundType.MOKUGYO_LOW
        scope.launch {
            audioEngine.playCue(
                bus = AudioBus.BREATH_CUES,
                type = bell,
                pitchShiftSemitones = s.cuePitchShiftSemitones,
                isAccent = true,
            )
            delay(420L)
            audioEngine.playCue(
                bus = AudioBus.METRONOME,
                type = metro,
                pitchShiftSemitones = s.cuePitchShiftSemitones,
                isAccent = true,
            )
        }
    }

    fun setBreathingCueMode(mode: BreathingCueMode) {
        updateSettings { it.copy(breathingCueMode = mode) }
        if (mode != BreathingCueMode.CONTINUOUS_TONE) {
            audioEngine.stopContinuousBreathPad()
        }
    }

    fun setAmbientSound(ambient: AmbientSoundType) {
        updateSettings { current ->
            val cleanedSecondary = if (current.secondaryAmbientSound == ambient) {
                AmbientSoundType.NONE
            } else {
                current.secondaryAmbientSound
            }
            current.copy(
                ambientSound = ambient,
                secondaryAmbientSound = cleanedSecondary,
            )
        }
        val s = _uiState.value.settings
        if (s.ambientSound == AmbientSoundType.NONE && s.secondaryAmbientSound == AmbientSoundType.NONE) {
            _uiState.update { it.copy(isAmbientStandalonePlaying = false) }
        }
        syncAmbientPlayback()
    }

    fun setSecondaryAmbientSound(ambient: AmbientSoundType) {
        updateSettings { current ->
            val nextSecondary = if (ambient == current.ambientSound) AmbientSoundType.NONE else ambient
            current.copy(secondaryAmbientSound = nextSecondary)
        }
        syncAmbientPlayback()
    }

    fun setSecondaryAmbientMix(mix: Float) {
        val clamped = mix.coerceIn(0f, 1f)
        updateSettings { it.copy(secondaryAmbientMix = clamped) }
        syncAmbientPlayback()
    }

    fun setAmbientAlwaysOn(alwaysOn: Boolean) {
        updateSettings { it.copy(ambientAlwaysOn = alwaysOn) }
        syncAmbientPlayback()
    }

    fun toggleAmbientStandalonePreview() {
        val s = _uiState.value.settings
        if (s.ambientSound == AmbientSoundType.NONE && s.secondaryAmbientSound == AmbientSoundType.NONE) {
            updateSettings { it.copy(ambientSound = AmbientSoundType.OCEAN_WAVES, isAmbientMuted = false) }
            _uiState.update { it.copy(isAmbientStandalonePlaying = true) }
        } else {
            if (s.isAmbientMuted && !_uiState.value.isAmbientStandalonePlaying) {
                updateSettings { it.copy(isAmbientMuted = false) }
            }
            _uiState.update { it.copy(isAmbientStandalonePlaying = !it.isAmbientStandalonePlaying) }
        }
        pushBusVolumes(_uiState.value.settings)
        syncAmbientPlayback()
    }

    fun setBreathCueVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        updateSettings { it.copy(breathCueVolume = v, isBreathCuesMuted = if (v > 0f) false else it.isBreathCuesMuted) }
        pushBusVolumes(_uiState.value.settings)
    }

    fun setMetronomeVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        updateSettings { it.copy(metronomeVolume = v, isMetronomeMuted = if (v > 0f) false else it.isMetronomeMuted) }
        pushBusVolumes(_uiState.value.settings)
    }

    fun setAmbientVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        updateSettings { it.copy(ambientVolume = v, isAmbientMuted = if (v > 0f) false else it.isAmbientMuted) }
        pushBusVolumes(_uiState.value.settings)
    }

    fun toggleBreathCuesMute() {
        updateSettings { it.copy(isBreathCuesMuted = !it.isBreathCuesMuted) }
        pushBusVolumes(_uiState.value.settings)
    }

    fun toggleMetronomeMute() {
        updateSettings { it.copy(isMetronomeMuted = !it.isMetronomeMuted) }
        pushBusVolumes(_uiState.value.settings)
    }

    fun toggleAmbientMute() {
        updateSettings { it.copy(isAmbientMuted = !it.isAmbientMuted) }
        pushBusVolumes(_uiState.value.settings)
        syncAmbientPlayback()
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    fun pushWidgetUpdateNow() {
        BreathingAppWidgetProvider.updateAllWidgets(appContext, _uiState.value)
    }

    private fun syncForegroundService() {
        val st = _uiState.value
        val active = st.breathing.isRunning || st.metronome.isRunning
        BreathworkForegroundService.sync(appContext, active)
    }

    private fun pushBusVolumes(s: MeditationSettings) {
        audioEngine.updateBusVolumes(
            breathCueVolume = s.breathCueVolume,
            metronomeVolume = s.metronomeVolume,
            ambientVolume = s.ambientVolume,
            breathCuesMuted = s.isBreathCuesMuted,
            metronomeMuted = s.isMetronomeMuted,
            ambientMuted = s.isAmbientMuted,
        )
    }

    private fun syncAmbientPlayback() {
        val state = _uiState.value
        val s = state.settings
        val hasAmbient = s.ambientSound != AmbientSoundType.NONE || s.secondaryAmbientSound != AmbientSoundType.NONE
        val shouldPlay = hasAmbient && !s.isAmbientMuted && (
            s.ambientAlwaysOn ||
                state.isAmbientStandalonePlaying ||
                state.breathing.isRunning ||
                state.metronome.isRunning
            )
        audioEngine.updateAmbient(
            primaryType = s.ambientSound,
            secondaryType = s.secondaryAmbientSound,
            secondaryMix = s.secondaryAmbientMix,
            shouldPlay = shouldPlay,
        )
    }

    private fun updateSettings(transform: (MeditationSettings) -> MeditationSettings) {
        var nextSettings: MeditationSettings? = null
        _uiState.update { state ->
            val updated = transform(state.settings)
            nextSettings = updated
            state.copy(settings = updated)
        }
        val toSave = nextSettings ?: return
        persistJob?.cancel()
        persistJob = scope.launch {
            delay(180L)
            repository.saveSettings(toSave)
        }
    }

    private fun roundHalf(value: Float): Float = (value * 2f).roundToInt() / 2f

    // endregion
}

package com.example.model

import androidx.annotation.StringRes
import com.example.R

enum class AppTab(@StringRes val labelRes: Int) {
    BREATHING(R.string.nav_breathing),
    METRONOME(R.string.nav_metronome),
    SOUNDS(R.string.nav_sounds),
}

enum class ThemeMode(@StringRes val labelRes: Int) {
    DARK(R.string.theme_dark),
    LIGHT(R.string.theme_light),
    SYSTEM(R.string.theme_system),
}

enum class BreathingPhase(@StringRes val labelRes: Int) {
    INHALE(R.string.phase_inhale),
    HOLD_IN(R.string.phase_hold_in),
    EXHALE(R.string.phase_exhale),
    HOLD_OUT(R.string.phase_hold_out),
}

enum class BreathingPresetId(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val defaultInhaleSec: Float,
    val defaultHoldInSec: Float,
    val defaultExhaleSec: Float,
    val defaultHoldOutSec: Float,
    val isBoxVisual: Boolean = false,
) {
    COHERENT(
        titleRes = R.string.practice_coherent_title,
        descriptionRes = R.string.practice_coherent_desc,
        defaultInhaleSec = 5.0f,
        defaultHoldInSec = 0.0f,
        defaultExhaleSec = 5.0f,
        defaultHoldOutSec = 0.0f,
    ),
    BOX(
        titleRes = R.string.practice_box_title,
        descriptionRes = R.string.practice_box_desc,
        defaultInhaleSec = 4.0f,
        defaultHoldInSec = 4.0f,
        defaultExhaleSec = 4.0f,
        defaultHoldOutSec = 4.0f,
        isBoxVisual = true,
    ),
    RELAX_478(
        titleRes = R.string.practice_478_title,
        descriptionRes = R.string.practice_478_desc,
        defaultInhaleSec = 4.0f,
        defaultHoldInSec = 7.0f,
        defaultExhaleSec = 8.0f,
        defaultHoldOutSec = 0.0f,
    ),
    RESONANT_46(
        titleRes = R.string.practice_resonant_title,
        descriptionRes = R.string.practice_resonant_desc,
        defaultInhaleSec = 4.0f,
        defaultHoldInSec = 0.0f,
        defaultExhaleSec = 6.0f,
        defaultHoldOutSec = 0.0f,
    ),
    ENERGIZE(
        titleRes = R.string.practice_energize_title,
        descriptionRes = R.string.practice_energize_desc,
        defaultInhaleSec = 3.0f,
        defaultHoldInSec = 1.0f,
        defaultExhaleSec = 3.0f,
        defaultHoldOutSec = 0.0f,
    ),
    CUSTOM(
        titleRes = R.string.practice_custom_title,
        descriptionRes = R.string.practice_custom_desc,
        defaultInhaleSec = 5.5f,
        defaultHoldInSec = 1.5f,
        defaultExhaleSec = 5.5f,
        defaultHoldOutSec = 1.5f,
    ),
}

enum class CueSoundType(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val pitchTag: String,
) {
    TIBETAN_BOWL_LOW(R.string.cue_tibetan_low, R.string.cue_tibetan_low_desc, "256 Гц"),
    TIBETAN_BOWL_MID(R.string.cue_tibetan_mid, R.string.cue_tibetan_mid_desc, "396 Гц"),
    TIBETAN_BOWL_HIGH(R.string.cue_tibetan_high, R.string.cue_tibetan_high_desc, "432 Гц"),
    RIN_BELL(R.string.cue_rin_bell, R.string.cue_rin_bell_desc, "494 Гц"),
    TINGSHA_HIGH(R.string.cue_tingsha, R.string.cue_tingsha_desc, "659 Гц"),
    TEMPLE_GONG(R.string.cue_temple_gong, R.string.cue_temple_gong_desc, "146 Гц"),
    MOKUGYO_LOW(R.string.cue_mokugyo_low, R.string.cue_mokugyo_low_desc, "Дерево"),
    MOKUGYO_HIGH(R.string.cue_mokugyo_high, R.string.cue_mokugyo_high_desc, "Дерево"),
    METRONOME_CLICK(R.string.cue_metronome_click, R.string.cue_metronome_click_desc, "Тик"),
    SOFT_BREATH_TONE(R.string.cue_soft_breath, R.string.cue_soft_breath_desc, "Флейта"),
    NONE(R.string.cue_none, R.string.cue_none_desc, "—"),
}

enum class BreathingCueMode(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
) {
    PHASE_START(R.string.cue_mode_phase_start, R.string.cue_mode_phase_start_desc),
    CONTINUOUS_TONE(R.string.cue_mode_continuous, R.string.cue_mode_continuous_desc),
    WITH_SECOND_TICK(R.string.cue_mode_second_tick, R.string.cue_mode_second_tick_desc),
}

enum class AmbientSoundType(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
) {
    NONE(R.string.ambient_none, R.string.ambient_none_desc),
    OCEAN_WAVES(R.string.ambient_ocean, R.string.ambient_ocean_desc),
    SOFT_RAIN(R.string.ambient_rain, R.string.ambient_rain_desc),
    MOUNTAIN_WIND(R.string.ambient_wind, R.string.ambient_wind_desc),
    FOREST_STREAM(R.string.ambient_stream, R.string.ambient_stream_desc),
    OM_DRONE(R.string.ambient_om_drone, R.string.ambient_om_drone_desc),
}

enum class SessionDurationOption(val minutes: Int?) {
    INFINITE(null),
    MIN_3(3),
    MIN_5(5),
    MIN_10(10),
    MIN_15(15),
    MIN_20(20),
}

enum class AudioBus {
    BREATH_CUES,
    METRONOME,
    AMBIENT,
}

data class AudioBusLevels(
    val breathCues: Float = 0f,
    val metronome: Float = 0f,
    val ambient: Float = 0f,
)

data class MeditationSettings(
    val selectedPreset: BreathingPresetId = BreathingPresetId.COHERENT,
    val inhaleSec: Float = 5.0f,
    val holdInSec: Float = 0.0f,
    val exhaleSec: Float = 5.0f,
    val holdOutSec: Float = 0.0f,
    val sessionDuration: SessionDurationOption = SessionDurationOption.INFINITE,
    val metronomeBpm: Int = 36,
    val metronomeSound: CueSoundType = CueSoundType.MOKUGYO_LOW,
    val metronomeAccentEvery: Int = 4, // 0 = no accent, else 2, 3, 4, 6, 8
    val inhaleCueSound: CueSoundType = CueSoundType.RIN_BELL,
    val exhaleCueSound: CueSoundType = CueSoundType.TIBETAN_BOWL_LOW,
    val holdCueSound: CueSoundType = CueSoundType.MOKUGYO_HIGH,
    val cuePitchShiftSemitones: Int = 0, // -6 .. +6
    val breathingCueMode: BreathingCueMode = BreathingCueMode.PHASE_START,
    val ambientSound: AmbientSoundType = AmbientSoundType.OCEAN_WAVES,
    val secondaryAmbientSound: AmbientSoundType = AmbientSoundType.NONE,
    val secondaryAmbientMix: Float = 0.38f,
    val ambientAlwaysOn: Boolean = false,
    val breathCueVolume: Float = 0.80f,
    val metronomeVolume: Float = 0.72f,
    val ambientVolume: Float = 0.48f,
    val isBreathCuesMuted: Boolean = false,
    val isMetronomeMuted: Boolean = false,
    val isAmbientMuted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
) {
    val totalCycleSec: Float
        get() = inhaleSec + holdInSec + exhaleSec + holdOutSec

    fun durationFor(phase: BreathingPhase): Float = when (phase) {
        BreathingPhase.INHALE -> inhaleSec
        BreathingPhase.HOLD_IN -> holdInSec
        BreathingPhase.EXHALE -> exhaleSec
        BreathingPhase.HOLD_OUT -> holdOutSec
    }

    fun activePhases(): List<BreathingPhase> = buildList {
        if (inhaleSec > 0f) add(BreathingPhase.INHALE)
        if (holdInSec > 0f) add(BreathingPhase.HOLD_IN)
        if (exhaleSec > 0f) add(BreathingPhase.EXHALE)
        if (holdOutSec > 0f) add(BreathingPhase.HOLD_OUT)
    }.ifEmpty { listOf(BreathingPhase.INHALE, BreathingPhase.EXHALE) }
}

data class DailyProgressEntry(
    val dateKey: String,
    val dayShortLabel: String,
    val totalSeconds: Int,
    val sessionsCount: Int,
    val isToday: Boolean = false,
)

data class DailyProgressSummary(
    val todayDateKey: String = "",
    val todaySeconds: Int = 0,
    val todaySessions: Int = 0,
    val todayCycles: Int = 0,
    val dailyGoalMinutes: Int = 10,
    val currentStreakDays: Int = 0,
    val totalAllTimeSeconds: Int = 0,
    val totalAllTimeSessions: Int = 0,
    val last7Days: List<DailyProgressEntry> = emptyList(),
) {
    val goalProgressFraction: Float
        get() {
            val goalSec = (dailyGoalMinutes * 60).coerceAtLeast(60)
            return (todaySeconds.toFloat() / goalSec.toFloat()).coerceIn(0f, 1f)
        }
}

fun formatHalfSecond(seconds: Float): String {
    val roundedHalf = (seconds * 2f).toInt() / 2f
    return if (roundedHalf % 1f == 0f) {
        roundedHalf.toInt().toString()
    } else {
        String.format(java.util.Locale("ru"), "%.1f", roundedHalf)
    }
}

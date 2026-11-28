package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AmbientSoundType
import com.example.model.BreathingCueMode
import com.example.model.BreathingPresetId
import com.example.model.CueSoundType
import com.example.model.MeditationSettings
import com.example.model.SessionDurationOption
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.meditationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dykhanie_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SELECTED_PRESET = stringPreferencesKey("selected_preset")
        val INHALE_SEC = floatPreferencesKey("inhale_sec")
        val HOLD_IN_SEC = floatPreferencesKey("hold_in_sec")
        val EXHALE_SEC = floatPreferencesKey("exhale_sec")
        val HOLD_OUT_SEC = floatPreferencesKey("hold_out_sec")
        val SESSION_DURATION = stringPreferencesKey("session_duration")
        val METRONOME_BPM = intPreferencesKey("metronome_bpm")
        val METRONOME_SOUND = stringPreferencesKey("metronome_sound")
        val METRONOME_ACCENT = intPreferencesKey("metronome_accent")
        val INHALE_CUE = stringPreferencesKey("inhale_cue")
        val EXHALE_CUE = stringPreferencesKey("exhale_cue")
        val HOLD_CUE = stringPreferencesKey("hold_cue")
        val PITCH_SHIFT = intPreferencesKey("pitch_shift")
        val CUE_MODE = stringPreferencesKey("cue_mode")
        val AMBIENT_SOUND = stringPreferencesKey("ambient_sound")
        val SECONDARY_AMBIENT_SOUND = stringPreferencesKey("secondary_ambient_sound")
        val SECONDARY_AMBIENT_MIX = floatPreferencesKey("secondary_ambient_mix")
        val AMBIENT_ALWAYS_ON = booleanPreferencesKey("ambient_always_on")
        val BREATH_CUE_VOLUME = floatPreferencesKey("breath_cue_volume")
        val METRONOME_VOLUME = floatPreferencesKey("metronome_volume")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val BREATH_CUES_MUTED = booleanPreferencesKey("breath_cues_muted")
        val METRONOME_MUTED = booleanPreferencesKey("metronome_muted")
        val AMBIENT_MUTED = booleanPreferencesKey("ambient_muted")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<MeditationSettings> = context.meditationDataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            val defaults = MeditationSettings()
            MeditationSettings(
                selectedPreset = prefs[Keys.SELECTED_PRESET].toEnumOrDefault(defaults.selectedPreset),
                inhaleSec = prefs[Keys.INHALE_SEC] ?: defaults.inhaleSec,
                holdInSec = prefs[Keys.HOLD_IN_SEC] ?: defaults.holdInSec,
                exhaleSec = prefs[Keys.EXHALE_SEC] ?: defaults.exhaleSec,
                holdOutSec = prefs[Keys.HOLD_OUT_SEC] ?: defaults.holdOutSec,
                sessionDuration = prefs[Keys.SESSION_DURATION].toEnumOrDefault(defaults.sessionDuration),
                metronomeBpm = (prefs[Keys.METRONOME_BPM] ?: defaults.metronomeBpm).coerceIn(10, 120),
                metronomeSound = prefs[Keys.METRONOME_SOUND].toEnumOrDefault(defaults.metronomeSound),
                metronomeAccentEvery = prefs[Keys.METRONOME_ACCENT] ?: defaults.metronomeAccentEvery,
                inhaleCueSound = prefs[Keys.INHALE_CUE].toEnumOrDefault(defaults.inhaleCueSound),
                exhaleCueSound = prefs[Keys.EXHALE_CUE].toEnumOrDefault(defaults.exhaleCueSound),
                holdCueSound = prefs[Keys.HOLD_CUE].toEnumOrDefault(defaults.holdCueSound),
                cuePitchShiftSemitones = (prefs[Keys.PITCH_SHIFT] ?: defaults.cuePitchShiftSemitones).coerceIn(-6, 6),
                breathingCueMode = prefs[Keys.CUE_MODE].toEnumOrDefault(defaults.breathingCueMode),
                ambientSound = prefs[Keys.AMBIENT_SOUND].toEnumOrDefault(defaults.ambientSound),
                secondaryAmbientSound = prefs[Keys.SECONDARY_AMBIENT_SOUND].toEnumOrDefault(defaults.secondaryAmbientSound),
                secondaryAmbientMix = (prefs[Keys.SECONDARY_AMBIENT_MIX] ?: defaults.secondaryAmbientMix).coerceIn(0f, 1f),
                ambientAlwaysOn = prefs[Keys.AMBIENT_ALWAYS_ON] ?: defaults.ambientAlwaysOn,
                breathCueVolume = (prefs[Keys.BREATH_CUE_VOLUME] ?: defaults.breathCueVolume).coerceIn(0f, 1f),
                metronomeVolume = (prefs[Keys.METRONOME_VOLUME] ?: defaults.metronomeVolume).coerceIn(0f, 1f),
                ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: defaults.ambientVolume).coerceIn(0f, 1f),
                isBreathCuesMuted = prefs[Keys.BREATH_CUES_MUTED] ?: defaults.isBreathCuesMuted,
                isMetronomeMuted = prefs[Keys.METRONOME_MUTED] ?: defaults.isMetronomeMuted,
                isAmbientMuted = prefs[Keys.AMBIENT_MUTED] ?: defaults.isAmbientMuted,
                themeMode = prefs[Keys.THEME_MODE].toEnumOrDefault(defaults.themeMode),
            )
        }

    suspend fun saveSettings(settings: MeditationSettings) {
        context.meditationDataStore.edit { prefs ->
            prefs[Keys.SELECTED_PRESET] = settings.selectedPreset.name
            prefs[Keys.INHALE_SEC] = settings.inhaleSec
            prefs[Keys.HOLD_IN_SEC] = settings.holdInSec
            prefs[Keys.EXHALE_SEC] = settings.exhaleSec
            prefs[Keys.HOLD_OUT_SEC] = settings.holdOutSec
            prefs[Keys.SESSION_DURATION] = settings.sessionDuration.name
            prefs[Keys.METRONOME_BPM] = settings.metronomeBpm
            prefs[Keys.METRONOME_SOUND] = settings.metronomeSound.name
            prefs[Keys.METRONOME_ACCENT] = settings.metronomeAccentEvery
            prefs[Keys.INHALE_CUE] = settings.inhaleCueSound.name
            prefs[Keys.EXHALE_CUE] = settings.exhaleCueSound.name
            prefs[Keys.HOLD_CUE] = settings.holdCueSound.name
            prefs[Keys.PITCH_SHIFT] = settings.cuePitchShiftSemitones
            prefs[Keys.CUE_MODE] = settings.breathingCueMode.name
            prefs[Keys.AMBIENT_SOUND] = settings.ambientSound.name
            prefs[Keys.SECONDARY_AMBIENT_SOUND] = settings.secondaryAmbientSound.name
            prefs[Keys.SECONDARY_AMBIENT_MIX] = settings.secondaryAmbientMix
            prefs[Keys.AMBIENT_ALWAYS_ON] = settings.ambientAlwaysOn
            prefs[Keys.BREATH_CUE_VOLUME] = settings.breathCueVolume
            prefs[Keys.METRONOME_VOLUME] = settings.metronomeVolume
            prefs[Keys.AMBIENT_VOLUME] = settings.ambientVolume
            prefs[Keys.BREATH_CUES_MUTED] = settings.isBreathCuesMuted
            prefs[Keys.METRONOME_MUTED] = settings.isMetronomeMuted
            prefs[Keys.AMBIENT_MUTED] = settings.isAmbientMuted
            prefs[Keys.THEME_MODE] = settings.themeMode.name
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this == null) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }
}

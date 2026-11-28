package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import com.example.model.AmbientSoundType
import com.example.model.AudioBus
import com.example.model.AudioBusLevels
import com.example.model.BreathingPhase
import com.example.model.CueSoundType
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Multi-bus real-time stereo PCM audio mixer backed by a single low-latency AudioTrack.
 *
 * Bus Architecture:
 *  1. [AudioBus.BREATH_CUES] — Polyphonic inhale/exhale/hold bells, singing bowls, breath flute,
 *     and continuous breath harmonic pad. Independently scaled & mutable.
 *  2. [AudioBus.METRONOME] — Pendulum metronome beats & optional breathing 1-second count ticks.
 *     Independently scaled & mutable.
 *  3. [AudioBus.AMBIENT] — Dual-layer real-time stereo nature soundscapes (primary + optional
 *     secondary layer with smooth crossfades). Independently scaled & mutable.
 *
 * Features click-free exponential gain smoothing, soft tanh master limiting, Android AudioFocus
 * ducking/pause handling, and zero-allocation live bus level metering.
 */
class MeditationAudioEngine(context: Context) {

    private class ActiveVoice(
        val bus: AudioBus,
        val buffer: FloatArray,
        var position: Int = 0,
        val gain: Float = 1f,
    )

    private data class CueCacheKey(
        val type: CueSoundType,
        val pitchShift: Int,
        val isAccent: Boolean,
        val isExhaleTone: Boolean,
    )

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    @Volatile private var hasAudioFocus: Boolean = false
    @Volatile private var focusDuckMultiplier: Float = 1f

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                focusDuckMultiplier = 1f
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusDuckMultiplier = 0.28f
            }
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                focusDuckMultiplier = 0f
            }
        }
    }

    private val running = AtomicBoolean(false)
    private var mixerThread: Thread? = null
    private val voices = CopyOnWriteArrayList<ActiveVoice>()
    private val cueCache = ConcurrentHashMap<CueCacheKey, FloatArray>()

    // Independent Bus Volume & Mute Controls
    @Volatile private var targetBreathCueVolume: Float = 0.80f
    @Volatile private var targetMetronomeVolume: Float = 0.72f
    @Volatile private var targetAmbientVolume: Float = 0.48f
    @Volatile private var isBreathCuesMuted: Boolean = false
    @Volatile private var isMetronomeMuted: Boolean = false
    @Volatile private var isAmbientMuted: Boolean = false

    // Dual-layer Ambient Soundscape Controls
    @Volatile private var targetPrimaryAmbient: AmbientSoundType = AmbientSoundType.NONE
    @Volatile private var targetSecondaryAmbient: AmbientSoundType = AmbientSoundType.NONE
    @Volatile private var targetSecondaryMix: Float = 0.38f
    @Volatile private var ambientActive: Boolean = false

    // Continuous Breath Harmonic Pad (routed to BREATH_CUES bus)
    @Volatile private var padActive: Boolean = false
    @Volatile private var padTargetFreq: Double = 261.63
    @Volatile private var padTargetGain: Float = 0f

    // Live zero-allocation peak envelope meters in [0f..1f]
    @Volatile private var meterBreathCues: Float = 0f
    @Volatile private var meterMetronome: Float = 0f
    @Volatile private var meterAmbient: Float = 0f

    fun startIfNeeded() {
        requestAudioFocusIfNeeded()
        if (running.compareAndSet(false, true)) {
            mixerThread = Thread(::runMixerLoop, "DykhanieAudioMixer").apply {
                priority = Thread.MAX_PRIORITY
                isDaemon = true
                start()
            }
        }
    }

    fun updateBusVolumes(
        breathCueVolume: Float,
        metronomeVolume: Float,
        ambientVolume: Float,
        breathCuesMuted: Boolean,
        metronomeMuted: Boolean,
        ambientMuted: Boolean,
    ) {
        targetBreathCueVolume = breathCueVolume.coerceIn(0f, 1f)
        targetMetronomeVolume = metronomeVolume.coerceIn(0f, 1f)
        targetAmbientVolume = ambientVolume.coerceIn(0f, 1f)
        isBreathCuesMuted = breathCuesMuted
        isMetronomeMuted = metronomeMuted
        isAmbientMuted = ambientMuted
    }

    fun updateAmbient(
        primaryType: AmbientSoundType,
        secondaryType: AmbientSoundType,
        secondaryMix: Float,
        shouldPlay: Boolean,
    ) {
        targetPrimaryAmbient = primaryType
        targetSecondaryAmbient = secondaryType
        targetSecondaryMix = secondaryMix.coerceIn(0f, 1f)
        val hasAnyTrack = primaryType != AmbientSoundType.NONE || secondaryType != AmbientSoundType.NONE
        ambientActive = shouldPlay && hasAnyTrack
        if (ambientActive) {
            startIfNeeded()
        }
    }

    fun updateContinuousBreathPad(
        enabled: Boolean,
        phase: BreathingPhase,
        phaseProgress: Float,
        pitchShiftSemitones: Int,
    ) {
        if (!enabled) {
            padActive = false
            padTargetGain = 0f
            return
        }
        startIfNeeded()
        padActive = true
        val pitchScale = SoundSynthesizer.semitoneRatio(pitchShiftSemitones)
        val clampedProgress = phaseProgress.coerceIn(0f, 1f)
        when (phase) {
            BreathingPhase.INHALE -> {
                padTargetFreq = (261.63 + (349.23 - 261.63) * clampedProgress) * pitchScale
                padTargetGain = 0.22f
            }
            BreathingPhase.HOLD_IN -> {
                padTargetFreq = 349.23 * pitchScale
                padTargetGain = 0.12f
            }
            BreathingPhase.EXHALE -> {
                padTargetFreq = (349.23 - (349.23 - 196.00) * clampedProgress) * pitchScale
                padTargetGain = 0.20f
            }
            BreathingPhase.HOLD_OUT -> {
                padTargetFreq = 196.00 * pitchScale
                padTargetGain = 0.06f
            }
        }
    }

    fun stopContinuousBreathPad() {
        padActive = false
        padTargetGain = 0f
    }

    fun playCue(
        bus: AudioBus,
        type: CueSoundType,
        pitchShiftSemitones: Int = 0,
        isAccent: Boolean = true,
        isExhaleTone: Boolean = false,
        relativeGain: Float = 1f,
    ) {
        if (type == CueSoundType.NONE) return
        startIfNeeded()

        val key = CueCacheKey(type, pitchShiftSemitones, isAccent, isExhaleTone)
        val buffer = cueCache.getOrPut(key) {
            if (cueCache.size > 48) {
                cueCache.clear()
            }
            SoundSynthesizer.synthesizeCue(
                type = type,
                pitchShiftSemitones = pitchShiftSemitones,
                isAccent = isAccent,
                isExhaleTone = isExhaleTone,
            )
        }
        if (buffer.isEmpty()) return

        while (voices.size >= 10) {
            voices.removeAt(0)
        }
        voices.add(ActiveVoice(bus = bus, buffer = buffer, gain = relativeGain))
    }

    fun playSoftSecondTick(pitchShiftSemitones: Int = 0) {
        playCue(
            bus = AudioBus.METRONOME,
            type = CueSoundType.METRONOME_CLICK,
            pitchShiftSemitones = pitchShiftSemitones,
            isAccent = false,
            relativeGain = 0.45f,
        )
    }

    fun getBusLevels(): AudioBusLevels = AudioBusLevels(
        breathCues = meterBreathCues,
        metronome = meterMetronome,
        ambient = meterAmbient,
    )

    fun release() {
        running.set(false)
        voices.clear()
        mixerThread?.interrupt()
        mixerThread = null
        abandonAudioFocus()
    }

    private fun requestAudioFocusIfNeeded() {
        if (hasAudioFocus) return
        val am = audioManager ?: return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            audioFocusRequest = req
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        if (granted) {
            hasAudioFocus = true
            focusDuckMultiplier = 1f
        }
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusChangeListener)
        }
        hasAudioFocus = false
    }

    private fun runMixerLoop() {
        val sampleRate = SoundSynthesizer.SAMPLE_RATE
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running.set(false)
            return
        }

        val framesPerChunk = 1024
        val pcmChunk = ShortArray(framesPerChunk * 2)

        val primaryAmbGen = AmbientSoundGenerator()
        val secondaryAmbGen = AmbientSoundGenerator()
        val primaryAmbPair = FloatArray(2)
        val secondaryAmbPair = FloatArray(2)

        var smoothedBreathVol = targetBreathCueVolume
        var smoothedMetroVol = targetMetronomeVolume
        var smoothedAmbMasterVol = 0f
        var smoothedPrimaryAmbGain = 0f
        var smoothedSecondaryAmbGain = 0f
        var smoothedFocusDuck = 1f

        var activePrimaryAmb = targetPrimaryAmbient
        var activeSecondaryAmb = targetSecondaryAmbient
        var switchingPrimary = false
        var switchingSecondary = false

        var padPhase1 = 0.0
        var padPhase2 = 0.0
        var smoothedPadFreq = padTargetFreq
        var smoothedPadGain = 0f
        val twoPiOverSr = 2.0 * PI / sampleRate

        try {
            audioTrack.play()
            while (running.get()) {
                val desiredPrimary = targetPrimaryAmbient
                val desiredSecondary = targetSecondaryAmbient
                val desiredAmbOn = ambientActive && !isAmbientMuted

                if (desiredPrimary != activePrimaryAmb && smoothedPrimaryAmbGain > 0.002f) {
                    switchingPrimary = true
                } else if (desiredPrimary != activePrimaryAmb) {
                    activePrimaryAmb = desiredPrimary
                    switchingPrimary = false
                }

                if (desiredSecondary != activeSecondaryAmb && smoothedSecondaryAmbGain > 0.002f) {
                    switchingSecondary = true
                } else if (desiredSecondary != activeSecondaryAmb) {
                    activeSecondaryAmb = desiredSecondary
                    switchingSecondary = false
                }

                val goalBreathVol = if (isBreathCuesMuted) 0f else targetBreathCueVolume
                val goalMetroVol = if (isMetronomeMuted) 0f else targetMetronomeVolume
                val goalAmbMaster = if (desiredAmbOn) targetAmbientVolume else 0f
                val goalPrimaryGain = if (desiredAmbOn && !switchingPrimary && activePrimaryAmb != AmbientSoundType.NONE) 1f else 0f
                val goalSecondaryGain = if (
                    desiredAmbOn &&
                    !switchingSecondary &&
                    activeSecondaryAmb != AmbientSoundType.NONE &&
                    activeSecondaryAmb != activePrimaryAmb
                ) targetSecondaryMix else 0f

                val goalPadGain = if (padActive) padTargetGain * goalBreathVol else 0f
                val goalPadFreq = padTargetFreq
                val goalDuck = focusDuckMultiplier

                var peakBreath = 0f
                var peakMetro = 0f
                var peakAmb = 0f

                for (frame in 0 until framesPerChunk) {
                    smoothedBreathVol += (goalBreathVol - smoothedBreathVol) * 0.0018f
                    smoothedMetroVol += (goalMetroVol - smoothedMetroVol) * 0.0018f
                    smoothedAmbMasterVol += (goalAmbMaster - smoothedAmbMasterVol) * 0.0007f
                    smoothedPrimaryAmbGain += (goalPrimaryGain - smoothedPrimaryAmbGain) * 0.0007f
                    smoothedSecondaryAmbGain += (goalSecondaryGain - smoothedSecondaryAmbGain) * 0.0007f
                    smoothedPadGain += (goalPadGain - smoothedPadGain) * 0.0005f
                    smoothedPadFreq += (goalPadFreq - smoothedPadFreq) * 0.0008
                    smoothedFocusDuck += (goalDuck - smoothedFocusDuck) * 0.0012f

                    // --- Bus 3: Dual-Layer Stereo Ambient Nature Bus ---
                    var ambL = 0f
                    var ambR = 0f
                    if (smoothedAmbMasterVol > 0.0004f) {
                        if (smoothedPrimaryAmbGain > 0.0004f && activePrimaryAmb != AmbientSoundType.NONE) {
                            primaryAmbGen.nextStereoSample(activePrimaryAmb, primaryAmbPair)
                            ambL += primaryAmbPair[0] * smoothedPrimaryAmbGain
                            ambR += primaryAmbPair[1] * smoothedPrimaryAmbGain
                        }
                        if (smoothedSecondaryAmbGain > 0.0004f && activeSecondaryAmb != AmbientSoundType.NONE) {
                            secondaryAmbGen.nextStereoSample(activeSecondaryAmb, secondaryAmbPair)
                            ambL += secondaryAmbPair[0] * smoothedSecondaryAmbGain
                            ambR += secondaryAmbPair[1] * smoothedSecondaryAmbGain
                        }
                        ambL *= smoothedAmbMasterVol
                        ambR *= smoothedAmbMasterVol
                        val ambAbs = maxOf(abs(ambL), abs(ambR))
                        if (ambAbs > peakAmb) peakAmb = ambAbs
                    }

                    // --- Bus 1: Breath Cues (Bells + Continuous Pad) & Bus 2: Metronome ---
                    var breathMono = 0f
                    var metroMono = 0f

                    if (smoothedPadGain > 0.0004f) {
                        padPhase1 += twoPiOverSr * smoothedPadFreq
                        padPhase2 += twoPiOverSr * (smoothedPadFreq * 1.5)
                        breathMono += (0.72 * sin(padPhase1) + 0.22 * sin(padPhase2)).toFloat() * smoothedPadGain
                    }

                    if (voices.isNotEmpty()) {
                        for (voice in voices) {
                            val idx = voice.position
                            if (idx < voice.buffer.size) {
                                val s = voice.buffer[idx] * voice.gain
                                voice.position = idx + 1
                                when (voice.bus) {
                                    AudioBus.BREATH_CUES -> breathMono += s * smoothedBreathVol
                                    AudioBus.METRONOME -> metroMono += s * smoothedMetroVol
                                    AudioBus.AMBIENT -> Unit
                                }
                            }
                        }
                    }

                    val breathAbs = abs(breathMono)
                    if (breathAbs > peakBreath) peakBreath = breathAbs
                    val metroAbs = abs(metroMono)
                    if (metroAbs > peakMetro) peakMetro = metroAbs

                    // Sum all 3 independent buses through soft tanh master limiter
                    val left = (ambL + breathMono + metroMono) * smoothedFocusDuck
                    val right = (ambR + breathMono + metroMono) * smoothedFocusDuck

                    val limL = tanh(left.toDouble()).toFloat()
                    val limR = tanh(right.toDouble()).toFloat()
                    pcmChunk[frame * 2] = (limL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    pcmChunk[frame * 2 + 1] = (limR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }

                // Update smooth visual meter envelopes
                meterBreathCues = (meterBreathCues * 0.72f + (peakBreath * 1.4f).coerceIn(0f, 1f) * 0.28f)
                meterMetronome = (meterMetronome * 0.65f + (peakMetro * 1.5f).coerceIn(0f, 1f) * 0.35f)
                meterAmbient = (meterAmbient * 0.80f + (peakAmb * 1.8f).coerceIn(0f, 1f) * 0.20f)

                if (voices.isNotEmpty()) {
                    voices.removeAll { it.position >= it.buffer.size }
                }

                audioTrack.write(pcmChunk, 0, pcmChunk.size)
            }
        } catch (_: InterruptedException) {
            // Normal shutdown
        } finally {
            meterBreathCues = 0f
            meterMetronome = 0f
            meterAmbient = 0f
            try {
                audioTrack.stop()
            } catch (_: Throwable) {
            }
            audioTrack.release()
        }
    }
}

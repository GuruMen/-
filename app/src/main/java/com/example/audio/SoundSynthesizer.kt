package com.example.audio

import com.example.model.AmbientSoundType
import com.example.model.CueSoundType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Procedural acoustic synthesizer generating studio-quality PCM float samples (mono)
 * for Buddhist bells, singing bowls, temple gongs, wooden mokugyo blocks, classic
 * pendulum metronome clicks, and continuous stereo nature soundscapes.
 */
object SoundSynthesizer {
    const val SAMPLE_RATE = 44100
    private const val TWO_PI = 2.0 * PI

    fun semitoneRatio(semitones: Int): Double = 2.0.pow(semitones / 12.0)

    /**
     * Synthesizes a one-shot cue buffer in [-1f, 1f] at 44100 Hz.
     * [isExhaleOrSecondary] slightly warms/lowers breath tone or softens unaccented clicks.
     */
    fun synthesizeCue(
        type: CueSoundType,
        pitchShiftSemitones: Int = 0,
        isAccent: Boolean = true,
        isExhaleTone: Boolean = false,
    ): FloatArray {
        val pitchScale = semitoneRatio(pitchShiftSemitones)
        return when (type) {
            CueSoundType.NONE -> FloatArray(0)
            CueSoundType.TIBETAN_BOWL_LOW -> synthesizeSingingBowl(256.0 * pitchScale, durationSec = 3.8, gain = 0.78)
            CueSoundType.TIBETAN_BOWL_MID -> synthesizeSingingBowl(396.0 * pitchScale, durationSec = 3.2, gain = 0.72)
            CueSoundType.TIBETAN_BOWL_HIGH -> synthesizeSingingBowl(432.0 * pitchScale, durationSec = 3.0, gain = 0.68)
            CueSoundType.RIN_BELL -> synthesizeRinBell(493.88 * pitchScale, durationSec = 3.4, gain = 0.70)
            CueSoundType.TINGSHA_HIGH -> synthesizeTingsha(659.25 * pitchScale, durationSec = 2.8, gain = 0.56)
            CueSoundType.TEMPLE_GONG -> synthesizeTempleGong(146.83 * pitchScale, durationSec = 4.6, gain = 0.82)
            CueSoundType.MOKUGYO_LOW -> synthesizeMokugyo(
                baseFreq = (if (isAccent) 310.0 else 265.0) * pitchScale,
                durationSec = 0.34,
                gain = if (isAccent) 0.80 else 0.56,
            )
            CueSoundType.MOKUGYO_HIGH -> synthesizeMokugyo(
                baseFreq = (if (isAccent) 520.0 else 440.0) * pitchScale,
                durationSec = 0.28,
                gain = if (isAccent) 0.74 else 0.52,
            )
            CueSoundType.METRONOME_CLICK -> synthesizeMetronomeClick(
                baseFreq = (if (isAccent) 1180.0 else 840.0) * pitchScale,
                gain = if (isAccent) 0.78 else 0.52,
            )
            CueSoundType.SOFT_BREATH_TONE -> synthesizeBreathFluteCue(
                baseFreq = (if (isExhaleTone) 293.66 else 392.00) * pitchScale,
                rising = !isExhaleTone,
                durationSec = 1.6,
                gain = 0.62,
            )
        }
    }

    /**
     * Synthesizes a Tibetan singing bowl using classic inharmonic partials (1.0, 2.76, 5.40, 8.93)
     * plus a subtle detuned doublet on the fundamental and 2nd partial for authentic slow beating shimmer.
     */
    private fun synthesizeSingingBowl(baseFreq: Double, durationSec: Double, gain: Double): FloatArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(numSamples)
        val freqs = doubleArrayOf(
            baseFreq,
            baseFreq + 1.35, // organic bowl asymmetry shimmer
            baseFreq * 2.756,
            baseFreq * 2.756 + 2.1,
            baseFreq * 5.404,
            baseFreq * 8.93,
        )
        val amps = doubleArrayOf(0.55, 0.38, 0.28, 0.16, 0.08, 0.03)
        val decays = doubleArrayOf(0.85, 0.92, 1.45, 1.55, 2.8, 5.2)

        val malletFadeSamples = (SAMPLE_RATE * 0.018).toInt().coerceAtLeast(1)
        val tailFadeSamples = (SAMPLE_RATE * 0.22).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < malletFadeSamples) {
                0.5 * (1.0 - cos(PI * i / malletFadeSamples))
            } else {
                1.0
            }
            val tail = if (i > numSamples - tailFadeSamples) {
                (numSamples - i).toDouble() / tailFadeSamples
            } else {
                1.0
            }

            var sample = 0.0
            for (p in freqs.indices) {
                sample += amps[p] * exp(-decays[p] * t) * sin(TWO_PI * freqs[p] * t)
            }
            // Soft felt-mallet thump on attack
            if (t < 0.04) {
                sample += 0.16 * exp(-95.0 * t) * sin(TWO_PI * (baseFreq * 0.5) * t)
            }
            out[i] = (tanh(sample * 1.1) * gain * attack * tail).toFloat()
        }
        return out
    }

    /**
     * Japanese Buddhist Rin temple bell: luminous metallic attack, clear bell partials,
     * and velvet resonance.
     */
    private fun synthesizeRinBell(baseFreq: Double, durationSec: Double, gain: Double): FloatArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(numSamples)
        val freqs = doubleArrayOf(
            baseFreq,
            baseFreq + 0.9,
            baseFreq * 2.002,
            baseFreq * 2.997,
            baseFreq * 4.21,
            baseFreq * 5.87,
        )
        val amps = doubleArrayOf(0.54, 0.30, 0.30, 0.14, 0.07, 0.035)
        val decays = doubleArrayOf(0.95, 1.02, 1.6, 2.5, 4.2, 7.5)
        val attackSamples = (SAMPLE_RATE * 0.005).toInt().coerceAtLeast(1)
        val tailFade = (SAMPLE_RATE * 0.18).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val envAttack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val envTail = if (i > numSamples - tailFade) (numSamples - i).toDouble() / tailFade else 1.0
            var s = 0.0
            for (p in freqs.indices) {
                s += amps[p] * exp(-decays[p] * t) * sin(TWO_PI * freqs[p] * t)
            }
            out[i] = (tanh(s * 1.05) * gain * envAttack * envTail).toFloat()
        }
        return out
    }

    /**
     * Tibetan Tingsha hand cymbals: high radiant crystalline ring with delicate shimmering beats.
     */
    private fun synthesizeTingsha(baseFreq: Double, durationSec: Double, gain: Double): FloatArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(numSamples)
        val freqs = doubleArrayOf(
            baseFreq,
            baseFreq * 1.0045,
            baseFreq * 2.71,
            baseFreq * 2.725,
            baseFreq * 4.92,
            baseFreq * 6.84,
        )
        val amps = doubleArrayOf(0.45, 0.42, 0.24, 0.22, 0.09, 0.04)
        val decays = doubleArrayOf(1.15, 1.2, 2.2, 2.3, 4.8, 9.0)
        val attackSamples = (SAMPLE_RATE * 0.003).toInt().coerceAtLeast(1)
        val tailFade = (SAMPLE_RATE * 0.18).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val tail = if (i > numSamples - tailFade) (numSamples - i).toDouble() / tailFade else 1.0
            var s = 0.0
            for (p in freqs.indices) {
                s += amps[p] * exp(-decays[p] * t) * sin(TWO_PI * freqs[p] * t)
            }
            out[i] = (tanh(s * 0.95) * gain * attack * tail).toFloat()
        }
        return out
    }

    /**
     * Deep Buddhist temple gong: warm slow bloom, lush low fundamental, subtle FM metallic shimmer.
     */
    private fun synthesizeTempleGong(baseFreq: Double, durationSec: Double, gain: Double): FloatArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(numSamples)
        val tailFade = (SAMPLE_RATE * 0.35).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val bloom = 1.0 - exp(-22.0 * t)
            val tail = if (i > numSamples - tailFade) (numSamples - i).toDouble() / tailFade else 1.0

            val fmMod = 0.45 * exp(-1.6 * t) * sin(TWO_PI * (baseFreq * 1.414) * t)
            val fund = 0.62 * exp(-0.62 * t) * sin(TWO_PI * baseFreq * t + fmMod)
            val detuned = 0.28 * exp(-0.68 * t) * sin(TWO_PI * (baseFreq + 0.8) * t)
            val fifth = 0.22 * exp(-0.95 * t) * sin(TWO_PI * (baseFreq * 1.501) * t)
            val shimmer = 0.14 * exp(-1.55 * t) * sin(TWO_PI * (baseFreq * 2.41) * t) *
                (0.7 + 0.3 * sin(TWO_PI * 2.4 * t))
            val highAir = 0.07 * exp(-2.9 * t) * sin(TWO_PI * (baseFreq * 3.85) * t)

            val s = fund + detuned + fifth + shimmer + highAir
            out[i] = (tanh(s * 1.05) * gain * bloom * tail).toFloat()
        }
        return out
    }

    /**
     * Wooden Buddhist temple block (Mokugyo): warm hollow resonant knock with crisp pitch drop.
     */
    private fun synthesizeMokugyo(baseFreq: Double, durationSec: Double, gain: Double): FloatArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(numSamples)
        val rng = Random(42)
        var phase1 = 0.0
        var phase2 = 0.0
        val attackSamples = (SAMPLE_RATE * 0.002).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val pitchDrop = 1.0 + 0.14 * exp(-55.0 * t)
            phase1 += TWO_PI * (baseFreq * pitchDrop) / SAMPLE_RATE
            phase2 += TWO_PI * (baseFreq * 2.38 * pitchDrop) / SAMPLE_RATE

            val body = 0.72 * exp(-18.5 * t) * sin(phase1)
            val hollow = 0.30 * exp(-34.0 * t) * sin(phase2)
            val knock = if (t < 0.012) (rng.nextDouble() * 2.0 - 1.0) * 0.18 * exp(-260.0 * t) else 0.0

            out[i] = (tanh((body + hollow + knock) * 1.2) * gain * attack).toFloat()
        }
        return out
    }

    /**
     * Classic mechanical wooden pendulum metronome click (crisp, dry, musical, non-fatiguing).
     */
    private fun synthesizeMetronomeClick(baseFreq: Double, gain: Double): FloatArray {
        val durationSec = 0.09
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(numSamples)
        val rng = Random(7)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-72.0 * t)
            val sharpTransient = exp(-340.0 * t) * (rng.nextDouble() * 2.0 - 1.0) * 0.32
            val woodRes = 0.65 * sin(TWO_PI * baseFreq * t) +
                0.28 * sin(TWO_PI * (baseFreq * 1.62) * t) * exp(-110.0 * t)
            out[i] = (tanh((woodRes * env + sharpTransient) * 1.25) * gain).toFloat()
        }
        return out
    }

    /**
     * Soft airy flute-like musical swell for gentle inhale (rising) or exhale (descending) cue.
     */
    private fun synthesizeBreathFluteCue(
        baseFreq: Double,
        rising: Boolean,
        durationSec: Double,
        gain: Double,
    ): FloatArray {
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(numSamples)
        var phase = 0.0
        var phaseOct = 0.0
        val rng = Random(19)
        var lpNoise = 0.0

        for (i in 0 until numSamples) {
            val progress = i.toDouble() / numSamples
            // Smooth bell-curve swell envelope
            val env = sin(PI * progress).pow(1.4)
            val glide = if (rising) {
                baseFreq * (0.94 + 0.12 * progress)
            } else {
                baseFreq * (1.06 - 0.12 * progress)
            }
            phase += TWO_PI * glide / SAMPLE_RATE
            phaseOct += TWO_PI * (glide * 2.0) / SAMPLE_RATE

            val white = rng.nextDouble() * 2.0 - 1.0
            lpNoise = lpNoise * 0.92 + white * 0.08
            val tone = 0.68 * sin(phase) + 0.16 * sin(phaseOct) + 0.18 * lpNoise
            out[i] = (tone * env * gain).toFloat()
        }
        return out
    }
}

/**
 * Stateful real-time stereo nature & drone soundscape generator.
 * Produces smooth, click-free stereo samples directly inside the audio mixer thread.
 */
class AmbientSoundGenerator {
    private val rng = Random(123456)
    private var timeSec = 0.0

    // Pink noise Paul Kellet filter state (Left & Right)
    private var b0L = 0.0; private var b1L = 0.0; private var b2L = 0.0
    private var b3L = 0.0; private var b4L = 0.0; private var b5L = 0.0; private var b6L = 0.0
    private var b0R = 0.0; private var b1R = 0.0; private var b2R = 0.0
    private var b3R = 0.0; private var b4R = 0.0; private var b5R = 0.0; private var b6R = 0.0

    // One-pole filters for ocean / rain / wind / stream sculpting
    private var lp1L = 0.0; private var lp1R = 0.0
    private var lp2L = 0.0; private var lp2R = 0.0
    private var bpStateL = 0.0; private var bpStateR = 0.0
    private var bpVelL = 0.0; private var bpVelR = 0.0

    // Rain droplet micro-impulses
    private var dropEnv = 0.0
    private var dropPhase = 0.0
    private var dropFreq = 1600.0
    private var dropPan = 0.5

    // Stream bubble resonators
    private var bubbleEnv = 0.0
    private var bubblePhase = 0.0
    private var bubbleFreq = 650.0
    private var bubblePan = 0.5

    // Om drone phases
    private var omPhase1 = 0.0
    private var omPhase2 = 0.0
    private var omPhase3 = 0.0
    private var omPhase4 = 0.0

    private val dt = 1.0 / SoundSynthesizer.SAMPLE_RATE
    private val twoPi = 2.0 * PI

    fun nextStereoSample(type: AmbientSoundType, outPair: FloatArray) {
        timeSec += dt
        when (type) {
            AmbientSoundType.NONE -> {
                outPair[0] = 0f
                outPair[1] = 0f
            }
            AmbientSoundType.OCEAN_WAVES -> generateOcean(outPair)
            AmbientSoundType.SOFT_RAIN -> generateRain(outPair)
            AmbientSoundType.MOUNTAIN_WIND -> generateWind(outPair)
            AmbientSoundType.FOREST_STREAM -> generateStream(outPair)
            AmbientSoundType.OM_DRONE -> generateOmDrone(outPair)
        }
    }

    private fun nextPinkL(): Double {
        val white = rng.nextDouble() * 2.0 - 1.0
        b0L = 0.99886 * b0L + white * 0.0555179
        b1L = 0.99332 * b1L + white * 0.0750759
        b2L = 0.96900 * b2L + white * 0.1538520
        b3L = 0.86650 * b3L + white * 0.3104856
        b4L = 0.55000 * b4L + white * 0.5329522
        b5L = -0.7616 * b5L - white * 0.0168980
        val pink = b0L + b1L + b2L + b3L + b4L + b5L + b6L + white * 0.5362
        b6L = white * 0.115926
        return pink * 0.11
    }

    private fun nextPinkR(): Double {
        val white = rng.nextDouble() * 2.0 - 1.0
        b0R = 0.99886 * b0R + white * 0.0555179
        b1R = 0.99332 * b1R + white * 0.0750759
        b2R = 0.96900 * b2R + white * 0.1538520
        b3R = 0.86650 * b3R + white * 0.3104856
        b4R = 0.55000 * b4R + white * 0.5329522
        b5R = -0.7616 * b5R - white * 0.0168980
        val pink = b0R + b1R + b2R + b3R + b4R + b5R + b6R + white * 0.5362
        b6R = white * 0.115926
        return pink * 0.11
    }

    private fun generateOcean(outPair: FloatArray) {
        val pinkL = nextPinkL()
        val pinkR = nextPinkR()

        // Slow organic dual-period ocean swell (~9.5s primary wave + ~14.7s secondary wave)
        val swellL = 0.5 + 0.5 * sin(twoPi * timeSec / 9.4)
        val swellR = 0.5 + 0.5 * sin(twoPi * timeSec / 9.4 - 0.32)
        val subSwell = 0.65 + 0.35 * sin(twoPi * timeSec / 14.8 + 1.1)

        val waveAmpL = (0.24 + 0.76 * swellL.pow(1.8)) * subSwell
        val waveAmpR = (0.24 + 0.76 * swellR.pow(1.8)) * subSwell

        // Deep rolling surf low-pass + bright shoreline foam at wave peak
        val cutoffL = 0.025 + 0.14 * swellL.pow(2.2)
        val cutoffR = 0.025 + 0.14 * swellR.pow(2.2)
        lp1L += cutoffL * (pinkL - lp1L)
        lp1R += cutoffR * (pinkR - lp1R)
        lp2L += 0.012 * (pinkL - lp2L)
        lp2R += 0.012 * (pinkR - lp2R)

        val foamL = (pinkL - lp1L) * 0.22 * swellL.pow(3.0)
        val foamR = (pinkR - lp1R) * 0.22 * swellR.pow(3.0)

        outPair[0] = ((lp1L * waveAmpL + lp2L * 0.85 + foamL) * 0.62).toFloat()
        outPair[1] = ((lp1R * waveAmpR + lp2R * 0.85 + foamR) * 0.62).toFloat()
    }

    private fun generateRain(outPair: FloatArray) {
        val pinkL = nextPinkL()
        val pinkR = nextPinkR()

        // Warm steady rain curtain
        lp1L += 0.26 * (pinkL - lp1L)
        lp1R += 0.26 * (pinkR - lp1R)
        lp2L += 0.04 * (pinkL - lp2L)
        lp2R += 0.04 * (pinkR - lp2R)

        val rainMod = 0.88 + 0.12 * sin(twoPi * timeSec / 11.0)
        var outL = (lp1L * 0.52 + lp2L * 0.25) * rainMod
        var outR = (lp1R * 0.52 + lp2R * 0.25) * rainMod

        // Occasional gentle rain droplets
        if (dropEnv < 0.002 && rng.nextDouble() < 0.00055) {
            dropEnv = 0.08 + rng.nextDouble() * 0.11
            dropFreq = 1100.0 + rng.nextDouble() * 1400.0
            dropPhase = 0.0
            dropPan = rng.nextDouble()
        }
        if (dropEnv >= 0.002) {
            dropPhase += twoPi * dropFreq * dt
            val dSample = sin(dropPhase) * dropEnv
            outL += dSample * (1.0 - dropPan)
            outR += dSample * dropPan
            dropEnv *= 0.994
            dropFreq *= 1.0003
        }

        outPair[0] = (outL * 0.58).toFloat()
        outPair[1] = (outR * 0.58).toFloat()
    }

    private fun generateWind(outPair: FloatArray) {
        val pinkL = nextPinkL()
        val pinkR = nextPinkR()

        // Slowly sweeping band-pass resonance simulating mountain valley breeze
        val sweepL = 0.5 + 0.5 * sin(twoPi * timeSec / 13.5)
        val sweepR = 0.5 + 0.5 * sin(twoPi * timeSec / 16.2 + 0.8)
        val freqL = 220.0 + 360.0 * sweepL.pow(1.5)
        val freqR = 240.0 + 340.0 * sweepR.pow(1.5)

        val fL = (twoPi * freqL * dt).coerceIn(0.01, 0.25)
        val fR = (twoPi * freqR * dt).coerceIn(0.01, 0.25)
        val q = 0.14 // smooth breathy resonance

        bpVelL += fL * (pinkL - bpStateL - q * bpVelL)
        bpStateL += fL * bpVelL
        bpVelR += fR * (pinkR - bpStateR - q * bpVelR)
        bpStateR += fR * bpVelR

        lp1L += 0.03 * (pinkL - lp1L)
        lp1R += 0.03 * (pinkR - lp1R)

        val gustL = 0.40 + 0.60 * sweepL
        val gustR = 0.40 + 0.60 * sweepR
        outPair[0] = (tanh((bpStateL * 0.45 * gustL + lp1L * 0.35) * 0.85) * 0.52).toFloat()
        outPair[1] = (tanh((bpStateR * 0.45 * gustR + lp1R * 0.35) * 0.85) * 0.52).toFloat()
    }

    private fun generateStream(outPair: FloatArray) {
        val pinkL = nextPinkL()
        val pinkR = nextPinkR()

        // High-mid sparkling flowing water bed
        lp1L += 0.36 * (pinkL - lp1L)
        lp1R += 0.36 * (pinkR - lp1R)
        lp2L += 0.06 * (pinkL - lp2L)
        lp2R += 0.06 * (pinkR - lp2R)

        val shimmerL = (lp1L - lp2L) * (0.75 + 0.25 * sin(twoPi * timeSec * 0.9))
        val shimmerR = (lp1R - lp2R) * (0.75 + 0.25 * sin(twoPi * timeSec * 1.15 + 0.6))

        var outL = shimmerL * 0.48 + lp2L * 0.26
        var outR = shimmerR * 0.48 + lp2R * 0.26

        // Soft brook bubbles
        if (bubbleEnv < 0.002 && rng.nextDouble() < 0.0012) {
            bubbleEnv = 0.045 + rng.nextDouble() * 0.065
            bubbleFreq = 420.0 + rng.nextDouble() * 520.0
            bubblePhase = 0.0
            bubblePan = rng.nextDouble()
        }
        if (bubbleEnv >= 0.002) {
            bubblePhase += twoPi * bubbleFreq * dt
            val b = sin(bubblePhase) * bubbleEnv
            outL += b * (1.0 - bubblePan)
            outR += b * bubblePan
            bubbleEnv *= 0.9965
            bubbleFreq *= 1.00055 // characteristic upward water bubble chirp
        }

        outPair[0] = (outL * 0.56).toFloat()
        outPair[1] = (outR * 0.56).toFloat()
    }

    private fun generateOmDrone(outPair: FloatArray) {
        // Classic 136.1 Hz "Om" frequency with warm fifth (204.15 Hz) and gentle octave shimmer
        val base = 136.1
        omPhase1 += twoPi * base * dt
        omPhase2 += twoPi * (base + 0.45) * dt
        omPhase3 += twoPi * (base * 1.5) * dt
        omPhase4 += twoPi * (base * 2.002) * dt

        val breathLfo = 0.78 + 0.22 * sin(twoPi * timeSec / 12.0)
        val fifthLfo = 0.55 + 0.45 * sin(twoPi * timeSec / 17.0 + 1.2)

        val l = (0.48 * sin(omPhase1) + 0.20 * sin(omPhase2) + 0.20 * sin(omPhase3) * fifthLfo + 0.08 * sin(omPhase4)) * breathLfo
        val r = (0.20 * sin(omPhase1) + 0.48 * sin(omPhase2) + 0.20 * sin(omPhase3) * fifthLfo + 0.08 * sin(omPhase4)) * breathLfo

        outPair[0] = (l * 0.34).toFloat()
        outPair[1] = (r * 0.34).toFloat()
    }
}

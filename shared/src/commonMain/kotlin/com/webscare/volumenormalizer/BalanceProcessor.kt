package com.webscare.volumenormalizer

import com.webscare.volumenormalizer.ui.balance.BalanceProfile
import com.webscare.volumenormalizer.ui.components.PcmQuantizer
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

data class BalanceSettings(
    val profile: BalanceProfile = BalanceProfile.Speech,
    val intensity: Float = 0.5f,
    val preservePeaks: Boolean = true,
    val naturalDynamics: Boolean = true
)

data class BalanceDspParams(
    val thresholdDb: Double,
    val ratio: Double,
    val attackMs: Double,
    val releaseMs: Double,
    val makeupGainDb: Double,
    val applyLimiter: Boolean
)

/**
 * Intensity (0..1) now drives the DSP continuously:
 *  - ratio scales from 1:1 (no compression) at 0 to twice the profile's ratio at 1.0,
 *    and equals the profile's own ratio at 0.5 (the default);
 *  - make-up gain follows intensity up to 9 dB (0.25 = 3 dB, 0.5 = 6 dB, 0.75 = 9 dB).
 * Threshold, attack and release still come from the profile.
 */
fun BalanceSettings.toDspParams(): BalanceDspParams {
    val baseThreshold: Double
    val baseRatio: Double
    val baseAttack: Double
    val baseRelease: Double

    when (profile) {
        BalanceProfile.Speech -> {
            baseThreshold = -20.0
            baseRatio = 4.0
            baseAttack = 3.0
            baseRelease = 150.0
        }
        BalanceProfile.Music -> {
            baseThreshold = -12.0
            baseRatio = 2.0
            baseAttack = 10.0
            baseRelease = 250.0
        }
        BalanceProfile.Mixed -> {
            baseThreshold = -16.0
            baseRatio = 3.0
            baseAttack = 5.0
            baseRelease = 200.0
        }
    }

    val amount = intensity.toDouble().coerceIn(0.0, 1.0)

    // 1.0 (off) at intensity 0, baseRatio at 0.5, 2x the stretch at 1.0.
    val scaledRatio = 1.0 + (baseRatio - 1.0) * (amount * 2.0)

    // Natural dynamics keeps one ratio step less, never below 1.5, and never above scaledRatio.
    val ratio = if (naturalDynamics) {
        max(scaledRatio - 1.0, 1.5).coerceAtMost(scaledRatio)
    } else {
        scaledRatio
    }.coerceAtLeast(1.0)

    val makeupGainDb = (12.0 * amount).coerceIn(0.0, 9.0)

    return BalanceDspParams(
        thresholdDb = baseThreshold,
        ratio = ratio,
        attackMs = baseAttack,
        releaseMs = baseRelease,
        makeupGainDb = makeupGainDb,
        applyLimiter = preservePeaks
    )
}

class BalanceProcessor(
    private val sampleRate: Int,
    private val channels: Int,
    private val params: BalanceDspParams,
    bitDepth: Int = 16
) {
    private var pcm = ShortArray(0)

    /** 16-bit PCM buffer of the last [process] or [flush] call. */
    val pcmBuffer: ShortArray
        get() = pcm

    private val thresholdLinear = 10.0.pow(params.thresholdDb / 20.0)
    private val attackCoeff = 1.0 - exp(-1.0 / (params.attackMs * 0.001 * sampleRate))
    private val releaseCoeff = 1.0 - exp(-1.0 / (params.releaseMs * 0.001 * sampleRate))
    private val compressionFactor = 1.0 - (1.0 / params.ratio)
    private val makeupGain = 10.0.pow(params.makeupGainDb / 20.0).toFloat()

    private val envelopes = DoubleArray(channels)
    private val currentGainDb = DoubleArray(channels)

    private val limiter: PeakLimiter? = if (params.applyLimiter) {
        PeakLimiter(sampleRate, channels, LIMITER_CEILING_DBTP)
    } else null

    private val loudnessMeter = LoudnessMeter(sampleRate, channels)
    private val peakMeter = PeakMeter(channels)
    private val quantizer = PcmQuantizer(bitDepth)

    private var compressed = FloatArray(0)
    private var boosted = FloatArray(0)
    private var limited = FloatArray(0)
    private var meterInput = FloatArray(0)

    val clippedSamples: Long
        get() = quantizer.clippedSamples

    val bytesPerSample: Int
        get() = quantizer.bytesPerSample

    /** Little-endian PCM bytes of the last [process] / [flush] call. */
    val pcmBytes: ByteArray
        get() = quantizer.bytes

    fun process(samples: FloatArray, count: Int): Int {
        ensureCapacity(count)

        for (i in 0 until count step channels) {
            for (ch in 0 until channels) {
                val sampleIdx = i + ch
                val sample = abs(samples[sampleIdx].toDouble())

                if (sample > envelopes[ch]) {
                    envelopes[ch] += (sample - envelopes[ch]) * attackCoeff
                } else {
                    envelopes[ch] += (sample - envelopes[ch]) * releaseCoeff
                }

                var targetGainDb = 0.0
                if (envelopes[ch] > thresholdLinear) {
                    val envelopeDb = 20.0 * log10(envelopes[ch])
                    val overshootDb = envelopeDb - params.thresholdDb
                    targetGainDb = -overshootDb * compressionFactor
                }

                currentGainDb[ch] += (targetGainDb - currentGainDb[ch]) * releaseCoeff

                val gainLinear = 10.0.pow(currentGainDb[ch] / 20.0)
                compressed[sampleIdx] = (samples[sampleIdx] * gainLinear).toFloat()
            }
        }

        for (i in 0 until count) {
            boosted[i] = compressed[i] * makeupGain
        }

        val valid: Int
        val currentLimiter = limiter
        if (currentLimiter == null) {
            for (i in 0 until count) limited[i] = boosted[i]
            valid = count
        } else {
            valid = currentLimiter.process(boosted, count, limited)
        }

        return finishChunk(valid)
    }

    fun flush(): Int {
        val currentLimiter = limiter ?: return 0
        ensureCapacity(0)
        return finishChunk(currentLimiter.flush(limited))
    }

    private fun ensureCapacity(count: Int) {
        val flushCount = limiter?.flushValueCount ?: 0
        val needed = if (count > flushCount) count else flushCount
        if (limited.size < needed) {
            compressed = FloatArray(needed)
            boosted = FloatArray(needed)
            limited = FloatArray(needed)
            meterInput = FloatArray(needed)
            pcm = ShortArray(needed)
            quantizer.ensureCapacity(needed)
        }
    }

    private fun finishChunk(valid: Int): Int {
        quantizer.convert(limited, valid, meterInput)
        for (i in 0 until valid) {
            val clamped = limited[i].coerceIn(-1.0f, 1.0f)
            pcm[i] = (clamped * 32767.0f).toInt().toShort()
        }
        loudnessMeter.process(meterInput, valid)
        peakMeter.process(meterInput, valid)
        return valid
    }

    fun maxLimiterReductionDb(): Double {
        val smallest = limiter?.smallestGain ?: 1.0
        return if (smallest < 1.0) -20.0 * log10(smallest) else 0.0
    }

    fun metrics(): AudioMetrics = AudioMetrics(
        integratedLufs = loudnessMeter.integratedLufs(),
        samplePeakDbfs = amplitudeToDb(peakMeter.samplePeak),
        truePeakDbtp = amplitudeToDb(peakMeter.truePeak),
        sampleRateHz = sampleRate,
        channels = channels,
        loudnessRangeLu = loudnessMeter.loudnessRangeLu()
    )
}
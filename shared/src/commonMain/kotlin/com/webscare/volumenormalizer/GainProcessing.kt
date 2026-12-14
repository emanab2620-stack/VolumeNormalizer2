package com.webscare.volumenormalizer

import com.webscare.volumenormalizer.platform.ProcessFailure
import com.webscare.volumenormalizer.platform.ProcessedAudio
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import com.webscare.volumenormalizer.ui.components.PcmQuantizer


const val PEAK_CEILING_DBTP = -1.0


const val LIMITER_CEILING_DBTP = PEAK_CEILING_DBTP - 0.2


data class GainPlan(
    val requestedGainDb: Double,
    val appliedGainDb: Double,
    val limitedByPeak: Boolean
)


fun planGain(
    targetLufs: Double,
    metrics: AudioMetrics,
    peakProtection: Boolean,
    ceilingDbtp: Double = PEAK_CEILING_DBTP
): GainPlan? {
    val current = metrics.integratedLufs ?: return null
    val requested = targetLufs - current
    val peak = metrics.truePeakDbtp
    val willLimit = peakProtection && peak != null && peak + requested > ceilingDbtp
    return GainPlan(requested, requested, willLimit)
}


fun planBoost(
    requestedGainDb: Double,
    metrics: AudioMetrics,
    peakProtection: Boolean,
    ceilingDbtp: Double = PEAK_CEILING_DBTP
): GainPlan {
    val peak = metrics.truePeakDbtp
    val willLimit = peakProtection && peak != null && peak + requestedGainDb > ceilingDbtp
    return GainPlan(requestedGainDb, requestedGainDb, willLimit)
}


class DynamicsCompressor(
    private val channels: Int,
    private val sampleRate: Int,
    private val thresholdDb: Double = -15.0,
    private val ratio: Double = 3.0,
    attackMs: Double = 5.0,
    releaseMs: Double = 150.0
) {
    private val thresholdLinear = 10.0.pow(thresholdDb / 20.0)
    private val attackCoeff = 1.0 - exp(-1.0 / (attackMs * 0.001 * sampleRate))
    private val releaseCoeff = 1.0 - exp(-1.0 / (releaseMs * 0.001 * sampleRate))
    private val compressionFactor = 1.0 - (1.0 / ratio)

    private val envelopes = DoubleArray(channels)
    private val currentGainDb = DoubleArray(channels)

    fun process(input: FloatArray, count: Int, output: FloatArray) {
        for (i in 0 until count step channels) {
            for (ch in 0 until channels) {
                val sampleIdx = i + ch
                val sample = abs(input[sampleIdx].toDouble())

                if (sample > envelopes[ch]) {
                    envelopes[ch] += (sample - envelopes[ch]) * attackCoeff
                } else {
                    envelopes[ch] += (sample - envelopes[ch]) * releaseCoeff
                }

                var targetGainDb = 0.0
                if (envelopes[ch] > thresholdLinear) {
                    val envelopeDb = 20.0 * log10(envelopes[ch])
                    val overshootDb = envelopeDb - thresholdDb
                    targetGainDb = -overshootDb * compressionFactor
                }

                currentGainDb[ch] += (targetGainDb - currentGainDb[ch]) * releaseCoeff

                val gainLinear = 10.0.pow(currentGainDb[ch] / 20.0)
                output[sampleIdx] = (input[sampleIdx] * gainLinear).toFloat()
            }
        }
    }
}


class GainProcessor(
    private val sampleRate: Int,
    private val channels: Int,
    gainDb: Double,
    limiterCeilingDbtp: Double? = null,
    bitDepth: Int = 16
) {
    private var pcm = ShortArray(0)


    val pcmBuffer: ShortArray
        get() = pcm

    private val gain = 10.0.pow(gainDb / 20.0).toFloat()


    private val compressor: DynamicsCompressor? =
        if (gainDb > 3.0) DynamicsCompressor(channels, sampleRate) else null

    private val limiter: PeakLimiter? =
        if (limiterCeilingDbtp != null) PeakLimiter(sampleRate, channels, limiterCeilingDbtp) else null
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


    val pcmBytes: ByteArray
        get() = quantizer.bytes


    fun process(samples: FloatArray, count: Int): Int {
        ensureCapacity(count)
        val currentLimiter = limiter
        val valid: Int

        var workingArray = samples


        if (compressor != null) {
            compressor.process(samples, count, compressed)
            workingArray = compressed
        }


        if (currentLimiter == null) {
            for (i in 0 until count) limited[i] = workingArray[i] * gain
            valid = count
        } else {
            for (i in 0 until count) boosted[i] = workingArray[i] * gain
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
        channels = channels
    )
}

data class NormalizeOutput(
    val before: AudioMetrics,
    val processed: ProcessedAudio,
    val plan: GainPlan,
    val targetLufs: Int?
)


sealed interface ProcessingState {

    data class Running(val progress: Float?) : ProcessingState

    data class Failed(val reason: ProcessFailure) : ProcessingState
}
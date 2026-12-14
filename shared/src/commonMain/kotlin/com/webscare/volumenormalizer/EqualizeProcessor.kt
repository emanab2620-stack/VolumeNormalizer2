package com.webscare.volumenormalizer

import com.webscare.volumenormalizer.ui.components.PcmQuantizer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

data class EqualizeDspParams(
    val gains: List<Double> // 5 bands: 60Hz, 230Hz, 910Hz, 4000Hz, 14000Hz
)

/** The screen offers -12..+12 dB per band, so the filter must accept the same range. */
private const val MAX_BAND_GAIN_DB = 12.0

/**
 * Biquad peaking EQ filter
 * - Gain limited to the screen's +-12 dB range (it used to be +-10, so +-12 on screen was cut)
 * - Q factor 1.4 (musical standard)
 * - NaN/Infinity safety checks
 */
class BiquadPeakingEQ(
    private val sampleRate: Int,
    private val freq: Double,
    private val q: Double,
    gainDb: Double
) {
    private val b0: Double
    private val b1: Double
    private val b2: Double
    private val a1: Double
    private val a2: Double

    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    init {
        val safeGain = gainDb.coerceIn(-MAX_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
        val a = 10.0.pow(safeGain / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val alpha = sin(w0) / (2.0 * q)

        val b0Raw = 1.0 + alpha * a
        val b1Raw = -2.0 * cos(w0)
        val b2Raw = 1.0 - alpha * a
        val a0Raw = 1.0 + alpha / a
        val a1Raw = -2.0 * cos(w0)
        val a2Raw = 1.0 - alpha / a

        val invA0 = 1.0 / a0Raw
        this.b0 = b0Raw * invA0
        this.b1 = b1Raw * invA0
        this.b2 = b2Raw * invA0
        this.a1 = a1Raw * invA0
        this.a2 = a2Raw * invA0
    }

    fun process(input: Double): Double {
        val y = b0 * input + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1
        x1 = input
        y2 = y1
        y1 = y

        // NaN or Infinity becomes silence
        return if (y.isNaN() || y.isInfinite()) 0.0 else y
    }

    fun reset() {
        x1 = 0.0; x2 = 0.0; y1 = 0.0; y2 = 0.0
    }
}

class EqualizeProcessor(
    private val sampleRate: Int,
    private val channels: Int,
    private val params: EqualizeDspParams,
    bitDepth: Int = 16
) {
    private val frequencies = listOf(60.0, 230.0, 910.0, 4000.0, 14000.0)
    private val qFactor = 1.4 // Musical standard, stable for all frequencies

    private val filters = List(channels) {
        List(5) { band ->
            BiquadPeakingEQ(sampleRate, frequencies[band], qFactor, params.gains[band])
        }
    }

    private var pcm = ShortArray(0)
    private var shaped = FloatArray(0)
    private var meterInput = FloatArray(0)
    private val quantizer = PcmQuantizer(bitDepth)

    private val loudnessMeter = LoudnessMeter(sampleRate, channels)
    private val peakMeter = PeakMeter(channels)
    var clippedSamples = 0L
        private set

    val pcmBuffer: ShortArray get() = pcm

    val bytesPerSample: Int
        get() = quantizer.bytesPerSample

    /** Little-endian PCM bytes (16 or 24 bit) of the last [process] call. Use this for 24-bit. */
    val pcmBytes: ByteArray
        get() = quantizer.bytes

    fun process(samples: FloatArray, count: Int): Int {
        ensureCapacity(count)
        var validCount = 0

        for (i in 0 until count step channels) {
            for (ch in 0 until channels) {
                val sampleIdx = i + ch
                var value = samples[sampleIdx].toDouble()

                // The five bands run one after another
                for (band in 0 until 5) {
                    value = filters[ch][band].process(value)
                }

                if (value.isNaN() || value.isInfinite()) {
                    value = 0.0
                }

                // Hard stop just below full scale, and count how often it was needed
                val clamped = value.coerceIn(-0.99, 0.99)
                if (value > 0.99 || value < -0.99) clippedSamples++

                pcm[validCount] = (clamped * 32767.0).toInt().toShort()
                shaped[validCount] = clamped.toFloat()
                validCount++
            }
        }

        // The meters read exactly what is written, at the chosen bit depth.
        quantizer.convert(shaped, validCount, meterInput)
        loudnessMeter.process(meterInput, validCount)
        peakMeter.process(meterInput, validCount)

        return validCount
    }

    private fun ensureCapacity(count: Int) {
        if (pcm.size < count) {
            pcm = ShortArray(count)
            shaped = FloatArray(count)
            meterInput = FloatArray(count)
            quantizer.ensureCapacity(count)
        }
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
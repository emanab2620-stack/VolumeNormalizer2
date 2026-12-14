package com.webscare.volumenormalizer.ui.components

import kotlin.math.roundToInt

/**
 * Turns float audio (-1..1) into little-endian PCM bytes, 16-bit or 24-bit.
 *
 * Gain, Balance (and Equalize) processors all use this one class, so the rounding, the clipping
 * count and the meter values are identical everywhere. The meters read exactly what is written.
 */
class PcmQuantizer(val bitDepth: Int) {

    init {
        require(bitDepth == 16 || bitDepth == 24) { "Only 16 and 24 bit are supported" }
    }

    val bytesPerSample: Int = bitDepth / 8

    private val scale: Float = if (bitDepth == 24) 8_388_608f else 32_768f
    private val maxValue: Int = scale.toInt() - 1
    private val minValue: Int = -scale.toInt()

    /** Values that were too loud for the chosen bit depth and had to be cut. */
    var clippedSamples = 0L
        private set

    /** The PCM bytes of the last [convert] call. Only the first `valid * bytesPerSample` count. */
    var bytes = ByteArray(0)
        private set

    fun ensureCapacity(values: Int) {
        val needed = values * bytesPerSample
        if (bytes.size < needed) bytes = ByteArray(needed)
    }

    /**
     * Converts [valid] values of [input]. The PCM goes to [bytes]; what a listener would hear
     * (as a float again) goes to [meterOut], so the meters measure the real result.
     */
    fun convert(input: FloatArray, valid: Int, meterOut: FloatArray) {
        var pos = 0
        for (i in 0 until valid) {
            val rounded = (input[i] * scale).roundToInt()
            val clamped = rounded.coerceIn(minValue, maxValue)
            if (clamped != rounded) clippedSamples++
            bytes[pos++] = (clamped and 0xFF).toByte()
            bytes[pos++] = ((clamped shr 8) and 0xFF).toByte()
            if (bytesPerSample == 3) bytes[pos++] = ((clamped shr 16) and 0xFF).toByte()
            meterOut[i] = clamped / scale
        }
    }
}

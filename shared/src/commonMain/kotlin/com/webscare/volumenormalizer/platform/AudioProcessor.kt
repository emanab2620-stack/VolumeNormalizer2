
package com.webscare.volumenormalizer.platform

import androidx.compose.runtime.Composable
import com.webscare.volumenormalizer.AudioMetrics
import com.webscare.volumenormalizer.BalanceDspParams
import com.webscare.volumenormalizer.EqualizeDspParams

/**
 * [bitDepth] is what the file really contains (16 or 24).
 */
data class ProcessedAudio(
    val filePath: String,
    val metrics: AudioMetrics,
    val appliedGainDb: Double,
    val clippedSamples: Long,
    val maxLimiterReductionDb: Double,
    val bitDepth: Int = 16
)

enum class ProcessFailure {
    Unsupported,
    Unreadable,
    CannotWrite,
    NotEnoughSpace
}

sealed interface ProcessResult {
    data class Success(val audio: ProcessedAudio) : ProcessResult
    data class Failure(val reason: ProcessFailure) : ProcessResult
}

interface AudioProcessor {

    suspend fun applyGain(
        sourceUri: String,
        gainDb: Double,
        limiterCeilingDbtp: Double?,
        onProgress: (Float) -> Unit
    ): ProcessResult

    suspend fun applyBalance(
        sourceUri: String,
        params: BalanceDspParams,
        onProgress: (Float) -> Unit
    ): ProcessResult

    suspend fun applyEqualize(
        sourceUri: String,
        params: EqualizeDspParams,
        onProgress: (Float) -> Unit
    ): ProcessResult

    /**
     * Tools always write a 24-bit WAV so nothing is lost; the Save screen picks what is exported.
     * Returns the path of a WAV at [targetBitDepth].
     */
    suspend fun convertBitDepth(
        sourcePath: String,
        targetBitDepth: Int
    ): String? = sourcePath

    /**
     * Encodes a processed WAV into MP3 or M4A.
     * [format] must be "mp3" or "m4a".
     * Returns the encoded file path, or null if encoding fails.
     * Platforms that do not implement encoding keep the default null result.
     */
    suspend fun encodeAudio(
        sourcePath: String,
        format: String,
        bitrateKbps: Int
    ): String? = null

    fun freeSpaceBytes(): Long

    fun clearTemporaryFiles()
}

@Composable
expect fun rememberAudioProcessor(): AudioProcessor

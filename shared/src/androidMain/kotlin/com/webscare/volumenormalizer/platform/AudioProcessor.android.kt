
package com.webscare.volumenormalizer.platform

import android.content.Context
import android.util.Log
import androidx.core.net.toUri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.arthenica.ffmpegkit.FFmpegKit
import com.webscare.volumenormalizer.AudioMetrics
import com.webscare.volumenormalizer.BalanceDspParams
import com.webscare.volumenormalizer.BalanceProcessor
import com.webscare.volumenormalizer.EqualizeDspParams
import com.webscare.volumenormalizer.EqualizeProcessor
import com.webscare.volumenormalizer.GainProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random

private const val TEMP_FOLDER = "processed"
private const val WAV_HEADER_SIZE = 44
private const val MAX_WAV_DATA_BYTES = 4_000_000_000L
private const val TAG = "AudioProcessor"

private const val WORKING_BIT_DEPTH = 24

private class PcmStage(
    val bytesPerSample: Int,
    val process: (FloatArray, Int) -> Int,
    val flush: () -> Int,
    val pcmBytes: () -> ByteArray,
    val metrics: () -> AudioMetrics,
    val clippedSamples: () -> Long,
    val maxLimiterReductionDb: () -> Double
)

private fun gainStage(
    sampleRate: Int,
    channels: Int,
    gainDb: Double,
    limiterCeilingDbtp: Double?,
    bitDepth: Int
): PcmStage {
    val p = GainProcessor(sampleRate, channels, gainDb, limiterCeilingDbtp, bitDepth)
    return PcmStage(
        bytesPerSample = p.bytesPerSample,
        process = p::process,
        flush = p::flush,
        pcmBytes = { p.pcmBytes },
        metrics = p::metrics,
        clippedSamples = { p.clippedSamples },
        maxLimiterReductionDb = p::maxLimiterReductionDb
    )
}

private fun balanceStage(
    sampleRate: Int,
    channels: Int,
    params: BalanceDspParams,
    bitDepth: Int
): PcmStage {
    val p = BalanceProcessor(sampleRate, channels, params, bitDepth)
    return PcmStage(
        bytesPerSample = p.bytesPerSample,
        process = p::process,
        flush = p::flush,
        pcmBytes = { p.pcmBytes },
        metrics = p::metrics,
        clippedSamples = { p.clippedSamples },
        maxLimiterReductionDb = p::maxLimiterReductionDb
    )
}

private fun equalizeStage(
    sampleRate: Int,
    channels: Int,
    params: EqualizeDspParams,
    bitDepth: Int
): PcmStage {
    val p = EqualizeProcessor(sampleRate, channels, params, bitDepth)
    return PcmStage(
        bytesPerSample = p.bytesPerSample,
        process = p::process,
        flush = { 0 },
        pcmBytes = { p.pcmBytes },
        metrics = p::metrics,
        clippedSamples = { p.clippedSamples },
        maxLimiterReductionDb = { 0.0 }
    )
}

private class WavSink(
    private val file: File,
    private val bitDepth: Int,
    private val appliedGainDb: Double,
    private val createStage: (sampleRate: Int, channels: Int) -> PcmStage
) : PcmSink {

    private var stage: PcmStage? = null
    private var output: RandomAccessFile? = null
    private var sampleRate = 0
    private var channels = 0
    private var dataBytes = 0L

    var writeFailed = false
        private set

    override fun onFormat(sampleRate: Int, channels: Int) {
        this.sampleRate = sampleRate
        this.channels = channels
        stage = createStage(sampleRate, channels)

        try {
            val raf = RandomAccessFile(file, "rw")
            output = raf
            raf.setLength(0)
            raf.write(ByteArray(WAV_HEADER_SIZE))
        } catch (e: IOException) {
            writeFailed = true
            throw e
        }
    }

    override fun onSamples(interleaved: FloatArray, count: Int) {
        val current = stage ?: return
        val valid = current.process(interleaved, count)
        writePcm(current, valid)
    }

    private fun writePcm(current: PcmStage, valueCount: Int) {
        if (valueCount <= 0) return
        val raf = output ?: return

        val byteCount = valueCount * current.bytesPerSample

        if (dataBytes + byteCount > MAX_WAV_DATA_BYTES) {
            writeFailed = true
            throw IOException("The WAV file would be too large")
        }

        try {
            raf.write(current.pcmBytes(), 0, byteCount)
        } catch (e: IOException) {
            writeFailed = true
            throw e
        }

        dataBytes += byteCount
    }

    fun finish(): ProcessedAudio? {
        val current = stage ?: return null
        val raf = output ?: return null

        val tail = current.flush()
        writePcm(current, tail)

        if (dataBytes == 0L) return null

        val bytesPerSample = bitDepth / 8
        val header = ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt((36 + dataBytes).toInt())
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1.toShort())
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(sampleRate * channels * bytesPerSample)
        header.putShort((channels * bytesPerSample).toShort())
        header.putShort(bitDepth.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataBytes.toInt())

        raf.seek(0)
        raf.write(header.array())

        return ProcessedAudio(
            filePath = file.absolutePath,
            metrics = current.metrics(),
            appliedGainDb = appliedGainDb,
            clippedSamples = current.clippedSamples(),
            maxLimiterReductionDb = current.maxLimiterReductionDb(),
            bitDepth = bitDepth
        )
    }

    fun close() {
        try {
            output?.close()
        } catch (ignored: IOException) {
        }
    }
}

private class AndroidAudioProcessor(
    private val context: Context,
    private val decoder: AudioDecoder
) : AudioProcessor {

    private val folder: File
        get() = File(context.cacheDir, TEMP_FOLDER)

    private fun getResolvedInputPath(sourceUri: String): String {
        val cleanPath = sourceUri.removePrefix("file://")
        val sourceFile = File(cleanPath)
        val extension = sourceFile.extension.lowercase()

        val inputPath = if (sourceFile.exists()) {
            sourceFile.absolutePath
        } else {
            val tempInput = File(folder, "input_${System.currentTimeMillis()}.$extension")

            try {
                val uri = sourceUri.toUri()
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempInput.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            tempInput.absolutePath
        }

        if (extension == "wav" || extension == "wave") {
            Log.d(TAG, "WAV file detected, using directly: $inputPath")
            return inputPath
        }

        val decodedWav = File(folder, "decoded_${System.currentTimeMillis()}.wav")

        val convertCommand =
            "-y -i \"$inputPath\" -c:a pcm_s16le -ar 48000 -ac 2 \"${decodedWav.absolutePath}\""

        Log.d(TAG, "Executing Conversion Command: $convertCommand")

        val session = FFmpegKit.execute(convertCommand)

        if (session.returnCode.isValueSuccess &&
            decodedWav.exists() &&
            decodedWav.length() > 0
        ) {
            Log.d(TAG, "Successfully converted to 48000Hz stereo WAV: ${decodedWav.absolutePath}")
            return decodedWav.absolutePath
        }

        Log.w(TAG, "FFmpeg conversion failed, falling back to original: $inputPath")
        return inputPath
    }

    private suspend fun runToWav(
        sourceUri: String,
        filePrefix: String,
        bitDepth: Int,
        appliedGainDb: Double,
        onProgress: (Float) -> Unit,
        createStage: (sampleRate: Int, channels: Int) -> PcmStage
    ): ProcessResult {

        val dir = folder
        dir.mkdirs()

        val resolvedPath = getResolvedInputPath(sourceUri)
        onProgress(0.4f)

        val outputFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.wav")
        val sink = WavSink(outputFile, bitDepth, appliedGainDb, createStage)

        var finished = false

        try {
            val outcome = decoder.decode(resolvedPath, sink, onProgress)

            if (outcome != DecodeOutcome.Success) {
                val reason = when {
                    sink.writeFailed -> ProcessFailure.CannotWrite
                    outcome == DecodeOutcome.Unsupported -> ProcessFailure.Unsupported
                    else -> ProcessFailure.Unreadable
                }

                return ProcessResult.Failure(reason)
            }

            val processed = sink.finish()
                ?: return ProcessResult.Failure(ProcessFailure.Unreadable)

            finished = true
            onProgress(1.0f)

            return ProcessResult.Success(processed)

        } catch (e: IOException) {
            return ProcessResult.Failure(ProcessFailure.CannotWrite)
        } finally {
            sink.close()

            if (!finished) {
                outputFile.delete()
            }
        }
    }

    override suspend fun applyGain(
        sourceUri: String,
        gainDb: Double,
        limiterCeilingDbtp: Double?,
        onProgress: (Float) -> Unit
    ): ProcessResult {

        val bitDepth = WORKING_BIT_DEPTH

        return withContext(Dispatchers.IO) {
            runToWav(
                sourceUri,
                "processed",
                bitDepth,
                gainDb,
                onProgress
            ) { sampleRate, channels ->
                gainStage(
                    sampleRate,
                    channels,
                    gainDb,
                    limiterCeilingDbtp,
                    bitDepth
                )
            }
        }
    }

    override suspend fun applyBalance(
        sourceUri: String,
        params: BalanceDspParams,
        onProgress: (Float) -> Unit
    ): ProcessResult {

        val bitDepth = WORKING_BIT_DEPTH

        return withContext(Dispatchers.IO) {
            runToWav(
                sourceUri,
                "balanced",
                bitDepth,
                params.makeupGainDb,
                onProgress
            ) { sampleRate, channels ->
                balanceStage(sampleRate, channels, params, bitDepth)
            }
        }
    }

    override suspend fun applyEqualize(
        sourceUri: String,
        params: EqualizeDspParams,
        onProgress: (Float) -> Unit
    ): ProcessResult {

        val bitDepth = WORKING_BIT_DEPTH

        return withContext(Dispatchers.IO) {
            runToWav(
                sourceUri,
                "equalized",
                bitDepth,
                0.0,
                onProgress
            ) { sampleRate, channels ->
                equalizeStage(sampleRate, channels, params, bitDepth)
            }
        }
    }

    override suspend fun convertBitDepth(
        sourcePath: String,
        targetBitDepth: Int
    ): String? = withContext(Dispatchers.IO) {
        convertWav(File(sourcePath), targetBitDepth)
    }

    override suspend fun encodeAudio(
        sourcePath: String,
        format: String,
        bitrateKbps: Int
    ): String? = withContext(Dispatchers.IO) {

        val outputFormat = format.lowercase()

        if (outputFormat != "mp3" && outputFormat != "m4a") {
            return@withContext null
        }

        val source = File(sourcePath)

        if (!source.exists() || source.length() <= 0L) {
            return@withContext null
        }

        folder.mkdirs()

        val bitrate = bitrateKbps.coerceIn(64, 320)

        val outputFile = File(
            folder,
            "export_${System.currentTimeMillis()}.$outputFormat"
        )

        val command = when (outputFormat) {
            "mp3" ->
                "-y -i \"${source.absolutePath}\" -vn -c:a libmp3lame -b:a ${bitrate}k \"${outputFile.absolutePath}\""

            "m4a" ->
                "-y -i \"${source.absolutePath}\" -vn -c:a aac -b:a ${bitrate}k -movflags +faststart \"${outputFile.absolutePath}\""

            else -> return@withContext null
        }

        try {
            Log.d(TAG, "Encoding audio: $command")

            val session = FFmpegKit.execute(command)

            if (session.returnCode.isValueSuccess &&
                outputFile.exists() &&
                outputFile.length() > 0L
            ) {
                Log.d(TAG, "Audio encoding successful: ${outputFile.absolutePath}")
                outputFile.absolutePath
            } else {
                Log.e(TAG, "Audio encoding failed: ${session.failStackTrace}")
                outputFile.delete()
                null
            }

        } catch (e: Exception) {
            Log.e(TAG, "Audio encoding error", e)
            outputFile.delete()
            null
        }
    }

    private fun convertWav(source: File, targetBitDepth: Int): String? {
        if (targetBitDepth != 16 && targetBitDepth != 24) return null

        val dir = folder
        dir.mkdirs()

        val output = File(
            dir,
            "export${targetBitDepth}_${System.currentTimeMillis()}.wav"
        )

        return try {
            RandomAccessFile(source, "r").use { input ->

                val head = ByteArray(WAV_HEADER_SIZE)
                input.readFully(head)

                val info = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN)

                val channels = info.getShort(22).toInt()
                val sampleRate = info.getInt(24)
                val sourceBits = info.getShort(34).toInt()
                val dataBytes = info.getInt(40).toLong() and 0xFFFFFFFFL

                if (sourceBits == targetBitDepth) {
                    return source.absolutePath
                }

                if (sourceBits != 24 || targetBitDepth != 16) {
                    return null
                }

                RandomAccessFile(output, "rw").use { out ->

                    out.setLength(0)
                    out.write(ByteArray(WAV_HEADER_SIZE))

                    val inBytes = ByteArray(3 * 16_384)
                    val outBytes = ByteArray(2 * 16_384)

                    var remaining = dataBytes
                    var written = 0L

                    while (remaining > 0) {

                        val toRead = minOf(
                            remaining,
                            inBytes.size.toLong()
                        ).toInt()

                        input.readFully(inBytes, 0, toRead)

                        val samples = toRead / 3

                        for (i in 0 until samples) {

                            val value =
                                (inBytes[3 * i].toInt() and 0xFF) or
                                        ((inBytes[3 * i + 1].toInt() and 0xFF) shl 8) or
                                        (inBytes[3 * i + 2].toInt() shl 16)

                            val dither =
                                ((Random.nextFloat() - Random.nextFloat()) * 256f).toInt()

                            val q = ((value + dither + 128) shr 8)
                                .coerceIn(-32768, 32767)

                            outBytes[2 * i] = (q and 0xFF).toByte()
                            outBytes[2 * i + 1] = ((q shr 8) and 0xFF).toByte()
                        }

                        out.write(outBytes, 0, samples * 2)

                        written += samples * 2L
                        remaining -= toRead
                    }

                    val header = ByteBuffer.allocate(WAV_HEADER_SIZE)
                        .order(ByteOrder.LITTLE_ENDIAN)

                    header.put("RIFF".toByteArray(Charsets.US_ASCII))
                    header.putInt((36 + written).toInt())
                    header.put("WAVE".toByteArray(Charsets.US_ASCII))
                    header.put("fmt ".toByteArray(Charsets.US_ASCII))
                    header.putInt(16)
                    header.putShort(1.toShort())
                    header.putShort(channels.toShort())
                    header.putInt(sampleRate)
                    header.putInt(sampleRate * channels * 2)
                    header.putShort((channels * 2).toShort())
                    header.putShort(16.toShort())
                    header.put("data".toByteArray(Charsets.US_ASCII))
                    header.putInt(written.toInt())

                    out.seek(0)
                    out.write(header.array())
                }
            }

            output.absolutePath

        } catch (e: IOException) {
            output.delete()
            null
        }
    }

    override fun freeSpaceBytes(): Long = context.cacheDir.usableSpace

    override fun clearTemporaryFiles() {
        folder.listFiles()?.forEach { it.delete() }
    }
}

@Composable
actual fun rememberAudioProcessor(): AudioProcessor {
    val appContext = LocalContext.current.applicationContext
    val decoder = rememberAudioDecoder()

    return remember(appContext, decoder) {
        AndroidAudioProcessor(appContext, decoder)
    }
}


package com.webscare.volumenormalizer.platform

import androidx.compose.runtime.Composable

data class SaveFolder(
    val uri: String,
    val label: String
)

interface FolderPicker {
    fun launch()
}

@Composable
expect fun rememberFolderPicker(
    onPicked: (SaveFolder?) -> Unit
): FolderPicker

enum class ExportFailure {
    NeedsFolder,
    SourceMissing,
    CannotWrite
}

enum class ExportFormat(
    val extension: String,
    val mimeType: String
) {
    MP3("mp3", "audio/mpeg"),
    WAV("wav", "audio/wav"),
    M4A("m4a", "audio/mp4")
}

enum class ExportBitrate(val kbps: Int) {
    K128(128),
    K192(192),
    K256(256),
    K320(320);

    companion object {
        fun fromKbps(kbps: Int): ExportBitrate {
            return entries.firstOrNull { it.kbps == kbps } ?: K192
        }
    }
}

enum class ExportBitDepth(val bits: Int) {
    BIT_16(16),
    BIT_24(24);

    companion object {
        fun fromBits(bits: Int): ExportBitDepth {
            return entries.firstOrNull { it.bits == bits } ?: BIT_16
        }
    }
}

sealed interface SaveLocationExportResult {

    data class Saved(
        val where: String,
        val uri: String? = null
    ) : SaveLocationExportResult

    data class Failed(
        val reason: ExportFailure
    ) : SaveLocationExportResult
}

interface FileExporter {

    suspend fun export(
        sourcePath: String,
        displayName: String,
        folder: SaveFolder?
    ): SaveLocationExportResult

    suspend fun export(
        sourcePath: String,
        displayName: String,
        folder: SaveFolder?,
        format: ExportFormat,
        bitrate: ExportBitrate
    ): SaveLocationExportResult {
        return export(
            sourcePath = sourcePath,
            displayName = displayName,
            folder = folder
        )
    }

    suspend fun export(
        sourcePath: String,
        displayName: String,
        folder: SaveFolder?,
        format: ExportFormat,
        bitrate: ExportBitrate,
        bitDepth: ExportBitDepth
    ): SaveLocationExportResult {
        return export(
            sourcePath = sourcePath,
            displayName = displayName,
            folder = folder,
            format = format,
            bitrate = bitrate
        )
    }
}

@Composable
expect fun rememberFileExporter(): FileExporter

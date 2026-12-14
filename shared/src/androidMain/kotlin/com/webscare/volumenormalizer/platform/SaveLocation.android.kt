
@file:Suppress("SpellCheckingInspection")

package com.webscare.volumenormalizer.platform

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val DEFAULT_FOLDER_NAME = "Volume Normalizer"

@Composable
actual fun rememberFolderPicker(
    onPicked: (SaveFolder?) -> Unit
): FolderPicker {
    val context = LocalContext.current
    val latestOnPicked by rememberUpdatedState(onPicked)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri == null) {
            latestOnPicked(null)
        } else {
            val flags =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION

            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    flags
                )
            }

            latestOnPicked(
                SaveFolder(
                    uri = uri.toString(),
                    label = folderLabel(uri)
                )
            )
        }
    }

    return remember(launcher) {
        object : FolderPicker {
            override fun launch() {
                launcher.launch(null)
            }
        }
    }
}

@Composable
actual fun rememberFileExporter(): FileExporter {
    val appContext = LocalContext.current.applicationContext

    return remember(appContext) {
        AndroidFileExporter(appContext)
    }
}

private fun folderLabel(treeUri: Uri): String {
    val id = runCatching {
        DocumentsContract.getTreeDocumentId(treeUri)
    }.getOrNull().orEmpty()

    val path = id.substringAfter(':', "").trim('/')

    return if (path.isEmpty()) {
        "Device storage"
    } else {
        path.replace("/", " / ")
    }
}

private class AndroidFileExporter(
    private val context: Context
) : FileExporter {

    override suspend fun export(
        sourcePath: String,
        displayName: String,
        folder: SaveFolder?
    ): SaveLocationExportResult {
        return export(
            sourcePath = sourcePath,
            displayName = displayName,
            folder = folder,
            format = ExportFormat.WAV,
            bitrate = ExportBitrate.K192,
            bitDepth = ExportBitDepth.BIT_16
        )
    }

    override suspend fun export(
        sourcePath: String,
        displayName: String,
        folder: SaveFolder?,
        format: ExportFormat,
        bitrate: ExportBitrate
    ): SaveLocationExportResult {
        return export(
            sourcePath = sourcePath,
            displayName = displayName,
            folder = folder,
            format = format,
            bitrate = bitrate,
            bitDepth = ExportBitDepth.BIT_16
        )
    }

    override suspend fun export(
        sourcePath: String,
        displayName: String,
        folder: SaveFolder?,
        format: ExportFormat,
        bitrate: ExportBitrate,
        bitDepth: ExportBitDepth
    ): SaveLocationExportResult = withContext(Dispatchers.IO) {

        val source = resolveSourceFile(sourcePath)

        if (!source.exists() || !source.isFile || source.length() <= 0L) {
            return@withContext SaveLocationExportResult.Failed(
                ExportFailure.SourceMissing
            )
        }

        val baseName = cleanDisplayName(displayName)
        val finalName = "$baseName.${format.extension}"

        var convertedFile: File? = null

        try {
            val converted = File.createTempFile(
                "volume_normalizer_",
                ".${format.extension}",
                context.cacheDir
            )

            convertedFile = converted

            val command = buildConversionCommand(
                source = source,
                output = converted,
                format = format,
                bitrate = bitrate,
                bitDepth = bitDepth
            )

            val session = FFmpegKit.execute(command)

            if (!ReturnCode.isSuccess(session.returnCode) ||
                !converted.exists() ||
                converted.length() <= 0L
            ) {
                return@withContext SaveLocationExportResult.Failed(
                    ExportFailure.CannotWrite
                )
            }

            if (folder != null) {
                saveIntoFolder(
                    source = converted,
                    name = finalName,
                    folder = folder,
                    mimeType = format.mimeType
                )
            } else {
                saveIntoMusic(
                    source = converted,
                    name = finalName,
                    mimeType = format.mimeType
                )
            }
        } catch (exception: Exception) {
            SaveLocationExportResult.Failed(
                ExportFailure.CannotWrite
            )
        } finally {
            convertedFile?.delete()
        }
    }

    private fun buildConversionCommand(
        source: File,
        output: File,
        format: ExportFormat,
        bitrate: ExportBitrate,
        bitDepth: ExportBitDepth
    ): String {
        val inputPath = quotePath(source.absolutePath)
        val outputPath = quotePath(output.absolutePath)

        return when (format) {
            ExportFormat.WAV -> {
                val codec = when (bitDepth) {
                    ExportBitDepth.BIT_16 -> "pcm_s16le"
                    ExportBitDepth.BIT_24 -> "pcm_s24le"
                }

                "-y -i $inputPath " +
                        "-map 0:a:0 -vn " +
                        "-c:a $codec " +
                        "-ar 44100 " +
                        "-f wav " +
                        outputPath
            }

            ExportFormat.MP3 -> {
                "-y -i $inputPath " +
                        "-map 0:a:0 -vn " +
                        "-c:a libmp3lame " +
                        "-b:a ${bitrate.kbps}k " +
                        "-ar 44100 " +
                        "-f mp3 " +
                        outputPath
            }

            ExportFormat.M4A -> {
                "-y -i $inputPath " +
                        "-map 0:a:0 -vn " +
                        "-c:a aac " +
                        "-b:a ${bitrate.kbps}k " +
                        "-ar 44100 " +
                        "-f ipod " +
                        outputPath
            }
        }
    }

    private fun resolveSourceFile(sourcePath: String): File {
        val path = if (sourcePath.startsWith("file://")) {
            Uri.parse(sourcePath).path ?: sourcePath
        } else {
            sourcePath
        }

        return File(path)
    }

    private fun cleanDisplayName(displayName: String): String {
        val cleaned = displayName
            .trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(
                Regex("""\.(wav|mp3|m4a)$""", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()

        return cleaned.ifBlank { "Audio" }
    }

    private fun quotePath(path: String): String {
        return "\"" + path
            .replace("\\", "\\\\")
            .replace("\"", "\\\"") + "\""
    }

    private fun saveIntoFolder(
        source: File,
        name: String,
        folder: SaveFolder,
        mimeType: String
    ): SaveLocationExportResult {
        val resolver = context.contentResolver
        val tree = folder.uri.toUri()

        val parent = DocumentsContract.buildDocumentUriUsingTree(
            tree,
            DocumentsContract.getTreeDocumentId(tree)
        )

        val target = DocumentsContract.createDocument(
            resolver,
            parent,
            mimeType,
            name
        ) ?: return SaveLocationExportResult.Failed(
            ExportFailure.CannotWrite
        )

        try {
            val output = resolver.openOutputStream(target)
                ?: throw IllegalStateException("Cannot open output stream")

            output.use { stream ->
                source.inputStream().use { input ->
                    input.copyTo(stream)
                }
            }

            return SaveLocationExportResult.Saved(
                where = folder.label,
                uri = target.toString()
            )
        } catch (exception: Exception) {
            runCatching {
                DocumentsContract.deleteDocument(resolver, target)
            }

            throw exception
        }
    }

    private fun saveIntoMusic(
        source: File,
        name: String,
        mimeType: String
    ): SaveLocationExportResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return SaveLocationExportResult.Failed(
                ExportFailure.NeedsFolder
            )
        }

        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name)
            put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
            put(
                MediaStore.Audio.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_MUSIC}/$DEFAULT_FOLDER_NAME"
            )
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return SaveLocationExportResult.Failed(
            ExportFailure.CannotWrite
        )

        try {
            val output = resolver.openOutputStream(uri)
                ?: throw IllegalStateException("Cannot open output stream")

            output.use { stream ->
                source.inputStream().use { input ->
                    input.copyTo(stream)
                }
            }

            val completedValues = ContentValues().apply {
                put(MediaStore.Audio.Media.IS_PENDING, 0)
            }

            val updated = resolver.update(
                uri,
                completedValues,
                null,
                null
            )

            if (updated <= 0) {
                throw IllegalStateException("Cannot finish saving audio")
            }

            return SaveLocationExportResult.Saved(
                where = "Music/$DEFAULT_FOLDER_NAME",
                uri = uri.toString()
            )
        } catch (exception: Exception) {
            runCatching {
                resolver.delete(uri, null, null)
            }

            throw exception
        }
    }
}

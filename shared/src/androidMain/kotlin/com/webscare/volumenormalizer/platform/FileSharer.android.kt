package com.webscare.volumenormalizer.platform



import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri

@Composable
actual fun rememberFileSharer(): FileSharer {
    val context = LocalContext.current
    return remember(context) { AndroidFileSharer(context) }
}

private class AndroidFileSharer(private val context: Context) : FileSharer {

    override fun share(uri: String, displayName: String): Boolean {
        // Another app cannot open a plain file:// address (Android blocks it), only content://
        if (!uri.startsWith("content://")) return false

        val address = uri.toUri()

        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeTypeFor(displayName)
            putExtra(Intent.EXTRA_STREAM, address)
            putExtra(Intent.EXTRA_TITLE, displayName)
            // The receiving app may read this one file, only for now
            clipData = ClipData.newRawUri(displayName, address)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(send, displayName).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    private fun mimeTypeFor(name: String): String =
        when (name.substringAfterLast('.', "").lowercase()) {
            "wav", "wave" -> "audio/wav"
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "flac" -> "audio/flac"
            "ogg", "opus" -> "audio/ogg"
            else -> "audio/*"
        }
}
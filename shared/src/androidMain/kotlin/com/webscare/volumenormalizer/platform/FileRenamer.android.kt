package com.webscare.volumenormalizer.platform

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class AndroidFileRenamer(
    private val context: Context
) : FileRenamer {

    override suspend fun rename(uri: String, newName: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val target = Uri.parse(uri)
                val resolver = context.contentResolver

                if (DocumentsContract.isDocumentUri(context, target)) {
                    DocumentsContract.renameDocument(resolver, target, newName)?.toString()
                } else {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
                    }

                    val rows = resolver.update(target, values, null, null)
                    if (rows > 0) uri else null
                }
            } catch (e: Exception) {
                null
            }
        }

    override suspend fun delete(uri: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val target = Uri.parse(uri)
                val resolver = context.contentResolver

                if (DocumentsContract.isDocumentUri(context, target)) {
                    DocumentsContract.deleteDocument(resolver, target)
                } else {
                    resolver.delete(target, null, null) > 0
                }
            } catch (e: Exception) {
                false
            }
        }
}

@Composable
actual fun rememberFileRenamer(): FileRenamer {
    val context = LocalContext.current
    return remember(context) {
        AndroidFileRenamer(context.applicationContext)
    }
}
package com.webscare.volumenormalizer.platform



import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** Renaming saved files is not connected on iOS yet: it always reports "could not rename". */
@Composable
actual fun rememberFileRenamer(): FileRenamer = remember {
    object : FileRenamer {
        override suspend fun rename(uri: String, newName: String): String? = null
    }
}
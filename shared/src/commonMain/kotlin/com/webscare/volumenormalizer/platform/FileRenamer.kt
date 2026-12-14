package com.webscare.volumenormalizer.platform

import androidx.compose.runtime.Composable

interface FileRenamer {
    suspend fun rename(uri: String, newName: String): String?

    suspend fun delete(uri: String): Boolean = false
}

@Composable
expect fun rememberFileRenamer(): FileRenamer
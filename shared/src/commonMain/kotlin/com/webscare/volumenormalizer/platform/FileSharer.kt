package com.webscare.volumenormalizer.platform


import androidx.compose.runtime.Composable

/** Opens the system share sheet for one audio file (WhatsApp, Telegram, Bluetooth, Drive and so on). */
interface FileSharer {

    /**
     * [uri] is the file's address as the app knows it (on Android a content:// address).
     * Returns false when the file cannot be shared, so the caller can tell the user.
     */
    fun share(uri: String, displayName: String): Boolean
}

@Composable
expect fun rememberFileSharer(): FileSharer
package com.webscare.volumenormalizer.platform



import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

@Composable
actual fun rememberFileSharer(): FileSharer = remember { IosFileSharer() }

private class IosFileSharer : FileSharer {

    override fun share(uri: String, displayName: String): Boolean {
        val url = NSURL.URLWithString(uri) ?: NSURL.fileURLWithPath(uri)
        val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return false

        val sheet = UIActivityViewController(
            activityItems = listOf(url),
            applicationActivities = null
        )
        root.presentViewController(sheet, animated = true, completion = null)
        return true
    }
}
package com.webscare.volumenormalizer.platform


import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// Only needed if the project has an iOS target. Choosing a folder and saving into it are not
// implemented on iOS yet, so the picker reports "nothing picked" and exporting fails.

@Composable
actual fun rememberFolderPicker(onPicked: (SaveFolder?) -> Unit): FolderPicker =
    remember {
        object : FolderPicker {
            override fun launch() = onPicked(null)
        }
    }

@Composable
actual fun rememberFileExporter(): FileExporter =
    remember {
        object : FileExporter {
            override suspend fun export(
                sourcePath: String,
                displayName: String,
                folder: SaveFolder?
            ): ExportResult = ExportResult.Failed(ExportFailure.CannotWrite)
        }
    }
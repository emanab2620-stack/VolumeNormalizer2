package com.webscare.volumenormalizer.ui.importaudio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.AppBottomSheet
import com.webscare.volumenormalizer.ui.components.AppIcons
import com.webscare.volumenormalizer.ui.components.AppRow
import com.webscare.volumenormalizer.ui.components.FileRow

private const val IMPORT_TITLE = "Import audio"
private const val IMPORT_BROWSE = "Browse files"
private const val IMPORT_DOWNLOADS = "Downloads"
private const val IMPORT_RECENT = "Recent"
private const val IMPORT_RECENT_EMPTY = "Files you open show up here."

/** A file shown in the Recent list of the Import sheet. [meta] is the details line, e.g. "MP3 · 12.4 MB · 3:42". */
data class RecentImport(
    val id: String,
    val title: String,
    val meta: String
)

/**
 * Import audio of the final prototype. It is not a full screen any more: it is a bottom sheet
 * that opens over Home (title, two ways to pick a file, then the recent files).
 *
 *  - [onDismiss]      tap outside the sheet -> back to Home
 *  - [onBrowseFiles]  "Browse files" -> open the system file picker
 *  - [onDownloads]    "Downloads"    -> open the system file picker
 *  - [recent]         shown as the Recent list (the prototype shows three)
 *  - [onRecentClick]  open one of the recent files
 */
@Composable
fun ImportSheet(
    onDismiss: () -> Unit,
    onBrowseFiles: () -> Unit,
    onDownloads: () -> Unit,
    recent: List<RecentImport>,
    onRecentClick: (RecentImport) -> Unit,
    modifier: Modifier = Modifier
) {
    AppBottomSheet(
        title = IMPORT_TITLE,
        onDismiss = onDismiss,
        titleTopSpace = 8.dp,
        modifier = modifier
    ) {
        Column {
            SourceRow(icon = AppIcons.Folder, label = IMPORT_BROWSE, onClick = onBrowseFiles, showDivider = true)
            SourceRow(icon = AppIcons.Download, label = IMPORT_DOWNLOADS, onClick = onDownloads, showDivider = false)
        }

        Column(
            verticalArrangement = if (recent.isEmpty()) Arrangement.spacedBy(8.dp) else Arrangement.Top
        ) {
            Text(
                text = IMPORT_RECENT,
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = AppColors.Muted
            )

            if (recent.isEmpty()) {
                Text(
                    text = IMPORT_RECENT_EMPTY,
                    modifier = Modifier.padding(bottom = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppColors.Muted
                )
            } else {
                val shown = recent.take(3)
                shown.forEachIndexed { index, item ->
                    FileRow(
                        title = item.title,
                        meta = item.meta,
                        onClick = { onRecentClick(item) },
                        showDivider = index != shown.lastIndex
                    )
                }
            }
        }
    }
}

/** A row of the first group: 24dp Muted icon, 16dp gap, label. */
@Composable
private fun SourceRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    showDivider: Boolean
) {
    AppRow(onClick = onClick, showDivider = showDivider) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppColors.Muted,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = AppColors.Text
        )
    }
}
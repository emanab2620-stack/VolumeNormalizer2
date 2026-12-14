package com.webscare.volumenormalizer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.platform.RejectedAudio
import com.webscare.volumenormalizer.theme.AppColors

private const val PICK_TITLE = "Can\u2019t open this file"
private const val PICK_CHOOSE_ANOTHER = "Choose another file"
private const val PICK_CANCEL = "Cancel"
private const val PICK_FORMATS = "Choose an MP3, WAV, M4A, AAC or FLAC file."

/**
 * The prototype's "Can't open this file" sheet: it names the file, says why, and offers to
 * choose another one. Shows nothing when the list is empty.
 */
@Composable
fun PickProblemsDialog(
    rejected: List<RejectedAudio>,
    onDismiss: () -> Unit,
    // Optional so existing calls keep compiling; pass it to reopen the file picker.
    onChooseAnother: () -> Unit = onDismiss
) {
    if (rejected.isEmpty()) return

    val names = rejected.joinToString(separator = ", ") { "\u201C${it.displayName}\u201D" }
    val verb = if (rejected.size == 1) "isn\u2019t a format" else "aren\u2019t formats"
    val message = "$names $verb we can read, or it\u2019s damaged or copy-protected. $PICK_FORMATS"

    AppBottomSheet(
        title = PICK_TITLE,
        onDismiss = onDismiss
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Muted,
            // margin-top: -8px, so the text sits closer to the title
            modifier = Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val pull = 8.dp.roundToPx()
                layout(placeable.width, placeable.height - pull) {
                    placeable.place(0, -pull)
                }
            }
        )

        Column(
            modifier = Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlPrimaryButton(text = PICK_CHOOSE_ANOTHER, onClick = onChooseAnother)
            ControlGhostButton(text = PICK_CANCEL, onClick = onDismiss)
        }
    }
}
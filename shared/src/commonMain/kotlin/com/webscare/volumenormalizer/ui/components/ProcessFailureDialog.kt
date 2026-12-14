package com.webscare.volumenormalizer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.webscare.volumenormalizer.platform.ProcessFailure
import org.jetbrains.compose.resources.stringResource
import volumenormalizer.shared.generated.resources.Res
import volumenormalizer.shared.generated.resources.processing_failed_space
import volumenormalizer.shared.generated.resources.processing_failed_title
import volumenormalizer.shared.generated.resources.processing_failed_unreadable
import volumenormalizer.shared.generated.resources.processing_failed_unsupported
import volumenormalizer.shared.generated.resources.processing_failed_write

/**
 * Shown over the tool screen when applying a change fails (the prototype shows the progress on
 * the tool screen itself). Cancel goes back to the tool, Try again runs it once more.
 */
@Composable
fun ProcessFailureDialog(
    reason: ProcessFailure,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = when (reason) {
        ProcessFailure.Unsupported -> stringResource(Res.string.processing_failed_unsupported)
        ProcessFailure.Unreadable -> stringResource(Res.string.processing_failed_unreadable)
        ProcessFailure.CannotWrite -> stringResource(Res.string.processing_failed_write)
        ProcessFailure.NotEnoughSpace -> stringResource(Res.string.processing_failed_space)
    }

    ControlDialog(
        title = stringResource(Res.string.processing_failed_title),
        text = message,
        confirmLabel = "Try again",
        dismissLabel = "Cancel",
        onConfirm = onRetry,
        onDismiss = onCancel,
        modifier = modifier
    )
}
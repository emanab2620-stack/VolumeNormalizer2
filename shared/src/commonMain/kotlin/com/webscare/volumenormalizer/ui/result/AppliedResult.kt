package com.webscare.volumenormalizer.ui.result


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.NormalizeOutput
import com.webscare.volumenormalizer.platform.rememberAudioPlayer
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.ControlResultCard
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.formatSigned
import org.jetbrains.compose.resources.stringResource
import volumenormalizer.shared.generated.resources.Res
import volumenormalizer.shared.generated.resources.result_clipped_note
import volumenormalizer.shared.generated.resources.result_limited_note
import volumenormalizer.shared.generated.resources.result_limited_note_boost
import volumenormalizer.shared.generated.resources.value_not_measured

/** Which tool made the result. It decides the label of the "Edited" side of the switch. */
enum class ResultKind(val editedLabel: String) {
    Normalize("Normalized"),
    Boost("Boosted"),
    Balance("Balanced"),
    Equalize("Equalized")
}

/**
 * The prototype's "Applied" block that appears under the tool's controls once the work is done:
 * the loudness before and after, a play button, and an Original / Edited switch to compare.
 * Switching keeps the position and the playing state, so the two versions can be compared.
 */
@Composable
fun AppliedResultCard(
    kind: ResultKind,
    originalUri: String,
    originalDurationMs: Long,
    output: NormalizeOutput,
    modifier: Modifier = Modifier
) {
    val beforePlayer = rememberAudioPlayer(originalUri, originalDurationMs)

    val rawPath = output.processed.filePath
    val processedPath = when {
        rawPath.startsWith("content://") || rawPath.startsWith("file://") -> rawPath
        else -> "file://$rawPath"
    }
    val afterPlayer = rememberAudioPlayer(processedPath, originalDurationMs)

    var showEdited by remember { mutableStateOf(true) }
    val player = if (showEdited) afterPlayer else beforePlayer

    fun select(edited: Boolean) {
        if (edited == showEdited) return
        val from = if (showEdited) afterPlayer else beforePlayer
        val to = if (edited) afterPlayer else beforePlayer
        val position = from.positionMs
        val wasPlaying = from.isPlaying
        from.pause()
        to.seekTo(position)
        if (wasPlaying) to.togglePlayPause()
        showEdited = edited
    }

    val notMeasured = stringResource(Res.string.value_not_measured)
    fun lufs(value: Double?): String = if (value != null) formatSigned(value, false) else notMeasured

    val summary = "${lufs(output.before.integratedLufs)} \u2192 " +
            "${lufs(output.processed.metrics.integratedLufs)} LUFS"

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ControlResultCard(
            appliedText = "Applied",
            summary = summary,
            originalLabel = "Original",
            editedLabel = kind.editedLabel,
            showEdited = showEdited,
            isPlaying = player.isPlaying,
            onSelect = { select(it) },
            onTogglePlay = { player.togglePlayPause() }
        )

        if (output.plan.limitedByPeak) {
            Text(
                text = stringResource(
                    if (kind == ResultKind.Boost) {
                        Res.string.result_limited_note_boost
                    } else {
                        Res.string.result_limited_note
                    }
                ),
                style = controlLabelStyle(),
                color = AppColors.Muted
            )
        }
        if (output.processed.clippedSamples > 0L) {
            Text(
                text = stringResource(Res.string.result_clipped_note),
                style = controlLabelStyle(),
                color = AppColors.Muted
            )
        }
    }
}
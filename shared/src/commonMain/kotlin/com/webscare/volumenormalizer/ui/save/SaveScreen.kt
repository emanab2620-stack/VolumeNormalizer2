
package com.webscare.volumenormalizer.ui.save

import androidx.compose.foundation.Canvas
import com.webscare.volumenormalizer.LocalAdsController
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.platform.rememberFolderPicker
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.AppRadius
import com.webscare.volumenormalizer.ui.components.ControlAppBar
import com.webscare.volumenormalizer.ui.components.ControlChip
import com.webscare.volumenormalizer.ui.components.ControlFooter
import com.webscare.volumenormalizer.ui.components.ControlGroup
import com.webscare.volumenormalizer.ui.components.ControlRow
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.screenTint
import com.webscare.volumenormalizer.ui.settings.SettingsPrefs

private const val MAX_NAME_LENGTH = 100
private const val DEFAULT_FOLDER_LABEL = "Music / Volume Normalizer"

@Composable
fun SaveScreen(
    fileName: String,
    fileDetails: String,
    sampleRateHz: Int,
    channels: Int,
    estimatedSizeText: String,
    onSave: (name: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isSaving: Boolean = false,
    message: String? = null,
    isError: Boolean = false,
    bitDepth: Int = 16,
    onBitDepthChange: (Int) -> Unit = {},
    format: String = "wav",
    onFormatChange: (String) -> Unit = {},
    bitrateKbps: Int = SettingsPrefs.exportBitrateKbps,
    onBitrateChange: (Int) -> Unit = {}
) {
    var exportName by remember(fileName) {
        mutableStateOf(fileName.substringBeforeLast('.', fileName) + "_normalized")
    }

    val folderPicker = rememberFolderPicker { picked ->
        if (picked != null) SettingsPrefs.saveFolder = picked
    }

    val selectedFormat = format.lowercase()
    val ads = LocalAdsController.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint()
            .imePadding()
    ) {
        ControlAppBar(title = "Save audio", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "File name",
                    style = controlLabelStyle(),
                    color = AppColors.Muted
                )

                NameField(
                    value = exportName,
                    extension = selectedFormat,
                    onValueChange = { exportName = it.take(MAX_NAME_LENGTH) },
                    onClear = { exportName = "" }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Format",
                    style = controlLabelStyle(),
                    color = AppColors.Muted
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("wav", "mp3", "m4a").forEach { item ->
                        ControlChip(
                            label = item.uppercase(),
                            selected = selectedFormat == item,
                            onClick = { onFormatChange(item) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (selectedFormat == "wav") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quality",
                        style = controlLabelStyle(),
                        color = AppColors.Muted
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(16, 24).forEach { depth ->
                            ControlChip(
                                label = "$depth-bit",
                                selected = depth == bitDepth,
                                onClick = { onBitDepthChange(depth) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = if (bitDepth == 24) {
                            "Full detail. Bigger file."
                        } else {
                            "Smaller file. Plays everywhere."
                        },
                        style = controlLabelStyle(),
                        color = AppColors.Muted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bitrate",
                        style = controlLabelStyle(),
                        color = AppColors.Muted
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(128, 192, 256, 320).forEach { rate ->
                            ControlChip(
                                label = "$rate",
                                selected = bitrateKbps == rate,
                                onClick = { onBitrateChange(rate) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text(
                        text = "$bitrateKbps kbps · Higher bitrate means larger file",
                        style = controlLabelStyle(),
                        color = AppColors.Muted
                    )
                }
            }

            ControlGroup {
                ControlRow(showDivider = true) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Save to",
                            style = controlLabelStyle(),
                            color = AppColors.Muted
                        )

                        Text(
                            text = SettingsPrefs.saveFolder?.label ?: DEFAULT_FOLDER_LABEL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Accent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    ads.suppressNextReturnAppOpen()
                                    folderPicker.launch()
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }

                ControlRow {
                    Text(
                        text = "Estimated size",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Text,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "About $estimatedSizeText",
                        style = controlLabelStyle(),
                        color = AppColors.Muted
                    )
                }
            }

            if (message != null) {
                Text(
                    text = message,
                    style = controlLabelStyle(),
                    color = if (isError) AppColors.Danger else AppColors.Muted
                )
            }
        }

        ControlFooter(
            text = if (isSaving) "Saving…" else "Save audio",
            enabled = !isSaving && exportName.isNotBlank(),
            onClick = { onSave(cleanFileName(exportName)) }
        )
    }
}

@Composable
private fun NameField(
    value: String,
    extension: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val shape = RoundedCornerShape(AppRadius.Md)
    var focused by remember { mutableStateOf(false) }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text),
        cursorBrush = SolidColor(AppColors.Accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(shape)
                    .background(AppColors.Surface)
                    .border(
                        width = if (focused) 2.dp else 1.dp,
                        color = if (focused) AppColors.Accent else AppColors.Line,
                        shape = shape
                    )
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Give your audio a name",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.Muted
                        )
                    }
                    inner()
                }

                Text(
                    text = ".$extension",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.Muted
                )

                if (value.isNotEmpty()) {
                    ClearButton(onClick = onClear)
                }
            }
        }
    )
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    val ink = AppColors.Muted

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val s = size.width / 24f
            val stroke = Stroke(width = 1.75f * s, cap = StrokeCap.Round)

            drawLine(
                ink,
                Offset(18.9991f * s, 19f * s),
                Offset(5f * s, 5.00098f * s),
                stroke.width,
                StrokeCap.Round
            )

            drawLine(
                ink,
                Offset(19f * s, 5f * s),
                Offset(5.00092f * s, 18.999f * s),
                stroke.width,
                StrokeCap.Round
            )
        }
    }
}

fun formatKhz(sampleRateHz: Int): String {
    val tenths = (sampleRateHz + 50) / 100
    return if (tenths % 10 == 0) {
        "${tenths / 10}"
    } else {
        "${tenths / 10}.${tenths % 10}"
    }
}

private val InvalidNameChars = Regex("[<>:\"/\\\\|?*\\u0000-\\u001F]")

fun cleanFileName(
    value: String,
    fallback: String = "My audio — edited"
): String =
    value
        .replace(InvalidNameChars, "_")
        .replace(Regex("\\.(wav|mp3|m4a)$", RegexOption.IGNORE_CASE), "")
        .trim()
        .take(MAX_NAME_LENGTH)
        .ifEmpty { fallback }

fun estimateWavBytes(
    frames: Long,
    channels: Int,
    bitDepth: Int
): Long =
    44L + frames * channels * bitDepth / 8

fun formatFileSize(bytes: Long): String {
    if (bytes < 1_000_000L) {
        return "${((bytes + 500L) / 1000L).coerceAtLeast(1L)} KB"
    }

    val tenths = (bytes * 10L + 500_000L) / 1_000_000L
    return "${tenths / 10}.${tenths % 10} MB"
}

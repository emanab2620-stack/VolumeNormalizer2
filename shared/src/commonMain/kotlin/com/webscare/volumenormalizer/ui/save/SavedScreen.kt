package com.webscare.volumenormalizer.ui.save

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.LocalAdsController
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.readoutUnit
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.screenTint
import com.webscare.volumenormalizer.ui.settings.SettingsPrefs
import kotlin.math.abs
import kotlin.math.sin

private const val DEFAULT_FOLDER_LABEL = "Music / Volume Normalizer"

@Composable
fun SavedScreen(
    savedFileName: String,
    bitDepth: Int,
    metaText: String,
    onBack: () -> Unit,
    onDownloadAgain: () -> Unit,
    onGoToFiles: () -> Unit,
    onEditAnother: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    isError: Boolean = false
) {
    val ads = LocalAdsController.current

    val folderLabel = SettingsPrefs.saveFolder?.label ?: DEFAULT_FOLDER_LABEL

    val savedFormat = savedFileName
        .substringAfterLast('.', "")
        .uppercase()
        .let {
            if (it in listOf("WAV", "MP3", "M4A")) it else "WAV"
        }

    val writeDetails = when (savedFormat) {
        "MP3", "M4A" -> {
            "Write $savedFormat · ${SettingsPrefs.exportBitrateKbps} kbps"
        }

        else -> {
            "Write WAV · $bitDepth-bit"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 56.dp,
                    bottom = 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(36.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Saved",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AppColors.Text
                )

                Text(
                    text = savedFileName,
                    style = controlLabelStyle(),
                    color = AppColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            SavedWave()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "100",
                        style = MaterialTheme.typography.displayMedium,
                        color = AppColors.Accent,
                        modifier = Modifier.alignByBaseline()
                    )

                    Text(
                        text = "%",
                        style = MaterialTheme.typography.readoutUnit,
                        color = AppColors.Muted,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .alignByBaseline()
                    )
                }

                Text(
                    text = metaText,
                    style = controlLabelStyle(),
                    color = AppColors.Muted
                )
            }

            Column {
                StepRow(
                    text = "Prepare audio",
                    emphasised = false
                )

                StepRow(
                    text = writeDetails,
                    emphasised = false
                )

                StepRow(
                    text = "Saved to $folderLabel",
                    emphasised = true
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your original file was not changed.",
                    style = controlLabelStyle(),
                    color = AppColors.Muted
                )

                Text(
                    text = "Download again",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Accent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember {
                                MutableInteractionSource()
                            },
                            indication = null,
                            role = Role.Button,
                            onClick = onDownloadAgain
                        )
                        .padding(vertical = 8.dp)
                )

                if (message != null) {
                    Text(
                        text = message,
                        style = controlLabelStyle(),
                        color = if (isError) {
                            AppColors.Danger
                        } else {
                            AppColors.Muted
                        }
                    )
                }
            }

            // saved_native: task khatam hone ke baad natural jagah. Ad na aaye to jagah collapse ho jati hai.
            ads.NativeAd(
                placement = "saved_native",
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp,
                    bottom = 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SavedButton(
                text = "Go to My files",
                filled = true,
                onClick = onGoToFiles
            )

            SavedButton(
                text = "Edit another file",
                filled = false,
                onClick = onEditAnother
            )
        }
    }
}

@Composable
private fun SavedWave() {
    val color = AppColors.Accent

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        val bars = 40
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (bars - 1)) / bars

        for (i in 0 until bars) {
            val level = 0.22f + 0.78f *
                    abs(sin(i * 0.55f) * sin(i * 0.17f + 0.8f))

            val barHeight = size.height * level

            drawRoundRect(
                color = color,
                topLeft = Offset(
                    i * (barWidth + gap),
                    (size.height - barHeight) / 2f
                ),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f)
            )
        }
    }
}

@Composable
private fun StepRow(
    text: String,
    emphasised: Boolean
) {
    val accent = AppColors.Accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val s = size.width / 24f

            val tick = Path().apply {
                moveTo(5f * s, 14f * s)
                lineTo(8.5f * s, 17.5f * s)
                lineTo(19f * s, 6.5f * s)
            }

            drawPath(
                path = tick,
                color = accent,
                style = Stroke(
                    width = 2f * s,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasised) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            },
            color = if (emphasised) {
                AppColors.Text
            } else {
                AppColors.Muted
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SavedButton(
    text: String,
    filled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(
                if (filled) AppColors.AccentFill else AppColors.Raised
            )
            .clickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (filled) {
                AppColors.OnAccent
            } else {
                AppColors.Text
            }
        )
    }
}
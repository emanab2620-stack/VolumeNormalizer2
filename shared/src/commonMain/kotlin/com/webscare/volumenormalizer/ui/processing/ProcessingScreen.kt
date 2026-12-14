package com.webscare.volumenormalizer.ui.processing

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.readoutUnit
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.screenTint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val WAVE_BARS = 40

/**
 * Exporting screen (prototype "Processing"): title, a 160dp waveform with a playhead, the
 * percentage, three steps and a Cancel button.
 *
 * [progress] is 0..1. When it is null the exporter cannot say how far it is, so the screen shows
 * a moving highlight and no percentage instead of a number that would be made up.
 * [secondsLeft] adds "About N s left" when it is known.
 */
@Composable
fun ProcessingScreen(
    fileName: String,
    destinationLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    secondsLeft: Int? = null,
    bitDepth: Int = 16
) {
    val shown by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(300),
        label = "exportProgress"
    )
    val percent = (shown * 100f).roundToInt()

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
                .padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(36.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Exporting",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AppColors.Text
                )
                Text(
                    text = fileName,
                    style = controlLabelStyle(),
                    color = AppColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ExportWave(
                progress = if (progress == null) null else shown,
                modifier = Modifier.semantics {
                    contentDescription = "Export progress"
                    if (progress != null) {
                        progressBarRangeInfo = ProgressBarRangeInfo(shown * 100f, 0f..100f)
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (progress != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$percent",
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
                    if (secondsLeft != null) {
                        Text(
                            text = "About $secondsLeft s left",
                            style = controlLabelStyle(),
                            color = AppColors.Muted
                        )
                    }
                } else {
                    Text(
                        text = "Saving your audio\u2026",
                        style = controlLabelStyle(),
                        color = AppColors.Muted
                    )
                }
            }

            Column {
                StepRow(text = "Prepare audio", state = StepState.Done)
                StepRow(text = "Write WAV \u00B7 $bitDepth-bit", state = StepState.Active)
                StepRow(text = "Save to $destinationLabel", state = StepState.Pending)
            }
        }

        ExportFooter {
            ExportButton(text = "Cancel", filled = false, onClick = onCancel)
        }
    }
}

/**
 * Export failed (prototype "ExportFailed"): a warning mark, the reason and two buttons.
 * The processed audio is still there, so Try again does not need the tool to be run again.
 */
@Composable
fun ExportFailedScreen(
    onTryAgain: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = "The file could not be saved. Your original file is unchanged and the " +
            "processed audio is kept, so you can try again."
) {
    val danger = AppColors.Danger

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
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
        ) {
            Canvas(modifier = Modifier.size(48.dp)) {
                val s = size.width / 24f
                val triangle = Path().apply {
                    moveTo(12f * s, 3.5f * s)
                    lineTo(21.5f * s, 20f * s)
                    lineTo(2.5f * s, 20f * s)
                    close()
                }
                val stroke = Stroke(width = 1.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(path = triangle, color = danger, style = stroke)
                drawLine(
                    color = danger,
                    start = Offset(12f * s, 10f * s),
                    end = Offset(12f * s, 14.2f * s),
                    strokeWidth = 1.5f * s,
                    cap = StrokeCap.Round
                )
                drawCircle(color = danger, radius = 0.9f * s, center = Offset(12f * s, 17f * s))
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Export failed",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AppColors.Text
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.Muted
                )
            }
        }

        ExportFooter {
            ExportButton(text = "Try again", filled = true, onClick = onTryAgain)
            ExportButton(text = "Back to Save", filled = false, onClick = onBack)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Waveform, steps and buttons
// ---------------------------------------------------------------------------------------------

/**
 * 160dp row of bars. With a [progress] the bars up to the playhead are Accent, the rest Track,
 * and a 2dp playhead marks the position. Without one, a soft Accent highlight sweeps across.
 */
@Composable
private fun ExportWave(progress: Float?, modifier: Modifier = Modifier) {
    val accent = AppColors.Accent
    val track = AppColors.Track
    val playhead = AppColors.Text

    val sweep by rememberInfiniteTransition(label = "exportSweep").animateFloat(
        initialValue = -4f,
        targetValue = WAVE_BARS + 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (WAVE_BARS - 1)) / WAVE_BARS

        for (i in 0 until WAVE_BARS) {
            val level = 0.22f + 0.78f * abs(sin(i * 0.55f) * sin(i * 0.17f + 0.8f))
            val barHeight = size.height * level
            val centerX = i * (barWidth + gap) + barWidth / 2f

            val color = if (progress != null) {
                if (centerX <= size.width * progress) accent else track
            } else {
                val strength = (1f - abs(i - sweep) / 5f).coerceIn(0f, 1f)
                lerp(track, accent, strength)
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barWidth + gap), (size.height - barHeight) / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f)
            )
        }

        if (progress != null) {
            val x = size.width * progress
            drawRoundRect(
                color = playhead,
                topLeft = Offset(x - 1.dp.toPx(), 0f),
                size = Size(2.dp.toPx(), size.height),
                cornerRadius = CornerRadius(1.dp.toPx())
            )
        }
    }
}

private enum class StepState { Done, Active, Pending }

/** .step-row: tick when done, a turning spinner while active, an empty circle while pending. */
@Composable
private fun StepRow(text: String, state: StepState) {
    val accent = AppColors.Accent
    val track = AppColors.Track

    val turn by rememberInfiniteTransition(label = "stepSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val s = size.width / 24f
            when (state) {
                StepState.Done -> {
                    val tick = Path().apply {
                        moveTo(5f * s, 14f * s)
                        lineTo(8.5f * s, 17.5f * s)
                        lineTo(19f * s, 6.5f * s)
                    }
                    drawPath(
                        path = tick,
                        color = accent,
                        style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                StepState.Active -> rotate(turn) {
                    for (spoke in 0 until 8) {
                        val angle = spoke * 45.0 * PI / 180.0
                        val dx = sin(angle).toFloat()
                        val dy = -cos(angle).toFloat()
                        drawLine(
                            color = accent,
                            start = Offset(12f * s + dx * 6f * s, 12f * s + dy * 6f * s),
                            end = Offset(12f * s + dx * 9f * s, 12f * s + dy * 9f * s),
                            strokeWidth = 1.75f * s,
                            cap = StrokeCap.Round
                        )
                    }
                }

                StepState.Pending -> drawCircle(
                    color = track,
                    radius = 8f * s,
                    center = Offset(12f * s, 12f * s),
                    style = Stroke(width = 1.75f * s)
                )
            }
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (state == StepState.Active) FontWeight.Bold else FontWeight.Normal,
            color = if (state == StepState.Active) AppColors.Text else AppColors.Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExportFooter(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        content()
    }
}

/** .btn (56dp pill): AccentFill when [filled], Raised (ghost) otherwise. */
@Composable
private fun ExportButton(text: String, filled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(if (filled) AppColors.AccentFill else AppColors.Raised)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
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
            color = if (filled) AppColors.OnAccent else AppColors.Text
        )
    }
}

package com.webscare.volumenormalizer.ui.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.platform.PickedAudio
import com.webscare.volumenormalizer.platform.detailsLine
import com.webscare.volumenormalizer.platform.formatDuration
import com.webscare.volumenormalizer.platform.rememberAudioPlayer
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.ControlBackBar
import com.webscare.volumenormalizer.ui.components.ControlEaseOut
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.screenTint
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val SKIP_MS = 10_000L
private const val SEEK_HOLD_MS = 1_500L

private const val STRIP_DP = 800f
private const val BAR_PITCH_DP = 5f
private const val BAR_WIDTH_DP = 3f

enum class EditorTool { Normalize, Boost, Balance, Equalize }

data class AppliedTool(
    val tool: EditorTool,
    val label: String
)

private val BAR_HEIGHTS = intArrayOf(
    25, 59, 28, 67, 56, 54, 41, 63, 80, 41, 58, 42, 85, 34, 67, 54, 72, 32, 61, 74,
    48, 36, 40, 74, 26, 39, 31, 56, 26, 33, 38, 32, 19, 25, 50, 24, 22, 24, 66, 33,
    35, 51, 66, 46, 42, 78, 48, 47, 35, 92, 41, 38, 50, 84, 58, 36, 70, 58, 58, 33,
    76, 29, 45, 32, 64, 42, 28, 37, 40, 39, 17, 34, 20, 38, 20, 51, 37, 41, 33, 57,
    62, 36, 53, 44, 76, 31, 69, 47, 72, 34, 71, 75, 55, 44, 54, 86, 35, 53, 35, 75,
    33, 51, 53, 51, 26, 38, 56, 27, 22, 18, 43, 19, 26, 33, 49, 31, 35, 60, 43, 35,
    34, 81, 32, 31, 44, 84, 52, 40, 70, 67, 58, 40, 87, 38, 50, 36, 84, 49, 35, 50,
    62, 54, 26, 56, 33, 44, 20, 48, 25, 27, 21, 40, 39, 25, 40, 38, 57, 25, 60, 33
)

private val NormalizePaths = listOf(
    "M9 3V21", "M6 7V17", "M12 6V18", "M15 9L15 15", "M18 7L18 17", "M21 11L21 13", "M3 11L3 13"
)

private val BoostPaths = listOf(
    "M14 14.8135V9.18646C14 6.04126 14 4.46866 13.0747 4.0773C12.1494 3.68593 11.0603 4.79793 8.88232 7.02192C7.75439 8.17365 7.11085 8.42869 5.50604 8.42869C4.10257 8.42869 3.40084 8.42869 2.89675 8.77262C1.85035 9.48655 2.00852 10.882 2.00852 12C2.00852 13.118 1.85035 14.5134 2.89675 15.2274C3.40084 15.5713 4.10257 15.5713 5.50604 15.5713C7.11085 15.5713 7.75439 15.8264 8.88232 16.9781C11.0603 19.2021 12.1494 20.3141 13.0747 19.9227C14 19.5313 14 17.9587 14 14.8135Z",
    "M17 9C17.6254 9.81968 18 10.8634 18 12C18 13.1366 17.6254 14.1803 17 15",
    "M20 7C21.2508 8.36613 22 10.1057 22 12C22 13.8943 21.2508 15.6339 20 17"
)

private val BalancePaths = listOf(
    "M16.5 8.00232C17.3439 8.00232 18.3179 7.91895 18.799 8.75232C19 9.10039 19 9.5677 19 10.5023V13.5023C19 14.4369 19 14.9042 18.799 15.2523C18.3179 16.0857 17.3439 16.0023 16.5 16.0023C15.6561 16.0023 14.6821 16.0857 14.201 15.2523C14 14.9042 14 14.4369 14 13.5023L14 10.5023C14 9.5677 14 9.10039 14.201 8.75232C14.6821 7.91895 15.6561 8.00232 16.5 8.00232Z",
    "M7.5 4.00232C8.34389 4.00232 9.31789 3.91895 9.79904 4.75232C10 5.10039 10 5.5677 10 6.50232L10 17.5023C10 18.4369 10 18.9042 9.79904 19.2523C9.31789 20.0857 8.34389 20.0023 7.5 20.0023C6.65611 20.0023 5.68211 20.0857 5.20096 19.2523C5 18.9042 5 18.4369 5 17.5023L5 6.50232C5 5.5677 5 5.10039 5.20096 4.75232C5.68211 3.91895 6.65611 4.00232 7.5 4.00232Z",
    "M5 12H2", "M14 12L10 12", "M22 12L19 12"
)

private val EqualizePaths = listOf(
    "M4.99994 3.00006V10.0001",
    "M2.99994 14.0001H4.99994M4.99994 14.0001H6.99994M4.99994 14.0001V21.0001",
    "M9.99994 9.00006H11.9999M11.9999 9.00006H13.9999M11.9999 9.00006V3.00006",
    "M16.9999 16.0001H18.9999M18.9999 16.0001H20.9999M18.9999 16.0001V21.0001",
    "M11.9999 13.0001V21.0001",
    "M18.9999 3.00006V12.0001"
)

private val SkipBackPaths = listOf(
    "M2.16293 12.9178C2.4453 13.6884 3.29859 14.3047 5.00518 15.5372C7.33231 17.218 8.49587 18.0583 9.4688 17.9969C10.2118 17.9499 10.9024 17.6007 11.3777 17.0315C12 16.2863 12 14.8575 12 12C12 9.14246 12 7.71369 11.3777 6.96846C10.9024 6.39933 10.2118 6.0501 9.4688 6.00315C8.49587 5.94167 7.33231 6.78203 5.00518 8.46275C3.29859 9.6953 2.4453 10.3116 2.16293 11.0822C1.94569 11.675 1.94569 12.325 2.16293 12.9178Z",
    "M12.1629 12.9178C12.4453 13.6884 13.2986 14.3047 15.0052 15.5372C17.3323 17.218 18.4959 18.0583 19.4688 17.9969C20.2118 17.9499 20.9024 17.6007 21.3777 17.0315C22 16.2863 22 14.8575 22 12C22 9.14246 22 7.71369 21.3777 6.96846C20.9024 6.39933 20.2118 6.0501 19.4688 6.00315C18.4959 5.94167 17.3323 6.78203 15.0052 8.46275C13.2986 9.6953 12.4453 10.3116 12.1629 11.0822C11.9457 11.675 11.9457 12.325 12.1629 12.9178Z"
)

private val SkipForwardPaths = listOf(
    "M21.8371 12.9178C21.5547 13.6884 20.7014 14.3047 18.9948 15.5372C16.6677 17.218 15.5041 18.0583 14.5312 17.9969C13.7882 17.9499 13.0976 17.6007 12.6223 17.0315C12 16.2863 12 14.8575 12 12C12 9.14246 12 7.71369 12.6223 6.96846C13.0976 6.39933 13.7882 6.0501 14.5312 6.00315C15.5041 5.94167 16.6677 6.78203 18.9948 8.46275C20.7014 9.6953 21.5547 10.3116 21.8371 11.0822C22.0543 11.675 22.0543 12.325 21.8371 12.9178Z",
    "M11.8371 12.9178C11.5547 13.6884 10.7014 14.3047 8.99482 15.5372C6.66769 17.218 5.50413 18.0583 4.5312 17.9969C3.78818 17.9499 3.09758 17.6007 2.62232 17.0315C2 16.2863 2 14.8575 2 12C2 9.14246 2 7.71369 2.62232 6.96846C3.09758 6.39933 3.78818 6.0501 4.5312 6.00315C5.50413 5.94167 6.66769 6.78203 8.99482 8.46275C10.7014 9.6953 11.5547 10.3116 11.8371 11.0822C12.0543 11.675 12.0543 12.325 11.8371 12.9178Z"
)

private val PlayPaths = listOf(
    "M18.8906 12.846C18.5371 14.189 16.8667 15.138 13.5257 17.0361C10.296 18.8709 8.6812 19.7884 7.37983 19.4196C6.8418 19.2671 6.35159 18.9776 5.95624 18.5787C5 17.6139 5 15.7426 5 12C5 8.2574 5 6.3861 5.95624 5.42132C6.35159 5.02245 6.8418 4.73288 7.37983 4.58042C8.6812 4.21165 10.296 5.12907 13.5257 6.96393C16.8667 8.86197 18.5371 9.811 18.8906 11.154C19.0365 11.7084 19.0365 12.2916 18.8906 12.846Z"
)

@Composable
fun EditorRoute(
    audio: PickedAudio,
    onBack: () -> Unit,
    onNormalizeClick: () -> Unit,
    onBoostClick: () -> Unit,
    onBalanceClick: () -> Unit,
    onEqualizeClick: () -> Unit,
    modifier: Modifier = Modifier,
    appliedTool: AppliedTool? = null
) {
    val player = rememberAudioPlayer(audio.uri, audio.durationMs)

    EditorScreen(
        fileName = audio.displayName,
        fileDetails = audio.detailsLine(),
        isPlaying = player.isPlaying,
        positionMs = player.positionMs,
        durationMs = player.durationMs,
        hasError = player.hasError,
        appliedTool = appliedTool,
        onTogglePlay = { player.togglePlayPause() },
        onSeek = { player.seekTo(it) },
        onSkipBack = { player.skipBy(-SKIP_MS) },
        onSkipForward = { player.skipBy(SKIP_MS) },
        onBack = onBack,
        onNormalizeClick = onNormalizeClick,
        onBoostClick = onBoostClick,
        onBalanceClick = onBalanceClick,
        onEqualizeClick = onEqualizeClick,
        modifier = modifier
    )
}

@Composable
fun EditorScreen(
    fileName: String,
    fileDetails: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    hasError: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onBack: () -> Unit,
    onNormalizeClick: () -> Unit,
    onBoostClick: () -> Unit,
    onBalanceClick: () -> Unit,
    onEqualizeClick: () -> Unit,
    modifier: Modifier = Modifier,
    appliedTool: AppliedTool? = null
) {
    fun chipFor(tool: EditorTool): String? =
        appliedTool?.takeIf { it.tool == tool }?.label

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .slideInFromTop(0)
        ) {
            ControlBackBar(onBack = onBack)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.slideInFromTop(1),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = fileDetails,
                    style = controlLabelStyle(),
                    color = AppColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .slideInFromBottom(0),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolButton(
                    label = "Normalize",
                    paths = NormalizePaths,
                    tint = AppColors.Accent,
                    appliedLabel = chipFor(EditorTool.Normalize),
                    onClick = onNormalizeClick,
                    modifier = Modifier.weight(1f).slideInFromLeft(0)
                )
                ToolButton(
                    label = "Boost",
                    paths = BoostPaths,
                    tint = AppColors.ToolBoost,
                    appliedLabel = chipFor(EditorTool.Boost),
                    onClick = onBoostClick,
                    modifier = Modifier.weight(1f).slideInFromLeft(1)
                )
                ToolButton(
                    label = "Balance",
                    paths = BalancePaths,
                    tint = AppColors.ToolBalance,
                    appliedLabel = chipFor(EditorTool.Balance),
                    onClick = onBalanceClick,
                    modifier = Modifier.weight(1f).slideInFromLeft(2)
                )
                ToolButton(
                    label = "Equalize",
                    paths = EqualizePaths,
                    tint = AppColors.ToolPurple,
                    appliedLabel = chipFor(EditorTool.Equalize),
                    onClick = onEqualizeClick,
                    modifier = Modifier.weight(1f).slideInFromLeft(3)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Waveform(
                positionMs = positionMs,
                durationMs = durationMs,
                enabled = !hasError,
                onSeek = onSeek,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 144.dp)
                    .fillMaxWidth()
                    .slideInFromBottom(1)
            )

            Text(
                text = timeLabel(positionMs, durationMs),
                style = controlLabelStyle().copy(fontWeight = FontWeight.SemiBold),
                color = AppColors.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .slideInFromBottom(2)
            )

            if (hasError) {
                Text(
                    text = "Playback isn’t available for this file.",
                    style = controlLabelStyle(),
                    color = AppColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .alpha(if (hasError) 0.4f else 1f)
                    .slideInFromBottom(3),
                horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkipButton(
                    description = "Back 10 seconds",
                    paths = SkipBackPaths,
                    enabled = !hasError,
                    onClick = onSkipBack
                )
                PlayButton(isPlaying = isPlaying, enabled = !hasError, onClick = onTogglePlay)
                SkipButton(
                    description = "Forward 10 seconds",
                    paths = SkipForwardPaths,
                    enabled = !hasError,
                    onClick = onSkipForward
                )
            }
        }
    }
}

@Composable
private fun timeLabel(positionMs: Long, durationMs: Long) = buildAnnotatedString {
    append("${formatDuration(positionMs)} ")
    withStyle(SpanStyle(color = AppColors.Muted, fontWeight = FontWeight.Medium)) {
        append("/ ${formatDuration(durationMs)}")
    }
}

@Composable
private fun ToolButton(
    label: String,
    paths: List<String>,
    tint: Color,
    appliedLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val idle = if (appliedLabel != null) lerp(AppColors.Surface, tint, 0.22f) else AppColors.Surface
    val background by animateColorAsState(
        targetValue = if (pressed) AppColors.Raised else idle,
        animationSpec = tween(durationMillis = 150, easing = ControlEaseOut),
        label = "toolBackground"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 100, easing = ControlEaseOut),
        label = "toolScale"
    )
    val parsed = rememberPaths(paths)

    Column(
        modifier = modifier
            .semantics {
                if (appliedLabel != null) stateDescription = "Applied, $appliedLabel"
            }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .height(28.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (appliedLabel != null) {
                Text(
                    text = appliedLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AppColors.Text,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(lerp(AppColors.Surface, tint, 0.30f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(24.dp)) {
                drawSvg(parsed, tint, strokeWidth = 1.75f, fill = false)
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.Text,
            maxLines = 1
        )
    }
}

@Composable
private fun Modifier.slideInFromLeft(index: Int): Modifier {
    val offsetX = remember { Animatable(-40f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(50L * index)
        alpha.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
        offsetX.animateTo(0f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
    }

    return this.graphicsLayer {
        translationX = offsetX.value.dp.toPx()
        this.alpha = alpha.value
    }
}

@Composable
private fun Modifier.slideInFromTop(index: Int): Modifier {
    val offsetY = remember { Animatable(-35f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(70L * index)
        alpha.animateTo(
            1f,
            tween(durationMillis = 350, easing = FastOutSlowInEasing)
        )
        offsetY.animateTo(
            0f,
            tween(durationMillis = 350, easing = FastOutSlowInEasing)
        )
    }

    return graphicsLayer {
        translationY = offsetY.value.dp.toPx()
        this.alpha = alpha.value
    }
}

@Composable
private fun Modifier.slideInFromBottom(index: Int): Modifier {
    val offsetY = remember { Animatable(35f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(80L * index)
        alpha.animateTo(
            1f,
            tween(durationMillis = 400, easing = FastOutSlowInEasing)
        )
        offsetY.animateTo(
            0f,
            tween(durationMillis = 400, easing = FastOutSlowInEasing)
        )
    }

    return graphicsLayer {
        translationY = offsetY.value.dp.toPx()
        this.alpha = alpha.value
    }
}

@Composable
private fun Waveform(
    positionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var scrubMs by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }

    val latestPosition by rememberUpdatedState(positionMs)
    val latestOnSeek by rememberUpdatedState(onSeek)

    LaunchedEffect(scrubMs, positionMs, dragging) {
        val target = scrubMs
        if (!dragging && target != null && abs(positionMs - target.toLong()) < 600L) {
            scrubMs = null
        }
    }

    LaunchedEffect(dragging, scrubMs != null) {
        if (!dragging && scrubMs != null) {
            delay(SEEK_HOLD_MS)
            if (!dragging) scrubMs = null
        }
    }

    val shownMsFloat = (scrubMs ?: positionMs.toFloat()).coerceIn(0f, durationMs.toFloat())
    val fraction = if (durationMs > 0) shownMsFloat / durationMs else 0f

    val played = AppColors.Accent
    val unplayed = AppColors.Grab
    val ink = AppColors.Text

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(enabled, durationMs) {
                if (!enabled || durationMs <= 0) return@pointerInput

                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        scrubMs = scrubMs ?: latestPosition.toFloat()
                    },
                    onDragEnd = {
                        dragging = false
                        scrubMs?.let { latestOnSeek(it.toLong()) }
                    },
                    onDragCancel = {
                        dragging = false
                        scrubMs?.let { latestOnSeek(it.toLong()) }
                    }
                ) { change, dragAmount ->
                    change.consume()

                    val deltaMs = (-dragAmount / (STRIP_DP * density)) * durationMs
                    val next = (
                            (scrubMs ?: latestPosition.toFloat()) + deltaMs
                            ).coerceIn(0f, durationMs.toFloat())

                    scrubMs = next
                }
            }
            .semantics {
                contentDescription = "Seek, drag the waveform"
                stateDescription = "${formatDuration(shownMsFloat.toLong())} of ${formatDuration(durationMs)}"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = shownMsFloat / 1000f,
                    range = 0f..(durationMs / 1000f).coerceAtLeast(1f)
                )
                setProgress { target ->
                    latestOnSeek((target * 1000f).toLong().coerceIn(0L, durationMs))
                    true
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stripLeft = size.width / 2f - fraction * STRIP_DP.dp.toPx()
            val pitch = BAR_PITCH_DP.dp.toPx()
            val barWidth = BAR_WIDTH_DP.dp.toPx()
            val radius = CornerRadius(2.dp.toPx())
            val playedBars = (fraction * BAR_HEIGHTS.size).toInt()

            BAR_HEIGHTS.forEachIndexed { index, percent ->
                val x = stripLeft + index * pitch

                if (x + barWidth >= 0f && x <= size.width) {
                    val barHeight = size.height * percent / 100f

                    drawRoundRect(
                        color = if (index < playedBars) played else unplayed,
                        topLeft = Offset(x, (size.height - barHeight) / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius
                    )
                }
            }

            val centre = size.width / 2f

            drawRoundRect(
                color = ink,
                topLeft = Offset(centre - 1.dp.toPx(), 0f),
                size = Size(2.dp.toPx(), size.height),
                cornerRadius = CornerRadius(1.dp.toPx())
            )

            drawCircle(
                color = ink,
                radius = 5.dp.toPx(),
                center = Offset(centre, 10.dp.toPx())
            )
        }
    }
}

@Composable
private fun SkipButton(
    description: String,
    paths: List<String>,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()

    val background by animateColorAsState(
        targetValue = if (pressed) AppColors.Raised else Color.Transparent,
        animationSpec = tween(durationMillis = 100, easing = ControlEaseOut),
        label = "skipBackground"
    )

    val parsed = rememberPaths(paths)
    val ink = AppColors.Text

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(background)
            .semantics { contentDescription = description }
            .clickable(
                enabled = enabled,
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            drawSvg(parsed, ink, strokeWidth = 1.5f, fill = true)
        }
    }
}

@Composable
private fun PlayButton(
    isPlaying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100, easing = ControlEaseOut),
        label = "playScale"
    )

    val play = rememberPaths(PlayPaths)
    val ink = AppColors.OnAccent

    Box(
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(AppColors.AccentFill)
            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
            .clickable(
                enabled = enabled,
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            if (isPlaying) {
                val s = size.width / 24f
                val barRadius = CornerRadius(1.5f * s)

                listOf(6f, 14f).forEach { left ->
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(left * s, 5f * s),
                        size = Size(4f * s, 14f * s),
                        cornerRadius = barRadius
                    )
                }
            } else {
                drawSvg(play, ink, strokeWidth = 1.5f, fill = true)
            }
        }
    }
}

@Composable
private fun rememberPaths(data: List<String>): List<Path> =
    remember(data) { data.map { PathParser().parsePathString(it).toPath() } }

private fun DrawScope.drawSvg(
    paths: List<Path>,
    color: Color,
    strokeWidth: Float,
    fill: Boolean
) {
    val s = size.width / 24f

    withTransform({ scale(s, s, pivot = Offset.Zero) }) {
        paths.forEach { path ->
            if (fill) drawPath(path = path, color = color)

            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }

    
}

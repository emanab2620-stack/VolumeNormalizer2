package com.webscare.volumenormalizer.ui.components



import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.AppRadius
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

/*
 * Extras for the redesigned screens: the "Applied" result card and the full-width sheet buttons.
 * The other shared controls are in ControlParts.kt and ControlOverlays.kt.
 */

// ---------------------------------------------------------------------------------------------
// Result of an applied tool  (.result: Applied tick, before -> after, play button, Original / Edited)
// ---------------------------------------------------------------------------------------------

private const val TICK_PATH = "M5 14L8.5 17.5L19 6.5"
private const val PLAY_PATH =
    "M18.8906 12.846C18.5371 14.189 16.8667 15.138 13.5257 17.0361C10.296 18.8709 8.6812 19.7884 7.37983 19.4196C6.8418 19.2671 6.35159 18.9776 5.95624 18.5787C5 17.6139 5 15.7426 5 12C5 8.2574 5 6.3861 5.95624 5.42132C6.35159 5.02245 6.8418 4.73288 7.37983 4.58042C8.6812 4.21165 10.296 5.12907 13.5257 6.96393C16.8667 8.86197 18.5371 9.811 18.8906 11.154C19.0365 11.7084 19.0365 12.2916 18.8906 12.846Z"

@Composable
fun ControlResultCard(
    appliedText: String,
    summary: String,
    originalLabel: String,
    editedLabel: String,
    showEdited: Boolean,
    isPlaying: Boolean,
    onSelect: (Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
    playDescription: String = "Play",
    pauseDescription: String = "Pause"
) {
    // Night: 10% accent over Surface. Day: the same mix over white.
    val fill = lerp(AppColors.Surface, AppColors.Accent, 0.10f)
    val tick = remember { PathParser().parsePathString(TICK_PATH).toPath() }
    val accent = AppColors.Accent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.Md))
            .background(fill)
            .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val s = size.width / 24f
                    withTransform({ scale(s, s, pivot = Offset.Zero) }) {
                        drawPath(
                            path = tick,
                            color = accent,
                            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
                Text(text = appliedText, style = MaterialTheme.typography.labelLarge, color = AppColors.Accent)
            }
            Text(text = summary, style = MaterialTheme.typography.labelLarge, color = AppColors.Text)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ResultPlayButton(
                isPlaying = isPlaying,
                onClick = onTogglePlay,
                description = if (isPlaying) pauseDescription else playDescription
            )

            // .result .seg: Background at night, Raised by day
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (AppColors.isDark) AppColors.Background else AppColors.Raised)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ResultSegment(
                    label = originalLabel,
                    selected = !showEdited,
                    onClick = { onSelect(false) },
                    modifier = Modifier.weight(1f)
                )
                ResultSegment(
                    label = editedLabel,
                    selected = showEdited,
                    onClick = { onSelect(true) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ResultSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container by animateColorAsState(
        targetValue = if (selected) AppColors.AccentFill else Color.Transparent,
        animationSpec = tween(200, easing = ControlEaseOut),
        label = "segmentContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) AppColors.OnAccent else AppColors.Muted,
        animationSpec = tween(200, easing = ControlEaseOut),
        label = "segmentContent"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(container)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            maxLines = 1
        )
    }
}

/** .preview .play: 56dp AccentFill circle with a 24dp play (or pause) glyph. */
@Composable
private fun ResultPlayButton(isPlaying: Boolean, onClick: () -> Unit, description: String) {
    val play = remember { PathParser().parsePathString(PLAY_PATH).toPath() }
    val ink = AppColors.OnAccent

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(AppColors.AccentFill)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val s = size.width / 24f
            if (isPlaying) {
                listOf(6f, 14f).forEach { left ->
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(left * s, 5f * s),
                        size = Size(4f * s, 14f * s),
                        cornerRadius = CornerRadius(1.5f * s)
                    )
                }
            } else {
                withTransform({ scale(s, s, pivot = Offset.Zero) }) {
                    drawPath(path = play, color = ink)
                    drawPath(
                        path = play,
                        color = ink,
                        style = Stroke(width = 1.5f, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Full-width buttons used inside sheets  (.btn and .btn.ghost: 56dp pill, 15/20 Bold)
// ---------------------------------------------------------------------------------------------

@Composable
private fun controlButtonTextStyle() = MaterialTheme.typography.bodyLarge.copy(
    fontSize = 15.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Bold
)

/** .btn: AccentFill, OnAccent text, scales to 0.98 while pressed. */
@Composable
fun ControlPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "primaryScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(AppColors.AccentFill)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = controlButtonTextStyle(), color = AppColors.OnAccent)
    }
}

/** .btn.ghost: transparent, Text-coloured, Surface while pressed. */
@Composable
fun ControlGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) AppColors.Surface else Color.Transparent,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "ghostBackground"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = controlButtonTextStyle(), color = AppColors.Text)
    }
}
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.AppRadius
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

/** Prototype --ease-out. */
val ControlEaseOut = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private const val MINUS = "\u2212"

/** The prototype's fmt(): one decimal, a real minus sign, "+" only when [plus] is set. */
fun formatSigned(value: Double, plus: Boolean): String {
    val tenths = (abs(value) * 10).roundToInt()
    val sign = when {
        tenths == 0 -> ""
        value < 0 -> MINUS
        plus -> "+"
        else -> ""
    }
    return "$sign${tenths / 10}.${tenths % 10}"
}

/** t-label.muted: 14/20 Medium. */
@Composable
fun controlLabelStyle() =
    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)

// ---------------------------------------------------------------------------------------------
// Header  (.top: padding 40 8 4, min-height 96; the 40 is the mock-up status bar)
// ---------------------------------------------------------------------------------------------

/**
 * Header with a back button, a title and the file name under it.
 *
 *  - The back button starts at the screen edge (start = 0), so the arrow's left edge lines up
 *    with the screen content, which starts at 20dp.
 *  - The first line of text sits exactly on the centre line of the back button; the file name
 *    hangs right under it.
 */
@Composable
fun ControlHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backDescription: String = "Back"
) {
    val titleStyle = MaterialTheme.typography.titleMedium
    val lineHeight = titleStyle.lineHeight
    val titleLine = if (lineHeight.isSpecified) {
        with(LocalDensity.current) { lineHeight.toDp() }
    } else {
        24.dp
    }

    // pushes the title down so its line is centred on the 48dp back button
    val titleTop = ((48.dp - titleLine) / 2).coerceAtLeast(0.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 56.dp)
            .padding(start = 0.dp, end = 8.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ControlBackButton(onClick = onBack, description = backDescription)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = titleTop)
        ) {
            Text(
                text = title,
                style = titleStyle,
                color = AppColors.Text
            )
            Text(
                text = subtitle,
                style = controlLabelStyle(),
                color = AppColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * .icon-btn: 48dp round, Raised while pressed. Chevron is the prototype's SVG (24 viewBox, 1.75 stroke).
 * Internal (not private) because ControlAppBar in ControlOverlays.kt uses it too.
 */
@Composable
internal fun ControlBackButton(onClick: () -> Unit, description: String) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) AppColors.Raised else Color.Transparent,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "backBackground"
    )
    val ink = AppColors.Text

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(background)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val s = size.width / 24f
            val path = Path().apply {
                moveTo(15f * s, 6f * s)
                cubicTo(15f * s, 6f * s, 9.00001f * s, 10.4189f * s, 9f * s, 12f * s)
                cubicTo(8.99999f * s, 13.5812f * s, 15f * s, 18f * s, 15f * s, 18f * s)
            }
            drawPath(
                path = path,
                color = ink,
                style = Stroke(width = 1.75f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Chip  (.chips button: 40dp, pill, Surface / AccentFill when selected)
// ---------------------------------------------------------------------------------------------

/**
 * Pill chip. The defaults are the prototype's (40dp high, 14sp label, 12dp side padding).
 * A screen can make it more compact with [chipHeight], [textSize] and [horizontalPadding].
 */
@Composable
fun ControlChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 12,
    chipHeight: Dp = 40.dp,
    textSize: TextUnit = TextUnit.Unspecified
) {
    val container by animateColorAsState(
        targetValue = if (selected) AppColors.AccentFill else AppColors.Surface,
        animationSpec = tween(200, easing = ControlEaseOut),
        label = "chipContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) AppColors.OnAccent else AppColors.Muted,
        animationSpec = tween(200, easing = ControlEaseOut),
        label = "chipContent"
    )
    val baseStyle = MaterialTheme.typography.labelLarge

    Box(
        modifier = modifier
            .height(chipHeight)
            .clip(CircleShape)
            .background(container)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (textSize.isSpecified) baseStyle.copy(fontSize = textSize) else baseStyle,
            color = content,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Slider + ticks  (input.range and .ticks)
// ---------------------------------------------------------------------------------------------

/**
 * 48dp touch height, 6dp track (Accent up to the value, Track after), 24dp Text-coloured thumb
 * that grows 1.25x while held. Tap or drag; the value snaps to [step].
 */
@Composable
fun ControlSlider(
    value: Double,
    min: Double,
    max: Double,
    step: Double,
    onValueChange: (Double) -> Unit,
    description: String,
    stateText: String,
    modifier: Modifier = Modifier
) {
    val thumbPx = with(LocalDensity.current) { 24.dp.toPx() }
    var widthPx by remember { mutableStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }
    val latestOnChange by rememberUpdatedState(onValueChange)

    val thumbScale by animateFloatAsState(
        targetValue = if (pressed) 1.25f else 1f,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "thumbScale"
    )

    fun snap(v: Double): Double = (round(v / step) * step).coerceIn(min, max)

    val fraction = ((value - min) / (max - min)).toFloat().coerceIn(0f, 1f)

    fun valueAt(x: Float): Double {
        val usable = (widthPx - thumbPx).coerceAtLeast(1f)
        val f = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
        return snap(min + f * (max - min))
    }

    val ink = AppColors.Text

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    latestOnChange(valueAt(down.position.x))
                    try {
                        horizontalDrag(down.id) { change ->
                            latestOnChange(valueAt(change.position.x))
                            change.consume()
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
            .semantics {
                contentDescription = description
                stateDescription = stateText
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.toFloat(),
                    range = min.toFloat()..max.toFloat()
                )
                setProgress { target ->
                    latestOnChange(snap(target.toDouble()))
                    true
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(AppColors.Track)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(AppColors.Accent)
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset((fraction * (widthPx - thumbPx)).roundToInt(), 0) }
                .size(24.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .background(ink, CircleShape)
        )
    }
}

/** .ticks: 12/16 Medium muted, space-between, margin-top -6px. */
@Composable
fun ControlTicks(labels: List<String>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val pull = 6.dp.roundToPx()
                layout(placeable.width, placeable.height - pull) {
                    placeable.place(0, -pull)
                }
            },
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        labels.forEach { tick ->
            Text(
                text = tick,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = AppColors.Muted
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Group, rows and switch  (.group, .row, input.switch)
// ---------------------------------------------------------------------------------------------

/** .group: Surface, 20dp radius, 16dp side padding. */
@Composable
fun ControlGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.Md))
            .background(AppColors.Surface)
            .padding(horizontal = 16.dp),
        content = content
    )
}

/** .row: min 56dp, 12dp vertical padding, 16dp gap, optional hairline at the bottom edge. */
@Composable
fun ControlRow(
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val line = AppColors.Line
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .drawBehind {
                if (showDivider) {
                    val stroke = 1.dp.toPx()
                    drawRect(
                        color = line,
                        topLeft = Offset(0f, size.height - stroke),
                        size = Size(size.width, stroke)
                    )
                }
            }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

/** A whole row that toggles: label on the left, switch on the right. */
@Composable
fun ControlSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()

    ControlRow(
        modifier = modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            role = Role.Switch,
            onValueChange = onCheckedChange
        ),
        showDivider = showDivider
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Text,
            modifier = Modifier.weight(1f)
        )
        ControlSwitch(checked = checked, pressed = pressed)
    }
}

/** input.switch: 52 x 32, 24dp thumb at 4dp, travels 20dp, stretches to 1.2x while held. */
@Composable
private fun ControlSwitch(checked: Boolean, pressed: Boolean) {
    val track by animateColorAsState(
        targetValue = if (checked) AppColors.AccentFill else AppColors.Track,
        animationSpec = tween(200, easing = ControlEaseOut),
        label = "switchTrack"
    )
    val thumb by animateColorAsState(
        targetValue = if (checked) AppColors.OnAccent else AppColors.Muted,
        animationSpec = tween(200, easing = ControlEaseOut),
        label = "switchThumb"
    )
    val travel by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(200, easing = ControlEaseOut),
        label = "switchTravel"
    )
    val stretch by animateFloatAsState(
        targetValue = if (pressed) 1.2f else 1f,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "switchStretch"
    )

    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(track)
    ) {
        Box(
            modifier = Modifier
                .offset(x = 4.dp + travel, y = 4.dp)
                .size(24.dp)
                .graphicsLayer { scaleX = stretch }
                .background(thumb, CircleShape)
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Footer  (.foot: padding 16 20 28, .btn: 56dp pill, 15/20 Bold)
// ---------------------------------------------------------------------------------------------

@Composable
fun ControlFooter(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "footerScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .alpha(if (enabled) 1f else 0.4f)
                .clip(CircleShape)
                .background(AppColors.AccentFill)
                .clickable(
                    enabled = enabled,
                    interactionSource = source,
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
                color = AppColors.OnAccent
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Applying / Applied  (.btn.busy, the dimmed body, and the Export footer)
// ---------------------------------------------------------------------------------------------

/** While applying the screen stays visible but dim and untouchable (prototype: opacity .4, no pointer events). */
fun Modifier.controlBusy(isApplying: Boolean): Modifier =
    if (!isApplying) {
        this
    } else {
        this
            .alpha(0.4f)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
    }

/**
 * The footer of a tool screen in its three states, like the prototype:
 * Apply, then "Applying 64%" with a Cancel link, then Export once the result is shown.
 */
@Composable
fun ControlApplyFooter(
    isApplying: Boolean,
    progress: Float?,
    hasResult: Boolean,
    applyEnabled: Boolean,
    onApply: () -> Unit,
    onCancel: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
    applyText: String = "Apply",
    exportText: String = "Export"
) {
    if (!isApplying) {
        ControlFooter(
            text = if (hasResult) exportText else applyText,
            enabled = if (hasResult) true else applyEnabled,
            onClick = if (hasResult) onExport else onApply,
            modifier = modifier
        )
    } else {
        ControlBusyFooter(progress = progress, onCancel = onCancel, modifier = modifier)
    }
}

/**
 * The footer while a tool is applying: the "Applying 64%" pill and a Cancel link under it.
 * [label] and [cancelText] come from the screen (its own strings); the defaults are English.
 */
@Composable
fun ControlBusyFooter(
    progress: Float?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Applying",
    cancelText: String = "Cancel"
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ControlBusyButton(progress = progress, label = label)
        Text(
            text = cancelText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = AppColors.Muted,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onCancel
                )
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

/** .btn.busy: a pale pill with an AccentFill layer that grows with the progress, text on both. */
@Composable
fun ControlBusyButton(
    progress: Float?,
    label: String = "Applying"
) {
    val fraction = (progress ?: 0f).coerceIn(0f, 1f)
    val text = if (progress == null) {
        "$label\u2026"
    } else {
        "$label \u00B7 ${(fraction * 100).roundToInt()}%"
    }
    val labelStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(lerp(AppColors.Surface, AppColors.AccentFill, 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = labelStyle, color = AppColors.Text)

        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    clipRect(right = size.width * fraction) {
                        this@drawWithContent.drawContent()
                    }
                }
                .background(AppColors.AccentFill),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, style = labelStyle, color = AppColors.OnAccent)
        }
    }
}
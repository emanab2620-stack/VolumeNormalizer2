
package com.webscare.volumenormalizer.ui.equalize

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.ControlApplyFooter
import com.webscare.volumenormalizer.ui.components.AppChips
import com.webscare.volumenormalizer.ui.components.controlBusy
import com.webscare.volumenormalizer.ui.components.ControlEaseOut
import com.webscare.volumenormalizer.ui.components.ControlHeader
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.screenTint
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val MIN_GAIN_DB = -12
private const val MAX_GAIN_DB = 12
private const val BAND_COUNT = 5
private const val MINUS = "\u2212"

// Graph geometry from the prototype: 200dp of track, +12 at the top, -12 at the bottom.
private val GraphTrackHeight = 200.dp
private val GraphOverhang = 12.dp
private val GraphLabelGutter = 28.dp
private val TrackWidth = 4.dp
private val KnobSize = 24.dp

private val BandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "4 kHz", "14 kHz")

/** Presets with their band gains in dB (60 Hz, 230 Hz, 910 Hz, 4 kHz, 14 kHz). Custom has none. */
enum class EqualizePreset(val gainsDb: List<Double>?) {
    Flat(listOf(0.0, 0.0, 0.0, 0.0, 0.0)),
    BassBoost(listOf(6.0, 4.0, 1.0, 0.0, 0.0)),
    Vocal(listOf(-2.0, 1.0, 4.0, 3.0, 0.0)),
    Treble(listOf(0.0, 0.0, 1.0, 4.0, 6.0)),

    /** Not in the prototype's chip row; kept so older code that refers to it still compiles. */
    Warm(listOf(3.0, 2.0, 0.0, -1.0, -2.0)),
    Custom(null)
}

data class EqualizeSettings(
    val gains: List<Double> = List(BAND_COUNT) { 0.0 },
    val preset: EqualizePreset = EqualizePreset.Flat
)

/** Order shown in the prototype: Flat, Bass boost, Vocal, Treble, Custom. */
private val PRESET_ORDER = listOf(
    EqualizePreset.Flat,
    EqualizePreset.BassBoost,
    EqualizePreset.Vocal,
    EqualizePreset.Treble,
    EqualizePreset.Custom
)

private fun presetLabel(preset: EqualizePreset): String = when (preset) {
    EqualizePreset.Flat -> "Flat"
    EqualizePreset.BassBoost -> "Bass boost"
    EqualizePreset.Vocal -> "Vocal"
    EqualizePreset.Treble -> "Treble"
    EqualizePreset.Warm -> "Warm"
    EqualizePreset.Custom -> "Custom"
}

private fun gainText(gainDb: Int): String = when {
    gainDb > 0 -> "+$gainDb"
    gainDb < 0 -> "$MINUS${abs(gainDb)}"
    else -> "0"
}

private fun spokenGain(gainDb: Int): String = when {
    gainDb > 0 -> "plus $gainDb decibels"
    gainDb < 0 -> "minus ${abs(gainDb)} decibels"
    else -> "0 decibels"
}

@Composable
fun EqualizeRoute(
    fileName: String,
    settings: EqualizeSettings,
    onSettingsChange: (EqualizeSettings) -> Unit,
    onBack: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
    /** The prototype shows only the file name; kept so the existing call in App.kt still compiles. */
    fileDetails: String = "",
    isApplying: Boolean = false,
    applyProgress: Float? = null,
    onCancelApply: () -> Unit = {},
    /** The "Applied" block (Original / Equalized comparison). When set, the footer becomes Export. */
    result: (@Composable () -> Unit)? = null,
    onExportClick: () -> Unit = {}
) {
    EqualizeScreen(
        fileName = fileName,
        settings = settings,
        onBack = onBack,
        onPresetSelected = { preset ->
            onSettingsChange(
                settings.copy(
                    gains = preset.gainsDb ?: settings.gains,
                    preset = preset
                )
            )
        },
        onGainChanged = { index, gainDb ->
            val gains = settings.gains.toMutableList()
            gains[index] = gainDb.toDouble()
            onSettingsChange(
                settings.copy(
                    gains = gains,
                    preset = EqualizePreset.Custom
                )
            )
        },
        onApplyClick = onApply,
        isApplying = isApplying,
        applyProgress = applyProgress,
        onCancelApply = onCancelApply,
        result = result,
        onExportClick = onExportClick,
        modifier = modifier
    )
}

@Composable
fun EqualizeScreen(
    fileName: String,
    settings: EqualizeSettings,
    onBack: () -> Unit,
    onPresetSelected: (EqualizePreset) -> Unit,
    onGainChanged: (Int, Int) -> Unit,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier,
    isApplying: Boolean = false,
    applyProgress: Float? = null,
    onCancelApply: () -> Unit = {},
    result: (@Composable () -> Unit)? = null,
    onExportClick: () -> Unit = {}
) {
    var headerVisible by remember { mutableStateOf(false) }
    var chipsVisible by remember { mutableStateOf(false) }
    var graphVisible by remember { mutableStateOf(false) }
    var resultVisible by remember { mutableStateOf(false) }
    var footerVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        headerVisible = true
        delay(80)
        chipsVisible = true
        delay(90)
        graphVisible = true
        delay(90)
        resultVisible = true
        delay(90)
        footerVisible = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint()
    ) {
        AnimatedVisibility(
            visible = headerVisible,
            enter = fadeIn(tween(420)) + slideInVertically(
                initialOffsetY = { height -> height / 3 },
                animationSpec = tween(520)
            )
        ) {
            ControlHeader(title = "Equalize", subtitle = fileName, onBack = onBack)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .controlBusy(isApplying)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            AnimatedVisibility(
                visible = chipsVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                AppChips(
                    options = PRESET_ORDER.map { presetLabel(it) },
                    selectedIndex = PRESET_ORDER.indexOf(settings.preset),
                    onSelect = { index ->
                        onPresetSelected(PRESET_ORDER[index])
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    fill = false,
                    chipHorizontalPadding = 16
                )
            }

            AnimatedVisibility(
                visible = graphVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                EqualizerGraph(
                    gains = settings.gains,
                    onGainChanged = onGainChanged
                )
            }

            if (result != null) {
                AnimatedVisibility(
                    visible = resultVisible,
                    enter = fadeIn(tween(420)) + slideInVertically(
                        initialOffsetY = { height -> height / 3 },
                        animationSpec = tween(520)
                    )
                ) {
                    result()
                }
            }
        }

        AnimatedVisibility(
            visible = footerVisible,
            enter = fadeIn(tween(420)) + slideInVertically(
                initialOffsetY = { height -> height / 3 },
                animationSpec = tween(520)
            )
        ) {
            ControlApplyFooter(
                isApplying = isApplying,
                progress = applyProgress,
                hasResult = result != null,
                applyEnabled = settings.gains.any { it != 0.0 },
                onApply = onApplyClick,
                onCancel = onCancelApply,
                onExport = onExportClick
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Graph: dashed zero line, response curve, five vertical band sliders, values and frequencies
// ---------------------------------------------------------------------------------------------

@Composable
private fun EqualizerGraph(
    gains: List<Double>,
    onGainChanged: (Int, Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(GraphTrackHeight + GraphOverhang * 2)
        ) {
            GraphBackdrop(gains = gains)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = GraphLabelGutter)
            ) {
                gains.forEachIndexed { index, gain ->
                    EqBand(
                        gainDb = gain.roundToInt(),
                        label = BandLabels[index],
                        onGainChange = { onGainChanged(index, it) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = "+12",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.Muted,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = GraphOverhang - 8.dp)
            )

            Text(
                text = "$MINUS" + "12",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.Muted,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = GraphOverhang + GraphTrackHeight - 8.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = GraphLabelGutter)
        ) {
            gains.forEachIndexed { index, gain ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = gainText(gain.roundToInt()),
                        style = controlLabelStyle(),
                        color = AppColors.Accent,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = BandLabels[index],
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.Muted,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** The dashed 0 dB line and the smooth curve through the five band points. */
@Composable
private fun GraphBackdrop(gains: List<Double>) {
    val line = AppColors.Line
    val accent = AppColors.Accent

    Canvas(modifier = Modifier.fillMaxSize()) {
        val gutter = GraphLabelGutter.toPx()
        val plotWidth = size.width - gutter
        val columnWidth = plotWidth / BAND_COUNT
        val overhang = GraphOverhang.toPx()
        val trackHeight = GraphTrackHeight.toPx()

        fun yOf(gainDb: Double): Float =
            overhang + ((MAX_GAIN_DB - gainDb) / (MAX_GAIN_DB - MIN_GAIN_DB)).toFloat() * trackHeight

        val zeroY = overhang + trackHeight / 2f

        drawLine(
            color = line,
            start = Offset(0f, zeroY),
            end = Offset(plotWidth, zeroY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(4.dp.toPx(), 4.dp.toPx())
            )
        )

        // Band points, with the curve running on flat to both edges like the prototype.
        val points = buildList {
            add(Offset(0f, yOf(gains.first())))
            gains.forEachIndexed { index, gain ->
                add(Offset((index + 0.5f) * columnWidth, yOf(gain)))
            }
            add(Offset(plotWidth, yOf(gains.last())))
        }

        val curve = Path().apply {
            moveTo(points[0].x, points[0].y)

            for (i in 0 until points.size - 1) {
                val p0 = points[maxOf(i - 1, 0)]
                val p1 = points[i]
                val p2 = points[i + 1]
                val p3 = points[minOf(i + 2, points.size - 1)]

                val c1 = p1 + (p2 - p0) / 6f
                val c2 = p2 - (p3 - p1) / 6f

                cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
            }
        }

        drawPath(
            path = curve,
            color = accent,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * One band: 4dp track with an Accent fill from the 0 dB line to the knob, and a 24dp Text-coloured
 * knob that grows while held. Tap or drag anywhere in the column; values snap to whole dB.
 */
@Composable
private fun EqBand(
    gainDb: Int,
    label: String,
    onGainChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnChange by rememberUpdatedState(onGainChange)
    var pressed by remember { mutableStateOf(false) }

    val knobScale by animateFloatAsState(
        targetValue = if (pressed) 1.25f else 1f,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "eqKnobScale"
    )

    val zeroY = GraphOverhang + GraphTrackHeight / 2
    val centerY = GraphOverhang + GraphTrackHeight * ((MAX_GAIN_DB - gainDb) / 24f)
    val fillTop = minOf(zeroY, centerY)
    val fillHeight = maxOf(zeroY, centerY) - fillTop

    Box(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(Unit) {
                val top = GraphOverhang.toPx()
                val track = GraphTrackHeight.toPx()

                fun gainAt(y: Float): Int {
                    val f = ((y - top) / track).coerceIn(0f, 1f)
                    return (MAX_GAIN_DB - f * (MAX_GAIN_DB - MIN_GAIN_DB)).roundToInt()
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    latestOnChange(gainAt(down.position.y))

                    try {
                        verticalDrag(down.id) { change ->
                            latestOnChange(gainAt(change.position.y))
                            change.consume()
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
            .semantics {
                contentDescription = label
                stateDescription = spokenGain(gainDb)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = gainDb.toFloat(),
                    range = MIN_GAIN_DB.toFloat()..MAX_GAIN_DB.toFloat()
                )

                setProgress { target ->
                    latestOnChange(
                        target.roundToInt().coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
                    )
                    true
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .offset(y = GraphOverhang)
                .width(TrackWidth)
                .height(GraphTrackHeight)
                .clip(CircleShape)
                .background(AppColors.Track)
        )

        Box(
            modifier = Modifier
                .offset(y = fillTop)
                .width(TrackWidth)
                .height(fillHeight)
                .background(AppColors.Accent)
        )

        Box(
            modifier = Modifier
                .offset(y = centerY - KnobSize / 2)
                .size(KnobSize)
                .graphicsLayer {
                    scaleX = knobScale
                    scaleY = knobScale
                }
                .background(AppColors.Text, CircleShape)
        )
    }
}

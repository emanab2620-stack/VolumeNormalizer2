
package com.webscare.volumenormalizer.ui.boost

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.AnalysisState
import com.webscare.volumenormalizer.formatLufs
import com.webscare.volumenormalizer.planBoost
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.readoutUnit
import com.webscare.volumenormalizer.ui.components.AppChips
import com.webscare.volumenormalizer.ui.components.ControlBusyFooter
import com.webscare.volumenormalizer.ui.components.ControlEaseOut
import com.webscare.volumenormalizer.ui.components.ControlFooter
import com.webscare.volumenormalizer.ui.components.ControlGroup
import com.webscare.volumenormalizer.ui.components.ControlHeader
import com.webscare.volumenormalizer.ui.components.ControlSlider
import com.webscare.volumenormalizer.ui.components.ControlSwitchRow
import com.webscare.volumenormalizer.ui.components.ControlTicks
import com.webscare.volumenormalizer.ui.components.controlBusy
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.formatSigned
import com.webscare.volumenormalizer.ui.components.screenTint
import org.jetbrains.compose.resources.stringResource
import volumenormalizer.shared.generated.resources.Res
import volumenormalizer.shared.generated.resources.action_back
import volumenormalizer.shared.generated.resources.boost_analysis_failed
import volumenormalizer.shared.generated.resources.boost_analyzing
import volumenormalizer.shared.generated.resources.boost_apply
import volumenormalizer.shared.generated.resources.boost_applying
import volumenormalizer.shared.generated.resources.boost_cancel
import volumenormalizer.shared.generated.resources.boost_clipping_warning
import volumenormalizer.shared.generated.resources.boost_decrease
import volumenormalizer.shared.generated.resources.boost_export
import volumenormalizer.shared.generated.resources.boost_gain_label
import volumenormalizer.shared.generated.resources.boost_headroom_limited
import volumenormalizer.shared.generated.resources.boost_hiss_note
import volumenormalizer.shared.generated.resources.boost_increase
import volumenormalizer.shared.generated.resources.boost_max
import volumenormalizer.shared.generated.resources.boost_medium
import volumenormalizer.shared.generated.resources.boost_no_headroom
import volumenormalizer.shared.generated.resources.boost_peak_title
import volumenormalizer.shared.generated.resources.boost_slider_description
import volumenormalizer.shared.generated.resources.boost_strong
import volumenormalizer.shared.generated.resources.boost_subtle
import volumenormalizer.shared.generated.resources.boost_tick_max
import volumenormalizer.shared.generated.resources.boost_tick_mid
import volumenormalizer.shared.generated.resources.boost_tick_min
import volumenormalizer.shared.generated.resources.boost_tick_q1
import volumenormalizer.shared.generated.resources.boost_tick_q3
import volumenormalizer.shared.generated.resources.boost_title
import volumenormalizer.shared.generated.resources.boost_unit

private const val MIN_GAIN_DB = 0.0
private const val MAX_GAIN_DB = 12.0
private const val STEP_GAIN_DB = 0.5

private val LevelChipHeight = 34.dp
private val LevelChipTextSize = 13.sp
private const val LevelChipSidePadding = 4

enum class BoostLevel(val gainDb: Double) {
    Subtle(3.0),
    Medium(6.0),
    Strong(9.0),
    Max(12.0)
}

data class BoostSettings(
    val gainDb: Double = BoostLevel.Medium.gainDb,
    val peakProtection: Boolean = true
)

@Composable
fun BoostScreen(
    fileName: String,
    gainDb: Double,
    peakProtection: Boolean,
    analysis: AnalysisState,
    onBack: () -> Unit,
    onGainChanged: (Double) -> Unit,
    onLevelSelected: (BoostLevel) -> Unit,
    onPeakProtectionChange: (Boolean) -> Unit,
    onApplyClick: () -> Unit,
    isApplying: Boolean,
    applyProgress: Float?,
    onCancelApply: () -> Unit,
    result: (@Composable () -> Unit)?,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canApply = analysis is AnalysisState.Done && gainDb > 0
    val notes = boostNotes(gainDb, peakProtection, analysis)

    val scroll = rememberScrollState()
    val hasResult = result != null

    var headerVisible by remember { mutableStateOf(false) }
    var gainVisible by remember { mutableStateOf(false) }
    var chipsVisible by remember { mutableStateOf(false) }
    var optionsVisible by remember { mutableStateOf(false) }
    var resultStageReady by remember { mutableStateOf(false) }
    var footerVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        headerVisible = true
        kotlinx.coroutines.delay(80)
        gainVisible = true
        kotlinx.coroutines.delay(90)
        chipsVisible = true
        kotlinx.coroutines.delay(90)
        optionsVisible = true
        kotlinx.coroutines.delay(90)
        resultStageReady = true
        kotlinx.coroutines.delay(90)
        footerVisible = true
    }

    LaunchedEffect(hasResult) {
        if (hasResult) {
            withFrameNanos { }
            scroll.animateScrollTo(scroll.maxValue)
        }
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
            ControlHeader(
                title = stringResource(Res.string.boost_title),
                subtitle = fileName,
                onBack = onBack,
                backDescription = stringResource(Res.string.action_back)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .controlBusy(isApplying)
                .verticalScroll(scroll)
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            AnimatedVisibility(
                visible = gainVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                GainSection(
                    gainDb = gainDb,
                    onGainChanged = onGainChanged
                )
            }

            AnimatedVisibility(
                visible = chipsVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                AppChips(
                    options = BoostLevel.entries.map { levelLabel(it) },
                    selectedIndex = BoostLevel.entries.indexOfFirst {
                        it.gainDb == gainDb
                    },
                    onSelect = { index ->
                        onLevelSelected(BoostLevel.entries[index])
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fill = true,
                    chipHeight = LevelChipHeight,
                    chipTextSize = LevelChipTextSize,
                    chipHorizontalPadding = LevelChipSidePadding
                )
            }

            AnimatedVisibility(
                visible = optionsVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ControlGroup {
                        ControlSwitchRow(
                            title = stringResource(Res.string.boost_peak_title),
                            checked = peakProtection,
                            onCheckedChange = onPeakProtectionChange
                        )
                    }

                    notes.forEach { note ->
                        Text(
                            text = note,
                            style = controlLabelStyle(),
                            color = AppColors.Muted
                        )
                    }
                }
            }

            if (result != null) {
                AnimatedVisibility(
                    visible = resultStageReady,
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
            if (isApplying) {
                ControlBusyFooter(
                    progress = applyProgress,
                    onCancel = onCancelApply,
                    label = stringResource(Res.string.boost_applying),
                    cancelText = stringResource(Res.string.boost_cancel)
                )
            } else if (result != null) {
                ControlFooter(
                    text = stringResource(Res.string.boost_export),
                    enabled = true,
                    onClick = onExportClick
                )
            } else {
                ControlFooter(
                    text = stringResource(Res.string.boost_apply),
                    enabled = canApply,
                    onClick = onApplyClick
                )
            }
        }
    }
}

@Composable
private fun boostNotes(
    gainDb: Double,
    peakProtection: Boolean,
    analysis: AnalysisState
): List<String> {
    val metrics = (analysis as? AnalysisState.Done)?.metrics

    val plan = if (metrics != null && gainDb > 0) {
        planBoost(gainDb, metrics, peakProtection)
    } else {
        null
    }

    val statusNote: String? = when (analysis) {
        is AnalysisState.Analyzing ->
            stringResource(Res.string.boost_analyzing)

        is AnalysisState.Failed ->
            stringResource(Res.string.boost_analysis_failed)

        is AnalysisState.Done -> null
    }

    val limitNote: String? = if (plan != null && plan.limitedByPeak) {
        if (plan.appliedGainDb < 0.1) {
            stringResource(Res.string.boost_no_headroom)
        } else {
            stringResource(
                Res.string.boost_headroom_limited,
                formatLufs(plan.appliedGainDb)
            )
        }
    } else {
        null
    }

    val samplePeakDb = metrics?.samplePeakDbfs
    val willClip = !peakProtection &&
            samplePeakDb != null &&
            samplePeakDb + gainDb > 0.0

    return listOfNotNull(
        stringResource(Res.string.boost_hiss_note),
        statusNote,
        limitNote,
        if (willClip) {
            stringResource(Res.string.boost_clipping_warning)
        } else {
            null
        }
    )
}

@Composable
private fun levelLabel(level: BoostLevel): String = when (level) {
    BoostLevel.Subtle -> stringResource(Res.string.boost_subtle)
    BoostLevel.Medium -> stringResource(Res.string.boost_medium)
    BoostLevel.Strong -> stringResource(Res.string.boost_strong)
    BoostLevel.Max -> stringResource(Res.string.boost_max)
}

@Composable
private fun GainSection(
    gainDb: Double,
    onGainChanged: (Double) -> Unit
) {
    fun nudge(delta: Double) {
        onGainChanged(
            (gainDb + delta).coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        )
    }

    val valueText = formatSigned(gainDb, true)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(Res.string.boost_gain_label),
            style = controlLabelStyle(),
            color = AppColors.Muted
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.displayMedium,
                    color = AppColors.Accent,
                    modifier = Modifier.alignByBaseline()
                )

                Spacer(Modifier.width(6.dp))

                Text(
                    text = stringResource(Res.string.boost_unit),
                    style = MaterialTheme.typography.readoutUnit,
                    color = AppColors.Muted,
                    modifier = Modifier.alignByBaseline()
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StepButton(
                    description = stringResource(Res.string.boost_decrease),
                    plus = false,
                    onClick = { nudge(-STEP_GAIN_DB) }
                )

                StepButton(
                    description = stringResource(Res.string.boost_increase),
                    plus = true,
                    onClick = { nudge(STEP_GAIN_DB) }
                )
            }
        }

        ControlSlider(
            value = gainDb,
            min = MIN_GAIN_DB,
            max = MAX_GAIN_DB,
            step = STEP_GAIN_DB,
            onValueChange = onGainChanged,
            description = stringResource(Res.string.boost_slider_description),
            stateText = "$valueText ${stringResource(Res.string.boost_unit)}",
            modifier = Modifier.padding(top = 8.dp)
        )

        ControlTicks(
            labels = listOf(
                stringResource(Res.string.boost_tick_min),
                stringResource(Res.string.boost_tick_q1),
                stringResource(Res.string.boost_tick_mid),
                stringResource(Res.string.boost_tick_q3),
                stringResource(Res.string.boost_tick_max)
            )
        )
    }
}

@Composable
private fun StepButton(
    description: String,
    plus: Boolean,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()

    val background by animateColorAsState(
        targetValue = if (pressed) AppColors.Raised else AppColors.Surface,
        animationSpec = tween(100, easing = ControlEaseOut),
        label = "stepBackground"
    )

    val ink = AppColors.Text

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(background)
            .semantics {
                contentDescription = description
            }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val s = size.width / 24f

            val path = Path().apply {
                if (plus) {
                    moveTo(12f * s, 4f * s)
                    lineTo(12f * s, 20f * s)
                }

                moveTo(20f * s, 12f * s)
                lineTo(4f * s, 12f * s)
            }

            drawPath(
                path = path,
                color = ink,
                style = Stroke(
                    width = 1.75f * s,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

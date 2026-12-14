
package com.webscare.volumenormalizer.ui.normalize

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.AnalysisState
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.readoutUnit
import com.webscare.volumenormalizer.ui.components.AppChips
import com.webscare.volumenormalizer.ui.components.AppHeader
import com.webscare.volumenormalizer.ui.components.ControlApplyFooter
import com.webscare.volumenormalizer.ui.components.ControlGroup
import com.webscare.volumenormalizer.ui.components.ControlRow
import com.webscare.volumenormalizer.ui.components.ControlSlider
import com.webscare.volumenormalizer.ui.components.ControlSwitchRow
import com.webscare.volumenormalizer.ui.components.ControlTicks
import com.webscare.volumenormalizer.ui.components.controlBusy
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.formatSigned
import com.webscare.volumenormalizer.ui.components.screenTint
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_LUFS = -30.0
private const val MAX_LUFS = -6.0
private const val STEP_LUFS = 0.5
private const val MINUS = "\u2212"

enum class NormalizePreset(val defaultTargetLufs: Int?) {
    Podcast(-16),
    Music(-14),
    Voice(-16),
    Custom(null)
}

private val CEILINGS = listOf(-1.0, -2.0)

private val PRESET_ORDER = listOf(
    NormalizePreset.Voice,
    NormalizePreset.Podcast,
    NormalizePreset.Music,
    NormalizePreset.Custom
)

private fun presetLabel(preset: NormalizePreset): String = when (preset) {
    NormalizePreset.Voice -> "Speech"
    NormalizePreset.Podcast -> "Podcast"
    NormalizePreset.Music -> "Music"
    NormalizePreset.Custom -> "Custom"
}

@Composable
fun NormalizeScreen(
    fileName: String,
    preset: NormalizePreset,
    targetLufs: Double,
    peakProtection: Boolean,
    ceilingDbtp: Double,
    analysis: AnalysisState,
    canStart: Boolean,
    onBack: () -> Unit,
    onPresetSelected: (NormalizePreset) -> Unit,
    onTargetChanged: (Double) -> Unit,
    onPeakProtectionChange: (Boolean) -> Unit,
    onCeilingChange: (Double) -> Unit,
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
    var targetVisible by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(false) }
    var resultStageReady by remember { mutableStateOf(false) }
    var footerVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        headerVisible = true
        delay(80)

        chipsVisible = true
        delay(90)

        targetVisible = true
        delay(90)

        controlsVisible = true
        delay(90)

        resultStageReady = true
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
                initialOffsetY = { height -> -height / 3 },
                animationSpec = tween(520)
            )
        ) {
            AppHeader(
                title = "Normalize",
                subtitle = fileName,
                onBack = onBack
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .controlBusy(isApplying)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp
                ),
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
                    selectedIndex = PRESET_ORDER.indexOf(preset),
                    onSelect = { index ->
                        onPresetSelected(PRESET_ORDER[index])
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fill = true
                )
            }

            AnimatedVisibility(
                visible = targetVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                TargetSection(
                    targetLufs = targetLufs,
                    analysis = analysis,
                    onTargetChanged = onTargetChanged
                )
            }

            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                ControlGroup {
                    ControlSwitchRow(
                        title = "Limit true peak",
                        checked = peakProtection,
                        onCheckedChange = onPeakProtectionChange,
                        showDivider = true
                    )

                    ControlRow {
                        Text(
                            text = "Ceiling",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.Text,
                            modifier = Modifier.weight(1f)
                        )

                        AppChips(
                            options = CEILINGS.map {
                                "$MINUS${abs(it).roundToInt()} dBTP"
                            },
                            selectedIndex = CEILINGS.indexOf(ceilingDbtp),
                            onSelect = { index ->
                                onCeilingChange(CEILINGS[index])
                            },
                            fill = false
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
                    result.invoke()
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
                applyEnabled = canStart,
                onApply = onApplyClick,
                onCancel = onCancelApply,
                onExport = onExportClick
            )
        }
    }
}

@Composable
private fun TargetSection(
    targetLufs: Double,
    analysis: AnalysisState,
    onTargetChanged: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val measured = (analysis as? AnalysisState.Done)
        ?.metrics
        ?.integratedLufs

    val note = when {
        analysis is AnalysisState.Analyzing ->
            "Measuring this recording…"

        measured != null ->
            "Measured now ${formatSigned(measured, false)} LUFS, " +
                    "so about ${formatSigned(targetLufs - measured, true)} dB"

        else ->
            "Couldn't measure this recording's loudness"
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Target loudness",
            style = controlLabelStyle(),
            color = AppColors.Muted
        )

        Row {
            Text(
                text = formatSigned(targetLufs, false),
                style = MaterialTheme.typography.displayMedium,
                color = AppColors.Accent,
                modifier = Modifier.alignByBaseline()
            )

            Spacer(Modifier.width(6.dp))

            Text(
                text = "LUFS",
                style = MaterialTheme.typography.readoutUnit,
                color = AppColors.Muted,
                modifier = Modifier.alignByBaseline()
            )
        }

        Text(
            text = note,
            style = controlLabelStyle(),
            color = AppColors.Muted
        )

        ControlSlider(
            value = targetLufs,
            min = MIN_LUFS,
            max = MAX_LUFS,
            step = STEP_LUFS,
            onValueChange = onTargetChanged,
            description = "Target loudness in LUFS",
            stateText = "${formatSigned(targetLufs, false)} LUFS",
            modifier = Modifier.padding(top = 8.dp)
        )

        ControlTicks(
            labels = listOf("30", "24", "18", "12", "6").map {
                "$MINUS$it"
            }
        )
    }
}

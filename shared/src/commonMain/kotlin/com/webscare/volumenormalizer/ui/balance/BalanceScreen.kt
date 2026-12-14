
package com.webscare.volumenormalizer.ui.balance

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
import com.webscare.volumenormalizer.BalanceSettings
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.readoutUnit
import com.webscare.volumenormalizer.ui.components.AppChips
import com.webscare.volumenormalizer.ui.components.ControlApplyFooter
import com.webscare.volumenormalizer.ui.components.ControlGroup
import com.webscare.volumenormalizer.ui.components.ControlHeader
import com.webscare.volumenormalizer.ui.components.ControlSlider
import com.webscare.volumenormalizer.ui.components.ControlSwitchRow
import com.webscare.volumenormalizer.ui.components.ControlTicks
import com.webscare.volumenormalizer.ui.components.controlBusy
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.formatSigned
import com.webscare.volumenormalizer.ui.components.screenTint
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val MIN_PERCENT = 0.0
private const val MAX_PERCENT = 100.0
private const val STEP_PERCENT = 1.0

/**
 * Choosing a profile also sets a sensible starting intensity, as before.
 */
enum class BalanceProfile(val defaultPercent: Int) {
    Speech(65),
    Music(30),
    Mixed(45)
}

private fun profileLabel(profile: BalanceProfile): String = when (profile) {
    BalanceProfile.Speech -> "Speech"
    BalanceProfile.Music -> "Music"
    BalanceProfile.Mixed -> "Mixed"
}

/**
 * The prototype's model:
 * the loudness range left after balancing is range / (1 + intensity / 50).
 */
private fun remainingShare(percent: Int): Double =
    1.0 / (1.0 + percent / 50.0)

/**
 * Same wording thresholds as the prototype.
 */
private fun rangePhrase(percent: Int): String {
    val k = remainingShare(percent)

    return when {
        k > 0.9 -> "about the same"
        k > 0.6 -> "a little tighter"
        k > 0.4 -> "about half"
        else -> "much tighter"
    }
}

@Composable
fun BalanceRoute(
    fileName: String,
    settings: BalanceSettings,
    analysis: AnalysisState,
    onSettingsChange: (BalanceSettings) -> Unit,
    onBack: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Measured loudness range of the file in LU.
     * When null it is read from the analysis.
     */
    loudnessRangeLu: Double? = null,
    isApplying: Boolean = false,
    applyProgress: Float? = null,
    onCancelApply: () -> Unit = {},
    /**
     * The Applied block (Original / Balanced comparison).
     * When set, the footer becomes Export.
     */
    result: (@Composable () -> Unit)? = null,
    onExportClick: () -> Unit = {}
) {
    BalanceScreen(
        fileName = fileName,
        profile = settings.profile,
        intensity = settings.intensity,
        preservePeaks = settings.preservePeaks,
        naturalDynamics = settings.naturalDynamics,
        loudnessRangeLu = loudnessRangeLu
            ?: (analysis as? AnalysisState.Done)?.metrics?.loudnessRangeLu,
        canStart = analysis is AnalysisState.Done && settings.intensity > 0f,
        onBack = onBack,
        onProfileSelected = { profile ->
            onSettingsChange(
                settings.copy(
                    profile = profile,
                    intensity = profile.defaultPercent / 100f,
                    naturalDynamics = profile != BalanceProfile.Speech
                )
            )
        },
        onIntensityChanged = {
            onSettingsChange(settings.copy(intensity = it))
        },
        onPreservePeaksChange = {
            onSettingsChange(settings.copy(preservePeaks = it))
        },
        onNaturalDynamicsChange = {
            onSettingsChange(settings.copy(naturalDynamics = it))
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
fun BalanceScreen(
    fileName: String,
    profile: BalanceProfile,
    intensity: Float,
    preservePeaks: Boolean,
    naturalDynamics: Boolean,
    loudnessRangeLu: Double?,
    canStart: Boolean,
    onBack: () -> Unit,
    onProfileSelected: (BalanceProfile) -> Unit,
    onIntensityChanged: (Float) -> Unit,
    onPreservePeaksChange: (Boolean) -> Unit,
    onNaturalDynamicsChange: (Boolean) -> Unit,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier,
    isApplying: Boolean = false,
    applyProgress: Float? = null,
    onCancelApply: () -> Unit = {},
    result: (@Composable () -> Unit)? = null,
    onExportClick: () -> Unit = {}
) {
    val percent = (intensity * 100f).roundToInt()

    var headerVisible by remember { mutableStateOf(false) }
    var chipsVisible by remember { mutableStateOf(false) }
    var intensityVisible by remember { mutableStateOf(false) }
    var switchesVisible by remember { mutableStateOf(false) }
    var resultVisible by remember { mutableStateOf(false) }
    var footerVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        headerVisible = true
        delay(80)
        chipsVisible = true
        delay(90)
        intensityVisible = true
        delay(90)
        switchesVisible = true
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
            ControlHeader(
                title = "Balance",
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
                    options = BalanceProfile.entries.map { profileLabel(it) },
                    selectedIndex = BalanceProfile.entries.indexOf(profile),
                    onSelect = { index ->
                        onProfileSelected(BalanceProfile.entries[index])
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fill = true
                )
            }

            AnimatedVisibility(
                visible = intensityVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                IntensitySection(
                    percent = percent,
                    loudnessRangeLu = loudnessRangeLu,
                    onPercentChange = {
                        onIntensityChanged(it / 100f)
                    }
                )
            }

            AnimatedVisibility(
                visible = switchesVisible,
                enter = fadeIn(tween(420)) + slideInVertically(
                    initialOffsetY = { height -> height / 3 },
                    animationSpec = tween(520)
                )
            ) {
                ControlGroup {
                    ControlSwitchRow(
                        title = "Preserve peaks",
                        checked = preservePeaks,
                        onCheckedChange = onPreservePeaksChange,
                        showDivider = true
                    )

                    ControlSwitchRow(
                        title = "Natural dynamics",
                        checked = naturalDynamics,
                        onCheckedChange = onNaturalDynamicsChange
                    )
                }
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
                applyEnabled = canStart,
                onApply = onApplyClick,
                onCancel = onCancelApply,
                onExport = onExportClick
            )
        }
    }
}

/**
 * Intensity, the readout in LU, the "range now" line,
 * the slider and its Low / High ticks.
 *
 * With a measured range the readout and the line match the prototype exactly.
 * Without one the readout shows the intensity in percent
 * and the line only describes the effect.
 */
@Composable
private fun IntensitySection(
    percent: Int,
    loudnessRangeLu: Double?,
    onPercentChange: (Float) -> Unit
) {
    val phrase = rangePhrase(percent)

    val readout: String
    val unit: String
    val note: String

    if (loudnessRangeLu != null) {
        readout = formatSigned(
            loudnessRangeLu * remainingShare(percent),
            false
        )
        unit = "LU"
        note = "Loudness range now ${formatSigned(loudnessRangeLu, false)} LU, so $phrase"
    } else {
        readout = percent.toString()
        unit = "%"
        note = "Loudness range gets $phrase"
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Intensity",
            style = controlLabelStyle(),
            color = AppColors.Muted
        )

        Row {
            Text(
                text = readout,
                style = MaterialTheme.typography.displayMedium,
                color = AppColors.Accent,
                modifier = Modifier.alignByBaseline()
            )

            Spacer(Modifier.width(6.dp))

            Text(
                text = unit,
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
            value = percent.toDouble(),
            min = MIN_PERCENT,
            max = MAX_PERCENT,
            step = STEP_PERCENT,
            onValueChange = {
                onPercentChange(it.toFloat())
            },
            description = "Balance intensity, loudness range in LU",
            stateText = "$readout $unit",
            modifier = Modifier.padding(top = 8.dp)
        )

        ControlTicks(
            labels = listOf("Low", "High")
        )
    }
}

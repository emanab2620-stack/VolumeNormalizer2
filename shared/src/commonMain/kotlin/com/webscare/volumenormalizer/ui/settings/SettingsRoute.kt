package com.webscare.volumenormalizer.ui.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.LocalAdsController
import com.webscare.volumenormalizer.platform.rememberFolderPicker
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.ControlAppBar
import com.webscare.volumenormalizer.ui.components.ControlChoice
import com.webscare.volumenormalizer.ui.components.ControlDialog
import com.webscare.volumenormalizer.ui.components.ControlGroup
import com.webscare.volumenormalizer.ui.components.ControlRow
import com.webscare.volumenormalizer.ui.components.ControlSheet
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
enum class AppearanceOption {
    Light, Dark, System;

    fun currentTimeMillis() {
        TODO("Not yet implemented")
    }
}

private const val DEFAULT_FOLDER_LABEL = "Music / Volume Normalizer"

private const val PRESSED_SCALE = 0.97f

private val CARD_CORNER = 20.dp
private const val RIPPLE_ALPHA = 0.12f
private const val RIPPLE_EXPAND_MS = 400
private const val RIPPLE_FADE_MS = 250

private enum class SettingsSheet {
    Quality, SaveTo, Theme
}

private fun appearanceLabel(option: AppearanceOption): String = when (option) {
    AppearanceOption.System -> "System"
    AppearanceOption.Light -> "Light"
    AppearanceOption.Dark -> "Dark"
}

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onTakeTour: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onTermsClick: () -> Unit = {},
    onClearData: () -> Unit = {},
    versionName: String = "1.0.0"
) {
    SettingsScreen(
        onBack = onBack,
        modifier = modifier,
        onTakeTour = onTakeTour,
        onPrivacyClick = onPrivacyClick,
        onTermsClick = onTermsClick,
        onClearData = onClearData,
        versionName = versionName
    )
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onTakeTour: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onTermsClick: () -> Unit = {},
    onClearData: () -> Unit = {},
    versionName: String = "1.0.0"
) {
    var sheet by remember { mutableStateOf<SettingsSheet?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    // Ads: privacy options row tab dikhegi jab library kahe ke zaroori hai
    val ads = LocalAdsController.current
    val privacyOptionsRequired = remember { ads.isPrivacyOptionsRequired() }

    val folderPicker = rememberFolderPicker { picked ->
        if (picked != null) SettingsPrefs.saveFolder = picked
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ControlAppBar(title = "Settings", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 0.dp,
                        bottom = 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSection(title = "Output") {
                    SettingsCard {
                        SettingsRow(
                            title = "Quality",
                            value = "${SettingsPrefs.exportBitrateKbps} kbps",
                            onClick = { sheet = SettingsSheet.Quality },
                            showDivider = true
                        )

                        SettingsRow(
                            title = "Save to",
                            value = SettingsPrefs.saveFolder?.label
                                ?: DEFAULT_FOLDER_LABEL,
                            onClick = { sheet = SettingsSheet.SaveTo },
                            showDivider = true
                        )

                        SettingsRow(
                            title = "Theme",
                            value = appearanceLabel(SettingsPrefs.appearance),
                            onClick = { sheet = SettingsSheet.Theme }
                        )
                    }
                }

                SettingsSection(title = "Data") {
                    SettingsCard(rippleColor = AppColors.Danger) {
                        PressableRow(onClick = { confirmClear = true }) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Clear history and cache",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.Danger
                                )

                                Text(
                                    text = "Removes import history and temporary files. " +
                                            "Audio you saved is kept.",
                                    style = controlLabelStyle(),
                                    color = AppColors.Muted
                                )
                            }
                        }
                    }
                }

                SettingsSection(title = "About") {
                    SettingsCard {
                        SettingsRow(
                            title = "Show intro again",
                            onClick = onTakeTour,
                            showDivider = true
                        )

                        if (privacyOptionsRequired) {
                            SettingsRow(
                                title = "Privacy options",
                                onClick = { ads.showPrivacyOptions() },
                                showDivider = true
                            )
                        }

                        SettingsRow(
                            title = "Privacy policy",
                            onClick = onPrivacyClick,
                            showDivider = true
                        )

                        SettingsRow(
                            title = "Terms of use",
                            onClick = onTermsClick
                        )
                    }

                    Text(
                        text = "Version $versionName",
                        style = controlLabelStyle(),
                        color = AppColors.Muted,
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp
                        )
                    )
                }
            }
        }

        when (sheet) {
            SettingsSheet.Quality -> ControlSheet(
                title = "Quality",
                onDismiss = { sheet = null }
            ) {
                ControlChoice(
                    label = "128 kbps",
                    selected = SettingsPrefs.exportBitrateKbps == 128,
                    onClick = {
                        SettingsPrefs.exportBitrateKbps = 128
                    }
                )

                ControlChoice(
                    label = "192 kbps",
                    selected = SettingsPrefs.exportBitrateKbps == 192,
                    onClick = {
                        SettingsPrefs.exportBitrateKbps = 192
                    }
                )

                ControlChoice(
                    label = "256 kbps",
                    selected = SettingsPrefs.exportBitrateKbps == 256,
                    onClick = {
                        SettingsPrefs.exportBitrateKbps = 256
                    }
                )

                ControlChoice(
                    label = "320 kbps",
                    selected = SettingsPrefs.exportBitrateKbps == 320,
                    onClick = {
                        SettingsPrefs.exportBitrateKbps = 320
                    }
                )
            }

            SettingsSheet.SaveTo -> ControlSheet(
                title = "Save to",
                onDismiss = { sheet = null }
            ) {
                val folder = SettingsPrefs.saveFolder

                ControlChoice(
                    label = DEFAULT_FOLDER_LABEL,
                    selected = folder == null,
                    onClick = {
                        SettingsPrefs.saveFolder = null
                    }
                )

                if (folder != null) {
                    ControlChoice(
                        label = folder.label,
                        selected = true,
                        onClick = { }
                    )
                }

                ControlChoice(
                    label = "Choose folder…",
                    selected = false,
                    onClick = {
                        sheet = null
                        // Folder picker se wapas aane par return_app_open nahi dikhna chahiye
                        ads.suppressNextReturnAppOpen()
                        folderPicker.launch()
                    }
                )
            }

            SettingsSheet.Theme -> ControlSheet(
                title = "Theme",
                onDismiss = { sheet = null }
            ) {
                listOf(
                    AppearanceOption.System,
                    AppearanceOption.Light,
                    AppearanceOption.Dark
                ).forEach { option ->
                    ControlChoice(
                        label = appearanceLabel(option),
                        selected = SettingsPrefs.appearance == option,
                        onClick = {
                            SettingsPrefs.appearance = option
                        }
                    )
                }
            }

            null -> Unit
        }

        if (confirmClear) {
            ControlDialog(
                title = "Clear history and cache?",
                text = "This removes your import history and temporary audio. " +
                        "Files you saved stay where they are.",
                confirmLabel = "Clear",
                dismissLabel = "Cancel",
                danger = true,
                onConfirm = {
                    confirmClear = false
                    onClearData()
                },
                onDismiss = {
                    confirmClear = false
                }
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = controlLabelStyle(),
            color = AppColors.Muted
        )
        content()
    }
}

@Stable
private class PressRipple {
    val progress = Animatable(0f)
    val fade = Animatable(0f)
    var center by mutableStateOf(Offset.Zero)
    var top by mutableStateOf(0f)
    var bottom by mutableStateOf(0f)
    var origin: Offset = Offset.Zero
}

private val LocalCardRipple = compositionLocalOf<PressRipple?> { null }

private fun DrawScope.drawCardRipple(ripple: PressRipple, color: Color) {
    val fade = ripple.fade.value
    if (fade <= 0f) return

    val center = ripple.center
    val rowTop = ripple.top.coerceIn(0f, size.height)
    val rowBottom = ripple.bottom.coerceIn(rowTop, size.height)

    val reach = hypot(
        max(center.x, size.width - center.x),
        max(center.y - rowTop, rowBottom - center.y)
    )

    val corner = CARD_CORNER.toPx()
    val shape = Path().apply {
        addRoundRect(
            RoundRect(0f, 0f, size.width, size.height, CornerRadius(corner, corner))
        )
    }

    clipPath(shape) {
        clipRect(left = 0f, top = rowTop, right = size.width, bottom = rowBottom) {
            drawCircle(
                color = color.copy(alpha = RIPPLE_ALPHA * fade),
                radius = reach * ripple.progress.value,
                center = center
            )
        }
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    rippleColor: Color = AppColors.Text,
    content: @Composable () -> Unit
) {
    val ripple = remember { PressRipple() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                ripple.origin = it.positionInRoot()
            }
            .drawWithContent {
                drawContent()
                drawCardRipple(ripple, rippleColor)
            }
    ) {
        CompositionLocalProvider(LocalCardRipple provides ripple) {
            ControlGroup {
                content()
            }
        }
    }
}

@Composable
private fun PressableRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val cardRipple = LocalCardRipple.current
    var rowOrigin by remember { mutableStateOf(Offset.Zero) }
    var rowHeight by remember { mutableStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) PRESSED_SCALE else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "rowPressScale"
    )

    LaunchedEffect(source, cardRipple) {
        val ripple = cardRipple ?: return@LaunchedEffect

        coroutineScope {
            var expand: Job? = null
            var fadeOut: Job? = null

            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        expand?.cancel()
                        fadeOut?.cancel()

                        ripple.center =
                            interaction.pressPosition + rowOrigin - ripple.origin
                        ripple.top = rowOrigin.y - ripple.origin.y
                        ripple.bottom = ripple.top + rowHeight
                        ripple.progress.snapTo(0f)
                        ripple.fade.snapTo(1f)

                        expand = launch {
                            ripple.progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = RIPPLE_EXPAND_MS,
                                    easing = FastOutSlowInEasing
                                )
                            )
                        }
                    }

                    is PressInteraction.Release,
                    is PressInteraction.Cancel -> {
                        val running = expand

                        fadeOut = launch {
                            running?.join()
                            ripple.fade.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = RIPPLE_FADE_MS
                                )
                            )
                        }
                    }

                    else -> Unit
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                rowOrigin = it.positionInRoot()
                rowHeight = it.size.height.toFloat()
            }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        ControlRow(showDivider = false) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                content()
            }
        }

        if (showDivider) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AppColors.Muted.copy(alpha = 0.2f))
            )
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    showDivider: Boolean = false
) {
    PressableRow(
        onClick = onClick,
        modifier = modifier,
        showDivider = showDivider
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Text,
            modifier = Modifier.weight(1f)
        )

        if (value != null) {
            Text(
                text = value,
                style = controlLabelStyle(),
                color = AppColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp)
            )
        }

        RowChevron()
    }
}

@Composable
private fun RowChevron() {
    val ink: Color = AppColors.Muted

    Canvas(modifier = Modifier.size(24.dp)) {
        val s = size.width / 24f

        val path = Path().apply {
            moveTo(9.00005f * s, 6f * s)
            cubicTo(
                9.00005f * s, 6f * s,
                15f * s, 10.4189f * s,
                15f * s, 12f * s
            )
            cubicTo(
                15f * s, 13.5812f * s,
                9f * s, 18f * s,
                9f * s, 18f * s
            )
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
package com.webscare.volumenormalizer.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.theme.AppColors
import kotlinx.coroutines.launch

// How long a sheet or dialog takes to come in and to go away (milliseconds).
private const val OVERLAY_IN_MS = 280
private const val OVERLAY_OUT_MS = 200

@Composable
fun ControlAppBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backDescription: String = "Back"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 56.dp)
            .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ControlBackButton(onClick = onBack, description = backDescription)

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.Text
        )
    }
}

@Composable
fun ControlBackBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backDescription: String = "Back"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 56.dp)
            .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ControlBackButton(onClick = onBack, description = backDescription)
    }
}

private fun Modifier.absorbTaps(): Modifier =
    pointerInput(Unit) {
        detectTapGestures { }
    }

/** The dark layer behind a dialog. [amount] (0..1) fades it in and out; tapping it dismisses. */
@Composable
private fun Scrim(amount: () -> Float, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = amount() }
            .background(AppColors.Scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    )
}

/** The dark layer behind a sheet. [amount] (0..1) fades it in and out; tapping it does nothing. */
@Composable
private fun SheetScrim(amount: () -> Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = amount() }
            .background(AppColors.Scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    )
}

/**
 * A bottom sheet. It slides up while the dark layer behind it fades in. The close button slides
 * it down first and only then tells the caller ([onDismiss]) to remove it.
 */
@Composable
fun ControlSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(OVERLAY_IN_MS, easing = ControlEaseOut)
        )
    }

    val close: () -> Unit = {
        if (!closing) {
            closing = true

            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(OVERLAY_OUT_MS, easing = FastOutLinearInEasing)
                )
                onDismiss()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SheetScrim(amount = { progress.value })

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    // starts fully below the screen and slides up into place
                    translationY = (1f - progress.value) * size.height
                }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(AppColors.Surface)
                .absorbTaps()
                .navigationBarsPadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 32.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(32.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(AppColors.Grab)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.Text,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember {
                                MutableInteractionSource()
                            },
                            indication = null,
                            role = Role.Button,
                            onClick = close
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "×",
                        style = MaterialTheme.typography.titleLarge,
                        color = AppColors.Muted
                    )
                }
            }

            Column(content = content)
        }
    }
}

@Composable
fun ControlChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = AppColors.Accent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = null,
                onClick = onClick
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = AppColors.Text,
            modifier = Modifier.weight(1f)
        )

        if (selected) {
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
        }
    }
}

@Composable
fun ControlDialog(
    title: String,
    text: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(OVERLAY_IN_MS - 60, easing = ControlEaseOut)
        )
    }

    fun finish(action: () -> Unit) {
        if (!closing) {
            closing = true

            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(OVERLAY_OUT_MS - 40, easing = FastOutLinearInEasing)
                )
                action()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scrim(
            amount = { progress.value },
            onDismiss = { finish(onDismiss) }
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val shown = progress.value
                    val scale = 0.92f + 0.08f * shown

                    alpha = shown
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(28.dp))
                .background(AppColors.DialogFill)
                .absorbTaps()
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 24.dp,
                    bottom = 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Text
            )

            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.Muted
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(
                    4.dp,
                    Alignment.End
                )
            ) {
                ControlTextButton(
                    label = dismissLabel,
                    color = AppColors.Accent,
                    onClick = { finish(onDismiss) }
                )

                ControlTextButton(
                    label = confirmLabel,
                    color = if (danger) AppColors.Danger else AppColors.Accent,
                    onClick = { finish(onConfirm) }
                )
            }
        }
    }
}

@Composable
private fun ControlTextButton(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
    }
}

@Composable
fun ControlDialog(
    title: String,
    body: String,
    secondaryText: String,
    onSecondary: () -> Unit,
    actionText: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionDanger: Boolean = false
) {
    ControlDialog(
        title = title,
        text = body,
        confirmLabel = actionText,
        dismissLabel = secondaryText,
        onConfirm = onAction,
        onDismiss = onSecondary,
        modifier = modifier,
        danger = actionDanger
    )
}
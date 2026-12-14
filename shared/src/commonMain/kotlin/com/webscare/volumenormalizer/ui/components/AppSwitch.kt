package com.webscare.volumenormalizer.ui.components



import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors

/**
 * Prototype input.switch: 52x32 pill, 24dp thumb with 4dp inset.
 *  off: Track background, Muted thumb
 *  on : AccentFill background, OnAccent thumb moved 20dp
 * While pressed the thumb stretches to 1.2x wide (scale 1.2 1).
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val thumbOffset by animateDpAsState(if (checked) 20.dp else 0.dp, tween(200), label = "switch_offset")
    val track by animateColorAsState(
        if (checked) AppColors.AccentFill else AppColors.Track, tween(200), label = "switch_track"
    )
    val thumb by animateColorAsState(
        if (checked) AppColors.OnAccent else AppColors.Muted, tween(200), label = "switch_thumb"
    )
    val stretch by animateFloatAsState(if (pressed) 1.2f else 1f, tween(100), label = "switch_stretch")

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(track)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .graphicsLayer { scaleX = stretch }
                .background(thumb, CircleShape)
        )
    }
}
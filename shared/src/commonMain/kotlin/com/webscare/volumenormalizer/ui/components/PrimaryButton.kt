package com.webscare.volumenormalizer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.theme.AppColors

/**
 * Prototype .btn: 56dp tall pill, AccentFill background, OnAccent text 15/20 bold, gap 8,
 * scales to 0.98 while pressed.
 *
 * fullWidth = true  -> .btn (width 100%)
 * fullWidth = false -> .btn.pill (width auto, padding 0 24 0 18) as on Home
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    fullWidth: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "primary_button_scale"
    )

    val container = if (enabled) AppColors.AccentFill else AppColors.AccentFill.copy(alpha = 0.3f)
    val content = if (enabled) AppColors.OnAccent else AppColors.OnAccent.copy(alpha = 0.6f)

    val label = MaterialTheme.typography.labelLarge.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold
    )

    Row(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(container)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .then(if (fullWidth) Modifier else Modifier.padding(start = 18.dp, end = 24.dp)),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingContent?.invoke()

        if (subtitle == null) {
            Text(text = text, style = label, color = content)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = text, style = label, color = content, textAlign = TextAlign.Center)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = content.copy(alpha = content.alpha * 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }

        trailingContent?.invoke()
    }
}
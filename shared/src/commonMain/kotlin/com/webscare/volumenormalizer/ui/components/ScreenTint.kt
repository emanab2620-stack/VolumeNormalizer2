package com.webscare.volumenormalizer.ui.components



import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors

/**
 * Prototype .screen.tint:
 *   radial-gradient(130% 380px at 50% 0, glow, transparent) over the page background.
 * That is an ellipse centred on the top edge: horizontal radius 130% of the width, vertical radius
 * 380px. Compose gradients are circular, so a circle is drawn and squashed vertically.
 *
 * Use it after the background:  Modifier.background(AppColors.Background).screenTint()
 */
fun Modifier.screenTint(): Modifier = drawBehind {
    val radiusX = size.width * 1.3f
    val radiusY = 380.dp.toPx()
    val center = Offset(size.width / 2f, 0f)
    val glow = AppColors.TintGlow

    withTransform({
        scale(scaleX = 1f, scaleY = radiusY / radiusX, pivot = center)
    }) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(glow, glow.copy(alpha = 0f)),
                center = center,
                radius = radiusX
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, radiusX)
        )
    }
}
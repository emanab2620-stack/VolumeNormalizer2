package com.webscare.volumenormalizer.ui.components



import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors
import kotlin.math.roundToInt

private val ThumbSize = 24.dp

/**
 * Prototype input.range: 48dp touch height, 6dp track (Track colour) with the part up to the
 * value filled in Accent, and a 24dp thumb in the Text colour that grows to 1.25x while held.
 * Tap anywhere or drag; values snap to whole numbers.
 */
@Composable
fun AppSlider(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier
) {
    val thumbPx = with(LocalDensity.current) { ThumbSize.toPx() }
    var widthPx by remember { mutableStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    val latestOnChange by rememberUpdatedState(onValueChange)
    val thumbScale by animateFloatAsState(if (held) 1.25f else 1f, tween(100), label = "thumb_scale")

    fun valueAt(x: Float): Int {
        val usable = (widthPx - thumbPx).coerceAtLeast(1f)
        val fraction = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
        return (min + fraction * (max - min)).roundToInt()
    }

    val fraction = ((value - min).toFloat() / (max - min)).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(min, max) {
                detectTapGestures(
                    onPress = {
                        held = true
                        tryAwaitRelease()
                        held = false
                    },
                    onTap = { offset -> latestOnChange(valueAt(offset.x)) }
                )
            }
            .pointerInput(min, max) {
                detectHorizontalDragGestures(
                    onDragStart = { held = true },
                    onDragEnd = { held = false },
                    onDragCancel = { held = false }
                ) { change, _ ->
                    change.consume()
                    latestOnChange(valueAt(change.position.x))
                }
            }
            .semantics {
                contentDescription = description
                stateDescription = value.toString()
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(AppColors.Track)
        )
        // Filled part: rounded on the left, straight edge at the value (like the CSS gradient stop)
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(6.dp)
                .clip(RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50))
                .background(AppColors.Accent)
        )
        // Thumb
        Box(
            modifier = Modifier
                .offset { IntOffset((fraction * (widthPx - thumbPx)).roundToInt(), 0) }
                .size(ThumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .background(AppColors.Text, CircleShape)
        )
    }
}

/** Prototype .ticks: the scale labels under a slider (12/16, medium, Muted, pulled up by 6dp). */
@Composable
fun SliderTicks(labels: List<String>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .offset(y = (-6).dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        labels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = AppColors.Muted
            )
        }
    }
}
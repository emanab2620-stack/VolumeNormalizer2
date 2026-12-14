package com.webscare.volumenormalizer.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.screenTint

private const val SPLASH_TITLE = "Volume Normalizer"
private const val SPLASH_TAGLINE = "Clearer audio. Better listening."

/**
 * Splash: five bars that breathe, the app name and one line of text,
 * centred with 24dp between the bars and the text and 4dp between the two text lines.
 *
 * Ads ke liye: splash ab fixed delay ya tap se nahi nikalti. [onContinue] screen dikhte hi
 * ek baar chalta hai; App.kt usme consent + splash_app_open ad chalati hai aur splash se
 * sirf us ad ke callback mein nikalti hai (ad na ho / fail ho / timeout ho tab bhi callback aata hai).
 */
@Composable
fun SplashScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnContinue by rememberUpdatedState(onContinue)
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            currentOnContinue()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
    ) {
        SplashBars(color = AppColors.Accent)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = SPLASH_TITLE,
                style = MaterialTheme.typography.titleLarge,
                color = AppColors.Text
            )
            Text(
                text = SPLASH_TAGLINE,
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Muted
            )
        }
    }
}

/**
 * Prototype .splash-bars: the logo (SVG viewBox 34x32, shown at 51x48) where every bar scales
 * vertically between 0.25 and 1 around its own centre, 900ms ease-in-out, back and forth forever.
 * The bars start at different points of the cycle (CSS delays 0, -300, -600, -150, -450 ms).
 */
@Composable
private fun SplashBars(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "splash_bars")

    // Same order as the five bars: left to right.
    val phaseMillis = listOf(0, 300, 600, 150, 450)
    val scales = phaseMillis.map { phase ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(phase, StartOffsetType.FastForward)
            ),
            label = "splash_bar"
        )
    }

    // x, y and height in viewBox units; every bar is 4 wide with a corner radius of 2.
    val bars = listOf(
        Triple(0f, 11f, 10f),
        Triple(7.5f, 5f, 22f),
        Triple(15f, 0f, 32f),
        Triple(22.5f, 5f, 22f),
        Triple(30f, 11f, 10f)
    )

    Canvas(modifier = modifier.size(width = 51.dp, height = 48.dp)) {
        val s = size.width / 34f

        bars.forEachIndexed { index, (x, y, h) ->
            val center = Offset((x + 2f) * s, (y + h / 2f) * s)
            withTransform({ scale(scaleX = 1f, scaleY = scales[index].value, pivot = center) }) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x * s, y * s),
                    size = Size(4f * s, h * s),
                    cornerRadius = CornerRadius(2f * s, 2f * s)
                )
            }
        }
    }
}
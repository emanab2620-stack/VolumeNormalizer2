package com.webscare.volumenormalizer.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Prototype timing: --stagger 40ms, --fast 100ms (a tick fading in), --knob 600ms (the pointer turn).
private const val STAGGER_MS = 40f
private const val TICK_FADE_MS = 100f
private const val POINTER_TURN_MS = 600f
private const val LIT_TICKS = 15
private const val INTRO_MS = (LIT_TICKS - 1) * STAGGER_MS + TICK_FADE_MS

private val EaseOut = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * The volume knob behind the Home headline (prototype .hero-knob, SVG viewBox 300x300, shown at
 * 240dp). Geometry is copied from the SVG:
 *  - disc r=108 (Surface) and inner disc r=88 (DialInner)
 *  - 40 outer ticks from 135 deg every 6.75 deg, r 124 to 132 (every 5th one longer, to 138),
 *    stroke 3, Track colour; the first 15 are lit in Accent
 *  - 60 ring ticks every 6 deg, r 96 to 104, stroke 2, Line colour
 *  - pointer r 56 to 76, stroke 6, Accent, ending at 230 deg
 * Angles are in SVG space (0 = right, clockwise).
 *
 * Motion, as in the prototype: the lit ticks fade in one after another (40ms apart, 100ms each)
 * while the pointer turns 95 degrees (600ms, ease-out). It plays whenever Home appears, and again
 * every time [replayKey] changes (Home bumps it on each tap of a button).
 */
@Composable
fun VolumeDial(
    modifier: Modifier = Modifier,
    replayKey: Int = 0
) {
    // Milliseconds into the intro; 0 = nothing lit, pointer at its start
    val elapsed = remember { Animatable(0f) }

    LaunchedEffect(replayKey) {
        elapsed.snapTo(0f)
        elapsed.animateTo(
            targetValue = INTRO_MS,
            animationSpec = tween(durationMillis = INTRO_MS.toInt(), easing = LinearEasing)
        )
    }

    val surface = AppColors.Surface
    val inner = AppColors.DialInner
    val track = AppColors.Track
    val line = AppColors.Line
    val accent = AppColors.Accent

    Canvas(modifier = modifier.requiredSize(240.dp)) {
        val s = size.width / 300f
        val center = Offset(150f * s, 150f * s)
        val now = elapsed.value

        fun point(radius: Float, degrees: Float): Offset {
            val a = (degrees * (PI / 180.0)).toFloat()
            return Offset(center.x + radius * s * cos(a), center.y + radius * s * sin(a))
        }

        fun outerTick(index: Int, color: Color) {
            val deg = 135f + index * 6.75f
            val outer = if (index % 5 == 0) 138f else 132f
            drawLine(color, point(124f, deg), point(outer, deg), strokeWidth = 3f * s, cap = StrokeCap.Round)
        }

        drawCircle(surface, radius = 108f * s, center = center)

        for (i in 0 until 40) outerTick(i, track) // UPDATED: 0..40 changed to 0 until 40 for exact 270-degree arc

        // Each lit tick fades in 40ms after the one before it
        for (i in 0 until LIT_TICKS) {
            val fade = EaseOut.transform(((now - i * STAGGER_MS) / TICK_FADE_MS).coerceIn(0f, 1f))
            if (fade > 0f) outerTick(i, accent.copy(alpha = fade))
        }

        for (i in 0 until 60) {
            val deg = i * 6f
            drawLine(line, point(96f, deg), point(104f, deg), strokeWidth = 2f * s, cap = StrokeCap.Round)
        }

        drawCircle(inner, radius = 88f * s, center = center)

        val turn = EaseOut.transform((now / POINTER_TURN_MS).coerceIn(0f, 1f))
        val pointerDeg = 135f + turn * 95f
        drawLine(accent, point(56f, pointerDeg), point(76f, pointerDeg), strokeWidth = 6f * s, cap = StrokeCap.Round)
    }
}
package com.webscare.volumenormalizer.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.russhwolf.settings.Settings
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.readoutUnit
import com.webscare.volumenormalizer.ui.components.ControlEaseOut
import com.webscare.volumenormalizer.ui.components.controlLabelStyle
import com.webscare.volumenormalizer.ui.components.screenTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val STEPS = 3
private const val MINUS = "\u2212"
private val ArtMax = 340.dp

// ---------------------------------------------------------------------------------------------
// Animation settings
// ---------------------------------------------------------------------------------------------

private const val KNOB_START_DEGREES = -135f
private const val KNOB_TARGET_DEGREES = -40f
private const val KNOB_SWEEP_MS = 1500

private const val POP_SCALE = 0.30f
private const val POP_ELEVATION = 12f
private const val POP_IN_MS = 320
private const val POP_OUT_MS = 240

private val PopOvershoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

// SVG path data
private val NormalizePaths = listOf(
    "M9 3V21", "M6 7V17", "M12 6V18", "M15 9L15 15", "M18 7L18 17", "M21 11L21 13", "M3 11L3 13"
)
private val BoostPaths = listOf(
    "M14 14.8135V9.18646C14 6.04126 14 4.46866 13.0747 4.0773C12.1494 3.68593 11.0603 4.79793 8.88232 7.02192C7.75439 8.17365 7.11085 8.42869 5.50604 8.42869C4.10257 8.42869 3.40084 8.42869 2.89675 8.77262C1.85035 9.48655 2.00852 10.882 2.00852 12C2.00852 13.118 1.85035 14.5134 2.89675 15.2274C3.40084 15.5713 4.10257 15.5713 5.50604 15.5713C7.11085 15.5713 7.75439 15.8264 8.88232 16.9781C11.0603 19.2021 12.1494 20.3141 13.0747 19.9227C14 19.5313 14 17.9587 14 14.8135Z",
    "M17 9C17.6254 9.81968 18 10.8634 18 12C18 13.1366 17.6254 14.1803 17 15",
    "M20 7C21.2508 8.36613 22 10.1057 22 12C22 13.8943 21.2508 15.6339 20 17"
)
private val BalancePaths = listOf(
    "M16.5 8.00232C17.3439 8.00232 18.3179 7.91895 18.799 8.75232C19 9.10039 19 9.5677 19 10.5023V13.5023C19 14.4369 19 14.9042 18.799 15.2523C18.3179 16.0857 17.3439 16.0023 16.5 16.0023C15.6561 16.0023 14.6821 16.0857 14.201 15.2523C14 14.9042 14 14.4369 14 13.5023L14 10.5023C14 9.5677 14 9.10039 14.201 8.75232C14.6821 7.91895 15.6561 8.00232 16.5 8.00232Z",
    "M7.5 4.00232C8.34389 4.00232 9.31789 3.91895 9.79904 4.75232C10 5.10039 10 5.5677 10 6.50232L10 17.5023C10 18.4369 10 18.9042 9.79904 19.2523C9.31789 20.0857 8.34389 20.0023 7.5 20.0023C6.65611 20.0023 5.68211 20.0857 5.20096 19.2523C5 18.9042 5 18.4369 5 17.5023L5 6.50232C5 5.5677 5 5.10039 5.20096 4.75232C5.68211 3.91895 6.65611 4.00232 7.5 4.00232Z",
    "M5 12H2", "M14 12L10 12", "M22 12L19 12"
)
private val EqualizePaths = listOf(
    "M4.99994 3.00006V10.0001",
    "M2.99994 14.0001H4.99994M4.99994 14.0001H6.99994M4.99994 14.0001V21.0001",
    "M9.99994 9.00006H11.9999M11.9999 9.00006H13.9999M11.9999 9.00006V3.00006",
    "M16.9999 16.0001H18.9999M18.9999 16.0001H20.9999M18.9999 16.0001V21.0001",
    "M11.9999 13.0001V21.0001",
    "M18.9999 3.00006V12.0001"
)

private val ShieldPaths = listOf(
    "M12 2.8L19.5 5.6V11.4C19.5 16.2 16.2 19.4 12 21.2C7.8 19.4 4.5 16.2 4.5 11.4V5.6Z",
    "M8.7 12L11 14.3L15.5 9.7"
)
private val OfflinePaths = listOf(
    "M2 8.8C5.9 5.4 11 4.3 15.6 5.6",
    "M5.5 12.2C7.9 10.1 11 9.4 13.8 10.1",
    "M9 15.7C10.1 14.9 11.4 14.7 12.6 15",
    "M12 19H12.01",
    "M3 3L21 21"
)

private const val SHIELD_PATH = "M170 44L256 76V162C256 226 220 270 170 296C120 270 84 226 84 162V76Z"

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { STEPS })
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    val isLast = page == STEPS - 1

    val knobPointer = remember { Animatable(KNOB_START_DEGREES) }
    val toolPops = remember { List(4) { Animatable(0f) } }
    val privateBase = remember { Animatable(0f) }
    val privateBadges = remember { List(2) { Animatable(0f) } }

    // UPDATED: Animation triggers EVERY TIME the page changes
    LaunchedEffect(page) {
        when (page) {
            0 -> playKnobSweep(knobPointer)
            1 -> playToolHighlights(toolPops)
            2 -> playPrivateIntro(privateBase, privateBadges)
        }
    }

    val finish = {
        OnboardingState.seen = true
        onFinish()
    }

    fun goTo(index: Int) {
        scope.launch { pagerState.animateScrollToPage(index) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 56.dp)
                .padding(end = 20.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isLast) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.Muted,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = finish
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val artSide = (maxHeight - 200.dp)
                .coerceIn(180.dp, ArtMax)
                .coerceAtMost(maxWidth - 40.dp)

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { index ->
                SlideContent(
                    index = index,
                    artSide = artSide,
                    knobPointer = { knobPointer.value },
                    toolPop = { dot -> toolPops[dot].value },
                    privateBase = { privateBase.value },
                    privateBadge = { badge -> privateBadges[badge].value }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Dots(count = STEPS, selected = page, onSelect = { goTo(it) })

            if (isLast) {
                Box(
                    modifier = Modifier
                        .height(56.dp)
                        .clip(CircleShape)
                        .background(AppColors.AccentFill)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = finish
                        )
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Get started",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AppColors.OnAccent
                    )
                }
            } else {
                NextButton(onClick = { goTo(page + 1) })
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Animations (UPDATED: "Disappear → Pause → Redraw" pattern on ALL screens)
// ---------------------------------------------------------------------------------------------

/**
 * Slide 1: Pehle pointer start position (-135°) par smoothly wapis aata hai (gaib hota hai),
 * phir pause, phir -16 LUFS (-40°) tak sweep karta hai.
 */
private suspend fun playKnobSweep(pointer: Animatable<Float, AnimationVector1D>) {
    // Step 1: Reset to start position visibly (disappear effect)
    pointer.animateTo(
        targetValue = KNOB_START_DEGREES,
        animationSpec = tween(durationMillis = 250, easing = ControlEaseOut)
    )
    // Step 2: Pause so user sees the reset
    delay(200)
    // Step 3: Sweep to -16 LUFS target
    pointer.animateTo(
        targetValue = KNOB_TARGET_DEGREES,
        animationSpec = tween(durationMillis = KNOB_SWEEP_MS, easing = FastOutSlowInEasing)
    )
}

/**
 * Slide 2: Pehle saare circles 0 par fade out hote hain (gaib), phir pause, phir infinite loop
 * mein ek ek karke highlight hote hain.
 */
private suspend fun playToolHighlights(pops: List<Animatable<Float, AnimationVector1D>>) {
    // Step 1: All circles fade to zero (disappear)
    pops.forEach {
        it.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 250, easing = ControlEaseOut)
        )
    }
    // Step 2: Pause
    delay(200)
    // Step 3: Loop the highlights continuously
    val order = listOf(3, 0, 1, 2)
    while (true) {
        order.forEach { dot ->
            pops[dot].animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = POP_IN_MS, easing = PopOvershoot)
            )
            delay(500)
            pops[dot].animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = POP_OUT_MS, easing = ControlEaseOut)
            )
            delay(200)
        }
    }
}

/**
 * Slide 3: Pehle shield aur badges sab 0 par fade out (gaib), phir pause, phir smoothly
 * scale-up aur pop-in hote hain.
 */
private suspend fun playPrivateIntro(
    base: Animatable<Float, AnimationVector1D>,
    badges: List<Animatable<Float, AnimationVector1D>>
) {
    // Step 1: Everything fades to zero (disappear)
    base.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 250, easing = ControlEaseOut)
    )
    badges.forEach {
        it.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 250, easing = ControlEaseOut)
        )
    }
    // Step 2: Pause
    delay(200)
    // Step 3: Animate in smoothly
    base.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650, easing = ControlEaseOut)
    )
    delay(100)
    badges.forEach { badge ->
        badge.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = POP_IN_MS + 60, easing = PopOvershoot)
        )
        delay(120)
    }
}

// ---------------------------------------------------------------------------------------------
// Slides & Pictures
// ---------------------------------------------------------------------------------------------

@Composable
private fun SlideContent(
    index: Int,
    artSide: Dp,
    knobPointer: () -> Float,
    toolPop: (Int) -> Float,
    privateBase: () -> Float,
    privateBadge: (Int) -> Float
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (index) {
                0 -> KnobArt(side = artSide, pointer = knobPointer)
                1 -> ToolsArt(side = artSide, pop = toolPop)
                else -> PrivateArt(side = artSide, base = privateBase, badge = privateBadge)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = slideTitle(index),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.64).sp
                ),
                color = AppColors.Text
            )
            Text(
                text = slideBody(index),
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Muted,
                modifier = Modifier.widthIn(max = 310.dp)
            )
        }
    }
}

@Composable
private fun slideTitle(index: Int): AnnotatedString {
    val accent = SpanStyle(color = AppColors.Accent)
    return buildAnnotatedString {
        when (index) {
            0 -> {
                append("Loud or quiet,\none ")
                withStyle(accent) { append("volume") }
                append(".")
            }
            1 -> {
                append("Four ")
                withStyle(accent) { append("tools") }
                append(",\none tap each.")
            }
            else -> {
                append("Your audio\nstays ")
                withStyle(accent) { append("private") }
                append(".")
            }
        }
    }
}

@Composable
private fun slideBody(index: Int): AnnotatedString = buildAnnotatedString {
    when (index) {
        0 -> append("Peaks come down, quiet parts come up. No more reaching for the volume.")
        1 -> {
            withStyle(SpanStyle(color = AppColors.Accent)) { append("Normalize") }
            append(", ")
            withStyle(SpanStyle(color = AppColors.ToolBoost)) { append("Boost") }
            append(", ")
            withStyle(SpanStyle(color = AppColors.ToolBalance)) { append("Balance") }
            append(" or ")
            withStyle(SpanStyle(color = AppColors.ToolPurple)) { append("Equalize") }
            append(". Hear the change before you save.")
        }
        else -> append("Everything runs on your phone. Your original file is never touched.")
    }
}

@Composable
private fun KnobArt(side: Dp, pointer: () -> Float) {
    val track = AppColors.Track
    val accent = AppColors.Accent
    val line = AppColors.Line
    val disc = AppColors.Surface
    val inner = AppColors.DialInner

    Box(
        modifier = Modifier.size(side),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.width / 300f
            val centre = Offset(150f * s, 150f * s)

            fun polar(radians: Double, radius: Float) = Offset(
                centre.x + (sin(radians) * radius * s).toFloat(),
                centre.y - (cos(radians) * radius * s).toFloat()
            )

            val pointerDegrees = pointer().toDouble()

            for (i in 0..40) {
                val degrees = -135.0 + i * 6.75
                val radians = degrees * PI / 180.0
                drawLine(
                    color = if (degrees <= pointerDegrees) accent else track,
                    start = polar(radians, 124f),
                    end = polar(radians, 138f),
                    strokeWidth = 3f * s,
                    cap = StrokeCap.Round
                )
            }

            drawCircle(color = disc, radius = 108f * s, center = centre)

            for (i in 0 until 60) {
                val radians = i * 6.0 * PI / 180.0
                drawLine(
                    color = line,
                    start = polar(radians, 96f),
                    end = polar(radians, 104f),
                    strokeWidth = 2f * s,
                    cap = StrokeCap.Round
                )
            }

            drawCircle(color = inner, radius = 88f * s, center = centre)

            val pointerRadians = pointerDegrees * PI / 180.0
            drawLine(
                color = accent,
                start = polar(pointerRadians, 56f),
                end = polar(pointerRadians, 76f),
                strokeWidth = 6f * s,
                cap = StrokeCap.Round
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Target", style = controlLabelStyle(), color = AppColors.Muted)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${MINUS}16",
                    style = MaterialTheme.typography.displayMedium,
                    color = AppColors.Accent,
                    modifier = Modifier.alignByBaseline()
                )
                Text(
                    text = "LUFS",
                    style = MaterialTheme.typography.readoutUnit,
                    color = AppColors.Muted,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .alignByBaseline()
                )
            }
        }
    }
}

@Composable
private fun ToolsArt(side: Dp, pop: (Int) -> Float) {
    val ring = AppColors.Line
    val track = AppColors.Track
    val disc = AppColors.Surface
    val accent = AppColors.Accent
    val barHeights = listOf(16f, 32f, 48f, 32f, 16f)

    Box(modifier = Modifier.size(side)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.width / 340f
            val centre = Offset(170f * s, 170f * s)

            drawCircle(
                color = ring,
                radius = 164f * s,
                center = centre,
                style = Stroke(
                    width = 1.5f * s,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * s, 8f * s))
                )
            )
            drawCircle(color = track, radius = 120f * s, center = centre, style = Stroke(width = 1.5f * s))
            drawCircle(color = disc, radius = 60f * s, center = centre)

            barHeights.forEachIndexed { i, h ->
                drawRoundRect(
                    color = accent,
                    topLeft = Offset((143f + 12f * i) * s, (170f - h / 2f) * s),
                    size = Size(6f * s, h * s),
                    cornerRadius = CornerRadius(3f * s)
                )
            }
        }

        ToolDot(side, 85f, 85f, AppColors.Accent, NormalizePaths, pop = { pop(0) })
        ToolDot(side, 255f, 85f, AppColors.ToolBoost, BoostPaths, pop = { pop(1) })
        ToolDot(side, 255f, 255f, AppColors.ToolBalance, BalancePaths, pop = { pop(2) })
        ToolDot(side, 85f, 255f, AppColors.ToolPurple, EqualizePaths, pop = { pop(3) })
    }
}

@Composable
private fun PrivateArt(side: Dp, base: () -> Float, badge: (Int) -> Float) {
    val ring = AppColors.Line
    val disc = AppColors.Surface
    val accent = AppColors.Accent
    val barHeights = listOf(20f, 36f, 52f, 64f, 52f, 36f, 20f)
    val shield = remember { PathParser().parsePathString(SHIELD_PATH).toPath() }

    Box(modifier = Modifier.size(side)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val shown = base()
                    val scale = 0.8f + 0.2f * shown
                    scaleX = scale
                    scaleY = scale
                    alpha = shown.coerceIn(0f, 1f)
                }
        ) {
            val s = this.size.width / 340f

            drawCircle(
                color = ring,
                radius = 164f * s,
                center = Offset(170f * s, 170f * s),
                style = Stroke(
                    width = 1.5f * s,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * s, 8f * s))
                )
            )

            withTransform({ scale(s, s, pivot = Offset.Zero) }) {
                drawPath(path = shield, color = disc)
                drawPath(
                    path = shield,
                    color = accent,
                    style = Stroke(width = 2f, join = StrokeJoin.Round)
                )
            }

            barHeights.forEachIndexed { i, h ->
                drawRoundRect(
                    color = accent,
                    topLeft = Offset((131f + 12f * i) * s, (166f - h / 2f) * s),
                    size = Size(6f * s, h * s),
                    cornerRadius = CornerRadius(3f * s)
                )
            }
        }

        ToolDot(side, 248f, 258f, accent, ShieldPaths, appear = { badge(0) })
        ToolDot(side, 92f, 70f, accent, OfflinePaths, appear = { badge(1) })
    }
}

@Composable
private fun ToolDot(
    side: Dp,
    x: Float,
    y: Float,
    tint: Color,
    paths: List<String>,
    pop: () -> Float = { 0f },
    appear: () -> Float = { 1f }
) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    val surface = AppColors.Surface
    val glyphOnTint = if (tint.luminance() > 0.5f) Color(0xFF0B1220) else Color.White

    Box(
        modifier = Modifier
            .offset(x = side * (x / 340f) - 24.dp, y = side * (y / 340f) - 24.dp)
            .size(48.dp)
            .graphicsLayer {
                val out = pop().coerceAtLeast(0f)
                val shown = appear().coerceAtLeast(0f)
                val scale = shown * (1f + POP_SCALE * out)

                scaleX = scale
                scaleY = scale
                alpha = shown.coerceIn(0f, 1f)

                shadowElevation = POP_ELEVATION.dp.toPx() * out
                shape = CircleShape
                clip = false
                ambientShadowColor = tint
                spotShadowColor = tint
            }
            .drawBehind {
                val out = pop().coerceIn(0f, 1f)
                drawCircle(color = lerp(surface, tint, out))
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val out = pop().coerceIn(0f, 1f)
            drawStrokePaths(parsed, lerp(tint, glyphOnTint, out), strokeWidth = 1.75f)
        }
    }
}

private fun DrawScope.drawStrokePaths(paths: List<Path>, color: Color, strokeWidth: Float) {
    val s = size.width / 24f
    withTransform({ scale(s, s, pivot = Offset.Zero) }) {
        paths.forEach { path ->
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Dots and the Next button
// ---------------------------------------------------------------------------------------------

@Composable
private fun Dots(count: Int, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.semantics { contentDescription = "Step ${selected + 1} of $count" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until count) {
            val isSelected = index == selected
            val width by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 8.dp,
                animationSpec = tween(durationMillis = 200, easing = ControlEaseOut),
                label = "dotWidth$index"
            )

            Box(
                modifier = Modifier
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) AppColors.Accent else AppColors.Track)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onSelect(index) }
                    )
            )
        }
    }
}

@Composable
private fun NextButton(onClick: () -> Unit) {
    val ink = AppColors.OnAccent

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(AppColors.AccentFill)
            .semantics { contentDescription = "Next" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val s = size.width / 24f
            val chevron = Path().apply {
                moveTo(9.00005f * s, 6f * s)
                cubicTo(9.00005f * s, 6f * s, 15f * s, 10.4189f * s, 15f * s, 12f * s)
                cubicTo(15f * s, 13.5812f * s, 9f * s, 18f * s, 9f * s, 18f * s)
            }
            drawPath(
                path = chevron,
                color = ink,
                style = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Onboarding State
// ---------------------------------------------------------------------------------------------

object OnboardingState {
    private val settings = Settings()

    var seen: Boolean
        get() = settings.getBoolean("onboarding_seen", false)
        set(value) = settings.putBoolean("onboarding_seen", value)
}
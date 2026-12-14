package com.webscare.volumenormalizer.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.AppIcons
import com.webscare.volumenormalizer.ui.components.FileRow
import com.webscare.volumenormalizer.ui.components.PrimaryButton
import com.webscare.volumenormalizer.ui.components.screenTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import volumenormalizer.shared.generated.resources.Res
import volumenormalizer.shared.generated.resources.home_hero_body
import volumenormalizer.shared.generated.resources.home_hero_line1
import volumenormalizer.shared.generated.resources.home_hero_line2
import volumenormalizer.shared.generated.resources.home_recent
import volumenormalizer.shared.generated.resources.home_see_all
import volumenormalizer.shared.generated.resources.home_select_audio
import volumenormalizer.shared.generated.resources.tool_balance
import volumenormalizer.shared.generated.resources.tool_batch
import volumenormalizer.shared.generated.resources.tool_boost

private const val RECENT_EMPTY_TITLE = "No recent files"
private const val RECENT_EMPTY_TEXT = "Files you open show up here."

// Push-in effect of the round tool buttons: the icon shrinks inside its circle while pressed.
private const val TOOL_ICON_PRESSED_SCALE = 0.78f

// The three round buttons next to "Select audio": one size, and the same gap between all of them.
private val ToolCircleSize = 44.dp
private val ToolIconSize = 22.dp
private val HeroRowGap = 8.dp

// Top bar: the My files and Settings buttons keep the 48dp touch size, the icon inside is smaller.
private val TopBarIconSize = 22.dp
private val TopBarExtraTop = 10.dp

// Prototype: the dial is 240dp, its top is 4dp above the hero and its right edge sticks out 120dp
// past the screen padding, so exactly half of it is on screen.
private val DialSize = 240.dp
private val DialOverhang = 120.dp

// Prototype --stagger and the pop-soft animation of the four hero buttons.
private const val STAGGER_MS = 40L
private val SpringSnappy = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

enum class HomeTool { Normalize, Boost, Balance, Batch }

/** A file in the Recent list: [id] identifies it, [title] and [meta] ("MP3 · 3:42") are what is shown. */
data class HomeRecentFile(
    val id: String,
    val title: String,
    val meta: String
)

// Icons of the top bar, 24 x 24 view box (copied from the prototype)
private val FilesIconPaths = listOf(
    "M13.6656 6.49446H16C18.8284 6.49446 20.2426 6.49446 21.1213 7.37314C22 8.25182 22 9.66603 22 12.4945V14.5C22 17.3284 22 18.7426 21.1213 19.6213C20.2426 20.5 18.8284 20.5 16 20.5H8C5.17157 20.5 3.75736 20.5 2.87868 19.6213C2 18.7426 2 17.3284 2 14.5V8.99183C2 6.65409 2 5.48521 2.61604 4.67881C2.7778 4.46706 2.96706 4.2778 3.17881 4.11604C3.98521 3.5 5.15409 3.5 7.49183 3.5C8.16633 3.5 8.50358 3.5 8.81392 3.60442C8.8976 3.63257 8.97932 3.66623 9.05854 3.70518C9.35239 3.84965 9.59179 4.08719 10.0706 4.56227L10.8483 5.33389C11.4254 5.9066 11.714 6.19295 12.08 6.3437C12.446 6.49446 12.8525 6.49446 13.6656 6.49446Z"
)
private val SettingsIconPaths = listOf(
    "M15.5 12C15.5 13.933 13.933 15.5 12 15.5C10.067 15.5 8.5 13.933 8.5 12C8.5 10.067 10.067 8.5 12 8.5C13.933 8.5 15.5 10.067 15.5 12Z",
    "M21.011 14.0965C21.5329 13.9558 21.7939 13.8854 21.8969 13.7508C22 13.6163 22 13.3998 22 12.9669V11.0332C22 10.6003 22 10.3838 21.8969 10.2493C21.7938 10.1147 21.5329 10.0443 21.011 9.90358C19.0606 9.37759 17.8399 7.33851 18.3433 5.40087C18.4817 4.86799 18.5509 4.60156 18.4848 4.44529C18.4187 4.28902 18.2291 4.18134 17.8497 3.96596L16.125 2.98673C15.7528 2.77539 15.5667 2.66972 15.3997 2.69222C15.2326 2.71472 15.0442 2.90273 14.6672 3.27873C13.208 4.73448 10.7936 4.73442 9.33434 3.27864C8.95743 2.90263 8.76898 2.71463 8.60193 2.69212C8.43489 2.66962 8.24877 2.77529 7.87653 2.98663L6.15184 3.96587C5.77253 4.18123 5.58287 4.28891 5.51678 4.44515C5.45068 4.6014 5.51987 4.86787 5.65825 5.4008C6.16137 7.3385 4.93972 9.37763 2.98902 9.9036C2.46712 10.0443 2.20617 10.1147 2.10308 10.2492C2 10.3838 2 10.6003 2 11.0332V12.9669C2 13.3998 2 13.6163 2.10308 13.7508C2.20615 13.8854 2.46711 13.9558 2.98902 14.0965C4.9394 14.6225 6.16008 16.6616 5.65672 18.5992C5.51829 19.1321 5.44907 19.3985 5.51516 19.5548C5.58126 19.7111 5.77092 19.8188 6.15025 20.0341L7.87495 21.0134C8.24721 21.2247 8.43334 21.3304 8.6004 21.3079C8.76746 21.2854 8.95588 21.0973 9.33271 20.7213C10.7927 19.2644 13.2088 19.2643 14.6689 20.7212C15.0457 21.0973 15.2341 21.2853 15.4012 21.3078C15.5682 21.3303 15.7544 21.2246 16.1266 21.0133L17.8513 20.034C18.2307 19.8187 18.4204 19.711 18.4864 19.5547C18.5525 19.3984 18.4833 19.132 18.3448 18.5991C17.8412 16.6616 19.0609 14.6226 21.011 14.0965Z"
)

@Composable
fun HomeScreen(
    onSelectAudio: () -> Unit,
    onToolClick: (HomeTool) -> Unit,
    onMyFiles: () -> Unit,
    onSettings: () -> Unit,
    onRecentClick: (HomeRecentFile) -> Unit,
    recentFiles: List<HomeRecentFile> = emptyList(),
    modifier: Modifier = Modifier
) {
    var dialPlays by remember { mutableStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint()
    ) {
        HomeTopBar(
            onMyFiles = onMyFiles,
            onSettings = onSettings
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(40.dp)
        ) {
            Hero(
                dialPlays = dialPlays,
                onSelectAudio = {
                    dialPlays += 1
                    onSelectAudio()
                },
                onToolClick = { tool ->
                    dialPlays += 1
                    onToolClick(tool)
                }
            )

            RecentSection(
                recentFiles = recentFiles,
                onSeeAll = onMyFiles,
                onRecentClick = onRecentClick
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Top bar
// ---------------------------------------------------------------------------------------------

@Composable
private fun HomeTopBar(
    onMyFiles: () -> Unit,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = TopBarExtraTop, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BrandBars(modifier = Modifier.padding(end = 4.dp))

        Text(
            text = "Volume Normalizer",
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.Text,
            modifier = Modifier.weight(1f)
        )

        TopBarButton(paths = FilesIconPaths, description = "My files", onClick = onMyFiles)
        TopBarButton(paths = SettingsIconPaths, description = "Settings", onClick = onSettings)
    }
}

/** The five rounded bars of the logo (prototype SVG 34 x 32, shown at 22 x 20). */
@Composable
private fun BrandBars(modifier: Modifier = Modifier) {
    // UPDATED: AccentFill ki bajaye Accent use kiya taake "one volume" jaisa proper green ho
    val color = AppColors.Accent

    Canvas(modifier = modifier.size(width = 22.dp, height = 20.dp)) {
        val s = size.width / 34f
        val bars = listOf(
            Triple(0f, 11f, 10f),
            Triple(7.5f, 5f, 22f),
            Triple(15f, 0f, 32f),
            Triple(22.5f, 5f, 22f),
            Triple(30f, 11f, 10f)
        )
        bars.forEach { (x, y, h) ->
            drawRoundRect(
                color = color,
                topLeft = Offset(x * s, y * s),
                size = Size(4f * s, h * s),
                cornerRadius = CornerRadius(2f * s)
            )
        }
    }
}

@Composable
private fun TopBarButton(
    paths: List<String>,
    description: String,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) AppColors.Raised else Color.Transparent,
        animationSpec = tween(100, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)),
        label = "topBarButtonBackground"
    )
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    val ink = AppColors.Text

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(background)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(TopBarIconSize)) {
            drawStrokePaths(parsed, ink, strokeWidth = 1.75f)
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
// Hero
// ---------------------------------------------------------------------------------------------

@Composable
private fun Hero(
    dialPlays: Int,
    onSelectAudio: () -> Unit,
    onToolClick: (HomeTool) -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        VolumeDial(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = DialOverhang, y = (-4).dp),
            replayKey = dialPlays
        )

        Column(modifier = Modifier.padding(top = 48.dp, bottom = 4.dp)) {
            Text(
                text = buildAnnotatedString {
                    append(stringResource(Res.string.home_hero_line1))
                    append("\n")
                    withStyle(SpanStyle(color = AppColors.Accent)) {
                        append(stringResource(Res.string.home_hero_line2))
                    }
                },
                style = MaterialTheme.typography.displaySmall,
                color = AppColors.Text
            )

            Text(
                text = stringResource(Res.string.home_hero_body),
                modifier = Modifier
                    .padding(top = 16.dp)
                    .widthIn(max = 200.dp), // UPDATED: Width thori choti ki taake dial se proper gap aa jaye
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Muted
            )

            Row(
                modifier = Modifier.padding(top = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(HeroRowGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .height(ToolCircleSize) // UPDATED: Height ko circles (44.dp) ke barabar force kar diya
                        .popIn(0)
                ) {
                    PrimaryButton(
                        text = stringResource(Res.string.home_select_audio),
                        onClick = onSelectAudio,
                        fullWidth = false,
                        leadingContent = {
                            Icon(
                                imageVector = AppIcons.Plus,
                                contentDescription = null,
                                tint = AppColors.OnAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    )
                }

                RoundToolButton(
                    icon = AppIcons.Boost,
                    tint = AppColors.ToolBoost,
                    contentDescription = stringResource(Res.string.tool_boost),
                    onClick = { onToolClick(HomeTool.Boost) },
                    modifier = Modifier.popIn(1)
                )

                RoundToolButton(
                    icon = AppIcons.Balance,
                    tint = AppColors.ToolBalance,
                    contentDescription = stringResource(Res.string.tool_balance),
                    onClick = { onToolClick(HomeTool.Balance) },
                    modifier = Modifier.popIn(2)
                )

                RoundToolButton(
                    icon = AppIcons.Batch,
                    tint = AppColors.ToolPurple,
                    contentDescription = stringResource(Res.string.tool_batch),
                    onClick = { onToolClick(HomeTool.Batch) },
                    modifier = Modifier.popIn(3)
                )
            }
        }
    }
}

@Composable
private fun Modifier.popIn(index: Int): Modifier {
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(STAGGER_MS * 3 + STAGGER_MS * index)
        launch { alpha.animateTo(1f, tween(200)) }
        scale.animateTo(1f, tween(200, easing = SpringSnappy))
    }

    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }
}

@Composable
private fun RoundToolButton(
    icon: ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val iconScale by animateFloatAsState(
        targetValue = if (pressed) TOOL_ICON_PRESSED_SCALE else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "toolIconPress"
    )

    Box(
        modifier = modifier
            .requiredSize(ToolCircleSize)
            .clip(CircleShape)
            .background(AppColors.Surface)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tint.copy(alpha = 0.12f)),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(ToolIconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Recent Section
// ---------------------------------------------------------------------------------------------

@Composable
private fun RecentSection(
    recentFiles: List<HomeRecentFile>,
    onSeeAll: () -> Unit,
    onRecentClick: (HomeRecentFile) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.home_recent),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = AppColors.Muted
            )

            if (recentFiles.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onSeeAll
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = stringResource(Res.string.home_see_all),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = AppColors.Accent
                    )
                }
            }
        }

        if (recentFiles.isEmpty()) {
            RecentEmptyState()
        } else {
            recentFiles.forEachIndexed { index, file ->
                FileRow(
                    title = file.title,
                    meta = file.meta,
                    onClick = { onRecentClick(file) },
                    showDivider = index != recentFiles.lastIndex
                )
            }
        }
    }
}

@Composable
private fun RecentEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Surface)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(AppColors.Raised),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Waveform,
                contentDescription = null,
                tint = AppColors.Accent,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = RECENT_EMPTY_TITLE,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.Text,
            textAlign = TextAlign.Center
        )

        Text(
            text = RECENT_EMPTY_TEXT,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Muted,
            textAlign = TextAlign.Center
        )
    }
}
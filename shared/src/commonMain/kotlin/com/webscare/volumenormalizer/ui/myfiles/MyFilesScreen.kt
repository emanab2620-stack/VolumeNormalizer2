package com.webscare.volumenormalizer.ui.myfiles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.LocalAdsController
import com.webscare.volumenormalizer.platform.rememberAudioPlayer
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.AppBottomSheet
import com.webscare.volumenormalizer.ui.components.AppDialog
import com.webscare.volumenormalizer.ui.components.AppIconButton
import com.webscare.volumenormalizer.ui.components.AppIcons
import com.webscare.volumenormalizer.ui.components.AppLargeHeader
import com.webscare.volumenormalizer.ui.components.AppNameField
import com.webscare.volumenormalizer.ui.components.PrimaryButton
import com.webscare.volumenormalizer.ui.components.SheetActionRow
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val FILES_TITLE = "My files"
private const val FILES_TODAY = "Today"
private const val FILES_EMPTY_TITLE = "Nothing saved yet"
private const val FILES_EMPTY_TEXT = "Files you save show up here."
private const val FILES_SELECT_AUDIO = "Select audio"
private const val FILES_SAVED_TODAY = "Saved today"
private const val FILES_SHARE = "Share"
private const val FILES_RENAME = "Rename"
private const val FILES_OPEN_IN_EDITOR = "Open in editor"
private const val FILES_DELETE = "Delete"
private const val FILES_RENAME_TITLE = "Rename file"
private const val FILES_CANCEL = "Cancel"
private const val FILES_PLAY = "Play"
private const val FILES_PAUSE = "Pause"
private const val FILES_MORE = "More options for"

// Native ad har itni rows ke baad (list mein)
private const val NATIVE_AD_EVERY_ROWS = 5

// Mini player (prototype "Now playing" region)
private const val SKIP_MS = 10_000L
private const val EQ_MS = 900                     // --eq
private const val SEEK_HOLD_MS = 1_500L           // how long a dragged-to spot may stay while the player catches up

// ------------------------------------------------------------------------------------------------
// Model
// ------------------------------------------------------------------------------------------------

enum class LibraryKind { Imported, Edited }

/** [uri] is what the play button plays; it is null for a file that cannot be played. */
data class LibraryFile(
    val id: String,
    val name: String,
    val durationMs: Long,
    val sizeBytes: Long? = null,
    val kind: LibraryKind,
    val uri: String? = null
)

// ------------------------------------------------------------------------------------------------
// Screen
// ------------------------------------------------------------------------------------------------

@Composable
fun MyFilesScreen(
    files: List<LibraryFile>,
    onBack: () -> Unit,
    onImportClick: () -> Unit,
    onOpenFile: (LibraryFile) -> Unit,
    modifier: Modifier = Modifier,
    onRename: (id: String, newName: String) -> Unit = { _, _ -> },
    onRemove: (LibraryFile) -> Unit = {},
    onShare: (LibraryFile) -> Unit = {}
) {
    val ads = LocalAdsController.current

    var sheetFileId by remember { mutableStateOf<String?>(null) }
    var renameFileId by remember { mutableStateOf<String?>(null) }
    var playingId by remember { mutableStateOf<String?>(null) }

    // Whether the player is really playing right now (it can be paused from the mini player)
    var playerPlaying by remember { mutableStateOf(false) }

    // Goes up when the row of the file that is already loaded is tapped: the player play/pauses
    var toggleSignal by remember { mutableStateOf(0) }

    val sheetFile = files.firstOrNull { it.id == sheetFileId }
    val renameFile = files.firstOrNull { it.id == renameFileId }
    val playingFile = files.firstOrNull { it.id == playingId }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppLargeHeader(title = FILES_TITLE, onBack = onBack)

            if (files.isEmpty()) {
                EmptyState(
                    onImportClick = onImportClick,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, bottom = 32.dp)
                ) {
                    Text(
                        text = FILES_TODAY,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = AppColors.Muted
                    )

                    // Staggered entrance animation applied here
                    val reversedFiles = files.reversed()
                    reversedFiles.forEachIndexed { index, file ->
                        FileItem(
                            file = file,
                            playing = file.id == playingId && playerPlaying,
                            onPlayClick = {
                                if (file.id == playingId) {
                                    // The file that is loaded: play or pause it
                                    toggleSignal += 1
                                } else {
                                    playingId = file.id
                                    playerPlaying = true
                                }
                            },
                            onMoreClick = { sheetFileId = file.id },
                            modifier = Modifier.slideInFromBottom(index)
                        )

                        // myfiles_native: list mein har kuch rows ke baad (aakhri row ke baad nahi)
                        if ((index + 1) % NATIVE_AD_EVERY_ROWS == 0 && index != reversedFiles.lastIndex) {
                            ads.NativeAd(
                                placement = "myfiles_native",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // The mini player at the bottom of the screen. It starts playing the chosen file,
            // and it goes away when the file ends, cannot be played, or is deleted.
            playingFile?.uri?.let { uri ->
                key(playingFile.id) {
                    MiniPlayer(
                        fileName = playingFile.name,
                        uri = uri,
                        durationMs = playingFile.durationMs,
                        toggleSignal = toggleSignal,
                        onPlayingChange = { playerPlaying = it },
                        onEnded = {
                            playingId = null
                            playerPlaying = false
                        }
                    )
                }
            }
        }

        sheetFile?.let { file ->
            AppBottomSheet(
                title = file.name,
                subtitle = "${fileMeta(file)} · $FILES_SAVED_TODAY",
                onDismiss = { sheetFileId = null }
            ) {
                Column {
                    SheetActionRow(
                        icon = AppIcons.Share,
                        label = FILES_SHARE,
                        onClick = {
                            sheetFileId = null
                            onShare(file)
                        }
                    )
                    SheetActionRow(
                        icon = AppIcons.Rename,
                        label = FILES_RENAME,
                        onClick = {
                            sheetFileId = null
                            renameFileId = file.id
                        }
                    )
                    SheetActionRow(
                        icon = AppIcons.Waveform,
                        label = FILES_OPEN_IN_EDITOR,
                        onClick = {
                            sheetFileId = null
                            onOpenFile(file)
                        }
                    )
                    SheetActionRow(
                        icon = AppIcons.Delete,
                        label = FILES_DELETE,
                        danger = true,
                        showDivider = false,
                        onClick = {
                            sheetFileId = null
                            if (playingId == file.id) {
                                playingId = null
                                playerPlaying = false
                            }
                            onRemove(file)
                        }
                    )
                }
            }
        }

        renameFile?.let { file ->
            var text by remember(file.id) { mutableStateOf(file.name) }

            AppDialog(
                title = FILES_RENAME_TITLE,
                text = null,
                confirmLabel = FILES_RENAME,
                dismissLabel = FILES_CANCEL,
                onConfirm = {
                    if (text.isNotBlank()) {
                        renameFileId = null
                        onRename(file.id, text.trim())
                    }
                },
                onDismiss = { renameFileId = null },
                extra = {
                    AppNameField(value = text, onValueChange = { text = it })
                }
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Rows
// ------------------------------------------------------------------------------------------------

@Composable
private fun FileItem(
    file: LibraryFile,
    playing: Boolean,
    onPlayClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayCircle(
                playing = playing,
                enabled = file.uri != null,
                description = "${if (playing) FILES_PAUSE else FILES_PLAY} ${file.name}",
                onClick = onPlayClick
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyLarge,
                    // Turns green when playing
                    color = if (playing) AppColors.Accent else AppColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = fileMeta(file),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    // Turns green when playing
                    color = if (playing) AppColors.Accent else AppColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(modifier = Modifier.offset(x = 12.dp)) {
                AppIconButton(
                    icon = AppIcons.MoreVertical,
                    contentDescription = "$FILES_MORE ${file.name}",
                    onClick = onMoreClick,
                    // Turns green when playing
                    tint = if (playing) AppColors.Accent else AppColors.Muted
                )
            }
        }

        // CLEAR & VISIBLE Green Line Indicator when playing
        if (playing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp) // Increased height for guaranteed visibility
                    .padding(top = 6.dp, start = 60.dp, end = 20.dp) // Aligned nicely under the text
                    .clip(RoundedCornerShape(2.dp))
                    .background(AppColors.Accent)
            )
        }
    }
}

@Composable
private fun PlayCircle(
    playing: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                when {
                    playing -> AppColors.AccentFill
                    pressed -> AppColors.Line
                    else -> AppColors.Raised
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (playing) AppIcons.Pause else AppIcons.Play,
            contentDescription = description,
            tint = if (playing) AppColors.OnAccent else AppColors.Text,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ------------------------------------------------------------------------------------------------
// Empty state
// ------------------------------------------------------------------------------------------------

@Composable
private fun EmptyState(
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = FILES_EMPTY_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Text
            )
            Text(
                text = FILES_EMPTY_TEXT,
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Muted
            )
        }

        PrimaryButton(
            text = FILES_SELECT_AUDIO,
            onClick = onImportClick
        )
    }
}

// ------------------------------------------------------------------------------------------------
// Mini player  (prototype region "Now playing": seek line, bars, name and time, back 10 s, pause)
// ------------------------------------------------------------------------------------------------

/**
 * Plays [uri] as soon as it appears, like before, and reports back:
 *  - [onPlayingChange] whenever it starts or pauses, so the row can show Play or Pause
 *  - [onEnded] when the file ends by itself or cannot be played
 * [toggleSignal] changing means "play or pause" (the row of this file was tapped).
 */
@Composable
private fun MiniPlayer(
    fileName: String,
    uri: String,
    durationMs: Long,
    toggleSignal: Int,
    onPlayingChange: (Boolean) -> Unit,
    onEnded: () -> Unit
) {
    val player = rememberAudioPlayer(uri, durationMs)
    var started by remember { mutableStateOf(false) }
    val firstSignal = remember { toggleSignal }

    LaunchedEffect(player) {
        player.togglePlayPause()
    }

    LaunchedEffect(toggleSignal) {
        if (toggleSignal != firstSignal) player.togglePlayPause()
    }

    LaunchedEffect(player.isPlaying) {
        if (player.isPlaying) {
            started = true
            onPlayingChange(true)
        } else if (started) {
            onPlayingChange(false)
        }
    }

    // The file reached its end: the mini player goes away
    LaunchedEffect(player.isPlaying, player.positionMs, player.durationMs) {
        if (started && !player.isPlaying && player.durationMs > 0 &&
            player.positionMs >= player.durationMs - 500
        ) {
            onEnded()
        }
    }

    LaunchedEffect(player.hasError) {
        if (player.hasError) onEnded()
    }

    val position = player.positionMs
    val duration = player.durationMs
    val fractionNow = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

    // Dragging the seek line: the line follows the finger, the player jumps when it lifts, and the
    // dragged-to spot stays until the player has really arrived (so it never jumps back).
    var scrub by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }
    val shown = scrub ?: fractionNow

    LaunchedEffect(scrub, position, dragging) {
        val target = scrub
        if (!dragging && target != null && abs(fractionNow - target) * duration < 600f) {
            scrub = null
        }
    }
    LaunchedEffect(dragging, scrub != null) {
        if (!dragging && scrub != null) {
            delay(SEEK_HOLD_MS)
            if (!dragging) scrub = null
        }
    }

    // .np: the seek line sits on the top edge of the Surface region, half of it above
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .background(AppColors.Surface)
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 8.dp, bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 80.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                EqualizerBars(playing = player.isPlaying)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = AppColors.Accent)) {
                                append("${formatDuration((shown * duration).toLong())} ")
                            }
                            withStyle(SpanStyle(color = AppColors.Muted)) {
                                append("/ ${formatDuration(duration)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                MiniIconButton(
                    description = "Back 10 seconds",
                    paths = SkipBackPaths,
                    iconSize = 26,
                    onClick = { player.skipBy(-SKIP_MS) },
                    modifier = Modifier.offset(x = 4.dp)
                )

                MiniPlayPauseButton(
                    isPlaying = player.isPlaying,
                    onClick = { player.togglePlayPause() },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }

        SeekLine(
            fraction = shown,
            durationMs = duration,
            modifier = Modifier.align(Alignment.TopCenter),
            onScrub = { scrub = it },
            onDragState = { dragging = it },
            onCommit = { fraction ->
                if (duration > 0) player.seekTo((fraction * duration).toLong())
            }
        )
    }
}

/**
 * 24dp touch area; the 3dp line is Accent up to the position and Track after it, with a 12dp
 * Text-coloured thumb at the position (prototype .np slider).
 */
@Composable
private fun SeekLine(
    fraction: Float,
    durationMs: Long,
    modifier: Modifier = Modifier,
    onScrub: (Float) -> Unit,
    onDragState: (Boolean) -> Unit,
    onCommit: (Float) -> Unit
) {
    val scrubNow by rememberUpdatedState(onScrub)
    val dragNow by rememberUpdatedState(onDragState)
    val commitNow by rememberUpdatedState(onCommit)

    val played = AppColors.Accent
    val rest = AppColors.Track
    val thumb = AppColors.Text

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(durationMs) {
                if (durationMs <= 0) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var latest = (down.position.x / size.width).coerceIn(0f, 1f)
                    dragNow(true)
                    scrubNow(latest)
                    try {
                        horizontalDrag(down.id) { change ->
                            latest = (change.position.x / size.width).coerceIn(0f, 1f)
                            scrubNow(latest)
                            change.consume()
                        }
                    } finally {
                        dragNow(false)
                        commitNow(latest)
                    }
                }
            }
            .semantics {
                contentDescription = "Seek"
                stateDescription = "${formatDuration((fraction * durationMs).toLong())} of ${formatDuration(durationMs)}"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = fraction * 100f,
                    range = 0f..100f
                )
            }
    ) {
        val lineHeight = 3.dp.toPx()
        val y = (size.height - lineHeight) / 2f
        val x = size.width * fraction.coerceIn(0f, 1f)

        drawRect(color = rest, topLeft = Offset(0f, y), size = Size(size.width, lineHeight))
        drawRect(color = played, topLeft = Offset(0f, y), size = Size(x, lineHeight))
        drawCircle(color = thumb, radius = 6.dp.toPx(), center = Offset(x, size.height / 2f))
    }
}

/**
 * .np-bars: four Accent bars, 22 x 20dp, each growing and shrinking (scaleY .25 to 1, 900ms,
 * ease-in-out, back and forth) with its own delay. While paused they hold still.
 */
@Composable
private fun EqualizerBars(playing: Boolean) {
    val transition = rememberInfiniteTransition(label = "nowPlayingBars")
    val easeInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    val delays = intArrayOf(0, 300, 600, 150)

    val live = FloatArray(4) { index ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = EQ_MS, easing = easeInOut),
                repeatMode = RepeatMode.Reverse,
                // negative delay in the prototype: the bar starts part-way through its cycle
                initialStartOffset = StartOffset(delays[index], StartOffsetType.FastForward)
            ),
            label = "bar$index"
        ).value
    }

    val held = remember { floatArrayOf(0.6f, 0.6f, 0.6f, 0.6f) }
    if (playing) live.copyInto(held)
    val scales = if (playing) live else held

    val color = AppColors.Accent

    Canvas(modifier = Modifier.size(width = 22.dp, height = 20.dp)) {
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * 3) / 4f

        for (i in 0 until 4) {
            val barHeight = size.height * scales[i]
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barWidth + gap), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(1.5.dp.toPx())
            )
        }
    }
}

/** .icon-btn: 48dp round, Raised while pressed, with a filled icon from the prototype's SVG. */
@Composable
private fun MiniIconButton(
    description: String,
    paths: List<String>,
    iconSize: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    val ink = AppColors.Text

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (pressed) AppColors.Raised else Color.Transparent)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(iconSize.dp)) {
            drawFilledPaths(parsed, ink)
        }
    }
}

/** 48dp AccentFill circle with a 22dp pause (or play) icon in OnAccent. */
@Composable
private fun MiniPlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = remember(isPlaying) {
        (if (isPlaying) PausePaths else PlayPaths).map { PathParser().parsePathString(it).toPath() }
    }
    val ink = AppColors.OnAccent

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(AppColors.AccentFill)
            .semantics { contentDescription = if (isPlaying) FILES_PAUSE else FILES_PLAY }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            drawFilledPaths(parsed, ink)
        }
    }
}

/** Draws prototype SVG paths (24 x 24 view box) filled, with the same colour 1.5 stroke. */
private fun DrawScope.drawFilledPaths(paths: List<Path>, color: Color) {
    val s = size.width / 24f
    withTransform({ scale(s, s, pivot = Offset.Zero) }) {
        paths.forEach { path ->
            drawPath(path = path, color = color)
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

// SVG path data copied from the prototype (24 x 24 view box).
private val SkipBackPaths = listOf(
    "M2.16293 12.9178C2.4453 13.6884 3.29859 14.3047 5.00518 15.5372C7.33231 17.218 8.49587 18.0583 9.4688 17.9969C10.2118 17.9499 10.9024 17.6007 11.3777 17.0315C12 16.2863 12 14.8575 12 12C12 9.14246 12 7.71369 11.3777 6.96846C10.9024 6.39933 10.2118 6.0501 9.4688 6.00315C8.49587 5.94167 7.33231 6.78203 5.00518 8.46275C3.29859 9.6953 2.4453 10.3116 2.16293 11.0822C1.94569 11.675 1.94569 12.325 2.16293 12.9178Z",
    "M12.1629 12.9178C12.4453 13.6884 13.2986 14.3047 15.0052 15.5372C17.3323 17.218 18.4959 18.0583 19.4688 17.9969C20.2118 17.9499 20.9024 17.6007 21.3777 17.0315C22 16.2863 22 14.8575 22 12C22 9.14246 22 7.71369 21.3777 6.96846C20.9024 6.39933 20.2118 6.0501 19.4688 6.00315C18.4959 5.94167 17.3323 6.78203 15.0052 8.46275C13.2986 9.6953 12.4453 10.3116 12.1629 11.0822C11.9457 11.675 11.9457 12.325 12.1629 12.9178Z"
)
private val PlayPaths = listOf(
    "M18.8906 12.846C18.5371 14.189 16.8667 15.138 13.5257 17.0361C10.296 18.8709 8.6812 19.7884 7.37983 19.4196C6.8418 19.2671 6.35159 18.9776 5.95624 18.5787C5 17.6139 5 15.7426 5 12C5 8.2574 5 6.3861 5.95624 5.42132C6.35159 5.02245 6.8418 4.73288 7.37983 4.58042C8.6812 4.21165 10.296 5.12907 13.5257 6.96393C16.8667 8.86197 18.5371 9.811 18.8906 11.154C19.0365 11.7084 19.0365 12.2916 18.8906 12.846Z"
)
private val PausePaths = listOf(
    "M4 7C4 5.58579 4 4.87868 4.43934 4.43934C4.87868 4 5.58579 4 7 4C8.41421 4 9.12132 4 9.56066 4.43934C10 4.87868 10 5.58579 10 7V17C10 18.4142 10 19.1213 9.56066 19.5607C9.12132 20 8.41421 20 7 20C5.58579 20 4.87868 20 4.43934 19.5607C4 19.1213 4 18.4142 4 17V7Z",
    "M14 7C14 5.58579 14 4.87868 14.4393 4.43934C14.8787 4 15.5858 4 17 4C18.4142 4 19.1213 4 19.5607 4.43934C20 4.87868 20 5.58579 20 7V17C20 18.4142 20 19.1213 19.5607 19.5607C19.1213 20 18.4142 20 17 20C15.5858 20 14.8787 20 14.4393 19.5607C14 19.1213 14 18.4142 14 17V7Z"
)

// ------------------------------------------------------------------------------------------------
// Formatting
// ------------------------------------------------------------------------------------------------

private fun fileMeta(file: LibraryFile): String {
    val format = file.name.substringAfterLast('.', "").uppercase()
    val duration = formatDuration(file.durationMs)
    return if (format.isBlank()) duration else "$format · $duration"
}

private fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    val ss = s.toString().padStart(2, '0')

    return if (h > 0) {
        "$h:${m.toString().padStart(2, '0')}:$ss"
    } else {
        "$m:$ss"
    }
}

// ------------------------------------------------------------------------------------------------
// Entrance Animation (Bottom to Top)
// ------------------------------------------------------------------------------------------------

@Composable
private fun Modifier.slideInFromBottom(index: Int): Modifier {
    val offsetY = remember { Animatable(40f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(50L * index)
        alpha.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
        offsetY.animateTo(0f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
    }

    return this.graphicsLayer {
        translationY = offsetY.value.dp.toPx()
        this.alpha = alpha.value
    }
}
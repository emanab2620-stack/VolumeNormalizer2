package com.webscare.volumenormalizer.ui.batch

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.LocalAdsController
import com.webscare.volumenormalizer.analyzeAudio
import com.webscare.volumenormalizer.formatLufs
import com.webscare.volumenormalizer.planGain
import com.webscare.volumenormalizer.data.BatchSavedFileEntity
import com.webscare.volumenormalizer.platform.ProcessResult
import com.webscare.volumenormalizer.platform.RejectedAudio
import com.webscare.volumenormalizer.platform.SaveLocationExportResult
import com.webscare.volumenormalizer.platform.formatDuration
import com.webscare.volumenormalizer.platform.rememberAudioDecoder
import com.webscare.volumenormalizer.platform.rememberAudioPicker
import com.webscare.volumenormalizer.platform.rememberAudioProcessor
import com.webscare.volumenormalizer.platform.rememberFileExporter
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.ui.components.AppBottomSheet
import com.webscare.volumenormalizer.ui.components.AppFooter
import com.webscare.volumenormalizer.ui.components.AppGroup
import com.webscare.volumenormalizer.ui.components.AppHeader
import com.webscare.volumenormalizer.ui.components.AppIconButton
import com.webscare.volumenormalizer.ui.components.AppIcons
import com.webscare.volumenormalizer.ui.components.AppLink
import com.webscare.volumenormalizer.ui.components.AppRow
import com.webscare.volumenormalizer.ui.components.GhostButton
import com.webscare.volumenormalizer.ui.components.PickProblemsDialog
import com.webscare.volumenormalizer.ui.components.PrimaryButton
import com.webscare.volumenormalizer.ui.components.ScreenBody
import com.webscare.volumenormalizer.ui.components.SheetChoiceRow
import com.webscare.volumenormalizer.ui.components.SwitchRow
import com.webscare.volumenormalizer.ui.components.ValueRow
import com.webscare.volumenormalizer.ui.components.screenTint
import com.webscare.volumenormalizer.ui.settings.SettingsPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

private const val DEFAULT_TARGET_LUFS = -16
private val TargetPresets = listOf(-18, -16, -14)

/**
 * true  = Batch chalane se pehle rewarded ad (ya subscription) chahiye (PDF ke mutabiq, final hona chahiye).
 * false = lock band, sirf testing ke liye (jab tak ads Firebase mein register nahi hote).
 * Handoff se pehle isay true kar dena.
 */
private const val BATCH_LOCK_ENABLED = true

private const val BATCH_TITLE = "Batch"
private const val BATCH_TOOL_LABEL = "Tool"
private const val BATCH_TOOL_VALUE = "Normalize"
private const val BATCH_TARGET_LABEL = "Target"
private const val BATCH_OUTPUT_LABEL = "Output"
private const val BATCH_OUTPUT_VALUE = "WAV · 16-bit"
private const val BATCH_PEAK_LABEL = "Limit true peak"
private const val BATCH_TARGET_SHEET_TITLE = "Target loudness"
private const val BATCH_ADD_FILES = "Add files"
private const val BATCH_NO_FILES = "No files yet"
private const val BATCH_NO_FILES_TEXT = "Add two or more files to run the same tool on all of them."
private const val BATCH_CANCEL_REMAINING = "Cancel remaining"
private const val BATCH_NEW = "New batch"
private const val BATCH_DONE = "Done"
private const val BATCH_RETRY = "Retry"
private const val BATCH_WAITING = "Waiting"
private const val BATCH_PROCESSING = "Processing"
private const val BATCH_FAILED = "Could not read this file"
private const val BATCH_SAVED = "Saved"
private const val BATCH_REMOVE = "Remove"

private const val BATCH_LOCKED_TEXT = "Batch is a premium feature. Watch a short ad to unlock it for one batch."
private const val BATCH_WATCH_AD = "Watch an ad to unlock (one use)"
private const val BATCH_SUBSCRIBE = "Subscribe instead"
private const val BATCH_AD_UNAVAILABLE = "No ad is available right now. Please try again in a moment."

enum class BatchStatus {
    Queued,
    Processing,
    Done,
    Saved,
    Failed
}

data class BatchFile(
    val id: String,
    val name: String,
    val durationMs: Long,
    val status: BatchStatus = BatchStatus.Queued,
    val detail: String? = null,
    val outputPath: String? = null,
    val savedUri: String? = null
)

private class FileOutcome(
    val success: Boolean,
    val detail: String? = null,
    val outputPath: String? = null
)

@Composable
fun BatchRoute(
    savedFiles: List<BatchSavedFileEntity>,
    onSaveFile: (BatchSavedFileEntity) -> Unit,
    onDeleteSavedFile: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSubscribeClick: () -> Unit = {}
) {
    val ads = LocalAdsController.current

    var files by remember { mutableStateOf(emptyList<BatchFile>()) }
    var problems by remember { mutableStateOf(emptyList<RejectedAudio>()) }

    var targetLufs by remember { mutableStateOf(DEFAULT_TARGET_LUFS) }
    var protectPeaks by remember { mutableStateOf(true) }

    var isRunning by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isDone by remember { mutableStateOf(false) }
    var queueSize by remember { mutableStateOf(0) }
    var currentIndex by remember { mutableStateOf(0) }
    var fileProgress by remember { mutableStateOf(0f) }
    var batchJob by remember { mutableStateOf<Job?>(null) }

    // Rewarded ad se milne wala ek baar ka unlock; reward sirf onRewarded se milta hai
    var unlocked by remember { mutableStateOf(!BATCH_LOCK_ENABLED) }
    var adMessage by remember { mutableStateOf<String?>(null) }

    val processor = rememberAudioProcessor()
    val decoder = rememberAudioDecoder()
    val fileExporter = rememberFileExporter()
    val scope = rememberCoroutineScope()

    val savedUris = savedFiles.map { it.uri }.toSet()

    val savedBatchFiles = savedFiles.map { saved ->
        BatchFile(
            id = saved.uri,
            name = saved.displayName,
            durationMs = saved.durationMs,
            status = BatchStatus.Saved,
            savedUri = saved.uri
        )
    }

    val visibleFiles = savedBatchFiles + files.filterNot { file ->
        file.savedUri != null && file.savedUri in savedUris
    }

    val audioPicker = rememberAudioPicker(allowMultiple = true) { result ->
        val added = result.accepted
            .filterNot { audio -> audio.uri in savedUris }
            .map { audio ->
                BatchFile(
                    id = audio.uri,
                    name = audio.displayName,
                    durationMs = audio.durationMs.toLong()
                )
            }

        files = (files + added).distinctBy { it.id }
        isDone = false

        if (result.rejected.isNotEmpty()) {
            problems = result.rejected
        }
    }

    fun setStatus(
        id: String,
        status: BatchStatus,
        detail: String? = null,
        outputPath: String? = null,
        savedUri: String? = null
    ) {
        files = files.map {
            if (it.id == id) {
                it.copy(
                    status = status,
                    detail = detail,
                    outputPath = outputPath,
                    savedUri = savedUri
                )
            } else {
                it
            }
        }
    }

    fun resetResults() {
        isDone = false
        files = files.map {
            if (it.status == BatchStatus.Saved) {
                it
            } else {
                it.copy(
                    status = BatchStatus.Queued,
                    detail = null,
                    outputPath = null,
                    savedUri = null
                )
            }
        }
    }

    suspend fun processFile(file: BatchFile): FileOutcome {
        return try {
            val metrics = analyzeAudio(decoder, file.id)
                ?: return FileOutcome(false)

            val plan = planGain(
                targetLufs = targetLufs.toDouble(),
                metrics = metrics,
                peakProtection = protectPeaks
            ) ?: return FileOutcome(false)

            val outcome = processor.applyGain(
                sourceUri = file.id,
                gainDb = plan.appliedGainDb,
                limiterCeilingDbtp = if (protectPeaks) -1.0 else null
            ) { progress ->
                fileProgress = progress ?: 0f
            }

            if (outcome !is ProcessResult.Success) {
                return FileOutcome(false)
            }

            val outputPath = outcome.audio.filePath
                .takeIf { it.isNotBlank() }
                ?: return FileOutcome(false)

            val before = metrics.integratedLufs

            val detail = if (before != null) {
                val after = before + plan.appliedGainDb
                val limited = if (plan.limitedByPeak) ", limited" else ""
                "${lufsText(before)} → ${lufsText(after)} LUFS$limited"
            } else {
                null
            }

            FileOutcome(
                success = true,
                detail = detail,
                outputPath = outputPath
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            FileOutcome(false)
        }
    }

    fun startBatch(only: String? = null) {
        val workingFiles = files.filter {
            it.status != BatchStatus.Saved
        }

        if (workingFiles.isEmpty() || isRunning || isSaving) return

        val queue = if (only != null) {
            workingFiles.filter { it.id == only }
        } else {
            workingFiles.filter {
                it.status != BatchStatus.Done
            }
        }

        if (queue.isEmpty()) return

        isRunning = true
        isDone = false
        queueSize = queue.size
        currentIndex = 0
        fileProgress = 0f

        batchJob = scope.launch(Dispatchers.IO) {
            try {
                queue.forEachIndexed { index, file ->
                    currentIndex = index
                    fileProgress = 0f

                    setStatus(
                        id = file.id,
                        status = BatchStatus.Processing
                    )

                    val outcome = processFile(file)

                    setStatus(
                        id = file.id,
                        status = if (outcome.success) {
                            BatchStatus.Done
                        } else {
                            BatchStatus.Failed
                        },
                        detail = outcome.detail,
                        outputPath = outcome.outputPath
                    )
                }

                isDone = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } finally {
                isRunning = false
                batchJob = null
            }
        }
    }

    fun saveAllFiles() {
        if (isSaving || isRunning) return

        val pendingFiles = files.filter {
            it.status == BatchStatus.Done &&
                    !it.outputPath.isNullOrBlank()
        }

        if (pendingFiles.isEmpty()) return

        isSaving = true

        scope.launch {
            try {
                pendingFiles.forEach { file ->
                    val outputPath = file.outputPath
                        ?: return@forEach

                    val baseName = file.name
                        .substringBeforeLast('.', file.name)
                        .ifBlank { "Audio" }

                    val displayName = "${baseName}_normalized"

                    val result = fileExporter.export(
                        sourcePath = outputPath,
                        displayName = displayName,
                        folder = SettingsPrefs.saveFolder
                    )

                    when (result) {
                        is SaveLocationExportResult.Saved -> {
                            val savedUri = result.uri

                            if (savedUri.isNullOrBlank()) {
                                return@forEach
                            }

                            val savedName = if (
                                displayName.endsWith(".wav", ignoreCase = true)
                            ) {
                                displayName
                            } else {
                                "$displayName.wav"
                            }

                            onSaveFile(
                                BatchSavedFileEntity(
                                    uri = savedUri,
                                    displayName = savedName,
                                    durationMs = file.durationMs,
                                    sizeBytes = null,
                                    mimeType = "audio/wav"
                                )
                            )

                            setStatus(
                                id = file.id,
                                status = BatchStatus.Saved,
                                detail = file.detail,
                                outputPath = file.outputPath,
                                savedUri = savedUri
                            )
                        }

                        is SaveLocationExportResult.Failed -> {
                            // Keep this file as Done so it can be saved again.
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } finally {
                isSaving = false
            }
        }
    }

    fun cancelBatch() {
        batchJob?.cancel()
        batchJob = null
        isRunning = false

        files = files.map {
            if (it.status == BatchStatus.Processing) {
                it.copy(
                    status = BatchStatus.Queued,
                    detail = null,
                    outputPath = null,
                    savedUri = null
                )
            } else {
                it
            }
        }
    }

    val overallProgress = if (queueSize > 0) {
        ((currentIndex + fileProgress) / queueSize).coerceIn(0f, 1f)
    } else {
        0f
    }

    BatchScreen(
        files = visibleFiles,
        targetLufs = targetLufs,
        protectPeaks = protectPeaks,
        isRunning = isRunning,
        isSaving = isSaving,
        isDone = isDone,
        progress = overallProgress,
        currentFile = currentIndex + 1,
        totalFiles = queueSize,
        filePercent = (fileProgress * 100f).roundToInt(),
        locked = !unlocked,
        adMessage = adMessage,
        onBack = onBack,
        onAddFilesClick = { audioPicker.launch() },
        onRemoveFile = { id ->
            files = files.filterNot { it.id == id }
            isDone = false
        },
        onDeleteSavedFile = onDeleteSavedFile,
        onTargetSelected = {
            targetLufs = it
            resetResults()
        },
        onProtectPeaksChange = {
            protectPeaks = it
            resetResults()
        },
        onProcessClick = {
            // Ek baar ka unlock yahin kharch hota hai
            unlocked = !BATCH_LOCK_ENABLED
            startBatch()
        },
        onWatchAdClick = {
            adMessage = null
            ads.showRewardedUnlock(
                onRewarded = { unlocked = true },
                onUnavailable = { adMessage = BATCH_AD_UNAVAILABLE }
            )
        },
        onSubscribeClick = onSubscribeClick,
        onRetryClick = { id -> startBatch(only = id) },
        onSaveClick = { saveAllFiles() },
        onCancelClick = { cancelBatch() },
        onNewBatchClick = {
            files = emptyList()
            isDone = false
        },
        modifier = modifier
    )

    PickProblemsDialog(
        rejected = problems,
        onDismiss = { problems = emptyList() }
    )
}

@Composable
fun BatchScreen(
    files: List<BatchFile>,
    targetLufs: Int,
    protectPeaks: Boolean,
    isRunning: Boolean,
    isSaving: Boolean,
    isDone: Boolean,
    progress: Float,
    currentFile: Int,
    totalFiles: Int,
    filePercent: Int,
    onBack: () -> Unit,
    onAddFilesClick: () -> Unit,
    onRemoveFile: (String) -> Unit,
    onDeleteSavedFile: (String) -> Unit,
    onTargetSelected: (Int) -> Unit,
    onProtectPeaksChange: (Boolean) -> Unit,
    onProcessClick: () -> Unit,
    onRetryClick: (String) -> Unit,
    onSaveClick: () -> Unit,
    onCancelClick: () -> Unit,
    onNewBatchClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    adMessage: String? = null,
    onWatchAdClick: () -> Unit = {},
    onSubscribeClick: () -> Unit = {}
) {
    var showTargetSheet by remember { mutableStateOf(false) }

    val finished = files.count {
        it.status == BatchStatus.Done ||
                it.status == BatchStatus.Saved
    }

    val pendingSaveCount = files.count {
        it.status == BatchStatus.Done &&
                !it.outputPath.isNullOrBlank()
    }

    val unsavedCount = files.count {
        it.status != BatchStatus.Saved
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .screenTint()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            if (isRunning || isDone) {
                ProgressHeader(
                    title = if (isRunning) {
                        "Processing $currentFile of $totalFiles"
                    } else {
                        "$finished of ${files.size} files ready"
                    },
                    progress = if (isDone) 1f else progress
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 16.dp
                        )
                ) {
                    files.forEachIndexed { index, file ->
                        ProgressRow(
                            file = file,
                            filePercent = filePercent,
                            showDivider = index != files.lastIndex,
                            onRetry = { onRetryClick(file.id) },
                            onDeleteSaved = {
                                file.savedUri?.let(onDeleteSavedFile)
                            }
                        )
                    }
                }
            } else {
                AppHeader(
                    title = BATCH_TITLE,
                    onBack = onBack
                )

                ScreenBody(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    spacing = 32.dp
                ) {
                    AppGroup {
                        ValueRow(
                            label = BATCH_TOOL_LABEL,
                            value = BATCH_TOOL_VALUE
                        )

                        ValueRow(
                            label = BATCH_TARGET_LABEL,
                            value = targetText(targetLufs),
                            onClick = { showTargetSheet = true }
                        )

                        ValueRow(
                            label = BATCH_OUTPUT_LABEL,
                            value = BATCH_OUTPUT_VALUE
                        )

                        SwitchRow(
                            title = BATCH_PEAK_LABEL,
                            checked = protectPeaks,
                            onCheckedChange = onProtectPeaksChange,
                            showDivider = false
                        )
                    }

                    if (files.isEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = BATCH_NO_FILES,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = AppColors.Muted
                            )

                            Text(
                                text = BATCH_NO_FILES_TEXT,
                                style = MaterialTheme.typography.bodyLarge,
                                color = AppColors.Muted
                            )
                        }
                    } else {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (files.size == 1) {
                                        "1 file"
                                    } else {
                                        "${files.size} files"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = AppColors.Muted
                                )

                                AppLink(
                                    text = BATCH_ADD_FILES,
                                    onClick = onAddFilesClick,
                                    fontSize = 14.sp
                                )
                            }

                            files.forEachIndexed { index, file ->
                                QueueRow(
                                    file = file,
                                    showDivider = index != files.lastIndex,
                                    onRemove = {
                                        if (file.status == BatchStatus.Saved) {
                                            file.savedUri?.let(onDeleteSavedFile)
                                        } else {
                                            onRemoveFile(file.id)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            when {
                isRunning -> AppFooter {
                    GhostButton(
                        text = BATCH_CANCEL_REMAINING,
                        onClick = onCancelClick
                    )
                }

                isDone -> AppFooter {
                    if (pendingSaveCount > 0) {
                        PrimaryButton(
                            text = if (isSaving) {
                                "Saving..."
                            } else if (pendingSaveCount == 1) {
                                "Save 1 file"
                            } else {
                                "Save $pendingSaveCount files"
                            },
                            onClick = onSaveClick
                        )
                    } else {
                        PrimaryButton(
                            text = BATCH_NEW,
                            onClick = onNewBatchClick
                        )
                    }

                    GhostButton(
                        text = BATCH_DONE,
                        onClick = onBack
                    )
                }

                unsavedCount == 0 && files.isNotEmpty() -> AppFooter {
                    PrimaryButton(
                        text = BATCH_NEW,
                        onClick = onNewBatchClick
                    )

                    GhostButton(
                        text = BATCH_DONE,
                        onClick = onBack
                    )
                }

                files.isEmpty() -> AppFooter {
                    PrimaryButton(
                        text = BATCH_ADD_FILES,
                        onClick = onAddFilesClick,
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

                locked -> AppFooter {
                    // Pehle batao reward kya hai, phir buttons (PDF ka rule)
                    Text(
                        text = BATCH_LOCKED_TEXT,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.Muted
                    )

                    if (adMessage != null) {
                        Text(
                            text = adMessage,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = AppColors.Danger
                        )
                    }

                    PrimaryButton(
                        text = BATCH_WATCH_AD,
                        onClick = onWatchAdClick
                    )

                    GhostButton(
                        text = BATCH_SUBSCRIBE,
                        onClick = onSubscribeClick
                    )
                }

                else -> AppFooter {
                    PrimaryButton(
                        text = if (unsavedCount == 1) {
                            "Process 1 file"
                        } else {
                            "Process $unsavedCount files"
                        },
                        onClick = onProcessClick
                    )
                }
            }
        }

        if (showTargetSheet) {
            AppBottomSheet(
                title = BATCH_TARGET_SHEET_TITLE,
                onDismiss = { showTargetSheet = false }
            ) {
                Column {
                    TargetPresets.forEach { target ->
                        SheetChoiceRow(
                            label = "${presetName(target)} · ${targetText(target)}",
                            selected = target == targetLufs,
                            onClick = {
                                showTargetSheet = false
                                onTargetSelected(target)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressHeader(
    title: String,
    progress: Float
) {
    val shown by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(300),
        label = "batch_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 56.dp)
            .padding(
                start = 20.dp,
                end = 20.dp,
                bottom = 4.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.Text
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(AppColors.Track)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(shown)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(AppColors.Accent)
            )
        }
    }
}

@Composable
private fun QueueRow(
    file: BatchFile,
    showDivider: Boolean,
    onRemove: () -> Unit
) {
    AppRow(
        showDivider = showDivider,
        verticalPadding = 8.dp
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = if (file.status == BatchStatus.Saved) {
                    BATCH_SAVED
                } else {
                    fileMeta(file)
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = if (file.status == BatchStatus.Saved) {
                    AppColors.Accent
                } else {
                    AppColors.Muted
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(modifier = Modifier.offset(x = 12.dp)) {
            AppIconButton(
                icon = AppIcons.Close,
                contentDescription = "$BATCH_REMOVE ${file.name}",
                onClick = onRemove,
                tint = AppColors.Muted
            )
        }
    }
}

@Composable
private fun ProgressRow(
    file: BatchFile,
    filePercent: Int,
    showDivider: Boolean,
    onRetry: () -> Unit,
    onDeleteSaved: () -> Unit
) {
    val status = file.status

    val statusText = when (status) {
        BatchStatus.Queued -> BATCH_WAITING

        BatchStatus.Processing -> {
            if (filePercent > 0) {
                "$BATCH_PROCESSING · $filePercent%"
            } else {
                BATCH_PROCESSING
            }
        }

        BatchStatus.Done -> file.detail ?: BATCH_DONE
        BatchStatus.Saved -> BATCH_SAVED
        BatchStatus.Failed -> BATCH_FAILED
    }

    val statusColor = when (status) {
        BatchStatus.Failed -> AppColors.Danger
        BatchStatus.Processing -> AppColors.Text
        BatchStatus.Saved -> AppColors.Accent
        else -> AppColors.Muted
    }

    val statusWeight = if (
        status == BatchStatus.Failed ||
        status == BatchStatus.Processing
    ) {
        FontWeight.SemiBold
    } else {
        FontWeight.Medium
    }

    AppRow(showDivider = showDivider) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = statusWeight
                ),
                color = statusColor
            )
        }

        when (status) {
            BatchStatus.Done -> Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = AppColors.Accent,
                modifier = Modifier.size(24.dp)
            )

            BatchStatus.Saved -> AppIconButton(
                icon = AppIcons.Close,
                contentDescription = "$BATCH_REMOVE ${file.name}",
                onClick = onDeleteSaved,
                tint = AppColors.Muted
            )

            BatchStatus.Failed -> {
                AppLink(
                    text = BATCH_RETRY,
                    onClick = onRetry
                )
            }

            else -> Unit
        }
    }
}

private fun presetName(target: Int): String = when (target) {
    -18 -> "Gentle"
    -16 -> "Balanced"
    else -> "Louder"
}

private fun targetText(target: Int): String =
    "$target LUFS".replace('-', '\u2212')

private fun lufsText(value: Double): String =
    formatLufs(value).replace('-', '\u2212')

private fun fileMeta(file: BatchFile): String {
    val format = file.name.substringAfterLast('.', "").uppercase()
    val duration = formatDuration(file.durationMs)

    return if (format.isBlank()) {
        duration
    } else {
        "$format · $duration"
    }
}
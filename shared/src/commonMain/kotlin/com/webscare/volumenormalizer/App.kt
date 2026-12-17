@file:Suppress("SpellCheckingInspection")

package com.webscare.volumenormalizer

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.data.BatchSavedFilesRepository
import com.webscare.volumenormalizer.data.RecentFilesRepository
import com.webscare.volumenormalizer.data.StoredRecentFile
import com.webscare.volumenormalizer.data.rememberAppDatabase
import com.webscare.volumenormalizer.platform.SaveLocationExportResult
import com.webscare.volumenormalizer.platform.PickedAudio
import com.webscare.volumenormalizer.platform.ProcessFailure
import com.webscare.volumenormalizer.platform.ProcessResult
import com.webscare.volumenormalizer.platform.RejectedAudio
import com.webscare.volumenormalizer.platform.detailsLine
import com.webscare.volumenormalizer.platform.formatDuration
import com.webscare.volumenormalizer.platform.rememberAudioDecoder
import com.webscare.volumenormalizer.platform.rememberAudioPicker
import com.webscare.volumenormalizer.platform.rememberAudioProcessor
import com.webscare.volumenormalizer.platform.rememberFileExporter
import com.webscare.volumenormalizer.platform.rememberFileRenamer
import com.webscare.volumenormalizer.platform.rememberFileSharer
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.AppTheme
import com.webscare.volumenormalizer.ui.balance.BalanceRoute
import com.webscare.volumenormalizer.ui.batch.BatchRoute
import com.webscare.volumenormalizer.ui.boost.BoostScreen
import com.webscare.volumenormalizer.ui.boost.BoostSettings
import com.webscare.volumenormalizer.ui.components.ControlDialog
import com.webscare.volumenormalizer.ui.components.PickProblemsDialog
import com.webscare.volumenormalizer.ui.components.ProcessFailureDialog
import com.webscare.volumenormalizer.ui.components.formatSigned
import com.webscare.volumenormalizer.ui.editor.AppliedTool
import com.webscare.volumenormalizer.ui.editor.EditorRoute
import com.webscare.volumenormalizer.ui.editor.EditorTool
import com.webscare.volumenormalizer.ui.equalize.EqualizePreset
import com.webscare.volumenormalizer.ui.equalize.EqualizeRoute
import com.webscare.volumenormalizer.ui.equalize.EqualizeSettings
import com.webscare.volumenormalizer.ui.home.HomeRecentFile
import com.webscare.volumenormalizer.ui.home.HomeScreen
import com.webscare.volumenormalizer.ui.home.HomeTool
import com.webscare.volumenormalizer.ui.importaudio.ImportSheet
import com.webscare.volumenormalizer.ui.importaudio.RecentImport
import com.webscare.volumenormalizer.ui.myfiles.LibraryFile
import com.webscare.volumenormalizer.ui.myfiles.LibraryKind
import com.webscare.volumenormalizer.ui.myfiles.MyFilesScreen
import com.webscare.volumenormalizer.ui.normalize.NormalizeScreen
import com.webscare.volumenormalizer.ui.normalize.NormalizeSettings
import com.webscare.volumenormalizer.ui.onboarding.OnboardingScreen
import com.webscare.volumenormalizer.ui.onboarding.OnboardingState
import com.webscare.volumenormalizer.ui.processing.ExportFailedScreen
import com.webscare.volumenormalizer.ui.processing.ProcessingScreen
import com.webscare.volumenormalizer.ui.result.AppliedResultCard
import com.webscare.volumenormalizer.ui.result.ResultKind
import com.webscare.volumenormalizer.ui.save.SaveScreen
import com.webscare.volumenormalizer.ui.save.SavedScreen
import com.webscare.volumenormalizer.ui.save.formatFileSize
import com.webscare.volumenormalizer.ui.settings.AppearanceOption
import com.webscare.volumenormalizer.ui.settings.SettingsPrefs
import com.webscare.volumenormalizer.ui.settings.SettingsRoute
import com.webscare.volumenormalizer.ui.splash.SplashScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class AppScreen {
    Splash, Home, Import, Editor, Normalize, Boost, Balance, Equalize,
    Batch, Processing, Result, Save, Exporting, ExportFailed, Saved,
    Settings, MyFiles, Onboarding
}

private data class LibraryEntry(val file: LibraryFile, val audio: PickedAudio)
private data class ExportedFile(val audio: PickedAudio, val replacedOriginal: Boolean)

private fun PickedAudio.toStored() = StoredRecentFile(uri = uri, displayName = displayName, durationMs = durationMs, sizeBytes = sizeBytes, mimeType = mimeType)
private fun StoredRecentFile.toPickedAudio() = PickedAudio(uri = uri, displayName = displayName, mimeType = mimeType, sizeBytes = sizeBytes, durationMs = durationMs)

private const val SPACE_MARGIN_BYTES = 20_000_000L
private const val LIMITER_NOTICE_DB = 0.1
private const val WORKING_BYTES_PER_SAMPLE = 3

private fun withSameExtension(newName: String, oldName: String): String {
    val extension = oldName.substringAfterLast('.', "")
    val clean = newName.trim()
    if (extension.isBlank()) return clean
    val base = clean.removeSuffix(".$extension").removeSuffix(".${extension.lowercase()}")
    return "$base.$extension"
}

private fun compactNumber(value: Double, plus: Boolean = false): String = formatSigned(value, plus).removeSuffix(".0")
private fun presetChipLabel(preset: EqualizePreset): String = when (preset) {
    EqualizePreset.Flat -> "Flat"; EqualizePreset.BassBoost -> "Bass boost"; EqualizePreset.Vocal -> "Vocal"
    EqualizePreset.Treble -> "Treble"; EqualizePreset.Warm -> "Warm"; EqualizePreset.Custom -> "Custom"
}

@Composable
fun App() {
    val darkTheme = when (SettingsPrefs.appearance) {
        AppearanceOption.Light -> false; AppearanceOption.Dark -> true; AppearanceOption.System -> isSystemInDarkTheme()
    }

    AppTheme(darkTheme = darkTheme) {
        var screen by remember { mutableStateOf(AppScreen.Splash) }
        val ads = LocalAdsController.current

        var selectedAudio by remember { mutableStateOf<PickedAudio?>(null) }
        var pendingTool by remember { mutableStateOf<HomeTool?>(null) }
        var problems by remember { mutableStateOf(emptyList<RejectedAudio>()) }
        var library by remember { mutableStateOf(emptyList<LibraryEntry>()) }

        fun addImported(audio: PickedAudio) {
            val id = "imp:${audio.uri}"
            if (library.none { it.audio.uri == audio.uri }) {
                library = library + LibraryEntry(file = LibraryFile(id = id, name = audio.displayName, durationMs = audio.durationMs.toLong(), kind = LibraryKind.Imported, uri = audio.uri), audio = audio)
            }
        }

        fun addExported(original: PickedAudio, fileName: String, savedUri: String, sizeBytes: Long): ExportedFile {
            val mimeType = when (fileName.substringAfterLast('.', "").lowercase()) { "wav" -> "audio/wav"; "mp3" -> "audio/mpeg"; "m4a" -> "audio/mp4"; else -> "audio/*" }
            val exportedAudio = PickedAudio(uri = savedUri, displayName = fileName, mimeType = mimeType, sizeBytes = sizeBytes, durationMs = original.durationMs)
            val id = "edit:$savedUri"
            val entry = LibraryEntry(file = LibraryFile(id = id, name = fileName, durationMs = original.durationMs.toLong(), sizeBytes = sizeBytes, kind = LibraryKind.Edited, uri = savedUri), audio = exportedAudio)
            val importedOriginal = library.firstOrNull { it.file.kind == LibraryKind.Imported && it.audio.uri == original.uri }
            library = library.filterNot { it.file.id == id || it === importedOriginal } + entry
            return ExportedFile(audio = exportedAudio, replacedOriginal = importedOriginal != null)
        }

        val scope = rememberCoroutineScope()
        val processor = rememberAudioProcessor()
        val fileExporter = rememberFileExporter()
        val fileSharer = rememberFileSharer()
        val fileRenamer = rememberFileRenamer()
        var showShareFailed by remember { mutableStateOf(false) }
        var showRenameFailed by remember { mutableStateOf(false) }
        val database = rememberAppDatabase()
        val recentRepository = remember(database) { RecentFilesRepository(database.recentFiles()) }
        val storedRecent by recentRepository.observe(limit = 3).collectAsState(initial = emptyList())
        val batchSavedRepository = remember(database) { BatchSavedFilesRepository(database.batchSavedFiles()) }
        val batchSavedFiles by batchSavedRepository.observe().collectAsState(initial = emptyList())

        LaunchedEffect(batchSavedFiles) {
            val batchEntries = batchSavedFiles.map { saved ->
                val audio = PickedAudio(uri = saved.uri, displayName = saved.displayName, mimeType = saved.mimeType, sizeBytes = saved.sizeBytes, durationMs = saved.durationMs)
                LibraryEntry(file = LibraryFile(id = "batch:${saved.uri}", name = saved.displayName, durationMs = saved.durationMs, sizeBytes = saved.sizeBytes, kind = LibraryKind.Edited, uri = saved.uri), audio = audio)
            }
            val batchUris = batchSavedFiles.map { it.uri }.toSet()
            library = library.filterNot { entry -> entry.file.id.startsWith("batch:") || (entry.file.kind == LibraryKind.Edited && entry.audio.uri in batchUris) } + batchEntries
        }

        fun updateRecentAfterSave(original: PickedAudio, exported: ExportedFile) {
            scope.launch {
                if (exported.replacedOriginal) recentRepository.forget(original.uri)
                recentRepository.remember(exported.audio.toStored())
            }
        }

        var normalizeSettings by remember { mutableStateOf(NormalizeSettings()) }
        var boostSettings by remember { mutableStateOf(BoostSettings()) }
        var balanceSettings by remember { mutableStateOf(BalanceSettings()) }
        var equalizeSettings by remember { mutableStateOf(EqualizeSettings()) }
        var processingState by remember { mutableStateOf<ProcessingState>(ProcessingState.Running(null)) }
        var processingJob by remember { mutableStateOf<Job?>(null) }
        var processingSource by remember { mutableStateOf(AppScreen.Normalize) }
        var processingOutput by remember { mutableStateOf<NormalizeOutput?>(null) }
        var appliedTool by remember { mutableStateOf<AppliedTool?>(null) }

        LaunchedEffect(Unit) { processor.clearTemporaryFiles() }
        val decoder = rememberAudioDecoder()
        var analysis by remember { mutableStateOf<AnalysisState>(AnalysisState.Analyzing(null)) }

        LaunchedEffect(selectedAudio?.uri) {
            val audio = selectedAudio ?: return@LaunchedEffect
            analysis = AnalysisState.Analyzing(null)
            val metrics = analyzeAudio(decoder, audio.uri)
            analysis = if (metrics != null) AnalysisState.Done(metrics) else { recentRepository.forget(audio.uri); AnalysisState.Failed }
        }

        val canNormalize = (analysis as? AnalysisState.Done)?.metrics?.integratedLufs != null

        fun runProcessing(source: AppScreen, audio: PickedAudio, before: AudioMetrics, plan: GainPlan, targetLufs: Int?, peakProtection: Boolean, appliedLabel: String, ceilingDbtp: Double = -1.0) {
            processor.clearTemporaryFiles(); processingOutput = null; appliedTool = null; processingSource = source; processingState = ProcessingState.Running(null); screen = AppScreen.Processing
            val requiredBytes = (audio.durationMs / 1000.0 * before.sampleRateHz * before.channels * WORKING_BYTES_PER_SAMPLE).toLong()
            if (processor.freeSpaceBytes() < requiredBytes + SPACE_MARGIN_BYTES) { processingState = ProcessingState.Failed(ProcessFailure.NotEnoughSpace); return }
            processingJob = scope.launch {
                val outcome = processor.applyGain(sourceUri = audio.uri, gainDb = plan.appliedGainDb, limiterCeilingDbtp = if (peakProtection) ceilingDbtp else null) { progress -> processingState = ProcessingState.Running(progress) }
                when (outcome) {
                    is ProcessResult.Success -> {
                        val limited = outcome.audio.maxLimiterReductionDb > LIMITER_NOTICE_DB
                        processingOutput = NormalizeOutput(before = before, processed = outcome.audio, plan = plan.copy(limitedByPeak = limited), targetLufs = targetLufs)
                        appliedTool = AppliedTool(tool = if (source == AppScreen.Boost) EditorTool.Boost else EditorTool.Normalize, label = appliedLabel)
                        screen = AppScreen.Result
                    }
                    is ProcessResult.Failure -> processingState = ProcessingState.Failed(outcome.reason)
                }
            }
        }

        fun startNormalize() {
            val audio = selectedAudio ?: return; val before = (analysis as? AnalysisState.Done)?.metrics ?: return; val settings = normalizeSettings
            val plan = planGain(targetLufs = settings.targetLufs, metrics = before, peakProtection = settings.peakProtection) ?: return
            runProcessing(source = AppScreen.Normalize, audio = audio, before = before, plan = plan, targetLufs = settings.targetLufs.roundToInt(), peakProtection = settings.peakProtection, appliedLabel = "${compactNumber(settings.targetLufs)} LUFS", ceilingDbtp = settings.ceilingDbtp)
        }

        fun startBoost() {
            val audio = selectedAudio ?: return; val before = (analysis as? AnalysisState.Done)?.metrics ?: return; val settings = boostSettings
            if (settings.gainDb <= 0) return
            val plan = planBoost(requestedGainDb = settings.gainDb.toDouble(), metrics = before, peakProtection = settings.peakProtection)
            runProcessing(source = AppScreen.Boost, audio = audio, before = before, plan = plan, targetLufs = null, peakProtection = settings.peakProtection, appliedLabel = "${compactNumber(settings.gainDb.toDouble(), plus = true)} dB")
        }

        fun startBalance() {
            val audio = selectedAudio ?: return; val before = (analysis as? AnalysisState.Done)?.metrics ?: return; val settings = balanceSettings
            processor.clearTemporaryFiles(); processingOutput = null; appliedTool = null; processingSource = AppScreen.Balance; processingState = ProcessingState.Running(null); screen = AppScreen.Processing
            val requiredBytes = (audio.durationMs / 1000.0 * before.sampleRateHz * before.channels * WORKING_BYTES_PER_SAMPLE).toLong()
            if (processor.freeSpaceBytes() < requiredBytes + SPACE_MARGIN_BYTES) { processingState = ProcessingState.Failed(ProcessFailure.NotEnoughSpace); return }
            processingJob = scope.launch {
                val outcome = processor.applyBalance(sourceUri = audio.uri, params = settings.toDspParams()) { progress -> processingState = ProcessingState.Running(progress) }
                when (outcome) {
                    is ProcessResult.Success -> {
                        val limited = outcome.audio.maxLimiterReductionDb > LIMITER_NOTICE_DB
                        processingOutput = NormalizeOutput(before = before, processed = outcome.audio, plan = GainPlan(0.0, settings.toDspParams().makeupGainDb, limited), targetLufs = null)
                        appliedTool = AppliedTool(tool = EditorTool.Balance, label = outcome.audio.metrics.loudnessRangeLu?.let { "${compactNumber(it)} LU" } ?: "${(settings.intensity * 100).roundToInt()}%")
                        screen = AppScreen.Result
                    }
                    is ProcessResult.Failure -> processingState = ProcessingState.Failed(outcome.reason)
                }
            }
        }

        fun startEqualize() {
            val audio = selectedAudio ?: return; val before = (analysis as? AnalysisState.Done)?.metrics ?: return; val settings = equalizeSettings
            processor.clearTemporaryFiles(); processingOutput = null; appliedTool = null; processingSource = AppScreen.Equalize; processingState = ProcessingState.Running(null); screen = AppScreen.Processing
            val requiredBytes = (audio.durationMs / 1000.0 * before.sampleRateHz * before.channels * WORKING_BYTES_PER_SAMPLE).toLong()
            if (processor.freeSpaceBytes() < requiredBytes + SPACE_MARGIN_BYTES) { processingState = ProcessingState.Failed(ProcessFailure.NotEnoughSpace); return }
            processingJob = scope.launch {
                val outcome = processor.applyEqualize(sourceUri = audio.uri, params = EqualizeDspParams(settings.gains), onProgress = { progress -> processingState = ProcessingState.Running(progress) })
                when (outcome) {
                    is ProcessResult.Success -> {
                        processingOutput = NormalizeOutput(before = before, processed = outcome.audio, plan = GainPlan(0.0, 0.0, false), targetLufs = null)
                        appliedTool = AppliedTool(tool = EditorTool.Equalize, label = presetChipLabel(settings.preset))
                        screen = AppScreen.Result
                    }
                    is ProcessResult.Failure -> processingState = ProcessingState.Failed(outcome.reason)
                }
            }
        }

        fun cancelProcessing() { processingJob?.cancel(); processingJob = null; screen = processingSource }
        fun leaveResult() { processor.clearTemporaryFiles(); processingOutput = null; appliedTool = null; screen = processingSource }
        fun openTool(target: AppScreen) { screen = if (processingOutput != null && processingSource == target) AppScreen.Result else target }
        fun settingsTouched() { if (screen == AppScreen.Result) leaveResult() }
        var showLeaveDialog by remember { mutableStateOf(false) }

        suspend fun exportProcessedFile(outputPath: String, displayName: String): SaveLocationExportResult = fileExporter.export(sourcePath = outputPath, displayName = displayName, folder = SettingsPrefs.saveFolder)

        var isSaving by remember { mutableStateOf(false) }
        var saveMessage by remember { mutableStateOf<String?>(null) }
        var saveIsError by remember { mutableStateOf(false) }
        var savedFileName by remember { mutableStateOf("") }
        var lastExportName by remember { mutableStateOf("") }
        var exportJob by remember { mutableStateOf<Job?>(null) }
        var showStopExport by remember { mutableStateOf(false) }
        var exportBitDepth by remember { mutableStateOf(SettingsPrefs.bitDepth) }
        var exportFormat by remember { mutableStateOf("wav") }
        var exportBitrateKbps by remember { mutableStateOf(SettingsPrefs.exportBitrateKbps) }

        // FIX 1: return_app_open eligibility - screen + koi bhi dialog khula ho to false
        val anyDialogOpen = showLeaveDialog || showShareFailed || showRenameFailed || showStopExport || problems.isNotEmpty()
        LaunchedEffect(screen, anyDialogOpen) {
            AdEligibilityTracker.isEligibleForReturnAd = !anyDialogOpen && when (screen) {
                AppScreen.Processing, AppScreen.Exporting, AppScreen.Result,
                AppScreen.Save, AppScreen.Onboarding, AppScreen.Import -> false
                else -> true
            }
        }

        fun estimatedWavBytes(audio: PickedAudio, before: AudioMetrics, bitDepth: Int): Long { val frames = (audio.durationMs / 1000.0 * before.sampleRateHz).toLong(); return 44L + frames * before.channels.toInt() * (bitDepth / 8) }
        fun estimatedExportBytes(audio: PickedAudio, before: AudioMetrics, format: String, bitDepth: Int, bitrateKbps: Int): Long = when (format.lowercase()) { "mp3", "m4a" -> (audio.durationMs * bitrateKbps / 8.0).toLong(); else -> estimatedWavBytes(audio, before, bitDepth) }

        fun saveProcessed(name: String, again: Boolean = false) {
            val output = processingOutput ?: return
            suspend fun prepareExportPath(): String = when (exportFormat.lowercase()) {
                "mp3", "m4a" -> processor.encodeAudio(sourcePath = output.processed.filePath, format = exportFormat, bitrateKbps = exportBitrateKbps) ?: throw IllegalStateException("Could not encode the audio")
                else -> processor.convertBitDepth(output.processed.filePath, exportBitDepth) ?: throw IllegalStateException("Could not convert the audio")
            }
            if (again) {
                scope.launch {
                    isSaving = true; saveMessage = null; saveIsError = false
                    try {
                        val path = prepareExportPath()
                        val result = exportProcessedFile(outputPath = path, displayName = savedFileName)
                        when (result) { is SaveLocationExportResult.Saved -> saveMessage = "Saved again to your device."; else -> { saveMessage = "The file could not be saved. Please try again."; saveIsError = true } }
                    } catch (e: CancellationException) { throw e } catch (e: Exception) { saveMessage = "The file could not be saved. Please try again."; saveIsError = true } finally { isSaving = false }
                }
                return
            }
            val extension = exportFormat.lowercase(); val fileName = "$name.$extension"
            lastExportName = name; isSaving = true; saveMessage = null; saveIsError = false; screen = AppScreen.Exporting
            exportJob = scope.launch {
                try {
                    val path = prepareExportPath()
                    val result = exportProcessedFile(outputPath = path, displayName = fileName)
                    when (result) {
                        is SaveLocationExportResult.Saved -> {
                            val original = selectedAudio; val savedUri = result.uri
                            if (original != null && !savedUri.isNullOrBlank()) { val exported = addExported(original = original, fileName = fileName, savedUri = savedUri, sizeBytes = estimatedExportBytes(audio = original, before = output.before, format = exportFormat, bitDepth = exportBitDepth, bitrateKbps = exportBitrateKbps)); updateRecentAfterSave(original, exported) }
                            savedFileName = fileName; screen = AppScreen.Saved
                        }
                        else -> screen = AppScreen.ExportFailed
                    }
                } catch (e: CancellationException) { throw e } catch (e: Exception) { screen = AppScreen.ExportFailed } finally { isSaving = false; exportJob = null }
            }
        }

        // FIX 2: interstitial sirf Done/Back pe, aur screen ka data ad ke baad clear hota hai
        fun leaveSaved(target: AppScreen, showAd: Boolean = false) {
            fun finish() {
                processor.clearTemporaryFiles(); processingOutput = null; appliedTool = null
                saveMessage = null; saveIsError = false
                screen = target
            }
            if (showAd) {
                ads.showExportInterstitial { finish() }
            } else {
                finish()
            }
        }

        val audioPicker = rememberAudioPicker(allowMultiple = false) { result ->
            val audio = result.accepted.firstOrNull()
            if (audio != null) {
                val selectedTool = pendingTool; pendingTool = null; selectedAudio = audio; addImported(audio)
                scope.launch { recentRepository.remember(audio.toStored()) }
                processingOutput = null; appliedTool = null; processor.clearTemporaryFiles()
                screen = when (selectedTool) { HomeTool.Normalize -> AppScreen.Normalize; HomeTool.Boost -> AppScreen.Boost; HomeTool.Balance -> AppScreen.Balance; else -> AppScreen.Editor }
            }
            if (result.rejected.isNotEmpty()) problems = result.rejected
        }

        fun openRecent(stored: StoredRecentFile) {
            val audio = stored.toPickedAudio(); selectedAudio = audio; addImported(audio)
            scope.launch { recentRepository.remember(stored) }
            processingOutput = null; appliedTool = null; processor.clearTemporaryFiles()
            val selectedTool = pendingTool; pendingTool = null
            screen = when (selectedTool) { HomeTool.Normalize -> AppScreen.Normalize; HomeTool.Boost -> AppScreen.Boost; HomeTool.Balance -> AppScreen.Balance; else -> AppScreen.Editor }
        }

        val applying = screen == AppScreen.Processing
        val showingResult = screen == AppScreen.Result
        val visibleScreen = if (applying || showingResult) processingSource else screen
        val resultKind = when (processingSource) { AppScreen.Boost -> ResultKind.Boost; AppScreen.Balance -> ResultKind.Balance; AppScreen.Equalize -> ResultKind.Equalize; else -> ResultKind.Normalize }
        val appliedResult: (@Composable () -> Unit)? = if (showingResult) { val audio = selectedAudio; val output = processingOutput; if (audio != null && output != null) { { AppliedResultCard(kind = resultKind, originalUri = audio.uri, originalDurationMs = audio.durationMs.toLong(), output = output) } } else null } else null
        val exportClick: () -> Unit = { exportBitDepth = SettingsPrefs.bitDepth; exportBitrateKbps = SettingsPrefs.exportBitrateKbps; saveMessage = null; saveIsError = false; screen = AppScreen.Save }
        val visibleRecent = storedRecent.filter { stored -> library.any { entry -> entry.audio.uri == stored.uri } }
        val recentImports = visibleRecent.map { stored -> RecentImport(id = stored.uri, title = stored.displayName, meta = stored.toPickedAudio().detailsLine()) }
        val homeRecent = visibleRecent.map { stored -> HomeRecentFile(id = stored.uri, title = stored.displayName, meta = stored.toPickedAudio().detailsLine()) }

        val homeContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    HomeScreen(onSelectAudio = { pendingTool = null; screen = AppScreen.Import }, onToolClick = { tool -> if (tool == HomeTool.Batch) screen = AppScreen.Batch else { pendingTool = tool; screen = AppScreen.Import } }, onMyFiles = { screen = AppScreen.MyFiles }, onSettings = { screen = AppScreen.Settings }, recentFiles = homeRecent, onRecentClick = { item -> storedRecent.firstOrNull { it.uri == item.id }?.let { openRecent(it) } })
                }
                // FIX 3: banner sirf factory mein ek baar load hota hai, fixed height reserve (layout jump nahi)
                ads.HomeBanner(modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(60.dp))
            }
        }

        Box(modifier = Modifier.fillMaxSize().background(AppColors.Background)) {
            when (visibleScreen) {
                AppScreen.Splash -> {
                    SplashScreen(onContinue = {
                        ads.runSplashAd {
                            screen = if (OnboardingState.seen) AppScreen.Home else AppScreen.Onboarding
                        }
                    })
                }
                AppScreen.Home -> homeContent()
                AppScreen.Import -> {
                    homeContent()
                    ImportSheet(onDismiss = { pendingTool = null; screen = AppScreen.Home }, onBrowseFiles = { ads.suppressNextReturnAppOpen(); audioPicker.launch() }, onDownloads = { ads.suppressNextReturnAppOpen(); audioPicker.launch() }, recent = recentImports, onRecentClick = { item -> storedRecent.firstOrNull { it.uri == item.id }?.let { openRecent(it) } })
                }
                AppScreen.Editor -> selectedAudio?.let { audio -> EditorRoute(audio = audio, appliedTool = appliedTool, onBack = { pendingTool = null; screen = AppScreen.Home }, onNormalizeClick = { openTool(AppScreen.Normalize) }, onBoostClick = { openTool(AppScreen.Boost) }, onBalanceClick = { openTool(AppScreen.Balance) }, onEqualizeClick = { openTool(AppScreen.Equalize) }) }
                AppScreen.Normalize -> selectedAudio?.let { audio -> NormalizeScreen(fileName = audio.displayName, preset = normalizeSettings.preset, targetLufs = normalizeSettings.targetLufs, peakProtection = normalizeSettings.peakProtection, ceilingDbtp = normalizeSettings.ceilingDbtp, analysis = analysis, canStart = canNormalize, onBack = { when { applying -> cancelProcessing(); showingResult -> showLeaveDialog = true; else -> screen = AppScreen.Editor } }, onPresetSelected = { settingsTouched(); normalizeSettings = normalizeSettings.withPreset(it) }, onTargetChanged = { settingsTouched(); normalizeSettings = normalizeSettings.withTarget(it) }, onPeakProtectionChange = { settingsTouched(); normalizeSettings = normalizeSettings.copy(peakProtection = it) }, onCeilingChange = { settingsTouched(); normalizeSettings = normalizeSettings.copy(ceilingDbtp = it) }, onApplyClick = { startNormalize() }, isApplying = applying, applyProgress = (processingState as? ProcessingState.Running)?.progress, onCancelApply = { cancelProcessing() }, result = appliedResult, onExportClick = exportClick) }
                AppScreen.Boost -> selectedAudio?.let { audio -> BoostScreen(fileName = audio.displayName, gainDb = boostSettings.gainDb, peakProtection = boostSettings.peakProtection, analysis = analysis, onBack = { when { applying -> cancelProcessing(); showingResult -> showLeaveDialog = true; else -> screen = AppScreen.Editor } }, onGainChanged = { settingsTouched(); boostSettings = boostSettings.copy(gainDb = it) }, onLevelSelected = { settingsTouched(); boostSettings = boostSettings.copy(gainDb = it.gainDb) }, onPeakProtectionChange = { settingsTouched(); boostSettings = boostSettings.copy(peakProtection = it) }, onApplyClick = { startBoost() }, isApplying = applying, applyProgress = (processingState as? ProcessingState.Running)?.progress, onCancelApply = { cancelProcessing() }, result = appliedResult, onExportClick = exportClick) }
                AppScreen.Processing -> Unit
                AppScreen.Result -> Unit
                AppScreen.Save -> selectedAudio?.let { audio -> processingOutput?.let { output -> SaveScreen(fileName = audio.displayName, fileDetails = audio.detailsLine(), sampleRateHz = output.before.sampleRateHz.toInt(), channels = output.before.channels.toInt(), estimatedSizeText = formatFileSize(estimatedExportBytes(audio = audio, before = output.before, format = exportFormat, bitDepth = exportBitDepth, bitrateKbps = exportBitrateKbps)), onSave = { name -> saveProcessed(name) }, onBack = { saveMessage = null; screen = AppScreen.Result }, isSaving = isSaving, message = saveMessage, isError = saveIsError, bitDepth = exportBitDepth, onBitDepthChange = { exportBitDepth = it }, format = exportFormat, onFormatChange = { exportFormat = it }, bitrateKbps = exportBitrateKbps, onBitrateChange = { exportBitrateKbps = it; SettingsPrefs.exportBitrateKbps = it }) } }
                AppScreen.Exporting -> ProcessingScreen(fileName = "$lastExportName.$exportFormat", destinationLabel = SettingsPrefs.saveFolder?.label ?: "Music / Volume Normalizer", bitDepth = exportBitDepth, onCancel = { showStopExport = true })
                AppScreen.ExportFailed -> ExportFailedScreen(onTryAgain = { saveProcessed(lastExportName) }, onBack = { saveMessage = null; screen = AppScreen.Save })
                AppScreen.Saved -> selectedAudio?.let { audio -> processingOutput?.let { output -> SavedScreen(savedFileName = savedFileName, bitDepth = exportBitDepth, metaText = "${formatDuration(audio.durationMs)} · ${formatFileSize(estimatedExportBytes(audio = audio, before = output.before, format = exportFormat, bitDepth = exportBitDepth, bitrateKbps = exportBitrateKbps))}", onBack = { leaveSaved(AppScreen.Home, showAd = true) }, onDownloadAgain = { saveProcessed(lastExportName, again = true) }, onGoToFiles = { leaveSaved(AppScreen.MyFiles) }, onEditAnother = { pendingTool = null; leaveSaved(AppScreen.Import) }, message = saveMessage, isError = saveIsError) } }
                AppScreen.Balance -> selectedAudio?.let { audio -> BalanceRoute(fileName = audio.displayName, settings = balanceSettings, analysis = analysis, onSettingsChange = { settingsTouched(); balanceSettings = it }, onBack = { when { applying -> cancelProcessing(); showingResult -> showLeaveDialog = true; else -> screen = AppScreen.Editor } }, onApply = { startBalance() }, isApplying = applying, applyProgress = (processingState as? ProcessingState.Running)?.progress, onCancelApply = { cancelProcessing() }, result = appliedResult, onExportClick = exportClick) }
                AppScreen.Equalize -> selectedAudio?.let { audio -> EqualizeRoute(fileName = audio.displayName, fileDetails = audio.detailsLine(), settings = equalizeSettings, onSettingsChange = { settingsTouched(); equalizeSettings = it }, onBack = { when { applying -> cancelProcessing(); showingResult -> showLeaveDialog = true; else -> screen = AppScreen.Editor } }, onApply = { startEqualize() }, isApplying = applying, applyProgress = (processingState as? ProcessingState.Running)?.progress, onCancelApply = { cancelProcessing() }, result = appliedResult, onExportClick = exportClick) }
                AppScreen.Batch -> BatchRoute(savedFiles = batchSavedFiles, onSaveFile = { savedFile -> scope.launch { batchSavedRepository.remember(savedFile); recentRepository.remember(StoredRecentFile(uri = savedFile.uri, displayName = savedFile.displayName, durationMs = savedFile.durationMs, sizeBytes = savedFile.sizeBytes, mimeType = savedFile.mimeType)) } }, onDeleteSavedFile = { uri -> scope.launch { val deleted = fileRenamer.delete(uri); if (deleted) { batchSavedRepository.forget(uri); recentRepository.forget(uri); library = library.filterNot { it.audio.uri == uri } } } }, onBack = { screen = AppScreen.Home })
                AppScreen.Settings -> SettingsRoute(onBack = { screen = AppScreen.Home }, onTakeTour = { screen = AppScreen.Onboarding }, onClearData = { library = emptyList(); processingOutput = null; appliedTool = null; processor.clearTemporaryFiles(); scope.launch { recentRepository.clear(); batchSavedRepository.clear() } })
                AppScreen.Onboarding -> OnboardingScreen(onFinish = { screen = AppScreen.Home })
                AppScreen.MyFiles -> MyFilesScreen(files = library.map { it.file }, onBack = { screen = AppScreen.Home }, onImportClick = { pendingTool = null; screen = AppScreen.Import }, onOpenFile = { file -> library.firstOrNull { it.file.id == file.id }?.let { entry -> selectedAudio = entry.audio; processingOutput = null; appliedTool = null; processor.clearTemporaryFiles(); screen = AppScreen.Editor } }, onRename = { id, newName -> val entry = library.firstOrNull { it.file.id == id }; if (entry != null) { val finalName = withSameExtension(newName, entry.file.name); val oldUri = entry.file.uri; if (entry.file.kind == LibraryKind.Edited && oldUri != null) { scope.launch { val newUri = fileRenamer.rename(oldUri, finalName); if (newUri != null) { library = library.map { if (it.file.id == id) it.copy(file = it.file.copy(name = finalName, uri = newUri), audio = it.audio.copy(displayName = finalName, uri = newUri)) else it }; batchSavedRepository.rename(oldUri = oldUri, newUri = newUri, newName = finalName); val wasRecent = storedRecent.any { it.uri == oldUri }; if (wasRecent) { val oldRecent = storedRecent.first { it.uri == oldUri }; recentRepository.forget(oldUri); recentRepository.remember(oldRecent.copy(uri = newUri, displayName = finalName)) } } else showRenameFailed = true } } else library = library.map { if (it.file.id == id) it.copy(file = it.file.copy(name = finalName)) else it } } }, onRemove = { file -> val removedEntry = library.firstOrNull { it.file.id == file.id }; library = library.filterNot { it.file.id == file.id }; removedEntry?.let { removed -> val stillExists = library.any { it.audio.uri == removed.audio.uri }; if (!stillExists) scope.launch { recentRepository.forget(removed.audio.uri) } } }, onShare = { file -> val address = file.uri; ads.suppressNextReturnAppOpen(); if (address == null || !fileSharer.share(address, file.name)) showShareFailed = true })
            }

            if (showLeaveDialog && showingResult) ControlDialog(title = "Leave without exporting?", body = "The ${resultKind.editedLabel.lowercase()} version isn't saved yet. It stays applied in the editor until you export it. Your original file is unchanged.", secondaryText = "Stay", onSecondary = { showLeaveDialog = false }, actionText = "Leave", actionDanger = true, onAction = { showLeaveDialog = false; screen = AppScreen.Editor })
            if (showShareFailed) ControlDialog(title = "Couldn't share this file", body = "This file can't be shared from here. Try sharing it from your Files app.", secondaryText = "Close", onSecondary = { showShareFailed = false }, actionText = "OK", onAction = { showShareFailed = false })
            if (showRenameFailed) ControlDialog(title = "Couldn't rename this file", body = "The file could not be renamed. A file with that name may already exist.", secondaryText = "Close", onSecondary = { showRenameFailed = false }, actionText = "OK", onAction = { showRenameFailed = false })
            if (showStopExport && screen == AppScreen.Exporting) ControlDialog(title = "Stop exporting?", body = "Nothing will be saved. Your settings stay as they are.", secondaryText = "Keep exporting", onSecondary = { showStopExport = false }, actionText = "Stop", actionDanger = true, onAction = { showStopExport = false; exportJob?.cancel(); exportJob = null; isSaving = false; screen = AppScreen.Save })
            (processingState as? ProcessingState.Failed)?.let { failed -> if (applying) ProcessFailureDialog(reason = failed.reason, onCancel = { cancelProcessing() }, onRetry = { when (processingSource) { AppScreen.Normalize -> startNormalize(); AppScreen.Boost -> startBoost(); AppScreen.Balance -> startBalance(); AppScreen.Equalize -> startEqualize(); else -> cancelProcessing() } }) }
            PickProblemsDialog(rejected = problems, onDismiss = { problems = emptyList() }, onChooseAnother = { problems = emptyList(); audioPicker.launch() })
        }
    }
}
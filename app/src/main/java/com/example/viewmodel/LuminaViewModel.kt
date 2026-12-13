package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.CompressionPreset
import com.example.model.CompressorResolution
import com.example.model.EditorMode
import com.example.model.ExportResult
import com.example.model.MediaSample
import com.example.model.RecentProject
import com.example.model.RenderProgressState
import com.example.model.SampleCatalog
import com.example.model.TargetResolution
import com.example.model.VideoClipSample
import com.example.model.VideoCodec
import com.example.util.MediaSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class LuminaUiState(
    val recentProjects: List<RecentProject> = SampleCatalog.initialRecentProjects,
    val activeSample: MediaSample = SampleCatalog.mediaSamples.first(),
    val pickedImageUri: Uri? = null,
    val pickedVideoThumbnail: Bitmap? = null,
    val enhancedPreviewBitmap: Bitmap? = null,
    val isRefreshingPreview: Boolean = false,
    val pickedMediaTitle: String? = null,
    val pickedMediaMeta: String? = null,
    val editorMode: EditorMode = EditorMode.FOTO_HD,
    val targetResolution: TargetResolution = TargetResolution.RES_8K,
    val fps60Enabled: Boolean = true,
    val detailLevel: Float = 0.86f,
    val sharpnessLevel: Float = 0.82f,
    val noiseReductionLevel: Float = 0.65f,
    val splitFraction: Float = 0.52f,

    // Smart Video Compressor State
    val activeVideoClip: VideoClipSample = SampleCatalog.videoClips.first(),
    val pickedVideoUri: Uri? = null,
    val compressionSourceTitle: String = SampleCatalog.videoClips.first().title,
    val compressionSourceSizeMb: Float = SampleCatalog.videoClips.first().sizeMb,
    val compressionDurationSec: Int = SampleCatalog.videoClips.first().durationSec,
    val compressionPreset: CompressionPreset = CompressionPreset.SEIMBANG_HD,
    val manualTargetMb: Float = 216f,
    val selectedCodec: VideoCodec = VideoCodec.HEVC,
    val compressorResolution: CompressorResolution = CompressorResolution.FHD_1080,

    // Simulation & Export
    val renderState: RenderProgressState = RenderProgressState(),
    val exportResult: ExportResult? = null,
    val snackbarMessage: String? = null
) {
    val displayedMediaTitle: String
        get() = pickedMediaTitle ?: activeSample.title

    val displayedMediaOriginalMeta: String
        get() = pickedMediaMeta ?: activeSample.originalRes

    val estimatedEnhancedSizeMb: Float
        get() {
            val base = when (targetResolution) {
                TargetResolution.RES_2K -> 6.4f
                TargetResolution.RES_4K -> 14.2f
                TargetResolution.RES_8K -> 32.8f
            }
            val fpsMultiplier = if (editorMode == EditorMode.VIDEO_4K && fps60Enabled) 1.45f else 1.0f
            return (base * fpsMultiplier * (0.9f + detailLevel * 0.2f))
        }

    val estimatedCompressedMb: Float
        get() {
            val minMb = (compressionSourceSizeMb * 0.08f).coerceAtLeast(8f)
            val maxMb = (compressionSourceSizeMb * 0.94f).coerceAtLeast(minMb + 1f)
            if (compressionPreset == CompressionPreset.KUSTOM_TARGET) {
                return manualTargetMb.coerceIn(minMb, maxMb)
            }
            val codecAdjustment = if (selectedCodec == VideoCodec.HEVC) 0.86f else 1.08f
            val resAdjustment = compressorResolution.bandwidthMultiplier
            val rawTarget = compressionSourceSizeMb * compressionPreset.ratioToSource * codecAdjustment * (0.55f + 0.45f * resAdjustment)
            return rawTarget.coerceIn(minMb, maxMb)
        }

    val savedMb: Float
        get() = (compressionSourceSizeMb - estimatedCompressedMb).coerceAtLeast(0f)

    val savedPercent: Int
        get() = if (compressionSourceSizeMb <= 0f) 0 else ((savedMb / compressionSourceSizeMb) * 100f).roundToInt().coerceIn(0, 95)

    val estimatedBitrateMbps: Float
        get() {
            val duration = compressionDurationSec.coerceAtLeast(10)
            return ((estimatedCompressedMb * 8f) / duration).coerceIn(1.2f, 85f)
        }

    val qualityScorePercent: Int
        get() {
            val ratio = (estimatedCompressedMb / compressionSourceSizeMb.coerceAtLeast(1f)).coerceIn(0.08f, 0.95f)
            val codecBonus = if (selectedCodec == VideoCodec.HEVC) 9 else 0
            val resFactor = when (compressorResolution) {
                CompressorResolution.UHD_4K -> 6
                CompressorResolution.FHD_1080 -> 3
                CompressorResolution.HD_720 -> -4
            }
            return (72 + (ratio * 24f).roundToInt() + codecBonus + resFactor).coerceIn(74, 99)
        }
}

class LuminaViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(LuminaUiState())
    val uiState: StateFlow<LuminaUiState> = _uiState.asStateFlow()

    private var renderJob: Job? = null
    private var previewJob: Job? = null

    fun refreshEnhancedPreview(context: Context, immediate: Boolean = false) {
        val appContext = context.applicationContext
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (!immediate) delay(90)
            _uiState.update { it.copy(isRefreshingPreview = true) }
            val snapshot = _uiState.value
            val rendered = MediaSaver.generateEnhancedPreviewBitmap(appContext, snapshot)
            _uiState.update { state ->
                state.copy(
                    enhancedPreviewBitmap = rendered ?: state.enhancedPreviewBitmap,
                    isRefreshingPreview = false
                )
            }
        }
    }

    fun selectEditorMode(mode: EditorMode, context: Context? = null) {
        _uiState.update { state ->
            val hasCustomMedia = state.pickedImageUri != null || state.pickedVideoThumbnail != null
            val updatedSample = when (mode) {
                EditorMode.WAJAH_AI -> SampleCatalog.mediaSamples.first { it.id == "portrait" }
                EditorMode.WARNA_AI -> SampleCatalog.mediaSamples.first { it.id == "night_city" }
                EditorMode.FOTO_HD -> if (!hasCustomMedia) SampleCatalog.mediaSamples.first { it.id == "vintage" } else state.activeSample
                EditorMode.VIDEO_4K -> if (!hasCustomMedia) SampleCatalog.mediaSamples.first { it.id == "night_city" } else state.activeSample
                EditorMode.KOMPRES_VIDEO -> state.activeSample
            }
            state.copy(
                editorMode = mode,
                activeSample = if (!hasCustomMedia) updatedSample else state.activeSample,
                targetResolution = mode.defaultResolution,
                detailLevel = mode.defaultDetail,
                sharpnessLevel = mode.defaultSharpness,
                noiseReductionLevel = mode.defaultNoiseReduction,
                fps60Enabled = if (mode == EditorMode.VIDEO_4K) true else state.fps60Enabled
            )
        }
        context?.let { refreshEnhancedPreview(it, immediate = true) }
    }

    fun openFeatureFromStudio(
        mode: EditorMode,
        sampleId: String? = null,
        forceResolution: TargetResolution? = null,
        forceFps60: Boolean? = null,
        context: Context? = null
    ) {
        val sample = SampleCatalog.mediaSamples.find { it.id == sampleId }
            ?: when (mode) {
                EditorMode.WAJAH_AI -> SampleCatalog.mediaSamples.first { it.id == "portrait" }
                EditorMode.FOTO_HD -> SampleCatalog.mediaSamples.first { it.id == "vintage" }
                else -> SampleCatalog.mediaSamples.first { it.id == "night_city" }
            }
        _uiState.update { state ->
            state.copy(
                pickedImageUri = null,
                pickedVideoThumbnail = null,
                enhancedPreviewBitmap = null,
                pickedMediaTitle = null,
                pickedMediaMeta = null,
                activeSample = sample,
                editorMode = mode,
                targetResolution = forceResolution ?: mode.defaultResolution,
                fps60Enabled = forceFps60 ?: (mode == EditorMode.VIDEO_4K),
                detailLevel = mode.defaultDetail,
                sharpnessLevel = mode.defaultSharpness,
                noiseReductionLevel = mode.defaultNoiseReduction,
                splitFraction = 0.52f
            )
        }
        context?.let { refreshEnhancedPreview(it, immediate = true) }
    }

    fun openRecentProject(project: RecentProject, context: Context? = null) {
        val sample = SampleCatalog.mediaSamples.find { it.id == project.sampleId }
            ?: SampleCatalog.mediaSamples.first()
        _uiState.update { state ->
            state.copy(
                pickedImageUri = project.userUri,
                pickedVideoThumbnail = null,
                enhancedPreviewBitmap = null,
                pickedMediaTitle = if (project.userUri != null) project.title else null,
                pickedMediaMeta = if (project.userUri != null) project.specSummary else null,
                activeSample = sample,
                editorMode = project.mode,
                targetResolution = if (project.badgeTag.contains("4K")) TargetResolution.RES_4K else TargetResolution.RES_8K,
                splitFraction = 0.50f
            )
        }
        context?.let { refreshEnhancedPreview(it, immediate = true) }
    }

    fun selectSample(sample: MediaSample, context: Context? = null) {
        _uiState.update { state ->
            state.copy(
                pickedImageUri = null,
                pickedVideoThumbnail = null,
                enhancedPreviewBitmap = null,
                pickedMediaTitle = null,
                pickedMediaMeta = null,
                activeSample = sample
            )
        }
        context?.let { refreshEnhancedPreview(it, immediate = true) }
    }

    fun onUserMediaPicked(context: Context, uri: Uri) {
        val mimeType = context.contentResolver.getType(uri).orEmpty()
        if (mimeType.startsWith("video/")) {
            onUserVideoPickedForEditor(context, uri)
        } else {
            onUserImagePicked(context, uri)
        }
    }

    fun onUserImagePicked(context: Context, uri: Uri) {
        takeReadPermission(context, uri)
        val (name, sizeBytes) = resolveFileMeta(context, uri, defaultName = "Foto_Impor_Galeri.jpg")
        val sizeMb = String.format("%.1f MB", (sizeBytes / (1024f * 1024f)).coerceAtLeast(0.4f))
        _uiState.update { state ->
            state.copy(
                pickedImageUri = uri,
                pickedVideoThumbnail = null,
                enhancedPreviewBitmap = null,
                pickedMediaTitle = name,
                pickedMediaMeta = "Impor Galeri • $sizeMb",
                editorMode = EditorMode.FOTO_HD,
                targetResolution = TargetResolution.RES_8K,
                splitFraction = 0.50f,
                snackbarMessage = "Foto \"$name\" berhasil diimpor"
            )
        }
        refreshEnhancedPreview(context, immediate = true)
    }

    fun onUserVideoPickedForEditor(context: Context, uri: Uri) {
        takeReadPermission(context, uri)
        val appContext = context.applicationContext
        val (name, sizeBytes) = resolveFileMeta(appContext, uri, defaultName = "Video_Impor_4K.mp4")
        val sizeMb = (sizeBytes / (1024f * 1024f)).coerceAtLeast(18f)
        val formattedMb = String.format("%.0f MB", sizeMb)
        _uiState.update { state ->
            state.copy(
                pickedImageUri = null,
                pickedVideoUri = uri,
                pickedVideoThumbnail = null,
                enhancedPreviewBitmap = null,
                compressionSourceTitle = name,
                compressionSourceSizeMb = sizeMb,
                compressionDurationSec = (sizeMb / 4.2f).roundToInt().coerceIn(15, 360),
                manualTargetMb = (sizeMb * 0.42f).roundToInt().toFloat(),
                pickedMediaTitle = name,
                pickedMediaMeta = "Video Galeri • $formattedMb",
                editorMode = EditorMode.VIDEO_4K,
                fps60Enabled = true,
                snackbarMessage = "Video \"$name\" berhasil diimpor"
            )
        }

        viewModelScope.launch {
            val frame = MediaSaver.extractVideoThumbnail(appContext, uri)
            val realDuration = extractVideoDurationSec(appContext, uri)
            _uiState.update { state ->
                state.copy(
                    pickedVideoThumbnail = frame,
                    compressionDurationSec = realDuration ?: state.compressionDurationSec
                )
            }
            refreshEnhancedPreview(appContext, immediate = true)
        }
    }

    fun onUserVideoPickedForCompressor(context: Context, uri: Uri) {
        takeReadPermission(context, uri)
        val appContext = context.applicationContext
        val (name, sizeBytes) = resolveFileMeta(appContext, uri, defaultName = "Video_Galeri.mp4")
        val sizeMb = (sizeBytes / (1024f * 1024f)).coerceAtLeast(12f)
        _uiState.update { state ->
            state.copy(
                pickedVideoUri = uri,
                compressionSourceTitle = name,
                compressionSourceSizeMb = sizeMb,
                compressionDurationSec = (sizeMb / 4.5f).roundToInt().coerceIn(10, 420),
                manualTargetMb = (sizeMb * 0.45f).roundToInt().toFloat(),
                snackbarMessage = "Video \"$name\" siap dikompres"
            )
        }

        viewModelScope.launch {
            val frame = MediaSaver.extractVideoThumbnail(appContext, uri)
            val realDuration = extractVideoDurationSec(appContext, uri)
            _uiState.update { state ->
                state.copy(
                    pickedVideoThumbnail = frame ?: state.pickedVideoThumbnail,
                    compressionDurationSec = realDuration ?: state.compressionDurationSec
                )
            }
        }
    }

    fun selectVideoClipSample(clip: VideoClipSample) {
        _uiState.update { state ->
            state.copy(
                activeVideoClip = clip,
                pickedVideoUri = null,
                pickedVideoThumbnail = null,
                compressionSourceTitle = clip.title,
                compressionSourceSizeMb = clip.sizeMb,
                compressionDurationSec = clip.durationSec,
                manualTargetMb = (clip.sizeMb * state.compressionPreset.ratioToSource).roundToInt().toFloat()
            )
        }
    }

    fun updateSplitFraction(fraction: Float) {
        _uiState.update { it.copy(splitFraction = fraction.coerceIn(0.04f, 0.96f)) }
    }

    fun setTargetResolution(resolution: TargetResolution) {
        _uiState.update { it.copy(targetResolution = resolution) }
    }

    fun setFps60Enabled(enabled: Boolean) {
        _uiState.update { it.copy(fps60Enabled = enabled) }
    }

    fun setDetailLevel(value: Float, context: Context? = null) {
        _uiState.update { it.copy(detailLevel = value.coerceIn(0f, 1f)) }
        context?.let { refreshEnhancedPreview(it) }
    }

    fun setSharpnessLevel(value: Float, context: Context? = null) {
        _uiState.update { it.copy(sharpnessLevel = value.coerceIn(0f, 1f)) }
        context?.let { refreshEnhancedPreview(it) }
    }

    fun setNoiseReductionLevel(value: Float, context: Context? = null) {
        _uiState.update { it.copy(noiseReductionLevel = value.coerceIn(0f, 1f)) }
        context?.let { refreshEnhancedPreview(it) }
    }

    fun selectCompressionPreset(preset: CompressionPreset) {
        _uiState.update { state ->
            val computedManual = if (preset == CompressionPreset.KUSTOM_TARGET) {
                state.manualTargetMb
            } else {
                (state.compressionSourceSizeMb * preset.ratioToSource).roundToInt().toFloat()
            }
            state.copy(
                compressionPreset = preset,
                manualTargetMb = computedManual
            )
        }
    }

    fun setManualTargetMb(targetMb: Float) {
        _uiState.update { state ->
            val minMb = (state.compressionSourceSizeMb * 0.08f).coerceAtLeast(8f)
            val maxMb = (state.compressionSourceSizeMb * 0.94f).coerceAtLeast(minMb + 1f)
            state.copy(
                compressionPreset = CompressionPreset.KUSTOM_TARGET,
                manualTargetMb = targetMb.coerceIn(minMb, maxMb)
            )
        }
    }

    fun selectVideoCodec(codec: VideoCodec) {
        _uiState.update { it.copy(selectedCodec = codec) }
    }

    fun selectCompressorResolution(resolution: CompressorResolution) {
        _uiState.update { it.copy(compressorResolution = resolution) }
    }

    fun startEnhanceExport() {
        val current = _uiState.value
        if (current.editorMode == EditorMode.KOMPRES_VIDEO) {
            startCompressionExport()
            return
        }
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val stages = listOf(
                0.18f to "Menganalisis tekstur mikro, cahaya & noise...",
                0.46f to "Rekonstruksi super-resolusi ${current.targetResolution.label} & pertajaman tepi...",
                0.78f to if (current.editorMode == EditorMode.VIDEO_4K && current.fps60Enabled) {
                    "Interpolasi gerak AI 60 FPS & penguatan detail..."
                } else {
                    "Penguatan detail ${(current.detailLevel * 100).roundToInt()}% & filter noise ${(current.noiseReductionLevel * 100).roundToInt()}%..."
                },
                0.96f to "Finalisasi berkas Ultra HD tanpa watermark..."
            )

            _uiState.update {
                it.copy(
                    renderState = RenderProgressState(
                        isRendering = true,
                        isCompressorJob = false,
                        progress = 0.04f,
                        currentStage = stages.first().second,
                        etaSeconds = 3
                    ),
                    exportResult = null
                )
            }

            for ((targetProgress, label) in stages) {
                val steps = 10
                val startProgress = _uiState.value.renderState.progress
                for (step in 1..steps) {
                    delay(45)
                    val p = startProgress + (targetProgress - startProgress) * (step / steps.toFloat())
                    val eta = ((1f - p) * 3f).roundToInt().coerceAtLeast(1)
                    _uiState.update {
                        it.copy(
                            renderState = it.renderState.copy(
                                progress = p,
                                currentStage = label,
                                etaSeconds = eta
                            )
                        )
                    }
                }
            }

            _uiState.update {
                it.copy(
                    renderState = RenderProgressState(isRendering = false, progress = 1f)
                )
            }

            val latest = _uiState.value
            val fpsTag = if (latest.editorMode == EditorMode.VIDEO_4K || latest.fps60Enabled) {
                if (latest.fps60Enabled) " • 60 FPS" else " • 30 FPS"
            } else ""
            val newResult = ExportResult(
                title = latest.displayedMediaTitle,
                isCompression = false,
                beforeSummary = latest.displayedMediaOriginalMeta,
                afterSummary = "${latest.targetResolution.label} (${latest.targetResolution.dimensionLabel})$fpsTag",
                highlightMetric = "+${((latest.detailLevel + latest.sharpnessLevel) * 190).roundToInt()}% Ketajaman AI",
                formatDetail = "${latest.editorMode.label} • Detail ${(latest.detailLevel * 100).roundToInt()}% • Noise -${(latest.noiseReductionLevel * 100).roundToInt()}%"
            )
            _uiState.update { it.copy(exportResult = newResult) }
        }
    }

    fun startCompressionExport() {
        val current = _uiState.value
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val stages = listOf(
                0.22f to "Memindai bitrate & kompleksitas frame video...",
                0.54f to "Encoding ${current.selectedCodec.label} resolusi ${current.compressorResolution.label}...",
                0.84f to "Optimasi detail perseptual agar tetap tajam...",
                0.97f to "Membungkus MP4 hasil kompresi pintar..."
            )
            _uiState.update {
                it.copy(
                    renderState = RenderProgressState(
                        isRendering = true,
                        isCompressorJob = true,
                        progress = 0.05f,
                        currentStage = stages.first().second,
                        etaSeconds = 3
                    ),
                    exportResult = null
                )
            }

            for ((targetProgress, label) in stages) {
                val steps = 10
                val startProgress = _uiState.value.renderState.progress
                for (step in 1..steps) {
                    delay(45)
                    val p = startProgress + (targetProgress - startProgress) * (step / steps.toFloat())
                    val eta = ((1f - p) * 2.5f).roundToInt().coerceAtLeast(1)
                    _uiState.update {
                        it.copy(
                            renderState = it.renderState.copy(
                                progress = p,
                                currentStage = label,
                                etaSeconds = eta
                            )
                        )
                    }
                }
            }

            val latest = _uiState.value
            val beforeMb = latest.compressionSourceSizeMb.roundToInt()
            val afterMb = latest.estimatedCompressedMb.roundToInt()
            val savedMb = latest.savedMb.roundToInt()

            _uiState.update {
                it.copy(
                    renderState = RenderProgressState(isRendering = false, progress = 1f),
                    exportResult = ExportResult(
                        title = latest.compressionSourceTitle,
                        isCompression = true,
                        beforeSummary = "$beforeMb MB (${latest.activeVideoClip.resolutionLabel})",
                        afterSummary = "$afterMb MB (${latest.compressorResolution.label} • ${latest.selectedCodec.shortCode})",
                        highlightMetric = "Hemat $savedMb MB (${latest.savedPercent}%)",
                        formatDetail = "Bitrate ${String.format("%.1f", latest.estimatedBitrateMbps)} Mbps • Skor Kualitas ${latest.qualityScorePercent}%"
                    )
                )
            }
        }
    }

    fun cancelRendering() {
        renderJob?.cancel()
        _uiState.update {
            it.copy(renderState = RenderProgressState(isRendering = false))
        }
    }

    fun saveExportToGallery(context: Context) {
        val result = _uiState.value.exportResult ?: return
        if (result.isSavingToGallery || result.savedToGallery) return
        val current = _uiState.value

        _uiState.update {
            it.copy(exportResult = result.copy(isSavingToGallery = true))
        }

        viewModelScope.launch {
            val saveOutcome = MediaSaver.saveExportedMediaToGallery(
                context = context.applicationContext,
                state = current,
                isCompression = result.isCompression
            )

            saveOutcome.onSuccess { outcome ->
                val newProject = RecentProject(
                    id = "proj_${System.currentTimeMillis()}",
                    title = result.title,
                    specSummary = if (result.isCompression) {
                        "${result.beforeSummary.substringBefore(" (")} → ${result.afterSummary.substringBefore(" (")} • ${result.highlightMetric}"
                    } else {
                        "${current.targetResolution.label} Ultra HD • ${current.editorMode.label}"
                    },
                    timestampLabel = "Baru saja",
                    mode = if (result.isCompression) EditorMode.KOMPRES_VIDEO else current.editorMode,
                    sampleId = current.activeSample.id,
                    thumbnailRes = if (result.isCompression) current.activeVideoClip.previewRes else current.activeSample.drawableRes,
                    userUri = if (result.isCompression) null else outcome.uri,
                    isCompressed = result.isCompression,
                    badgeTag = if (result.isCompression) "-${current.savedPercent}% MB" else current.targetResolution.label
                )

                _uiState.update { state ->
                    state.copy(
                        exportResult = state.exportResult?.copy(
                            savedToGallery = true,
                            isSavingToGallery = false,
                            savedUri = outcome.uri,
                            savedFolderLabel = outcome.folderLabel
                        ),
                        recentProjects = listOf(newProject) + state.recentProjects.take(6),
                        snackbarMessage = "Berhasil disimpan ke Galeri (${outcome.folderLabel})"
                    )
                }
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                        exportResult = state.exportResult?.copy(isSavingToGallery = false),
                        snackbarMessage = "Gagal menyimpan ke Galeri: ${error.localizedMessage ?: "Izin/penyimpanan tidak tersedia"}"
                    )
                }
            }
        }
    }

    fun dismissExportResult() {
        _uiState.update { it.copy(exportResult = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun takeReadPermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    private suspend fun extractVideoDurationSec(context: Context, uri: Uri): Int? =
        withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                    ms?.let { (it / 1000L).toInt().coerceIn(5, 3600) }
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
        }

    private fun resolveFileMeta(context: Context, uri: Uri, defaultName: String): Pair<String, Long> {
        var name = defaultName
        var size = 2_400_000L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex >= 0) {
                        cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }?.let { name = it }
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        size = cursor.getLong(sizeIndex)
                    }
                }
            }
        }
        return name to size
    }
}

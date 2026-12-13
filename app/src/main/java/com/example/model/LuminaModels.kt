package com.example.model

import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.R

enum class AppDestination(val route: String) {
    STUDIO("studio"),
    EDITOR("editor"),
    COMPRESSOR("compressor")
}

enum class EditorMode(
    val label: String,
    val badgeText: String,
    val defaultResolution: TargetResolution,
    val defaultDetail: Float,
    val defaultSharpness: Float,
    val defaultNoiseReduction: Float
) {
    FOTO_HD(
        label = "Foto HD",
        badgeText = "Super-Resolusi 8K",
        defaultResolution = TargetResolution.RES_8K,
        defaultDetail = 0.84f,
        defaultSharpness = 0.78f,
        defaultNoiseReduction = 0.65f
    ),
    VIDEO_4K(
        label = "Video 4K",
        badgeText = "Frame Boost 60FPS",
        defaultResolution = TargetResolution.RES_4K,
        defaultDetail = 0.76f,
        defaultSharpness = 0.72f,
        defaultNoiseReduction = 0.70f
    ),
    WAJAH_AI(
        label = "Wajah AI",
        badgeText = "Restorasi Detail Wajah",
        defaultResolution = TargetResolution.RES_8K,
        defaultDetail = 0.90f,
        defaultSharpness = 0.74f,
        defaultNoiseReduction = 0.68f
    ),
    WARNA_AI(
        label = "Warna AI",
        badgeText = "HDR & AI Malam",
        defaultResolution = TargetResolution.RES_4K,
        defaultDetail = 0.78f,
        defaultSharpness = 0.68f,
        defaultNoiseReduction = 0.82f
    ),
    KOMPRES_VIDEO(
        label = "Kompres Video",
        badgeText = "Kompresor Pintar",
        defaultResolution = TargetResolution.RES_4K,
        defaultDetail = 0.65f,
        defaultSharpness = 0.60f,
        defaultNoiseReduction = 0.55f
    )
}

enum class TargetResolution(
    val label: String,
    val dimensionLabel: String,
    val sharpnessBoost: Float
) {
    RES_2K("2K", "2560 × 1440", 0.85f),
    RES_4K("4K", "3840 × 2160", 1.0f),
    RES_8K("8K", "7680 × 4320", 1.25f)
}

enum class CompressionPreset(
    val label: String,
    val subtitle: String,
    val ratioToSource: Float
) {
    HEMAT_MAKSIMAL("Hemat Maksimal", "Hemat ~75% ruang", 0.25f),
    SEIMBANG_HD("Seimbang HD", "Tajam & hemat ~55%", 0.45f),
    LOSSLESS_RINGAN("Lossless Ringan", "Nyaris tanpa rugi", 0.72f),
    KUSTOM_TARGET("Kustom Target MB", "Atur target manual", 0.50f)
}

enum class VideoCodec(
    val label: String,
    val shortCode: String,
    val efficiencySummary: String,
    val compressionEfficiency: Float
) {
    HEVC(
        label = "H.265 HEVC",
        shortCode = "HEVC",
        efficiencySummary = "Lebih hemat ~35% di kejernihan setara",
        compressionEfficiency = 0.94f
    ),
    H264(
        label = "H.264 AVC",
        shortCode = "H.264",
        efficiencySummary = "Kompatibel di semua pemutar & medsos",
        compressionEfficiency = 0.84f
    )
}

enum class CompressorResolution(
    val label: String,
    val subLabel: String,
    val bandwidthMultiplier: Float
) {
    UHD_4K("4K", "2160p", 1.0f),
    FHD_1080("1080p", "Full HD", 0.74f),
    HD_720("720p", "HD Ringan", 0.52f)
}

data class MediaSample(
    val id: String,
    val title: String,
    val originalRes: String,
    val fileSizeLabel: String,
    val recommendedMode: EditorMode,
    @DrawableRes val drawableRes: Int,
    val isVideoSample: Boolean = false
)

data class VideoClipSample(
    val id: String,
    val title: String,
    val resolutionLabel: String,
    val sizeMb: Float,
    val durationSec: Int,
    @DrawableRes val previewRes: Int
)

data class RecentProject(
    val id: String,
    val title: String,
    val specSummary: String,
    val timestampLabel: String,
    val mode: EditorMode,
    val sampleId: String,
    @DrawableRes val thumbnailRes: Int,
    val userUri: Uri? = null,
    val isCompressed: Boolean = false,
    val badgeTag: String
)

data class RenderProgressState(
    val isRendering: Boolean = false,
    val isCompressorJob: Boolean = false,
    val progress: Float = 0f,
    val currentStage: String = "",
    val etaSeconds: Int = 0
)

data class ExportResult(
    val title: String,
    val isCompression: Boolean,
    val beforeSummary: String,
    val afterSummary: String,
    val highlightMetric: String,
    val formatDetail: String,
    val savedToGallery: Boolean = false,
    val isSavingToGallery: Boolean = false,
    val savedUri: Uri? = null,
    val savedFolderLabel: String? = null
)

object SampleCatalog {
    val mediaSamples = listOf(
        MediaSample(
            id = "night_city",
            title = "Sudirman_Malam_HDR.jpg",
            originalRes = "1080p • 2.4 MB",
            fileSizeLabel = "2.4 MB",
            recommendedMode = EditorMode.WARNA_AI,
            drawableRes = R.drawable.img_sample_night_city,
            isVideoSample = true
        ),
        MediaSample(
            id = "portrait",
            title = "Potret_Senja_Jakarta.jpg",
            originalRes = "720p • 1.8 MB",
            fileSizeLabel = "1.8 MB",
            recommendedMode = EditorMode.WAJAH_AI,
            drawableRes = R.drawable.img_sample_portrait,
            isVideoSample = false
        ),
        MediaSample(
            id = "vintage",
            title = "Jogja_Heritage_1994.jpg",
            originalRes = "480p • 940 KB",
            fileSizeLabel = "940 KB",
            recommendedMode = EditorMode.FOTO_HD,
            drawableRes = R.drawable.img_sample_vintage,
            isVideoSample = false
        )
    )

    val videoClips = listOf(
        VideoClipSample(
            id = "vlog_4k",
            title = "Vlog_Malam_Jakarta_4K.mp4",
            resolutionLabel = "4K • 60 FPS",
            sizeMb = 480f,
            durationSec = 94,
            previewRes = R.drawable.img_sample_night_city
        ),
        VideoClipSample(
            id = "dokumenter",
            title = "Dokumenter_Malioboro.mp4",
            resolutionLabel = "1080p • 60 FPS",
            sizeMb = 260f,
            durationSec = 135,
            previewRes = R.drawable.img_sample_vintage
        ),
        VideoClipSample(
            id = "cinema_raw",
            title = "Reel_Potret_Senja_RAW.mov",
            resolutionLabel = "4K • 30 FPS",
            sizeMb = 920f,
            durationSec = 78,
            previewRes = R.drawable.img_sample_portrait
        )
    )

    val initialRecentProjects = listOf(
        RecentProject(
            id = "p1",
            title = "Sudirman_Malam_8K.jpg",
            specSummary = "8K Ultra HD • AI Malam & HDR",
            timestampLabel = "Baru saja",
            mode = EditorMode.WARNA_AI,
            sampleId = "night_city",
            thumbnailRes = R.drawable.img_sample_night_city,
            badgeTag = "8K HDR"
        ),
        RecentProject(
            id = "p2",
            title = "Potret_Senja_Restored.jpg",
            specSummary = "8K Ultra HD • Wajah AI +400%",
            timestampLabel = "18 menit lalu",
            mode = EditorMode.WAJAH_AI,
            sampleId = "portrait",
            thumbnailRes = R.drawable.img_sample_portrait,
            badgeTag = "WAJAH AI"
        ),
        RecentProject(
            id = "p3",
            title = "Vlog_Malam_HEVC.mp4",
            specSummary = "480 MB → 124 MB • Hemat 74%",
            timestampLabel = "1 jam lalu",
            mode = EditorMode.KOMPRES_VIDEO,
            sampleId = "night_city",
            thumbnailRes = R.drawable.img_sample_night_city,
            isCompressed = true,
            badgeTag = "-74% MB"
        ),
        RecentProject(
            id = "p4",
            title = "Jogja_Heritage_1994.jpg",
            specSummary = "Restorasi Foto Lama • Warna AI",
            timestampLabel = "Kemarin",
            mode = EditorMode.FOTO_HD,
            sampleId = "vintage",
            thumbnailRes = R.drawable.img_sample_vintage,
            badgeTag = "RESTORASI"
        )
    )
}

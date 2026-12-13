package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CompressionPreset
import com.example.model.CompressorResolution
import com.example.model.SampleCatalog
import com.example.model.VideoClipSample
import com.example.model.VideoCodec
import com.example.ui.components.FreeUnlockedBadge
import com.example.ui.components.LuminaGradientButton
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.FreeEmerald
import com.example.ui.theme.FreeEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OledBackground
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LuminaUiState
import kotlin.math.roundToInt

@Composable
fun CompressorScreen(
    uiState: LuminaUiState,
    onNavigateBack: () -> Unit,
    onPickVideo: () -> Unit,
    onSelectVideoSample: (VideoClipSample) -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onManualTargetChange: (Float) -> Unit,
    onSelectCodec: (VideoCodec) -> Unit,
    onSelectResolution: (CompressorResolution) -> Unit,
    onStartCompress: () -> Unit,
    onClearMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearMessage()
        }
    }

    Scaffold(
        containerColor = OledBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                color = SurfaceDark.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LuminaGradientButton(
                        text = "Kompres & Ekspor (${uiState.estimatedCompressedMb.roundToInt()} MB)",
                        icon = Icons.Rounded.Compress,
                        onClick = onStartCompress,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        testTag = "compressor_export_button"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBackground)
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter)
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier.testTag("compressor_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali ke Beranda",
                                    tint = TextPrimary
                                )
                            }
                            Column {
                                Text(
                                    text = "Kompresor Video Pintar",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Tanpa batas durasi • 100% Gratis",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FreeEmerald
                                )
                            }
                        }
                        FreeUnlockedBadge(text = "GRATIS")
                    }
                }

                // Active Video Source Card + Picker
                item {
                    VideoSourceSelectorCard(
                        uiState = uiState,
                        onPickVideo = onPickVideo,
                        onSelectVideoSample = onSelectVideoSample
                    )
                }

                // Reusable Smart Compressor Control Panel
                item {
                    SmartCompressorControlPanel(
                        uiState = uiState,
                        onSelectPreset = onSelectPreset,
                        onManualTargetChange = onManualTargetChange,
                        onSelectCodec = onSelectCodec,
                        onSelectResolution = onSelectResolution
                    )
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
fun VideoSourceSelectorCard(
    uiState: LuminaUiState,
    onPickVideo: () -> Unit,
    onSelectVideoSample: (VideoClipSample) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceElevated)
                ) {
                    val videoThumb = if (uiState.pickedVideoUri != null) uiState.pickedVideoThumbnail else null
                    if (videoThumb != null && !videoThumb.isRecycled) {
                        Image(
                            bitmap = videoThumb.asImageBitmap(),
                            contentDescription = uiState.compressionSourceTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = uiState.activeVideoClip.previewRes),
                            contentDescription = uiState.compressionSourceTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA090B10)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.compressionSourceTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${uiState.compressionSourceSizeMb.roundToInt()} MB • ${uiState.activeVideoClip.resolutionLabel} • ${uiState.compressionDurationSec} dtk",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPickVideo)
                        .testTag("pick_video_compressor_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricBlueContainer,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = "Pilih video dari galeri",
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Pilih Video",
                            style = MaterialTheme.typography.labelMedium.copy(color = ElectricBlue)
                        )
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SampleCatalog.videoClips, key = { it.id }) { clip ->
                    val selected = uiState.pickedVideoUri == null && uiState.activeVideoClip.id == clip.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectVideoSample(clip) }
                            .testTag("sample_video_${clip.id}"),
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) ElectricVioletContainer else SurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ElectricViolet else SurfaceBorder
                        )
                    ) {
                        Text(
                            text = "${clip.title.substringBefore(".")} (${clip.sizeMb.roundToInt()} MB)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) TextPrimary else TextSecondary
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SmartCompressorControlPanel(
    uiState: LuminaUiState,
    onSelectPreset: (CompressionPreset) -> Unit,
    onManualTargetChange: (Float) -> Unit,
    onSelectCodec: (VideoCodec) -> Unit,
    onSelectResolution: (CompressorResolution) -> Unit
) {
    val sourceMb = uiState.compressionSourceSizeMb.roundToInt()
    val targetMb = uiState.estimatedCompressedMb.roundToInt()
    val savedMb = uiState.savedMb.roundToInt()
    val savedPct = uiState.savedPercent

    val animatedRatio by animateFloatAsState(
        targetValue = (uiState.estimatedCompressedMb / uiState.compressionSourceSizeMb.coerceAtLeast(1f)).coerceIn(0.08f, 0.95f),
        animationSpec = tween(250),
        label = "compression_ratio_anim"
    )

    val minTargetMb = (uiState.compressionSourceSizeMb * 0.08f).coerceAtLeast(8f)
    val maxTargetMb = (uiState.compressionSourceSizeMb * 0.94f).coerceAtLeast(minTargetMb + 1f)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Real-time Size Estimation Calculator Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SurfaceDark,
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("size_estimator_card")
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ElectricBlueContainer.copy(alpha = 0.25f),
                                SurfaceDark
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KALKULATOR ESTIMASI REAL-TIME",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = FreeEmeraldContainer,
                        border = BorderStroke(1.dp, FreeEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Hemat $savedMb MB (-$savedPct%)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = FreeEmerald,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("savings_badge")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Ukuran Awal",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "$sourceMb MB",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = TextSecondary
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Estimasi Target",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricBlue
                        )
                        Text(
                            text = "$targetMb MB",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            modifier = Modifier.testTag("estimated_target_mb_text")
                        )
                    }
                }

                // Visual comparison bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SurfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedRatio)
                                .height(12.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(ElectricBlue, FreeEmerald))
                                )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = ElectricViolet,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Bitrate ~${String.format("%.1f", uiState.estimatedBitrateMbps)} Mbps",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HighQuality,
                                contentDescription = null,
                                tint = FreeEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Kejernihan ${uiState.qualityScorePercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(color = FreeEmerald)
                            )
                        }
                    }
                }
            }
        }

        // Preset Cepat (4 Presets)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Preset Cepat",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val rows = CompressionPreset.entries.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            val selected = uiState.compressionPreset == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectPreset(preset) }
                                    .testTag("preset_${preset.name.lowercase()}"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) ElectricBlueContainer else SurfaceDark,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ElectricBlue else SurfaceBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) ElectricBlue else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = ElectricBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manual Target MB Slider
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceDark,
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Target Ukuran Manual (MB)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElectricVioletContainer
                    ) {
                        Text(
                            text = "${uiState.estimatedCompressedMb.roundToInt()} MB",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ElectricViolet,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Slider(
                    value = uiState.estimatedCompressedMb.coerceIn(minTargetMb, maxTargetMb),
                    onValueChange = onManualTargetChange,
                    valueRange = minTargetMb..maxTargetMb,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_target_mb_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricBlue,
                        activeTrackColor = ElectricBlue,
                        inactiveTrackColor = SurfaceElevated
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Min ${minTargetMb.roundToInt()} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Maks ${maxTargetMb.roundToInt()} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Pilihan Codec (H.265 HEVC vs H.264)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Pilihan Codec Video",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VideoCodec.entries.forEach { codec ->
                    val selected = uiState.selectedCodec == codec
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectCodec(codec) }
                            .testTag("codec_${codec.shortCode.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ElectricVioletContainer else SurfaceDark,
                        border = BorderStroke(1.dp, if (selected) ElectricViolet else SurfaceBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = codec.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) ElectricBlue else TextPrimary
                                )
                                if (codec == VideoCodec.HEVC) {
                                    Text(
                                        text = "HEMAT",
                                        style = MaterialTheme.typography.labelSmall.copy(color = FreeEmerald)
                                    )
                                }
                            }
                            Text(
                                text = codec.efficiencySummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Resolusi Output (4K / 1080p / 720p)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Resolusi Output",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompressorResolution.entries.forEach { res ->
                    val selected = uiState.compressorResolution == res
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectResolution(res) }
                            .testTag("comp_res_${res.label.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ElectricBlueContainer else SurfaceDark,
                        border = BorderStroke(1.dp, if (selected) ElectricBlue else SurfaceBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = res.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) ElectricBlue else TextPrimary
                            )
                            Text(
                                text = res.subLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

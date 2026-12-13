package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.CompressionPreset
import com.example.model.CompressorResolution
import com.example.model.EditorMode
import com.example.model.MediaSample
import com.example.model.SampleCatalog
import com.example.model.TargetResolution
import com.example.model.VideoClipSample
import com.example.model.VideoCodec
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
fun EditorScreen(
    uiState: LuminaUiState,
    onNavigateBack: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onSelectSample: (MediaSample) -> Unit,
    onSelectMode: (EditorMode) -> Unit,
    onSplitChange: (Float) -> Unit,
    onSelectResolution: (TargetResolution) -> Unit,
    onToggleFps60: (Boolean) -> Unit,
    onDetailChange: (Float) -> Unit,
    onSharpnessChange: (Float) -> Unit,
    onNoiseReductionChange: (Float) -> Unit,
    onSelectVideoSample: (VideoClipSample) -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onManualTargetChange: (Float) -> Unit,
    onSelectCodec: (VideoCodec) -> Unit,
    onSelectCompressorResolution: (CompressorResolution) -> Unit,
    onExportClick: () -> Unit,
    onEnsurePreview: () -> Unit,
    onClearMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        onEnsurePreview()
    }
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearMessage()
        }
    }

    val isCompressorTab = uiState.editorMode == EditorMode.KOMPRES_VIDEO

    Scaffold(
        containerColor = OledBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Surface(
                color = SurfaceDark.copy(alpha = 0.97f),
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
                        text = if (isCompressorTab) {
                            "Kompres & Ekspor (${uiState.estimatedCompressedMb.roundToInt()} MB)"
                        } else {
                            "Tingkatkan & Ekspor HD"
                        },
                        icon = if (isCompressorTab) Icons.Rounded.Compress else Icons.Rounded.AutoAwesome,
                        onClick = onExportClick,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        testTag = "enhance_export_button"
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Bar
                item {
                    EditorTopBar(
                        title = uiState.displayedMediaTitle,
                        meta = uiState.displayedMediaOriginalMeta,
                        onBack = onNavigateBack,
                        onPickMedia = if (uiState.editorMode == EditorMode.VIDEO_4K || isCompressorTab) {
                            onPickVideo
                        } else {
                            onPickImage
                        }
                    )
                }

                // Interactive Before / After Comparison Slider
                item {
                    BeforeAfterComparisonViewport(
                        uiState = uiState,
                        onSplitChange = onSplitChange
                    )
                }

                // Sample Quick Switcher (when using studio samples or to test other samples)
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(SampleCatalog.mediaSamples, key = { it.id }) { sample ->
                            val selected = uiState.pickedImageUri == null && uiState.activeSample.id == sample.id
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSelectSample(sample) }
                                    .testTag("editor_sample_${sample.id}"),
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) ElectricBlueContainer else SurfaceDark,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ElectricBlue else SurfaceBorder
                                )
                            ) {
                                Text(
                                    text = sample.title.substringBefore("."),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) ElectricBlue else TextSecondary
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Mode Tabs: Foto HD, Video 4K, Wajah AI, Warna AI, Kompres Video
                item {
                    EditorModeTabStrip(
                        activeMode = uiState.editorMode,
                        onSelectMode = onSelectMode
                    )
                }

                // Dynamic Panel: Enhancer Controls OR Smart Compressor Panel
                if (isCompressorTab) {
                    item {
                        VideoSourceSelectorCard(
                            uiState = uiState,
                            onPickVideo = onPickVideo,
                            onSelectVideoSample = onSelectVideoSample
                        )
                    }
                    item {
                        SmartCompressorControlPanel(
                            uiState = uiState,
                            onSelectPreset = onSelectPreset,
                            onManualTargetChange = onManualTargetChange,
                            onSelectCodec = onSelectCodec,
                            onSelectResolution = onSelectCompressorResolution
                        )
                    }
                } else {
                    item {
                        ResolutionAndFpsPanel(
                            uiState = uiState,
                            onSelectResolution = onSelectResolution,
                            onToggleFps60 = onToggleFps60
                        )
                    }
                    item {
                        EnhancementSlidersPanel(
                            uiState = uiState,
                            onDetailChange = onDetailChange,
                            onSharpnessChange = onSharpnessChange,
                            onNoiseReductionChange = onNoiseReductionChange
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun EditorTopBar(
    title: String,
    meta: String,
    onBack: () -> Unit,
    onPickMedia: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("editor_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$meta • Gratis Tanpa Batas",
                    style = MaterialTheme.typography.bodySmall,
                    color = FreeEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onPickMedia)
                .testTag("editor_import_media_button"),
            shape = RoundedCornerShape(12.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Impor media galeri",
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Impor",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary)
                )
            }
        }
    }
}

@Composable
fun BeforeAfterComparisonViewport(
    uiState: LuminaUiState,
    onSplitChange: (Float) -> Unit
) {
    // Before filter: muted saturation + slight haze to clearly demonstrate unenhanced source
    val beforeMatrix = remember {
        ColorMatrix().apply {
            setToSaturation(0.45f)
            val dim = floatArrayOf(
                0.86f, 0f, 0f, 0f, 14f,
                0f, 0.86f, 0f, 0f, 12f,
                0f, 0f, 0.82f, 0f, 8f,
                0f, 0f, 0f, 1f, 0f
            )
            timesAssign(ColorMatrix(dim))
        }
    }

    // After filter: reactive to Detail, Sharpness, Noise Reduction & Mode
    val afterMatrix = remember(
        uiState.detailLevel,
        uiState.sharpnessLevel,
        uiState.noiseReductionLevel,
        uiState.editorMode,
        uiState.targetResolution
    ) {
        val contrast = 1.04f + (uiState.sharpnessLevel * 0.18f) + (uiState.detailLevel * 0.08f)
        val translate = (-0.5f * (contrast - 1f)) * 255f + (uiState.noiseReductionLevel * 6f)
        val saturation = when (uiState.editorMode) {
            EditorMode.WARNA_AI -> 1.18f + uiState.detailLevel * 0.24f
            EditorMode.WAJAH_AI -> 1.08f + uiState.detailLevel * 0.10f
            else -> 1.06f + uiState.detailLevel * 0.14f
        }
        ColorMatrix().apply {
            setToSaturation(saturation)
            val cMatrix = floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
            timesAssign(ColorMatrix(cMatrix))
        }
    }

    val splitFraction = uiState.splitFraction.coerceIn(0.04f, 0.96f)
    val rightRevealShape = remember(splitFraction) {
        GenericShape { size, _ ->
            val startX = size.width * splitFraction
            moveTo(startX, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(startX, size.height)
            close()
        }
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(2.2.dp)
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .clip(RoundedCornerShape(24.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            onSplitChange(offset.x / size.width.toFloat())
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0) {
                            onSplitChange(change.position.x / size.width.toFloat())
                        }
                    }
                }
                .testTag("before_after_slider")
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val dividerX = (widthPx * splitFraction).roundToInt()

            // BEFORE Layer (Full container, degraded source simulation)
            Box(modifier = Modifier.fillMaxSize()) {
                ComparisonMediaImage(
                    pickedBitmap = uiState.pickedVideoThumbnail,
                    pickedUri = uiState.pickedImageUri,
                    fallbackRes = uiState.activeSample.drawableRes,
                    contentDescription = "Pratinjau Sebelum Ditingkatkan",
                    colorFilter = ColorFilter.colorMatrix(beforeMatrix),
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                )
                // Subtle film noise / low-res haze speckles on Before side
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 18.dp.toPx()
                    var y = 0f
                    var toggle = false
                    while (y < size.height) {
                        var x = if (toggle) step / 2f else 0f
                        while (x < size.width * splitFraction) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.045f),
                                radius = 1.1.dp.toPx(),
                                center = Offset(x, y)
                            )
                            x += step
                        }
                        toggle = !toggle
                        y += step
                    }
                }
            }

            // AFTER Layer (Clipped from splitX to right edge, real unsharp-mask sharpened preview)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(rightRevealShape)
            ) {
                val sharpenedBitmap = uiState.enhancedPreviewBitmap
                if (sharpenedBitmap != null && !sharpenedBitmap.isRecycled) {
                    Image(
                        bitmap = sharpenedBitmap.asImageBitmap(),
                        contentDescription = "Pratinjau Sesudah AI Tajam",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ComparisonMediaImage(
                        pickedBitmap = uiState.pickedVideoThumbnail,
                        pickedUri = uiState.pickedImageUri,
                        fallbackRes = uiState.activeSample.drawableRes,
                        contentDescription = "Pratinjau Sesudah AI",
                        colorFilter = ColorFilter.colorMatrix(afterMatrix),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Top floating labels: SEBELUM | SESUDAH
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC090B10),
                    border = BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Text(
                        text = "SEBELUM",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ElectricBlueContainer.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f))
                ) {
                    val fpsSuffix = if (uiState.editorMode == EditorMode.VIDEO_4K && uiState.fps60Enabled) {
                        " • 60FPS"
                    } else ""
                    Text(
                        text = "SESUDAH • ${uiState.targetResolution.label}$fpsSuffix",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Vertical luminous divider line + draggable thumb handle
            Box(
                modifier = Modifier
                    .offset { IntOffset(dividerX - with(density) { 1.dp.roundToPx() }, 0) }
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(ElectricBlue, ElectricViolet, ElectricBlue)
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            dividerX - with(density) { 22.dp.roundToPx() },
                            with(density) { (maxHeight / 2 - 22.dp).roundToPx() }
                        )
                    }
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(OledBackground.copy(alpha = 0.92f))
                    .border(2.dp, ElectricBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CompareArrows,
                    contentDescription = "Geser pembanding Sebelum dan Sesudah",
                    tint = ElectricBlue,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Bottom quick split reset & live indicator
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC090B10)
                ) {
                    Text(
                        text = "Geser untuk bandingkan (${(splitFraction * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSplitChange(0.5f) }
                        .testTag("reset_split_button"),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC090B10),
                    border = BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Reset posisi 50%",
                            tint = ElectricBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "50%",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricBlue)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMediaImage(
    pickedBitmap: Bitmap?,
    pickedUri: Uri?,
    fallbackRes: Int,
    contentDescription: String,
    colorFilter: ColorFilter,
    modifier: Modifier = Modifier
) {
    when {
        pickedBitmap != null && !pickedBitmap.isRecycled -> {
            Image(
                bitmap = pickedBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
        pickedUri != null -> {
            AsyncImage(
                model = pickedUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun EditorModeTabStrip(
    activeMode: EditorMode,
    onSelectMode: (EditorMode) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(EditorMode.entries, key = { it.name }) { mode ->
            val selected = activeMode == mode
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMode(mode) }
                    .testTag("mode_tab_${mode.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    if (mode == EditorMode.KOMPRES_VIDEO) ElectricVioletContainer else ElectricBlueContainer
                } else SurfaceDark,
                border = BorderStroke(
                    1.dp,
                    if (selected) {
                        if (mode == EditorMode.KOMPRES_VIDEO) ElectricViolet else ElectricBlue
                    } else SurfaceBorder
                )
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (selected) {
                            if (mode == EditorMode.KOMPRES_VIDEO) ElectricViolet else ElectricBlue
                        } else TextSecondary
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun ResolutionAndFpsPanel(
    uiState: LuminaUiState,
    onSelectResolution: (TargetResolution) -> Unit,
    onToggleFps60: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Resolusi Output",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Est. ${String.format("%.1f", uiState.estimatedEnhancedSizeMb)} MB • Gratis",
                    style = MaterialTheme.typography.labelSmall.copy(color = FreeEmerald)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TargetResolution.entries.forEach { res ->
                    val selected = uiState.targetResolution == res
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectResolution(res) }
                            .testTag("res_chip_${res.label.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ElectricBlueContainer else SurfaceElevated,
                        border = BorderStroke(
                            1.5.dp,
                            if (selected) ElectricBlue else SurfaceBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = res.label,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ElectricBlue else TextPrimary
                                )
                            )
                            Text(
                                text = res.dimensionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = TextSecondary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 60 FPS Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (uiState.fps60Enabled) ElectricViolet.copy(alpha = 0.6f) else SurfaceBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleFps60(!uiState.fps60Enabled) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("fps_60_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ElectricVioletContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = ElectricViolet,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Frame Boost 60 FPS",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Gerakan super mulus tanpa patah-patah",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = uiState.fps60Enabled,
                        onCheckedChange = onToggleFps60,
                        modifier = Modifier.testTag("fps_60_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF06101B),
                            checkedTrackColor = ElectricViolet,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = SurfaceDark
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun EnhancementSlidersPanel(
    uiState: LuminaUiState,
    onDetailChange: (Float) -> Unit,
    onSharpnessChange: (Float) -> Unit,
    onNoiseReductionChange: (Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Kontrol Presisi AI",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            ParameterSliderRow(
                label = "Detail Tekstur AI",
                value = uiState.detailLevel,
                accentColor = ElectricBlue,
                testTag = "slider_detail",
                onValueChange = onDetailChange
            )

            ParameterSliderRow(
                label = "Ketajaman Tepi",
                value = uiState.sharpnessLevel,
                accentColor = ElectricViolet,
                testTag = "slider_sharpness",
                onValueChange = onSharpnessChange
            )

            ParameterSliderRow(
                label = "Pengurangan Noise",
                value = uiState.noiseReductionLevel,
                accentColor = FreeEmerald,
                testTag = "slider_noise_reduction",
                onValueChange = onNoiseReductionChange
            )
        }
    }
}

@Composable
private fun ParameterSliderRow(
    label: String,
    value: Float,
    accentColor: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = SurfaceElevated
            )
        )
    }
}

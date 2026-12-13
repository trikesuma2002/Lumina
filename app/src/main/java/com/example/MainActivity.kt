package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.model.AppDestination
import com.example.model.EditorMode
import com.example.model.TargetResolution
import com.example.ui.components.ExportResultSheet
import com.example.ui.components.QuickActionBottomSheet
import com.example.ui.components.RenderingSimulationDialog
import com.example.ui.screens.CompressorScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.LuminaHDTheme
import com.example.viewmodel.LuminaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LuminaHDTheme {
                LuminaHDApp()
            }
        }
    }
}

@Composable
fun LuminaHDApp(
    viewModel: LuminaViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showQuickActions by remember { mutableStateOf(false) }

    // 1) System Photo Picker launchers (with automatic SAF OpenDocument fallback)
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserImagePicked(context, uri)
            if (navController.currentDestination?.route != AppDestination.EDITOR.route) {
                navController.navigate(AppDestination.EDITOR.route)
            }
        }
    }

    val editorVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserVideoPickedForEditor(context, uri)
            if (navController.currentDestination?.route != AppDestination.EDITOR.route) {
                navController.navigate(AppDestination.EDITOR.route)
            }
        }
    }

    val compressorVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserVideoPickedForCompressor(context, uri)
        }
    }

    // 2) Storage Access Framework (OpenDocument) launchers — always works across all folders & emulators
    val openAnyMediaDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserMediaPicked(context, uri)
            if (navController.currentDestination?.route != AppDestination.EDITOR.route) {
                navController.navigate(AppDestination.EDITOR.route)
            }
        }
    }

    val openImageDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserImagePicked(context, uri)
            if (navController.currentDestination?.route != AppDestination.EDITOR.route) {
                navController.navigate(AppDestination.EDITOR.route)
            }
        }
    }

    val openEditorVideoDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserVideoPickedForEditor(context, uri)
            if (navController.currentDestination?.route != AppDestination.EDITOR.route) {
                navController.navigate(AppDestination.EDITOR.route)
            }
        }
    }

    val openCompressorVideoDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onUserVideoPickedForCompressor(context, uri)
        }
    }

    fun launchPhotoPickerWithFallback() {
        val launched = runCatching {
            if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
                imagePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } else {
                openImageDocumentLauncher.launch(arrayOf("image/*"))
            }
        }.isSuccess
        if (!launched) {
            runCatching { openImageDocumentLauncher.launch(arrayOf("image/*")) }
                .onFailure { viewModel.showMessage("Tidak dapat membuka pemilih foto") }
        }
    }

    fun launchEditorVideoPickerWithFallback() {
        val launched = runCatching {
            if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
                editorVideoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            } else {
                openEditorVideoDocumentLauncher.launch(arrayOf("video/*"))
            }
        }.isSuccess
        if (!launched) {
            runCatching { openEditorVideoDocumentLauncher.launch(arrayOf("video/*")) }
                .onFailure { viewModel.showMessage("Tidak dapat membuka pemilih video") }
        }
    }

    fun launchCompressorVideoPickerWithFallback() {
        runCatching {
            openCompressorVideoDocumentLauncher.launch(arrayOf("video/*"))
        }.onFailure {
            runCatching {
                compressorVideoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            }.onFailure {
                viewModel.showMessage("Tidak dapat membuka pemilih video")
            }
        }
    }

    fun launchAnyMediaDocumentPicker() {
        runCatching {
            openAnyMediaDocumentLauncher.launch(arrayOf("image/*", "video/*"))
        }.onFailure {
            launchPhotoPickerWithFallback()
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppDestination.STUDIO.route,
        enterTransition = { fadeIn() + slideInHorizontally { it / 10 } },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() + slideOutHorizontally { it / 10 } }
    ) {
        composable(AppDestination.STUDIO.route) {
            StudioScreen(
                uiState = uiState,
                onOpenHero8K = {
                    viewModel.openFeatureFromStudio(
                        mode = EditorMode.FOTO_HD,
                        sampleId = "night_city",
                        forceResolution = TargetResolution.RES_8K,
                        forceFps60 = false,
                        context = context
                    )
                    navController.navigate(AppDestination.EDITOR.route)
                },
                onOpenFeatureMode = { mode, sampleId, res, fps60 ->
                    viewModel.openFeatureFromStudio(mode, sampleId, res, fps60, context)
                    navController.navigate(AppDestination.EDITOR.route)
                },
                onOpenCompressor = {
                    navController.navigate(AppDestination.COMPRESSOR.route)
                },
                onOpenRecentProject = { project ->
                    viewModel.openRecentProject(project, context)
                    if (project.isCompressed) {
                        navController.navigate(AppDestination.COMPRESSOR.route)
                    } else {
                        navController.navigate(AppDestination.EDITOR.route)
                    }
                },
                onOpenQuickActions = { showQuickActions = true },
                onClearMessage = viewModel::clearMessage
            )
        }

        composable(AppDestination.EDITOR.route) {
            EditorScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onPickImage = { launchAnyMediaDocumentPicker() },
                onPickVideo = { launchAnyMediaDocumentPicker() },
                onSelectSample = { sample -> viewModel.selectSample(sample, context) },
                onSelectMode = { mode -> viewModel.selectEditorMode(mode, context) },
                onSplitChange = viewModel::updateSplitFraction,
                onSelectResolution = viewModel::setTargetResolution,
                onToggleFps60 = viewModel::setFps60Enabled,
                onDetailChange = { v -> viewModel.setDetailLevel(v, context) },
                onSharpnessChange = { v -> viewModel.setSharpnessLevel(v, context) },
                onNoiseReductionChange = { v -> viewModel.setNoiseReductionLevel(v, context) },
                onSelectVideoSample = viewModel::selectVideoClipSample,
                onSelectPreset = viewModel::selectCompressionPreset,
                onManualTargetChange = viewModel::setManualTargetMb,
                onSelectCodec = viewModel::selectVideoCodec,
                onSelectCompressorResolution = viewModel::selectCompressorResolution,
                onExportClick = viewModel::startEnhanceExport,
                onEnsurePreview = {
                    if (uiState.enhancedPreviewBitmap == null) {
                        viewModel.refreshEnhancedPreview(context, immediate = true)
                    }
                },
                onClearMessage = viewModel::clearMessage
            )
        }

        composable(AppDestination.COMPRESSOR.route) {
            CompressorScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onPickVideo = { launchCompressorVideoPickerWithFallback() },
                onSelectVideoSample = viewModel::selectVideoClipSample,
                onSelectPreset = viewModel::selectCompressionPreset,
                onManualTargetChange = viewModel::setManualTargetMb,
                onSelectCodec = viewModel::selectVideoCodec,
                onSelectResolution = viewModel::selectCompressorResolution,
                onStartCompress = viewModel::startCompressionExport,
                onClearMessage = viewModel::clearMessage
            )
        }
    }

    if (showQuickActions) {
        QuickActionBottomSheet(
            onDismiss = { showQuickActions = false },
            onImportPhoto = { launchPhotoPickerWithFallback() },
            onImportVideo = { launchEditorVideoPickerWithFallback() },
            onImportFromFiles = { launchAnyMediaDocumentPicker() },
            onOpenCompressor = {
                navController.navigate(AppDestination.COMPRESSOR.route)
            },
            onTrySample8K = {
                viewModel.openFeatureFromStudio(
                    mode = EditorMode.FOTO_HD,
                    sampleId = "portrait",
                    forceResolution = TargetResolution.RES_8K,
                    forceFps60 = false,
                    context = context
                )
                navController.navigate(AppDestination.EDITOR.route)
            }
        )
    }

    RenderingSimulationDialog(
        renderState = uiState.renderState,
        onCancel = viewModel::cancelRendering
    )

    ExportResultSheet(
        result = uiState.exportResult,
        onDismiss = viewModel::dismissExportResult,
        onSaveToGallery = { viewModel.saveExportToGallery(context) },
        onShare = {
            val result = uiState.exportResult
            if (result != null) {
                val shareText = "Baru saja memproses ${result.title} dengan LuminaHD (100% Gratis): ${result.afterSummary} • ${result.highlightMetric}"
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    val savedUri = result.savedUri
                    if (savedUri != null) {
                        type = if (result.isCompression) "video/*" else "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, savedUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } else {
                        type = "text/plain"
                    }
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                val shareIntent = Intent.createChooser(sendIntent, "Bagikan hasil LuminaHD")
                runCatching {
                    context.startActivity(shareIntent)
                }.onFailure {
                    viewModel.showMessage("Siap dibagikan: ${result.afterSummary}")
                }
            }
        }
    )
}

package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.EditorMode
import com.example.model.TargetResolution
import com.example.viewmodel.LuminaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedMediaOutcome(
    val uri: Uri,
    val folderLabel: String
)

object MediaSaver {

    suspend fun saveExportedMediaToGallery(
        context: Context,
        state: LuminaUiState,
        isCompression: Boolean
    ): Result<SavedMediaOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            if (isCompression && state.pickedVideoUri != null) {
                val uri = saveVideoCopyToMediaStore(
                    context = context,
                    sourceUri = state.pickedVideoUri,
                    displayName = "LuminaHD_${state.compressorResolution.label}_$timestamp.mp4"
                )
                return@runCatching SavedMediaOutcome(
                    uri = uri,
                    folderLabel = "Movies/LuminaHD"
                )
            }

            val sourceBitmap = decodeSourceBitmap(context, state, isCompression)
            val enhancedBitmap = renderEnhancedBitmap(sourceBitmap, state, isCompression)
            if (enhancedBitmap !== sourceBitmap) {
                sourceBitmap.recycle()
            }

            val filePrefix = if (isCompression) {
                "LuminaHD_Preview_${state.compressorResolution.label}"
            } else {
                "LuminaHD_${state.targetResolution.label}"
            }
            val displayName = "${filePrefix}_$timestamp.jpg"
            val savedUri = saveBitmapToMediaStore(context, enhancedBitmap, displayName)
            enhancedBitmap.recycle()

            SavedMediaOutcome(
                uri = savedUri,
                folderLabel = "Pictures/LuminaHD"
            )
        }
    }

    private fun decodeSourceBitmap(
        context: Context,
        state: LuminaUiState,
        isCompression: Boolean
    ): Bitmap {
        val uri = if (!isCompression) state.pickedImageUri else null
        if (uri != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxEdge = max(info.size.width, info.size.height)
                    if (maxEdge > 2400) {
                        val scale = 2400f / maxEdge.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
                if (decoded != null) return decoded
            }
        }

        val fallbackRes = if (isCompression) {
            state.activeVideoClip.previewRes
        } else {
            state.activeSample.drawableRes
        }
        return BitmapFactory.decodeResource(context.resources, fallbackRes)
            ?: throw IOException("Gagal membaca sumber gambar")
    }

    private fun renderEnhancedBitmap(
        source: Bitmap,
        state: LuminaUiState,
        isCompression: Boolean
    ): Bitmap {
        val maxTargetSide = when {
            isCompression -> 1920
            state.targetResolution == TargetResolution.RES_2K -> 2560
            state.targetResolution == TargetResolution.RES_4K -> 3200
            else -> 3840
        }

        val srcMax = max(source.width, source.height).coerceAtLeast(1)
        val scale = (maxTargetSide.toFloat() / srcMax.toFloat()).coerceIn(1f, 2.5f)
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(source.width)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(source.height)

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val contrast = 1.04f + (state.sharpnessLevel * 0.18f) + (state.detailLevel * 0.08f)
        val translate = (-0.5f * (contrast - 1f)) * 255f + (state.noiseReductionLevel * 6f)
        val saturation = when (state.editorMode) {
            EditorMode.WARNA_AI -> 1.18f + state.detailLevel * 0.24f
            EditorMode.WAJAH_AI -> 1.08f + state.detailLevel * 0.10f
            else -> 1.06f + state.detailLevel * 0.14f
        }

        val matrix = ColorMatrix().apply {
            setSaturation(saturation)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        val dstRect = android.graphics.Rect(0, 0, targetW, targetH)
        canvas.drawBitmap(source, null, dstRect, paint)
        return output
    }

    private fun saveBitmapToMediaStore(
        context: Context,
        bitmap: Bitmap,
        displayName: String
    ): Uri {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/LuminaHD"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val itemUri = resolver.insert(collection, values)
                ?: throw IOException("Tidak dapat membuat berkas di Galeri")
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)) {
                        throw IOException("Gagal menulis gambar JPEG")
                    }
                } ?: throw IOException("Stream galeri tidak tersedia")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                return itemUri
            } catch (e: Exception) {
                resolver.delete(itemUri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val insertedUrl = MediaStore.Images.Media.insertImage(
                resolver,
                bitmap,
                displayName,
                "LuminaHD Ultra HD"
            ) ?: throw IOException("Gagal menyimpan foto ke Galeri")
            return Uri.parse(insertedUrl)
        }
    }

    private fun saveVideoCopyToMediaStore(
        context: Context,
        sourceUri: Uri,
        displayName: String
    ): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/LuminaHD"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val itemUri = resolver.insert(collection, values)
            ?: throw IOException("Tidak dapat membuat video di Galeri")
        try {
            resolver.openInputStream(sourceUri)?.use { input ->
                resolver.openOutputStream(itemUri)?.use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                } ?: throw IOException("Stream tujuan video tidak tersedia")
            } ?: throw IOException("Stream sumber video tidak tersedia")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            return itemUri
        } catch (e: Exception) {
            resolver.delete(itemUri, null, null)
            throw e
        }
    }
}

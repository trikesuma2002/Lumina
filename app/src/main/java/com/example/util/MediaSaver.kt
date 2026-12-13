package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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

    suspend fun extractVideoThumbnail(
        context: Context,
        videoUri: Uri
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, videoUri)
                val frame = retriever.getFrameAtTime(
                    500_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: retriever.frameAtTime
                frame?.let { bmp ->
                    val maxEdge = max(bmp.width, bmp.height).coerceAtLeast(1)
                    if (maxEdge > 1280) {
                        val scale = 1280f / maxEdge
                        val scaled = Bitmap.createScaledBitmap(
                            bmp,
                            (bmp.width * scale).roundToInt().coerceAtLeast(1),
                            (bmp.height * scale).roundToInt().coerceAtLeast(1),
                            true
                        )
                        if (scaled !== bmp) bmp.recycle()
                        scaled
                    } else {
                        bmp
                    }
                }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
    }

    suspend fun generateEnhancedPreviewBitmap(
        context: Context,
        state: LuminaUiState
    ): Bitmap? = withContext(Dispatchers.Default) {
        runCatching {
            val source = decodePreviewSourceBitmap(context, state) ?: return@runCatching null
            val enhanced = ImageEnhancer.enhanceBitmap(
                source = source,
                mode = state.editorMode,
                detailLevel = state.detailLevel,
                sharpnessLevel = state.sharpnessLevel,
                noiseReductionLevel = state.noiseReductionLevel,
                maxTargetSide = 960
            )
            if (enhanced !== source) {
                source.recycle()
            }
            enhanced
        }.getOrNull()
    }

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

            val sourceBitmap = decodeExportSourceBitmap(context, state, isCompression)
            val maxTargetSide = when {
                isCompression -> 1920
                state.targetResolution == TargetResolution.RES_2K -> 2200
                state.targetResolution == TargetResolution.RES_4K -> 2800
                else -> 3400
            }

            val enhancedBitmap = ImageEnhancer.enhanceBitmap(
                source = sourceBitmap,
                mode = state.editorMode,
                detailLevel = state.detailLevel,
                sharpnessLevel = state.sharpnessLevel,
                noiseReductionLevel = state.noiseReductionLevel,
                maxTargetSide = maxTargetSide
            )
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

    private fun decodePreviewSourceBitmap(
        context: Context,
        state: LuminaUiState
    ): Bitmap? {
        state.pickedVideoThumbnail?.let { thumb ->
            if (!thumb.isRecycled) {
                return thumb.copy(Bitmap.Config.ARGB_8888, false)
            }
        }
        val uri = state.pickedImageUri
        if (uri != null) {
            return decodeUriBitmap(context, uri, maxEdge = 900)
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = 1
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(context.resources, state.activeSample.drawableRes, opts)
            ?: return null
        val maxEdge = max(decoded.width, decoded.height).coerceAtLeast(1)
        return if (maxEdge > 900) {
            val scale = 900f / maxEdge
            val scaled = Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).roundToInt().coerceAtLeast(1),
                (decoded.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
            if (scaled !== decoded) decoded.recycle()
            scaled
        } else {
            decoded
        }
    }

    private fun decodeExportSourceBitmap(
        context: Context,
        state: LuminaUiState,
        isCompression: Boolean
    ): Bitmap {
        if (!isCompression) {
            state.pickedVideoThumbnail?.let { thumb ->
                if (!thumb.isRecycled) {
                    return thumb.copy(Bitmap.Config.ARGB_8888, false)
                }
            }
            state.pickedImageUri?.let { uri ->
                decodeUriBitmap(context, uri, maxEdge = 2200)?.let { return it }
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

    private fun decodeUriBitmap(context: Context, uri: Uri, maxEdge: Int): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val edge = max(info.size.width, info.size.height)
                    if (edge > maxEdge) {
                        val scale = maxEdge.toFloat() / edge.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: return@runCatching null
                val edge = max(decoded.width, decoded.height).coerceAtLeast(1)
                if (edge > maxEdge) {
                    val scale = maxEdge.toFloat() / edge.toFloat()
                    val scaled = Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).roundToInt().coerceAtLeast(1),
                        (decoded.height * scale).roundToInt().coerceAtLeast(1),
                        true
                    )
                    if (scaled !== decoded) decoded.recycle()
                    scaled
                } else {
                    decoded
                }
            }
        }.getOrNull()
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

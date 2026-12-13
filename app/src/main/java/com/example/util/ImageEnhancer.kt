package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import com.example.model.EditorMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin/Android pixel-level enhancement engine.
 * Combines progressive multi-step scaling, edge-preserving noise gating,
 * two-radius unsharp mask (micro-detail + edge crispness), and adaptive tone/HDR.
 */
object ImageEnhancer {

    fun enhanceBitmap(
        source: Bitmap,
        mode: EditorMode,
        detailLevel: Float,
        sharpnessLevel: Float,
        noiseReductionLevel: Float,
        maxTargetSide: Int
    ): Bitmap {
        val workingBitmap = progressiveUpscale(source, maxTargetSide)
        val width = workingBitmap.width
        val height = workingBitmap.height
        val total = width * height
        if (total <= 0) return workingBitmap

        val srcPixels = IntArray(total)
        workingBitmap.getPixels(srcPixels, 0, width, 0, 0, width, height)

        // Separate RGB channels for fast cache-friendly separable 3x3 + 5x5 blur
        val rArr = IntArray(total)
        val gArr = IntArray(total)
        val bArr = IntArray(total)
        for (i in 0 until total) {
            val p = srcPixels[i]
            rArr[i] = (p shr 16) and 0xFF
            gArr[i] = (p shr 8) and 0xFF
            bArr[i] = p and 0xFF
        }

        // Fine 3x3 Gaussian-like blur for razor-sharp edge unsharp mask
        val fineR = separableBlur(rArr, width, height, radius = 1)
        val fineG = separableBlur(gArr, width, height, radius = 1)
        val fineB = separableBlur(bArr, width, height, radius = 1)

        // Wider 5x5 blur for micro-texture & local contrast clarity
        val wideR = separableBlur(fineR, width, height, radius = 2)
        val wideG = separableBlur(fineG, width, height, radius = 2)
        val wideB = separableBlur(fineB, width, height, radius = 2)

        val edgeAmount = 0.55f + (sharpnessLevel.coerceIn(0f, 1f) * 1.95f)
        val microDetailAmount = 0.28f + (detailLevel.coerceIn(0f, 1f) * 0.95f)
        val noiseGate = (2f + noiseReductionLevel.coerceIn(0f, 1f) * 11f)
        val denoiseBlend = noiseReductionLevel.coerceIn(0f, 1f) * 0.45f

        val shadowLift = when (mode) {
            EditorMode.WARNA_AI -> 12f
            EditorMode.WAJAH_AI -> 7f
            else -> 4f
        }

        val outPixels = IntArray(total)
        for (i in 0 until total) {
            val a = srcPixels[i] and -0x1000000

            val r = rArr[i].toFloat()
            val g = gArr[i].toFloat()
            val b = bArr[i].toFloat()

            // High-frequency edge difference (fine) + texture difference (wide)
            val dFineR = r - fineR[i]
            val dFineG = g - fineG[i]
            val dFineB = b - fineB[i]

            val dWideR = fineR[i] - wideR[i]
            val dWideG = fineG[i] - wideG[i]
            val dWideB = fineB[i] - wideB[i]

            val lumaEdge = (abs(dFineR) + abs(dFineG) + abs(dFineB)) / 3f

            var nr: Float
            var ng: Float
            var nb: Float

            if (lumaEdge < noiseGate) {
                // Smooth low-variance flat areas (noise reduction) while keeping gentle micro-detail
                nr = r * (1f - denoiseBlend) + fineR[i] * denoiseBlend + dWideR * (microDetailAmount * 0.45f)
                ng = g * (1f - denoiseBlend) + fineG[i] * denoiseBlend + dWideG * (microDetailAmount * 0.45f)
                nb = b * (1f - denoiseBlend) + fineB[i] * denoiseBlend + dWideB * (microDetailAmount * 0.45f)
            } else {
                // Clamp edge boost gently to avoid harsh white halos
                val boostR = (dFineR * edgeAmount).coerceIn(-68f, 68f) + (dWideR * microDetailAmount).coerceIn(-36f, 36f)
                val boostG = (dFineG * edgeAmount).coerceIn(-68f, 68f) + (dWideG * microDetailAmount).coerceIn(-36f, 36f)
                val boostB = (dFineB * edgeAmount).coerceIn(-68f, 68f) + (dWideB * microDetailAmount).coerceIn(-36f, 36f)
                nr = r + boostR
                ng = g + boostG
                nb = b + boostB
            }

            // Subtle shadow recovery in dark regions
            val lum = (0.299f * nr + 0.587f * ng + 0.114f * nb)
            if (lum < 95f) {
                val lift = shadowLift * (1f - lum / 95f)
                nr += lift
                ng += lift
                nb += lift
            }

            val ir = nr.roundToInt().coerceIn(0, 255)
            val ig = ng.roundToInt().coerceIn(0, 255)
            val ib = nb.roundToInt().coerceIn(0, 255)
            outPixels[i] = a or (ir shl 16) or (ig shl 8) or ib
        }

        val sharpened = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        sharpened.setPixels(outPixels, 0, width, 0, 0, width, height)
        if (workingBitmap !== source) {
            workingBitmap.recycle()
        }

        // Final tone/vibrance/contrast pass
        val toned = applyToneColorMatrix(sharpened, mode, detailLevel, sharpnessLevel)
        if (toned !== sharpened) {
            sharpened.recycle()
        }
        return toned
    }

    private fun progressiveUpscale(source: Bitmap, maxTargetSide: Int): Bitmap {
        val srcMax = max(source.width, source.height).coerceAtLeast(1)
        val desiredMax = maxTargetSide.coerceAtLeast(srcMax)
        val targetScale = (desiredMax.toFloat() / srcMax.toFloat()).coerceIn(1f, 2.5f)
        val finalW = (source.width * targetScale).roundToInt().coerceAtLeast(source.width)
        val finalH = (source.height * targetScale).roundToInt().coerceAtLeast(source.height)

        var current = if (source.config == Bitmap.Config.ARGB_8888 && source.isMutable) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        // If scaling > 1.5x, do a 2-step progressive scale for cleaner edges
        if (targetScale > 1.55f) {
            val midW = ((source.width + finalW) / 2f).roundToInt()
            val midH = ((source.height + finalH) / 2f).roundToInt()
            val mid = Bitmap.createScaledBitmap(current, midW, midH, true)
            if (current !== source) current.recycle()
            current = mid
        }

        if (current.width != finalW || current.height != finalH) {
            val finalBmp = Bitmap.createScaledBitmap(current, finalW, finalH, true)
            if (current !== source) current.recycle()
            current = finalBmp
        }
        return current
    }

    private fun separableBlur(channel: IntArray, width: Int, height: Int, radius: Int): IntArray {
        val temp = IntArray(channel.size)
        val out = IntArray(channel.size)
        val window = radius * 2 + 1

        // Horizontal pass
        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                var sum = 0
                for (dx in -radius..radius) {
                    val sx = (x + dx).coerceIn(0, width - 1)
                    sum += channel[rowOffset + sx]
                }
                temp[rowOffset + x] = sum / window
            }
        }

        // Vertical pass
        for (y in 0 until height) {
            for (x in 0 until width) {
                var sum = 0
                for (dy in -radius..radius) {
                    val sy = (y + dy).coerceIn(0, height - 1)
                    sum += temp[sy * width + x]
                }
                out[y * width + x] = sum / window
            }
        }
        return out
    }

    private fun applyToneColorMatrix(
        source: Bitmap,
        mode: EditorMode,
        detailLevel: Float,
        sharpnessLevel: Float
    ): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val contrast = 1.03f + (sharpnessLevel * 0.14f) + (detailLevel * 0.06f)
        val translate = (-0.5f * (contrast - 1f)) * 255f + 4f
        val saturation = when (mode) {
            EditorMode.WARNA_AI -> 1.18f + detailLevel * 0.22f
            EditorMode.WAJAH_AI -> 1.06f + detailLevel * 0.10f
            else -> 1.06f + detailLevel * 0.14f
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
        canvas.drawBitmap(source, null, Rect(0, 0, source.width, source.height), paint)
        return output
    }
}

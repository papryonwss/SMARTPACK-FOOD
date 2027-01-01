package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.media.ExifInterface
import com.example.data.model.ColorAnalysisResult
import com.example.data.model.ColorHistogramData
import com.example.data.model.ColorSwatch
import com.example.data.model.DeltaEResult
import com.example.data.model.HsvColor
import com.example.data.model.LabColor
import com.example.data.model.NormalizedRoi
import com.example.data.model.RgbColor
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

object ColorMathEngine {

    /**
     * Parses a hex string like "#75B843" or "75B843" into an RgbColor.
     */
    fun parseHexToRgb(hex: String?): RgbColor? {
        if (hex.isNullOrBlank()) return null
        val cleaned = hex.trim().removePrefix("#").uppercase()
        val sixChar = when (cleaned.length) {
            3 -> cleaned.map { "$it$it" }.joinToString("")
            6 -> cleaned
            8 -> cleaned.substring(2) // strip alpha
            else -> return null
        }
        return try {
            val r = sixChar.substring(0, 2).toInt(16)
            val g = sixChar.substring(2, 4).toInt(16)
            val b = sixChar.substring(4, 6).toInt(16)
            RgbColor(r, g, b)
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Converts sRGB (0..255) to HSV (H: 0..360, S: 0..100, V: 0..100).
     */
    fun rgbToHsv(rgb: RgbColor): HsvColor {
        val rf = rgb.r / 255f
        val gf = rgb.g / 255f
        val bf = rgb.b / 255f
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val delta = maxC - minC

        val hue = when {
            delta == 0f -> 0f
            maxC == rf -> 60f * (((gf - bf) / delta) % 6f)
            maxC == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC == 0f) 0f else (delta / maxC) * 100f
        val value = maxC * 100f
        return HsvColor(hue, sat, value)
    }

    /**
     * Converts sRGB (0..255) to CIELAB (D65 illuminant, 2° observer).
     */
    fun rgbToLab(rgb: RgbColor): LabColor {
        fun linearize(channel: Int): Double {
            val c = channel / 255.0
            return if (c > 0.04045) ((c + 0.055) / 1.055).pow(2.4) else c / 12.92
        }

        val r = linearize(rgb.r) * 100.0
        val g = linearize(rgb.g) * 100.0
        val b = linearize(rgb.b) * 100.0

        // sRGB -> XYZ (D65)
        val x = r * 0.4124564 + g * 0.3575761 + b * 0.1804375
        val y = r * 0.2126729 + g * 0.7151522 + b * 0.0721750
        val z = r * 0.0193339 + g * 0.1191920 + b * 0.9503041

        // Reference white D65
        val refX = 95.047
        val refY = 100.000
        val refZ = 108.883

        fun pivot(t: Double): Double =
            if (t > 0.008856) t.pow(1.0 / 3.0) else (7.787 * t) + (16.0 / 116.0)

        val fx = pivot(x / refX)
        val fy = pivot(y / refY)
        val fz = pivot(z / refZ)

        val l = (116.0 * fy) - 16.0
        val a = 500.0 * (fx - fy)
        val labB = 200.0 * (fy - fz)
        return LabColor(l, a, labB)
    }

    /**
     * CIE76 Delta E*ab formula:
     * ΔE = √[(L₂−L₁)² + (a₂−a₁)² + (b₂−b₁)²]
     */
    fun calculateDeltaE(referenceLab: LabColor, sampleLab: LabColor, referenceHex: String = ""): DeltaEResult {
        val dL = sampleLab.l - referenceLab.l
        val dA = sampleLab.a - referenceLab.a
        val dB = sampleLab.b - referenceLab.b
        val dE = sqrt(dL * dL + dA * dA + dB * dB)
        return DeltaEResult(dL, dA, dB, dE, referenceHex)
    }

    /**
     * Analyzes real pixels inside the normalized ROI rectangle of a Bitmap.
     * Never uses random numbers.
     */
    fun analyzeBitmapRoi(
        bitmap: Bitmap,
        roi: NormalizedRoi,
        referenceHex: String?
    ): ColorAnalysisResult {
        val width = bitmap.width
        val height = bitmap.height

        val leftPx = (roi.left.coerceIn(0f, 0.98f) * width).toInt()
        val topPx = (roi.top.coerceIn(0f, 0.98f) * height).toInt()
        val rightPx = (roi.right.coerceIn(roi.left + 0.02f, 1f) * width).toInt().coerceAtLeast(leftPx + 1)
        val bottomPx = (roi.bottom.coerceIn(roi.top + 0.02f, 1f) * height).toInt().coerceAtLeast(topPx + 1)

        val roiW = (rightPx - leftPx).coerceAtLeast(1)
        val roiH = (bottomPx - topPx).coerceAtLeast(1)

        // Subsample gracefully for very large images while keeping thousands of real pixels
        val maxSamples = 16_000
        val totalPixels = roiW.toLong() * roiH.toLong()
        val step = if (totalPixels > maxSamples) {
            sqrt(totalPixels.toDouble() / maxSamples).toInt().coerceAtLeast(1)
        } else 1

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0

        val rBins = IntArray(16)
        val gBins = IntArray(16)
        val bBins = IntArray(16)

        // 4-bit quantized buckets for real dominant color clustering
        val bucketCounts = HashMap<Int, Int>(256)
        val bucketSumR = HashMap<Int, Long>(256)
        val bucketSumG = HashMap<Int, Long>(256)
        val bucketSumB = HashMap<Int, Long>(256)

        var y = topPx
        while (y < bottomPx) {
            var x = leftPx
            while (x < rightPx) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                sumR += r
                sumG += g
                sumB += b
                count++

                rBins[(r / 16).coerceIn(0, 15)]++
                gBins[(g / 16).coerceIn(0, 15)]++
                bBins[(b / 16).coerceIn(0, 15)]++

                val qKey = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
                bucketCounts[qKey] = (bucketCounts[qKey] ?: 0) + 1
                bucketSumR[qKey] = (bucketSumR[qKey] ?: 0L) + r
                bucketSumG[qKey] = (bucketSumG[qKey] ?: 0L) + g
                bucketSumB[qKey] = (bucketSumB[qKey] ?: 0L) + b

                x += step
            }
            y += step
        }

        val safeCount = count.coerceAtLeast(1)
        val avgRgb = RgbColor(
            r = (sumR / safeCount).toInt().coerceIn(0, 255),
            g = (sumG / safeCount).toInt().coerceIn(0, 255),
            b = (sumB / safeCount).toInt().coerceIn(0, 255)
        )

        val topBuckets = bucketCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (key, c) ->
                val br = ((bucketSumR[key] ?: 0L) / c).toInt().coerceIn(0, 255)
                val bg = ((bucketSumG[key] ?: 0L) / c).toInt().coerceIn(0, 255)
                val bb = ((bucketSumB[key] ?: 0L) / c).toInt().coerceIn(0, 255)
                val rgb = RgbColor(br, bg, bb)
                ColorSwatch(
                    hex = rgb.toHex(),
                    rgb = rgb,
                    percentage = (c.toFloat() / safeCount.toFloat()) * 100f
                )
            }

        val dominantRgb = topBuckets.firstOrNull()?.rgb ?: avgRgb

        val maxBin = maxOf(
            rBins.maxOrNull() ?: 1,
            gBins.maxOrNull() ?: 1,
            bBins.maxOrNull() ?: 1
        ).coerceAtLeast(1).toFloat()

        val histogram = ColorHistogramData(
            redBins = rBins.map { it / maxBin },
            greenBins = gBins.map { it / maxBin },
            blueBins = bBins.map { it / maxBin }
        )

        val hsv = rgbToHsv(avgRgb)
        val lab = rgbToLab(avgRgb)
        val refRgb = parseHexToRgb(referenceHex)
        val deltaE = refRgb?.let {
            calculateDeltaE(rgbToLab(it), lab, it.toHex())
        }

        return ColorAnalysisResult(
            averageRgb = avgRgb,
            dominantRgb = dominantRgb,
            hex = avgRgb.toHex(),
            hsv = hsv,
            lab = lab,
            deltaE = deltaE,
            palette = topBuckets,
            histogram = histogram,
            sampledPixelCount = count,
            roi = roi
        )
    }

    /**
     * Loads a downscaled, upright-rotated Bitmap from a content Uri safely.
     */
    fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1400): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val rotation = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (_: Exception) {
                0f
            }
            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            } else raw
        } catch (_: Exception) {
            null
        }
    }

    fun loadBitmapFromPath(path: String?, maxDim: Int = 1000): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            var sampleSize = 1
            val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    fun saveScanBitmap(context: Context, bitmap: Bitmap): String? {
        return try {
            val dir = File(context.filesDir, "scans").apply { mkdirs() }
            val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun cropBitmapToRoi(bitmap: Bitmap, roi: NormalizedRoi): Bitmap {
        val left = (roi.left.coerceIn(0f, 0.98f) * bitmap.width).toInt()
        val top = (roi.top.coerceIn(0f, 0.98f) * bitmap.height).toInt()
        val width = ((roi.right.coerceIn(roi.left + 0.02f, 1f) - roi.left.coerceIn(0f, 0.98f)) * bitmap.width)
            .toInt().coerceAtLeast(1).coerceAtMost(bitmap.width - left)
        val height = ((roi.bottom.coerceIn(roi.top + 0.02f, 1f) - roi.top.coerceIn(0f, 0.98f)) * bitmap.height)
            .toInt().coerceAtLeast(1).coerceAtMost(bitmap.height - top)
        return Bitmap.createBitmap(bitmap, left, top, width, height)
    }

    fun describeDeltaE(deltaE: Double): String = when {
        deltaE < 1.0 -> "Hampir tidak terlihat mata manusia (< 1.0)"
        deltaE < 2.0 -> "Perbedaan sangat kecil (1.0–2.0)"
        deltaE < 3.5 -> "Perbedaan kecil, mulai terlihat (2.0–3.5)"
        deltaE < 5.0 -> "Perbedaan jelas terlihat (3.5–5.0)"
        abs(deltaE) < 12.0 -> "Perubahan warna signifikan (5.0–12.0)"
        else -> "Perubahan warna sangat besar (≥ 12.0)"
    }
}

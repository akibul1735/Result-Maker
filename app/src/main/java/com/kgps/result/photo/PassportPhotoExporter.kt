package com.kgps.result.photo

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

enum class PassportExportDpi(
    val dpi: Int,
    val labelBn: String,
    val noteBn: String
) {
    DPI_150(150, "১৫০ DPI", "ওয়েব ও অনলাইন ফর্ম"),
    DPI_300(300, "৩০০ DPI", "প্রিন্ট স্ট্যান্ডার্ড"),
    DPI_600(600, "৬০০ DPI", "উচ্চ রেজোলিউশন");
}

enum class PassportExportFormat(
    val extension: String,
    val mimeType: String,
    val labelBn: String
) {
    JPEG("jpg", "image/jpeg", "JPEG"),
    PNG("png", "image/png", "PNG");
}

enum class PassportExportResizePreset(
    val id: String,
    val widthPx: Int,
    val heightPx: Int,
    val labelBn: String,
    val noteBn: String,
    val defaultFitMode: PassportResizeFitMode
) {
    PX_300X300("300x300", 300, 300, "৩০০×৩০০", "অনলাইন ছবি", PassportResizeFitMode.CROP_FILL),
    PX_300X80("300x80", 300, 80, "৩০০×৮০", "স্বাক্ষর সাইজ", PassportResizeFitMode.FIT_WHITE_PAD),
    PX_600X600("600x600", 600, 600, "৬০০×৬০০", "হাই-রেস স্কয়ার", PassportResizeFitMode.CROP_FILL);
}

enum class PassportResizeFitMode(
    val labelBn: String,
    val noteBn: String
) {
    CROP_FILL("ক্রপ ফিট", "ফ্রেম পূর্ণ করে"),
    FIT_WHITE_PAD("সম্পূর্ণ ফিট", "ব্যাকগ্রাউন্ডসহ"),
    STRETCH("স্ট্রেচ", "সরাসরি সাইজ");
}

data class PassportExportSpec(
    val size: PassportPhotoSize = PassportPhotoSize.MM_35X45,
    val dpi: PassportExportDpi = PassportExportDpi.DPI_300,
    val maxSizeKb: Int? = null,
    val format: PassportExportFormat = PassportExportFormat.JPEG,
    val enhanceLight: Boolean = true,
    val hdUpscale2x: Boolean = false,
    val customWidthPx: Int? = null,
    val customHeightPx: Int? = null,
    val resizeFitMode: PassportResizeFitMode = PassportResizeFitMode.CROP_FILL
) {
    val isCustomPixelSize: Boolean get() = customWidthPx != null && customHeightPx != null
}

data class PassportExportResult(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val dpi: Int,
    val format: PassportExportFormat,
    val jpegQualityUsed: Int?,
    val withinKbLimit: Boolean,
    val downscaledForKbLimit: Boolean
) {
    val sizeKb: Double get() = bytes.size / 1024.0
}

data class PassportGallerySaveResult(
    val success: Boolean,
    val uri: Uri? = null,
    val displayName: String = "",
    val requiresSafFallback: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Zero-bloat, fully offline passport photo exporter:
 * - Physical millimeter -> exact pixel dimensions for 150 / 300 / 600 DPI
 * - Embeds real JPEG JFIF DPI density metadata so printers & portals detect the chosen DPI
 * - Binary-searches JPEG quality (with graceful downscale fallback) to stay strictly under any KB limit
 * - Applies lightweight Unsharp Mask + gentle shadow clarity lift with 0 MB extra model bloat
 */
object PassportPhotoExporter {

    private const val MM_PER_INCH = 25.4f
    private const val MIN_JPEG_QUALITY = 12
    private const val MAX_JPEG_QUALITY = 98
    private const val DEFAULT_JPEG_QUALITY = 95

    val KB_LIMIT_PRESETS: List<Int?> = listOf(null, 50, 60, 100, 200, 300, 500)

    const val MIN_CUSTOM_PX = 32
    const val MAX_CUSTOM_PX = 4096
    const val MAX_HD_UPSCALE_PX = 2160

    fun pixelDimensions(spec: PassportExportSpec): Pair<Int, Int> {
        val cw = spec.customWidthPx
        val ch = spec.customHeightPx
        return if (cw != null && ch != null) {
            cw.coerceIn(MIN_CUSTOM_PX, MAX_CUSTOM_PX) to ch.coerceIn(MIN_CUSTOM_PX, MAX_CUSTOM_PX)
        } else {
            pixelDimensions(spec.size, spec.dpi)
        }
    }

    fun pixelDimensions(size: PassportPhotoSize, dpi: PassportExportDpi): Pair<Int, Int> =
        pixelDimensions(size, dpi.dpi)

    fun pixelDimensions(size: PassportPhotoSize, dpi: Int): Pair<Int, Int> {
        val safeDpi = dpi.coerceIn(72, 1200)
        val mmW = when (size) {
            PassportPhotoSize.MM_35X45 -> 35f
            PassportPhotoSize.MM_45X55 -> 45f
        }
        val mmH = when (size) {
            PassportPhotoSize.MM_35X45 -> 45f
            PassportPhotoSize.MM_45X55 -> 55f
        }
        val pxW = (mmW / MM_PER_INCH * safeDpi).roundToInt().coerceAtLeast(32)
        val pxH = (mmH / MM_PER_INCH * safeDpi).roundToInt().coerceAtLeast(32)
        return pxW to pxH
    }

    /**
     * Patches or inserts a standard JFIF APP0 header with unit=1 (dots per inch)
     * and exact X/Y DPI density values. Pure Kotlin byte operation for JVM testing.
     */
    internal fun injectJpegDpi(jpegBytes: ByteArray, dpi: Int): ByteArray {
        if (jpegBytes.size < 4 || jpegBytes[0] != 0xFF.toByte() || jpegBytes[1] != 0xD8.toByte()) {
            return jpegBytes
        }
        val safeDpi = dpi.coerceIn(72, 1200)
        val hi = ((safeDpi shr 8) and 0xFF).toByte()
        val lo = (safeDpi and 0xFF).toByte()

        // If an APP0 JFIF segment is already right after SOI, patch in-place
        if (jpegBytes.size >= 18 &&
            jpegBytes[2] == 0xFF.toByte() &&
            jpegBytes[3] == 0xE0.toByte()
        ) {
            val segLen = ((jpegBytes[4].toInt() and 0xFF) shl 8) or (jpegBytes[5].toInt() and 0xFF)
            val isJfif = segLen >= 16 &&
                jpegBytes[6] == 'J'.code.toByte() &&
                jpegBytes[7] == 'F'.code.toByte() &&
                jpegBytes[8] == 'I'.code.toByte() &&
                jpegBytes[9] == 'F'.code.toByte() &&
                jpegBytes[10] == 0.toByte()
            if (isJfif) {
                val out = jpegBytes.copyOf()
                out[13] = 1 // units: 1 = dots per inch
                out[14] = hi
                out[15] = lo
                out[16] = hi
                out[17] = lo
                return out
            }
        }

        // Otherwise insert a valid 18-byte JFIF APP0 marker directly after SOI (FF D8)
        val app0 = byteArrayOf(
            0xFF.toByte(), 0xE0.toByte(),
            0x00, 0x10,
            'J'.code.toByte(), 'F'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 0x00,
            0x01, 0x02, // JFIF v1.02
            0x01,       // units: 1 = dots per inch
            hi, lo,     // Xdensity
            hi, lo,     // Ydensity
            0x00, 0x00  // no thumbnail
        )
        val out = ByteArray(jpegBytes.size + app0.size)
        out[0] = jpegBytes[0]
        out[1] = jpegBytes[1]
        System.arraycopy(app0, 0, out, 2, app0.size)
        System.arraycopy(jpegBytes, 2, out, 2 + app0.size, jpegBytes.size - 2)
        return out
    }

    /**
     * Reads back JFIF DPI density from a JPEG byte array (used for tests and verification).
     */
    internal fun readJpegDpi(jpegBytes: ByteArray): Pair<Int, Int>? {
        if (jpegBytes.size < 18 ||
            jpegBytes[0] != 0xFF.toByte() ||
            jpegBytes[1] != 0xD8.toByte() ||
            jpegBytes[2] != 0xFF.toByte() ||
            jpegBytes[3] != 0xE0.toByte()
        ) {
            return null
        }
        val isJfif = jpegBytes[6] == 'J'.code.toByte() &&
            jpegBytes[7] == 'F'.code.toByte() &&
            jpegBytes[8] == 'I'.code.toByte() &&
            jpegBytes[9] == 'F'.code.toByte() &&
            jpegBytes[10] == 0.toByte()
        if (!isJfif || jpegBytes[13].toInt() != 1) return null
        val xDpi = ((jpegBytes[14].toInt() and 0xFF) shl 8) or (jpegBytes[15].toInt() and 0xFF)
        val yDpi = ((jpegBytes[16].toInt() and 0xFF) shl 8) or (jpegBytes[17].toInt() and 0xFF)
        return xDpi to yDpi
    }

    /**
     * Pure-Kotlin lightweight portrait enhancer (Unsharp Mask + gentle shadow clarity lift).
     * Runs safely offline with zero external libraries or native crashes.
     */
    internal fun enhancePortraitPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        sharpenAmount: Float = 0.42f,
        clarityLift: Float = 0.035f
    ): IntArray {
        val count = width * height
        if (width < 3 || height < 3 || pixels.size < count) return pixels

        // Separable 3-tap box blur for smooth unsharp halo control
        val tempR = IntArray(count)
        val tempG = IntArray(count)
        val tempB = IntArray(count)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val xl = (x - 1).coerceAtLeast(0)
                val xr = (x + 1).coerceAtMost(width - 1)
                val p0 = pixels[row + xl]
                val p1 = pixels[row + x]
                val p2 = pixels[row + xr]
                tempR[row + x] = (((p0 shr 16) and 0xFF) + ((p1 shr 16) and 0xFF) * 2 + ((p2 shr 16) and 0xFF)) shr 2
                tempG[row + x] = (((p0 shr 8) and 0xFF) + ((p1 shr 8) and 0xFF) * 2 + ((p2 shr 8) and 0xFF)) shr 2
                tempB[row + x] = ((p0 and 0xFF) + (p1 and 0xFF) * 2 + (p2 and 0xFF)) shr 2
            }
        }

        val out = IntArray(count)
        val s = sharpenAmount.coerceIn(0f, 1.2f)
        val lift = clarityLift.coerceIn(0f, 0.12f)
        for (y in 0 until height) {
            val yt = (y - 1).coerceAtLeast(0) * width
            val yc = y * width
            val yb = (y + 1).coerceAtMost(height - 1) * width
            for (x in 0 until width) {
                val idx = yc + x
                val px = pixels[idx]
                val a = (px ushr 24) and 0xFF
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF

                val br = (tempR[yt + x] + tempR[idx] * 2 + tempR[yb + x]) shr 2
                val bg = (tempG[yt + x] + tempG[idx] * 2 + tempG[yb + x]) shr 2
                val bb = (tempB[yt + x] + tempB[idx] * 2 + tempB[yb + x]) shr 2

                // Edge-preserving: gently smooth flat-area JPEG speckles while sharpening real edges
                val dr = r - br
                val dg = g - bg
                val db = b - bb
                val sr = if (abs(dr) >= 3) r + dr * s else r - dr * 0.28f
                val sg = if (abs(dg) >= 3) g + dg * s else g - dg * 0.28f
                val sb = if (abs(db) >= 3) b + db * s else b - db * 0.28f

                // Gentle midtone/shadow lift so printed faces look bright and clear
                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                val boost = if (lift > 0f) (1f - luma * luma) * (lift * 255f) else 0f

                val nr = (sr + boost).roundToInt().coerceIn(0, 255)
                val ng = (sg + boost).roundToInt().coerceIn(0, 255)
                val nb = (sb + boost).roundToInt().coerceIn(0, 255)
                out[idx] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        return out
    }

    /**
     * Pure-Kotlin bilinear upscaler for clean offline 2× enlargement without altering facial identity.
     */
    internal fun upscalePixelsBilinear(
        pixels: IntArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int
    ): IntArray {
        if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0 || pixels.size < srcW * srcH) {
            return pixels
        }
        if (srcW == dstW && srcH == dstH) return pixels.copyOf()
        val out = IntArray(dstW * dstH)
        val xRatio = if (dstW > 1) (srcW - 1).toFloat() / (dstW - 1).toFloat() else 0f
        val yRatio = if (dstH > 1) (srcH - 1).toFloat() / (dstH - 1).toFloat() else 0f

        for (y in 0 until dstH) {
            val gy = y * yRatio
            val y0 = gy.toInt().coerceIn(0, srcH - 1)
            val y1 = (y0 + 1).coerceAtMost(srcH - 1)
            val fy = gy - y0
            val fyInv = 1f - fy
            val row0 = y0 * srcW
            val row1 = y1 * srcW
            val dstRow = y * dstW
            for (x in 0 until dstW) {
                val gx = x * xRatio
                val x0 = gx.toInt().coerceIn(0, srcW - 1)
                val x1 = (x0 + 1).coerceAtMost(srcW - 1)
                val fx = gx - x0
                val fxInv = 1f - fx

                val w00 = fxInv * fyInv
                val w10 = fx * fyInv
                val w01 = fxInv * fy
                val w11 = fx * fy

                val p00 = pixels[row0 + x0]
                val p10 = pixels[row0 + x1]
                val p01 = pixels[row1 + x0]
                val p11 = pixels[row1 + x1]

                val a = (((p00 ushr 24) and 0xFF) * w00 + ((p10 ushr 24) and 0xFF) * w10 +
                    ((p01 ushr 24) and 0xFF) * w01 + ((p11 ushr 24) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                val r = (((p00 shr 16) and 0xFF) * w00 + ((p10 shr 16) and 0xFF) * w10 +
                    ((p01 shr 16) and 0xFF) * w01 + ((p11 shr 16) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                val g = (((p00 shr 8) and 0xFF) * w00 + ((p10 shr 8) and 0xFF) * w10 +
                    ((p01 shr 8) and 0xFF) * w01 + ((p11 shr 8) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                val b = ((p00 and 0xFF) * w00 + (p10 and 0xFF) * w10 +
                    (p01 and 0xFF) * w01 + (p11 and 0xFF) * w11).roundToInt().coerceIn(0, 255)

                out[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }

    /**
     * Clean offline 2× upscale + edge-aware clarity enhancement (capped at maxOutputSide to stay OOM-safe).
     */
    fun upscaleAndEnhanceBitmap(
        source: Bitmap,
        scaleFactor: Int = 2,
        maxOutputSide: Int = MAX_HD_UPSCALE_PX,
        sharpenAmount: Float = 0.48f,
        clarityLift: Float = 0.03f
    ): Bitmap {
        val safeSrc = toSoftwareBitmap(source)
        val srcW = safeSrc.width
        val srcH = safeSrc.height
        if (srcW <= 0 || srcH <= 0) return safeSrc
        val longest = maxOf(srcW, srcH)
        val rawScale = scaleFactor.coerceIn(1, 2).toFloat()
        val cappedScale = if (longest * rawScale > maxOutputSide) {
            (maxOutputSide.toFloat() / longest.toFloat()).coerceAtLeast(1f)
        } else {
            rawScale
        }
        val dstW = (srcW * cappedScale).roundToInt().coerceAtLeast(srcW)
        val dstH = (srcH * cappedScale).roundToInt().coerceAtLeast(srcH)
        return try {
            val srcPixels = IntArray(srcW * srcH)
            safeSrc.getPixels(srcPixels, 0, srcW, 0, 0, srcW, srcH)
            val enlarged = if (dstW > srcW || dstH > srcH) {
                upscalePixelsBilinear(srcPixels, srcW, srcH, dstW, dstH)
            } else {
                srcPixels
            }
            val enhanced = enhancePortraitPixels(
                pixels = enlarged,
                width = dstW,
                height = dstH,
                sharpenAmount = sharpenAmount,
                clarityLift = clarityLift
            )
            Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888).apply {
                setPixels(enhanced, 0, dstW, 0, 0, dstW, dstH)
            }
        } catch (_: Throwable) {
            safeSrc
        }
    }

    /**
     * Pure helper to pick the best-fitting JPEG quality via binary search against a byte budget.
     */
    internal fun findMaxQualityUnderLimit(
        maxBytes: Int,
        minQuality: Int = MIN_JPEG_QUALITY,
        maxQuality: Int = MAX_JPEG_QUALITY,
        encodeAtQuality: (Int) -> ByteArray
    ): Pair<Int, ByteArray> {
        // Quick check at max quality first
        val highBytes = encodeAtQuality(maxQuality)
        if (highBytes.size <= maxBytes) {
            return maxQuality to highBytes
        }
        var lo = minQuality
        var hi = maxQuality - 1
        var bestQ = minQuality
        var bestBytes: ByteArray? = null
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val candidate = encodeAtQuality(mid)
            if (candidate.size <= maxBytes) {
                bestQ = mid
                bestBytes = candidate
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return if (bestBytes != null) {
            bestQ to bestBytes
        } else {
            minQuality to encodeAtQuality(minQuality)
        }
    }

    fun renderExportBitmap(source: Bitmap, spec: PassportExportSpec): Bitmap {
        val (targetW, targetH) = pixelDimensions(spec)
        val needsAutoUpscale = (targetW > source.width || targetH > source.height) && spec.enhanceLight
        val preparedSource = if (spec.hdUpscale2x || needsAutoUpscale) {
            upscaleAndEnhanceBitmap(
                source = source,
                scaleFactor = 2,
                maxOutputSide = MAX_HD_UPSCALE_PX,
                sharpenAmount = if (spec.hdUpscale2x) 0.52f else 0.44f,
                clarityLift = if (spec.enhanceLight) 0.032f else 0f
            )
        } else {
            source
        }
        val scaled = if (spec.isCustomPixelSize) {
            when (spec.resizeFitMode) {
                PassportResizeFitMode.CROP_FILL -> scaleCenterTopCrop(preparedSource, targetW, targetH)
                PassportResizeFitMode.FIT_WHITE_PAD -> scaleFitWithWhitePad(preparedSource, targetW, targetH)
                PassportResizeFitMode.STRETCH -> scaleStretch(preparedSource, targetW, targetH)
            }
        } else {
            scaleCenterTopCrop(preparedSource, targetW, targetH)
        }
        if (!spec.enhanceLight && !spec.hdUpscale2x) return scaled
        return try {
            val safeBmp = if (scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
                scaled
            } else {
                scaled.copy(Bitmap.Config.ARGB_8888, true) ?: return scaled
            }
            val w = safeBmp.width
            val h = safeBmp.height
            val pixels = IntArray(w * h)
            safeBmp.getPixels(pixels, 0, w, 0, 0, w, h)
            val alreadyEnhanced = spec.hdUpscale2x || needsAutoUpscale
            val enhanced = enhancePortraitPixels(
                pixels = pixels,
                width = w,
                height = h,
                sharpenAmount = if (alreadyEnhanced) 0.22f else 0.42f,
                clarityLift = if (alreadyEnhanced) 0.0f else 0.035f
            )
            safeBmp.setPixels(enhanced, 0, w, 0, 0, w, h)
            safeBmp
        } catch (_: Throwable) {
            scaled
        }
    }

    fun encodeWithSpec(source: Bitmap, spec: PassportExportSpec): PassportExportResult {
        val rendered = renderExportBitmap(source, spec)
        val maxBytes = spec.maxSizeKb?.takeIf { it > 0 }?.times(1024)

        if (spec.format == PassportExportFormat.PNG) {
            val out = ByteArrayOutputStream()
            rendered.compress(Bitmap.CompressFormat.PNG, 100, out)
            val bytes = out.toByteArray()
            val within = maxBytes == null || bytes.size <= maxBytes
            return PassportExportResult(
                bytes = bytes,
                width = rendered.width,
                height = rendered.height,
                dpi = spec.dpi.dpi,
                format = PassportExportFormat.PNG,
                jpegQualityUsed = null,
                withinKbLimit = within,
                downscaledForKbLimit = false
            )
        }

        // JPEG encoding with real JFIF DPI metadata & optional strict KB budget
        val encodeJpeg: (Bitmap, Int) -> ByteArray = { bmp, q ->
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, q.coerceIn(MIN_JPEG_QUALITY, MAX_JPEG_QUALITY), baos)
            injectJpegDpi(baos.toByteArray(), spec.dpi.dpi)
        }

        if (maxBytes == null) {
            val bytes = encodeJpeg(rendered, DEFAULT_JPEG_QUALITY)
            return PassportExportResult(
                bytes = bytes,
                width = rendered.width,
                height = rendered.height,
                dpi = spec.dpi.dpi,
                format = PassportExportFormat.JPEG,
                jpegQualityUsed = DEFAULT_JPEG_QUALITY,
                withinKbLimit = true,
                downscaledForKbLimit = false
            )
        }

        var working = rendered
        var downscaled = false
        var bestResult: Pair<Int, ByteArray> = findMaxQualityUnderLimit(maxBytes) { q ->
            encodeJpeg(working, q)
        }

        // Preserve exact pixel dimensions when user chooses an explicit pixel resize (e.g. 300x300, 300x80).
        // For millimeter passport mode, gently step down if an extreme KB cap cannot be met at min quality.
        var passes = 0
        if (!spec.isCustomPixelSize) {
            while (bestResult.second.size > maxBytes && passes < 5 && working.width > 120 && working.height > 120) {
                val nextW = (working.width * 0.85f).roundToInt().coerceAtLeast(100)
                val nextH = (working.height * 0.85f).roundToInt().coerceAtLeast(100)
                val smaller = runCatching { Bitmap.createScaledBitmap(working, nextW, nextH, true) }.getOrNull() ?: break
                working = smaller
                downscaled = true
                bestResult = findMaxQualityUnderLimit(maxBytes) { q ->
                    encodeJpeg(working, q)
                }
                passes++
            }
        }

        return PassportExportResult(
            bytes = bestResult.second,
            width = working.width,
            height = working.height,
            dpi = spec.dpi.dpi,
            format = PassportExportFormat.JPEG,
            jpegQualityUsed = bestResult.first,
            withinKbLimit = bestResult.second.size <= maxBytes,
            downscaledForKbLimit = downscaled
        )
    }

    fun buildSuggestedFileName(
        studentName: String,
        spec: PassportExportSpec,
        actualSizeBytes: Int? = null
    ): String {
        val safeName = studentName.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "student" }
        val kbPart = actualSizeBytes?.let { "_${((it + 1023) / 1024)}kb" }.orEmpty()
        return if (spec.isCustomPixelSize) {
            val (pxW, pxH) = pixelDimensions(spec)
            "Photo_${safeName}_${pxW}x${pxH}px$kbPart.${spec.format.extension}"
        } else {
            "Passport_${safeName}_${spec.size.id}_${spec.dpi.dpi}dpi$kbPart.${spec.format.extension}"
        }
    }

    fun saveToGallery(
        context: Context,
        result: PassportExportResult,
        suggestedFileName: String
    ): PassportGallerySaveResult {
        // Android 10+ (API 29+): zero-permission MediaStore save into Pictures/ResultMaker
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.applicationContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, suggestedFileName)
                put(MediaStore.Images.Media.MIME_TYPE, result.format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ResultMaker")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            var insertedUri: Uri? = null
            return try {
                insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return PassportGallerySaveResult(
                        success = false,
                        requiresSafFallback = true,
                        errorMessage = "গ্যালারিতে ফাইল তৈরি করা যায়নি"
                    )
                resolver.openOutputStream(insertedUri)?.use { out ->
                    out.write(result.bytes)
                    out.flush()
                } ?: throw IllegalStateException("OutputStream null")
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(insertedUri, doneValues, null, null)
                PassportGallerySaveResult(
                    success = true,
                    uri = insertedUri,
                    displayName = suggestedFileName
                )
            } catch (t: Throwable) {
                if (insertedUri != null) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                }
                PassportGallerySaveResult(
                    success = false,
                    requiresSafFallback = true,
                    errorMessage = t.message ?: "সংরক্ষণে সমস্যা হয়েছে"
                )
            }
        }
        // API 24–28: use zero-permission SAF CreateDocument launcher instead of requesting legacy storage permission
        return PassportGallerySaveResult(
            success = false,
            requiresSafFallback = true,
            displayName = suggestedFileName
        )
    }

    /**
     * Samples top edge & upper side corners to find a uniform studio background color.
     * Returns null for busy/complex scenes so callers safely fall back to white.
     */
    internal fun detectEdgeBackgroundColor(
        pixels: IntArray,
        width: Int,
        height: Int
    ): Int? {
        if (width < 4 || height < 4 || pixels.size < width * height) return null
        val rSamples = ArrayList<Int>(160)
        val gSamples = ArrayList<Int>(160)
        val bSamples = ArrayList<Int>(160)

        fun addSample(px: Int) {
            rSamples.add((px shr 16) and 0xFF)
            gSamples.add((px shr 8) and 0xFF)
            bSamples.add(px and 0xFF)
        }

        // Top 3 rows across full width
        val topStep = (width / 24).coerceAtLeast(1)
        val topRows = min(3, height)
        for (y in 0 until topRows) {
            val row = y * width
            var x = 0
            while (x < width) {
                addSample(pixels[row + x])
                x += topStep
            }
        }
        // Upper 22% of left & right edges (avoiding shoulders near bottom)
        val sideMaxY = (height * 0.22f).roundToInt().coerceAtLeast(1).coerceAtMost(height)
        val sideStep = (sideMaxY / 10).coerceAtLeast(1)
        var y = 0
        while (y < sideMaxY) {
            val row = y * width
            addSample(pixels[row])
            addSample(pixels[row + width - 1])
            y += sideStep
        }

        if (rSamples.isEmpty()) return null
        rSamples.sort()
        gSamples.sort()
        bSamples.sort()
        val mid = rSamples.size / 2
        val medR = rSamples[mid]
        val medG = gSamples[mid]
        val medB = bSamples[mid]

        // Require majority of edge samples to stay close to the median (uniform studio backdrop)
        var closeCount = 0
        for (i in rSamples.indices) {
            val dist = abs(rSamples[i] - medR) + abs(gSamples[i] - medG) + abs(bSamples[i] - medB)
            if (dist <= 42) closeCount++
        }
        val uniformRatio = closeCount.toFloat() / rSamples.size.toFloat()
        if (uniformRatio < 0.72f) return null

        return (0xFF shl 24) or (medR shl 16) or (medG shl 8) or medB
    }

    /**
     * Counts consecutive top rows that match the uniform background color (empty headroom).
     */
    internal fun detectTopBlankRows(
        pixels: IntArray,
        width: Int,
        height: Int,
        bgColor: Int
    ): Int {
        if (width < 4 || height < 4 || pixels.size < width * height) return 0
        val bgR = (bgColor shr 16) and 0xFF
        val bgG = (bgColor shr 8) and 0xFF
        val bgB = bgColor and 0xFF
        val maxScanY = (height * 0.38f).roundToInt().coerceAtMost(height - 1)
        val xStep = (width / 64).coerceAtLeast(1)
        var blankRows = 0
        for (y in 0 until maxScanY) {
            val row = y * width
            var sampled = 0
            var foreground = 0
            var x = 0
            while (x < width) {
                val px = pixels[row + x]
                val dist = abs(((px shr 16) and 0xFF) - bgR) +
                    abs(((px shr 8) and 0xFF) - bgG) +
                    abs((px and 0xFF) - bgB)
                sampled++
                if (dist > 45) foreground++
                x += xStep
            }
            if (sampled > 0 && foreground.toFloat() / sampled.toFloat() >= 0.025f) {
                break
            }
            blankRows++
        }
        return blankRows
    }

    /**
     * Pure helper for vertical crop anchor: trims excess empty top headroom while leaving a neat
     * breathing margin (~6%) above the head/hair so chest & shoulders stay visible on square crops.
     */
    internal fun computeSmartTopCropY(
        srcH: Int,
        cropH: Int,
        topBlankRows: Int?
    ): Int {
        val maxCropY = (srcH - cropH).coerceAtLeast(0)
        if (maxCropY == 0) return 0
        if (topBlankRows != null && topBlankRows > (srcH * 0.08f).roundToInt()) {
            val desiredMargin = (srcH * 0.06f).roundToInt()
            val trimmed = (topBlankRows - desiredMargin).coerceAtLeast(0)
            return trimmed.coerceIn(0, maxCropY)
        }
        return (maxCropY * 0.2f).roundToInt().coerceIn(0, maxCropY)
    }

    private fun scaleCenterTopCrop(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val safeSrc = toSoftwareBitmap(src)
        val srcW = safeSrc.width.coerceAtLeast(1)
        val srcH = safeSrc.height.coerceAtLeast(1)
        val targetAspect = targetW.toFloat() / targetH.toFloat()
        val srcAspect = srcW.toFloat() / srcH.toFloat()

        val cropped = if (abs(srcAspect - targetAspect) < 0.01f) {
            safeSrc
        } else if (srcAspect > targetAspect) {
            val cropW = (srcH * targetAspect).roundToInt().coerceIn(1, srcW)
            val cropX = ((srcW - cropW) * 0.5f).roundToInt().coerceIn(0, srcW - cropW)
            Bitmap.createBitmap(safeSrc, cropX, 0, cropW, srcH)
        } else {
            val cropH = (srcW / targetAspect).roundToInt().coerceIn(1, srcH)
            val topBlank = try {
                val px = IntArray(srcW * srcH)
                safeSrc.getPixels(px, 0, srcW, 0, 0, srcW, srcH)
                val bg = detectEdgeBackgroundColor(px, srcW, srcH)
                bg?.let { detectTopBlankRows(px, srcW, srcH, it) }
            } catch (_: Throwable) {
                null
            }
            val cropY = computeSmartTopCropY(srcH, cropH, topBlank)
            Bitmap.createBitmap(safeSrc, 0, cropY, srcW, cropH)
        }
        return if (cropped.width == targetW && cropped.height == targetH) {
            cropped
        } else {
            Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
        }
    }

    private fun toSoftwareBitmap(src: Bitmap): Bitmap = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) {
            src.copy(Bitmap.Config.ARGB_8888, false) ?: src
        } else {
            src
        }
    } catch (_: Throwable) {
        src
    }

    private fun scaleStretch(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val safeSrc = toSoftwareBitmap(src)
        return if (safeSrc.width == targetW && safeSrc.height == targetH) {
            safeSrc
        } else {
            Bitmap.createScaledBitmap(safeSrc, targetW, targetH, true)
        }
    }

    private fun scaleFitWithWhitePad(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val safeSrc = toSoftwareBitmap(src)
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val padColor = try {
            val px = IntArray(safeSrc.width * safeSrc.height)
            safeSrc.getPixels(px, 0, safeSrc.width, 0, 0, safeSrc.width, safeSrc.height)
            detectEdgeBackgroundColor(px, safeSrc.width, safeSrc.height) ?: Color.WHITE
        } catch (_: Throwable) {
            Color.WHITE
        }
        canvas.drawColor(padColor)
        val srcW = safeSrc.width.coerceAtLeast(1).toFloat()
        val srcH = safeSrc.height.coerceAtLeast(1).toFloat()
        val scale = min(targetW.toFloat() / srcW, targetH.toFloat() / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = (targetW - drawW) * 0.5f
        val top = (targetH - drawH) * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            safeSrc,
            Rect(0, 0, safeSrc.width, safeSrc.height),
            RectF(left, top, left + drawW, top + drawH),
            paint
        )
        return out
    }
}

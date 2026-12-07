package com.kgps.result.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.math.pow

data class PreparedImageStats(
    val width: Int,
    val height: Int,
    val byteSize: Int,
    val qualityUsed: Int,
    val documentEnhanced: Boolean
)

data class PreparedVisionImage(
    val base64: String,
    val byteSize: Int,
    val sha256Hex: String,
    val width: Int,
    val height: Int,
    val qualityUsed: Int,
    val documentEnhanced: Boolean
)

object VisionImageOptimizer {

    private const val TARGET_MAX_LONGEST_PX = 1800
    private const val FALLBACK_MAX_LONGEST_PX = 1440
    private const val SOFT_MAX_BYTES = 480_000
    private const val HARD_MAX_BYTES = 640_000
    private const val RESCALE_TRIGGER_BYTES = 750_000

    /**
     * গ্যালারি, ফটো-পিকার বা ক্যামেরা URI থেকে নিরাপদে Bitmap ডিকোড করে:
     * ১. Android 9+ এ ImageDecoder দিয়ে সরাসরি স্কেলড ডিকোড।
     * ২. ব্যর্থ হলে URI-র বাইট একবারেই অস্থায়ী ফাইলে কপি করে (one-shot cloud/picker stream সাপোর্টসহ)
     *    BitmapFactory (inSampleSize) + EXIF রোটেশন প্রয়োগ।
     * ৩. openInputStream ব্যর্থ হলে openFileDescriptor ফ্লোব্যাক।
     */
    fun decodeUriBitmap(context: Context, uri: Uri, maxLongestSide: Int = 2400): Bitmap? {
        val resolver = context.contentResolver

        // Tier 1: ImageDecoder on Android P+
        val fromImageDecoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val longest = maxOf(w, h)
                    if (longest > maxLongestSide) {
                        val ratio = maxLongestSide.toFloat() / longest
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } catch (_: Throwable) {
                null
            }
        } else null

        if (fromImageDecoder != null && fromImageDecoder.width > 0 && fromImageDecoder.height > 0) {
            return scaleDownIfNeeded(fromImageDecoder, maxLongestSide)
        }

        // Tier 2 & 3: Single-pass copy to temp cache file -> BitmapFactory + ExifInterface
        var tempFile: File? = null
        return try {
            tempFile = File.createTempFile("pick_img_", ".tmp", context.cacheDir)
            val copiedBytes = copyUriToFile(resolver, uri, tempFile)
            if (copiedBytes <= 0L) {
                return null
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) {
                return null
            }

            val targetCap = (maxLongestSide * 1.35f).toInt().coerceAtLeast(maxLongestSide)
            var sampleSize = 1
            while ((maxOf(rawW, rawH) / sampleSize) > targetCap) {
                sampleSize *= 2
            }

            var decoded: Bitmap? = null
            var attemptSample = sampleSize
            for (attempt in 0 until 2) {
                decoded = try {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = attemptSample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeFile(tempFile.absolutePath, opts)
                } catch (_: OutOfMemoryError) {
                    attemptSample *= 2
                    null
                } catch (_: Throwable) {
                    null
                }
                if (decoded != null) break
            }
            val bmp = decoded ?: return null
            val oriented = applyExifOrientation(bmp, tempFile)
            scaleDownIfNeeded(oriented, maxLongestSide)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { tempFile?.delete() }
        }
    }

    private fun copyUriToFile(
        resolver: android.content.ContentResolver,
        uri: Uri,
        dest: File
    ): Long {
        val fromInput = try {
            resolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { out -> input.copyTo(out) }
            } ?: 0L
        } catch (_: Throwable) {
            0L
        }
        if (fromInput > 0L) return fromInput

        return try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                }
            } ?: 0L
        } catch (_: Throwable) {
            0L
        }
    }

    private fun applyExifOrientation(src: Bitmap, file: File): Bitmap {
        val orientation = try {
            ExifInterface(file.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return src
        }
        return try {
            val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            if (rotated !== src) src.recycle()
            rotated
        } catch (_: Throwable) {
            src
        }
    }

    fun rotate90Clockwise(src: Bitmap): Bitmap {
        val matrix = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    fun cropNormalized(
        src: Bitmap,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float
    ): Bitmap {
        val l = leftFrac.coerceIn(0f, 0.9f)
        val t = topFrac.coerceIn(0f, 0.9f)
        val r = rightFrac.coerceIn(l + 0.08f, 1f)
        val b = bottomFrac.coerceIn(t + 0.08f, 1f)

        val x = (l * src.width).toInt().coerceIn(0, (src.width - 32).coerceAtLeast(0))
        val y = (t * src.height).toInt().coerceIn(0, (src.height - 32).coerceAtLeast(0))
        val w = ((r - l) * src.width).toInt().coerceIn(32.coerceAtMost(src.width - x), src.width - x)
        val h = ((b - t) * src.height).toInt().coerceIn(32.coerceAtMost(src.height - y), src.height - y)
        return Bitmap.createBitmap(src, x, y, w, h)
    }

    fun scaleDownIfNeeded(src: Bitmap, maxLongestSide: Int): Bitmap {
        val longest = maxOf(src.width, src.height)
        if (longest <= maxLongestSide) return src
        val ratio = maxLongestSide.toFloat() / longest
        val newW = (src.width * ratio).toInt().coerceAtLeast(1)
        val newH = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    /**
     * সত্যিকারের ডকুমেন্ট স্ক্যানার (CamScanner-স্টাইল) অ্যাডাপ্টিভ ফিল্টার:
     * ১. ছবির প্রতিটি অঞ্চলের স্থানীয় কাগজের উজ্জ্বলতা (local background map) পরিমাপ করে
     *    অসম ছায়া, ঘরের হলদে/ধূসর আলো এবং ভাঁজের অন্ধকার দূর করে।
     * ২. কাগজের পটভূমি পরিষ্কার সাদায় (255) তুলে আনে, কিন্তু কলম/পেন্সিলের লেখা ও QR কোড
     *    ভাঙে না — বরং গাঢ় ও তীক্ষ্ণ করে যাতে AI ও মানুষ উভয়েই সহজে পড়তে পারে।
     */
    fun enhanceDocumentBitmap(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        if (w < 8 || h < 8) {
            return enhanceSimpleLuminance(src)
        }

        val pixelCount = w * h
        val pixels = IntArray(pixelCount)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        enhanceDocumentArgbPixelsInPlace(pixels, w, h)

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    internal fun enhanceDocumentArgbPixelsInPlace(pixels: IntArray, w: Int, h: Int) {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return
        val pixelCount = w * h

        val lum = IntArray(pixelCount)
        for (i in 0 until pixelCount) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            lum[i] = (77 * r + 150 * g + 29 * b) shr 8
        }

        // Coarse grid (~48..72px blocks on 1800px image) to estimate local paper brightness
        val blockSize = (minOf(w, h) / 26).coerceIn(24, 72)
        val gridW = ((w + blockSize - 1) / blockSize).coerceAtLeast(1)
        val gridH = ((h + blockSize - 1) / blockSize).coerceAtLeast(1)
        val rawGrid = FloatArray(gridW * gridH)
        val sampleStep = if (blockSize >= 40) 2 else 1
        val hist = IntArray(256)

        for (by in 0 until gridH) {
            val y0 = by * blockSize
            val y1 = minOf(h, y0 + blockSize)
            for (bx in 0 until gridW) {
                val x0 = bx * blockSize
                val x1 = minOf(w, x0 + blockSize)
                hist.fill(0)
                var count = 0
                var y = y0
                while (y < y1) {
                    val rowOffset = y * w
                    var x = x0
                    while (x < x1) {
                        hist[lum[rowOffset + x]]++
                        count++
                        x += sampleStep
                    }
                    y += sampleStep
                }
                // Estimate local paper whiteness from the ~88th percentile pixel luminance
                // (avoids single specular highlights while completely ignoring dark pen ink)
                val targetRank = (count * 0.88f).toInt().coerceIn(1, count.coerceAtLeast(1))
                var acc = 0
                var p88 = 220
                for (v in 0..255) {
                    acc += hist[v]
                    if (acc >= targetRank) {
                        p88 = v
                        break
                    }
                }
                rawGrid[by * gridW + bx] = p88.toFloat().coerceAtLeast(48f)
            }
        }

        // Two-pass 3x3 smoothing so shadows transition smoothly without grid seams
        var smoothed = smoothGrid3x3(rawGrid, gridW, gridH)
        smoothed = smoothGrid3x3(smoothed, gridW, gridH)

        // Precompute tone lookup for normalized ratio [0..255] representing ratio in [0f..1f]
        // paperCeiling = 0.88 (shadows & textured paper -> 255 white)
        // blackFloor = 0.12 (deep pen & QR ink -> 0 black)
        val toneLut = IntArray(256)
        val blackFloor = 0.12f
        val paperCeiling = 0.88f
        val span = paperCeiling - blackFloor
        for (i in 0..255) {
            val ratio = i / 255f
            val outVal = when {
                ratio >= paperCeiling -> 255
                ratio <= blackFloor -> 0
                else -> {
                    val t = ((ratio - blackFloor) / span).coerceIn(0f, 1f)
                    val curved = t.toDouble().pow(1.18).toFloat()
                    (curved * 255f + 0.5f).toInt().coerceIn(0, 255)
                }
            }
            toneLut[i] = outVal
        }

        val halfBlock = blockSize * 0.5f
        for (y in 0 until h) {
            val fy = ((y + 0.5f - halfBlock) / blockSize).coerceIn(0f, (gridH - 1).toFloat())
            val gy0 = fy.toInt().coerceIn(0, gridH - 1)
            val gy1 = (gy0 + 1).coerceAtMost(gridH - 1)
            val ty = fy - gy0
            val rowOffset = y * w
            val gridRow0 = gy0 * gridW
            val gridRow1 = gy1 * gridW

            for (x in 0 until w) {
                val fx = ((x + 0.5f - halfBlock) / blockSize).coerceIn(0f, (gridW - 1).toFloat())
                val gx0 = fx.toInt().coerceIn(0, gridW - 1)
                val gx1 = (gx0 + 1).coerceAtMost(gridW - 1)
                val tx = fx - gx0

                val bg00 = smoothed[gridRow0 + gx0]
                val bg10 = smoothed[gridRow0 + gx1]
                val bg01 = smoothed[gridRow1 + gx0]
                val bg11 = smoothed[gridRow1 + gx1]
                val topBg = bg00 + (bg10 - bg00) * tx
                val botBg = bg01 + (bg11 - bg01) * tx
                val localBg = (topBg + (botBg - topBg) * ty).coerceAtLeast(48f)

                val idx = rowOffset + x
                val ratioIdx = ((lum[idx] / localBg) * 255f).toInt().coerceIn(0, 255)
                val v = toneLut[ratioIdx]
                val alpha = pixels[idx] and (0xFF shl 24)
                pixels[idx] = alpha or (v shl 16) or (v shl 8) or v
            }
        }
    }

    private fun smoothGrid3x3(grid: FloatArray, gw: Int, gh: Int): FloatArray {
        val out = FloatArray(grid.size)
        for (y in 0 until gh) {
            for (x in 0 until gw) {
                var sum = 0f
                var cnt = 0
                for (dy in -1..1) {
                    val ny = (y + dy).coerceIn(0, gh - 1)
                    val rOff = ny * gw
                    for (dx in -1..1) {
                        val nx = (x + dx).coerceIn(0, gw - 1)
                        val w = if (dx == 0 && dy == 0) 2f else 1f
                        sum += grid[rOff + nx] * w
                        cnt += w.toInt()
                    }
                }
                out[y * gw + x] = sum / cnt.coerceAtLeast(1)
            }
        }
        return out
    }

    private fun enhanceSimpleLuminance(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.25f
        val translate = -14f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        grayMatrix.postConcat(contrastMatrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(grayMatrix)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    fun buildPreviewOrCleanBitmap(
        src: Bitmap,
        documentEnhance: Boolean,
        maxLongestSide: Int = TARGET_MAX_LONGEST_PX
    ): Bitmap {
        val scaled = scaleDownIfNeeded(src, maxLongestSide)
        if (!documentEnhance) return scaled
        val enhanced = enhanceDocumentBitmap(scaled)
        if (scaled !== src && scaled !== enhanced && !scaled.isRecycled) {
            scaled.recycle()
        }
        return enhanced
    }

    fun computeStatsOnly(src: Bitmap, documentEnhance: Boolean): PreparedImageStats {
        val prepared = prepareInternal(src, documentEnhance, encodeBase64 = false)
        return PreparedImageStats(
            width = prepared.width,
            height = prepared.height,
            byteSize = prepared.byteSize,
            qualityUsed = prepared.qualityUsed,
            documentEnhanced = prepared.documentEnhanced
        )
    }

    fun prepareForVisionUpload(src: Bitmap, documentEnhance: Boolean): PreparedVisionImage {
        return prepareInternal(src, documentEnhance, encodeBase64 = true)
    }

    private fun prepareInternal(
        src: Bitmap,
        documentEnhance: Boolean,
        encodeBase64: Boolean
    ): PreparedVisionImage {
        var working = scaleDownIfNeeded(src, TARGET_MAX_LONGEST_PX)
        if (documentEnhance) {
            working = enhanceDocumentBitmap(working)
        }

        var usedQuality = 86
        var jpegBytes = compressJpeg(working, usedQuality)

        if (jpegBytes.size > SOFT_MAX_BYTES) {
            usedQuality = 82
            jpegBytes = compressJpeg(working, usedQuality)
        }
        if (jpegBytes.size > HARD_MAX_BYTES) {
            usedQuality = 78
            jpegBytes = compressJpeg(working, usedQuality)
        }
        if (jpegBytes.size > RESCALE_TRIGGER_BYTES) {
            working = scaleDownIfNeeded(working, FALLBACK_MAX_LONGEST_PX)
            usedQuality = 82
            jpegBytes = compressJpeg(working, usedQuality)
        }

        val shaHex = if (encodeBase64) {
            MessageDigest.getInstance("SHA-256").digest(jpegBytes).joinToString("") { "%02x".format(it) }
        } else {
            ""
        }
        val b64 = if (encodeBase64) Base64.encodeToString(jpegBytes, Base64.NO_WRAP) else ""

        return PreparedVisionImage(
            base64 = b64,
            byteSize = jpegBytes.size,
            sha256Hex = shaHex,
            width = working.width,
            height = working.height,
            qualityUsed = usedQuality,
            documentEnhanced = documentEnhance
        )
    }

    private fun compressJpeg(bmp: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }
}

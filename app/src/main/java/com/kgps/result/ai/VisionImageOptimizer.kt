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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class VisionFilterMode(
    val id: String,
    val labelBn: String
) {
    ORIGINAL("original", "মূল রঙিন"),
    DOCUMENT_CLEAN("clean", "নম্বর স্পষ্ট"),
    MAGIC_COLOR("magic", "ম্যাজিক কালার"),
    BRIGHT_TEXT("bright", "উজ্জ্বল লেখা");

    val isEnhanced: Boolean
        get() = this != ORIGINAL

    companion object {
        /** ইউজার-ফেসিং সহজ ২টি অপশন: মূল রঙিন ও নম্বর স্পষ্ট (Enhance) */
        val uiModes: List<VisionFilterMode> = listOf(ORIGINAL, DOCUMENT_CLEAN)

        fun fromId(raw: String?): VisionFilterMode =
            entries.find { it.id.equals(raw, ignoreCase = true) } ?: DOCUMENT_CLEAN

        fun fromBoolean(documentEnhance: Boolean): VisionFilterMode =
            if (documentEnhance) DOCUMENT_CLEAN else ORIGINAL
    }
}

data class NormalizedCropBounds(
    val leftFrac: Float = 0f,
    val topFrac: Float = 0f,
    val rightFrac: Float = 1f,
    val bottomFrac: Float = 1f
) {
    val isFullFrame: Boolean
        get() = leftFrac <= 0.005f && topFrac <= 0.005f && rightFrac >= 0.995f && bottomFrac >= 0.995f
}

data class NormalizedCropQuad(
    val tlX: Float = 0f,
    val tlY: Float = 0f,
    val trX: Float = 1f,
    val trY: Float = 0f,
    val brX: Float = 1f,
    val brY: Float = 1f,
    val blX: Float = 0f,
    val blY: Float = 1f
) {
    val isFullFrame: Boolean
        get() = tlX <= 0.005f && tlY <= 0.005f &&
            trX >= 0.995f && trY <= 0.005f &&
            brX >= 0.995f && brY >= 0.995f &&
            blX <= 0.005f && blY >= 0.995f

    val isAxisAligned: Boolean
        get() = abs(tlX - blX) <= 0.004f &&
            abs(trX - brX) <= 0.004f &&
            abs(tlY - trY) <= 0.004f &&
            abs(blY - brY) <= 0.004f

    fun boundingBounds(): NormalizedCropBounds {
        val l = minOf(tlX, blX).coerceIn(0f, 0.9f)
        val t = minOf(tlY, trY).coerceIn(0f, 0.9f)
        val r = maxOf(trX, brX).coerceIn(l + 0.08f, 1f)
        val b = maxOf(blY, brY).coerceIn(t + 0.08f, 1f)
        return NormalizedCropBounds(l, t, r, b)
    }
}

data class AutoPreparedMasterResult(
    val bitmap: Bitmap,
    val straightenDegreesApplied: Float,
    val autoCropped: Boolean
) {
    val anyAutoTransformApplied: Boolean
        get() = autoCropped || abs(straightenDegreesApplied) >= 0.5f
}

data class PreparedImageStats(
    val width: Int,
    val height: Int,
    val byteSize: Int,
    val qualityUsed: Int,
    val documentEnhanced: Boolean,
    val filterMode: VisionFilterMode = VisionFilterMode.fromBoolean(documentEnhanced)
)

data class PreparedVisionImage(
    val base64: String,
    val byteSize: Int,
    val sha256Hex: String,
    val width: Int,
    val height: Int,
    val qualityUsed: Int,
    val documentEnhanced: Boolean,
    val filterMode: VisionFilterMode = VisionFilterMode.fromBoolean(documentEnhanced)
)

object VisionImageOptimizer {

    private const val TARGET_MAX_LONGEST_PX = 2048
    private const val UPLOAD_MAX_LONGEST_PX = 1536
    private const val UPLOAD_FALLBACK_MAX_LONGEST_PX = 1280
    private const val UPLOAD_SOFT_MAX_BYTES = 240_000
    private const val UPLOAD_HARD_MAX_BYTES = 320_000
    private const val UPLOAD_RESCALE_TRIGGER_BYTES = 360_000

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
            val safeBitmap = if (fromImageDecoder.config != Bitmap.Config.ARGB_8888) {
                runCatching { fromImageDecoder.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()?.also {
                    if (it !== fromImageDecoder && !fromImageDecoder.isRecycled) fromImageDecoder.recycle()
                } ?: fromImageDecoder
            } else {
                fromImageDecoder
            }
            return scaleDownIfNeeded(safeBitmap, maxLongestSide)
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
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        return try {
            val matrix = Matrix().apply { postRotate(90f) }
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        } catch (_: Throwable) {
            src
        }
    }

    fun rotateFineAngle(src: Bitmap, angleDegrees: Float): Bitmap {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        val clamped = angleDegrees.coerceIn(-25f, 25f)
        if (abs(clamped) < 0.25f) return src
        return try {
            val w = src.width.coerceAtLeast(1)
            val h = src.height.coerceAtLeast(1)
            val bgColor = estimateBrightCornerPaperColor(src)
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(bgColor)
            val matrix = Matrix().apply {
                postTranslate(-w / 2f, -h / 2f)
                postRotate(clamped)
                postTranslate(w / 2f, h / 2f)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(src, matrix, paint)
            out
        } catch (_: Throwable) {
            src
        }
    }

    private fun rotateFineAngleTransparentExpand(src: Bitmap, angleDegrees: Float): Bitmap {
        val clamped = angleDegrees.coerceIn(-25f, 25f)
        if (abs(clamped) < 0.25f) return src
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val rad = abs(clamped) * (PI / 180.0)
        val cosA = cos(rad)
        val sinA = sin(rad)
        val outW = ceil(w * cosA + h * sinA).toInt().coerceAtLeast(w)
        val outH = ceil(w * sinA + h * cosA).toInt().coerceAtLeast(h)
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = Matrix().apply {
            postTranslate(-w / 2f, -h / 2f)
            postRotate(clamped)
            postTranslate(outW / 2f, outH / 2f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, matrix, paint)
        return out
    }

    private fun flattenTransparentPixelsIfNeeded(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 4 || h < 4 || !src.hasAlpha()) return src
        val corners = listOf(
            0 to 0,
            w - 1 to 0,
            0 to h - 1,
            w - 1 to h - 1,
            w / 2 to 0,
            w / 2 to h - 1
        )
        val needsFlatten = corners.any { (x, y) ->
            ((src.getPixel(x, y) ushr 24) and 0xFF) < 250
        }
        if (!needsFlatten) return src
        val bgColor = estimateBrightCornerPaperColor(src)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bgColor)
        canvas.drawBitmap(src, 0f, 0f, null)
        return out
    }

    private fun estimateBrightCornerPaperColor(src: Bitmap): Int {
        val w = src.width
        val h = src.height
        if (w < 4 || h < 4) return android.graphics.Color.WHITE
        val samplePts = ArrayList<Pair<Int, Int>>(9)
        for (yf in listOf(0.25f, 0.50f, 0.75f)) {
            for (xf in listOf(0.25f, 0.50f, 0.75f)) {
                val c = src.getPixel(
                    (w * xf).toInt().coerceIn(0, w - 1),
                    (h * yf).toInt().coerceIn(0, h - 1)
                )
                if (((c ushr 24) and 0xFF) < 200) continue
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = (77 * r + 150 * g + 29 * b) shr 8
                samplePts.add(lum to c)
            }
        }
        if (samplePts.isEmpty()) return android.graphics.Color.rgb(245, 245, 245)
        samplePts.sortByDescending { it.first }
        val topHalf = samplePts.take((samplePts.size / 2).coerceAtLeast(1))
        val chosen = topHalf[topHalf.size / 2]
        return if (chosen.first >= 120) chosen.second else android.graphics.Color.rgb(245, 245, 245)
    }

    fun cropNormalized(
        src: Bitmap,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float
    ): Bitmap {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        val l = leftFrac.coerceIn(0f, 0.9f)
        val t = topFrac.coerceIn(0f, 0.9f)
        val r = rightFrac.coerceIn(l + 0.08f, 1f)
        val b = bottomFrac.coerceIn(t + 0.08f, 1f)
        if (l <= 0.002f && t <= 0.002f && r >= 0.998f && b >= 0.998f) return src

        return try {
            val x = (l * src.width).toInt().coerceIn(0, (src.width - 32).coerceAtLeast(0))
            val y = (t * src.height).toInt().coerceIn(0, (src.height - 32).coerceAtLeast(0))
            val w = ((r - l) * src.width).toInt().coerceIn(32.coerceAtMost(src.width - x), src.width - x)
            val h = ((b - t) * src.height).toInt().coerceIn(32.coerceAtMost(src.height - y), src.height - y)
            if (w <= 0 || h <= 0) src else Bitmap.createBitmap(src, x, y, w, h)
        } catch (_: Throwable) {
            src
        }
    }

    fun rotateFineAngleExpanded(src: Bitmap, angleDegrees: Float): Bitmap {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        val clamped = angleDegrees.coerceIn(-25f, 25f)
        if (abs(clamped) < 0.25f) return src
        return runCatching { rotateFineAngleTransparentExpand(src, clamped) }.getOrElse { src }
    }

    fun warpPerspectiveQuad(src: Bitmap, quad: NormalizedCropQuad): Bitmap {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        if (quad.isFullFrame) return src
        if (quad.isAxisAligned) {
            val b = quad.boundingBounds()
            return cropNormalized(src, b.leftFrac, b.topFrac, b.rightFrac, b.bottomFrac)
        }
        return try {
            val w = src.width.toFloat().coerceAtLeast(32f)
            val h = src.height.toFloat().coerceAtLeast(32f)
            val tlx = quad.tlX.coerceIn(0f, 1f) * w
            val tly = quad.tlY.coerceIn(0f, 1f) * h
            val trx = quad.trX.coerceIn(0f, 1f) * w
            val tryY = quad.trY.coerceIn(0f, 1f) * h
            val brx = quad.brX.coerceIn(0f, 1f) * w
            val bry = quad.brY.coerceIn(0f, 1f) * h
            val blx = quad.blX.coerceIn(0f, 1f) * w
            val bly = quad.blY.coerceIn(0f, 1f) * h

            val topW = hypot((trx - tlx).toDouble(), (tryY - tly).toDouble()).toFloat()
            val botW = hypot((brx - blx).toDouble(), (bry - bly).toDouble()).toFloat()
            val leftH = hypot((blx - tlx).toDouble(), (bly - tly).toDouble()).toFloat()
            val rightH = hypot((brx - trx).toDouble(), (bry - tryY).toDouble()).toFloat()
            val maxSideCap = maxOf(src.width, src.height).coerceAtLeast(2400)
            var outW = maxOf(topW, botW).roundToInt().coerceAtLeast(32)
            var outH = maxOf(leftH, rightH).roundToInt().coerceAtLeast(32)
            if (maxOf(outW, outH) > maxSideCap) {
                val s = maxSideCap.toFloat() / maxOf(outW, outH).toFloat()
                outW = (outW * s).roundToInt().coerceAtLeast(32)
                outH = (outH * s).roundToInt().coerceAtLeast(32)
            }

            val matrix = Matrix()
            val srcPts = floatArrayOf(tlx, tly, trx, tryY, brx, bry, blx, bly)
            val dstPts = floatArrayOf(0f, 0f, outW.toFloat(), 0f, outW.toFloat(), outH.toFloat(), 0f, outH.toFloat())
            if (!matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
                val b = quad.boundingBounds()
                return cropNormalized(src, b.leftFrac, b.topFrac, b.rightFrac, b.bottomFrac)
            }

            val bgColor = estimateBrightCornerPaperColor(src)
            val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(bgColor)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(src, matrix, paint)
            out
        } catch (_: Throwable) {
            src
        }
    }

    fun transformBitmap(
        src: Bitmap,
        rotate90Steps: Int = 0,
        straightenDegrees: Float = 0f,
        cropBounds: NormalizedCropBounds = NormalizedCropBounds()
    ): Bitmap = transformQuadBitmap(
        src = src,
        rotate90Steps = rotate90Steps,
        straightenDegrees = straightenDegrees,
        cropQuad = NormalizedCropQuad(
            tlX = cropBounds.leftFrac,
            tlY = cropBounds.topFrac,
            trX = cropBounds.rightFrac,
            trY = cropBounds.topFrac,
            brX = cropBounds.rightFrac,
            brY = cropBounds.bottomFrac,
            blX = cropBounds.leftFrac,
            blY = cropBounds.bottomFrac
        )
    )

    fun transformQuadBitmap(
        src: Bitmap,
        rotate90Steps: Int = 0,
        straightenDegrees: Float = 0f,
        cropQuad: NormalizedCropQuad = NormalizedCropQuad()
    ): Bitmap {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        var current = src
        return try {
            val normSteps = ((rotate90Steps % 4) + 4) % 4
            if (normSteps > 0) {
                val matrix = Matrix().apply { postRotate(normSteps * 90f) }
                current = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
            }
            val didStraighten = abs(straightenDegrees) >= 0.25f
            if (didStraighten) {
                val straightened = rotateFineAngleTransparentExpand(current, straightenDegrees)
                if (current !== src && current !== straightened && !current.isRecycled) {
                    current.recycle()
                }
                current = straightened
            }
            if (!cropQuad.isFullFrame) {
                val warped = warpPerspectiveQuad(current, cropQuad)
                if (current !== src && current !== warped && !current.isRecycled) {
                    current.recycle()
                }
                current = warped
            } else if (didStraighten) {
                val inscribed = trimRotatedTransparentCorners(current)
                if (current !== src && current !== inscribed && !current.isRecycled) {
                    current.recycle()
                }
                current = inscribed
            }
            if (didStraighten) {
                val flattened = flattenTransparentPixelsIfNeeded(current)
                if (flattened !== current) {
                    if (current !== src && !current.isRecycled) current.recycle()
                    current = flattened
                }
            }
            current
        } catch (_: Throwable) {
            if (current !== src && !current.isRecycled) current.recycle()
            src
        }
    }

    private fun trimRotatedTransparentCorners(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 32 || h < 32 || !src.hasAlpha()) return src
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val bounds = findInscribedOpaqueBounds(pixels, w, h) ?: return src
        return cropNormalized(src, bounds.leftFrac, bounds.topFrac, bounds.rightFrac, bounds.bottomFrac)
    }

    internal fun findInscribedOpaqueBounds(
        pixels: IntArray,
        w: Int,
        h: Int
    ): NormalizedCropBounds? {
        if (w < 24 || h < 24 || pixels.size < w * h) return null
        fun isOpaque(x: Int, y: Int): Boolean = ((pixels[y * w + x] ushr 24) and 0xFF) >= 245

        if (isOpaque(0, 0) && isOpaque(w - 1, 0) && isOpaque(0, h - 1) && isOpaque(w - 1, h - 1)) {
            return null
        }

        var l = 0
        var t = 0
        var r = w - 1
        var b = h - 1

        fun edgeOpaqueRatio(isRow: Boolean, fixedIdx: Int, start: Int, end: Int): Float {
            val span = (end - start + 1).coerceAtLeast(1)
            var ok = 0
            if (isRow) {
                val off = fixedIdx * w
                for (x in start..end) if (((pixels[off + x] ushr 24) and 0xFF) >= 245) ok++
            } else {
                for (y in start..end) if (((pixels[y * w + fixedIdx] ushr 24) and 0xFF) >= 245) ok++
            }
            return ok.toFloat() / span.toFloat()
        }

        var guard = 0
        val maxGuard = w + h
        while (guard < maxGuard && r - l > 24 && b - t > 24) {
            val tlOk = isOpaque(l, t)
            val trOk = isOpaque(r, t)
            val blOk = isOpaque(l, b)
            val brOk = isOpaque(r, b)
            if (tlOk && trOk && blOk && brOk) break

            val topScore = if (!tlOk || !trOk) edgeOpaqueRatio(true, t, l, r) else 1f
            val botScore = if (!blOk || !brOk) edgeOpaqueRatio(true, b, l, r) else 1f
            val leftScore = if (!tlOk || !blOk) edgeOpaqueRatio(false, l, t, b) else 1f
            val rightScore = if (!trOk || !brOk) edgeOpaqueRatio(false, r, t, b) else 1f

            val minScore = minOf(topScore, botScore, leftScore, rightScore)
            if (minScore >= 0.999f) break

            when {
                leftScore == minScore -> l++
                rightScore == minScore -> r--
                topScore == minScore -> t++
                else -> b--
            }
            guard++
        }

        // Extra 1px safety inset so semi-transparent anti-aliased edge pixels are excluded
        if (r - l > 28) {
            l = (l + 1).coerceAtMost(r - 24)
            r = (r - 1).coerceAtLeast(l + 24)
        }
        if (b - t > 28) {
            t = (t + 1).coerceAtMost(b - 24)
            b = (b - 1).coerceAtLeast(t + 24)
        }

        val leftF = l.toFloat() / w.toFloat()
        val topF = t.toFloat() / h.toFloat()
        val rightF = (r + 1).toFloat() / w.toFloat()
        val bottomF = (b + 1).toFloat() / h.toFloat()
        if (rightF - leftF < 0.30f || bottomF - topF < 0.30f) return null
        return NormalizedCropBounds(leftF, topF, rightF, bottomF)
    }

    fun findInscribedOpaqueBoundsForBitmap(src: Bitmap): NormalizedCropBounds? {
        if (src.width < 24 || src.height < 24 || !src.hasAlpha()) return null
        val proxy = scaleDownIfNeeded(src, 360)
        val pw = proxy.width
        val ph = proxy.height
        val px = IntArray(pw * ph)
        proxy.getPixels(px, 0, pw, 0, 0, pw, ph)
        if (proxy !== src && !proxy.isRecycled) proxy.recycle()
        return findInscribedOpaqueBounds(px, pw, ph)
    }

    fun detectAutoQuad(src: Bitmap): NormalizedCropQuad? {
        if (src.isRecycled || src.width < 48 || src.height < 48) return null
        return runCatching {
            val proxy = scaleDownIfNeeded(src, 360)
            val (px, lum, pw, ph) = extractArgbAndLumProxy(proxy)
            if (proxy !== src && !proxy.isRecycled) proxy.recycle()

        val quad = detectDocumentQuadFromArgb(px, lum, pw, ph)
        if (quad != null && !quad.isFullFrame) return quad

        val bounds = detectDocumentCropBoundsFromArgb(px, lum, pw, ph, padFrac = 0.015f)
        if (bounds != null && !bounds.isFullFrame) {
            return NormalizedCropQuad(
                tlX = bounds.leftFrac,
                tlY = bounds.topFrac,
                trX = bounds.rightFrac,
                trY = bounds.topFrac,
                brX = bounds.rightFrac,
                brY = bounds.bottomFrac,
                blX = bounds.leftFrac,
                blY = bounds.bottomFrac
            )
        }

        if (src.hasAlpha()) {
            val opaque = findInscribedOpaqueBounds(px, pw, ph)
            if (opaque != null && !opaque.isFullFrame) {
                return NormalizedCropQuad(
                    tlX = opaque.leftFrac,
                    tlY = opaque.topFrac,
                    trX = opaque.rightFrac,
                    trY = opaque.topFrac,
                    brX = opaque.rightFrac,
                    brY = opaque.bottomFrac,
                    blX = opaque.leftFrac,
                    blY = opaque.bottomFrac
                )
            }
        }
        return@runCatching null
        }.getOrNull()
    }

    /**
     * ক্যামেরা বা গ্যালারি থেকে পাওয়া মূল ছবির উপর আগে ৪-কোণার পারস্পেক্টিভ ডিওয়ার্প বা নিরাপদ মার্জিন অটো-ক্রপ,
     * তারপর ডুয়াল-অ্যাক্সিস স্বয়ংক্রিয় সোজা (deskew), এবং শেষে ঘোরানোর ফলে তৈরি ফাঁকা কোণ ও অবশিষ্ট মার্জিন পরিষ্কার ক্রপ প্রয়োগ করে।
     */
    fun autoStraightenAndCrop(src: Bitmap): AutoPreparedMasterResult {
        if (src.isRecycled || src.width < 64 || src.height < 64) {
            return AutoPreparedMasterResult(src, 0f, false)
        }
        var working = src
        return try {
            // Pass 1: Perspective quad detection + warp (handles angled trapezoid photos) or coarse margin trim
            val proxy1 = scaleDownIfNeeded(src, 360)
            val (px1, lum1, pw1, ph1) = extractArgbAndLumProxy(proxy1)
            if (proxy1 !== src && !proxy1.isRecycled) proxy1.recycle()

            var didCrop = false

        val detectedQuad = detectDocumentQuadFromArgb(px1, lum1, pw1, ph1)
        if (detectedQuad != null && !detectedQuad.isFullFrame) {
            val warped = warpPerspectiveQuad(src, detectedQuad)
            if (warped !== src) {
                working = warped
                didCrop = true
            }
        } else {
            val coarseBounds = detectDocumentCropBoundsFromArgb(px1, lum1, pw1, ph1, padFrac = 0.032f)
            if (coarseBounds != null && !coarseBounds.isFullFrame) {
                val coarseCropped = cropNormalized(
                    src,
                    coarseBounds.leftFrac,
                    coarseBounds.topFrac,
                    coarseBounds.rightFrac,
                    coarseBounds.bottomFrac
                )
                if (coarseCropped !== src) {
                    working = coarseCropped
                    didCrop = true
                }
            }
        }

        // Pass 2: Dual-axis deskew on the isolated paper region using 360px proxy
        val proxySkew = scaleDownIfNeeded(working, 360)
        val (_, lumSkew, pwS, phS) = extractArgbAndLumProxy(proxySkew)
        if (proxySkew !== working && !proxySkew.isRecycled) proxySkew.recycle()

        val detectedSkew = estimateDocumentSkewDegrees(lumSkew, pwS, phS)
        var appliedSkew = 0f
        if (abs(detectedSkew) >= 0.45f) {
            val rotatedExpanded = rotateFineAngleTransparentExpand(working, detectedSkew)
            if (rotatedExpanded !== working) {
                if (working !== src && !working.isRecycled) working.recycle()
                working = rotatedExpanded
                appliedSkew = detectedSkew
            }
        }

        // Pass 3: Tight final desk sliver trim + exact convex opaque corner trim (zero corner wedges)
        val proxy2 = scaleDownIfNeeded(working, 360)
        val (px2, lum2, pw2, ph2) = extractArgbAndLumProxy(proxy2)
        if (proxy2 !== working && !proxy2.isRecycled) proxy2.recycle()

        val tightBounds = detectDocumentCropBoundsFromArgb(
            pixels = px2,
            lum = lum2,
            w = pw2,
            h = ph2,
            padFrac = 0.002f,
            minPresence = 0.65f
        )
        if (tightBounds != null && !tightBounds.isFullFrame) {
            val tightCropped = cropNormalized(
                working,
                tightBounds.leftFrac,
                tightBounds.topFrac,
                tightBounds.rightFrac,
                tightBounds.bottomFrac
            )
            if (tightCropped !== working) {
                if (working !== src && !working.isRecycled) working.recycle()
                working = tightCropped
                didCrop = true
            }
        }

        if (abs(appliedSkew) >= 0.45f) {
            val wedgeTrimmed = trimRotatedTransparentCorners(working)
            if (wedgeTrimmed !== working) {
                if (working !== src && !working.isRecycled) working.recycle()
                working = wedgeTrimmed
                didCrop = true
            }
            val flattened = flattenTransparentPixelsIfNeeded(working)
            if (flattened !== working) {
                if (working !== src && !working.isRecycled) working.recycle()
                working = flattened
            }
            val maxSrcDim = maxOf(src.width, src.height)
            if (maxOf(working.width, working.height) > maxSrcDim) {
                val rescaled = scaleDownIfNeeded(working, maxSrcDim)
                if (rescaled !== working) {
                    if (working !== src && !working.isRecycled) working.recycle()
                    working = rescaled
                }
            }
        }

        AutoPreparedMasterResult(
            bitmap = working,
            straightenDegreesApplied = appliedSkew,
            autoCropped = didCrop
        )
        } catch (_: Throwable) {
            if (working !== src && !working.isRecycled) working.recycle()
            AutoPreparedMasterResult(src, 0f, false)
        }
    }

    private data class ArgbLumProxy(
        val pixels: IntArray,
        val lum: IntArray,
        val w: Int,
        val h: Int
    )

    private fun extractArgbAndLumProxy(bmp: Bitmap): ArgbLumProxy {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val lum = IntArray(w * h)
        for (i in px.indices) {
            val c = px[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            lum[i] = (77 * r + 150 * g + 29 * b) shr 8
        }
        return ArgbLumProxy(px, lum, w, h)
    }

    /**
     * Pure-Kotlin dual-axis projection-variance deskew detector.
     * Estimates fine rotation correction [-15°..+15°] using both horizontal-dominant AND
     * vertical-dominant edges with linear sub-bin splatting so tilted rows & column borders align cleanly.
     */
    internal fun estimateDocumentSkewDegrees(
        lum: IntArray,
        w: Int,
        h: Int
    ): Float {
        if (w < 48 || h < 48 || lum.size < w * h) return 0f

        val xStart = (w * 0.06f).toInt().coerceAtLeast(2)
        val xEnd = (w * 0.94f).toInt().coerceAtMost(w - 2)
        val yStart = (h * 0.06f).toInt().coerceAtLeast(2)
        val yEnd = (h * 0.94f).toInt().coerceAtMost(h - 2)
        if (xEnd - xStart < 24 || yEnd - yStart < 24) return 0f

        val hEdgeXs = ArrayList<Float>(6144)
        val hEdgeYs = ArrayList<Float>(6144)
        val hEdgeWs = ArrayList<Float>(6144)

        val vEdgeXs = ArrayList<Float>(6144)
        val vEdgeYs = ArrayList<Float>(6144)
        val vEdgeWs = ArrayList<Float>(6144)

        val cx = w * 0.5f
        val cy = h * 0.5f

        for (y in yStart until yEnd) {
            val rowAbove = (y - 1) * w
            val rowMid = y * w
            val rowBelow = (y + 1) * w
            for (x in xStart until xEnd) {
                val midLum = lum[rowMid + x]
                val dy = maxOf(
                    abs(midLum - lum[rowAbove + x]),
                    abs(lum[rowBelow + x] - midLum)
                )
                val dx = maxOf(
                    abs(midLum - lum[rowMid + x - 1]),
                    abs(lum[rowMid + x + 1] - midLum)
                )
                if (dy >= 10 && dy > dx * 0.90f) {
                    hEdgeXs.add(x - cx)
                    hEdgeYs.add(y - cy)
                    hEdgeWs.add(dy.coerceAtMost(96).toFloat())
                }
                if (dx >= 10 && dx > dy * 0.90f) {
                    vEdgeXs.add(x - cx)
                    vEdgeYs.add(y - cy)
                    vEdgeWs.add(dx.coerceAtMost(96).toFloat())
                }
            }
        }

        val useH = hEdgeXs.size >= 40
        val useV = vEdgeXs.size >= 40
        if (!useH && !useV) return 0f

        val diag = ceil(hypot(w.toDouble(), h.toDouble())).toInt()
        val projLen = (diag + 16).coerceAtLeast(32)
        val halfProj = projLen / 2f
        val hist = FloatArray(projLen)

        fun axisScore(
            xs: ArrayList<Float>,
            ys: ArrayList<Float>,
            ws: ArrayList<Float>,
            sinA: Float,
            cosA: Float,
            horizontalAxis: Boolean
        ): Double {
            hist.fill(0f)
            for (i in xs.indices) {
                val rawProj = if (horizontalAxis) {
                    xs[i] * sinA + ys[i] * cosA + halfProj
                } else {
                    xs[i] * cosA - ys[i] * sinA + halfProj
                }
                val bin0 = floor(rawProj.toDouble()).toInt()
                val frac = rawProj - bin0
                if (bin0 >= 0 && bin0 + 1 < projLen) {
                    val weight = ws[i]
                    hist[bin0] += weight * (1f - frac)
                    hist[bin0 + 1] += weight * frac
                }
            }
            var sumSq = 0.0
            for (v in hist) {
                if (v > 0f) {
                    val d = v.toDouble()
                    sumSq += d * d
                }
            }
            return sumSq
        }

        val hZero = if (useH) axisScore(hEdgeXs, hEdgeYs, hEdgeWs, 0f, 1f, true).coerceAtLeast(1.0) else 1.0
        val vZero = if (useV) axisScore(vEdgeXs, vEdgeYs, vEdgeWs, 0f, 1f, false).coerceAtLeast(1.0) else 1.0

        fun scoreAngle(deg: Float): Double {
            val rad = deg * (PI / 180.0)
            val sinA = sin(rad).toFloat()
            val cosA = cos(rad).toFloat()
            var total = 0.0
            var weightSum = 0.0
            if (useH) {
                total += (axisScore(hEdgeXs, hEdgeYs, hEdgeWs, sinA, cosA, true) / hZero) * 1.25
                weightSum += 1.25
            }
            if (useV) {
                total += (axisScore(vEdgeXs, vEdgeYs, vEdgeWs, sinA, cosA, false) / vZero) * 0.90
                weightSum += 0.90
            }
            return total / weightSum.coerceAtLeast(1.0)
        }

        val zeroScore = 1.0
        var bestAngle = 0f
        var bestScore = zeroScore

        var deg = -15.0f
        while (deg <= 15.01f) {
            if (abs(deg) >= 0.35f) {
                val s = scoreAngle(deg)
                if (s > bestScore) {
                    bestScore = s
                    bestAngle = deg
                }
            }
            deg += 0.5f
        }

        val fineCenter = bestAngle
        for (delta in listOf(-0.4f, -0.3f, -0.2f, -0.1f, 0.1f, 0.2f, 0.3f, 0.4f)) {
            val cand = (fineCenter + delta).coerceIn(-15.0f, 15.0f)
            val s = scoreAngle(cand)
            if (s > bestScore) {
                bestScore = s
                bestAngle = cand
            }
        }

        if (abs(bestAngle) < 0.45f) return 0f
        if (bestScore < 1.012) return 0f
        return bestAngle
    }

    /**
     * Pure-Kotlin document margin detector (luminance-only overload for unit tests / lightweight callers).
     */
    internal fun detectDocumentCropFractions(
        lum: IntArray,
        w: Int,
        h: Int
    ): NormalizedCropBounds? = detectDocumentCropBoundsFromArgb(
        pixels = null,
        lum = lum,
        w = w,
        h = h,
        padFrac = 0.025f
    )

    private fun buildPaperMask(
        pixels: IntArray?,
        lum: IntArray,
        w: Int,
        h: Int
    ): BooleanArray? {
        if (w < 32 || h < 32 || lum.size < w * h) return null
        val useArgb = pixels != null && pixels.size >= w * h

        val cx0 = (w * 0.28f).toInt().coerceIn(0, w - 1)
        val cx1 = (w * 0.72f).toInt().coerceIn(cx0 + 1, w)
        val cy0 = (h * 0.28f).toInt().coerceIn(0, h - 1)
        val cy1 = (h * 0.72f).toInt().coerceIn(cy0 + 1, h)

        val centerHistAll = IntArray(256)
        val centerHistLowChroma = IntArray(256)
        var centerAllCount = 0
        var centerLowChromaCount = 0
        for (y in cy0 until cy1) {
            val rowOff = y * w
            for (x in cx0 until cx1) {
                val idx = rowOff + x
                val v = lum[idx].coerceIn(0, 255)
                if (useArgb) {
                    val c = pixels!![idx]
                    if (((c ushr 24) and 0xFF) < 200) continue
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    val chroma = maxOf(r, g, b) - minOf(r, g, b)
                    if (chroma <= 42) {
                        centerHistLowChroma[v]++
                        centerLowChromaCount++
                    }
                }
                centerHistAll[v]++
                centerAllCount++
            }
        }
        if (centerAllCount == 0) return null

        val useLowChromaHist = useArgb && centerLowChromaCount >= (centerAllCount * 0.25f).toInt().coerceAtLeast(16)
        val activeHist = if (useLowChromaHist) centerHistLowChroma else centerHistAll
        val activeCount = if (useLowChromaHist) centerLowChromaCount else centerAllCount
        val p75Rank = (activeCount * 0.75f).toInt().coerceAtLeast(1)
        var acc = 0
        var paperLum = 220
        for (v in 0..255) {
            acc += activeHist[v]
            if (acc >= p75Rank) {
                paperLum = v
                break
            }
        }
        if (paperLum < 95) return null

        var paperR = paperLum
        var paperG = paperLum
        var paperB = paperLum
        var paperChroma = 0
        if (useArgb) {
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var cSum = 0L
            var matchCnt = 0
            val loBand = (paperLum - 26).coerceAtLeast(60)
            val hiBand = (paperLum + 26).coerceAtMost(255)
            for (y in cy0 until cy1) {
                val rowOff = y * w
                for (x in cx0 until cx1) {
                    val idx = rowOff + x
                    val l = lum[idx]
                    if (l !in loBand..hiBand) continue
                    val c = pixels!![idx]
                    if (((c ushr 24) and 0xFF) < 200) continue
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    val ch = maxOf(r, g, b) - minOf(r, g, b)
                    if (useLowChromaHist && ch > 45) continue
                    rSum += r
                    gSum += g
                    bSum += b
                    cSum += ch
                    matchCnt++
                }
            }
            if (matchCnt > 0) {
                paperR = (rSum / matchCnt).toInt()
                paperG = (gSum / matchCnt).toInt()
                paperB = (bSum / matchCnt).toInt()
                paperChroma = (cSum / matchCnt).toInt()
            }
        }

        val paperRG = paperR - paperG
        val paperGB = paperG - paperB
        val lumThreshold = (paperLum * 0.62f).toInt().coerceIn(72, 150)
        val isPaper = BooleanArray(w * h)
        if (useArgb) {
            val pxArr = pixels!!
            val chromaCutoff = paperChroma + 18
            for (i in 0 until w * h) {
                val c = pxArr[i]
                if (((c ushr 24) and 0xFF) < 200) continue
                if (lum[i] < lumThreshold) continue
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val chroma = maxOf(r, g, b) - minOf(r, g, b)
                val tintDiff = abs((r - g) - paperRG) + abs((g - b) - paperGB)
                if (tintDiff >= 25) continue
                if (chroma >= chromaCutoff) {
                    val colorDist = (abs(r - paperR) + abs(g - paperG) + abs(b - paperB)) / 3
                    if (colorDist >= 24) continue
                }
                isPaper[i] = true
            }
        } else {
            for (i in 0 until w * h) {
                if (lum[i] >= lumThreshold) isPaper[i] = true
            }
        }
        return isPaper
    }

    /**
     * Multi-cue (luminance + RGB tint/chroma distance + alpha mask) 4-corner perspective quad detector.
     * Fits RANSAC/inlier lines along all 4 outer paper edges so angled/trapezoidal sheet photos dewarp
     * cleanly into upright rectangles without cropping tilted corners.
     */
    internal fun detectDocumentQuadFromArgb(
        pixels: IntArray?,
        lum: IntArray,
        w: Int,
        h: Int
    ): NormalizedCropQuad? {
        val isPaper = buildPaperMask(pixels, lum, w, h) ?: return null

        // If all 4 outer borders are overwhelmingly paper, sheet fills frame cleanly already
        fun borderPaperFrac(side: Int): Float {
            var cnt = 0
            var tot = 0
            when (side) {
                0 -> for (y in 0 until 3.coerceAtMost(h)) for (x in 0 until w) { tot++; if (isPaper[y * w + x]) cnt++ }
                1 -> for (y in (h - 3).coerceAtLeast(0) until h) for (x in 0 until w) { tot++; if (isPaper[y * w + x]) cnt++ }
                2 -> for (y in 0 until h) for (x in 0 until 3.coerceAtMost(w)) { tot++; if (isPaper[y * w + x]) cnt++ }
                else -> for (y in 0 until h) for (x in (w - 3).coerceAtLeast(0) until w) { tot++; if (isPaper[y * w + x]) cnt++ }
            }
            return if (tot > 0) cnt.toFloat() / tot.toFloat() else 1f
        }
        if (borderPaperFrac(0) >= 0.96f &&
            borderPaperFrac(1) >= 0.96f &&
            borderPaperFrac(2) >= 0.96f &&
            borderPaperFrac(3) >= 0.96f
        ) {
            return null
        }

        val midY0 = (h * 0.24f).toInt().coerceIn(0, h - 1)
        val midY1 = (h * 0.76f).toInt().coerceIn(midY0 + 1, h)
        val (coarseL, coarseR) = scanPaperAxisBounds(false, midY0, midY1, w, isPaper, w, 0.44f)
        val insetX0 = ((coarseR - coarseL) * 0.08f).toInt()
        val spanX0 = (coarseL + insetX0).coerceIn(0, w - 1)
        val spanX1 = (coarseR + 1 - insetX0).coerceIn((spanX0 + 8).coerceAtMost(w), w)
        val (coarseT, coarseB) = scanPaperAxisBounds(true, spanX0, spanX1, h, isPaper, w, 0.44f)

        val spanW = (coarseR - coarseL).coerceAtLeast(1)
        val spanH = (coarseB - coarseT).coerceAtLeast(1)
        if (spanW < w * 0.30f || spanH < h * 0.30f) return null

        val ySample0 = (coarseT + spanH * 0.025f).toInt().coerceIn(2, h - 4)
        val ySample1 = (coarseB - spanH * 0.025f).toInt().coerceIn(ySample0 + 4, h - 2)
        val xSample0 = (coarseL + spanW * 0.025f).toInt().coerceIn(2, w - 4)
        val xSample1 = (coarseR - spanW * 0.025f).toInt().coerceIn(xSample0 + 4, w - 2)

        data class EdgeCandidate(
            val u: Float,
            val v: Float,
            val sampleIdx: Int,
            val fromDesk: Boolean
        )

        val sampleCount = 36
        val leftCands = ArrayList<EdgeCandidate>(sampleCount * 2)
        val rightCands = ArrayList<EdgeCandidate>(sampleCount * 2)
        val topCands = ArrayList<EdgeCandidate>(sampleCount * 2)
        val botCands = ArrayList<EdgeCandidate>(sampleCount * 2)
        val runLen = 5
        val seamBandX = (w * 0.13f).toInt().coerceIn(8, w / 3)
        val seamBandY = (h * 0.13f).toInt().coerceIn(8, h / 3)
        val outerSlipX = (w * 0.055f).toInt().coerceAtLeast(4)
        val outerSlipY = (h * 0.055f).toInt().coerceAtLeast(4)

        fun scanInwardSeamX(rowOff: Int, fromLeft: Boolean, startX: Int, endX: Int): Int {
            var bestScore = 0
            var bestX = -1
            if (fromLeft) {
                if (startX > endX) return -1
                for (x in startX..endX) {
                    val innerAvg = (lum[rowOff + x + 2] + lum[rowOff + x + 3] + lum[rowOff + x + 4]) / 3
                    if (innerAvg < 120) continue
                    val outerAvg = (lum[rowOff + x - 3] + lum[rowOff + x - 2]) / 2
                    val curLum = lum[rowOff + x]
                    val creaseDrop = minOf(outerAvg, innerAvg) - curLum
                    val stepJump = innerAvg - outerAvg
                    // Skip isolated crisp black ink table rules surrounded by identically bright paper
                    val looksLikePrintedInk = curLum < 72 && minOf(outerAvg, innerAvg) > 175 && abs(stepJump) < 14
                    if (looksLikePrintedInk) continue
                    val score = maxOf(creaseDrop, if (curLum < outerAvg - 18) stepJump else 0)
                    if (creaseDrop >= 16 || (stepJump >= 20 && curLum <= innerAvg - 18)) {
                        if (score > bestScore) {
                            bestScore = score
                            bestX = x
                        }
                    }
                }
            } else {
                if (endX < startX) return -1
                for (x in endX downTo startX) {
                    val innerAvg = (lum[rowOff + x - 2] + lum[rowOff + x - 3] + lum[rowOff + x - 4]) / 3
                    if (innerAvg < 120) continue
                    val outerAvg = (lum[rowOff + x + 2] + lum[rowOff + x + 3]) / 2
                    val curLum = lum[rowOff + x]
                    val creaseDrop = minOf(outerAvg, innerAvg) - curLum
                    val stepJump = innerAvg - outerAvg
                    val looksLikePrintedInk = curLum < 72 && minOf(outerAvg, innerAvg) > 175 && abs(stepJump) < 14
                    if (looksLikePrintedInk) continue
                    val score = maxOf(creaseDrop, if (curLum < outerAvg - 18) stepJump else 0)
                    if (creaseDrop >= 16 || (stepJump >= 20 && curLum <= innerAvg - 18)) {
                        if (score > bestScore) {
                            bestScore = score
                            bestX = x
                        }
                    }
                }
            }
            return bestX
        }

        fun scanInwardSeamY(colX: Int, fromTop: Boolean, startY: Int, endY: Int): Int {
            var bestScore = 0
            var bestY = -1
            if (fromTop) {
                if (startY > endY) return -1
                for (y in startY..endY) {
                    val innerAvg = (lum[(y + 2) * w + colX] + lum[(y + 3) * w + colX] + lum[(y + 4) * w + colX]) / 3
                    if (innerAvg < 120) continue
                    val outerAvg = (lum[(y - 3) * w + colX] + lum[(y - 2) * w + colX]) / 2
                    val curLum = lum[y * w + colX]
                    val creaseDrop = minOf(outerAvg, innerAvg) - curLum
                    val stepJump = innerAvg - outerAvg
                    val looksLikePrintedInk = curLum < 72 && minOf(outerAvg, innerAvg) > 175 && abs(stepJump) < 14
                    if (looksLikePrintedInk) continue
                    val score = maxOf(creaseDrop, if (curLum < outerAvg - 18) stepJump else 0)
                    if (creaseDrop >= 16 || (stepJump >= 20 && curLum <= innerAvg - 18)) {
                        if (score > bestScore) {
                            bestScore = score
                            bestY = y
                        }
                    }
                }
            } else {
                if (endY < startY) return -1
                for (y in endY downTo startY) {
                    val innerAvg = (lum[(y - 2) * w + colX] + lum[(y - 3) * w + colX] + lum[(y - 4) * w + colX]) / 3
                    if (innerAvg < 120) continue
                    val outerAvg = (lum[(y + 2) * w + colX] + lum[(y + 3) * w + colX]) / 2
                    val curLum = lum[y * w + colX]
                    val creaseDrop = minOf(outerAvg, innerAvg) - curLum
                    val stepJump = innerAvg - outerAvg
                    val looksLikePrintedInk = curLum < 72 && minOf(outerAvg, innerAvg) > 175 && abs(stepJump) < 14
                    if (looksLikePrintedInk) continue
                    val score = maxOf(creaseDrop, if (curLum < outerAvg - 18) stepJump else 0)
                    if (creaseDrop >= 16 || (stepJump >= 20 && curLum <= innerAvg - 18)) {
                        if (score > bestScore) {
                            bestScore = score
                            bestY = y
                        }
                    }
                }
            }
            return bestY
        }

        for (i in 0 until sampleCount) {
            val y = ySample0 + ((ySample1 - ySample0) * i) / (sampleCount - 1)
            val rowOff = y * w
            var foundL = -1
            for (x in 0..(w - runLen).coerceAtLeast(0)) {
                var pCnt = 0
                for (k in 0 until runLen) if (isPaper[rowOff + x + k]) pCnt++
                if (pCnt >= runLen - 1) {
                    foundL = x
                    break
                }
            }
            if (foundL in 3..(w * 0.48f).toInt()) {
                leftCands.add(EdgeCandidate(u = y.toFloat(), v = foundL.toFloat(), sampleIdx = i, fromDesk = true))
            }
            if (foundL < 0 || foundL <= outerSlipX) {
                val seamStartX = maxOf(3, if (foundL >= 0) foundL + 4 else 3)
                val seamEndX = seamBandX.coerceAtMost(w - 6)
                val seamX = scanInwardSeamX(rowOff, fromLeft = true, startX = seamStartX, endX = seamEndX)
                if (seamX >= seamStartX) {
                    leftCands.add(EdgeCandidate(u = y.toFloat(), v = seamX.toFloat(), sampleIdx = i, fromDesk = false))
                }
            }

            var foundR = -1
            for (x in (w - 1) downTo (runLen - 1).coerceAtMost(w - 1)) {
                var pCnt = 0
                for (k in 0 until runLen) if (isPaper[rowOff + x - k]) pCnt++
                if (pCnt >= runLen - 1) {
                    foundR = x + 1
                    break
                }
            }
            if (foundR in (w * 0.52f).toInt()..(w - 3)) {
                rightCands.add(EdgeCandidate(u = y.toFloat(), v = foundR.toFloat(), sampleIdx = i, fromDesk = true))
            }
            if (foundR < 0 || foundR >= w - outerSlipX) {
                val seamStartX = (w - seamBandX).coerceAtLeast(5)
                val seamEndX = minOf(w - 4, if (foundR >= 0) foundR - 4 else w - 4)
                val seamX = scanInwardSeamX(rowOff, fromLeft = false, startX = seamStartX, endX = seamEndX)
                if (seamX in seamStartX..seamEndX) {
                    rightCands.add(EdgeCandidate(u = y.toFloat(), v = seamX.toFloat(), sampleIdx = i, fromDesk = false))
                }
            }
        }

        for (i in 0 until sampleCount) {
            val x = xSample0 + ((xSample1 - xSample0) * i) / (sampleCount - 1)
            var foundT = -1
            for (y in 0..(h - runLen).coerceAtLeast(0)) {
                var pCnt = 0
                for (k in 0 until runLen) if (isPaper[(y + k) * w + x]) pCnt++
                if (pCnt >= runLen - 1) {
                    foundT = y
                    break
                }
            }
            if (foundT in 3..(h * 0.48f).toInt()) {
                topCands.add(EdgeCandidate(u = x.toFloat(), v = foundT.toFloat(), sampleIdx = i, fromDesk = true))
            }
            if (foundT < 0 || foundT <= outerSlipY) {
                val seamStartY = maxOf(3, if (foundT >= 0) foundT + 4 else 3)
                val seamEndY = seamBandY.coerceAtMost(h - 6)
                val seamY = scanInwardSeamY(x, fromTop = true, startY = seamStartY, endY = seamEndY)
                if (seamY >= seamStartY) {
                    topCands.add(EdgeCandidate(u = x.toFloat(), v = seamY.toFloat(), sampleIdx = i, fromDesk = false))
                }
            }

            var foundB = -1
            for (y in (h - 1) downTo (runLen - 1).coerceAtMost(h - 1)) {
                var pCnt = 0
                for (k in 0 until runLen) if (isPaper[(y - k) * w + x]) pCnt++
                if (pCnt >= runLen - 1) {
                    foundB = y + 1
                    break
                }
            }
            if (foundB in (h * 0.52f).toInt()..(h - 3)) {
                botCands.add(EdgeCandidate(u = x.toFloat(), v = foundB.toFloat(), sampleIdx = i, fromDesk = true))
            }
            if (foundB < 0 || foundB >= h - outerSlipY) {
                val seamStartY = (h - seamBandY).coerceAtLeast(5)
                val seamEndY = minOf(h - 4, if (foundB >= 0) foundB - 4 else h - 4)
                val seamY = scanInwardSeamY(x, fromTop = false, startY = seamStartY, endY = seamEndY)
                if (seamY in seamStartY..seamEndY) {
                    botCands.add(EdgeCandidate(u = x.toFloat(), v = seamY.toFloat(), sampleIdx = i, fromDesk = false))
                }
            }
        }

        data class LineFit(val slope: Float, val intercept: Float)

        // Fits dep = slope * indep + intercept using RANSAC over both outer-desk hits and inward shadow seams
        fun fitRobustEdge(
            cands: List<EdgeCandidate>,
            indepIsX: Boolean,
            fallbackIntercept: Float
        ): LineFit {
            if (cands.size < 7) return LineFit(0f, fallbackIntercept)
            val indepMax = if (indepIsX) w.toFloat() else h.toFloat()
            val seenRows = BooleanArray(sampleCount)

            var bestInliers = emptyList<EdgeCandidate>()
            var bestUniqueRows = 0
            var bestDeskRows = 0
            var bestSpan = 0f
            var bestScore = -1f

            val step = if (cands.size > 26) 2 else 1
            for (i in cands.indices step step) {
                val p1 = cands[i]
                for (j in (i + 1) until cands.size step step) {
                    val p2 = cands[j]
                    val du = p2.u - p1.u
                    if (abs(du) < 8f) continue
                    val m = (p2.v - p1.v) / du
                    if (abs(m) > 0.42f) continue
                    val c = p1.v - m * p1.u

                    seenRows.fill(false)
                    var uniqueRows = 0
                    var deskRows = 0
                    var minU = Float.MAX_VALUE
                    var maxU = -Float.MAX_VALUE
                    val inliers = ArrayList<EdgeCandidate>(sampleCount)

                    for (cand in cands) {
                        val tol = if (cand.fromDesk) 3.4f else 2.8f
                        if (abs(cand.v - (m * cand.u + c)) <= tol) {
                            inliers.add(cand)
                            if (cand.fromDesk) deskRows++
                            if (!seenRows[cand.sampleIdx]) {
                                seenRows[cand.sampleIdx] = true
                                uniqueRows++
                            }
                            if (cand.u < minU) minU = cand.u
                            if (cand.u > maxU) maxU = cand.u
                        }
                    }

                    val span = if (uniqueRows >= 2) maxU - minU else 0f
                    // Prefer edges combining actual desk-to-paper transitions + long straight span
                    val score = uniqueRows.toFloat() + (span / indepMax) * 10f + (if (deskRows >= 4) 4f else 0f)
                    if (score > bestScore) {
                        bestScore = score
                        bestInliers = inliers
                        bestUniqueRows = uniqueRows
                        bestDeskRows = deskRows
                        bestSpan = span
                    }
                }
            }

            if (bestUniqueRows < 8) return LineFit(0f, fallbackIntercept)
            val deskCountAll = cands.count { it.fromDesk }
            // When zero desk transitions exist anywhere on this edge, require a full-span seam with <=0.16 slope
            val minRequiredRows = if (bestDeskRows >= 4) {
                maxOf(8, (deskCountAll * 0.42f).toInt().coerceAtMost(14))
            } else {
                (sampleCount * 0.56f).toInt().coerceAtLeast(18)
            }
            val minSpanFrac = if (bestDeskRows >= 4) 0.24f else 0.72f
            if (bestUniqueRows < minRequiredRows || bestSpan < indepMax * minSpanFrac) {
                return LineFit(0f, fallbackIntercept)
            }

            // One candidate per sample row (preferring desk hits when both exist) for unbiased OLS
            val dedup = HashMap<Int, EdgeCandidate>(bestUniqueRows)
            for (cand in bestInliers) {
                val prev = dedup[cand.sampleIdx]
                if (prev == null || (!prev.fromDesk && cand.fromDesk)) {
                    dedup[cand.sampleIdx] = cand
                }
            }

            var sumU = 0.0
            var sumV = 0.0
            for (p in dedup.values) {
                sumU += p.u
                sumV += p.v
            }
            val meanU = sumU / dedup.size
            val meanV = sumV / dedup.size
            var num = 0.0
            var den = 0.0
            for (p in dedup.values) {
                val du = p.u - meanU
                val dv = p.v - meanV
                num += du * dv
                den += du * du
            }
            val m = if (den > 1e-3) (num / den).toFloat() else 0f
            val maxFinalSlope = if (bestDeskRows >= 4) 0.42f else 0.16f
            if (abs(m) > maxFinalSlope) return LineFit(0f, fallbackIntercept)
            val c = (meanV - m * meanU).toFloat()
            return LineFit(m, c)
        }

        val leftLine = fitRobustEdge(leftCands, indepIsX = false, fallbackIntercept = 0f)
        val rightLine = fitRobustEdge(rightCands, indepIsX = false, fallbackIntercept = w.toFloat())
        val topLine = fitRobustEdge(topCands, indepIsX = true, fallbackIntercept = 0f)
        val botLine = fitRobustEdge(botCands, indepIsX = true, fallbackIntercept = h.toFloat())

        // Intersect x = mx*y + cx and y = my*x + cy => x = (mx*cy + cx) / (1 - mx*my)
        fun intersect(vert: LineFit, horiz: LineFit): Pair<Float, Float>? {
            val denom = 1f - vert.slope * horiz.slope
            if (abs(denom) < 0.25f) return null
            val x = (vert.slope * horiz.intercept + vert.intercept) / denom
            val y = horiz.slope * x + horiz.intercept
            return x to y
        }

        val tl = intersect(leftLine, topLine) ?: return null
        val tr = intersect(rightLine, topLine) ?: return null
        val br = intersect(rightLine, botLine) ?: return null
        val bl = intersect(leftLine, botLine) ?: return null

        val marginTolX = w * 0.06f
        val marginTolY = h * 0.06f
        for ((px, py) in listOf(tl, tr, br, bl)) {
            if (px < -marginTolX || px > w + marginTolX || py < -marginTolY || py > h + marginTolY) {
                return null
            }
        }

        val quad = NormalizedCropQuad(
            tlX = (tl.first / w).coerceIn(0f, 1f),
            tlY = (tl.second / h).coerceIn(0f, 1f),
            trX = (tr.first / w).coerceIn(0f, 1f),
            trY = (tr.second / h).coerceIn(0f, 1f),
            brX = (br.first / w).coerceIn(0f, 1f),
            brY = (br.second / h).coerceIn(0f, 1f),
            blX = (bl.first / w).coerceIn(0f, 1f),
            blY = (bl.second / h).coerceIn(0f, 1f)
        )

        if (quad.isFullFrame) return null
        val topW = hypot((quad.trX - quad.tlX).toDouble(), (quad.trY - quad.tlY).toDouble()).toFloat()
        val botW = hypot((quad.brX - quad.blX).toDouble(), (quad.brY - quad.blY).toDouble()).toFloat()
        val leftH = hypot((quad.blX - quad.tlX).toDouble(), (quad.blY - quad.tlY).toDouble()).toFloat()
        val rightH = hypot((quad.brX - quad.trX).toDouble(), (quad.brY - quad.trY).toDouble()).toFloat()
        if (minOf(topW, botW, leftH, rightH) < 0.34f) return null
        if (quad.tlX >= quad.trX - 0.25f || quad.blX >= quad.brX - 0.25f) return null
        if (quad.tlY >= quad.blY - 0.25f || quad.trY >= quad.brY - 0.25f) return null

        val maxInset = maxOf(
            quad.tlX, quad.tlY,
            1f - quad.trX, quad.trY,
            1f - quad.brX, 1f - quad.brY,
            quad.blX, 1f - quad.blY
        )
        if (maxInset < 0.012f) return null
        return quad
    }

    /**
     * Multi-cue (luminance + RGB chroma/tint distance + alpha mask) document boundary detector.
     */
    internal fun detectDocumentCropBoundsFromArgb(
        pixels: IntArray?,
        lum: IntArray,
        w: Int,
        h: Int,
        padFrac: Float = 0.025f,
        minPresence: Float = 0.44f
    ): NormalizedCropBounds? {
        val isPaper = buildPaperMask(pixels, lum, w, h) ?: return null

        // Decoupled iterative axis scanning with 3-tap smoothing & sustained paper-run detection
        val midY0 = (h * 0.24f).toInt().coerceIn(0, h - 1)
        val midY1 = (h * 0.76f).toInt().coerceIn(midY0 + 1, h)
        val (l0, r0) = scanPaperAxisBounds(isRow = false, crossStart = midY0, crossEnd = midY1, axisSize = w, isPaper = isPaper, width = w, minPresence = minPresence)

        val insetX0 = ((r0 - l0) * 0.04f).toInt()
        val scanX0 = (l0 + insetX0).coerceIn(0, w - 1)
        val scanX1 = (r0 + 1 - insetX0).coerceIn((scanX0 + 8).coerceAtMost(w), w)
        val (t1, b1) = scanPaperAxisBounds(isRow = true, crossStart = scanX0, crossEnd = scanX1, axisSize = h, isPaper = isPaper, width = w, minPresence = minPresence)

        val insetY1 = ((b1 - t1) * 0.04f).toInt()
        val scanY0 = (t1 + insetY1).coerceIn(0, h - 1)
        val scanY1 = (b1 + 1 - insetY1).coerceIn((scanY0 + 8).coerceAtMost(h), h)
        val (leftIdx, rightIdx) = scanPaperAxisBounds(isRow = false, crossStart = scanY0, crossEnd = scanY1, axisSize = w, isPaper = isPaper, width = w, minPresence = minPresence)

        val insetX2 = ((rightIdx - leftIdx) * 0.04f).toInt()
        val scanX2 = (leftIdx + insetX2).coerceIn(0, w - 1)
        val scanX3 = (rightIdx + 1 - insetX2).coerceIn((scanX2 + 8).coerceAtMost(w), w)
        val (topIdx, botIdx) = scanPaperAxisBounds(isRow = true, crossStart = scanX2, crossEnd = scanX3, axisSize = h, isPaper = isPaper, width = w, minPresence = minPresence)

        val rawL = leftIdx.toFloat() / w
        val rawT = topIdx.toFloat() / h
        val rawR = (rightIdx + 1).toFloat() / w
        val rawB = (botIdx + 1).toFloat() / h

        val leftFrac = if (rawL <= 0.005f) 0f else (rawL - padFrac).coerceIn(0f, 0.42f)
        val topFrac = if (rawT <= 0.005f) 0f else (rawT - padFrac).coerceIn(0f, 0.42f)
        val rightFrac = if (rawR >= 0.995f) 1f else (rawR + padFrac).coerceIn(0.58f, 1f)
        val bottomFrac = if (rawB >= 0.995f) 1f else (rawB + padFrac).coerceIn(0.58f, 1f)

        val cropW = rightFrac - leftFrac
        val cropH = bottomFrac - topFrac
        if (cropW < 0.36f || cropH < 0.36f) return null
        val minEdgeInset = if (padFrac <= 0.018f) 0.012f else 0.02f
        if (leftFrac < minEdgeInset && topFrac < minEdgeInset && rightFrac > 1f - minEdgeInset && bottomFrac > 1f - minEdgeInset) {
            return null
        }

        return NormalizedCropBounds(
            leftFrac = leftFrac,
            topFrac = topFrac,
            rightFrac = rightFrac,
            bottomFrac = bottomFrac
        )
    }

    private fun scanPaperAxisBounds(
        isRow: Boolean,
        crossStart: Int,
        crossEnd: Int,
        axisSize: Int,
        isPaper: BooleanArray,
        width: Int,
        minPresence: Float = 0.44f
    ): Pair<Int, Int> {
        val span = (crossEnd - crossStart).coerceAtLeast(1).toFloat()
        val raw = FloatArray(axisSize)
        if (isRow) {
            for (y in 0 until axisSize) {
                val rowOff = y * width
                var cnt = 0
                for (x in crossStart until crossEnd) {
                    if (isPaper[rowOff + x]) cnt++
                }
                raw[y] = cnt / span
            }
        } else {
            for (x in 0 until axisSize) {
                var cnt = 0
                for (y in crossStart until crossEnd) {
                    if (isPaper[y * width + x]) cnt++
                }
                raw[x] = cnt / span
            }
        }

        val smoothed = FloatArray(axisSize) { idx ->
            var sum = raw[idx]
            var n = 1
            if (idx > 0) {
                sum += raw[idx - 1]
                n++
            }
            if (idx + 1 < axisSize) {
                sum += raw[idx + 1]
                n++
            }
            sum / n
        }

        val runNeeded = (axisSize / 42).coerceIn(4, 10)
        val maxStart = (axisSize * 0.45f).toInt().coerceAtLeast(0)
        val minEnd = (axisSize * 0.55f).toInt().coerceAtMost(axisSize - 1)

        var startIdx = 0
        var foundStart = false
        for (i in 0..maxStart) {
            var ok = true
            val limit = (i + runNeeded).coerceAtMost(axisSize)
            for (k in i until limit) {
                if (smoothed[k] < minPresence) {
                    ok = false
                    break
                }
            }
            if (ok) {
                startIdx = i
                foundStart = true
                break
            }
        }
        if (!foundStart) {
            while (startIdx < maxStart && smoothed[startIdx] < minPresence) startIdx++
        }

        var endIdx = axisSize - 1
        var foundEnd = false
        for (i in (axisSize - 1) downTo minEnd) {
            var ok = true
            val limit = (i - runNeeded + 1).coerceAtLeast(0)
            for (k in i downTo limit) {
                if (smoothed[k] < minPresence) {
                    ok = false
                    break
                }
            }
            if (ok) {
                endIdx = i
                foundEnd = true
                break
            }
        }
        if (!foundEnd) {
            while (endIdx > minEnd && smoothed[endIdx] < minPresence) endIdx--
        }

        return startIdx to endIdx
    }

    fun scaleDownIfNeeded(src: Bitmap, maxLongestSide: Int): Bitmap {
        if (src.isRecycled || src.width <= 0 || src.height <= 0 || maxLongestSide <= 0) return src
        val longest = maxOf(src.width, src.height)
        if (longest <= maxLongestSide) return src
        val ratio = maxLongestSide.toFloat() / longest
        val newW = (src.width * ratio).toInt().coerceAtLeast(1)
        val newH = (src.height * ratio).toInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(src, newW, newH, true) }.getOrElse { src }
    }

    /**
     * সত্যিকারের ডকুমেন্ট স্ক্যানার (CamScanner-স্টাইল) অ্যাডাপ্টিভ ফিল্টার:
     * ১. ছবির প্রতিটি অঞ্চলের স্থানীয় কাগজের উজ্জ্বলতা (local background map) পরিমাপ করে
     *    অসম ছায়া, ঘরের হলদে/ধূসর আলো এবং ভাঁজের অন্ধকার দূর করে।
     * ২. কাগজের পটভূমি পরিষ্কার সাদায় (255) তুলে আনে, কিন্তু কলম/পেন্সিলের লেখা ও QR কোড
     *    ভাঙে না — বরং গাঢ় ও তীক্ষ্ণ করে যাতে AI ও মানুষ উভয়েই সহজে পড়তে পারে।
     */
    fun enhanceDocumentBitmap(src: Bitmap, brightTextMode: Boolean = false): Bitmap =
        enhanceDocumentBitmap(
            src = src,
            filterMode = if (brightTextMode) VisionFilterMode.BRIGHT_TEXT else VisionFilterMode.DOCUMENT_CLEAN
        )

    fun enhanceDocumentBitmap(src: Bitmap, filterMode: VisionFilterMode): Bitmap {
        if (filterMode == VisionFilterMode.ORIGINAL) return src
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        val w = src.width
        val h = src.height
        if (w < 8 || h < 8) {
            return runCatching { enhanceSimpleLuminance(src, filterMode == VisionFilterMode.BRIGHT_TEXT) }
                .getOrElse { src }
        }

        return try {
            val pixelCount = w * h
            val pixels = IntArray(pixelCount)
            src.getPixels(pixels, 0, w, 0, 0, w, h)
            when (filterMode) {
                VisionFilterMode.BRIGHT_TEXT -> enhanceBrightTextArgbPixelsInPlace(pixels, w, h)
                VisionFilterMode.MAGIC_COLOR -> enhanceMagicColorArgbPixelsInPlace(pixels, w, h)
                VisionFilterMode.DOCUMENT_CLEAN,
                VisionFilterMode.ORIGINAL -> enhanceDocumentArgbPixelsInPlace(pixels, w, h)
            }

            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        } catch (_: Throwable) {
            src
        }
    }

    internal fun applyCrispUnsharpInPlace(pixels: IntArray, w: Int, h: Int, strength: Float = 0.28f) {
        if (w < 4 || h < 4 || pixels.size < w * h) return
        val lum = IntArray(w * h)
        for (i in 0 until w * h) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            lum[i] = (77 * r + 150 * g + 29 * b) shr 8
        }
        for (y in 1 until h - 1) {
            val row = y * w
            val up = (y - 1) * w
            val dn = (y + 1) * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val cLum = lum[idx]
                val avg = (
                    lum[up + x - 1] + lum[up + x] * 2 + lum[up + x + 1] +
                        lum[row + x - 1] * 2 + cLum * 4 + lum[row + x + 1] * 2 +
                        lum[dn + x - 1] + lum[dn + x] * 2 + lum[dn + x + 1]
                    ) shr 4
                val diff = cLum - avg
                if (abs(diff) < 4) continue
                val delta = (diff * strength).roundToInt()
                val px = pixels[idx]
                val a = px and (0xFF shl 24)
                val r = (((px ushr 16) and 0xFF) + delta).coerceIn(0, 255)
                val g = (((px ushr 8) and 0xFF) + delta).coerceIn(0, 255)
                val b = ((px and 0xFF) + delta).coerceIn(0, 255)
                pixels[idx] = a or (r shl 16) or (g shl 8) or b
            }
        }
    }

    internal fun enhanceDocumentArgbPixelsInPlace(pixels: IntArray, w: Int, h: Int) {
        enhanceAdaptiveArgbPixelsInPlace(
            pixels = pixels,
            w = w,
            h = h,
            blackFloor = 0.38f,
            paperCeiling = 0.78f,
            gamma = 1.92
        )
    }

    internal fun enhanceBrightTextArgbPixelsInPlace(pixels: IntArray, w: Int, h: Int) {
        enhanceAdaptiveArgbPixelsInPlace(
            pixels = pixels,
            w = w,
            h = h,
            blackFloor = 0.43f,
            paperCeiling = 0.79f,
            gamma = 2.05
        )
    }

    internal fun enhanceMagicColorArgbPixelsInPlace(pixels: IntArray, w: Int, h: Int) {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return
        val pixelCount = w * h
        val lum = IntArray(pixelCount)
        val inkVal = IntArray(pixelCount)
        for (i in 0 until pixelCount) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val yLum = (77 * r + 150 * g + 29 * b) shr 8
            val minRgb = minOf(r, g, b)
            lum[i] = yLum
            inkVal[i] = (yLum * 2 + minRgb) / 3
        }

        val blockSize = (minOf(w, h) / 15).coerceIn(28, 112)
        val gridW = ((w + blockSize - 1) / blockSize).coerceAtLeast(1)
        val gridH = ((h + blockSize - 1) / blockSize).coerceAtLeast(1)
        val rawGridR = FloatArray(gridW * gridH)
        val rawGridG = FloatArray(gridW * gridH)
        val rawGridB = FloatArray(gridW * gridH)
        val rawGridL = FloatArray(gridW * gridH)
        val sampleStep = if (blockSize >= 48) 2 else 1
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
                val targetRank = (count * 0.90f).toInt().coerceIn(1, count.coerceAtLeast(1))
                var acc = 0
                var p90 = 220
                for (v in 0..255) {
                    acc += hist[v]
                    if (acc >= targetRank) {
                        p90 = v
                        break
                    }
                }
                val minPaperLum = (p90 - 10).coerceAtLeast(32)
                var sumR = 0L
                var sumG = 0L
                var sumB = 0L
                var paperCnt = 0
                y = y0
                while (y < y1) {
                    val rowOffset = y * w
                    var x = x0
                    while (x < x1) {
                        val idx = rowOffset + x
                        if (lum[idx] >= minPaperLum) {
                            val c = pixels[idx]
                            sumR += (c ushr 16) and 0xFF
                            sumG += (c ushr 8) and 0xFF
                            sumB += c and 0xFF
                            paperCnt++
                        }
                        x += sampleStep
                    }
                    y += sampleStep
                }
                val gi = by * gridW + bx
                rawGridL[gi] = p90.toFloat().coerceAtLeast(48f)
                if (paperCnt > 0) {
                    rawGridR[gi] = (sumR.toFloat() / paperCnt).coerceAtLeast(48f)
                    rawGridG[gi] = (sumG.toFloat() / paperCnt).coerceAtLeast(48f)
                    rawGridB[gi] = (sumB.toFloat() / paperCnt).coerceAtLeast(48f)
                } else {
                    rawGridR[gi] = rawGridL[gi]
                    rawGridG[gi] = rawGridL[gi]
                    rawGridB[gi] = rawGridL[gi]
                }
            }
        }

        val smR = smoothGrid3x3(smoothGrid3x3(rawGridR, gridW, gridH), gridW, gridH)
        val smG = smoothGrid3x3(smoothGrid3x3(rawGridG, gridW, gridH), gridW, gridH)
        val smB = smoothGrid3x3(smoothGrid3x3(rawGridB, gridW, gridH), gridW, gridH)
        val smL = smoothGrid3x3(smoothGrid3x3(rawGridL, gridW, gridH), gridW, gridH)

        val blackFloor = 0.36f
        val paperCeiling = 0.80f
        val span = (paperCeiling - blackFloor).coerceAtLeast(0.1f)
        val halfBlock = blockSize * 0.5f

        for (y in 0 until h) {
            val fy = ((y + 0.5f - halfBlock) / blockSize).coerceIn(0f, (gridH - 1).toFloat())
            val gy0 = fy.toInt().coerceIn(0, gridH - 1)
            val gy1 = (gy0 + 1).coerceAtMost(gridH - 1)
            val ty = fy - gy0
            val rowOffset = y * w
            val rowUp = (y - 1).coerceAtLeast(0) * w
            val rowDn = (y + 1).coerceAtMost(h - 1) * w
            val g0 = gy0 * gridW
            val g1 = gy1 * gridW

            for (x in 0 until w) {
                val fx = ((x + 0.5f - halfBlock) / blockSize).coerceIn(0f, (gridW - 1).toFloat())
                val gx0 = fx.toInt().coerceIn(0, gridW - 1)
                val gx1 = (gx0 + 1).coerceAtMost(gridW - 1)
                val tx = fx - gx0

                fun interp(grid: FloatArray): Float {
                    val t0 = grid[g0 + gx0] + (grid[g0 + gx1] - grid[g0 + gx0]) * tx
                    val t1 = grid[g1 + gx0] + (grid[g1 + gx1] - grid[g1 + gx0]) * tx
                    return (t0 + (t1 - t0) * ty).coerceAtLeast(48f)
                }

                val bgR = interp(smR)
                val bgG = interp(smG)
                val bgB = interp(smB)
                val bgL = interp(smL)

                val idx = rowOffset + x
                val c = pixels[idx]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val chroma = maxC - minC

                val normR = ((r / bgR) * 255f).coerceIn(0f, 255f)
                val normG = ((g / bgG) * 255f).coerceIn(0f, 255f)
                val normB = ((b / bgB) * 255f).coerceIn(0f, 255f)
                val cur = inkVal[idx]
                val ratio = (cur / bgL).coerceIn(0f, 1.2f)

                val isNoiseSpeck = if (chroma < 24 && ratio > 0.42f && ratio < paperCeiling) {
                    val xL = (x - 1).coerceAtLeast(0)
                    val xR = (x + 1).coerceAtMost(w - 1)
                    val darkCut = (bgL * 0.76f).toInt()
                    val coreCut = (bgL * 0.58f).toInt()
                    val n0 = inkVal[rowUp + xL]
                    val n1 = inkVal[rowUp + x]
                    val n2 = inkVal[rowUp + xR]
                    val n3 = inkVal[rowOffset + xL]
                    val n4 = inkVal[rowOffset + xR]
                    val n5 = inkVal[rowDn + xL]
                    val n6 = inkVal[rowDn + x]
                    val n7 = inkVal[rowDn + xR]
                    val darkNeighbors = (if (n0 < darkCut) 1 else 0) +
                        (if (n1 < darkCut) 1 else 0) +
                        (if (n2 < darkCut) 1 else 0) +
                        (if (n3 < darkCut) 1 else 0) +
                        (if (n4 < darkCut) 1 else 0) +
                        (if (n5 < darkCut) 1 else 0) +
                        (if (n6 < darkCut) 1 else 0) +
                        (if (n7 < darkCut) 1 else 0)
                    val min8 = minOf(minOf(n0, n1, n2, n3), minOf(n4, n5, n6, n7))
                    darkNeighbors == 0 || (ratio >= 0.67f && min8 >= coreCut)
                } else false

                if ((ratio >= paperCeiling && chroma < 24) || isNoiseSpeck) {
                    val alpha = c and (0xFF shl 24)
                    pixels[idx] = alpha or 0xFFFFFF
                } else {
                    val t = ((ratio - blackFloor) / span).coerceIn(0f, 1f)
                    val targetLum = (t.toDouble().pow(1.75).toFloat() * 255f).coerceIn(0f, 255f)
                    val curNormLum = ((0.299f * normR + 0.587f * normG + 0.114f * normB)).coerceAtLeast(1f)
                    val gain = (targetLum / curNormLum).coerceIn(0.45f, 1.50f)
                    val satBoost = if (chroma >= 18) 1.16f else 1.0f
                    val baseR = (normR * gain).coerceIn(0f, 255f)
                    val baseG = (normG * gain).coerceIn(0f, 255f)
                    val baseB = (normB * gain).coerceIn(0f, 255f)
                    val avgOut = (baseR + baseG + baseB) / 3f
                    val outR = (avgOut + (baseR - avgOut) * satBoost).roundToInt().coerceIn(0, 255)
                    val outG = (avgOut + (baseG - avgOut) * satBoost).roundToInt().coerceIn(0, 255)
                    val outB = (avgOut + (baseB - avgOut) * satBoost).roundToInt().coerceIn(0, 255)
                    val alpha = c and (0xFF shl 24)
                    pixels[idx] = alpha or (outR shl 16) or (outG shl 8) or outB
                }
            }
        }
    }

    private fun enhanceAdaptiveArgbPixelsInPlace(
        pixels: IntArray,
        w: Int,
        h: Int,
        blackFloor: Float,
        paperCeiling: Float,
        gamma: Double
    ) {
        if (w <= 0 || h <= 0 || pixels.size < w * h) return
        val pixelCount = w * h

        val lum = IntArray(pixelCount)
        val inkVal = IntArray(pixelCount)
        for (i in 0 until pixelCount) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val yLum = (77 * r + 150 * g + 29 * b) shr 8
            val minRgb = minOf(r, g, b)
            lum[i] = yLum
            // Preserve neutral grayscale ink while keeping blue ballpoint digits high-contrast
            inkVal[i] = (yLum * 2 + minRgb) / 3
        }

        // Smooth paper illumination map (larger blocks ignore local cells/stamps, track only lighting & shadows)
        val blockSize = (minOf(w, h) / 15).coerceIn(28, 112)
        val gridW = ((w + blockSize - 1) / blockSize).coerceAtLeast(1)
        val gridH = ((h + blockSize - 1) / blockSize).coerceAtLeast(1)
        val rawGrid = FloatArray(gridW * gridH)
        val sampleStep = if (blockSize >= 48) 2 else 1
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
                // 90th percentile tracks clean paper brightness without dipping on dark table borders/seals
                val targetRank = (count * 0.90f).toInt().coerceIn(1, count.coerceAtLeast(1))
                var acc = 0
                var p90 = 220
                for (v in 0..255) {
                    acc += hist[v]
                    if (acc >= targetRank) {
                        p90 = v
                        break
                    }
                }
                rawGrid[by * gridW + bx] = p90.toFloat().coerceAtLeast(48f)
            }
        }

        // Two-pass 3x3 smoothing so lighting transitions stay seamless without grid seams
        var smoothed = smoothGrid3x3(rawGrid, gridW, gridH)
        smoothed = smoothGrid3x3(smoothed, gridW, gridH)

        // Precompute clean contrast LUT without bloating/erosion distortion
        val toneLut = IntArray(256)
        val span = (paperCeiling - blackFloor).coerceAtLeast(0.1f)
        for (i in 0..255) {
            val ratio = i / 255f
            val outVal = when {
                ratio >= paperCeiling -> 255
                ratio <= blackFloor -> 0
                else -> {
                    val t = ((ratio - blackFloor) / span).coerceIn(0f, 1f)
                    val curved = t.toDouble().pow(gamma).toFloat()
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
            val rowUp = (y - 1).coerceAtLeast(0) * w
            val rowDn = (y + 1).coerceAtMost(h - 1) * w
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
                val cur = inkVal[idx]
                val ratio = cur / localBg

                val v = if (ratio >= paperCeiling) {
                    255
                } else if (ratio > 0.42f) {
                    // Suppress isolated 1px sensor grain & stray paper creases that have no ink stroke nearby
                    val xL = (x - 1).coerceAtLeast(0)
                    val xR = (x + 1).coerceAtMost(w - 1)
                    val darkCut = (localBg * 0.76f).toInt()
                    val coreCut = (localBg * 0.58f).toInt()
                    val n0 = inkVal[rowUp + xL]
                    val n1 = inkVal[rowUp + x]
                    val n2 = inkVal[rowUp + xR]
                    val n3 = inkVal[rowOffset + xL]
                    val n4 = inkVal[rowOffset + xR]
                    val n5 = inkVal[rowDn + xL]
                    val n6 = inkVal[rowDn + x]
                    val n7 = inkVal[rowDn + xR]
                    val darkNeighbors = (if (n0 < darkCut) 1 else 0) +
                        (if (n1 < darkCut) 1 else 0) +
                        (if (n2 < darkCut) 1 else 0) +
                        (if (n3 < darkCut) 1 else 0) +
                        (if (n4 < darkCut) 1 else 0) +
                        (if (n5 < darkCut) 1 else 0) +
                        (if (n6 < darkCut) 1 else 0) +
                        (if (n7 < darkCut) 1 else 0)
                    val min8 = minOf(minOf(n0, n1, n2, n3), minOf(n4, n5, n6, n7))
                    if (darkNeighbors == 0 || (ratio >= 0.67f && min8 >= coreCut)) {
                        255
                    } else {
                        toneLut[(ratio * 255f).toInt().coerceIn(0, 255)]
                    }
                } else {
                    toneLut[(ratio * 255f).toInt().coerceIn(0, 255)]
                }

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

    private fun enhanceSimpleLuminance(src: Bitmap, brightTextMode: Boolean = false): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
        val contrast = if (brightTextMode) 1.42f else 1.25f
        val translate = if (brightTextMode) -8f else -14f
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
    ): Bitmap = buildFilteredBitmap(
        src = src,
        filterMode = VisionFilterMode.fromBoolean(documentEnhance),
        maxLongestSide = maxLongestSide
    )

    fun buildFilteredBitmap(
        src: Bitmap,
        filterMode: VisionFilterMode,
        maxLongestSide: Int = TARGET_MAX_LONGEST_PX
    ): Bitmap {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return src
        val scaled = scaleDownIfNeeded(src, maxLongestSide)
        if (filterMode == VisionFilterMode.ORIGINAL) return scaled
        val enhanced = enhanceDocumentBitmap(
            src = scaled,
            filterMode = filterMode
        )
        if (scaled !== src && scaled !== enhanced && !scaled.isRecycled) {
            scaled.recycle()
        }
        return enhanced
    }

    fun computeStatsOnly(src: Bitmap, documentEnhance: Boolean): PreparedImageStats {
        return computeStatsOnly(src, VisionFilterMode.fromBoolean(documentEnhance))
    }

    fun computeStatsOnly(src: Bitmap, filterMode: VisionFilterMode): PreparedImageStats {
        val prepared = prepareInternal(src, filterMode, encodeBase64 = false)
        return PreparedImageStats(
            width = prepared.width,
            height = prepared.height,
            byteSize = prepared.byteSize,
            qualityUsed = prepared.qualityUsed,
            documentEnhanced = prepared.documentEnhanced,
            filterMode = prepared.filterMode
        )
    }

    fun prepareForVisionUpload(src: Bitmap, documentEnhance: Boolean): PreparedVisionImage {
        return prepareForVisionUpload(src, VisionFilterMode.fromBoolean(documentEnhance))
    }

    fun prepareForVisionUpload(src: Bitmap, filterMode: VisionFilterMode): PreparedVisionImage {
        return prepareInternal(src, filterMode, encodeBase64 = true)
    }

    /**
     * টেমপ্লেট মেকার ও লেআউট স্ক্যানের জন্য উচ্চ-রেজোলিউশন, রঙ-সুরক্ষিত (color-preserving) ছবি তৈরি করে।
     * এতে হালকা শেড করা টেবিল হেডার, রঙিন লোগো, ডটেড লাইন এবং সূক্ষ্ম বাংলা যুক্তাক্ষর অক্ষত থাকে।
     */
    fun prepareForTemplateVisionUpload(src: Bitmap, enhanceColor: Boolean): PreparedVisionImage {
        val filterMode = if (enhanceColor) VisionFilterMode.MAGIC_COLOR else VisionFilterMode.ORIGINAL
        if (src.isRecycled || src.width <= 0 || src.height <= 0) {
            return PreparedVisionImage(
                base64 = "",
                byteSize = 0,
                sha256Hex = "",
                width = 0,
                height = 0,
                qualityUsed = 0,
                documentEnhanced = enhanceColor,
                filterMode = filterMode
            )
        }
        val maxLongest = 2048
        val fallbackLongest = 1600
        val softMaxBytes = 750_000
        val hardMaxBytes = 1_100_000

        var working = scaleDownIfNeeded(src, maxLongest)
        if (enhanceColor) {
            val filtered = enhanceDocumentBitmap(working, VisionFilterMode.MAGIC_COLOR)
            if (working !== src && working !== filtered && !working.isRecycled) {
                working.recycle()
            }
            working = filtered
        }

        var usedQuality = 86
        var jpegBytes = compressJpeg(working, usedQuality)
        if (jpegBytes.size > softMaxBytes) {
            usedQuality = 78
            jpegBytes = compressJpeg(working, usedQuality)
        }
        if (jpegBytes.size > hardMaxBytes) {
            val rescaled = scaleDownIfNeeded(working, fallbackLongest)
            if (working !== src && working !== rescaled && !working.isRecycled) {
                working.recycle()
            }
            working = rescaled
            usedQuality = 78
            jpegBytes = compressJpeg(working, usedQuality)
            if (jpegBytes.size > hardMaxBytes) {
                usedQuality = 72
                jpegBytes = compressJpeg(working, usedQuality)
            }
        }

        val shaHex = MessageDigest.getInstance("SHA-256").digest(jpegBytes).joinToString("") { "%02x".format(it) }
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val finalW = working.width
        val finalH = working.height
        if (working !== src && !working.isRecycled) {
            working.recycle()
        }
        return PreparedVisionImage(
            base64 = b64,
            byteSize = jpegBytes.size,
            sha256Hex = shaHex,
            width = finalW,
            height = finalH,
            qualityUsed = usedQuality,
            documentEnhanced = enhanceColor,
            filterMode = filterMode
        )
    }

    private fun prepareInternal(
        src: Bitmap,
        filterMode: VisionFilterMode,
        encodeBase64: Boolean
    ): PreparedVisionImage {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) {
            return PreparedVisionImage(
                base64 = "",
                byteSize = 0,
                sha256Hex = "",
                width = 0,
                height = 0,
                qualityUsed = 0,
                documentEnhanced = filterMode.isEnhanced,
                filterMode = filterMode
            )
        }
        var working = scaleDownIfNeeded(src, UPLOAD_MAX_LONGEST_PX)
        if (filterMode != VisionFilterMode.ORIGINAL) {
            val filtered = enhanceDocumentBitmap(
                src = working,
                filterMode = filterMode
            )
            if (working !== src && working !== filtered && !working.isRecycled) {
                working.recycle()
            }
            working = filtered
        }

        var usedQuality = 78
        var jpegBytes = compressJpeg(working, usedQuality)

        if (jpegBytes.size > UPLOAD_SOFT_MAX_BYTES) {
            usedQuality = 72
            jpegBytes = compressJpeg(working, usedQuality)
        }
        if (jpegBytes.size > UPLOAD_HARD_MAX_BYTES) {
            usedQuality = 66
            jpegBytes = compressJpeg(working, usedQuality)
        }
        if (jpegBytes.size > UPLOAD_RESCALE_TRIGGER_BYTES) {
            val rescaled = scaleDownIfNeeded(working, UPLOAD_FALLBACK_MAX_LONGEST_PX)
            if (working !== src && working !== rescaled && !working.isRecycled) {
                working.recycle()
            }
            working = rescaled
            usedQuality = 74
            jpegBytes = compressJpeg(working, usedQuality)
            if (jpegBytes.size > UPLOAD_HARD_MAX_BYTES) {
                usedQuality = 66
                jpegBytes = compressJpeg(working, usedQuality)
            }
        }

        val shaHex = if (encodeBase64) {
            MessageDigest.getInstance("SHA-256").digest(jpegBytes).joinToString("") { "%02x".format(it) }
        } else {
            ""
        }
        val b64 = if (encodeBase64) Base64.encodeToString(jpegBytes, Base64.NO_WRAP) else ""

        if (working !== src && !working.isRecycled) {
            // Do not keep stray intermediate bitmap alive
            // (width/height read safely before recycle)
            val finalW = working.width
            val finalH = working.height
            working.recycle()
            return PreparedVisionImage(
                base64 = b64,
                byteSize = jpegBytes.size,
                sha256Hex = shaHex,
                width = finalW,
                height = finalH,
                qualityUsed = usedQuality,
                documentEnhanced = filterMode.isEnhanced,
                filterMode = filterMode
            )
        }

        return PreparedVisionImage(
            base64 = b64,
            byteSize = jpegBytes.size,
            sha256Hex = shaHex,
            width = working.width,
            height = working.height,
            qualityUsed = usedQuality,
            documentEnhanced = filterMode.isEnhanced,
            filterMode = filterMode
        )
    }

    private fun compressJpeg(bmp: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }
}

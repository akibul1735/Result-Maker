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
    DOCUMENT_CLEAN("clean", "স্ক্যানার ক্লিন"),
    BRIGHT_TEXT("bright", "উজ্জ্বল লেখা");

    val isEnhanced: Boolean
        get() = this != ORIGINAL

    companion object {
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
    private const val FALLBACK_MAX_LONGEST_PX = 1600
    private const val SOFT_MAX_BYTES = 560_000
    private const val HARD_MAX_BYTES = 780_000
    private const val RESCALE_TRIGGER_BYTES = 920_000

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

    fun rotateFineAngle(src: Bitmap, angleDegrees: Float): Bitmap {
        val clamped = angleDegrees.coerceIn(-25f, 25f)
        if (abs(clamped) < 0.25f) return src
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
        return out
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
        val l = leftFrac.coerceIn(0f, 0.9f)
        val t = topFrac.coerceIn(0f, 0.9f)
        val r = rightFrac.coerceIn(l + 0.08f, 1f)
        val b = bottomFrac.coerceIn(t + 0.08f, 1f)
        if (l <= 0.002f && t <= 0.002f && r >= 0.998f && b >= 0.998f) return src

        val x = (l * src.width).toInt().coerceIn(0, (src.width - 32).coerceAtLeast(0))
        val y = (t * src.height).toInt().coerceIn(0, (src.height - 32).coerceAtLeast(0))
        val w = ((r - l) * src.width).toInt().coerceIn(32.coerceAtMost(src.width - x), src.width - x)
        val h = ((b - t) * src.height).toInt().coerceIn(32.coerceAtMost(src.height - y), src.height - y)
        return Bitmap.createBitmap(src, x, y, w, h)
    }

    fun transformBitmap(
        src: Bitmap,
        rotate90Steps: Int = 0,
        straightenDegrees: Float = 0f,
        cropBounds: NormalizedCropBounds = NormalizedCropBounds()
    ): Bitmap {
        var current = src
        val normSteps = ((rotate90Steps % 4) + 4) % 4
        if (normSteps > 0) {
            val matrix = Matrix().apply { postRotate(normSteps * 90f) }
            current = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
        }
        if (abs(straightenDegrees) >= 0.25f) {
            val straightened = rotateFineAngle(current, straightenDegrees)
            if (current !== src && current !== straightened && !current.isRecycled) {
                current.recycle()
            }
            current = straightened
        }
        if (!cropBounds.isFullFrame) {
            val cropped = cropNormalized(
                current,
                cropBounds.leftFrac,
                cropBounds.topFrac,
                cropBounds.rightFrac,
                cropBounds.bottomFrac
            )
            if (current !== src && current !== cropped && !current.isRecycled) {
                current.recycle()
            }
            current = cropped
        }
        return current
    }

    /**
     * ক্যামেরা বা গ্যালারি থেকে পাওয়া মূল ছবির উপর আগে নিরাপদ মার্জিন অটো-ক্রপ, তারপর স্বয়ংক্রিয় সোজা (deskew),
     * এবং শেষে ঘোরানোর ফলে তৈরি ফাঁকা কোণ ও অবশিষ্ট টেবিল/মার্জিন পরিষ্কার ক্রপ প্রয়োগ করে।
     * - ফিল্টার চালানোর আগেই ডকুমেন্টকে পরিপাটি আয়তাকারে আনা হয়।
     * - মূল ব্যাকআপ অক্ষত রেখে কেবল প্রসেস করা মাস্টার কপি তৈরি করতে ব্যবহৃত হয়।
     */
    fun autoStraightenAndCrop(src: Bitmap): AutoPreparedMasterResult {
        if (src.width < 64 || src.height < 64) {
            return AutoPreparedMasterResult(src, 0f, false)
        }

        // Pass 1: Coarse outer-border trim on ARGB proxy (generous 3.2% padding for tilted corners)
        val proxy1 = scaleDownIfNeeded(src, 360)
        val (px1, lum1, pw1, ph1) = extractArgbAndLumProxy(proxy1)
        if (proxy1 !== src && !proxy1.isRecycled) proxy1.recycle()

        val coarseBounds = detectDocumentCropBoundsFromArgb(px1, lum1, pw1, ph1, padFrac = 0.032f)
        var working = src
        var didCrop = false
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

        // Pass 2: Deskew strictly on the isolated paper region using 360px proxy at 1px step
        val proxySkew = scaleDownIfNeeded(working, 360)
        val (_, lumSkew, pwS, phS) = extractArgbAndLumProxy(proxySkew)
        if (proxySkew !== working && !proxySkew.isRecycled) proxySkew.recycle()

        val detectedSkew = estimateDocumentSkewDegrees(lumSkew, pwS, phS)
        var appliedSkew = 0f
        if (abs(detectedSkew) >= 0.6f) {
            val rotatedExpanded = rotateFineAngleTransparentExpand(working, detectedSkew)
            if (rotatedExpanded !== working) {
                if (working !== src && !working.isRecycled) working.recycle()
                working = rotatedExpanded
                appliedSkew = detectedSkew
            }
        }

        // Pass 3: Tight final border cleanup (removes rotation wedges + diagonal/stacked background slivers)
        val proxy2 = scaleDownIfNeeded(working, 360)
        val (px2, lum2, pw2, ph2) = extractArgbAndLumProxy(proxy2)
        if (proxy2 !== working && !proxy2.isRecycled) proxy2.recycle()

        val tightPad = 0.004f
        val tightBounds = detectDocumentCropBoundsFromArgb(
            pixels = px2,
            lum = lum2,
            w = pw2,
            h = ph2,
            padFrac = tightPad,
            minPresence = 0.60f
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

        if (abs(appliedSkew) >= 0.6f) {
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

        return AutoPreparedMasterResult(
            bitmap = working,
            straightenDegreesApplied = appliedSkew,
            autoCropped = didCrop
        )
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
     * Pure-Kotlin projection-variance deskew detector.
     * Estimates fine rotation correction [-15°..+15°] using horizontal-dominant weighted edges
     * and linear sub-bin splatting so printed marksheet rules and text baselines align cleanly.
     */
    internal fun estimateDocumentSkewDegrees(
        lum: IntArray,
        w: Int,
        h: Int
    ): Float {
        if (w < 48 || h < 48 || lum.size < w * h) return 0f

        val xStart = (w * 0.08f).toInt().coerceAtLeast(2)
        val xEnd = (w * 0.92f).toInt().coerceAtMost(w - 2)
        val yStart = (h * 0.08f).toInt().coerceAtLeast(2)
        val yEnd = (h * 0.92f).toInt().coerceAtMost(h - 2)
        if (xEnd - xStart < 24 || yEnd - yStart < 24) return 0f

        // Collect predominantly horizontal edges using 1px adjacent diffs (never cancels 1px lines)
        val edgeXs = ArrayList<Float>(6144)
        val edgeYs = ArrayList<Float>(6144)
        val edgeWs = ArrayList<Float>(6144)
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
                if (dy >= 10) {
                    val dx = maxOf(
                        abs(midLum - lum[rowMid + x - 1]),
                        abs(lum[rowMid + x + 1] - midLum)
                    )
                    if (dy > dx * 1.15f) {
                        edgeXs.add(x - cx)
                        edgeYs.add(y - cy)
                        edgeWs.add(dy.coerceAtMost(96).toFloat())
                    }
                }
            }
        }

        if (edgeXs.size < 40) return 0f

        val diag = ceil(hypot(w.toDouble(), h.toDouble())).toInt()
        val projLen = (diag + 16).coerceAtLeast(32)
        val halfProj = projLen / 2f
        val hist = FloatArray(projLen)

        fun scoreAngle(deg: Float): Double {
            hist.fill(0f)
            val rad = deg * (PI / 180.0)
            val sinA = sin(rad).toFloat()
            val cosA = cos(rad).toFloat()
            for (i in edgeXs.indices) {
                val rawPy = edgeXs[i] * sinA + edgeYs[i] * cosA + halfProj
                val bin0 = floor(rawPy.toDouble()).toInt()
                val frac = rawPy - bin0
                if (bin0 >= 0 && bin0 + 1 < projLen) {
                    val weight = edgeWs[i]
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

        val zeroScore = scoreAngle(0f).coerceAtLeast(1.0)
        var bestAngle = 0f
        var bestScore = zeroScore

        var deg = -15.0f
        while (deg <= 15.01f) {
            if (abs(deg) >= 0.4f) {
                val s = scoreAngle(deg)
                if (s > bestScore) {
                    bestScore = s
                    bestAngle = deg
                }
            }
            deg += 0.5f
        }

        // Fine 0.1-degree refinement around coarse peak
        val fineCenter = bestAngle
        for (delta in listOf(-0.35f, -0.2f, -0.1f, 0.1f, 0.2f, 0.35f)) {
            val cand = (fineCenter + delta).coerceIn(-15.0f, 15.0f)
            val s = scoreAngle(cand)
            if (s > bestScore) {
                bestScore = s
                bestAngle = cand
            }
        }

        if (abs(bestAngle) < 0.6f) return 0f
        if (bestScore < zeroScore * 1.015) return 0f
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

    /**
     * Multi-cue (luminance + RGB chroma distance + alpha mask) document boundary detector.
     * Samples neutral paper prototype from the interior center box so even narrow (4%+) desk edges,
     * warm wooden tables, colored cloths, or transparent rotated wedges are cleanly cropped out
     * without chopping shadowed edges of actual paper.
     */
    internal fun detectDocumentCropBoundsFromArgb(
        pixels: IntArray?,
        lum: IntArray,
        w: Int,
        h: Int,
        padFrac: Float = 0.025f,
        minPresence: Float = 0.44f
    ): NormalizedCropBounds? {
        if (w < 32 || h < 32 || lum.size < w * h) return null
        val useArgb = pixels != null && pixels.size >= w * h

        // 1. Estimate paper brightness & neutral color tint from center interior box (0.28..0.72)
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

        // 2. Classify each pixel as consistent with paper vs foreign background/desk/transparent wedge
        val lumThreshold = (paperLum * 0.62f).toInt().coerceIn(72, 150)
        val isPaper = BooleanArray(w * h)
        if (useArgb) {
            val pxArr = pixels!!
            val chromaCutoff = paperChroma + 22
            for (i in 0 until w * h) {
                val c = pxArr[i]
                if (((c ushr 24) and 0xFF) < 200) continue
                if (lum[i] < lumThreshold) continue
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val chroma = maxOf(r, g, b) - minOf(r, g, b)
                if (chroma >= chromaCutoff) {
                    val colorDist = (abs(r - paperR) + abs(g - paperG) + abs(b - paperB)) / 3
                    if (colorDist >= 32) continue
                }
                isPaper[i] = true
            }
        } else {
            for (i in 0 until w * h) {
                if (lum[i] >= lumThreshold) isPaper[i] = true
            }
        }

        // 3. Decoupled iterative axis scanning with 3-tap smoothing & sustained paper-run detection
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
        if (leftFrac < 0.02f && topFrac < 0.02f && rightFrac > 0.98f && bottomFrac > 0.98f) {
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
    fun enhanceDocumentBitmap(src: Bitmap, brightTextMode: Boolean = false): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        if (w < 8 || h < 8) {
            return enhanceSimpleLuminance(src, brightTextMode)
        }

        val pixelCount = w * h
        val pixels = IntArray(pixelCount)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        if (brightTextMode) {
            enhanceBrightTextArgbPixelsInPlace(pixels, w, h)
        } else {
            enhanceDocumentArgbPixelsInPlace(pixels, w, h)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    internal fun enhanceDocumentArgbPixelsInPlace(pixels: IntArray, w: Int, h: Int) {
        enhanceAdaptiveArgbPixelsInPlace(
            pixels = pixels,
            w = w,
            h = h,
            blackFloor = 0.34f,
            paperCeiling = 0.92f,
            gamma = 2.05
        )
    }

    internal fun enhanceBrightTextArgbPixelsInPlace(pixels: IntArray, w: Int, h: Int) {
        enhanceAdaptiveArgbPixelsInPlace(
            pixels = pixels,
            w = w,
            h = h,
            blackFloor = 0.42f,
            paperCeiling = 0.90f,
            gamma = 2.55
        )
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
            // Preserve gray/neutral ink while darkening blue/colored ballpoint ink cleanly
            inkVal[i] = (yLum * 2 + minRgb) / 3
        }

        // Coarse grid (~48..72px blocks) to estimate local paper brightness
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
                // Edge-aware crispness boost: restores blurred 1-2px pen strokes & small Bangla glyphs
                val xL = (x - 1).coerceAtLeast(0)
                val xR = (x + 1).coerceAtMost(w - 1)
                val avg4 = (inkVal[rowUp + x] + inkVal[rowDn + x] + inkVal[rowOffset + xL] + inkVal[rowOffset + xR]) shr 2
                val edgeDiff = cur - avg4
                val crispVal = if (abs(edgeDiff) >= 8) {
                    (cur + ((edgeDiff * 45) / 100)).coerceIn(0, 255)
                } else {
                    cur
                }

                val ratioIdx = ((crispVal / localBg) * 255f).toInt().coerceIn(0, 255)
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
        val scaled = scaleDownIfNeeded(src, maxLongestSide)
        if (filterMode == VisionFilterMode.ORIGINAL) return scaled
        val enhanced = enhanceDocumentBitmap(
            src = scaled,
            brightTextMode = filterMode == VisionFilterMode.BRIGHT_TEXT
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

    private fun prepareInternal(
        src: Bitmap,
        filterMode: VisionFilterMode,
        encodeBase64: Boolean
    ): PreparedVisionImage {
        var working = scaleDownIfNeeded(src, TARGET_MAX_LONGEST_PX)
        if (filterMode != VisionFilterMode.ORIGINAL) {
            val filtered = enhanceDocumentBitmap(
                src = working,
                brightTextMode = filterMode == VisionFilterMode.BRIGHT_TEXT
            )
            if (working !== src && working !== filtered && !working.isRecycled) {
                working.recycle()
            }
            working = filtered
        }

        var usedQuality = 90
        var jpegBytes = compressJpeg(working, usedQuality)

        if (jpegBytes.size > SOFT_MAX_BYTES) {
            usedQuality = 86
            jpegBytes = compressJpeg(working, usedQuality)
        }
        if (jpegBytes.size > HARD_MAX_BYTES) {
            usedQuality = 82
            jpegBytes = compressJpeg(working, usedQuality)
        }
        if (jpegBytes.size > RESCALE_TRIGGER_BYTES) {
            val rescaled = scaleDownIfNeeded(working, FALLBACK_MAX_LONGEST_PX)
            if (working !== src && working !== rescaled && !working.isRecycled) {
                working.recycle()
            }
            working = rescaled
            usedQuality = 85
            jpegBytes = compressJpeg(working, usedQuality)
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

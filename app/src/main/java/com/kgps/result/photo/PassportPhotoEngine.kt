package com.kgps.result.photo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PassportBgColor(
    val labelBn: String,
    val colorInt: Int?,
    val isOriginal: Boolean = false
) {
    OFF_WHITE("অফ হোয়াইট", 0xFFF7F5F0.toInt()),
    WHITE("সাদা", 0xFFFFFFFF.toInt()),
    LIGHT_BLUE("হালকা নীল", 0xFFD9ECFF.toInt()),
    SKY_BLUE("নীল", 0xFF3E8ED0.toInt()),
    LIGHT_GRAY("ধূসর", 0xFFECEFF1.toInt()),
    ORIGINAL("আসল", null, isOriginal = true)
}

data class PassportEditSettings(
    val autoCrop: Boolean = true,
    val autoStraighten: Boolean = true,
    val removeBg: Boolean = true,
    val bgColor: PassportBgColor = PassportBgColor.OFF_WHITE,
    val manualRotate90Steps: Int = 0,
    val fineStraightenDeg: Float = 0f,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val featherAmount: Float = 0.55f,
    val brightness: Float = 0f
)

data class PassportFaceInfo(
    val bounds: RectF,
    val detectedRollDeg: Float,
    val eyeCenterX: Float,
    val eyeCenterY: Float
)

data class PassportPreparedSource(
    val rawBitmap: Bitmap,
    val face: PassportFaceInfo?,
    val personMask: FloatArray?,
    val maskWidth: Int,
    val maskHeight: Int
)

object PassportPhotoEngine {
    const val PASSPORT_ASPECT = 35f / 45f // width / height (7:9)
    const val DEFAULT_OUTPUT_W = 420
    const val DEFAULT_OUTPUT_H = 540
    private const val MAX_WORK_SIDE = 1024

    private suspend fun <T> Task<T>.awaitResult(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
        addOnFailureListener { if (cont.isActive) cont.resume(null) }
        addOnCanceledListener { if (cont.isActive) cont.resume(null) }
    }

    suspend fun analyzeForPassport(src: Bitmap): PassportPreparedSource = withContext(Dispatchers.Default) {
        val work = downscaleIfNeeded(src, MAX_WORK_SIDE)
        val inputImage = InputImage.fromBitmap(work, 0)

        val face = detectPrimaryFace(inputImage)
        val (maskArr, maskW, maskH) = segmentPerson(inputImage)

        PassportPreparedSource(
            rawBitmap = work,
            face = face,
            personMask = maskArr,
            maskWidth = maskW,
            maskHeight = maskH
        )
    }

    private suspend fun detectPrimaryFace(image: InputImage): PassportFaceInfo? {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.12f)
            .build()
        val detector = FaceDetection.getClient(options)
        return try {
            val faces = detector.process(image).awaitResult().orEmpty()
            val primary = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return null
            val b = RectF(primary.boundingBox)
            val leftEye = primary.getLandmark(FaceLandmark.LEFT_EYE)?.position
            val rightEye = primary.getLandmark(FaceLandmark.RIGHT_EYE)?.position

            val rollDeg = if (leftEye != null && rightEye != null) {
                val (p1, p2) = if (leftEye.x <= rightEye.x) leftEye to rightEye else rightEye to leftEye
                val dx = (p2.x - p1.x).toDouble()
                val dy = (p2.y - p1.y).toDouble()
                if (abs(dx) > 1.0) Math.toDegrees(atan2(dy, dx)).toFloat().coerceIn(-25f, 25f) else 0f
            } else {
                (-primary.headEulerAngleZ).coerceIn(-25f, 25f)
            }

            val eyeCx = if (leftEye != null && rightEye != null) (leftEye.x + rightEye.x) * 0.5f else b.centerX()
            val eyeCy = if (leftEye != null && rightEye != null) (leftEye.y + rightEye.y) * 0.5f else b.top + b.height() * 0.4f

            PassportFaceInfo(
                bounds = b,
                detectedRollDeg = rollDeg,
                eyeCenterX = eyeCx,
                eyeCenterY = eyeCy
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { detector.close() }
        }
    }

    private suspend fun segmentPerson(image: InputImage): Triple<FloatArray?, Int, Int> {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        val segmenter = Segmentation.getClient(options)
        return try {
            val mask = segmenter.process(image).awaitResult() ?: return Triple(null, 0, 0)
            val w = mask.width
            val h = mask.height
            if (w <= 0 || h <= 0) return Triple(null, 0, 0)
            val buf = mask.buffer.duplicate().order(ByteOrder.nativeOrder())
            buf.rewind()
            val count = w * h
            val floats = FloatArray(count)
            val fb = buf.asFloatBuffer()
            if (fb.remaining() >= count) {
                fb.get(floats, 0, count)
            } else {
                return Triple(null, 0, 0)
            }
            Triple(floats, w, h)
        } catch (_: Throwable) {
            Triple(null, 0, 0)
        } finally {
            runCatching { segmenter.close() }
        }
    }

    fun renderPassportBitmap(
        source: PassportPreparedSource,
        settings: PassportEditSettings,
        outputWidth: Int = DEFAULT_OUTPUT_W,
        outputHeight: Int = DEFAULT_OUTPUT_H
    ): Bitmap {
        val raw = source.rawBitmap
        val applyBgRemove = settings.removeBg &&
            !settings.bgColor.isOriginal &&
            settings.bgColor.colorInt != null &&
            source.personMask != null &&
            source.maskWidth > 0 &&
            source.maskHeight > 0

        val baseBitmap = if (applyBgRemove) {
            compositeBackground(
                src = raw,
                mask = source.personMask!!,
                maskW = source.maskWidth,
                maskH = source.maskHeight,
                bgColor = settings.bgColor.colorInt!!,
                featherAmount = settings.featherAmount
            )
        } else {
            raw
        }

        val autoRotDeg = if (settings.autoStraighten && source.face != null) {
            -source.face.detectedRollDeg
        } else {
            0f
        }
        val totalRotDeg = ((settings.manualRotate90Steps % 4) * 90f) + autoRotDeg + settings.fineStraightenDeg

        val srcW = baseBitmap.width.toFloat()
        val srcH = baseBitmap.height.toFloat()
        val pivotX = source.face?.eyeCenterX ?: (srcW * 0.5f)
        val pivotY = source.face?.eyeCenterY ?: (srcH * 0.45f)

        // Transform face rect corners into the rotated coordinate frame
        val rotMatrix = Matrix().apply { postRotate(totalRotDeg, pivotX, pivotY) }
        val rotatedFaceRect = if (source.face != null && settings.autoCrop && (settings.manualRotate90Steps % 4 == 0)) {
            RectF().also { rotMatrix.mapRect(it, source.face.bounds) }
        } else if (source.face != null && settings.autoCrop) {
            RectF().also { rotMatrix.mapRect(it, source.face.bounds) }
        } else {
            null
        }

        val cropRect = computeAutoPassportCropRect(
            imageW = srcW,
            imageH = srcH,
            rotatedFace = rotatedFaceRect,
            aspect = outputWidth.toFloat() / outputHeight.toFloat(),
            autoCrop = settings.autoCrop,
            zoom = settings.zoom,
            panX = settings.panX,
            panY = settings.panY
        )

        val out = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val fillColor = if (applyBgRemove) settings.bgColor.colorInt!! else Color.rgb(247, 245, 240)
        canvas.drawColor(fillColor)

        val drawMatrix = Matrix().apply {
            postRotate(totalRotDeg, pivotX, pivotY)
            postTranslate(-cropRect.left, -cropRect.top)
            postScale(outputWidth.toFloat() / cropRect.width(), outputHeight.toFloat() / cropRect.height())
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (abs(settings.brightness) > 0.005f) {
            val shift = settings.brightness * 255f
            val cm = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, shift,
                    0f, 1f, 0f, 0f, shift,
                    0f, 0f, 1f, 0f, shift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        canvas.drawBitmap(baseBitmap, drawMatrix, paint)
        if (baseBitmap !== raw && !baseBitmap.isRecycled) {
            baseBitmap.recycle()
        }
        return out
    }

    /**
     * Pure testable passport crop geometry helper.
     * Places the face horizontally centered with ~42% headroom above the face center so
     * hair and shoulders sit naturally inside the 35:45 passport frame.
     */
    internal fun computeAutoPassportCropRect(
        imageW: Float,
        imageH: Float,
        rotatedFace: RectF?,
        aspect: Float = PASSPORT_ASPECT,
        autoCrop: Boolean = true,
        zoom: Float = 1f,
        panX: Float = 0f,
        panY: Float = 0f
    ): RectF {
        val safeW = imageW.coerceAtLeast(1f)
        val safeH = imageH.coerceAtLeast(1f)
        val safeAspect = aspect.coerceIn(0.4f, 1.8f)

        val baseW: Float
        val baseH: Float
        val centerX: Float
        val centerY: Float

        if (autoCrop && rotatedFace != null && rotatedFace.width() > 4f && rotatedFace.height() > 4f) {
            val faceH = rotatedFace.height()
            // In a standard passport photo, head height is ~50-56% of frame height (chin to crown ~60-65%).
            // ML Kit's bounding box covers brow-to-chin (~82% of full head), so ~2.15x face height gives great headroom + shoulders.
            val targetH = (faceH * 2.15f).coerceIn(safeH * 0.28f, safeH * 1.15f)
            baseH = targetH
            baseW = targetH * safeAspect
            centerX = rotatedFace.centerX()
            // Shift center slightly downward relative to face center so shoulders fit below chin & hair fits above.
            centerY = rotatedFace.centerY() + faceH * 0.14f
        } else {
            val imgAspect = safeW / safeH
            if (imgAspect > safeAspect) {
                baseH = safeH
                baseW = safeH * safeAspect
            } else {
                baseW = safeW
                baseH = safeW / safeAspect
            }
            centerX = safeW * 0.5f
            centerY = safeH * 0.5f
        }

        val safeZoom = zoom.coerceIn(0.6f, 3.0f)
        val finalW = (baseW / safeZoom).coerceAtLeast(16f)
        val finalH = (baseH / safeZoom).coerceAtLeast(16f)

        val offsetX = panX.coerceIn(-1.5f, 1.5f) * finalW * 0.45f
        val offsetY = panY.coerceIn(-1.5f, 1.5f) * finalH * 0.45f
        val cx = centerX + offsetX
        val cy = centerY + offsetY

        return RectF(cx - finalW * 0.5f, cy - finalH * 0.5f, cx + finalW * 0.5f, cy + finalH * 0.5f)
    }

    private fun compositeBackground(
        src: Bitmap,
        mask: FloatArray,
        maskW: Int,
        maskH: Int,
        bgColor: Int,
        featherAmount: Float
    ): Bitmap {
        val w = src.width
        val h = src.height
        val srcPixels = IntArray(w * h)
        src.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val bgR = Color.red(bgColor)
        val bgG = Color.green(bgColor)
        val bgB = Color.blue(bgColor)

        val feather = featherAmount.coerceIn(0f, 1f)
        val low = 0.22f + (1f - feather) * 0.28f
        val high = 0.88f - (1f - feather) * 0.30f
        val span = (high - low).coerceAtLeast(0.06f)

        val scaleX = maskW.toFloat() / w.toFloat()
        val scaleY = maskH.toFloat() / h.toFloat()

        val outPixels = IntArray(w * h)
        for (y in 0 until h) {
            val myF = ((y + 0.5f) * scaleY - 0.5f).coerceIn(0f, (maskH - 1).toFloat())
            val my0 = myF.toInt()
            val my1 = min(my0 + 1, maskH - 1)
            val fy = myF - my0
            val rowOff = y * w
            val mRow0 = my0 * maskW
            val mRow1 = my1 * maskW

            for (x in 0 until w) {
                val mxF = ((x + 0.5f) * scaleX - 0.5f).coerceIn(0f, (maskW - 1).toFloat())
                val mx0 = mxF.toInt()
                val mx1 = min(mx0 + 1, maskW - 1)
                val fx = mxF - mx0

                val c00 = mask[mRow0 + mx0]
                val c10 = mask[mRow0 + mx1]
                val c01 = mask[mRow1 + mx0]
                val c11 = mask[mRow1 + mx1]
                val top = c00 + (c10 - c00) * fx
                val bot = c01 + (c11 - c01) * fx
                val conf = top + (bot - top) * fy

                val t = ((conf - low) / span).coerceIn(0f, 1f)
                val alpha = t * t * (3f - 2f * t)

                val px = srcPixels[rowOff + x]
                if (alpha >= 0.995f) {
                    outPixels[rowOff + x] = px
                } else if (alpha <= 0.005f) {
                    outPixels[rowOff + x] = bgColor
                } else {
                    val inv = 1f - alpha
                    val r = (Color.red(px) * alpha + bgR * inv).roundToInt().coerceIn(0, 255)
                    val g = (Color.green(px) * alpha + bgG * inv).roundToInt().coerceIn(0, 255)
                    val b = (Color.blue(px) * alpha + bgB * inv).roundToInt().coerceIn(0, 255)
                    outPixels[rowOff + x] = Color.argb(255, r, g, b)
                }
            }
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(outPixels, 0, w, 0, 0, w, h)
        return result
    }

    private fun downscaleIfNeeded(src: Bitmap, maxSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxSide) {
            return if (src.config == Bitmap.Config.ARGB_8888) src
            else src.copy(Bitmap.Config.ARGB_8888, false)
        }
        val ratio = maxSide.toFloat() / longest.toFloat()
        val dw = (w * ratio).roundToInt().coerceAtLeast(1)
        val dh = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, dw, dh, true)
    }
}

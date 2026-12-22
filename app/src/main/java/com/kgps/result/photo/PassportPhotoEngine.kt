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
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.google.mlkit.vision.segmentation.subject.Subject
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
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
    val selectedFaceIndex: Int = 0,
    val smartEnhance: Boolean = true,
    val enhanceStrength: Float = 0.65f,
    val manualRotate90Steps: Int = 0,
    val fineStraightenDeg: Float = 0f,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val featherAmount: Float = 0.55f,
    val brightness: Float = 0f
)

data class PassportFaceInfo(
    val index: Int = 0,
    val bounds: RectF,
    val detectedRollDeg: Float,
    val eyeRollDeg: Float = detectedRollDeg,
    val shoulderRollDeg: Float? = null,
    val eyeCenterX: Float,
    val eyeCenterY: Float,
    val thumbnail: Bitmap? = null
)

data class PassportSubjectMask(
    val startX: Int,
    val startY: Int,
    val width: Int,
    val height: Int,
    val mask: FloatArray
)

data class PassportPreparedSource(
    val rawBitmap: Bitmap,
    val faces: List<PassportFaceInfo>,
    val primaryFaceIndex: Int = 0,
    val personMask: FloatArray?,
    val maskWidth: Int,
    val maskHeight: Int,
    val subjects: List<PassportSubjectMask> = emptyList()
) {
    val face: PassportFaceInfo?
        get() = faceAt(primaryFaceIndex)

    fun faceAt(index: Int): PassportFaceInfo? {
        if (faces.isEmpty()) return null
        return faces.firstOrNull { it.index == index } ?: faces.getOrNull(index) ?: faces.first()
    }
}

internal data class NeckShoulderMetrics(
    val shoulderRollDeg: Float?,
    val neckLeanDeg: Float
)

internal data class SmartEnhanceParams(
    val exposureShift: Float,
    val contrast: Float,
    val rGain: Float,
    val gGain: Float,
    val bGain: Float,
    val saturation: Float,
    val sharpenAmount: Float
)

object PassportPhotoEngine {
    const val PASSPORT_ASPECT = 35f / 45f // width / height (7:9)
    const val DEFAULT_OUTPUT_W = 420
    const val DEFAULT_OUTPUT_H = 540
    private const val MAX_WORK_SIDE = 1024
    private const val FACE_THUMB_PX = 96

    private suspend fun <T> Task<T>.awaitResult(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
        addOnFailureListener { if (cont.isActive) cont.resume(null) }
        addOnCanceledListener { if (cont.isActive) cont.resume(null) }
    }

    suspend fun analyzeForPassport(src: Bitmap): PassportPreparedSource = withContext(Dispatchers.Default) {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) {
            return@withContext PassportPreparedSource(
                rawBitmap = src,
                faces = emptyList(),
                primaryFaceIndex = 0,
                personMask = null,
                maskWidth = 0,
                maskHeight = 0
            )
        }
        val work = try {
            downscaleIfNeeded(src, MAX_WORK_SIDE)
        } catch (_: Throwable) {
            src
        }
        try {
            val inputImage = InputImage.fromBitmap(work, 0)

            val rawFaces = detectAllFaces(inputImage)
            val segResult = segmentSubjects(inputImage, work.width, work.height)
            val sortedFaces = rawFaces.sortedBy { it.boundingBox.centerX() }

            val preparedFaces = sortedFaces.mapIndexed { idx, mlFace ->
                val bounds = RectF(mlFace.boundingBox)
                val eyeRoll = computeEyeRollDeg(mlFace)
                val jawRoll = computeJawRollDeg(mlFace)
                val (eyeCx, eyeCy) = computeEyeCenter(mlFace, bounds)

                val faceMask = if (segResult.foregroundMask != null && segResult.maskW > 0 && segResult.maskH > 0) {
                    if (sortedFaces.size > 1) {
                        buildSelectedPersonMask(
                            fullW = segResult.maskW,
                            fullH = segResult.maskH,
                            foregroundMask = segResult.foregroundMask,
                            subjects = segResult.subjects,
                            selectedBounds = bounds,
                            otherBounds = sortedFaces.filterIndexed { i, _ -> i != idx }.map { RectF(it.boundingBox) }
                        )
                    } else {
                        segResult.foregroundMask
                    }
                } else null

                val neckMetrics = if (faceMask != null && segResult.maskW > 0 && segResult.maskH > 0) {
                    estimateShoulderAndNeckTilt(faceMask, segResult.maskW, segResult.maskH, bounds)
                } else {
                    NeckShoulderMetrics(shoulderRollDeg = null, neckLeanDeg = 0f)
                }

                val combinedRoll = combineHeadAndNeckRollDeg(
                    eyeRollDeg = eyeRoll,
                    jawRollDeg = jawRoll,
                    shoulderRollDeg = neckMetrics.shoulderRollDeg,
                    neckLeanDeg = neckMetrics.neckLeanDeg
                )

                PassportFaceInfo(
                    index = idx,
                    bounds = bounds,
                    detectedRollDeg = combinedRoll,
                    eyeRollDeg = eyeRoll,
                    shoulderRollDeg = neckMetrics.shoulderRollDeg,
                    eyeCenterX = eyeCx,
                    eyeCenterY = eyeCy,
                    thumbnail = cropFaceThumbnail(work, bounds)
                )
            }

            val primaryIdx = if (preparedFaces.isEmpty()) {
                0
            } else {
                val imgCx = work.width * 0.5f
                preparedFaces.maxByOrNull { f ->
                    val area = f.bounds.width() * f.bounds.height()
                    val centerPenalty = 1f - (abs(f.bounds.centerX() - imgCx) / work.width.coerceAtLeast(1)).coerceIn(0f, 0.5f) * 0.35f
                    area * centerPenalty
                }?.index ?: 0
            }

            PassportPreparedSource(
                rawBitmap = work,
                faces = preparedFaces,
                primaryFaceIndex = primaryIdx,
                personMask = segResult.foregroundMask,
                maskWidth = segResult.maskW,
                maskHeight = segResult.maskH,
                subjects = segResult.subjects
            )
        } catch (_: Throwable) {
            PassportPreparedSource(
                rawBitmap = work,
                faces = emptyList(),
                primaryFaceIndex = 0,
                personMask = null,
                maskWidth = 0,
                maskHeight = 0
            )
        }
    }

    private suspend fun detectAllFaces(image: InputImage): List<Face> {
        var detector: com.google.mlkit.vision.face.FaceDetector? = null
        return try {
            val options = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.08f)
                .build()
            detector = FaceDetection.getClient(options)
            detector.process(image).awaitResult().orEmpty()
                .filter { it.boundingBox.width() >= 18 && it.boundingBox.height() >= 18 }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { detector?.close() }
        }
    }

    private data class SegResult(
        val foregroundMask: FloatArray?,
        val maskW: Int,
        val maskH: Int,
        val subjects: List<PassportSubjectMask>
    )

    private suspend fun segmentSubjects(
        image: InputImage,
        imageWidth: Int,
        imageHeight: Int
    ): SegResult {
        var segmenter: com.google.mlkit.vision.segmentation.subject.SubjectSegmenter? = null
        return try {
            val multiOptions = SubjectSegmenterOptions.SubjectResultOptions.Builder()
                .enableConfidenceMask()
                .build()
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundConfidenceMask()
                .enableMultipleSubjects(multiOptions)
                .build()
            segmenter = SubjectSegmentation.getClient(options)
            val result = segmenter.process(image).awaitResult() ?: return SegResult(null, 0, 0, emptyList())
            val count = imageWidth * imageHeight
            val fgArr = result.foregroundConfidenceMask?.let { buf ->
                buf.rewind()
                if (count > 0 && buf.remaining() >= count) {
                    FloatArray(count).also { buf.get(it, 0, count) }
                } else null
            }

            val parsedSubjects = result.subjects.mapNotNull { subj ->
                parseSubjectMask(subj, imageWidth, imageHeight)
            }
            SegResult(
                foregroundMask = fgArr,
                maskW = if (fgArr != null) imageWidth else 0,
                maskH = if (fgArr != null) imageHeight else 0,
                subjects = parsedSubjects
            )
        } catch (_: Throwable) {
            // Fallback: try foreground mask only if multi-subject fails on older Play Services module
            segmentForegroundOnly(image, imageWidth, imageHeight)
        } finally {
            runCatching { segmenter?.close() }
        }
    }

    private suspend fun segmentForegroundOnly(
        image: InputImage,
        imageWidth: Int,
        imageHeight: Int
    ): SegResult {
        var segmenter: com.google.mlkit.vision.segmentation.subject.SubjectSegmenter? = null
        return try {
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundConfidenceMask()
                .build()
            segmenter = SubjectSegmentation.getClient(options)
            val result = segmenter.process(image).awaitResult() ?: return SegResult(null, 0, 0, emptyList())
            val maskBuf = result.foregroundConfidenceMask ?: return SegResult(null, 0, 0, emptyList())
            maskBuf.rewind()
            val count = imageWidth * imageHeight
            if (count <= 0 || maskBuf.remaining() < count) return SegResult(null, 0, 0, emptyList())
            val floats = FloatArray(count).also { maskBuf.get(it, 0, count) }
            SegResult(floats, imageWidth, imageHeight, emptyList())
        } catch (_: Throwable) {
            SegResult(null, 0, 0, emptyList())
        } finally {
            runCatching { segmenter?.close() }
        }
    }

    private fun parseSubjectMask(subj: Subject, imageW: Int, imageH: Int): PassportSubjectMask? {
        val w = subj.width
        val h = subj.height
        val buf = subj.confidenceMask ?: return null
        if (w <= 0 || h <= 0 || subj.startX >= imageW || subj.startY >= imageH) return null
        buf.rewind()
        val count = w * h
        if (buf.remaining() < count) return null
        val arr = FloatArray(count).also { buf.get(it, 0, count) }
        return PassportSubjectMask(
            startX = subj.startX.coerceAtLeast(0),
            startY = subj.startY.coerceAtLeast(0),
            width = w,
            height = h,
            mask = arr
        )
    }

    private fun computeEyeRollDeg(face: Face): Float {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        return if (leftEye != null && rightEye != null) {
            val (p1, p2) = if (leftEye.x <= rightEye.x) leftEye to rightEye else rightEye to leftEye
            val dx = (p2.x - p1.x).toDouble()
            val dy = (p2.y - p1.y).toDouble()
            if (abs(dx) > 1.0) Math.toDegrees(atan2(dy, dx)).toFloat().coerceIn(-25f, 25f) else 0f
        } else {
            (-face.headEulerAngleZ).coerceIn(-25f, 25f)
        }
    }

    private fun computeJawRollDeg(face: Face): Float? {
        val mLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
        if (mLeft != null && mRight != null) {
            val (p1, p2) = if (mLeft.x <= mRight.x) mLeft to mRight else mRight to mLeft
            val dx = (p2.x - p1.x).toDouble()
            val dy = (p2.y - p1.y).toDouble()
            if (abs(dx) > 2.0) return Math.toDegrees(atan2(dy, dx)).toFloat().coerceIn(-25f, 25f)
        }
        val cLeft = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position
        val cRight = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position
        if (cLeft != null && cRight != null) {
            val (p1, p2) = if (cLeft.x <= cRight.x) cLeft to cRight else cRight to cLeft
            val dx = (p2.x - p1.x).toDouble()
            val dy = (p2.y - p1.y).toDouble()
            if (abs(dx) > 2.0) return Math.toDegrees(atan2(dy, dx)).toFloat().coerceIn(-25f, 25f)
        }
        return null
    }

    private fun computeEyeCenter(face: Face, bounds: RectF): Pair<Float, Float> {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        return if (leftEye != null && rightEye != null) {
            (leftEye.x + rightEye.x) * 0.5f to (leftEye.y + rightEye.y) * 0.5f
        } else {
            bounds.centerX() to (bounds.top + bounds.height() * 0.40f)
        }
    }

    private fun cropFaceThumbnail(src: Bitmap, bounds: RectF): Bitmap? = runCatching {
        val padX = bounds.width() * 0.32f
        val padTop = bounds.height() * 0.42f
        val padBot = bounds.height() * 0.35f
        val l = (bounds.left - padX).roundToInt().coerceIn(0, src.width - 1)
        val t = (bounds.top - padTop).roundToInt().coerceIn(0, src.height - 1)
        val r = (bounds.right + padX).roundToInt().coerceIn(l + 1, src.width)
        val b = (bounds.bottom + padBot).roundToInt().coerceIn(t + 1, src.height)
        val cropped = Bitmap.createBitmap(src, l, t, r - l, b - t)
        val scaled = Bitmap.createScaledBitmap(cropped, FACE_THUMB_PX, FACE_THUMB_PX, true)
        if (scaled !== cropped && !cropped.isRecycled) cropped.recycle()
        scaled
    }.getOrNull()

    /**
     * Estimates neck/shoulder roll angle and slight head-over-neck lean from the foreground mask
     * directly below the chin. Pure testable math using no external libraries.
     */
    internal fun estimateShoulderAndNeckTilt(
        mask: FloatArray,
        maskW: Int,
        maskH: Int,
        faceBounds: RectF
    ): NeckShoulderMetrics {
        if (maskW <= 4 || maskH <= 4 || mask.size < maskW * maskH) {
            return NeckShoulderMetrics(shoulderRollDeg = null, neckLeanDeg = 0f)
        }
        val faceW = faceBounds.width().coerceAtLeast(8f)
        val faceH = faceBounds.height().coerceAtLeast(8f)
        val cx = faceBounds.centerX()
        val yStart = (faceBounds.bottom + faceH * 0.08f).roundToInt().coerceIn(0, maskH - 1)
        val yEnd = (faceBounds.bottom + faceH * 1.15f).roundToInt().coerceIn(yStart, maskH - 1)
        if (yEnd - yStart < 6) {
            return NeckShoulderMetrics(shoulderRollDeg = null, neckLeanDeg = 0f)
        }

        // Measure shoulder silhouette top edge on left & right of neck
        val leftXMin = (cx - faceW * 1.35f).roundToInt().coerceIn(0, maskW - 1)
        val leftXMax = (cx - faceW * 0.50f).roundToInt().coerceIn(leftXMin, maskW - 1)
        val rightXMin = (cx + faceW * 0.50f).roundToInt().coerceIn(0, maskW - 1)
        val rightXMax = (cx + faceW * 1.35f).roundToInt().coerceIn(rightXMin, maskW - 1)

        val leftPts = mutableListOf<Pair<Int, Int>>()
        val rightPts = mutableListOf<Pair<Int, Int>>()
        val step = max(1, (faceW / 24f).roundToInt())

        for (x in leftXMin..leftXMax step step) {
            val topY = findFirstForegroundY(mask, maskW, x, yStart, yEnd)
            if (topY != null && topY > yStart) leftPts.add(x to topY)
        }
        for (x in rightXMin..rightXMax step step) {
            val topY = findFirstForegroundY(mask, maskW, x, yStart, yEnd)
            if (topY != null && topY > yStart) rightPts.add(x to topY)
        }

        val shoulderRoll = if (leftPts.size >= 3 && rightPts.size >= 3) {
            val leftMedX = leftPts.map { it.first }.sorted()[leftPts.size / 2].toDouble()
            val leftMedY = leftPts.map { it.second }.sorted()[leftPts.size / 2].toDouble()
            val rightMedX = rightPts.map { it.first }.sorted()[rightPts.size / 2].toDouble()
            val rightMedY = rightPts.map { it.second }.sorted()[rightPts.size / 2].toDouble()
            val dx = rightMedX - leftMedX
            if (dx > faceW * 0.5) {
                Math.toDegrees(atan2(rightMedY - leftMedY, dx)).toFloat().coerceIn(-20f, 20f)
            } else null
        } else null

        // Measure head-to-neck lateral shift (detects tilted head over a centered neck)
        val neckYMin = (faceBounds.bottom + faceH * 0.04f).roundToInt().coerceIn(0, maskH - 1)
        val neckYMax = (faceBounds.bottom + faceH * 0.34f).roundToInt().coerceIn(neckYMin, maskH - 1)
        val neckXMin = (cx - faceW * 0.65f).roundToInt().coerceIn(0, maskW - 1)
        val neckXMax = (cx + faceW * 0.65f).roundToInt().coerceIn(neckXMin, maskW - 1)
        var sumX = 0.0
        var sumW = 0.0
        for (y in neckYMin..neckYMax step max(1, (neckYMax - neckYMin) / 6)) {
            val off = y * maskW
            for (x in neckXMin..neckXMax step step) {
                val conf = mask[off + x]
                if (conf >= 0.55f) {
                    sumX += x * conf
                    sumW += conf
                }
            }
        }
        val neckLeanDeg = if (sumW > 2.0) {
            val neckCx = (sumX / sumW).toFloat()
            val dx = cx - neckCx
            val dy = faceH * 0.70f
            Math.toDegrees(atan2(dx.toDouble(), dy.toDouble())).toFloat().coerceIn(-8f, 8f)
        } else 0f

        return NeckShoulderMetrics(shoulderRollDeg = shoulderRoll, neckLeanDeg = neckLeanDeg)
    }

    private fun findFirstForegroundY(mask: FloatArray, maskW: Int, x: Int, yStart: Int, yEnd: Int): Int? {
        for (y in yStart..yEnd) {
            if (mask[y * maskW + x] >= 0.55f) return y
        }
        return null
    }

    /**
     * Blends eye-line roll, lower-face/jaw roll, shoulder contour slope, and subtle neck-lean angle
     * so both the head and neck/shoulders appear balanced and upright.
     */
    internal fun combineHeadAndNeckRollDeg(
        eyeRollDeg: Float,
        jawRollDeg: Float?,
        shoulderRollDeg: Float?,
        neckLeanDeg: Float
    ): Float {
        val facePart = if (jawRollDeg != null && abs(jawRollDeg - eyeRollDeg) <= 10f) {
            eyeRollDeg * 0.78f + jawRollDeg * 0.22f
        } else {
            eyeRollDeg
        }
        val base = if (shoulderRollDeg != null) {
            val sameDir = facePart * shoulderRollDeg >= 0f || abs(facePart - shoulderRollDeg) <= 4f
            if (sameDir) {
                facePart * 0.62f + shoulderRollDeg * 0.38f
            } else {
                // Opposite tilt (e.g., tilted head over straight shoulders): keep eyes mostly level, ease shoulders gently
                facePart * 0.72f + shoulderRollDeg * 0.28f
            }
        } else {
            facePart
        }
        val adjusted = base + neckLeanDeg.coerceIn(-4f, 4f) * 0.35f
        return adjusted.coerceIn(-22f, 22f)
    }

    /**
     * Isolates only the chosen person's mask and suppresses any other detected people so they are
     * replaced by the background color just like the rest of the backdrop.
     */
    internal fun buildSelectedPersonMask(
        fullW: Int,
        fullH: Int,
        foregroundMask: FloatArray,
        subjects: List<PassportSubjectMask>,
        selectedBounds: RectF,
        otherBounds: List<RectF>
    ): FloatArray {
        val baseMask: FloatArray = if (subjects.size >= 2) {
            val winner = pickBestSubjectForFace(subjects, selectedBounds, otherBounds)
            if (winner != null) {
                FloatArray(fullW * fullH).also { out ->
                    for (sy in 0 until winner.height) {
                        val dy = winner.startY + sy
                        if (dy !in 0 until fullH) continue
                        val srcOff = sy * winner.width
                        val dstOff = dy * fullW
                        for (sx in 0 until winner.width) {
                            val dx = winner.startX + sx
                            if (dx !in 0 until fullW) continue
                            out[dstOff + dx] = winner.mask[srcOff + sx]
                        }
                    }
                }
            } else {
                foregroundMask.copyOf()
            }
        } else {
            foregroundMask.copyOf()
        }

        if (otherBounds.isEmpty()) return baseMask

        // Extra spatial guard: even if two people touch/share a merged mask, softly suppress other faces & bodies
        val selCx = selectedBounds.centerX()
        val selW = selectedBounds.width().coerceAtLeast(12f)
        for (other in otherBounds) {
            val othCx = other.centerX()
            val othW = other.width().coerceAtLeast(12f)
            val othH = other.height().coerceAtLeast(12f)
            val isOtherRight = othCx >= selCx

            val midGap = (selCx + othCx) * 0.5f
            val horizontalDist = abs(othCx - selCx)
            val featherHalf = (horizontalDist * 0.14f).coerceIn(10f, max(selW, othW) * 0.35f)
            val topY = (other.top - othH * 0.75f).roundToInt().coerceIn(0, fullH - 1)
            val botY = fullH - 1

            val zoneLeft = if (isOtherRight) {
                (midGap - featherHalf).roundToInt().coerceIn(0, fullW - 1)
            } else {
                (other.left - othW * 1.4f).roundToInt().coerceIn(0, fullW - 1)
            }
            val zoneRight = if (isOtherRight) {
                (other.right + othW * 1.4f).roundToInt().coerceIn(0, fullW - 1)
            } else {
                (midGap + featherHalf).roundToInt().coerceIn(0, fullW - 1)
            }

            // Never cut into the selected student's own inner face box
            val safeSelLeft = selectedBounds.left - selW * 0.08f
            val safeSelRight = selectedBounds.right + selW * 0.08f

            for (y in topY..botY) {
                val rowOff = y * fullW
                val verticalFade = if (y < other.top) {
                    val vSpan = (othH * 0.35f).coerceAtLeast(6f)
                    ((y - topY) / vSpan).coerceIn(0f, 1f)
                } else 1f
                for (x in zoneLeft..zoneRight) {
                    val fx = x.toFloat()
                    if (fx in safeSelLeft..safeSelRight && y <= selectedBounds.bottom + selectedBounds.height() * 0.25f) {
                        continue
                    }
                    val suppressWeight = if (isOtherRight) {
                        ((fx - (midGap - featherHalf)) / (featherHalf * 2f)).coerceIn(0f, 1f)
                    } else {
                        (((midGap + featherHalf) - fx) / (featherHalf * 2f)).coerceIn(0f, 1f)
                    } * verticalFade
                    val keepFactor = 1f - smoothstep(suppressWeight)
                    baseMask[rowOff + x] *= keepFactor
                }
            }
        }
        return baseMask
    }

    private fun pickBestSubjectForFace(
        subjects: List<PassportSubjectMask>,
        selectedBounds: RectF,
        otherBounds: List<RectF>
    ): PassportSubjectMask? {
        var best: PassportSubjectMask? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (subj in subjects) {
            val selScore = sampleMeanInRect(subj, selectedBounds)
            val otherPenalty = otherBounds.sumOf { sampleMeanInRect(subj, it).toDouble() }.toFloat() * 0.65f
            val score = selScore - otherPenalty
            if (score > bestScore) {
                bestScore = score
                best = subj
            }
        }
        return if (bestScore > 0.08f) best else null
    }

    private fun sampleMeanInRect(subj: PassportSubjectMask, rect: RectF): Float {
        val x0 = max(subj.startX, rect.left.roundToInt())
        val y0 = max(subj.startY, rect.top.roundToInt())
        val x1 = min(subj.startX + subj.width - 1, rect.right.roundToInt())
        val y1 = min(subj.startY + subj.height - 1, rect.bottom.roundToInt())
        if (x1 < x0 || y1 < y0) return 0f
        var sum = 0f
        var count = 0
        val sx = max(1, (x1 - x0) / 10)
        val sy = max(1, (y1 - y0) / 10)
        for (y in y0..y1 step sy) {
            val localY = y - subj.startY
            val off = localY * subj.width
            for (x in x0..x1 step sx) {
                val localX = x - subj.startX
                sum += subj.mask[off + localX]
                count++
            }
        }
        return if (count > 0) sum / count else 0f
    }

    private fun smoothstep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun renderPassportBitmap(
        source: PassportPreparedSource,
        settings: PassportEditSettings,
        outputWidth: Int = DEFAULT_OUTPUT_W,
        outputHeight: Int = DEFAULT_OUTPUT_H
    ): Bitmap {
        val raw = source.rawBitmap
        val activeFace = source.faceAt(settings.selectedFaceIndex)
        val hasMask = source.personMask != null && source.maskWidth > 0 && source.maskHeight > 0
        val applyBgRemove = settings.removeBg &&
            !settings.bgColor.isOriginal &&
            settings.bgColor.colorInt != null &&
            hasMask

        val baseBitmap = if (applyBgRemove) {
            val activeMask = if (activeFace != null && source.faces.size > 1) {
                buildSelectedPersonMask(
                    fullW = source.maskWidth,
                    fullH = source.maskHeight,
                    foregroundMask = source.personMask!!,
                    subjects = source.subjects,
                    selectedBounds = activeFace.bounds,
                    otherBounds = source.faces.filter { it.index != activeFace.index }.map { it.bounds }
                )
            } else {
                source.personMask!!
            }
            compositeBackground(
                src = raw,
                mask = activeMask,
                maskW = source.maskWidth,
                maskH = source.maskHeight,
                bgColor = settings.bgColor.colorInt!!,
                featherAmount = settings.featherAmount
            )
        } else {
            raw
        }

        val autoRotDeg = if (settings.autoStraighten && activeFace != null) {
            -activeFace.detectedRollDeg
        } else {
            0f
        }
        val totalRotDeg = ((settings.manualRotate90Steps % 4) * 90f) + autoRotDeg + settings.fineStraightenDeg

        val srcW = baseBitmap.width.toFloat()
        val srcH = baseBitmap.height.toFloat()
        val pivotX = activeFace?.eyeCenterX ?: (srcW * 0.5f)
        val pivotY = activeFace?.eyeCenterY ?: (srcH * 0.45f)

        val rotMatrix = Matrix().apply { postRotate(totalRotDeg, pivotX, pivotY) }
        val rotatedFaceRect = if (activeFace != null && settings.autoCrop) {
            RectF().also { rotMatrix.mapRect(it, activeFace.bounds) }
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
            panY = settings.panY,
            keepInsideBounds = !applyBgRemove && settings.autoCrop && rotatedFaceRect != null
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

        if (settings.smartEnhance && settings.enhanceStrength > 0.02f) {
            val focusOutRect = if (rotatedFaceRect != null) {
                RectF(rotatedFaceRect).also { r ->
                    Matrix().apply {
                        postTranslate(-cropRect.left, -cropRect.top)
                        postScale(outputWidth.toFloat() / cropRect.width(), outputHeight.toFloat() / cropRect.height())
                    }.mapRect(r)
                }
            } else {
                // Default central portrait zone covering face & hair (excludes outer passport background)
                RectF(
                    outputWidth * 0.24f,
                    outputHeight * 0.16f,
                    outputWidth * 0.76f,
                    outputHeight * 0.74f
                )
            }
            applySmartPortraitPolish(out, focusOutRect, settings.enhanceStrength.coerceIn(0f, 1f))
        }

        return out
    }

    /**
     * Pure testable passport crop geometry helper.
     * Reserves generous headroom above ML Kit's eyebrow-to-chin face box so hair and crown
     * never look clipped inside the 35:45 passport portrait frame.
     */
    internal fun computeAutoPassportCropRect(
        imageW: Float,
        imageH: Float,
        rotatedFace: RectF?,
        aspect: Float = PASSPORT_ASPECT,
        autoCrop: Boolean = true,
        zoom: Float = 1f,
        panX: Float = 0f,
        panY: Float = 0f,
        keepInsideBounds: Boolean = false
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
            // ML Kit's box spans roughly eyebrow-to-chin (~80% of head height).
            // ~2.45x face height with only +0.05x downward shift leaves ample headroom (~0.67x above brows)
            // for hair/crown plus balanced neck & shoulders below.
            val targetH = (faceH * 2.45f).coerceIn(safeH * 0.28f, safeH * 1.25f)
            baseH = targetH
            baseW = targetH * safeAspect
            centerX = rotatedFace.centerX()
            centerY = rotatedFace.centerY() + faceH * 0.05f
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
        var cx = centerX + offsetX
        var cy = centerY + offsetY

        if (keepInsideBounds && abs(panY) < 0.01f && finalH <= safeH) {
            val minCy = finalH * 0.5f
            val maxCy = safeH - finalH * 0.5f
            cy = cy.coerceIn(minCy, maxCy)
        }
        if (keepInsideBounds && abs(panX) < 0.01f && finalW <= safeW) {
            val minCx = finalW * 0.5f
            val maxCx = safeW - finalW * 0.5f
            cx = cx.coerceIn(minCx, maxCx)
        }

        return RectF(cx - finalW * 0.5f, cy - finalH * 0.5f, cx + finalW * 0.5f, cy + finalH * 0.5f)
    }

    /**
     * Computes subtle, bounded enhancement parameters by sampling the subject/face region only
     * so pure white/blue passport backgrounds never distort metering.
     */
    internal fun computeSmartEnhanceParams(
        pixels: IntArray,
        width: Int,
        height: Int,
        focusRect: RectF,
        strength: Float
    ): SmartEnhanceParams {
        val s = strength.coerceIn(0f, 1f)
        if (s <= 0.01f || width <= 0 || height <= 0 || pixels.size < width * height) {
            return SmartEnhanceParams(0f, 1f, 1f, 1f, 1f, 1f, 0f)
        }

        val x0 = focusRect.left.roundToInt().coerceIn(0, width - 1)
        val y0 = focusRect.top.roundToInt().coerceIn(0, height - 1)
        val x1 = focusRect.right.roundToInt().coerceIn(x0, width - 1)
        val y1 = focusRect.bottom.roundToInt().coerceIn(y0, height - 1)

        val hist = IntArray(256)
        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var sumLuma = 0.0
        var count = 0

        val stepX = max(1, (x1 - x0) / 48)
        val stepY = max(1, (y1 - y0) / 48)
        for (y in y0..y1 step stepY) {
            val off = y * width
            for (x in x0..x1 step stepX) {
                val px = pixels[off + x]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val luma = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                // Skip near-pure-white background pixels leaking into the box
                if (luma >= 248 && abs(r - g) < 8 && abs(g - b) < 8) continue
                hist[luma]++
                sumR += r
                sumG += g
                sumB += b
                sumLuma += luma
                count++
            }
        }
        if (count < 20) {
            return SmartEnhanceParams(0f, 1f, 1f, 1f, 1f, 1f, 0f)
        }

        val meanLuma = (sumLuma / count / 255.0).toFloat()
        val p10 = histogramPercentile(hist, count, 0.10f) / 255f
        val p90 = histogramPercentile(hist, count, 0.90f) / 255f
        val spread = (p90 - p10).coerceAtLeast(0.15f)

        // Very gentle exposure nudge toward natural portrait brightness (~0.56)
        val rawExposure = ((0.56f - meanLuma) * 0.42f).coerceIn(-0.07f, 0.09f)
        val exposureShift = rawExposure * s

        // Subtle contrast lift only when image looks flat
        val rawContrast = (0.64f / spread).coerceIn(1.00f, 1.09f)
        val contrast = 1f + (rawContrast - 1f) * s

        // Very mild gray-world cast correction (strictly capped at ±3.5% so skin tones stay natural)
        val avgR = (sumR / count).toFloat().coerceAtLeast(1f)
        val avgG = (sumG / count).toFloat().coerceAtLeast(1f)
        val avgB = (sumB / count).toFloat().coerceAtLeast(1f)
        val avgAll = (avgR + avgG + avgB) / 3f
        val rGain = 1f + ((avgAll / avgR) - 1f).coerceIn(-0.035f, 0.035f) * 0.45f * s
        val gGain = 1f + ((avgAll / avgG) - 1f).coerceIn(-0.030f, 0.030f) * 0.45f * s
        val bGain = 1f + ((avgAll / avgB) - 1f).coerceIn(-0.035f, 0.035f) * 0.45f * s

        // Slight crispness/vibrance & light micro-sharpen
        val saturation = 1f + 0.065f * s
        val sharpenAmount = 0.16f * s

        return SmartEnhanceParams(
            exposureShift = exposureShift,
            contrast = contrast,
            rGain = rGain,
            gGain = gGain,
            bGain = bGain,
            saturation = saturation,
            sharpenAmount = sharpenAmount
        )
    }

    private fun histogramPercentile(hist: IntArray, total: Int, fraction: Float): Int {
        val target = (total * fraction).roundToInt().coerceIn(0, total)
        var acc = 0
        for (i in hist.indices) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return 255
    }

    private fun applySmartPortraitPolish(bitmap: Bitmap, focusRect: RectF, strength: Float) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3 || !bitmap.isMutable) return

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val params = computeSmartEnhanceParams(pixels, w, h, focusRect, strength)

        val expAdd = params.exposureShift * 255f
        val contrast = params.contrast
        val sat = params.saturation
        val rGain = params.rGain
        val gGain = params.gGain
        val bGain = params.bGain

        // Step 1: Tone + subtle white balance + tiny saturation polish
        for (i in pixels.indices) {
            val px = pixels[i]
            var r = ((px shr 16) and 0xFF) * rGain + expAdd
            var g = ((px shr 8) and 0xFF) * gGain + expAdd
            var b = (px and 0xFF) * bGain + expAdd

            r = (r - 127.5f) * contrast + 127.5f
            g = (g - 127.5f) * contrast + 127.5f
            b = (b - 127.5f) * contrast + 127.5f

            val luma = 0.299f * r + 0.587f * g + 0.114f * b
            r = luma + (r - luma) * sat
            g = luma + (g - luma) * sat
            b = luma + (b - luma) * sat

            val ri = r.roundToInt().coerceIn(0, 255)
            val gi = g.roundToInt().coerceIn(0, 255)
            val bi = b.roundToInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }

        // Step 2: Light 3x3 micro-sharpen (subtle clarity, no halo)
        val sharp = params.sharpenAmount
        if (sharp > 0.01f) {
            val srcCopy = pixels.copyOf()
            for (y in 1 until h - 1) {
                val rowOff = y * w
                val upOff = rowOff - w
                val dnOff = rowOff + w
                for (x in 1 until w - 1) {
                    val idx = rowOff + x
                    val c = srcCopy[idx]
                    val cr = (c shr 16) and 0xFF
                    val cg = (c shr 8) and 0xFF
                    val cb = c and 0xFF

                    val l = srcCopy[idx - 1]
                    val riP = srcCopy[idx + 1]
                    val u = srcCopy[upOff + x]
                    val d = srcCopy[dnOff + x]

                    val avgR = (((l shr 16) and 0xFF) + ((riP shr 16) and 0xFF) + ((u shr 16) and 0xFF) + ((d shr 16) and 0xFF)) * 0.25f
                    val avgG = (((l shr 8) and 0xFF) + ((riP shr 8) and 0xFF) + ((u shr 8) and 0xFF) + ((d shr 8) and 0xFF)) * 0.25f
                    val avgB = ((l and 0xFF) + (riP and 0xFF) + (u and 0xFF) + (d and 0xFF)) * 0.25f

                    val nr = (cr + (cr - avgR) * sharp).roundToInt().coerceIn(0, 255)
                    val ng = (cg + (cg - avgG) * sharp).roundToInt().coerceIn(0, 255)
                    val nb = (cb + (cb - avgB) * sharp).roundToInt().coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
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
            else runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: src
        }
        val ratio = maxSide.toFloat() / longest.toFloat()
        val dw = (w * ratio).roundToInt().coerceAtLeast(1)
        val dh = (h * ratio).roundToInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(src, dw, dh, true) }.getOrNull() ?: src
    }
}

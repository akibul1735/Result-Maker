package com.kgps.result

import com.kgps.result.photo.BatchPhotoExporter
import com.kgps.result.photo.FloatBox
import com.kgps.result.photo.PassportPhotoEngine
import com.kgps.result.photo.PhotoNamePattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassportPhotoAndBatchExporterTest {

    @Test
    fun buildFileNameSupportsBanglaAndEnglishPatterns() {
        val bnFull = BatchPhotoExporter.buildFileName(
            yearLabel = "২০২৬",
            classLabel = "পঞ্চম",
            roll = 1,
            name = "রাফি হাসান",
            pattern = PhotoNamePattern.YEAR_CLASS_ROLL_NAME,
            useBanglaDigits = true
        )
        assertEquals("২০২৬_পঞ্চম_০১_রাফি_হাসান.jpg", bnFull)

        val enFull = BatchPhotoExporter.buildFileName(
            yearLabel = "২০২৬",
            classLabel = "Class5",
            roll = 7,
            name = "Rafi/Hasan",
            pattern = PhotoNamePattern.YEAR_CLASS_ROLL_NAME,
            useBanglaDigits = false
        )
        assertEquals("2026_Class5_07_RafiHasan.jpg", enFull)

        val rollName = BatchPhotoExporter.buildFileName(
            yearLabel = "2026",
            classLabel = "পঞ্চম",
            roll = 12,
            name = "মীম",
            pattern = PhotoNamePattern.ROLL_NAME,
            useBanglaDigits = true
        )
        assertEquals("১২_মীম.jpg", rollName)
    }

    @Test
    fun ensureUniqueEntryNameAppendsSuffixOnCollisions() {
        val used = mutableSetOf<String>()
        val first = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)
        val second = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)
        val third = BatchPhotoExporter.ensureUniqueEntryName("2026/পঞ্চম/০১_রাফি.jpg", used)

        assertEquals("2026/পঞ্চম/০১_রাফি.jpg", first)
        assertEquals("2026/পঞ্চম/০১_রাফি_2.jpg", second)
        assertEquals("2026/পঞ্চম/০১_রাফি_3.jpg", third)
        assertTrue(used.size == 3)
    }

    @Test
    fun combineHeadAndNeckRollDegBlendsAndClampsProperly() {
        val aligned = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 6f,
            jawRollDeg = 6f,
            shoulderRollDeg = 4f,
            neckLeanDeg = 0f
        )
        assertTrue("Expected blended angle between 4 and 6, got $aligned", aligned in 4.5f..6.0f)

        val opposite = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 8f,
            jawRollDeg = 8f,
            shoulderRollDeg = -4f,
            neckLeanDeg = 0f
        )
        assertTrue("Expected balanced angle closer to eyes, got $opposite", opposite in 3.5f..6.5f)

        val clamped = PassportPhotoEngine.combineHeadAndNeckRollDeg(
            eyeRollDeg = 35f,
            jawRollDeg = 30f,
            shoulderRollDeg = 28f,
            neckLeanDeg = 10f
        )
        assertEquals(22f, clamped, 0.01f)
    }

    @Test
    fun resolveStableFaceRollDegAppliesDeadZoneAndIgnoresDisagreeingAngles() {
        // Near-level photos stay completely straight (0°)
        assertEquals(0f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = 1.2f, headEulerRollDeg = 1.0f, jawRollDeg = 1.1f), 0.001f)
        assertEquals(0f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = -1.5f, headEulerRollDeg = -1.0f, jawRollDeg = -1.4f), 0.001f)

        // Agreeing signals blend smoothly
        val blended = PassportPhotoEngine.resolveStableFaceRollDeg(
            eyeRollDeg = 6f,
            headEulerRollDeg = 5f,
            jawRollDeg = 5.5f
        )
        assertTrue("Expected blended roll around 5.6°, got $blended", blended in 5.2f..5.9f)

        // Strongly disagreeing Euler Z and jaw roll are ignored in favor of eye line
        val ignoresNoise = PassportPhotoEngine.resolveStableFaceRollDeg(
            eyeRollDeg = 4f,
            headEulerRollDeg = -10f,
            jawRollDeg = 14f
        )
        assertEquals(4f, ignoresNoise, 0.01f)

        // Clamps extreme angles cleanly to ±18°
        assertEquals(18f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = 28f, headEulerRollDeg = 25f), 0.01f)
        assertEquals(-18f, PassportPhotoEngine.resolveStableFaceRollDeg(eyeRollDeg = -28f, headEulerRollDeg = -25f), 0.01f)
    }

    @Test
    fun computeAutoPassportCropBoundsStaysInsideRotatedAndSwappedBounds() {
        val face = FloatBox(left = 200f, top = 160f, right = 400f, bottom = 380f)
        val rotated = PassportPhotoEngine.computeAutoPassportCropBounds(
            imageW = 600f,
            imageH = 800f,
            rotatedFace = face,
            autoCrop = true,
            keepInsideBounds = true,
            rotationDeg = 5f
        )
        assertTrue("left ${rotated.left} < 0", rotated.left >= 0f)
        assertTrue("top ${rotated.top} < 0", rotated.top >= 0f)
        assertTrue("right ${rotated.right} > 600", rotated.right <= 600f)
        assertTrue("bottom ${rotated.bottom} > 800", rotated.bottom <= 800f)
        assertEquals(PassportPhotoEngine.PASSPORT_ASPECT, rotated.width / rotated.height, 0.01f)

        // 90°-swapped landscape dimensions keep crop strictly inside bounds
        val swappedFace = FloatBox(left = 300f, top = 120f, right = 500f, bottom = 360f)
        val swapped = PassportPhotoEngine.computeAutoPassportCropBounds(
            imageW = 800f,
            imageH = 600f,
            rotatedFace = swappedFace,
            autoCrop = true,
            keepInsideBounds = true,
            rotationDeg = 0f
        )
        assertTrue("left ${swapped.left} < 0", swapped.left >= 0f)
        assertTrue("top ${swapped.top} < 0", swapped.top >= 0f)
        assertTrue("right ${swapped.right} > 800", swapped.right <= 800f)
        assertTrue("bottom ${swapped.bottom} > 600", swapped.bottom <= 600f)
        assertEquals(PassportPhotoEngine.PASSPORT_ASPECT, swapped.width / swapped.height, 0.01f)
    }

    @Test
    fun isMaskUsableAndFallbackPortraitMaskSeparateWallFromSubject() {
        val w = 64
        val h = 80
        val face = FloatBox(left = 20f, top = 18f, right = 44f, bottom = 42f)

        // Degenerate masks rejected
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(FloatArray(w * h) { 0f }, w, h, face))
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(FloatArray(w * h) { 1f }, w, h, face))

        // Face-erased mask rejected even though overall foreground ratio looks plausible
        val faceErased = FloatArray(w * h) { idx ->
            val y = idx / w
            if (y > 48) 1f else 0f
        }
        assertFalse(PassportPhotoEngine.isMaskUsableBounds(faceErased, w, h, face))

        // Synthetic plain light-gray wall with darker centered head + torso
        val wallColor = (0xFF shl 24) or (225 shl 16) or (228 shl 8) or 230
        val subjectColor = (0xFF shl 24) or (60 shl 16) or (75 shl 8) or 95
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            val inHead = x in 20..44 && y in 16..44
            val inTorso = x in 12..52 && y in 44 until h
            if (inHead || inTorso) subjectColor else wallColor
        }

        val fallback = PassportPhotoEngine.computeFallbackPortraitMaskForBounds(pixels, w, h, face)
        assertNotNull("Expected valid fallback portrait mask", fallback)
        val mask = fallback!!
        assertTrue(PassportPhotoEngine.isMaskUsableBounds(mask, w, h, face))

        // Corners should be background (<= 0.1f)
        assertTrue("Top-left corner mask=${mask[0]}", mask[0] <= 0.1f)
        assertTrue("Top-right corner mask=${mask[w - 1]}", mask[w - 1] <= 0.1f)
        // Center of face should stay solid foreground (>= 0.9f)
        val centerIdx = 30 * w + 32
        assertTrue("Face center mask=${mask[centerIdx]}", mask[centerIdx] >= 0.9f)
    }
}

package com.kgps.result

import com.kgps.result.photo.BatchPhotoExporter
import com.kgps.result.photo.PassportPhotoEngine
import com.kgps.result.photo.PhotoNamePattern
import org.junit.Assert.assertEquals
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
}

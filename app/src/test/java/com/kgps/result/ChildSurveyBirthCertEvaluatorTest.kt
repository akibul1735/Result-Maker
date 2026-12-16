package com.kgps.result

import com.kgps.result.ai.BirthCertBarcodeHints
import com.kgps.result.ai.BirthCertFormat
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.ui.screens.SurveyBirthCertScanEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildSurveyBirthCertEvaluatorTest {

    @Test
    fun `shouldRetryWithOriginalAfterAutoCrop skips retry when auto crop did not run`() {
        val incomplete = ExtractedBirthCertificate(nameBn = "আরিফুল ইসলাম")
        assertFalse(
            SurveyBirthCertScanEvaluator.shouldRetryWithOriginalAfterAutoCrop(
                didAutoTransform = false,
                firstResult = incomplete,
                firstError = null
            )
        )
        assertFalse(
            SurveyBirthCertScanEvaluator.shouldRetryWithOriginalAfterAutoCrop(
                didAutoTransform = false,
                firstResult = null,
                firstError = IllegalStateException("OCR failed")
            )
        )
    }

    @Test
    fun `shouldRetryWithOriginalAfterAutoCrop retries when auto crop ran and core fields are missing or failed`() {
        assertTrue(
            SurveyBirthCertScanEvaluator.shouldRetryWithOriginalAfterAutoCrop(
                didAutoTransform = true,
                firstResult = null,
                firstError = RuntimeException("Timeout")
            )
        )
        assertTrue(
            SurveyBirthCertScanEvaluator.shouldRetryWithOriginalAfterAutoCrop(
                didAutoTransform = true,
                firstResult = ExtractedBirthCertificate(
                    nameBn = "সানজিদা আফরিন",
                    birthRegNo = "20181915450001234",
                    dob = ""
                ),
                firstError = null
            )
        )
        assertTrue(
            SurveyBirthCertScanEvaluator.shouldRetryWithOriginalAfterAutoCrop(
                didAutoTransform = true,
                firstResult = ExtractedBirthCertificate(
                    nameBn = "সানজিদা আফরিন",
                    birthRegNo = "20181915",
                    dob = "১০/০৫/২০১৮"
                ),
                firstError = null
            )
        )
        assertFalse(
            SurveyBirthCertScanEvaluator.shouldRetryWithOriginalAfterAutoCrop(
                didAutoTransform = true,
                firstResult = ExtractedBirthCertificate(
                    nameBn = "সানজিদা আফরিন",
                    birthRegNo = "২০১৮১৯১৫৪৫০০০১২৩৪",
                    dob = "১০/০৫/২০১৮"
                ),
                firstError = null
            )
        )
    }

    @Test
    fun `pickBetterExtractionResult chooses original fallback when retry extracts more complete fields`() {
        val croppedPartial = ExtractedBirthCertificate(
            nameBn = "আরিফুল ইসলাম",
            dob = "০৫/০৩/২০১৯"
        )
        val originalComplete = ExtractedBirthCertificate(
            format = BirthCertFormat.BDRIS_DIGITAL_RULE_9_10,
            birthRegNo = "20191234567890123",
            dob = "০৫/০৩/২০১৯",
            nameBn = "আরিফুল ইসলাম",
            fatherBn = "মোঃ করিম",
            motherBn = "রেহানা বেগম",
            sex = "পুরুষ",
            verifiedByBarcodeBrn = "20191234567890123"
        )

        val (picked, usedFallback) = SurveyBirthCertScanEvaluator.pickBetterExtractionResult(
            first = croppedPartial,
            retry = originalComplete
        )
        assertTrue(usedFallback)
        assertEquals("20191234567890123", picked?.birthRegNo)
        assertTrue(
            picked?.confidenceNotes?.contains(SurveyBirthCertScanEvaluator.NOTE_ORIGINAL_FALLBACK) == true
        )

        val (keptFirst, usedFallbackWhenFirstBetter) = SurveyBirthCertScanEvaluator.pickBetterExtractionResult(
            first = originalComplete,
            retry = croppedPartial
        )
        assertFalse(usedFallbackWhenFirstBetter)
        assertEquals("20191234567890123", keptFirst?.birthRegNo)
    }

    @Test
    fun `mergePreScanBarcodeHints reconciles matching barcode and flags mismatch when conflicting`() {
        val extracted = ExtractedBirthCertificate(
            birthRegNo = "19891915450001694",
            dob = "০১/০১/১৯৮৯",
            nameBn = "মোঃ দেলোয়ার হোসেন"
        )
        val matched = SurveyBirthCertScanEvaluator.mergePreScanBarcodeHints(
            extracted = extracted,
            preHints = BirthCertBarcodeHints(
                barcodeBrn17 = "19891915450001694",
                qrVerifyUrl = "https://everify.bdris.gov.bd/ubrn/19891915450001694"
            ),
            darkThemeDetected = true
        )
        assertTrue(matched.isBarcodeVerified)
        assertFalse(matched.hasBarcodeMismatch)
        assertTrue(matched.darkThemeDetected)
        assertEquals("https://everify.bdris.gov.bd/ubrn/19891915450001694", matched.qrVerifyUrl)

        val mismatched = SurveyBirthCertScanEvaluator.mergePreScanBarcodeHints(
            extracted = extracted,
            preHints = BirthCertBarcodeHints(barcodeBrn17 = "20026112358134941")
        )
        assertEquals("19891915450001694", mismatched.birthRegNo)
        assertFalse(mismatched.isBarcodeVerified)
        assertTrue(mismatched.hasBarcodeMismatch)
        assertTrue(mismatched.confidenceNotes.any { it.contains("20026112358134941") })
    }
}

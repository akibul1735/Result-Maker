package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PdfEmailHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `sanitizePdfFileName normalizes whitespace removes illegal characters and avoids duplicate pdf suffix`() {
        assertEquals(
            "বার্ষিক_ফলাফল_-পঞ্চম_শ্রেণি.pdf",
            PdfEmailHelper.sanitizePdfFileName("  বার্ষিক/ফলাফল: পঞ্চম*শ্রেণি.PDF  ")
        )
        assertEquals(
            "Report-Class_5.pdf",
            PdfEmailHelper.sanitizePdfFileName("Report   Class\t5.pdf")
        )
        assertEquals(
            "document.pdf",
            PdfEmailHelper.sanitizePdfFileName("   ///::.pdf  ")
        )
        assertEquals(
            "admit.pdf",
            PdfEmailHelper.sanitizePdfFileName("", fallbackStem = "admit")
        )
    }

    @Test
    fun `buildPdfEmailSubject appends school name when present and handles blank title`() {
        assertEquals(
            "প্রবেশপত্র (তৃতীয় শ্রেণি) — কাজীপাড়া সরকারি প্রাথমিক বিদ্যালয়",
            PdfEmailHelper.buildPdfEmailSubject(
                titleBn = " প্রবেশপত্র (তৃতীয় শ্রেণি) ",
                schoolName = " কাজীপাড়া সরকারি প্রাথমিক বিদ্যালয় "
            )
        )
        assertEquals(
            "ফলাফল কার্ড",
            PdfEmailHelper.buildPdfEmailSubject(titleBn = "ফলাফল কার্ড", schoolName = "   ")
        )
        assertEquals(
            "PDF নথি — স্কুল",
            PdfEmailHelper.buildPdfEmailSubject(titleBn = "  ", schoolName = "স্কুল")
        )
    }

    @Test
    fun `buildPdfEmailBody filters empty detail lines and appends school footer`() {
        val body = PdfEmailHelper.buildPdfEmailBody(
            titleBn = "টেবুলেশন শিট",
            detailLines = listOf("  শ্রেণি: পঞ্চম  ", "   ", "শিক্ষাবর্ষ: ২০২৬"),
            schoolName = "আদর্শ সরকারি প্রাথমিক বিদ্যালয়"
        )
        val expected = listOf(
            "সংযুক্ত PDF: টেবুলেশন শিট",
            "শ্রেণি: পঞ্চম",
            "শিক্ষাবর্ষ: ২০২৬",
            "",
            "আদর্শ সরকারি প্রাথমিক বিদ্যালয়"
        ).joinToString("\n")
        assertEquals(expected, body)

        val minimalBody = PdfEmailHelper.buildPdfEmailBody(
            titleBn = " ",
            detailLines = emptyList(),
            schoolName = ""
        )
        assertEquals("সংযুক্ত PDF: নথি", minimalBody)
    }

    @Test
    fun `cleanExpiredCachedEmailPdfs deletes stale files while keeping fresh and excluded files`() {
        val dir = tempFolder.newFolder("email_pdfs")
        val nowMs = 1_000_000_000L
        val maxAgeMs = 100_000L

        val staleFile = File(dir, "stale.pdf").apply {
            writeText("old")
            setLastModified(nowMs - maxAgeMs - 5_000L)
        }
        val excludedStaleFile = File(dir, "current.pdf").apply {
            writeText("keep")
            setLastModified(nowMs - maxAgeMs - 50_000L)
        }
        val freshFile = File(dir, "fresh.pdf").apply {
            writeText("new")
            setLastModified(nowMs - 10_000L)
        }
        val nestedDir = File(dir, "subdir").apply { mkdirs() }

        PdfEmailHelper.cleanExpiredCachedEmailPdfs(
            dir = dir,
            nowMs = nowMs,
            maxAgeMs = maxAgeMs,
            excludeFileName = "current.pdf"
        )

        assertFalse("Expired file should be deleted", staleFile.exists())
        assertTrue("Excluded file should be preserved", excludedStaleFile.exists())
        assertTrue("Fresh file should be preserved", freshFile.exists())
        assertTrue("Subdirectory should not be deleted", nestedDir.exists())
    }
}

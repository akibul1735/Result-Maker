package com.kgps.result.ui.screens

import com.kgps.result.CsvImportAssistant
import com.kgps.result.CsvImportModule
import com.kgps.result.CsvPromptConfig
import com.kgps.result.Settings
import com.kgps.result.defaultSelectedColumnKeys
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class ExternalAiBridgeHelperTest {

    @Test
    fun `looksLikeExtractableTableOrCsv ignores blank text and unedited copied prompt`() {
        val cfg = CsvPromptConfig(
            module = CsvImportModule.SUBJECT_ALL_TERMS,
            targetCls = 3,
            selectedSubjectKeys = setOf("BAN"),
            selectedColumnKeys = defaultSelectedColumnKeys(
                module = CsvImportModule.SUBJECT_ALL_TERMS,
                targetCls = 3,
                targetTerm = 1,
                customFields = emptyList(),
                selectedSubjects = setOf("BAN")
            )
        )
        val prompt = CsvImportAssistant.buildAiPrompt(cfg, Settings())

        assertFalse(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv("", prompt))
        assertFalse(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv("শুধু একটি সাধারণ টেক্সট", prompt))
        assertFalse(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv(prompt, prompt))
        assertFalse(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv(prompt, ""))
    }

    @Test
    fun `looksLikeExtractableTableOrCsv accepts extracted fenced csv and markdown tables`() {
        val aiFencedOutput = """
            ```csv
            roll,name,BAN_1_CONT,BAN_1_WR
            1,রাফি,28,62
            2,সাদিয়া,29,65
            ```
        """.trimIndent()
        assertTrue(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv(aiFencedOutput, "prompt"))

        val aiMarkdownTable = """
            | roll | name | BAN_1_CONT |
            | --- | --- | --- |
            | 1 | রাফি | 28 |
            | 2 | সাদিয়া | 29 |
        """.trimIndent()
        assertTrue(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv(aiMarkdownTable, "prompt"))
    }

    @Test
    fun `cleanupOldCacheFiles removes expired share and scan images while keeping fresh and unrelated files`() {
        val tmpDir = createTempDirectory("ai_bridge_cache_test").toFile()
        try {
            val now = 10_000_000L
            val staleShare = File(tmpDir, "csv_ai_share_100.jpg").apply {
                writeText("old")
                setLastModified(now - 7_200_000L)
            }
            val freshShare = File(tmpDir, "csv_ai_share_200.jpg").apply {
                writeText("new")
                setLastModified(now - 60_000L)
            }
            val staleScan = File(tmpDir, "csv_sheet_scan_100.jpg").apply {
                writeText("old")
                setLastModified(now - 5_000_000L)
            }
            val unrelatedOld = File(tmpDir, "keep_other.dat").apply {
                writeText("other")
                setLastModified(now - 7_200_000L)
            }

            ExternalAiBridgeHelper.cleanupOldCacheFiles(tmpDir, nowMs = now, maxAgeMs = 3_600_000L)

            assertFalse(staleShare.exists())
            assertFalse(staleScan.exists())
            assertTrue(freshShare.exists())
            assertTrue(unrelatedOld.exists())
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun `buildPromptWithPhotoCount adds multi-page guidance only for 2 or more photos`() {
        val cfg = CsvPromptConfig(
            module = CsvImportModule.TERM_MARKS,
            targetCls = 4,
            targetTerm = 1
        )
        val basePrompt = CsvImportAssistant.buildAiPrompt(cfg, Settings())

        assertTrue(ExternalAiBridgeHelper.buildPromptWithPhotoCount(basePrompt, 0) == basePrompt)
        assertTrue(ExternalAiBridgeHelper.buildPromptWithPhotoCount(basePrompt, 1) == basePrompt)

        val multiPrompt = ExternalAiBridgeHelper.buildPromptWithPhotoCount(basePrompt, 3)
        assertTrue(multiPrompt.contains("মোট ৩টি পাতার ছবি সংযুক্ত আছে"))
        assertTrue(multiPrompt.contains(basePrompt))
        assertFalse(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv(multiPrompt, multiPrompt))
        assertFalse(ExternalAiBridgeHelper.looksLikeExtractableTableOrCsv(multiPrompt, ""))
    }
}

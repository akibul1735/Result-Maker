package com.kgps.result.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiPageScanQueueTest {

    private fun makeSheet(
        cls: Int = 3,
        term: Int = 1,
        subKey: String = "MATH",
        rolls: List<Int>,
        workingDays: Map<Int, String> = emptyMap(),
        warnings: List<String> = emptyList()
    ): ExtractedClassSheet {
        return ExtractedClassSheet(
            cls = cls,
            term = term,
            subKey = subKey,
            scope = ClassSheetImportScope.BOTH,
            sheetKind = ClassSheetKind.SINGLE_TERM_MARKS,
            summary = "test",
            rows = rolls.map { r ->
                ScannedStudentRow(
                    id = "row_${cls}_${subKey}_$r",
                    rollText = r.toString(),
                    name = "শিক্ষার্থী $r",
                    marksText = mapOf("WR" to "40"),
                    sheetContinuousTotal = "25",
                    sheetGrandTotal = "65"
                )
            },
            warnings = warnings,
            sharedWorkingDaysByTerm = workingDays
        )
    }

    @Test
    fun `mergeExtractedClassSheets combines pages and sorts naturally by roll`() {
        val page2 = makeSheet(rolls = listOf(22, 21))
        val page1 = makeSheet(rolls = listOf(2, 1))
        val page3 = makeSheet(rolls = listOf(31))

        val merged = MultiPageScanQueue.mergeExtractedClassSheets(
            listOf(1 to page1, 2 to page2, 3 to page3)
        )
        assertNotNull(merged)
        assertEquals(listOf("1", "2", "21", "22", "31"), merged!!.rows.map { it.rollText })
        assertTrue(merged.warnings.isEmpty())
    }

    @Test
    fun `mergeExtractedClassSheets adds mismatch warning when a page has different subject or class`() {
        val page1 = makeSheet(cls = 3, term = 1, subKey = "MATH", rolls = listOf(1, 2))
        val page2Wrong = makeSheet(cls = 4, term = 1, subKey = "BAN", rolls = listOf(3))

        val merged = MultiPageScanQueue.mergeExtractedClassSheets(
            listOf(1 to page1, 2 to page2Wrong)
        )
        assertNotNull(merged)
        assertEquals(3, merged!!.rows.size)
        assertTrue(merged.warnings.any { it.contains("সতর্কতা") && it.contains("পাতা ২") })
    }
}

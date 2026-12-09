package com.kgps.result.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiPageScanGroupingTest {

    private fun makeSheet(
        cls: Int,
        term: Int,
        subKey: String,
        rolls: List<Int>,
        kind: ClassSheetKind = ClassSheetKind.SINGLE_TERM_MARKS
    ): ExtractedClassSheet {
        return ExtractedClassSheet(
            cls = cls,
            term = term,
            subKey = subKey,
            summary = "Test summary",
            sheetKind = kind,
            rows = rolls.map { roll ->
                ScannedStudentRow(
                    id = "r_${cls}_${subKey}_$roll",
                    rollText = roll.toString(),
                    name = "Student $roll",
                    marksText = emptyMap()
                )
            }
        )
    }

    private fun makePage(id: String, sheet: ExtractedClassSheet): QueuedScanPage {
        return QueuedScanPage(
            id = id,
            sourceCachePath = "/tmp/$id.jpg",
            originalCachePath = "/tmp/${id}_orig.jpg",
            status = QueuedPageStatus.DONE,
            extractedClassSheet = sheet
        )
    }

    @Test
    fun `same class term subject pages merge into a single roll-sorted group`() {
        val pages = listOf(
            makePage("p1", makeSheet(cls = 3, term = 1, subKey = "BAN", rolls = listOf(10, 12))),
            makePage("p2", makeSheet(cls = 3, term = 1, subKey = "BAN", rolls = listOf(1, 2)))
        )

        val groups = MultiPageScanQueue.groupExtractedClassSheets(pages)
        assertEquals(1, groups.size)
        val group = groups.single()
        assertEquals(listOf("p1", "p2"), group.pageIds)
        assertEquals(listOf(1, 2), group.pageNumbers)
        assertEquals(listOf("1", "2", "10", "12"), group.sheet.rows.map { it.rollText })
    }

    @Test
    fun `different class and subject pages form separate groups and preserve edits and saved flags`() {
        val p1 = makePage("p1", makeSheet(cls = 3, term = 1, subKey = "BAN", rolls = listOf(1, 2)))
        val p2 = makePage("p2", makeSheet(cls = 4, term = 1, subKey = "MATH", rolls = listOf(5)))
        val p3 = makePage("p3", makeSheet(cls = 3, term = 1, subKey = "BAN", rolls = listOf(3)))
        val p4 = makePage("p4", makeSheet(cls = 3, term = 1, subKey = "ENG", rolls = listOf(1)))

        val initialGroups = MultiPageScanQueue.groupExtractedClassSheets(listOf(p1, p2, p3))
        assertEquals(2, initialGroups.size)

        val banGroup = initialGroups[0]
        val mathGroup = initialGroups[1]
        assertEquals(3, banGroup.sheet.cls)
        assertEquals("BAN", banGroup.sheet.subKey)
        assertEquals(listOf("1", "2", "3"), banGroup.sheet.rows.map { it.rollText })
        assertEquals(listOf(1, 3), banGroup.pageNumbers)

        assertEquals(4, mathGroup.sheet.cls)
        assertEquals("MATH", mathGroup.sheet.subKey)
        assertEquals(listOf("5"), mathGroup.sheet.rows.map { it.rollText })
        assertEquals(listOf(2), mathGroup.pageNumbers)

        // Simulate user editing & saving group 1 before page 4 finishes scanning
        val editedExisting = listOf(
            banGroup.copy(
                isSaved = true,
                savedSummaryBn = "৩য় বাংলা",
                sheet = banGroup.sheet.copy(summary = "Custom edited summary")
            ),
            mathGroup
        )
        val afterP4 = MultiPageScanQueue.groupExtractedClassSheets(
            pages = listOf(p1, p2, p3, p4),
            existingGroups = editedExisting
        )
        assertEquals(3, afterP4.size)
        assertTrue(afterP4[0].isSaved)
        assertEquals("Custom edited summary", afterP4[0].sheet.summary)
        assertFalse(afterP4[1].isSaved)
        assertEquals("ENG", afterP4[2].sheet.subKey)
    }
}

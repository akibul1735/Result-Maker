package com.kgps.result.ui.screens

import com.kgps.result.CsvRowStatus
import com.kgps.result.CsvValidatedRow
import com.kgps.result.Repo
import com.kgps.result.Student
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.ui.components.MIN_TABLE_ZOOM
import com.kgps.result.ui.components.findBestMatchingStudentByName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactUnifiedReviewLogicTest {

    private fun stu(cls: Int, roll: Int, name: String) = Student(
        id = "c${cls}_r$roll",
        cls = cls,
        roll = roll,
        name = name,
        guardian = "",
        village = "",
        union = "",
        post = "",
        upazila = "",
        district = "",
        mobile = "",
        religion = "ইসলাম",
        m = emptyMap(),
        x = emptyMap()
    )

    @Test
    fun fuzzyStudentMatch_findsCloseBengaliNameInSameClassOnly() {
        val existing = listOf(
            stu(3, 4, "আব্দুর রহমান"),
            stu(3, 9, "সুমাইয়া আক্তার"),
            stu(4, 2, "তানভীর আহমেদ")
        )

        val exact = findBestMatchingStudentByName(3, "আব্দুর রহমান", existing)
        assertNotNull(exact)
        assertEquals(4, exact!!.roll)

        val fuzzy = findBestMatchingStudentByName(3, "সুমাইয়া আকতার", existing)
        assertNotNull(fuzzy)
        assertEquals(9, fuzzy!!.roll)

        val wrongClass = findBestMatchingStudentByName(3, "তানভীর আহমেদ", existing)
        assertNull(wrongClass)

        val excluded = findBestMatchingStudentByName(3, "আব্দুর রহমান", existing, excludeRoll = 4)
        assertNull(excluded)
    }

    @Test
    fun nextFreeRoll_skipsBothExistingAndSheetRolls() {
        val existing = listOf(
            stu(2, 1, "ক"),
            stu(2, 2, "খ"),
            stu(2, 4, "ঘ")
        )
        val rows = listOf(
            ScannedStudentRow(rollText = "৩", name = "গ", marksText = emptyMap()),
            ScannedStudentRow(rollText = "5", name = "ঙ", marksText = emptyMap())
        )
        val free = findNextFreeRollForClass(cls = 2, existingStudents = existing, sheetRows = rows)
        assertEquals(6, free)
    }

    @Test
    fun buildEditableCsvColumns_ordersCoreFieldsFirstAndExcludesSkipped() {
        val cols = listOf(
            Repo.CsvColMapping(0, "মন্তব্য", emptyList(), false, "skip", "", ""),
            Repo.CsvColMapping(1, "গ্রাম", emptyList(), false, "standard", "village", ""),
            Repo.CsvColMapping(2, "নাম", emptyList(), false, "standard", "name", ""),
            Repo.CsvColMapping(3, "বাংলা মোট", emptyList(), false, "mark", "BAN_1_TOTAL", ""),
            Repo.CsvColMapping(4, "রোল", emptyList(), false, "standard", "roll", "")
        )

        val specs = buildEditableCsvColumns(cols)
        assertEquals(listOf("রোল", "নাম", "বাংলা (১ম) · মোট", "গ্রাম"), specs.map { it.labelBn })
        assertEquals(listOf(true, false), listOf(specs[2].isNumeric, specs[3].isNumeric))
    }

    @Test
    fun computeCsvRowCompactSummary_showsAllScannedFieldsAndComputesTotalWithoutDoubleCounting() {
        val cols = listOf(
            Repo.CsvColMapping(0, "রোল", emptyList(), false, "standard", "roll", ""),
            Repo.CsvColMapping(1, "নাম", emptyList(), false, "standard", "name", ""),
            Repo.CsvColMapping(2, "পাঠ্যপুস্তক", emptyList(), false, "mark", "BAN_1_TB", ""),
            Repo.CsvColMapping(3, "সক্রিয়তা", emptyList(), false, "mark", "BAN_1_ACT", ""),
            Repo.CsvColMapping(4, "ধারাবাহিক", emptyList(), false, "mark", "BAN_1_CONT", ""),
            Repo.CsvColMapping(5, "সামষ্টিক", emptyList(), false, "mark", "BAN_1_WR", ""),
            Repo.CsvColMapping(6, "ইংরেজি মোট", emptyList(), false, "mark", "ENG_1_TOTAL", ""),
            Repo.CsvColMapping(7, "উপস্থিতি", emptyList(), false, "text", "PRES_1", ""),
            Repo.CsvColMapping(8, "গ্রাম", emptyList(), false, "standard", "village", "")
        )
        val extraSpecs = buildEditableCsvColumns(cols).filterNot {
            it.targetType == "standard" && (it.targetKey == "roll" || it.targetKey == "name" || it.targetKey == "cls")
        }
        val row = CsvValidatedRow(
            dataRowIndex = 0,
            lineNumber = 2,
            status = CsvRowStatus.VALID,
            isUpdate = false,
            resolvedCls = 3,
            resolvedRoll = 1,
            resolvedName = "রহিম",
            parsedMarksCount = 5,
            parsedFieldsPreview = "...",
            messages = emptyList(),
            rawCells = listOf("1", "রহিম", "10", "10", "40", "45", "90", "35", "মধুপুর")
        )

        val summary = computeCsvRowCompactSummary(row, extraSpecs)
        // All 7 non-core scanned fields must be present (never truncated at 3)
        assertEquals(7, summary.fieldChips.size)
        // BAN uses CONT(40) + WR(45) = 85 (ignoring TB/ACT so no double count) + ENG_1_TOTAL(90) = 175
        assertEquals(listOf("মোট: ১৭৫"), summary.totalBadges)
    }

    @Test
    fun computeCsvRowCompactSummary_multiTermShowsPerTermTotalsAndGrandTotal() {
        val cols = listOf(
            Repo.CsvColMapping(0, "১ম ধারাবাহিক", emptyList(), false, "mark", "BAN_1_CONT", ""),
            Repo.CsvColMapping(1, "১ম সামষ্টিক", emptyList(), false, "mark", "BAN_1_WR", ""),
            Repo.CsvColMapping(2, "২য় ধারাবাহিক", emptyList(), false, "mark", "BAN_2_CONT", ""),
            Repo.CsvColMapping(3, "২য় সামষ্টিক", emptyList(), false, "mark", "BAN_2_WR", "")
        )
        val extraSpecs = buildEditableCsvColumns(cols)
        val row = CsvValidatedRow(
            dataRowIndex = 0,
            lineNumber = 2,
            status = CsvRowStatus.VALID,
            isUpdate = false,
            resolvedCls = 1,
            resolvedRoll = 2,
            resolvedName = "করিম",
            parsedMarksCount = 4,
            parsedFieldsPreview = "...",
            messages = emptyList(),
            rawCells = listOf("38", "40", "49", "41")
        )

        val summary = computeCsvRowCompactSummary(row, extraSpecs)
        assertEquals(4, summary.fieldChips.size)
        assertTrue(summary.totalBadges.contains("১ম মোট: ৭৮"))
        assertTrue(summary.totalBadges.contains("২য় মোট: ৯০"))
        assertTrue(summary.totalBadges.contains("সর্বমোট: ১৬৮"))
    }

    @Test
    fun computeCsvRowStructuredSummary_autoCalculatesContFromBreakdownAndTotalForSingleTerm() {
        val cols = listOf(
            Repo.CsvColMapping(0, "পাঠ্যপুস্তক", emptyList(), false, "mark", "BAN_1_TB", ""),
            Repo.CsvColMapping(1, "সক্রিয়তা", emptyList(), false, "mark", "BAN_1_ACT", ""),
            Repo.CsvColMapping(2, "ভাষাদক্ষতা", emptyList(), false, "mark", "BAN_1_LANG", ""),
            Repo.CsvColMapping(3, "ক্লাস টেস্ট", emptyList(), false, "mark", "BAN_1_CT", ""),
            Repo.CsvColMapping(4, "সামষ্টিক", emptyList(), false, "mark", "BAN_1_WR", "")
        )
        val extraSpecs = buildEditableCsvColumns(cols)
        val row = CsvValidatedRow(
            dataRowIndex = 0,
            lineNumber = 2,
            status = CsvRowStatus.VALID,
            isUpdate = false,
            resolvedCls = 1,
            resolvedRoll = 1,
            resolvedName = "মীম",
            parsedMarksCount = 5,
            parsedFieldsPreview = "...",
            messages = emptyList(),
            rawCells = listOf("10", "10", "10", "8", "42")
        )

        val summary = computeCsvRowStructuredSummary(row, extraSpecs)
        assertEquals(1, summary.markRows.size)
        val mRow = summary.markRows.first()
        assertEquals(4, mRow.breakdownItems.size)
        assertEquals(listOf("ধারা.", "সাম.", "মোট"), mRow.cells.map { it.label })
        // ধারা. = 10+10+10+8 = 38 (auto), সাম. = 42, মোট = 80 (auto)
        assertEquals(listOf("৩৮", "৪২", "৮০"), mRow.cells.map { it.value })
        assertTrue(mRow.cells[0].isAutoCalculated)
        assertTrue(mRow.cells[2].isAutoCalculated)
        assertEquals(80.0, mRow.rowTotal!!, 0.001)
    }

    @Test
    fun computeCsvRowStructuredSummary_threeTermsAlignsAllThreeTermsAndCalculatesTotals() {
        val cols = listOf(
            Repo.CsvColMapping(0, "১ম ধারাবাহিক", emptyList(), false, "mark", "BAN_1_CONT", ""),
            Repo.CsvColMapping(1, "১ম সামষ্টিক", emptyList(), false, "mark", "BAN_1_WR", ""),
            Repo.CsvColMapping(2, "২য় ধারাবাহিক", emptyList(), false, "mark", "BAN_2_CONT", ""),
            Repo.CsvColMapping(3, "২য় সামষ্টিক", emptyList(), false, "mark", "BAN_2_WR", ""),
            Repo.CsvColMapping(4, "৩য় ধারাবাহিক", emptyList(), false, "mark", "BAN_3_CONT", ""),
            Repo.CsvColMapping(5, "৩য় সামষ্টিক", emptyList(), false, "mark", "BAN_3_WR", "")
        )
        val extraSpecs = buildEditableCsvColumns(cols)
        val row = CsvValidatedRow(
            dataRowIndex = 0,
            lineNumber = 2,
            status = CsvRowStatus.VALID,
            isUpdate = false,
            resolvedCls = 1,
            resolvedRoll = 5,
            resolvedName = "আদিবা",
            parsedMarksCount = 4,
            parsedFieldsPreview = "...",
            messages = emptyList(),
            rawCells = listOf("38", "40", "49", "41", "", "")
        )

        val summary = computeCsvRowStructuredSummary(row, extraSpecs)
        assertEquals(3, summary.markRows.size)
        assertEquals(listOf("১ম", "২য়", "৩য়"), summary.markRows.map { it.badgeText })
        assertEquals(listOf("৩৮", "৪০", "৭৮"), summary.markRows[0].cells.map { it.value })
        assertEquals(listOf("৪৯", "৪১", "৯০"), summary.markRows[1].cells.map { it.value })
        assertEquals(listOf("—", "—", "—"), summary.markRows[2].cells.map { it.value })
        assertEquals(listOf("সর্বমোট: ১৬৮"), summary.grandTotalBadges)
    }

    @Test
    fun computeCsvRowStructuredSummary_traitsAndWorkingDaysUseFallbackAndOrder() {
        val cols = listOf(
            Repo.CsvColMapping(0, "১ম উপস্থিতি", emptyList(), false, "text", "PRES_1", ""),
            Repo.CsvColMapping(1, "১ম সহপাঠ", emptyList(), false, "text", "ACT_1", ""),
            Repo.CsvColMapping(2, "১ম শৃঙ্খলা", emptyList(), false, "text", "DISC_1", ""),
            Repo.CsvColMapping(3, "১ম আচরণ", emptyList(), false, "text", "COND_1", ""),
            Repo.CsvColMapping(4, "২য় উপস্থিতি", emptyList(), false, "text", "PRES_2", ""),
            Repo.CsvColMapping(5, "২য় সহপাঠ", emptyList(), false, "text", "ACT_2", ""),
            Repo.CsvColMapping(6, "২য় শৃঙ্খলা", emptyList(), false, "text", "DISC_2", ""),
            Repo.CsvColMapping(7, "২য় আচরণ", emptyList(), false, "text", "COND_2", ""),
            Repo.CsvColMapping(8, "১ম কার্যদিবস", emptyList(), false, "text", "DAYS_1", "")
        )
        val extraSpecs = buildEditableCsvColumns(cols)
        val row = CsvValidatedRow(
            dataRowIndex = 0,
            lineNumber = 2,
            status = CsvRowStatus.VALID,
            isUpdate = false,
            resolvedCls = 2,
            resolvedRoll = 3,
            resolvedName = "সুমাইয়া",
            parsedMarksCount = 0,
            parsedFieldsPreview = "...",
            messages = emptyList(),
            rawCells = listOf("32", "উত্তম", "ভালো", "উত্তম", "38", "ভালো", "ভালো", "উত্তম", "")
        )

        val summary = computeCsvRowStructuredSummary(
            row = row,
            extraSpecs = extraSpecs,
            sharedWorkingDaysByTerm = mapOf(1 to "35", 2 to "40")
        )
        assertEquals(listOf(1 to "35", 2 to "40"), summary.workingDaysByTerm)
        assertEquals(2, summary.traitRows.size)
        assertEquals(listOf("উপস্থিতি", "সক্রিয়তা", "শৃঙ্খলা", "আচরণ"), summary.traitRows[0].cells.map { it.label })
        assertEquals(listOf("৩২", "উত্তম", "ভালো", "উত্তম"), summary.traitRows[0].cells.map { it.value })
        assertEquals(listOf("৩৮", "ভালো", "ভালো", "উত্তম"), summary.traitRows[1].cells.map { it.value })
    }

    @Test
    fun minTableZoom_isFiftyPercent() {
        assertEquals(0.50f, MIN_TABLE_ZOOM, 0.001f)
    }
}

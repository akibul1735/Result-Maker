package com.kgps.result.ui.screens

import com.kgps.result.Repo
import com.kgps.result.Student
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.ui.components.findBestMatchingStudentByName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
}

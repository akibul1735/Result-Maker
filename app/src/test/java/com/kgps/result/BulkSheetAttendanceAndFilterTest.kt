package com.kgps.result.ui.screens

import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.Student
import com.kgps.result.mk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkSheetAttendanceAndFilterTest {

    private val settings = DEFAULT_SETTINGS.copy(
        school = "কদমবাড়ি সরকারি প্রাথমিক বিদ্যালয়",
        year = "২০২৬"
    )

    @Test
    fun studentThreeTermAttendanceComputesTotalsAveragesAndRateWithBengaliDigits() {
        val student = Student(
            id = "s1",
            cls = 5,
            roll = 1,
            name = "রাফি",
            x = mapOf(
                "DAYS_1" to "৬০",
                "PRES_1" to "৫৪",
                "DAYS_2" to "60",
                "PRES_2" to "48",
                "DAYS_3" to "৮০",
                "PRES_3" to "78"
            )
        )

        val summary = BulkSheetAttendanceCalc.computeStudentAttendance(student)
        assertEquals(200.0, summary.totalDays!!, 0.001)
        assertEquals(180.0, summary.totalPresent!!, 0.001)
        assertEquals(3, summary.enteredDaysTerms)
        assertEquals(3, summary.enteredPresentTerms)
        assertEquals(60.0, summary.avgPresentPerTerm!!, 0.001)
        assertEquals(90.0, summary.overallRatePct!!, 0.001)
        assertEquals(90.0, summary.termEntry(1).ratePct!!, 0.001)
        assertEquals(80.0, summary.termEntry(2).ratePct!!, 0.001)
        assertFalse(summary.hasInvalidTerm)
    }

    @Test
    fun studentThreeTermAttendanceHandlesPartialBlankZeroAndOverMax() {
        val partial = Student(
            id = "s2",
            cls = 5,
            roll = 2,
            name = "মীম",
            x = mapOf(
                "DAYS_1" to "50",
                "PRES_1" to "40",
                "DAYS_2" to "0",
                "PRES_2" to "0",
                "DAYS_3" to "60",
                "PRES_3" to "70" // over working days -> flagged invalid, rate capped to 60
            )
        )
        val summary = BulkSheetAttendanceCalc.computeStudentAttendance(partial)
        assertNull(summary.termEntry(2).ratePct)
        assertTrue(summary.termEntry(3).isInvalid)
        assertTrue(summary.hasInvalidTerm)
        // Matched: (40 + 60) / (50 + 60) = 100 / 110
        assertEquals((100.0 / 110.0) * 100.0, summary.overallRatePct!!, 0.001)
        // Average over 3 entered present terms: (40 + 0 + 70) / 3
        assertEquals(110.0 / 3.0, summary.avgPresentPerTerm!!, 0.001)

        val empty = Student(id = "s3", cls = 5, roll = 3, name = "সুমন")
        val emptySummary = BulkSheetAttendanceCalc.computeStudentAttendance(empty)
        assertNull(emptySummary.totalDays)
        assertNull(emptySummary.totalPresent)
        assertNull(emptySummary.avgPresentPerTerm)
        assertNull(emptySummary.overallRatePct)
    }

    @Test
    fun classAndSchoolAttendanceSummariesAggregateCorrectly() {
        val c1Students = listOf(
            Student(id = "c1_1", cls = 1, roll = 1, name = "অ", x = mapOf("DAYS_1" to "50", "PRES_1" to "50", "DAYS_2" to "50", "PRES_2" to "40")),
            Student(id = "c1_2", cls = 1, roll = 2, name = "আ", x = mapOf("DAYS_1" to "50", "PRES_1" to "30"))
        )
        val c2Students = listOf(
            Student(id = "c2_1", cls = 2, roll = 1, name = "ই", x = mapOf("DAYS_1" to "100", "PRES_1" to "80"))
        )

        val c1 = BulkSheetAttendanceCalc.computeClassAttendance(1, c1Students, settings)
        val c2 = BulkSheetAttendanceCalc.computeClassAttendance(2, c2Students, settings)
        val school = BulkSheetAttendanceCalc.computeSchoolAttendanceTotal(listOf(c1, c2))

        assertEquals(2, c1.studentCount)
        assertEquals(40.0, c1.termEntry(1).avgPresentPerStudent!!, 0.001)
        assertEquals(80.0, c1.termEntry(1).ratePct!!, 0.001)
        assertEquals(80.0, c1.termEntry(2).ratePct!!, 0.001)
        assertNull(c1.termEntry(3).ratePct)
        assertEquals(150.0, c1.totalDays, 0.001)
        assertEquals(120.0, c1.totalPresent, 0.001)
        assertEquals(80.0, c1.overallRatePct!!, 0.001)

        assertEquals(3, school.studentCount)
        assertEquals(250.0, school.totalDays, 0.001)
        assertEquals(200.0, school.totalPresent, 0.001)
        assertEquals(80.0, school.overallRatePct!!, 0.001)
        assertEquals(50.0, school.avgPresentPerStudentPerTerm!!, 0.001) // 200 / 4 slots
    }

    @Test
    fun valueFilterSortsHighLowAndLowHighWithNullsLastAndRollTieBreak() {
        val s1 = Student(id = "1", cls = 5, roll = 1, name = "ক")
        val s2 = Student(id = "2", cls = 5, roll = 2, name = "খ", m = mapOf(mk("BAN", 1, "TOTAL") to 80.0))
        val s3 = Student(id = "3", cls = 5, roll = 3, name = "গ", m = mapOf(mk("BAN", 1, "TOTAL") to 95.0))
        val s4 = Student(id = "4", cls = 5, roll = 4, name = "ঘ", m = mapOf(mk("BAN", 1, "TOTAL") to 80.0))
        val s5 = Student(id = "5", cls = 5, roll = 5, name = "ঙ", m = mapOf(mk("BAN", 1, "TOTAL") to 45.0))
        val list = listOf(s1, s2, s3, s4, s5)

        val highLow = applyValueFilterAndSort(
            items = list,
            filter = SheetValueFilterState(sortOrder = SheetSortOrder.HIGH_TO_LOW),
            tieBreakKey = { it.roll }
        ) { it.m[mk("BAN", 1, "TOTAL")] }
        assertEquals(listOf(3, 2, 4, 5, 1), highLow.map { it.roll })

        val lowHigh = applyValueFilterAndSort(
            items = list,
            filter = SheetValueFilterState(sortOrder = SheetSortOrder.LOW_TO_HIGH),
            tieBreakKey = { it.roll }
        ) { it.m[mk("BAN", 1, "TOTAL")] }
        assertEquals(listOf(5, 2, 4, 3, 1), lowHigh.map { it.roll })
    }

    @Test
    fun valueFilterAppliesInclusiveMinMaxWithBengaliDigitsAndExcludesBlank() {
        val items = listOf(
            Student(id = "1", cls = 5, roll = 1, name = "ক"),
            Student(id = "2", cls = 5, roll = 2, name = "খ", m = mapOf(mk("MAT", 1, "TOTAL") to 39.9)),
            Student(id = "3", cls = 5, roll = 3, name = "গ", m = mapOf(mk("MAT", 1, "TOTAL") to 40.0)),
            Student(id = "4", cls = 5, roll = 4, name = "ঘ", m = mapOf(mk("MAT", 1, "TOTAL") to 80.0)),
            Student(id = "5", cls = 5, roll = 5, name = "ঙ", m = mapOf(mk("MAT", 1, "TOTAL") to 80.5))
        )

        val range = SheetValueFilterState(minText = "৪০", maxText = "৮০", sortOrder = SheetSortOrder.HIGH_TO_LOW)
        assertTrue(range.isRangeActive)
        assertFalse(range.isInvalidRange)
        val filtered = applyValueFilterAndSort(items, range, { it.roll }) { it.m[mk("MAT", 1, "TOTAL")] }
        assertEquals(listOf(4, 3), filtered.map { it.roll })

        val minOnly = SheetValueFilterState(minText = "80")
        assertEquals(listOf(4, 5), applyValueFilterAndSort(items, minOnly, { it.roll }) { it.m[mk("MAT", 1, "TOTAL")] }.map { it.roll })

        val maxOnly = SheetValueFilterState(maxText = "40")
        assertEquals(listOf(2, 3), applyValueFilterAndSort(items, maxOnly, { it.roll }) { it.m[mk("MAT", 1, "TOTAL")] }.map { it.roll })

        val invalid = SheetValueFilterState(minText = "90", maxText = "50")
        assertTrue(invalid.isInvalidRange)
        assertFalse(invalid.isRangeActive)
        assertEquals(items.map { it.roll }, applyValueFilterAndSort(items, invalid, { it.roll }) { it.m[mk("MAT", 1, "TOTAL")] }.map { it.roll })
    }

    @Test
    fun sanitizeValueFilterResetsAcrossIncompatibleGroups() {
        val activeMarks = SheetValueFilterState(
            sortOrder = SheetSortOrder.HIGH_TO_LOW,
            metric = SheetValueMetric.PRIMARY_MARK,
            minText = "50",
            maxText = "90"
        )
        val sameGroup = sanitizeValueFilterForMode(activeMarks, "term_summary", groupChanged = false)
        assertEquals("50", sameGroup.minText)
        assertEquals(SheetSortOrder.HIGH_TO_LOW, sameGroup.sortOrder)

        val switchedToAtt = sanitizeValueFilterForMode(activeMarks, "three_term_attendance", groupChanged = true)
        assertEquals("", switchedToAtt.minText)
        assertEquals(SheetSortOrder.DEFAULT_ROLL, switchedToAtt.sortOrder)
        assertEquals(SheetValueMetric.ATT_RATE, switchedToAtt.metric)

        val switchedToTraits = sanitizeValueFilterForMode(activeMarks, "traits", groupChanged = true)
        assertFalse(switchedToTraits.isAnyActive)
    }

    @Test
    fun threeTermAttendanceRowFilterDetectsEmptyPartialZeroAndDefective() {
        val empty = Student(id = "e", cls = 3, roll = 1, name = "ক")
        val partial = Student(id = "p", cls = 3, roll = 2, name = "খ", x = mapOf("DAYS_1" to "50", "PRES_1" to "45"))
        val zero = Student(id = "z", cls = 3, roll = 3, name = "গ", x = mapOf("DAYS_1" to "50", "PRES_1" to "0", "DAYS_2" to "50", "PRES_2" to "40", "DAYS_3" to "50", "PRES_3" to "40"))
        val fullOk = Student(id = "f", cls = 3, roll = 4, name = "ঘ", x = mapOf("DAYS_1" to "50", "PRES_1" to "45", "DAYS_2" to "50", "PRES_2" to "48", "DAYS_3" to "50", "PRES_3" to "42"))

        assertTrue(matchesSheetRowFilter(empty, SheetRowFilter.EMPTY, "three_term_attendance", 1, "BAN", emptySet(), listOf(1, 2, 3), settings))
        assertTrue(matchesSheetRowFilter(partial, SheetRowFilter.PARTIAL, "three_term_attendance", 1, "BAN", emptySet(), listOf(1, 2, 3), settings))
        assertTrue(matchesSheetRowFilter(zero, SheetRowFilter.ZERO, "three_term_attendance", 1, "BAN", emptySet(), listOf(1, 2, 3), settings))
        assertFalse(matchesSheetRowFilter(fullOk, SheetRowFilter.DEFECTIVE, "three_term_attendance", 1, "BAN", emptySet(), listOf(1, 2, 3), settings))
    }
}

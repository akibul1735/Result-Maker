package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgeDateCalculatorEngineTest {

    @Test
    fun parseFlexibleDateAcceptsBanglaAndEnglishDigitsAndLegacyYears() {
        val bnDate = AgeDateCalculatorEngine.parseFlexibleDate("১৫/০৩/১৯৪৮")
        assertEquals(SimpleCalendarDate(1948, 3, 15), bnDate)
        val iso = AgeDateCalculatorEngine.parseFlexibleDate("2024-02-29")
        assertEquals(SimpleCalendarDate(2024, 2, 29), iso)
        assertNull(AgeDateCalculatorEngine.parseFlexibleDate("2023-02-29"))
        assertNull(AgeDateCalculatorEngine.parseFlexibleDate("32/01/2025"))
    }

    @Test
    fun epochDayAndWeekdayRoundTripAccurately() {
        val knownThursday = SimpleCalendarDate(1970, 1, 1)
        assertEquals(0L, AgeDateCalculatorEngine.toEpochDay(knownThursday))
        assertEquals(4, AgeDateCalculatorEngine.weekdayIndex(knownThursday))
        assertEquals("বৃহস্পতিবার", AgeDateCalculatorEngine.weekdayNameBn(knownThursday))

        val samples = listOf(
            SimpleCalendarDate(1952, 2, 21),
            SimpleCalendarDate(1971, 3, 26),
            SimpleCalendarDate(2000, 2, 29),
            SimpleCalendarDate(2024, 2, 29),
            SimpleCalendarDate(2026, 12, 20)
        )
        samples.forEach { d ->
            assertEquals(d, AgeDateCalculatorEngine.fromEpochDay(AgeDateCalculatorEngine.toEpochDay(d)))
        }
    }

    @Test
    fun diffExactComputesAgeBorrowingAndBangladeshFriSatWeekends() {
        val start = SimpleCalendarDate(2026, 1, 1) // Thursday
        val end = SimpleCalendarDate(2026, 1, 8)   // Thursday (7 days: 1 Fri + 1 Sat)
        val diff = AgeDateCalculatorEngine.diffExact(start, end, AgeCalcWeekendMode.FRI_SAT)
        assertEquals(7L, diff.totalDays)
        assertEquals(2L, diff.weekendDays)
        assertEquals(5L, diff.workingDays)

        val friOnly = AgeDateCalculatorEngine.diffExact(start, end, AgeCalcWeekendMode.FRI_ONLY)
        assertEquals(1L, friOnly.weekendDays)
        assertEquals(6L, friOnly.workingDays)

        val none = AgeDateCalculatorEngine.diffExact(start, end, AgeCalcWeekendMode.NONE)
        assertEquals(0L, none.weekendDays)
        assertEquals(7L, none.workingDays)

        val dob = SimpleCalendarDate(2020, 1, 31)
        val asOf = SimpleCalendarDate(2026, 3, 1)
        val age = AgeDateCalculatorEngine.diffExact(dob, asOf)
        assertEquals(6, age.years)
        assertEquals(0, age.months)
        assertEquals(29, age.days)
        assertFalse(age.swapped)

        val swapped = AgeDateCalculatorEngine.diffExact(asOf, dob)
        assertTrue(swapped.swapped)
        assertEquals(age.totalDays, swapped.totalDays)
    }

    @Test
    fun nextBirthdayHandlesLeapDayBirthdate() {
        val dob = SimpleCalendarDate(2020, 2, 29)
        val next = AgeDateCalculatorEngine.nextBirthday(dob, SimpleCalendarDate(2025, 2, 1))
        assertEquals(SimpleCalendarDate(2025, 2, 28), next.date)
        assertEquals(27L, next.daysRemaining)
        assertEquals(5, next.turningAge)

        val exactDay = AgeDateCalculatorEngine.nextBirthday(dob, SimpleCalendarDate(2024, 2, 29))
        assertTrue(exactDay.isToday)
        assertEquals(0L, exactDay.daysRemaining)
        assertEquals(4, exactDay.turningAge)
    }

    @Test
    fun shiftDateHandlesMonthEndClampingAndRetirement59Years() {
        val jan31 = SimpleCalendarDate(2025, 1, 31)
        val plus1m = AgeDateCalculatorEngine.shiftDate(jan31, 0, 1, 0, 0, subtract = false, today = jan31)
        assertEquals(SimpleCalendarDate(2025, 2, 28), plus1m.resultDate)

        val teacherDob = SimpleCalendarDate(1981, 7, 25)
        val ret = AgeDateCalculatorEngine.shiftDate(teacherDob, 59, 0, 0, 0, subtract = false, today = SimpleCalendarDate(2026, 1, 1))
        assertEquals(SimpleCalendarDate(2040, 7, 25), ret.resultDate)
    }

    @Test
    fun cutoffEligibilityAndValidWindowWorkCorrectly() {
        val cutoff = SimpleCalendarDate(2026, 1, 1)
        val ok = AgeDateCalculatorEngine.checkCutoffAge(SimpleCalendarDate(2020, 1, 1), cutoff, minYears = 6)
        assertEquals(CutoffStatus.ELIGIBLE, ok.status)
        assertEquals(SimpleCalendarDate(2020, 1, 1), ok.latestValidDob)

        val young = AgeDateCalculatorEngine.checkCutoffAge(SimpleCalendarDate(2020, 1, 11), cutoff, minYears = 6)
        assertEquals(CutoffStatus.TOO_YOUNG, young.status)
        assertEquals(10L, young.daysGapFromBoundary)

        val old = AgeDateCalculatorEngine.checkCutoffAge(
            SimpleCalendarDate(2012, 12, 20),
            cutoff,
            minYears = 10,
            maxYears = 13
        )
        assertEquals(CutoffStatus.TOO_OLD, old.status)
        assertEquals(12L, old.daysGapFromBoundary)
        assertEquals(SimpleCalendarDate(2013, 1, 1), old.earliestValidDob)
    }

    @Test
    fun compareAgesAndClassAgeReportWorkProperly() {
        val asOf = SimpleCalendarDate(2026, 1, 1)
        val cmp = AgeDateCalculatorEngine.compareAges(
            dobA = SimpleCalendarDate(2018, 5, 1),
            labelA = "রাফি",
            dobB = SimpleCalendarDate(2019, 5, 1),
            labelB = "মীম",
            asOf = asOf
        )
        assertEquals(true, cmp.olderIsA)
        assertEquals(1, cmp.gap.years)
        assertEquals(0, cmp.gap.months)
        assertEquals(0, cmp.gap.days)
        assertNotNull(cmp.ageA)

        val settings = Settings()
        val s1 = Student(id = "1", cls = 1, roll = 1, name = "অ", x = mapOf(X_KEY_DOB to "01/01/2019"))
        val s2 = Student(id = "2", cls = 1, roll = 2, name = "আ", x = mapOf(X_KEY_DOB to "15/06/2021"))
        val s3 = Student(id = "3", cls = 1, roll = 3, name = "ই", x = emptyMap())
        val oldestFirst = AgeDateCalculatorEngine.buildClassAgeReport(
            students = listOf(s2, s3, s1),
            settings = settings,
            classId = 1,
            cutoffDate = asOf,
            minYears = 6,
            minMonths = 0,
            maxYears = null,
            maxMonths = 0,
            useCutoffCheck = true,
            sortMode = 1
        )
        assertEquals(listOf("1", "2", "3"), oldestFirst.map { it.student.id })
        assertEquals(CutoffStatus.ELIGIBLE, oldestFirst[0].cutoffResult?.status)
        assertEquals(CutoffStatus.TOO_YOUNG, oldestFirst[1].cutoffResult?.status)
        assertNull(oldestFirst[2].dob)

        // Default Bangla vs English formatting
        assertEquals("২০২৬", AgeDateCalculatorEngine.formatNum(2026, AgeCalcNumeralMode.BENGALI))
        assertEquals("2026", AgeDateCalculatorEngine.formatNum(2026, AgeCalcNumeralMode.ENGLISH))
    }
}

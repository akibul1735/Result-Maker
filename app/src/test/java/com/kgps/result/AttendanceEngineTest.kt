package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceEngineTest {

    private val defaultSettings = DEFAULT_SETTINGS.copy(
        school = "কদমবাড়ি সরকারি প্রাথমিক বিদ্যালয়",
        year = "২০২৬"
    )

    @Test
    fun studentGenderAndPrePrimaryAgeTierResolution() {
        val boyExplicit = Student(id = "s1", cls = 0, roll = 1, name = "আরমান").let {
            StudentProfileHelper.withGender(it, StudentGender.BOY)
        }
        val girlExplicit = Student(id = "s2", cls = 0, roll = 2, name = "তানিয়া").let {
            StudentProfileHelper.withGender(it, StudentGender.GIRL)
        }.let {
            StudentProfileHelper.withPrePrimaryTier(it, PrePrimaryAgeTier.AGE_4_PLUS)
        }
        val preFromDob4 = Student(
            id = "s3",
            cls = 0,
            roll = 3,
            name = "রাফি",
            x = mapOf(X_KEY_DOB to "10/05/2021") // on 01/01/2026 => 4y 7m -> 4+
        )
        val preFromDob5 = Student(
            id = "s4",
            cls = 0,
            roll = 4,
            name = "মীম",
            x = mapOf(X_KEY_DOB to "10/05/2020", "SEX" to "Female") // 5y 7m -> 5+
        )

        assertEquals(StudentGender.BOY, StudentProfileHelper.resolveGender(boyExplicit, defaultSettings))
        assertFalse(StudentProfileHelper.isStudentGirl(boyExplicit, defaultSettings))

        assertEquals(StudentGender.GIRL, StudentProfileHelper.resolveGender(girlExplicit, defaultSettings))
        assertTrue(StudentProfileHelper.isStudentGirl(girlExplicit, defaultSettings))
        assertEquals(PrePrimaryAgeTier.AGE_4_PLUS, StudentProfileHelper.resolvePrePrimaryTier(girlExplicit, defaultSettings))

        assertEquals(PrePrimaryAgeTier.AGE_4_PLUS, StudentProfileHelper.resolvePrePrimaryTier(preFromDob4, defaultSettings))
        assertEquals(PrePrimaryAgeTier.AGE_5_PLUS, StudentProfileHelper.resolvePrePrimaryTier(preFromDob5, defaultSettings))
        assertTrue(StudentProfileHelper.isStudentGirl(preFromDob5, defaultSettings))
        assertNull(StudentProfileHelper.resolveGender(preFromDob4, defaultSettings))
    }

    @Test
    fun monthlySummaryCountsEnteredWorkingDaysAndSupportsDualEntryModes() {
        val pre4Boy = StudentProfileHelper.withPrePrimaryTier(
            StudentProfileHelper.withGender(Student(id = "p4b", cls = 0, roll = 1, name = "সুমন"), StudentGender.BOY),
            PrePrimaryAgeTier.AGE_4_PLUS
        )
        val pre4Girl = StudentProfileHelper.withPrePrimaryTier(
            StudentProfileHelper.withGender(Student(id = "p4g", cls = 0, roll = 2, name = "নদী"), StudentGender.GIRL),
            PrePrimaryAgeTier.AGE_4_PLUS
        )
        val c1Boy = StudentProfileHelper.withGender(Student(id = "c1b", cls = 1, roll = 1, name = "সাকিব"), StudentGender.BOY)
        val c1Girl = StudentProfileHelper.withGender(Student(id = "c1g", cls = 1, roll = 2, name = "রিমা"), StudentGender.GIRL)

        val students = listOf(pre4Boy, pre4Girl, c1Boy, c1Girl)

        // Day 1: student-wise for Class 1 (only c1Boy present), summary-total for pre4 (1 boy, 1 girl)
        val recDay1C1 = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-01",
            bucketId = "1",
            enrolledStudents = listOf(c1Boy, c1Girl),
            presentStudentIds = setOf("c1b"),
            settings = defaultSettings,
            note = "প্রথম দিন"
        )
        val recDay1Pre4 = AttendanceEngine.buildSummaryTotalRecord(
            dateIso = "2026-12-01",
            bucketId = "pre4",
            presentBoys = 1,
            presentGirls = 1
        )
        // Day 2: only Class 1 entered -> Class 1 has 2 working days, pre4 has 1 working day, school has 2 distinct working days
        val recDay2C1 = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-02",
            bucketId = "1",
            enrolledStudents = listOf(c1Boy, c1Girl),
            presentStudentIds = setOf("c1b", "c1g"),
            settings = defaultSettings
        )

        val monthFile = MonthlyAttendanceFile(year = 2026, month = 12)
            .withRecord(recDay1C1)
            .withRecord(recDay1Pre4)
            .withRecord(recDay2C1)

        val summary = AttendanceEngine.resolveMonthlySummary(
            year = 2026,
            month = 12,
            monthFile = monthFile,
            students = students,
            settings = defaultSettings
        )

        assertEquals(2, summary.workingDays)
        assertEquals(4, summary.totalEnrolled.total)
        assertEquals(2, summary.totalEnrolled.boys)
        assertEquals(2, summary.totalEnrolled.girls)

        // Total present sums across 2 days: pre4 (1+1=2) + c1 day1 (1+0=1) + c1 day2 (1+1=2) = 5 (3 boys, 2 girls)
        assertEquals(3, summary.totalPresentSum.boys)
        assertEquals(2, summary.totalPresentSum.girls)
        assertEquals(5, summary.totalPresentSum.total)

        // School avg present over 2 working days = 5 / 2 = 2.5 -> rate = 2.5 / 4 * 100 = 62.5%
        assertEquals(2.5, summary.avgPresent.total, 0.001)
        assertEquals(62.5, summary.avgRatePct.totalPct, 0.001)

        val c1Row = summary.classRows.first { it.bucket.id == "1" }
        assertEquals(2, c1Row.workingDays)
        assertEquals(2, c1Row.totalPresent.boys)
        assertEquals(1, c1Row.totalPresent.girls)
        assertEquals(3, c1Row.totalPresent.total)
        assertEquals(1.5, c1Row.avgPresent.total, 0.001)
        assertEquals(75.0, c1Row.ratePct.totalPct, 0.001)
        assertEquals(listOf("০২. রিমা".replace("০২", "২")), c1Row.dailyItems.first().absentStudentNames)
    }

    @Test
    fun syncSummaryToMonthlyReturnUpdatesEnrolledAndAttendanceSums() {
        val s1 = StudentProfileHelper.withGender(Student(id = "s1", cls = 2, roll = 1, name = "হাসান", religion = "হিন্দু"), StudentGender.BOY)
        val s2 = StudentProfileHelper.withGender(Student(id = "s2", cls = 2, roll = 2, name = "মিতু", x = mapOf(X_KEY_SPECIAL_NEEDS to "1")), StudentGender.GIRL)
        val students = listOf(s1, s2)

        val rec = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-03",
            bucketId = "2",
            enrolledStudents = students,
            presentStudentIds = setOf("s1", "s2"),
            settings = defaultSettings
        )
        val monthFile = MonthlyAttendanceFile(year = 2026, month = 12).withRecord(rec)
        val summary = AttendanceEngine.resolveMonthlySummary(2026, 12, monthFile, students, defaultSettings)

        val baseReport = MonthlyReturnReport(year = 2026, month = 12)
        val synced = AttendanceEngine.syncSummaryToMonthlyReturn(baseReport, summary, students, defaultSettings)

        val row2 = synced.studentRows.first { it.classId == "2" }
        assertEquals(1, row2.boys)
        assertEquals(1, row2.girls)
        assertEquals(1, row2.hinduBoys)
        assertEquals(1, row2.specialGirls)
        assertEquals(1, row2.monthlyPresentBoysSum)
        assertEquals(1, row2.monthlyPresentGirlsSum)
        assertEquals(1, row2.classTeachingDaysOverride)
        assertEquals(1, synced.manualTeachingDays)
    }

    @Test
    fun jsonRoundTripPreservesAttendanceRecordsAndBackupBundle() {
        val rec = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-10",
            bucketId = "3",
            enrolledStudents = listOf(Student(id = "st1", cls = 3, roll = 1, name = "তানভীর")),
            presentStudentIds = setOf("st1"),
            settings = defaultSettings,
            note = "সকল উপস্থিত"
        )
        val mf = MonthlyAttendanceFile(year = 2026, month = 12, updatedAtMs = 123456L).withRecord(rec)
        val encoded = AttendanceLocalStore.encodeMonthJson(mf).toString()
        val decoded = AttendanceLocalStore.decodeMonthJson(encoded, 2026, 12)

        assertEquals(1, decoded.records["2026-12-10"]?.size)
        val decRec = decoded.records["2026-12-10"]?.get("3")
        assertNotNull(decRec)
        assertEquals(AttendanceEntryMode.STUDENT_WISE, decRec?.mode)
        assertEquals(setOf("st1"), decRec?.presentStudentIds)
        assertEquals("সকল উপস্থিত", decRec?.note)

        val attBackupJson = org.json.JSONObject().apply {
            put("version", 1)
            put("months", org.json.JSONArray().put(AttendanceLocalStore.encodeMonthJson(mf)))
        }.toString()

        val fullJson = Repo.toJson(
            list = emptyList(),
            st = defaultSettings,
            attendanceJson = attBackupJson
        )
        val restored = Repo.fromBackupJson(fullJson)
        assertNotNull(restored.attendanceJson)
        assertTrue(restored.attendanceJson!!.contains("2026-12-10"))
    }
}

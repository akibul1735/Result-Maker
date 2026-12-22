package com.kgps.result

import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.screens.buildDashboardSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class NamedStudentCountTest {

    private fun sampleClassWithBlankRoll(): List<Student> = listOf(
        Student(id = "s1", cls = 3, roll = 1, name = "রহিম", x = mapOf(X_KEY_GENDER to "BOY")),
        Student(id = "s2", cls = 3, roll = 2, name = "   ", x = mapOf(X_KEY_GENDER to "GIRL")),
        Student(id = "s3", cls = 3, roll = 3, name = "সেলিম", x = mapOf(X_KEY_GENDER to "BOY"))
    )

    @Test
    fun helperExcludesBlankNameStudentsFromCountWhileKeepingAllRolls() {
        val list = sampleClassWithBlankRoll()
        assertEquals(listOf(1, 2, 3), list.map { it.roll })
        assertEquals(2, list.countNamed())
        assertEquals(listOf("s1", "s3"), list.namedStudents().map { it.id })
    }

    @Test
    fun attendanceKeepsRoll2VisibleButCountsOnlyNamedStudents() {
        val settings = Settings(school = "টেস্ট বিদ্যালয়", year = "২০২৬")
        val students = sampleClassWithBlankRoll()
        val bucket3 = AttendanceEngine.bucketsFor(settings).first { it.id == "3" }

        // Roll list keeps all 3 rolls (1, 2, 3)
        val bucketStudents = AttendanceEngine.studentsForBucket(bucket3, students, settings)
        assertEquals(listOf(1, 2, 3), bucketStudents.map { it.roll })

        // Enrolled count excludes blank-name roll 2 -> 2 boys, 0 girls, total 2
        val enrolled = AttendanceEngine.splitBoysGirls(bucketStudents, settings)
        assertEquals(2, enrolled.total)
        assertEquals(2, enrolled.boys)
        assertEquals(0, enrolled.girls)

        // Even if s2's id is passed as present, only named students (s1, s3) count
        val rec = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-22",
            bucketId = "3",
            enrolledStudents = bucketStudents,
            presentStudentIds = setOf("s1", "s2"),
            settings = settings
        )
        assertEquals(1, rec.presentBoys)
        assertEquals(0, rec.presentGirls)
        assertEquals(1, rec.totalPresentInput)
        assertEquals(setOf("s1"), rec.presentStudentIds)
        assertEquals(setOf("s3"), rec.absentStudentIds)

        val monthFile = MonthlyAttendanceFile(
            year = 2026,
            month = 12,
            records = mapOf("2026-12-22" to mapOf("3" to rec))
        )
        val summary = AttendanceEngine.resolveMonthlySummary(2026, 12, monthFile, students, settings)
        val cls3 = summary.classRows.first { it.bucket.id == "3" }
        assertEquals(2, cls3.enrolled.total)
        assertEquals(1, cls3.totalPresent.total)
        assertEquals(listOf("৩. সেলিম"), cls3.dailyItems.single().absentStudentNames)
        assertEquals(50.0, cls3.ratePct.totalPct, 0.01)

        val snapshot = AttendanceEngine.resolveDailySchoolSnapshot("2026-12-22", monthFile, students, settings)
        val snapCls3 = snapshot.classDetails.first { it.bucket.id == "3" }
        assertEquals(2, snapCls3.enrolled.total)
        assertEquals(1, snapCls3.present.total)
        assertEquals(1, snapCls3.absent.total)
        assertEquals(listOf("৩. সেলিম"), snapCls3.absentStudentNames)
    }

    @Test
    fun dashboardSummaryAndResultSummaryExcludeBlankNameStudents() {
        val settings = Settings(school = "টেস্ট বিদ্যালয়", year = "২০২৬")
        val students = sampleClassWithBlankRoll()
        val summary = buildDashboardSummary(
            allStudents = students,
            visibleClasses = listOf(3),
            classFilter = null,
            termFilter = 1,
            permissions = TeacherPermissions(allClasses = true, allSubjects = true),
            settings = settings
        )
        assertEquals(2, summary.totalStudents)
        assertEquals(2, summary.classBreakdown.first { it.cls == 3 }.totalStudents)

        val rsRow = ResultSummaryPlanner.fetchRowForClass(
            classId = 3,
            students = students,
            settings = settings,
            sourceTerm = ResultSummaryDataSourceTerm.TERM_1,
            included = true
        )
        assertEquals("2", rsRow.totalText)
    }

    @Test
    fun blankSheetAndTabulationKeepBlankRollRowWhileCountingOnlyNamedStudents() {
        val settings = Settings(school = "টেস্ট বিদ্যালয়", year = "২০২৬")
        val students = sampleClassWithBlankRoll()

        val sheetPages = BlankSheetPlanner.buildPages(
            students = students,
            settings = settings,
            config = BlankSheetConfig(selectedClass = 3),
            allowedClassIds = listOf(3)
        )
        val firstPage = sheetPages.first()
        assertEquals(2, firstPage.totalStudentsInClass)
        assertEquals(listOf("01", "02", "03"), firstPage.rows.filter { it.isStudentRow }.map { it.rollText })

        val tabPages = TabulationPlanner.buildPages(
            students = students,
            settings = settings,
            config = TabulationConfig(selectedClass = 3),
            allowedClassIds = listOf(3)
        )
        val tabClass = tabPages.first()
        assertEquals(2, tabClass.classStats.totalStudents)
        assertEquals(listOf(1, 2, 3), tabClass.rows.map { it.student.roll })
    }
}

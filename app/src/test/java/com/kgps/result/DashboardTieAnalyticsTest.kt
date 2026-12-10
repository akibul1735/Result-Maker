package com.kgps.result

import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.screens.buildDashboardSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardTieAnalyticsTest {

    private fun term1BanMathMarks(banCont: Double, banWr: Double): Map<String, Double> = mapOf(
        mk("BAN", 1, "CONT") to banCont,
        mk("BAN", 1, "WR") to banWr
    )

    @Test
    fun buildDashboardSummaryDetectsPerClassTotalTiesWithoutCrossClassCollision() {
        val perms = TeacherPermissions(allClasses = true, allSubjects = true)
        val students = listOf(
            // Class 3: Roll 1 and Roll 2 tie with 85 total; Roll 3 has 90
            Student(id = "c3_r1", cls = 3, roll = 1, name = "রাফি", m = term1BanMathMarks(25.0, 60.0)),
            Student(id = "c3_r2", cls = 3, roll = 2, name = "সাদিয়া", m = term1BanMathMarks(27.0, 58.0)),
            Student(id = "c3_r3", cls = 3, roll = 3, name = "তানভীর", m = term1BanMathMarks(28.0, 62.0)),
            // Class 4: Roll 1 also has 85 total (must NOT tie with Class 3); Roll 2 has 70
            Student(id = "c4_r1", cls = 4, roll = 1, name = "মিতু", m = term1BanMathMarks(25.0, 60.0)),
            Student(id = "c4_r2", cls = 4, roll = 2, name = "নাফিস", m = term1BanMathMarks(20.0, 50.0))
        )

        val summaryAll = buildDashboardSummary(
            allStudents = students,
            visibleClasses = listOf(3, 4),
            classFilter = null,
            termFilter = 1,
            permissions = perms
        )
        assertEquals(1, summaryAll.tieGroups.size)
        val group = summaryAll.tieGroups.single()
        assertEquals(3, group.cls)
        assertEquals(85.0, group.obtained, 0.01)
        assertEquals(listOf("c3_r1", "c3_r2"), group.students.map { it.student.id })

        // Filtering to Class 4 should show zero ties
        val summaryCls4 = buildDashboardSummary(
            allStudents = students,
            visibleClasses = listOf(3, 4),
            classFilter = 4,
            termFilter = 1,
            permissions = perms
        )
        assertTrue(summaryCls4.tieGroups.isEmpty())
    }

    @Test
    fun buildDashboardSummaryGroupsAllStudentsByGradeIncludingUnpromotedSupportBand() {
        val perms = TeacherPermissions(allClasses = true, allSubjects = true)
        val subs = subjectsFor(1, RELIGIONS.first())
        fun fullMarksAtPct(pct: Double): Map<String, Double> = buildMap {
            subs.forEach { sub ->
                val target = (sub.max * pct / 100.0)
                if ((sub.written) > 0) {
                    val wrPart = (target * 0.6).coerceAtMost(sub.written.toDouble())
                    val contPart = (target - wrPart).coerceAtLeast(0.0)
                    put(mk(sub.key, 1, "CONT"), contPart)
                    put(mk(sub.key, 1, "WR"), wrPart)
                } else if (sub.comps.any { it.key == "TOTAL" }) {
                    put(mk(sub.key, 1, "TOTAL"), target)
                } else {
                    put(mk(sub.key, 1, "CONT"), target)
                }
            }
        }

        val students = listOf(
            Student(id = "a1", cls = 1, roll = 1, name = "অতি উত্তম", m = fullMarksAtPct(88.0)),
            Student(id = "b1", cls = 1, roll = 2, name = "উত্তম", m = fullMarksAtPct(70.0)),
            Student(id = "c1", cls = 1, roll = 3, name = "সন্তোষজনক", m = fullMarksAtPct(50.0)),
            Student(id = "d1", cls = 1, roll = 4, name = "সহায়তা ১", m = fullMarksAtPct(30.0)),
            Student(id = "d2", cls = 1, roll = 5, name = "সহায়তা ২", m = fullMarksAtPct(20.0))
        )

        val summary = buildDashboardSummary(
            allStudents = students,
            visibleClasses = listOf(1),
            classFilter = 1,
            termFilter = 1,
            permissions = perms,
            rules = ResultEvaluationRules(meritRankForFailedStudents = false)
        )

        assertEquals(1, summary.gradeCounts["A"])
        assertEquals(1, summary.gradeCounts["B"])
        assertEquals(1, summary.gradeCounts["C"])
        assertEquals(2, summary.gradeCounts["D"])

        assertEquals(listOf("a1"), summary.studentsByGrade["A"]?.map { it.student.id })
        assertEquals(listOf("b1"), summary.studentsByGrade["B"]?.map { it.student.id })
        assertEquals(listOf("c1"), summary.studentsByGrade["C"]?.map { it.student.id })
        assertEquals(listOf("d1", "d2"), summary.studentsByGrade["D"]?.map { it.student.id })
        assertEquals(listOf(false, false), summary.studentsByGrade["D"]?.map { it.isPromoted })
    }
}

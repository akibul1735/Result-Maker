package com.kgps.result

import com.kgps.result.ui.components.BatchMultiClassGrouping
import com.kgps.result.ui.components.BatchPaperColor
import com.kgps.result.ui.components.BatchPassFilter
import com.kgps.result.ui.components.BatchPrintStep
import com.kgps.result.ui.components.BatchReportPlanner
import com.kgps.result.ui.components.BatchStepCondition
import com.kgps.result.ui.components.BatchStepPreset
import com.kgps.result.ui.components.BatchWithinStepSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchReportPlannerTest {

    private fun sampleStudent(
        id: String,
        cls: Int,
        roll: Int,
        name: String,
        pctScore: Int? = null
    ): Student {
        val marks = if (pctScore == null) {
            emptyMap()
        } else {
            val sList = subjectsFor(cls, "ইসলাম")
            buildMap {
                sList.forEach { sub ->
                    sub.comps.forEach { comp ->
                        put(mk(sub.key, 1, comp.key), (comp.max * pctScore) / 100.0)
                    }
                    if (sub.written > 0) {
                        put(mk(sub.key, 1, "WR"), (sub.written * pctScore) / 100.0)
                    }
                }
            }
        }
        return Student(
            id = id,
            cls = cls,
            roll = roll,
            name = name,
            m = marks
        )
    }

    @Test
    fun multiClassStepFirstAndClassFirstOrderByClassThenRoll() {
        val c1r2 = sampleStudent("c1r2", cls = 1, roll = 2, name = "করিম", pctScore = 85)
        val c1r1 = sampleStudent("c1r1", cls = 1, roll = 1, name = "রহিম", pctScore = 92)
        val c2r2 = sampleStudent("c2r2", cls = 2, roll = 2, name = "মিনা", pctScore = 50)
        val c2r1 = sampleStudent("c2r1", cls = 2, roll = 1, name = "রাজু", pctScore = 88)

        val pool = listOf(c2r2, c1r2, c2r1, c1r1)
            .sortedWith(compareBy({ classSortOrder(it.cls, Settings()) }, { it.roll }))

        val steps = listOf(
            BatchPrintStep(
                id = "high",
                titleBn = "৮০%+",
                paperColor = BatchPaperColor.GREEN,
                condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY, minPct = 80.0)
            ),
            BatchPrintStep(
                id = "other",
                titleBn = "অন্যান্য",
                paperColor = BatchPaperColor.WHITE,
                condition = BatchStepCondition(passFilter = BatchPassFilter.ANY)
            )
        )

        val stepFirst = BatchReportPlanner.buildPlan(
            pool = pool,
            allSchoolStudents = pool,
            settings = Settings(),
            steps = steps,
            withinStepSort = BatchWithinStepSort.ROLL_ASC,
            multiClassGrouping = BatchMultiClassGrouping.STEP_FIRST,
            reportDesign = ReportCardDesign.BOOKLET_4PAGE,
            singleTerm = 1
        )

        // Step 1: c1r1 (cls1, r1), c1r2 (cls1, r2), c2r1 (cls2, r1); Step 2: c2r2 (cls2, r2)
        assertEquals(listOf("c1r1", "c1r2", "c2r1", "c2r2"), stepFirst.orderedStudents.map { it.student.id })
        assertEquals(8, stepFirst.totalPages) // 4 students * 2 pages for Booklet

        val classFirst = BatchReportPlanner.buildPlan(
            pool = pool,
            allSchoolStudents = pool,
            settings = Settings(),
            steps = steps,
            withinStepSort = BatchWithinStepSort.ROLL_ASC,
            multiClassGrouping = BatchMultiClassGrouping.CLASS_FIRST,
            reportDesign = ReportCardDesign.SINGLE_TERM_PORTRAIT,
            singleTerm = 1
        )

        // Class 1 (all steps): c1r1, c1r2; Class 2 (step1 then step2): c2r1, c2r2
        assertEquals(listOf("c1r1", "c1r2", "c2r1", "c2r2"), classFirst.orderedStudents.map { it.student.id })
        assertEquals(4, classFirst.totalPages) // 4 students * 1 page for Single Term
    }

    @Test
    fun disabledStepsReportUnmatchedStudentsCleanly() {
        val s1 = sampleStudent("s1", cls = 3, roll = 1, name = "তানহা", pctScore = 95)
        val s2 = sampleStudent("s2", cls = 3, roll = 2, name = "সাকিব", pctScore = null)

        val steps = BatchReportPlanner.defaultStepsFor(BatchStepPreset.PASS_FAIL_SIMPLE)
            .map { if (it.id == "smp_fail") it.copy(enabled = false) else it }

        val plan = BatchReportPlanner.buildPlan(
            pool = listOf(s1, s2),
            allSchoolStudents = listOf(s1, s2),
            settings = Settings(),
            steps = steps,
            withinStepSort = BatchWithinStepSort.ROLL_ASC,
            multiClassGrouping = BatchMultiClassGrouping.STEP_FIRST,
            reportDesign = ReportCardDesign.SINGLE_TERM_PORTRAIT,
            singleTerm = 1
        )

        assertEquals(listOf("s1"), plan.orderedStudents.map { it.student.id })
        assertEquals(listOf("s2"), plan.unmatchedStudents.map { it.student.id })
        assertTrue(plan.groups.any { !it.step.enabled && it.students.isEmpty() })
    }
}

package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeacherRemarkEngineTest {

    @Test
    fun `empty term does not auto prefill but still offers ranked alternatives`() {
        val emptyStudent = createEmptyStudent(cls = 3, roll = 5).copy(name = "সাদিয়া")
        val profile = TeacherRemarkEngine.analyzeProfile(emptyStudent, term = 1)
        assertFalse(profile.hasAnyData)
        assertNull(TeacherRemarkEngine.autoPrefillIfApplicable(emptyStudent, term = 1))

        val alts = TeacherRemarkEngine.getRankedAlternatives(emptyStudent, term = 1)
        assertTrue("Should offer plenty of alternative templates", alts.size >= 25)
    }

    @Test
    fun `high performer with regular attendance and top traits gets laudatory prefill and subject highlights`() {
        val student = Student(
            id = "s1",
            cls = 3,
            roll = 1,
            name = "রাফি",
            m = mapOf(
                "BAN_1_TB" to 9.0, "BAN_1_ACT" to 5.0, "BAN_1_LANG" to 5.0, "BAN_1_CT" to 9.0, "BAN_1_WR" to 62.0,
                "ENG_1_TB" to 9.0, "ENG_1_ACT" to 5.0, "ENG_1_LANG" to 4.0, "ENG_1_CT" to 9.0, "ENG_1_WR" to 60.0,
                "MATH_1_TB" to 10.0, "MATH_1_ACT" to 5.0, "MATH_1_LANG" to 5.0, "MATH_1_CT" to 10.0, "MATH_1_WR" to 66.0
            ),
            x = mapOf(
                "DAYS_1" to "60",
                "PRES_1" to "58",
                "ACT_1" to "ক",
                "DISC_1" to "ক",
                "COND_1" to "ক"
            )
        )

        val profile = TeacherRemarkEngine.analyzeProfile(student, term = 1)
        assertEquals(ResultBand.EXCELLENT, profile.resultBand)
        assertEquals(AttendanceBand.REGULAR, profile.attendanceBand)
        assertEquals(TraitsBand.EXEMPLARY, profile.traitsBand)
        assertTrue(profile.strongSubjects.isNotEmpty())

        val prefill = TeacherRemarkEngine.autoPrefillIfApplicable(student, term = 1)
        assertNotNull(prefill)
        assertTrue(prefill!!.length <= 200)

        val alts = TeacherRemarkEngine.getRankedAlternatives(student, term = 1)
        assertTrue(alts.first().isTopPick)
        assertTrue(alts.first().matchScore >= 85)
        assertTrue("Multiple nearby high-scoring alternatives should exist", alts.count { it.matchScore >= 75 } >= 6)
    }

    @Test
    fun `weak attendance with good marks highlights attendance improvement`() {
        val student = Student(
            id = "s2",
            cls = 4,
            roll = 2,
            name = "তানহা",
            m = mapOf(
                "BAN_1_TB" to 9.0, "BAN_1_ACT" to 5.0, "BAN_1_LANG" to 4.0, "BAN_1_CT" to 9.0, "BAN_1_WR" to 60.0
            ),
            x = mapOf(
                "DAYS_1" to "60",
                "PRES_1" to "30",
                "ACT_1" to "ক",
                "DISC_1" to "ক",
                "COND_1" to "ক"
            )
        )

        val profile = TeacherRemarkEngine.analyzeProfile(student, term = 1)
        assertEquals(ResultBand.EXCELLENT, profile.resultBand)
        assertEquals(AttendanceBand.CRITICAL, profile.attendanceBand)

        val top = TeacherRemarkEngine.bestRemark(student, term = 1)
        assertTrue(
            "Top remark should mention attendance when attendance is critical: ${top.text}",
            top.text.contains("উপস্থিতি") && top.text.contains("বিপজ্জনক")
        )
    }

    @Test
    fun `attendance bands match 85 plus regular, 80-84 caution, 70-79 risky, under 70 critical`() {
        fun attStudent(present: Int) = Student(
            id = "att-$present",
            cls = 3,
            roll = 1,
            name = "পরীক্ষার্থী",
            x = mapOf("DAYS_1" to "100", "PRES_1" to present.toString())
        )

        assertEquals(AttendanceBand.REGULAR, TeacherRemarkEngine.analyzeProfile(attStudent(85), 1).attendanceBand)
        assertEquals(AttendanceBand.CAUTION, TeacherRemarkEngine.analyzeProfile(attStudent(82), 1).attendanceBand)
        assertEquals(AttendanceBand.RISKY, TeacherRemarkEngine.analyzeProfile(attStudent(75), 1).attendanceBand)
        assertEquals(AttendanceBand.CRITICAL, TeacherRemarkEngine.analyzeProfile(attStudent(65), 1).attendanceBand)
    }

    @Test
    fun `traits band maps ক to EXEMPLARY, খ to GOOD, and any গ to NEEDS_GUIDANCE`() {
        fun traitStudent(act: String, disc: String, cond: String) = Student(
            id = "tr-$act$disc$cond",
            cls = 3,
            roll = 1,
            name = "পরীক্ষার্থী",
            x = mapOf("ACT_1" to act, "DISC_1" to disc, "COND_1" to cond)
        )

        assertEquals(TraitsBand.EXEMPLARY, TeacherRemarkEngine.analyzeProfile(traitStudent("ক", "ক", "ক"), 1).traitsBand)
        assertEquals(TraitsBand.GOOD, TeacherRemarkEngine.analyzeProfile(traitStudent("ক", "খ", "খ"), 1).traitsBand)
        assertEquals(TraitsBand.NEEDS_GUIDANCE, TeacherRemarkEngine.analyzeProfile(traitStudent("ক", "ক", "গ"), 1).traitsBand)
    }

    @Test
    fun `category filtering returns focused alternatives`() {
        val student = SAMPLE_STUDENTS.first()
        val combined = TeacherRemarkEngine.getRankedAlternatives(student, term = 3, RemarkCategory.COMBINED)
        val attendance = TeacherRemarkEngine.getRankedAlternatives(student, term = 3, RemarkCategory.ATTENDANCE)
        val traits = TeacherRemarkEngine.getRankedAlternatives(student, term = 3, RemarkCategory.TRAITS)

        assertTrue(combined.isNotEmpty() && combined.all { it.category == RemarkCategory.COMBINED })
        assertTrue(attendance.isNotEmpty() && attendance.all { it.category == RemarkCategory.ATTENDANCE })
        assertTrue(traits.isNotEmpty() && traits.all { it.category == RemarkCategory.TRAITS })
    }

    @Test
    fun `resolveTermRemark auto-generates when marks traits and attendance exist without stored REM`() {
        val student = Student(
            id = "bulk-1",
            cls = 3,
            roll = 4,
            name = "মাহি",
            m = mapOf(
                "BAN_1_TB" to 9.0, "BAN_1_ACT" to 5.0, "BAN_1_LANG" to 5.0, "BAN_1_CT" to 9.0, "BAN_1_WR" to 60.0,
                "ENG_1_TB" to 8.0, "ENG_1_ACT" to 4.0, "ENG_1_LANG" to 4.0, "ENG_1_CT" to 8.0, "ENG_1_WR" to 54.0,
                "MATH_1_TB" to 9.0, "MATH_1_ACT" to 5.0, "MATH_1_LANG" to 5.0, "MATH_1_CT" to 9.0, "MATH_1_WR" to 62.0
            ),
            x = mapOf(
                "DAYS_1" to " ৬০ ",
                "PRES_1" to "৫৬.০",
                "ACT_1" to "ক",
                "DISC_1" to "ক",
                "COND_1" to "খ"
            )
        )
        val settings = Settings()

        val resolved = TeacherRemarkEngine.resolveTermRemark(student, term = 1, settings = settings)
        assertTrue("Result card remark should auto-generate when REM_1 is missing", resolved.isNotBlank())
        assertTrue(
            "Whitespace-padded attendance should still be reflected in generated remark: $resolved",
            resolved.contains("উপস্থিতি")
        )
        assertEquals("", TeacherRemarkEngine.resolveTermRemark(student, term = 2, settings = settings))

        val manualOverride = "শ্রেণিকক্ষে অত্যন্ত ভদ্র ও নিয়মিত।"
        val withManualRemark = student.copy(x = student.x + ("REM_1" to manualOverride))
        assertEquals(manualOverride, TeacherRemarkEngine.resolveTermRemark(withManualRemark, term = 1, settings = settings))
    }
}

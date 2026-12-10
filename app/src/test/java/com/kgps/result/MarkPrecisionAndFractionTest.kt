package com.kgps.result

import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ExtractedClassSheet
import com.kgps.result.ai.ScanConstraintSolver
import com.kgps.result.ai.ScannedSheetMergeHelper
import com.kgps.result.ai.ScannedStudentRow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkPrecisionAndFractionTest {

    @After
    fun restoreDefaultPrecision() {
        MarkPrecisionRegistry.update(MarkDecimalPrecision.TWO_DECIMALS)
    }

    @Test
    fun parseMarkNumberOrNull_convertsMixedFractionsVulgarFractionsAndRaisedDots() {
        assertEquals(45.5, parseMarkNumberOrNull("45 1/2")!!, 0.0001)
        assertEquals(47.5, parseMarkNumberOrNull("47½")!!, 0.0001)
        assertEquals(45.5, parseMarkNumberOrNull("৪৫ ১/২")!!, 0.0001)
        assertEquals(49.5, parseMarkNumberOrNull("49·5")!!, 0.0001)
        assertEquals(28.5, parseMarkNumberOrNull("28,5")!!, 0.0001)
        assertEquals(45.5, parseMarkNumberOrNull("45-1/2")!!, 0.0001)
        assertEquals(0.25, parseMarkNumberOrNull("1/4")!!, 0.0001)
        assertEquals(12.75, parseMarkNumberOrNull("১২¾")!!, 0.0001)
        assertNull(parseMarkNumberOrNull("1/0"))
        assertNull(parseMarkNumberOrNull("45 1/0"))
        assertNull(parseMarkNumberOrNull(""))
        assertNull(parseMarkNumberOrNull("abc"))
    }

    @Test
    fun fmtEnAndFmt_stripTrailingZerosAcrossAllThreePrecisionModes() {
        assertEquals("84.8", fmtEn(84.80, MarkDecimalPrecision.TWO_DECIMALS))
        assertEquals("84.8", fmtEn(84.80, MarkDecimalPrecision.ONE_DECIMAL))
        assertEquals("85", fmtEn(84.80, MarkDecimalPrecision.INTEGER))

        assertEquals("84", fmtEn(84.00, MarkDecimalPrecision.TWO_DECIMALS))
        assertEquals("84", fmtEn(84.00, MarkDecimalPrecision.ONE_DECIMAL))
        assertEquals("84", fmtEn(84.00, MarkDecimalPrecision.INTEGER))

        assertEquals("39.16", fmtEn(39.16, MarkDecimalPrecision.TWO_DECIMALS))
        assertEquals("39.2", fmtEn(39.16, MarkDecimalPrecision.ONE_DECIMAL))
        assertEquals("39", fmtEn(39.16, MarkDecimalPrecision.INTEGER))

        assertEquals("৮৪.৮", fmt(84.80, MarkDecimalPrecision.ONE_DECIMAL))
        assertEquals("৮৪", fmt(84.00, MarkDecimalPrecision.ONE_DECIMAL))
    }

    @Test
    fun studentCalculations_keepVisualConsistencyAndPreserveRawMarksAcrossPrecisionSwitches() {
        val ban = subjectsFor(2, "ইসলাম").first { it.key == "BAN" }
        val eng = subjectsFor(2, "ইসলাম").first { it.key == "ENG" }
        val math = subjectsFor(2, "ইসলাম").first { it.key == "MATH" }
        val rawMarks = mapOf(
            mk("BAN", 1, "CONT") to 45.5,
            mk("BAN", 1, "WR") to 39.16,
            mk("BAN", 2, "CONT") to 49.5,
            mk("BAN", 2, "WR") to 40.25,
            mk("ENG", 1, "CONT") to 40.0,
            mk("ENG", 1, "WR") to 40.0,
            mk("ENG", 2, "CONT") to 41.0,
            mk("ENG", 2, "WR") to 42.0,
            mk("MATH", 1, "CONT") to 48.0,
            mk("MATH", 1, "WR") to 49.0,
            mk("MATH", 2, "CONT") to 47.0,
            mk("MATH", 2, "WR") to 48.0
        )
        val student = Student(id = "s1", cls = 2, roll = 1, name = "তাসকিয়া", m = rawMarks)

        // TWO_DECIMALS: 45.5 + 39.16 = 84.66
        assertEquals(45.5, student.cont(ban, 1, MarkDecimalPrecision.TWO_DECIMALS), 0.0001)
        assertEquals(39.16, student.wr(ban, 1, MarkDecimalPrecision.TWO_DECIMALS), 0.0001)
        assertEquals(84.66, student.total(ban, 1, MarkDecimalPrecision.TWO_DECIMALS), 0.0001)

        // ONE_DECIMAL: 45.5 + 39.2 = 84.7 (matches displayed cont + wr)
        assertEquals(45.5, student.cont(ban, 1, MarkDecimalPrecision.ONE_DECIMAL), 0.0001)
        assertEquals(39.2, student.wr(ban, 1, MarkDecimalPrecision.ONE_DECIMAL), 0.0001)
        assertEquals(84.7, student.total(ban, 1, MarkDecimalPrecision.ONE_DECIMAL), 0.0001)

        // INTEGER: 46 + 39 = 85 (HALF_UP on components, then sum)
        assertEquals(46.0, student.cont(ban, 1, MarkDecimalPrecision.INTEGER), 0.0001)
        assertEquals(39.0, student.wr(ban, 1, MarkDecimalPrecision.INTEGER), 0.0001)
        assertEquals(85.0, student.total(ban, 1, MarkDecimalPrecision.INTEGER), 0.0001)

        // Raw Student.m map must remain untouched
        assertEquals(45.5, student.m[mk("BAN", 1, "CONT")]!!, 0.0001)
        assertEquals(39.16, student.m[mk("BAN", 1, "WR")]!!, 0.0001)

        // Check ResultRulesEngine obtainedAvgTotal equals exact rounded sum of subjectAvg values
        MarkDecimalPrecision.entries.forEach { prec ->
            val rules = ResultEvaluationRules(markDecimalPrecision = prec)
            val terms = listOf(1, 2)
            val eval = ResultRulesEngine.evaluateStudent(student, rules, classActiveTerms = terms)
            val evaluatedSubs = ResultRulesEngine.evaluatedSubjectsFor(student, rules)
            val sumOfDisplayedAvgs = roundMark(
                evaluatedSubs.sumOf { sub ->
                    ResultRulesEngine.subjectAvg(student, sub, terms, prec)
                },
                prec
            )
            assertEquals(sumOfDisplayedAvgs, eval.obtainedAvgTotal, 0.0001)

            // Ensure BAN avg uses rounded term totals
            val banT1 = student.total(ban, 1, prec)
            val banT2 = student.total(ban, 2, prec)
            assertEquals(
                roundMark((banT1 + banT2) / 2.0, prec),
                ResultRulesEngine.subjectAvg(student, ban, terms, prec),
                0.0001
            )
            assertTrue(evaluatedSubs.any { it.key == eng.key } && evaluatedSubs.any { it.key == math.key })
        }
    }

    @Test
    fun resultEvaluationRules_serializesMarkDecimalPrecisionInJsonAndFirestoreMap() {
        MarkDecimalPrecision.entries.forEach { prec ->
            val rules = ResultEvaluationRules(markDecimalPrecision = prec)
            val fromJson = ResultEvaluationRules.fromJsonObject(rules.toJsonObject())
            val fromMap = ResultEvaluationRules.fromMap(rules.toFirestoreMap())
            assertEquals(prec, fromJson.markDecimalPrecision)
            assertEquals(prec, fromMap.markDecimalPrecision)
        }
        // Unknown / missing defaults to TWO_DECIMALS
        assertEquals(
            MarkDecimalPrecision.TWO_DECIMALS,
            ResultEvaluationRules.fromMap(mapOf("markDecimalPrecision" to "UNKNOWN")).markDecimalPrecision
        )
    }

    @Test
    fun solverAndMergeHelper_preserveExactDecimalsAndFractionsEvenWhenGlobalPrecisionIsInteger() {
        MarkPrecisionRegistry.update(MarkDecimalPrecision.INTEGER)

        // 3-term sheet row like user's Class 2 scanned register ("45 1/2", "49·5", "39.16")
        val row = ScannedStudentRow(
            rollText = "1",
            name = "মোসাঃ মাহামুদা",
            marksText = mapOf(
                "T1_CONT" to "45 1/2",
                "T1_WR" to "39.16",
                "T2_CONT" to "49·5",
                "T2_WR" to "50"
            )
        )
        val reconciled = ScanConstraintSolver.reconcileInterdependencies(
            row = row,
            cls = 2,
            subKey = "BAN",
            scope = ClassSheetImportScope.BOTH,
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )

        assertEquals("45.5", reconciled.marksText["T1_CONT"])
        assertEquals("39.16", reconciled.marksText["T1_WR"])
        assertEquals("49.5", reconciled.marksText["T2_CONT"])
        assertEquals("84.66", reconciled.marksText["T1_TOTAL"])
        assertEquals("99.5", reconciled.marksText["T2_TOTAL"])

        val sheet = ExtractedClassSheet(
            cls = 2,
            term = 1,
            subKey = "BAN",
            summary = "test",
            rows = listOf(reconciled),
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )
        val base = Student(id = "s1", cls = 2, roll = 1, name = "মোসাঃ মাহামুদা")
        val merged = ScannedSheetMergeHelper.applyScannedRowToStudent(
            base = base,
            isExistingStudent = true,
            row = reconciled,
            sheet = sheet,
            cls = 2,
            term = 1,
            subKey = "BAN",
            canManageStudents = true,
            canEditAttendance = true,
            onlyFillEmptyCells = false
        )

        assertEquals(45.5, merged.candidate.m[mk("BAN", 1, "CONT")]!!, 0.0001)
        assertEquals(39.16, merged.candidate.m[mk("BAN", 1, "WR")]!!, 0.0001)
        assertEquals(49.5, merged.candidate.m[mk("BAN", 2, "CONT")]!!, 0.0001)
        assertEquals(50.0, merged.candidate.m[mk("BAN", 2, "WR")]!!, 0.0001)
    }

    @Test
    fun verifyRow_staysSilentOnValidMixedFractionsAndAlertsOnInvalidFractionsOrDecimals() {
        val validRow = ScannedStudentRow(
            rollText = "1",
            name = "মোসাঃ মাহামুদা",
            marksText = mapOf(
                "T1_CONT" to "45 1/2",
                "T1_WR" to "48",
                "T2_CONT" to "49·5",
                "T2_WR" to "50"
            )
        )
        val validReconciled = ScanConstraintSolver.reconcileInterdependencies(
            row = validRow,
            cls = 2,
            subKey = "BAN",
            scope = ClassSheetImportScope.BOTH,
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )
        val validReport = ScanConstraintSolver.validateRow(
            row = validReconciled,
            cls = 2,
            subKey = "BAN",
            duplicateRolls = emptySet(),
            scope = ClassSheetImportScope.BOTH,
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )
        assertTrue(validReport.hardErrors.isEmpty())
        assertTrue(validReport.uncertainWarnings.isEmpty())
        assertTrue(!validReport.hasAnyIssue)

        val badRow = ScannedStudentRow(
            rollText = "2",
            name = "তাসকিয়া",
            marksText = mapOf(
                "T1_CONT" to "45 1/",
                "T1_WR" to "49..5",
                "T1_TOTAL" to "94.5"
            )
        )
        val badReport = ScanConstraintSolver.validateRow(
            row = badRow,
            cls = 2,
            subKey = "BAN",
            duplicateRolls = emptySet(),
            scope = ClassSheetImportScope.BOTH,
            sheetKind = ClassSheetKind.THREE_TERM_MARKS
        )
        assertTrue(badReport.hardErrors["T1_CONT"]?.contains("চেক করুন") == true)
        assertTrue(badReport.hardErrors["T1_WR"]?.contains("চেক করুন") == true)
    }

    @Test
    fun finalViewRanking_computesAverageTotalGradeRankAndStatusAcrossThreeTerms() {
        val rules = ResultEvaluationRules(markDecimalPrecision = MarkDecimalPrecision.ONE_DECIMAL)
        val s1 = Student(
            id = "s1",
            cls = 2,
            roll = 1,
            name = "মাহামুদা",
            m = mapOf(
                mk("BAN", 1, "CONT") to 48.0, mk("BAN", 1, "WR") to 45.5,
                mk("BAN", 2, "CONT") to 49.5, mk("BAN", 2, "WR") to 50.0,
                mk("BAN", 3, "CONT") to 48.0, mk("BAN", 3, "WR") to 50.0,
                mk("ENG", 1, "CONT") to 45.0, mk("ENG", 1, "WR") to 45.0,
                mk("ENG", 2, "CONT") to 46.0, mk("ENG", 2, "WR") to 46.0,
                mk("ENG", 3, "CONT") to 47.0, mk("ENG", 3, "WR") to 47.0,
                mk("MATH", 1, "CONT") to 48.0, mk("MATH", 1, "WR") to 48.0,
                mk("MATH", 2, "CONT") to 48.0, mk("MATH", 2, "WR") to 48.0,
                mk("MATH", 3, "CONT") to 48.0, mk("MATH", 3, "WR") to 48.0,
                mk("SOC", 1, "CONT") to 45.0, mk("SOC", 2, "CONT") to 46.0, mk("SOC", 3, "CONT") to 47.0,
                mk("REL", 1, "CONT") to 46.0, mk("REL", 2, "CONT") to 47.0, mk("REL", 3, "CONT") to 48.0,
                mk("PE", 1, "CONT") to 45.0, mk("PE", 2, "CONT") to 46.0, mk("PE", 3, "CONT") to 47.0,
                mk("ART", 1, "CONT") to 48.0, mk("ART", 2, "CONT") to 48.0, mk("ART", 3, "CONT") to 49.0
            ),
            x = mapOf("DAYS_1" to "60", "PRES_1" to "57")
        )
        val s2 = Student(
            id = "s2",
            cls = 2,
            roll = 2,
            name = "বুরহান",
            m = mapOf(
                mk("BAN", 1, "CONT") to 28.0, mk("BAN", 1, "WR") to 17.0,
                mk("BAN", 2, "CONT") to 26.0, mk("BAN", 2, "WR") to 14.0,
                mk("BAN", 3, "CONT") to 15.0, mk("BAN", 3, "WR") to 0.0,
                mk("ENG", 1, "CONT") to 35.0, mk("ENG", 1, "WR") to 30.0,
                mk("ENG", 2, "CONT") to 35.0, mk("ENG", 2, "WR") to 30.0,
                mk("ENG", 3, "CONT") to 35.0, mk("ENG", 3, "WR") to 30.0,
                mk("MATH", 1, "CONT") to 30.0, mk("MATH", 1, "WR") to 30.0,
                mk("MATH", 2, "CONT") to 30.0, mk("MATH", 2, "WR") to 30.0,
                mk("MATH", 3, "CONT") to 30.0, mk("MATH", 3, "WR") to 30.0
            )
        )
        val rankMap = ResultRulesEngine.rankMapForClass(listOf(s1, s2), rules)
        val r1 = rankMap["s1"]!!
        val r2 = rankMap["s2"]!!

        assertEquals(1, r1.rank)
        assertTrue(r1.eval.isPromoted)
        assertEquals("A", r1.eval.grade)
        assertEquals("অতি উত্তম", gradeLabelBn(r1.eval.grade))
        assertEquals(95.0, r1.eval.attendancePct!!, 0.01)

        assertEquals(2, r2.rank)
        assertTrue(!r2.eval.allSubjectsPassed)
        assertTrue("BAN" in r2.eval.failedSubjectKeys)
    }
}


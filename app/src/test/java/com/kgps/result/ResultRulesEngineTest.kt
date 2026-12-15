package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultRulesEngineTest {

    private fun makeClass3Student(
        id: String,
        roll: Int,
        name: String = "শিক্ষার্থী $roll",
        term1Marks: Map<String, Double> = emptyMap(),
        term2Marks: Map<String, Double> = emptyMap(),
        term3Marks: Map<String, Double> = emptyMap(),
        x: Map<String, String> = emptyMap()
    ): Student = Student(
        id = id,
        cls = 3,
        roll = roll,
        name = name,
        m = term1Marks + term2Marks + term3Marks,
        x = x
    )

    private fun fullTermMarks(term: Int, perSubjectTotalOf100: Double, per50Total: Double = perSubjectTotalOf100 / 2.0): Map<String, Double> {
        // Class 3: BAN(100:30+70), ENG(100:30+70), MATH(100:30+70), BGW(100:30+70), SCI(100:30+70), REL(100:30+70), PE(50:CONT), ART(50:CONT)
        val wr100 = (perSubjectTotalOf100 * 0.7).coerceIn(0.0, 70.0)
        val cont100 = (perSubjectTotalOf100 - wr100).coerceIn(0.0, 30.0)
        val out = linkedMapOf<String, Double>()
        listOf("BAN", "ENG", "MATH", "BGW", "SCI", "REL").forEach { sub ->
            out[mk(sub, term, "CONT")] = cont100
            out[mk(sub, term, "WR")] = wr100
        }
        out[mk("PE", term, "CONT")] = per50Total.coerceIn(0.0, 50.0)
        out[mk("ART", term, "CONT")] = per50Total.coerceIn(0.0, 50.0)
        return out
    }

    @Test
    fun rule1_attendanceRuleIsOffByDefaultAndConfigurableWhenEnabled() {
        val defaultRules = ResultEvaluationRules()
        assertFalse(defaultRules.attendanceRuleEnabled)
        assertEquals(85.0, defaultRules.minAttendancePct, 0.001)

        val lowAttStudent = makeClass3Student(
            id = "s1",
            roll = 1,
            term1Marks = fullTermMarks(1, 60.0),
            x = mapOf("DAYS_1" to "100", "PRES_1" to "70") // 70%
        )
        val evalDefault = ResultRulesEngine.evaluateStudent(lowAttStudent, defaultRules, listOf(1))
        assertTrue(evalDefault.isPromoted)

        val strictRules = defaultRules.copy(
            attendanceRuleEnabled = true,
            minAttendancePct = 80.0,
            promotionCheckAttendance = true
        )
        val evalStrict = ResultRulesEngine.evaluateStudent(lowAttStudent, strictRules, listOf(1))
        assertFalse(evalStrict.isPromoted)
        assertFalse(evalStrict.attendancePassed)

        val customRelaxedRules = strictRules.copy(minAttendancePct = 70.0)
        val evalRelaxed = ResultRulesEngine.evaluateStudent(lowAttStudent, customRelaxedRules, listOf(1))
        assertTrue(evalRelaxed.isPromoted)
    }

    @Test
    fun rule2_subjectPassAndFailIndicatorStylesWorkCorrectly() {
        val mathSub = subjectsFor(3, "ইসলাম").first { it.key == "MATH" }
        val student = makeClass3Student(
            id = "s1",
            roll = 1,
            term1Marks = fullTermMarks(1, 60.0).toMutableMap().apply {
                put(mk("MATH", 1, "CONT"), 10.0)
                put(mk("MATH", 1, "WR"), 29.0) // total 39 < 40
            }
        )
        val rules = ResultEvaluationRules(showFailIndicator = true, failIndicatorStyle = FailIndicatorStyle.CROSS)
        assertTrue(ResultRulesEngine.isSubjectTermFailed(student, mathSub, 1, rules))
        assertEquals("৩৯×", ResultRulesEngine.formatTermTotalCell("৩৯", failed = true, rules = rules))

        val hiddenRules = rules.copy(showFailIndicator = false)
        assertEquals("৩৯", ResultRulesEngine.formatTermTotalCell("৩৯", failed = true, rules = hiddenRules))

        val redOnlyRules = rules.copy(failIndicatorStyle = FailIndicatorStyle.RED_ONLY)
        assertEquals("৩৯", ResultRulesEngine.formatTermTotalCell("৩৯", failed = true, rules = redOnlyRules))
    }

    @Test
    fun rule3_specialNeedsStudent33PercentPassAndCanRankAheadOfRegular() {
        val rules = ResultEvaluationRules(
            specialNeedsRuleEnabled = true,
            meritTierAllSubPassFirst = true,
            meritTierAvgPassEnabled = true
        )
        // Special needs student gets 36% across all subjects -> passes with 33% rule (Tier 0)
        val specialStudent = makeClass3Student(
            id = "sp1",
            roll = 5,
            term1Marks = fullTermMarks(1, 36.0),
            x = mapOf(X_KEY_SPECIAL_NEEDS to "1")
        )
        // Regular student gets 50% overall avg, but failed MATH (35) -> Tier 1
        val regPartialFail = makeClass3Student(
            id = "reg1",
            roll = 1,
            term1Marks = fullTermMarks(1, 55.0).toMutableMap().apply {
                put(mk("MATH", 1, "CONT"), 10.0)
                put(mk("MATH", 1, "WR"), 25.0) // 35 < 40
            }
        )
        val ranked = ResultRulesEngine.rankClassStudents(listOf(regPartialFail, specialStudent), rules)
        assertEquals("sp1", ranked[0].student.id)
        assertEquals(1, ranked[0].rank)
        assertTrue(ranked[0].eval.allSubjectsPassed)
        assertEquals("reg1", ranked[1].student.id)
        assertEquals(2, ranked[1].rank)

        // When specialNeedsRuleEnabled = false, special student has <40% everywhere -> Tier 2 (behind regPartialFail Tier 1)
        val disabledSpecial = ResultRulesEngine.rankClassStudents(
            listOf(regPartialFail, specialStudent),
            rules.copy(specialNeedsRuleEnabled = false)
        )
        assertEquals("reg1", disabledSpecial[0].student.id)
        assertEquals("sp1", disabledSpecial[1].student.id)
    }

    @Test
    fun rule5_meritTiersRespectBothTogglesAccurately() {
        val allPass = makeClass3Student("all_pass", 3, term1Marks = fullTermMarks(1, 45.0)) // avg 45%, all pass
        val avgPassOnly = makeClass3Student(
            id = "avg_only",
            roll = 2,
            term1Marks = fullTermMarks(1, 80.0).toMutableMap().apply {
                put(mk("MATH", 1, "CONT"), 10.0)
                put(mk("MATH", 1, "WR"), 20.0) // 30 < 40, but overall avg > 40%
            }
        )
        val failAll = makeClass3Student("fail_all", 1, term1Marks = fullTermMarks(1, 35.0)) // avg 35%

        // Both ON: allPass (Tier 0) -> avgPassOnly (Tier 1) -> failAll (Tier 2)
        val rulesBoth = ResultEvaluationRules(meritTierAllSubPassFirst = true, meritTierAvgPassEnabled = true)
        val rBoth = ResultRulesEngine.rankClassStudents(listOf(failAll, avgPassOnly, allPass), rulesBoth)
        assertEquals(listOf("all_pass", "avg_only", "fail_all"), rBoth.map { it.student.id })

        // Only Avg ON: avgPassOnly (higher total, Tier 0) -> allPass (lower total, Tier 0) -> failAll (Tier 1)
        val rulesAvgOnly = ResultEvaluationRules(meritTierAllSubPassFirst = false, meritTierAvgPassEnabled = true)
        val rAvg = ResultRulesEngine.rankClassStudents(listOf(failAll, allPass, avgPassOnly), rulesAvgOnly)
        assertEquals(listOf("avg_only", "all_pass", "fail_all"), rAvg.map { it.student.id })

        // Both OFF: pure score descending regardless of subject fail
        val rulesPure = ResultEvaluationRules(meritTierAllSubPassFirst = false, meritTierAvgPassEnabled = false)
        val rPure = ResultRulesEngine.rankClassStudents(listOf(failAll, allPass, avgPassOnly), rulesPure)
        assertEquals(listOf("avg_only", "all_pass", "fail_all"), rPure.map { it.student.id })
    }

    @Test
    fun rule6_dynamicTermAveragingDividesByEnteredTermsOnly() {
        val rules = ResultEvaluationRules(dynamicTermAveraging = true)
        val oneTermStudent = makeClass3Student("s1", 1, term1Marks = fullTermMarks(1, 80.0))
        val active1 = ResultRulesEngine.activeTermsForClass(listOf(oneTermStudent), rules.dynamicTermAveraging)
        assertEquals(listOf(1), active1)
        val eval1 = ResultRulesEngine.evaluateStudent(oneTermStudent, rules, active1)
        assertEquals(80.0, eval1.pct, 0.01)

        val twoTermStudent = makeClass3Student(
            "s1",
            1,
            term1Marks = fullTermMarks(1, 80.0),
            term2Marks = fullTermMarks(2, 60.0)
        )
        val active2 = ResultRulesEngine.activeTermsForClass(listOf(twoTermStudent), rules.dynamicTermAveraging)
        assertEquals(listOf(1, 2), active2)
        val eval2 = ResultRulesEngine.evaluateStudent(twoTermStudent, rules, active2)
        assertEquals(70.0, eval2.pct, 0.01)

        val staticRules = rules.copy(dynamicTermAveraging = false)
        val evalStatic = ResultRulesEngine.evaluateStudent(twoTermStudent, staticRules, listOf(1, 2, 3))
        assertEquals((80.0 + 60.0) / 3.0, evalStatic.pct, 0.01)
    }

    @Test
    fun rule7_absentVsZeroDistinctionAndCsvRoundTrip() {
        val mathSub = subjectsFor(3, "ইসলাম").first { it.key == "MATH" }
        val banSub = subjectsFor(3, "ইসলাম").first { it.key == "BAN" }

        // Student scored numeric 0 in BAN WR, Absent in MATH WR
        val base = makeClass3Student(
            id = "s_abs",
            roll = 4,
            term1Marks = mapOf(mk("BAN", 1, "CONT") to 20.0, mk("BAN", 1, "WR") to 0.0, mk("MATH", 1, "CONT") to 20.0),
            x = mapOf(absKey("MATH", 1, "WR") to "1")
        )
        assertTrue(base.hasTerm(1))
        assertFalse(base.isSubTermAbsent(banSub, 1))
        assertTrue(base.isSubTermAbsent(mathSub, 1))
        assertTrue(ResultRulesEngine.isSubjectTermFailed(base, banSub, 1, ResultEvaluationRules()))
        assertTrue(ResultRulesEngine.isSubjectTermFailed(base, mathSub, 1, ResultEvaluationRules()))

        val (headers, rows) = Repo.toCsvTable(
            list = listOf(base),
            customFields = emptyList(),
            style = CsvHeaderStyle.SYSTEM_KEYS,
            targetCls = 3
        )
        val mathWrIdx = headers.indexOf("MATH_1_WR")
        val banWrIdx = headers.indexOf("BAN_1_WR")
        assertTrue(mathWrIdx >= 0 && banWrIdx >= 0)
        assertEquals("A", rows[0][mathWrIdx])
        assertEquals("0", rows[0][banWrIdx])

        // Re-import via Repo.applyMappedCsvImport
        val csvText = Repo.toCsv(listOf(base), emptyList(), CsvHeaderStyle.SYSTEM_KEYS, targetCls = 3)
        val parsed = Repo.parseCsv(csvText)
        val cols = Repo.detectCsvColumns(parsed, emptyList())
        val imported = Repo.applyMappedCsvImport(
            rows = parsed,
            columns = cols,
            existingStudents = emptyList(),
            existingSettings = Settings()
        )
        val reimported = imported.students.single()
        assertTrue(reimported.isCompAbsent("MATH", 1, "WR"))
        assertFalse(reimported.isCompAbsent("BAN", 1, "WR"))
        assertEquals(0.0, reimported.m["BAN_1_WR"]!!, 0.001)
    }

    @Test
    fun rule8_jointMeritAndTieBreakersWorkInExactPriority() {
        val sRoll5 = makeClass3Student(
            id = "r5",
            roll = 5,
            term1Marks = fullTermMarks(1, 75.0),
            x = mapOf("DAYS_1" to "100", "PRES_1" to "95", "ACT_1" to "খ", "DISC_1" to "খ", "COND_1" to "খ")
        )
        val sRoll2 = makeClass3Student(
            id = "r2",
            roll = 2,
            term1Marks = fullTermMarks(1, 75.0),
            x = mapOf("DAYS_1" to "100", "PRES_1" to "90", "ACT_1" to "ক", "DISC_1" to "ক", "COND_1" to "ক")
        )

        // Default: joint OFF, all extra tie-breakers OFF, prevRoll ON -> Roll 2 ranks 1, Roll 5 ranks 2
        val rankedPrevRoll = ResultRulesEngine.rankClassStudents(
            listOf(sRoll5, sRoll2),
            ResultEvaluationRules(jointMeritEnabled = false, tieBreakPrevRoll = true)
        )
        assertEquals("r2", rankedPrevRoll[0].student.id)
        assertEquals(1, rankedPrevRoll[0].rank)
        assertFalse(rankedPrevRoll[0].isJointRank)

        // Attendance tie-breaker ON -> sRoll5 (95%) beats sRoll2 (90%)
        val rankedAtt = ResultRulesEngine.rankClassStudents(
            listOf(sRoll5, sRoll2),
            ResultEvaluationRules(jointMeritEnabled = false, tieBreakAttendance = true, tieBreakPrevRoll = true)
        )
        assertEquals("r5", rankedAtt[0].student.id)

        // Joint Merit ON with all tie-breakers OFF -> both share Joint Rank 1
        val rankedJoint = ResultRulesEngine.rankClassStudents(
            listOf(sRoll5, sRoll2),
            ResultEvaluationRules(
                jointMeritEnabled = true,
                tieBreakAttendance = false,
                tieBreakTraits = false,
                tieBreakPrevRoll = false
            )
        )
        assertEquals(1, rankedJoint[0].rank)
        assertEquals(1, rankedJoint[1].rank)
        assertTrue(rankedJoint[0].isJointRank)
        assertTrue(rankedJoint[1].isJointRank)

        // Traits tie-breaker ON (without attendance) -> 'ক' (3) beats 'খ' (2)
        val rankedTraits = ResultRulesEngine.rankClassStudents(
            listOf(sRoll5, sRoll2),
            ResultEvaluationRules(
                jointMeritEnabled = true,
                tieBreakAttendance = false,
                tieBreakTraits = true,
                tieBreakPrevRoll = false
            )
        )
        assertEquals("r2", rankedTraits[0].student.id)
        assertEquals(1, rankedTraits[0].rank)
        assertFalse(rankedTraits[0].isJointRank)
        assertEquals(2, rankedTraits[1].rank)
    }

    @Test
    fun settingsResultRulesRoundTripJsonAndFirestoreMap() {
        val rules = ResultEvaluationRules(
            attendanceRuleEnabled = true,
            minAttendancePct = 82.5,
            subjectPassRuleEnabled = true,
            regularPassPct = 40.0,
            showFailIndicator = true,
            failIndicatorStyle = FailIndicatorStyle.FAIL_BN,
            specialNeedsRuleEnabled = true,
            specialNeedsPassPct = 33.0,
            promotionCheckAvgPass = true,
            promotionCheckAttendance = true,
            promotionCheckAllSubjects = true,
            meritTierAllSubPassFirst = false,
            meritTierAvgPassEnabled = true,
            meritFailSubCountPriority = false,
            meritRankForFailedStudents = false,
            dynamicTermAveraging = true,
            absentCountsAsFail = false,
            jointMeritEnabled = true,
            tieBreakAttendance = true,
            tieBreakTraits = true,
            tieBreakPrevRoll = false,
            ignoredGuidelineIds = setOf("GOVT_3_1_ATTENDANCE", "GOVT_4_2_PROGRESS")
        )
        val fromMap = ResultEvaluationRules.fromMap(rules.toFirestoreMap())
        assertEquals(rules, fromMap)

        val settings = Settings(school = "টেস্ট স্কুল", resultRules = rules)
        val json = Repo.toJson(emptyList(), settings)
        val restored = Repo.fromBackupJson(json)
        assertEquals(rules, restored.settings.resultRules)
    }

    @Test
    fun rule2_disablingSubjectPassRuleAlsoDisablesAnnualSubjectFailures() {
        val student = makeClass3Student(
            id = "s_off",
            roll = 1,
            term1Marks = fullTermMarks(1, 60.0).toMutableMap().apply {
                put(mk("MATH", 1, "CONT"), 10.0)
                put(mk("MATH", 1, "WR"), 20.0) // 30 < 40, overall avg > 40%
            }
        )
        val enabledEval = ResultRulesEngine.evaluateStudent(
            student = student,
            rules = ResultEvaluationRules(subjectPassRuleEnabled = true),
            classActiveTerms = listOf(1),
            scopedTerm = 0
        )
        assertFalse(enabledEval.allSubjectsPassed)
        assertTrue("MATH" in enabledEval.failedSubjectKeys)
        assertEquals(1, enabledEval.meritTier)

        val disabledEval = ResultRulesEngine.evaluateStudent(
            student = student,
            rules = ResultEvaluationRules(subjectPassRuleEnabled = false),
            classActiveTerms = listOf(1),
            scopedTerm = 0
        )
        assertTrue(disabledEval.allSubjectsPassed)
        assertTrue(disabledEval.failedSubjectKeys.isEmpty())
        assertEquals(0, disabledEval.meritTier)
    }

    @Test
    fun rule7_absentCountsAsFailToggleControlsAbsentWithPassingOtherComponent() {
        val mathSub = subjectsFor(1, "ইসলাম").first { it.key == "MATH" } // Class 1: 50 cont + 50 wr = 100
        val st = Student(
            id = "c1_abs",
            cls = 1,
            roll = 1,
            name = "আরিফ",
            m = mapOf(mk("MATH", 1, "CONT") to 45.0), // 45 >= 40, but WR is Absent ('A')
            x = mapOf(absKey("MATH", 1, "WR") to "1")
        )
        assertTrue(st.isSubTermAbsent(mathSub, 1))
        assertTrue(ResultRulesEngine.isSubjectTermFailed(st, mathSub, 1, ResultEvaluationRules(absentCountsAsFail = true)))
        assertFalse(ResultRulesEngine.isSubjectTermFailed(st, mathSub, 1, ResultEvaluationRules(absentCountsAsFail = false)))
    }

    @Test
    fun rule5_below40AndFailedSubjectsOrderByFinalSubjectAvgFailCountFirst() {
        // Class 3 total max = 700 (6*100 + 2*50). Pass = 40%.
        // Student A (fail1LowTotal): avg < 40%, ONLY 1 subject avg < 40% (BAN: (30+40)/2=35 < 40), others = 40 (PE/ART = 20)
        // Total avg = 35 + 40 + 40 + 40 + 40 + 40 + 20 + 20 = 275 / 700 = 39.29% (< 40%)
        val fail1 = makeClass3Student(
            id = "fail_1",
            roll = 3,
            term1Marks = fullTermMarks(1, 40.0, 20.0).toMutableMap().apply {
                put(mk("BAN", 1, "CONT"), 10.0)
                put(mk("BAN", 1, "WR"), 20.0) // 30
            },
            term2Marks = fullTermMarks(2, 40.0, 20.0).toMutableMap().apply {
                put(mk("BAN", 2, "CONT"), 10.0)
                put(mk("BAN", 2, "WR"), 30.0) // 40 -> avg 35 (< 40%)
            }
        )
        // Student B (fail2HigherTotal): avg < 40%, 2 subjects avg < 40% (BAN=30, ENG=35), others = 41 -> higher total 277/700 = 39.57%!
        val fail2 = makeClass3Student(
            id = "fail_2",
            roll = 2,
            term1Marks = fullTermMarks(1, 41.0, 21.0).toMutableMap().apply {
                put(mk("BAN", 1, "CONT"), 10.0)
                put(mk("BAN", 1, "WR"), 20.0) // 30
                put(mk("ENG", 1, "CONT"), 10.0)
                put(mk("ENG", 1, "WR"), 25.0) // 35
            },
            term2Marks = fullTermMarks(2, 41.0, 21.0).toMutableMap().apply {
                put(mk("BAN", 2, "CONT"), 10.0)
                put(mk("BAN", 2, "WR"), 20.0) // 30
                put(mk("ENG", 2, "CONT"), 10.0)
                put(mk("ENG", 2, "WR"), 25.0) // 35
            }
        )
        // Student C (fail3): 3 subjects < 40% (BAN=30, ENG=30, PE=18 -> 18/50=36%) -> 278/700 = 39.71%
        val fail3 = makeClass3Student(
            id = "fail_3",
            roll = 1,
            term1Marks = fullTermMarks(1, 44.5, 22.0).toMutableMap().apply {
                put(mk("BAN", 1, "CONT"), 10.0)
                put(mk("BAN", 1, "WR"), 20.0)
                put(mk("ENG", 1, "CONT"), 10.0)
                put(mk("ENG", 1, "WR"), 20.0)
                put(mk("PE", 1, "CONT"), 18.0)
            },
            term2Marks = fullTermMarks(2, 44.5, 22.0).toMutableMap().apply {
                put(mk("BAN", 2, "CONT"), 10.0)
                put(mk("BAN", 2, "WR"), 20.0)
                put(mk("ENG", 2, "CONT"), 10.0)
                put(mk("ENG", 2, "WR"), 20.0)
                put(mk("PE", 2, "CONT"), 18.0)
            }
        )
        // Student D (passed via average across 2 terms: Term1 BAN=30, Term2 BAN=50 -> avg=40 -> 0 fails!)
        val passByAvg = makeClass3Student(
            id = "pass_0",
            roll = 4,
            term1Marks = fullTermMarks(1, 40.0, 20.0).toMutableMap().apply {
                put(mk("BAN", 1, "CONT"), 10.0)
                put(mk("BAN", 1, "WR"), 20.0) // 30
            },
            term2Marks = fullTermMarks(2, 40.0, 20.0).toMutableMap().apply {
                put(mk("BAN", 2, "CONT"), 15.0)
                put(mk("BAN", 2, "WR"), 35.0) // 50 -> final avg = 40 (>= 40%)
            }
        )

        val rules = ResultEvaluationRules()
        val ranked = ResultRulesEngine.rankClassStudents(listOf(fail3, fail2, fail1, passByAvg), rules)
        assertEquals(listOf("pass_0", "fail_1", "fail_2", "fail_3"), ranked.map { it.student.id })
        assertEquals(listOf(1, 2, 3, 4), ranked.map { it.rank })

        // With meritRankForFailedStudents = false, pass_0 gets rank 1 and failed (<40%) students get rank 0
        val noFailedRanks = ResultRulesEngine.rankClassStudents(
            listOf(fail3, fail2, fail1, passByAvg),
            rules.copy(meritRankForFailedStudents = false)
        )
        assertEquals(listOf("pass_0", "fail_1", "fail_2", "fail_3"), noFailedRanks.map { it.student.id })
        assertEquals(listOf(1, 0, 0, 0), noFailedRanks.map { it.rank })
        assertTrue(noFailedRanks.drop(1).none { it.isJointRank })
    }

    @Test
    fun rule9_coreSubjectsFixedModeClass1Uses300AndClass3Uses600AndIgnoresExcludedFailures() {
        val coreRules = ResultEvaluationRules(coreSubjectsOnlyEnabled = true)

        // Class 1 student: BAN=80, ENG=70, MATH=90 -> 240/300 (80%)
        // Excluded subjects: SOC=5 (fail), REL=0 (fail), PE=Absent, ART=10 (fail)
        val c1 = Student(
            id = "c1_core",
            cls = 1,
            roll = 1,
            name = "তানভীর",
            m = mapOf(
                mk("BAN", 1, "CONT") to 40.0, mk("BAN", 1, "WR") to 40.0,
                mk("ENG", 1, "CONT") to 35.0, mk("ENG", 1, "WR") to 35.0,
                mk("MATH", 1, "CONT") to 45.0, mk("MATH", 1, "WR") to 45.0,
                mk("SOC", 1, "CONT") to 5.0,
                mk("REL", 1, "CONT") to 0.0,
                mk("ART", 1, "CONT") to 10.0
            ),
            x = mapOf(absKey("PE", 1, "CONT") to "1")
        )
        val evalC1 = ResultRulesEngine.evaluateStudent(c1, coreRules, listOf(1))
        assertEquals(300.0, evalC1.maxTotal, 0.001)
        assertEquals(240.0, evalC1.obtainedAvgTotal, 0.001)
        assertEquals(80.0, evalC1.pct, 0.01)
        assertEquals("A", evalC1.grade)
        assertTrue(evalC1.allSubjectsPassed)
        assertTrue(evalC1.failedSubjectKeys.isEmpty())
        assertTrue(evalC1.isPromoted)

        // Class 3 student: 6 core subjects each 75 -> 450/600 (75%), PE=5, ART=0
        val c3Marks = fullTermMarks(1, 75.0).toMutableMap().apply {
            put(mk("PE", 1, "CONT"), 5.0)
            put(mk("ART", 1, "CONT"), 0.0)
        }
        val c3 = makeClass3Student("c3_core", roll = 2, term1Marks = c3Marks)
        val evalC3 = ResultRulesEngine.evaluateStudent(c3, coreRules, listOf(1))
        assertEquals(600.0, evalC3.maxTotal, 0.001)
        assertEquals(450.0, evalC3.obtainedAvgTotal, 0.001)
        assertEquals(75.0, evalC3.pct, 0.01)
        assertTrue(evalC3.allSubjectsPassed)
        assertTrue(evalC3.failedSubjectKeys.isEmpty())
        assertTrue(evalC3.isPromoted)

        // Ranking uses 300/600 totals, ignoring excluded subjects even if excluded scores differ
        val c3HighArt = makeClass3Student(
            "c3_high_art",
            roll = 1,
            term1Marks = fullTermMarks(1, 70.0).toMutableMap().apply {
                put(mk("PE", 1, "CONT"), 50.0)
                put(mk("ART", 1, "CONT"), 50.0)
            }
        )
        val ranked = ResultRulesEngine.rankClassStudents(listOf(c3HighArt, c3), coreRules)
        assertEquals("c3_core", ranked[0].student.id) // 450 > 420 even though c3HighArt has 520 total with PE+ART
        assertEquals(1, ranked[0].rank)
        assertEquals(2, ranked[1].rank)
    }

    @Test
    fun rule9_customClassSyllabusTierFollows300Or600Rule() {
        val settings = Settings(
            customClasses = listOf(
                CustomClassDef(id = 6, nameBn = "শিশু শ্রেণি", shortBn = "শিশু", syllabusTier = 1),
                CustomClassDef(id = 7, nameBn = "ষষ্ঠ শ্রেণি", shortBn = "৬ষ্ঠ", syllabusTier = 3)
            ),
            resultRules = ResultEvaluationRules(coreSubjectsOnlyEnabled = true)
        )
        val lowerCustom = Student(
            id = "cc_low",
            cls = 6,
            roll = 1,
            name = "শিশু ১",
            m = mapOf(
                mk("BAN", 1, "CONT") to 40.0, mk("BAN", 1, "WR") to 40.0,
                mk("ENG", 1, "CONT") to 40.0, mk("ENG", 1, "WR") to 40.0,
                mk("MATH", 1, "CONT") to 40.0, mk("MATH", 1, "WR") to 40.0,
                mk("SOC", 1, "CONT") to 45.0
            )
        )
        val evalLow = ResultRulesEngine.evaluateStudent(lowerCustom, settings.resultRules, listOf(1), settings = settings)
        assertEquals(300.0, evalLow.maxTotal, 0.001)
        assertEquals(240.0, evalLow.obtainedAvgTotal, 0.001)

        val upperCustom = Student(
            id = "cc_up",
            cls = 7,
            roll = 1,
            name = "ষষ্ঠ ১",
            m = fullTermMarks(1, 60.0)
        )
        val evalUp = ResultRulesEngine.evaluateStudent(upperCustom, settings.resultRules, listOf(1), settings = settings)
        assertEquals(600.0, evalUp.maxTotal, 0.001)
        assertEquals(360.0, evalUp.obtainedAvgTotal, 0.001)
    }

    @Test
    fun rule9_excludedSubjectsFailIndicatorToggleControlsDisplayWithoutAffectingEval() {
        val artSub = subjectsFor(3, "ইসলাম").first { it.key == "ART" }
        val peSub = subjectsFor(3, "ইসলাম").first { it.key == "PE" }
        val mathSub = subjectsFor(3, "ইসলাম").first { it.key == "MATH" }
        val st = makeClass3Student(
            id = "s_disp",
            roll = 1,
            term1Marks = fullTermMarks(1, 70.0).toMutableMap().apply {
                put(mk("ART", 1, "CONT"), 10.0) // 10/50 = 20% (fail if displayed)
            },
            x = mapOf(absKey("PE", 1, "CONT") to "1")
        )

        val rulesHide = ResultEvaluationRules(
            coreSubjectsOnlyEnabled = true,
            excludedSubjectsShowFailIndicator = false,
            showFailIndicator = true,
            failIndicatorStyle = FailIndicatorStyle.ASTERISK
        )
        assertFalse(ResultRulesEngine.isSubjectTermDisplayFailed(st, artSub, 1, rulesHide))
        assertFalse(ResultRulesEngine.isSubjectAnnualDisplayFailed(st, artSub, listOf(1), rulesHide))
        assertFalse(ResultRulesEngine.shouldShowAbsentAsFail(st.cls, peSub.key, rulesHide))
        assertFalse(ResultRulesEngine.isSubjectTermDisplayFailed(st, mathSub, 1, rulesHide))

        val rulesShow = rulesHide.copy(excludedSubjectsShowFailIndicator = true)
        assertTrue(ResultRulesEngine.isSubjectTermDisplayFailed(st, artSub, 1, rulesShow))
        assertTrue(ResultRulesEngine.isSubjectAnnualDisplayFailed(st, artSub, listOf(1), rulesShow))
        assertTrue(ResultRulesEngine.shouldShowAbsentAsFail(st.cls, peSub.key, rulesShow))

        // Evaluation result stays 100% unaffected regardless of display toggle
        val evalHide = ResultRulesEngine.evaluateStudent(st, rulesHide, listOf(1))
        val evalShow = ResultRulesEngine.evaluateStudent(st, rulesShow, listOf(1))
        assertEquals(evalHide, evalShow)
        assertTrue(evalShow.allSubjectsPassed)
        assertTrue(evalShow.failedSubjectKeys.isEmpty())
    }

    @Test
    fun rule9_customSubjectSelectionAndSerializationRoundTripAndBackwardsCompat() {
        val customRules = ResultEvaluationRules(
            coreSubjectsOnlyEnabled = true,
            excludedSubjectsShowFailIndicator = true,
            useCustomSubjectSelection = true,
            customLowerCoreKeys = setOf("BAN", "ENG", "MATH", "REL"), // 100+100+100+50 = 350
            customUpperCoreKeys = setOf("BAN", "ENG", "MATH", "SCI")  // 400
        )

        val c1 = Student(
            id = "c1_custom",
            cls = 1,
            roll = 1,
            name = "রাফি",
            m = mapOf(
                mk("BAN", 1, "CONT") to 40.0, mk("BAN", 1, "WR") to 40.0,
                mk("ENG", 1, "CONT") to 35.0, mk("ENG", 1, "WR") to 35.0,
                mk("MATH", 1, "CONT") to 40.0, mk("MATH", 1, "WR") to 40.0,
                mk("REL", 1, "CONT") to 40.0,
                mk("ART", 1, "CONT") to 10.0
            )
        )
        val evalCustom = ResultRulesEngine.evaluateStudent(c1, customRules, listOf(1))
        assertEquals(350.0, evalCustom.maxTotal, 0.001)
        assertEquals(270.0, evalCustom.obtainedAvgTotal, 0.001)

        // Switching useCustomSubjectSelection back to false restores fixed 300/600 rule cleanly
        val fixedAgain = customRules.copy(useCustomSubjectSelection = false)
        val evalFixed = ResultRulesEngine.evaluateStudent(c1, fixedAgain, listOf(1))
        assertEquals(300.0, evalFixed.maxTotal, 0.001)
        assertEquals(230.0, evalFixed.obtainedAvgTotal, 0.001)

        // Firestore map & JSON backup round-trip
        val fromMap = ResultEvaluationRules.fromMap(customRules.toFirestoreMap())
        assertEquals(customRules, fromMap)

        val json = Repo.toJson(emptyList(), Settings(resultRules = customRules))
        val restored = Repo.fromBackupJson(json)
        assertEquals(customRules, restored.settings.resultRules)

        // Old maps missing Rule 9 keys default safely to OFF & standard fixed defaults
        val legacyMap = mapOf<String, Any?>("attendanceRuleEnabled" to false)
        val fromLegacy = ResultEvaluationRules.fromMap(legacyMap)
        assertFalse(fromLegacy.coreSubjectsOnlyEnabled)
        assertFalse(fromLegacy.excludedSubjectsShowFailIndicator)
        assertFalse(fromLegacy.useCustomSubjectSelection)
        assertEquals(DEFAULT_CORE_LOWER_SUBJECTS, fromLegacy.customLowerCoreKeys)
        assertEquals(DEFAULT_CORE_UPPER_SUBJECTS, fromLegacy.customUpperCoreKeys)
    }

    @Test
    fun rule9_singleTermSummaryAndTabulationShowAllSubjectsWhileComputingCoreTotals() {
        val rulesHide = ResultEvaluationRules(
            coreSubjectsOnlyEnabled = true,
            excludedSubjectsShowFailIndicator = false,
            showFailIndicator = true,
            failIndicatorStyle = FailIndicatorStyle.ASTERISK
        )
        val st1 = makeClass3Student(
            id = "st1",
            roll = 1,
            term1Marks = fullTermMarks(1, 80.0).toMutableMap().apply {
                put(mk("PE", 1, "CONT"), 10.0) // < 20 (fail if shown)
                put(mk("ART", 1, "CONT"), 45.0)
            }
        )
        val settingsHide = Settings(resultRules = rulesHide)

        val summaryHide = SingleTermReportPdfGen.computeTermSummary(st1, 1, settingsHide, listOf(st1))
        assertEquals(8, summaryHide.rows.size) // All 8 Class 3 subjects remain displayed
        assertEquals(600, summaryHide.totalFullMarks)
        assertEquals("৪৮০", summaryHide.totalObtainedText)
        assertEquals("৪৮০", summaryHide.totalClassHighestText)
        assertEquals("৮০%", summaryHide.percentageText)
        val peRowHide = summaryHide.rows.first { it.subject.key == "PE" }
        assertEquals("১০", peRowHide.totalText)
        assertFalse(peRowHide.totalFailedOrAbsent)

        val settingsShow = Settings(resultRules = rulesHide.copy(excludedSubjectsShowFailIndicator = true))
        val summaryShow = SingleTermReportPdfGen.computeTermSummary(st1, 1, settingsShow, listOf(st1))
        val peRowShow = summaryShow.rows.first { it.subject.key == "PE" }
        assertEquals("১০*", peRowShow.totalText)
        assertTrue(peRowShow.totalFailedOrAbsent)
        assertEquals("৪৮০", summaryShow.totalObtainedText)

        // TabulationPlanner preserves all 8 subject groups while showing 600 full marks & 480 obtained
        val pages = TabulationPlanner.buildPages(
            students = listOf(st1),
            settings = settingsHide,
            config = TabulationConfig(
                selectedClass = 3,
                termScope = TabulationTermScope.TERM_1,
                numeralMode = TabulationNumeralMode.BENGALI
            )
        )
        assertEquals(1, pages.size)
        val page = pages.single()
        assertEquals(8, page.subjectGroups.size)
        val row = page.rows.single()
        assertEquals("৪৮০", row.totalText)
        assertEquals("৪৮০", row.highestText)
        assertEquals("৮০%", row.pctText)
        assertEquals("১", row.meritRankText)
        val peGroupIdx = page.subjectGroups.indexOfFirst { it.key == "PE" }
        val peTotalCell = row.subjectCells[peGroupIdx].last()
        assertEquals("১০", peTotalCell.text)
        assertFalse(peTotalCell.isFailed)
    }

    @Test
    fun rule9_coreSubjectsSummaryNote_explainsThreeAndSixSubjectTotals() {
        val c2 = Student(id = "c2", cls = 2, roll = 1, name = "তুলি")
        val c5 = Student(id = "c5", cls = 5, roll = 1, name = "রাফি")

        val offRules = ResultEvaluationRules(coreSubjectsOnlyEnabled = false)
        assertEquals(null, ResultRulesEngine.coreSubjectsSummaryNote(c2, offRules))
        assertEquals(null, ResultRulesEngine.coreSubjectsSummaryNote(c5, offRules))

        val coreOnRules = ResultEvaluationRules(coreSubjectsOnlyEnabled = true)
        val noteLower = ResultRulesEngine.coreSubjectsSummaryNote(c2, coreOnRules)!!
        assertTrue(noteLower.contains("৩টি বিষয়ে"))
        assertTrue(noteLower.contains("বাংলা, ইংরেজি, গণিত"))
        assertTrue(noteLower.contains("৩০০"))
        assertTrue(noteLower.contains("যোগ হয়নি"))

        val noteUpper = ResultRulesEngine.coreSubjectsSummaryNote(c5, coreOnRules)!!
        assertTrue(noteUpper.contains("৬টি বিষয়ে"))
        assertTrue(noteUpper.contains("৬০০"))
        assertTrue(noteUpper.contains("স্বাস্থ্য শিক্ষা ও শিল্পকলা"))
        assertTrue(noteUpper.contains("যোগ হয়নি"))

        val customAllSelected = coreOnRules.copy(
            useCustomSubjectSelection = true,
            customUpperCoreKeys = setOf("BAN", "ENG", "MATH", "BGW", "SCI", "REL", "PE", "ART")
        )
        assertEquals(null, ResultRulesEngine.coreSubjectsSummaryNote(c5, customAllSelected))

        val customFourSelected = coreOnRules.copy(
            useCustomSubjectSelection = true,
            customUpperCoreKeys = setOf("BAN", "ENG", "MATH", "SCI")
        )
        val customNote = ResultRulesEngine.coreSubjectsSummaryNote(c5, customFourSelected)!!
        assertTrue(customNote.contains("নির্বাচিত ৪টি বিষয়ে"))
        assertTrue(customNote.contains("৪০০"))
    }

    @Test
    fun componentAndAnnualPassModesWorkAcrossWrittenAndNonWrittenSubjects() {
        val class3Subs = subjectsFor(3, "ইসলাম")
        val mathSub = class3Subs.first { it.key == "MATH" } // max 100 (30 CONT + 70 WR) -> 40% is 12 / 28 / 40
        val peSub = class3Subs.first { it.key == "PE" } // max 50 (written = 0) -> 40% is 20

        // CONT = 0, WR = 42 (total 42 >= 40)
        val wrHeavy = makeClass3Student(
            id = "wr_heavy",
            roll = 1,
            term1Marks = fullTermMarks(1, 60.0).toMutableMap().apply {
                put(mk("MATH", 1, "CONT"), 0.0)
                put(mk("MATH", 1, "WR"), 42.0)
                put(mk("PE", 1, "CONT"), 20.0)
            }
        )
        // COMBINED: 42 >= 40 -> pass
        assertFalse(
            ResultRulesEngine.isSubjectTermFailed(
                wrHeavy,
                mathSub,
                1,
                ResultEvaluationRules(subjectComponentPassMode = SubjectComponentPassMode.COMBINED)
            )
        )
        // BOTH_SEPARATE: CONT 0 < 12 -> fail; PE (written=0) CONT 20 >= 20 -> pass
        val bothRules = ResultEvaluationRules(subjectComponentPassMode = SubjectComponentPassMode.BOTH_SEPARATE)
        assertTrue(ResultRulesEngine.isSubjectTermFailed(wrHeavy, mathSub, 1, bothRules))
        assertFalse(ResultRulesEngine.isSubjectTermFailed(wrHeavy, peSub, 1, bothRules))
        // WRITTEN_AND_COMBINED: WR 42 >= 28 AND total 42 >= 40 -> pass
        val wrAndCombRules = ResultEvaluationRules(subjectComponentPassMode = SubjectComponentPassMode.WRITTEN_AND_COMBINED)
        assertFalse(ResultRulesEngine.isSubjectTermFailed(wrHeavy, mathSub, 1, wrAndCombRules))

        // CONT = 25, WR = 20 (total 45 >= 40, WR 20 < 28) -> WRITTEN_AND_COMBINED must fail
        val lowWr = makeClass3Student(
            id = "low_wr",
            roll = 2,
            term1Marks = fullTermMarks(1, 60.0).toMutableMap().apply {
                put(mk("MATH", 1, "CONT"), 25.0)
                put(mk("MATH", 1, "WR"), 20.0)
            }
        )
        assertTrue(ResultRulesEngine.isSubjectTermFailed(lowWr, mathSub, 1, wrAndCombRules))
        assertTrue(ResultRulesEngine.isSubjectTermFailed(lowWr, mathSub, 1, bothRules))

        // Legacy TOTAL-only entry without CONT/WR breakdown falls back cleanly to total threshold
        val legacyTotalOnly = Student(
            id = "leg",
            cls = 3,
            roll = 3,
            name = "লেগ্যাসি",
            m = mapOf(mk("MATH", 1, "TOTAL") to 45.0)
        )
        assertFalse(ResultRulesEngine.isSubjectTermFailed(legacyTotalOnly, mathSub, 1, bothRules))

        // Annual modes across 3 terms: Term 1 (15+20=35, fail), Term 2 (15+45=60), Term 3 (15+45=60)
        // Avg total = 51.67 >= 40; Avg CONT = 15 >= 12; Avg WR = 36.67 >= 28
        val term1FailStudent = makeClass3Student(
            id = "t1_fail",
            roll = 4,
            term1Marks = fullTermMarks(1, 60.0).toMutableMap().apply {
                put(mk("MATH", 1, "CONT"), 15.0)
                put(mk("MATH", 1, "WR"), 20.0)
            },
            term2Marks = fullTermMarks(2, 60.0).toMutableMap().apply {
                put(mk("MATH", 2, "CONT"), 15.0)
                put(mk("MATH", 2, "WR"), 45.0)
            },
            term3Marks = fullTermMarks(3, 60.0).toMutableMap().apply {
                put(mk("MATH", 3, "CONT"), 15.0)
                put(mk("MATH", 3, "WR"), 45.0)
            }
        )
        assertFalse(
            ResultRulesEngine.isSubjectAnnualFailed(
                term1FailStudent,
                mathSub,
                listOf(1, 2, 3),
                ResultEvaluationRules(annualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_TOTAL)
            )
        )
        assertFalse(
            ResultRulesEngine.isSubjectAnnualFailed(
                term1FailStudent,
                mathSub,
                listOf(1, 2, 3),
                ResultEvaluationRules(
                    subjectComponentPassMode = SubjectComponentPassMode.BOTH_SEPARATE,
                    annualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_COMPONENTS
                )
            )
        )
        assertTrue(
            ResultRulesEngine.isSubjectAnnualFailed(
                term1FailStudent,
                mathSub,
                listOf(1, 2, 3),
                ResultEvaluationRules(annualPassAggregationMode = AnnualPassAggregationMode.EVERY_TERM_MUST_PASS)
            )
        )
    }

    @Test
    fun absentPolicies_passIfAvgOrTotalPassesAndWrittenAbsentOnlyFailWorkEndToEnd() {
        val mathSub = subjectsFor(3, "ইসলাম").first { it.key == "MATH" } // 30 CONT + 70 WR
        // Case 1: Term 1 CONT is Absent ('A') but WR = 48 (so total = 48 >= 40), Terms 2 & 3 normal 60
        // Reproduces student passing term via 0/A+WR>=40 and passing annually
        val contAbsentStrongWr = makeClass3Student(
            id = "s_cont_a",
            roll = 7,
            name = "সিনিয়া",
            term1Marks = fullTermMarks(1, 60.0).toMutableMap().apply {
                remove(mk("MATH", 1, "CONT"))
                put(mk("MATH", 1, "WR"), 48.0)
            },
            term2Marks = fullTermMarks(2, 60.0),
            term3Marks = fullTermMarks(3, 60.0),
            x = mapOf(absKey("MATH", 1, "CONT") to "1")
        )

        // Default ANY_ABSENT_IS_FAIL: fails Term 1 and Annual
        val strictAbsRules = ResultEvaluationRules(absentFailPolicy = AbsentFailPolicy.ANY_ABSENT_IS_FAIL)
        assertTrue(ResultRulesEngine.isSubjectTermFailed(contAbsentStrongWr, mathSub, 1, strictAbsRules))
        assertTrue(ResultRulesEngine.isSubjectAnnualFailed(contAbsentStrongWr, mathSub, listOf(1, 2, 3), strictAbsRules))

        // PASS_IF_AVG_OR_TOTAL_PASSES (A = 0): passes Term 1 (48 >= 40) AND passes Annual (fail count = 0)
        val flexAbsRules = ResultEvaluationRules(
            absentCountsAsFail = false,
            absentFailPolicy = AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
        )
        assertFalse(ResultRulesEngine.isSubjectTermFailed(contAbsentStrongWr, mathSub, 1, flexAbsRules))
        assertFalse(ResultRulesEngine.isSubjectAnnualFailed(contAbsentStrongWr, mathSub, listOf(1, 2, 3), flexAbsRules))
        val flexEval = ResultRulesEngine.evaluateStudent(contAbsentStrongWr, flexAbsRules, listOf(1, 2, 3))
        assertTrue(flexEval.allSubjectsPassed)
        assertTrue(flexEval.failedSubjectKeys.isEmpty())

        // WRITTEN_ABSENT_ONLY_FAIL: CONT=A with WR=48 passes; WR=A even with high CONT fails
        val wrOnlyAbsRules = ResultEvaluationRules(
            absentCountsAsFail = true,
            absentFailPolicy = AbsentFailPolicy.WRITTEN_ABSENT_ONLY_FAIL
        )
        assertFalse(ResultRulesEngine.isSubjectTermFailed(contAbsentStrongWr, mathSub, 1, wrOnlyAbsRules))
        assertFalse(ResultRulesEngine.isSubjectAnnualFailed(contAbsentStrongWr, mathSub, listOf(1, 2, 3), wrOnlyAbsRules))

        val class1Math = subjectsFor(1, "ইসলাম").first { it.key == "MATH" } // 50 CONT + 50 WR
        val wrAbsentHighCont = Student(
            id = "c1_wr_a",
            cls = 1,
            roll = 1,
            name = "রাফি",
            m = mapOf(mk("MATH", 1, "CONT") to 45.0),
            x = mapOf(absKey("MATH", 1, "WR") to "1")
        )
        assertTrue(ResultRulesEngine.isSubjectTermFailed(wrAbsentHighCont, class1Math, 1, wrOnlyAbsRules))
        assertFalse(ResultRulesEngine.isSubjectTermFailed(wrAbsentHighCont, class1Math, 1, flexAbsRules))

        // Case 2: Term 1 fully Absent in MATH (0), Terms 2 & 3 = 65 -> 3-term avg = 130/3 = 43.33 >= 40
        // Under PASS_IF_AVG_OR_TOTAL_PASSES: coreFailCount = 0 and Tabulation annual avg cell must NOT be failed
        val term1FullyAbsPassByAvg = makeClass3Student(
            id = "s_t1_abs_avg",
            roll = 8,
            term1Marks = fullTermMarks(1, 60.0).toMutableMap().apply {
                remove(mk("MATH", 1, "CONT"))
                remove(mk("MATH", 1, "WR"))
            },
            term2Marks = fullTermMarks(2, 65.0),
            term3Marks = fullTermMarks(3, 65.0),
            x = mapOf(
                absKey("MATH", 1, "CONT") to "1",
                absKey("MATH", 1, "WR") to "1"
            )
        )
        assertTrue(ResultRulesEngine.isSubjectTermFailed(term1FullyAbsPassByAvg, mathSub, 1, flexAbsRules))
        assertFalse(ResultRulesEngine.isSubjectAnnualFailed(term1FullyAbsPassByAvg, mathSub, listOf(1, 2, 3), flexAbsRules))

        val pages = TabulationPlanner.buildPages(
            students = listOf(term1FullyAbsPassByAvg),
            settings = Settings(resultRules = flexAbsRules),
            config = TabulationConfig(
                selectedClass = 3,
                termScope = TabulationTermScope.FINAL_AVG,
                numeralMode = TabulationNumeralMode.BENGALI
            )
        )
        val row = pages.single().rows.single()
        assertEquals("০", row.failCountText)
        val mathIdx = pages.single().subjectGroups.indexOfFirst { it.key == "MATH" }
        val mathAvgCell = row.subjectCells[mathIdx].last()
        assertFalse(mathAvgCell.isFailed)
    }

    @Test
    fun maxCustomRulesFirestoreMapStaysWithin30KeysAndRoundTripsAllEvalModes() {
        val fullyCustomized = ResultEvaluationRules(
            attendanceRuleEnabled = true,
            minAttendancePct = 80.0,
            subjectPassRuleEnabled = true,
            regularPassPct = 40.0,
            showFailIndicator = true,
            failIndicatorStyle = FailIndicatorStyle.CROSS,
            specialNeedsRuleEnabled = true,
            specialNeedsPassPct = 33.0,
            promotionCheckAvgPass = true,
            promotionCheckAttendance = true,
            promotionCheckAllSubjects = true,
            meritTierAllSubPassFirst = true,
            meritTierAvgPassEnabled = true,
            meritFailSubCountPriority = false,
            meritRankForFailedStudents = false,
            dynamicTermAveraging = true,
            absentCountsAsFail = true,
            jointMeritEnabled = true,
            tieBreakAttendance = true,
            tieBreakTraits = true,
            tieBreakPrevRoll = false,
            coreSubjectsOnlyEnabled = true,
            excludedSubjectsShowFailIndicator = true,
            useCustomSubjectSelection = true,
            customLowerCoreKeys = setOf("BAN", "ENG", "MATH", "REL"),
            customUpperCoreKeys = setOf("BAN", "ENG", "MATH", "SCI"),
            ageBaseDate = "01/01/2026",
            ignoredGuidelineIds = setOf("GOVT_3_1_ATTENDANCE"),
            rollOrderSequence = RollOrderSequence.REPEATER_MERIT_NEW,
            markDecimalPrecision = MarkDecimalPrecision.ONE_DECIMAL,
            subjectComponentPassMode = SubjectComponentPassMode.WRITTEN_AND_COMBINED,
            annualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_COMPONENTS,
            absentFailPolicy = AbsentFailPolicy.WRITTEN_ABSENT_ONLY_FAIL,
            meritMaxFailSubCount = 2,
            showTermPassFailInEditor = true,
            showTermPassFailInDashboard = false,
            showTermPassFailInTabulation = true,
            showTermPassFailInReportCard = true,
            termPassFailFormat = TermPassFailFormat.PASS_OF_TOTAL
        )

        val fsMap = fullyCustomized.toFirestoreMap()
        assertTrue("Firestore resultRules map has ${fsMap.size} keys (limit 30)", fsMap.size <= 30)
        assertEquals(fullyCustomized, ResultEvaluationRules.fromMap(fsMap))

        val json = Repo.toJson(emptyList(), Settings(resultRules = fullyCustomized))
        val restored = Repo.fromBackupJson(json)
        assertEquals(fullyCustomized, restored.settings.resultRules)
    }

    @Test
    fun rule5_meritMaxFailSubCount_capsMeritRankEligibilityCorrectly() {
        val baseMarks = fullTermMarks(1, 65.0)

        // 0 failed subjects -> avg 65%
        val pass0 = makeClass3Student("s_0", roll = 1, term1Marks = baseMarks)

        // 1 failed subject (PE = 10/50), avg still >= 40% (isPromoted = true)
        val fail1 = makeClass3Student(
            "s_1",
            roll = 2,
            term1Marks = baseMarks.toMutableMap().apply { put(mk("PE", 1, "CONT"), 10.0) }
        )

        // 2 failed subjects (PE = 10, ART = 10), avg still >= 40% (isPromoted = true)
        val fail2Promoted = makeClass3Student(
            "s_2",
            roll = 3,
            term1Marks = baseMarks.toMutableMap().apply {
                put(mk("PE", 1, "CONT"), 10.0)
                put(mk("ART", 1, "CONT"), 10.0)
            }
        )

        // 3 failed subjects (PE = 10, ART = 10, REL = 20), avg < 40% or >= 40% -> 3 fails
        val fail3 = makeClass3Student(
            "s_3",
            roll = 4,
            term1Marks = fullTermMarks(1, 45.0).toMutableMap().apply {
                put(mk("PE", 1, "CONT"), 10.0)
                put(mk("ART", 1, "CONT"), 10.0)
                put(mk("REL", 1, "WR"), 5.0)
                put(mk("REL", 1, "CONT"), 5.0)
            }
        )

        val students = listOf(fail3, fail2Promoted, fail1, pass0)

        // -1 (Unlimited): all 4 get ranks 1..4
        val unlimited = ResultRulesEngine.rankClassStudents(students, ResultEvaluationRules(meritMaxFailSubCount = -1))
        assertEquals(listOf("s_0", "s_1", "s_2", "s_3"), unlimited.map { it.student.id })
        assertEquals(listOf(1, 2, 3, 4), unlimited.map { it.rank })

        // 0 (All pass only): only s_0 gets rank 1; 1/2/3-fail students get rank 0
        val zeroFailOnly = ResultRulesEngine.rankClassStudents(students, ResultEvaluationRules(meritMaxFailSubCount = 0))
        assertEquals(listOf("s_0"), zeroFailOnly.filter { it.rank > 0 }.map { it.student.id })
        assertEquals(listOf(1, 0, 0, 0), zeroFailOnly.map { it.rank })

        // 1 (Max 1 fail): s_0 and s_1 get ranks 1, 2; s_2 (even though promoted by 40% avg!) and s_3 get rank 0
        val maxOneFail = ResultRulesEngine.rankClassStudents(students, ResultEvaluationRules(meritMaxFailSubCount = 1))
        assertEquals(listOf("s_0", "s_1", "s_2", "s_3"), maxOneFail.map { it.student.id })
        assertEquals(listOf(1, 2, 0, 0), maxOneFail.map { it.rank })

        // 2 (Max 2 fails): s_0, s_1, s_2 get ranks 1, 2, 3; s_3 gets rank 0
        val maxTwoFail = ResultRulesEngine.rankClassStudents(students, ResultEvaluationRules(meritMaxFailSubCount = 2))
        assertEquals(listOf(1, 2, 3, 0), maxTwoFail.map { it.rank })

        // Combined: meritRankForFailedStudents = false + meritMaxFailSubCount = 1
        // s_2 has avg >= 40% (promoted) BUT 2 failed subjects -> excluded by cap!
        val combined = ResultRulesEngine.rankClassStudents(
            students,
            ResultEvaluationRules(meritRankForFailedStudents = false, meritMaxFailSubCount = 1)
        )
        assertEquals(listOf(1, 2, 0, 0), combined.map { it.rank })

        // TabulationPlanner leaves meritRankText blank for ineligible students
        val pages = TabulationPlanner.buildPages(
            students = students,
            settings = Settings(resultRules = ResultEvaluationRules(meritMaxFailSubCount = 1)),
            config = TabulationConfig(
                selectedClass = 3,
                termScope = TabulationTermScope.TERM_1,
                numeralMode = TabulationNumeralMode.BENGALI
            )
        )
        val rankByStudentId = pages.single().rows.associate { it.student.id to it.meritRankText }
        assertEquals("১", rankByStudentId["s_0"])
        assertEquals("২", rankByStudentId["s_1"])
        assertEquals("", rankByStudentId["s_2"])
        assertEquals("", rankByStudentId["s_3"])
    }

    @Test
    fun termPassFailBreakdown_computesPerTermEvenWhenAnnualAvgPasses_andFormatsAllModes() {
        val defaultRules = ResultEvaluationRules()
        assertFalse(defaultRules.showTermPassFailInEditor)
        assertFalse(defaultRules.showTermPassFailInDashboard)
        assertFalse(defaultRules.showTermPassFailInTabulation)
        assertFalse(defaultRules.showTermPassFailInReportCard)
        assertFalse(defaultRules.anyTermPassFailDisplayEnabled())
        assertEquals(0, defaultRules.enabledTermPassFailPlaceCount())

        // Term 1: BAN=25 (fail), ENG=30 (fail), others 70 -> 6 pass, 2 fail
        // Term 2: BAN=45 (pass), ENG=35 (fail), others 70 -> 7 pass, 1 fail
        // Term 3: BAN=70 (pass), ENG=75 (pass), others 70 -> 8 pass, 0 fail
        // Annual Avg: BAN = (25+45+70)/3 = 46.67 >= 40, ENG = (30+35+75)/3 = 46.67 >= 40 -> 0 annual fails!
        val st = makeClass3Student(
            id = "pf_term",
            roll = 1,
            term1Marks = fullTermMarks(1, 70.0).toMutableMap().apply {
                put(mk("BAN", 1, "CONT"), 10.0)
                put(mk("BAN", 1, "WR"), 15.0)
                put(mk("ENG", 1, "CONT"), 10.0)
                put(mk("ENG", 1, "WR"), 20.0)
            },
            term2Marks = fullTermMarks(2, 70.0).toMutableMap().apply {
                put(mk("BAN", 2, "CONT"), 15.0)
                put(mk("BAN", 2, "WR"), 30.0)
                put(mk("ENG", 2, "CONT"), 10.0)
                put(mk("ENG", 2, "WR"), 25.0)
            },
            term3Marks = fullTermMarks(3, 70.0).toMutableMap().apply {
                put(mk("ENG", 3, "CONT"), 20.0)
                put(mk("ENG", 3, "WR"), 55.0)
            }
        )

        val annualEval = ResultRulesEngine.evaluateStudent(st, defaultRules, listOf(1, 2, 3))
        assertTrue(annualEval.allSubjectsPassed)
        assertTrue(annualEval.failedSubjectKeys.isEmpty())

        val breakdown = ResultRulesEngine.termPassFailBreakdown(st, defaultRules, listOf(1, 2, 3))
        assertEquals(3, breakdown.size)
        assertEquals(TermPassFailSummary(term = 1, evaluatedCount = 8, passedCount = 6, failedCount = 2), breakdown[0])
        assertEquals(TermPassFailSummary(term = 2, evaluatedCount = 8, passedCount = 7, failedCount = 1), breakdown[1])
        assertEquals(TermPassFailSummary(term = 3, evaluatedCount = 8, passedCount = 8, failedCount = 0), breakdown[2])

        assertEquals(
            "১ম: ৬ পাশ / ২ ফেল · ২য়: ৭ পাশ / ১ ফেল · ৩য়: ৮ পাশ / ০ ফেল",
            ResultRulesEngine.formatTermPassFailLine(breakdown, TermPassFailFormat.PASS_AND_FAIL)
        )
        assertEquals(
            "১ম: ৬/৮ পাশ · ২য়: ৭/৮ পাশ · ৩য়: ৮/৮ পাশ",
            ResultRulesEngine.formatTermPassFailLine(breakdown, TermPassFailFormat.PASS_OF_TOTAL)
        )
        assertEquals(
            "১ম: ৬-২ · ২য়: ৭-১ · ৩য়: ৮-০",
            ResultRulesEngine.formatTermPassFailLine(breakdown, TermPassFailFormat.COMPACT_DASH)
        )
        assertEquals(
            "১ম: ২ ফেল · ২য়: ১ ফেল · ৩য়: সব পাশ",
            ResultRulesEngine.formatTermPassFailLine(breakdown, TermPassFailFormat.FAIL_ONLY)
        )
        assertEquals(
            "১:৬পা/২ফে",
            ResultRulesEngine.formatTermPassFailLine(
                listOf(breakdown[0]),
                TermPassFailFormat.PASS_AND_FAIL,
                useBengaliDigits = true,
                compact = true
            )
        )
        assertEquals(
            "T1:6/8",
            ResultRulesEngine.formatTermPassFailLine(
                listOf(breakdown[0]),
                TermPassFailFormat.PASS_OF_TOTAL,
                useBengaliDigits = false,
                compact = true
            )
        )
    }

    @Test
    fun termPassFailInTabulation_isOffByDefaultAndRespectsGlobalAndPerTableOverrides() {
        val st = makeClass3Student(
            id = "tab_pf",
            roll = 1,
            term1Marks = fullTermMarks(1, 70.0).toMutableMap().apply {
                put(mk("BAN", 1, "CONT"), 10.0)
                put(mk("BAN", 1, "WR"), 15.0) // Term 1 fail
            },
            term2Marks = fullTermMarks(2, 70.0),
            term3Marks = fullTermMarks(3, 70.0)
        )

        val defaultConfig = TabulationConfig(
            selectedClass = 3,
            termScope = TabulationTermScope.FINAL_AVG,
            numeralMode = TabulationNumeralMode.BENGALI
        )
        val offPages = TabulationPlanner.buildPages(
            students = listOf(st),
            settings = Settings(resultRules = ResultEvaluationRules()),
            config = defaultConfig
        )
        assertEquals("", offPages.single().rows.single().termPassFailText)
        assertFalse(offPages.single().rows.single().hasTermPassFailIssue)

        val globalOnSettings = Settings(
            resultRules = ResultEvaluationRules(
                showTermPassFailInTabulation = true,
                termPassFailFormat = TermPassFailFormat.PASS_OF_TOTAL
            )
        )
        val globalOnPages = TabulationPlanner.buildPages(
            students = listOf(st),
            settings = globalOnSettings,
            config = defaultConfig
        )
        val onRow = globalOnPages.single().rows.single()
        assertEquals("১:৭/৮ ২:৮/৮\n৩:৮/৮", onRow.termPassFailText)
        assertTrue(onRow.hasTermPassFailIssue)

        // Single-term scope omits redundant term prefix
        val singleTermPages = TabulationPlanner.buildPages(
            students = listOf(st),
            settings = globalOnSettings,
            config = defaultConfig.copy(termScope = TabulationTermScope.TERM_1)
        )
        assertEquals("৭/৮", singleTermPages.single().rows.single().termPassFailText)

        // Per-table override OFF turns it off even when global rule is ON
        val overrideOffPages = TabulationPlanner.buildPages(
            students = listOf(st),
            settings = globalOnSettings,
            config = defaultConfig.copy(showTermPassFailOverride = false)
        )
        assertEquals("", overrideOffPages.single().rows.single().termPassFailText)

        // Per-table override ON turns it on even when global rule is OFF
        val overrideOnPages = TabulationPlanner.buildPages(
            students = listOf(st),
            settings = Settings(resultRules = ResultEvaluationRules(showTermPassFailInTabulation = false)),
            config = defaultConfig.copy(showTermPassFailOverride = true)
        )
        assertEquals("১:৭পা/১ফে ২:৮পা/০ফে\n৩:৮পা/০ফে", overrideOnPages.single().rows.single().termPassFailText)
    }
}

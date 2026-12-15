package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabulationPlannerTest {

    private fun makeSampleStudent(
        id: String,
        cls: Int,
        roll: Int,
        name: String,
        banCont: Double,
        banWr: Double,
        engCont: Double,
        engWr: Double,
        mathCont: Double,
        mathWr: Double
    ): Student {
        val m = mutableMapOf(
            mk("BAN", 1, "CONT") to banCont,
            mk("BAN", 1, "WR") to banWr,
            mk("ENG", 1, "CONT") to engCont,
            mk("ENG", 1, "WR") to engWr,
            mk("MATH", 1, "CONT") to mathCont,
            mk("MATH", 1, "WR") to mathWr
        )
        if (cls >= 3) {
            m[mk("BGW", 1, "CONT")] = 25.0
            m[mk("BGW", 1, "WR")] = 60.0
            m[mk("SCI", 1, "CONT")] = 24.0
            m[mk("SCI", 1, "WR")] = 58.0
            m[mk("REL", 1, "CONT")] = 26.0
            m[mk("REL", 1, "WR")] = 62.0
            m[mk("PE", 1, "CONT")] = 42.0
            m[mk("ART", 1, "CONT")] = 40.0
        } else {
            m[mk("REL", 1, "CONT")] = 20.0
            m[mk("PE", 1, "CONT")] = 22.0
            m[mk("ART", 1, "CONT")] = 21.0
            m[mk("MUSIC", 1, "CONT")] = 20.0
        }
        return Student(
            id = id,
            cls = cls,
            roll = roll,
            name = name,
            religion = "ইসলাম",
            m = m
        )
    }

    @Test
    fun buildSubjectGroups_class5_skipsWrittenOnHalfSubjectsByDefault() {
        val settings = Settings()
        val cfgSkip = TabulationConfig(
            selectedClass = 5,
            termScope = TabulationTermScope.TERM_1,
            subjectDisplay = TabulationSubjectDisplay.CONT_WR_TOT,
            skipWrittenOnHalfSubjects = true
        )
        val groupsSkip = TabulationPlanner.buildSubjectGroups(5, settings, cfgSkip)
        assertEquals(8, groupsSkip.size)
        // 6 full subjects * 3 + 2 half subjects (PE, ART) * 1 = 20 sub-columns
        assertEquals(20, groupsSkip.sumOf { it.subCols.size })

        val cfgNoSkip = cfgSkip.copy(skipWrittenOnHalfSubjects = false)
        val groupsNoSkip = TabulationPlanner.buildSubjectGroups(5, settings, cfgNoSkip)
        // 6 full subjects * 3 + 2 half subjects * 2 (CONT, TOTAL) = 22 sub-columns
        assertEquals(22, groupsNoSkip.sumOf { it.subCols.size })
    }

    @Test
    fun buildSubjectGroups_class2_and_totalOnly_collapseProperly() {
        val settings = Settings()
        val cfgCls2 = TabulationConfig(
            selectedClass = 2,
            termScope = TabulationTermScope.TERM_1,
            subjectDisplay = TabulationSubjectDisplay.CONT_WR_TOT,
            skipWrittenOnHalfSubjects = true
        )
        val groupsCls2 = TabulationPlanner.buildSubjectGroups(2, settings, cfgCls2)
        // Class 2 has BAN/ENG/MATH (3*3=9) + REL/PE/ART/MUSIC (4*1=4) = 13
        assertEquals(7, groupsCls2.size)
        assertEquals(13, groupsCls2.sumOf { it.subCols.size })

        val cfgTotalOnly = cfgCls2.copy(subjectDisplay = TabulationSubjectDisplay.TOTAL_ONLY)
        val groupsTotalOnly = TabulationPlanner.buildSubjectGroups(2, settings, cfgTotalOnly)
        assertEquals(7, groupsTotalOnly.sumOf { it.subCols.size })
        assertTrue(groupsTotalOnly.all { it.subCols == listOf(TabulationSubColType.TOTAL) })

        val cfgFinalAvgOnly = TabulationConfig(
            selectedClass = 5,
            termScope = TabulationTermScope.FINAL_AVG,
            subjectDisplay = TabulationSubjectDisplay.CONT_WR_TOT,
            finalDisplay = TabulationFinalDisplay.AVG_ONLY
        )
        val groupsFinalAvgOnly = TabulationPlanner.buildSubjectGroups(5, settings, cfgFinalAvgOnly)
        assertEquals(8, groupsFinalAvgOnly.sumOf { it.subCols.size })
        assertTrue(groupsFinalAvgOnly.all { it.subCols == listOf(TabulationSubColType.TOTAL) })

        val cfgFinalWithTerms = cfgFinalAvgOnly.copy(finalDisplay = TabulationFinalDisplay.TERMS_AND_AVG)
        val groupsFinalWithTerms = TabulationPlanner.buildSubjectGroups(5, settings, cfgFinalWithTerms)
        assertEquals(32, groupsFinalWithTerms.sumOf { it.subCols.size })
        assertTrue(
            groupsFinalWithTerms.all {
                it.subCols == listOf(
                    TabulationSubColType.TERM_1,
                    TabulationSubColType.TERM_2,
                    TabulationSubColType.TERM_3,
                    TabulationSubColType.AVG
                )
            }
        )

        val cfgFinalTermsOnly = cfgFinalAvgOnly.copy(finalDisplay = TabulationFinalDisplay.TERMS_ONLY)
        val groupsFinalTermsOnly = TabulationPlanner.buildSubjectGroups(5, settings, cfgFinalTermsOnly)
        assertEquals(24, groupsFinalTermsOnly.sumOf { it.subCols.size })
        assertTrue(
            groupsFinalTermsOnly.all {
                it.subCols == listOf(
                    TabulationSubColType.TERM_1,
                    TabulationSubColType.TERM_2,
                    TabulationSubColType.TERM_3
                )
            }
        )
    }

    @Test
    fun buildPages_finalModeWithTerms_populatesThreeTermsAndAverage() {
        val settings = Settings()
        val stu = Student(
            id = "fin1",
            cls = 5,
            roll = 1,
            name = "তানহা",
            religion = "ইসলাম",
            m = mapOf(
                mk("BAN", 1, "CONT") to 20.0,
                mk("BAN", 1, "WR") to 50.0, // total 70
                mk("BAN", 2, "CONT") to 25.0,
                mk("BAN", 2, "WR") to 55.0, // total 80
                mk("BAN", 3, "CONT") to 25.0,
                mk("BAN", 3, "WR") to 65.0  // total 90 -> avg = 80
            )
        )
        val pages = TabulationPlanner.buildPages(
            students = listOf(stu),
            settings = settings,
            config = TabulationConfig(
                selectedClass = 5,
                termScope = TabulationTermScope.FINAL_AVG,
                finalDisplay = TabulationFinalDisplay.TERMS_AND_AVG,
                numeralMode = TabulationNumeralMode.ENGLISH
            )
        )
        assertEquals(1, pages.size)
        val banCells = pages[0].rows[0].subjectCells[0]
        assertEquals(listOf("70", "80", "90", "80"), banCells.map { it.text })
        assertFalse(banCells[0].isBold)
        assertTrue(banCells[3].isBold)

        val pagesTermsOnly = TabulationPlanner.buildPages(
            students = listOf(stu),
            settings = settings,
            config = TabulationConfig(
                selectedClass = 5,
                termScope = TabulationTermScope.FINAL_AVG,
                finalDisplay = TabulationFinalDisplay.TERMS_ONLY,
                numeralMode = TabulationNumeralMode.ENGLISH
            )
        )
        assertEquals(1, pagesTermsOnly.size)
        val banTermsOnlyCells = pagesTermsOnly[0].rows[0].subjectCells[0]
        assertEquals(listOf("70", "80", "90"), banTermsOnlyCells.map { it.text })
        assertTrue(pagesTermsOnly[0].rows[0].totalText.isNotBlank())
    }

    @Test
    fun buildPages_supportsRollAndMeritSort_pagination_and_pageSizes() {
        val settings = Settings()
        val s1 = makeSampleStudent("s1", 5, 1, "আরিফ", 20.0, 50.0, 20.0, 45.0, 18.0, 40.0)
        val s2 = makeSampleStudent("s2", 5, 2, "সাদিয়া", 28.0, 68.0, 27.0, 65.0, 29.0, 66.0)
        val s3 = makeSampleStudent("s3", 5, 3, "মাহি", 25.0, 58.0, 24.0, 54.0, 25.0, 56.0)
        val extraStudents = (4..13).map { r ->
            makeSampleStudent("s$r", 5, r, "শিক্ষার্থী $r", 21.0, 51.0, 21.0, 48.0, 20.0, 45.0)
        }
        val allStudents = listOf(s1, s2, s3) + extraStudents

        val meritCfg = TabulationConfig(
            selectedClass = 5,
            termScope = TabulationTermScope.TERM_1,
            pageSize = TabulationPageSize.LEGAL_LANDSCAPE,
            sortOrder = TabulationSortOrder.MERIT_ASC,
            rowsPerPage = 12
        )
        val pages = TabulationPlanner.buildPages(allStudents, settings, meritCfg)
        assertEquals(2, pages.size)
        assertEquals(1008, pages.first().config.pageSize.widthPt)
        assertEquals(612, pages.first().config.pageSize.heightPt)
        assertEquals(12, pages[0].rows.size)
        assertEquals(1, pages[1].rows.size)
        // Highest scorer (roll 2, সাদিয়া) comes first in merit order, followed by মাহি
        assertEquals("সাদিয়া", pages[0].rows[0].student.name)
        assertEquals("মাহি", pages[0].rows[1].student.name)
        assertEquals("আরিফ", pages[1].rows[0].student.name)

        // Highest total matches top student's total
        assertEquals(pages[0].rows[0].totalText, pages[0].classStats.highestTotalText)
        assertFalse(pages[0].rows[0].gradeText.isBlank())

        // Roll sort restores roll 1 -> 2 -> 3
        val rollPages = TabulationPlanner.buildPages(
            listOf(s3, s1, s2),
            settings,
            meritCfg.copy(sortOrder = TabulationSortOrder.ROLL_ASC, rowsPerPage = 25, pageSize = TabulationPageSize.A4_LANDSCAPE)
        )
        assertEquals(1, rollPages.size)
        assertEquals(listOf(1, 2, 3), rollPages[0].rows.map { it.student.roll })
        assertEquals(842, rollPages[0].config.pageSize.widthPt)
    }

    @Test
    fun buildPages_marksAbsentAsA() {
        val settings = Settings()
        val absentStudent = Student(
            id = "abs1",
            cls = 5,
            roll = 4,
            name = "রাফি",
            m = mapOf(
                mk("ENG", 1, "CONT") to 20.0,
                mk("ENG", 1, "WR") to 50.0
            ),
            x = mapOf(
                absKey("BAN", 1, "CONT") to "1",
                absKey("BAN", 1, "WR") to "1"
            )
        )
        val pages = TabulationPlanner.buildPages(
            listOf(absentStudent),
            settings,
            TabulationConfig(selectedClass = 5, termScope = TabulationTermScope.TERM_1)
        )
        assertEquals(1, pages.size)
        val banCells = pages[0].rows[0].subjectCells[0]
        assertTrue(banCells.all { it.text == "A" && it.isAbsent })
        assertEquals(1, pages[0].rows[0].coreFailCount)
        assertEquals("১", pages[0].rows[0].failCountText)
    }

    @Test
    fun buildPages_coreFailCount_countsOnlyCoreSubjects_andFormatsByNumeralMode() {
        val settings = Settings()
        // Class 5: core subjects are BAN, ENG, MATH, BGW, SCI, REL (PE & ART are non-core)
        val stuFailedOneCoreAndTwoNonCore = Student(
            id = "fc1",
            cls = 5,
            roll = 1,
            name = "নুসরাত",
            m = mapOf(
                mk("BAN", 1, "CONT") to 5.0, mk("BAN", 1, "WR") to 20.0,   // 25 -> FAIL (core)
                mk("ENG", 1, "CONT") to 20.0, mk("ENG", 1, "WR") to 50.0,  // 70 -> PASS
                mk("MATH", 1, "CONT") to 22.0, mk("MATH", 1, "WR") to 55.0,// 77 -> PASS
                mk("BGW", 1, "CONT") to 20.0, mk("BGW", 1, "WR") to 45.0,  // 65 -> PASS
                mk("SCI", 1, "CONT") to 20.0, mk("SCI", 1, "WR") to 45.0,  // 65 -> PASS
                mk("REL", 1, "CONT") to 20.0, mk("REL", 1, "WR") to 45.0,  // 65 -> PASS
                mk("PE", 1, "CONT") to 10.0,                               // 10/50 -> FAIL (non-core!)
                mk("ART", 1, "CONT") to 12.0                               // 12/50 -> FAIL (non-core!)
            )
        )
        val stuPassedAllCoreFailedNonCore = Student(
            id = "fc2",
            cls = 5,
            roll = 2,
            name = "রিফাত",
            m = mapOf(
                mk("BAN", 1, "CONT") to 20.0, mk("BAN", 1, "WR") to 50.0,
                mk("ENG", 1, "CONT") to 20.0, mk("ENG", 1, "WR") to 50.0,
                mk("MATH", 1, "CONT") to 20.0, mk("MATH", 1, "WR") to 50.0,
                mk("BGW", 1, "CONT") to 20.0, mk("BGW", 1, "WR") to 50.0,
                mk("SCI", 1, "CONT") to 20.0, mk("SCI", 1, "WR") to 50.0,
                mk("REL", 1, "CONT") to 20.0, mk("REL", 1, "WR") to 50.0,
                mk("ART", 1, "CONT") to 5.0 // non-core fail should NOT be counted
            )
        )
        val stuEmpty = Student(id = "fc3", cls = 5, roll = 3, name = "ফাঁকা")

        val pagesBn = TabulationPlanner.buildPages(
            students = listOf(stuFailedOneCoreAndTwoNonCore, stuPassedAllCoreFailedNonCore, stuEmpty),
            settings = settings,
            config = TabulationConfig(
                selectedClass = 5,
                termScope = TabulationTermScope.TERM_1,
                numeralMode = TabulationNumeralMode.BENGALI
            )
        )
        assertEquals(1, pagesBn[0].rows[0].coreFailCount)
        assertEquals("১", pagesBn[0].rows[0].failCountText)
        assertEquals(0, pagesBn[0].rows[1].coreFailCount)
        assertEquals("০", pagesBn[0].rows[1].failCountText)
        assertEquals("", pagesBn[0].rows[2].failCountText)

        // English numeral mode
        val pagesEn = TabulationPlanner.buildPages(
            students = listOf(stuFailedOneCoreAndTwoNonCore),
            settings = settings,
            config = TabulationConfig(
                selectedClass = 5,
                termScope = TabulationTermScope.TERM_1,
                numeralMode = TabulationNumeralMode.ENGLISH
            )
        )
        assertEquals("1", pagesEn[0].rows[0].failCountText)

        // Class 2: core subjects are BAN, ENG, MATH (REL & ART are non-core)
        val cls2Stu = Student(
            id = "c2",
            cls = 2,
            roll = 1,
            name = "তুলি",
            m = mapOf(
                mk("BAN", 1, "CONT") to 30.0, mk("BAN", 1, "WR") to 35.0,  // 65 -> PASS
                mk("ENG", 1, "CONT") to 10.0, mk("ENG", 1, "WR") to 15.0,  // 25 -> FAIL (core)
                mk("MATH", 1, "CONT") to 30.0, mk("MATH", 1, "WR") to 35.0,// 65 -> PASS
                mk("REL", 1, "CONT") to 10.0,                              // 10/50 -> FAIL (non-core in cls 2)
                mk("ART", 1, "CONT") to 10.0                               // 10/50 -> FAIL (non-core in cls 2)
            )
        )
        val cls2Pages = TabulationPlanner.buildPages(
            students = listOf(cls2Stu),
            settings = settings,
            config = TabulationConfig(selectedClass = 2, termScope = TabulationTermScope.TERM_1)
        )
        assertEquals(1, cls2Pages[0].rows[0].coreFailCount)
        assertEquals("১", cls2Pages[0].rows[0].failCountText)
    }

    @Test
    fun tabulationLocalStore_encodeDecode_roundTripsAllSettings() {
        val original = TabulationConfig(
            selectedClass = 4,
            termScope = TabulationTermScope.FINAL_AVG,
            subjectDisplay = TabulationSubjectDisplay.TOTAL_ONLY,
            finalDisplay = TabulationFinalDisplay.AVG_ONLY,
            headerStyle = TabulationHeaderStyle.VERTICAL_SUB,
            pageSize = TabulationPageSize.LEGAL_LANDSCAPE,
            sortOrder = TabulationSortOrder.MERIT_ASC,
            numeralMode = TabulationNumeralMode.ENGLISH,
            bnFontId = "nikosh",
            enFontId = "roboto",
            marginInches = 0.45f,
            rowsPerPage = 30,
            skipWrittenOnHalfSubjects = false,
            showTotal = false,
            showHighest = true,
            showPercentage = false,
            showGrade = true,
            showMeritRank = false,
            showFailCount = false,
            showSummaryFooter = false,
            customTitle = "বার্ষিক ফলাফল ২০২৬",
            printColorMode = TabulationPrintColorMode.BW_HIGH_CONTRAST,
            failMarkMode = TabulationFailMarkMode.BRACKETS,
            failCellShading = true,
            failCellUnderline = true,
            failCellBox = true
        )
        val json = TabulationLocalStore.encodeConfigJson(original)
        val restored = TabulationLocalStore.decodeConfigJson(
            o = json,
            fallback = TabulationConfig(),
            allowedClasses = listOf(1, 2, 3, 4, 5)
        )
        assertEquals(original, restored)

        val originalTermsOnly = original.copy(finalDisplay = TabulationFinalDisplay.TERMS_ONLY)
        val restoredTermsOnly = TabulationLocalStore.decodeConfigJson(
            o = TabulationLocalStore.encodeConfigJson(originalTermsOnly),
            fallback = TabulationConfig(),
            allowedClasses = listOf(1, 2, 3, 4, 5)
        )
        assertEquals(TabulationFinalDisplay.TERMS_ONLY, restoredTermsOnly.finalDisplay)

        // Restricted class falls back cleanly
        val restricted = TabulationLocalStore.decodeConfigJson(
            o = json,
            fallback = TabulationConfig(selectedClass = 2),
            allowedClasses = listOf(1, 2)
        )
        assertEquals(2, restricted.selectedClass)
    }

    @Test
    fun computeTabulationDetailRegion_returnsHighScalePatchWhenZoomed() {
        val req = com.kgps.result.ui.screens.computeTabulationDetailRegion(
            pageWidthPt = 1008f,
            baseRenderScale = 2.8f,
            zoomScale = 4.0f,
            panOffset = androidx.compose.ui.geometry.Offset.Zero,
            viewportW = 1000f,
            viewportH = 600f,
            paperLeft = 0f,
            paperTop = 0f,
            paperW = 988f,
            paperH = 600f
        )
        assertTrue("Expected crisp detail patch when zoomed 4x", req != null)
        assertTrue("Expected high target scale > baseRenderScale", req!!.targetScale > 2.8f)
        assertTrue(req.u1 > req.u0 && req.v1 > req.v0)

        val unzoomed = com.kgps.result.ui.screens.computeTabulationDetailRegion(
            pageWidthPt = 1008f,
            baseRenderScale = 2.8f,
            zoomScale = 1.0f,
            panOffset = androidx.compose.ui.geometry.Offset.Zero,
            viewportW = 1000f,
            viewportH = 600f,
            paperLeft = 0f,
            paperTop = 0f,
            paperW = 988f,
            paperH = 600f
        )
        assertEquals(null, unzoomed)
    }

    @Test
    fun buildPages_failMarkModes_formatFailedCellsAccurately() {
        val settings = Settings()
        val stu = makeSampleStudent(
            id = "s_fail_fmt",
            cls = 5,
            roll = 1,
            name = "তানহা",
            banCont = 10.0, banWr = 24.0, // 34 -> fail
            engCont = 20.0, engWr = 40.0, // 60 -> pass
            mathCont = 15.0, mathWr = 35.0
        )

        fun banTot(mode: TabulationFailMarkMode): TabulationCellValue {
            val pages = TabulationPlanner.buildPages(
                students = listOf(stu),
                settings = settings,
                config = TabulationConfig(
                    selectedClass = 5,
                    termScope = TabulationTermScope.TERM_1,
                    numeralMode = TabulationNumeralMode.BENGALI,
                    failMarkMode = mode
                )
            )
            return pages.single().rows.single().subjectCells[0].last()
        }

        assertEquals("৩৪*", banTot(TabulationFailMarkMode.RULE_DEFAULT).text)
        assertEquals("৩৪*", banTot(TabulationFailMarkMode.LARGE_STAR).text)
        assertEquals("৩৪ F", banTot(TabulationFailMarkMode.LETTER_F).text)
        assertEquals("৩৪×", banTot(TabulationFailMarkMode.CROSS_X).text)
        assertEquals("[৩৪]", banTot(TabulationFailMarkMode.BRACKETS).text)
        assertEquals("৩৪", banTot(TabulationFailMarkMode.NO_SYMBOL).text)
        assertTrue(banTot(TabulationFailMarkMode.NO_SYMBOL).isFailed)

        val engPages = TabulationPlanner.buildPages(
            students = listOf(stu),
            settings = settings,
            config = TabulationConfig(
                selectedClass = 5,
                termScope = TabulationTermScope.TERM_1,
                numeralMode = TabulationNumeralMode.BENGALI,
                failMarkMode = TabulationFailMarkMode.BRACKETS
            )
        )
        val engTot = engPages.single().rows.single().subjectCells[1].last()
        assertEquals("৬০", engTot.text)
        assertFalse(engTot.isFailed)
    }
}

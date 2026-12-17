package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultSummaryPlannerTest {

    private fun makePassingStudent(id: String, cls: Int, roll: Int, term: Int): Student {
        val m = mutableMapOf<String, Double>()
        subjectsFor(cls, "ইসলাম").forEach { sub ->
            if (sub.max >= 100) {
                val cont = if (cls <= 2) 40.0 else 25.0
                val wr = if (cls <= 2) 40.0 else 55.0
                m[mk(sub.key, term, "CONT")] = cont
                m[mk(sub.key, term, "WR")] = wr
            } else {
                m[mk(sub.key, term, "CONT")] = 40.0
            }
        }
        return Student(id = id, cls = cls, roll = roll, name = "Student $id", m = m)
    }

    private fun makeFailingStudent(id: String, cls: Int, roll: Int, term: Int): Student {
        val m = mutableMapOf<String, Double>()
        subjectsFor(cls, "ইসলাম").forEach { sub ->
            if (sub.max >= 100) {
                m[mk(sub.key, term, "CONT")] = 5.0
                m[mk(sub.key, term, "WR")] = 5.0
            } else {
                m[mk(sub.key, term, "CONT")] = 5.0
            }
        }
        return Student(id = id, cls = cls, roll = roll, name = "Fail $id", m = m)
    }

    private fun makeBlankStudent(id: String, cls: Int, roll: Int): Student =
        Student(id = id, cls = cls, roll = roll, name = "Blank $id")

    @Test
    fun sampleSheetArithmeticMatchesExpectedPassRatesAndTotals() {
        val settings = Settings(
            school = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
            schoolAddress = "আলফাডাঙ্গা, ফরিদপুর।",
            year = "২০২৫"
        )
        val rows = listOf(
            ResultSummaryRowEntry(1, "১ম", true, "24", "23", "19"),
            ResultSummaryRowEntry(2, "২য়", true, "27", "27", "24"),
            ResultSummaryRowEntry(3, "৩য়", true, "25", "23", "18"),
            ResultSummaryRowEntry(4, "৪র্থ", true, "28", "28", "18"),
            ResultSummaryRowEntry(5, "৫ম", true, "22", "22", "22")
        )
        val config = ResultSummaryConfig(
            selectedYearKey = "2025",
            examPreset = ResultSummaryExamPreset.TERM_3,
            dataSourceTerm = ResultSummaryDataSourceTerm.TERM_3,
            rows = rows,
            rowsInitialized = true,
            numeralMode = TabulationNumeralMode.BENGALI,
            showTotalPassRate = true
        )

        val doc = ResultSummaryPlanner.buildDocumentSpec(
            config = config,
            sessionSettings = settings,
            resolvedYearText = "২০২৫",
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )

        assertEquals("তৃতীয় প্রান্তিক মূল্যায়নের ফলাফল - ২০২৫ খ্রি.", doc.titleLine)
        assertEquals(listOf("৪", "৩", "৫", "১০", "০"), doc.rows.map { it.failedDisplay })
        assertEquals(listOf("৮৩%", "৮৯%", "৭৮%", "৬৪%", "১০০%"), doc.rows.map { it.passRateDisplay })
        assertEquals("১২৬", doc.totals.totalDisplay)
        assertEquals("১২৩", doc.totals.appearedDisplay)
        assertEquals("১০১", doc.totals.passedDisplay)
        assertEquals("২২", doc.totals.failedDisplay)
        assertEquals("৮২%", doc.totals.passRateDisplay)
        assertFalse(doc.anyValidationWarning)
    }

    @Test
    fun blankMarksRowsStayVisibleAndExcludedFromPassRateDenominator() {
        val settings = Settings(school = "টেস্ট বিদ্যালয়", year = "২০২৬")
        val students = listOf(
            makePassingStudent("c1_1", 1, 1, term = 3),
            makePassingStudent("c1_2", 1, 2, term = 3),
            makeFailingStudent("c1_3", 1, 3, term = 3),
            makeBlankStudent("c1_4", 1, 4), // enrolled, did not sit exam
            makeBlankStudent("c2_1", 2, 1), // class 2 has no marks at all yet
            makeBlankStudent("c2_2", 2, 2)
        )

        val fetched = ResultSummaryPlanner.fetchRows(
            students = students,
            settings = settings,
            sourceTerm = ResultSummaryDataSourceTerm.TERM_3,
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )
        val doc = ResultSummaryPlanner.buildDocumentSpec(
            config = ResultSummaryConfig(
                rows = fetched,
                rowsInitialized = true,
                numeralMode = TabulationNumeralMode.ENGLISH,
                showTotalPassRate = true
            ),
            sessionSettings = settings,
            resolvedYearText = "2026",
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )

        val r1 = doc.rows[0]
        assertEquals("4", r1.totalDisplay)
        assertEquals("3", r1.appearedDisplay)
        assertEquals("2", r1.passedDisplay)
        assertEquals("1", r1.failedDisplay)
        assertEquals("67%", r1.passRateDisplay)
        assertFalse(r1.isBlankMarksRow)

        val r2 = doc.rows[1]
        assertEquals("2", r2.totalDisplay)
        assertEquals("", r2.appearedDisplay)
        assertEquals("", r2.passedDisplay)
        assertEquals("", r2.failedDisplay)
        assertEquals("", r2.passRateDisplay)
        assertTrue(r2.isBlankMarksRow)

        val r3 = doc.rows[2]
        assertEquals("", r3.totalDisplay)
        assertEquals("", r3.appearedDisplay)
        assertTrue(r3.isBlankMarksRow)

        // Totals sum only numeric entries (total = 4 + 2 = 6, appeared = 3, passed = 2, rate = 67%)
        assertEquals("6", doc.totals.totalDisplay)
        assertEquals("3", doc.totals.appearedDisplay)
        assertEquals("2", doc.totals.passedDisplay)
        assertEquals("1", doc.totals.failedDisplay)
        assertEquals("67%", doc.totals.passRateDisplay)
    }

    @Test
    fun zeroPaddingOneDecimalOverridesAndHideTotalPassRateWork() {
        val settings = Settings(year = "2025")
        val rows = listOf(
            ResultSummaryRowEntry(
                classId = 1,
                classLabel = "১ম",
                included = true,
                totalText = "২৪", // Bengali numeral input
                appearedText = "২৩",
                passedText = "১৯",
                isManuallyEdited = true
            ),
            ResultSummaryRowEntry(
                classId = 2,
                classLabel = "২য়",
                included = true,
                totalText = "5",
                appearedText = "5",
                passedText = "5",
                failedOverrideText = "0",
                passRateOverrideText = "99.5%",
                isManuallyEdited = true
            )
        )
        val config = ResultSummaryConfig(
            selectedYearKey = ResultSummaryPlanner.CUSTOM_YEAR_KEY,
            customYearText = "২০২৪",
            examPreset = ResultSummaryExamPreset.CUSTOM,
            customExamName = "অর্ধবার্ষিক পরীক্ষা",
            rows = rows,
            rowsInitialized = true,
            numeralMode = TabulationNumeralMode.BENGALI,
            zeroPadTwoDigits = true,
            ratePrecision = ResultSummaryRatePrecision.ONE_DECIMAL,
            showTotalPassRate = false
        )
        val doc = ResultSummaryPlanner.buildDocumentSpec(
            config = config,
            sessionSettings = settings,
            resolvedYearText = "২০২৫",
            allowedClassIds = listOf(1, 2)
        )

        assertEquals("অর্ধবার্ষিক পরীক্ষা - ২০২৪ খ্রি.", doc.titleLine)
        assertEquals("০৪", doc.rows[0].failedDisplay)
        assertEquals("৮২.৬%", doc.rows[0].passRateDisplay)
        assertEquals("০৫", doc.rows[1].totalDisplay)
        assertEquals("০০", doc.rows[1].failedDisplay)
        assertEquals("৯৯.৫%", doc.rows[1].passRateDisplay)
        assertEquals("", doc.totals.passRateDisplay)
        assertTrue(doc.anyManualEdit)
    }

    @Test
    fun validationWarningAndTotalStudentsBaseAreComputed() {
        val settings = Settings(year = "2025")
        val rows = listOf(
            ResultSummaryRowEntry(1, "১ম", true, "10", "12", "8"),
            ResultSummaryRowEntry(2, "২য়", true, "10", "8", "9"),
            ResultSummaryRowEntry(3, "৩য়", true, "20", "16", "10")
        )
        val doc = ResultSummaryPlanner.buildDocumentSpec(
            config = ResultSummaryConfig(
                rows = rows,
                rowsInitialized = true,
                numeralMode = TabulationNumeralMode.ENGLISH,
                rateBase = ResultSummaryRateBase.TOTAL_STUDENTS
            ),
            sessionSettings = settings,
            resolvedYearText = "2025",
            allowedClassIds = listOf(1, 2, 3)
        )

        assertTrue(doc.rows[0].validationWarning != null)
        assertTrue(doc.rows[1].validationWarning != null)
        assertNull(doc.rows[2].validationWarning)
        assertEquals("50%", doc.rows[2].passRateDisplay)
        assertTrue(doc.anyValidationWarning)
    }

    @Test
    fun resolveSessionPrefersLiveDataForActiveYearAndArchivedForPastYear() {
        val liveSettings = Settings(school = "Live School", year = "২০২৬")
        val archivedSettings = Settings(school = "Archived School", year = "২০২৫")
        val liveStudents = listOf(makeBlankStudent("l1", 1, 1), makeBlankStudent("l2", 1, 2))
        val staleLiveSnapshot = listOf(makeBlankStudent("s1", 1, 1))
        val archivedStudents = listOf(makeBlankStudent("a1", 5, 1))

        val sessions = listOf(
            AcademicYearSession("২০২৬", staleLiveSnapshot, liveSettings),
            AcademicYearSession("২০২৫", archivedStudents, archivedSettings)
        )

        val resolvedLive = ResultSummaryPlanner.resolveSessionForYear(
            selectedYearKey = "2026",
            liveStudents = liveStudents,
            liveSettings = liveSettings,
            sessions = sessions,
            liveSelectedYear = "২০২৬"
        )
        assertEquals(2, resolvedLive.students.size)

        val resolvedArchived = ResultSummaryPlanner.resolveSessionForYear(
            selectedYearKey = "2025",
            liveStudents = liveStudents,
            liveSettings = liveSettings,
            sessions = sessions,
            liveSelectedYear = "২০২৬"
        )
        assertEquals(1, resolvedArchived.students.size)
        assertEquals("Archived School", resolvedArchived.settings.school)
    }

    @Test
    fun stampLinesRespectIndividualTogglesAndOnlyBoldName() {
        val base = ResultSummaryConfig(
            showStampBlock = true,
            showStampName = true,
            showStampDesignation = true,
            showStampSchool = true,
            showStampAddress = true
        )
        val allLines = ResultSummaryPlanner.resolveStampLines(
            config = base,
            headTeacherName = "শাহনাজ পারভীন",
            headTeacherTitle = "প্রধান শিক্ষক",
            schoolName = "কটুরাকান্দি সপ্রাবি",
            schoolAddress = "আলফাডাঙ্গা, ফরিদপুর।"
        )
        assertEquals(
            listOf(
                ResultSummaryStampLine("শাহনাজ পারভীন", true),
                ResultSummaryStampLine("প্রধান শিক্ষক", false),
                ResultSummaryStampLine("কটুরাকান্দি সপ্রাবি", false),
                ResultSummaryStampLine("আলফাডাঙ্গা, ফরিদপুর।", false)
            ),
            allLines
        )

        val partial = ResultSummaryPlanner.resolveStampLines(
            config = base.copy(
                showStampName = false,
                showStampSchool = false,
                stampDesignationOverride = "ভারপ্রাপ্ত প্রধান শিক্ষক"
            ),
            headTeacherName = "শাহনাজ পারভীন",
            headTeacherTitle = "প্রধান শিক্ষক",
            schoolName = "কটুরাকান্দি সপ্রাবি",
            schoolAddress = "আলফাডাঙ্গা, ফরিদপুর।"
        )
        assertEquals(
            listOf(
                ResultSummaryStampLine("ভারপ্রাপ্ত প্রধান শিক্ষক", false),
                ResultSummaryStampLine("আলফাডাঙ্গা, ফরিদপুর।", false)
            ),
            partial
        )

        val hidden = ResultSummaryPlanner.resolveStampLines(
            config = base.copy(showStampBlock = false),
            headTeacherName = "শাহনাজ পারভীন",
            headTeacherTitle = "প্রধান শিক্ষক",
            schoolName = "কটুরাকান্দি সপ্রাবি",
            schoolAddress = "আলফাডাঙ্গা, ফরিদপুর।"
        )
        assertTrue(hidden.isEmpty())
    }

    @Test
    fun padHeaderDefaultsAndFourSideMarginClamping() {
        val defaults = ResultSummaryConfig()
        assertTrue(defaults.showLeftLogo)
        assertEquals(ResultSummaryHeaderAsset.GOVT_SEAL, defaults.leftLogoAsset)
        assertTrue(defaults.showRightLogo)
        assertEquals(ResultSummaryHeaderAsset.DPE_LOGO, defaults.rightLogoAsset)
        assertEquals(ResultSummaryLogoColorMode.COLOR, defaults.logoColorMode)
        assertTrue(defaults.showPadDivider)
        assertEquals(ResultSummaryPadLineStyle.DOUBLE, defaults.padDividerStyle)
        assertEquals(18f, defaults.safePadDividerGapBelowPt, 0.001f)

        val clampedLow = ResultSummaryConfig(
            marginTopInches = 0.01f,
            marginBottomInches = -1f,
            marginLeftInches = 0.0f,
            marginRightInches = 0.19f,
            padDividerGapBelowPt = -5f
        )
        assertEquals(0.20f * 72f, clampedLow.safeMarginTopPt, 0.001f)
        assertEquals(0.20f * 72f, clampedLow.safeMarginBottomPt, 0.001f)
        assertEquals(0.20f * 72f, clampedLow.safeMarginLeftPt, 0.001f)
        assertEquals(0.20f * 72f, clampedLow.safeMarginRightPt, 0.001f)
        assertEquals(4f, clampedLow.safePadDividerGapBelowPt, 0.001f)

        val clampedHigh = ResultSummaryConfig(
            marginTopInches = 3.0f,
            marginBottomInches = 2.0f,
            marginLeftInches = 5.0f,
            marginRightInches = 1.8f,
            padDividerGapBelowPt = 250f
        )
        assertEquals(1.60f * 72f, clampedHigh.safeMarginTopPt, 0.001f)
        assertEquals(1.60f * 72f, clampedHigh.safeMarginBottomPt, 0.001f)
        assertEquals(1.60f * 72f, clampedHigh.safeMarginLeftPt, 0.001f)
        assertEquals(1.60f * 72f, clampedHigh.safeMarginRightPt, 0.001f)
        assertEquals(100f, clampedHigh.safePadDividerGapBelowPt, 0.001f)
    }
}

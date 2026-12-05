package com.kgps.result

import androidx.compose.ui.geometry.Offset
import com.kgps.result.ui.screens.computeCrispDetailRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SingleTermReportPdfGenTest {

    @Test
    fun class1SummaryComputesExact7ColumnsAndSingleTermMeritRank() {
        val stu1 = Student(
            id = "c1-r1",
            cls = 1,
            roll = 1,
            name = "তানভীর",
            m = mapOf(
                "BAN_1_TB" to 18.0, "BAN_1_ACT" to 5.0, "BAN_1_LANG" to 4.0, "BAN_1_CT" to 17.0, "BAN_1_WR" to 44.0,
                "ENG_1_TB" to 17.0, "ENG_1_ACT" to 4.0, "ENG_1_LANG" to 4.0, "ENG_1_CT" to 16.0, "ENG_1_WR" to 41.0,
                "MATH_1_TB" to 19.0, "MATH_1_ACT" to 5.0, "MATH_1_LANG" to 5.0, "MATH_1_CT" to 18.0, "MATH_1_WR" to 46.0,
                "SOC_1_TB" to 18.0, "SOC_1_ACT" to 4.0, "SOC_1_LANG" to 5.0, "SOC_1_CT" to 17.0,
                "REL_1_TB" to 19.0, "REL_1_ACT" to 5.0, "REL_1_LANG" to 4.0, "REL_1_CT" to 18.0,
                "PE_1_TB" to 18.0, "PE_1_ACT" to 5.0, "PE_1_LANG" to 4.0, "PE_1_CT" to 18.0,
                "ART_1_TB" to 18.0, "ART_1_ACT" to 5.0, "ART_1_LANG" to 4.0, "ART_1_CT" to 18.0
            )
        )
        val stu2 = Student(
            id = "c1-r2",
            cls = 1,
            roll = 2,
            name = "মিম",
            m = mapOf(
                "BAN_1_TB" to 19.0, "BAN_1_ACT" to 5.0, "BAN_1_LANG" to 5.0, "BAN_1_CT" to 19.0, "BAN_1_WR" to 48.0,
                "ENG_1_TB" to 15.0, "ENG_1_ACT" to 4.0, "ENG_1_LANG" to 4.0, "ENG_1_CT" to 15.0, "ENG_1_WR" to 38.0,
                "MATH_1_TB" to 18.0, "MATH_1_ACT" to 5.0, "MATH_1_LANG" to 4.0, "MATH_1_CT" to 17.0, "MATH_1_WR" to 42.0,
                "SOC_1_TB" to 17.0, "SOC_1_ACT" to 4.0, "SOC_1_LANG" to 4.0, "SOC_1_CT" to 16.0,
                "REL_1_TB" to 18.0, "REL_1_ACT" to 4.0, "REL_1_LANG" to 4.0, "REL_1_CT" to 17.0,
                "PE_1_TB" to 17.0, "PE_1_ACT" to 4.0, "PE_1_LANG" to 4.0, "PE_1_CT" to 17.0,
                "ART_1_TB" to 17.0, "ART_1_ACT" to 4.0, "ART_1_LANG" to 4.0, "ART_1_CT" to 17.0
            )
        )

        val summary1 = SingleTermReportPdfGen.computeTermSummary(
            student = stu1,
            term = 1,
            settings = DEFAULT_SETTINGS,
            allStudents = listOf(stu1, stu2)
        )

        assertEquals(7, summary1.rows.size)
        assertEquals(500, summary1.totalFullMarks)
        assertTrue(summary1.hasTermData)

        // Bangla: stu1 = 44 cont + 44 wr = 88, stu2 = 48 cont + 48 wr = 96 -> class highest is 96
        val banRow = summary1.rows[0]
        assertEquals("বাংলা", banRow.subject.bn)
        assertEquals("৪৪", banRow.continuousText)
        assertEquals("৪৪", banRow.summativeText)
        assertEquals("৮৮", banRow.totalText)
        assertEquals("৯৬", banRow.classHighestText)

        // Social Science (Class 1 written == 0): summative should be dotted "......"
        val socRow = summary1.rows[3]
        assertEquals(50, socRow.fullMarks)
        assertEquals("৪৪", socRow.continuousText)
        assertEquals("......", socRow.summativeText)
        assertEquals("৪৪", socRow.totalText)

        // stu1 total = 88 + 82 + 93 + 44 + 46 + 45 + 45 = 443 -> 88.6% -> অতি উত্তম -> rank 1
        assertEquals("৪৪৩", summary1.totalObtainedText)
        assertEquals("৮৮.৬%", summary1.percentageText)
        assertEquals("অতি উত্তম", summary1.gradePositionText)
        assertEquals("১", summary1.meritRankText)
    }

    @Test
    fun class3SummaryScopesStrictlyToChosenTermAndHandlesAbsent() {
        val stu = Student(
            id = "c3-r1",
            cls = 3,
            roll = 1,
            name = "রাফি",
            m = mapOf(
                // Term 1 strong
                "BAN_1_CONT" to 25.0, "BAN_1_WR" to 60.0,
                // Term 2 Bangla absent in written & lower in math
                "BAN_2_CONT" to 20.0,
                "ENG_2_CONT" to 22.0, "ENG_2_WR" to 55.0,
                "MATH_2_CONT" to 24.0, "MATH_2_WR" to 60.0,
                "BGW_2_CONT" to 21.0, "BGW_2_WR" to 50.0,
                "SCI_2_CONT" to 22.0, "SCI_2_WR" to 52.0,
                "REL_2_CONT" to 24.0, "REL_2_WR" to 58.0,
                "PE_2_CONT" to 42.0,
                "ART_2_CONT" to 44.0
            ),
            x = mapOf(
                "ABS_BAN_2_WR" to "1"
            )
        )

        val t2 = SingleTermReportPdfGen.computeTermSummary(
            student = stu,
            term = 2,
            settings = DEFAULT_SETTINGS,
            allStudents = listOf(stu)
        )

        assertEquals(8, t2.rows.size)
        assertEquals(700, t2.totalFullMarks)
        assertEquals("২০", t2.rows[0].continuousText)
        assertEquals("A", t2.rows[0].summativeText)
        assertTrue(t2.rows[0].summativeAbsent)
        assertEquals("......", t2.rows[7].summativeText)
    }

    @Test
    fun reportBackupPrefsRoundTripPreservesSingleTermDesignSettings() {
        val prefs = ReportBackupPrefs(
            includeClassHighest = true,
            includeSummaryTable = true,
            summaryTableColumns = listOf(ReportSummaryColumn.PERCENTAGE, ReportSummaryColumn.MERIT_RANK),
            showCoverAddress = false,
            reportDesign = ReportCardDesign.SINGLE_TERM_PORTRAIT,
            singleTermReportTerm = 2,
            singleTermEstablishedYear = "১৯৭৩ খ্রি.",
            singleTermShowHeadmasterSignature = false
        )

        val json = Repo.toJson(emptyList(), DEFAULT_SETTINGS, reportPrefs = prefs)
        val restored = Repo.fromBackupJson(json).reportPrefs

        assertEquals(ReportCardDesign.SINGLE_TERM_PORTRAIT, restored?.reportDesign)
        assertEquals(2, restored?.singleTermReportTerm)
        assertEquals("১৯৭৩ খ্রি.", restored?.singleTermEstablishedYear)
        assertEquals(false, restored?.singleTermShowHeadmasterSignature)
    }

    @Test
    fun crispDetailRegionComputesBoundedHighDpiViewportCropWhenZoomed() {
        assertNull(
            computeCrispDetailRegion(
                pageWidthPt = 595f,
                baseRenderScale = 2.6f,
                zoomScale = 1.0f,
                panOffset = Offset.Zero,
                viewportW = 1000f,
                viewportH = 1400f,
                paperLeft = 0f,
                paperTop = 0f,
                paperW = 1000f,
                paperH = 1400f
            )
        )

        val zoomed = computeCrispDetailRegion(
            pageWidthPt = 595f,
            baseRenderScale = 2.6f,
            zoomScale = 4.0f,
            panOffset = Offset(300f, -200f),
            viewportW = 1000f,
            viewportH = 1400f,
            paperLeft = 50f,
            paperTop = 20f,
            paperW = 900f,
            paperH = 1274f
        )
        assertNotNull(zoomed)
        assertTrue(zoomed!!.u0 in 0f..1f && zoomed.u1 in 0f..1f && zoomed.u1 > zoomed.u0)
        assertTrue(zoomed.v0 in 0f..1f && zoomed.v1 in 0f..1f && zoomed.v1 > zoomed.v0)
        assertTrue(zoomed.targetScale > 2.95f && zoomed.targetScale <= 10.0f)

        // Off-screen sheet returns null without throwing
        assertNull(
            computeCrispDetailRegion(
                pageWidthPt = 842f,
                baseRenderScale = 2.6f,
                zoomScale = 3.0f,
                panOffset = Offset.Zero,
                viewportW = 1000f,
                viewportH = 800f,
                paperLeft = 0f,
                paperTop = 2000f,
                paperW = 980f,
                paperH = 692f
            )
        )
    }

    @Test
    fun singleTermWatermarkConfigClampsBoundsAndRoundTripsJsonSafely() {
        val rawExtreme = SingleTermWatermarkConfig(
            showWatermark = false,
            alpha = 0.99f,
            scale = 5.0f,
            offsetXPt = -400f,
            offsetYPt = 500f,
            stretchX = 0.05f,
            stretchY = 9.0f,
            useCustomWatermark = true
        )
        assertEquals(0.45f, rawExtreme.safeAlpha, 0.001f)
        assertEquals(2.20f, rawExtreme.safeScale, 0.001f)
        assertEquals(-160f, rawExtreme.safeOffsetXPt, 0.01f)
        assertEquals(220f, rawExtreme.safeOffsetYPt, 0.01f)
        assertEquals(0.40f, rawExtreme.safeStretchX, 0.001f)
        assertEquals(2.20f, rawExtreme.safeStretchY, 0.001f)

        val serialized = rawExtreme.toJsonObject().toString()
        val parsed = SingleTermWatermarkConfig.fromJsonString(serialized)
        assertEquals(false, parsed.showWatermark)
        assertEquals(0.45f, parsed.alpha, 0.001f)
        assertEquals(2.20f, parsed.scale, 0.001f)
        assertEquals(-160f, parsed.offsetXPt, 0.01f)
        assertEquals(220f, parsed.offsetYPt, 0.01f)
        assertEquals(0.40f, parsed.stretchX, 0.001f)
        assertEquals(2.20f, parsed.stretchY, 0.001f)
        assertEquals(true, parsed.useCustomWatermark)

        // Corrupt JSON gracefully returns defaults
        assertEquals(SingleTermWatermarkConfig(), SingleTermWatermarkConfig.fromJsonString("not-json"))
        assertEquals(SingleTermWatermarkConfig(), SingleTermWatermarkConfig.fromJsonString(""))
    }

    @Test
    fun backupJsonRoundTripsWatermarkBookletSignaturesAndSignatureHubJson() {
        val wmCfg = SingleTermWatermarkConfig(
            showWatermark = true,
            alpha = 0.22f,
            scale = 1.35f,
            offsetXPt = 18f,
            offsetYPt = -36f,
            stretchX = 1.15f,
            stretchY = 0.85f,
            useCustomWatermark = true
        )
        val prefs = ReportBackupPrefs(
            includeClassHighest = true,
            includeSummaryTable = true,
            summaryTableColumns = listOf(ReportSummaryColumn.PERCENTAGE, ReportSummaryColumn.MERIT_RANK),
            showCoverAddress = true,
            reportDesign = ReportCardDesign.SINGLE_TERM_PORTRAIT,
            singleTermReportTerm = 3,
            singleTermEstablishedYear = "১৯৭৩ খ্রি.",
            singleTermShowHeadmasterSignature = true,
            singleTermShowClassTeacherSignature = false,
            singleTermWatermarkConfig = wmCfg,
            bookletShowHeadmasterSignature = true,
            bookletShowClassTeacherSignature = true
        )
        val hubJson = """{"headTeacherName":"আব্দুর রহমান","headTeacherTitle":"প্রধান শিক্ষক (ভারপ্রাপ্ত)","classTeacherTitle":"শ্রেণি শিক্ষক"}"""
        val backupJson = Repo.toJson(
            list = emptyList(),
            st = DEFAULT_SETTINGS,
            reportPrefs = prefs,
            signatureHubJson = hubJson
        )
        val restored = Repo.fromBackupJson(backupJson)

        val rPrefs = restored.reportPrefs
        assertNotNull(rPrefs)
        assertEquals(false, rPrefs?.singleTermShowClassTeacherSignature)
        assertEquals(true, rPrefs?.bookletShowHeadmasterSignature)
        assertEquals(true, rPrefs?.bookletShowClassTeacherSignature)
        assertEquals(wmCfg.alpha, rPrefs!!.singleTermWatermarkConfig.alpha, 0.001f)
        assertEquals(wmCfg.scale, rPrefs.singleTermWatermarkConfig.scale, 0.001f)
        assertEquals(wmCfg.offsetXPt, rPrefs.singleTermWatermarkConfig.offsetXPt, 0.01f)
        assertEquals(wmCfg.offsetYPt, rPrefs.singleTermWatermarkConfig.offsetYPt, 0.01f)
        assertEquals(wmCfg.stretchX, rPrefs.singleTermWatermarkConfig.stretchX, 0.001f)
        assertEquals(wmCfg.stretchY, rPrefs.singleTermWatermarkConfig.stretchY, 0.001f)
        assertEquals(true, rPrefs.singleTermWatermarkConfig.useCustomWatermark)

        assertNotNull(restored.signatureHubJson)
        assertTrue(restored.signatureHubJson!!.contains("আব্দুর রহমান"))
        assertTrue(restored.signatureHubJson!!.contains("ভারপ্রাপ্ত"))
    }

    @Test
    fun singleTermFontConfigClampsBoundsAndRoundTripsJsonSafely() {
        val rawExtreme = SingleTermFontConfig(
            headerScale = 0.25f,
            studentInfoScale = 2.50f,
            tableScale = 1.18f,
            footerScale = 0.05f
        )
        assertEquals(0.75f, rawExtreme.safeHeaderScale, 0.001f)
        assertEquals(1.40f, rawExtreme.safeStudentInfoScale, 0.001f)
        assertEquals(1.18f, rawExtreme.safeTableScale, 0.001f)
        assertEquals(0.75f, rawExtreme.safeFooterScale, 0.001f)

        val serialized = rawExtreme.toJsonObject().toString()
        val parsed = SingleTermFontConfig.fromJsonString(serialized)
        assertEquals(0.75f, parsed.headerScale, 0.001f)
        assertEquals(1.40f, parsed.studentInfoScale, 0.001f)
        assertEquals(1.18f, parsed.tableScale, 0.001f)
        assertEquals(0.75f, parsed.footerScale, 0.001f)

        assertEquals(SingleTermFontConfig(), SingleTermFontConfig.fromJsonString("corrupt-json"))
        assertEquals(SingleTermFontConfig(), SingleTermFontConfig.fromJsonString(""))
    }

    @Test
    fun singleTermStudentInfoRowCentersHorizontallyWithinBounds() {
        val pageW = SingleTermReportPdfGen.W.toFloat()
        val minLeft = 42f

        val normalStart = SingleTermReportPdfGen.computeCenteredRowX(
            pageWidth = pageW,
            totalRowWidth = 300f,
            minLeftX = minLeft
        )
        assertEquals((pageW - 300f) / 2f, normalStart, 0.01f)
        assertEquals(pageW - normalStart, normalStart + 300f, 0.01f)

        val clampedStart = SingleTermReportPdfGen.computeCenteredRowX(
            pageWidth = pageW,
            totalRowWidth = 540f,
            minLeftX = minLeft
        )
        assertEquals(minLeft, clampedStart, 0.01f)
    }

    @Test
    fun backupJsonRoundTripsSingleTermFontConfig() {
        val fontCfg = SingleTermFontConfig(
            headerScale = 1.15f,
            studentInfoScale = 0.90f,
            tableScale = 1.25f,
            footerScale = 0.85f
        )
        val prefs = ReportBackupPrefs(
            reportDesign = ReportCardDesign.SINGLE_TERM_PORTRAIT,
            singleTermReportTerm = 1,
            singleTermFontConfig = fontCfg
        )
        val backupJson = Repo.toJson(
            list = emptyList(),
            st = DEFAULT_SETTINGS,
            reportPrefs = prefs
        )
        val restored = Repo.fromBackupJson(backupJson).reportPrefs

        assertNotNull(restored)
        assertEquals(1.15f, restored!!.singleTermFontConfig.headerScale, 0.001f)
        assertEquals(0.90f, restored.singleTermFontConfig.studentInfoScale, 0.001f)
        assertEquals(1.25f, restored.singleTermFontConfig.tableScale, 0.001f)
        assertEquals(0.85f, restored.singleTermFontConfig.footerScale, 0.001f)
    }
}


package com.kgps.result

import com.kgps.result.ai.AiChartBlock
import com.kgps.result.ai.AiChartPoint
import com.kgps.result.ai.AiChartType
import com.kgps.result.ai.AiDataModule
import com.kgps.result.ai.AiKpiCard
import com.kgps.result.ai.AiReportExporter
import com.kgps.result.ai.AiTableBlock
import com.kgps.result.ai.AiTone
import com.kgps.result.ai.SmartAiDataBuilder
import com.kgps.result.ai.SmartAiDataSnapshot
import com.kgps.result.ai.SmartAiQueryRouter
import com.kgps.result.ai.StructuredAiResponse
import com.kgps.result.ai.StructuredAiResponseParser
import com.kgps.result.cloud.TeacherPermissions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartAiAssistantTest {

    @Test
    fun router_detectsSelectiveModulesAndPrivacyRules() {
        val resultPlan = SmartAiQueryRouter.route("৫ম শ্রেণির ফলাফল ও নম্বর বিভাজন দেখাও")
        assertTrue(AiDataModule.STUDENTS_RESULTS in resultPlan.modules)
        assertFalse(AiDataModule.LEDGER in resultPlan.modules)
        assertTrue(5 in resultPlan.classIds)
        assertFalse("নম্বর বিভাজন must not unlock mobile/address", resultPlan.includeContactInfo)

        val contactPlan = SmartAiQueryRouter.route("৫ম শ্রেণির রোল ৩ এর মোবাইল ও ঠিকানা দাও")
        assertTrue(AiDataModule.STUDENTS_RESULTS in contactPlan.modules)
        assertEquals(3, contactPlan.roll)
        assertTrue(contactPlan.includeContactInfo)

        val attPlan = SmartAiQueryRouter.route("মার্চ মাসের হাজিরা লাইন চার্টে দেখাও")
        assertTrue(AiDataModule.ATTENDANCE in attPlan.modules)
        assertEquals(3, attPlan.monthFilter)
        assertEquals(AiChartType.LINE, attPlan.preferredChart)

        val surveyPlan = SmartAiQueryRouter.route("শিশু জরিপের ডোনাট চার্ট দাও")
        assertTrue(AiDataModule.CHILD_SURVEY in surveyPlan.modules)
        assertEquals(AiChartType.DONUT, surveyPlan.preferredChart)

        val ledgerPlan = SmartAiQueryRouter.route("হিসাব খাতার আয় ব্যয় ও বাকি দেখাও")
        assertTrue(AiDataModule.LEDGER in ledgerPlan.modules)

        val archivePlan = SmartAiQueryRouter.route("চলে যাওয়া শিক্ষার্থীদের আর্কাইভ তালিকা")
        assertTrue(AiDataModule.ARCHIVED_LEAVERS in archivePlan.modules)

        val returnPlan = SmartAiQueryRouter.route("মাসিক রিটার্ন ও শিক্ষক তালিকা")
        assertTrue(AiDataModule.MONTHLY_RETURN in returnPlan.modules)
        assertFalse(returnPlan.includeContactInfo)

        val knowledgePlan = SmartAiQueryRouter.route("NCTB নম্বর বিভাজন ব্যাখ্যা করুন")
        assertFalse(knowledgePlan.includeContactInfo)
    }

    @Test
    fun dataBuilder_enforcesPermissionsAndContactPrivacy() {
        val s1 = Student(
            id = "s1", cls = 3, roll = 1, name = "রাফি",
            mobile = "01711000001", village = "কটুরাকান্দি", religion = "ইসলাম",
            x = mapOf(X_KEY_GENDER to "ছাত্র")
        )
        val s2 = Student(
            id = "s2", cls = 5, roll = 2, name = "মীম",
            mobile = "01722000002", village = "গোপালপুর", religion = "হিন্দু",
            x = mapOf(X_KEY_GENDER to "ছাত্রী")
        )
        val restrictedPerms = TeacherPermissions(
            allClasses = false,
            allowedClasses = listOf(3),
            allSubjects = true,
            canViewOtherSubjects = true
        )

        val hiddenContactPlan = SmartAiQueryRouter.route("সকল শিক্ষার্থীর তালিকা দাও")
        val packetHidden = SmartAiDataBuilder.buildPacketFromSnapshot(
            plan = hiddenContactPlan,
            snapshot = SmartAiDataSnapshot(
                students = listOf(s1, s2),
                settings = DEFAULT_SETTINGS,
                permissions = restrictedPerms
            )
        )
        assertTrue(packetHidden.contextText.contains("রাফি"))
        assertFalse("Restricted class 5 must not appear", packetHidden.contextText.contains("মীম"))
        assertFalse("Mobile must be omitted when not asked", packetHidden.contextText.contains("01711000001"))
        assertFalse("Village must be omitted when not asked", packetHidden.contextText.contains("কটুরাকান্দি"))

        val visibleContactPlan = SmartAiQueryRouter.route("সকল শিক্ষার্থীর মোবাইল ও ঠিকানা দাও")
        val packetVisible = SmartAiDataBuilder.buildPacketFromSnapshot(
            plan = visibleContactPlan,
            snapshot = SmartAiDataSnapshot(
                students = listOf(s1, s2),
                settings = DEFAULT_SETTINGS,
                permissions = restrictedPerms
            )
        )
        assertTrue(packetVisible.contextText.contains("01711000001"))
        assertTrue(packetVisible.contextText.contains("কটুরাকান্দি"))
        assertFalse(packetVisible.contextText.contains("01722000002"))
    }

    @Test
    fun parser_handlesFencedJsonAndPlainTextFallback() {
        val fenced = """
            ```json
            {
              "summary": "পাসের হার ৮৫%।",
              "kpis": [{"label": "মোট", "value": "২০", "tone": "teal"}],
              "tables": [{"title": "ফলাফল", "headers": ["শ্রেণি", "পাস"], "rows": [["৫ম", "১৭"]], "tone": "emerald"}],
              "charts": [{"title": "অনুপাত", "type": "donut", "unit": "জন", "points": [{"label": "পাস", "value": 17}, {"label": "ফেল", "value": 3}]}],
              "followUpSuggestions": ["ফেলদের তালিকা দেখাও"]
            }
            ```
        """.trimIndent()

        val parsed = StructuredAiResponseParser.parse(fenced)
        assertEquals("পাসের হার ৮৫%।", parsed.summaryText)
        assertEquals(1, parsed.kpis.size)
        assertEquals(1, parsed.tables.size)
        assertEquals(1, parsed.charts.size)
        assertEquals(AiChartType.DONUT, parsed.charts.first().type)
        assertEquals(1, parsed.followUpSuggestions.size)

        val fallback = StructuredAiResponseParser.parse("এটি একটি সাধারণ বাংলা উত্তর।")
        assertEquals("এটি একটি সাধারণ বাংলা উত্তর।", fallback.summaryText)
        assertTrue(fallback.kpis.isEmpty())
        assertTrue(fallback.tables.isEmpty())
        assertTrue(fallback.charts.isEmpty())
    }

    @Test
    fun exporter_buildsUtf8BomCsvAndShareText() {
        val resp = StructuredAiResponse(
            summaryText = "মোট শিক্ষার্থী ১০ জন।",
            kpis = listOf(AiKpiCard("মোট", "১০", "সক্রিয়", AiTone.TEAL)),
            tables = listOf(
                AiTableBlock(
                    title = "শ্রেণি তালিকা",
                    headers = listOf("শ্রেণি", "মন্তব্য"),
                    rows = listOf(listOf("৫ম", "ভালো, নিয়মিত"))
                )
            ),
            charts = listOf(
                AiChartBlock(
                    title = "পাস বনাম ফেল",
                    type = AiChartType.PIE,
                    unit = "জন",
                    points = listOf(AiChartPoint("পাস", 8.0), AiChartPoint("ফেল", 2.0))
                )
            )
        )

        val csv = AiReportExporter.buildCsvContent(resp, "কটুরাকান্দি সপ্রাবি")
        assertTrue("CSV must start with UTF-8 BOM for Excel Bangla support", csv.startsWith('\uFEFF'))
        assertTrue(csv.contains("\"ভালো, নিয়মিত\""))
        assertTrue(csv.contains("পাস বনাম ফেল"))

        val share = AiReportExporter.formatAsShareText(resp, "কটুরাকান্দি সপ্রাবি")
        assertTrue(share.contains("কটুরাকান্দি সপ্রাবি"))
        assertTrue(share.contains("শ্রেণি তালিকা"))
    }

    @Test
    fun attendanceRanking_returnsActualTopStudentsPerClass() {
        val query = "প্রতি শ্রেণির শিক্ষার্থীদের মধ্যে সবচেয়ে হাজিরা বেশি এমন শিক্ষার্থীদের তালিকা"
        val plan = SmartAiQueryRouter.route(query)
        assertTrue(AiDataModule.ATTENDANCE in plan.modules)
        assertTrue(plan.wantsTopAttendance)
        assertTrue(plan.wantsPerClassBreakdown)
        assertFalse(plan.onlyMerit)

        val s1 = Student(id = "c1_r1", cls = 1, roll = 1, name = "তানভীর")
        val s2 = Student(id = "c1_r2", cls = 1, roll = 2, name = "সাদিয়া")
        val s3 = Student(id = "c2_r1", cls = 2, roll = 1, name = "মাহিন", x = mapOf("DAYS_1" to "20", "PRES_1" to "19"))
        val s4 = Student(id = "c2_r2", cls = 2, roll = 2, name = "নুসরাত", x = mapOf("DAYS_1" to "20", "PRES_1" to "12"))

        val monthFile = MonthlyAttendanceFile(
            year = 2026,
            month = 12,
            records = mapOf(
                "2026-12-01" to mapOf(
                    "1" to DailyClassAttendanceRecord(
                        dateIso = "2026-12-01",
                        bucketId = "1",
                        mode = AttendanceEntryMode.STUDENT_WISE,
                        presentStudentIds = setOf("c1_r1", "c1_r2"),
                        studentWiseUpdatedAtMs = 100L
                    )
                ),
                "2026-12-02" to mapOf(
                    "1" to DailyClassAttendanceRecord(
                        dateIso = "2026-12-02",
                        bucketId = "1",
                        mode = AttendanceEntryMode.STUDENT_WISE,
                        presentStudentIds = setOf("c1_r2"),
                        studentWiseUpdatedAtMs = 101L
                    )
                )
            )
        )

        val packet = SmartAiDataBuilder.buildPacketFromSnapshot(
            plan = plan,
            snapshot = SmartAiDataSnapshot(
                students = listOf(s1, s2, s3, s4),
                settings = DEFAULT_SETTINGS,
                attendanceMonths = listOf(monthFile)
            )
        )

        assertTrue("Context must contain per-student attendance ranking header", packet.contextText.contains("শিক্ষার্থীভিত্তিক হাজিরা র‍্যাংকিং"))
        assertTrue("Must identify সাদিয়া (2/2) as top in class 1", packet.contextText.contains("সাদিয়া") && packet.contextText.contains("2/2"))
        assertTrue("Must identify মাহিন (19/20) from result card fallback in class 2", packet.contextText.contains("মাহিন") && packet.contextText.contains("19/20"))
        assertTrue("Offline fallback table must list actual student names", packet.offlineFallback.tables.any { it.rows.any { r -> r.contains("সাদিয়া") } })
    }
}

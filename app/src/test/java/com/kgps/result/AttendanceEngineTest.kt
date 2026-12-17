package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceEngineTest {

    private val defaultSettings = DEFAULT_SETTINGS.copy(
        school = "কদমবাড়ি সরকারি প্রাথমিক বিদ্যালয়",
        year = "২০২৬"
    )

    @Test
    fun studentGenderAndPrePrimaryAgeTierResolution() {
        val boyExplicit = Student(id = "s1", cls = 0, roll = 1, name = "আরমান").let {
            StudentProfileHelper.withGender(it, StudentGender.BOY)
        }
        val girlExplicit = Student(id = "s2", cls = 0, roll = 2, name = "তানিয়া").let {
            StudentProfileHelper.withGender(it, StudentGender.GIRL)
        }.let {
            StudentProfileHelper.withPrePrimaryTier(it, PrePrimaryAgeTier.AGE_4_PLUS)
        }
        val preFromDob4 = Student(
            id = "s3",
            cls = 0,
            roll = 3,
            name = "রাফি",
            x = mapOf(X_KEY_DOB to "10/05/2021") // on 01/01/2026 => 4y 7m -> 4+
        )
        val preFromDob5 = Student(
            id = "s4",
            cls = 0,
            roll = 4,
            name = "মীম",
            x = mapOf(X_KEY_DOB to "10/05/2020", "SEX" to "Female") // 5y 7m -> 5+
        )

        assertEquals(StudentGender.BOY, StudentProfileHelper.resolveGender(boyExplicit, defaultSettings))
        assertFalse(StudentProfileHelper.isStudentGirl(boyExplicit, defaultSettings))

        assertEquals(StudentGender.GIRL, StudentProfileHelper.resolveGender(girlExplicit, defaultSettings))
        assertTrue(StudentProfileHelper.isStudentGirl(girlExplicit, defaultSettings))
        assertEquals(PrePrimaryAgeTier.AGE_4_PLUS, StudentProfileHelper.resolvePrePrimaryTier(girlExplicit, defaultSettings))

        assertEquals(PrePrimaryAgeTier.AGE_4_PLUS, StudentProfileHelper.resolvePrePrimaryTier(preFromDob4, defaultSettings))
        assertEquals(PrePrimaryAgeTier.AGE_5_PLUS, StudentProfileHelper.resolvePrePrimaryTier(preFromDob5, defaultSettings))
        assertTrue(StudentProfileHelper.isStudentGirl(preFromDob5, defaultSettings))
        assertNull(StudentProfileHelper.resolveGender(preFromDob4, defaultSettings))
    }

    @Test
    fun monthlySummaryCountsEnteredWorkingDaysAndSupportsDualEntryModes() {
        val pre4Boy = StudentProfileHelper.withPrePrimaryTier(
            StudentProfileHelper.withGender(Student(id = "p4b", cls = 0, roll = 1, name = "সুমন"), StudentGender.BOY),
            PrePrimaryAgeTier.AGE_4_PLUS
        )
        val pre4Girl = StudentProfileHelper.withPrePrimaryTier(
            StudentProfileHelper.withGender(Student(id = "p4g", cls = 0, roll = 2, name = "নদী"), StudentGender.GIRL),
            PrePrimaryAgeTier.AGE_4_PLUS
        )
        val c1Boy = StudentProfileHelper.withGender(Student(id = "c1b", cls = 1, roll = 1, name = "সাকিব"), StudentGender.BOY)
        val c1Girl = StudentProfileHelper.withGender(Student(id = "c1g", cls = 1, roll = 2, name = "রিমা"), StudentGender.GIRL)

        val students = listOf(pre4Boy, pre4Girl, c1Boy, c1Girl)

        // Day 1: student-wise for Class 1 (only c1Boy present), summary-total for pre4 (1 boy, 1 girl)
        val recDay1C1 = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-01",
            bucketId = "1",
            enrolledStudents = listOf(c1Boy, c1Girl),
            presentStudentIds = setOf("c1b"),
            settings = defaultSettings,
            note = "প্রথম দিন"
        )
        val recDay1Pre4 = AttendanceEngine.buildSummaryTotalRecord(
            dateIso = "2026-12-01",
            bucketId = "pre4",
            presentBoys = 1,
            presentGirls = 1
        )
        // Day 2: only Class 1 entered -> Class 1 has 2 working days, pre4 has 1 working day, school has 2 distinct working days
        val recDay2C1 = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-02",
            bucketId = "1",
            enrolledStudents = listOf(c1Boy, c1Girl),
            presentStudentIds = setOf("c1b", "c1g"),
            settings = defaultSettings
        )

        val monthFile = MonthlyAttendanceFile(year = 2026, month = 12)
            .withRecord(recDay1C1)
            .withRecord(recDay1Pre4)
            .withRecord(recDay2C1)

        val summary = AttendanceEngine.resolveMonthlySummary(
            year = 2026,
            month = 12,
            monthFile = monthFile,
            students = students,
            settings = defaultSettings
        )

        assertEquals(2, summary.workingDays)
        assertEquals(4, summary.totalEnrolled.total)
        assertEquals(2, summary.totalEnrolled.boys)
        assertEquals(2, summary.totalEnrolled.girls)

        // Total present sums across 2 days: pre4 (1+1=2) + c1 day1 (1+0=1) + c1 day2 (1+1=2) = 5 (3 boys, 2 girls)
        assertEquals(3, summary.totalPresentSum.boys)
        assertEquals(2, summary.totalPresentSum.girls)
        assertEquals(5, summary.totalPresentSum.total)

        // School avg present over 2 working days = 5 / 2 = 2.5 -> rate = 2.5 / 4 * 100 = 62.5%
        assertEquals(2.5, summary.avgPresent.total, 0.001)
        assertEquals(62.5, summary.avgRatePct.totalPct, 0.001)

        val c1Row = summary.classRows.first { it.bucket.id == "1" }
        assertEquals(2, c1Row.workingDays)
        assertEquals(2, c1Row.totalPresent.boys)
        assertEquals(1, c1Row.totalPresent.girls)
        assertEquals(3, c1Row.totalPresent.total)
        assertEquals(1.5, c1Row.avgPresent.total, 0.001)
        assertEquals(75.0, c1Row.ratePct.totalPct, 0.001)
        assertEquals(listOf("০২. রিমা".replace("০২", "২")), c1Row.dailyItems.first().absentStudentNames)
    }

    @Test
    fun syncSummaryToMonthlyReturnUpdatesEnrolledAndAttendanceSums() {
        val s1 = StudentProfileHelper.withGender(Student(id = "s1", cls = 2, roll = 1, name = "হাসান", religion = "হিন্দু"), StudentGender.BOY)
        val s2 = StudentProfileHelper.withGender(Student(id = "s2", cls = 2, roll = 2, name = "মিতু", x = mapOf(X_KEY_SPECIAL_NEEDS to "1")), StudentGender.GIRL)
        val students = listOf(s1, s2)

        val rec = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-03",
            bucketId = "2",
            enrolledStudents = students,
            presentStudentIds = setOf("s1", "s2"),
            settings = defaultSettings
        )
        val monthFile = MonthlyAttendanceFile(year = 2026, month = 12).withRecord(rec)
        val summary = AttendanceEngine.resolveMonthlySummary(2026, 12, monthFile, students, defaultSettings)

        val baseReport = MonthlyReturnReport(year = 2026, month = 12)
        val synced = AttendanceEngine.syncSummaryToMonthlyReturn(baseReport, summary, students, defaultSettings)

        val row2 = synced.studentRows.first { it.classId == "2" }
        assertEquals(1, row2.boys)
        assertEquals(1, row2.girls)
        assertEquals(1, row2.hinduBoys)
        assertEquals(1, row2.specialGirls)
        assertEquals(1, row2.monthlyPresentBoysSum)
        assertEquals(1, row2.monthlyPresentGirlsSum)
        assertEquals(1, row2.classTeachingDaysOverride)
        assertEquals(1, synced.manualTeachingDays)
    }

    @Test
    fun jsonRoundTripPreservesAttendanceRecordsAndBackupBundle() {
        val rec = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-10",
            bucketId = "3",
            enrolledStudents = listOf(Student(id = "st1", cls = 3, roll = 1, name = "তানভীর")),
            presentStudentIds = setOf("st1"),
            settings = defaultSettings,
            note = "সকল উপস্থিত"
        )
        val mf = MonthlyAttendanceFile(year = 2026, month = 12, updatedAtMs = 123456L).withRecord(rec)
        val encoded = AttendanceLocalStore.encodeMonthJson(mf).toString()
        val decoded = AttendanceLocalStore.decodeMonthJson(encoded, 2026, 12)

        assertEquals(1, decoded.records["2026-12-10"]?.size)
        val decRec = decoded.records["2026-12-10"]?.get("3")
        assertNotNull(decRec)
        assertEquals(AttendanceEntryMode.STUDENT_WISE, decRec?.mode)
        assertEquals(setOf("st1"), decRec?.presentStudentIds)
        assertEquals("সকল উপস্থিত", decRec?.note)

        val attBackupJson = org.json.JSONObject().apply {
            put("version", 1)
            put("months", org.json.JSONArray().put(AttendanceLocalStore.encodeMonthJson(mf)))
        }.toString()

        val fullJson = Repo.toJson(
            list = emptyList(),
            st = defaultSettings,
            attendanceJson = attBackupJson
        )
        val restored = Repo.fromBackupJson(fullJson)
        assertNotNull(restored.attendanceJson)
        assertTrue(restored.attendanceJson!!.contains("2026-12-10"))
    }

    @Test
    fun summaryTotalAfterStudentWisePreservesStudentWiseDataUsesLatestAndFlagsConflict() {
        val c1Boy1 = StudentProfileHelper.withGender(Student(id = "b1", cls = 1, roll = 1, name = "রাফি"), StudentGender.BOY)
        val c1Boy2 = StudentProfileHelper.withGender(Student(id = "b2", cls = 1, roll = 2, name = "তানিম"), StudentGender.BOY)
        val c1Girl1 = StudentProfileHelper.withGender(Student(id = "g1", cls = 1, roll = 3, name = "মিমি"), StudentGender.GIRL)
        val students = listOf(c1Boy1, c1Boy2, c1Girl1)

        // ১. প্রথমে শিক্ষার্থীভিত্তিক হাজিরা এন্ট্রি (১ জন ছাত্র + ১ জন ছাত্রী = ২ জন; b2 অনুপস্থিত)
        val swRec = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-05",
            bucketId = "1",
            enrolledStudents = students,
            presentStudentIds = setOf("b1", "g1"),
            settings = defaultSettings,
            nowMs = 1000L
        )
        assertEquals(AttendanceEntryMode.STUDENT_WISE, swRec.mode)
        assertTrue(swRec.hasStudentWiseData)
        assertFalse(swRec.hasSummaryTotalData)

        // ২. পরে একই দিনে দৈনিক মোট সংখ্যা এন্ট্রি (২ জন ছাত্র + ১ জন ছাত্রী = ৩ জন)
        val mergedAfterSummary = AttendanceEngine.buildSummaryTotalRecord(
            dateIso = "2026-12-05",
            bucketId = "1",
            presentBoys = 2,
            presentGirls = 1,
            nowMs = 2000L,
            existingRecord = swRec
        )

        // সর্বশেষ এন্ট্রি ব্যবহার হবে (SUMMARY_TOTAL)
        assertEquals(AttendanceEntryMode.SUMMARY_TOTAL, mergedAfterSummary.mode)
        val activeCounts = AttendanceEngine.resolveRecordPresentCounts(mergedAfterSummary, students, defaultSettings)
        assertEquals(2, activeCounts.boys)
        assertEquals(1, activeCounts.girls)
        assertEquals(3, activeCounts.total)

        // শিক্ষার্থীভিত্তিক ডেটা মুছে যাবে না
        assertTrue(mergedAfterSummary.hasStudentWiseData)
        assertTrue(mergedAfterSummary.hasSummaryTotalData)
        assertEquals(setOf("b1", "g1"), mergedAfterSummary.presentStudentIds)
        assertEquals(setOf("b2"), mergedAfterSummary.absentStudentIds)
        assertEquals(1000L, mergedAfterSummary.studentWiseUpdatedAtMs)
        assertEquals(2000L, mergedAfterSummary.summaryUpdatedAtMs)

        // উভয় মোডের দ্বন্দ্ব ও অমিল সঠিকভাবে শনাক্ত হবে
        val conflict = AttendanceEngine.resolveConflictInfo(mergedAfterSummary, students, defaultSettings)
        assertNotNull(conflict)
        assertTrue(conflict!!.hasBothModes)
        assertTrue(conflict.isSummaryOverridingStudentWise)
        assertTrue(conflict.isMismatch)
        assertEquals(AttendanceMetricTriple(boys = 1, girls = 1), conflict.studentWiseCounts)
        assertEquals(AttendanceMetricTriple(boys = 2, girls = 1), conflict.summaryCounts)

        // JSON সেভ/লোড রাউন্ড-ট্রিপ ও মাসিক রিপোর্টে সর্বশেষ মান + সংরক্ষিত অনুপস্থিত তালিকা থাকবে
        val mf = MonthlyAttendanceFile(year = 2026, month = 12).withRecord(mergedAfterSummary)
        val decoded = AttendanceLocalStore.decodeMonthJson(AttendanceLocalStore.encodeMonthJson(mf).toString(), 2026, 12)
        val decodedRec = decoded.recordFor("2026-12-05", "1")!!
        assertEquals(setOf("b1", "g1"), decodedRec.presentStudentIds)
        assertEquals(AttendanceEntryMode.SUMMARY_TOTAL, decodedRec.mode)

        val summary = AttendanceEngine.resolveMonthlySummary(2026, 12, decoded, students, defaultSettings)
        val row1 = summary.classRows.first { it.bucket.id == "1" }
        assertEquals(2, row1.totalPresent.boys)
        assertEquals(1, row1.totalPresent.girls)
        assertEquals(3, row1.totalPresent.total)
        val drillItem = row1.dailyItems.single()
        assertEquals(AttendanceEntryMode.SUMMARY_TOTAL, drillItem.mode)
        assertEquals(listOf("২. তানিম"), drillItem.absentStudentNames)
        assertTrue(drillItem.conflict?.isSummaryOverridingStudentWise == true)
        assertTrue(drillItem.conflict?.isMismatch == true)

        // ৩. পরে আবার শিক্ষার্থীভিত্তিক এন্ট্রি আপডেট করলে সর্বশেষ মোড STUDENT_WISE হবে, কিন্তু মোট এন্ট্রির মানও সংরক্ষিত থাকবে
        val swLatest = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-05",
            bucketId = "1",
            enrolledStudents = students,
            presentStudentIds = setOf("b1", "b2", "g1"),
            settings = defaultSettings,
            nowMs = 3000L,
            existingRecord = decodedRec
        )
        assertEquals(AttendanceEntryMode.STUDENT_WISE, swLatest.mode)
        assertTrue(swLatest.hasStudentWiseData)
        assertTrue(swLatest.hasSummaryTotalData)
        assertEquals(AttendanceMetricTriple(boys = 2, girls = 1), AttendanceEngine.resolveSummaryTotalCounts(swLatest))
        val latestConflict = AttendanceEngine.resolveConflictInfo(swLatest, students, defaultSettings)!!
        assertFalse(latestConflict.isSummaryOverridingStudentWise)
        assertFalse(latestConflict.isMismatch) // এখন ২+১ ও ২+১ সমান
    }

    @Test
    fun dayIndexAndDailySchoolSnapshotResolveGenderWiseTotalsAndClassDetails() {
        val samples = listOf("2020-01-01", "2024-02-28", "2024-02-29", "2024-03-01", "2026-11-30", "2026-12-01", "2026-12-31", "2027-01-01", "2050-12-31")
        samples.forEach { iso ->
            val idx = AttendanceEngine.dayIndexForIsoDate(iso)
            assertEquals(iso, AttendanceEngine.isoDateForDayIndex(idx))
        }
        assertEquals(
            AttendanceEngine.dayIndexForIsoDate("2026-12-31") + 1,
            AttendanceEngine.dayIndexForIsoDate("2027-01-01")
        )

        val c1Boy1 = StudentProfileHelper.withGender(Student(id = "c1b1", cls = 1, roll = 1, name = "আরিফ"), StudentGender.BOY)
        val c1Boy2 = StudentProfileHelper.withGender(Student(id = "c1b2", cls = 1, roll = 2, name = "বনি"), StudentGender.BOY)
        val c1Girl1 = StudentProfileHelper.withGender(Student(id = "c1g1", cls = 1, roll = 3, name = "মিনা"), StudentGender.GIRL)
        val c2Boy1 = StudentProfileHelper.withGender(Student(id = "c2b1", cls = 2, roll = 1, name = "তাপস"), StudentGender.BOY)
        val c2Girl1 = StudentProfileHelper.withGender(Student(id = "c2g1", cls = 2, roll = 2, name = "জয়া"), StudentGender.GIRL)
        val students = listOf(c1Boy1, c1Boy2, c1Girl1, c2Boy1, c2Girl1)

        val rec1 = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-16",
            bucketId = "1",
            enrolledStudents = listOf(c1Boy1, c1Boy2, c1Girl1),
            presentStudentIds = setOf("c1b1", "c1g1"),
            settings = defaultSettings
        )
        val rec2 = AttendanceEngine.buildSummaryTotalRecord(
            dateIso = "2026-12-16",
            bucketId = "2",
            presentBoys = 1,
            presentGirls = 0
        )
        val mf = MonthlyAttendanceFile(year = 2026, month = 12)
            .withRecord(rec1)
            .withRecord(rec2)

        val snapshot = AttendanceEngine.resolveDailySchoolSnapshot("2026-12-16", mf, students, defaultSettings)
        assertTrue(snapshot.hasAnyEntry)
        assertEquals(2, snapshot.enteredClassCount)
        assertEquals(3, snapshot.enrolled.boys)
        assertEquals(2, snapshot.enrolled.girls)
        assertEquals(5, snapshot.enrolled.total)
        assertEquals(2, snapshot.present.boys)
        assertEquals(1, snapshot.present.girls)
        assertEquals(3, snapshot.present.total)
        assertEquals(1, snapshot.absent.boys)
        assertEquals(1, snapshot.absent.girls)
        assertEquals(2, snapshot.absent.total)
        assertEquals(66.666, snapshot.ratePct.boysPct, 0.05)
        assertEquals(50.0, snapshot.ratePct.girlsPct, 0.05)
        assertEquals(60.0, snapshot.ratePct.totalPct, 0.05)

        val c1Detail = snapshot.classDetails.first { it.bucket.id == "1" }
        assertEquals(listOf("২. বনি"), c1Detail.absentStudentNames)
        assertEquals(1, c1Detail.absent.boys)
        assertEquals(0, c1Detail.absent.girls)

        val emptyDay = AttendanceEngine.resolveDailySchoolSnapshot("2026-12-17", mf, students, defaultSettings)
        assertFalse(emptyDay.hasAnyEntry)
        assertEquals(0, emptyDay.present.total)
        assertEquals(0, emptyDay.absent.total)
    }

    @Test
    fun csvAndExcelExportImportRoundTripPreservesDualModesAndSkipsStudentImport() {
        val c1Boy1 = StudentProfileHelper.withGender(Student(id = "c1b1", cls = 1, roll = 1, name = "আরিফ"), StudentGender.BOY)
        val c1Boy2 = StudentProfileHelper.withGender(Student(id = "c1b2", cls = 1, roll = 2, name = "সাদ"), StudentGender.BOY)
        val c1Girl1 = StudentProfileHelper.withGender(Student(id = "c1g1", cls = 1, roll = 3, name = "মীম"), StudentGender.GIRL)
        val preBoy = StudentProfileHelper.withPrePrimaryTier(
            StudentProfileHelper.withGender(Student(id = "p4b", cls = 0, roll = 1, name = "সাজিদ"), StudentGender.BOY),
            PrePrimaryAgeTier.AGE_4_PLUS
        )
        val students = listOf(preBoy, c1Boy1, c1Boy2, c1Girl1)

        val swFirst = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-10",
            bucketId = "1",
            enrolledStudents = listOf(c1Boy1, c1Boy2, c1Girl1),
            presentStudentIds = setOf("c1b1", "c1g1"),
            settings = defaultSettings,
            nowMs = 1000L
        )
        val overriddenSummary = AttendanceEngine.buildSummaryTotalRecord(
            dateIso = "2026-12-10",
            bucketId = "1",
            presentBoys = 2,
            presentGirls = 1,
            note = "সমন্বিত",
            nowMs = 2000L,
            existingRecord = swFirst
        )
        val preSw = AttendanceEngine.buildStudentWiseRecord(
            dateIso = "2026-12-10",
            bucketId = "pre4",
            enrolledStudents = listOf(preBoy),
            presentStudentIds = setOf("p4b"),
            settings = defaultSettings,
            nowMs = 3000L
        )
        val mf = MonthlyAttendanceFile(year = 2026, month = 12)
            .withRecord(overriddenSummary)
            .withRecord(preSw)

        // 1. CSV export & round-trip import
        val csv = AttendanceSyncCodec.exportMonthsToCsv(listOf(mf), students, defaultSettings)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("2026-12-10"))
        assertTrue(csv.contains("সমন্বিত"))

        val (fromCsvMap, csvOutcome) = AttendanceSyncCodec.importSpreadsheetBytes(
            bytes = csv.toByteArray(Charsets.UTF_8),
            existingMonthsByKey = emptyMap(),
            students = students,
            settings = defaultSettings
        )
        assertEquals(2, csvOutcome.importedRecordsCount)
        assertEquals(1, csvOutcome.updatedMonthsCount)
        val csvC1 = fromCsvMap["2026-12"]!!.recordFor("2026-12-10", "1")!!
        assertEquals(AttendanceEntryMode.SUMMARY_TOTAL, csvC1.mode)
        assertTrue(csvC1.hasStudentWiseData)
        assertEquals(setOf("c1b1", "c1g1"), csvC1.presentStudentIds)
        assertEquals(2, csvC1.summaryBoys)
        assertEquals(1, csvC1.summaryGirls)

        val csvPre = fromCsvMap["2026-12"]!!.recordFor("2026-12-10", "pre4")!!
        assertEquals(AttendanceEntryMode.STUDENT_WISE, csvPre.mode)
        assertEquals(setOf("p4b"), csvPre.presentStudentIds)

        // 2. Excel (.xlsx) workbook export & round-trip import
        val xlsxBytes = AttendanceSyncCodec.exportAttendanceWorkbook(listOf(mf), students, defaultSettings)
        assertTrue(com.kgps.result.backup.XlsxImporter.isXlsxBytes(xlsxBytes))
        val sheets = com.kgps.result.backup.XlsxImporter.parseWorkbookSheets(xlsxBytes)
        assertEquals(
            listOf(AttendanceSyncCodec.SHEET_ATTENDANCE_SUMMARY, AttendanceSyncCodec.SHEET_ATTENDANCE_DAILY),
            sheets.map { it.name }
        )
        val (fromXlsxMap, xlsxOutcome) = AttendanceSyncCodec.importSpreadsheetBytes(
            bytes = xlsxBytes,
            existingMonthsByKey = emptyMap(),
            students = students,
            settings = defaultSettings
        )
        assertEquals(2, xlsxOutcome.importedRecordsCount)
        assertEquals(setOf("c1b1", "c1g1"), fromXlsxMap["2026-12"]!!.recordFor("2026-12-10", "1")!!.presentStudentIds)

        // 3. Minimal handwritten CSV with Bengali numerals & Bengali class label
        val manualCsv = """
            তারিখ,শ্রেণি,উপস্থিত ছাত্র,উপস্থিত ছাত্রী,মন্তব্য
            ২০২৬-১২-১৫,১ম,২,১,বিজয় দিবস মহড়া
        """.trimIndent()
        val (manualMap, manualOutcome) = AttendanceSyncCodec.importSpreadsheetBytes(
            bytes = manualCsv.toByteArray(Charsets.UTF_8),
            existingMonthsByKey = emptyMap(),
            students = students,
            settings = defaultSettings
        )
        assertEquals(1, manualOutcome.importedRecordsCount)
        val mRec = manualMap["2026-12"]!!.recordFor("2026-12-15", "1")!!
        assertEquals(AttendanceEntryMode.SUMMARY_TOTAL, mRec.mode)
        assertEquals(2, mRec.summaryBoys)
        assertEquals(1, mRec.summaryGirls)
        assertEquals("বিজয় দিবস মহড়া", mRec.note)

        // 4. Global School Workbook includes Attendance sheets, and Student XlsxImporter skips them
        val globalWorkbook = com.kgps.result.backup.XlsxExporter.exportAllClassesWorkbook(
            students = students,
            customFields = emptyList(),
            style = CsvHeaderStyle.FRIENDLY_BN,
            classes = listOf(1),
            settings = defaultSettings,
            attendanceMonths = listOf(mf)
        )
        val globalSheetNames = com.kgps.result.backup.XlsxImporter.parseWorkbookSheets(globalWorkbook).map { it.name }
        assertTrue(AttendanceSyncCodec.SHEET_ATTENDANCE_SUMMARY in globalSheetNames)
        assertTrue(AttendanceSyncCodec.SHEET_ATTENDANCE_DAILY in globalSheetNames)

        val importedStudentsCsv = com.kgps.result.backup.XlsxImporter.importWorkbookAsCsvText(globalWorkbook)
        assertFalse(importedStudentsCsv.contains("2026-12-10"))
    }
}

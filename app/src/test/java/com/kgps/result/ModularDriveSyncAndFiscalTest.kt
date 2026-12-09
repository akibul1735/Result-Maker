package com.kgps.result

import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.backup.BackupFileNaming
import com.kgps.result.backup.BackupFileRetentionMode
import com.kgps.result.backup.BackupScheduleMode
import com.kgps.result.backup.DEFAULT_DRIVE_SYNC_IDLE_SEC
import com.kgps.result.backup.DRIVE_SYNC_IDLE_OPTIONS_SEC
import com.kgps.result.backup.ModularDriveSyncManager
import com.kgps.result.backup.ModularManifestEntry
import com.kgps.result.backup.ModularSyncManifest
import com.kgps.result.backup.TopSyncBadgeState
import com.kgps.result.backup.formatDriveSyncIdleOptionLabelBn
import com.kgps.result.backup.normalizeDriveSyncIdleDelaySec
import com.kgps.result.backup.resolveTopSyncBadgeInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ModularDriveSyncAndFiscalTest {

    @Test
    fun fiscalYearHelpersDefaultJulyToJuneAndSupportCustomStartMonth() {
        assertEquals(7, DEFAULT_FISCAL_YEAR_START_MONTH)
        assertEquals(6, fiscalYearEndMonth(7))
        assertEquals("জুলাই – জুন", fiscalYearRangeLabelBn(7))

        // August 2026 belongs to FY 2026-2027
        assertEquals(2026, fiscalYearStartYear(2026, 8, 7))
        assertEquals(2027, fiscalYearEndYear(2026, 8, 7))
        assertEquals("2026-2027", fiscalYearKey(2026, 8, 7))

        // March 2027 belongs to FY 2026-2027; July 2027 starts FY 2027-2028
        assertEquals("2026-2027", fiscalYearKey(2027, 3, 7))
        assertEquals("2027-2028", fiscalYearKey(2027, 7, 7))

        // January–December custom mode
        assertEquals(12, fiscalYearEndMonth(1))
        assertEquals("2026", fiscalYearKey(2026, 5, 1))
        assertEquals("জানুয়ারি – ডিসেম্বর", fiscalYearRangeLabelBn(1))

        // Same fiscal year ordering checks
        assertTrue(isMonthEarlierInSameFiscalYear(2026, 8, 2027, 2, startMonth = 7))
        assertFalse(isMonthEarlierInSameFiscalYear(2026, 6, 2026, 8, startMonth = 7))
        assertTrue(isMonthEarlierInSameFiscalYear(2026, 6, 2026, 8, startMonth = 1))
    }

    @Test
    fun monthlyReturnCasualLeaveResetsAtJulyFiscalYearBoundary() {
        // June 2026 is the end of FY 2025-2026
        val june2026 = MonthlyReturnReport(
            year = 2026,
            month = 6,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "রহিমা খাতুন",
                    personalLeaveDates = setOf("2026-06-07", "2026-06-08") // Sun, Mon
                )
            )
        )
        // July 2026 starts FY 2026-2027
        val july2026 = MonthlyReturnReport(
            year = 2026,
            month = 7,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "রহিমা খাতুন",
                    personalLeaveDates = setOf("2026-07-05") // Sun
                )
            )
        )
        // August 2026 inherits July 2026 (same FY) but NOT June 2026
        val aug2026 = MonthlyReturnReport(
            year = 2026,
            month = 8,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "রহিমা খাতুন",
                    priorCasualLeaveOffset = 2,
                    personalLeaveDates = setOf("2026-08-09") // Sun
                )
            )
        )

        val resolvedJuly = MonthlyReturnPlanner.resolve(
            report = july2026,
            sameYearEarlierMonths = listOf(june2026),
            fiscalStartMonth = 7
        )
        assertEquals(1, resolvedJuly.teacherSummaries.single().casualLeaveCurrentMonth)
        assertEquals(1, resolvedJuly.teacherSummaries.single().casualLeaveYtd)

        val resolvedAug = MonthlyReturnPlanner.resolve(
            report = aug2026,
            sameYearEarlierMonths = listOf(june2026, july2026),
            fiscalStartMonth = 7
        )
        val augSummary = resolvedAug.teacherSummaries.single()
        assertEquals(1, augSummary.casualLeaveCurrentMonth)
        // priorOffset(2) + july(1) + aug(1) = 4 (June ignored across FY boundary)
        assertEquals(4, augSummary.casualLeaveYtd)
    }

    @Test
    fun modularStudentRosterAndPerClassTermMarkChunksRoundTripLosslessly() {
        val settings = DEFAULT_SETTINGS.copy(
            school = "উদয়ন সরকারি প্রাথমিক বিদ্যালয়",
            year = "২০২৬",
            customFields = listOf(CustomFieldDef("CF_BLOOD", "রক্তের গ্রুপ")),
            customClasses = listOf(CustomClassDef(6, "ষষ্ঠ শ্রেণি", "ষষ্ঠ", 3))
        )
        val students = listOf(
            Student(
                id = "st-1",
                cls = 1,
                roll = 1,
                name = "তাসনিয়া ইসলাম",
                guardian = "রফিকুল ইসলাম",
                mobile = "01711112222",
                m = mapOf("BAN_1_WR" to 42.0, "BAN_2_WR" to 45.0, "MATH_2_CONT" to 38.0),
                x = mapOf("CF_BLOOD" to "O+", "DAYS_1" to "55", "PRES_2" to "51")
            ),
            Student(
                id = "st-6",
                cls = 6,
                roll = 3,
                name = "রাফি আহমেদ",
                m = mapOf("ENG_3_WR" to 59.0),
                x = mapOf("ABS_ENG_3_CONT" to "1")
            )
        )

        val chunks = ModularDriveSyncManager.buildStudentRosterChunks(students, settings)
        val fileNames = chunks.map { it.fileName }.toSet()

        assertTrue("students_c1.json" in fileNames)
        assertTrue("students_c6.json" in fileNames)
        assertTrue("marks_c1_t1.json" in fileNames)
        assertTrue("marks_c1_t2.json" in fileNames)
        assertFalse("marks_c1_t3.json" in fileNames)
        assertTrue("marks_c6_t3.json" in fileNames)

        val rosterPayloads = chunks.filter { it.kind == "students" }.map { it.jsonContent }
        val marksPayloads = chunks.filter { it.kind == "marks" }.map { it.jsonContent }
        val restored = ModularDriveSyncManager.reassembleStudentsFromChunks(rosterPayloads, marksPayloads)

        assertEquals(2, restored.size)
        val r1 = restored.first { it.id == "st-1" }
        assertEquals("তাসনিয়া ইসলাম", r1.name)
        assertEquals("O+", r1.x["CF_BLOOD"])
        assertEquals("55", r1.x["DAYS_1"])
        assertEquals("51", r1.x["PRES_2"])
        assertEquals(42.0, r1.m["BAN_1_WR"]!!, 0.001)
        assertEquals(45.0, r1.m["BAN_2_WR"]!!, 0.001)
        assertEquals(38.0, r1.m["MATH_2_CONT"]!!, 0.001)

        val r6 = restored.first { it.id == "st-6" }
        assertEquals(59.0, r6.m["ENG_3_WR"]!!, 0.001)
        assertEquals("1", r6.x["ABS_ENG_3_CONT"])
    }

    @Test
    fun monthlyReturnFiscalYearChunksGroupAnnualReportsAndRoundTrip() {
        val reports = listOf(
            MonthlyReturnReport(year = 2026, month = 6),
            MonthlyReturnReport(year = 2026, month = 8),
            MonthlyReturnReport(year = 2027, month = 1)
        )
        val chunks = ModularDriveSyncManager.buildMonthlyReturnFiscalYearChunks(reports, fiscalStartMonth = 7)
        assertEquals(2, chunks.size)

        val fy2526 = chunks.firstOrNull { it.fileName == "return_fy_2025-2026.json" }
        val fy2627 = chunks.firstOrNull { it.fileName == "return_fy_2026-2027.json" }
        assertNotNull(fy2526)
        assertNotNull(fy2627)

        val decoded2627 = ModularDriveSyncManager.parseMonthlyReturnFiscalYearChunk(fy2627!!.jsonContent)
        assertEquals(listOf(2026 to 8, 2027 to 1), decoded2627.map { it.year to it.month })
    }

    @Test
    fun schoolProfileAndNonDestructiveManifestMergePreserveOldDeviceData() {
        val originalSettings = DEFAULT_SETTINGS.copy(
            school = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
            schoolAddress = "রামচন্দ্রপুর, সদর",
            dpeLogo = "color",
            pdfFont = "nikosh",
            customFields = listOf(CustomFieldDef("CF_ROLE", "রোল কোড"))
        )
        val encodedProfile = ModularDriveSyncManager.buildSchoolProfileJson(originalSettings)
        val parsedProfile = ModularDriveSyncManager.parseSchoolProfileJson(encodedProfile)
        assertEquals(originalSettings.school, parsedProfile.school)
        assertEquals(originalSettings.schoolAddress, parsedProfile.schoolAddress)
        assertEquals("color", parsedProfile.dpeLogo)
        assertEquals("nikosh", parsedProfile.pdfFont)
        assertEquals(originalSettings.customFields, parsedProfile.customFields)

        val oldRemoteChunk = ModularManifestEntry(
            fileName = "return_fy_2024-2025.json",
            kind = "return_fy",
            hash = "abc123",
            updatedAtMs = 1_700_000_000_000L,
            sizeBytes = 512
        )
        val remoteManifest = ModularSyncManifest(
            schoolCode = "KGPS",
            chunks = mapOf(oldRemoteChunk.fileName to oldRemoteChunk)
        )
        val localChunks = ModularDriveSyncManager.buildStudentRosterChunks(SAMPLE_STUDENTS.take(1), originalSettings)
        val merged = ModularDriveSyncManager.mergeManifestEntriesNonDestructively(
            remoteManifest = remoteManifest,
            localPayloads = localChunks,
            schoolCode = "KGPS",
            settings = originalSettings,
            studentCount = 1,
            fiscalStartMonth = 7,
            nowMs = 1_800_000_000_000L
        )
        assertTrue("return_fy_2024-2025.json" in merged.chunks)
        assertEquals("abc123", merged.chunks["return_fy_2024-2025.json"]?.hash)
        assertTrue("students_c1.json" in merged.chunks)
    }

    @Test
    fun fullBackupFileNamingAndDefaultSchedulesMatchPolicy() {
        val sampleMs = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals(
            "ResultMaker_KGPS01_full_latest.json",
            BackupFileNaming.resolveFullBackupFileName("KGPS-01", BackupFileRetentionMode.SINGLE_LATEST, sampleMs)
        )
        assertEquals(
            "ResultMaker_KGPS01_full_${BackupFileNaming.formatDateTag(sampleMs)}.json",
            BackupFileNaming.resolveFullBackupFileName("KGPS-01", BackupFileRetentionMode.DAILY_HISTORY, sampleMs)
        )

        val status = AutoBackupStatus()
        assertTrue(status.driveSyncEnabled)
        assertEquals(DEFAULT_DRIVE_SYNC_IDLE_SEC, status.driveSyncIdleDelaySec)
        assertTrue(status.driveEnabled)
        assertEquals(BackupScheduleMode.WEEKLY, status.driveSchedule.mode)
        assertFalse(status.secondaryDriveEnabled)
        assertEquals(BackupScheduleMode.WEEKLY, status.secondaryDriveSchedule.mode)
        assertEquals(BackupFileRetentionMode.SINGLE_LATEST, status.secondaryDriveRetentionMode)
    }

    @Test
    fun syncIdleIntervalOptionsAndTopSyncBadgeStatesFormatCorrectly() {
        assertEquals(15, DEFAULT_DRIVE_SYNC_IDLE_SEC)
        assertEquals(listOf(10, 15, 30, 60), DRIVE_SYNC_IDLE_OPTIONS_SEC)
        assertEquals(10, normalizeDriveSyncIdleDelaySec(3))
        assertEquals(120, normalizeDriveSyncIdleDelaySec(999))
        assertEquals("১০ সেঃ", formatDriveSyncIdleOptionLabelBn(10))
        assertEquals("১৫ সেঃ", formatDriveSyncIdleOptionLabelBn(15))
        assertEquals("১ মিঃ", formatDriveSyncIdleOptionLabelBn(60))

        val now = 1_800_000_000_000L
        assertEquals(
            TopSyncBadgeState.SYNCING to "সিঙ্ক...",
            resolveTopSyncBadgeInfo(AutoBackupStatus(driveSyncBusy = true), now).let { it.state to it.labelBn }
        )
        assertEquals(
            TopSyncBadgeState.DISABLED to "সিঙ্ক বন্ধ",
            resolveTopSyncBadgeInfo(AutoBackupStatus(driveSyncEnabled = false), now).let { it.state to it.labelBn }
        )
        assertEquals(
            TopSyncBadgeState.ERROR to "সিঙ্ক ত্রুটি",
            resolveTopSyncBadgeInfo(AutoBackupStatus(lastDriveSyncError = "offline"), now).let { it.state to it.labelBn }
        )
        assertEquals(
            TopSyncBadgeState.PENDING to "সিঙ্ক ১৫ সেঃ",
            resolveTopSyncBadgeInfo(AutoBackupStatus(driveSyncPending = true, driveSyncIdleDelaySec = 15), now).let { it.state to it.labelBn }
        )
        assertEquals(
            TopSyncBadgeState.NOT_SYNCED to "সিঙ্ক বাকি",
            resolveTopSyncBadgeInfo(AutoBackupStatus(lastDriveSyncMs = 0L), now).let { it.state to it.labelBn }
        )
        assertEquals(
            TopSyncBadgeState.SYNCED to "সিঙ্ক: এইমাত্র",
            resolveTopSyncBadgeInfo(AutoBackupStatus(lastDriveSyncMs = now - 25_000L), now).let { it.state to it.labelBn }
        )
        assertEquals(
            TopSyncBadgeState.SYNCED to "সিঙ্ক: ৫মি আগে",
            resolveTopSyncBadgeInfo(AutoBackupStatus(lastDriveSyncMs = now - 5 * 60_000L), now).let { it.state to it.labelBn }
        )
        assertEquals(
            TopSyncBadgeState.SYNCED to "সিঙ্ক: ২ঘ আগে",
            resolveTopSyncBadgeInfo(AutoBackupStatus(lastDriveSyncMs = now - 2 * 3_600_000L), now).let { it.state to it.labelBn }
        )
    }

    @Test
    fun localDataAreaTriggersAutoSyncOnlyForEssentialData() {
        assertTrue(LocalDataArea.MONTHLY_RETURN.triggersAutoSync)
        assertTrue(LocalDataArea.SIGNATURES.triggersAutoSync)
        assertTrue(LocalDataArea.TESTIMONIAL.triggersAutoSync)
        assertTrue(LocalDataArea.ADMIT_CARD.triggersAutoSync)
        assertTrue(LocalDataArea.CUSTOM_FORMS.triggersAutoSync)

        // Student photos sync via their own dedicated Drive photo channel instead of data chunks
        assertFalse(LocalDataArea.STUDENT_PHOTOS.triggersAutoSync)
        assertFalse(LocalDataArea.TOOL_USAGE.triggersAutoSync)
        assertFalse(LocalDataArea.APP_UI_PREFS.triggersAutoSync)
        assertFalse(LocalDataArea.REPORT_PREFS.triggersAutoSync)
        assertFalse(LocalDataArea.BLANK_SHEET.triggersAutoSync)
        assertFalse(LocalDataArea.SEAT_PLAN.triggersAutoSync)
    }

    @Test
    fun modularSyncTracksCustomFormsChunkSeparatelyFromPhotos() {
        val status = AutoBackupStatus()
        assertTrue(status.photoSyncEnabled)
        assertEquals("tool_custom_forms.json", ModularDriveSyncManager.CHUNK_TOOL_CUSTOM_FORMS)
    }
}

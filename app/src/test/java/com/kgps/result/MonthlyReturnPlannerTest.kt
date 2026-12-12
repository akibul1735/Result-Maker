package com.kgps.result

import com.kgps.result.ui.screens.mergeCommaSuggestion
import com.kgps.result.ui.screens.mergeMinSuggestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlyReturnPlannerTest {

    @Test
    fun attendanceCycleBuilds11To10AcrossMonthAndYearBoundaries() {
        val octCycle = MonthlyReturnPlanner.buildAttendanceCycleDays(2026, 10)
        assertEquals(31, octCycle.size) // Oct has 31 days: 11..31 (21) + Nov 1..10 (10)
        assertEquals("2026-10-11", octCycle.first().dateIso)
        assertEquals("2026-11-10", octCycle.last().dateIso)

        val decCycle = MonthlyReturnPlanner.buildAttendanceCycleDays(2026, 12)
        assertEquals(31, decCycle.size)
        assertEquals("2026-12-11", decCycle.first().dateIso)
        assertEquals("2027-01-10", decCycle.last().dateIso)

        val febLeapCycle = MonthlyReturnPlanner.buildAttendanceCycleDays(2024, 2)
        assertEquals(29, febLeapCycle.size) // 11..29 (19) + Mar 1..10 (10)
        assertEquals("2024-02-29", febLeapCycle[18].dateIso)
        assertEquals("2024-03-01", febLeapCycle[19].dateIso)
    }

    @Test
    fun workingDaysAndWeeklyHolidaysComputeAccurately() {
        // October 2026: 31 days. Fridays: 2,9,16,23,30 (5); Saturdays: 3,10,17,24,31 (5) => 10 weekly holidays
        val report = MonthlyReturnReport(
            year = 2026,
            month = 10,
            govtHolidays = listOf(
                MonthlyReturnGovtHoliday("2026-10-18", "দুর্গাপূজা"),
                MonthlyReturnGovtHoliday("2026-10-19", "দুর্গাপূজা"),
                MonthlyReturnGovtHoliday("2026-10-23", "শুক্রবারে ছুটির দিন") // overlaps Friday
            )
        )
        val resolved = MonthlyReturnPlanner.resolve(report)
        assertEquals(31, resolved.workingDayStats.totalDaysInMonth)
        assertEquals(10, resolved.workingDayStats.weeklyHolidayDays)
        assertEquals(2, resolved.workingDayStats.govtHolidayOnWorkingDays)
        assertEquals(19, resolved.workingDayStats.autoWorkingDays)
        assertEquals(19, resolved.workingDayStats.effectiveWorkingDays)
        assertEquals(19, resolved.workingDayStats.effectiveTeachingDays)
    }

    @Test
    fun casualLeaveCalculatesCurrentMonth1To31AndAccumulatesYtd() {
        val earlierSept = MonthlyReturnReport(
            year = 2026,
            month = 9,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "শাহনাজ পারভীন",
                    personalLeaveDates = setOf("2026-09-07", "2026-09-08") // Mon & Tue
                )
            )
        )
        val octReport = MonthlyReturnReport(
            year = 2026,
            month = 10,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "শাহনাজ পারভীন",
                    priorCasualLeaveOffset = 3,
                    personalLeaveDates = setOf(
                        "2026-10-04", // Sun (working)
                        "2026-10-02", // Fri (weekly holiday - shouldn't count as CL!)
                        "2026-11-03"  // Nov 3 (belongs to Nov 1..31, NOT Oct 1..31 CL!)
                    )
                )
            )
        )
        val resolved = MonthlyReturnPlanner.resolve(octReport, listOf(earlierSept))
        val summary = resolved.teacherSummaries.first()
        assertEquals(1, summary.casualLeaveCurrentMonth)
        // 3 (prior offset) + 2 (Sept) + 1 (Oct) = 6
        assertEquals(6, summary.casualLeaveYtd)

        // Check Page 2 11..10 attendance grid: Nov 3 personal leave should leave Nov 3 blank
        val nov3Cell = resolved.teacherGrid["t1"]?.get("2026-11-03")
        assertEquals(AttendanceDayStatus.PERSONAL_LEAVE, nov3Cell?.status)
        assertEquals("", nov3Cell?.inTime)

        val oct12Cell = resolved.teacherGrid["t1"]?.get("2026-10-12")
        assertEquals(AttendanceDayStatus.PRESENT, oct12Cell?.status)
        assertEquals("০৯", oct12Cell?.inTime)
        assertEquals("০৪", oct12Cell?.outTime)
    }

    @Test
    fun studentAttendanceAutoCalculatesAveragesAndPercentages() {
        val rows = defaultStudentRows().map { row ->
            when (row.classId) {
                "1" -> row.copy(
                    boys = 20,
                    girls = 20,
                    monthlyPresentBoysSum = 320, // 320 / 20 = 16 -> 80%
                    monthlyPresentGirlsSum = 360 // 360 / 20 = 18 -> 90%
                )
                else -> row
            }
        }
        val report = MonthlyReturnReport(
            year = 2026,
            month = 10,
            manualWorkingDays = 20,
            manualTeachingDays = 20,
            studentRows = rows
        )
        val resolved = MonthlyReturnPlanner.resolve(report)
        val class1 = resolved.studentStats.first { it.row.classId == "1" }
        assertEquals(40, class1.totalStudents)
        assertEquals(16, class1.avgBoys)
        assertEquals(18, class1.avgGirls)
        assertEquals(34, class1.avgTotal)
        assertEquals(80, class1.rateBoysPct)
        assertEquals(90, class1.rateGirlsPct)
        assertEquals(85, class1.rateTotalPct)

        assertEquals(40, resolved.studentGrandTotal.total)
        assertEquals(34, resolved.studentGrandTotal.avgTotal)
        assertEquals(85, resolved.studentGrandTotal.rateTotalPct)
    }

    @Test
    fun teacherSlotPaddingRespectsDefault7AndTrimSetting() {
        val threeTeachers = (1..3).map {
            MonthlyReturnTeacher(id = "t$it", nameAndMobile = "শিক্ষক $it")
        }
        val padded = MonthlyReturnPlanner.resolve(
            MonthlyReturnReport(2026, 10, teachers = threeTeachers)
        )
        assertEquals(7, padded.displayTeacherSlots)

        val trimmed = MonthlyReturnPlanner.resolve(
            MonthlyReturnReport(
                2026,
                10,
                teachers = threeTeachers,
                meta = MonthlyReturnSchoolMeta(trimEmptyTeacherSlots = true)
            )
        )
        assertEquals(3, trimmed.displayTeacherSlots)
    }

    @Test
    fun jsonEncodeDecodeRoundTripPreservesAllFields() {
        val original = MonthlyReturnReport(
            year = 2026,
            month = 10,
            manualWorkingDays = 15,
            manualTeachingDays = 15,
            govtHolidays = listOf(MonthlyReturnGovtHoliday("2026-10-20", "পূজা")),
            meta = MonthlyReturnSchoolMeta(
                schoolName = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                schoolNumber = "৩৮",
                trimEmptyTeacherSlots = true
            ),
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t-1",
                    nameAndMobile = "শাহনাজ পারভীন\n০১৭১৮২৯০৮৭৮",
                    designation = "প্র. শি.",
                    personalLeaveDates = setOf("2026-10-05")
                )
            )
        )
        val json = MonthlyReturnLocalStore.encodeReportJson(original).toString()
        val decoded = MonthlyReturnLocalStore.decodeReportJson(json)
        assertEquals(original.year, decoded.year)
        assertEquals(original.month, decoded.month)
        assertEquals(original.manualWorkingDays, decoded.manualWorkingDays)
        assertEquals(original.govtHolidays, decoded.govtHolidays)
        assertEquals(original.meta.schoolName, decoded.meta.schoolName)
        assertTrue(decoded.meta.trimEmptyTeacherSlots)
        assertEquals(original.teachers, decoded.teachers)
    }

    @Test
    fun readOnlyAppImporterPopulatesReturnWithoutMutatingSource() {
        val settings = DEFAULT_SETTINGS.copy(school = "টেস্ট সরকারি প্রাথমিক বিদ্যালয়")
        val st1 = SAMPLE_STUDENTS.first().copy(
            cls = 1,
            religion = "হিন্দু",
            x = mapOf("GENDER" to "ছাত্রী")
        )
        val st2 = SAMPLE_STUDENTS.first().copy(
            id = "s2",
            cls = 1,
            religion = "ইসলাম",
            x = mapOf("GENDER" to "ছাত্র")
        )
        val base = MonthlyReturnReport(2026, 10)
        val imported = MonthlyReturnPlanner.importFromAppReadOnly(
            current = base,
            settings = settings,
            students = listOf(st1, st2),
            options = MonthlyReturnImportOptions()
        )
        assertEquals("টেস্ট সরকারি প্রাথমিক বিদ্যালয়", imported.meta.schoolName)
        assertEquals(5, imported.teachers.size)
        val cls1 = imported.studentRows.first { it.classId == "1" }
        assertEquals(1, cls1.boys)
        assertEquals(1, cls1.girls)
        assertEquals(1, cls1.hinduGirls)
        assertFalse(base.meta.schoolName == imported.meta.schoolName)
    }

    @Test
    fun defaultReturnFontIsSutonnyMjArimoAndUpgradesLegacySchemas() {
        val defaultMeta = MonthlyReturnSchoolMeta()
        assertEquals("sutonny_mj", defaultMeta.bnFontId)
        assertEquals("arimo", defaultMeta.enFontId)

        // Legacy schemaVersion 1 with old template default upgrades to sutonny_mj + arimo
        val legacyV1 = """
            {"schemaVersion":1,"year":2026,"month":12,"meta":{"bnFontId":"noto_serif","enFontId":"times_new_roman"}}
        """.trimIndent()
        val upgradedV1 = MonthlyReturnLocalStore.decodeReportJson(legacyV1)
        assertEquals("sutonny_mj", upgradedV1.meta.bnFontId)
        assertEquals("arimo", upgradedV1.meta.enFontId)

        // Legacy schemaVersion 2 with nikosh and small font sizes upgrades to sutonny_mj + tuned v4 defaults
        val legacyV2 = """
            {"schemaVersion":2,"year":2026,"month":12,"meta":{"bnFontId":"nikosh","enFontId":"arimo","fontSizes":{"topHeaderTitlePt":10.6,"schoolInfoTable":{"h":6.6,"b":6.0}}}}
        """.trimIndent()
        val upgradedV2 = MonthlyReturnLocalStore.decodeReportJson(legacyV2)
        assertEquals("sutonny_mj", upgradedV2.meta.bnFontId)
        assertEquals(MonthlyReturnFontSizeSettings().topHeaderTitlePt, upgradedV2.meta.fontSizes.topHeaderTitlePt, 0.01f)
        assertEquals(MonthlyReturnFontSizeSettings().schoolInfoTable.bodyPt, upgradedV2.meta.fontSizes.schoolInfoTable.bodyPt, 0.01f)

        // Legacy schemaVersion 3 upgrades small v3 font sizes to larger v4 defaults while keeping user font family
        val legacyV3 = """
            {"schemaVersion":3,"year":2026,"month":11,"meta":{"bnFontId":"kalpurush","enFontId":"arimo","fontSizes":{"topHeaderTitlePt":11.4,"teacherTable":{"h":6.2,"b":6.4}}}}
        """.trimIndent()
        val upgradedV3 = MonthlyReturnLocalStore.decodeReportJson(legacyV3)
        assertEquals("kalpurush", upgradedV3.meta.bnFontId)
        assertEquals(MonthlyReturnFontSizeSettings().topHeaderTitlePt, upgradedV3.meta.fontSizes.topHeaderTitlePt, 0.01f)
        assertEquals(MonthlyReturnFontSizeSettings().teacherTable.headerPt, upgradedV3.meta.fontSizes.teacherTable.headerPt, 0.01f)

        // User-selected fonts in schemaVersion 4 stay preserved
        val customV4 = MonthlyReturnReport(
            year = 2026,
            month = 12,
            meta = MonthlyReturnSchoolMeta(bnFontId = "noto_serif", enFontId = "times_new_roman")
        )
        val decodedV4 = MonthlyReturnLocalStore.decodeReportJson(
            MonthlyReturnLocalStore.encodeReportJson(customV4).toString()
        )
        assertEquals("noto_serif", decodedV4.meta.bnFontId)
        assertEquals("times_new_roman", decodedV4.meta.enFontId)

        // Unmodified v4/v5 default presets migrate onto Base-aligned v6 defaults
        val unmodifiedV4 = """
            {"schemaVersion":4,"year":2026,"month":11,"meta":{"bnFontId":"sutonny_mj","enFontId":"arimo","fontSizes":{"topHeaderTitlePt":13.6,"topSchoolNamePt":17.2,"addressStripPt":9.8,"teacherTable":{"h":8.2,"b":8.4}}}}
        """.trimIndent()
        val migratedV4 = MonthlyReturnLocalStore.decodeReportJson(unmodifiedV4)
        assertEquals(MonthlyReturnFontSizeSettings().topHeaderTitlePt, migratedV4.meta.fontSizes.topHeaderTitlePt, 0.01f)
        assertEquals(MonthlyReturnFontSizeSettings().topSchoolNamePt, migratedV4.meta.fontSizes.topSchoolNamePt, 0.01f)

        val unmodifiedV5 = """
            {"schemaVersion":5,"year":2026,"month":11,"meta":{"bnFontId":"sutonny_mj","enFontId":"arimo","fontSizes":{"topHeaderTitlePt":9.2,"topSchoolNamePt":10.6,"addressStripPt":7.4,"teacherTable":{"h":7.1,"b":7.2},"footerAndAttestationPt":7.3}}}
        """.trimIndent()
        val migratedV5 = MonthlyReturnLocalStore.decodeReportJson(unmodifiedV5)
        assertEquals(MonthlyReturnFontSizeSettings().topSchoolNamePt, migratedV5.meta.fontSizes.topSchoolNamePt, 0.01f)
        assertEquals(MonthlyReturnFontSizeSettings().teacherTable.headerPt, migratedV5.meta.fontSizes.teacherTable.headerPt, 0.01f)
        assertEquals(MonthlyReturnFontSizeSettings().footerAndAttestationPt, migratedV5.meta.fontSizes.footerAndAttestationPt, 0.01f)
    }

    @Test
    fun perTableFontSizesRoundTripPreservesHeaderAndBodySizes() {
        val customSizes = MonthlyReturnFontSizeSettings(
            topHeaderTitlePt = 11.4f,
            teacherTable = ReturnTableFontConfig(headerPt = 7.0f, bodyPt = 6.8f),
            attendanceTable = ReturnTableFontConfig(headerPt = 7.2f, bodyPt = 6.6f),
            baselineTable = ReturnTableFontConfig(headerPt = 6.4f, bodyPt = 6.8f),
            footerAndAttestationPt = 7.4f
        )
        val report = MonthlyReturnReport(
            year = 2026,
            month = 10,
            meta = MonthlyReturnSchoolMeta(fontSizes = customSizes)
        )
        val decoded = MonthlyReturnLocalStore.decodeReportJson(
            MonthlyReturnLocalStore.encodeReportJson(report).toString()
        )
        assertEquals(11.4f, decoded.meta.fontSizes.topHeaderTitlePt, 0.01f)
        assertEquals(7.0f, decoded.meta.fontSizes.teacherTable.headerPt, 0.01f)
        assertEquals(6.8f, decoded.meta.fontSizes.teacherTable.bodyPt, 0.01f)
        assertEquals(7.2f, decoded.meta.fontSizes.attendanceTable.headerPt, 0.01f)
        assertEquals(6.6f, decoded.meta.fontSizes.attendanceTable.bodyPt, 0.01f)
        assertEquals(6.4f, decoded.meta.fontSizes.baselineTable.headerPt, 0.01f)
        assertEquals(6.8f, decoded.meta.fontSizes.baselineTable.bodyPt, 0.01f)
        assertEquals(7.4f, decoded.meta.fontSizes.footerAndAttestationPt, 0.01f)
    }

    @Test
    fun samplePrefilledMonthlyReturnMatchesReferenceValuesAndRoundTrips() {
        val sample = samplePrefilledMonthlyReturn(2026, 10)
        val resolved = MonthlyReturnPlanner.resolve(sample)

        assertEquals("৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়", sample.meta.schoolName)
        assertEquals("৩৮", sample.meta.schoolNumber)
        assertEquals(7, sample.teachers.size)
        assertEquals(7, resolved.displayTeacherSlots)

        // Teacher 3: priorCasualLeaveOffset = 9 + 3 working days in Oct 1..10 => 3 current, 12 YTD
        val marufaSummary = resolved.teacherSummaries[2]
        assertEquals(3, marufaSummary.casualLeaveCurrentMonth)
        assertEquals(12, marufaSummary.casualLeaveYtd)

        // Student totals: 80 boys, 81 girls = 161 total; avg 66 + 71 = 137
        assertEquals(80, resolved.studentGrandTotal.boys)
        assertEquals(81, resolved.studentGrandTotal.girls)
        assertEquals(161, resolved.studentGrandTotal.total)
        assertEquals(66, resolved.studentGrandTotal.avgBoys)
        assertEquals(71, resolved.studentGrandTotal.avgGirls)
        assertEquals(137, resolved.studentGrandTotal.avgTotal)

        // Survey total = 294
        val surveyTotal = sample.surveyRows.sumOf { it.surveyedBoys + it.surveyedGirls }
        assertEquals(294, surveyTotal)

        // 39 facility items, tubewell defaults matching base sheet, and reading / last exam / baseline counts
        assertEquals(0, sample.meta.tubewellDeepSafe)
        assertEquals(2, sample.meta.tubewellSubmersible)
        assertEquals(39, sample.meta.schoolInfoItems.size)
        assertEquals(135, sample.readingRows.sumOf { it.studentCount })
        assertEquals(151, sample.lastExamRows.sumOf { it.admittedTotal })
        assertEquals(115, sample.lastExamRows.sumOf { it.passedTotal })
        assertEquals(80, sample.baselineRows.sumOf { it.admittedCount })

        val roundTripped = MonthlyReturnLocalStore.decodeReportJson(
            MonthlyReturnLocalStore.encodeReportJson(sample).toString()
        )
        assertEquals(sample.meta.schoolName, roundTripped.meta.schoolName)
        assertEquals(sample.teachers.size, roundTripped.teachers.size)
        assertEquals(sample.studentRows, roundTripped.studentRows)
        assertEquals(sample.surveyRows, roundTripped.surveyRows)
    }

    @Test
    fun blankMonthlyReturnReportClearsUserFieldsAndTeachers() {
        val blank = blankMonthlyReturnReport(2026, 10)
        assertEquals("", blank.meta.schoolName)
        assertEquals("", blank.meta.upazila)
        assertEquals("", blank.meta.district)
        assertEquals(0, blank.meta.sanctionedTeacherPosts)
        assertTrue(blank.teachers.isEmpty())
        assertTrue(blank.meta.schoolInfoItems.all { it.value.isEmpty() })
        assertEquals(0, blank.studentRows.sumOf { it.boys + it.girls })
    }

    @Test
    fun suggestionHelpersProvideAtLeastThreeUniqueChoicesAndAppendCommasSafely() {
        val merged = mergeMinSuggestions(
            primary = listOf("সহ. শি.", " সহ. শি. "),
            fallbacks = listOf("সহ. শি.", "প্র. শি.", "চ. দা. প্র. শি.")
        )
        assertEquals(listOf("সহ. শি.", "প্র. শি.", "চ. দা. প্র. শি."), merged)

        assertEquals("ICT", mergeCommaSuggestion("", "ICT"))
        assertEquals("ICT, গণিত", mergeCommaSuggestion("ICT", "গণিত"))
        assertEquals("ICT, গণিত", mergeCommaSuggestion("ICT, গণিত", "ICT"))
    }

    @Test
    fun stubDraftWithOnlySchoolNameStillCountsAsSubstantivelyEmptyForSamplePrefill() {
        val stubWithSchoolNameOnly = blankMonthlyReturnReport(2026, 11).copy(
            meta = MonthlyReturnSchoolMeta(
                schoolName = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                schoolNumber = "৩৮",
                distanceFromUpazila = "৪"
            )
        )
        assertTrue(MonthlyReturnLocalStore.isSubstantivelyEmptyDraft(stubWithSchoolNameOnly))

        val withTeachers = stubWithSchoolNameOnly.copy(
            teachers = listOf(MonthlyReturnTeacher(id = "t1", nameAndMobile = "শাহনাজ পারভীন"))
        )
        assertFalse(MonthlyReturnLocalStore.isSubstantivelyEmptyDraft(withTeachers))

        val withStudents = stubWithSchoolNameOnly.copy(
            studentRows = defaultStudentRows().mapIndexed { idx, row ->
                if (idx == 1) row.copy(boys = 10, girls = 10) else row
            }
        )
        assertFalse(MonthlyReturnLocalStore.isSubstantivelyEmptyDraft(withStudents))
    }

    @Test
    fun casualLeaveCountsPage1AndPage2CyclesIndependently() {
        val octReport = MonthlyReturnReport(
            year = 2026,
            month = 10,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "শাহনাজ পারভীন",
                    priorCasualLeaveOffset = 2,
                    personalLeaveDates = setOf(
                        "2026-10-04", // Sun: Oct 1..10 -> Page 1 ONLY
                        "2026-10-14", // Wed: Oct 11..31 -> Page 1 AND Page 2
                        "2026-11-03"  // Tue: Nov 1..10 -> Page 2 ONLY
                    )
                )
            )
        )
        val resolved = MonthlyReturnPlanner.resolve(octReport)
        val summary = resolved.teacherSummaries.first()
        assertEquals(2, summary.casualLeaveCurrentMonth) // Oct 4 + Oct 14
        assertEquals(4, summary.casualLeaveYtd) // 2 + 2
        assertEquals(2, summary.casualLeaveAttendanceCycleCount) // Oct 14 + Nov 3
    }

    @Test
    fun createMonthFromExistingCarriesOverNext1To10LeavesAndHolidaysOnly() {
        val octReport = MonthlyReturnReport(
            year = 2026,
            month = 10,
            govtHolidays = listOf(
                MonthlyReturnGovtHoliday("2026-10-18", "অক্টোবরের ছুটি"),
                MonthlyReturnGovtHoliday("2026-11-05", "নভেম্বরের ছুটি")
            ),
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "শাহনাজ পারভীন",
                    personalLeaveDates = setOf("2026-10-14", "2026-11-03"),
                    attendanceOverrides = mapOf(
                        "2026-10-19" to MonthlyReturnTeacherDayOverride(status = AttendanceDayStatus.OTHER_LEAVE),
                        "2026-11-04" to MonthlyReturnTeacherDayOverride(status = AttendanceDayStatus.OTHER_LEAVE)
                    )
                )
            )
        )

        val novReport = MonthlyReturnLocalStore.createMonthFromExisting(
            targetYear = 2026,
            targetMonth = 11,
            source = octReport
        )

        assertEquals(listOf("2026-11-05"), novReport.govtHolidays.map { it.dateIso })
        assertEquals(setOf("2026-11-03"), novReport.teachers.first().personalLeaveDates)
        assertEquals(
            setOf("2026-11-04"),
            novReport.teachers.first().attendanceOverrides.keys
        )
    }

    @Test
    fun propagateAdjacentMonthPersonalLeavesSyncsDeltasBidirectionally() {
        val octBefore = MonthlyReturnReport(
            year = 2026,
            month = 10,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "শাহনাজ পারভীন",
                    personalLeaveDates = setOf("2026-10-14", "2026-11-02")
                )
            )
        )
        // User removes 2026-11-02 and adds 2026-11-03 in Oct's CL calendar
        val octAfter = octBefore.copy(
            teachers = listOf(
                octBefore.teachers.first().copy(
                    personalLeaveDates = setOf("2026-10-14", "2026-11-03")
                )
            )
        )
        val novExisting = MonthlyReturnReport(
            year = 2026,
            month = 11,
            teachers = listOf(
                MonthlyReturnTeacher(
                    id = "t1",
                    nameAndMobile = "শাহনাজ পারভীন",
                    personalLeaveDates = setOf("2026-11-02", "2026-11-18")
                )
            )
        )

        val novSynced = MonthlyReturnLocalStore.propagateAdjacentMonthPersonalLeaves(
            previousReportState = octBefore,
            updatedReportState = octAfter,
            adjacentReport = novExisting
        )!!
        assertEquals(setOf("2026-11-03", "2026-11-18"), novSynced.teachers.first().personalLeaveDates)

        // Reverse direction: user edits 2026-11-04 in Nov -> syncs back into Oct's Page 2
        val novAfter = novSynced.copy(
            teachers = listOf(
                novSynced.teachers.first().copy(
                    personalLeaveDates = setOf("2026-11-03", "2026-11-04", "2026-11-18")
                )
            )
        )
        val octSynced = MonthlyReturnLocalStore.propagateAdjacentMonthPersonalLeaves(
            previousReportState = novSynced,
            updatedReportState = novAfter,
            adjacentReport = octAfter
        )!!
        assertEquals(
            setOf("2026-10-14", "2026-11-03", "2026-11-04"),
            octSynced.teachers.first().personalLeaveDates
        )

        // No leave change in overlap returns null
        assertEquals(
            null,
            MonthlyReturnLocalStore.propagateAdjacentMonthPersonalLeaves(octAfter, octAfter, novSynced)
        )
    }

    @Test
    fun restoreShahnazIntoReportIfMissingAddsCompleteProfileWithFreshTimestamp() {
        val sample = samplePrefilledMonthlyReturn(2026, 5)
        val withoutShahnaz = sample.copy(
            teachers = sample.teachers.drop(1),
            updatedAtMs = 1000L
        )
        val restored = MonthlyReturnLocalStore.restoreShahnazIntoReportIfMissing(withoutShahnaz, nowMs = 999999L)!!
        assertEquals(999999L, restored.updatedAtMs)
        assertEquals(sample.teachers.size, restored.teachers.size)
        assertTrue(restored.teachers.first().nameAndMobile.startsWith("শাহনাজ পারভীন"))
        assertEquals("প্র. শি.", restored.teachers.first().designation)

        // Already present returns null (no duplicate)
        assertEquals(null, MonthlyReturnLocalStore.restoreShahnazIntoReportIfMissing(restored, nowMs = 1000000L))

        // Completely blank unrelated draft returns null
        val blankOther = blankMonthlyReturnReport(2026, 5)
        assertEquals(null, MonthlyReturnLocalStore.restoreShahnazIntoReportIfMissing(blankOther, nowMs = 1000000L))
    }

    @Test
    fun fontSizeStepperFollowsDecimalZeroTwoFiveSevenTenCycle() {
        var pt = 1.0f
        val expectedUp = listOf(1.2f, 1.5f, 1.7f, 2.0f, 2.2f, 2.5f, 2.7f, 3.0f)
        for (target in expectedUp) {
            pt = com.kgps.result.ui.screens.stepMonthlyReturnFontSize(pt, +1, minPt = 1.0f, maxPt = 10.0f)
            assertEquals(target, pt, 0.001f)
        }

        val expectedDown = listOf(2.7f, 2.5f, 2.2f, 2.0f, 1.7f, 1.5f, 1.2f, 1.0f)
        for (target in expectedDown) {
            pt = com.kgps.result.ui.screens.stepMonthlyReturnFontSize(pt, -1, minPt = 1.0f, maxPt = 10.0f)
            assertEquals(target, pt, 0.001f)
        }

        // Arbitrary existing decimal (e.g. 8.9f) snaps cleanly to next/previous valid step
        assertEquals(9.0f, com.kgps.result.ui.screens.stepMonthlyReturnFontSize(8.9f, +1, minPt = 4.5f, maxPt = 16.0f), 0.001f)
        assertEquals(8.7f, com.kgps.result.ui.screens.stepMonthlyReturnFontSize(8.9f, -1, minPt = 4.5f, maxPt = 16.0f), 0.001f)
        // Clamps cleanly at bounds
        assertEquals(1.0f, com.kgps.result.ui.screens.stepMonthlyReturnFontSize(1.0f, -1, minPt = 1.0f, maxPt = 5.0f), 0.001f)
        assertEquals(5.0f, com.kgps.result.ui.screens.stepMonthlyReturnFontSize(5.0f, +1, minPt = 1.0f, maxPt = 5.0f), 0.001f)
    }

    @Test
    fun studentCountAndAttendanceGroupsAreSeparatedWithDistinctSummaries() {
        val sample = samplePrefilledMonthlyReturn(2026, 10)
        val resolved = MonthlyReturnPlanner.resolve(sample)

        val countSummary = com.kgps.result.ui.screens.MonthlyReturnGroupId.STUDENTS_COUNT.liveSummaryBn(resolved)
        val attendanceSummary = com.kgps.result.ui.screens.MonthlyReturnGroupId.STUDENTS_ATTENDANCE.liveSummaryBn(resolved)

        assertTrue(countSummary.contains("মোট"))
        assertTrue(countSummary.contains("ছাত্র"))
        assertTrue(countSummary.contains("ছাত্রী"))
        assertFalse(countSummary.contains("গড় উপস্থিতি"))

        assertTrue(attendanceSummary.contains("গড় উপস্থিতি"))
        assertTrue(attendanceSummary.contains("%"))
    }

    @Test
    fun hiddenPdfGroupIdsRoundTripPreservesSavedValuesAndMaskMetadata() {
        val sample = samplePrefilledMonthlyReturn(2026, 10)
        val maskedMeta = sample.meta
            .withPdfGroupHidden("BASELINE_SURVEY", true)
            .withPdfGroupHidden("STUDENTS_COUNT", true)
        assertTrue(maskedMeta.isPdfGroupHidden("BASELINE_SURVEY"))
        assertTrue(maskedMeta.isPdfGroupHidden("STUDENTS_COUNT"))
        assertFalse(maskedMeta.isPdfGroupHidden("THIS_MONTH"))

        val updated = sample.copy(meta = maskedMeta)
        val encoded = MonthlyReturnLocalStore.encodeReportJson(updated)
        val decoded = MonthlyReturnLocalStore.decodeReportJson(encoded.toString())

        assertEquals(setOf("BASELINE_SURVEY", "STUDENTS_COUNT"), decoded.meta.hiddenPdfGroupIds)
        // Saved baseline survey counts stay intact even when masked for preview/PDF
        assertEquals(sample.baselineRows, decoded.baselineRows)
        assertEquals(sample.studentRows, decoded.studentRows)

        val unmasked = decoded.meta.withPdfGroupHidden("STUDENTS_COUNT", false)
        assertEquals(setOf("BASELINE_SURVEY"), unmasked.hiddenPdfGroupIds)

        val nextMonth = MonthlyReturnLocalStore.createMonthFromExisting(
            targetYear = 2026,
            targetMonth = 11,
            source = decoded,
            keepMonthlyCounts = true
        )
        assertEquals(setOf("BASELINE_SURVEY", "STUDENTS_COUNT"), nextMonth.meta.hiddenPdfGroupIds)

        com.kgps.result.ui.screens.MonthlyReturnGroupId.entries.forEach { group ->
            assertTrue(group.pdfMaskShortLabelBn().isNotBlank())
            assertTrue(group.pdfMaskDescriptionBn().isNotBlank())
        }
    }

    @Test
    fun granularPdfSubPartsAndEnglishPreservationRoundTripAndFormatCorrectly() {
        val sample = samplePrefilledMonthlyReturn(2026, 10)
        val meta = sample.meta
            .withPdfSubHidden("BASELINE_SURVEY:col_good", true)
            .withPdfSubHidden("BASELINE_SURVEY:row_class_5", true)
            .withPdfSubHidden("SCHOOL_FACILITIES:item_classroom_count", true)
            .withEnglishPreserved("SCHOOL_PROFILE:codes_box", true)
            .withEnglishPreserved("THIS_MONTH:month", true)
            .withEnglishPreserved("TEACHERS_INFO", true)

        assertFalse(meta.isPdfGroupHidden("BASELINE_SURVEY"))
        assertEquals(2, meta.hiddenSubCountForGroup("BASELINE_SURVEY"))
        assertEquals(1, meta.hiddenSubCountForGroup("SCHOOL_FACILITIES"))
        assertTrue(meta.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_good"))
        assertFalse(meta.isPdfPartHidden("BASELINE_SURVEY", "BASELINE_SURVEY:col_average"))

        // Whole-group mask combines cleanly with sub-part checks
        val wholeMasked = meta.withPdfGroupHidden("DROPOUT_INFO", true)
        assertTrue(wholeMasked.isPdfPartHidden("DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate"))

        // Clearing sub-parts for one group preserves other groups and whole-group flags
        val clearedBaselineSubs = wholeMasked.clearPdfSubHiddenForGroup("BASELINE_SURVEY")
        assertEquals(0, clearedBaselineSubs.hiddenSubCountForGroup("BASELINE_SURVEY"))
        assertEquals(1, clearedBaselineSubs.hiddenSubCountForGroup("SCHOOL_FACILITIES"))
        assertTrue(clearedBaselineSubs.isPdfGroupHidden("DROPOUT_INFO"))

        // JSON round-trip and month-to-month copy keep sub-parts and English preservation
        val encoded = MonthlyReturnLocalStore.encodeReportJson(sample.copy(meta = meta)).toString()
        val decoded = MonthlyReturnLocalStore.decodeReportJson(encoded)
        assertEquals(meta.hiddenPdfSubIds, decoded.meta.hiddenPdfSubIds)
        assertEquals(meta.englishDigitFieldIds, decoded.meta.englishDigitFieldIds)

        val nextMonth = MonthlyReturnLocalStore.createMonthFromExisting(
            targetYear = 2026,
            targetMonth = 11,
            source = decoded
        )
        assertEquals(meta.hiddenPdfSubIds, nextMonth.meta.hiddenPdfSubIds)
        assertEquals(meta.englishDigitFieldIds, nextMonth.meta.englishDigitFieldIds)

        // Formatting helpers: English preserved vs default Bengali digit conversion, including multi-line text
        assertEquals("2025/2026\nA+", meta.formatTextForPdf("2025/2026\nA+", "SCHOOL_PROFILE:codes_box"))
        assertEquals("২০২৫/২০২৬\nA+", meta.formatTextForPdf("2025/2026\nA+", "SCHOOL_PROFILE:bank_box"))
        assertEquals("05", meta.formatIntForPdf(5, dashIfZero = true, pad2 = true, "TEACHERS_INFO:col_pay"))
        assertEquals("০৫", meta.formatIntForPdf(5, dashIfZero = true, pad2 = true, "STUDENTS_COUNT:boys"))
        assertEquals("অক্টোবর/ 2026", meta.formatMonthTitleForPdf(2026, 10))
        assertEquals("অক্টোবর/ ২০২৬", MonthlyReturnSchoolMeta().formatMonthTitleForPdf(2026, 10))
    }

    @Test
    fun returnPdfSubPartsCatalogCoversAll16GroupsWithExpectedParts() {
        val sample = samplePrefilledMonthlyReturn(2026, 10)
        com.kgps.result.ui.screens.MonthlyReturnGroupId.entries.forEach { group ->
            val parts = returnPdfSubPartsFor(group.name, sample)
            assertTrue("Expected sub-parts for ${group.name}", parts.isNotEmpty())
        }

        val baselineIds = returnPdfSubPartsFor("BASELINE_SURVEY", sample).map { it.id }
        assertTrue("BASELINE_SURVEY:col_good" in baselineIds)
        assertTrue("BASELINE_SURVEY:row_class_3" in baselineIds)
        assertTrue("BASELINE_SURVEY:sub_en" in baselineIds)

        val facilityParts = returnPdfSubPartsFor("SCHOOL_FACILITIES", sample)
        // 3 section ranges + 39 schoolInfoItems = 42
        assertEquals(42, facilityParts.size)
        assertTrue(facilityParts.any { it.id == "SCHOOL_FACILITIES:part_infra" && it.kind == ReturnPdfPartKind.SECTION })
        assertTrue(facilityParts.any { it.id.startsWith("SCHOOL_FACILITIES:item_") && it.kind == ReturnPdfPartKind.ROW })

        val teacherParts = returnPdfSubPartsFor("TEACHERS_INFO", sample)
        assertTrue(teacherParts.any { it.id == "TEACHERS_INFO:col_bank" && it.kind == ReturnPdfPartKind.COLUMN })
        assertTrue(teacherParts.any { it.id == "TEACHERS_INFO:row_0" && it.kind == ReturnPdfPartKind.ROW })
    }

    @Test
    fun banglaDateFormattingAndParsingSupportsKhriFormat() {
        assertEquals("০৯/১২/২০২৬ খ্রি.", formatBanglaDateKhri(2026, 12, 9))
        assertEquals("২৫/০৭/১৯৮১ খ্রি.", formatBanglaDateKhri(1981, 7, 25))

        assertEquals(Triple(2026, 12, 9), parseDateTripleOrNull("০৯/১২/২০২৬ খ্রি."))
        assertEquals(Triple(1981, 7, 25), parseDateTripleOrNull("25/07/1981"))
        assertEquals(Triple(2024, 9, 24), parseDateTripleOrNull("24-09-2024"))
        assertEquals(null, parseDateTripleOrNull("invalid"))
    }

    @Test
    fun columnWidthScalingPreservesTotalWidthAndSupportsGroupedColumns() {
        val defaultMeta = MonthlyReturnSchoolMeta()
        val base = floatArrayOf(30f, 50f, 50f, 40f)
        val keys = listOf(
            ReturnColWidthKeys.STUDENT_COL_CLASS,
            ReturnColWidthKeys.STUDENT_GRP_TOTAL,
            ReturnColWidthKeys.STUDENT_GRP_TOTAL,
            ReturnColWidthKeys.STUDENT_COL_HINDU
        )

        // Default (no overrides) returns exact same reference/values untouched
        val unchanged = defaultMeta.resolveScaledWidths(base, 170f, keys)
        assertEquals(base[0], unchanged[0], 0.0001f)
        assertEquals(base[1], unchanged[1], 0.0001f)
        assertEquals(base[2], unchanged[2], 0.0001f)
        assertEquals(base[3], unchanged[3], 0.0001f)

        // Scaling a grouped key widens both grouped columns proportionally while fitting targetTotalW
        val scaledMeta = defaultMeta.withColScale(ReturnColWidthKeys.STUDENT_GRP_TOTAL, 1.5f)
        val scaled = scaledMeta.resolveScaledWidths(base, 170f, keys)
        assertEquals(170f, scaled.sum(), 0.01f)
        assertEquals(scaled[1], scaled[2], 0.01f)
        assertTrue(scaled[1] > base[1])
        assertTrue(scaled[0] < base[0])

        // Scale clamps within 50%..200% and 1.0 removes entry cleanly
        val clamped = defaultMeta.withColScale(ReturnColWidthKeys.TEACHER_COL_NAME, 3.0f)
        assertEquals(2.0f, clamped.colScaleFor(ReturnColWidthKeys.TEACHER_COL_NAME), 0.001f)
        val resetOne = clamped.withColScale(ReturnColWidthKeys.TEACHER_COL_NAME, 1.0f)
        assertTrue(resetOne.colWidthScales.isEmpty())
    }

    @Test
    fun boldOverridesKeepCurrentDefaultsUnlessExplicitlyChanged() {
        val defaultMeta = MonthlyReturnSchoolMeta()
        RETURN_BOLD_SPECS.forEach { spec ->
            assertEquals(spec.defaultBold, defaultMeta.isBoldFor(spec.key, spec.defaultBold))
        }
        assertFalse(defaultMeta.isBoldFor(ReturnBoldKeys.STUDENT_HEADERS, false))
        assertTrue(defaultMeta.isBoldFor(ReturnBoldKeys.STUDENT_TITLE, true))

        val preset = defaultMeta.withBoldPresetAllHeaders(true)
        assertTrue(preset.isBoldFor(ReturnBoldKeys.STUDENT_HEADERS, false))
        assertTrue(preset.isBoldFor(ReturnBoldKeys.STUDENT_TOTAL_ROW, false))
        // Data rows remain normal unless toggled
        assertFalse(preset.isBoldFor(ReturnBoldKeys.STUDENT_DATA, false))

        val toggledData = preset.withBoldOverride(ReturnBoldKeys.TEACHER_DATA_NAMES, true)
        assertTrue(toggledData.isBoldFor(ReturnBoldKeys.TEACHER_DATA_NAMES, false))
    }

    @Test
    fun expandedFontSizesBoldAndColWidthsRoundTripAndMigrateLegacyFields() {
        val customSizes = MonthlyReturnFontSizeSettings(
            topHeaderTitlePt = 9.5f,
            topSchoolNamePt = 10.0f,
            topMonthBoxPt = 8.0f,
            topSchoolNoPt = 14.5f,
            topStatusRowPt = 7.7f,
            addressStripPt = 7.5f,
            addressStripValuePt = 8.2f,
            scholarshipTable = ReturnTableFontConfig(headerPt = 7.5f, bodyPt = 7.2f, titlePt = 8.0f),
            teacherTable = ReturnTableFontConfig(headerPt = 7.7f, bodyPt = 7.5f, titlePt = 8.5f),
            teacherBannerStatsPt = 8.2f,
            cubLeadersPt = 6.0f,
            landTable = ReturnTableFontConfig(headerPt = 7.5f, bodyPt = 7.5f, titlePt = 8.2f),
            treeTable = ReturnTableFontConfig(headerPt = 7.0f, bodyPt = 6.7f, titlePt = 7.7f),
            tubewellTable = ReturnTableFontConfig(headerPt = 7.2f, bodyPt = 7.2f, titlePt = 8.0f),
            page2SignaturesPt = 7.5f,
            footerAndAttestationPt = 7.0f
        )
        val meta = MonthlyReturnSchoolMeta(fontSizes = customSizes)
            .withBoldOverride(ReturnBoldKeys.STUDENT_HEADERS, true)
            .withColScale(ReturnColWidthKeys.TEACHER_COL_NAME, 1.25f)
            .withColScale(ReturnColWidthKeys.TEACHER_GRP_JOINING, 0.85f)

        val encoded = MonthlyReturnLocalStore.encodeReportJson(
            MonthlyReturnReport(2026, 12, meta = meta)
        ).toString()
        val decoded = MonthlyReturnLocalStore.decodeReportJson(encoded)

        val dfs = decoded.meta.fontSizes
        assertEquals(8.0f, dfs.topMonthBoxPt, 0.01f)
        assertEquals(14.5f, dfs.topSchoolNoPt, 0.01f)
        assertEquals(7.7f, dfs.topStatusRowPt, 0.01f)
        assertEquals(8.2f, dfs.addressStripValuePt, 0.01f)
        assertEquals(8.0f, dfs.scholarshipTable.titlePt, 0.01f)
        assertEquals(8.5f, dfs.teacherTable.titlePt, 0.01f)
        assertEquals(8.2f, dfs.teacherBannerStatsPt, 0.01f)
        assertEquals(6.0f, dfs.cubLeadersPt, 0.01f)
        assertEquals(8.2f, dfs.landTable.titlePt, 0.01f)
        assertEquals(6.7f, dfs.treeTable.bodyPt, 0.01f)
        assertEquals(8.0f, dfs.tubewellTable.titlePt, 0.01f)
        assertEquals(7.5f, dfs.page2SignaturesPt, 0.01f)
        assertEquals(7.0f, dfs.footerAndAttestationPt, 0.01f)

        assertTrue(decoded.meta.isBoldFor(ReturnBoldKeys.STUDENT_HEADERS, false))
        assertEquals(1.25f, decoded.meta.colScaleFor(ReturnColWidthKeys.TEACHER_COL_NAME), 0.001f)
        assertEquals(0.85f, decoded.meta.colScaleFor(ReturnColWidthKeys.TEACHER_GRP_JOINING), 0.001f)

        // Legacy v6 JSON with bottomSmallTables + footerAndAttestationPt falls back smoothly to new separate fields
        val legacyV6 = """
            {"schemaVersion":6,"year":2026,"month":12,"meta":{"bnFontId":"sutonny_mj","enFontId":"arimo","fontSizes":{"bottomSmallTables":{"h":8.0,"b":7.5},"footerAndAttestationPt":7.7,"addressStripPt":8.0}}}
        """.trimIndent()
        val migrated = MonthlyReturnLocalStore.decodeReportJson(legacyV6)
        assertEquals(8.0f, migrated.meta.fontSizes.landTable.headerPt, 0.01f)
        assertEquals(7.5f, migrated.meta.fontSizes.treeTable.bodyPt, 0.01f)
        assertEquals(8.0f, migrated.meta.fontSizes.tubewellTable.titlePt, 0.01f)
        assertEquals(7.7f, migrated.meta.fontSizes.page2SignaturesPt, 0.01f)
        assertEquals(8.0f, migrated.meta.fontSizes.addressStripValuePt, 0.01f)
    }
}



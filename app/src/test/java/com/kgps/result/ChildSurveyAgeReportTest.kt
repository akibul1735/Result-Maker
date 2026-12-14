package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildSurveyAgeReportTest {

    private fun makeItem(
        id: String,
        household: SurveyHousehold,
        ageYears: Int,
        gender: SurveyGender,
        status: SurveyEducationStatus,
        institutionName: String = ""
    ): SurveyResolvedItem {
        val child = SurveyChildRecord(
            id = id,
            householdId = household.id,
            name = "শিশু $id",
            gender = gender,
            village = household.village
        )
        val snap = SurveyYearSnapshot(
            snapshotId = "2026_$id",
            childId = id,
            surveyYear = 2026,
            ageYearsOverride = ageYears,
            educationStatus = status,
            institutionName = institutionName
        )
        return SurveyResolvedItem(
            child = child,
            snapshot = snap,
            household = household,
            resolvedAgeYears = ageYears,
            ageBucketLabel = "${bn(ageYears.toString())}+"
        )
    }

    private fun makeSummary(
        serial: Int,
        village: String,
        items: List<SurveyResolvedItem>
    ): SurveyHouseholdSummary {
        val hh = items.firstOrNull()?.household ?: SurveyHousehold(id = "hh_$serial", village = village)
        return SurveyHouseholdSummary(
            household = hh,
            items = items,
            ownSchoolCount = items.count { it.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL },
            otherSchoolCount = items.count { it.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL },
            notEnrolledCount = items.count { it.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED },
            dropoutCount = items.count { it.snapshot.educationStatus == SurveyEducationStatus.DROPOUT },
            serialNumber = serial,
            serialLabel = bn(serial.toString())
        )
    }

    @Test
    fun `autoDetectExternalInstitutionCategory detects kindergarten madrasa and other accurately`() {
        assertEquals(
            SurveyExternalInstitutionCategory.KINDERGARTEN,
            ChildSurveyEngine.autoDetectExternalInstitutionCategory("সানরাইজ কিন্ডারগার্টেন")
        )
        assertEquals(
            SurveyExternalInstitutionCategory.KINDERGARTEN,
            ChildSurveyEngine.autoDetectExternalInstitutionCategory("Al-Amin K.G. School")
        )
        assertEquals(
            SurveyExternalInstitutionCategory.KINDERGARTEN,
            ChildSurveyEngine.autoDetectExternalInstitutionCategory("ডা. জাকির প্রি-ক্যাডেট একাডেমি")
        )
        assertEquals(
            SurveyExternalInstitutionCategory.MADRASA,
            ChildSurveyEngine.autoDetectExternalInstitutionCategory("রহমানিয়া দাখিল মাদ্রাসা")
        )
        assertEquals(
            SurveyExternalInstitutionCategory.MADRASA,
            ChildSurveyEngine.autoDetectExternalInstitutionCategory("দারুল উলুম নূরানী ও হাফেজী")
        )
        assertEquals(
            SurveyExternalInstitutionCategory.MADRASA,
            ChildSurveyEngine.autoDetectExternalInstitutionCategory("Baitul Aman Madrasa")
        )
        assertEquals(
            SurveyExternalInstitutionCategory.OTHER,
            ChildSurveyEngine.autoDetectExternalInstitutionCategory("শহীদ স্মৃতি উচ্চ বিদ্যালয়")
        )
    }

    @Test
    fun `SurveyYearConfig persists externalInstitutionCategories override and classify uses it`() {
        val cfg = SurveyYearConfig(
            surveyYear = 2026,
            externalInstitutionCategories = mapOf(
                "ব্র্যাক স্কুল" to SurveyExternalInstitutionCategory.KINDERGARTEN,
                "মডেল একাডেমি" to SurveyExternalInstitutionCategory.MADRASA
            )
        )
        val parsed = SurveyYearConfig.fromJsonObject(cfg.toJsonObject())
        assertNotNull(parsed)
        assertEquals(2, parsed!!.externalInstitutionCategories.size)
        assertEquals(
            SurveyExternalInstitutionCategory.KINDERGARTEN,
            ChildSurveyEngine.classifyExternalInstitution("ব্র্যাক স্কুল", parsed)
        )
        assertEquals(
            SurveyExternalInstitutionCategory.MADRASA,
            ChildSurveyEngine.classifyExternalInstitution("  মডেল একাডেমি  ", parsed)
        )
        // Unmapped institution falls back to auto-detection
        assertEquals(
            SurveyExternalInstitutionCategory.MADRASA,
            ChildSurveyEngine.classifyExternalInstitution("চান্দিনা কওমি মাদ্রাসা", parsed)
        )
    }

    @Test
    fun `buildAgeWiseSurveyReport aggregates 0plus to 14plus categories outOfSchool and dropout properly`() {
        val hh1 = SurveyHousehold(id = "hh1", headName = "করিম", village = "কলাবাগান")
        val hh2 = SurveyHousehold(id = "hh2", headName = "রহিম", village = "কলাবাগান")
        val hh3 = SurveyHousehold(id = "hh3", headName = "জব্বার", village = "নতুনপাড়া")
        val hh4 = SurveyHousehold(id = "hh4", headName = "সালাম", village = "নতুনপাড়া")

        val items = listOf(
            // Own school boys/girls
            makeItem("c1", hh1, 5, SurveyGender.BOY, SurveyEducationStatus.OWN_SCHOOL, "নিজ স্কুল"),
            makeItem("c2", hh1, 6, SurveyGender.GIRL, SurveyEducationStatus.OWN_SCHOOL, "নিজ স্কুল"),
            // Kindergarten (auto-detected)
            makeItem("c3", hh2, 4, SurveyGender.BOY, SurveyEducationStatus.OTHER_SCHOOL, "গ্রিনভিউ কিন্ডারগার্টেন"),
            // Madrasa (auto-detected)
            makeItem("c4", hh2, 9, SurveyGender.GIRL, SurveyEducationStatus.OTHER_SCHOOL, "নূরানী মাদ্রাসা"),
            // Overridden institution counted as Other via settings
            makeItem("c5", hh3, 12, SurveyGender.BOY, SurveyEducationStatus.OTHER_SCHOOL, "সবুজ কেজি"),
            // Out of school = NOT_ENROLLED + DROPOUT
            makeItem("c6", hh3, 3, SurveyGender.GIRL, SurveyEducationStatus.NOT_ENROLLED),
            makeItem("c7", hh4, 11, SurveyGender.BOY, SurveyEducationStatus.DROPOUT),
            // HOLD_OR_COMPLETED excluded from 0+..14+ active report
            makeItem("c8", hh4, 13, SurveyGender.GIRL, SurveyEducationStatus.HOLD_OR_COMPLETED, "উচ্চ বিদ্যালয়")
        )
        val summaries = listOf(
            makeSummary(1, "কলাবাগান", items.subList(0, 2)),
            makeSummary(2, "কলাবাগান", items.subList(2, 4)),
            makeSummary(3, "নতুনপাড়া", items.subList(4, 6)),
            makeSummary(4, "নতুনপাড়া", items.subList(6, 8))
        )

        val cfg = SurveyYearConfig(
            surveyYear = 2026,
            externalInstitutionCategories = mapOf("সবুজ কেজি" to SurveyExternalInstitutionCategory.OTHER)
        )

        val report = ChildSurveyEngine.buildAgeWiseSurveyReport(
            surveyYear = 2026,
            items = items,
            householdSummaries = summaries,
            config = cfg
        )

        assertEquals(15, report.rows.size)
        assertEquals("০+", report.rows.first().ageLabel)
        assertEquals("১৪+", report.rows.last().ageLabel)
        assertEquals(4, report.totalHouseholds)
        assertEquals(7, report.totalChildren)
        assertEquals(4, report.totalBoys)
        assertEquals(3, report.totalGirls)
        assertEquals(1, report.dropoutTotal)
        assertEquals(1, report.dropoutBoys)
        assertEquals(0, report.dropoutGirls)

        // Total row breakdown
        assertEquals(SurveyBgCount(1, 1), report.totalRow.ownSchool)
        assertEquals(SurveyBgCount(1, 0), report.totalRow.kindergarten)
        assertEquals(SurveyBgCount(0, 1), report.totalRow.madrasa)
        assertEquals(SurveyBgCount(1, 0), report.totalRow.otherInstitution)
        assertEquals(SurveyBgCount(1, 1), report.totalRow.outOfSchool)
        assertEquals(SurveyBgCount(4, 3), report.totalRow.rowTotal)

        // Specific row checks
        assertEquals(SurveyBgCount(0, 1), report.rows[3].outOfSchool)
        assertEquals(SurveyBgCount(1, 0), report.rows[11].outOfSchool)
        assertEquals(SurveyBgCount(1, 0), report.rows[12].otherInstitution)

        // External stats metadata
        val overridden = report.externalInstitutionStats.firstOrNull { it.institutionName == "সবুজ কেজি" }
        assertNotNull(overridden)
        assertTrue(overridden!!.isManualOverride)
        assertEquals(SurveyExternalInstitutionCategory.KINDERGARTEN, overridden.autoDetectedCategory)
        assertEquals(SurveyExternalInstitutionCategory.OTHER, overridden.resolvedCategory)

        val autoKg = report.externalInstitutionStats.firstOrNull { it.institutionName == "গ্রিনভিউ কিন্ডারগার্টেন" }
        assertNotNull(autoKg)
        assertFalse(autoKg!!.isManualOverride)

        // Village filter check
        val kalabaganReport = ChildSurveyEngine.buildAgeWiseSurveyReport(
            surveyYear = 2026,
            items = items,
            householdSummaries = summaries,
            config = cfg,
            villageFilter = "কলাবাগান"
        )
        assertEquals(2, kalabaganReport.totalHouseholds)
        assertEquals(4, kalabaganReport.totalChildren)
        assertEquals(0, kalabaganReport.dropoutTotal)

        // PDF page count toggle
        val twoPagePayload = ChildSurveyAgeReportPdfPayload(
            report = report,
            settings = DEFAULT_SETTINGS,
            includeInstitutionSummaryPage = true
        )
        val onePagePayload = twoPagePayload.copy(includeInstitutionSummaryPage = false)
        assertEquals(2, ChildSurveyAgeReportPdfGen.pageCount(twoPagePayload))
        assertEquals(1, ChildSurveyAgeReportPdfGen.pageCount(onePagePayload))
    }
}

package com.kgps.result

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildSurveyEngineTest {

    @Test
    fun parseSurveyDate_supportsMonthFirstAndMonthAbbr() {
        val d1 = ChildSurveyEngine.parseSurveyDate("7/24/2015", preferMonthFirst = false)
        assertNotNull(d1)
        assertEquals(2015, d1!!.year)
        assertEquals(7, d1.month)
        assertEquals(24, d1.day)

        val d2 = ChildSurveyEngine.parseSurveyDate("31-Dec-2025")
        assertNotNull(d2)
        assertEquals(2025, d2!!.year)
        assertEquals(12, d2.month)
        assertEquals(31, d2.day)
    }

    @Test
    fun findStudentMatches_matchesByNameAndFather_withoutMutatingStudent() {
        val student = Student(
            id = "stu_1",
            cls = 4,
            roll = 7,
            name = "তানভীর শেখ",
            guardian = "সোহেল শেখ",
            village = "কটুরাকান্দি",
            mobile = "01729842364",
            x = mapOf("DOB" to "03/02/2017", "GENDER" to "বালক")
        )
        val hh = SurveyHousehold(
            id = "hh_1",
            headName = "মোঃ সোহেল শেখ",
            village = "কটুরাকান্দি",
            mobile = "01729842364",
            totalFamilyMembers = 5
        )
        val child = SurveyChildRecord(
            id = "hhfx4530",
            householdId = "hh_1",
            name = "তানভীর শেখ",
            fatherName = "মোঃ সোহেল শেখ",
            dob = "03/02/2017",
            gender = SurveyGender.BOY,
            createdYear = 2025
        )
        val snap = SurveyYearSnapshot(
            snapshotId = "2026_hhfx4530",
            childId = "hhfx4530",
            surveyYear = 2026,
            educationStatus = SurveyEducationStatus.OWN_SCHOOL,
            classLabel = "৩য়",
            rollNo = "33"
        )
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(hh),
            children = listOf(child),
            snapshots = listOf(snap)
        )

        val matches = ChildSurveyEngine.findStudentMatches(db, 2026, listOf(student), DEFAULT_SETTINGS)
        assertEquals(1, matches.size)
        val suggestion = matches.first()
        assertTrue(suggestion.hasClassChange)
        assertEquals("৪র্থ", suggestion.studentClassLabel)

        val updatedAgeOnly = ChildSurveyEngine.applyStudentMatchUpdate(
            db = db,
            suggestion = suggestion,
            surveyYear = 2026,
            settings = DEFAULT_SETTINGS,
            updateClassAndRoll = false,
            updateAgeFromStudentDob = true
        )
        assertEquals("৩য়", updatedAgeOnly.snapshots.first().classLabel)
        assertEquals(8, updatedAgeOnly.snapshots.first().ageYearsOverride)

        val updatedBoth = ChildSurveyEngine.applyStudentMatchUpdate(
            db = db,
            suggestion = suggestion,
            surveyYear = 2026,
            settings = DEFAULT_SETTINGS,
            updateClassAndRoll = true,
            updateAgeFromStudentDob = true
        )
        assertEquals("৪র্থ", updatedBoth.snapshots.first().classLabel)
        assertEquals("7", updatedBoth.snapshots.first().rollNo)
        // Student object stays untouched
        assertEquals(4, student.cls)
        assertEquals(7, student.roll)
    }

    @Test
    fun rollover_carriesNonSchoolChildrenForwardAndUpdatesAge() {
        val childNotEnrolled = SurveyChildRecord(
            id = "srv_10",
            householdId = "hh_1",
            name = "আয়েশা",
            dob = "01/01/2020",
            gender = SurveyGender.GIRL
        )
        val childOtherSchool = SurveyChildRecord(
            id = "srv_11",
            householdId = "hh_1",
            name = "করিম",
            dob = "01/01/2017",
            gender = SurveyGender.BOY
        )
        val snaps = listOf(
            SurveyYearSnapshot(
                snapshotId = "2025_srv_10",
                childId = "srv_10",
                surveyYear = 2025,
                educationStatus = SurveyEducationStatus.NOT_ENROLLED
            ),
            SurveyYearSnapshot(
                snapshotId = "2025_srv_11",
                childId = "srv_11",
                surveyYear = 2025,
                educationStatus = SurveyEducationStatus.OTHER_SCHOOL,
                institutionName = "আলফাডাঙ্গা মাদ্রাসা",
                classLabel = "২য়"
            )
        )
        val db = ChildSurveyDatabase(
            activeYear = 2025,
            children = listOf(childNotEnrolled, childOtherSchool),
            snapshots = snaps
        )

        val rollover = ChildSurveyEngine.rolloverFromYear(db, 2025, 2026, DEFAULT_SETTINGS)
        assertEquals(2, rollover.carriedCount)
        val nextSnaps = rollover.updatedDb.snapshots.filter { it.surveyYear == 2026 }.associateBy { it.childId }
        assertEquals(SurveyEducationStatus.NOT_ENROLLED, nextSnaps["srv_10"]!!.educationStatus)
        assertEquals(6, nextSnaps["srv_10"]!!.ageYearsOverride)
        assertEquals("01/01/2026", rollover.updatedDb.yearConfigs[2026]?.ageCutoffDate)
        assertEquals("৩য়", nextSnaps["srv_11"]!!.classLabel)
        assertEquals("আলফাডাঙ্গা মাদ্রাসা", nextSnaps["srv_11"]!!.institutionName)
    }

    @Test
    fun computeSurveyTables_populatesTable1Table2MovementAndCohort() {
        val hh = SurveyHousehold(id = "hh1", headName = "লিয়াকত", totalFamilyMembers = 6)
        val cGeneral = SurveyChildRecord(
            id = "c1", householdId = "hh1", name = "রোহান", dob = "10/05/2019",
            gender = SurveyGender.BOY, specialNeeds = SurveySpecialNeedsType.NONE
        )
        val cCwsn = SurveyChildRecord(
            id = "c2", householdId = "hh1", name = "মীম", dob = "10/05/2018",
            gender = SurveyGender.GIRL, specialNeeds = SurveySpecialNeedsType.MILD_ELIGIBLE
        )
        val cOutside = SurveyChildRecord(
            id = "c3", householdId = "hh1", name = "রাফি", dob = "10/05/2019",
            gender = SurveyGender.BOY, specialNeeds = SurveySpecialNeedsType.NONE
        )
        val snaps = listOf(
            SurveyYearSnapshot("2026_c1", "c1", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "১ম", enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c2", "c2", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "২য়", enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c3", "c3", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "১ম", enrollmentSource = SurveyEnrollmentSource.OUTSIDE_SURVEY)
        )
        val cfg = SurveyYearConfig(
            surveyYear = 2026,
            ageCutoffDate = "31/12/2025",
            dropoutCohort = SurveyDropoutCohortOverride(
                enrolled5YearsAgoBoys = 10,
                enrolled5YearsAgoGirls = 10,
                droppedOutBoys = 1,
                droppedOutGirls = 1
            )
        )
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(hh),
            children = listOf(cGeneral, cCwsn, cOutside),
            snapshots = snaps,
            yearConfigs = mapOf(2026 to cfg)
        )

        val tables = ChildSurveyEngine.computeSurveyTables(db, 2026, emptyList(), DEFAULT_SETTINGS)
        assertEquals(1, tables.table1Total.surveyedGeneral.total)
        assertEquals(2, tables.table1Total.cls1.total)
        assertEquals(1, tables.table2Total.surveyedCwsn.total)
        assertEquals(1, tables.table2Total.mildEligible.total)
        assertEquals(1, tables.table2Total.cls2.total)
        assertEquals(1, tables.movementTotal.fromOutsideSurvey.total)
        assertEquals(10.0, tables.dropoutSummary.dropoutRateTotalPct!!, 0.01)
        assertEquals("৪+", tables.table1Rows.first().ageLabel)
        assertEquals("৮+", ChildSurveyEngine.ageBucketLabel(8))
        assertEquals("১৫+", ChildSurveyEngine.ageBucketLabel(17))
    }

    @Test
    fun importDelimitedText_clustersSiblingsAndRoundTripsJson() {
        val tsv = """
            Unique ID	শ্রেণি	রোল নম্বর	নাম	পিতার নাম	মাতার নাম	জন্মতারিখ	বয়স	মোবাইল নম্বর	গ্রাম	শিক্ষাবর্ষ	ঠিকানা	জন্মনিবন্ধন নম্বর	লিঙ্গ	বিশেষ চাহিদা সম্পন্ন কিনা?
            hhfx4397	৩য়	23	রোহান শেখ	মোঃ লিয়াকত শেখ	হীরা খাতুন	10/21/2016		01323407475	হেলেঞ্চাহাটি	2,026			বালক	না
            hhfx4376	৫ম	10	সিনথিয়া পারভীন	মোঃ লিয়াকত শেখ	হীরা খাতুন	8/21/2015		01323407475	হেলেঞ্চাহাটি	2,026			বালিকা	না
        """.trimIndent()

        val outcome = ChildSurveyImportExport.importDelimitedText(ChildSurveyDatabase(), tsv, 2026, DEFAULT_SETTINGS)
        assertEquals(2, outcome.importedChildrenCount)
        assertEquals(1, outcome.updatedDb.households.size)

        val roundTripped = ChildSurveyDatabase.fromJsonObject(outcome.updatedDb.toJsonObject())
        assertEquals(2, roundTripped.children.size)
        assertEquals(1, roundTripped.households.size)
        assertEquals(2, roundTripped.snapshots.size)
    }

    @Test
    fun registerFormFields_roundTripJsonAndPageCount() {
        val snap = SurveyYearSnapshot(
            snapshotId = "2026_c99",
            childId = "c99",
            surveyYear = 2026,
            educationStatus = SurveyEducationStatus.DROPOUT,
            attendsRegularly = "না",
            dropoutReason = "স্থানান্তর",
            entryDate = "12/05/2026",
            remarks = "বাড়ি বদল"
        )
        val parsed = SurveyYearSnapshot.fromJsonObject(snap.toJsonObject())
        assertNotNull(parsed)
        assertEquals("না", parsed!!.attendsRegularly)
        assertEquals("স্থানান্তর", parsed.dropoutReason)
        assertEquals("12/05/2026", parsed.entryDate)
        assertEquals("12/05/2026", ChildSurveyEngine.resolveSnapshotEntryDate(parsed))

        val child = SurveyChildRecord(
            id = "c99",
            name = "রাশেদ",
            gender = SurveyGender.BOY,
            specialNeeds = SurveySpecialNeedsType.NONE
        )
        val sampleItems = (1..17).map { idx ->
            SurveyResolvedItem(
                child = child.copy(id = "c$idx", name = "শিশু $idx"),
                snapshot = parsed.copy(childId = "c$idx", entryDate = if (idx <= 3) "12/05/2026" else "11/05/2026"),
                household = null,
                resolvedAgeYears = 7,
                ageBucketLabel = "৭+"
            )
        }
        val dates = ChildSurveyEngine.distinctEntryDates(sampleItems)
        assertEquals(listOf("12/05/2026", "11/05/2026"), dates)

        val emptyPayload = ChildSurveyRegisterPdfPayload(2026, emptyList(), DEFAULT_SETTINGS)
        assertEquals(1, ChildSurveyRegisterPdfGen.pageCount(emptyPayload))

        val multiPayload = ChildSurveyRegisterPdfPayload(2026, sampleItems, DEFAULT_SETTINGS)
        assertEquals(2, ChildSurveyRegisterPdfGen.pageCount(multiPayload))
        assertEquals("হ্যাঁ (সহনশীল)", ChildSurveyRegisterPdfGen.registerSpecialNeedsLabel(SurveySpecialNeedsType.MILD_ELIGIBLE))
    }

    @Test
    fun familyMatchingAndAutoHouseholdMembers_countsParentsPlusSurveyedChildren() {
        assertTrue(
            ChildSurveyEngine.isSameFamilyParentsAndVillage(
                fatherA = "মোঃ করিম শেখ",
                motherA = "মোছাঃ সালমা বেগম",
                villageA = "কটুরাকান্দি",
                fatherB = "মোঃ করিম   শেখ",
                motherB = "মোছাঃ সালমা বেগম",
                villageB = "কটুরাকান্দি"
            )
        )
        assertTrue(
            !ChildSurveyEngine.isSameFamilyParentsAndVillage(
                fatherA = "মোঃ করিম শেখ",
                motherA = "মোছাঃ সালমা বেগম",
                villageA = "কটুরাকান্দি",
                fatherB = "মোঃ করিম শেখ",
                motherB = "মোছাঃ সালমা বেগম",
                villageB = "বিলমান্দলা"
            )
        )
        assertTrue(
            !ChildSurveyEngine.isSameFamilyParentsAndVillage(
                fatherA = "মোঃ করিম শেখ",
                motherA = "মোছাঃ সালমা বেগম",
                villageA = "কটুরাকান্দি",
                fatherB = "মোঃ করিম শেখ",
                motherB = "মোছাঃ রহিমা বেগম",
                villageB = "কটুরাকান্দি"
            )
        )

        val hh = SurveyHousehold(id = "hh_f1", headName = "মোঃ করিম শেখ", village = "কটুরাকান্দি")
        val child1 = SurveyChildRecord(
            id = "c_f1",
            householdId = "hh_f1",
            name = "রাফি",
            fatherName = "মোঃ করিম শেখ",
            motherName = "মোছাঃ সালমা বেগম",
            village = "কটুরাকান্দি"
        )
        val otherVillageChild = SurveyChildRecord(
            id = "c_f2",
            householdId = "hh_f2",
            name = "অন্যজন",
            fatherName = "মোঃ করিম শেখ",
            motherName = "মোছাঃ সালমা বেগম",
            village = "বিলমান্দলা"
        )

        // 1st child (parents 2 + 1 = 3)
        assertEquals(
            3,
            ChildSurveyEngine.computeAutoHouseholdMembers(
                children = emptyList(),
                fatherName = "মোঃ করিম শেখ",
                motherName = "মোছাঃ সালমা বেগম",
                village = "কটুরাকান্দি",
                includeCurrentChild = true
            )
        )
        // 2nd child in same parents+village (parents 2 + 1 existing + 1 current = 4)
        assertEquals(
            4,
            ChildSurveyEngine.computeAutoHouseholdMembers(
                children = listOf(child1, otherVillageChild),
                fatherName = "মোঃ করিম শেখ",
                motherName = "মোছাঃ সালমা বেগম",
                village = "কটুরাকান্দি",
                includeCurrentChild = true
            )
        )

        assertEquals(
            "hh_f1",
            ChildSurveyEngine.findMatchingHouseholdIdByFamily(
                existing = listOf(hh),
                children = listOf(child1, otherVillageChild),
                fatherName = "মোঃ করিম শেখ",
                motherName = "মোছাঃ সালমা বেগম",
                village = "কটুরাকান্দি"
            )
        )

        // Imported siblings in same family yield 2 + 2 = 4 household members
        val tsv = """
            Unique ID	শ্রেণি	রোল নম্বর	নাম	পিতার নাম	মাতার নাম	জন্মতারিখ	বয়স	মোবাইল নম্বর	গ্রাম	শিক্ষাবর্ষ	ঠিকানা	জন্মনিবন্ধন নম্বর	লিঙ্গ	বিশেষ চাহিদা সম্পন্ন কিনা?
            c_imp_1	১ম	1	হাসিব	মোঃ করিম শেখ	মোছাঃ সালমা বেগম	10/05/2019		01700000001	কটুরাকান্দি	2026			বালক	না
            c_imp_2	৩য়	2	নাবিলা	মোঃ করিম শেখ	মোছাঃ সালমা বেগম	10/05/2017		01700000001	কটুরাকান্দি	2026			বালিকা	না
        """.trimIndent()
        val imported = ChildSurveyImportExport.importDelimitedText(ChildSurveyDatabase(), tsv, 2026, DEFAULT_SETTINGS)
        assertEquals(1, imported.updatedDb.households.size)
        assertEquals("মোঃ করিম শেখ", imported.updatedDb.households.first().headName)
        assertEquals(4, imported.updatedDb.households.first().totalFamilyMembers)
    }

    @Test
    fun pruneEmptyHouseholds_andSummarizeHouseholds_excludesChildlessHouseholdsAndAssignsSerials() {
        val hhWithChild = SurveyHousehold(id = "hh_active", headName = "মোঃ করিম", village = "কটুরাকান্দি", houseNo = "12")
        val hhSecond = SurveyHousehold(id = "hh_second", headName = "মোঃ রহিম", village = "আব্দুল্লাহপুর", houseNo = "3")
        val hhEmpty = SurveyHousehold(id = "hh_empty", headName = "শূন্য খানা", village = "কটুরাকান্দি", houseNo = "1")

        val c1 = SurveyChildRecord(id = "c_1", householdId = "hh_active", name = "তানভীর")
        val c2 = SurveyChildRecord(id = "c_2", householdId = "hh_second", name = "সাদিয়া")
        val snaps = listOf(
            SurveyYearSnapshot("2026_c_1", "c_1", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL),
            SurveyYearSnapshot("2026_c_2", "c_2", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL)
        )
        val cfg = SurveyYearConfig(
            surveyYear = 2026,
            householdSerialStyle = SurveyHouseholdSerialStyle.KHANA_PREFIX,
            householdSerialOrder = SurveyHouseholdSerialOrder.HOUSE_NO,
            householdSerialStart = 1,
            householdSerialUseEnglishDigits = false
        )
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(hhWithChild, hhSecond, hhEmpty),
            children = listOf(c1, c2),
            snapshots = snaps,
            yearConfigs = mapOf(2026 to cfg)
        )

        val pruned = ChildSurveyEngine.pruneEmptyHouseholds(db)
        assertEquals(listOf("hh_active", "hh_second"), pruned.households.map { it.id })

        val resolved = ChildSurveyEngine.resolveItemsForYear(pruned, 2026, emptyList(), DEFAULT_SETTINGS)
        val summaries = ChildSurveyEngine.summarizeHouseholds(pruned, resolved, cfg)
        assertEquals(2, summaries.size)
        // Sorted by houseNo (3 before 12)
        assertEquals("hh_second", summaries[0].household.id)
        assertEquals("খানা-০১", summaries[0].serialLabel)
        assertEquals("hh_active", summaries[1].household.id)
        assertEquals("খানা-০২", summaries[1].serialLabel)

        // When resolved items omit c_2 (e.g. a different year without snapshot), hh_second is excluded
        val singleYearSummaries = ChildSurveyEngine.summarizeHouseholds(pruned, resolved.filter { it.child.id == "c_1" }, cfg)
        assertEquals(1, singleYearSummaries.size)
        assertEquals("hh_active", singleYearSummaries.first().household.id)
        assertEquals("খানা-০১", singleYearSummaries.first().serialLabel)
    }

    @Test
    fun householdSerialConfig_formatsAllStylesAndRoundTripsJson() {
        val customCfg = SurveyYearConfig(
            surveyYear = 2026,
            householdSerialStyle = SurveyHouseholdSerialStyle.CUSTOM_PREFIX,
            householdSerialPrefix = "H-",
            householdSerialOrder = SurveyHouseholdSerialOrder.ENTRY_ORDER,
            householdSerialStart = 5,
            householdSerialUseEnglishDigits = true
        )
        assertEquals("H-05", ChildSurveyEngine.formatHouseholdSerial(customCfg, 5))

        val bariCfg = customCfg.copy(
            householdSerialStyle = SurveyHouseholdSerialStyle.BARI_PREFIX,
            householdSerialUseEnglishDigits = false
        )
        assertEquals("বাড়ি-০৫", ChildSurveyEngine.formatHouseholdSerial(bariCfg, 5))

        val padded3Cfg = customCfg.copy(
            householdSerialStyle = SurveyHouseholdSerialStyle.PADDED_3,
            householdSerialUseEnglishDigits = false
        )
        assertEquals("০০৫", ChildSurveyEngine.formatHouseholdSerial(padded3Cfg, 5))

        val parsed = SurveyYearConfig.fromJsonObject(customCfg.toJsonObject())
        assertNotNull(parsed)
        assertEquals(SurveyHouseholdSerialStyle.CUSTOM_PREFIX, parsed!!.householdSerialStyle)
        assertEquals("H-", parsed.householdSerialPrefix)
        assertEquals(SurveyHouseholdSerialOrder.ENTRY_ORDER, parsed.householdSerialOrder)
        assertEquals(5, parsed.householdSerialStart)
        assertEquals(true, parsed.householdSerialUseEnglishDigits)
    }

    @Test
    fun formerStudents_stayExcludedFromSurveyCountsAndFeedSmartAssist() {
        val tsv = """
            নাম	পিতার নাম	মাতার নাম	জন্মতারিখ	জন্মনিবন্ধন নম্বর	মোবাইল নম্বর	গ্রাম	শেষ শ্রেণি	রোল	বিদায়ের সাল
            মাহমুদুল হাসান	মোঃ করিম শেখ	মোছাঃ সালমা বেগম	10/05/2013	20132910000012345	01711111111	কটুরাকান্দি	৫ম	১	2024
            সাদিয়া আক্তার	মোঃ রফিক মিয়া	রেহানা বেগম	15/08/2014		01722222222	হেলেঞ্চাহাটি	৫ম	২	2025
        """.trimIndent()

        val outcome = ChildSurveyImportExport.importFormerStudentsDelimitedText(
            db = ChildSurveyDatabase(activeYear = 2026),
            rawText = tsv,
            defaultExitYear = "2025"
        )
        assertEquals(2, outcome.importedCount)
        assertEquals(2, outcome.updatedDb.formerStudents.size)
        // Must NOT add survey children, snapshots, or households ("জরিপ নয়")
        assertTrue(outcome.updatedDb.children.isEmpty())
        assertTrue(outcome.updatedDb.snapshots.isEmpty())
        assertTrue(outcome.updatedDb.households.isEmpty())

        val roundTripped = ChildSurveyDatabase.fromJsonObject(outcome.updatedDb.toJsonObject())
        assertEquals(2, roundTripped.formerStudents.size)
        assertEquals("মাহমুদুল হাসান", roundTripped.formerStudents.first().name)
        assertEquals("2024", roundTripped.formerStudents.first().exitYear)

        val resolvedItems = ChildSurveyEngine.resolveItemsForYear(roundTripped, 2026, emptyList(), DEFAULT_SETTINGS)
        assertTrue(resolvedItems.isEmpty())
        val tables = ChildSurveyEngine.computeSurveyTables(roundTripped, 2026, emptyList(), DEFAULT_SETTINGS)
        assertEquals(0, tables.table1Total.surveyedGeneral.total)

        // SmartAssist exposes former students for family lookup / prefill
        val candidates = ChildSurveySmartAssist.buildCrossSessionCandidates(
            db = roundTripped,
            targetSurveyYear = 2026,
            currentStudents = emptyList(),
            currentSettings = DEFAULT_SETTINGS,
            academicSessions = emptyList()
        )
        assertEquals(2, candidates.size)
        val matched = ChildSurveySmartAssist.searchCandidates(candidates, "মাহমুদুল").firstOrNull()
        assertNotNull(matched)
        assertEquals("মোঃ করিম শেখ", matched!!.fatherName)

        val siblingPrefill = ChildSurveySmartAssist.familyPrefillFromFormerStudent(
            former = roundTripped.formerStudents.first(),
            db = roundTripped
        )
        assertEquals("মোঃ করিম শেখ", siblingPrefill.fatherName)
        assertEquals("মোছাঃ সালমা বেগম", siblingPrefill.motherName)
        assertEquals("কটুরাকান্দি", siblingPrefill.village)

        val exportedCsv = ChildSurveyImportExport.exportFormerStudentsCsv(roundTripped.formerStudents)
        assertTrue(exportedCsv.contains("মাহমুদুল হাসান"))
        assertTrue(exportedCsv.contains("সাদিয়া আক্তার"))
    }

    @Test
    fun moveHoldSurveyChildToFormer_removesFromSurveyAndPrunesEmptyHousehold() {
        val hh = SurveyHousehold(id = "hh_hold", headName = "মোঃ জব্বার", village = "কটুরাকান্দি")
        val child = SurveyChildRecord(
            id = "c_hold",
            householdId = "hh_hold",
            name = "জাহিদ",
            fatherName = "মোঃ জব্বার",
            village = "কটুরাকান্দি"
        )
        val snap = SurveyYearSnapshot(
            snapshotId = "2026_c_hold",
            childId = "c_hold",
            surveyYear = 2026,
            educationStatus = SurveyEducationStatus.HOLD_OR_COMPLETED,
            classLabel = "৫ম"
        )
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(hh),
            children = listOf(child),
            snapshots = listOf(snap)
        )

        val migrated = ChildSurveyEngine.moveHoldSurveyChildToFormer(db, "c_hold", 2026)
        assertTrue(migrated.children.isEmpty())
        assertTrue(migrated.snapshots.isEmpty())
        assertTrue(migrated.households.isEmpty())
        assertEquals(1, migrated.formerStudents.size)
        assertEquals("জাহিদ", migrated.formerStudents.first().name)
        assertEquals("৫ম", migrated.formerStudents.first().lastClassLabel)
    }

    @Test
    fun formerStudents_partialHeaderedImport_doesNotCorruptColumnsOrFabricateClass() {
        val csv = """
            নাম,মোবাইল,গ্রাম
            জাহিদুল ইসলাম,01711223344,কটুরাকান্দি
            তাসলিমা খাতুন,1712345678,হেলেঞ্চাহাটি
        """.trimIndent()

        val outcome = ChildSurveyImportExport.importFormerStudentsDelimitedText(
            db = ChildSurveyDatabase(activeYear = 2026),
            rawText = csv,
            defaultExitYear = ""
        )
        assertEquals(2, outcome.importedCount)
        assertEquals(0, outcome.updatedCount)

        val first = outcome.updatedDb.formerStudents[0]
        assertEquals("জাহিদুল ইসলাম", first.name)
        assertEquals("01711223344", first.mobile)
        assertEquals("কটুরাকান্দি", first.village)
        assertEquals("", first.fatherName)
        assertEquals("", first.motherName)
        assertEquals("", first.dob)
        assertEquals("", first.lastClassLabel)
        assertEquals("", first.exitYear)
        assertTrue(ChildSurveyEngine.isFormerStudentPartial(first))

        val second = outcome.updatedDb.formerStudents[1]
        assertEquals("01712345678", second.mobile)

        val roundTripped = ChildSurveyDatabase.fromJsonObject(outcome.updatedDb.toJsonObject())
        assertEquals("", roundTripped.formerStudents[0].lastClassLabel)
    }

    @Test
    fun formerStudents_autoDetectHeaderlessAndTitleRow_andManualOverride() {
        // 1. BOM + title banner row above semicolon-delimited headers
        val bannerCsv = "\uFEFFপ্রাক্তন তালিকা ২০২৪\nনাম;পিতার নাম;বর্তমান অবস্থান\nআরিফুল ইসলাম;মোঃ জব্বার;৬ষ্ঠ শ্রেণি"
        val bannerAnalysis = ChildSurveyImportExport.analyzeFormerStudentDelimitedText(bannerCsv)
        assertTrue(bannerAnalysis.hasHeaderRow)
        assertEquals(1, bannerAnalysis.headerRowIndex)
        assertEquals(
            listOf(
                ChildSurveyImportExport.FormerImportField.NAME,
                ChildSurveyImportExport.FormerImportField.FATHER,
                ChildSurveyImportExport.FormerImportField.NOTE
            ),
            bannerAnalysis.columns.map { it.detectedField }
        )

        // 2. Headerless partial TSV with serial no + name + mobile + exit year
        val headerlessTsv = """
            ১	রহিম মিয়া	01799887766	2023
            ২	করিম মিয়া	01811223344	2024
        """.trimIndent()
        val hlAnalysis = ChildSurveyImportExport.analyzeFormerStudentDelimitedText(headerlessTsv)
        assertFalse(hlAnalysis.hasHeaderRow)
        assertEquals(
            listOf(
                ChildSurveyImportExport.FormerImportField.IGNORE,
                ChildSurveyImportExport.FormerImportField.NAME,
                ChildSurveyImportExport.FormerImportField.MOBILE,
                ChildSurveyImportExport.FormerImportField.EXIT_YEAR
            ),
            hlAnalysis.columns.map { it.detectedField }
        )

        // 3. Manual header mapping override (e.g. English Name + Village)
        val manualRaw = "Rahim Uddin,Boalmari\nKarim Ali,Alfadanga"
        val manualAnalysis = ChildSurveyImportExport.analyzeFormerStudentDelimitedText(manualRaw)
        val manualOutcome = ChildSurveyImportExport.importFormerStudentsWithMapping(
            db = ChildSurveyDatabase(activeYear = 2026),
            rows = manualAnalysis.rows,
            hasHeaderRow = false,
            headerRowIndex = 0,
            columnMappings = listOf(
                ChildSurveyImportExport.FormerImportField.NAME_EN,
                ChildSurveyImportExport.FormerImportField.POST
            )
        )
        assertEquals(2, manualOutcome.importedCount)
        assertEquals("Rahim Uddin", manualOutcome.updatedDb.formerStudents.first().name)
        assertEquals("Rahim Uddin", manualOutcome.updatedDb.formerStudents.first().nameEn)
        assertEquals("Boalmari", manualOutcome.updatedDb.formerStudents.first().post)
    }

    @Test
    fun formerStudents_partialMergeAndSiblingPrefill_enrichesAndWorksWithoutFullData() {
        val batch1 = "নাম,মোবাইল\nসালমা আক্তার,01755667788"
        val res1 = ChildSurveyImportExport.importFormerStudentsDelimitedText(
            db = ChildSurveyDatabase(activeYear = 2026),
            rawText = batch1
        )
        assertEquals(1, res1.importedCount)

        // Second partial import adds fatherName + village, matching via name + mobile
        val batch2 = "নাম,মোবাইল,পিতার নাম,গ্রাম,বর্তমান অবস্থান\nসালমা আক্তার,01755667788,মোঃ হারুন শেখ,কটুরাকান্দি,মাদ্রাসায় পড়ে"
        val res2 = ChildSurveyImportExport.importFormerStudentsDelimitedText(
            db = res1.updatedDb,
            rawText = batch2
        )
        assertEquals(0, res2.importedCount)
        assertEquals(1, res2.updatedCount)
        assertEquals(1, res2.updatedDb.formerStudents.size)
        val merged = res2.updatedDb.formerStudents.first()
        assertEquals("মোঃ হারুন শেখ", merged.fatherName)
        assertEquals("01755667788", merged.mobile)
        assertEquals("কটুরাকান্দি", merged.village)

        // Partial former student matches household by mobile/father and feeds SmartAssist truthfully
        val hh = SurveyHousehold(
            id = "hh_p1",
            houseNo = "১৫",
            headName = "মোঃ হারুন শেখ",
            village = "কটুরাকান্দি",
            union = "গোপালপুর",
            mobile = "01755667788"
        )
        val existingSibling = SurveyChildRecord(
            id = "c_p1",
            householdId = "hh_p1",
            name = "তানহা",
            fatherName = "মোঃ হারুন শেখ",
            motherName = "রেহানা বেগম",
            village = "কটুরাকান্দি",
            post = "কটুরাকান্দি",
            union = "গোপালপুর",
            mobile = "01755667788"
        )
        val dbWithFamily = res2.updatedDb.copy(
            households = listOf(hh),
            children = listOf(existingSibling)
        )

        val prefill = ChildSurveySmartAssist.familyPrefillFromFormerStudent(merged, dbWithFamily)
        assertEquals("hh_p1", prefill.householdId)
        assertEquals("মোঃ হারুন শেখ", prefill.fatherName)
        assertEquals("রেহানা বেগম", prefill.motherName)
        assertEquals("কটুরাকান্দি", prefill.post)
        assertEquals("গোপালপুর", prefill.union)

        val candidates = ChildSurveySmartAssist.buildCrossSessionCandidates(
            db = dbWithFamily,
            targetSurveyYear = 2026,
            currentStudents = emptyList(),
            currentSettings = DEFAULT_SETTINGS,
            academicSessions = emptyList()
        )
        val formerCandidate = candidates.firstOrNull { it.key.startsWith("FORMER_") }
        assertNotNull(formerCandidate)
        assertEquals(SurveyCandidateSourceKind.FORMER_REFERENCE, formerCandidate!!.sourceKind)
        assertEquals("", formerCandidate.classLabel)
        assertTrue(ChildSurveySmartAssist.searchCandidates(candidates, "মাদ্রাসায়").any { it.key == formerCandidate.key })

        // Selecting a former student for prefill MUST NOT force Hold status, classLabel="Hold", ownSchoolName, or linkedStudentId
        val formerPrefillPlan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = formerCandidate,
            targetSurveyYear = 2026,
            ownSchoolName = DEFAULT_SETTINGS.school,
            currentClassLabel = "১ম",
            currentRollNo = "",
            currentStatus = SurveyEducationStatus.OTHER_SCHOOL,
            currentInstitutionName = "নূরানী মাদ্রাসা",
            currentAttendsRegularly = "হ্যাঁ"
        )
        assertEquals("সালমা আক্তার", formerPrefillPlan.name)
        assertEquals("মোঃ হারুন শেখ", formerPrefillPlan.fatherName)
        assertEquals("01755667788", formerPrefillPlan.mobile)
        assertEquals("hh_p1", formerPrefillPlan.householdId)
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, formerPrefillPlan.educationStatus)
        assertEquals("নূরানী মাদ্রাসা", formerPrefillPlan.institutionName)
        assertEquals("১ম", formerPrefillPlan.classLabel)
        assertEquals("", formerPrefillPlan.linkedStudentId)

        // Ensure former student pool still never affects survey items or tables
        val items = ChildSurveyEngine.resolveItemsForYear(dbWithFamily, 2026, emptyList(), DEFAULT_SETTINGS)
        assertTrue(items.isEmpty())
        val tables = ChildSurveyEngine.computeSurveyTables(dbWithFamily, 2026, emptyList(), DEFAULT_SETTINGS)
        assertEquals(0, tables.table1Total.surveyedGeneral.total)
    }

    @Test
    fun formerStudents_withinFileDuplicatesAndFalsePositiveGuards_skipsOnlyTrueDuplicates() {
        val csv = """
            নাম,পিতার নাম,মোবাইল,শেষ শ্রেণি,রোল,বিদায়ের সাল
            রাকিব হাসান,মোঃ করিম,01711000111,৫ম,1,2023
            রাকিব হাসান,মোঃ করিম,01711000111,৫ম,1,2023
            রাকিব হাসান,,,৫ম,2,2023
            রাকিব হাসান,,,৫ম,1,2021
            সুমাইয়া আক্তার,,01811223344,,,
            সুমাইয়া আক্তার,,01811223344,,,
        """.trimIndent()

        val outcome = ChildSurveyImportExport.importFormerStudentsDelimitedText(
            db = ChildSurveyDatabase(activeYear = 2026),
            rawText = csv,
            skipWithinFileDuplicates = true,
            skipExistingFormerDuplicates = true,
            skipCurrentActiveDuplicates = true
        )
        assertEquals(4, outcome.importedCount)
        assertEquals(0, outcome.updatedCount)
        assertEquals(2, outcome.skippedWithinFileDuplicateCount)
        assertEquals(2, outcome.totalSkippedDuplicatesCount)
        assertEquals(4, outcome.updatedDb.formerStudents.size)
    }

    @Test
    fun formerStudents_existingFormerDuplicates_skipsWhenEnabledAndEnrichesWhenDisabled() {
        val existingDb = ChildSurveyDatabase(
            activeYear = 2026,
            formerStudents = listOf(
                SurveyFormerStudent(
                    id = "FS_EXISTING_1",
                    name = "নাবিলা",
                    mobile = "01799001122"
                )
            )
        )
        val csv = """
            নাম,মোবাইল,পিতার নাম,গ্রাম
            নাবিলা,01799001122,মোঃ জসিম,কটুরাকান্দি
            নতুন শিক্ষার্থী,01788001122,মোঃ রহিম,হেলেঞ্চাহাটি
        """.trimIndent()

        val skippedOutcome = ChildSurveyImportExport.importFormerStudentsDelimitedText(
            db = existingDb,
            rawText = csv,
            skipExistingFormerDuplicates = true
        )
        assertEquals(1, skippedOutcome.importedCount)
        assertEquals(0, skippedOutcome.updatedCount)
        assertEquals(1, skippedOutcome.skippedExistingFormerDuplicateCount)
        assertEquals("", skippedOutcome.updatedDb.formerStudents.first { it.id == "FS_EXISTING_1" }.fatherName)

        val mergedOutcome = ChildSurveyImportExport.importFormerStudentsDelimitedText(
            db = existingDb,
            rawText = csv,
            skipExistingFormerDuplicates = false
        )
        assertEquals(1, mergedOutcome.importedCount)
        assertEquals(1, mergedOutcome.updatedCount)
        assertEquals(0, mergedOutcome.skippedExistingFormerDuplicateCount)
        assertEquals("মোঃ জসিম", mergedOutcome.updatedDb.formerStudents.first { it.id == "FS_EXISTING_1" }.fatherName)
    }

    @Test
    fun formerStudents_currentActiveStudentsAndSurveyChildren_skipsActiveAndKeepsHold() {
        val currentStudents = listOf(
            Student(
                id = "st_curr_1",
                cls = 4,
                roll = 3,
                name = "তানভীর আহমেদ",
                guardian = "মোঃ রফিক",
                mobile = "01711112222"
            )
        )
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(
                    id = "c_active_1",
                    name = "জান্নাতুল ফেরদৌস",
                    fatherName = "মোঃ কামাল",
                    dob = "10/05/2017"
                ),
                SurveyChildRecord(
                    id = "c_hold_1",
                    name = "রিফাত হোসেন",
                    fatherName = "মোঃ সালাম",
                    dob = "01/01/2013"
                )
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2026_c_active_1",
                    childId = "c_active_1",
                    surveyYear = 2026,
                    educationStatus = SurveyEducationStatus.OTHER_SCHOOL,
                    institutionName = "অন্যান্য বিদ্যালয়"
                ),
                SurveyYearSnapshot(
                    snapshotId = "2026_c_hold_1",
                    childId = "c_hold_1",
                    surveyYear = 2026,
                    educationStatus = SurveyEducationStatus.HOLD_OR_COMPLETED
                )
            )
        )

        val csv = """
            নাম,পিতার নাম,জন্মতারিখ,মোবাইল
            তানভীর আহমেদ,মোঃ রফিক,,01711112222
            তানভীর আহমেদ,মোঃ সাদেক,,01999998888
            জান্নাতুল ফেরদৌস,মোঃ কামাল,10/05/2017,
            রিফাত হোসেন,মোঃ সালাম,01/01/2013,
        """.trimIndent()

        val analysis = ChildSurveyImportExport.analyzeFormerStudentDelimitedText(csv)
        val mappings = analysis.columns.map { it.detectedField }
        val preview = ChildSurveyImportExport.previewFormerStudentsImport(
            db = db,
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = mappings,
            targetSurveyYear = 2026,
            students = currentStudents,
            settings = DEFAULT_SETTINGS,
            skipWithinFileDuplicates = true,
            skipExistingFormerDuplicates = true,
            skipCurrentActiveDuplicates = true
        )
        val outcome = ChildSurveyImportExport.importFormerStudentsWithMapping(
            db = db,
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = mappings,
            targetSurveyYear = 2026,
            students = currentStudents,
            settings = DEFAULT_SETTINGS,
            skipWithinFileDuplicates = true,
            skipExistingFormerDuplicates = true,
            skipCurrentActiveDuplicates = true
        )

        assertEquals(2, preview.readyNewCount)
        assertEquals(2, preview.skippedCurrentActiveDuplicateCount)
        assertEquals(2, preview.skippedSampleRows.size)

        assertEquals(preview.readyNewCount, outcome.importedCount)
        assertEquals(preview.skippedCurrentActiveDuplicateCount, outcome.skippedCurrentActiveDuplicateCount)
        assertEquals(listOf("তানভীর আহমেদ", "রিফাত হোসেন"), outcome.updatedDb.formerStudents.map { it.name })
    }

    @Test
    fun specialNeedsType_parsesCwsnLabelsAndCustomSurveyCsvImport() {
        assertEquals(SurveySpecialNeedsType.MILD_ELIGIBLE, SurveySpecialNeedsType.fromIdOrLabel("হ্যাঁ"))
        assertEquals(SurveySpecialNeedsType.MILD_ELIGIBLE, SurveySpecialNeedsType.fromIdOrLabel("হাঁ"))
        assertEquals(SurveySpecialNeedsType.MILD_ELIGIBLE, SurveySpecialNeedsType.fromIdOrLabel("হ্যাঁ (সহনশীল / পড়াশোনার উপযোগী)"))
        assertEquals(SurveySpecialNeedsType.MILD_ELIGIBLE, SurveySpecialNeedsType.fromIdOrLabel("CWSN"))
        assertEquals(SurveySpecialNeedsType.MILD_ELIGIBLE, SurveySpecialNeedsType.fromIdOrLabel("বিশেষ চাহিদাসম্পন্ন"))
        assertEquals(SurveySpecialNeedsType.SEVERE_INELIGIBLE, SurveySpecialNeedsType.fromIdOrLabel("তীব্র প্রতিবন্ধী"))
        assertEquals(SurveySpecialNeedsType.NONE, SurveySpecialNeedsType.fromIdOrLabel("প্রযোজ্য নয়"))
        assertEquals(SurveySpecialNeedsType.NONE, SurveySpecialNeedsType.fromIdOrLabel("বিশেষ চাহিদা নেই"))

        // Import CWSN from custom-header CSV without Unique ID
        val csv = """
            শিক্ষার্থীর নাম,পিতার নাম,মাতার নাম,গ্রাম,শ্রেণি,বিশেষ চাহিদা সম্পন্ন কিনা?
            রাফিয়া আক্তার,মোঃ জামাল উদ্দিন,রহিমা বেগম,কটুরাকান্দি,২য়,হ্যাঁ
            নাহিদ হাসান,মোঃ করিম শেখ,সালমা খাতুন,হেলেঞ্চাহাটি,৩য়,তীব্র প্রতিবন্ধী
            সুমন মিয়া,মোঃ রফিক,আলেয়া বেগম,কটুরাকান্দি,৪র্থ,না
        """.trimIndent()

        val firstImport = ChildSurveyImportExport.importDelimitedText(
            db = ChildSurveyDatabase(activeYear = 2026),
            rawText = csv,
            targetSurveyYear = 2026,
            settings = DEFAULT_SETTINGS
        )
        assertEquals(3, firstImport.importedChildrenCount)
        val byName = firstImport.updatedDb.children.associateBy { it.name }
        assertEquals(SurveySpecialNeedsType.MILD_ELIGIBLE, byName["রাফিয়া আক্তার"]!!.specialNeeds)
        assertEquals(SurveySpecialNeedsType.SEVERE_INELIGIBLE, byName["নাহিদ হাসান"]!!.specialNeeds)
        assertEquals(SurveySpecialNeedsType.NONE, byName["সুমন মিয়া"]!!.specialNeeds)

        // Partial CWSN re-import without Unique ID updates existing child instead of duplicating
        val updateCsv = """
            নাম,পিতার নাম,মাতার নাম,গ্রাম,বিশেষ চাহিদা
            সুমন মিয়া,মোঃ রফিক,আলেয়া বেগম,কটুরাকান্দি,হ্যাঁ (সহনশীল)
        """.trimIndent()
        val secondImport = ChildSurveyImportExport.importDelimitedText(
            db = firstImport.updatedDb,
            rawText = updateCsv,
            targetSurveyYear = 2026,
            settings = DEFAULT_SETTINGS
        )
        assertEquals(0, secondImport.importedChildrenCount)
        assertEquals(1, secondImport.updatedChildrenCount)
        assertEquals(3, secondImport.updatedDb.children.size)
        val updatedSumon = secondImport.updatedDb.children.first { it.name == "সুমন মিয়া" }
        assertEquals(SurveySpecialNeedsType.MILD_ELIGIBLE, updatedSumon.specialNeeds)
        // Existing classLabel from first import must remain intact when partial update omits class
        val sumonSnap = secondImport.updatedDb.snapshots.first { it.childId == updatedSumon.id && it.surveyYear == 2026 }
        assertEquals("৪র্থ", sumonSnap.classLabel)
    }

    @Test
    fun nameNormalization_ignoresPunctuationHonorificsAndMatchesParentsVillage() {
        val t1 = ChildSurveyEngine.normalizePersonToken("মো. করিম শেখ")
        val t2 = ChildSurveyEngine.normalizePersonToken("মো: করিম   শেখ")
        val t3 = ChildSurveyEngine.normalizePersonToken("মো,,,করিম-শেখ")
        val t4 = ChildSurveyEngine.normalizePersonToken("মোঃ করিম শেখ")
        assertEquals("করিমশেখ", t1)
        assertEquals(t1, t2)
        assertEquals(t1, t3)
        assertEquals(t1, t4)

        // Bengali vowel signs (matras) must remain distinct
        assertFalse(
            ChildSurveyEngine.normalizePersonToken("কামাল") ==
                ChildSurveyEngine.normalizePersonToken("কামিল")
        )

        val existingFormer = SurveyFormerStudent(
            id = "fs_match_1",
            name = "মোঃ তানভীর ইসলাম",
            fatherName = "মো. সোহেল শেখ",
            motherName = "মোছাঃ ফরিদা বেগম",
            village = "কটুরাকান্দি"
        )
        // Punctuation variants in Name + Father + Mother + Village must match cleanly
        val matched = ChildSurveyEngine.findMatchingFormerStudent(
            existing = listOf(existingFormer),
            name = "মো,,,তানভীর ইসলাম",
            fatherName = "মো: সোহেল শেখ",
            birthRegNo = "",
            motherName = "মোছা. ফরিদা বেগম",
            village = "কটুরাকান্দি"
        )
        assertNotNull(matched)
        assertEquals("fs_match_1", matched!!.id)

        // Different village must guard against false duplicate match
        val conflict = ChildSurveyEngine.findMatchingFormerStudent(
            existing = listOf(existingFormer),
            name = "তানভীর ইসলাম",
            fatherName = "সোহেল শেখ",
            birthRegNo = "",
            motherName = "ফরিদা বেগম",
            village = "বিলমান্দলা"
        )
        assertEquals(null, conflict)

        // Active student matching also matches Name+Father+Mother+Village across punctuation
        val activeStudent = Student(
            id = "st_nm_1",
            cls = 4,
            roll = 2,
            name = "মোছাঃ মিম আক্তার",
            guardian = "মো. হাবিব মিয়া",
            village = "হেলেঞ্চাহাটি",
            x = mapOf("MOTHER" to "মোছা. রিনা বেগম")
        )
        val activeMatch = ChildSurveyEngine.findCurrentActiveMatchForFormerImport(
            db = ChildSurveyDatabase(activeYear = 2026),
            targetSurveyYear = 2026,
            students = listOf(activeStudent),
            settings = DEFAULT_SETTINGS,
            name = "মোছা,,, মিম আক্তার",
            fatherName = "মোঃ হাবিব মিয়া",
            motherName = "রিনা বেগম",
            village = "হেলেঞ্চাহাটি"
        )
        assertNotNull(activeMatch)
        assertEquals("নাম, পিতা-মাতা ও গ্রাম মিলেছে", activeMatch!!.reasonBn)
    }

    @Test
    fun formerStudents_sessionOverrideCwsnAndManualRowExclusion() {
        val csv = """
            নাম,পিতার নাম,মাতার নাম,গ্রাম,মোবাইল,শ্রেণি,সেশন,বিশেষ চাহিদা
            রাকিবুল ইসলাম,মোঃ জসিম,সাবিনা বেগম,কটুরাকান্দি,01711000111,৫ম,2022,হ্যাঁ
            নুসরাত জাহান,মোঃ হালিম,রেহানা বেগম,কটুরাকান্দি,,,2021,না
            সাজিদুল হক,মোঃ মিজান,তাসলিমা বেগম,হেলেঞ্চাহাটি,01722000222,৩য়,,CWSN
        """.trimIndent()

        val analysis = ChildSurveyImportExport.analyzeFormerStudentDelimitedText(csv)
        val mappings = analysis.columns.map { it.detectedField }
        assertTrue(ChildSurveyImportExport.FormerImportField.SPECIAL_NEEDS in mappings)

        val previewAll = ChildSurveyImportExport.previewFormerStudentsImport(
            db = ChildSurveyDatabase(activeYear = 2026),
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = mappings,
            defaultExitYear = "2023-24",
            overrideExitYear = true,
            targetSurveyYear = 2026
        )
        assertEquals(3, previewAll.readyNewCount)
        assertEquals(3, previewAll.readyRows.size)
        // Row 2 has missing classLabel & mobile so it is flagged partial while rows 1 & 3 are full
        assertEquals(1, previewAll.partialCount)

        // User excludes the 2nd data row (sourceRowNumber = 3)
        val rowToExclude = previewAll.readyRows[1].sourceRowNumber
        val previewExcluded = ChildSurveyImportExport.previewFormerStudentsImport(
            db = ChildSurveyDatabase(activeYear = 2026),
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = mappings,
            defaultExitYear = "2023-24",
            overrideExitYear = true,
            targetSurveyYear = 2026,
            excludedRowNumbers = setOf(rowToExclude)
        )
        assertEquals(2, previewExcluded.readyNewCount)
        assertEquals(1, previewExcluded.excludedRows.size)
        assertEquals(1, previewExcluded.skippedExcludedCount)

        val outcome = ChildSurveyImportExport.importFormerStudentsWithMapping(
            db = ChildSurveyDatabase(activeYear = 2026),
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = mappings,
            defaultExitYear = "2023-24",
            overrideExitYear = true,
            targetSurveyYear = 2026,
            excludedRowNumbers = setOf(rowToExclude)
        )
        assertEquals(2, outcome.importedCount)
        assertEquals(2, outcome.updatedDb.formerStudents.size)
        assertTrue(outcome.updatedDb.formerStudents.none { it.name == "নুসরাত জাহান" })
        assertTrue(outcome.updatedDb.formerStudents.all { it.sessionLabel == "2023-24" && it.exitYear == "2023-24" })
        assertTrue(outcome.updatedDb.formerStudents.all { it.specialNeeds == SurveySpecialNeedsType.MILD_ELIGIBLE })
    }

    @Test
    fun guidePdfPayload_reportsTwoPagesWithValidA4Dimensions() {
        val payload = ChildSurveyGuidePdfPayload(
            surveyYear = 2026,
            settings = DEFAULT_SETTINGS
        )
        assertEquals(2, ChildSurveyGuidePdfGen.pageCount(payload))
        assertEquals(595, ChildSurveyGuidePdfGen.PAGE_W)
        assertEquals(842, ChildSurveyGuidePdfGen.PAGE_H)
        assertEquals(2026, payload.surveyYear)
    }

    @Test
    fun largeFormerImport_asyncChunkedPipeline_reportsProgressAndDeduplicatesFast() = runBlocking {
        // Seed 300 active enrolled students, 300 active survey children, and 300 existing former students
        val activeStudents = (1..300).map { i ->
            Student(
                id = "stu_$i",
                cls = ((i - 1) % 5) + 1,
                roll = i,
                name = "বর্তমান শিক্ষার্থী $i",
                village = "কটুরাকান্দি",
                x = mapOf("FATHER" to "পিতা $i", "MOTHER" to "মাতা $i")
            )
        }
        val activeSurveyChildren = (1..300).map { i ->
            SurveyChildRecord(
                id = "ch_$i",
                name = "জরিপ শিশু $i",
                fatherName = "জরিপ পিতা $i",
                motherName = "জরিপ মাতা $i",
                village = "হেলেঞ্চাহাটি",
                createdYear = 2026
            )
        }
        val activeSurveySnapshots = (1..300).map { i ->
            SurveyYearSnapshot(
                snapshotId = "snap_$i",
                childId = "ch_$i",
                surveyYear = 2026,
                educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                classLabel = "২য়"
            )
        }
        val existingFormer = (1..300).map { i ->
            SurveyFormerStudent(
                id = "frm_${i.toString().padStart(4, '0')}",
                name = "পুরোনো প্রাক্তন $i",
                fatherName = "পুরোনো পিতা $i",
                motherName = "পুরোনো মাতা $i",
                village = "কটুরাকান্দি",
                exitYear = "2022"
            )
        }
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            children = activeSurveyChildren,
            snapshots = activeSurveySnapshots,
            formerStudents = existingFormer
        )

        // Build 1,500 CSV rows:
        // - 1,490 brand new former students
        // - 3 within-file duplicates
        // - 3 matching active enrolled students (with honorific "মোঃ")
        // - 2 matching active survey children
        // - 2 matching existing former students
        val csvText = buildString {
            appendLine("নাম,পিতার নাম,মাতার নাম,গ্রাম,মোবাইল,শ্রেণি,সেশন,বিশেষ চাহিদা")
            for (i in 1..1490) {
                val cwsn = if (i % 50 == 0) "হ্যাঁ" else ""
                appendLine("প্রাক্তন ছাত্র $i,করিম $i,সালমা $i,কটুরাকান্দি,01711${i.toString().padStart(6, '0')},৫ম,2024,$cwsn")
            }
            // Within-file duplicates (first 3)
            for (i in 1..3) {
                appendLine("মোঃ প্রাক্তন ছাত্র $i,মোঃ করিম $i,মোছাঃ সালমা $i,কটুরাকান্দি,,৫ম,2024,")
            }
            // Active enrolled student duplicates
            for (i in 1..3) {
                appendLine("বর্তমান শিক্ষার্থী $i,পিতা $i,মাতা $i,কটুরাকান্দি,,৫ম,2025,")
            }
            // Active survey child duplicates
            for (i in 1..2) {
                appendLine("জরিপ শিশু $i,জরিপ পিতা $i,জরিপ মাতা $i,হেলেঞ্চাহাটি,,২য়,2025,")
            }
            // Existing former student duplicates
            for (i in 1..2) {
                appendLine("পুরোনো প্রাক্তন $i,পুরোনো পিতা $i,পুরোনো মাতা $i,কটুরাকান্দি,,৫ম,2022,")
            }
        }

        val startMs = System.currentTimeMillis()
        val analyzeSteps = mutableListOf<Pair<Int, Int>>()
        val analysis = ChildSurveyImportExport.analyzeFormerStudentDelimitedTextAsync(csvText) { done, total, _ ->
            analyzeSteps += done to total
        }
        assertEquals(1501, analysis.rows.size) // 1 header + 1500 data rows
        assertTrue(analyzeSteps.isNotEmpty())

        val mappings = analysis.columns.map { it.detectedField }
        val previewSteps = mutableListOf<Pair<Int, Int>>()
        val preview = ChildSurveyImportExport.previewFormerStudentsImportAsync(
            db = db,
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = mappings,
            sampleLimit = Int.MAX_VALUE,
            targetSurveyYear = 2026,
            students = activeStudents,
            settings = DEFAULT_SETTINGS,
            skipWithinFileDuplicates = true,
            skipExistingFormerDuplicates = true,
            skipCurrentActiveDuplicates = true,
            onProgress = { done, total, _ -> previewSteps += done to total }
        )
        assertEquals(1490, preview.readyNewCount)
        assertEquals(3, preview.skippedWithinFileDuplicateCount)
        assertEquals(5, preview.skippedCurrentActiveDuplicateCount)
        assertEquals(2, preview.skippedExistingFormerDuplicateCount)
        assertTrue(previewSteps.size >= 5) // Multiple chunk steps reported

        val importSteps = mutableListOf<Pair<Int, Int>>()
        val outcome = ChildSurveyImportExport.importFormerStudentsWithMappingAsync(
            db = db,
            rows = analysis.rows,
            hasHeaderRow = analysis.hasHeaderRow,
            headerRowIndex = analysis.headerRowIndex,
            columnMappings = mappings,
            targetSurveyYear = 2026,
            students = activeStudents,
            settings = DEFAULT_SETTINGS,
            skipWithinFileDuplicates = true,
            skipExistingFormerDuplicates = true,
            skipCurrentActiveDuplicates = true,
            onProgress = { done, total, _ -> importSteps += done to total }
        )
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals(1490, outcome.importedCount)
        assertEquals(300 + 1490, outcome.updatedDb.formerStudents.size)
        assertTrue("Expected fast indexed async import (< 4000ms), took ${elapsedMs}ms", elapsedMs < 4000L)
        assertTrue(importSteps.size >= 5)
        // Verify CWSN records preserved
        assertEquals(29, outcome.updatedDb.formerStudents.count { it.specialNeeds == SurveySpecialNeedsType.MILD_ELIGIBLE })
    }

    @Test
    fun findStudentMatches_projects2026SessionForwardTo2027AndHandlesClass5Graduation() {
        val settings2026 = DEFAULT_SETTINGS.copy(
            year = "২০২৬",
            school = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়"
        )
        val mujahid2026 = Student(
            id = "st_mujahid",
            cls = 2,
            roll = 3,
            name = "মুজাহিদ গাজী",
            guardian = "করিম গাজী",
            village = "কটুরাকান্দি",
            x = mapOf("DOB" to "01/01/2018", "GENDER" to "বালক")
        )
        val ilma2026 = Student(
            id = "st_ilma",
            cls = 5,
            roll = 3,
            name = "খাদিজা ইসলাম ইলমা",
            guardian = "রফিকুল ইসলাম",
            village = "কটুরাকান্দি",
            x = mapOf("DOB" to "01/01/2016", "GENDER" to "বালিকা")
        )

        val mujahidChild = SurveyChildRecord(
            id = "ch_mujahid",
            householdId = "hh1",
            name = "মুজাহিদ গাজী",
            fatherName = "করিম গাজী",
            dob = "01/01/2018",
            gender = SurveyGender.BOY,
            linkedStudentId = "st_mujahid"
        )
        val ilmaChild = SurveyChildRecord(
            id = "ch_ilma",
            householdId = "hh2",
            name = "খাদিজা ইসলাম ইলমা",
            fatherName = "রফিকুল ইসলাম",
            dob = "01/01/2016",
            gender = SurveyGender.GIRL,
            linkedStudentId = "st_ilma"
        )

        // Case 1: 2027 survey is already rolled over properly (Mujahid in 3rd Own School, Ilma in 6th Other School)
        val alignedDb2027 = ChildSurveyDatabase(
            activeYear = 2027,
            children = listOf(mujahidChild, ilmaChild),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_mujahid",
                    childId = "ch_mujahid",
                    surveyYear = 2027,
                    ageYearsOverride = 9,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2026.school,
                    classLabel = "৩য়",
                    rollNo = "5"
                ),
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_ilma",
                    childId = "ch_ilma",
                    surveyYear = 2027,
                    ageYearsOverride = 11,
                    educationStatus = SurveyEducationStatus.OTHER_SCHOOL,
                    institutionName = "স্থানীয় উচ্চ বিদ্যালয়",
                    classLabel = "৬ষ্ঠ",
                    rollNo = ""
                )
            )
        )
        val alignedMatches = ChildSurveyEngine.findStudentMatches(
            db = alignedDb2027,
            surveyYear = 2027,
            students = listOf(mujahid2026, ilma2026),
            settings = settings2026
        )
        assertEquals(2, alignedMatches.size)
        val mujahidAligned = alignedMatches.first { it.child.id == "ch_mujahid" }
        val ilmaAligned = alignedMatches.first { it.child.id == "ch_ilma" }
        assertEquals(1, mujahidAligned.yearDelta)
        assertEquals("৩য়", mujahidAligned.studentClassLabel)
        assertFalse(mujahidAligned.isPrimaryGraduatedInSurveyYear)
        assertFalse(mujahidAligned.hasClassChange)
        assertFalse(mujahidAligned.needsUpdate)

        assertEquals(1, ilmaAligned.yearDelta)
        assertEquals("৬ষ্ঠ", ilmaAligned.studentClassLabel)
        assertTrue(ilmaAligned.isPrimaryGraduatedInSurveyYear)
        assertFalse(ilmaAligned.hasClassChange)
        assertTrue(ilmaAligned.isStatusAlignedInSurvey)
        assertFalse(ilmaAligned.needsUpdate)

        // Case 2: 2027 survey still has stale 2026 classes -> batch apply promotes Mujahid to 3rd & Ilma to 6th OTHER_SCHOOL
        val staleDb2027 = ChildSurveyDatabase(
            activeYear = 2027,
            children = listOf(mujahidChild.copy(linkedStudentId = ""), ilmaChild.copy(linkedStudentId = "")),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_mujahid",
                    childId = "ch_mujahid",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    classLabel = "২য়",
                    rollNo = "9"
                ),
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_ilma",
                    childId = "ch_ilma",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2026.school,
                    classLabel = "৫ম",
                    rollNo = "3"
                )
            )
        )
        val staleMatches = ChildSurveyEngine.findStudentMatches(
            db = staleDb2027,
            surveyYear = 2027,
            students = listOf(mujahid2026, ilma2026),
            settings = settings2026
        )
        assertTrue(staleMatches.all { it.needsUpdate })

        val updatedDb = ChildSurveyEngine.applyBatchStudentMatchUpdates(
            db = staleDb2027,
            suggestions = staleMatches,
            surveyYear = 2027,
            settings = settings2026,
            updateClassAndRoll = true,
            updateAgeFromStudentDob = true
        )
        val updMujahidSnap = updatedDb.snapshots.first { it.childId == "ch_mujahid" && it.surveyYear == 2027 }
        val updIlmaSnap = updatedDb.snapshots.first { it.childId == "ch_ilma" && it.surveyYear == 2027 }
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, updMujahidSnap.educationStatus)
        assertEquals("৩য়", updMujahidSnap.classLabel)
        // Cross-year projection must not overwrite 2027 roll with 2026 roll 3
        assertEquals("9", updMujahidSnap.rollNo)

        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, updIlmaSnap.educationStatus)
        assertEquals("৬ষ্ঠ", updIlmaSnap.classLabel)
        assertEquals("", updIlmaSnap.institutionName)
        assertEquals("", updIlmaSnap.rollNo)

        // Case 3: Unlisted 2026 students added into 2027 survey get projected classes & Class 5 graduation status
        val (addedDb, addedCount) = ChildSurveyEngine.addBatchSchoolStudentsToSurvey(
            db = ChildSurveyDatabase(activeYear = 2027),
            studentsToAdd = listOf(mujahid2026, ilma2026),
            surveyYear = 2027,
            settings = settings2026,
            catchmentVillages = listOf("কটুরাকান্দি"),
            mode = ChildSurveyEngine.SurveyUnlistedBatchSourceMode.AUTO_BY_VILLAGE
        )
        assertEquals(2, addedCount)
        val addedMujahid = addedDb.children.first { it.linkedStudentId == "st_mujahid" }
        val addedIlma = addedDb.children.first { it.linkedStudentId == "st_ilma" }
        val addedMujahidSnap = addedDb.snapshots.first { it.childId == addedMujahid.id }
        val addedIlmaSnap = addedDb.snapshots.first { it.childId == addedIlma.id }
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, addedMujahidSnap.educationStatus)
        assertEquals("৩য়", addedMujahidSnap.classLabel)
        assertEquals("", addedMujahidSnap.rollNo)
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, addedIlmaSnap.educationStatus)
        assertEquals("৬ষ্ঠ", addedIlmaSnap.classLabel)
        assertEquals("", addedIlmaSnap.institutionName)
        assertEquals("", addedIlmaSnap.rollNo)
    }

    @Test
    fun findStudentMatches_prefersExactAcademicSessionOverProjectionWhenAvailable() {
        val settings2026 = DEFAULT_SETTINGS.copy(year = "২০২৬", school = "কটুরাকান্দি সপ্রাবি")
        val settings2027 = DEFAULT_SETTINGS.copy(year = "২০২৭", school = "কটুরাকান্দি সপ্রাবি")
        val mujahid2026 = Student(id = "st_m", cls = 2, roll = 3, name = "মুজাহিদ গাজী", guardian = "করিম গাজী")
        val mujahid2027 = Student(id = "st_m", cls = 3, roll = 1, name = "মুজাহিদ গাজী", guardian = "করিম গাজী")
        val session2027 = AcademicYearSession(
            year = "২০২৭",
            students = listOf(mujahid2027),
            settings = settings2027
        )
        val db = ChildSurveyDatabase(
            activeYear = 2027,
            children = listOf(
                SurveyChildRecord(
                    id = "ch_m",
                    name = "মুজাহিদ গাজী",
                    fatherName = "করিম গাজী",
                    linkedStudentId = "st_m"
                )
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_m",
                    childId = "ch_m",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    classLabel = "৩য়",
                    rollNo = "3"
                )
            )
        )
        val matches = ChildSurveyEngine.findStudentMatches(
            db = db,
            surveyYear = 2027,
            students = listOf(mujahid2026),
            settings = settings2026,
            academicSessions = listOf(session2027)
        )
        assertEquals(1, matches.size)
        val sg = matches.first()
        assertEquals(0, sg.yearDelta)
        assertEquals(2027, sg.sourceSessionYear)
        assertEquals(1, sg.student.roll)
        assertTrue(sg.hasClassChange) // exact 2027 session roll 1 differs from survey roll 3
    }

    @Test
    fun defaultConfig_usesJanFirstCutoffAndJsonRoundTripsOwnSchoolLevel() {
        val cfg2027 = SurveyYearConfig.defaultForYear(2027, DEFAULT_SETTINGS)
        assertEquals("01/01/2027", cfg2027.ageCutoffDate)
        assertEquals(SurveyOwnSchoolLevel.PRIMARY_5, cfg2027.ownSchoolLevel)

        val child = SurveyChildRecord(id = "ch_jan1", name = "নুসাইবা", dob = "01/01/2021")
        assertEquals(6, ChildSurveyEngine.resolveAgeYears(child, null, cfg2027.ageCutoffDate, 2027))

        val juniorDb = ChildSurveyDatabase(
            activeYear = 2027,
            yearConfigs = mapOf(
                2027 to cfg2027.copy(ownSchoolLevel = SurveyOwnSchoolLevel.JUNIOR_8)
            )
        )
        val roundTripped = ChildSurveyDatabase.fromJsonObject(juniorDb.toJsonObject())
        assertEquals("01/01/2027", roundTripped.yearConfigs[2027]?.ageCutoffDate)
        assertEquals(SurveyOwnSchoolLevel.JUNIOR_8, roundTripped.yearConfigs[2027]?.ownSchoolLevel)
    }

    @Test
    fun findStudentMatches_januaryPromotionAutoMarksRepeatersAndClearsPromoted() {
        val settings2027 = DEFAULT_SETTINGS.copy(year = "২০২৭", school = "কটুরাকান্দি সপ্রাবি")
        val repeaterStu = Student(
            id = "st_rep",
            cls = 3,
            roll = 4,
            name = "রিমন মিয়া",
            guardian = "রফিক মিয়া",
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_REPEATER)
        )
        val promotedStu = Student(
            id = "st_pro",
            cls = 4,
            roll = 2,
            name = "তানহা আক্তার",
            guardian = "কামাল মিয়া",
            x = mapOf(X_KEY_PROMO_STATUS to PROMO_STATUS_PROMOTED)
        )
        val db = ChildSurveyDatabase(
            activeYear = 2027,
            children = listOf(
                SurveyChildRecord(id = "ch_rep", name = "রিমন মিয়া", fatherName = "রফিক মিয়া", linkedStudentId = "st_rep"),
                SurveyChildRecord(id = "ch_pro", name = "তানহা আক্তার", fatherName = "কামাল মিয়া", linkedStudentId = "st_pro")
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_rep",
                    childId = "ch_rep",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2027.school,
                    classLabel = "৩য়",
                    rollNo = "4",
                    isRepeater = false
                ),
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_pro",
                    childId = "ch_pro",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2027.school,
                    classLabel = "৪র্থ",
                    rollNo = "2",
                    isRepeater = true,
                    classProgressionOverride = "same"
                )
            )
        )

        val matches = ChildSurveyEngine.findStudentMatches(
            db = db,
            surveyYear = 2027,
            students = listOf(repeaterStu, promotedStu),
            settings = settings2027
        )
        assertEquals(2, matches.size)
        val repMatch = matches.first { it.child.id == "ch_rep" }
        val proMatch = matches.first { it.child.id == "ch_pro" }
        assertTrue(repMatch.isRepeaterInSurveyYear)
        assertTrue(repMatch.hasRepeaterChange)
        assertTrue(repMatch.needsUpdate)

        assertFalse(proMatch.isRepeaterInSurveyYear)
        assertTrue(proMatch.hasRepeaterChange)
        assertTrue(proMatch.needsUpdate)

        val updated = ChildSurveyEngine.applyBatchStudentMatchUpdates(
            db = db,
            suggestions = matches,
            surveyYear = 2027,
            settings = settings2027,
            updateClassAndRoll = true,
            updateAgeFromStudentDob = true
        )
        val repSnap = updated.snapshots.first { it.childId == "ch_rep" && it.surveyYear == 2027 }
        val proSnap = updated.snapshots.first { it.childId == "ch_pro" && it.surveyYear == 2027 }
        assertTrue(repSnap.isRepeater)
        assertEquals("same", repSnap.classProgressionOverride)
        assertFalse(proSnap.isRepeater)
        assertEquals("", proSnap.classProgressionOverride)
    }

    @Test
    fun findStudentMatches_matches2026ArchivedAlumniNotIn2027ActiveRoster() {
        val settings2026 = DEFAULT_SETTINGS.copy(year = "২০২৬", school = "কটুরাকান্দি সপ্রাবি")
        val settings2027 = DEFAULT_SETTINGS.copy(year = "২০২৭", school = "কটুরাকান্দি সপ্রাবি")
        val active2027Student = Student(id = "st_mujahid", cls = 3, roll = 1, name = "মুজাহিদ গাজী", guardian = "করিম গাজী")
        val alumniIlma2026 = Student(
            id = "st_ilma",
            cls = 5,
            roll = 3,
            name = "খাদিজা ইসলাম ইলমা",
            guardian = "রফিকুল ইসলাম",
            x = mapOf("DOB" to "01/01/2016")
        )
        val session2026 = AcademicYearSession(
            year = "২০২৬",
            students = listOf(alumniIlma2026),
            settings = settings2026,
            archivedLeavers = listOf(
                ArchivedStudentRecord(
                    student = alumniIlma2026,
                    category = LeaverCategory.ALUMNI,
                    sourceCls = 5,
                    finalRoll = 3,
                    exitYear = "২০২৬"
                )
            )
        )
        val db2027 = ChildSurveyDatabase(
            activeYear = 2027,
            children = listOf(
                SurveyChildRecord(
                    id = "ch_ilma",
                    name = "খাদিজা ইসলাম ইলমা",
                    fatherName = "রফিকুল ইসলাম",
                    dob = "01/01/2016",
                    linkedStudentId = ""
                )
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_ilma",
                    childId = "ch_ilma",
                    surveyYear = 2027,
                    ageYearsOverride = 11,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2027.school,
                    classLabel = "৫ম",
                    rollNo = "3"
                )
            )
        )

        val matches = ChildSurveyEngine.findStudentMatches(
            db = db2027,
            surveyYear = 2027,
            students = listOf(active2027Student),
            settings = settings2027,
            academicSessions = listOf(session2026)
        )
        assertEquals(1, matches.size)
        val ilmaMatch = matches.first()
        assertTrue(ilmaMatch.isArchivedAlumniMatch)
        assertTrue(ilmaMatch.isPrimaryGraduatedInSurveyYear)
        assertEquals("৬ষ্ঠ", ilmaMatch.studentClassLabel)
        assertEquals(2026, ilmaMatch.sourceSessionYear)
        assertTrue(ilmaMatch.needsUpdate)

        val applied = ChildSurveyEngine.applyStudentMatchUpdate(
            db = db2027,
            suggestion = ilmaMatch,
            surveyYear = 2027,
            settings = settings2027,
            updateClassAndRoll = true,
            updateAgeFromStudentDob = true
        )
        val ilmaSnap = applied.snapshots.first { it.childId == "ch_ilma" && it.surveyYear == 2027 }
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, ilmaSnap.educationStatus)
        assertEquals("৬ষ্ঠ", ilmaSnap.classLabel)
        assertEquals("", ilmaSnap.institutionName)
        assertEquals("", ilmaSnap.rollNo)

        val recheck = ChildSurveyEngine.findStudentMatches(
            db = applied,
            surveyYear = 2027,
            students = listOf(active2027Student),
            settings = settings2027,
            academicSessions = listOf(session2026)
        )
        assertFalse(recheck.first().needsUpdate)
    }

    @Test
    fun ownSchoolLevelJunior8_keepsClasses6To8InOwnSchoolAndGraduatesAtClass9() {
        val settings2026 = DEFAULT_SETTINGS.copy(year = "২০২৬", school = "কটুরাকান্দি নিম্ন মাধ্যমিক")
        val cfg2027Junior8 = SurveyYearConfig.defaultForYear(2027, settings2026)
            .copy(ownSchoolLevel = SurveyOwnSchoolLevel.JUNIOR_8)

        val cls5Stu = Student(id = "st_5", cls = 5, roll = 2, name = "সায়েম", guardian = "আবুল")
        val cls8Stu = Student(id = "st_8", cls = 8, roll = 1, name = "মীম", guardian = "জামাল")

        val db = ChildSurveyDatabase(
            activeYear = 2027,
            children = listOf(
                SurveyChildRecord(id = "ch_5", name = "সায়েম", fatherName = "আবুল", linkedStudentId = "st_5"),
                SurveyChildRecord(id = "ch_8", name = "মীম", fatherName = "জামাল", linkedStudentId = "st_8")
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_5",
                    childId = "ch_5",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2026.school,
                    classLabel = "৫ম"
                ),
                SurveyYearSnapshot(
                    snapshotId = "2027_ch_8",
                    childId = "ch_8",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2026.school,
                    classLabel = "৮ম"
                )
            ),
            yearConfigs = mapOf(2027 to cfg2027Junior8)
        )

        val matches = ChildSurveyEngine.findStudentMatches(
            db = db,
            surveyYear = 2027,
            students = listOf(cls5Stu, cls8Stu),
            settings = settings2026
        )
        val m5 = matches.first { it.child.id == "ch_5" }
        val m8 = matches.first { it.child.id == "ch_8" }
        assertEquals("৬ষ্ঠ", m5.studentClassLabel)
        assertFalse(m5.isPrimaryGraduatedInSurveyYear)
        assertEquals("৯ম", m8.studentClassLabel)
        assertTrue(m8.isPrimaryGraduatedInSurveyYear)
        assertEquals(8, m8.terminalClassRank)

        val updated = ChildSurveyEngine.applyBatchStudentMatchUpdates(
            db = db,
            suggestions = matches,
            surveyYear = 2027,
            settings = settings2026,
            updateClassAndRoll = true,
            updateAgeFromStudentDob = true
        )
        val s5 = updated.snapshots.first { it.childId == "ch_5" }
        val s8 = updated.snapshots.first { it.childId == "ch_8" }
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, s5.educationStatus)
        assertEquals("৬ষ্ঠ", s5.classLabel)
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, s8.educationStatus)
        assertEquals("৯ম", s8.classLabel)
        assertEquals("", s8.institutionName)

        // Rollover under JUNIOR_8 keeps Class 5 -> Class 6 OWN_SCHOOL, graduates Class 8 -> Class 9 OTHER_SCHOOL
        val rolloverSourceDb = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(id = "r_5", name = "সায়েম"),
                SurveyChildRecord(id = "r_8", name = "মীম")
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2026_r_5",
                    childId = "r_5",
                    surveyYear = 2026,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2026.school,
                    classLabel = "৫ম"
                ),
                SurveyYearSnapshot(
                    snapshotId = "2026_r_8",
                    childId = "r_8",
                    surveyYear = 2026,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2026.school,
                    classLabel = "৮ম"
                )
            ),
            yearConfigs = mapOf(
                2026 to SurveyYearConfig.defaultForYear(2026, settings2026)
                    .copy(ownSchoolLevel = SurveyOwnSchoolLevel.JUNIOR_8),
                2027 to cfg2027Junior8
            )
        )
        val rollover = ChildSurveyEngine.rolloverFromYear(rolloverSourceDb, 2026, 2027, settings2026)
        val rSnaps = rollover.updatedDb.snapshots.filter { it.surveyYear == 2027 }.associateBy { it.childId }
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, rSnaps["r_5"]!!.educationStatus)
        assertEquals("৬ষ্ঠ", rSnaps["r_5"]!!.classLabel)
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, rSnaps["r_8"]!!.educationStatus)
        assertEquals("৯ম", rSnaps["r_8"]!!.classLabel)
        assertEquals("", rSnaps["r_8"]!!.institutionName)
    }

    @Test
    fun maxSurveyAgeConfig_roundTripsJsonWithFormerRestoreMetadata() {
        val defaultCfg = SurveyYearConfig.defaultForYear(2027, DEFAULT_SETTINGS)
        assertEquals(SurveyYearConfig.DEFAULT_MAX_SURVEY_AGE, defaultCfg.maxSurveyAge)
        assertEquals(15, defaultCfg.effectiveMaxSurveyAge())

        val customCfg = defaultCfg.copy(maxSurveyAge = 14)
        val parsedCfg = SurveyYearConfig.fromJsonObject(customCfg.toJsonObject())
        assertNotNull(parsedCfg)
        assertEquals(14, parsedCfg!!.maxSurveyAge)
        assertEquals(14, parsedCfg.effectiveMaxSurveyAge())

        val former = SurveyFormerStudent(
            id = "frm_meta_1",
            name = "আরিফ",
            sourceChildId = "srv_99",
            sourceHouseholdId = "hh_99",
            sourceEducationStatusId = SurveyEducationStatus.OWN_SCHOOL.id,
            sourceInstitutionName = "কটুরাকান্দি সপ্রাবি"
        )
        val parsedFormer = SurveyFormerStudent.fromJsonObject(former.toJsonObject())
        assertNotNull(parsedFormer)
        assertEquals("srv_99", parsedFormer!!.sourceChildId)
        assertEquals("hh_99", parsedFormer.sourceHouseholdId)
        assertEquals(SurveyEducationStatus.OWN_SCHOOL.id, parsedFormer.sourceEducationStatusId)
        assertEquals("কটুরাকান্দি সপ্রাবি", parsedFormer.sourceInstitutionName)
    }

    @Test
    fun rollover_movesOverAgeToFormerWithoutDeletingSourceHistory_andRestoreBringsBack() {
        val settings2027 = DEFAULT_SETTINGS.copy(year = "২০২৭", school = "কটুরাকান্দি সপ্রাবি")
        val hh = SurveyHousehold(id = "hh_age", headName = "মোঃ জব্বার", village = "কটুরাকান্দি")
        // On 01/01/2027: DOB 01/01/2011 -> 16 years (> maxSurveyAge 14)
        val olderChild = SurveyChildRecord(
            id = "srv_old",
            householdId = "hh_age",
            name = "ইমরান",
            fatherName = "মোঃ জব্বার",
            dob = "01/01/2011",
            gender = SurveyGender.BOY,
            linkedStudentId = "stu_old"
        )
        // On 01/01/2027: DOB 01/01/2016 -> 11 years (<= maxSurveyAge 14)
        val youngChild = SurveyChildRecord(
            id = "srv_young",
            householdId = "hh_age",
            name = "নুসরাত",
            fatherName = "মোঃ জব্বার",
            dob = "01/01/2016",
            gender = SurveyGender.GIRL
        )
        val snaps2026 = listOf(
            SurveyYearSnapshot(
                snapshotId = "2026_srv_old",
                childId = "srv_old",
                surveyYear = 2026,
                educationStatus = SurveyEducationStatus.OTHER_SCHOOL,
                institutionName = "কটুরাকান্দি উচ্চ বিদ্যালয়",
                classLabel = "৯ম",
                rollNo = "5"
            ),
            SurveyYearSnapshot(
                snapshotId = "2026_srv_young",
                childId = "srv_young",
                surveyYear = 2026,
                educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                institutionName = settings2027.school,
                classLabel = "৪র্থ",
                rollNo = "2"
            )
        )
        val cfg2027 = SurveyYearConfig.defaultForYear(2027, settings2027).copy(maxSurveyAge = 14)
        val db2026 = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(hh),
            children = listOf(olderChild, youngChild),
            snapshots = snaps2026,
            yearConfigs = mapOf(2027 to cfg2027)
        )

        val rollover = ChildSurveyEngine.rolloverFromYear(db2026, 2026, 2027, settings2027)
        assertEquals(1, rollover.carriedCount)
        assertEquals(1, rollover.movedToFormerCount)

        val rolledDb = rollover.updatedDb
        // 2027 snapshot only has youngChild
        val snaps2027 = rolledDb.snapshots.filter { it.surveyYear == 2027 }
        assertEquals(listOf("srv_young"), snaps2027.map { it.childId })
        // 2026 historical snapshot stays intact for both children
        assertEquals(2, rolledDb.snapshots.count { it.surveyYear == 2026 })

        // Former students contains olderChild with note & source metadata
        assertEquals(1, rolledDb.formerStudents.size)
        val archivedOld = rolledDb.formerStudents.first()
        assertEquals("ইমরান", archivedOld.name)
        assertTrue(archivedOld.currentStatusNote.contains("বয়সসীমা অতিক্রান্ত"))
        assertEquals("srv_old", archivedOld.sourceChildId)
        assertEquals("hh_age", archivedOld.sourceHouseholdId)
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL.id, archivedOld.sourceEducationStatusId)
        assertEquals("কটুরাকান্দি উচ্চ বিদ্যালয়", archivedOld.sourceInstitutionName)

        // findStudentMatches in 2027 must skip un-restored aged-out child even if linkedStudentId matches active list
        val activeStuOld = Student(
            id = "stu_old",
            cls = 5,
            roll = 1,
            name = "ইমরান",
            guardian = "মোঃ জব্বার",
            x = mapOf("DOB" to "01/01/2011")
        )
        val matchesBeforeRestore = ChildSurveyEngine.findStudentMatches(
            db = rolledDb,
            surveyYear = 2027,
            students = listOf(activeStuOld),
            settings = settings2027
        )
        assertTrue(matchesBeforeRestore.none { it.child.id == "srv_old" })

        // Restore olderChild back to 2027 survey
        val restoredDb = ChildSurveyEngine.restoreFormerStudentToSurvey(
            db = rolledDb,
            former = archivedOld,
            targetSurveyYear = 2027,
            settings = settings2027
        )
        assertTrue(restoredDb.formerStudents.isEmpty())
        val restoredSnap = restoredDb.snapshots.firstOrNull { it.childId == "srv_old" && it.surveyYear == 2027 }
        assertNotNull(restoredSnap)
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, restoredSnap!!.educationStatus)
        assertEquals("কটুরাকান্দি উচ্চ বিদ্যালয়", restoredSnap.institutionName)
        assertEquals("৯ম", restoredSnap.classLabel)

        // After restore, findStudentMatches can match the child again
        val matchesAfterRestore = ChildSurveyEngine.findStudentMatches(
            db = restoredDb,
            surveyYear = 2027,
            students = listOf(activeStuOld),
            settings = settings2027
        )
        assertTrue(matchesAfterRestore.any { it.child.id == "srv_old" })
    }

    @Test
    fun moveOverAgeSurveyChildrenToFormer_movesOnlyOverAgeInTargetYear() {
        val settings2027 = DEFAULT_SETTINGS.copy(year = "২০২৭", school = "কটুরাকান্দি সপ্রাবি")
        val hh = SurveyHousehold(id = "hh_m1", headName = "মোঃ রফিক", village = "কটুরাকান্দি")
        val overAgeChild = SurveyChildRecord(
            id = "srv_over",
            householdId = "hh_m1",
            name = "তারেক",
            fatherName = "মোঃ রফিক",
            dob = "01/01/2010", // 17 yrs on 01/01/2027
            gender = SurveyGender.BOY
        )
        val validChild = SurveyChildRecord(
            id = "srv_valid",
            householdId = "hh_m1",
            name = "মীম",
            fatherName = "মোঃ রফিক",
            dob = "01/01/2018", // 9 yrs on 01/01/2027
            gender = SurveyGender.GIRL
        )
        val cfg2027 = SurveyYearConfig.defaultForYear(2027, settings2027).copy(maxSurveyAge = 15)
        val db = ChildSurveyDatabase(
            activeYear = 2027,
            households = listOf(hh),
            children = listOf(overAgeChild, validChild),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2027_srv_over",
                    childId = "srv_over",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.DROPOUT
                ),
                SurveyYearSnapshot(
                    snapshotId = "2027_srv_valid",
                    childId = "srv_valid",
                    surveyYear = 2027,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = settings2027.school,
                    classLabel = "৪র্থ"
                )
            ),
            yearConfigs = mapOf(2027 to cfg2027)
        )

        val (updatedDb, movedCount) = ChildSurveyEngine.moveOverAgeSurveyChildrenToFormer(db, 2027, settings2027)
        assertEquals(1, movedCount)
        assertEquals(listOf("srv_valid"), updatedDb.snapshots.filter { it.surveyYear == 2027 }.map { it.childId })
        assertEquals(1, updatedDb.formerStudents.size)
        assertEquals("তারেক", updatedDb.formerStudents.first().name)
        assertTrue(updatedDb.formerStudents.first().currentStatusNote.contains("বয়সসীমা অতিক্রান্ত"))
        // Household stays because validChild still uses it
        assertEquals(1, updatedDb.households.size)
    }

    @Test
    fun filterItemsForTableCell_matchesExactCellCountsAcrossAllTables() {
        val hh = SurveyHousehold(id = "hh_cell", headName = "করিম", village = "কটুরাকান্দি")
        val children = listOf(
            // Age 5, pre-primary, boy, in-survey, own school
            SurveyChildRecord(id = "c1", householdId = "hh_cell", name = "আলিফ", dob = "01/05/2020", gender = SurveyGender.BOY),
            // Age 6, class 1, girl, in-survey, own school
            SurveyChildRecord(id = "c2", householdId = "hh_cell", name = "মীম", dob = "01/05/2019", gender = SurveyGender.GIRL),
            // Age 7, class 2, boy, outside survey, own school
            SurveyChildRecord(id = "c3", householdId = "hh_cell", name = "রাফি", dob = "01/05/2018", gender = SurveyGender.BOY),
            // Age 8, class 3, girl, in-survey, CWSN mild, own school
            SurveyChildRecord(id = "c4", householdId = "hh_cell", name = "তাসনিম", dob = "01/05/2017", gender = SurveyGender.GIRL, specialNeeds = SurveySpecialNeedsType.MILD_ELIGIBLE),
            // Age 16 (clamped to 15+), CWSN severe, in-survey, not enrolled
            SurveyChildRecord(id = "c5", householdId = "hh_cell", name = "সাকিব", dob = "01/05/2009", gender = SurveyGender.BOY, specialNeeds = SurveySpecialNeedsType.SEVERE_INELIGIBLE),
            // Age 9, other school, girl, in-survey
            SurveyChildRecord(id = "c6", householdId = "hh_cell", name = "নুসরাত", dob = "01/05/2016", gender = SurveyGender.GIRL),
            // Age 6, not enrolled, boy, in-survey
            SurveyChildRecord(id = "c7", householdId = "hh_cell", name = "রিয়াদ", dob = "01/05/2019", gender = SurveyGender.BOY),
            // Age 10, dropout, girl, in-survey
            SurveyChildRecord(id = "c8", householdId = "hh_cell", name = "সাদিয়া", dob = "01/05/2015", gender = SurveyGender.GIRL),
            // Age 2 (below 4, excluded from tables)
            SurveyChildRecord(id = "c9", householdId = "hh_cell", name = "ছোট্ট", dob = "01/05/2023", gender = SurveyGender.BOY)
        )
        val snaps = listOf(
            SurveyYearSnapshot("2026_c1", "c1", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "প্রাক-প্রাথমিক", enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c2", "c2", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "১ম", enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c3", "c3", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "২য়", enrollmentSource = SurveyEnrollmentSource.OUTSIDE_SURVEY),
            SurveyYearSnapshot("2026_c4", "c4", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "৩য়", enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c5", "c5", 2026, educationStatus = SurveyEducationStatus.NOT_ENROLLED, enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c6", "c6", 2026, educationStatus = SurveyEducationStatus.OTHER_SCHOOL, institutionName = "মাদ্রাসা", classLabel = "৪র্থ", enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c7", "c7", 2026, educationStatus = SurveyEducationStatus.NOT_ENROLLED, enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c8", "c8", 2026, educationStatus = SurveyEducationStatus.DROPOUT, enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY),
            SurveyYearSnapshot("2026_c9", "c9", 2026, educationStatus = SurveyEducationStatus.NOT_ENROLLED, enrollmentSource = SurveyEnrollmentSource.IN_CATCHMENT_SURVEY)
        )
        val cfg = SurveyYearConfig(surveyYear = 2026, ageCutoffDate = "31/12/2025")
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(hh),
            children = children,
            snapshots = snaps,
            yearConfigs = mapOf(2026 to cfg)
        )

        val resolved = ChildSurveyEngine.resolveItemsForYear(db, 2026, emptyList(), DEFAULT_SETTINGS)
        val tables = ChildSurveyEngine.computeSurveyTables(db, 2026, emptyList(), DEFAULT_SETTINGS)

        fun assertBgMatches(
            kind: SurveyTableDrilldownKind,
            ageYears: Int,
            colIndex: Int,
            expected: SurveyBgCount
        ) {
            assertEquals(
                "Boys mismatch kind=$kind age=$ageYears col=$colIndex",
                expected.boys,
                ChildSurveyEngine.filterItemsForTableCell(resolved, kind, ageYears, colIndex, SurveyTableDrilldownGender.BOYS).size
            )
            assertEquals(
                "Girls mismatch kind=$kind age=$ageYears col=$colIndex",
                expected.girls,
                ChildSurveyEngine.filterItemsForTableCell(resolved, kind, ageYears, colIndex, SurveyTableDrilldownGender.GIRLS).size
            )
            assertEquals(
                "Total mismatch kind=$kind age=$ageYears col=$colIndex",
                expected.total,
                ChildSurveyEngine.filterItemsForTableCell(resolved, kind, ageYears, colIndex, SurveyTableDrilldownGender.TOTAL).size
            )
        }

        (tables.table1Rows + tables.table1Total).forEach { r ->
            listOf(r.surveyedGeneral, r.prePrimary, r.cls1, r.cls2, r.cls3, r.cls4, r.cls5, r.total1To5)
                .forEachIndexed { colIdx, expected ->
                    assertBgMatches(SurveyTableDrilldownKind.TABLE_1, r.ageYears, colIdx, expected)
                }
        }
        (tables.table2Rows + tables.table2Total).forEach { r ->
            listOf(r.surveyedCwsn, r.mildEligible, r.severeIneligible, r.cls1, r.cls2, r.cls3, r.cls4, r.cls5, r.total1To5)
                .forEachIndexed { colIdx, expected ->
                    assertBgMatches(SurveyTableDrilldownKind.TABLE_2, r.ageYears, colIdx, expected)
                }
        }
        (tables.movementRows + tables.movementTotal).forEach { r ->
            listOf(r.surveyed, r.ownSchool, r.otherSchool, r.notEnrolled, r.dropoutThisYear, r.fromOutsideSurvey)
                .forEachIndexed { colIdx, expected ->
                    assertBgMatches(SurveyTableDrilldownKind.MOVEMENT, r.ageYears, colIdx, expected)
                }
        }
    }
}


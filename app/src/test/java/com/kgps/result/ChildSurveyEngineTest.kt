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
        assertEquals(5, nextSnaps["srv_10"]!!.ageYearsOverride)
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
}

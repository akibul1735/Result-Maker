package com.kgps.result

import com.kgps.result.ai.ExtractedBirthCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildSurveySmartAssistTest {

    @Test
    fun searchCandidates_matchesAnyField_andFormatsAppSheetLine() {
        val currentStu = Student(
            id = "stu_cur_1",
            cls = 5,
            roll = 3,
            name = "খাদিজা ইসলাম ইলমা",
            guardian = "মোঃ ইমরান গাজি",
            village = "কটুরাকান্দি",
            mobile = "01711002233",
            x = mapOf(
                "MOTHER" to "মোসাঃ চায়না খানম",
                "DOB" to "15/06/2016",
                "BRN" to "20162614210001234"
            )
        )
        val pastStu = Student(
            id = "stu_past_1",
            cls = 3,
            roll = 12,
            name = "মোঃ শারাফাত শেখ",
            guardian = "মোঃ রহিম শেখ",
            village = "বিলমান্দলা",
            mobile = "01812345678",
            x = mapOf("MOTHER" to "মোছাঃ আসমা বেগম", "DOB" to "10/01/2017")
        )
        val alumniStu = Student(
            id = "stu_alumni_1",
            cls = 5,
            roll = 1,
            name = "উম্মে হাসি",
            guardian = "মোঃ মোশারফ মোল্যা",
            village = "হেলেঞ্চাহাটি",
            x = mapOf("MOTHER" to "মোছাঃ ডলি বেগম", "DOB" to "02/03/2014")
        )
        val sessions = listOf(
            AcademicYearSession(
                year = "2025",
                students = listOf(pastStu),
                settings = DEFAULT_SETTINGS.copy(year = "2025"),
                archivedLeavers = listOf(
                    ArchivedStudentRecord(
                        student = alumniStu,
                        category = LeaverCategory.ALUMNI,
                        sourceCls = 5,
                        finalRoll = 1,
                        exitYear = "2025"
                    )
                )
            )
        )

        val candidates = ChildSurveySmartAssist.buildCrossSessionCandidates(
            db = ChildSurveyDatabase(activeYear = 2026),
            targetSurveyYear = 2026,
            currentStudents = listOf(currentStu),
            currentSettings = DEFAULT_SETTINGS.copy(year = "2026"),
            academicSessions = sessions
        )

        assertEquals(3, candidates.size)

        // Search by father name, village, mobile, BRN, and session year
        assertEquals("খাদিজা ইসলাম ইলমা", ChildSurveySmartAssist.searchCandidates(candidates, "ইমরান গাজি").first().name)
        assertEquals("খাদিজা ইসলাম ইলমা", ChildSurveySmartAssist.searchCandidates(candidates, "20162614210001234").first().name)
        assertEquals("মোঃ শারাফাত শেখ", ChildSurveySmartAssist.searchCandidates(candidates, "বিলমান্দলা").first().name)
        assertEquals("মোঃ শারাফাত শেখ", ChildSurveySmartAssist.searchCandidates(candidates, "01812345678").first().name)
        assertEquals("উম্মে হাসি", ChildSurveySmartAssist.searchCandidates(candidates, "প্রাক্তন").first().name)

        val cand = ChildSurveySmartAssist.searchCandidates(candidates, "খাদিজা").first()
        assertEquals("পিতা: মোঃ ইমরান গাজি | মাতা: মোসাঃ চায়না খানম", cand.suggestionParentRow())
        assertEquals("৫ম-২০২৬ | বয়স: ৯ | গ্রাম: কটুরাকান্দি", cand.suggestionMetaRow())
        assertEquals(
            "খাদিজা ইসলাম ইলমা\nপিতা: মোঃ ইমরান গাজি | মাতা: মোসাঃ চায়না খানম\n৫ম-২০২৬ | বয়স: ৯ | গ্রাম: কটুরাকান্দি",
            cand.formatSuggestionLine()
        )
    }

    @Test
    fun buildAutoFillPlan_excludesPastRollAndKeepsCleanName() {
        val pastCandidate = SurveyCrossSessionCandidate(
            key = "PAST_2025_stu_2",
            name = "মোছাঃ সামিয়া",
            fatherName = "মোঃ দিপান মল্লিক",
            motherName = "মোছাঃ পান্না বেগম",
            dob = "01/05/2016",
            village = "কটুরাকান্দি",
            classLabel = "৪র্থ",
            rollNo = "19",
            sessionYearLabel = "2025",
            sessionYearInt = 2025,
            sourceKind = SurveyCandidateSourceKind.PAST_SESSION_STUDENT
        )
        val plan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = pastCandidate,
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস",
            currentClassLabel = "",
            currentRollNo = "",
            currentStatus = SurveyEducationStatus.OWN_SCHOOL,
            currentInstitutionName = "",
            currentAttendsRegularly = "হ্যাঁ"
        )

        // Only clean name saved, next year class suggested, old roll NOT copied
        assertEquals("মোছাঃ সামিয়া", plan.name)
        assertEquals("৫ম", plan.classLabel)
        assertEquals("", plan.rollNo)
        assertNull(plan.ageYearsOverride) // DOB present -> calculated dynamically
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, plan.educationStatus)

        val alumniCandidate = pastCandidate.copy(
            classLabel = "৫ম",
            leaverCategory = LeaverCategory.ALUMNI,
            sourceKind = SurveyCandidateSourceKind.ARCHIVED_LEAVER
        )
        val alumniPlan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = alumniCandidate,
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস",
            currentClassLabel = "",
            currentRollNo = "",
            currentStatus = SurveyEducationStatus.OWN_SCHOOL,
            currentInstitutionName = "",
            currentAttendsRegularly = "হ্যাঁ"
        )
        assertEquals(SurveyEducationStatus.OTHER_SCHOOL, alumniPlan.educationStatus)
        assertEquals("৬ষ্ঠ", alumniPlan.classLabel)
        assertEquals("", alumniPlan.rollNo)
    }

    @Test
    fun fieldSuggestionsAndBirthCertPrefill_workProperly() {
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(
                SurveyHousehold(id = "hh1", headName = "মোঃ রহিম শেখ", village = "কটুরাকান্দি", union = "পলশা"),
                SurveyHousehold(id = "hh2", headName = "মোঃ করিম", village = "বিলমান্দলা", union = "পলশা")
            ),
            children = listOf(
                SurveyChildRecord(
                    id = "c1",
                    householdId = "hh1",
                    name = "আরিফ",
                    village = "কটুরাকান্দি",
                    post = "কটুরাকান্দি",
                    union = "পলশা"
                )
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2026_c1",
                    childId = "c1",
                    surveyYear = 2026,
                    educationStatus = SurveyEducationStatus.OTHER_SCHOOL,
                    institutionName = "নূরানী মাদ্রাসা",
                    dropoutReason = "আর্থিক সমস্যা",
                    remarks = "তথ্য যাচাইকৃত"
                )
            )
        )

        val sug = ChildSurveySmartAssist.buildFieldSuggestions(
            db = db,
            surveyYear = 2026,
            currentStudents = emptyList(),
            currentSettings = DEFAULT_SETTINGS,
            academicSessions = emptyList()
        )
        assertTrue(sug.villages.contains("কটুরাকান্দি"))
        assertTrue(sug.unions.contains("পলশা"))
        assertTrue(sug.posts.contains("কটুরাকান্দি"))
        assertTrue(sug.institutions.contains("নূরানী মাদ্রাসা"))
        assertTrue(sug.dropoutReasons.contains("আর্থিক সমস্যা"))
        assertTrue(sug.remarks.contains("তথ্য যাচাইকৃত"))
        assertTrue(sug.householdHeads.contains("মোঃ রহিম শেখ"))

        val cert = ExtractedBirthCertificate(
            birthRegNo = "20192614210009999",
            dob = "20/04/2019",
            sex = "পুরুষ",
            nameBn = "আয়ান আহমেদ",
            nameEn = "Ayan Ahmed",
            fatherBn = "তারেক আহমেদ",
            fatherEn = "Tarek Ahmed",
            motherBn = "নুসরাত জাহান",
            motherEn = "Nusrat Jahan",
            village = "কটুরাকান্দি",
            post = "কটুরাকান্দি",
            union = "পলশা",
            upazila = "বালিয়াকান্দি",
            district = "রাজবাড়ী"
        )
        val prefill = ChildSurveySmartAssist.fromExtractedBirthCert(cert, "ইসলাম", "01700112233", "stu_9")
        assertEquals("আয়ান আহমেদ", prefill.name)
        assertEquals("Ayan Ahmed", prefill.nameEn)
        assertEquals(SurveyGender.BOY, prefill.gender)
        assertEquals("20192614210009999", prefill.birthRegNo)
        assertEquals("stu_9", prefill.matchedStudentId)

        val record = SurveyChildRecord(
            id = "c_round",
            householdId = "hh1",
            name = prefill.name,
            nameEn = prefill.nameEn,
            fatherEn = prefill.fatherEn,
            motherEn = prefill.motherEn,
            post = prefill.post,
            union = prefill.union,
            upazila = prefill.upazila,
            district = prefill.district,
            birthPlace = "রাজবাড়ী"
        )
        val decoded = SurveyChildRecord.fromJsonObject(record.toJsonObject())
        assertNotNull(decoded)
        assertEquals("Ayan Ahmed", decoded!!.nameEn)
        assertEquals("পলশা", decoded.union)
        assertEquals("রাজবাড়ী", decoded.birthPlace)
    }

    @Test
    fun resolveSurveyAgeFieldState_handlesAutoFromDobAndManualFallback() {
        val autoState = com.kgps.result.ui.screens.resolveSurveyAgeFieldState(
            dobRaw = "15/06/2018",
            manualAgeText = "99",
            cutoffDateRaw = "31/12/2025",
            surveyYear = 2026
        )
        assertEquals(7, autoState.computedAgeYears)
        assertTrue(autoState.isAutoFromDob)
        assertEquals(bn("7"), autoState.fieldValueText)
        assertEquals("৩১/১২/২০২৫", autoState.cutoffDateDisplayBn)
        assertEquals("৩১/১২/২০২৫ কাটঅফ তারিখে বয়স: ৭ বছর ৬ মাস ১৬ দিন", autoState.summaryLineBn)

        val banglaDobState = com.kgps.result.ui.screens.resolveSurveyAgeFieldState(
            dobRaw = "১৫/০৬/২০১৮",
            manualAgeText = "",
            cutoffDateRaw = "01/01/2027",
            surveyYear = 2027
        )
        assertEquals(8, banglaDobState.computedAgeYears)
        assertTrue(banglaDobState.isAutoFromDob)
        assertEquals("০১/০১/২০২৭ কাটঅফ তারিখে বয়স: ৮ বছর ৬ মাস ১৭ দিন", banglaDobState.summaryLineBn)

        val manualState = com.kgps.result.ui.screens.resolveSurveyAgeFieldState(
            dobRaw = "",
            manualAgeText = "8",
            cutoffDateRaw = "31/12/2025",
            surveyYear = 2026
        )
        assertNull(manualState.computedAgeYears)
        assertTrue(!manualState.isAutoFromDob)
        assertEquals("8", manualState.fieldValueText)
        assertNull(manualState.summaryLineBn)
    }

    @Test
    fun autoStatusCatchmentAndRepeaterInference_workAsExpected() {
        // 1. Catchment village auto-classification
        val catchment = listOf("কটুরাকান্দি", "বিলমান্দলা")
        assertEquals(
            SurveyEnrollmentSource.IN_CATCHMENT_SURVEY,
            ChildSurveySmartAssist.resolveEnrollmentSourceForVillage("কটুরাকান্দি", catchment)
        )
        assertEquals(
            SurveyEnrollmentSource.OUTSIDE_SURVEY,
            ChildSurveySmartAssist.resolveEnrollmentSourceForVillage("হেলেঞ্চাহাটি", catchment)
        )
        assertEquals(
            SurveyEnrollmentSource.IN_CATCHMENT_SURVEY,
            ChildSurveySmartAssist.resolveEnrollmentSourceForVillage("যেকোনো গ্রাম", emptyList())
        )

        // 2. Education status auto-inference
        assertEquals(
            SurveyEducationStatus.OWN_SCHOOL,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                ownSchoolName = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                classLabel = "৩য়",
                dropoutReason = ""
            )
        )
        assertEquals(
            SurveyEducationStatus.OTHER_SCHOOL,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "নূরানী মাদ্রাসা",
                ownSchoolName = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                classLabel = "২য়",
                dropoutReason = ""
            )
        )
        assertEquals(
            SurveyEducationStatus.NOT_ENROLLED,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "",
                ownSchoolName = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                classLabel = "",
                dropoutReason = ""
            )
        )
        assertEquals(
            SurveyEducationStatus.DROPOUT,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "",
                ownSchoolName = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                classLabel = "",
                dropoutReason = "আর্থিক অসচ্ছলতা"
            )
        )
        assertEquals(
            SurveyEducationStatus.HOLD_OR_COMPLETED,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                ownSchoolName = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                classLabel = "Hold",
                dropoutReason = ""
            )
        )

        // 3. Repeater auto-inference from prior year snapshot & prior academic session
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(id = "c_rep", householdId = "hh1", name = "রিফাত", linkedStudentId = "stu_rep")
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2025_c_rep",
                    childId = "c_rep",
                    surveyYear = 2025,
                    classLabel = "৩য়"
                )
            )
        )
        assertTrue(
            ChildSurveySmartAssist.inferIsRepeater(
                db = db,
                childId = "c_rep",
                linkedStudentId = "stu_rep",
                targetSurveyYear = 2026,
                currentClassLabel = "৩য়"
            )
        )
        assertTrue(
            !ChildSurveySmartAssist.inferIsRepeater(
                db = db,
                childId = "c_rep",
                linkedStudentId = "stu_rep",
                targetSurveyYear = 2026,
                currentClassLabel = "৪র্থ"
            )
        )

        // 4. Common field defaults and upazila/district/birthPlace suggestions
        val suggestions = ChildSurveySmartAssist.buildFieldSuggestions(
            db = ChildSurveyDatabase(
                activeYear = 2026,
                children = listOf(
                    SurveyChildRecord(
                        id = "c1",
                        householdId = "hh1",
                        name = "সিয়াম",
                        post = "কটুরাকান্দি",
                        union = "গোপালপুর",
                        upazila = "আলফাডাঙ্গা",
                        district = "ফরিদপুর",
                        birthPlace = "ফরিদপুর"
                    )
                )
            ),
            surveyYear = 2026,
            currentStudents = emptyList(),
            currentSettings = DEFAULT_SETTINGS,
            academicSessions = emptyList()
        )
        assertEquals("কটুরাকান্দি", suggestions.defaultPost)
        assertEquals("গোপালপুর", suggestions.defaultUnion)
        assertEquals("আলফাডাঙ্গা", suggestions.defaultUpazila)
        assertEquals("ফরিদপুর", suggestions.defaultDistrict)
        assertTrue(suggestions.upazilas.contains("আলফাডাঙ্গা"))
        assertTrue(suggestions.districts.contains("ফরিদপুর"))
        assertTrue(suggestions.birthPlaces.contains("ফরিদপুর"))

        // 5. Village-specific address auto-fill across multiple villages
        val multiVillageDb = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(
                    id = "cv1",
                    householdId = "hh1",
                    name = "আরিফ",
                    village = "কটুরাকান্দি",
                    post = "কটুরাকান্দি",
                    union = "গোপালপুর",
                    upazila = "আলফাডাঙ্গা",
                    district = "ফরিদপুর"
                ),
                SurveyChildRecord(
                    id = "cv2",
                    householdId = "hh2",
                    name = "তাসনিম",
                    village = "বিলমান্দলা",
                    post = "বোয়ালমারী",
                    union = "পলশা",
                    upazila = "বোয়ালমারী",
                    district = "ফরিদপুর"
                )
            )
        )
        val multiSuggestions = ChildSurveySmartAssist.buildFieldSuggestions(
            db = multiVillageDb,
            surveyYear = 2026,
            currentStudents = emptyList(),
            currentSettings = DEFAULT_SETTINGS,
            academicSessions = emptyList()
        )
        val profileA = ChildSurveySmartAssist.resolveAddressForVillage("  কটুরাকান্দি ", multiSuggestions)
        assertNotNull(profileA)
        assertEquals("কটুরাকান্দি", profileA!!.post)
        assertEquals("গোপালপুর", profileA.union)
        assertEquals("আলফাডাঙ্গা", profileA.upazila)
        assertEquals("ফরিদপুর", profileA.district)

        val profileB = ChildSurveySmartAssist.resolveAddressForVillage("বিলমান্দলা", multiSuggestions)
        assertNotNull(profileB)
        assertEquals("বোয়ালমারী", profileB!!.post)
        assertEquals("পলশা", profileB.union)
        assertEquals("বোয়ালমারী", profileB.upazila)
        assertEquals("ফরিদপুর", profileB.district)
    }

    @Test
    fun duplicateDetection_andClassProgression_andCustomFieldsRoundTrip() {
        // 1. Custom fields, customValues & classProgressionOverride JSON round-trip
        val cfg = SurveyYearConfig(
            surveyYear = 2026,
            customFields = listOf(CustomFieldDef(key = "cf_nid", label = "অভিভাবকের এনআইডি"))
        )
        val decodedCfg = SurveyYearConfig.fromJsonObject(cfg.toJsonObject())
        assertNotNull(decodedCfg)
        assertEquals(1, decodedCfg!!.customFields.size)
        assertEquals("অভিভাবকের এনআইডি", decodedCfg.customFields.first().label)

        val childWithCustom = SurveyChildRecord(
            id = "c_dup_1",
            householdId = "hh1",
            name = "তানভীর হাসান",
            fatherName = "মোঃ কামাল হাসান",
            motherName = "মোছাঃ সালমা বেগম",
            dob = "12/04/2017",
            village = "কটুরাকান্দি",
            birthRegNo = "20172614210008877",
            customValues = mapOf("cf_nid" to "19852614210001122")
        )
        val decodedChild = SurveyChildRecord.fromJsonObject(childWithCustom.toJsonObject())
        assertNotNull(decodedChild)
        assertEquals("19852614210001122", decodedChild!!.customValues["cf_nid"])

        val snapWithProg = SurveyYearSnapshot(
            snapshotId = "2026_c_dup_1",
            childId = "c_dup_1",
            surveyYear = 2026,
            classLabel = "৩য়",
            classProgressionOverride = "promoted"
        )
        val decodedSnap = SurveyYearSnapshot.fromJsonObject(snapWithProg.toJsonObject())
        assertNotNull(decodedSnap)
        assertEquals("promoted", decodedSnap!!.classProgressionOverride)

        // 2. Duplicate prevention: BRN match & name+father match, exclude self, allow distinct sibling
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(childWithCustom),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2025_c_dup_1",
                    childId = "c_dup_1",
                    surveyYear = 2025,
                    classLabel = "২য়"
                )
            )
        )

        val dupByBrn = ChildSurveySmartAssist.findDuplicateChild(
            db = db,
            targetSurveyYear = 2026,
            excludeChildId = null,
            name = "ভিন্ন নাম",
            fatherName = "",
            motherName = "",
            dob = "",
            birthRegNo = "20172614210008877",
            village = ""
        )
        assertNotNull(dupByBrn)
        assertEquals("c_dup_1", dupByBrn!!.child.id)
        assertEquals("একই জন্মনিবন্ধন নম্বর (২০১৭২৬১৪২১০০০৮৮৭৭)", dupByBrn.reasonBn)

        val dupByNameFather = ChildSurveySmartAssist.findDuplicateChild(
            db = db,
            targetSurveyYear = 2026,
            excludeChildId = null,
            name = "তানভীর হাসান",
            fatherName = "মোঃ কামাল হাসান",
            motherName = "মোছাঃ সালমা বেগম",
            dob = "12/04/2017",
            birthRegNo = "",
            village = "কটুরাকান্দি"
        )
        assertNotNull(dupByNameFather)

        // Editing self should NOT trigger duplicate
        val selfEdit = ChildSurveySmartAssist.findDuplicateChild(
            db = db,
            targetSurveyYear = 2026,
            excludeChildId = "c_dup_1",
            name = "তানভীর হাসান",
            fatherName = "মোঃ কামাল হাসান",
            motherName = "",
            dob = "",
            birthRegNo = "20172614210008877",
            village = ""
        )
        assertNull(selfEdit)

        // Different mother / DOB under same father name is not blocked
        val differentChild = ChildSurveySmartAssist.findDuplicateChild(
            db = db,
            targetSurveyYear = 2026,
            excludeChildId = null,
            name = "তানভীর হাসান",
            fatherName = "মোঃ কামাল হাসান",
            motherName = "মোছাঃ রহিমা খাতুন",
            dob = "01/01/2019",
            birthRegNo = "",
            village = "কটুরাকান্দি"
        )
        assertNull(differentChild)

        // 3. Class progression resolution & manual override
        val promotedInfo = ChildSurveySmartAssist.resolveClassProgression(
            db = db,
            childId = "c_dup_1",
            linkedStudentId = "",
            targetSurveyYear = 2026,
            currentClassLabel = "৩য়"
        )
        assertEquals(SurveyClassProgressionStatus.PROMOTED, promotedInfo.status)
        assertEquals("২য়", promotedInfo.previousClassLabel)
        assertEquals("৩য়", promotedInfo.suggestedNextClassLabel)

        val sameInfo = ChildSurveySmartAssist.resolveClassProgression(
            db = db,
            childId = "c_dup_1",
            linkedStudentId = "",
            targetSurveyYear = 2026,
            currentClassLabel = "২য়"
        )
        assertEquals(SurveyClassProgressionStatus.SAME_CLASS, sameInfo.status)

        val manualPromoted = ChildSurveySmartAssist.resolveClassProgression(
            db = db,
            childId = "c_dup_1",
            linkedStudentId = "",
            targetSurveyYear = 2026,
            currentClassLabel = "২য়",
            manualOverride = "promoted"
        )
        assertEquals(SurveyClassProgressionStatus.PROMOTED, manualPromoted.status)

        val manualSame = ChildSurveySmartAssist.resolveClassProgression(
            db = db,
            childId = "c_dup_1",
            linkedStudentId = "",
            targetSurveyYear = 2026,
            currentClassLabel = "৩য়",
            manualOverride = "same"
        )
        assertEquals(SurveyClassProgressionStatus.SAME_CLASS, manualSame.status)
    }

    @Test
    fun siblingFamilyPrefill_copiesFamilyAndAddressWithoutPersonalFields() {
        val hh = SurveyHousehold(
            id = "hh_sib_1",
            houseNo = "৪২",
            headName = "মোঃ রফিকুল ইসলাম",
            village = "কটুরাকান্দি",
            union = "গোপালপুর",
            upazila = "আলফাডাঙ্গা",
            district = "ফরিদপুর",
            mobile = "01711223344",
            addressNote = "উত্তর পাড়া",
            totalFamilyMembers = 5
        )
        val firstChild = SurveyChildRecord(
            id = "c_sib_1",
            householdId = "hh_sib_1",
            name = "রাফিয়া ইসলাম",
            fatherName = "মোঃ রফিকুল ইসলাম",
            fatherEn = "Md. Rafiqul Islam",
            motherName = "মোছাঃ নাজমা বেগম",
            motherEn = "Mst. Nazma Begum",
            dob = "10/02/2018",
            birthRegNo = "20182614210004455",
            religion = "ইসলাম",
            village = "কটুরাকান্দি",
            post = "কটুরাকান্দি",
            union = "গোপালপুর",
            upazila = "আলফাডাঙ্গা",
            district = "ফরিদপুর",
            mobile = "01711223344"
        )

        // 1. From saved child + household (used by 'সংরক্ষণ ও ভাই/বোন' and card 'ভাই/বোন')
        val fromChild = ChildSurveySmartAssist.familyPrefillFromChild(firstChild, hh)
        assertEquals("রাফিয়া ইসলাম", fromChild.sourceChildName)
        assertEquals("মোঃ রফিকুল ইসলাম", fromChild.fatherName)
        assertEquals("মোছাঃ নাজমা বেগম", fromChild.motherName)
        assertEquals("01711223344", fromChild.mobile)
        assertEquals("কটুরাকান্দি", fromChild.village)
        assertEquals("গোপালপুর", fromChild.union)
        assertEquals("আলফাডাঙ্গা", fromChild.upazila)
        assertEquals("ফরিদপুর", fromChild.district)
        assertEquals("উত্তর পাড়া", fromChild.addressNote)
        assertEquals("hh_sib_1", fromChild.householdId)
        assertEquals("৪২", fromChild.householdNo)
        assertEquals(5, fromChild.householdMembers)

        // 2. From school student / alumni candidate (used by picker 'ভাই/বোন নিন')
        val candidate = SurveyCrossSessionCandidate(
            key = "CUR_2026_stu1",
            name = "সাদিকুর রহমান",
            fatherName = "মোঃ আতিকুর রহমান",
            motherName = "মোছাঃ শামীমা আক্তার",
            dob = "05/05/2016",
            village = "বিলমান্দলা",
            post = "বোয়ালমারী",
            union = "পলশা",
            upazila = "বোয়ালমারী",
            district = "ফরিদপুর",
            mobile = "01811009988",
            classLabel = "৫ম",
            sessionYearLabel = "2026",
            sessionYearInt = 2026,
            sourceKind = SurveyCandidateSourceKind.CURRENT_STUDENT
        )
        val fromCand = ChildSurveySmartAssist.familyPrefillFromCandidate(candidate)
        assertEquals("মোঃ আতিকুর রহমান", fromCand.fatherName)
        assertEquals("মোছাঃ শামীমা আক্তার", fromCand.motherName)
        assertEquals("বিলমান্দলা", fromCand.village)
        assertEquals("বোয়ালমারী", fromCand.post)
        assertEquals("01811009988", fromCand.mobile)
        assertTrue(fromCand.sourceLabelBn.contains("ভাই/বোন"))

        // 3. From household (used by Households tab 'এই খানায় শিশু যোগ')
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            households = listOf(hh),
            children = listOf(firstChild)
        )
        val fromHh = ChildSurveySmartAssist.familyPrefillFromHousehold(db, hh)
        assertEquals("মোঃ রফিকুল ইসলাম", fromHh.fatherName)
        assertEquals("মোছাঃ নাজমা বেগম", fromHh.motherName)
        assertEquals("hh_sib_1", fromHh.householdId)
        assertEquals(5, fromHh.householdMembers)
    }

    @Test
    fun ageBasedStatusInference_yearConfigRoundTrip_andPriorYearCarryOver_workCorrectly() {
        // 1. SurveyYearConfig ownSchoolName & targetAdmissionAges round-trip
        val cfg = SurveyYearConfig(
            surveyYear = 2026,
            ownSchoolName = "কেজিপিএস সরকারি প্রাথমিক বিদ্যালয়",
            targetAdmissionAges = listOf(5, 6, 4, 6)
        )
        val decodedCfg = SurveyYearConfig.fromJsonObject(cfg.toJsonObject())
        assertNotNull(decodedCfg)
        assertEquals("কেজিপিএস সরকারি প্রাথমিক বিদ্যালয়", decodedCfg!!.ownSchoolName)
        assertEquals(listOf(4, 5, 6), decodedCfg.effectiveAdmissionAges())

        val blankCfg = SurveyYearConfig(surveyYear = 2026, ownSchoolName = "")
        assertEquals(
            DEFAULT_SETTINGS.school,
            blankCfg.effectiveOwnSchoolName(DEFAULT_SETTINGS)
        )

        // 2. Age-based auto status inference when no institution is entered
        assertEquals(
            SurveyEducationStatus.NOT_ENROLLED,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "",
                ownSchoolName = "কেজিপিএস",
                classLabel = "",
                dropoutReason = "",
                ageYears = 5,
                admissionAges = listOf(4, 5, 6)
            )
        )
        assertEquals(
            SurveyEducationStatus.DROPOUT,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "",
                ownSchoolName = "কেজিপিএস",
                classLabel = "",
                dropoutReason = "",
                ageYears = 8,
                admissionAges = listOf(4, 5, 6)
            )
        )
        // Custom configured admission ages (e.g. only 5 and 6 -> age 4 outside becomes DROPOUT)
        assertEquals(
            SurveyEducationStatus.DROPOUT,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "",
                ownSchoolName = "কেজিপিএস",
                classLabel = "",
                dropoutReason = "",
                ageYears = 4,
                admissionAges = listOf(5, 6)
            )
        )
        // Own vs other school overrides age rule when institution is filled
        assertEquals(
            SurveyEducationStatus.OWN_SCHOOL,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "কেজিপিএস",
                ownSchoolName = "কেজিপিএস",
                classLabel = "১ম",
                dropoutReason = "",
                ageYears = 8,
                admissionAges = listOf(4, 5, 6)
            )
        )
        assertEquals(
            SurveyEducationStatus.OTHER_SCHOOL,
            ChildSurveySmartAssist.inferEducationStatus(
                institutionName = "মাদ্রাসা",
                ownSchoolName = "কেজিপিএস",
                classLabel = "১ম",
                dropoutReason = "",
                ageYears = 5,
                admissionAges = listOf(4, 5, 6)
            )
        )

        // 3. Multi-year class promotion and prior-year carry-over prefill
        assertEquals("৪র্থ", ChildSurveySmartAssist.promoteClassByYears("২য়", 2))
        assertEquals("৬ষ্ঠ", ChildSurveySmartAssist.promoteClassByYears("৪র্থ", 2))
        assertEquals("৭ম", ChildSurveySmartAssist.promoteClassByYears("৫ম", 2))

        val carryDb = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(id = "c_p1", householdId = "hh1", name = "রিমি"),
                SurveyChildRecord(id = "c_p2", householdId = "hh1", name = "সাকিব")
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2025_c_p1",
                    childId = "c_p1",
                    surveyYear = 2025,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = "কেজিপিএস",
                    classLabel = "৩য়"
                ),
                SurveyYearSnapshot(
                    snapshotId = "2025_c_p2",
                    childId = "c_p2",
                    surveyYear = 2025,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    institutionName = "কেজিপিএস",
                    classLabel = "৫ম"
                )
            )
        )
        val prefill1 = ChildSurveySmartAssist.resolvePriorYearPrefillForExistingChild(
            db = carryDb,
            child = carryDb.children[0],
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস"
        )
        assertNotNull(prefill1)
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, prefill1!!.status)
        assertEquals("৪র্থ", prefill1.classLabel)

        val prefill2 = ChildSurveySmartAssist.resolvePriorYearPrefillForExistingChild(
            db = carryDb,
            child = carryDb.children[1],
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস"
        )
        assertNotNull(prefill2)
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, prefill2!!.status)
        assertEquals("৬ষ্ঠ", prefill2.classLabel)
    }

    @Test
    fun classProgressionAcrossSessions_andFallbackPreviousClass_workCorrectly() {
        val pastStudent = Student(
            id = "stu_prev_2",
            cls = 2,
            roll = 4,
            name = "মাহমুদ হাসান",
            guardian = "মোঃ জসিম উদ্দিন",
            village = "কটুরাকান্দি",
            x = mapOf("MOTHER" to "মোছাঃ আমেনা বেগম")
        )
        val pastSession = AcademicYearSession(
            year = "2025",
            students = listOf(pastStudent),
            settings = DEFAULT_SETTINGS.copy(year = "2025", school = "কেজিপিএস")
        )
        val candidates = ChildSurveySmartAssist.buildCrossSessionCandidates(
            db = ChildSurveyDatabase(activeYear = 2026),
            targetSurveyYear = 2026,
            currentStudents = emptyList(),
            currentSettings = DEFAULT_SETTINGS.copy(year = "2026", school = "কেজিপিএস"),
            academicSessions = listOf(pastSession)
        )
        assertEquals(1, candidates.size)
        val plan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = candidates.first(),
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস",
            currentClassLabel = "",
            currentRollNo = "",
            currentStatus = SurveyEducationStatus.NOT_ENROLLED,
            currentInstitutionName = "",
            currentAttendsRegularly = ""
        )
        assertEquals("২য়", plan.previousClassLabel)
        assertEquals("৩য়", plan.classLabel)

        // Linked student resolution against academicSessions
        val progFromLinked = ChildSurveySmartAssist.resolveClassProgression(
            db = ChildSurveyDatabase(activeYear = 2026),
            childId = null,
            linkedStudentId = "stu_prev_2",
            targetSurveyYear = 2026,
            currentClassLabel = plan.classLabel,
            academicSessions = listOf(pastSession),
            settings = DEFAULT_SETTINGS
        )
        assertEquals(SurveyClassProgressionStatus.PROMOTED, progFromLinked.status)
        assertEquals("২য়", progFromLinked.previousClassLabel)
        assertEquals("৩য়", progFromLinked.suggestedNextClassLabel)

        // Name + Father fallback resolution against academicSessions
        val progFromNameFather = ChildSurveySmartAssist.resolveClassProgression(
            db = ChildSurveyDatabase(activeYear = 2026),
            childId = null,
            linkedStudentId = "",
            targetSurveyYear = 2026,
            currentClassLabel = "৩য়",
            academicSessions = listOf(pastSession),
            settings = DEFAULT_SETTINGS,
            childNameFallback = "মাহমুদ হাসান",
            fatherNameFallback = "মোঃ জসিম উদ্দিন"
        )
        assertEquals(SurveyClassProgressionStatus.PROMOTED, progFromNameFather.status)
        assertEquals("২য়", progFromNameFather.previousClassLabel)

        // Direct fallbackPreviousClassLabel (e.g. from candidate) when no db snapshot/session matches
        val progFromDirectFallback = ChildSurveySmartAssist.resolveClassProgression(
            db = ChildSurveyDatabase(activeYear = 2026),
            childId = null,
            linkedStudentId = "",
            targetSurveyYear = 2026,
            currentClassLabel = "৩য়",
            fallbackPreviousClassLabel = "২য়"
        )
        assertEquals(SurveyClassProgressionStatus.PROMOTED, progFromDirectFallback.status)
        assertEquals("২য়", progFromDirectFallback.previousClassLabel)
    }

    @Test
    fun buildAutoFillPlan_promotesCurrentStudentsToNextClass_evenInSameSessionYear() {
        val currentPrePrimary = Student(
            id = "stu_pp",
            cls = 0,
            roll = 1,
            name = "তাহমিদ",
            guardian = "মোঃ কামরুল",
            village = "কটুরাকান্দি"
        )
        val currentClass2 = Student(
            id = "stu_c2",
            cls = 2,
            roll = 5,
            name = "সাদিয়া",
            guardian = "মোঃ হারুন",
            village = "কটুরাকান্দি"
        )
        val currentClass5 = Student(
            id = "stu_c5",
            cls = 5,
            roll = 2,
            name = "রিয়াদ",
            guardian = "মোঃ জাকির",
            village = "কটুরাকান্দি"
        )
        val pastClass1ForSadia = Student(
            id = "stu_c2",
            cls = 1,
            roll = 7,
            name = "সাদিয়া",
            guardian = "মোঃ হারুন",
            village = "কটুরাকান্দি"
        )
        val pastSession = AcademicYearSession(
            year = "২০২৫",
            students = listOf(pastClass1ForSadia),
            settings = DEFAULT_SETTINGS.copy(year = "২০২৫", school = "কেজিপিএস")
        )
        val candidates = ChildSurveySmartAssist.buildCrossSessionCandidates(
            db = ChildSurveyDatabase(activeYear = 2026),
            targetSurveyYear = 2026,
            currentStudents = listOf(currentPrePrimary, currentClass2, currentClass5),
            currentSettings = DEFAULT_SETTINGS.copy(year = "২০২৬", school = "কেজিপিএস"),
            academicSessions = listOf(pastSession)
        )

        val ppCand = candidates.first { it.linkedStudentId == "stu_pp" }
        val ppPlan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = ppCand,
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস",
            currentClassLabel = "",
            currentRollNo = "",
            currentStatus = SurveyEducationStatus.NOT_ENROLLED,
            currentInstitutionName = "",
            currentAttendsRegularly = ""
        )
        assertEquals("প্রাক-প্রাথমিক", ppPlan.previousClassLabel)
        assertEquals("১ম", ppPlan.classLabel)
        assertEquals("", ppPlan.rollNo)
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, ppPlan.educationStatus)

        val c2Cand = candidates.first { it.linkedStudentId == "stu_c2" }
        val c2Plan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = c2Cand,
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস",
            currentClassLabel = "",
            currentRollNo = "",
            currentStatus = SurveyEducationStatus.NOT_ENROLLED,
            currentInstitutionName = "",
            currentAttendsRegularly = ""
        )
        assertEquals("২য়", c2Plan.previousClassLabel)
        assertEquals("৩য়", c2Plan.classLabel)
        assertEquals("", c2Plan.rollNo)
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, c2Plan.educationStatus)

        val prog = ChildSurveySmartAssist.resolveClassProgression(
            db = ChildSurveyDatabase(activeYear = 2026),
            childId = null,
            linkedStudentId = "stu_c2",
            targetSurveyYear = 2026,
            currentClassLabel = c2Plan.classLabel,
            academicSessions = listOf(pastSession),
            settings = DEFAULT_SETTINGS.copy(year = "২০২৬", school = "কেজিপিএস"),
            fallbackPreviousClassLabel = c2Plan.previousClassLabel
        )
        assertEquals(SurveyClassProgressionStatus.PROMOTED, prog.status)
        assertEquals("২য়", prog.previousClassLabel)
        assertEquals("৩য়", prog.suggestedNextClassLabel)

        val c5Cand = candidates.first { it.linkedStudentId == "stu_c5" }
        val c5Plan = ChildSurveySmartAssist.buildAutoFillPlan(
            candidate = c5Cand,
            targetSurveyYear = 2026,
            ownSchoolName = "কেজিপিএস",
            currentClassLabel = "",
            currentRollNo = "",
            currentStatus = SurveyEducationStatus.NOT_ENROLLED,
            currentInstitutionName = "",
            currentAttendsRegularly = ""
        )
        assertEquals("৫ম", c5Plan.previousClassLabel)
        assertEquals("৬ষ্ঠ", c5Plan.classLabel)
        assertEquals(SurveyEducationStatus.OWN_SCHOOL, c5Plan.educationStatus)
    }

    @Test
    fun inferGenderFromName_detectsBengaliAndEnglishGenderCues() {
        assertEquals(SurveyGender.BOY, ChildSurveySmartAssist.inferGenderFromName("মোঃ সাকিব হোসেন"))
        assertEquals(SurveyGender.BOY, ChildSurveySmartAssist.inferGenderFromName("তানভীর হাসান"))
        assertEquals(SurveyGender.BOY, ChildSurveySmartAssist.inferGenderFromName("শ্রী সুমন কুমার দাস"))
        assertEquals(SurveyGender.BOY, ChildSurveySmartAssist.inferGenderFromName("", "Md. Rakibul Islam"))

        assertEquals(SurveyGender.GIRL, ChildSurveySmartAssist.inferGenderFromName("মোছাঃ খাদিজা আক্তার"))
        assertEquals(SurveyGender.GIRL, ChildSurveySmartAssist.inferGenderFromName("খাদিজা ইসলাম ইলমা"))
        assertEquals(SurveyGender.GIRL, ChildSurveySmartAssist.inferGenderFromName("শ্রীমতী অনন্যা রানী"))
        assertEquals(SurveyGender.GIRL, ChildSurveySmartAssist.inferGenderFromName("", "Mst. Nusrat Jahan"))

        assertEquals(SurveyGender.UNKNOWN, ChildSurveySmartAssist.inferGenderFromName("কিরণ মণ্ডল"))
        assertEquals(SurveyGender.UNKNOWN, ChildSurveySmartAssist.inferGenderFromName(""))
    }

    @Test
    fun surveyTablesGridBuilders_preserveSeparateBoysAndGirlsCounts() {
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(
                    id = "g_b1",
                    name = "আরিফ",
                    dob = "10/05/2019",
                    gender = SurveyGender.BOY,
                    specialNeeds = SurveySpecialNeedsType.NONE
                ),
                SurveyChildRecord(
                    id = "g_g1",
                    name = "সাদিয়া",
                    dob = "10/05/2019",
                    gender = SurveyGender.GIRL,
                    specialNeeds = SurveySpecialNeedsType.NONE
                ),
                SurveyChildRecord(
                    id = "g_cwsn",
                    name = "রহিম",
                    dob = "10/05/2018",
                    gender = SurveyGender.BOY,
                    specialNeeds = SurveySpecialNeedsType.MILD_ELIGIBLE
                )
            ),
            snapshots = listOf(
                SurveyYearSnapshot("2026_g_b1", "g_b1", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "১ম"),
                SurveyYearSnapshot("2026_g_g1", "g_g1", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "১ম"),
                SurveyYearSnapshot("2026_g_cwsn", "g_cwsn", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "২য়")
            )
        )
        val tables = ChildSurveyEngine.computeSurveyTables(db, 2026, emptyList(), DEFAULT_SETTINGS, emptyList())

        val t1Cols = com.kgps.result.ui.screens.buildTable1GridColumns()
        val t1Rows = com.kgps.result.ui.screens.buildTable1GridRows(tables)
        assertEquals(8, t1Cols.size)
        assertEquals(tables.table1Rows.size + 1, t1Rows.size)
        val t1TotalRow = t1Rows.last()
        assertTrue(t1TotalRow.isTotalRow)
        assertEquals("মোট", t1TotalRow.ageLabel)
        assertEquals(1, t1TotalRow.cells[0].boys)
        assertEquals(1, t1TotalRow.cells[0].girls)
        assertEquals(2, t1TotalRow.cells[0].total)

        val t2Cols = com.kgps.result.ui.screens.buildTable2GridColumns()
        val t2Rows = com.kgps.result.ui.screens.buildTable2GridRows(tables)
        assertEquals(9, t2Cols.size)
        val t2TotalRow = t2Rows.last()
        assertEquals(1, t2TotalRow.cells[0].boys)
        assertEquals(0, t2TotalRow.cells[0].girls)
        assertEquals(1, t2TotalRow.cells[1].boys)

        val mvCols = com.kgps.result.ui.screens.buildMovementGridColumns()
        val mvRows = com.kgps.result.ui.screens.buildMovementGridRows(tables)
        assertEquals(6, mvCols.size)
        val mvTotalRow = mvRows.last()
        assertEquals(2, mvTotalRow.cells[0].boys)
        assertEquals(1, mvTotalRow.cells[0].girls)
        assertEquals(3, mvTotalRow.cells[0].total)
    }

    @Test
    fun buildSurveyBreakdownGroups_supportsAllDimensionsWithAccurateCounts() {
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(
                    id = "bd_1",
                    name = "আরিফ",
                    dob = "10/05/2019",
                    gender = SurveyGender.BOY,
                    religion = "ইসলাম",
                    village = "কটুরাকান্দি"
                ),
                SurveyChildRecord(
                    id = "bd_2",
                    name = "সাদিয়া",
                    dob = "10/05/2019",
                    gender = SurveyGender.GIRL,
                    religion = "ইসলাম",
                    village = "কটুরাকান্দি"
                ),
                SurveyChildRecord(
                    id = "bd_3",
                    name = "অমিত",
                    dob = "10/05/2021",
                    gender = SurveyGender.BOY,
                    religion = "হিন্দু",
                    village = "বিলমান্দলা"
                ),
                SurveyChildRecord(
                    id = "bd_4",
                    name = "তুলি",
                    dob = "",
                    gender = SurveyGender.GIRL,
                    religion = "হিন্দু",
                    village = ""
                )
            ),
            snapshots = listOf(
                SurveyYearSnapshot("2026_bd_1", "bd_1", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "১ম"),
                SurveyYearSnapshot("2026_bd_2", "bd_2", 2026, educationStatus = SurveyEducationStatus.OTHER_SCHOOL, institutionName = "নূরানী মাদ্রাসা", classLabel = "২য়"),
                SurveyYearSnapshot("2026_bd_3", "bd_3", 2026, educationStatus = SurveyEducationStatus.OWN_SCHOOL, classLabel = "প্রাক-প্রাথমিক"),
                SurveyYearSnapshot("2026_bd_4", "bd_4", 2026, educationStatus = SurveyEducationStatus.NOT_ENROLLED, classLabel = "")
            )
        )
        val resolved = ChildSurveyEngine.resolveItemsForYear(db, 2026, emptyList(), DEFAULT_SETTINGS)
        val activeItems = resolved.filter { it.snapshot.educationStatus != SurveyEducationStatus.HOLD_OR_COMPLETED }
        val institutions = ChildSurveyEngine.groupByInstitution(activeItems, DEFAULT_SETTINGS.school)

        val byInst = com.kgps.result.ui.screens.buildSurveyBreakdownGroups(
            items = activeItems,
            dimension = com.kgps.result.ui.screens.SurveyBreakdownDimension.INSTITUTION,
            institutions = institutions
        )
        assertEquals(3, byInst.size)

        val byClass = com.kgps.result.ui.screens.buildSurveyBreakdownGroups(
            items = activeItems,
            dimension = com.kgps.result.ui.screens.SurveyBreakdownDimension.CLASS,
            institutions = institutions
        )
        assertEquals(listOf("প্রাক-প্রাথমিক", "১ম শ্রেণি", "২য় শ্রেণি", "অভর্তি (শ্রেণি প্রযোজ্য নয়)"), byClass.map { it.title })

        val byStatus = com.kgps.result.ui.screens.buildSurveyBreakdownGroups(
            items = activeItems,
            dimension = com.kgps.result.ui.screens.SurveyBreakdownDimension.STATUS,
            institutions = institutions
        )
        assertEquals(3, byStatus.size)
        assertEquals(2, byStatus.first().total)

        val byVillage = com.kgps.result.ui.screens.buildSurveyBreakdownGroups(
            items = activeItems,
            dimension = com.kgps.result.ui.screens.SurveyBreakdownDimension.VILLAGE,
            institutions = institutions
        )
        assertEquals("কটুরাকান্দি", byVillage.first().title)
        assertEquals(1, byVillage.first().boys)
        assertEquals(1, byVillage.first().girls)
        assertTrue(byVillage.any { it.title == "অনির্ধারিত গ্রাম" })

        val byAge = com.kgps.result.ui.screens.buildSurveyBreakdownGroups(
            items = activeItems,
            dimension = com.kgps.result.ui.screens.SurveyBreakdownDimension.AGE,
            institutions = institutions
        )
        assertEquals("বয়স / জন্মতারিখ অজানা", byAge.last().title)

        val byGender = com.kgps.result.ui.screens.buildSurveyBreakdownGroups(
            items = activeItems,
            dimension = com.kgps.result.ui.screens.SurveyBreakdownDimension.GENDER,
            institutions = institutions
        )
        assertEquals(2, byGender.size)
        assertEquals(2, byGender.first { it.title == "বালক" }.total)
        assertEquals(2, byGender.first { it.title == "বালিকা" }.total)

        val byReligion = com.kgps.result.ui.screens.buildSurveyBreakdownGroups(
            items = activeItems,
            dimension = com.kgps.result.ui.screens.SurveyBreakdownDimension.RELIGION,
            institutions = institutions
        )
        assertEquals(2, byReligion.size)
    }

    @Test
    fun matchAndPrefillHelpers_handleBatchRelinkUnlinkAndUnlistedModes() {
        val settings = DEFAULT_SETTINGS.copy(school = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়")
        val catchment = listOf("কটুরাকান্দি", "বিলমান্দলা")

        assertEquals(
            SurveyEnrollmentSource.IN_CATCHMENT_SURVEY,
            ChildSurveyEngine.resolveCatchmentEnrollmentSource(" কটুরাকান্দি ", catchment)
        )
        assertEquals(
            SurveyEnrollmentSource.OUTSIDE_SURVEY,
            ChildSurveyEngine.resolveCatchmentEnrollmentSource("হেলেঞ্চাহাটি", catchment)
        )
        assertEquals(
            SurveyEnrollmentSource.IN_CATCHMENT_SURVEY,
            ChildSurveyEngine.resolveCatchmentEnrollmentSource("যেকোনো গ্রাম", emptyList())
        )

        val stu1 = Student(
            id = "stu_m1",
            cls = 3,
            roll = 5,
            name = "তানভীর শেখ",
            guardian = "সোহেল শেখ",
            village = "কটুরাকান্দি",
            mobile = "01711000001",
            x = mapOf("DOB" to "10/04/2017", "GENDER" to "বালক", "BRN" to "20172614210001234")
        )
        val stu2 = Student(
            id = "stu_m2",
            cls = 4,
            roll = 9,
            name = "তাসনিম আক্তার",
            guardian = "রফিক মিয়া",
            village = "হেলেঞ্চাহাটি",
            mobile = "01711000002",
            x = mapOf("DOB" to "15/06/2016", "GENDER" to "বালিকা")
        )

        val prefill = ChildSurveySmartAssist.prefillFromStudent(stu1, settings)
        assertEquals("তানভীর শেখ", prefill.name)
        assertEquals("সোহেল শেখ", prefill.fatherName)
        assertEquals("10/04/2017", prefill.dob)
        assertEquals("20172614210001234", prefill.birthRegNo)
        assertEquals(SurveyGender.BOY, prefill.gender)
        assertEquals("কটুরাকান্দি", prefill.village)
        assertEquals("stu_m1", prefill.matchedStudentId)

        val initialDb = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(
                SurveyChildRecord(
                    id = "c_m1",
                    householdId = "hh1",
                    name = "তানভীর শেখ",
                    fatherName = "সোহেল শেখ",
                    village = "কটুরাকান্দি",
                    dob = "10/04/2017",
                    gender = SurveyGender.BOY
                )
            ),
            snapshots = listOf(
                SurveyYearSnapshot(
                    snapshotId = "2026_c_m1",
                    childId = "c_m1",
                    surveyYear = 2026,
                    educationStatus = SurveyEducationStatus.OWN_SCHOOL,
                    classLabel = "২য়",
                    rollNo = "12"
                )
            )
        )

        val suggestions = ChildSurveyEngine.findStudentMatches(initialDb, 2026, listOf(stu1), settings)
        assertEquals(1, suggestions.size)

        val batchMatchedDb = ChildSurveyEngine.applyBatchStudentMatchUpdates(
            db = initialDb,
            suggestions = suggestions,
            surveyYear = 2026,
            settings = settings,
            updateClassAndRoll = true,
            updateAgeFromStudentDob = true
        )
        assertEquals("stu_m1", batchMatchedDb.children.first().linkedStudentId)
        assertEquals("৩য়", batchMatchedDb.snapshots.first().classLabel)
        assertEquals("5", batchMatchedDb.snapshots.first().rollNo)

        // Relink to another student
        val relinkedDb = ChildSurveyEngine.updateChildStudentLink(
            db = batchMatchedDb,
            childId = "c_m1",
            newStudent = stu2,
            surveyYear = 2026,
            settings = settings
        )
        assertEquals("stu_m2", relinkedDb.children.first().linkedStudentId)
        assertEquals("৪র্থ", relinkedDb.snapshots.first().classLabel)
        assertEquals("9", relinkedDb.snapshots.first().rollNo)

        // Unlink wrong match
        val unlinkedDb = ChildSurveyEngine.updateChildStudentLink(
            db = relinkedDb,
            childId = "c_m1",
            newStudent = null,
            surveyYear = 2026,
            settings = settings
        )
        assertEquals("", unlinkedDb.children.first().linkedStudentId)

        // Batch add unlisted students across all 3 source modes
        val emptyDb = ChildSurveyDatabase(activeYear = 2026)
        val (autoAddedDb, autoAddedCount) = ChildSurveyEngine.addBatchSchoolStudentsToSurvey(
            db = emptyDb,
            studentsToAdd = listOf(stu1, stu2),
            surveyYear = 2026,
            settings = settings,
            catchmentVillages = catchment,
            mode = ChildSurveyEngine.SurveyUnlistedBatchSourceMode.AUTO_BY_VILLAGE
        )
        assertEquals(2, autoAddedCount)
        assertEquals(2, autoAddedDb.children.size)
        val c1 = autoAddedDb.children.first { it.linkedStudentId == "stu_m1" }
        val c2 = autoAddedDb.children.first { it.linkedStudentId == "stu_m2" }
        val s1 = autoAddedDb.snapshots.first { it.childId == c1.id }
        val s2 = autoAddedDb.snapshots.first { it.childId == c2.id }
        assertEquals(SurveyEnrollmentSource.IN_CATCHMENT_SURVEY, s1.enrollmentSource)
        assertEquals(SurveyEnrollmentSource.OUTSIDE_SURVEY, s2.enrollmentSource)

        val (allInDb, _) = ChildSurveyEngine.addBatchSchoolStudentsToSurvey(
            db = emptyDb,
            studentsToAdd = listOf(stu1, stu2),
            surveyYear = 2026,
            settings = settings,
            catchmentVillages = catchment,
            mode = ChildSurveyEngine.SurveyUnlistedBatchSourceMode.ALL_IN_CATCHMENT
        )
        assertTrue(allInDb.snapshots.all { it.enrollmentSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY })

        val (allOutDb, _) = ChildSurveyEngine.addBatchSchoolStudentsToSurvey(
            db = emptyDb,
            studentsToAdd = listOf(stu1, stu2),
            surveyYear = 2026,
            settings = settings,
            catchmentVillages = catchment,
            mode = ChildSurveyEngine.SurveyUnlistedBatchSourceMode.ALL_OUTSIDE
        )
        assertTrue(allOutDb.snapshots.all { it.enrollmentSource == SurveyEnrollmentSource.OUTSIDE_SURVEY })
    }

    @Test
    fun buildMatchReasonDisplay_explainsWhyMatchIsShownInPlainBangla() {
        val settings = DEFAULT_SETTINGS.copy(school = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়")
        val stu = Student(
            id = "stu_ex1",
            cls = 3,
            roll = 5,
            name = "তানভীর শেখ",
            guardian = "সোহেল শেখ",
            village = "কটুরাকান্দি",
            x = mapOf("DOB" to "10/04/2017")
        )
        val child = SurveyChildRecord(
            id = "c_ex1",
            householdId = "hh1",
            name = "তানভীর শেখ",
            fatherName = "সোহেল শেখ",
            dob = "10/04/2017",
            linkedStudentId = "stu_ex1"
        )
        val snapClassChange = SurveyYearSnapshot(
            snapshotId = "2026_c_ex1",
            childId = "c_ex1",
            surveyYear = 2026,
            educationStatus = SurveyEducationStatus.OWN_SCHOOL,
            classLabel = "২য়",
            rollNo = "12"
        )
        val db = ChildSurveyDatabase(
            activeYear = 2026,
            children = listOf(child),
            snapshots = listOf(snapClassChange)
        )
        val sg = ChildSurveyEngine.findStudentMatches(db, 2026, listOf(stu), settings).first()
        assertNotNull(sg.currentSurveyAgeYears)
        val summaryLine = com.kgps.result.ui.screens.buildMatchReasonSummaryLine(sg)
        assertTrue(summaryLine.contains("আগে থেকেই স্কুলের সাথে যুক্ত"))
        assertTrue(summaryLine.contains("২য়"))
        assertTrue(summaryLine.contains("৩য়"))
        assertTrue(summaryLine.contains("মিলানো হচ্ছে"))
    }
}



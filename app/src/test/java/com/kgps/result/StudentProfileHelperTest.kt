package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentProfileHelperTest {

    @Test
    fun `resolveProfile prefers standard x keys and falls back to Bengali custom fields`() {
        val settings = DEFAULT_SETTINGS.copy(
            customFields = listOf(
                CustomFieldDef(key = "mother_name_en", label = "মাতার নাম (ইংরেজি)"),
                CustomFieldDef(key = "mother_name", label = "মাতার নাম"),
                CustomFieldDef(key = "dob_cf", label = "জন্ম তারিখ"),
                CustomFieldDef(key = "birth_place", label = "জন্মস্থান"),
                CustomFieldDef(key = "email_cf", label = "অভিভাবকের ইমেইল")
            )
        )
        val student = Student(
            id = "s-1",
            cls = 1,
            roll = 1,
            name = "তানভীর আহমেদ",
            guardian = "মোঃ করিম উদ্দিন",
            village = "কামারখালী",
            mobile = "০১৭১১-২২৩৩৪৪",
            religion = "ইসলাম",
            x = mapOf(
                "mother_name_en" to "SALMA BEGUM",
                "mother_name" to "মোসাঃ সালমা বেগম",
                "dob_cf" to "15/03/2019",
                "birth_place" to "ফরিদপুর",
                "email_cf" to "karim@example.com"
            )
        )

        val profile = StudentProfileHelper.resolveProfile(student, settings)
        assertEquals("মোঃ করিম উদ্দিন", profile.fatherName)
        assertEquals("মোসাঃ সালমা বেগম", profile.motherName)
        assertEquals("15/03/2019", profile.dob)
        assertEquals("karim@example.com", profile.email)
        assertEquals("কামারখালী", profile.village)
    }

    @Test
    fun `withMotherName withDob and withEmail sync into matching custom field or fallback keys`() {
        val settingsWithCf = DEFAULT_SETTINGS.copy(
            customFields = listOf(CustomFieldDef(key = "mother_name", label = "মাতার নাম"))
        )
        val base = createEmptyStudent(cls = 2, roll = 3)
        val updatedWithCf = StudentProfileHelper.withMotherName(base, settingsWithCf, "রেহানা পারভীন")
        assertEquals("রেহানা পারভীন", updatedWithCf.x["mother_name"])
        assertEquals("রেহানা পারভীন", StudentProfileHelper.resolveMotherName(updatedWithCf, settingsWithCf))

        val noCfSettings = DEFAULT_SETTINGS.copy(customFields = emptyList())
        val updatedFallback = StudentProfileHelper.withEmail(
            StudentProfileHelper.withDob(base, noCfSettings, "২০/০৫/২০১৮"),
            noCfSettings,
            "parent@mail.com"
        )
        assertEquals("২০/০৫/২০১৮", updatedFallback.x[X_KEY_DOB])
        assertEquals("parent@mail.com", updatedFallback.x[X_KEY_EMAIL])
    }

    @Test
    fun `normalizeDialNumber and normalizeWhatsAppNumber handle Bengali digits and BD numbers`() {
        assertEquals("01711223344", StudentProfileHelper.normalizeDialNumber("০১৭১১-২২৩৩৪৪"))
        assertEquals("+8801711223344", StudentProfileHelper.normalizeDialNumber("+৮৮০১৭১১ ২২৩৩৪৪"))

        assertEquals("8801711223344", StudentProfileHelper.normalizeWhatsAppNumber("০১৭১১-২২৩৩৪৪"))
        assertEquals("8801711223344", StudentProfileHelper.normalizeWhatsAppNumber("+8801711-223344"))
        assertEquals("8801819445566", StudentProfileHelper.normalizeWhatsAppNumber("1819445566"))
        assertEquals("", StudentProfileHelper.normalizeWhatsAppNumber("   "))
    }

    @Test
    fun `calculateStudentAge computes compact plus and detailed age against base date`() {
        val autoYearSettings = DEFAULT_SETTINGS.copy(
            year = "২০২৬",
            resultRules = DEFAULT_SETTINGS.resultRules.copy(ageBaseDate = "")
        )
        val autoBase = StudentProfileHelper.resolveEffectiveAgeBaseDate(autoYearSettings)
        assertEquals(SimpleCalendarDate(2026, 1, 1), autoBase)

        // 01/01/2026 - 10/06/2021 = 4 years, 6 months, 22 days => ৪+
        val ageFourPlus = StudentProfileHelper.calculateStudentAge("১০/০৬/২০২১", autoYearSettings)
        assertNotNull(ageFourPlus)
        assertEquals(4, ageFourPlus!!.years)
        assertEquals(6, ageFourPlus.months)
        assertEquals(22, ageFourPlus.days)
        assertEquals("৪+", ageFourPlus.compactPlusBn)
        assertEquals("৪ বছর ৬ মাস ২২ দিন", ageFourPlus.detailedBn)

        // Custom base date: 30/06/2026 - 15/05/2020 = 6 years, 1 month, 15 days => ৬+
        val customSettings = autoYearSettings.copy(
            resultRules = autoYearSettings.resultRules.copy(ageBaseDate = "30/06/2026")
        )
        val ageCustom = StudentProfileHelper.calculateStudentAge("2020-05-15", customSettings)
        assertNotNull(ageCustom)
        assertEquals(6, ageCustom!!.years)
        assertEquals(1, ageCustom.months)
        assertEquals(15, ageCustom.days)
        assertEquals("৬+", ageCustom.compactPlusBn)
        assertEquals("৩০/০৬/২০২৬", ageCustom.baseDateDisplayBn)

        // Edge case: month-end Jan 31 to Mar 1 in non-leap year 2021 = 29 days
        val febEdge = StudentProfileHelper.calculateStudentAge(
            dobRaw = "31/01/2021",
            baseDate = SimpleCalendarDate(2021, 3, 1)
        )
        assertNotNull(febEdge)
        assertEquals(0, febEdge!!.years)
        assertEquals(0, febEdge.months)
        assertEquals(29, febEdge.days)

        // DOB after base date returns null
        assertNull(
            StudentProfileHelper.calculateStudentAge(
                dobRaw = "02/01/2026",
                baseDate = SimpleCalendarDate(2026, 1, 1)
            )
        )
    }

    @Test
    fun `ageBaseDate serializes cleanly within Firestore rule limit`() {
        val rules = ResultEvaluationRules(ageBaseDate = "15/02/2026")
        val fsMap = rules.toFirestoreMap()
        assertTrue("Firestore resultRules map must stay <= 30 keys", fsMap.size <= 30)
        assertEquals("15/02/2026", fsMap["ageBaseDate"])

        val fromFs = ResultEvaluationRules.fromMap(fsMap)
        assertEquals("15/02/2026", fromFs.ageBaseDate)

        val fromJson = ResultEvaluationRules.fromJsonObject(rules.toJsonObject())
        assertEquals("15/02/2026", fromJson.ageBaseDate)
    }

    @Test
    fun `isHandledProfileCustomField excludes built-in main profile fields while keeping English and custom fields`() {
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("mother_name", "মাতার নাম")))
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("dob_cf", "জন্ম তারিখ")))
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("email_cf", "ইমেইল")))
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("birth_reg", "জন্ম নিবন্ধন নম্বর")))
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("adm_cf", "ভর্তির তারিখ")))
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("stu_id_cf", "শিক্ষার্থী আইডি")))
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("year_cf", "শিক্ষাবর্ষ")))
        assertFalse(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("mother_name_en", "মাতার নাম (ইংরেজি)")))
        assertFalse(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("blood_group", "রক্তের গ্রুপ")))
    }

    @Test
    fun `mother name and BRN work as main fields even when customFields is empty`() {
        val emptyCfSettings = Settings(customFields = emptyList())
        val base = Student(id = "s_test", cls = 5, roll = 3, name = "রাফি")
        val updated = base
            .let { StudentProfileHelper.withMotherName(it, emptyCfSettings, "আয়েশা বেগম") }
            .let { StudentProfileHelper.withBirthRegNo(it, emptyCfSettings, "২০১৯১২৩৪৫৬৭৮৯০১২৩") }
            .let { StudentProfileHelper.withAcademicYear(it, "২০২৬") }
            .let { StudentProfileHelper.withStudentCode(it, "২৬৫০৩") }

        assertEquals("আয়েশা বেগম", StudentProfileHelper.resolveMotherName(updated, emptyCfSettings))
        assertEquals("20191234567890123", StudentProfileHelper.resolveBirthRegNo(updated, emptyCfSettings))
        assertEquals("২০২৬", StudentProfileHelper.resolveAcademicYear(updated, emptyCfSettings))
        assertEquals("২৬৫০৩", StudentProfileHelper.resolveStudentCode(updated))
        assertEquals("আয়েশা বেগম", TestimonialPlanner.resolveMotherName(updated, emptyCfSettings))
    }

    @Test
    fun `deleted Bengali mother name hash key cf_nxhhoe is still resolved and detected by orphan scanner`() {
        val emptyCfSettings = Settings(customFields = emptyList())
        val legacyMotherKey = Repo.makeCustomFieldKey("মাতার নাম", emptySet())
        val legacyStudent = Student(
            id = "s_legacy",
            cls = 3,
            roll = 1,
            name = "রাকিব",
            x = mapOf(legacyMotherKey to "ফাতেমা বেগম")
        )
        assertEquals("ফাতেমা বেগম", StudentProfileHelper.resolveMotherName(legacyStudent, emptyCfSettings))
        assertEquals("ফাতেমা বেগম", TestimonialPlanner.resolveMotherName(legacyStudent, emptyCfSettings))
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef(legacyMotherKey, legacyMotherKey)))

        val orphans = StudentProfileHelper.findOrphanCustomFieldSummaries(listOf(legacyStudent), emptyCfSettings)
        assertEquals(1, orphans.size)
        assertEquals(legacyMotherKey, orphans.first().key)
        assertTrue(orphans.first().looksLikeMotherName)
        assertEquals(listOf("ফাতেমা বেগম"), orphans.first().samples)
    }

    @Test
    fun `StudentIdGenerator formats default 26503 and custom patterns`() {
        val defaultCfg = StudentIdConfig()
        assertEquals("২৬৫০৩", StudentIdGenerator.format("২০২৬", cls = 5, roll = 3, config = defaultCfg, prePrimaryClassId = 6))
        assertEquals("26503", StudentIdGenerator.format("2026", cls = 5, roll = 3, config = defaultCfg.copy(useBanglaDigits = false), prePrimaryClassId = 6))
        assertEquals("২৬-৫-০৩", StudentIdGenerator.format("২০২৬", cls = 5, roll = 3, config = StudentIdConfig("{YY}-{C}-{RR}", true), prePrimaryClassId = 6))
        assertEquals("২০২৬০৫০৩", StudentIdGenerator.format("২০২৬", cls = 5, roll = 3, config = StudentIdConfig("{YYYY}{CC}{RR}", true), prePrimaryClassId = 6))
        assertEquals("২৬০০১", StudentIdGenerator.format("২০২৬", cls = 6, roll = 1, config = defaultCfg, prePrimaryClassId = 6))
        assertEquals("", StudentIdGenerator.format("২০২৬", cls = 0, roll = 3, config = defaultCfg, prePrimaryClassId = 6))
        assertEquals("", StudentIdGenerator.format("২০২৬", cls = 5, roll = 0, config = defaultCfg, prePrimaryClassId = 6))
        assertTrue(StudentIdGenerator.isSameIdIgnoringNumeralSystem("২৬৫০৩", "26503"))
    }

    @Test
    fun `buildStudentShareMessage includes all required personal age and academic info`() {
        val sample = SAMPLE_STUDENTS.first().let { st ->
            st.copy(
                x = st.x + mapOf(
                    X_KEY_MOTHER to "মোসাঃ সালমা বেগম",
                    X_KEY_DOB to "15/03/2019",
                    X_KEY_EMAIL to "karim@example.com"
                )
            ).withSpecialNeeds(true)
        }
        val activeTerms = ResultRulesEngine.activeTermsForStudent(sample, DEFAULT_SETTINGS.resultRules, DEFAULT_SETTINGS)
        val eval = ResultRulesEngine.evaluateStudent(sample, DEFAULT_SETTINGS.resultRules, activeTerms, settings = DEFAULT_SETTINGS)
        val msg = StudentProfileHelper.buildStudentShareMessage(sample, DEFAULT_SETTINGS, eval = eval)

        assertTrue(msg.contains("তানভীর আহমেদ"))
        assertTrue(msg.contains("মোঃ করিম উদ্দিন"))
        assertTrue(msg.contains("মোসাঃ সালমা বেগম"))
        assertTrue(msg.contains("১৫/০৩/২০১৯"))
        assertTrue(msg.contains("বয়স"))
        assertTrue(msg.contains("+"))
        assertTrue(msg.contains("কামারখালী"))
        assertTrue(msg.contains("০১৭১১২২৩৩৪৪"))
        assertTrue(msg.contains("karim@example.com"))
        assertTrue(msg.contains("বিশেষ চাহিদাসম্পন্ন শিক্ষার্থী: হ্যাঁ"))
        assertTrue(msg.contains("একাডেমিক সারসংক্ষেপ"))
    }

    @Test
    fun `parseDateTriple understands flexible Bangla and English typed formats`() {
        val expected = SimpleCalendarDate(year = 2019, month = 3, day = 15)
        assertEquals(expected, StudentProfileHelper.parseDateTriple("15/03/2019"))
        assertEquals(expected, StudentProfileHelper.parseDateTriple("১৫-০৩-২০১৯"))
        assertEquals(expected, StudentProfileHelper.parseDateTriple("15 03 2019"))
        assertEquals(expected, StudentProfileHelper.parseDateTriple("15032019"))
        assertEquals(expected, StudentProfileHelper.parseDateTriple("২০১৯০৩১৫"))
        assertEquals(SimpleCalendarDate(2019, 3, 5), StudentProfileHelper.parseDateTriple("৫.৩.২০১৯"))
        assertEquals("১৫/০৩/২০১৯", expected.toBnDdMmYyyy())
        assertTrue(StudentProfileHelper.isHandledProfileCustomField(CustomFieldDef("gender_cf", "লিঙ্গ")))
        assertTrue(isPromoOrInternalXKey(X_KEY_PROMO_STATUS))
    }

    @Test
    fun `extractBirthYearForBrn prefers typed 4-digit year prefix then DOB year`() {
        assertEquals("2018", StudentProfileHelper.extractBirthYearForBrn("2018123", "15/03/2019"))
        assertEquals("2019", StudentProfileHelper.extractBirthYearForBrn("201", "15/03/2019"))
        assertEquals("2019", StudentProfileHelper.extractBirthYearForBrn("", "১৫-০৩-২০১৯"))
        assertEquals("2017", StudentProfileHelper.extractBirthYearForBrn("২০১৭৬১", ""))
        assertNull(StudentProfileHelper.extractBirthYearForBrn("12", ""))
        assertNull(StudentProfileHelper.extractBirthYearForBrn("0099123456", ""))
    }

    @Test
    fun `resolveTopBirthRegMiddleSuggestions returns top 3 ranked middle prefixes ignoring birth year`() {
        val emptyCfSettings = Settings(customFields = emptyList())
        fun st(id: String, brn: String) = Student(id = id, cls = 1, roll = 1, name = id, x = mapOf(X_KEY_BRN to brn))

        val students = listOf(
            // Cluster A: 6121543 (5 students across different years, random serials -> stays 7 digits)
            st("a1", "20166121543012345"),
            st("a2", "২০১৭৬১২১৫৪৩৩৪৫৬৭৮"),
            st("a3", "20186121543567890"),
            st("a4", "20196121543789012"),
            st("a5", "20156121543901234"),
            // Cluster B: 6121544 with shared 2-digit sub-prefix 10 (3 students -> refines past 7 digits)
            st("b1", "20166121544101111"),
            st("b2", "20176121544102222"),
            st("b3", "20186121544103333"),
            // Cluster C: 6121545 (2 students)
            st("c1", "20166121545123456"),
            st("c2", "20176121545654321"),
            // Cluster D: 6121549 (1 student -> pushed out of top 3)
            st("d1", "20166121549111111"),
            // Invalid short BRN -> ignored
            st("bad", "2016123")
        )

        val top3 = StudentProfileHelper.resolveTopBirthRegMiddleSuggestions(students, emptyCfSettings, maxSuggestions = 3)
        assertEquals(3, top3.size)
        assertEquals(BirthRegMiddleSuggestion("6121543", 5), top3[0])
        assertEquals(BirthRegMiddleSuggestion("612154410", 3), top3[1])
        assertEquals(BirthRegMiddleSuggestion("6121545", 2), top3[2])

        // Excluding current student removes it from counts
        val excl = StudentProfileHelper.resolveTopBirthRegMiddleSuggestions(students, emptyCfSettings, excludeStudentId = "a1")
        assertEquals(4, excl[0].count)
    }

    @Test
    fun `resolveTopBirthRegMiddleSuggestions splits distinct office sub-clusters inside same union`() {
        val emptyCfSettings = Settings(customFields = emptyList())
        fun st(id: String, brn: String) = Student(id = id, cls = 2, roll = 1, name = id, x = mapOf(X_KEY_BRN to brn))

        val students = listOf(
            st("1", "20162915810101111"),
            st("2", "20172915810102222"),
            st("3", "20182915810103333"),
            st("4", "20162915810204444"),
            st("5", "20172915810205555"),
            st("6", "20182915810206666"),
            st("7", "20192915810307777"),
            st("8", "20192915810308888")
        )

        val top3 = StudentProfileHelper.resolveTopBirthRegMiddleSuggestions(students, emptyCfSettings)
        assertEquals(3, top3.size)
        assertEquals(BirthRegMiddleSuggestion("291581010", 3), top3[0])
        assertEquals(BirthRegMiddleSuggestion("291581020", 3), top3[1])
        assertEquals(BirthRegMiddleSuggestion("29158103", 2), top3[2])
    }
}

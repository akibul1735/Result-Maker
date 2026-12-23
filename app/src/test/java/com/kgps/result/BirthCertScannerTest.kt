package com.kgps.result

import com.kgps.result.ai.BirthCertBarcodeHints
import com.kgps.result.ai.BirthCertFormat
import com.kgps.result.ai.BirthCertOfflineTextParser
import com.kgps.result.ai.BirthCertPostProcessor
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.cloud.StudentSyncDiffHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthCertScannerTest {

    @Test
    fun `format 1 bilingual digital BDRIS parses JSON, verifies barcode BRN, and auto-saves English fields`() {
        val json = """
            {
              "fmt": "BDRIS_DIGITAL_RULE_9_10",
              "brn": "19891915450001699",
              "dob": "01/01/1989",
              "dobWords": "One January Nienteen Eighty Nine",
              "sex": "Male",
              "nameBn": "মোঃ দেলোয়ার হোসেন",
              "nameEn": "Md Deloar Hossen",
              "fatherBn": "আব্দুর রহমান",
              "fatherEn": "Abdur Rahman",
              "motherBn": "আলেয়া বেগম",
              "motherEn": "Aleya Begum",
              "birthPlaceBn": "খুলনা, বাংলাদেশ",
              "birthPlaceEn": "Khulna, Bangladesh",
              "addressBn": "গ্রামঃ পদ্মা রেইল লাইন, ডাকঘরঃ দৌলতপুর, খালিসপুর, খুলনা",
              "addressEn": "PADMA RAIL LINE, DOULATPUR, KHALISHPUR, KHULNA",
              "regOffice": "Maoha Union Parishad, Gauripur, Mymensingh"
            }
        """.trimIndent()

        val extracted = BirthCertPostProcessor.parseFromJson(
            rawText = json,
            hints = BirthCertBarcodeHints(barcodeBrn17 = "19891915450001694")
        )

        assertEquals(BirthCertFormat.BDRIS_DIGITAL_RULE_9_10, extracted.format)
        // Barcode 17-digit BRN overrides slightly misread OCR last digit
        assertEquals("19891915450001694", extracted.birthRegNo)
        assertEquals("০১/০১/১৯৮৯", extracted.dob)
        assertEquals("পুরুষ", extracted.sex)
        assertEquals("মোঃ দেলোয়ার হোসেন", extracted.nameBn)
        assertEquals("Md Deloar Hossen", extracted.nameEn)
        assertEquals("পদ্মা রেইল লাইন", extracted.village)
        assertEquals("দৌলতপুর", extracted.post)
        assertEquals("খুলনা", extracted.district)

        val plan = BirthCertPostProcessor.buildStudentSavePlan(
            extracted = extracted,
            cls = 0,
            roll = 0,
            religion = "",
            mobile = "",
            existingTarget = null,
            settings = Settings(),
            isAdmin = true
        )

        assertEquals(0, plan.student.cls)
        assertEquals(0, plan.student.roll)
        assertEquals("মোঃ দেলোয়ার হোসেন", plan.student.name)
        assertEquals("আব্দুর রহমান", plan.student.guardian)
        assertTrue(plan.settingsChanged)
        assertTrue(plan.autoSavedEnglishLabels.containsAll(listOf("নাম (ইংরেজি)", "পিতার নাম (ইংরেজি)", "মাতার নাম (ইংরেজি)")))

        // Verify TestimonialPlanner still resolves Bengali mother name (not shadowed by English mother field)
        assertEquals("আলেয়া বেগম", TestimonialPlanner.resolveMotherName(plan.student, plan.updatedSettings))
        assertEquals("০১/০১/১৯৮৯ খ্রি.", TestimonialPlanner.resolveDob(plan.student, plan.updatedSettings))
    }

    @Test
    fun `format 2 Form-3 recovers occluded DOB digits from Bengali kothay words and parses comma address`() {
        val json = """
            {
              "fmt": "BENGALI_FORM_3",
              "brn": "২০০৭৩০১২৯৬৪১৭১৭০০",
              "dob": "20??2007",
              "dobWords": "বিশ জুন দুই হাজার সাত",
              "sex": "নারী",
              "nameBn": "সানজিদা আফরিন",
              "fatherBn": "জসিম উদ্দিন",
              "motherBn": "মোহছেনা আক্তার",
              "birthPlaceBn": "ফেনী",
              "addressBn": "পাটোয়ারী বাড়ী, লক্ষীয়ারা, লক্ষীয়ারা বাজার, , ওয়ার্ড - ২, পাঁচগাছিয়া, ফেনী সদর, ফেনী, চট্টগ্রাম বিভাগ"
            }
        """.trimIndent()

        val extracted = BirthCertPostProcessor.parseFromJson(json)
        assertEquals(BirthCertFormat.BENGALI_FORM_3, extracted.format)
        assertEquals("২০/০৬/২০০৭", extracted.dob)
        assertEquals("নারী", extracted.sex)
        assertEquals("পাঁচগাছিয়া", extracted.union)
        assertEquals("ফেনী সদর", extracted.upazila)
        assertEquals("ফেনী", extracted.district)
    }

    @Test
    fun `format 3 legacy paper form parses compact colon address and DD-MM-YYYY date`() {
        val json = """
            {
              "fmt": "LEGACY_PAPER_FORM_3",
              "brn": "১৯৯৯৩৬১৪৪৪৭১০১২১৪",
              "dob": "১৮-০৬-১৯৯৯",
              "dobWords": "আঠারই জুন উনিশ শত নিরানব্বই",
              "sex": "পুরুষ",
              "nameBn": "সৈয়দ শামসুদ্দোহা বিজয়",
              "fatherBn": "সৈয়দ আবিদ আলী",
              "motherBn": "সৈয়দা সায়েরা খাতুন",
              "birthPlaceBn": "হবিগঞ্জ",
              "addressBn": "গ্রাম:সুরাবই,ডাক:সুরাবই,থানা:শায়েস্তাগঞ্জ। উপজেলা:হবিগঞ্জসদর,জেলা:হবিগঞ্জ।"
            }
        """.trimIndent()

        val extracted = BirthCertPostProcessor.parseFromJson(json)
        assertEquals(BirthCertFormat.LEGACY_PAPER_FORM_3, extracted.format)
        assertEquals("19993614447101214", extracted.birthRegNo)
        assertEquals("১৮/০৬/১৯৯৯", extracted.dob)
        assertEquals("সুরাবই", extracted.village)
        assertEquals("সুরাবই", extracted.post)
        assertEquals("হবিগঞ্জসদর", extracted.upazila)
        assertEquals("হবিগঞ্জ", extracted.district)
    }

    @Test
    fun `format 4 dark everify screenshot parses English month DOB and regOffice fallback`() {
        val json = """
            {
              "fmt": "EVERIFY_WEB_SCREENSHOT",
              "brn": "20012910321113865",
              "dob": "12 APRIL 2001",
              "sex": "FEMALE",
              "nameBn": "রাইয়ান আরা পূর্ণি",
              "nameEn": "RAIYAN ARA PURNY",
              "fatherBn": "মোঃ আবুল বাশার",
              "fatherEn": "MD.ABUL BASHAR",
              "motherBn": "সুফিয়া পারভীন",
              "motherEn": "SUFIA PARVIN",
              "birthPlaceBn": "ফরিদপুর",
              "birthPlaceEn": "FARIDPUR",
              "addressBn": "",
              "regOffice": "Location of the Register office : BANA, ALFADANGA, FARIDPUR."
            }
        """.trimIndent()

        val extracted = BirthCertPostProcessor.parseFromJson(json, darkThemeDetected = true)
        assertEquals(BirthCertFormat.EVERIFY_WEB_SCREENSHOT, extracted.format)
        assertTrue(extracted.darkThemeDetected)
        assertEquals("১২/০৪/২০০১", extracted.dob)
        assertEquals("নারী", extracted.sex)
        assertEquals("বানা", extracted.union)
        assertEquals("আলফাডাঙ্গা", extracted.upazila)
        assertEquals("ফরিদপুর", extracted.district)
    }

    @Test
    fun `offline text parser extracts everify copy-paste text with zero API calls`() {
        val pasted = """
            BIRTH REGISTRATION RECORD VERIFICATION
            DATE OF BIRTH    BIRTH REGISTRATION NUMBER    SEX
            12 APRIL 2001    20012910321113865    FEMALE
            নিবন্ধিত ব্যক্তির নাম	রাইয়ান আরা পূর্ণি	REGISTERED PERSON NAME	RAIYAN ARA PURNY
            জন্মস্থান	ফরিদপুর	PLACE OF BIRTH	FARIDPUR
            মাতার নাম	সুফিয়া পারভীন	MOTHER'S NAME	SUFIA PARVIN
            পিতার নাম	মোঃ আবুল বাশার	FATHER'S NAME	MD.ABUL BASHAR
            Location of the Register office : BANA, ALFADANGA, FARIDPUR.
        """.trimIndent()

        val parsed = BirthCertOfflineTextParser.parse(pasted)
        assertEquals(BirthCertFormat.EVERIFY_WEB_SCREENSHOT, parsed.format)
        assertEquals("20012910321113865", parsed.birthRegNo)
        assertEquals("১২/০৪/২০০১", parsed.dob)
        assertEquals("নারী", parsed.sex)
        assertEquals("রাইয়ান আরা পূর্ণি", parsed.nameBn)
        assertEquals("RAIYAN ARA PURNY", parsed.nameEn)
        assertEquals("মোঃ আবুল বাশার", parsed.fatherBn)
        assertEquals("MD.ABUL BASHAR", parsed.fatherEn)
        assertEquals("সুফিয়া পারভীন", parsed.motherBn)
        assertEquals("SUFIA PARVIN", parsed.motherEn)
        assertEquals("বানা", parsed.union)
        assertEquals("আলফাডাঙ্গা", parsed.upazila)
        assertEquals("ফরিদপুর", parsed.district)
    }

    @Test
    fun `class and roll rules enforce no roll without class while allowing optional class or rollless class`() {
        assertNull(BirthCertPostProcessor.validateClassRollRule(cls = 0, roll = 0))
        assertNull(BirthCertPostProcessor.validateClassRollRule(cls = 3, roll = 0))
        assertNull(BirthCertPostProcessor.validateClassRollRule(cls = 3, roll = 12))
        assertNotNull(BirthCertPostProcessor.validateClassRollRule(cls = 0, roll = 5))

        // Only class provided -> roll remains 0 (রোল বিহীন)
        val ext = ExtractedBirthCertificate(
            nameBn = "আরিফুল ইসলাম",
            nameEn = "Ariful Islam",
            birthRegNo = "20191234567890123"
        )
        val rolllessPlan = BirthCertPostProcessor.buildStudentSavePlan(
            extracted = ext,
            cls = 4,
            roll = 0,
            religion = "",
            mobile = "",
            existingTarget = null,
            settings = Settings(),
            isAdmin = false
        )
        assertEquals(4, rolllessPlan.student.cls)
        assertEquals(0, rolllessPlan.student.roll)
        // Non-admin still saves English field into student.x without mutating settings
        assertFalse(rolllessPlan.settingsChanged)
        assertTrue(rolllessPlan.student.x.values.contains("Ariful Islam"))

        // Cloud payload accepts cls=0/roll=0 and forces roll=0 when cls=0
        val payload = StudentSyncDiffHelper.buildCreatePayload(
            s = createEmptyStudent(cls = 0, roll = 0).copy(name = "রোলবিহীন শিশু"),
            uid = "teacher-1",
            userName = "শিক্ষক",
            createdAtValue = "SERVER_TIME",
            updatedAtValue = "SERVER_TIME"
        )
        assertEquals(0, payload["cls"])
        assertEquals(0, payload["roll"])
    }

    @Test
    fun `duplicate student matcher finds existing record by 17-digit BRN or name plus father`() {
        val settings = Settings(
            customFields = listOf(
                CustomFieldDef("cf_birth_reg_no", "জন্ম নিবন্ধন নম্বর"),
                CustomFieldDef("cf_dob", "জন্মতারিখ")
            )
        )
        val existing = createEmptyStudent(2, 7).copy(
            id = "st_existing",
            name = "তাসনিম তাবাসসুম",
            guardian = "মোঃ কামরুল ইসলাম",
            x = mapOf("cf_birth_reg_no" to "20181915450001234", "cf_dob" to "১০/০৫/২০১৮")
        )

        val byBrn = BirthCertPostProcessor.findDuplicateStudent(
            ExtractedBirthCertificate(birthRegNo = "২০১৮১৯১৫৪৫০০০১২৩৪", nameBn = "অন্য বানান"),
            listOf(existing),
            settings
        )
        assertEquals("st_existing", byBrn?.id)

        val byNameFather = BirthCertPostProcessor.findDuplicateStudent(
            ExtractedBirthCertificate(nameBn = "তাসনিম তাবাসসুম", fatherBn = "মো কামরুল ইসলাম"),
            listOf(existing),
            settings
        )
        assertEquals("st_existing", byNameFather?.id)
    }

    @Test
    fun `conflicting barcode BRN does not overwrite DOB-matching printed BRN and flags mismatch warning`() {
        val json = """
            {
              "fmt": "BDRIS_DIGITAL_RULE_9_10",
              "brn": "19891915450001694",
              "dob": "01/01/1989",
              "sex": "Male",
              "nameBn": "মোঃ দেলোয়ার হোসেন"
            }
        """.trimIndent()

        val extracted = BirthCertPostProcessor.parseFromJson(
            rawText = json,
            hints = BirthCertBarcodeHints(barcodeBrn17 = "20026112358134941")
        )

        assertEquals("19891915450001694", extracted.birthRegNo)
        assertFalse(extracted.isBarcodeVerified)
        assertTrue(extracted.hasBarcodeMismatch)
        assertTrue(extracted.confidenceNotes.any { it.startsWith("সতর্কতা:") && it.contains("20026112358134941") })
    }

    @Test
    fun `buildStudentSavePlan persists manual student entry extras including special needs email tier promo and admission date`() {
        val ext = ExtractedBirthCertificate(nameBn = "নুসরাত জাহান")
        val settings = Settings()
        val preId = com.kgps.result.prePrimaryClassIdFor(settings.customClasses)
        val plan = BirthCertPostProcessor.buildStudentSavePlan(
            extracted = ext,
            cls = preId,
            roll = 3,
            religion = "ইসলাম",
            mobile = "01700000000",
            existingTarget = null,
            settings = settings,
            isAdmin = true,
            extras = com.kgps.result.ai.BirthCertManualExtras(
                email = "parent@example.com",
                isSpecialNeeds = true,
                prePrimaryTier = com.kgps.result.PrePrimaryAgeTier.AGE_4_PLUS,
                promoStatus = com.kgps.result.PROMO_STATUS_REPEATER,
                admissionDate = "০২/১২/২০২৬"
            )
        )
        assertEquals("parent@example.com", com.kgps.result.StudentProfileHelper.resolveEmail(plan.student, settings))
        assertTrue(plan.student.x[com.kgps.result.X_KEY_SPECIAL_NEEDS] == "1")
        assertEquals("4+", plan.student.x[com.kgps.result.X_KEY_PRE_AGE])
        assertEquals(com.kgps.result.PROMO_STATUS_REPEATER, plan.student.x[com.kgps.result.X_KEY_PROMO_STATUS])
        assertEquals("০২/১২/২০২৬", plan.student.x[com.kgps.result.X_KEY_ADMISSION_DATE])

        val suggestions = com.kgps.result.ui.components.buildAddressSuggestions(
            listOf(
                plan.student.copy(village = "কামারখালী", post = "কামারখালী", union = "সদর", upazila = "সদর", district = "ফরিদপুর"),
                plan.student.copy(village = "কামারখালী", post = "কামারখালী", union = "সদর", upazila = "সদর", district = "ফরিদপুর"),
                plan.student.copy(village = "নতুন বাজার", post = "সদর", union = "সদর", upazila = "সদর", district = "ফরিদপুর")
            )
        )
        assertEquals("কামারখালী", suggestions.villages.first())
        assertEquals(2, suggestions.presets.size)
    }
}

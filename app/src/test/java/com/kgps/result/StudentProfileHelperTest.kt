package com.kgps.result

import org.junit.Assert.assertEquals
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
    fun `buildStudentShareMessage includes all required personal and academic info`() {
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
        assertTrue(msg.contains("কামারখালী"))
        assertTrue(msg.contains("০১৭১১২২৩৩৪৪"))
        assertTrue(msg.contains("karim@example.com"))
        assertTrue(msg.contains("বিশেষ চাহিদাসম্পন্ন শিক্ষার্থী: হ্যাঁ"))
        assertTrue(msg.contains("একাডেমিক সারসংক্ষেপ"))
    }
}

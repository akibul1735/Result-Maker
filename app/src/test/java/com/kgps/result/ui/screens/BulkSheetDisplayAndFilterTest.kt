package com.kgps.result.ui.screens

import com.kgps.result.CustomFieldDef
import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.MarkDecimalPrecision
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.X_KEY_DOB
import com.kgps.result.X_KEY_EMAIL
import com.kgps.result.X_KEY_FATHER
import com.kgps.result.X_KEY_MOTHER
import com.kgps.result.subjectsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkSheetDisplayAndFilterTest {

    @Test
    fun artTotalAndContinuousDisplay_resolvesWithoutBlankOrFalseZero() {
        val student = Student(
            id = "s1",
            cls = 4,
            roll = 1,
            name = "রাফি",
            m = mapOf(
                "ART_1_TOTAL" to 42.5,
                "BAN_1_WR" to 58.0,
                "ENG_1_TB" to 8.25,
                "ENG_1_ACT" to 4.5
            )
        )
        val subs = subjectsFor(student.cls, student.religion, DEFAULT_SETTINGS)
        val art = subs.first { it.key == "ART" }
        val ban = subs.first { it.key == "BAN" }

        assertTrue(hasStudentSubjectContinuousData(student, art, 1))
        assertEquals(
            "42.5",
            resolveSheetMarkCellDisplay(
                student = student,
                subKey = "ART",
                compKey = "CONT",
                term = 1,
                settings = DEFAULT_SETTINGS,
                isEditMode = true,
                useBnDigits = false,
                precision = MarkDecimalPrecision.INTEGER
            )
        )

        // When only WR is entered for BAN, CONT must stay blank rather than showing "0".
        assertFalse(hasStudentSubjectContinuousData(student, ban, 1))
        assertEquals(
            "",
            resolveSheetMarkCellDisplay(
                student = student,
                subKey = "BAN",
                compKey = "CONT",
                term = 1,
                settings = DEFAULT_SETTINGS,
                isEditMode = false,
                useBnDigits = true,
                precision = MarkDecimalPrecision.TWO_DECIMALS
            )
        )

        // Breakdown sum in edit mode keeps exact precision even if display precision is INTEGER.
        assertEquals(
            "12.75",
            resolveSheetMarkCellDisplay(
                student = student,
                subKey = "ENG",
                compKey = "CONT",
                term = 1,
                settings = DEFAULT_SETTINGS,
                isEditMode = true,
                useBnDigits = false,
                precision = MarkDecimalPrecision.INTEGER
            )
        )
    }

    @Test
    fun infoCellResolution_readsFallbackProfileFieldsWithoutMutatingData() {
        val settings = Settings(
            customFields = listOf(
                CustomFieldDef("cf_mother", "মাতার নাম"),
                CustomFieldDef("cf_brn", "জন্ম নিবন্ধন নম্বর")
            )
        )
        val student = Student(
            id = "s2",
            cls = 3,
            roll = 2,
            name = "মীম",
            post = "আলফাডাঙ্গা",
            x = mapOf(
                X_KEY_FATHER to "আব্দুল করিম",
                X_KEY_MOTHER to "সালমা বেগম",
                X_KEY_DOB to "১২/০৩/২০১৮",
                X_KEY_EMAIL to "mim@example.com",
                "UNION" to "গোপালপুর"
            )
        )

        assertEquals("আব্দুল করিম", resolveSheetInfoCellValue(student, "guardian", settings))
        assertEquals("সালমা বেগম", resolveSheetInfoCellValue(student, "mother", settings))
        assertEquals("১২/০৩/২০১৮", resolveSheetInfoCellValue(student, "dob", settings))
        assertEquals("mim@example.com", resolveSheetInfoCellValue(student, "email", settings))
        assertEquals("গোপালপুর", resolveSheetInfoCellValue(student, "union", settings))
        assertEquals("আলফাডাঙ্গা", resolveSheetInfoCellValue(student, "post", settings))

        // Write key prefers existing non-blank X_KEY_MOTHER so editing updates what is displayed.
        assertEquals(X_KEY_MOTHER, StudentProfileHelper.resolveMotherWriteKey(student, settings))
        // When X_KEY_MOTHER is absent, write key uses matching custom field key.
        val withoutDirectMother = student.copy(x = student.x - X_KEY_MOTHER)
        assertEquals("cf_mother", StudentProfileHelper.resolveMotherWriteKey(withoutDirectMother, settings))
    }

    @Test
    fun defectiveFilter_combinesFailZeroAbsentPartialAndEmptyAcrossModes() {
        val cleanPassing = Student(
            id = "clean",
            cls = 4,
            roll = 1,
            name = "সজীব",
            guardian = "রহিম",
            mobile = "01711111111",
            village = "কটুরাকান্দি",
            m = mapOf(
                "BAN_1_TB" to 8.0, "BAN_1_ACT" to 4.0, "BAN_1_LANG" to 4.0, "BAN_1_CT" to 8.0, "BAN_1_WR" to 55.0
            ),
            x = mapOf("DAYS_1" to "60", "PRES_1" to "58", "ACT_1" to "ক", "DISC_1" to "ক", "COND_1" to "ক", "REM_1" to "ভালো")
        )
        val failed = cleanPassing.copy(
            id = "fail",
            roll = 2,
            m = mapOf("BAN_1_TB" to 2.0, "BAN_1_ACT" to 2.0, "BAN_1_LANG" to 2.0, "BAN_1_CT" to 2.0, "BAN_1_WR" to 20.0)
        )
        val zeroMark = cleanPassing.copy(
            id = "zero",
            roll = 3,
            m = mapOf("BAN_1_TB" to 10.0, "BAN_1_ACT" to 5.0, "BAN_1_LANG" to 5.0, "BAN_1_CT" to 0.0, "BAN_1_WR" to 50.0)
        )
        val absent = cleanPassing.copy(
            id = "abs",
            roll = 4,
            m = mapOf("BAN_1_CONT" to 25.0),
            x = mapOf("ABS_BAN_1_WR" to "1")
        )
        val partial = cleanPassing.copy(
            id = "part",
            roll = 5,
            m = mapOf("BAN_1_WR" to 55.0)
        )
        val empty = Student(id = "empty", cls = 4, roll = 6, name = "নতুন")
        val grandTotalOnly = cleanPassing.copy(
            id = "tot_only",
            roll = 7,
            m = mapOf("BAN_1_TOTAL" to 85.0)
        )

        val filters = availableFiltersForSheetMode("subject", subjectsFor(4, "ইসলাম", DEFAULT_SETTINGS).first())
        assertEquals(SheetRowFilter.DEFECTIVE, filters[1])

        fun matchSubject(s: Student): Boolean = matchesSheetRowFilter(
            student = s,
            filter = SheetRowFilter.DEFECTIVE,
            mode = "subject",
            term = 1,
            subKey = "BAN",
            visibleSubKeys = setOf("BAN"),
            classActiveTerms = listOf(1),
            settings = DEFAULT_SETTINGS
        )

        assertFalse(matchSubject(cleanPassing))
        assertFalse(matchSubject(grandTotalOnly))
        assertTrue(matchSubject(failed))
        assertTrue(matchSubject(zeroMark))
        assertTrue(matchSubject(absent))
        assertTrue(matchSubject(partial))
        assertTrue(matchSubject(empty))

        // Grand-total-only must also NOT be falsely flagged as ZERO.
        assertFalse(
            matchesSheetRowFilter(
                student = grandTotalOnly,
                filter = SheetRowFilter.ZERO,
                mode = "subject",
                term = 1,
                subKey = "BAN",
                visibleSubKeys = setOf("BAN"),
                classActiveTerms = listOf(1),
                settings = DEFAULT_SETTINGS
            )
        )

        // Attendance, traits, remarks, and info modes.
        val partialAtt = cleanPassing.copy(x = mapOf("DAYS_1" to "60"))
        val zeroAtt = cleanPassing.copy(x = mapOf("DAYS_1" to "60", "PRES_1" to "0"))
        assertFalse(matchesSheetRowFilter(cleanPassing, SheetRowFilter.DEFECTIVE, "attendance", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(partialAtt, SheetRowFilter.DEFECTIVE, "attendance", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(zeroAtt, SheetRowFilter.DEFECTIVE, "attendance", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(empty, SheetRowFilter.DEFECTIVE, "attendance", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))

        val partialTraits = cleanPassing.copy(x = mapOf("ACT_1" to "ক"))
        assertFalse(matchesSheetRowFilter(cleanPassing, SheetRowFilter.DEFECTIVE, "traits", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(partialTraits, SheetRowFilter.DEFECTIVE, "traits", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(empty, SheetRowFilter.DEFECTIVE, "traits", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))

        assertFalse(matchesSheetRowFilter(cleanPassing, SheetRowFilter.DEFECTIVE, "remarks", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(empty, SheetRowFilter.DEFECTIVE, "remarks", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))

        val partialInfo = Student(id = "pi", cls = 4, roll = 8, name = "তথ্য", guardian = "করিম")
        assertFalse(matchesSheetRowFilter(cleanPassing, SheetRowFilter.DEFECTIVE, "info", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(partialInfo, SheetRowFilter.DEFECTIVE, "info", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
        assertTrue(matchesSheetRowFilter(empty, SheetRowFilter.DEFECTIVE, "info", 1, "BAN", emptySet(), listOf(1), DEFAULT_SETTINGS))
    }

    @Test
    fun classPillLabel_formatsWithClassSuffix() {
        assertEquals("১ম শ্রেণি", formatSheetClassPillLabel(1, DEFAULT_SETTINGS))
        assertEquals("২য় শ্রেণি", formatSheetClassPillLabel(2, DEFAULT_SETTINGS))
        assertEquals("৫ম শ্রেণি", formatSheetClassPillLabel(5, DEFAULT_SETTINGS))
        assertEquals("প্রাক শ্রেণি", formatSheetClassPillLabel(com.kgps.result.PRE_PRIMARY_CLASS_ID, DEFAULT_SETTINGS))
        assertEquals("অনির্ধারিত", formatSheetClassPillLabel(0, DEFAULT_SETTINGS))

        val customSettings = Settings(
            customClasses = listOf(
                com.kgps.result.CustomClassDef(id = 7, nameBn = "ষষ্ঠ শ্রেণি", shortBn = "৬ষ্ঠ শ্রেণি")
            )
        )
        assertEquals("৬ষ্ঠ শ্রেণি", formatSheetClassPillLabel(7, customSettings))
    }
}

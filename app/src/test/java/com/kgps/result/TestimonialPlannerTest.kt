package com.kgps.result

import com.kgps.result.ui.screens.applyStudentProfileFieldUpdates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TestimonialPlannerTest {

    private fun sampleSettings(customFields: List<CustomFieldDef> = emptyList()): Settings {
        return Settings(
            school = "উদাহরণ সরকারি প্রাথমিক বিদ্যালয়",
            schoolAddress = "উপজেলা: কলাপাড়া, জেলা: পটুয়াখালী।",
            year = "২০২৬",
            customFields = customFields
        )
    }

    @Test
    fun resolvesFatherMotherDobFromCustomFieldsAndOverrides() {
        val settings = sampleSettings(
            customFields = listOf(
                CustomFieldDef(key = "CF_MOTHER", label = "মাতার নাম"),
                CustomFieldDef(key = "CF_DOB", label = "জন্মতারিখ")
            )
        )
        val student = Student(
            id = "s1",
            name = "আরিফুল ইসলাম",
            guardian = "মোঃ করিম উদ্দিন",
            cls = 5,
            roll = 1,
            x = mapOf(
                "CF_MOTHER" to "মোছাঃ আমেনা বেগম",
                "CF_DOB" to "12/05/2014"
            )
        )

        assertEquals("মোঃ করিম উদ্দিন", TestimonialPlanner.resolveFatherName(student, settings))
        assertEquals("মোছাঃ আমেনা বেগম", TestimonialPlanner.resolveMotherName(student, settings))
        assertEquals(
            "১২/০৫/২০১৪ খ্রি.",
            TestimonialPlanner.resolveDob(student, settings, mode = SeatPlanNumeralMode.BENGALI)
        )

        val override = TestimonialStudentOverride(
            fatherName = "জনাব করিম",
            motherName = "বেগম আমেনা",
            dob = "2014-05-12 AD"
        )
        assertEquals("জনাব করিম", TestimonialPlanner.resolveFatherName(student, settings, override))
        assertEquals("বেগম আমেনা", TestimonialPlanner.resolveMotherName(student, settings, override = override))
        assertEquals(
            "2014-05-12 AD",
            TestimonialPlanner.resolveDob(student, settings, mode = SeatPlanNumeralMode.ENGLISH, override = override)
        )
    }

    @Test
    fun serialModesGenerateExpectedStrings() {
        val sessionClassRollCfg = TestimonialConfig(
            serialMode = TestimonialSerialMode.SESSION_CLASS_ROLL,
            sessionYear = "২০২৬",
            padRollTwoDigits = true,
            numeralMode = SeatPlanNumeralMode.BENGALI
        )
        assertEquals("২০২৬৫০১", TestimonialPlanner.resolveSerial(0, 1, sessionClassRollCfg, cls = 5, sessionYear = "২০২৬"))
        assertEquals("২০২৬১৩২", TestimonialPlanner.resolveSerial(1, 32, sessionClassRollCfg, cls = 1, sessionYear = "২০২৬"))
        assertEquals(
            "2026501",
            TestimonialPlanner.resolveSerial(
                0,
                1,
                sessionClassRollCfg.copy(numeralMode = SeatPlanNumeralMode.ENGLISH),
                cls = 5,
                sessionYear = "২০২৬"
            )
        )
        assertEquals("", TestimonialPlanner.resolveSerial(0, null, sessionClassRollCfg, cls = 5, sessionYear = "২০২৬"))

        val prefixCfg = TestimonialConfig(
            serialMode = TestimonialSerialMode.BASE_PLUS_ROLL,
            serialStartOrPrefix = "২০২৬৫",
            padRollTwoDigits = true,
            numeralMode = SeatPlanNumeralMode.BENGALI
        )
        assertEquals("২০২৬৫২২", TestimonialPlanner.resolveSerial(0, 22, prefixCfg))
        assertEquals("২০২৬৫০১", TestimonialPlanner.resolveSerial(21, 1, prefixCfg))

        val autoCfg = TestimonialConfig(
            serialMode = TestimonialSerialMode.AUTO_INCREMENT,
            serialStartOrPrefix = "0099",
            numeralMode = SeatPlanNumeralMode.ENGLISH
        )
        assertEquals("0099", TestimonialPlanner.resolveSerial(0, 1, autoCfg))
        assertEquals("0100", TestimonialPlanner.resolveSerial(1, 2, autoCfg))

        val blankCfg = TestimonialConfig(serialMode = TestimonialSerialMode.BLANK)
        assertEquals("", TestimonialPlanner.resolveSerial(0, 1, blankCfg))
    }

    @Test
    fun parseBodyTokensPopulatesAllPlaceholdersAndPreservesOrder() {
        val settings = sampleSettings()
        val cfg = TestimonialConfig(
            testimonialType = TestimonialType.PROTTAYONPATRA,
            bodyPreset = TestimonialBodyPreset.STUDIED_CLASSIC,
            padRollTwoDigits = true,
            numeralMode = SeatPlanNumeralMode.BENGALI
        )
        val item = TestimonialItem(
            studentId = "s5",
            studentName = "মাহিয়া আক্তার",
            fatherName = "রফিকুল ইসলাম",
            motherName = "সালমা বেগম",
            dateOfBirth = "০৩/০২/২০১৫ খ্রি.",
            cls = 5,
            roll = 4,
            serialText = "২০২৬৫০৪",
            sessionYear = "২০২৫"
        )

        val tokens = TestimonialPlanner.parseBodyTokens(item, cfg, settings)
        val fieldValues = tokens.filterIsInstance<TestimonialBodyToken.Field>().map { it.value }
        assertEquals(
            listOf("মাহিয়া আক্তার", "রফিকুল ইসলাম", "সালমা বেগম", "০৩/০২/২০১৫ খ্রি.", "০৪", "২০২৫", "৫ম"),
            fieldValues
        )
        assertTrue(tokens.first() is TestimonialBodyToken.Plain)
    }

    @Test
    fun buildPagesSupportsOrderingRangeFilteringBlankFormsAndMultiClass() {
        val settings = sampleSettings()
        val students = listOf(
            Student(id = "c4_1", name = "নাদিম", cls = 4, roll = 1),
            Student(id = "c5_1", name = "রনি", cls = 5, roll = 1),
            Student(id = "c5_2", name = "জনি", cls = 5, roll = 2),
            Student(id = "c5_3", name = "তনি", cls = 5, roll = 3)
        )

        val descCfg = TestimonialConfig(
            selectedClass = 5,
            rollOrder = SeatPlanRollOrder.DESCENDING,
            rollFrom = 2,
            rollTo = 3,
            extraBlankCount = 1,
            serialMode = TestimonialSerialMode.AUTO_INCREMENT,
            serialStartOrPrefix = "101",
            numeralMode = SeatPlanNumeralMode.ENGLISH
        )
        val singlePages = TestimonialPlanner.buildPages(
            students = students,
            settings = settings,
            config = descCfg,
            allowedClassIds = listOf(4, 5)
        )
        assertEquals(3, singlePages.size)
        assertEquals(listOf("তনি", "জনি", ""), singlePages.map { it.item.studentName })
        assertTrue(singlePages.last().item.isBlank)
        assertEquals(listOf("101", "102", "103"), singlePages.map { it.item.serialText })

        val multiPages = TestimonialPlanner.buildMultiClassPages(
            students = students,
            settings = settings,
            baseConfig = descCfg.copy(
                rollOrder = SeatPlanRollOrder.ASCENDING,
                rollFrom = null,
                rollTo = null,
                extraBlankCount = 0
            ),
            selectedClasses = listOf(4, 5),
            allowedClassIds = listOf(4, 5)
        )
        assertEquals(4, multiPages.size)
        assertEquals(listOf(1, 2, 3, 4), multiPages.map { it.pageNumber })
        assertEquals(listOf("101", "102", "103", "104"), multiPages.map { it.item.serialText })
    }

    @Test
    fun applyStudentProfileFieldUpdatesCreatesMissingCustomFieldsAndUpdatesStudents() {
        val settings = sampleSettings()
        val st = Student(id = "s1", name = "তানভীর", guardian = "", cls = 5, roll = 7)
        val cfg = TestimonialConfig()

        val (updatedStudents, nextSettings) = applyStudentProfileFieldUpdates(
            students = listOf(st),
            settings = settings,
            config = cfg,
            updatedMap = mapOf(
                "s1" to TestimonialStudentOverride(
                    fatherName = "মোঃ হাসিব",
                    motherName = "নাজমা বেগম",
                    dob = "১০/১০/২০১৫"
                )
            )
        )

        assertTrue(nextSettings.customFields.any { it.key == "CF_MOTHER_NAME" && it.label == "মাতার নাম" })
        assertTrue(nextSettings.customFields.any { it.key == "CF_DOB" && it.label == "জন্মতারিখ" })
        assertEquals(1, updatedStudents.size)
        assertEquals("মোঃ হাসিব", updatedStudents.first().guardian)
        assertEquals("নাজমা বেগম", updatedStudents.first().x["CF_MOTHER_NAME"])
        assertEquals("১০/১০/২০১৫", updatedStudents.first().x["CF_DOB"])
    }

    @Test
    fun configClampsLogoSideOrnamentAndWatermarkOptionsAndAssetsUpdateBySlot() {
        val low = TestimonialConfig(
            sideDesignSizePt = 10f,
            logoSizePt = 5f,
            watermarkAlpha = 0.001f
        )
        assertEquals(48f, low.safeSideDesignSizePt, 0.01f)
        assertEquals(34f, low.safeLogoSizePt, 0.01f)
        assertEquals(0.04f, low.safeWatermarkAlpha, 0.001f)

        val high = TestimonialConfig(
            sideDesignSizePt = 300f,
            logoSizePt = 140f,
            logoCenterPullPt = 200f,
            logoOffsetYPt = 80f,
            watermarkAlpha = 0.9f,
            watermarkOffsetYPt = 200f,
            watermarkScale = 5f,
            watermarkStretchX = 4f,
            watermarkStretchY = 4f,
            bodyTopGapPt = 300f,
            marginInches = 3.5f,
            leftBindingMarginInches = 3.5f,
            sideDesignMode = TestimonialSideDesignMode.FULL_FRAME
        )
        assertEquals(160f, high.safeSideDesignSizePt, 0.01f)
        assertEquals(80f, high.safeLogoSizePt, 0.01f)
        assertEquals(110f, high.safeLogoCenterPullPt, 0.01f)
        assertEquals(40f, high.safeLogoOffsetYPt, 0.01f)
        assertEquals(0.30f, high.safeWatermarkAlpha, 0.001f)
        assertEquals(90f, high.safeWatermarkOffsetYPt, 0.01f)
        assertEquals(1.80f, high.safeWatermarkScale, 0.01f)
        assertEquals(1.80f, high.safeWatermarkStretchX, 0.01f)
        assertEquals(1.80f, high.safeWatermarkStretchY, 0.01f)
        assertEquals(130f, high.safeBodyTopGapPt, 0.01f)
        assertEquals(2.00f, high.safeMarginInches, 0.001f)
        assertEquals(2.00f, high.safeLeftBindingMarginInches, 0.001f)
        assertEquals(TestimonialSideDesignMode.FULL_FRAME, high.sideDesignMode)

        val emptyAssets = TestimonialCustomAssets()
        TestimonialAssetSlot.entries.forEach { slot ->
            assertEquals(null, emptyAssets.bitmapFor(slot))
            assertEquals(emptyAssets, emptyAssets.withUpdated(slot, null))
        }

        val defaultCfg = TestimonialConfig()
        assertEquals(TestimonialPageSize.US_LEGAL, defaultCfg.pageSize)
        assertEquals(1008, TestimonialPageSize.US_LEGAL.widthPt)
        assertEquals(612, TestimonialPageSize.US_LEGAL.heightPt)
        assertEquals(842, TestimonialPageSize.A4.widthPt)
        assertEquals(595, TestimonialPageSize.A4.heightPt)
        assertEquals(0.125f, defaultCfg.marginInches, 0.001f)
        assertEquals(0.125f, defaultCfg.safeMarginInches, 0.001f)
        assertEquals(0.125f, TestimonialConfig(marginInches = 0.01f).safeMarginInches, 0.001f)
        assertEquals(1.00f, defaultCfg.leftBindingMarginInches, 0.001f)
        assertEquals(0.50f, TestimonialConfig(leftBindingMarginInches = 0.10f).safeLeftBindingMarginInches, 0.001f)
        assertEquals(72f, defaultCfg.safeLeftBindingMarginPt, 0.01f)
        assertTrue(defaultCfg.showSignatureLine)
        assertEquals(4.2f, defaultCfg.safeSignatureLabelToLineGapPt, 0.01f)
        assertEquals(4.8f, defaultCfg.safeSignatureLineToImageGapPt, 0.01f)
        assertEquals(52f, defaultCfg.safeBodyTopGapPt, 0.01f)
        assertEquals(26f, defaultCfg.safeLogoCenterPullPt, 0.01f)
        assertEquals(-18f, defaultCfg.safeWatermarkOffsetYPt, 0.01f)
        assertEquals(TestimonialSerialMode.SESSION_CLASS_ROLL, defaultCfg.serialMode)
        assertEquals(TestimonialPlanner.todayBanglaDateString(SeatPlanNumeralMode.BENGALI), TestimonialPlanner.resolvedIssueDate(defaultCfg))
        assertEquals("১২/১২/২০২৬ খ্রি.", TestimonialPlanner.resolvedIssueDate(defaultCfg.copy(issueDate = "১২/১২/২০২৬ খ্রি.")))

        assertEquals(18.8f, defaultCfg.safeSchoolFontPt, 0.01f)
        assertEquals(20.5f, defaultCfg.safeBannerFontPt, 0.01f)
        assertEquals(12.0f, defaultCfg.safeGovtHeaderFontPt, 0.01f)
        assertEquals(12.0f, defaultCfg.safeAddressFontPt, 0.01f)
        assertEquals(12.0f, defaultCfg.safeSerialFontPt, 0.01f)
        assertEquals(12.0f, defaultCfg.safeDateFontPt, 0.01f)
        assertEquals(12.0f, defaultCfg.safeBodyFontPt, 0.01f)
        assertEquals(12.0f, defaultCfg.safeSignatureTextFontPt, 0.01f)
        assertEquals(10.5f, defaultCfg.safeCounterfoilSchoolFontPt, 0.01f)
        assertEquals(11.2f, defaultCfg.safeCounterfoilBannerFontPt, 0.01f)
        assertEquals(9.0f, defaultCfg.safeCounterfoilBodyFontPt, 0.01f)
    }

    @Test
    fun singleStudentAndBlankOnlyModesBuildExpectedPages() {
        val settings = sampleSettings()
        val students = listOf(
            Student(id = "c4_1", name = "নাদিম", cls = 4, roll = 1),
            Student(id = "c5_1", name = "রনি", cls = 5, roll = 1),
            Student(id = "c5_2", name = "জনি", cls = 5, roll = 2)
        )

        val singleCfg = TestimonialConfig(
            selectedClass = 5,
            selectionMode = TestimonialSelectionMode.SINGLE_STUDENT,
            singleStudentId = "c5_2",
            extraBlankCount = 0
        )
        val singlePages = TestimonialPlanner.buildMultiClassPages(
            students = students,
            settings = settings,
            baseConfig = singleCfg,
            selectedClasses = listOf(4, 5),
            allowedClassIds = listOf(4, 5)
        )
        assertEquals(1, singlePages.size)
        assertEquals("জনি", singlePages.first().item.studentName)
        assertEquals(false, singlePages.first().item.isBlank)

        val blankCfg = TestimonialConfig(
            selectedClass = 5,
            selectionMode = TestimonialSelectionMode.BLANK_ONLY,
            extraBlankCount = 3
        )
        val blankPages = TestimonialPlanner.buildMultiClassPages(
            students = students,
            settings = settings,
            baseConfig = blankCfg,
            selectedClasses = listOf(4, 5),
            allowedClassIds = listOf(4, 5)
        )
        assertEquals(3, blankPages.size)
        assertTrue(blankPages.all { it.item.isBlank && it.item.studentName.isEmpty() })

        val blankMinZeroCfg = blankCfg.copy(extraBlankCount = 0)
        val blankMinPages = TestimonialPlanner.buildPages(
            students = students,
            settings = settings,
            config = blankMinZeroCfg,
            allowedClassIds = listOf(4, 5)
        )
        assertEquals(1, blankMinPages.size)
        assertTrue(blankMinPages.first().item.isBlank)
    }

    @Test
    fun cornerFormatDefaultsAndTextResolution() {
        val defaultCfg = TestimonialConfig()
        assertEquals(TestimonialLayoutTemplate.CLASSIC_SCROLL, defaultCfg.layoutTemplate)
        assertTrue(TestimonialLayoutTemplate.CLASSIC_SCROLL.isClassic)
        assertTrue(!TestimonialLayoutTemplate.CLASSIC_SCROLL.isBw)
        assertTrue(TestimonialLayoutTemplate.CLASSIC_SCROLL_BW.isClassic)
        assertTrue(TestimonialLayoutTemplate.CLASSIC_SCROLL_BW.isBw)
        assertTrue(!TestimonialLayoutTemplate.MODERN_CORNER_COLOR.isClassic)
        assertTrue(!TestimonialLayoutTemplate.MODERN_CORNER_COLOR.isBw)
        assertTrue(!TestimonialLayoutTemplate.MODERN_CORNER_BW.isClassic)
        assertTrue(TestimonialLayoutTemplate.MODERN_CORNER_BW.isBw)
        assertEquals(TestimonialType.PROTTAYONPATRA, defaultCfg.testimonialType)
        assertEquals(TestimonialBodyPreset.STUDIED_CLASSIC, defaultCfg.bodyPreset)
        assertEquals(
            "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে,",
            TestimonialPlanner.resolvedCornerIntroLine(defaultCfg)
        )

        val settings = sampleSettings()
        val item = TestimonialItem(
            studentId = "s1",
            studentName = "ফারিহা তাবাসসুম",
            fatherName = "মোঃ আসলাম হোসেন",
            motherName = "শাহনাজ পারভীন",
            dateOfBirth = "২৮/১২/২০১৪ খ্রি.",
            cls = 5,
            roll = 1,
            serialText = "২০২৫৫০১",
            sessionYear = "২০২৫"
        )

        val passedCfg = defaultCfg.copy(
            layoutTemplate = TestimonialLayoutTemplate.MODERN_CORNER_COLOR,
            bodyPreset = TestimonialBodyPreset.PASSED_CHARACTER
        )
        assertEquals(
            "এই মর্মে প্রত্যয়ন ও প্রশংসা করা যাচ্ছে যে,",
            TestimonialPlanner.resolvedCornerIntroLine(passedCfg)
        )
        assertTrue(TestimonialPlanner.resolvedCornerRemarkLine(passedCfg, item, settings).contains("সাফল্যের সাথে উত্তীর্ণ"))

        val studiedCfg = defaultCfg.copy(
            layoutTemplate = TestimonialLayoutTemplate.MODERN_CORNER_BW,
            bodyPreset = TestimonialBodyPreset.STUDIED_CLASSIC
        )
        assertEquals(
            "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে,",
            TestimonialPlanner.resolvedCornerIntroLine(studiedCfg)
        )
        assertEquals(
            "এই বিদ্যালয়ে অধ্যয়ন করেছে। তার স্বভাব চরিত্র ভালো।",
            TestimonialPlanner.resolvedCornerRemarkLine(studiedCfg, item, settings)
        )

        val currentCfg = studiedCfg.copy(bodyPreset = TestimonialBodyPreset.CURRENTLY_STUDYING)
        assertTrue(TestimonialPlanner.resolvedCornerRemarkLine(currentCfg, item, settings).contains("নিয়মিত অধ্যয়নরত"))

        val customCfg = studiedCfg.copy(
            bodyPreset = TestimonialBodyPreset.CUSTOM,
            customBodyTemplate = "সে {{CLASS}} শ্রেণিতে রোল {{ROLL}} নিয়ে {{YEAR}} শিক্ষাবর্ষে পড়েছে।"
        )
        assertEquals(
            "সে ৫ম শ্রেণিতে রোল ০১ নিয়ে ২০২৫ শিক্ষাবর্ষে পড়েছে।",
            TestimonialPlanner.resolvedCornerRemarkLine(customCfg, item, settings)
        )

        assertEquals(CornerAcademicDisplayStyle.COMBINED_DOTS, defaultCfg.cornerAcademicStyle)
        assertEquals("", defaultCfg.headTeacherName)
        assertEquals(false, defaultCfg.boldSignatureText)
        assertEquals(9, CornerAcademicDisplayStyle.entries.size)
        val styledCfg = passedCfg.copy(
            cornerAcademicStyle = CornerAcademicDisplayStyle.EIGHT_CARDS_FULL,
            headTeacherName = "মোঃ আব্দুর রহমান",
            boldSignatureText = true
        )
        assertEquals(CornerAcademicDisplayStyle.EIGHT_CARDS_FULL, styledCfg.cornerAcademicStyle)
        assertEquals("মোঃ আব্দুর রহমান", styledCfg.headTeacherName)
        assertTrue(styledCfg.boldSignatureText)

        val stWithAddr = Student(
            id = "s9",
            cls = 5,
            roll = 3,
            name = "রাফি",
            village = "কটুরাকান্দি",
            upazila = "আলফাডাঙ্গা",
            district = "ফরিদপুর"
        )
        assertEquals("কটুরাকান্দি, আলফাডাঙ্গা, ফরিদপুর", TestimonialPlanner.resolveStudentAddress(stWithAddr))
    }

    @Test
    fun prePrimaryCompletionDefaultsAndGuardianResolutionWorkAsExpected() {
        val prePrimaryCls = CustomClassDef(id = 6, nameBn = "প্রাক-প্রাথমিক (৫+)", shortBn = "প্রাক-প্রাথমিক")
        val settings = sampleSettings(
            customFields = listOf(
                CustomFieldDef(key = "CF_FATHER", label = "পিতার নাম"),
                CustomFieldDef(key = "CF_MOTHER", label = "মাতার নাম"),
                CustomFieldDef(key = "CF_GUARDIAN", label = "অভিভাবকের নাম")
            )
        ).copy(customClasses = listOf(prePrimaryCls))

        val completionCfg = TestimonialPlanner.defaultCompletionConfig(
            base = TestimonialConfig(sessionYear = "২০২৬"),
            settings = settings,
            allowedClassIds = listOf(1, 2, 3, 4, 5, 6)
        )

        assertEquals(TestimonialType.PRE_PRIMARY_COMPLETION, completionCfg.testimonialType)
        assertEquals(TestimonialBodyPreset.PRE_PRIMARY_COMPLETION, completionCfg.bodyPreset)
        assertTrue(completionCfg.isCompletionMode)
        assertEquals(6, completionCfg.selectedClass)
        assertEquals(listOf(6), completionCfg.selectedClasses)
        assertEquals(false, completionCfg.showCounterfoil)
        assertEquals(false, completionCfg.showTopMetaRow)
        assertEquals(true, completionCfg.showClassTeacherSignature)
        assertEquals(true, completionCfg.showSignatureDateLine)
        assertEquals(false, completionCfg.showSchoolNameInSignature)
        assertEquals(false, completionCfg.showSchoolAddressInSignature)
        assertEquals(false, completionCfg.showSchoolInSignature)
        assertEquals("প্রধান শিক্ষক", completionCfg.headTeacherTitle)
        assertEquals("শ্রেণি শিক্ষক", completionCfg.classTeacherTitle)
        assertEquals("প্রাক-প্রাথমিক (৫+ বয়সী) সমাপ্তি\nপ্রত্যয়নপত্র", TestimonialPlanner.resolvedBannerTitle(completionCfg))
        assertEquals("", TestimonialPlanner.resolvedClosingLine(completionCfg))

        val stWithGuardianField = Student(
            id = "p1",
            name = "তাসফিয়া",
            guardian = "মোঃ কামাল",
            cls = 6,
            roll = 1,
            x = mapOf(
                "CF_FATHER" to "মোঃ কামাল",
                "CF_MOTHER" to "নাসরিন আক্তার",
                "CF_GUARDIAN" to "মোঃ রফিক (চাচা)"
            )
        )
        assertEquals("মোঃ রফিক (চাচা)", TestimonialPlanner.resolveGuardianName(stWithGuardianField, settings))
        assertEquals(
            "মোছাঃ ফাতেমা",
            TestimonialPlanner.resolveGuardianName(
                stWithGuardianField,
                settings,
                override = TestimonialStudentOverride(guardianName = "মোছাঃ ফাতেমা")
            )
        )

        val stFatherFallback = Student(
            id = "p2",
            name = "সাদমান",
            guardian = "মোঃ জসিম",
            cls = 6,
            roll = 2
        )
        assertEquals("মোঃ জসিম", TestimonialPlanner.resolveGuardianName(stFatherFallback, settings))

        val item = TestimonialItem(
            studentId = "p1",
            studentName = "তাসফিয়া",
            fatherName = "মোঃ কামাল",
            motherName = "নাসরিন আক্তার",
            guardianName = "মোঃ রফিক",
            dateOfBirth = "",
            cls = 6,
            roll = 1,
            serialText = "",
            sessionYear = "২০২৫"
        )
        val tokens = TestimonialPlanner.parseBodyTokens(item, completionCfg, settings)
        val fieldValues = tokens.filterIsInstance<TestimonialBodyToken.Field>().map { it.value }
        assertEquals(
            listOf("তাসফিয়া", "নাসরিন আক্তার", "মোঃ কামাল", "মোঃ রফিক", "০১", "২০২৫"),
            fieldValues
        )

        val (updatedStudents, nextSettings) = applyStudentProfileFieldUpdates(
            students = listOf(stFatherFallback),
            settings = sampleSettings(),
            config = completionCfg,
            updatedMap = mapOf(
                "p2" to TestimonialStudentOverride(
                    fatherName = "মোঃ জসিম",
                    motherName = "রেহানা পারভীন",
                    guardianName = "মোঃ শফিকুল"
                )
            )
        )
        assertTrue(nextSettings.customFields.any { it.key == "CF_GUARDIAN_NAME" && it.label == "অভিভাবকের নাম" })
        assertEquals("মোঃ শফিকুল", updatedStudents.first().x["CF_GUARDIAN_NAME"])
        assertEquals(false, completionCfg.useBindingMargin)
        assertEquals("শিশুর নাম", TestimonialPlanner.resolvedCornerIntroLine(completionCfg))
    }

    @Test
    fun bindingMarginSignatureInsetAndBoldnessControlsClampAndResolveCorrectly() {
        val defaultCfg = TestimonialConfig()
        assertEquals(true, defaultCfg.useBindingMargin)
        assertEquals(defaultCfg.safeLeftBindingMarginPt, defaultCfg.effectiveLeftMarginPt, 0.01f)
        assertEquals(48f, defaultCfg.safeSignatureHorizontalInsetPt, 0.01f)
        assertEquals(0f, defaultCfg.safeTextBoldnessLevel, 0.001f)
        assertEquals(false, defaultCfg.boldGovtAndAddress)
        assertEquals(false, defaultCfg.boldBodyText)
        assertEquals(false, defaultCfg.boldFieldValues)
        assertEquals(false, defaultCfg.boldCounterfoilText)

        val noBindingCfg = defaultCfg.copy(
            useBindingMargin = false,
            marginInches = 0.25f,
            leftBindingMarginInches = 1.50f
        )
        assertEquals(noBindingCfg.safeMarginPt, noBindingCfg.effectiveLeftMarginPt, 0.01f)

        val low = TestimonialConfig(
            signatureHorizontalInsetPt = -20f,
            textBoldnessLevel = -0.5f
        )
        assertEquals(0f, low.safeSignatureHorizontalInsetPt, 0.01f)
        assertEquals(0f, low.safeTextBoldnessLevel, 0.001f)

        val high = TestimonialConfig(
            signatureHorizontalInsetPt = 250f,
            textBoldnessLevel = 2.0f,
            boldGovtAndAddress = true,
            boldBodyText = true,
            boldFieldValues = true,
            boldCounterfoilText = true
        )
        assertEquals(140f, high.safeSignatureHorizontalInsetPt, 0.01f)
        assertEquals(1f, high.safeTextBoldnessLevel, 0.001f)
        assertTrue(high.boldGovtAndAddress)
        assertTrue(high.boldBodyText)
        assertTrue(high.boldFieldValues)
        assertTrue(high.boldCounterfoilText)
    }

    @Test
    fun option1SignatureFooterLinesAndSettingsTeacherFallback() {
        val prePrimary = CustomClassDef(id = 6, nameBn = "প্রাক-প্রাথমিক", shortBn = "প্রাক", syllabusTier = 1)
        val settingsWithTeacher = sampleSettings().copy(
            customClasses = listOf(prePrimary),
            teachers = mapOf(6 to "নওরিন আলম শোভা", 5 to "মোঃ করিম")
        )

        val cfgFromSettings = TestimonialConfig(
            showClassTeacherSignature = true,
            showSignatureDateLine = true,
            showSchoolNameInSignature = true,
            showSchoolAddressInSignature = true,
            classTeacherName = "",
            headTeacherName = "মোঃ আব্দুর রহমান"
        )
        assertEquals(
            listOf("স্বাক্ষর ও তারিখ", "শ্রেণি শিক্ষক", "নওরিন আলম শোভা"),
            TestimonialPlanner.resolveClassTeacherFooterLines(cfgFromSettings, settingsWithTeacher, itemCls = 6)
        )
        assertEquals(
            listOf(
                "স্বাক্ষর ও তারিখ",
                "প্রধান শিক্ষক",
                "মোঃ আব্দুর রহমান",
                "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                "আলফাডাঙ্গা, ফরিদপুর।"
            ),
            TestimonialPlanner.resolveHeadTeacherFooterLines(
                cfg = cfgFromSettings,
                schoolName = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                signPlace = "আলফাডাঙ্গা, ফরিদপুর।"
            )
        )

        val cfgOnlySchoolName = cfgFromSettings.copy(
            showSchoolNameInSignature = true,
            showSchoolAddressInSignature = false
        )
        assertEquals(
            listOf(
                "স্বাক্ষর ও তারিখ",
                "প্রধান শিক্ষক",
                "মোঃ আব্দুর রহমান",
                "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়"
            ),
            TestimonialPlanner.resolveHeadTeacherFooterLines(
                cfg = cfgOnlySchoolName,
                schoolName = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                signPlace = "আলফাডাঙ্গা, ফরিদপুর।"
            )
        )

        val cfgOnlySchoolAddr = cfgFromSettings.copy(
            showSchoolNameInSignature = false,
            showSchoolAddressInSignature = true
        )
        assertEquals(
            listOf(
                "স্বাক্ষর ও তারিখ",
                "প্রধান শিক্ষক",
                "মোঃ আব্দুর রহমান",
                "আলফাডাঙ্গা, ফরিদপুর।"
            ),
            TestimonialPlanner.resolveHeadTeacherFooterLines(
                cfg = cfgOnlySchoolAddr,
                schoolName = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                signPlace = "আলফাডাঙ্গা, ফরিদপুর।"
            )
        )

        val cfgOverrideAndNoDate = cfgFromSettings.copy(
            classTeacherName = "মোছাঃ সালমা খাতুন",
            headTeacherName = "",
            showSignatureDateLine = false,
            showSchoolNameInSignature = false,
            showSchoolAddressInSignature = false
        )
        assertEquals(
            listOf("শ্রেণি শিক্ষক", "মোছাঃ সালমা খাতুন"),
            TestimonialPlanner.resolveClassTeacherFooterLines(cfgOverrideAndNoDate, settingsWithTeacher, itemCls = 6)
        )
        assertEquals(
            listOf("প্রধান শিক্ষক"),
            TestimonialPlanner.resolveHeadTeacherFooterLines(
                cfg = cfgOverrideAndNoDate,
                schoolName = "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                signPlace = "আলফাডাঙ্গা, ফরিদপুর।"
            )
        )

        val cfgHiddenClassTeacher = cfgFromSettings.copy(showClassTeacherSignature = false)
        assertEquals(
            emptyList<String>(),
            TestimonialPlanner.resolveClassTeacherFooterLines(cfgHiddenClassTeacher, settingsWithTeacher, itemCls = 6)
        )
    }

    @Test
    fun signatureHubFallbacksIntegrateCleanlyWithoutOverridingCustomTitles() {
        val settingsWithTeacher = sampleSettings().copy(
            teachers = mapOf(5 to "নাসরিন সুলতানা")
        )
        val defaultTitleCfg = TestimonialConfig(
            showClassTeacherSignature = true,
            showSignatureDateLine = true,
            showSchoolNameInSignature = false,
            showSchoolAddressInSignature = false,
            headTeacherTitle = "প্রধান শিক্ষক",
            headTeacherName = "",
            classTeacherTitle = "শ্রেণি শিক্ষক",
            classTeacherName = ""
        )

        // When using default titles and blank names, Hub fallback supplies both name and Hub designation
        assertEquals(
            listOf("স্বাক্ষর ও তারিখ", "ভারপ্রাপ্ত প্রধান শিক্ষক", "মোঃ সোহরাব হোসেন"),
            TestimonialPlanner.resolveHeadTeacherFooterLines(
                cfg = defaultTitleCfg,
                schoolName = "স্কুল",
                signPlace = "উপজেলা",
                fallbackHeadTeacherName = "মোঃ সোহরাব হোসেন",
                fallbackHeadTeacherTitle = "ভারপ্রাপ্ত প্রধান শিক্ষক"
            )
        )
        assertEquals(
            listOf("স্বাক্ষর ও তারিখ", "শ্রেণি তত্ত্বাবধায়ক", "নাসরিন সুলতানা"),
            TestimonialPlanner.resolveClassTeacherFooterLines(
                cfg = defaultTitleCfg,
                settings = settingsWithTeacher,
                itemCls = 5,
                fallbackClassTeacherTitle = "শ্রেণি তত্ত্বাবধায়ক"
            )
        )

        // Custom per-template override titles remain respected
        val customTitleCfg = defaultTitleCfg.copy(
            headTeacherTitle = "অধ্যক্ষ",
            classTeacherTitle = "সহকারী শিক্ষক"
        )
        assertEquals(
            listOf("স্বাক্ষর ও তারিখ", "অধ্যক্ষ", "মোঃ সোহরাব হোসেন"),
            TestimonialPlanner.resolveHeadTeacherFooterLines(
                cfg = customTitleCfg,
                schoolName = "স্কুল",
                signPlace = "উপজেলা",
                fallbackHeadTeacherName = "মোঃ সোহরাব হোসেন",
                fallbackHeadTeacherTitle = "ভারপ্রাপ্ত প্রধান শিক্ষক"
            )
        )
        assertEquals(
            listOf("স্বাক্ষর ও তারিখ", "সহকারী শিক্ষক", "নাসরিন সুলতানা"),
            TestimonialPlanner.resolveClassTeacherFooterLines(
                cfg = customTitleCfg,
                settings = settingsWithTeacher,
                itemCls = 5,
                fallbackClassTeacherTitle = "শ্রেণি তত্ত্বাবধায়ক"
            )
        )
    }
}


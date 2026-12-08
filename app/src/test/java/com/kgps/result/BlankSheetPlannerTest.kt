package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlankSheetPlannerTest {

    private fun sampleStudents(): List<Student> {
        val c1 = (1..12).map { r ->
            Student(id = "c1-$r", cls = 1, roll = r, name = "শিক্ষার্থী ১-$r")
        }
        val c3 = (1..25).map { r ->
            Student(id = "c3-$r", cls = 3, roll = r, name = "শিক্ষার্থী ৩-$r")
        }
        return (c3 + c1).shuffled()
    }

    @Test
    fun conciseBengaliColumnHeadersAreUsed() {
        val expected = listOf("রোল", "নাম", "পাঠ্যবই", "কাজ", "ভাষা", "অভীক্ষা", "ধারাবাহিক", "লিখিত", "মোট")
        val actual = BlankSheetCatalog.presetColumns(BlankSheetPreset.FULL_MARKS).map { it.titleBn }
        assertEquals(expected, actual)
    }

    @Test
    fun singleClassPaginationAndBengaliOrEnglishNumeralsWork() {
        val settings = Settings(school = "কাজীপাড়া সরকারি প্রাথমিক বিদ্যালয়")
        val bnCfg = BlankSheetConfig(
            selectedClass = 3,
            subjectKey = "SCI",
            term = 2,
            columns = BlankSheetCatalog.presetColumns(BlankSheetPreset.COMPACT_MARKS),
            rowsPerPage = 10,
            numeralStyle = BlankNumeralStyle.BENGALI,
            autoFillRollAndName = true
        )
        val bnPages = BlankSheetPlanner.buildPages(
            students = sampleStudents(),
            settings = settings,
            config = bnCfg,
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )

        assertEquals(3, bnPages.size)
        assertEquals(listOf(10, 10, 5), bnPages.map { it.rows.size })
        assertEquals("৩য়", bnPages[0].classTitleBn)
        assertEquals("বিজ্ঞান", bnPages[0].subjectTitleBn)
        assertEquals("২য় প্রান্তিক", bnPages[0].termTitleBn)
        assertEquals("০১", bnPages[0].rows[0].rollText)
        assertEquals("২৫", bnPages[2].rows[4].rollText)

        // Same config with English numerals: roll/count switch to English while class & term stay Bengali
        val enPages = BlankSheetPlanner.buildPages(
            students = sampleStudents(),
            settings = settings,
            config = bnCfg.copy(numeralStyle = BlankNumeralStyle.ENGLISH),
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )
        assertEquals("৩য়", enPages[0].classTitleBn)
        assertEquals("২য় প্রান্তিক", enPages[0].termTitleBn)
        assertEquals("01", enPages[0].rows[0].rollText)
        assertEquals("25", enPages[2].rows[4].rollText)
    }

    @Test
    fun singleClassAllSubjectsGeneratesEverySubjectInOrder() {
        val cfg = BlankSheetConfig(
            selectedClass = 3,
            subjectKey = BlankSheetCatalog.ALL_SUBJECTS_KEY,
            term = 1,
            rowsPerPage = 15
        )
        val pages = BlankSheetPlanner.buildPages(
            students = sampleStudents(),
            settings = Settings(),
            config = cfg,
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )
        // Class 3 has 8 subjects, 25 students @ 15/page = 2 pages per subject -> 16 pages total
        assertEquals(16, pages.size)
        val distinctSubjects = pages.map { it.subjectTitleBn }.distinct()
        assertEquals(8, distinctSubjects.size)
        assertTrue(distinctSubjects.contains("বাংলা"))
        assertTrue(distinctSubjects.contains("বিজ্ঞান"))
        assertTrue(distinctSubjects.contains("বাংলাদেশ ও বিশ্বপরিচয়"))
        assertEquals(1, pages[0].classPageIndex)
        assertEquals(2, pages[0].classTotalPages)
        assertEquals(1, pages[2].classPageIndex)
        assertEquals("ইংরেজি", pages[2].subjectTitleBn)
    }

    @Test
    fun allClassesAllSubjectsGeneratesFullBatchAcrossClasses() {
        val cfg = BlankSheetConfig(
            selectedClass = null, // সব শ্রেণি
            subjectKey = BlankSheetCatalog.ALL_SUBJECTS_KEY, // সব বিষয়
            term = 1,
            rowsPerPage = 15,
            extraBlankRowsPerClass = 0
        )

        val pages = BlankSheetPlanner.buildPages(
            students = sampleStudents(),
            settings = Settings(),
            config = cfg,
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )

        // Class 1: 12 students -> 1 page * 7 subjects = 7 pages
        // Class 3: 25 students -> 2 pages * 8 subjects = 16 pages
        // Total = 23 pages; Class 2, 4, 5 empty so skipped
        assertEquals(23, pages.size)
        assertEquals(7, pages.count { it.cls == 1 })
        assertEquals(16, pages.count { it.cls == 3 })
        assertEquals("১ম", pages[0].classTitleBn)
        assertEquals("৩য়", pages[7].classTitleBn)
        assertEquals(23, pages.last().globalPageNumber)
        assertEquals(23, pages.last().totalPages)
    }

    @Test
    fun autoFillDisabledProducesBlankRollAndName() {
        val cfg = BlankSheetConfig(
            selectedClass = 1,
            subjectKey = null,
            customSubjectTitle = "হাতের লেখা",
            term = -1,
            customTermTitle = "মাসিক পরীক্ষা",
            columns = BlankSheetCatalog.presetColumns(BlankSheetPreset.COMPACT_MARKS),
            rowsPerPage = 10,
            autoFillRollAndName = false,
            fillRemainingPageRows = true
        )

        val pages = BlankSheetPlanner.buildPages(
            students = sampleStudents(),
            settings = Settings(),
            config = cfg,
            allowedClassIds = listOf(1, 2, 3)
        )

        assertEquals(2, pages.size)
        assertEquals(10, pages[0].rows.size)
        assertEquals(10, pages[1].rows.size)
        assertTrue(pages.all { p -> p.rows.all { it.rollText.isEmpty() && it.nameText.isEmpty() } })
        assertEquals("হাতের লেখা", pages[0].subjectTitleBn)
        assertEquals("মাসিক পরীক্ষা", pages[0].termTitleBn)
    }

    @Test
    fun subjectMaxHintsAdaptPerClassTier() {
        assertEquals(50, BlankSheetCatalog.resolveMaxHint(1, "BAN", "WR"))
        assertEquals(70, BlankSheetCatalog.resolveMaxHint(3, "BAN", "WR"))
        assertEquals(50, BlankSheetCatalog.resolveMaxHint(1, "BAN", "CONT"))
        assertEquals(30, BlankSheetCatalog.resolveMaxHint(3, "SCI", "CONT"))
        assertEquals(100, BlankSheetCatalog.resolveMaxHint(3, "SCI", "TOTAL"))
    }

    @Test
    fun defaultSettingsUsePortraitEnglishNumeralsAndThreeTermTemplateFirst() {
        val defaultCfg = BlankSheetConfig()
        assertEquals(BlankSheetOrientation.PORTRAIT, defaultCfg.orientation)
        assertEquals(BlankNumeralStyle.ENGLISH, defaultCfg.numeralStyle)
        assertEquals(BlankSheetPreset.THREE_TERM_MARKS, BlankSheetPreset.entries.first())
        assertEquals(
            BlankSheetCatalog.presetColumns(BlankSheetPreset.THREE_TERM_MARKS).map { it.id },
            defaultCfg.columns.map { it.id }
        )

        val pages = BlankSheetPlanner.buildPages(
            students = listOf(Student(id = "s1", cls = 3, roll = 1, name = "রাফি")),
            settings = Settings(),
            config = defaultCfg.copy(selectedClass = 3),
            allowedClassIds = listOf(3)
        )
        assertEquals(1, pages.size)
        assertEquals("01", pages.first().rows.first().rollText)
        assertEquals("৩ প্রান্তিক", pages.first().termTitleBn)
        assertEquals(1, pages.first().studentCountOnPage)
    }

    @Test
    fun twentyPerPageStrictlyCapsPageAtTwentyStudentsEvenWithTwentyTwoStudentsOrExtraRows() {
        val twentyTwoStudents = (1..22).map { r ->
            Student(id = "s-$r", cls = 3, roll = r, name = "শিক্ষার্থী $r")
        }
        val cfg = BlankSheetConfig(
            selectedClass = 3,
            subjectKey = "BAN",
            term = 1,
            rowsPerPage = 20,
            extraBlankRowsPerClass = 2
        )
        val pages = BlankSheetPlanner.buildPages(
            students = twentyTwoStudents,
            settings = Settings(),
            config = cfg,
            allowedClassIds = listOf(3)
        )

        // 22 students + 2 extra blank = 24 rows -> Page 1: 20 students, Page 2: 2 students + 2 blank = 4 rows
        assertEquals(2, pages.size)
        assertEquals(20, pages[0].rows.size)
        assertEquals(20, pages[0].studentCountOnPage)
        assertEquals("01", pages[0].rows.first().rollText)
        assertEquals("20", pages[0].rows.last().rollText)

        assertEquals(4, pages[1].rows.size)
        assertEquals(2, pages[1].studentCountOnPage)
        assertEquals("21", pages[1].rows[0].rollText)
        assertEquals("22", pages[1].rows[1].rollText)
        assertEquals("", pages[1].rows[2].rollText)
    }

    @Test
    fun autoFitClassInOneTwoOrThreePagesSplitsRowsEvenly() {
        val thirtySeven = (1..37).map { r ->
            Student(id = "s-$r", cls = 4, roll = r, name = "শিক্ষার্থী $r")
        }
        val twoPagePages = BlankSheetPlanner.buildPages(
            students = thirtySeven,
            settings = Settings(),
            config = BlankSheetConfig(
                selectedClass = 4,
                subjectKey = "BAN",
                term = 1,
                rowFitMode = BlankSheetRowFitMode.AUTO_FIT_PAGES,
                autoFitPageCount = 2
            ),
            allowedClassIds = listOf(4)
        )
        assertEquals(2, twoPagePages.size)
        assertEquals(listOf(19, 18), twoPagePages.map { it.rows.size })
        assertEquals(19, twoPagePages[0].rowsPerPageCapacity)

        val threePagePages = BlankSheetPlanner.buildPages(
            students = thirtySeven,
            settings = Settings(),
            config = BlankSheetConfig(
                selectedClass = 4,
                subjectKey = "BAN",
                term = 1,
                rowFitMode = BlankSheetRowFitMode.AUTO_FIT_PAGES,
                autoFitPageCount = 3
            ),
            allowedClassIds = listOf(4)
        )
        assertEquals(3, threePagePages.size)
        assertEquals(listOf(13, 12, 12), threePagePages.map { it.rows.size })
        assertEquals(13, threePagePages[0].rowsPerPageCapacity)

        val sixtyStudents = (1..60).map { r ->
            Student(id = "big-$r", cls = 5, roll = r, name = "শিক্ষার্থী $r")
        }
        val onePagePages = BlankSheetPlanner.buildPages(
            students = sixtyStudents,
            settings = Settings(),
            config = BlankSheetConfig(
                selectedClass = 5,
                subjectKey = "BAN",
                term = 1,
                rowFitMode = BlankSheetRowFitMode.AUTO_FIT_PAGES,
                autoFitPageCount = 1
            ),
            allowedClassIds = listOf(5)
        )
        assertEquals(1, onePagePages.size)
        assertEquals(60, onePagePages[0].rows.size)
        assertEquals(60, onePagePages[0].rowsPerPageCapacity)
    }

    @Test
    fun independentQrAndBottomCodeTogglesPreserveTemplateId() {
        val students = sampleStudents()
        val withBoth = BlankSheetPlanner.buildPages(
            students = students,
            settings = Settings(),
            config = BlankSheetConfig(selectedClass = 1, includeQrCode = true, includeBarcode = true),
            allowedClassIds = listOf(1)
        ).first()
        val topOffOnly = BlankSheetPlanner.buildPages(
            students = students,
            settings = Settings(),
            config = BlankSheetConfig(selectedClass = 1, includeQrCode = false, includeBarcode = true),
            allowedClassIds = listOf(1)
        ).first()
        val bottomOffOnly = BlankSheetPlanner.buildPages(
            students = students,
            settings = Settings(),
            config = BlankSheetConfig(selectedClass = 1, includeQrCode = true, includeBarcode = false),
            allowedClassIds = listOf(1)
        ).first()

        assertTrue(withBoth.qrPayload.isNotBlank() && withBoth.thinQrPayload.isNotBlank())
        assertTrue(withBoth.barcodeText.isNotBlank() && withBoth.bottomThinQrPayload.isNotBlank())

        assertEquals("", topOffOnly.qrPayload)
        assertEquals("", topOffOnly.thinQrPayload)
        assertTrue(topOffOnly.barcodeText.isNotBlank())
        assertEquals(withBoth.templateId, topOffOnly.templateId)

        assertTrue(bottomOffOnly.qrPayload.isNotBlank())
        assertEquals("", bottomOffOnly.barcodeText)
        assertEquals("", bottomOffOnly.bottomThinQrPayload)
        assertEquals(withBoth.templateId, bottomOffOnly.templateId)
    }

    @Test
    fun multiClassSelectionAndGroupedSubColumnsEncodeAndPlanCorrectly() {
        val groupedCols = listOf(
            BlankSheetCatalog.byId("ROLL")!!.copy(widthWeight = 0.75f),
            BlankSheetCatalog.byId("NAME")!!.copy(widthWeight = 3.0f),
            BlankSheetColumn(
                id = "CUSTOM_SUB_1",
                titleBn = "১ম",
                widthWeight = 0.85f,
                isCustom = true,
                groupBn = "মৌখিক",
                pickerLabelBn = "মৌখিক-১ম"
            ),
            BlankSheetColumn(
                id = "CUSTOM_SUB_2",
                titleBn = "২য়",
                widthWeight = 0.85f,
                isCustom = true,
                groupBn = "মৌখিক",
                pickerLabelBn = "মৌখিক-২য়"
            )
        )
        val cfg = BlankSheetConfig(
            selectedClass = 1,
            selectedClasses = listOf(1, 3),
            subjectKey = "BAN",
            term = 1,
            columns = groupedCols,
            rowsPerPage = 20
        )
        val pages = BlankSheetPlanner.buildPages(
            students = sampleStudents(),
            settings = Settings(),
            config = cfg,
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )

        // Class 1 (12 students -> 1 page) + Class 3 (25 students -> 2 pages) = 3 pages; Class 2 excluded
        assertEquals(3, pages.size)
        assertEquals(listOf(1, 3, 3), pages.map { it.cls })
        assertEquals(listOf("১ম", "৩য়", "৩য়"), pages.map { it.classTitleBn })
        assertEquals(3.0f, pages.first().columns[1].widthWeight, 0.01f)
        assertEquals("মৌখিক", pages.first().columns[2].groupBn)
        assertEquals("মৌখিক", pages.first().columns[3].groupBn)
        assertTrue(pages.first().qrPayload.isNotBlank())
    }

    @Test
    fun monthlyAttendancePresetWithSplitWorkingDaysAndNoTermPlansCleanly() {
        val baseCols = BlankSheetCatalog.presetColumns(BlankSheetPreset.MONTHLY_ATTENDANCE)
        assertEquals(
            listOf("ROLL", "NAME", "M_ATT_01", "M_ATT_02", "M_ATT_03", "M_ATT_04", "M_ATT_05", "M_ATT_TOTAL"),
            baseCols.map { it.id }
        )
        val janCol = baseCols.first { it.id == "M_ATT_01" }
        assertEquals("জানুয়ারি", janCol.titleBn)
        assertEquals(BlankHeaderSplitMode.HORIZONTAL, janCol.headerSplitMode)
        assertEquals(listOf("জানুয়ারি", "কার্যদিবস"), janCol.resolvedHeaderParts())
        val totalCol = baseCols.first { it.id == BlankSheetCatalog.MONTHLY_TOTAL_ID }
        assertEquals("মোট", totalCol.titleBn)
        assertEquals(BlankHeaderSplitMode.HORIZONTAL, totalCol.headerSplitMode)
        assertEquals(listOf("মোট", "কার্যদিবস"), totalCol.resolvedHeaderParts())
        assertEquals(BlankRollNameMode.BOTH, BlankSheetCatalog.rollNameMode(baseCols))

        val rollOnlyCols = BlankSheetCatalog.withRollNameMode(baseCols, BlankRollNameMode.ROLL_ONLY)
        assertEquals(BlankRollNameMode.ROLL_ONLY, BlankSheetCatalog.rollNameMode(rollOnlyCols))
        assertTrue(rollOnlyCols.any { it.id == "ROLL" } && rollOnlyCols.none { it.id == "NAME" })

        val noneCols = BlankSheetCatalog.withRollNameMode(baseCols, BlankRollNameMode.NONE)
        assertEquals(BlankRollNameMode.NONE, BlankSheetCatalog.rollNameMode(noneCols))
        assertTrue(noneCols.none { it.id == "ROLL" || it.id == "NAME" })

        // Split May (11 working days in Term 1, remainder in Term 2)
        val wdMap = mapOf(1 to "20", 2 to "18", 3 to "21", 4 to "19", 5 to "11")
        assertEquals(89, BlankSheetCatalog.sumActiveMonthWorkingDays(baseCols, wdMap))

        val noTermPages = BlankSheetPlanner.buildPages(
            students = sampleStudents().filter { it.cls == 3 },
            settings = Settings(),
            config = BlankSheetConfig(
                selectedClass = 3,
                subjectKey = null,
                customSubjectTitle = "জানু-মে হাজিরা",
                term = 1,
                hideTermInHeader = true,
                columns = rollOnlyCols,
                monthlyWorkingDays = wdMap,
                rowFitMode = BlankSheetRowFitMode.AUTO_FIT_PAGES,
                autoFitPageCount = 1
            ),
            allowedClassIds = listOf(1, 2, 3, 4, 5)
        )

        assertEquals(1, noTermPages.size)
        val page = noTermPages.single()
        assertTrue(page.hideTermInHeader)
        assertEquals("", page.termTitleBn)
        assertEquals("জানু-মে হাজিরা", page.subjectTitleBn)
        assertEquals("11", page.monthlyWorkingDays[5])
        assertTrue(page.sheetRefCode.contains("-MATT-"))
        assertTrue(page.sheetRefCode.contains("-NT-"))
    }

    @Test
    fun headerSplitModesResolveCleanlyWithoutDividingBodyColumns() {
        val hCol = BlankSheetColumn(
            id = "CUSTOM_H",
            titleBn = "উপস্থিতি",
            isCustom = true,
            headerSplitMode = BlankHeaderSplitMode.HORIZONTAL,
            headerSplitParts = listOf("জানুয়ারি", "উপস্থিত")
        )
        val vCol = BlankSheetColumn(
            id = "CUSTOM_V",
            titleBn = "মূল্যায়ন",
            isCustom = true,
            headerSplitMode = BlankHeaderSplitMode.VERTICAL,
            headerSplitParts = listOf("বাম", "ডান")
        )
        val fallbackAutoCol = BlankSheetColumn(
            id = "M_ATT_01",
            titleBn = "জানু\nউপস্থিত",
            headerSplitMode = BlankHeaderSplitMode.HORIZONTAL
        )

        assertEquals(listOf("জানুয়ারি", "উপস্থিত"), hCol.resolvedHeaderParts())
        assertEquals("জানুয়ারি / উপস্থিত", hCol.resolvedHeaderLabel())
        assertEquals(listOf("বাম", "ডান"), vCol.resolvedHeaderParts())
        assertEquals("বাম / ডান", vCol.resolvedHeaderLabel())
        assertEquals(listOf("জানু", "উপস্থিত"), fallbackAutoCol.resolvedHeaderParts())

        val pages = BlankSheetPlanner.buildPages(
            students = sampleStudents().filter { it.cls == 3 },
            settings = Settings(),
            config = BlankSheetConfig(
                selectedClass = 3,
                subjectKey = null,
                customSubjectTitle = "হেডার টেস্ট",
                hideTermInHeader = true,
                columns = listOf(BlankSheetCatalog.byId("ROLL")!!, hCol, vCol),
                rowsPerPage = 30
            ),
            allowedClassIds = listOf(3)
        )

        assertEquals(1, pages.size)
        val page = pages.single()
        // Only the header is divided visually; table columns remain 3 columns in body rows
        assertEquals(3, page.columns.size)
        assertEquals(BlankHeaderSplitMode.HORIZONTAL, page.columns[1].headerSplitMode)
        assertEquals(BlankHeaderSplitMode.VERTICAL, page.columns[2].headerSplitMode)
        assertTrue(page.qrPayload.isNotBlank())
    }

    @Test
    fun customFormBuiltInPresetAndCustomPageFitWorkCleanly() {
        assertTrue(BlankSheetPreset.entries.contains(BlankSheetPreset.MONTHLY_ATTENDANCE))
        assertTrue(BlankSheetPreset.entries.contains(BlankSheetPreset.CUSTOM_FORM))

        val customCols = BlankSheetCatalog.presetColumns(BlankSheetPreset.CUSTOM_FORM)
        assertTrue(BlankSheetCatalog.isCustomOnlyForm(customCols))
        assertEquals(
            com.kgps.result.ai.ClassSheetKind.CUSTOM_FORM,
            SheetQrCodec.inferSheetKindAndScope(customCols).first
        )

        val twentyFive = (1..25).map { r ->
            Student(id = "cf-$r", cls = 3, roll = r, name = "শিক্ষার্থী $r")
        }
        val fourPagePages = BlankSheetPlanner.buildPages(
            students = twentyFive,
            settings = Settings(),
            config = BlankSheetConfig(
                selectedClass = 3,
                subjectKey = null,
                customSubjectTitle = "কাস্টম মূল্যায়ন",
                columns = customCols,
                rowFitMode = BlankSheetRowFitMode.AUTO_FIT_PAGES,
                autoFitPageCount = 4
            ),
            allowedClassIds = listOf(3)
        )
        assertEquals(4, fourPagePages.size)
        assertEquals(listOf(7, 6, 6, 6), fourPagePages.map { it.rows.size })
        assertEquals(listOf(1, 2, 3, 4), fourPagePages.map { it.classPageIndex })
        assertTrue(fourPagePages.all { it.classTotalPages == 4 && it.qrPayload.isNotBlank() })

        val thirtySeven = (1..37).map { r ->
            Student(id = "cf5-$r", cls = 4, roll = r, name = "শিক্ষার্থী $r")
        }
        val fivePagePages = BlankSheetPlanner.buildPages(
            students = thirtySeven,
            settings = Settings(),
            config = BlankSheetConfig(
                selectedClass = 4,
                columns = customCols,
                rowFitMode = BlankSheetRowFitMode.AUTO_FIT_PAGES,
                autoFitPageCount = 5
            ),
            allowedClassIds = listOf(4)
        )
        assertEquals(5, fivePagePages.size)
        assertEquals(listOf(8, 8, 7, 7, 7), fivePagePages.map { it.rows.size })
    }

    @Test
    fun perClassAutoFitPagesAndSmartSuggestionWorkTogether() {
        val c1Students = (1..45).map { r -> Student(id = "c1-$r", cls = 1, roll = r, name = "প্রথম $r") }
        val c5Students = (1..80).map { r -> Student(id = "c5-$r", cls = 5, roll = r, name = "পঞ্চম $r") }
        val all = c1Students + c5Students

        val baseConfig = BlankSheetConfig(
            selectedClasses = listOf(1, 5),
            subjectKey = "BAN",
            rowFitMode = BlankSheetRowFitMode.AUTO_FIT_PAGES,
            autoFitPageCount = 2,
            autoFitPagesByClass = mapOf(5 to 3)
        )
        assertEquals(2, baseConfig.effectiveAutoFitPagesFor(1))
        assertEquals(3, baseConfig.effectiveAutoFitPagesFor(5))

        val pages = BlankSheetPlanner.buildPages(
            students = all,
            settings = Settings(),
            config = baseConfig,
            allowedClassIds = listOf(1, 5)
        )
        val c1Pages = pages.filter { it.cls == 1 }
        val c5Pages = pages.filter { it.cls == 5 }
        assertEquals(2, c1Pages.size)
        assertEquals(listOf(23, 22), c1Pages.map { it.rows.size })
        assertTrue(c1Pages.all { it.classTotalPages == 2 })
        assertEquals(3, c5Pages.size)
        assertEquals(listOf(27, 27, 26), c5Pages.map { it.rows.size })
        assertTrue(c5Pages.all { it.classTotalPages == 3 })

        // Smart suggestion picks 2 pages for Class 1 (45) and 3 pages for Class 5 (80) in Portrait A4
        val (suggestedBase, suggestedOverrides) = BlankSheetPlanner.suggestAutoFitPagesByClass(
            students = all,
            config = baseConfig.copy(autoFitPagesByClass = emptyMap()),
            activeClasses = listOf(1, 5)
        )
        assertEquals(2, suggestedBase)
        assertEquals(mapOf(5 to 3), suggestedOverrides)

        // JSON serialization round-trip preserves autoFitPagesByClass
        val json = BlankSheetLocalStore.encodeConfigJson(baseConfig)
        val restored = BlankSheetLocalStore.decodeConfigJson(json, BlankSheetConfig())
        assertEquals(2, restored.autoFitPageCount)
        assertEquals(mapOf(5 to 3), restored.autoFitPagesByClass)
    }
}

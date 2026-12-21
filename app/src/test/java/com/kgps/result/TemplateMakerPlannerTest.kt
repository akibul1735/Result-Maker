package com.kgps.result

import com.kgps.result.ai.TemplateMakerAiAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateMakerPlannerTest {

    private fun makePassingStudent(id: String, cls: Int, roll: Int, term: Int): Student {
        val m = mutableMapOf<String, Double>()
        subjectsFor(cls, "ইসলাম").forEach { sub ->
            if (sub.max >= 100) {
                m[mk(sub.key, term, "CONT")] = if (cls <= 2) 40.0 else 25.0
                m[mk(sub.key, term, "WR")] = if (cls <= 2) 40.0 else 55.0
            } else {
                m[mk(sub.key, term, "CONT")] = 40.0
            }
        }
        return Student(
            id = id,
            cls = cls,
            roll = roll,
            name = "শিক্ষার্থী $roll",
            mobile = "0170000000$roll",
            x = mapOf(X_KEY_FATHER to "পিতা $roll", X_KEY_GENDER to "BOY"),
            m = m
        )
    }

    private fun makeFailingStudent(id: String, cls: Int, roll: Int, term: Int): Student {
        val m = mutableMapOf<String, Double>()
        subjectsFor(cls, "ইসলাম").forEach { sub ->
            if (sub.max >= 100) {
                m[mk(sub.key, term, "CONT")] = 5.0
                m[mk(sub.key, term, "WR")] = 5.0
            } else {
                m[mk(sub.key, term, "CONT")] = 5.0
            }
        }
        return Student(
            id = id,
            cls = cls,
            roll = roll,
            name = "অনুত্তীর্ণ $roll",
            x = mapOf(X_KEY_GENDER to "GIRL"),
            m = m
        )
    }

    @Test
    fun parseTemplateJsonValidatesFieldsClampsValuesAndDropsOverlappingGroups() {
        val raw = """
            ```json
            {
              "name": "উপবৃত্তি তালিকা ছক",
              "pageSize": "LEGAL",
              "orientation": "LANDSCAPE",
              "margins": { "top": 0.05, "bottom": 3.5, "left": 0.5, "right": 0.5 },
              "leftLogo": "GOVT_SEAL",
              "rightLogo": "UNKNOWN_LOGO",
              "logoSizePt": 200,
              "showPadDivider": true,
              "padDividerStyle": "THICK",
              "padDividerGapBelowPt": 150,
              "headerLines": [{ "text": "{{school_name}}", "fontPt": 40, "bold": true }],
              "dataSource": "STUDENTS",
              "columns": [
                { "header": "ক্রমিক", "fieldKey": "serial", "widthWeight": 0.05 },
                { "header": "নাম", "fieldKey": "name", "widthWeight": 2.0 },
                { "header": "অজানা ঘর", "fieldKey": "not_a_real_key", "widthWeight": 1.0 },
                { "header": "মন্তব্য", "fieldKey": "blank", "widthWeight": 12.0 }
              ],
              "headerGroups": [
                { "label": "বৈধ গ্রুপ", "startCol": 1, "span": 2 },
                { "label": "ওভারল্যাপ গ্রুপ", "startCol": 2, "span": 2 },
                { "label": "ছোট গ্রুপ", "startCol": 0, "span": 1 },
                { "label": "বাইরে গ্রুপ", "startCol": 3, "span": 3 }
              ],
              "tableFontPt": 2.0,
              "rowHeightPt": 120.0,
              "isColored": true,
              "accentHex": "#1B5E20"
            }
            ```
        """.trimIndent()

        val parsed = TemplateMakerAiAnalyzer.parseTemplateJson(raw, Settings(), "noto_serif", "times_new_roman")

        assertEquals(TemplatePageSize.LEGAL, parsed.pageSize)
        assertEquals(TemplateOrientation.LANDSCAPE, parsed.orientation)
        assertEquals(0.20f, parsed.marginTopIn, 0.001f)
        assertEquals(1.60f, parsed.marginBottomIn, 0.001f)
        assertFalse(parsed.linkMargins)
        assertTrue(parsed.showLeftLogo)
        assertEquals(ResultSummaryHeaderAsset.GOVT_SEAL, parsed.leftLogoAsset)
        assertFalse(parsed.showRightLogo)
        assertEquals(88f, parsed.logoSizePt, 0.001f)
        assertEquals(80f, parsed.padDividerGapBelowPt, 0.001f)
        assertEquals(22f, parsed.headerLines.first().fontPt, 0.001f)
        assertEquals(listOf("serial", "name", "", ""), parsed.columns.map { it.fieldKey })
        assertEquals(0.35f, parsed.columns[0].widthWeight, 0.001f)
        assertEquals(6.0f, parsed.columns[3].widthWeight, 0.001f)
        assertEquals(1, parsed.headerGroups.size)
        assertEquals("বৈধ গ্রুপ", parsed.headerGroups.first().label)
        assertEquals(6.5f, parsed.tableFontPt, 0.001f)
        assertEquals(64f, parsed.rowHeightPt, 0.001f)
        assertEquals(ResultSummaryColorMode.COLOR, parsed.colorMode)
        assertEquals("#1B5E20", parsed.accentHex)
    }

    @Test
    fun studentsAutofillPlaceholdersOverridesAndMultiPagePaginationWork() {
        val settings = Settings(
            school = "কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
            schoolAddress = "আলফাডাঙ্গা, ফরিদপুর",
            year = "২০২৬",
            teachers = mapOf(1 to "রহিম উদ্দিন")
        )
        val students = (1..36).map { i ->
            Student(
                id = "s_$i",
                cls = 1,
                roll = i,
                name = "ছাত্র $i",
                x = mapOf(X_KEY_FATHER to "পিতা $i", X_KEY_GENDER to "BOY")
            )
        }
        val template = TemplateStarterCatalog.studentRosterStarter().copy(
            orientation = TemplateOrientation.PORTRAIT,
            selectedClassId = 1,
            rowHeightPt = 28f,
            numeralMode = TabulationNumeralMode.BENGALI,
            cellOverrides = mapOf("0_c8" to "স্বাক্ষরিত")
        )

        val doc = TemplateMakerPlanner.buildDocumentSpec(
            template = template,
            runtime = TemplateRuntimeContext(
                settings = settings,
                resolvedYearText = "2026",
                students = students,
                headTeacherName = "শাহনাজ পারভীন",
                todayFormattedRaw = "17/12/2026",
                allowedClassIds = listOf(1, 2, 3, 4, 5)
            )
        )

        assertEquals("কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়", doc.headerLines.first().text)
        assertTrue(doc.titleLines.first().text.contains("২০২৬"))
        assertEquals("মোট শিক্ষার্থী: ৩৬ জন", doc.footerLeft)
        assertEquals(36, doc.rows.size)
        assertEquals("১", doc.rows[0].cells[0])
        assertEquals("১", doc.rows[0].cells[1])
        assertEquals("ছাত্র ১", doc.rows[0].cells[2])
        assertEquals("স্বাক্ষরিত", doc.rows[0].cells[7])
        assertEquals("", doc.rows[1].cells[7])
        assertTrue("Expected pagination across multiple pages", doc.pages.size >= 2)
        assertEquals(0, doc.pages.first().rowStart)
        assertEquals(36, doc.pages.last().rowEndExclusive)
        assertTrue(doc.pages.last().includeClosingAndSignatures)
    }

    @Test
    fun classSummaryAutofillComputesTotalsAndPassRate() {
        val settings = Settings(school = "টেস্ট স্কুল", year = "2026")
        val students = listOf(
            makePassingStudent("a1", 1, 1, 3),
            makePassingStudent("a2", 1, 2, 3),
            makeFailingStudent("a3", 1, 3, 3),
            makePassingStudent("b1", 2, 1, 3)
        )
        val template = TemplateStarterCatalog.classSummaryStarter().copy(
            selectedTerm = 3,
            numeralMode = TabulationNumeralMode.ENGLISH
        )

        val doc = TemplateMakerPlanner.buildDocumentSpec(
            template = template,
            runtime = TemplateRuntimeContext(
                settings = settings,
                resolvedYearText = "2026",
                students = students,
                allowedClassIds = listOf(1, 2)
            )
        )

        assertEquals(2, doc.rows.size)
        // c3=boys, c4=girls, c5=total, c6=appeared, c7=passed, c8=failed, c9=pass_rate
        assertEquals(listOf("2", "1", "3", "3", "2", "1", "67%"), doc.rows[0].cells.subList(2, 9))
        assertEquals(listOf("1", "0", "1", "1", "1", "0", "100%"), doc.rows[1].cells.subList(2, 9))
        assertEquals("3", doc.totalCells[2])
        assertEquals("1", doc.totalCells[3])
        assertEquals("4", doc.totalCells[4])
        assertEquals("4", doc.totalCells[5])
        assertEquals("3", doc.totalCells[6])
        assertEquals("1", doc.totalCells[7])
        assertEquals("75%", doc.totalCells[8])
    }

    @Test
    fun templateJsonRoundTripPreservesKeyFields() {
        val original = TemplateStarterCatalog.classSummaryStarter("noto_serif", "times_new_roman").copy(
            id = "tpl_roundtrip_1",
            name = "রাউন্ডট্রিপ টেমপ্লেট",
            pageSize = TemplatePageSize.LEGAL,
            orientation = TemplateOrientation.LANDSCAPE,
            linkMargins = false,
            marginTopIn = 0.55f,
            marginLeftIn = 0.35f,
            selectedClassId = 3,
            selectedTerm = 2,
            selectedYearKey = "2025",
            accentHex = "#0F766E",
            aiSummaryNote = "টেস্ট নোট",
            cellOverrides = mapOf("0_c2" to "বিশেষ", "1_c9" to "৯০%")
        )

        val json = TemplateMakerLocalStore.templateToJson(original)
        val restored = TemplateMakerLocalStore.templateFromJson(json)

        assertEquals(original.id, restored.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.pageSize, restored.pageSize)
        assertEquals(original.orientation, restored.orientation)
        assertEquals(original.linkMargins, restored.linkMargins)
        assertEquals(original.marginTopIn, restored.marginTopIn, 0.001f)
        assertEquals(original.marginLeftIn, restored.marginLeftIn, 0.001f)
        assertEquals(original.columns, restored.columns)
        assertEquals(original.headerGroups, restored.headerGroups)
        assertEquals(original.signatureSlots, restored.signatureSlots)
        assertEquals(original.selectedClassId, restored.selectedClassId)
        assertEquals(original.selectedTerm, restored.selectedTerm)
        assertEquals(original.selectedYearKey, restored.selectedYearKey)
        assertEquals(original.accentHex, restored.accentHex)
        assertEquals(original.aiSummaryNote, restored.aiSummaryNote)
        assertEquals(original.cellOverrides, restored.cellOverrides)
    }

    @Test
    fun rowExcludeRestoreCustomInsertAndSerialRenumberingWork() {
        val settings = Settings(school = "টেস্ট স্কুল", year = "2026")
        val students = (1..3).map { i ->
            Student(
                id = "s_$i",
                cls = 1,
                roll = i,
                name = "ছাত্র $i",
                x = mapOf(X_KEY_FATHER to "পিতা $i", X_KEY_GENDER to "BOY")
            )
        }
        val template = TemplateStarterCatalog.studentRosterStarter().copy(
            selectedClassId = 1,
            numeralMode = TabulationNumeralMode.ENGLISH,
            excludedRowKeys = setOf("stu:s_2"),
            customRows = listOf(
                TemplateCustomRow(id = "cr1", insertAfterRowKey = "stu:s_1", cells = mapOf("c3" to "অতিরিক্ত ১", "c8" to "বিশেষ")),
                TemplateCustomRow(id = "cr2", insertAfterRowKey = null, cells = mapOf("c3" to "শেষ সারি"))
            ),
            cellOverrides = mapOf(
                TemplateMakerPlanner.cellOverrideKey("stu:s_3", "c8") to "ঠিক আছে",
                TemplateMakerPlanner.cellOverrideKey("stu:s_1", "c4") to ""
            )
        )
        val runtime = TemplateRuntimeContext(
            settings = settings,
            resolvedYearText = "2026",
            students = students,
            allowedClassIds = listOf(1)
        )

        val doc = TemplateMakerPlanner.buildDocumentSpec(template, runtime)
        assertEquals(5, doc.allRows.size)
        assertEquals(4, doc.rows.size)
        assertEquals(1, doc.excludedRowCount)
        assertEquals(listOf("stu:s_1", "custom:cr1", "stu:s_3", "custom:cr2"), doc.rows.map { it.rowKey })
        assertEquals(listOf("1", "2", "3", "4"), doc.rows.map { it.cells[0] })
        assertEquals("", doc.rows[0].cells[3])
        assertTrue(doc.rows[0].hasManualOverride)
        assertTrue(doc.rows[1].isCustom)
        assertEquals("অতিরিক্ত ১", doc.rows[1].cells[2])
        assertEquals("ঠিক আছে", doc.rows[2].cells[7])
        assertEquals("শেষ সারি", doc.rows[3].cells[2])

        val restoredDoc = TemplateMakerPlanner.buildDocumentSpec(template.copy(excludedRowKeys = emptySet()), runtime)
        assertEquals(5, restoredDoc.rows.size)
        assertEquals(listOf("stu:s_1", "custom:cr1", "stu:s_2", "stu:s_3", "custom:cr2"), restoredDoc.rows.map { it.rowKey })
        assertEquals("ঠিক আছে", restoredDoc.rows[3].cells[7])
    }

    @Test
    fun hiddenColumnRemapsHeaderGroupsAndDefaultValueResolves() {
        val settings = Settings(school = "টেস্ট স্কুল", year = "2026")
        val students = listOf(makePassingStudent("a1", 1, 1, 3))
        val base = TemplateStarterCatalog.classSummaryStarter()
        val updatedCols = base.columns.mapIndexed { idx, col ->
            when (idx) {
                0, 3 -> col.copy(visible = false)
                else -> col
            }
        } + TemplateColumnDef(id = "c10", header = "টীকা", fieldKey = "", defaultValue = "সাল {{year}}")
        val template = base.copy(
            columns = updatedCols,
            numeralMode = TabulationNumeralMode.ENGLISH
        )
        val runtime = TemplateRuntimeContext(
            settings = settings,
            resolvedYearText = "2026",
            students = students,
            allowedClassIds = listOf(1)
        )

        val doc = TemplateMakerPlanner.buildDocumentSpec(template, runtime)
        assertEquals(8, doc.columns.size)
        assertEquals(2, doc.hiddenColumnCount)
        assertEquals(1, doc.effectiveTotalLabelSpan)
        assertEquals(
            listOf(
                TemplateColumnGroup("শিক্ষার্থী সংখ্যা", startCol = 1, span = 2),
                TemplateColumnGroup("ফলাফল বিবরণী", startCol = 3, span = 4)
            ),
            doc.headerGroups
        )
        assertEquals("সাল 2026", doc.rows.first().cells[7])

        val allHidden = TemplateMakerPlanner.buildDocumentSpec(
            template.copy(columns = updatedCols.map { it.copy(visible = false) }),
            runtime
        )
        assertEquals(1, allHidden.columns.size)
    }

    @Test
    fun roundTripPreservesVisibilityExcludedRowsAndCustomRows() {
        val base = TemplateStarterCatalog.studentRosterStarter("noto_serif", "times_new_roman")
        val original = base.copy(
            id = "tpl_roundtrip_v2",
            columns = base.columns.mapIndexed { idx, col ->
                if (idx == base.columns.lastIndex) col.copy(visible = false, defaultValue = "{{year}}") else col
            },
            excludedRowKeys = setOf("stu:s_2", "stu:s_5"),
            customRows = listOf(
                TemplateCustomRow(id = "cr1", insertAfterRowKey = "stu:s_1", cells = mapOf("c3" to "নতুন", "c8" to "")),
                TemplateCustomRow(id = "cr2", insertAfterRowKey = null, cells = mapOf("c3" to "অন্যান্য"))
            )
        )

        val json = TemplateMakerLocalStore.templateToJson(original)
        val restored = TemplateMakerLocalStore.templateFromJson(json)

        assertFalse(restored.columns.last().visible)
        assertEquals("{{year}}", restored.columns.last().defaultValue)
        assertEquals(original.excludedRowKeys, restored.excludedRowKeys)
        assertEquals(original.customRows, restored.customRows)
    }

    @Test
    fun missingAndUnknownPlaceholdersAreStrippedToBlankAndAliasesResolve() {
        val values = mapOf(
            "school_name" to "আদর্শ বিদ্যালয়",
            "student_father" to "আব্দুল করিম",
            "student_dob" to "01/01/2018",
            "today" to "17/12/2026"
        )
        val missing = linkedSetOf<String>()
        val body = TemplateMakerDataBindings.resolvePlaceholders(
            raw = "{{school}} | {{father_name}} | {{dob}} | {{date}} | {{unknown_field}} | {{}} | {{page_num}}",
            values = values,
            preservePageTokens = false,
            onMissing = { missing.add(it) }
        )
        assertEquals("আদর্শ বিদ্যালয় | আব্দুল করিম | 01/01/2018 | 17/12/2026 |  |  | ", body)
        assertFalse(body.contains("{{"))
        assertFalse(body.contains("}}"))
        assertEquals(setOf("unknown_field"), missing)

        val footer = TemplateMakerDataBindings.resolvePlaceholders(
            raw = "পৃষ্ঠা {{page_num}} / {{page_count}} · {{missing_key}}",
            values = values,
            preservePageTokens = true
        )
        assertEquals("পৃষ্ঠা {{page_num}} / {{page_count}} · ", footer)
        assertEquals("পরিষ্কার লেখা ", TemplateMakerDataBindings.stripUnresolvedTokens("পরিষ্কার লেখা {{anything}}"))
    }

    @Test
    fun singleStudentSurveyAndSelectiveFetchGroupsWithDetectedSamplesWork() {
        val settings = Settings(school = "নিজস্ব বিদ্যালয়", schoolAddress = "ঢাকা", year = "2026")
        val student = Student(
            id = "st_7",
            cls = 4,
            roll = 7,
            name = "তানভীর আহমেদ",
            x = mapOf(X_KEY_FATHER to "কামাল উদ্দিন", X_KEY_MOTHER to "সালমা বেগম")
        )
        val household = SurveyHousehold(id = "hh_1", houseNo = "১২", village = "পূর্বপাড়া")
        val child = SurveyChildRecord(id = "ch_1", householdId = "hh_1", name = "নুসরাত", fatherName = "রফিক")

        val template = TemplateStarterCatalog.certificateStarter().copy(
            numeralMode = TabulationNumeralMode.ENGLISH,
            selectedStudentId = "st_7",
            selectedSurveyChildId = "ch_1",
            disabledFetchGroups = setOf(TemplateFetchGroup.SCHOOL.name),
            detectedSamples = mapOf("school_name" to "অন্য নমুনা বিদ্যালয়"),
            fetchedFieldOverrides = mapOf(
                "student_mother" to "কাস্টম মাতা",
                "student_post" to ""
            ),
            introBlocks = listOf(
                TemplateTextBlock("{{school_name}} - {{student_name}} - {{student_mother}} - {{student_post}} - {{survey_name}} - {{survey_house_no}} - {{no_such}}")
            )
        )

        val doc = TemplateMakerPlanner.buildDocumentSpec(
            template = template,
            runtime = TemplateRuntimeContext(
                settings = settings,
                resolvedYearText = "2026",
                students = listOf(student),
                surveyChildren = listOf(child),
                surveyHouseholds = listOf(household),
                allowedClassIds = listOf(1, 2, 3, 4, 5)
            )
        )

        assertEquals(
            "অন্য নমুনা বিদ্যালয় - তানভীর আহমেদ - কাস্টম মাতা -  - নুসরাত - 12 - ",
            doc.introBlocks.first().text
        )
        assertFalse("Explicit empty override should not be marked missing", "student_post" in doc.missingTokens)
        assertTrue("Unknown token should be tracked as missing", "no_such" in doc.missingTokens)
    }

    @Test
    fun smartSampleReplacementAndLiteralReplaceAndNewFieldsRoundTrip() {
        val scanned = SavedTemplate(
            id = "tpl_scan_1",
            name = "অন্য স্কুলের প্রত্যয়ন",
            headerLines = listOf(
                TemplateHeaderLine("দক্ষিণপাড়া সরকারি প্রাথমিক বিদ্যালয়", fontPt = 16f, bold = true, italic = true, colorHex = "#1E3A8A")
            ),
            metaRows = listOf(
                TemplateMetaRow(
                    items = listOf(TemplateMetaItem("পিতার নাম:", "জনাব করিম", boldLabel = true, boldValue = true, underlineValue = true)),
                    fontPt = 11f,
                    spaceBeforePt = 6f,
                    spaceAfterPt = 10f
                )
            ),
            introBlocks = listOf(
                TemplateTextBlock(
                    text = "শিক্ষার্থী রহিম মিয়া আমাদের ছাত্র।",
                    fontPt = 12.5f,
                    italic = true,
                    underline = true,
                    align = TemplateAlign.JUSTIFY,
                    lineHeightMult = 1.75f,
                    spaceBeforePt = 4f,
                    spaceAfterPt = 12f,
                    firstLineIndentPt = 28f,
                    leftIndentPt = 8f,
                    rightIndentPt = 8f,
                    colorHex = "#0F766E"
                )
            ),
            detectedSamples = mapOf("student_name" to "রহিম মিয়া"),
            selectedStudentId = "st_7",
            selectedSurveyChildId = "ch_1",
            disabledFetchGroups = setOf(TemplateFetchGroup.DATE.name),
            fetchedFieldOverrides = mapOf("head_name" to "মিসেস আয়েশা"),
            footerFontPt = 9.5f,
            footerBold = true
        )

        val (smart, smartHits) = TemplateMakerDataBindings.applySmartSampleReplacement(
            scanned,
            setOf(TemplateFetchGroup.SCHOOL, TemplateFetchGroup.STUDENT)
        )
        assertTrue(smartHits >= 3)
        assertEquals("{{school_name}}", smart.headerLines.first().text)
        assertEquals("{{student_father}}", smart.metaRows.first().items.first().valueTemplate)
        assertEquals("শিক্ষার্থী {{student_name}} আমাদের ছাত্র।", smart.introBlocks.first().text)
        assertEquals("দক্ষিণপাড়া সরকারি প্রাথমিক বিদ্যালয়", smart.detectedSamples["school_name"])

        val (lit, litCount) = TemplateMakerDataBindings.replaceLiteralEverywhere(smart, "আমাদের ছাত্র", "অত্র বিদ্যালয়ের শিক্ষার্থী")
        assertEquals(1, litCount)
        assertTrue(lit.introBlocks.first().text.contains("অত্র বিদ্যালয়ের শিক্ষার্থী"))

        val json = TemplateMakerLocalStore.templateToJson(lit)
        val restored = TemplateMakerLocalStore.templateFromJson(json)
        assertEquals(TemplateAlign.JUSTIFY, restored.introBlocks.first().align)
        assertTrue(restored.introBlocks.first().italic)
        assertTrue(restored.introBlocks.first().underline)
        assertEquals(1.75f, restored.introBlocks.first().lineHeightMult, 0.001f)
        assertEquals(28f, restored.introBlocks.first().firstLineIndentPt, 0.001f)
        assertEquals(8f, restored.introBlocks.first().leftIndentPt, 0.001f)
        assertEquals(8f, restored.introBlocks.first().rightIndentPt, 0.001f)
        assertEquals("#0F766E", restored.introBlocks.first().colorHex)
        assertTrue(restored.headerLines.first().italic)
        assertEquals("#1E3A8A", restored.headerLines.first().colorHex)
        assertEquals("st_7", restored.selectedStudentId)
        assertEquals("ch_1", restored.selectedSurveyChildId)
        assertEquals(setOf(TemplateFetchGroup.DATE.name), restored.disabledFetchGroups)
        assertEquals(mapOf("head_name" to "মিসেস আয়েশা"), restored.fetchedFieldOverrides)
        assertEquals("দক্ষিণপাড়া সরকারি প্রাথমিক বিদ্যালয়", restored.detectedSamples["school_name"])
        assertEquals(9.5f, restored.footerFontPt, 0.001f)
        assertTrue(restored.footerBold)
    }

    @Test
    fun parseLogosBox2dMeasuresSizePositionAndLeavesNewLogosUnattached() {
        val raw = """
            {
              "name": "প্রত্যয়ন পত্র",
              "pageSize": "A4",
              "orientation": "PORTRAIT",
              "margins": { "top": 0.5, "bottom": 0.5, "left": 0.5, "right": 0.5 },
              "isColored": false,
              "logoIsColored": true,
              "logos": [
                {
                  "kind": "GOVT_SEAL",
                  "position": "TOP_LEFT",
                  "verticalAlign": "TOP",
                  "box_2d": [50, 100, 120, 200]
                },
                {
                  "kind": "NEW_LOGO",
                  "position": "TOP_RIGHT",
                  "box_2d": [55, 800, 105, 930],
                  "label": "বিদ্যালয়ের মনোগ্রাম"
                },
                {
                  "kind": "DPE_LOGO",
                  "position": "TOP_CENTER",
                  "box_2d": [10, 450, 60, 520]
                },
                {
                  "kind": "CUSTOM_SEAL",
                  "position": "CUSTOM",
                  "box_2d": [420, 380, 500, 620]
                }
              ],
              "headerLines": [{ "text": "{{school_name}}", "fontPt": 14, "bold": true }],
              "showTable": false
            }
        """.trimIndent()

        val parsed = TemplateMakerAiAnalyzer.parseTemplateJson(raw, Settings())
        assertEquals(ResultSummaryColorMode.BW, parsed.colorMode)
        assertEquals(ResultSummaryLogoColorMode.COLOR, parsed.logoColorMode)
        assertTrue(parsed.useCustomLogoSlots)
        assertEquals(4, parsed.logoSlots.size)

        // GOVT_SEAL: box_2d 100..200 of 595 = 59.5pt, 50..120 of 842 = 58.94pt -> snapped square ~59pt, inward offset 59.5 - 36 = 24pt
        val govt = parsed.logoSlots[0]
        assertEquals(TemplateLogoSource.GOVT_SEAL, govt.source)
        assertEquals(TemplateLogoPosition.TOP_LEFT, govt.position)
        assertEquals(TemplateLogoVAlign.TOP, govt.verticalAlign)
        assertTrue(govt.hasRenderableSource)
        assertEquals(59f, govt.widthPt, 1.5f)
        assertEquals(59f, govt.heightPt, 1.5f)
        assertEquals(24f, govt.offsetXPt, 1.5f)

        // NEW_LOGO: rectangular ~77 x 42pt, unattached & NOT rendered
        val newLogo = parsed.logoSlots[1]
        assertEquals(TemplateLogoSource.UNATTACHED_NEW, newLogo.source)
        assertEquals(TemplateLogoPosition.TOP_RIGHT, newLogo.position)
        assertTrue(newLogo.isPendingNew)
        assertFalse(newLogo.hasRenderableSource)
        assertEquals("বিদ্যালয়ের মনোগ্রাম", newLogo.detectedLabel)
        assertEquals(77f, newLogo.widthPt, 1.5f)
        assertEquals(42f, newLogo.heightPt, 1.5f)

        // Legacy flags reflect only renderable left/right slots
        assertTrue(parsed.showLeftLogo)
        assertFalse(parsed.showRightLogo)
        assertEquals(2, parsed.pendingNewLogos().size)

        // DPE_LOGO centered
        val center = parsed.logoSlots[2]
        assertEquals(TemplateLogoPosition.TOP_CENTER, center.position)
        assertEquals(TemplateLogoSource.DPE_LOGO, center.source)

        // CUSTOM_SEAL from scan is safely left unattached so wrong seals are never stamped automatically
        val custom = parsed.logoSlots[3]
        assertEquals(TemplateLogoSource.UNATTACHED_NEW, custom.source)
        assertEquals(TemplateLogoPosition.CUSTOM, custom.position)
        assertFalse(custom.hasRenderableSource)
        assertEquals(0.38f, custom.freeXFrac, 0.01f)
        assertEquals(0.42f, custom.freeYFrac, 0.01f)
    }

    @Test
    fun emptyLogosArrayAndLogoSlotsRoundTripAndPagination() {
        val noLogoRaw = """{ "name": "সাদা ফরম", "logos": [], "showTable": false }"""
        val noLogo = TemplateMakerAiAnalyzer.parseTemplateJson(noLogoRaw, Settings())
        assertTrue(noLogo.useCustomLogoSlots)
        assertTrue(noLogo.resolvedLogoSlots().isEmpty())
        assertFalse(noLogo.showLeftLogo)
        assertFalse(noLogo.showRightLogo)

        val slots = listOf(
            TemplateLogoSlot(
                id = "lg_a",
                enabled = true,
                source = TemplateLogoSource.ATTACHED_IMAGE,
                position = TemplateLogoPosition.TOP_CENTER,
                widthPt = 90f,
                heightPt = 54f,
                lockAspect = false,
                offsetXPt = -12f,
                offsetYPt = 6f,
                localFileName = "logo_abc123.png"
            ),
            TemplateLogoSlot(
                id = "lg_b",
                enabled = false,
                source = TemplateLogoSource.UNATTACHED_NEW,
                position = TemplateLogoPosition.TOP_RIGHT,
                widthPt = 120f,
                heightPt = 120f,
                detectedLabel = "ইউনিসেফ লোগো"
            )
        )
        val tpl = TemplateStarterCatalog.studentRosterStarter().withLogoSlots(slots)
        val restored = TemplateMakerLocalStore.templateFromJson(TemplateMakerLocalStore.templateToJson(tpl))
        assertTrue(restored.useCustomLogoSlots)
        assertEquals(2, restored.logoSlots.size)
        assertEquals("logo_abc123.png", restored.logoSlots[0].localFileName)
        assertEquals(TemplateLogoPosition.TOP_CENTER, restored.logoSlots[0].position)
        assertEquals(90f, restored.logoSlots[0].widthPt, 0.01f)
        assertEquals(54f, restored.logoSlots[0].heightPt, 0.01f)
        assertEquals(-12f, restored.logoSlots[0].offsetXPt, 0.01f)
        assertTrue(restored.logoSlots[1].isPendingNew)
        assertEquals("ইউনিসেফ লোগো", restored.logoSlots[1].detectedLabel)

        // Pagination should account for large renderable TOP_CENTER logo and ignore UNATTACHED_NEW
        val base = TemplateStarterCatalog.studentRosterStarter().copy(orientation = TemplateOrientation.PORTRAIT)
        val withPendingOnly = base.withLogoSlots(
            listOf(TemplateLogoSlot(id = "p", source = TemplateLogoSource.UNATTACHED_NEW, position = TemplateLogoPosition.TOP_CENTER, heightPt = 150f))
        )
        val withNone = base.withLogoSlots(emptyList())
        val withBigCenter = base.withLogoSlots(
            listOf(TemplateLogoSlot(id = "c", source = TemplateLogoSource.GOVT_SEAL, position = TemplateLogoPosition.TOP_CENTER, heightPt = 150f))
        )
        val pagesNone = TemplateMakerPlanner.paginate(withNone, withNone.headerLines, withNone.titleLines, withNone.metaRows, emptyList(), false, 40, emptyList(), withNone.signatureSlots)
        val pagesPending = TemplateMakerPlanner.paginate(withPendingOnly, withPendingOnly.headerLines, withPendingOnly.titleLines, withPendingOnly.metaRows, emptyList(), false, 40, emptyList(), withPendingOnly.signatureSlots)
        val pagesBig = TemplateMakerPlanner.paginate(withBigCenter, withBigCenter.headerLines, withBigCenter.titleLines, withBigCenter.metaRows, emptyList(), false, 40, emptyList(), withBigCenter.signatureSlots)
        assertEquals(pagesNone.first().rowEndExclusive, pagesPending.first().rowEndExclusive)
        assertTrue(pagesBig.first().rowEndExclusive < pagesNone.first().rowEndExclusive)
    }

    @Test
    fun dataModeSwitchingAndPerGroupOverridesWorkCleanly() {
        val otherSchool = "রহিমপুর সরকারি প্রাথমিক বিদ্যালয়"
        val sampleStudent = "আরিফ হাসান"
        val tpl = SavedTemplate(
            id = "dm_1",
            name = "প্রত্যয়ন পত্র",
            showTable = false,
            headerLines = listOf(TemplateHeaderLine(otherSchool)),
            introBlocks = listOf(TemplateTextBlock("প্রত্যয়ন করা যাচ্ছে যে, {{student_name}} আমাদের ছাত্র।")),
            detectedSamples = mapOf(
                "school_name" to otherSchool,
                "student_name" to sampleStudent
            ),
            fetchedFieldOverrides = mapOf(
                "school_address" to "কাস্টম ঠিকানা",
                "student_father" to "করিম মিয়া"
            )
        )
        val settings = Settings(school = "নিজের স্কুল")
        val student = Student(id = "s1", cls = 3, roll = 1, name = "তানভীর")
        val runtime = TemplateRuntimeContext(settings = settings, resolvedYearText = "২০২৬", students = listOf(student))

        val groups = TemplateMakerDataModeHelper.relevantGroups(tpl)
        assertTrue(TemplateFetchGroup.SCHOOL in groups)
        assertTrue(TemplateFetchGroup.STUDENT in groups)
        assertEquals(TemplateDataMode.SCHOOL, TemplateMakerDataModeHelper.overallMode(tpl, groups))
        assertTrue(TemplateMakerDataModeHelper.unlinkedSampleHitCount(tpl, setOf(TemplateFetchGroup.SCHOOL)) > 0)

        // Switching SCHOOL to own school links the literal header while preserving detectedSamples
        val (schoolLinked, hits) = TemplateMakerDataModeHelper.applyGroupMode(tpl, TemplateFetchGroup.SCHOOL, useSchoolData = true)
        assertTrue(hits > 0)
        assertEquals("{{school_name}}", schoolLinked.headerLines.first().text)
        assertEquals(otherSchool, schoolLinked.detectedSamples["school_name"])
        val docSchool = TemplateMakerPlanner.buildDocumentSpec(schoolLinked, runtime)
        assertEquals("নিজের স্কুল", docSchool.headerLines.first().text)

        // Flipping SCHOOL only to template mode produces MIXED mode and restores template school name
        val (mixedTpl, _) = TemplateMakerDataModeHelper.applyGroupMode(schoolLinked, TemplateFetchGroup.SCHOOL, useSchoolData = false)
        assertEquals(TemplateDataMode.MIXED, TemplateMakerDataModeHelper.overallMode(mixedTpl, groups))
        val docMixed = TemplateMakerPlanner.buildDocumentSpec(mixedTpl, runtime)
        assertEquals(otherSchool, docMixed.headerLines.first().text)
        // Student overrides stay intact
        assertEquals("করিম মিয়া", mixedTpl.fetchedFieldOverrides["student_father"])

        // Clearing SCHOOL overrides removes only SCHOOL keys
        val clearedSchool = TemplateMakerDataModeHelper.clearGroupOverrides(mixedTpl, TemplateFetchGroup.SCHOOL)
        assertTrue("school_address" !in clearedSchool.fetchedFieldOverrides)
        assertEquals("করিম মিয়া", clearedSchool.fetchedFieldOverrides["student_father"])

        // Global switch to TEMPLATE sets overallMode to TEMPLATE
        val (allTemplate, _) = TemplateMakerDataModeHelper.applyGlobalMode(clearedSchool, groups, useSchoolData = false)
        assertEquals(TemplateDataMode.TEMPLATE, TemplateMakerDataModeHelper.overallMode(allTemplate, groups))
    }
}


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
}

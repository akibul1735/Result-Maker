package com.kgps.result

import com.kgps.result.ai.TemplateMakerAiAnalyzer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateMakerUpgradeTest {

    @Test
    fun normalizeFieldKeyHandlesSubjectAliasesAndRejectsUnknowns() {
        val valid = setOf("serial", "name", "sub:BAN", "sub:BGW", "sub:SOC", "sub:ENG")
        assertEquals("sub:BGW", TemplateMakerAiAnalyzer.normalizeFieldKey("sub:BGS", valid))
        assertEquals("sub:BGW", TemplateMakerAiAnalyzer.normalizeFieldKey("sub:bgs", valid))
        assertEquals("sub:SOC", TemplateMakerAiAnalyzer.normalizeFieldKey("sub:SOC", valid))
        assertEquals("", TemplateMakerAiAnalyzer.normalizeFieldKey("sub:MUSIC", valid))
        assertEquals("", TemplateMakerAiAnalyzer.normalizeFieldKey("blank", valid))
        assertEquals("", TemplateMakerAiAnalyzer.normalizeFieldKey("   ", valid))
        assertEquals("name", TemplateMakerAiAnalyzer.normalizeFieldKey("name", valid))
    }

    @Test
    fun normalizeHexColorExpandsShortHexAndRejectsInvalid() {
        assertEquals("#AABBCC", TemplateMakerAiAnalyzer.normalizeHexColor("#abc"))
        assertEquals("#123456", TemplateMakerAiAnalyzer.normalizeHexColor("#123456"))
        assertEquals("#0F766E", TemplateMakerAiAnalyzer.normalizeHexColor(" #0f766e "))
        assertEquals("", TemplateMakerAiAnalyzer.normalizeHexColor("#12"))
        assertEquals("", TemplateMakerAiAnalyzer.normalizeHexColor("not-a-color"))
        assertEquals("", TemplateMakerAiAnalyzer.normalizeHexColor(""))
    }

    @Test
    fun parseInlineRichRunsHandlesBoldUnderlineItalicAndUnmatchedFallback() {
        val runs = TemplateMakerPlanner.parseInlineRichRuns(
            "সাধারণ **মোটা** __দাগ__ *বাঁকা* এবং শেষ।"
        )
        assertEquals("সাধারণ ", runs[0].text)
        assertFalse(runs[0].bold || runs[0].underline || runs[0].italic)

        assertTrue(runs.any { it.text == "মোটা" && it.bold && !it.underline && !it.italic })
        assertTrue(runs.any { it.text == "দাগ" && it.underline && !it.bold && !it.italic })
        assertTrue(runs.any { it.text == "বাঁকা" && it.italic && !it.bold && !it.underline })
        assertEquals(" এবং শেষ।", runs.last().text)

        val unmatched = TemplateMakerPlanner.parseInlineRichRuns("অসম্পূর্ণ **চিহ্ন")
        assertEquals("অসম্পূর্ণ **চিহ্ন", unmatched.joinToString("") { it.text })
    }

    @Test
    fun nonTableMultiPagePaginationSplitsLongIntroBlocks() {
        val longParagraph = "এটি একটি দীর্ঘ প্রত্যয়নপত্রের অনুচ্ছেদ যা একাধিক লাইনে ছড়িয়ে যাবে এবং পৃষ্ঠার সীমা অতিক্রম করলে পরের পৃষ্ঠায় স্থানান্তরিত হবে। ".repeat(14)
        val blocks = (1..12).map { idx ->
            TemplateTextBlock(
                text = "অনুচ্ছেদ $idx: $longParagraph",
                fontPt = 13f,
                lineHeightMult = 1.6f,
                spaceAfterPt = 16f
            )
        }
        val template = SavedTemplate(
            id = "tpl_multi_text",
            name = "দীর্ঘ প্রত্যয়ন",
            showTable = false,
            allowMultiPageText = true,
            introBlocks = blocks
        )
        val runtime = TemplateRuntimeContext(
            settings = Settings(school = "টেস্ট বিদ্যালয়", year = "২০২৬"),
            resolvedYearText = "২০২৬",
            students = emptyList()
        )
        val spec = TemplateMakerPlanner.buildDocumentSpec(template, runtime)
        assertTrue("Expected multiple pages for long non-table text, got ${spec.pages.size}", spec.pages.size > 1)
        assertEquals(0, spec.pages.first().introBlockStart)
        assertEquals(blocks.size, spec.pages.last().introBlockEndExclusive)
        for (i in 0 until spec.pages.size - 1) {
            assertEquals(spec.pages[i].introBlockEndExclusive, spec.pages[i + 1].introBlockStart)
        }
    }

    @Test
    fun autoRowHeightExpandsRowsWithLongText() {
        val longText = "অত্যন্ত দীর্ঘ একটি মন্তব্য যা সাধারণ একটি লাইনের মধ্যে ধরে না এবং অবশ্যই একাধিক লাইনে মোড়ানো দরকার যাতে কোনো লেখা কেটে না যায়।"
        val template = SavedTemplate(
            id = "tpl_auto_rh",
            name = "অটো উচ্চতা",
            showTable = true,
            autoRowHeight = true,
            rowHeightPt = 20f,
            dataSource = TemplateDataSource.CUSTOM_BLANK,
            columns = listOf(
                TemplateColumnDef(id = "c1", header = "ক্রমিক", widthWeight = 1f, fieldKey = ""),
                TemplateColumnDef(id = "c2", header = "মন্তব্য", widthWeight = 1.2f, fieldKey = "")
            ),
            fixedRows = listOf(
                listOf("১", "ছোট"),
                listOf("২", longText)
            ),
            minBlankRows = 2
        )
        val runtime = TemplateRuntimeContext(
            settings = Settings(school = "টেস্ট বিদ্যালয়", year = "২০২৬"),
            resolvedYearText = "২০২৬",
            students = emptyList()
        )
        val spec = TemplateMakerPlanner.buildDocumentSpec(template, runtime)
        assertEquals(2, spec.rowHeights.size)
        assertTrue(
            "Expected row 1 (${spec.rowHeights[1]}) > row 0 (${spec.rowHeights[0]}) and > base 20f",
            spec.rowHeights[1] > spec.rowHeights[0] && spec.rowHeights[1] > 20f
        )
    }

    @Test
    fun sanitizeHeaderGroupsSupportsMultiLevelAndRejectsSameLevelOverlap() {
        val groups = listOf(
            TemplateColumnGroup(label = "প্রধান গ্রুপ", startCol = 0, span = 4, level = 0),
            TemplateColumnGroup(label = "ওভারল্যাপ লেভেল ০", startCol = 2, span = 2, level = 0),
            TemplateColumnGroup(label = "উপ-গ্রুপ ক", startCol = 0, span = 2, level = 1),
            TemplateColumnGroup(label = "উপ-গ্রুপ খ", startCol = 2, span = 2, level = 1),
            TemplateColumnGroup(label = "বাইরের গ্রুপ", startCol = 3, span = 3, level = 1)
        )
        val result = TemplateMakerPlanner.sanitizeHeaderGroups(groups, colCount = 4)
        assertEquals(3, result.size)
        assertEquals(1, result.count { it.level == 0 })
        assertEquals(2, result.count { it.level == 1 })
        assertTrue(result.any { it.label == "প্রধান গ্রুপ" })
        assertTrue(result.any { it.label == "উপ-গ্রুপ ক" })
        assertTrue(result.any { it.label == "উপ-গ্রুপ খ" })
    }

    @Test
    fun sanitizeBodyMergesEnforcesBoundsAndRejectsOverlaps() {
        val merges = listOf(
            TemplateCellMerge(rowIdx = 0, colIdx = 0, rowSpan = 2, colSpan = 2),
            TemplateCellMerge(rowIdx = 1, colIdx = 1, rowSpan = 2, colSpan = 2), // overlaps first
            TemplateCellMerge(rowIdx = 2, colIdx = 2, rowSpan = 5, colSpan = 5), // clamped to 2x2
            TemplateCellMerge(rowIdx = 5, colIdx = 0, rowSpan = 2, colSpan = 2), // out of bounds
            TemplateCellMerge(rowIdx = 0, colIdx = 3, rowSpan = 1, colSpan = 1)  // trivial 1x1 dropped
        )
        val result = TemplateMakerPlanner.sanitizeBodyMerges(merges, rowCount = 4, colCount = 4)
        assertEquals(2, result.size)
        assertEquals(TemplateCellMerge(0, 0, 2, 2), result[0])
        assertEquals(TemplateCellMerge(2, 2, 2, 2), result[1])
    }

    @Test
    fun localStoreRoundTripsAllNewFieldsAndLoadsLegacyV1JsonSafely() {
        val original = SavedTemplate(
            id = "tpl_v2_test",
            name = "নতুন সংস্করণ টেমপ্লেট",
            autoRowHeight = false,
            tableBorderStyle = TemplateBorderStyle.DASHED,
            tableHeaderBgHex = "#E2E8F0",
            tableBodyMerges = listOf(TemplateCellMerge(0, 0, 2, 1)),
            referenceImageFileName = "ref_123.jpg",
            showPhotoBox = true,
            photoBoxLabel = "পাসপোর্ট ছবি",
            allowMultiPageText = false,
            logoSlots = listOf(
                TemplateLogoSlot(
                    id = "wm_1",
                    enabled = true,
                    source = TemplateLogoSource.GOVT_SEAL,
                    position = TemplateLogoPosition.CUSTOM,
                    widthPt = 240f,
                    heightPt = 240f,
                    opacity = 0.20f,
                    behindText = true
                )
            ),
            useCustomLogoSlots = true,
            headerGroups = listOf(TemplateColumnGroup("মোট", 0, 2, level = 1)),
            columns = listOf(
                TemplateColumnDef(
                    id = "c1",
                    header = "নাম",
                    fieldKey = "name",
                    headerBgHex = "#DBEAFE",
                    cellBgHex = "#F8FAFC"
                ),
                TemplateColumnDef(id = "c2", header = "রোল", fieldKey = "roll")
            ),
            metaRows = listOf(
                TemplateMetaRow(
                    listOf(
                        TemplateMetaItem(
                            label = "তারিখ",
                            valueTemplate = "",
                            blankFillStyle = TemplateBlankFillStyle.DOTTED_LINE,
                            minBlankWidthPt = 72f
                        )
                    )
                )
            ),
            extraSections = listOf(
                TemplateExtraSection(
                    id = "sec_1",
                    kind = TemplateExtraSectionKind.CHECKLIST,
                    title = "প্রয়োজনীয় কাগজপত্র",
                    items = listOf("জন্ম সনদ", "পাসপোর্ট ছবি"),
                    borderStyle = TemplateBorderStyle.DOTTED
                ),
                TemplateExtraSection(
                    id = "sec_2",
                    kind = TemplateExtraSectionKind.TABLE,
                    title = "অতিরিক্ত ছক",
                    columns = listOf(TemplateColumnDef(id = "sc1", header = "বিবরণ", fieldKey = "")),
                    rows = listOf(listOf("উদাহরণ"))
                )
            )
        )

        val json = TemplateMakerLocalStore.templateToJson(original)
        val restored = TemplateMakerLocalStore.templateFromJson(json)

        assertFalse(restored.autoRowHeight)
        assertEquals(TemplateBorderStyle.DASHED, restored.tableBorderStyle)
        assertEquals("#E2E8F0", restored.tableHeaderBgHex)
        assertEquals(listOf(TemplateCellMerge(0, 0, 2, 1)), restored.tableBodyMerges)
        assertEquals("ref_123.jpg", restored.referenceImageFileName)
        assertTrue(restored.showPhotoBox)
        assertEquals("পাসপোর্ট ছবি", restored.photoBoxLabel)
        assertFalse(restored.allowMultiPageText)
        assertEquals(0.20f, restored.logoSlots.first().opacity, 0.001f)
        assertTrue(restored.logoSlots.first().behindText)
        assertEquals(1, restored.headerGroups.first().level)
        assertEquals("#DBEAFE", restored.columns.first().headerBgHex)
        assertEquals("#F8FAFC", restored.columns.first().cellBgHex)
        assertEquals(TemplateBlankFillStyle.DOTTED_LINE, restored.metaRows.first().items.first().blankFillStyle)
        assertEquals(72f, restored.metaRows.first().items.first().minBlankWidthPt, 0.001f)
        assertEquals(2, restored.extraSections.size)
        assertEquals(TemplateExtraSectionKind.CHECKLIST, restored.extraSections[0].kind)
        assertEquals(TemplateBorderStyle.DOTTED, restored.extraSections[0].borderStyle)
        assertEquals(listOf("জন্ম সনদ", "পাসপোর্ট ছবি"), restored.extraSections[0].items)
        assertEquals(TemplateExtraSectionKind.TABLE, restored.extraSections[1].kind)

        // Legacy v1 JSON without any new fields must decode cleanly with safe defaults
        val legacyV1 = JSONObject(
            """
            {
              "id": "legacy_1",
              "name": "পুরানো টেমপ্লেট",
              "pageSize": "A4",
              "orientation": "PORTRAIT",
              "columns": [{ "id": "c1", "header": "নাম", "fieldKey": "name" }]
            }
            """.trimIndent()
        )
        val fromLegacy = TemplateMakerLocalStore.templateFromJson(legacyV1)
        assertEquals("legacy_1", fromLegacy.id)
        assertTrue(fromLegacy.autoRowHeight)
        assertEquals(TemplateBorderStyle.SOLID, fromLegacy.tableBorderStyle)
        assertEquals("", fromLegacy.tableHeaderBgHex)
        assertTrue(fromLegacy.tableBodyMerges.isEmpty())
        assertTrue(fromLegacy.extraSections.isEmpty())
        assertEquals("", fromLegacy.referenceImageFileName)
        assertFalse(fromLegacy.showPhotoBox)
        assertTrue(fromLegacy.allowMultiPageText)
    }
}

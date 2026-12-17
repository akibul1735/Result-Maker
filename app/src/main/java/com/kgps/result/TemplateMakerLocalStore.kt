package com.kgps.result

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object TemplateMakerLocalStore {
    private const val PREFS_NAME = "template_maker_store_v1"
    private const val KEY_TEMPLATES_JSON = "templates_json"
    private const val KEY_ACTIVE_ID = "active_template_id"
    private const val KEY_PREFERRED_AI_MODEL = "preferred_ai_model_id"
    private const val MAX_TEMPLATES = 40

    fun loadTemplates(ctx: Context, defaultBnFont: String = "", defaultEnFont: String = ""): List<SavedTemplate> {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_TEMPLATES_JSON, null)
        if (raw.isNullOrBlank()) {
            val starters = TemplateStarterCatalog.defaultStarters(defaultBnFont, defaultEnFont)
            saveTemplates(ctx, starters)
            return starters
        }
        val parsed = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { obj -> add(templateFromJson(obj)) }
                }
            }
        }.getOrDefault(emptyList())
        return parsed.ifEmpty {
            TemplateStarterCatalog.defaultStarters(defaultBnFont, defaultEnFont)
        }
    }

    fun saveTemplates(ctx: Context, templates: List<SavedTemplate>) {
        val arr = JSONArray()
        templates.take(MAX_TEMPLATES).forEach { arr.put(templateToJson(it)) }
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEMPLATES_JSON, arr.toString())
            .apply()
    }

    fun upsertTemplate(ctx: Context, template: SavedTemplate, existing: List<SavedTemplate>): List<SavedTemplate> {
        val updated = template.copy(updatedAtMs = System.currentTimeMillis())
        val list = existing.toMutableList()
        val idx = list.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            list[idx] = updated
        } else {
            list.add(0, updated)
        }
        val trimmed = list.take(MAX_TEMPLATES)
        saveTemplates(ctx, trimmed)
        saveActiveTemplateId(ctx, updated.id)
        return trimmed
    }

    fun deleteTemplate(ctx: Context, id: String, existing: List<SavedTemplate>): List<SavedTemplate> {
        val next = existing.filterNot { it.id == id }
        val finalList = next.ifEmpty { listOf(TemplateStarterCatalog.blankFormStarter()) }
        saveTemplates(ctx, finalList)
        return finalList
    }

    fun loadActiveTemplateId(ctx: Context): String? =
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_ACTIVE_ID, null)

    fun saveActiveTemplateId(ctx: Context, id: String) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_ID, id)
            .apply()
    }

    fun loadPreferredAiModel(ctx: Context): String =
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PREFERRED_AI_MODEL, "")
            .orEmpty()
            .trim()

    fun savePreferredAiModel(ctx: Context, modelId: String) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFERRED_AI_MODEL, modelId.trim().removePrefix("models/").trim())
            .apply()
    }

    fun templateToJson(t: SavedTemplate): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("updatedAtMs", t.updatedAtMs)
        put("pageSize", t.pageSize.name)
        put("orientation", t.orientation.name)
        put("linkMargins", t.linkMargins)
        put("marginTopIn", t.marginTopIn.toDouble())
        put("marginBottomIn", t.marginBottomIn.toDouble())
        put("marginLeftIn", t.marginLeftIn.toDouble())
        put("marginRightIn", t.marginRightIn.toDouble())
        put("showPageBorder", t.showPageBorder)
        put("showLeftLogo", t.showLeftLogo)
        put("leftLogoAsset", t.leftLogoAsset.name)
        put("showRightLogo", t.showRightLogo)
        put("rightLogoAsset", t.rightLogoAsset.name)
        put("logoColorMode", t.logoColorMode.name)
        put("logoSizePt", t.logoSizePt.toDouble())
        put("showHeader", t.showHeader)
        put("headerLines", encodeHeaderLines(t.headerLines))
        put("showPadDivider", t.showPadDivider)
        put("padDividerStyle", t.padDividerStyle.name)
        put("padDividerGapBelowPt", t.padDividerGapBelowPt.toDouble())
        put("titleLines", encodeHeaderLines(t.titleLines))
        put("metaRows", JSONArray().apply {
            t.metaRows.forEach { row ->
                put(JSONObject().apply {
                    put("spaceAfterPt", row.spaceAfterPt.toDouble())
                    put("spaceBeforePt", row.spaceBeforePt.toDouble())
                    put("fontPt", row.fontPt.toDouble())
                    put("items", JSONArray().apply {
                        row.items.forEach { it ->
                            put(JSONObject().apply {
                                put("label", it.label)
                                put("valueTemplate", it.valueTemplate)
                                put("align", it.align.name)
                                put("weight", it.weight.toDouble())
                                put("boldLabel", it.boldLabel)
                                put("boldValue", it.boldValue)
                                put("underlineValue", it.underlineValue)
                                put("fontPt", it.fontPt.toDouble())
                            })
                        }
                    })
                })
            }
        })
        put("introBlocks", encodeTextBlocks(t.introBlocks))
        put("showTable", t.showTable)
        put("dataSource", t.dataSource.name)
        put("headerGroups", JSONArray().apply {
            t.headerGroups.forEach { g ->
                put(JSONObject().apply {
                    put("label", g.label)
                    put("startCol", g.startCol)
                    put("span", g.span)
                })
            }
        })
        put("columns", JSONArray().apply {
            t.columns.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("header", c.header)
                    put("widthWeight", c.widthWeight.toDouble())
                    put("fieldKey", c.fieldKey)
                    put("align", c.align.name)
                    put("bold", c.bold)
                    put("totalMode", c.totalMode.name)
                    put("totalCustomText", c.totalCustomText)
                    put("visible", c.visible)
                    put("defaultValue", c.defaultValue)
                })
            }
        })
        put("minBlankRows", t.minBlankRows)
        put("fixedRows", JSONArray().apply {
            t.fixedRows.forEach { r ->
                put(JSONArray().apply { r.forEach { put(it) } })
            }
        })
        put("showTotalRow", t.showTotalRow)
        put("totalLabelSpan", t.totalLabelSpan)
        put("totalLabel", t.totalLabel)
        put("tableFontPt", t.tableFontPt.toDouble())
        put("headerFontPt", t.headerFontPt.toDouble())
        put("rowHeightPt", t.rowHeightPt.toDouble())
        put("headerHeightPt", t.headerHeightPt.toDouble())
        put("headerShading", t.headerShading)
        put("zebraStriping", t.zebraStriping)
        put("borderWidthPt", t.borderWidthPt.toDouble())
        put("tableTopGapPt", t.tableTopGapPt.toDouble())
        put("closingBlocks", encodeTextBlocks(t.closingBlocks))
        put("showSignatures", t.showSignatures)
        put("signatureTopGapPt", t.signatureTopGapPt.toDouble())
        put("signatureSlots", JSONArray().apply {
            t.signatureSlots.forEach { s ->
                put(JSONObject().apply {
                    put("title", s.title)
                    put("subtitleLines", JSONArray().apply { s.subtitleLines.forEach { put(it) } })
                    put("showLine", s.showLine)
                    put("useHeadSignatureImage", s.useHeadSignatureImage)
                    put("showDate", s.showDate)
                    put("dateText", s.dateText)
                    put("align", s.align.name)
                    put("fontPt", s.fontPt.toDouble())
                    put("boldTitle", s.boldTitle)
                    put("italicSubtitle", s.italicSubtitle)
                })
            }
        })
        put("showFooter", t.showFooter)
        put("footerLeft", t.footerLeft)
        put("footerCenter", t.footerCenter)
        put("footerRight", t.footerRight)
        put("showPageNumbers", t.showPageNumbers)
        put("numeralMode", t.numeralMode.name)
        put("colorMode", t.colorMode.name)
        put("accentHex", t.accentHex)
        put("bnFontId", t.bnFontId)
        put("enFontId", t.enFontId)
        put("aiSummaryNote", t.aiSummaryNote)
        if (t.selectedClassId != null) put("selectedClassId", t.selectedClassId)
        put("selectedTerm", t.selectedTerm)
        put("selectedYearKey", t.selectedYearKey)
        put("attendanceYear", t.attendanceYear)
        put("attendanceMonth", t.attendanceMonth)
        put("cellOverrides", JSONObject().apply {
            t.cellOverrides.forEach { (k, v) -> put(k, v) }
        })
        put("excludedRowKeys", JSONArray().apply {
            t.excludedRowKeys.forEach { put(it) }
        })
        put("customRows", JSONArray().apply {
            t.customRows.forEach { cr ->
                put(JSONObject().apply {
                    put("id", cr.id)
                    if (cr.insertAfterRowKey != null) put("insertAfterRowKey", cr.insertAfterRowKey)
                    put("cells", JSONObject().apply {
                        cr.cells.forEach { (k, v) -> put(k, v) }
                    })
                })
            }
        })
        put("footerFontPt", t.footerFontPt.toDouble())
        put("footerBold", t.footerBold)
        put("selectedStudentId", t.selectedStudentId)
        put("selectedSurveyChildId", t.selectedSurveyChildId)
        put("disabledFetchGroups", JSONArray().apply { t.disabledFetchGroups.forEach { put(it) } })
        put("fetchedFieldOverrides", JSONObject().apply { t.fetchedFieldOverrides.forEach { (k, v) -> put(k, v) } })
        put("detectedSamples", JSONObject().apply { t.detectedSamples.forEach { (k, v) -> put(k, v) } })
    }

    fun templateFromJson(o: JSONObject): SavedTemplate {
        val overrides = linkedMapOf<String, String>()
        o.optJSONObject("cellOverrides")?.let { co ->
            val keys = co.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                overrides[k] = co.optString(k, "")
            }
        }
        val excluded = linkedSetOf<String>()
        o.optJSONArray("excludedRowKeys")?.let { arr ->
            for (i in 0 until arr.length()) {
                val key = arr.optString(i).trim()
                if (key.isNotEmpty()) excluded.add(key)
            }
        }
        val customRows = buildList {
            val arr = o.optJSONArray("customRows") ?: return@buildList
            for (i in 0 until arr.length()) {
                val ro = arr.optJSONObject(i) ?: continue
                val id = ro.optString("id").trim().ifBlank { "r_${UUID.randomUUID().toString().take(6)}" }
                val after = if (ro.has("insertAfterRowKey") && !ro.isNull("insertAfterRowKey")) {
                    ro.optString("insertAfterRowKey").ifBlank { null }
                } else null
                val cells = linkedMapOf<String, String>()
                ro.optJSONObject("cells")?.let { co ->
                    val keys = co.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        cells[k] = co.optString(k, "")
                    }
                }
                add(TemplateCustomRow(id = id, insertAfterRowKey = after, cells = cells))
            }
        }
        val disabledGroups = linkedSetOf<String>()
        o.optJSONArray("disabledFetchGroups")?.let { arr ->
            for (i in 0 until arr.length()) {
                val g = arr.optString(i).trim()
                if (g.isNotEmpty()) disabledGroups.add(g)
            }
        }
        val fieldOverrides = linkedMapOf<String, String>()
        o.optJSONObject("fetchedFieldOverrides")?.let { fo ->
            val keys = fo.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                fieldOverrides[k] = fo.optString(k, "")
            }
        }
        val detectedSamples = linkedMapOf<String, String>()
        o.optJSONObject("detectedSamples")?.let { ds ->
            val keys = ds.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = ds.optString(k, "")
                if (v.isNotBlank()) detectedSamples[k] = v
            }
        }
        return SavedTemplate(
            id = o.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
            name = o.optString("name").trim().ifBlank { "সংরক্ষিত টেমপ্লেট" },
            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
            pageSize = TemplatePageSize.fromName(o.optString("pageSize")),
            orientation = TemplateOrientation.fromName(o.optString("orientation")),
            linkMargins = o.optBoolean("linkMargins", true),
            marginTopIn = o.optDouble("marginTopIn", 0.45).toFloat().coerceIn(0.20f, 1.60f),
            marginBottomIn = o.optDouble("marginBottomIn", 0.45).toFloat().coerceIn(0.20f, 1.60f),
            marginLeftIn = o.optDouble("marginLeftIn", 0.45).toFloat().coerceIn(0.20f, 1.60f),
            marginRightIn = o.optDouble("marginRightIn", 0.45).toFloat().coerceIn(0.20f, 1.60f),
            showPageBorder = o.optBoolean("showPageBorder", false),
            showLeftLogo = o.optBoolean("showLeftLogo", true),
            leftLogoAsset = ResultSummaryHeaderAsset.entries.firstOrNull { it.name == o.optString("leftLogoAsset") }
                ?: ResultSummaryHeaderAsset.GOVT_SEAL,
            showRightLogo = o.optBoolean("showRightLogo", true),
            rightLogoAsset = ResultSummaryHeaderAsset.entries.firstOrNull { it.name == o.optString("rightLogoAsset") }
                ?: ResultSummaryHeaderAsset.DPE_LOGO,
            logoColorMode = ResultSummaryLogoColorMode.entries.firstOrNull { it.name == o.optString("logoColorMode") }
                ?: ResultSummaryLogoColorMode.COLOR,
            logoSizePt = o.optDouble("logoSizePt", 48.0).toFloat().coerceIn(28f, 88f),
            showHeader = o.optBoolean("showHeader", true),
            headerLines = decodeHeaderLines(o.optJSONArray("headerLines")),
            showPadDivider = o.optBoolean("showPadDivider", true),
            padDividerStyle = ResultSummaryPadLineStyle.entries.firstOrNull { it.name == o.optString("padDividerStyle") }
                ?: ResultSummaryPadLineStyle.DOUBLE,
            padDividerGapBelowPt = o.optDouble("padDividerGapBelowPt", 12.0).toFloat().coerceIn(4f, 80f),
            titleLines = decodeHeaderLines(o.optJSONArray("titleLines")),
            metaRows = buildList {
                val arr = o.optJSONArray("metaRows") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val ro = arr.optJSONObject(i) ?: continue
                    val itemsArr = ro.optJSONArray("items") ?: continue
                    val items = buildList {
                        for (j in 0 until itemsArr.length()) {
                            val io = itemsArr.optJSONObject(j) ?: continue
                            add(
                                TemplateMetaItem(
                                    label = io.optString("label"),
                                    valueTemplate = io.optString("valueTemplate"),
                                    align = TemplateAlign.fromName(io.optString("align", "LEFT")),
                                    weight = io.optDouble("weight", 1.0).toFloat().coerceIn(0.4f, 4f),
                                    boldLabel = io.optBoolean("boldLabel", true),
                                    boldValue = io.optBoolean("boldValue", false),
                                    underlineValue = io.optBoolean("underlineValue", false),
                                    fontPt = io.optDouble("fontPt", 0.0).toFloat().coerceIn(0f, 18f)
                                )
                            )
                        }
                    }
                    if (items.isNotEmpty()) {
                        add(
                            TemplateMetaRow(
                                items = items,
                                spaceAfterPt = ro.optDouble("spaceAfterPt", 4.0).toFloat().coerceIn(0f, 48f),
                                spaceBeforePt = ro.optDouble("spaceBeforePt", 0.0).toFloat().coerceIn(0f, 48f),
                                fontPt = ro.optDouble("fontPt", 9.5).toFloat().coerceIn(6.5f, 18f)
                            )
                        )
                    }
                }
            },
            introBlocks = decodeTextBlocks(o.optJSONArray("introBlocks")),
            showTable = o.optBoolean("showTable", true),
            dataSource = TemplateDataSource.fromName(o.optString("dataSource")),
            headerGroups = buildList {
                val arr = o.optJSONArray("headerGroups") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val go = arr.optJSONObject(i) ?: continue
                    add(TemplateColumnGroup(go.optString("label"), go.optInt("startCol", 0), go.optInt("span", 2)))
                }
            },
            columns = buildList {
                val arr = o.optJSONArray("columns") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val co = arr.optJSONObject(i) ?: continue
                    add(
                        TemplateColumnDef(
                            id = co.optString("id").trim().ifBlank { "c_${i + 1}" },
                            header = co.optString("header"),
                            widthWeight = co.optDouble("widthWeight", 1.0).toFloat().coerceIn(0.3f, 6f),
                            fieldKey = co.optString("fieldKey"),
                            align = TemplateAlign.fromName(co.optString("align")),
                            bold = co.optBoolean("bold", false),
                            totalMode = TemplateTotalMode.fromName(co.optString("totalMode")),
                            totalCustomText = co.optString("totalCustomText"),
                            visible = co.optBoolean("visible", true),
                            defaultValue = co.optString("defaultValue")
                        )
                    )
                }
            },
            minBlankRows = o.optInt("minBlankRows", 8).coerceIn(1, 60),
            fixedRows = buildList {
                val arr = o.optJSONArray("fixedRows") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val ra = arr.optJSONArray(i) ?: continue
                    add(buildList {
                        for (j in 0 until ra.length()) add(ra.optString(j))
                    })
                }
            },
            showTotalRow = o.optBoolean("showTotalRow", false),
            totalLabelSpan = o.optInt("totalLabelSpan", 1).coerceIn(1, 6),
            totalLabel = o.optString("totalLabel", "মোট"),
            tableFontPt = o.optDouble("tableFontPt", 9.5).toFloat().coerceIn(6.5f, 14f),
            headerFontPt = o.optDouble("headerFontPt", 9.5).toFloat().coerceIn(6.5f, 14f),
            rowHeightPt = o.optDouble("rowHeightPt", 24.0).toFloat().coerceIn(16f, 64f),
            headerHeightPt = o.optDouble("headerHeightPt", 28.0).toFloat().coerceIn(18f, 72f),
            headerShading = o.optBoolean("headerShading", true),
            zebraStriping = o.optBoolean("zebraStriping", false),
            borderWidthPt = o.optDouble("borderWidthPt", 0.65).toFloat().coerceIn(0.35f, 1.8f),
            tableTopGapPt = o.optDouble("tableTopGapPt", 8.0).toFloat().coerceIn(2f, 48f),
            closingBlocks = decodeTextBlocks(o.optJSONArray("closingBlocks")),
            showSignatures = o.optBoolean("showSignatures", true),
            signatureTopGapPt = o.optDouble("signatureTopGapPt", 48.0).toFloat().coerceIn(18f, 160f),
            signatureSlots = buildList {
                val arr = o.optJSONArray("signatureSlots") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val so = arr.optJSONObject(i) ?: continue
                    val subs = buildList {
                        val sa = so.optJSONArray("subtitleLines") ?: return@buildList
                        for (j in 0 until sa.length()) add(sa.optString(j))
                    }
                    add(
                        TemplateSignatureSlot(
                            title = so.optString("title"),
                            subtitleLines = subs,
                            showLine = so.optBoolean("showLine", true),
                            useHeadSignatureImage = so.optBoolean("useHeadSignatureImage", false),
                            showDate = so.optBoolean("showDate", false),
                            dateText = so.optString("dateText"),
                            align = TemplateAlign.fromName(so.optString("align")),
                            fontPt = so.optDouble("fontPt", 9.6).toFloat().coerceIn(6.5f, 16f),
                            boldTitle = so.optBoolean("boldTitle", true),
                            italicSubtitle = so.optBoolean("italicSubtitle", false)
                        )
                    )
                }
            },
            showFooter = o.optBoolean("showFooter", false),
            footerLeft = o.optString("footerLeft"),
            footerCenter = o.optString("footerCenter"),
            footerRight = o.optString("footerRight"),
            showPageNumbers = o.optBoolean("showPageNumbers", true),
            numeralMode = TabulationNumeralMode.entries.firstOrNull { it.name == o.optString("numeralMode") }
                ?: TabulationNumeralMode.BENGALI,
            colorMode = ResultSummaryColorMode.entries.firstOrNull { it.name == o.optString("colorMode") }
                ?: ResultSummaryColorMode.BW,
            accentHex = o.optString("accentHex"),
            bnFontId = o.optString("bnFontId"),
            enFontId = o.optString("enFontId"),
            aiSummaryNote = o.optString("aiSummaryNote"),
            selectedClassId = if (o.has("selectedClassId") && !o.isNull("selectedClassId")) o.optInt("selectedClassId") else null,
            selectedTerm = o.optInt("selectedTerm", 3).coerceIn(0, 3),
            selectedYearKey = o.optString("selectedYearKey"),
            attendanceYear = o.optInt("attendanceYear", 0),
            attendanceMonth = o.optInt("attendanceMonth", 0),
            cellOverrides = overrides,
            excludedRowKeys = excluded,
            customRows = customRows,
            footerFontPt = o.optDouble("footerFontPt", 8.2).toFloat().coerceIn(6.5f, 13f),
            footerBold = o.optBoolean("footerBold", false),
            selectedStudentId = o.optString("selectedStudentId"),
            selectedSurveyChildId = o.optString("selectedSurveyChildId"),
            disabledFetchGroups = disabledGroups,
            fetchedFieldOverrides = fieldOverrides,
            detectedSamples = detectedSamples
        )
    }

    private fun encodeHeaderLines(lines: List<TemplateHeaderLine>) = JSONArray().apply {
        lines.forEach { l ->
            put(JSONObject().apply {
                put("text", l.text)
                put("fontPt", l.fontPt.toDouble())
                put("bold", l.bold)
                put("align", l.align.name)
                put("underline", l.underline)
                put("spaceAfterPt", l.spaceAfterPt.toDouble())
                put("italic", l.italic)
                put("lineHeightMult", l.lineHeightMult.toDouble())
                put("spaceBeforePt", l.spaceBeforePt.toDouble())
                put("colorHex", l.colorHex)
            })
        }
    }

    private fun decodeHeaderLines(arr: JSONArray?): List<TemplateHeaderLine> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    TemplateHeaderLine(
                        text = o.optString("text"),
                        fontPt = o.optDouble("fontPt", 11.0).toFloat().coerceIn(6f, 34f),
                        bold = o.optBoolean("bold", false),
                        align = TemplateAlign.fromName(o.optString("align")),
                        underline = o.optBoolean("underline", false),
                        spaceAfterPt = o.optDouble("spaceAfterPt", 2.0).toFloat().coerceIn(0f, 48f),
                        italic = o.optBoolean("italic", false),
                        lineHeightMult = o.optDouble("lineHeightMult", 1.20).toFloat().coerceIn(1.0f, 2.2f),
                        spaceBeforePt = o.optDouble("spaceBeforePt", 0.0).toFloat().coerceIn(0f, 48f),
                        colorHex = o.optString("colorHex")
                    )
                )
            }
        }
    }

    private fun encodeTextBlocks(blocks: List<TemplateTextBlock>) = JSONArray().apply {
        blocks.forEach { b ->
            put(JSONObject().apply {
                put("text", b.text)
                put("fontPt", b.fontPt.toDouble())
                put("bold", b.bold)
                put("align", b.align.name)
                put("spaceAfterPt", b.spaceAfterPt.toDouble())
                put("italic", b.italic)
                put("underline", b.underline)
                put("lineHeightMult", b.lineHeightMult.toDouble())
                put("spaceBeforePt", b.spaceBeforePt.toDouble())
                put("firstLineIndentPt", b.firstLineIndentPt.toDouble())
                put("leftIndentPt", b.leftIndentPt.toDouble())
                put("rightIndentPt", b.rightIndentPt.toDouble())
                put("colorHex", b.colorHex)
            })
        }
    }

    private fun decodeTextBlocks(arr: JSONArray?): List<TemplateTextBlock> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    TemplateTextBlock(
                        text = o.optString("text"),
                        fontPt = o.optDouble("fontPt", 9.5).toFloat().coerceIn(6f, 30f),
                        bold = o.optBoolean("bold", false),
                        align = TemplateAlign.fromName(o.optString("align", "LEFT")),
                        spaceAfterPt = o.optDouble("spaceAfterPt", 5.0).toFloat().coerceIn(0f, 48f),
                        italic = o.optBoolean("italic", false),
                        underline = o.optBoolean("underline", false),
                        lineHeightMult = o.optDouble("lineHeightMult", 1.38).toFloat().coerceIn(1.0f, 2.4f),
                        spaceBeforePt = o.optDouble("spaceBeforePt", 0.0).toFloat().coerceIn(0f, 48f),
                        firstLineIndentPt = o.optDouble("firstLineIndentPt", 0.0).toFloat().coerceIn(0f, 120f),
                        leftIndentPt = o.optDouble("leftIndentPt", 0.0).toFloat().coerceIn(0f, 140f),
                        rightIndentPt = o.optDouble("rightIndentPt", 0.0).toFloat().coerceIn(0f, 140f),
                        colorHex = o.optString("colorHex")
                    )
                )
            }
        }
    }
}

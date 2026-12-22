package com.kgps.result

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.kgps.result.ai.VisionImageOptimizer
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SavedTemplateLogoFile(
    val fileName: String,
    val widthPx: Int,
    val heightPx: Int
)

object TemplateMakerLocalStore {
    private const val PREFS_NAME = "template_maker_store_v1"
    private const val KEY_TEMPLATES_JSON = "templates_json"
    private const val KEY_ACTIVE_ID = "active_template_id"
    private const val KEY_PREFERRED_AI_MODEL = "preferred_ai_model_id"
    private const val LOGO_DIR_NAME = "template_logos"
    private const val REF_DIR_NAME = "template_refs"
    private const val MAX_LOGO_SIDE_PX = 720
    private const val MAX_REF_SIDE_PX = 2048
    private const val MAX_LOGO_BYTES = 5L * 1024L * 1024L
    private const val MAX_REF_BYTES = 12L * 1024L * 1024L
    private const val MAX_TEMPLATES = 40
    private val SAFE_LOGO_FILE_RE = Regex("^[a-zA-Z0-9._-]+\\.png$")
    private val SAFE_REF_FILE_RE = Regex("^[a-zA-Z0-9._-]+\\.(jpg|jpeg|png)$")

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
        if (list.size > MAX_TEMPLATES) {
            pruneUnusedLogoFiles(ctx, trimmed)
        }
        return trimmed
    }

    fun deleteTemplate(ctx: Context, id: String, existing: List<SavedTemplate>): List<SavedTemplate> {
        val next = existing.filterNot { it.id == id }
        val finalList = next.ifEmpty { listOf(TemplateStarterCatalog.blankFormStarter()) }
        saveTemplates(ctx, finalList)
        pruneUnusedLogoFiles(ctx, finalList)
        return finalList
    }

    private fun logoDir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, LOGO_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun logoFileOrNull(ctx: Context, fileName: String): File? {
        val clean = fileName.trim()
        if (clean.isEmpty() || clean.contains("..") || !SAFE_LOGO_FILE_RE.matches(clean)) return null
        return File(logoDir(ctx), clean)
    }

    fun saveLogoFromUri(ctx: Context, uri: Uri): SavedTemplateLogoFile? {
        val bmp = VisionImageOptimizer.decodeUriBitmap(
            context = ctx.applicationContext,
            uri = uri,
            maxLongestSide = MAX_LOGO_SIDE_PX
        ) ?: return null
        return try {
            val w = bmp.width
            val h = bmp.height
            if (w <= 0 || h <= 0) return null
            val name = "logo_${UUID.randomUUID().toString().replace("-", "").take(14)}.png"
            val dest = File(logoDir(ctx), name)
            FileOutputStream(dest).use { out ->
                if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) return null
            }
            SavedTemplateLogoFile(fileName = name, widthPx = w, heightPx = h)
        } catch (_: Throwable) {
            null
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    fun loadLogoBitmap(ctx: Context, fileName: String, maxSidePx: Int = 0): Bitmap? {
        val f = logoFileOrNull(ctx, fileName) ?: return null
        if (!f.exists() || f.length() !in 1L..MAX_LOGO_BYTES) return null
        return runCatching {
            if (maxSidePx > 0) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                while ((maxOf(bounds.outWidth, bounds.outHeight) / sample) > maxSidePx * 2) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(
                    f.absolutePath,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                )
            } else {
                BitmapFactory.decodeFile(
                    f.absolutePath,
                    BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                )
            }
        }.getOrNull()
    }

    fun duplicateTemplateLogos(ctx: Context, slots: List<TemplateLogoSlot>): List<TemplateLogoSlot> {
        if (slots.none { it.localFileName.isNotBlank() }) return slots
        return slots.map { slot ->
            val srcFile = logoFileOrNull(ctx, slot.localFileName)
            if (srcFile == null || !srcFile.exists() || srcFile.length() !in 1L..MAX_LOGO_BYTES) {
                slot
            } else {
                val copyName = "logo_${UUID.randomUUID().toString().replace("-", "").take(14)}.png"
                val dest = File(logoDir(ctx), copyName)
                val ok = runCatching { srcFile.copyTo(dest, overwrite = true); true }.getOrDefault(false)
                if (ok) slot.copy(localFileName = copyName) else slot
            }
        }
    }

    fun pruneUnusedLogoFiles(ctx: Context, templates: List<SavedTemplate>) {
        runCatching {
            val dir = File(ctx.applicationContext.filesDir, LOGO_DIR_NAME)
            if (dir.exists() && dir.isDirectory) {
                val referenced = templates
                    .flatMap { it.logoSlots }
                    .map { it.localFileName.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name !in referenced) {
                        f.delete()
                    }
                }
            }
        }
        runCatching {
            val refDir = File(ctx.applicationContext.filesDir, REF_DIR_NAME)
            if (refDir.exists() && refDir.isDirectory) {
                val referencedRefs = templates
                    .map { it.referenceImageFileName.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
                refDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name !in referencedRefs) {
                        f.delete()
                    }
                }
            }
        }
    }

    private fun refDir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, REF_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun refFileOrNull(ctx: Context, fileName: String): File? {
        val clean = fileName.trim()
        if (clean.isEmpty() || clean.contains("..") || !SAFE_REF_FILE_RE.matches(clean)) return null
        return File(refDir(ctx), clean)
    }

    fun saveReferenceImageBitmap(ctx: Context, bitmap: Bitmap): String? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        return runCatching {
            val scaled = VisionImageOptimizer.scaleDownIfNeeded(bitmap, MAX_REF_SIDE_PX)
            val name = "ref_${UUID.randomUUID().toString().replace("-", "").take(14)}.jpg"
            val dest = File(refDir(ctx), name)
            try {
                FileOutputStream(dest).use { out ->
                    if (!scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)) return@runCatching null
                }
                name
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            }
        }.getOrNull()
    }

    fun loadReferenceImageBitmap(ctx: Context, fileName: String, maxSidePx: Int = 1800): Bitmap? {
        val f = refFileOrNull(ctx, fileName) ?: return null
        if (!f.exists() || f.length() !in 1L..MAX_REF_BYTES) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            var sample = 1
            if (maxSidePx > 0) {
                while ((maxOf(bounds.outWidth, bounds.outHeight) / sample) > maxSidePx * 2) {
                    sample *= 2
                }
            }
            BitmapFactory.decodeFile(
                f.absolutePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        }.getOrNull()
    }

    fun duplicateReferenceImage(ctx: Context, fileName: String): String {
        val srcFile = refFileOrNull(ctx, fileName) ?: return ""
        if (!srcFile.exists() || srcFile.length() !in 1L..MAX_REF_BYTES) return ""
        val ext = srcFile.extension.lowercase().ifBlank { "jpg" }
        val copyName = "ref_${UUID.randomUUID().toString().replace("-", "").take(14)}.$ext"
        val dest = File(refDir(ctx), copyName)
        return if (runCatching { srcFile.copyTo(dest, overwrite = true); true }.getOrDefault(false)) copyName else ""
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
                                put("blankFillStyle", it.blankFillStyle.name)
                                put("minBlankWidthPt", it.minBlankWidthPt.toDouble())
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
                    put("level", g.level)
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
                    put("headerBgHex", c.headerBgHex)
                    put("cellBgHex", c.cellBgHex)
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
        put("useCustomLogoSlots", t.useCustomLogoSlots)
        put("logoSlots", encodeLogoSlots(t.logoSlots))
        put("autoRowHeight", t.autoRowHeight)
        put("tableBorderStyle", t.tableBorderStyle.name)
        put("tableHeaderBgHex", t.tableHeaderBgHex)
        put("tableBodyMerges", encodeBodyMerges(t.tableBodyMerges))
        put("extraSections", encodeExtraSections(t.extraSections))
        put("referenceImageFileName", t.referenceImageFileName)
        put("showPhotoBox", t.showPhotoBox)
        put("photoBoxLabel", t.photoBoxLabel)
        put("allowMultiPageText", t.allowMultiPageText)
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
                                    fontPt = io.optDouble("fontPt", 0.0).toFloat().coerceIn(0f, 18f),
                                    blankFillStyle = TemplateBlankFillStyle.fromName(io.optString("blankFillStyle")),
                                    minBlankWidthPt = io.optDouble("minBlankWidthPt", 56.0).toFloat().coerceIn(16f, 220f)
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
                    add(
                        TemplateColumnGroup(
                            label = go.optString("label"),
                            startCol = go.optInt("startCol", 0),
                            span = go.optInt("span", 2),
                            level = go.optInt("level", 0).coerceIn(0, 2)
                        )
                    )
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
                            defaultValue = co.optString("defaultValue"),
                            headerBgHex = co.optString("headerBgHex"),
                            cellBgHex = co.optString("cellBgHex")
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
            detectedSamples = detectedSamples,
            useCustomLogoSlots = o.optBoolean("useCustomLogoSlots", false),
            logoSlots = decodeLogoSlots(o.optJSONArray("logoSlots")),
            autoRowHeight = o.optBoolean("autoRowHeight", true),
            tableBorderStyle = TemplateBorderStyle.fromName(o.optString("tableBorderStyle")),
            tableHeaderBgHex = o.optString("tableHeaderBgHex"),
            tableBodyMerges = decodeBodyMerges(o.optJSONArray("tableBodyMerges")),
            extraSections = decodeExtraSections(o.optJSONArray("extraSections")),
            referenceImageFileName = o.optString("referenceImageFileName").trim().let {
                if (SAFE_REF_FILE_RE.matches(it) && !it.contains("..")) it else ""
            },
            showPhotoBox = o.optBoolean("showPhotoBox", false),
            photoBoxLabel = o.optString("photoBoxLabel", "ছবি").ifBlank { "ছবি" },
            allowMultiPageText = o.optBoolean("allowMultiPageText", true)
        )
    }

    private fun encodeLogoSlots(slots: List<TemplateLogoSlot>) = JSONArray().apply {
        slots.take(6).forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("enabled", s.enabled)
                put("source", s.source.name)
                put("position", s.position.name)
                put("widthPt", s.safeWidthPt.toDouble())
                put("heightPt", s.safeHeightPt.toDouble())
                put("lockAspect", s.lockAspect)
                put("verticalAlign", s.verticalAlign.name)
                put("offsetXPt", s.offsetXPt.toDouble())
                put("offsetYPt", s.offsetYPt.toDouble())
                put("freeXFrac", s.freeXFrac.toDouble())
                put("freeYFrac", s.freeYFrac.toDouble())
                put("localFileName", s.localFileName)
                put("detectedLabel", s.detectedLabel)
                put("opacity", s.safeOpacity.toDouble())
                put("behindText", s.behindText)
            })
        }
    }

    private fun decodeLogoSlots(arr: JSONArray?): List<TemplateLogoSlot> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(6)) {
                val so = arr.optJSONObject(i) ?: continue
                val id = so.optString("id").trim().ifBlank { "lg_${i + 1}" }
                val rawFile = so.optString("localFileName").trim()
                val safeFile = if (SAFE_LOGO_FILE_RE.matches(rawFile) && !rawFile.contains("..")) rawFile else ""
                add(
                    TemplateLogoSlot(
                        id = id,
                        enabled = so.optBoolean("enabled", true),
                        source = TemplateLogoSource.fromName(so.optString("source")),
                        position = TemplateLogoPosition.fromNameOrNull(so.optString("position"))
                            ?: TemplateLogoPosition.TOP_LEFT,
                        widthPt = so.optDouble("widthPt", 48.0).toFloat().coerceIn(18f, 360f),
                        heightPt = so.optDouble("heightPt", 48.0).toFloat().coerceIn(18f, 360f),
                        lockAspect = so.optBoolean("lockAspect", true),
                        verticalAlign = TemplateLogoVAlign.fromName(so.optString("verticalAlign")),
                        offsetXPt = so.optDouble("offsetXPt", 0.0).toFloat().coerceIn(-120f, 140f),
                        offsetYPt = so.optDouble("offsetYPt", 0.0).toFloat().coerceIn(-80f, 40f),
                        freeXFrac = so.optDouble("freeXFrac", 0.08).toFloat().coerceIn(0f, 0.96f),
                        freeYFrac = so.optDouble("freeYFrac", 0.06).toFloat().coerceIn(0f, 0.96f),
                        localFileName = safeFile,
                        detectedLabel = so.optString("detectedLabel").trim().take(60),
                        opacity = so.optDouble("opacity", 1.0).toFloat().coerceIn(0.05f, 1f),
                        behindText = so.optBoolean("behindText", false)
                    )
                )
            }
        }
    }

    private fun encodeBodyMerges(merges: List<TemplateCellMerge>) = JSONArray().apply {
        merges.forEach { m ->
            put(JSONObject().apply {
                put("rowIdx", m.rowIdx)
                put("colIdx", m.colIdx)
                put("rowSpan", m.rowSpan)
                put("colSpan", m.colSpan)
            })
        }
    }

    private fun decodeBodyMerges(arr: JSONArray?): List<TemplateCellMerge> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    TemplateCellMerge(
                        rowIdx = o.optInt("rowIdx", 0).coerceAtLeast(0),
                        colIdx = o.optInt("colIdx", 0).coerceAtLeast(0),
                        rowSpan = o.optInt("rowSpan", 1).coerceIn(1, 20),
                        colSpan = o.optInt("colSpan", 1).coerceIn(1, 20)
                    )
                )
            }
        }
    }

    private fun encodeExtraSections(sections: List<TemplateExtraSection>) = JSONArray().apply {
        sections.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("kind", s.kind.name)
                put("title", s.title)
                put("bodyText", s.bodyText)
                put("spaceBeforePt", s.spaceBeforePt.toDouble())
                put("borderStyle", s.borderStyle.name)
                put("items", JSONArray().apply { s.items.forEach { put(it) } })
                put("columns", JSONArray().apply {
                    s.columns.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("header", c.header)
                            put("widthWeight", c.widthWeight.toDouble())
                            put("fieldKey", c.fieldKey)
                            put("align", c.align.name)
                            put("bold", c.bold)
                            put("headerBgHex", c.headerBgHex)
                            put("cellBgHex", c.cellBgHex)
                        })
                    }
                })
                put("rows", JSONArray().apply {
                    s.rows.forEach { r ->
                        put(JSONArray().apply { r.forEach { put(it) } })
                    }
                })
            })
        }
    }

    private fun decodeExtraSections(arr: JSONArray?): List<TemplateExtraSection> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val items = buildList {
                    val ia = o.optJSONArray("items") ?: return@buildList
                    for (j in 0 until ia.length()) {
                        val txt = ia.optString(j).trim()
                        if (txt.isNotEmpty()) add(txt)
                    }
                }
                val cols = buildList {
                    val ca = o.optJSONArray("columns") ?: return@buildList
                    for (j in 0 until ca.length()) {
                        val co = ca.optJSONObject(j) ?: continue
                        add(
                            TemplateColumnDef(
                                id = co.optString("id").trim().ifBlank { "sc_${j + 1}" },
                                header = co.optString("header"),
                                widthWeight = co.optDouble("widthWeight", 1.0).toFloat().coerceIn(0.3f, 6f),
                                fieldKey = co.optString("fieldKey"),
                                align = TemplateAlign.fromName(co.optString("align")),
                                bold = co.optBoolean("bold", false),
                                headerBgHex = co.optString("headerBgHex"),
                                cellBgHex = co.optString("cellBgHex")
                            )
                        )
                    }
                }
                val rows = buildList {
                    val ra = o.optJSONArray("rows") ?: return@buildList
                    for (j in 0 until ra.length()) {
                        val rowArr = ra.optJSONArray(j) ?: continue
                        add(buildList {
                            for (k in 0 until rowArr.length()) add(rowArr.optString(k))
                        })
                    }
                }
                add(
                    TemplateExtraSection(
                        id = o.optString("id").trim().ifBlank { "sec_${i + 1}" },
                        kind = TemplateExtraSectionKind.fromName(o.optString("kind")),
                        title = o.optString("title"),
                        bodyText = o.optString("bodyText"),
                        columns = cols,
                        rows = rows,
                        items = items,
                        spaceBeforePt = o.optDouble("spaceBeforePt", 8.0).toFloat().coerceIn(0f, 48f),
                        borderStyle = TemplateBorderStyle.fromName(o.optString("borderStyle"))
                    )
                )
            }
        }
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

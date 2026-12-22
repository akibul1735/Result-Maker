package com.kgps.result.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.kgps.result.ResultSummaryColorMode
import com.kgps.result.ResultSummaryHeaderAsset
import com.kgps.result.ResultSummaryLogoColorMode
import com.kgps.result.ResultSummaryPadLineStyle
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateColumnDef
import com.kgps.result.TemplateColumnGroup
import com.kgps.result.TemplateDataSource
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.TemplateHeaderLine
import com.kgps.result.TemplateLogoPosition
import com.kgps.result.TemplateLogoSlot
import com.kgps.result.TemplateLogoSource
import com.kgps.result.TemplateLogoVAlign
import com.kgps.result.TemplateMakerDataBindings
import com.kgps.result.TemplateMakerPlanner
import com.kgps.result.TemplateMetaItem
import com.kgps.result.TemplateMetaRow
import com.kgps.result.TemplateOrientation
import com.kgps.result.TemplatePageSize
import com.kgps.result.TemplateSignatureSlot
import com.kgps.result.TemplateTextBlock
import com.kgps.result.TemplateTotalMode
import com.kgps.result.TemplateBlankFillStyle
import com.kgps.result.TemplateBorderStyle
import com.kgps.result.TemplateCellMerge
import com.kgps.result.TemplateExtraSection
import com.kgps.result.TemplateExtraSectionKind
import com.kgps.result.TemplateMakerLocalStore
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class AnalyzedTemplateResult(
    val template: SavedTemplate,
    val usedModel: String,
    val summaryNote: String
)

object TemplateMakerAiAnalyzer {

    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    private val HEX_SHORT_REGEX = Regex("^#[0-9A-Fa-f]{3}$")

    internal fun normalizeHexColor(raw: String): String {
        val clean = raw.trim()
        return when {
            HEX_COLOR_REGEX.matches(clean) -> clean.uppercase()
            HEX_SHORT_REGEX.matches(clean) -> buildString {
                append('#')
                clean.drop(1).forEach { append(it); append(it) }
            }.uppercase()
            else -> ""
        }
    }

    internal fun normalizeFieldKey(rawKey: String, validKeys: Set<String>): String {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty() || trimmed.equals("blank", ignoreCase = true)) return ""
        val remapped = if (trimmed.equals("sub:BGS", ignoreCase = true)) "sub:BGW" else trimmed
        return if (remapped in validKeys) remapped else ""
    }

    suspend fun decodeUriToBitmap(
        context: Context,
        uri: Uri,
        autoCropAndDeskew: Boolean = false
    ): Bitmap? = ExamRoutineNoticeExtractor.decodeTemplateUriToBitmap(context, uri, autoCropAndDeskew)

    suspend fun analyzeBitmap(
        repository: DirectGeminiAiRepository,
        bitmap: Bitmap,
        settings: Settings,
        defaultBnFont: String,
        defaultEnFont: String,
        extraNote: String = "",
        documentEnhance: Boolean = false,
        preferredModelId: String? = null
    ): AnalyzedTemplateResult {
        val prompt = buildPrompt(settings, extraNote)
        val (rawText, usedModel) = repository.requestTemplateVisionJson(
            bitmap = bitmap,
            prompt = prompt,
            maxOutputTokens = 8192,
            enhanceColor = documentEnhance,
            preferredModelId = preferredModelId
        )
        val template = parseTemplateJson(
            rawText = rawText,
            settings = settings,
            defaultBnFont = defaultBnFont,
            defaultEnFont = defaultEnFont
        )
        return AnalyzedTemplateResult(
            template = template,
            usedModel = usedModel,
            summaryNote = template.aiSummaryNote
        )
    }

    suspend fun refineTemplateWithPreview(
        repository: DirectGeminiAiRepository,
        originalBitmap: Bitmap,
        renderedPreviewBitmap: Bitmap,
        currentTemplate: SavedTemplate,
        settings: Settings,
        userHint: String = "",
        preferredModelId: String? = null
    ): AnalyzedTemplateResult {
        val currentJson = TemplateMakerLocalStore.templateToJson(currentTemplate).apply {
            remove("referenceImageFileName")
            remove("cellOverrides")
            remove("excludedRowKeys")
            remove("customRows")
            remove("fetchedFieldOverrides")
        }
        val prompt = buildRefinePrompt(settings, currentJson.toString(), userHint)
        val (rawText, usedModel) = repository.requestDualVisionJson(
            primaryBitmap = originalBitmap,
            secondaryBitmap = renderedPreviewBitmap,
            prompt = prompt,
            maxOutputTokens = 8192,
            preferredModelId = preferredModelId
        )
        val parsed = parseTemplateJson(
            rawText = rawText,
            settings = settings,
            defaultBnFont = currentTemplate.bnFontId,
            defaultEnFont = currentTemplate.enFontId
        )
        val mergedLogos = if (parsed.logoSlots.isNotEmpty() && currentTemplate.logoSlots.any { it.localFileName.isNotBlank() }) {
            val attached = currentTemplate.logoSlots.filter { it.localFileName.isNotBlank() }
            val result = parsed.logoSlots.toMutableList()
            attached.forEach { old ->
                val matchIdx = result.indexOfFirst { it.position == old.position && it.localFileName.isBlank() }
                if (matchIdx >= 0) {
                    result[matchIdx] = result[matchIdx].copy(
                        source = old.source,
                        localFileName = old.localFileName,
                        enabled = old.enabled
                    )
                } else {
                    result.add(old)
                }
            }
            result.take(6)
        } else {
            parsed.logoSlots.ifEmpty { currentTemplate.logoSlots }
        }
        val preserved = parsed.copy(
            id = currentTemplate.id,
            name = currentTemplate.name,
            updatedAtMs = System.currentTimeMillis(),
            bnFontId = currentTemplate.bnFontId,
            enFontId = currentTemplate.enFontId,
            selectedClassId = currentTemplate.selectedClassId,
            selectedTerm = currentTemplate.selectedTerm,
            selectedYearKey = currentTemplate.selectedYearKey,
            attendanceYear = currentTemplate.attendanceYear,
            attendanceMonth = currentTemplate.attendanceMonth,
            selectedStudentId = currentTemplate.selectedStudentId,
            selectedSurveyChildId = currentTemplate.selectedSurveyChildId,
            cellOverrides = currentTemplate.cellOverrides,
            excludedRowKeys = currentTemplate.excludedRowKeys,
            customRows = currentTemplate.customRows,
            disabledFetchGroups = currentTemplate.disabledFetchGroups,
            fetchedFieldOverrides = currentTemplate.fetchedFieldOverrides,
            referenceImageFileName = currentTemplate.referenceImageFileName,
            logoSlots = mergedLogos,
            useCustomLogoSlots = currentTemplate.useCustomLogoSlots || mergedLogos.isNotEmpty()
        )
        return AnalyzedTemplateResult(
            template = preserved,
            usedModel = usedModel,
            summaryNote = preserved.aiSummaryNote.ifBlank { "মূল ছবির সাথে মিলিয়ে লেআউট পরিমার্জন করা হয়েছে।" }
        )
    }

    private fun buildRefinePrompt(settings: Settings, currentJson: String, userHint: String): String {
        val hintBlock = userHint.trim().take(350).let {
            if (it.isNotEmpty()) "\nAdditional user correction note:\n$it\n" else ""
        }
        return buildString {
            appendLine("Compare Image 1 (original reference document) with Image 2 (current rendered PDF preview).")
            appendLine("Fix EVERY visual discrepancy: margins, spacing, font sizes, bold/italic/underline (including inline **bold**, __underline__, *italic* inside paragraphs), colors/accentHex/tableHeaderBgHex, border style (SOLID/DASHED/DOTTED/NONE), blank dotted lines on empty meta fields, column widthWeight ratios, multi-level headerGroups, body cell merges (tableBodyMerges), rowHeightPt / autoRowHeight, extraSections (second tables, checklists, photo box), watermark logo opacity/behindText, and signature alignment.")
            appendLine("Return ONLY ONE complete valid JSON object using the same schema as the template below (keep valid placeholders & fieldKeys intact).")
            if (hintBlock.isNotEmpty()) append(hintBlock)
            appendLine("\nCurrent template JSON:")
            appendLine(currentJson.take(9000))
            appendLine("\nWrite a brief Bengali `summaryNote` describing what visual adjustments were made.")
            append(buildPrompt(settings, "").substringAfter("IMPORTANT RULES:"))
        }
    }

    internal fun buildPrompt(settings: Settings, extraNote: String): String {
        val customFieldHint = if (settings.customFields.isNotEmpty()) {
            settings.customFields.joinToString(", ") { "custom:${it.key} (${it.label})" }
        } else {
            "none"
        }
        val extraSection = extraNote.trim().take(400).let {
            if (it.isNotEmpty()) "\nUser guidance / note:\n$it\n" else ""
        }
        return """
You are an expert document layout analyst for Bangladesh primary school forms, sheets, notices, and tables.
Inspect the provided form/format image and return ONLY ONE valid JSON object (no markdown fences, no commentary) describing its exact visual layout, formatting, spacing, header, footer, table rows/columns, grouped/merged headers, and signature areas so an Android vector PDF engine can redraw it cleanly and auto-fill it from the app's offline database.

IMPORTANT RULES:
1. Analyze ONLY the structure/format. NEVER hardcode another school's name, address, head teacher, or a sample student's personal info directly inside template text — always replace them with placeholders from rule 2. Record any detected literal values from the sample image inside `detectedSamples` (so the user can optionally toggle or swap them later).
2. Replace dynamic values ONLY with placeholders from this exact list (NEVER invent unlisted `{{...}}` placeholders — if a piece of info like EIIN or memo number isn't in this list, leave its value blank "" or dotted line):
   - School/Head/Date: {{school_name}}, {{school_address}}, {{head_name}}, {{head_title}}, {{today}}, {{year}}, {{exam_name}}, {{month_name}}, {{working_days}}
   - Class/Summary: {{class_name}}, {{class_short}}, {{class_teacher}}, {{class_teacher_mobile}}, {{total_students}}, {{total_boys}}, {{total_girls}}, {{total_appeared}}, {{total_passed}}, {{total_failed}}, {{overall_pass_rate}}
   - Single Student (for certificates/প্রত্যয়ন পত্র/ছাড়পত্র/প্রশংসাপত্র/letters): {{student_name}}, {{student_father}}, {{student_mother}}, {{student_guardian}}, {{student_roll}}, {{student_class}}, {{student_class_short}}, {{student_dob}}, {{student_gender}}, {{student_religion}}, {{student_mobile}}, {{student_village}}, {{student_post}}, {{student_union}}, {{student_upazila}}, {{student_district}}, {{student_address}}, {{student_email}}, {{student_admission_date}}, {{student_result}}, {{student_grade}}, {{student_total_marks}}, {{student_max_marks}}, {{student_pct}}, {{student_merit_rank}}, {{student_attendance_pct}}, {{student_present_days}}, {{student_working_days}}, {{student_remark}}
   - Single Survey Child: {{survey_name}}, {{survey_father}}, {{survey_mother}}, {{survey_dob}}, {{survey_birth_reg}}, {{survey_house_no}}, {{survey_gender}}, {{survey_religion}}, {{survey_village}}, {{survey_mobile}}, {{survey_address}}
   - Page: {{page_num}}, {{page_count}}
   Keep fixed official headings intact (e.g. "গণপ্রজাতন্ত্রী বাংলাদেশ সরকার", "প্রাথমিক শিক্ষা অধিদপ্তর", "প্রত্যয়ন পত্র", or the exact report title text).
3. For certificates, testimonials, letters, or notices with NO data table, set `showTable: false`, put body paragraphs in `introBlocks` (using `"align": "JUSTIFY"` when appropriate, plus `lineHeightMult` and `firstLineIndentPt`), and pick `dataSource: "STUDENTS"` (or `"CHILD_SURVEY"` / `"CUSTOM_BLANK"`). Otherwise choose the single best `dataSource`:
   - "STUDENTS": one row per student (roster, stipend, book distribution, student info, subject marks, merit list, attendance list).
   - "CLASS_SUMMARY": one row per class (class-wise student counts, boys/girls, religion, exam pass/fail summary).
   - "ATTENDANCE_CLASS": one row per class showing monthly attendance (working days, enrolled, avg present, rate %).
   - "CHILD_SURVEY": one row per surveyed child/household (house no, child name, parents, DOB, BRN, gender, village).
   - "CUSTOM_BLANK": any other fixed/static form or blank printable sheet not matching the 4 datasets above.
4. For each table column, pick `fieldKey` strictly from the valid keys for the chosen `dataSource` below. If a column has NO matching field in the app (e.g. "স্বাক্ষর", "মন্তব্য", "টাকার পরিমাণ", "বই সংখ্যা", "টিপসই", "NID", "রোল/অন্যান্য"), set `fieldKey` to "blank":
   - Common: "blank", "serial"
   - STUDENTS: "roll", "name", "class_short", "class_name", "father", "mother", "guardian", "dob", "gender", "religion", "mobile", "village", "post", "union", "upazila", "district", "full_address", "email", "admission_date", "special_needs", "total_marks", "max_marks", "percentage", "grade", "merit_rank", "result_status", "attendance_pct", "present_days", "working_days", "remark", subject marks "sub:BAN", "sub:ENG", "sub:MATH", "sub:SOC", "sub:SCI", "sub:BGW", "sub:REL", "sub:ART", "sub:PE", and user custom fields: $customFieldHint
   - CLASS_SUMMARY: "class_short", "class_name", "class_teacher", "total_students", "boys", "girls", "muslim", "hindu", "other_religion", "special_needs", "appeared", "absent", "passed", "failed", "pass_rate"
   - ATTENDANCE_CLASS: "class_short", "working_days", "enrolled_boys", "enrolled_girls", "enrolled_total", "avg_present_boys", "avg_present_girls", "avg_present_total", "rate_boys", "rate_girls", "rate_total"
   - CHILD_SURVEY: "house_no", "name", "father", "mother", "dob", "birth_reg_no", "gender", "religion", "village", "mobile", "special_needs"
5. Estimate relative column `widthWeight` carefully based on visual widths in the image (e.g. serial=0.5, name=1.9, mobile=1.1). Also capture tinted header/column backgrounds (`tableHeaderBgHex`, `headerBgHex`, `cellBgHex`) and border style (`tableBorderStyle`: "SOLID"|"DASHED"|"DOTTED"|"NONE").
6. If the table has a 2-level or 3-level merged parent header (e.g. "শিক্ষার্থী" spanning "ছাত্র", "ছাত্রী", "মোট"), list ALL leaf columns in `columns` and add `headerGroups` with 0-based `startCol`, `span` (>=2), and `level` (`0` = top-most row, `1` = sub-group row). For merged body cells, populate `tableBodyMerges` with `rowIdx`, `colIdx`, `rowSpan`, `colSpan`.
7. Estimate `orientation` ("PORTRAIT" or "LANDSCAPE") from page aspect ratio (many wide columns -> LANDSCAPE).
8. Estimate margins in inches (0.25 to 1.0), font sizes in pt (7 to 16), rowHeightPt (18 to 48), `autoRowHeight: true`, spacing in pt, border thickness, header shading, and zebra striping to visually match the image. For empty blank-entry meta lines (e.g. `স্মারক নং: ........`), set `blankFillStyle` to `"DOTTED_LINE"` or `"SOLID_LINE"` with `minBlankWidthPt`. Inside paragraph text (`introBlocks`/`closingBlocks`), preserve emphasized words using inline `**bold**`, `__underline__`, or `*italic*`.
9. Carefully detect EVERY logo, seal, monogram, crest, or emblem visible on the page and report them in the `logos` array (empty `[]` if none).
   - `kind`:
     * "GOVT_SEAL" ONLY if it is clearly the official round Bangladesh Government monogram (গণপ্রজাতন্ত্রী বাংলাদেশ সরকার — water lily/shapla, rice sheaves, 4 stars).
     * "DPE_LOGO" ONLY if it is clearly the official Directorate of Primary Education (প্রাথমিক শিক্ষা অধিদপ্তর / মানসম্মত প্রাথমিক শিক্ষা) logo.
     * "NEW_LOGO" for ANY other logo, school monogram, upazila/district emblem, NGO logo (UNICEF, etc.), event badge, or whenever unsure. NEVER substitute "GOVT_SEAL" or "DPE_LOGO" for an unfamiliar logo! For "NEW_LOGO", write a short Bengali `label`.
   - `position`: "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT", or "CUSTOM".
   - If a logo is a faint background watermark behind text, set `behindText: true` and `opacity` (e.g. `0.12`).
   - `verticalAlign`: for "TOP_LEFT" or "TOP_RIGHT", whether the logo aligns to "TOP", "CENTER", or "BOTTOM".
   - `box_2d`: EXACT tight bounding box `[ymin, xmin, ymax, xmax]` normalized to integers `0..1000` relative to the full page image.
   - Also estimate `widthPt` and `heightPt` (1 inch = 72 pt), and set `logoIsColored: true` if the logo(s) appear colored even when the rest of the document is black-and-white.
10. Detect if there is a horizontal rule/divider under the school header (`showPadDivider`, `padDividerStyle`: "DOUBLE"|"SINGLE"|"THICK", and `padDividerGapBelowPt`). If the form has a passport photo box, set `showPhotoBox: true` and `photoBoxLabel`.
11. Detect signature blocks left-to-right at the bottom (`signatureSlots`, 0 to 4). Set `useHeadSignatureImage: true` on the head teacher's signature slot if present. Include `subtitleLines` using placeholders like ["{{head_name}}", "{{head_title}}", "{{school_name}}", "{{school_address}}"] when printed under that signature.
12. If the document has printed static rows, populate `fixedRows` (for CUSTOM_BLANK or hybrid forms). If the document has ADDITIONAL sections below the main table (a second table, a checklist of attachments, extra notes, or a photo box), list them in `extraSections`.
13. Write `summaryNote` in concise, plain Bengali (1-2 sentences) summarizing the detected format and mentioning any columns left blank for manual entry (or if a new logo was found that the user can optionally attach).
$extraSection
Return JSON matching this exact schema:
{
  "name": "short Bengali template name",
  "pageSize": "A4" | "LEGAL",
  "orientation": "PORTRAIT" | "LANDSCAPE",
  "margins": { "top": 0.45, "bottom": 0.45, "left": 0.45, "right": 0.45 },
  "showPageBorder": false,
  "showPhotoBox": false,
  "photoBoxLabel": "ছবি",
  "logos": [
    {
      "kind": "GOVT_SEAL" | "DPE_LOGO" | "NEW_LOGO",
      "position": "TOP_LEFT" | "TOP_CENTER" | "TOP_RIGHT" | "BOTTOM_LEFT" | "BOTTOM_CENTER" | "BOTTOM_RIGHT" | "CUSTOM",
      "verticalAlign": "TOP" | "CENTER" | "BOTTOM",
      "box_2d": [45, 70, 120, 175],
      "widthPt": 48,
      "heightPt": 48,
      "opacity": 1.0,
      "behindText": false,
      "label": ""
    }
  ],
  "logoIsColored": false,
  "showHeader": true,
  "headerLines": [
    { "text": "{{school_name}}", "fontPt": 14, "bold": true, "italic": false, "align": "CENTER", "underline": false, "spaceBeforePt": 0, "spaceAfterPt": 2, "colorHex": "" }
  ],
  "showPadDivider": true,
  "padDividerStyle": "DOUBLE" | "SINGLE" | "THICK",
  "padDividerGapBelowPt": 12,
  "titleLines": [
    { "text": "Title here", "fontPt": 12, "bold": true, "italic": false, "align": "CENTER", "underline": false, "spaceBeforePt": 0, "spaceAfterPt": 5, "colorHex": "" }
  ],
  "metaRows": [
    {
      "spaceBeforePt": 0,
      "spaceAfterPt": 4,
      "fontPt": 9.5,
      "items": [
        { "label": "শ্রেণি:", "valueTemplate": "{{class_name}}", "align": "LEFT", "weight": 1.0, "boldLabel": true, "boldValue": false, "underlineValue": false, "blankFillStyle": "NONE" | "SOLID_LINE" | "DOTTED_LINE", "minBlankWidthPt": 56 }
      ]
    }
  ],
  "introBlocks": [
    { "text": "Use **bold**, __underline__, *italic* when needed.", "fontPt": 10.5, "bold": false, "italic": false, "underline": false, "align": "LEFT" | "CENTER" | "RIGHT" | "JUSTIFY", "lineHeightMult": 1.45, "firstLineIndentPt": 0, "spaceBeforePt": 0, "spaceAfterPt": 5, "colorHex": "" }
  ],
  "showTable": true,
  "dataSource": "STUDENTS" | "CLASS_SUMMARY" | "ATTENDANCE_CLASS" | "CHILD_SURVEY" | "CUSTOM_BLANK",
  "headerGroups": [
    { "label": "Group", "startCol": 2, "span": 2, "level": 0 }
  ],
  "columns": [
    {
      "header": "ক্রমিক নং",
      "widthWeight": 0.6,
      "fieldKey": "serial",
      "align": "CENTER",
      "bold": false,
      "totalMode": "NONE" | "LABEL" | "SUM" | "AVG" | "COUNT" | "PASS_RATE" | "CUSTOM",
      "totalCustomText": "",
      "headerBgHex": "",
      "cellBgHex": ""
    }
  ],
  "minBlankRows": 10,
  "fixedRows": [],
  "tableBodyMerges": [
    { "rowIdx": 0, "colIdx": 0, "rowSpan": 1, "colSpan": 2 }
  ],
  "extraSections": [
    {
      "kind": "TEXT" | "TABLE" | "CHECKLIST" | "PHOTO_BOX",
      "title": "",
      "bodyText": "",
      "items": [],
      "columns": [],
      "rows": [],
      "spaceBeforePt": 8,
      "borderStyle": "SOLID" | "DASHED" | "DOTTED" | "NONE"
    }
  ],
  "showTotalRow": false,
  "totalLabelSpan": 1,
  "totalLabel": "মোট",
  "tableFontPt": 9.5,
  "headerFontPt": 9.5,
  "rowHeightPt": 26,
  "headerHeightPt": 30,
  "autoRowHeight": true,
  "headerShading": true,
  "tableHeaderBgHex": "",
  "zebraStriping": false,
  "tableBorderStyle": "SOLID" | "DASHED" | "DOTTED" | "NONE",
  "borderWidthPt": 0.65,
  "tableTopGapPt": 8,
  "closingBlocks": [],
  "showSignatures": true,
  "signatureTopGapPt": 52,
  "signatureSlots": [
    {
      "title": "প্রধান শিক্ষকের স্বাক্ষর",
      "subtitleLines": ["{{head_name}}", "{{school_name}}"],
      "showLine": true,
      "useHeadSignatureImage": true,
      "showDate": false,
      "align": "RIGHT"
    }
  ],
  "showFooter": false,
  "footerLeft": "",
  "footerCenter": "",
  "footerRight": "",
  "showPageNumbers": true,
  "numeralMode": "BENGALI" | "ENGLISH",
  "isColored": false,
  "accentHex": "",
  "detectedSamples": { "school_name": "", "student_name": "" },
  "summaryNote": "সংক্ষিপ্ত বাংলা সারাংশ"
}
        """.trimIndent()
    }

    fun parseTemplateJson(
        rawText: String,
        settings: Settings,
        defaultBnFont: String = "",
        defaultEnFont: String = ""
    ): SavedTemplate {
        val cleaned = extractBalancedJsonObject(rawText).ifBlank { rawText.trim() }
        val o = runCatching { JSONObject(cleaned) }.getOrNull()
            ?: throw IllegalStateException("AI ফরমেটটি সঠিকভাবে পড়া যায়নি। আরেকটি পরিষ্কার ছবি দিয়ে চেষ্টা করুন।")

        val dataSource = TemplateDataSource.fromName(o.optString("dataSource"))
        val validKeys = TemplateFieldCatalog.validKeysFor(dataSource, settings)

        val pageSize = TemplatePageSize.fromName(o.optString("pageSize"))
        val orientation = TemplateOrientation.fromName(o.optString("orientation"))
        val pageWidthPt = if (orientation == TemplateOrientation.PORTRAIT) pageSize.widthPt.toFloat() else pageSize.heightPt.toFloat()
        val pageHeightPt = if (orientation == TemplateOrientation.PORTRAIT) pageSize.heightPt.toFloat() else pageSize.widthPt.toFloat()

        val margins = o.optJSONObject("margins")
        val mTop = (margins?.optDouble("top", 0.45) ?: o.optDouble("marginTopIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)
        val mBot = (margins?.optDouble("bottom", 0.45) ?: o.optDouble("marginBottomIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)
        val mLeft = (margins?.optDouble("left", 0.45) ?: o.optDouble("marginLeftIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)
        val mRight = (margins?.optDouble("right", 0.45) ?: o.optDouble("marginRightIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)

        val fallbackLogoSizePt = o.optDouble("logoSizePt", 48.0).toFloat().coerceIn(28f, 88f)
        val parsedLogos = parseDetectedLogos(
            o = o,
            pageWidthPt = pageWidthPt,
            pageHeightPt = pageHeightPt,
            marginLeftPt = mLeft * 72f,
            marginRightPt = mRight * 72f,
            fallbackSizePt = fallbackLogoSizePt
        )
        val hasRenderableTopLogo = parsedLogos.any { it.position.isHeaderPosition && it.hasRenderableSource }

        val headerLines = parseHeaderLines(o.optJSONArray("headerLines"), maxCount = 8)
            .filter { it.text.isNotBlank() }
        val titleLines = parseHeaderLines(o.optJSONArray("titleLines"), maxCount = 5)
            .filter { it.text.isNotBlank() }
        val metaRows = parseMetaRows(o.optJSONArray("metaRows"))
        val introBlocks = parseTextBlocks(o.optJSONArray("introBlocks"))
        val closingBlocks = parseTextBlocks(o.optJSONArray("closingBlocks"))

        val parsedColumns = buildList {
            val arr = o.optJSONArray("columns") ?: return@buildList
            val limit = arr.length().coerceAtMost(24)
            for (i in 0 until limit) {
                val co = arr.optJSONObject(i) ?: continue
                val rawKey = co.optString("fieldKey").trim()
                val safeKey = normalizeFieldKey(rawKey, validKeys)
                add(
                    TemplateColumnDef(
                        id = "c_${i + 1}",
                        header = co.optString("header").trim().take(80).ifBlank { "কলাম ${i + 1}" },
                        widthWeight = co.optDouble("widthWeight", 1.0).toFloat().coerceIn(0.35f, 6.0f),
                        fieldKey = safeKey,
                        align = TemplateAlign.fromName(co.optString("align", if (safeKey == "name") "LEFT" else "CENTER")),
                        bold = co.optBoolean("bold", false),
                        totalMode = TemplateTotalMode.fromName(co.optString("totalMode", "NONE")),
                        totalCustomText = co.optString("totalCustomText").trim().take(40),
                        headerBgHex = normalizeHexColor(co.optString("headerBgHex")),
                        cellBgHex = normalizeHexColor(co.optString("cellBgHex"))
                    )
                )
            }
        }
        val showTable = o.optBoolean("showTable", true)
        val finalColumns = if (showTable && parsedColumns.isEmpty()) {
            listOf(
                TemplateColumnDef("c_1", "ক্রমিক", 0.6f, "serial"),
                TemplateColumnDef("c_2", "বিবরণ", 2.0f, "", TemplateAlign.LEFT),
                TemplateColumnDef("c_3", "মন্তব্য", 1.2f, "")
            )
        } else {
            parsedColumns
        }

        val rawGroups = buildList {
            val arr = o.optJSONArray("headerGroups") ?: return@buildList
            for (i in 0 until arr.length().coerceAtMost(18)) {
                val go = arr.optJSONObject(i) ?: continue
                add(
                    TemplateColumnGroup(
                        label = go.optString("label").trim().take(60),
                        startCol = go.optInt("startCol", -1),
                        span = go.optInt("span", 0),
                        level = go.optInt("level", 0).coerceIn(0, 2)
                    )
                )
            }
        }
        val safeGroups = TemplateMakerPlanner.sanitizeHeaderGroups(rawGroups, finalColumns.size)

        val fixedRows = buildList {
            val arr = o.optJSONArray("fixedRows") ?: return@buildList
            for (i in 0 until arr.length().coerceAtMost(40)) {
                val ra = arr.optJSONArray(i) ?: continue
                val row = buildList {
                    for (j in 0 until finalColumns.size) {
                        add(ra.optString(j, "").trim().take(120))
                    }
                }
                if (row.any { it.isNotEmpty() }) add(row)
            }
        }

        val bodyMerges = buildList {
            val arr = o.optJSONArray("tableBodyMerges") ?: return@buildList
            for (i in 0 until arr.length().coerceAtMost(40)) {
                val mo = arr.optJSONObject(i) ?: continue
                add(
                    TemplateCellMerge(
                        rowIdx = mo.optInt("rowIdx", 0).coerceAtLeast(0),
                        colIdx = mo.optInt("colIdx", 0).coerceAtLeast(0),
                        rowSpan = mo.optInt("rowSpan", 1).coerceIn(1, 20),
                        colSpan = mo.optInt("colSpan", 1).coerceIn(1, 20)
                    )
                )
            }
        }

        val extraSections = buildList {
            val arr = o.optJSONArray("extraSections") ?: return@buildList
            for (i in 0 until arr.length().coerceAtMost(8)) {
                val so = arr.optJSONObject(i) ?: continue
                val items = buildList {
                    val ia = so.optJSONArray("items") ?: return@buildList
                    for (j in 0 until ia.length().coerceAtMost(20)) {
                        val txt = ia.optString(j).trim().take(140)
                        if (txt.isNotEmpty()) add(txt)
                    }
                }
                val cols = buildList {
                    val ca = so.optJSONArray("columns") ?: return@buildList
                    for (j in 0 until ca.length().coerceAtMost(12)) {
                        val co = ca.optJSONObject(j) ?: continue
                        add(
                            TemplateColumnDef(
                                id = "sc_${i}_${j + 1}",
                                header = co.optString("header").trim().take(60),
                                widthWeight = co.optDouble("widthWeight", 1.0).toFloat().coerceIn(0.35f, 6f),
                                align = TemplateAlign.fromName(co.optString("align", "CENTER")),
                                bold = co.optBoolean("bold", false)
                            )
                        )
                    }
                }
                val rows = buildList {
                    val ra = so.optJSONArray("rows") ?: return@buildList
                    for (j in 0 until ra.length().coerceAtMost(25)) {
                        val rArr = ra.optJSONArray(j) ?: continue
                        add(buildList {
                            for (k in 0 until rArr.length().coerceAtMost(12)) add(rArr.optString(k).trim().take(120))
                        })
                    }
                }
                add(
                    TemplateExtraSection(
                        id = "sec_${i + 1}",
                        kind = TemplateExtraSectionKind.fromName(so.optString("kind")),
                        title = so.optString("title").trim().take(120),
                        bodyText = so.optString("bodyText").trim().take(1200),
                        columns = cols,
                        rows = rows,
                        items = items,
                        spaceBeforePt = so.optDouble("spaceBeforePt", 8.0).toFloat().coerceIn(0f, 48f),
                        borderStyle = TemplateBorderStyle.fromName(so.optString("borderStyle"))
                    )
                )
            }
        }

        val sigSlots = buildList {
            val arr = o.optJSONArray("signatureSlots") ?: return@buildList
            for (i in 0 until arr.length().coerceAtMost(6)) {
                val so = arr.optJSONObject(i) ?: continue
                val title = so.optString("title").trim().take(60)
                val subs = buildList {
                    val sa = so.optJSONArray("subtitleLines") ?: return@buildList
                    for (j in 0 until sa.length().coerceAtMost(5)) {
                        val line = sa.optString(j).trim().take(80)
                        if (line.isNotEmpty()) add(line)
                    }
                }
                if (title.isNotEmpty() || subs.isNotEmpty()) {
                    add(
                        TemplateSignatureSlot(
                            title = title,
                            subtitleLines = subs,
                            showLine = so.optBoolean("showLine", true),
                            useHeadSignatureImage = so.optBoolean("useHeadSignatureImage", false),
                            showDate = so.optBoolean("showDate", false),
                            dateText = so.optString("dateText").trim().take(30),
                            align = TemplateAlign.fromName(so.optString("align", "CENTER"))
                        )
                    )
                }
            }
        }

        val safeHex = normalizeHexColor(o.optString("accentHex"))
        val safeTableHeaderBg = normalizeHexColor(o.optString("tableHeaderBgHex"))
        val isColored = o.optBoolean("isColored", safeHex.isNotEmpty() || safeTableHeaderBg.isNotEmpty())
        val padStyle = ResultSummaryPadLineStyle.entries
            .firstOrNull { it.name.equals(o.optString("padDividerStyle"), ignoreCase = true) }
            ?: ResultSummaryPadLineStyle.DOUBLE
        val numeralMode = TabulationNumeralMode.entries
            .firstOrNull { it.name.equals(o.optString("numeralMode"), ignoreCase = true) }
            ?: TabulationNumeralMode.BENGALI

        val isEqualMargin = kotlin.math.abs(mTop - mBot) < 0.02f &&
            kotlin.math.abs(mLeft - mRight) < 0.02f &&
            kotlin.math.abs(mTop - mLeft) < 0.02f

        val detectedSamples = linkedMapOf<String, String>()
        o.optJSONObject("detectedSamples")?.let { ds ->
            val keys = ds.keys()
            while (keys.hasNext()) {
                val rawK = keys.next()
                val v = ds.optString(rawK, "").trim().take(180)
                if (v.length >= 2 && !v.contains("{{")) {
                    detectedSamples[TemplateMakerDataBindings.canonicalTokenKey(rawK)] = v
                }
            }
        }

        val logoIsColored = o.optBoolean("logoIsColored", isColored)
        val pendingLogoCount = parsedLogos.count { it.isPendingNew }
        val pendingLogoNote = if (pendingLogoCount > 0) {
            " নতুন ${pendingLogoCount}টি লোগো ফাঁকা রাখা হয়েছে — চাইলে সংযুক্ত করুন।"
        } else ""
        val nonSerial = finalColumns.filterNot { it.fieldKey == "serial" }
        val mappedCnt = nonSerial.count { TemplateFieldCatalog.isKnownAutoMappedKey(it.fieldKey) }
        val defaultSummary = if (showTable) {
            "${dataSource.shortBn} ফরমেট চেনা হয়েছে (${finalColumns.size}টি কলাম, ${mappedCnt}টি স্বয়ংক্রিয়)।$pendingLogoNote"
        } else {
            "নথি/প্রত্যয়ন পত্র ফরমেট চেনা হয়েছে। তথ্য ট্যাব থেকে শিক্ষার্থী বা তথ্য বাছাই করুন।$pendingLogoNote"
        }

        val firstLeftLogo = parsedLogos.firstOrNull { it.position == TemplateLogoPosition.TOP_LEFT && it.hasRenderableSource }
        val firstRightLogo = parsedLogos.firstOrNull { it.position == TemplateLogoPosition.TOP_RIGHT && it.hasRenderableSource }
        val effectiveLegacySize = listOfNotNull(firstLeftLogo, firstRightLogo)
            .map { max(it.safeWidthPt, it.safeHeightPt) }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toFloat()
            ?.coerceIn(28f, 88f)
            ?: fallbackLogoSizePt

        return SavedTemplate(
            id = UUID.randomUUID().toString(),
            name = o.optString("name").trim().take(60).ifBlank { "AI স্ক্যান টেমপ্লেট" },
            updatedAtMs = System.currentTimeMillis(),
            pageSize = pageSize,
            orientation = orientation,
            linkMargins = isEqualMargin,
            marginTopIn = mTop,
            marginBottomIn = mBot,
            marginLeftIn = mLeft,
            marginRightIn = mRight,
            showPageBorder = o.optBoolean("showPageBorder", false),
            showLeftLogo = firstLeftLogo != null,
            leftLogoAsset = firstLeftLogo?.source?.toHeaderAssetOrNull() ?: ResultSummaryHeaderAsset.GOVT_SEAL,
            showRightLogo = firstRightLogo != null,
            rightLogoAsset = firstRightLogo?.source?.toHeaderAssetOrNull() ?: ResultSummaryHeaderAsset.DPE_LOGO,
            logoColorMode = if (logoIsColored) ResultSummaryLogoColorMode.COLOR else ResultSummaryLogoColorMode.BW,
            logoSizePt = effectiveLegacySize,
            showHeader = o.optBoolean("showHeader", headerLines.isNotEmpty() || hasRenderableTopLogo),
            headerLines = headerLines,
            showPadDivider = o.optBoolean("showPadDivider", false),
            padDividerStyle = padStyle,
            padDividerGapBelowPt = o.optDouble("padDividerGapBelowPt", 12.0).toFloat().coerceIn(4f, 80f),
            titleLines = titleLines,
            metaRows = metaRows,
            introBlocks = introBlocks,
            showTable = showTable,
            dataSource = dataSource,
            headerGroups = safeGroups,
            columns = finalColumns,
            minBlankRows = o.optInt("minBlankRows", 10).coerceIn(1, 60),
            fixedRows = fixedRows,
            showTotalRow = o.optBoolean("showTotalRow", false),
            totalLabelSpan = o.optInt("totalLabelSpan", 1).coerceIn(1, finalColumns.size.coerceAtLeast(1)),
            totalLabel = o.optString("totalLabel", "মোট").trim().take(30).ifBlank { "মোট" },
            tableFontPt = o.optDouble("tableFontPt", 9.5).toFloat().coerceIn(6.5f, 14f),
            headerFontPt = o.optDouble("headerFontPt", 9.5).toFloat().coerceIn(6.5f, 14f),
            rowHeightPt = o.optDouble("rowHeightPt", 25.0).toFloat().coerceIn(16f, 64f),
            headerHeightPt = o.optDouble("headerHeightPt", if (safeGroups.isNotEmpty()) 38.0 else 28.0).toFloat().coerceIn(18f, 72f),
            headerShading = o.optBoolean("headerShading", true),
            zebraStriping = o.optBoolean("zebraStriping", false),
            borderWidthPt = o.optDouble("borderWidthPt", 0.65).toFloat().coerceIn(0.35f, 1.8f),
            tableTopGapPt = o.optDouble("tableTopGapPt", 8.0).toFloat().coerceIn(2f, 48f),
            closingBlocks = closingBlocks,
            showSignatures = o.optBoolean("showSignatures", sigSlots.isNotEmpty()),
            signatureTopGapPt = o.optDouble("signatureTopGapPt", 48.0).toFloat().coerceIn(18f, 160f),
            signatureSlots = sigSlots,
            showFooter = o.optBoolean("showFooter", false),
            footerLeft = o.optString("footerLeft").trim().take(100),
            footerCenter = o.optString("footerCenter").trim().take(100),
            footerRight = o.optString("footerRight").trim().take(100),
            showPageNumbers = o.optBoolean("showPageNumbers", true),
            numeralMode = numeralMode,
            colorMode = if (isColored) ResultSummaryColorMode.COLOR else ResultSummaryColorMode.BW,
            accentHex = safeHex,
            bnFontId = defaultBnFont,
            enFontId = defaultEnFont,
            aiSummaryNote = o.optString("summaryNote").trim().take(260).ifBlank { defaultSummary },
            detectedSamples = detectedSamples,
            useCustomLogoSlots = true,
            logoSlots = parsedLogos,
            autoRowHeight = o.optBoolean("autoRowHeight", true),
            tableBorderStyle = TemplateBorderStyle.fromName(o.optString("tableBorderStyle")),
            tableHeaderBgHex = safeTableHeaderBg,
            tableBodyMerges = bodyMerges,
            extraSections = extraSections,
            showPhotoBox = o.optBoolean("showPhotoBox", false),
            photoBoxLabel = o.optString("photoBoxLabel", "ছবি").trim().take(30).ifBlank { "ছবি" },
            allowMultiPageText = true
        )
    }

    private fun parseLogoKindOrNull(raw: String): TemplateLogoSource? = when (raw.trim().uppercase()) {
        "", "NONE", "NULL", "EMPTY" -> null
        "GOVT_SEAL", "GOVT", "BD_GOVT", "GOVERNMENT_SEAL", "GOVT_MONOGRAM" -> TemplateLogoSource.GOVT_SEAL
        "DPE_LOGO", "DPE", "PRIMARY_EDUCATION" -> TemplateLogoSource.DPE_LOGO
        "HUB_WATERMARK" -> TemplateLogoSource.HUB_WATERMARK
        else -> TemplateLogoSource.UNATTACHED_NEW
    }

    private fun parseDetectedLogos(
        o: JSONObject,
        pageWidthPt: Float,
        pageHeightPt: Float,
        marginLeftPt: Float,
        marginRightPt: Float,
        fallbackSizePt: Float
    ): List<TemplateLogoSlot> {
        val logosArr = o.optJSONArray("logos")
        if (logosArr != null) {
            return buildList {
                for (i in 0 until logosArr.length().coerceAtMost(6)) {
                    val lo = logosArr.optJSONObject(i) ?: continue
                    val source = parseLogoKindOrNull(lo.optString("kind", lo.optString("type", ""))) ?: continue
                    val declaredPos = TemplateLogoPosition.fromNameOrNull(lo.optString("position"))
                    val vAlign = TemplateLogoVAlign.fromName(lo.optString("verticalAlign"))
                    val label = lo.optString("label").trim().take(60)
                    val estW = lo.optDouble("widthPt", lo.optDouble("sizePt", fallbackSizePt.toDouble()))
                        .toFloat().coerceIn(18f, 220f)
                    val estH = lo.optDouble("heightPt", lo.optDouble("sizePt", fallbackSizePt.toDouble()))
                        .toFloat().coerceIn(18f, 160f)

                    val box = parseNormalizedBox2d(lo.optJSONArray("box_2d") ?: lo.optJSONArray("box"))
                    var widthPt = estW
                    var heightPt = estH
                    var lockAspect = abs(estW - estH) / max(estW, estH) <= 0.15f
                    var position = declaredPos ?: TemplateLogoPosition.TOP_LEFT
                    var offsetXPt = 0f
                    var freeXFrac = 0.08f
                    var freeYFrac = 0.06f

                    if (box != null) {
                        val (yMin, xMin, yMax, xMax) = box
                        val boxW = (xMax - xMin) * pageWidthPt
                        val boxH = (yMax - yMin) * pageHeightPt
                        val centerX = (xMin + xMax) / 2f
                        val centerY = (yMin + yMax) / 2f

                        if (boxW in 14f..240f && boxH in 14f..180f) {
                            val ratioDiff = abs(boxW - boxH) / max(boxW, boxH)
                            val isSquareKnown = (source == TemplateLogoSource.GOVT_SEAL || source == TemplateLogoSource.DPE_LOGO) &&
                                ratioDiff <= 0.25f
                            if (isSquareKnown) {
                                val side = ((boxW + boxH) / 2f).roundToInt().toFloat().coerceIn(20f, 140f)
                                widthPt = side
                                heightPt = side
                                lockAspect = true
                            } else {
                                widthPt = boxW.roundToInt().toFloat().coerceIn(18f, 220f)
                                heightPt = boxH.roundToInt().toFloat().coerceIn(18f, 160f)
                                lockAspect = ratioDiff <= 0.15f
                            }
                        }

                        position = when {
                            declaredPos == null -> inferLogoPosition(centerX, centerY)
                            declaredPos == TemplateLogoPosition.TOP_LEFT && centerX > 0.62f -> TemplateLogoPosition.TOP_RIGHT
                            declaredPos == TemplateLogoPosition.TOP_RIGHT && centerX < 0.38f -> TemplateLogoPosition.TOP_LEFT
                            declaredPos == TemplateLogoPosition.TOP_CENTER && centerY >= 0.32f -> TemplateLogoPosition.CUSTOM
                            else -> declaredPos
                        }

                        freeXFrac = xMin.coerceIn(0f, 0.94f)
                        freeYFrac = yMin.coerceIn(0f, 0.94f)

                        offsetXPt = when (position) {
                            TemplateLogoPosition.TOP_LEFT, TemplateLogoPosition.BOTTOM_LEFT -> {
                                val inward = xMin * pageWidthPt - marginLeftPt
                                if (inward in 6f..140f) inward.roundToInt().toFloat() else 0f
                            }
                            TemplateLogoPosition.TOP_RIGHT, TemplateLogoPosition.BOTTOM_RIGHT -> {
                                val inward = (pageWidthPt - marginRightPt) - xMax * pageWidthPt
                                if (inward in 6f..140f) inward.roundToInt().toFloat() else 0f
                            }
                            else -> 0f
                        }
                    }

                    add(
                        TemplateLogoSlot(
                            id = "lg_${i + 1}",
                            enabled = source != TemplateLogoSource.UNATTACHED_NEW,
                            source = source,
                            position = position,
                            widthPt = widthPt,
                            heightPt = heightPt,
                            lockAspect = lockAspect,
                            verticalAlign = vAlign,
                            offsetXPt = offsetXPt,
                            offsetYPt = 0f,
                            freeXFrac = freeXFrac,
                            freeYFrac = freeYFrac,
                            localFileName = "",
                            detectedLabel = if (source == TemplateLogoSource.UNATTACHED_NEW) label else "",
                            opacity = lo.optDouble("opacity", 1.0).toFloat().coerceIn(0.05f, 1f),
                            behindText = lo.optBoolean("behindText", false)
                        )
                    )
                }
            }
        }

        // Legacy fallback when older model/JSON returns leftLogo / rightLogo / logoSizePt
        return buildList {
            parseLogoKindOrNull(o.optString("leftLogo", "NONE"))?.let { src ->
                add(
                    TemplateLogoSlot(
                        id = "lg_left",
                        enabled = src != TemplateLogoSource.UNATTACHED_NEW,
                        source = src,
                        position = TemplateLogoPosition.TOP_LEFT,
                        widthPt = fallbackSizePt,
                        heightPt = fallbackSizePt,
                        freeXFrac = (marginLeftPt / pageWidthPt).coerceIn(0f, 0.9f),
                        freeYFrac = 0.05f
                    )
                )
            }
            parseLogoKindOrNull(o.optString("rightLogo", "NONE"))?.let { src ->
                add(
                    TemplateLogoSlot(
                        id = "lg_right",
                        enabled = src != TemplateLogoSource.UNATTACHED_NEW,
                        source = src,
                        position = TemplateLogoPosition.TOP_RIGHT,
                        widthPt = fallbackSizePt,
                        heightPt = fallbackSizePt,
                        freeXFrac = ((pageWidthPt - marginRightPt - fallbackSizePt) / pageWidthPt).coerceIn(0f, 0.9f),
                        freeYFrac = 0.05f
                    )
                )
            }
        }
    }

    private data class NormBox2d(val yMin: Float, val xMin: Float, val yMax: Float, val xMax: Float)

    private fun parseNormalizedBox2d(arr: JSONArray?): NormBox2d? {
        if (arr == null || arr.length() != 4) return null
        var y0 = arr.optDouble(0, Double.NaN)
        var x0 = arr.optDouble(1, Double.NaN)
        var y1 = arr.optDouble(2, Double.NaN)
        var x1 = arr.optDouble(3, Double.NaN)
        if (y0.isNaN() || x0.isNaN() || y1.isNaN() || x1.isNaN()) return null
        val maxVal = maxOf(y0, x0, y1, x1)
        if (maxVal in 0.01..1.0) {
            y0 *= 1000.0; x0 *= 1000.0; y1 *= 1000.0; x1 *= 1000.0
        }
        val ny0 = (minOf(y0, y1) / 1000.0).toFloat().coerceIn(0f, 1f)
        val ny1 = (maxOf(y0, y1) / 1000.0).toFloat().coerceIn(0f, 1f)
        val nx0 = (minOf(x0, x1) / 1000.0).toFloat().coerceIn(0f, 1f)
        val nx1 = (maxOf(x0, x1) / 1000.0).toFloat().coerceIn(0f, 1f)
        val w = nx1 - nx0
        val h = ny1 - ny0
        if (w < 0.01f || h < 0.01f || w > 0.65f || h > 0.55f) return null
        return NormBox2d(ny0, nx0, ny1, nx1)
    }

    private fun inferLogoPosition(centerX: Float, centerY: Float): TemplateLogoPosition = when {
        centerY < 0.28f && centerX < 0.36f -> TemplateLogoPosition.TOP_LEFT
        centerY < 0.28f && centerX > 0.64f -> TemplateLogoPosition.TOP_RIGHT
        centerY < 0.28f -> TemplateLogoPosition.TOP_CENTER
        centerY > 0.74f && centerX < 0.36f -> TemplateLogoPosition.BOTTOM_LEFT
        centerY > 0.74f && centerX > 0.64f -> TemplateLogoPosition.BOTTOM_RIGHT
        centerY > 0.74f -> TemplateLogoPosition.BOTTOM_CENTER
        else -> TemplateLogoPosition.CUSTOM
    }

    private fun parseHeaderLines(arr: JSONArray?, maxCount: Int): List<TemplateHeaderLine> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(maxCount)) {
                val lo = arr.optJSONObject(i) ?: continue
                val rawHex = lo.optString("colorHex").trim()
                add(
                    TemplateHeaderLine(
                        text = lo.optString("text").trim().take(220),
                        fontPt = lo.optDouble("fontPt", 11.0).toFloat().coerceIn(7f, 22f),
                        bold = lo.optBoolean("bold", false),
                        align = TemplateAlign.fromName(lo.optString("align", "CENTER")),
                        underline = lo.optBoolean("underline", false),
                        spaceAfterPt = lo.optDouble("spaceAfterPt", 2.0).toFloat().coerceIn(0f, 36f),
                        italic = lo.optBoolean("italic", false),
                        lineHeightMult = lo.optDouble("lineHeightMult", 1.20).toFloat().coerceIn(1.0f, 2.2f),
                        spaceBeforePt = lo.optDouble("spaceBeforePt", 0.0).toFloat().coerceIn(0f, 36f),
                        colorHex = normalizeHexColor(rawHex)
                    )
                )
            }
        }
    }

    private fun parseMetaRows(arr: JSONArray?): List<TemplateMetaRow> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(8)) {
                val ro = arr.optJSONObject(i) ?: continue
                val itemsArr = ro.optJSONArray("items") ?: continue
                val items = buildList {
                    for (j in 0 until itemsArr.length().coerceAtMost(5)) {
                        val io = itemsArr.optJSONObject(j) ?: continue
                        val label = io.optString("label").trim().take(60)
                        val value = io.optString("valueTemplate").trim().take(160)
                        val blankStyle = TemplateBlankFillStyle.fromName(io.optString("blankFillStyle"))
                        if (label.isNotEmpty() || value.isNotEmpty() || blankStyle != TemplateBlankFillStyle.NONE) {
                            add(
                                TemplateMetaItem(
                                    label = label,
                                    valueTemplate = value,
                                    align = TemplateAlign.fromName(io.optString("align", "LEFT")),
                                    weight = io.optDouble("weight", 1.0).toFloat().coerceIn(0.4f, 4f),
                                    boldLabel = io.optBoolean("boldLabel", true),
                                    boldValue = io.optBoolean("boldValue", false),
                                    underlineValue = io.optBoolean("underlineValue", false),
                                    fontPt = io.optDouble("fontPt", 0.0).toFloat().coerceIn(0f, 18f),
                                    blankFillStyle = blankStyle,
                                    minBlankWidthPt = io.optDouble("minBlankWidthPt", 56.0).toFloat().coerceIn(16f, 220f)
                                )
                            )
                        }
                    }
                }
                if (items.isNotEmpty()) {
                    add(
                        TemplateMetaRow(
                            items = items,
                            spaceAfterPt = ro.optDouble("spaceAfterPt", 4.0).toFloat().coerceIn(0f, 36f),
                            spaceBeforePt = ro.optDouble("spaceBeforePt", 0.0).toFloat().coerceIn(0f, 36f),
                            fontPt = ro.optDouble("fontPt", 9.5).toFloat().coerceIn(6.5f, 18f)
                        )
                    )
                }
            }
        }
    }

    private fun parseTextBlocks(arr: JSONArray?): List<TemplateTextBlock> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length().coerceAtMost(10)) {
                val bo = arr.optJSONObject(i) ?: continue
                val text = bo.optString("text").trim().take(2000)
                if (text.isNotEmpty()) {
                    val rawHex = bo.optString("colorHex").trim()
                    add(
                        TemplateTextBlock(
                            text = text,
                            fontPt = bo.optDouble("fontPt", 10.5).toFloat().coerceIn(7f, 24f),
                            bold = bo.optBoolean("bold", false),
                            align = TemplateAlign.fromName(bo.optString("align", "LEFT")),
                            spaceAfterPt = bo.optDouble("spaceAfterPt", 5.0).toFloat().coerceIn(0f, 36f),
                            italic = bo.optBoolean("italic", false),
                            underline = bo.optBoolean("underline", false),
                            lineHeightMult = bo.optDouble("lineHeightMult", 1.40).toFloat().coerceIn(1.0f, 2.4f),
                            spaceBeforePt = bo.optDouble("spaceBeforePt", 0.0).toFloat().coerceIn(0f, 36f),
                            firstLineIndentPt = bo.optDouble("firstLineIndentPt", 0.0).toFloat().coerceIn(0f, 80f),
                            leftIndentPt = bo.optDouble("leftIndentPt", 0.0).toFloat().coerceIn(0f, 100f),
                            rightIndentPt = bo.optDouble("rightIndentPt", 0.0).toFloat().coerceIn(0f, 100f),
                            colorHex = normalizeHexColor(rawHex)
                        )
                    )
                }
            }
        }
    }
}

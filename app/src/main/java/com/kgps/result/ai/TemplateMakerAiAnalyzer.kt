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
import com.kgps.result.TemplateMakerDataBindings
import com.kgps.result.TemplateMakerPlanner
import com.kgps.result.TemplateMetaItem
import com.kgps.result.TemplateMetaRow
import com.kgps.result.TemplateOrientation
import com.kgps.result.TemplatePageSize
import com.kgps.result.TemplateSignatureSlot
import com.kgps.result.TemplateTextBlock
import com.kgps.result.TemplateTotalMode
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class AnalyzedTemplateResult(
    val template: SavedTemplate,
    val usedModel: String,
    val summaryNote: String
)

object TemplateMakerAiAnalyzer {

    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    suspend fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? =
        ExamRoutineNoticeExtractor.decodeNoticeUriToBitmap(context, uri)

    suspend fun analyzeBitmap(
        repository: DirectGeminiAiRepository,
        bitmap: Bitmap,
        settings: Settings,
        defaultBnFont: String,
        defaultEnFont: String,
        extraNote: String = "",
        documentEnhance: Boolean = true,
        preferredModelId: String? = null
    ): AnalyzedTemplateResult {
        val prompt = buildPrompt(settings, extraNote)
        val (rawText, usedModel) = repository.requestVisionJson(
            bitmap = bitmap,
            prompt = prompt,
            maxOutputTokens = 6144,
            documentEnhance = documentEnhance,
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
   - STUDENTS: "roll", "name", "class_short", "class_name", "father", "mother", "guardian", "dob", "gender", "religion", "mobile", "village", "post", "union", "upazila", "district", "full_address", "email", "admission_date", "special_needs", "total_marks", "max_marks", "percentage", "grade", "merit_rank", "result_status", "attendance_pct", "present_days", "working_days", "remark", subject marks "sub:BAN", "sub:ENG", "sub:MATH", "sub:SCI", "sub:BGS", "sub:REL", "sub:ART", "sub:PE", "sub:MUSIC", and user custom fields: $customFieldHint
   - CLASS_SUMMARY: "class_short", "class_name", "class_teacher", "total_students", "boys", "girls", "muslim", "hindu", "other_religion", "special_needs", "appeared", "absent", "passed", "failed", "pass_rate"
   - ATTENDANCE_CLASS: "class_short", "working_days", "enrolled_boys", "enrolled_girls", "enrolled_total", "avg_present_boys", "avg_present_girls", "avg_present_total", "rate_boys", "rate_girls", "rate_total"
   - CHILD_SURVEY: "house_no", "name", "father", "mother", "dob", "birth_reg_no", "gender", "religion", "village", "mobile", "special_needs"
5. Estimate relative column `widthWeight` carefully based on visual widths in the image (e.g. serial=0.5, name=1.9, mobile=1.1).
6. If the table has a 2-level merged parent header (e.g. "শিক্ষার্থী" spanning "ছাত্র", "ছাত্রী", "মোট"), list ALL leaf columns in `columns` and add `headerGroups` with 0-based `startCol` and `span` (>=2), non-overlapping.
7. Estimate `orientation` ("PORTRAIT" or "LANDSCAPE") from page aspect ratio (many wide columns -> LANDSCAPE).
8. Estimate margins in inches (0.25 to 1.0), font sizes in pt (7 to 16), rowHeightPt (18 to 48), spacing in pt, border thickness, header shading, and zebra striping to visually match the image.
9. Detect logos/seals at top-left and top-right: "GOVT_SEAL" (Bangladesh round government monogram), "DPE_LOGO" (Directorate of Primary Education logo), "CUSTOM_SEAL" (any other crest/logo), or "NONE".
10. Detect if there is a horizontal rule/divider under the school header (`showPadDivider`, `padDividerStyle`: "DOUBLE"|"SINGLE"|"THICK", and `padDividerGapBelowPt`).
11. Detect signature blocks left-to-right at the bottom (`signatureSlots`, 0 to 4). Set `useHeadSignatureImage: true` on the head teacher's signature slot if present. Include `subtitleLines` using placeholders like ["{{head_name}}", "{{head_title}}", "{{school_name}}", "{{school_address}}"] when printed under that signature.
12. Only populate `fixedRows` when `dataSource` is "CUSTOM_BLANK" and the form has printed static row labels (leave blank cells as "").
13. Write `summaryNote` in concise Bengali (1-2 sentences) summarizing the detected format and mentioning any columns left blank for manual entry.
$extraSection
Return JSON matching this exact schema:
{
  "name": "short Bengali template name",
  "pageSize": "A4" | "LEGAL",
  "orientation": "PORTRAIT" | "LANDSCAPE",
  "margins": { "top": 0.45, "bottom": 0.45, "left": 0.45, "right": 0.45 },
  "showPageBorder": false,
  "leftLogo": "NONE" | "GOVT_SEAL" | "DPE_LOGO" | "CUSTOM_SEAL",
  "rightLogo": "NONE" | "GOVT_SEAL" | "DPE_LOGO" | "CUSTOM_SEAL",
  "logoSizePt": 48,
  "showHeader": true,
  "headerLines": [
    { "text": "{{school_name}}", "fontPt": 14, "bold": true, "italic": false, "align": "CENTER", "underline": false, "spaceBeforePt": 0, "spaceAfterPt": 2 }
  ],
  "showPadDivider": true,
  "padDividerStyle": "DOUBLE" | "SINGLE" | "THICK",
  "padDividerGapBelowPt": 12,
  "titleLines": [
    { "text": "Title here", "fontPt": 12, "bold": true, "italic": false, "align": "CENTER", "underline": false, "spaceBeforePt": 0, "spaceAfterPt": 5 }
  ],
  "metaRows": [
    {
      "spaceBeforePt": 0,
      "spaceAfterPt": 4,
      "fontPt": 9.5,
      "items": [
        { "label": "শ্রেণি:", "valueTemplate": "{{class_name}}", "align": "LEFT", "weight": 1.0, "boldLabel": true, "boldValue": false, "underlineValue": false }
      ]
    }
  ],
  "introBlocks": [
    { "text": "", "fontPt": 10.5, "bold": false, "italic": false, "underline": false, "align": "LEFT" | "CENTER" | "RIGHT" | "JUSTIFY", "lineHeightMult": 1.45, "firstLineIndentPt": 0, "spaceBeforePt": 0, "spaceAfterPt": 5 }
  ],
  "showTable": true,
  "dataSource": "STUDENTS" | "CLASS_SUMMARY" | "ATTENDANCE_CLASS" | "CHILD_SURVEY" | "CUSTOM_BLANK",
  "headerGroups": [
    { "label": "Group", "startCol": 2, "span": 2 }
  ],
  "columns": [
    {
      "header": "ক্রমিক নং",
      "widthWeight": 0.6,
      "fieldKey": "serial",
      "align": "CENTER",
      "bold": false,
      "totalMode": "NONE" | "LABEL" | "SUM" | "AVG" | "COUNT" | "PASS_RATE" | "CUSTOM",
      "totalCustomText": ""
    }
  ],
  "minBlankRows": 10,
  "fixedRows": [],
  "showTotalRow": false,
  "totalLabelSpan": 1,
  "totalLabel": "মোট",
  "tableFontPt": 9.5,
  "headerFontPt": 9.5,
  "rowHeightPt": 26,
  "headerHeightPt": 30,
  "headerShading": true,
  "zebraStriping": false,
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

        val margins = o.optJSONObject("margins")
        val mTop = (margins?.optDouble("top", 0.45) ?: o.optDouble("marginTopIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)
        val mBot = (margins?.optDouble("bottom", 0.45) ?: o.optDouble("marginBottomIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)
        val mLeft = (margins?.optDouble("left", 0.45) ?: o.optDouble("marginLeftIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)
        val mRight = (margins?.optDouble("right", 0.45) ?: o.optDouble("marginRightIn", 0.45)).toFloat().coerceIn(0.20f, 1.60f)

        val (showLeftLogo, leftAsset) = parseLogo(o.optString("leftLogo", "NONE"), ResultSummaryHeaderAsset.GOVT_SEAL)
        val (showRightLogo, rightAsset) = parseLogo(o.optString("rightLogo", "NONE"), ResultSummaryHeaderAsset.DPE_LOGO)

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
                val safeKey = when {
                    rawKey.isEmpty() || rawKey.equals("blank", ignoreCase = true) -> ""
                    rawKey in validKeys -> rawKey
                    else -> ""
                }
                add(
                    TemplateColumnDef(
                        id = "c_${i + 1}",
                        header = co.optString("header").trim().take(80).ifBlank { "কলাম ${i + 1}" },
                        widthWeight = co.optDouble("widthWeight", 1.0).toFloat().coerceIn(0.35f, 6.0f),
                        fieldKey = safeKey,
                        align = TemplateAlign.fromName(co.optString("align", if (safeKey == "name") "LEFT" else "CENTER")),
                        bold = co.optBoolean("bold", false),
                        totalMode = TemplateTotalMode.fromName(co.optString("totalMode", "NONE")),
                        totalCustomText = co.optString("totalCustomText").trim().take(40)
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
            for (i in 0 until arr.length().coerceAtMost(10)) {
                val go = arr.optJSONObject(i) ?: continue
                add(
                    TemplateColumnGroup(
                        label = go.optString("label").trim().take(60),
                        startCol = go.optInt("startCol", -1),
                        span = go.optInt("span", 0)
                    )
                )
            }
        }
        val safeGroups = TemplateMakerPlanner.sanitizeHeaderGroups(rawGroups, finalColumns.size)

        val fixedRows = if (dataSource == TemplateDataSource.CUSTOM_BLANK) {
            buildList {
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
        } else emptyList()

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

        val rawHex = o.optString("accentHex").trim()
        val safeHex = if (HEX_COLOR_REGEX.matches(rawHex)) rawHex else ""
        val isColored = o.optBoolean("isColored", safeHex.isNotEmpty())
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

        val nonSerial = finalColumns.filterNot { it.fieldKey == "serial" }
        val mappedCnt = nonSerial.count { TemplateFieldCatalog.isKnownAutoMappedKey(it.fieldKey) }
        val defaultSummary = if (showTable) {
            "${dataSource.shortBn} ফরমেট চেনা হয়েছে (${finalColumns.size}টি কলাম, ${mappedCnt}টি অটো-ম্যাপড)।"
        } else {
            "নথি/প্রত্যয়ন পত্র ফরমেট চেনা হয়েছে। উৎস ট্যাব থেকে শিক্ষার্থী বা ডেটা বাছাই করুন।"
        }

        return SavedTemplate(
            id = UUID.randomUUID().toString(),
            name = o.optString("name").trim().take(60).ifBlank { "AI স্ক্যান টেমপ্লেট" },
            updatedAtMs = System.currentTimeMillis(),
            pageSize = TemplatePageSize.fromName(o.optString("pageSize")),
            orientation = TemplateOrientation.fromName(o.optString("orientation")),
            linkMargins = isEqualMargin,
            marginTopIn = mTop,
            marginBottomIn = mBot,
            marginLeftIn = mLeft,
            marginRightIn = mRight,
            showPageBorder = o.optBoolean("showPageBorder", false),
            showLeftLogo = showLeftLogo,
            leftLogoAsset = leftAsset,
            showRightLogo = showRightLogo,
            rightLogoAsset = rightAsset,
            logoColorMode = if (isColored) ResultSummaryLogoColorMode.COLOR else ResultSummaryLogoColorMode.BW,
            logoSizePt = o.optDouble("logoSizePt", 48.0).toFloat().coerceIn(28f, 88f),
            showHeader = o.optBoolean("showHeader", headerLines.isNotEmpty() || showLeftLogo || showRightLogo),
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
            detectedSamples = detectedSamples
        )
    }

    private fun parseLogo(raw: String, fallbackAsset: ResultSummaryHeaderAsset): Pair<Boolean, ResultSummaryHeaderAsset> {
        return when (raw.trim().uppercase()) {
            "GOVT_SEAL" -> true to ResultSummaryHeaderAsset.GOVT_SEAL
            "DPE_LOGO" -> true to ResultSummaryHeaderAsset.DPE_LOGO
            "CUSTOM_SEAL" -> true to ResultSummaryHeaderAsset.CUSTOM_SEAL
            "HUB_WATERMARK" -> true to ResultSummaryHeaderAsset.HUB_WATERMARK
            else -> false to fallbackAsset
        }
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
                        colorHex = if (HEX_COLOR_REGEX.matches(rawHex)) rawHex else ""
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
                        if (label.isNotEmpty() || value.isNotEmpty()) {
                            add(
                                TemplateMetaItem(
                                    label = label,
                                    valueTemplate = value,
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
                            colorHex = if (HEX_COLOR_REGEX.matches(rawHex)) rawHex else ""
                        )
                    )
                }
            }
        }
    }
}

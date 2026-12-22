package com.kgps.result

import java.util.UUID

enum class TemplatePageSize(val labelBn: String, val shortBn: String, val widthPt: Int, val heightPt: Int) {
    A4("A4 (সাধারণ কাগজ)", "A4", 595, 842),
    LEGAL("লিগ্যাল (লম্বা কাগজ)", "লিগ্যাল", 612, 1008);

    companion object {
        fun fromName(raw: String?): TemplatePageSize =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: A4
    }
}

enum class TemplateOrientation(val labelBn: String, val shortBn: String) {
    PORTRAIT("লম্বালম্বি (পোর্ট্রেট)", "লম্বা"),
    LANDSCAPE("আড়াআড়ি (ল্যান্ডস্কেপ)", "আড়াআড়ি");

    companion object {
        fun fromName(raw: String?): TemplateOrientation =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PORTRAIT
    }
}

enum class TemplateAlign(val labelBn: String) {
    LEFT("বামে"),
    CENTER("মাঝখানে"),
    RIGHT("ডানে"),
    JUSTIFY("দুই পাশে");

    companion object {
        val BASIC_3: List<TemplateAlign> = listOf(LEFT, CENTER, RIGHT)

        fun fromName(raw: String?): TemplateAlign =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CENTER
    }
}

enum class TemplateLogoSource(val labelBn: String, val shortBn: String) {
    GOVT_SEAL("সরকারি সিল (বাংলাদেশ সরকার)", "সরকারি সিল"),
    DPE_LOGO("DPE লোগো (প্রাথমিক শিক্ষা)", "DPE লোগো"),
    CUSTOM_SEAL("নিজস্ব বিদ্যালয় সিল (অফলাইন)", "বিদ্যালয় সিল"),
    HUB_WATERMARK("স্বাক্ষর হাবের লোগো", "স্বাক্ষর হাবের লোগো"),
    ATTACHED_IMAGE("গ্যালারি থেকে সংযুক্ত ছবি", "সংযুক্ত ছবি"),
    UNATTACHED_NEW("নতুন লোগো (ছবি দেওয়া হয়নি)", "নতুন লোগো");

    fun toHeaderAssetOrNull(): ResultSummaryHeaderAsset? = when (this) {
        GOVT_SEAL -> ResultSummaryHeaderAsset.GOVT_SEAL
        DPE_LOGO -> ResultSummaryHeaderAsset.DPE_LOGO
        CUSTOM_SEAL -> ResultSummaryHeaderAsset.CUSTOM_SEAL
        HUB_WATERMARK -> ResultSummaryHeaderAsset.HUB_WATERMARK
        ATTACHED_IMAGE, UNATTACHED_NEW -> null
    }

    companion object {
        val PICKABLE: List<TemplateLogoSource> = listOf(
            GOVT_SEAL, DPE_LOGO, CUSTOM_SEAL, HUB_WATERMARK, ATTACHED_IMAGE
        )

        fun fromName(raw: String?): TemplateLogoSource =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNATTACHED_NEW
    }
}

fun ResultSummaryHeaderAsset.toTemplateLogoSource(): TemplateLogoSource = when (this) {
    ResultSummaryHeaderAsset.GOVT_SEAL -> TemplateLogoSource.GOVT_SEAL
    ResultSummaryHeaderAsset.DPE_LOGO -> TemplateLogoSource.DPE_LOGO
    ResultSummaryHeaderAsset.CUSTOM_SEAL -> TemplateLogoSource.CUSTOM_SEAL
    ResultSummaryHeaderAsset.HUB_WATERMARK -> TemplateLogoSource.HUB_WATERMARK
}

enum class TemplateLogoPosition(val labelBn: String, val shortBn: String) {
    TOP_LEFT("উপরে বামে (প্যাডের পাশে)", "উপরে বামে"),
    TOP_CENTER("উপরে মাঝে (লেখার উপরে)", "উপরে মাঝে"),
    TOP_RIGHT("উপরে ডানে (প্যাডের পাশে)", "উপরে ডানে"),
    BOTTOM_LEFT("নিচে বামে", "নিচে বামে"),
    BOTTOM_CENTER("নিচে মাঝে", "নিচে মাঝে"),
    BOTTOM_RIGHT("নিচে ডানে", "নিচে ডানে"),
    CUSTOM("পৃষ্ঠার যেকোনো জায়গায়", "নিজের জায়গায়");

    val isHeaderPosition: Boolean
        get() = this == TOP_LEFT || this == TOP_CENTER || this == TOP_RIGHT

    companion object {
        fun fromNameOrNull(raw: String?): TemplateLogoPosition? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class TemplateLogoVAlign(val labelBn: String) {
    TOP("উপরে"),
    CENTER("মাঝে"),
    BOTTOM("নিচে");

    companion object {
        fun fromName(raw: String?): TemplateLogoVAlign =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CENTER
    }
}

data class TemplateLogoSlot(
    val id: String = "lg_${UUID.randomUUID().toString().take(6)}",
    val enabled: Boolean = true,
    val source: TemplateLogoSource = TemplateLogoSource.GOVT_SEAL,
    val position: TemplateLogoPosition = TemplateLogoPosition.TOP_LEFT,
    val widthPt: Float = 48f,
    val heightPt: Float = 48f,
    val lockAspect: Boolean = true,
    val verticalAlign: TemplateLogoVAlign = TemplateLogoVAlign.CENTER,
    val offsetXPt: Float = 0f,
    val offsetYPt: Float = 0f,
    val freeXFrac: Float = 0.08f,
    val freeYFrac: Float = 0.06f,
    val localFileName: String = "",
    val detectedLabel: String = "",
    val opacity: Float = 1f,
    val behindText: Boolean = false
) {
    val safeWidthPt: Float get() = widthPt.coerceIn(18f, 360f)
    val safeHeightPt: Float get() = heightPt.coerceIn(18f, 360f)
    val safeOpacity: Float get() = opacity.coerceIn(0.05f, 1f)
    val isPendingNew: Boolean
        get() = source == TemplateLogoSource.UNATTACHED_NEW && localFileName.isBlank()
    val hasRenderableSource: Boolean
        get() = enabled && when (source) {
            TemplateLogoSource.UNATTACHED_NEW -> false
            TemplateLogoSource.ATTACHED_IMAGE -> localFileName.isNotBlank()
            else -> true
        }
}

enum class TemplateDataSource(val labelBn: String, val shortBn: String) {
    STUDENTS("শিক্ষার্থী তালিকা (তথ্য ও ফলাফল)", "শিক্ষার্থী"),
    CLASS_SUMMARY("শ্রেণিভিত্তিক ফলাফল সারাংশ", "শ্রেণি সারাংশ"),
    ATTENDANCE_CLASS("শ্রেণিভিত্তিক মাসিক হাজিরা", "মাসিক হাজিরা"),
    CHILD_SURVEY("শিশু জরিপ তালিকা", "শিশু জরিপ"),
    CUSTOM_BLANK("ফাঁকা ছক (নিজে হাতে লিখবেন)", "ফাঁকা ছক");

    companion object {
        fun fromName(raw: String?): TemplateDataSource =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STUDENTS
    }
}

enum class TemplateFetchGroup(val labelBn: String, val descBn: String) {
    SCHOOL("বিদ্যালয়ের তথ্য", "বিদ্যালয়ের নাম ও ঠিকানা"),
    HEAD("প্রধান শিক্ষক", "নাম ও পদবি"),
    STUDENT("নির্বাচিত শিক্ষার্থী", "প্রত্যয়ন পত্র বা একক শিক্ষার্থীর সব তথ্য"),
    CLASS_RESULT("শ্রেণি ও ফলাফল", "শ্রেণি, শ্রেণি শিক্ষক, শিক্ষাবর্ষ, পরীক্ষা ও সারাংশ"),
    ATTENDANCE("মাসিক হাজিরা", "মাস ও মোট কার্যদিবস"),
    SURVEY("শিশু জরিপ", "নির্বাচিত শিশু ও খানার তথ্য"),
    DATE("তারিখ", "আজকের তারিখ");

    companion object {
        fun fromName(raw: String?): TemplateFetchGroup? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

data class TemplateTokenInfo(
    val key: String,
    val labelBn: String,
    val group: TemplateFetchGroup?
)

enum class TemplateTotalMode(val labelBn: String) {
    NONE("কিছু নয় (ফাঁকা)"),
    LABEL("'মোট' লেখা"),
    SUM("যোগফল"),
    AVG("গড়"),
    COUNT("মোট সংখ্যা"),
    PASS_RATE("কৃতকার্যের হার"),
    CUSTOM("নিজের লেখা");

    companion object {
        fun fromName(raw: String?): TemplateTotalMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

data class TemplateFieldOption(
    val key: String,
    val labelBn: String
)

data class TemplateHeaderLine(
    val text: String,
    val fontPt: Float = 11f,
    val bold: Boolean = false,
    val align: TemplateAlign = TemplateAlign.CENTER,
    val underline: Boolean = false,
    val spaceAfterPt: Float = 2f,
    val italic: Boolean = false,
    val lineHeightMult: Float = 1.20f,
    val spaceBeforePt: Float = 0f,
    val colorHex: String = ""
)

enum class TemplateBorderStyle(val labelBn: String) {
    SOLID("পূর্ণ রেখা (সলিড)"),
    DASHED("ড্যাশ রেখা (---)"),
    DOTTED("ফোঁটা রেখা (...)"),
    NONE("বর্ডার নেই");

    companion object {
        fun fromName(raw: String?): TemplateBorderStyle =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SOLID
    }
}

enum class TemplateBlankFillStyle(val labelBn: String) {
    NONE("কিছু নেই"),
    SOLID_LINE("সরল রেখা"),
    DOTTED_LINE("ডটেড রেখা");

    companion object {
        fun fromName(raw: String?): TemplateBlankFillStyle =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

data class TemplateCellMerge(
    val rowIdx: Int,
    val colIdx: Int,
    val rowSpan: Int = 1,
    val colSpan: Int = 1
)

enum class TemplateExtraSectionKind(val labelBn: String) {
    TEXT("অনুচ্ছেদ / লেখা"),
    TABLE("অতিরিক্ত ছক"),
    CHECKLIST("টিক-চিহ্ন তালিকা"),
    PHOTO_BOX("ছবির ঘর");

    companion object {
        fun fromName(raw: String?): TemplateExtraSectionKind =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TEXT
    }
}

data class TemplateExtraSection(
    val id: String = "sec_${UUID.randomUUID().toString().take(6)}",
    val kind: TemplateExtraSectionKind = TemplateExtraSectionKind.TEXT,
    val title: String = "",
    val bodyText: String = "",
    val columns: List<TemplateColumnDef> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val items: List<String> = emptyList(),
    val spaceBeforePt: Float = 8f,
    val borderStyle: TemplateBorderStyle = TemplateBorderStyle.SOLID
)

data class TemplateMetaItem(
    val label: String,
    val valueTemplate: String,
    val align: TemplateAlign = TemplateAlign.LEFT,
    val weight: Float = 1f,
    val boldLabel: Boolean = true,
    val boldValue: Boolean = false,
    val underlineValue: Boolean = false,
    val fontPt: Float = 0f,
    val blankFillStyle: TemplateBlankFillStyle = TemplateBlankFillStyle.NONE,
    val minBlankWidthPt: Float = 56f
)

data class TemplateMetaRow(
    val items: List<TemplateMetaItem>,
    val spaceAfterPt: Float = 4f,
    val spaceBeforePt: Float = 0f,
    val fontPt: Float = 9.5f
)

data class TemplateTextBlock(
    val text: String,
    val fontPt: Float = 9.5f,
    val bold: Boolean = false,
    val align: TemplateAlign = TemplateAlign.LEFT,
    val spaceAfterPt: Float = 5f,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val lineHeightMult: Float = 1.38f,
    val spaceBeforePt: Float = 0f,
    val firstLineIndentPt: Float = 0f,
    val leftIndentPt: Float = 0f,
    val rightIndentPt: Float = 0f,
    val colorHex: String = ""
)

data class TemplateColumnGroup(
    val label: String,
    val startCol: Int,
    val span: Int,
    val level: Int = 0
)

data class TemplateColumnDef(
    val id: String = "c_${UUID.randomUUID().toString().take(6)}",
    val header: String,
    val widthWeight: Float = 1.0f,
    val fieldKey: String = "",
    val align: TemplateAlign = TemplateAlign.CENTER,
    val bold: Boolean = false,
    val totalMode: TemplateTotalMode = TemplateTotalMode.NONE,
    val totalCustomText: String = "",
    val visible: Boolean = true,
    val defaultValue: String = "",
    val headerBgHex: String = "",
    val cellBgHex: String = ""
)

data class TemplateCustomRow(
    val id: String = "r_${UUID.randomUUID().toString().take(6)}",
    val insertAfterRowKey: String? = null,
    val cells: Map<String, String> = emptyMap()
)

data class TemplateSignatureSlot(
    val title: String = "প্রধান শিক্ষকের স্বাক্ষর",
    val subtitleLines: List<String> = emptyList(),
    val showLine: Boolean = true,
    val useHeadSignatureImage: Boolean = false,
    val showDate: Boolean = false,
    val dateText: String = "",
    val align: TemplateAlign = TemplateAlign.CENTER,
    val fontPt: Float = 9.6f,
    val boldTitle: Boolean = true,
    val italicSubtitle: Boolean = false
)

data class SavedTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "নতুন টেমপ্লেট",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val pageSize: TemplatePageSize = TemplatePageSize.A4,
    val orientation: TemplateOrientation = TemplateOrientation.PORTRAIT,
    val linkMargins: Boolean = true,
    val marginTopIn: Float = 0.45f,
    val marginBottomIn: Float = 0.45f,
    val marginLeftIn: Float = 0.45f,
    val marginRightIn: Float = 0.45f,
    val showPageBorder: Boolean = false,
    val showLeftLogo: Boolean = true,
    val leftLogoAsset: ResultSummaryHeaderAsset = ResultSummaryHeaderAsset.GOVT_SEAL,
    val showRightLogo: Boolean = true,
    val rightLogoAsset: ResultSummaryHeaderAsset = ResultSummaryHeaderAsset.DPE_LOGO,
    val logoColorMode: ResultSummaryLogoColorMode = ResultSummaryLogoColorMode.COLOR,
    val logoSizePt: Float = 48f,
    val showHeader: Boolean = true,
    val headerLines: List<TemplateHeaderLine> = emptyList(),
    val showPadDivider: Boolean = true,
    val padDividerStyle: ResultSummaryPadLineStyle = ResultSummaryPadLineStyle.DOUBLE,
    val padDividerGapBelowPt: Float = 12f,
    val titleLines: List<TemplateHeaderLine> = emptyList(),
    val metaRows: List<TemplateMetaRow> = emptyList(),
    val introBlocks: List<TemplateTextBlock> = emptyList(),
    val showTable: Boolean = true,
    val dataSource: TemplateDataSource = TemplateDataSource.STUDENTS,
    val headerGroups: List<TemplateColumnGroup> = emptyList(),
    val columns: List<TemplateColumnDef> = emptyList(),
    val minBlankRows: Int = 8,
    val fixedRows: List<List<String>> = emptyList(),
    val showTotalRow: Boolean = false,
    val totalLabelSpan: Int = 1,
    val totalLabel: String = "মোট",
    val tableFontPt: Float = 9.5f,
    val headerFontPt: Float = 9.5f,
    val rowHeightPt: Float = 24f,
    val headerHeightPt: Float = 28f,
    val headerShading: Boolean = true,
    val zebraStriping: Boolean = false,
    val borderWidthPt: Float = 0.65f,
    val tableTopGapPt: Float = 8f,
    val closingBlocks: List<TemplateTextBlock> = emptyList(),
    val showSignatures: Boolean = true,
    val signatureTopGapPt: Float = 48f,
    val signatureSlots: List<TemplateSignatureSlot> = emptyList(),
    val showFooter: Boolean = false,
    val footerLeft: String = "",
    val footerCenter: String = "",
    val footerRight: String = "",
    val showPageNumbers: Boolean = true,
    val numeralMode: TabulationNumeralMode = TabulationNumeralMode.BENGALI,
    val colorMode: ResultSummaryColorMode = ResultSummaryColorMode.BW,
    val accentHex: String = "",
    val bnFontId: String = "",
    val enFontId: String = "",
    val aiSummaryNote: String = "",
    val selectedClassId: Int? = null,
    val selectedTerm: Int = 3,
    val selectedYearKey: String = "",
    val attendanceYear: Int = 0,
    val attendanceMonth: Int = 0,
    val cellOverrides: Map<String, String> = emptyMap(),
    val excludedRowKeys: Set<String> = emptySet(),
    val customRows: List<TemplateCustomRow> = emptyList(),
    val footerFontPt: Float = 8.2f,
    val footerBold: Boolean = false,
    val selectedStudentId: String = "",
    val selectedSurveyChildId: String = "",
    val disabledFetchGroups: Set<String> = emptySet(),
    val fetchedFieldOverrides: Map<String, String> = emptyMap(),
    val detectedSamples: Map<String, String> = emptyMap(),
    val useCustomLogoSlots: Boolean = false,
    val logoSlots: List<TemplateLogoSlot> = emptyList(),
    val autoRowHeight: Boolean = true,
    val tableBorderStyle: TemplateBorderStyle = TemplateBorderStyle.SOLID,
    val tableHeaderBgHex: String = "",
    val tableBodyMerges: List<TemplateCellMerge> = emptyList(),
    val extraSections: List<TemplateExtraSection> = emptyList(),
    val referenceImageFileName: String = "",
    val showPhotoBox: Boolean = false,
    val photoBoxLabel: String = "ছবি",
    val allowMultiPageText: Boolean = true
) {
    val pageWidthPt: Int
        get() = if (orientation == TemplateOrientation.PORTRAIT) pageSize.widthPt else pageSize.heightPt

    val pageHeightPt: Int
        get() = if (orientation == TemplateOrientation.PORTRAIT) pageSize.heightPt else pageSize.widthPt

    val safeMarginTopPt: Float get() = marginTopIn.coerceIn(0.20f, 1.60f) * 72f
    val safeMarginBottomPt: Float get() = marginBottomIn.coerceIn(0.20f, 1.60f) * 72f
    val safeMarginLeftPt: Float get() = marginLeftIn.coerceIn(0.20f, 1.60f) * 72f
    val safeMarginRightPt: Float get() = marginRightIn.coerceIn(0.20f, 1.60f) * 72f
    val safeLogoSizePt: Float get() = logoSizePt.coerceIn(28f, 88f)
    val safePadDividerGapBelowPt: Float get() = padDividerGapBelowPt.coerceIn(4f, 80f)
    val safeTableFontPt: Float get() = tableFontPt.coerceIn(6.5f, 14f)
    val safeHeaderFontPt: Float get() = headerFontPt.coerceIn(6.5f, 14f)
    val safeRowHeightPt: Float get() = rowHeightPt.coerceIn(16f, 64f)
    val safeHeaderHeightPt: Float get() = headerHeightPt.coerceIn(18f, 72f)
    val safeBorderWidthPt: Float get() = borderWidthPt.coerceIn(0.35f, 1.8f)
    val safeTableTopGapPt: Float get() = tableTopGapPt.coerceIn(2f, 48f)
    val safeSignatureTopGapPt: Float get() = signatureTopGapPt.coerceIn(18f, 160f)
    val safeMinBlankRows: Int get() = minBlankRows.coerceIn(1, 60)
    val safeFooterFontPt: Float get() = footerFontPt.coerceIn(6.5f, 13f)

    fun isFetchGroupEnabled(group: TemplateFetchGroup): Boolean =
        group.name !in disabledFetchGroups

    fun enabledFetchGroups(): Set<TemplateFetchGroup> =
        TemplateFetchGroup.entries.filter { it.name !in disabledFetchGroups }.toSet()

    fun resolvedLogoSlots(): List<TemplateLogoSlot> {
        if (useCustomLogoSlots) return logoSlots
        return buildList {
            if (showLeftLogo) {
                add(
                    TemplateLogoSlot(
                        id = "legacy_left",
                        enabled = true,
                        source = leftLogoAsset.toTemplateLogoSource(),
                        position = TemplateLogoPosition.TOP_LEFT,
                        widthPt = safeLogoSizePt,
                        heightPt = safeLogoSizePt
                    )
                )
            }
            if (showRightLogo) {
                add(
                    TemplateLogoSlot(
                        id = "legacy_right",
                        enabled = true,
                        source = rightLogoAsset.toTemplateLogoSource(),
                        position = TemplateLogoPosition.TOP_RIGHT,
                        widthPt = safeLogoSizePt,
                        heightPt = safeLogoSizePt
                    )
                )
            }
        }
    }

    fun pendingNewLogos(): List<TemplateLogoSlot> =
        resolvedLogoSlots().filter { it.isPendingNew }

    fun withLogoSlots(nextSlots: List<TemplateLogoSlot>): SavedTemplate {
        val clamped = nextSlots.take(6)
        val firstLeft = clamped.firstOrNull { it.position == TemplateLogoPosition.TOP_LEFT && it.hasRenderableSource }
        val firstRight = clamped.firstOrNull { it.position == TemplateLogoPosition.TOP_RIGHT && it.hasRenderableSource }
        val avgSize = listOfNotNull(firstLeft, firstRight)
            .map { maxOf(it.safeWidthPt, it.safeHeightPt) }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toFloat()
        return copy(
            useCustomLogoSlots = true,
            logoSlots = clamped,
            showLeftLogo = firstLeft != null,
            leftLogoAsset = firstLeft?.source?.toHeaderAssetOrNull() ?: leftLogoAsset,
            showRightLogo = firstRight != null,
            rightLogoAsset = firstRight?.source?.toHeaderAssetOrNull() ?: rightLogoAsset,
            logoSizePt = avgSize?.coerceIn(28f, 88f) ?: logoSizePt
        )
    }
}

object TemplateFieldCatalog {

    val ALL_TOKENS: List<TemplateTokenInfo> = listOf(
        // School
        TemplateTokenInfo("school_name", "বিদ্যালয়ের নাম", TemplateFetchGroup.SCHOOL),
        TemplateTokenInfo("school_address", "বিদ্যালয়ের ঠিকানা", TemplateFetchGroup.SCHOOL),
        // Head teacher
        TemplateTokenInfo("head_name", "প্রধান শিক্ষকের নাম", TemplateFetchGroup.HEAD),
        TemplateTokenInfo("head_title", "প্রধান শিক্ষকের পদবি", TemplateFetchGroup.HEAD),
        // Date
        TemplateTokenInfo("today", "আজকের তারিখ", TemplateFetchGroup.DATE),
        // Class & Result
        TemplateTokenInfo("year", "শিক্ষাবর্ষ", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("class_name", "শ্রেণি (পূর্ণ নাম)", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("class_short", "শ্রেণি (সংক্ষিপ্ত)", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("exam_name", "পরীক্ষার নাম", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("class_teacher", "শ্রেণি শিক্ষক", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("class_teacher_mobile", "শিক্ষক মোবাইল", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("total_students", "মোট শিক্ষার্থী", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("total_boys", "মোট ছাত্র", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("total_girls", "মোট ছাত্রী", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("total_appeared", "অংশগ্রহণকারী", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("total_passed", "কৃতকার্য", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("total_failed", "অকৃতকার্য", TemplateFetchGroup.CLASS_RESULT),
        TemplateTokenInfo("overall_pass_rate", "পাশের হার", TemplateFetchGroup.CLASS_RESULT),
        // Attendance
        TemplateTokenInfo("month_name", "মাসের নাম", TemplateFetchGroup.ATTENDANCE),
        TemplateTokenInfo("working_days", "মোট কার্যদিবস", TemplateFetchGroup.ATTENDANCE),
        // Selected Student (Certificate / Single-record)
        TemplateTokenInfo("student_name", "শিক্ষার্থীর নাম", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_father", "পিতার নাম", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_mother", "মাতার নাম", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_guardian", "অভিভাবকের নাম", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_roll", "রোল নং", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_class", "শিক্ষার্থীর শ্রেণি", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_class_short", "শ্রেণি (সংক্ষিপ্ত)", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_dob", "জন্মতারিখ", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_gender", "ছাত্র / ছাত্রী", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_religion", "ধর্ম", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_mobile", "মোবাইল নং", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_village", "গ্রাম", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_post", "ডাকঘর", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_union", "ইউনিয়ন", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_upazila", "উপজেলা", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_district", "জেলা", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_address", "পূর্ণ ঠিকানা", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_email", "ইমেইল", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_admission_date", "ভর্তির তারিখ", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_result", "ফলাফল", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_grade", "গ্রেড", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_total_marks", "মোট প্রাপ্ত নম্বর", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_max_marks", "পূর্ণমান", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_pct", "শতকরা নম্বর (%)", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_merit_rank", "মেধাক্রম", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_attendance_pct", "উপস্থিতির হার (%)", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_present_days", "উপস্থিত দিন", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_working_days", "কার্যদিবস", TemplateFetchGroup.STUDENT),
        TemplateTokenInfo("student_remark", "মন্তব্য", TemplateFetchGroup.STUDENT),
        // Selected Survey Child
        TemplateTokenInfo("survey_name", "শিশুর নাম (জরিপ)", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_father", "শিশুর পিতার নাম", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_mother", "শিশুর মাতার নাম", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_dob", "শিশুর জন্মতারিখ", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_birth_reg", "জন্ম নিবন্ধন নং", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_house_no", "খানা নং", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_gender", "বালক / বালিকা", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_religion", "শিশুর ধর্ম", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_village", "শিশুর গ্রাম", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_mobile", "অভিভাবকের মোবাইল", TemplateFetchGroup.SURVEY),
        TemplateTokenInfo("survey_address", "শিশুর ঠিকানা", TemplateFetchGroup.SURVEY),
        // Page tokens
        TemplateTokenInfo("page_num", "পৃষ্ঠা নং", null),
        TemplateTokenInfo("page_count", "মোট পৃষ্ঠা", null)
    )

    val TOKEN_BY_KEY: Map<String, TemplateTokenInfo> = ALL_TOKENS.associateBy { it.key }

    val PLACEHOLDER_CHIPS: List<Pair<String, String>> = ALL_TOKENS.map { it.labelBn to "{{${it.key}}}" }

    fun tokenLabel(key: String, settings: Settings? = null): String {
        TOKEN_BY_KEY[key]?.let { return it.labelBn }
        if (key.startsWith("custom:") && settings != null) {
            val ck = key.removePrefix("custom:")
            settings.customFields.firstOrNull { it.key.equals(ck, ignoreCase = true) }?.let { return "অতিরিক্ত: ${it.label}" }
        }
        return key.replace('_', ' ')
    }

    fun tokenGroup(key: String): TemplateFetchGroup? {
        TOKEN_BY_KEY[key]?.let { return it.group }
        return when {
            key.startsWith("student_") || key.startsWith("custom:") || key.startsWith("sub:") -> TemplateFetchGroup.STUDENT
            key.startsWith("survey_") -> TemplateFetchGroup.SURVEY
            key.startsWith("school_") -> TemplateFetchGroup.SCHOOL
            key.startsWith("head_") -> TemplateFetchGroup.HEAD
            else -> null
        }
    }

    fun tokensForPicker(settings: Settings): List<TemplateTokenInfo> {
        val custom = settings.customFields
            .filter { it.key.isNotBlank() && it.label.isNotBlank() }
            .map { TemplateTokenInfo("custom:${it.key}", "অতিরিক্ত: ${it.label}", TemplateFetchGroup.STUDENT) }
        return ALL_TOKENS + custom
    }

    private val COMMON_OPTIONS = listOf(
        TemplateFieldOption("", "ফাঁকা (হাতে পূরণ)"),
        TemplateFieldOption("serial", "ক্রমিক নং")
    )

    private val STUDENT_BASE_OPTIONS = listOf(
        TemplateFieldOption("roll", "রোল নং"),
        TemplateFieldOption("name", "শিক্ষার্থীর নাম"),
        TemplateFieldOption("class_short", "শ্রেণি (সংক্ষিপ্ত)"),
        TemplateFieldOption("class_name", "শ্রেণি (পূর্ণ নাম)"),
        TemplateFieldOption("father", "পিতার নাম"),
        TemplateFieldOption("mother", "মাতার নাম"),
        TemplateFieldOption("guardian", "অভিভাবকের নাম"),
        TemplateFieldOption("dob", "জন্মতারিখ"),
        TemplateFieldOption("gender", "ছাত্র / ছাত্রী"),
        TemplateFieldOption("religion", "ধর্ম"),
        TemplateFieldOption("mobile", "মোবাইল নং"),
        TemplateFieldOption("village", "গ্রাম"),
        TemplateFieldOption("post", "ডাকঘর"),
        TemplateFieldOption("union", "ইউনিয়ন"),
        TemplateFieldOption("upazila", "উপজেলা"),
        TemplateFieldOption("district", "জেলা"),
        TemplateFieldOption("full_address", "পূর্ণ ঠিকানা"),
        TemplateFieldOption("email", "ইমেইল"),
        TemplateFieldOption("admission_date", "ভর্তির তারিখ"),
        TemplateFieldOption("special_needs", "বিশেষ চাহিদা"),
        TemplateFieldOption("total_marks", "মোট প্রাপ্ত নম্বর"),
        TemplateFieldOption("max_marks", "পূর্ণমান"),
        TemplateFieldOption("percentage", "শতকরা নম্বর (%)"),
        TemplateFieldOption("grade", "গ্রেড"),
        TemplateFieldOption("merit_rank", "মেধাক্রম"),
        TemplateFieldOption("result_status", "ফলাফল (উত্তীর্ণ/অনুত্তীর্ণ)"),
        TemplateFieldOption("attendance_pct", "উপস্থিতির হার (%)"),
        TemplateFieldOption("present_days", "মোট উপস্থিত দিন"),
        TemplateFieldOption("working_days", "মোট কার্যদিবস"),
        TemplateFieldOption("remark", "মন্তব্য")
    )

    private val CLASS_SUMMARY_OPTIONS = listOf(
        TemplateFieldOption("class_short", "শ্রেণি"),
        TemplateFieldOption("class_name", "পূর্ণ শ্রেণির নাম"),
        TemplateFieldOption("class_teacher", "শ্রেণি শিক্ষক"),
        TemplateFieldOption("total_students", "মোট শিক্ষার্থী"),
        TemplateFieldOption("boys", "ছাত্র"),
        TemplateFieldOption("girls", "ছাত্রী"),
        TemplateFieldOption("muslim", "ইসলাম"),
        TemplateFieldOption("hindu", "হিন্দু"),
        TemplateFieldOption("other_religion", "অন্যান্য ধর্ম"),
        TemplateFieldOption("special_needs", "বিশেষ চাহিদা"),
        TemplateFieldOption("appeared", "অংশগ্রহণকারী"),
        TemplateFieldOption("absent", "অনুপস্থিত"),
        TemplateFieldOption("passed", "কৃতকার্য"),
        TemplateFieldOption("failed", "অকৃতকার্য"),
        TemplateFieldOption("pass_rate", "কৃতকার্যের হার (%)")
    )

    private val ATTENDANCE_OPTIONS = listOf(
        TemplateFieldOption("class_short", "শ্রেণি"),
        TemplateFieldOption("working_days", "মোট কার্যদিবস"),
        TemplateFieldOption("enrolled_boys", "ভর্তি ছাত্র"),
        TemplateFieldOption("enrolled_girls", "ভর্তি ছাত্রী"),
        TemplateFieldOption("enrolled_total", "মোট ভর্তি"),
        TemplateFieldOption("avg_present_boys", "গড় উপস্থিত ছাত্র"),
        TemplateFieldOption("avg_present_girls", "গড় উপস্থিত ছাত্রী"),
        TemplateFieldOption("avg_present_total", "মোট গড় উপস্থিতি"),
        TemplateFieldOption("rate_boys", "ছাত্র হার (%)"),
        TemplateFieldOption("rate_girls", "ছাত্রী হার (%)"),
        TemplateFieldOption("rate_total", "মোট হার (%)")
    )

    private val CHILD_SURVEY_OPTIONS = listOf(
        TemplateFieldOption("house_no", "খানা নং"),
        TemplateFieldOption("name", "শিশুর নাম"),
        TemplateFieldOption("father", "পিতার নাম"),
        TemplateFieldOption("mother", "মাতার নাম"),
        TemplateFieldOption("dob", "জন্মতারিখ"),
        TemplateFieldOption("birth_reg_no", "জন্ম নিবন্ধন নং"),
        TemplateFieldOption("gender", "বালক / বালিকা"),
        TemplateFieldOption("religion", "ধর্ম"),
        TemplateFieldOption("village", "গ্রাম"),
        TemplateFieldOption("mobile", "মোবাইল নং"),
        TemplateFieldOption("special_needs", "বিশেষ চাহিদা")
    )

    fun optionsFor(
        source: TemplateDataSource,
        settings: Settings,
        selectedClassId: Int? = null
    ): List<TemplateFieldOption> = when (source) {
        TemplateDataSource.STUDENTS -> {
            val subjectClass = selectedClassId ?: 3
            val subOptions = subjectsFor(subjectClass, "ইসলাম", settings)
                .distinctBy { it.key }
                .map { TemplateFieldOption("sub:${it.key}", "বিষয়: ${it.bn}") }
            val customOptions = settings.customFields
                .filter { it.key.isNotBlank() && it.label.isNotBlank() }
                .map { TemplateFieldOption("custom:${it.key}", "অতিরিক্ত: ${it.label}") }
            COMMON_OPTIONS + STUDENT_BASE_OPTIONS + subOptions + customOptions
        }

        TemplateDataSource.CLASS_SUMMARY -> COMMON_OPTIONS + CLASS_SUMMARY_OPTIONS
        TemplateDataSource.ATTENDANCE_CLASS -> COMMON_OPTIONS + ATTENDANCE_OPTIONS
        TemplateDataSource.CHILD_SURVEY -> COMMON_OPTIONS + CHILD_SURVEY_OPTIONS
        TemplateDataSource.CUSTOM_BLANK -> COMMON_OPTIONS
    }

    fun validKeysFor(source: TemplateDataSource, settings: Settings): Set<String> {
        val base = optionsFor(source, settings, selectedClassId = 3).map { it.key }.toMutableSet()
        if (source == TemplateDataSource.STUDENTS) {
            listOf(1, 2, 3, 4, 5).forEach { cls ->
                subjectsFor(cls, "ইসলাম", settings).forEach { base.add("sub:${it.key}") }
            }
        }
        return base
    }

    fun labelFor(key: String, source: TemplateDataSource, settings: Settings): String {
        if (key.isBlank() || key == "blank") return "ফাঁকা (হাতে পূরণ)"
        return optionsFor(source, settings).firstOrNull { it.key == key }?.labelBn ?: key
    }

    fun isKnownAutoMappedKey(key: String): Boolean {
        val k = key.trim()
        return k.isNotEmpty() && k != "blank"
    }
}

object TemplateStarterCatalog {

    fun studentRosterStarter(bnFontId: String = "", enFontId: String = ""): SavedTemplate = SavedTemplate(
        id = "starter_student_roster",
        name = "শিক্ষার্থী তথ্য ও তালিকা ছক",
        orientation = TemplateOrientation.LANDSCAPE,
        marginTopIn = 0.38f,
        marginBottomIn = 0.38f,
        marginLeftIn = 0.40f,
        marginRightIn = 0.40f,
        logoSizePt = 44f,
        headerLines = listOf(
            TemplateHeaderLine("{{school_name}}", fontPt = 14.5f, bold = true, spaceAfterPt = 2f),
            TemplateHeaderLine("{{school_address}}", fontPt = 10.0f, bold = false, spaceAfterPt = 1f)
        ),
        showPadDivider = true,
        padDividerStyle = ResultSummaryPadLineStyle.DOUBLE,
        padDividerGapBelowPt = 10f,
        titleLines = listOf(
            TemplateHeaderLine("শিক্ষার্থী তালিকা — {{year}} খ্রি.", fontPt = 12f, bold = true, underline = true, spaceAfterPt = 4f)
        ),
        metaRows = listOf(
            TemplateMetaRow(
                items = listOf(
                    TemplateMetaItem("শ্রেণি:", "{{class_name}}", TemplateAlign.LEFT, 1f),
                    TemplateMetaItem("শ্রেণি শিক্ষক:", "{{class_teacher}}", TemplateAlign.CENTER, 1.2f),
                    TemplateMetaItem("তারিখ:", "{{today}}", TemplateAlign.RIGHT, 0.8f)
                )
            )
        ),
        dataSource = TemplateDataSource.STUDENTS,
        columns = listOf(
            TemplateColumnDef("c1", "ক্রমিক", 0.55f, "serial", TemplateAlign.CENTER),
            TemplateColumnDef("c2", "রোল", 0.55f, "roll", TemplateAlign.CENTER),
            TemplateColumnDef("c3", "শিক্ষার্থীর নাম", 1.80f, "name", TemplateAlign.LEFT, bold = true),
            TemplateColumnDef("c4", "পিতার নাম", 1.55f, "father", TemplateAlign.LEFT),
            TemplateColumnDef("c5", "মাতার নাম", 1.55f, "mother", TemplateAlign.LEFT),
            TemplateColumnDef("c6", "জন্মতারিখ", 1.00f, "dob", TemplateAlign.CENTER),
            TemplateColumnDef("c7", "মোবাইল নং", 1.15f, "mobile", TemplateAlign.CENTER),
            TemplateColumnDef("c8", "স্বাক্ষর / মন্তব্য", 1.15f, "", TemplateAlign.CENTER)
        ),
        rowHeightPt = 24f,
        headerHeightPt = 28f,
        signatureSlots = listOf(
            TemplateSignatureSlot("শ্রেণি শিক্ষকের স্বাক্ষর"),
            TemplateSignatureSlot(
                title = "প্রধান শিক্ষকের স্বাক্ষর",
                subtitleLines = listOf("{{head_name}}", "{{school_name}}"),
                useHeadSignatureImage = true
            )
        ),
        showFooter = true,
        footerLeft = "মোট শিক্ষার্থী: {{total_students}} জন",
        showPageNumbers = true,
        bnFontId = bnFontId,
        enFontId = enFontId
    )

    fun classSummaryStarter(bnFontId: String = "", enFontId: String = ""): SavedTemplate = SavedTemplate(
        id = "starter_class_summary",
        name = "শ্রেণিভিত্তিক পরিসংখ্যান ও ফলাফল",
        orientation = TemplateOrientation.PORTRAIT,
        headerLines = listOf(
            TemplateHeaderLine("{{school_name}}", fontPt = 14.0f, bold = true, spaceAfterPt = 2f),
            TemplateHeaderLine("{{school_address}}", fontPt = 10.0f, bold = false, spaceAfterPt = 1f)
        ),
        titleLines = listOf(
            TemplateHeaderLine("{{exam_name}} — {{year}} খ্রি.", fontPt = 11.5f, bold = true, spaceAfterPt = 6f)
        ),
        dataSource = TemplateDataSource.CLASS_SUMMARY,
        headerGroups = listOf(
            TemplateColumnGroup("শিক্ষার্থী সংখ্যা", startCol = 2, span = 3),
            TemplateColumnGroup("ফলাফল বিবরণী", startCol = 5, span = 4)
        ),
        columns = listOf(
            TemplateColumnDef("c1", "ক্রমিক", 0.55f, "serial", TemplateAlign.CENTER),
            TemplateColumnDef("c2", "শ্রেণি", 0.80f, "class_short", TemplateAlign.CENTER, bold = true),
            TemplateColumnDef("c3", "ছাত্র", 0.70f, "boys", TemplateAlign.CENTER, totalMode = TemplateTotalMode.SUM),
            TemplateColumnDef("c4", "ছাত্রী", 0.70f, "girls", TemplateAlign.CENTER, totalMode = TemplateTotalMode.SUM),
            TemplateColumnDef("c5", "মোট", 0.75f, "total_students", TemplateAlign.CENTER, bold = true, totalMode = TemplateTotalMode.SUM),
            TemplateColumnDef("c6", "অংশগ্রহণকারী", 0.95f, "appeared", TemplateAlign.CENTER, totalMode = TemplateTotalMode.SUM),
            TemplateColumnDef("c7", "কৃতকার্য", 0.75f, "passed", TemplateAlign.CENTER, totalMode = TemplateTotalMode.SUM),
            TemplateColumnDef("c8", "অকৃতকার্য", 0.75f, "failed", TemplateAlign.CENTER, totalMode = TemplateTotalMode.SUM),
            TemplateColumnDef("c9", "হার", 0.75f, "pass_rate", TemplateAlign.CENTER, bold = true, totalMode = TemplateTotalMode.PASS_RATE)
        ),
        showTotalRow = true,
        totalLabelSpan = 2,
        totalLabel = "মোট",
        rowHeightPt = 32f,
        headerHeightPt = 38f,
        signatureSlots = listOf(
            TemplateSignatureSlot(
                title = "প্রধান শিক্ষকের স্বাক্ষর",
                subtitleLines = listOf("{{head_name}}", "{{head_title}}", "{{school_name}}"),
                useHeadSignatureImage = true,
                align = TemplateAlign.RIGHT
            )
        ),
        signatureTopGapPt = 64f,
        bnFontId = bnFontId,
        enFontId = enFontId
    )

    fun certificateStarter(bnFontId: String = "", enFontId: String = ""): SavedTemplate = SavedTemplate(
        id = UUID.randomUUID().toString(),
        name = "প্রত্যয়ন পত্র (শিক্ষার্থী)",
        orientation = TemplateOrientation.PORTRAIT,
        marginTopIn = 0.65f,
        marginBottomIn = 0.65f,
        marginLeftIn = 0.75f,
        marginRightIn = 0.75f,
        linkMargins = false,
        showPageBorder = true,
        logoSizePt = 52f,
        headerLines = listOf(
            TemplateHeaderLine("গণপ্রজাতন্ত্রী বাংলাদেশ সরকার", fontPt = 10.5f, bold = false, spaceAfterPt = 1f),
            TemplateHeaderLine("{{school_name}}", fontPt = 15.5f, bold = true, spaceAfterPt = 2f),
            TemplateHeaderLine("{{school_address}}", fontPt = 10.5f, bold = false, spaceAfterPt = 1f)
        ),
        showPadDivider = true,
        padDividerStyle = ResultSummaryPadLineStyle.DOUBLE,
        padDividerGapBelowPt = 16f,
        titleLines = listOf(
            TemplateHeaderLine("প্রত্যয়ন পত্র", fontPt = 16f, bold = true, underline = true, spaceBeforePt = 6f, spaceAfterPt = 12f)
        ),
        metaRows = listOf(
            TemplateMetaRow(
                items = listOf(
                    TemplateMetaItem("স্মারক নং:", "", TemplateAlign.LEFT, 1f),
                    TemplateMetaItem("তারিখ:", "{{today}}", TemplateAlign.RIGHT, 1f)
                ),
                spaceAfterPt = 14f,
                fontPt = 10.5f
            )
        ),
        introBlocks = listOf(
            TemplateTextBlock(
                text = "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, {{student_name}}, পিতা: {{student_father}}, মাতা: {{student_mother}}, গ্রাম: {{student_village}}, ডাকঘর: {{student_post}}, উপজেলা: {{student_upazila}}, জেলা: {{student_district}} — সে অত্র {{school_name}}-এর {{year}} শিক্ষাবর্ষের {{student_class}} শ্রেণির একজন নিয়মিত শিক্ষার্থী। তাহার শ্রেণি রোল নং {{student_roll}} এবং বিদ্যালয়ের ভর্তি রেজিস্টার অনুযায়ী জন্মতারিখ {{student_dob}}।",
                fontPt = 12f,
                align = TemplateAlign.JUSTIFY,
                lineHeightMult = 1.72f,
                firstLineIndentPt = 28f,
                spaceAfterPt = 14f
            ),
            TemplateTextBlock(
                text = "আমার জানামতে সে শান্ত, ভদ্র ও উন্নত নৈতিক চরিত্রের অধিকারী এবং রাষ্ট্র বা সমাজবিরোধী কোনো কার্যকলাপের সহিত জড়িত নহে। আমি তাহার জীবনের সর্বাঙ্গীণ উন্নতি ও উজ্জ্বল ভবিষ্যৎ কামনা করি।",
                fontPt = 12f,
                align = TemplateAlign.JUSTIFY,
                lineHeightMult = 1.72f,
                firstLineIndentPt = 28f,
                spaceAfterPt = 10f
            )
        ),
        showTable = false,
        dataSource = TemplateDataSource.STUDENTS,
        signatureSlots = listOf(
            TemplateSignatureSlot(
                title = "প্রধান শিক্ষক",
                subtitleLines = listOf("{{head_name}}", "{{school_name}}", "{{school_address}}"),
                useHeadSignatureImage = true,
                align = TemplateAlign.RIGHT,
                fontPt = 10.5f
            )
        ),
        signatureTopGapPt = 84f,
        showPageNumbers = false,
        bnFontId = bnFontId,
        enFontId = enFontId
    )

    fun blankFormStarter(bnFontId: String = "", enFontId: String = ""): SavedTemplate = SavedTemplate(
        id = UUID.randomUUID().toString(),
        name = "নতুন খালি ছক",
        orientation = TemplateOrientation.PORTRAIT,
        headerLines = listOf(
            TemplateHeaderLine("{{school_name}}", fontPt = 14.0f, bold = true, spaceAfterPt = 2f),
            TemplateHeaderLine("{{school_address}}", fontPt = 10.0f, bold = false, spaceAfterPt = 1f)
        ),
        titleLines = listOf(
            TemplateHeaderLine("তথ্য ছক — {{year}} খ্রি.", fontPt = 11.5f, bold = true, spaceAfterPt = 4f)
        ),
        dataSource = TemplateDataSource.CUSTOM_BLANK,
        columns = listOf(
            TemplateColumnDef("c1", "ক্রমিক নং", 0.65f, "serial"),
            TemplateColumnDef("c2", "বিবরণ / নাম", 2.0f, "", TemplateAlign.LEFT),
            TemplateColumnDef("c3", "তথ্য", 1.4f, ""),
            TemplateColumnDef("c4", "মন্তব্য", 1.2f, "")
        ),
        minBlankRows = 12,
        rowHeightPt = 28f,
        signatureSlots = listOf(
            TemplateSignatureSlot(
                title = "প্রধান শিক্ষকের স্বাক্ষর",
                subtitleLines = listOf("{{head_name}}", "{{school_name}}"),
                useHeadSignatureImage = true,
                align = TemplateAlign.RIGHT
            )
        ),
        bnFontId = bnFontId,
        enFontId = enFontId
    )

    fun defaultStarters(bnFontId: String = "", enFontId: String = ""): List<SavedTemplate> = listOf(
        studentRosterStarter(bnFontId, enFontId),
        classSummaryStarter(bnFontId, enFontId),
        certificateStarter(bnFontId, enFontId)
    )
}

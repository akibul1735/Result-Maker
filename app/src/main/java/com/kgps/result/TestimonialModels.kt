package com.kgps.result

import android.graphics.Bitmap
import java.util.Calendar

enum class TestimonialType(
    val labelBn: String,
    val defaultBannerTitle: String,
    val defaultPreset: TestimonialBodyPreset
) {
    PROTTAYONPATRA(
        labelBn = "প্রত্যয়নপত্র",
        defaultBannerTitle = "প্রত্যয়নপত্র",
        defaultPreset = TestimonialBodyPreset.STUDIED_CLASSIC
    ),
    PROSHONGSHAPATRA(
        labelBn = "প্রশংসাপত্র",
        defaultBannerTitle = "প্রশংসাপত্র",
        defaultPreset = TestimonialBodyPreset.PASSED_CHARACTER
    ),
    PRE_PRIMARY_COMPLETION(
        labelBn = "সমাপ্তি প্রত্যয়নপত্র",
        defaultBannerTitle = "প্রাক-প্রাথমিক (৫+ বয়সী) সমাপ্তি\nপ্রত্যয়নপত্র",
        defaultPreset = TestimonialBodyPreset.PRE_PRIMARY_COMPLETION
    )
}

enum class TestimonialBodyPreset(
    val labelBn: String,
    val bodyTemplate: String,
    val defaultClosing: String
) {
    STUDIED_CLASSIC(
        labelBn = "প্রত্যয়নপত্র (অধ্যয়ন করেছে)",
        bodyTemplate = "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে, {{NAME}}, পিতা: {{FATHER}}, মাতা: {{MOTHER}}, জন্মতারিখ: {{DOB}}, রোল নম্বর: {{ROLL}} এই বিদ্যালয়ে {{YEAR}} শিক্ষাবর্ষে {{CLASS}} শ্রেণিতে অধ্যয়ন করেছে। তার স্বভাব চরিত্র ভালো।",
        defaultClosing = "আমি তার সর্বাঙ্গীণ সাফল্য কামনা করি।"
    ),
    PASSED_CHARACTER(
        labelBn = "প্রশংসাপত্র (উত্তীর্ণ ও চরিত্র)",
        bodyTemplate = "এই মর্মে প্রত্যয়ন ও প্রশংসা করা যাচ্ছে যে, {{NAME}}, পিতা: {{FATHER}}, মাতা: {{MOTHER}}, জন্মতারিখ: {{DOB}}, রোল নম্বর: {{ROLL}} এই বিদ্যালয়ে {{YEAR}} শিক্ষাবর্ষে {{CLASS}} শ্রেণিতে অধ্যয়ন করে সাফল্যের সাথে উত্তীর্ণ হয়েছে। অধ্যয়নকালে তার স্বভাব-চরিত্র ভালো ছিল এবং সে বিদ্যালয়ের নিয়ম-শৃঙ্খলা মেনে চলেছে।",
        defaultClosing = "আমি তার সর্বাঙ্গীণ সাফল্য ও উজ্জ্বল ভবিষ্যৎ কামনা করি।"
    ),
    CURRENTLY_STUDYING(
        labelBn = "অধ্যয়নরত প্রত্যয়ন",
        bodyTemplate = "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে, {{NAME}}, পিতা: {{FATHER}}, মাতা: {{MOTHER}}, জন্মতারিখ: {{DOB}}, রোল নম্বর: {{ROLL}} এই বিদ্যালয়ে {{YEAR}} শিক্ষাবর্ষে {{CLASS}} শ্রেণিতে নিয়মিত অধ্যয়নরত আছে। তার স্বভাব চরিত্র ভালো।",
        defaultClosing = "আমি তার সর্বাঙ্গীণ মঙ্গল ও সাফল্য কামনা করি।"
    ),
    PRE_PRIMARY_COMPLETION(
        labelBn = "প্রাক-প্রাথমিক (৫+ বয়সী) সমাপ্তি",
        bodyTemplate = "শিশুর নাম: {{NAME}}, মাতার নাম: {{MOTHER}}, পিতার নাম: {{FATHER}}, অভিভাবকের নাম: {{GUARDIAN}}, রোল নম্বর: {{ROLL}}, শিক্ষাবর্ষ: {{YEAR}}, এই বিদ্যালয়ে এক বছর মেয়াদে প্রাক-প্রাথমিক (৫+ বয়সী) শিক্ষা কার্যক্রমে সফলতার সঙ্গে অংশগ্রহণ করেছে। সে এখন প্রথম শ্রেণিতে ভর্তির জন্য প্রস্তুত।",
        defaultClosing = ""
    ),
    CUSTOM(
        labelBn = "নিজের মতো লিখুন",
        bodyTemplate = "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে, {{NAME}}, পিতা: {{FATHER}}, মাতা: {{MOTHER}}, জন্মতারিখ: {{DOB}}, রোল নম্বর: {{ROLL}} এই বিদ্যালয়ে {{YEAR}} শিক্ষাবর্ষে {{CLASS}} শ্রেণিতে অধ্যয়ন করেছে। তার স্বভাব চরিত্র ভালো।",
        defaultClosing = "আমি তার সর্বাঙ্গীণ সাফল্য কামনা করি।"
    )
}

enum class TestimonialBorderStyle(val labelBn: String) {
    ORNAMENTAL_CLASSIC("ক্লাসিক নকশা"),
    DOUBLE_CLASSIC("ডাবল বর্ডার"),
    SIMPLE_CLEAN("সিম্পল বর্ডার"),
    NONE("বর্ডার নেই")
}

enum class TestimonialSideDesignMode(val labelBn: String) {
    FOUR_CORNERS("৪ কোণায় ডিজাইন"),
    FULL_FRAME("পুরো ফ্রেম/বর্ডার")
}

enum class TestimonialLayoutTemplate(
    val labelBn: String,
    val shortLabelBn: String,
    val subtitleBn: String
) {
    CLASSIC_SCROLL(
        labelBn = "ক্লাসিক (রঙিন / বর্তমান)",
        shortLabelBn = "রঙিন (বর্তমান)",
        subtitleBn = "রিবন ব্যানার ও রঙিন লোগো"
    ),
    CLASSIC_SCROLL_BW(
        labelBn = "ক্লাসিক (সাদা-কালো)",
        shortLabelBn = "সাদা-কালো",
        subtitleBn = "সাদা-কালো লোগো ও প্রিন্ট উপযোগী"
    ),
    MODERN_CORNER_COLOR(
        labelBn = "আধুনিক কর্নার (রঙিন)",
        shortLabelBn = "রঙিন কর্নার",
        subtitleBn = "মেরুন ও সোনালি নকশা"
    ),
    MODERN_CORNER_BW(
        labelBn = "আধুনিক কর্নার (সাদা-কালো)",
        shortLabelBn = "সাদা-কালো",
        subtitleBn = "কম কালিতে প্রিন্ট উপযোগী"
    );

    val isClassic: Boolean
        get() = this == CLASSIC_SCROLL || this == CLASSIC_SCROLL_BW

    val isBw: Boolean
        get() = this == CLASSIC_SCROLL_BW || this == MODERN_CORNER_BW
}

enum class CornerAcademicDisplayStyle(
    val labelBn: String,
    val subtitleBn: String
) {
    COMBINED_DOTS(
        labelBn = "১টি কার্ডে সংক্ষিপ্ত (৫ম · ০১ · ২০২৬)",
        subtitleBn = "শ্রেণি, রোল ও শিক্ষাবর্ষ এক কার্ডে"
    ),
    COMBINED_LABELED(
        labelBn = "১টি কার্ডে লেবেলসহ",
        subtitleBn = "শ্রেণি: ৫ম | রোল: ০১ | বর্ষ: ২০২৬"
    ),
    SPLIT_SECOND_ROW(
        labelBn = "২য় সারিতে আলাদা ৪টি কার্ড",
        subtitleBn = "জন্মতারিখ, শ্রেণি, রোল ও শিক্ষাবর্ষ আলাদা বক্সে"
    ),
    BADGE_BELOW_NAME(
        labelBn = "নামের নিচে ব্যাজ + ৩ কার্ড",
        subtitleBn = "নামের নিচে শ্রেণি/রোল/বর্ষ ব্যাজ ও পিতা/মাতা/জন্ম"
    ),
    SIX_CARDS_GRID(
        labelBn = "৬টি আলাদা কার্ড (২×৩)",
        subtitleBn = "পিতা, মাতা, জন্ম, শ্রেণি, রোল ও বর্ষ আলাদা বক্সে"
    ),
    SIX_CARDS_THREE_COLS(
        labelBn = "৬টি আলাদা কার্ড (৩+৩ সারি)",
        subtitleBn = "উপরে পিতা/মাতা/জন্ম, নিচে শ্রেণি/রোল/বর্ষ"
    ),
    THREE_CARDS_PLUS_STRIP(
        labelBn = "৩টি কার্ড + নিচে একাডেমিক স্ট্রিপ",
        subtitleBn = "পিতা/মাতা/জন্মের নিচে চওড়া শ্রেণি-রোল-বর্ষ কার্ড"
    ),
    SEVEN_CARDS_WITH_SERIAL(
        labelBn = "৭টি কার্ড (সিরিয়াল নম্বরসহ)",
        subtitleBn = "পিতা, মাতা, জন্ম, শ্রেণি, রোল, বর্ষ ও সিরিয়াল"
    ),
    EIGHT_CARDS_FULL(
        labelBn = "৮টি কার্ড (ঠিকানা ও চরিত্রসহ)",
        subtitleBn = "সকল তথ্যের সাথে ঠিকানা ও স্বভাব-চরিত্র কার্ড"
    )
}

enum class TestimonialPageSize(
    val labelBn: String,
    val shortLabelBn: String,
    val widthPt: Int,
    val heightPt: Int
) {
    US_LEGAL("US Legal (১৪×৮.৫ ইঞ্চি)", "US Legal", 1008, 612),
    A4("A4 (১১.৭×৮.৩ ইঞ্চি)", "A4", 842, 595);

    val aspectRatio: Float get() = widthPt.toFloat() / heightPt.toFloat()
}

enum class TestimonialAssetSlot(
    val fileName: String,
    val labelBn: String,
    val stripWhiteBackground: Boolean,
    val maxDimensionPx: Int
) {
    LEFT_LOGO("testimonial_left_logo.png", "বাম লোগো (সিল)", false, 640),
    RIGHT_LOGO("testimonial_right_logo.png", "ডান লোগো (DPE/বিদ্যালয়)", false, 640),
    WATERMARK("testimonial_watermark.png", "জলছাপ লোগো", true, 960),
    SIDE_ORNAMENT("testimonial_side_ornament.png", "পাশের / কর্নার ডিজাইন", true, 1200)
}

data class TestimonialCustomAssets(
    val leftLogo: Bitmap? = null,
    val rightLogo: Bitmap? = null,
    val watermarkLogo: Bitmap? = null,
    val sideOrnament: Bitmap? = null
) {
    fun bitmapFor(slot: TestimonialAssetSlot): Bitmap? = when (slot) {
        TestimonialAssetSlot.LEFT_LOGO -> leftLogo
        TestimonialAssetSlot.RIGHT_LOGO -> rightLogo
        TestimonialAssetSlot.WATERMARK -> watermarkLogo
        TestimonialAssetSlot.SIDE_ORNAMENT -> sideOrnament
    }

    fun withUpdated(slot: TestimonialAssetSlot, bmp: Bitmap?): TestimonialCustomAssets = when (slot) {
        TestimonialAssetSlot.LEFT_LOGO -> copy(leftLogo = bmp)
        TestimonialAssetSlot.RIGHT_LOGO -> copy(rightLogo = bmp)
        TestimonialAssetSlot.WATERMARK -> copy(watermarkLogo = bmp)
        TestimonialAssetSlot.SIDE_ORNAMENT -> copy(sideOrnament = bmp)
    }
}

enum class TestimonialSerialMode(val labelBn: String) {
    SESSION_CLASS_ROLL("সেশন + শ্রেণি + রোল"),
    AUTO_INCREMENT("ক্রমিক নম্বর"),
    BASE_PLUS_ROLL("Prefix + রোল"),
    BLANK("ফাঁকা রাখুন")
}

enum class TestimonialSelectionMode(val labelBn: String) {
    ALL_IN_RANGE("তালিকা অনুযায়ী"),
    SINGLE_STUDENT("একজন শিক্ষার্থী"),
    BLANK_ONLY("শুধুমাত্র ফাঁকা")
}

data class TestimonialStudentOverride(
    val fatherName: String = "",
    val motherName: String = "",
    val guardianName: String = "",
    val dob: String = ""
)

data class TestimonialConfig(
    val selectedClass: Int = 5,
    val selectedClasses: List<Int> = emptyList(),
    val selectionMode: TestimonialSelectionMode = TestimonialSelectionMode.ALL_IN_RANGE,
    val singleStudentId: String = "",
    val rollOrder: SeatPlanRollOrder = SeatPlanRollOrder.DESCENDING,
    val rollFrom: Int? = null,
    val rollTo: Int? = null,
    val extraBlankCount: Int = 0,
    val testimonialType: TestimonialType = TestimonialType.PROTTAYONPATRA,
    val customBannerTitle: String = "",
    val bodyPreset: TestimonialBodyPreset = TestimonialBodyPreset.STUDIED_CLASSIC,
    val customBodyTemplate: String = "",
    val customClosingLine: String = "",
    val issueDate: String = "",
    val sessionYear: String = "",
    val establishedYear: String = "",
    val customSchoolName: String = "",
    val customSchoolAddress: String = "",
    val customSignPlace: String = "",
    val showGovtHeader: Boolean = true,
    val govtLine1: String = "গণপ্রজাতন্ত্রী বাংলাদেশ সরকার",
    val govtLine2: String = "প্রাথমিক শিক্ষা অধিদপ্তর",
    val govtLine3: String = "প্রাথমিক ও গণশিক্ষা মন্ত্রণালয়",
    val showGovtSeal: Boolean = true,
    val showDpeLogo: Boolean = true,
    val showWatermark: Boolean = true,
    val showCounterfoil: Boolean = true,
    val layoutTemplate: TestimonialLayoutTemplate = TestimonialLayoutTemplate.CLASSIC_SCROLL,
    val cornerAcademicStyle: CornerAcademicDisplayStyle = CornerAcademicDisplayStyle.COMBINED_DOTS,
    val borderStyle: TestimonialBorderStyle = TestimonialBorderStyle.ORNAMENTAL_CLASSIC,
    val sideDesignMode: TestimonialSideDesignMode = TestimonialSideDesignMode.FOUR_CORNERS,
    val sideDesignSizePt: Float = 88f,
    val logoSizePt: Float = 52f,
    val logoCenterPullPt: Float = 26f,
    val logoOffsetYPt: Float = 2f,
    val watermarkAlpha: Float = 0.11f,
    val watermarkOffsetYPt: Float = -18f,
    val watermarkScale: Float = 1.0f,
    val watermarkStretchX: Float = 1.0f,
    val watermarkStretchY: Float = 1.0f,
    val watermarkUseRightLogo: Boolean = true,
    val bodyTopGapPt: Float = 52f,
    val schoolFontPt: Float = 18.8f,
    val bannerFontPt: Float = 20.5f,
    val govtHeaderFontPt: Float = 12.0f,
    val addressFontPt: Float = 12.0f,
    val serialFontPt: Float = 12.0f,
    val dateFontPt: Float = 12.0f,
    val bodyFontPt: Float = 12.0f,
    val signatureTextFontPt: Float = 12.0f,
    val counterfoilSchoolFontPt: Float = 10.5f,
    val counterfoilBannerFontPt: Float = 11.2f,
    val counterfoilBodyFontPt: Float = 9.0f,
    val serialMode: TestimonialSerialMode = TestimonialSerialMode.SESSION_CLASS_ROLL,
    val serialStartOrPrefix: String = "২০২৬৫",
    val padRollTwoDigits: Boolean = true,
    val numeralMode: SeatPlanNumeralMode = SeatPlanNumeralMode.BENGALI,
    val bnFontId: String = "noto_serif",
    val enFontId: String = "times_new_roman",
    val pageSize: TestimonialPageSize = TestimonialPageSize.US_LEGAL,
    val marginInches: Float = 0.125f,
    val useBindingMargin: Boolean = true,
    val leftBindingMarginInches: Float = 1.00f,
    val headTeacherName: String = "",
    val headTeacherTitle: String = "প্রধান শিক্ষক",
    val boldSignatureText: Boolean = false,
    val showSignatureLine: Boolean = true,
    val showSignatureImage: Boolean = true,
    val signatureScale: Float = 1.0f,
    val signatureHorizontalInsetPt: Float = 48f,
    val signatureLabelToLineGapPt: Float = 4.2f,
    val signatureLineToImageGapPt: Float = 4.8f,
    val textBoldnessLevel: Float = 0.0f,
    val boldGovtAndAddress: Boolean = false,
    val boldBodyText: Boolean = false,
    val boldFieldValues: Boolean = false,
    val boldCounterfoilText: Boolean = false,
    val showTopMetaRow: Boolean = true,
    val showClassTeacherSignature: Boolean = false,
    val classTeacherName: String = "",
    val classTeacherTitle: String = "শ্রেণি শিক্ষক",
    val showSignatureDateLine: Boolean = false,
    val showSchoolNameInSignature: Boolean = true,
    val showSchoolAddressInSignature: Boolean = true,
    val motherFieldKeyHint: String = "",
    val guardianFieldKeyHint: String = "",
    val dobFieldKeyHint: String = ""
) {
    val showSchoolInSignature: Boolean
        get() = showSchoolNameInSignature || showSchoolAddressInSignature
    val isCompletionMode: Boolean
        get() = testimonialType == TestimonialType.PRE_PRIMARY_COMPLETION

    val resolvedSelectedClasses: List<Int>
        get() = if (selectedClasses.isNotEmpty()) selectedClasses.distinct() else listOf(selectedClass)

    val safeMarginInches: Float get() = marginInches.coerceIn(0.125f, 2.00f)
    val safeMarginPt: Float get() = safeMarginInches * 72f
    val safeLeftBindingMarginInches: Float get() = leftBindingMarginInches.coerceIn(0.50f, 2.00f)
    val safeLeftBindingMarginPt: Float get() = safeLeftBindingMarginInches * 72f
    val effectiveLeftMarginPt: Float
        get() = if (useBindingMargin) kotlin.math.max(safeMarginPt, safeLeftBindingMarginPt) else safeMarginPt
    val safeSignatureScale: Float get() = signatureScale.coerceIn(0.35f, 2.5f)
    val safeSignatureHorizontalInsetPt: Float get() = signatureHorizontalInsetPt.coerceIn(0f, 140f)
    val safeSignatureLabelToLineGapPt: Float get() = signatureLabelToLineGapPt.coerceIn(0f, 24f)
    val safeSignatureLineToImageGapPt: Float get() = signatureLineToImageGapPt.coerceIn(0f, 24f)
    val safeTextBoldnessLevel: Float get() = textBoldnessLevel.coerceIn(0f, 1.0f)
    val safeSideDesignSizePt: Float get() = sideDesignSizePt.coerceIn(48f, 160f)
    val safeLogoSizePt: Float get() = logoSizePt.coerceIn(34f, 80f)
    val safeLogoCenterPullPt: Float get() = logoCenterPullPt.coerceIn(0f, 110f)
    val safeLogoOffsetYPt: Float get() = logoOffsetYPt.coerceIn(-16f, 40f)
    val safeWatermarkAlpha: Float get() = watermarkAlpha.coerceIn(0.04f, 0.30f)
    val safeWatermarkOffsetYPt: Float get() = watermarkOffsetYPt.coerceIn(-110f, 90f)
    val safeWatermarkScale: Float get() = watermarkScale.coerceIn(0.45f, 1.80f)
    val safeWatermarkStretchX: Float get() = watermarkStretchX.coerceIn(0.50f, 1.80f)
    val safeWatermarkStretchY: Float get() = watermarkStretchY.coerceIn(0.50f, 1.80f)
    val safeBodyTopGapPt: Float get() = bodyTopGapPt.coerceIn(22f, 130f)
    val safeSchoolFontPt: Float get() = schoolFontPt.coerceIn(11f, 28f)
    val safeBannerFontPt: Float get() = bannerFontPt.coerceIn(12f, 28f)
    val safeGovtHeaderFontPt: Float get() = govtHeaderFontPt.coerceIn(7f, 18f)
    val safeAddressFontPt: Float get() = addressFontPt.coerceIn(7f, 18f)
    val safeSerialFontPt: Float get() = serialFontPt.coerceIn(7f, 18f)
    val safeDateFontPt: Float get() = dateFontPt.coerceIn(7f, 18f)
    val safeBodyFontPt: Float get() = bodyFontPt.coerceIn(8f, 18f)
    val safeSignatureTextFontPt: Float get() = signatureTextFontPt.coerceIn(7f, 18f)
    val safeCounterfoilSchoolFontPt: Float get() = counterfoilSchoolFontPt.coerceIn(7f, 16f)
    val safeCounterfoilBannerFontPt: Float get() = counterfoilBannerFontPt.coerceIn(7f, 16f)
    val safeCounterfoilBodyFontPt: Float get() = counterfoilBodyFontPt.coerceIn(6.5f, 13.5f)
}

data class TestimonialItem(
    val studentId: String,
    val studentName: String,
    val fatherName: String,
    val motherName: String,
    val guardianName: String = "",
    val dateOfBirth: String,
    val cls: Int,
    val roll: Int?,
    val serialText: String,
    val sessionYear: String,
    val isBlank: Boolean = false,
    val studentAddress: String = ""
)

data class TestimonialPageSpec(
    val pageNumber: Int,
    val totalPages: Int,
    val item: TestimonialItem,
    val config: TestimonialConfig
)

sealed interface TestimonialBodyToken {
    data class Plain(val text: String) : TestimonialBodyToken
    data class Field(val value: String, val minWidthPt: Float) : TestimonialBodyToken
}

object TestimonialPlanner {

    private val MOTHER_KEYWORDS = listOf("মাতা", "মায়ের", "মায়ের", "mother")
    private val FATHER_KEYWORDS = listOf("পিতা", "বাবা", "father", "guardian")
    private val GUARDIAN_KEYWORDS = listOf("অভিভাবক", "local_guardian", "local guardian", "guardian")
    private val DOB_KEYWORDS = listOf("জন্ম", "dob", "birth")

    fun findPrePrimaryClassId(settings: Settings, allowedClassIds: List<Int>): Int? {
        return activeSchoolClasses(settings).firstOrNull { cDef ->
            cDef.id in allowedClassIds && isPrePrimaryName(cDef.nameBn, cDef.shortBn)
        }?.id
    }

    fun defaultCompletionConfig(
        base: TestimonialConfig,
        settings: Settings,
        allowedClassIds: List<Int> = activeClassIds(settings)
    ): TestimonialConfig {
        val preCls = findPrePrimaryClassId(settings, allowedClassIds)
            ?: base.selectedClass.takeIf { it in allowedClassIds }
            ?: allowedClassIds.firstOrNull()
            ?: base.selectedClass
        return base.copy(
            selectedClass = preCls,
            selectedClasses = listOf(preCls),
            rollFrom = null,
            rollTo = null,
            extraBlankCount = 0,
            testimonialType = TestimonialType.PRE_PRIMARY_COMPLETION,
            customBannerTitle = "",
            bodyPreset = TestimonialBodyPreset.PRE_PRIMARY_COMPLETION,
            customBodyTemplate = "",
            customClosingLine = "",
            showCounterfoil = false,
            showTopMetaRow = false,
            showClassTeacherSignature = true,
            classTeacherTitle = "শ্রেণি শিক্ষক",
            headTeacherTitle = "প্রধান শিক্ষক",
            showSignatureDateLine = true,
            showSchoolNameInSignature = false,
            showSchoolAddressInSignature = false,
            bodyTopGapPt = 36f,
            marginInches = 0.25f,
            useBindingMargin = false,
            leftBindingMarginInches = 0.50f
        )
    }

    fun resolveClassTeacherDisplayName(
        cfg: TestimonialConfig,
        settings: Settings,
        itemCls: Int
    ): String = cfg.classTeacherName.trim().ifBlank { settings.teachers[itemCls]?.trim().orEmpty() }

    fun resolveClassTeacherFooterLines(
        cfg: TestimonialConfig,
        settings: Settings,
        itemCls: Int,
        fallbackClassTeacherTitle: String = ""
    ): List<String> {
        if (!cfg.showClassTeacherSignature) return emptyList()
        val ctName = resolveClassTeacherDisplayName(cfg, settings, itemCls)
        val rawTitle = cfg.classTeacherTitle.trim()
        val customFallback = fallbackClassTeacherTitle.trim()
        val ctRole = when {
            rawTitle.isBlank() -> customFallback.ifBlank { "শ্রেণি শিক্ষক" }
            rawTitle == "শ্রেণি শিক্ষক" && customFallback.isNotBlank() -> customFallback
            else -> rawTitle
        }
        return buildList {
            if (cfg.showSignatureDateLine) {
                add("স্বাক্ষর ও তারিখ")
            }
            add(ctRole)
            if (ctName.isNotEmpty()) {
                add(ctName)
            }
        }
    }

    fun resolveHeadTeacherFooterLines(
        cfg: TestimonialConfig,
        schoolName: String,
        signPlace: String,
        fallbackHeadTeacherName: String = "",
        fallbackHeadTeacherTitle: String = ""
    ): List<String> {
        val htName = cfg.headTeacherName.trim().ifBlank { fallbackHeadTeacherName.trim() }
        val rawTitle = cfg.headTeacherTitle.trim()
        val customFallback = fallbackHeadTeacherTitle.trim()
        val htRole = when {
            rawTitle.isBlank() -> customFallback.ifBlank { "প্রধান শিক্ষক" }
            rawTitle == "প্রধান শিক্ষক" && customFallback.isNotBlank() -> customFallback
            else -> rawTitle
        }
        return buildList {
            if (cfg.showSignatureDateLine) {
                add("স্বাক্ষর ও তারিখ")
            }
            add(htRole)
            if (htName.isNotEmpty()) {
                add(htName)
            }
            if (cfg.showSchoolNameInSignature && schoolName.isNotBlank()) {
                add(schoolName)
            }
            if (cfg.showSchoolAddressInSignature && signPlace.isNotBlank()) {
                add(signPlace)
            }
        }
    }

    fun todayBanglaDateString(mode: SeatPlanNumeralMode = SeatPlanNumeralMode.BENGALI): String {
        val cal = Calendar.getInstance()
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val y = cal.get(Calendar.YEAR).toString()
        val formatted = "$d/$m/$y খ্রি."
        return formatDigits(formatted, mode)
    }

    fun formatDigits(raw: String, mode: SeatPlanNumeralMode): String = when (mode) {
        SeatPlanNumeralMode.BENGALI -> bn(raw)
        SeatPlanNumeralMode.ENGLISH -> fromBn(raw)
    }

    fun formatRoll(roll: Int?, cfg: TestimonialConfig): String {
        if (roll == null || roll <= 0) return ""
        val base = if (cfg.padRollTwoDigits) roll.toString().padStart(2, '0') else roll.toString()
        return formatDigits(base, cfg.numeralMode)
    }

    fun resolvedBannerTitle(cfg: TestimonialConfig): String =
        cfg.customBannerTitle.trim().ifBlank { cfg.testimonialType.defaultBannerTitle }

    fun resolvedSchoolName(cfg: TestimonialConfig, settings: Settings): String =
        cfg.customSchoolName.trim().ifBlank {
            settings.school.trim().ifBlank { "প্রাথমিক বিদ্যালয়" }
        }

    fun resolvedSchoolAddress(cfg: TestimonialConfig, settings: Settings, students: List<Student>): String {
        val custom = cfg.customSchoolAddress.trim()
        if (custom.isNotEmpty()) return custom
        val fromSettings = settings.schoolAddress.trim()
        if (fromSettings.isNotEmpty()) return fromSettings
        val sample = students.firstOrNull { it.upazila.isNotBlank() || it.district.isNotBlank() }
        val upazila = sample?.upazila?.trim().orEmpty()
        val district = sample?.district?.trim().orEmpty()
        return when {
            upazila.isNotEmpty() && district.isNotEmpty() -> "উপজেলা: $upazila, জেলা: $district।"
            upazila.isNotEmpty() -> "উপজেলা: $upazila"
            district.isNotEmpty() -> "জেলা: $district"
            else -> ""
        }
    }

    fun resolvedSignPlace(cfg: TestimonialConfig, settings: Settings, students: List<Student>): String {
        val custom = cfg.customSignPlace.trim()
        if (custom.isNotEmpty()) return custom
        val sample = students.firstOrNull { it.upazila.isNotBlank() || it.district.isNotBlank() }
        val upazila = sample?.upazila?.trim().orEmpty()
        val district = sample?.district?.trim().orEmpty()
        if (upazila.isNotEmpty() && district.isNotEmpty()) {
            return "$upazila, $district।"
        }
        return resolvedSchoolAddress(cfg, settings, students)
    }

    fun resolvedIssueDate(cfg: TestimonialConfig): String {
        val raw = cfg.issueDate.trim().ifBlank { todayBanglaDateString(cfg.numeralMode) }
        return formatDigits(raw, cfg.numeralMode)
    }

    fun resolvedSessionYear(cfg: TestimonialConfig, settings: Settings): String {
        val raw = cfg.sessionYear.trim().ifBlank { settings.year.trim().ifBlank { "২০২৬" } }
        return formatDigits(raw, cfg.numeralMode)
    }

    fun resolvedBodyTemplate(cfg: TestimonialConfig): String =
        if (cfg.bodyPreset == TestimonialBodyPreset.CUSTOM && cfg.customBodyTemplate.isNotBlank()) {
            cfg.customBodyTemplate
        } else {
            cfg.bodyPreset.bodyTemplate
        }

    fun resolvedClosingLine(cfg: TestimonialConfig): String =
        cfg.customClosingLine.trim().ifBlank { cfg.bodyPreset.defaultClosing }

    fun resolvedCornerIntroLine(cfg: TestimonialConfig): String = when {
        cfg.isCompletionMode || cfg.bodyPreset == TestimonialBodyPreset.PRE_PRIMARY_COMPLETION ->
            "শিশুর নাম"
        cfg.bodyPreset == TestimonialBodyPreset.PASSED_CHARACTER ->
            "এই মর্মে প্রত্যয়ন ও প্রশংসা করা যাচ্ছে যে,"
        else ->
            "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে,"
    }

    fun resolvedCornerRemarkLine(
        cfg: TestimonialConfig,
        item: TestimonialItem,
        settings: Settings
    ): String {
        return when (cfg.bodyPreset) {
            TestimonialBodyPreset.PASSED_CHARACTER ->
                "এই বিদ্যালয়ে অধ্যয়ন করে সাফল্যের সাথে উত্তীর্ণ হয়েছে। অধ্যয়নকালে তার স্বভাব-চরিত্র ভালো ছিল এবং সে বিদ্যালয়ের নিয়ম-শৃঙ্খলা মেনে চলেছে।"
            TestimonialBodyPreset.STUDIED_CLASSIC ->
                "এই বিদ্যালয়ে অধ্যয়ন করেছে। তার স্বভাব চরিত্র ভালো।"
            TestimonialBodyPreset.CURRENTLY_STUDYING ->
                "এই বিদ্যালয়ে নিয়মিত অধ্যয়নরত আছে। তার স্বভাব চরিত্র ভালো।"
            TestimonialBodyPreset.PRE_PRIMARY_COMPLETION ->
                "এই বিদ্যালয়ে এক বছর মেয়াদে প্রাক-প্রাথমিক (৫+ বয়সী) শিক্ষা কার্যক্রমে সফলতার সঙ্গে অংশগ্রহণ করেছে। সে এখন প্রথম শ্রেণিতে ভর্তির জন্য প্রস্তুত।"
            TestimonialBodyPreset.CUSTOM -> {
                val custom = cfg.customBodyTemplate.trim()
                if (custom.isBlank() || custom == TestimonialBodyPreset.CUSTOM.bodyTemplate.trim()) {
                    "এই বিদ্যালয়ে অধ্যয়ন করেছে। তার স্বভাব চরিত্র ভালো।"
                } else {
                    val classLabel = classShortBn(item.cls, settings).ifBlank { classNameBn(item.cls, settings) }
                    val rollLabel = if (item.isBlank) "......" else formatRoll(item.roll, cfg)
                    val yearLabel = if (item.isBlank) "......" else item.sessionYear
                    custom
                        .replace("{{NAME}}", item.studentName.ifBlank { "................" })
                        .replace("{{FATHER}}", item.fatherName.ifBlank { "................" })
                        .replace("{{MOTHER}}", item.motherName.ifBlank { "................" })
                        .replace("{{GUARDIAN}}", item.guardianName.ifBlank { "................" })
                        .replace("{{DOB}}", item.dateOfBirth.ifBlank { "............" })
                        .replace("{{ROLL}}", rollLabel)
                        .replace("{{YEAR}}", yearLabel)
                        .replace("{{CLASS}}", classLabel)
                }
            }
        }
    }

    fun findCustomFieldKey(
        settings: Settings,
        hintKey: String,
        keywords: List<String>
    ): String? {
        if (hintKey.isNotBlank() && settings.customFields.any { it.key == hintKey }) {
            return hintKey
        }
        return settings.customFields.firstOrNull { cf ->
            val labelLower = cf.label.lowercase()
            val keyLower = cf.key.lowercase()
            keywords.any { kw -> labelLower.contains(kw) || keyLower.contains(kw) }
        }?.key
    }

    private fun resolveExtraByKeywords(
        student: Student,
        settings: Settings,
        hintKey: String,
        keywords: List<String>
    ): String {
        if (hintKey.isNotBlank()) {
            val v = student.x[hintKey]?.trim().orEmpty()
            if (v.isNotEmpty()) return v
        }
        settings.customFields.forEach { cf ->
            val labelLower = cf.label.lowercase()
            val keyLower = cf.key.lowercase()
            if (keywords.any { kw -> labelLower.contains(kw) || keyLower.contains(kw) }) {
                val v = student.x[cf.key]?.trim().orEmpty()
                if (v.isNotEmpty()) return v
            }
        }
        student.x.entries.forEach { (k, v) ->
            val keyLower = k.lowercase()
            if (keywords.any { kw -> keyLower.contains(kw) } && v.trim().isNotEmpty()) {
                return v.trim()
            }
        }
        return ""
    }

    fun resolveFatherName(
        student: Student,
        settings: Settings,
        override: TestimonialStudentOverride? = null
    ): String {
        val ov = override?.fatherName?.trim().orEmpty()
        if (ov.isNotEmpty()) return ov
        val direct = student.guardian.trim()
        if (direct.isNotEmpty()) return direct
        return resolveExtraByKeywords(student, settings, "", FATHER_KEYWORDS)
    }

    fun resolveMotherName(
        student: Student,
        settings: Settings,
        hintKey: String = "",
        override: TestimonialStudentOverride? = null
    ): String {
        val ov = override?.motherName?.trim().orEmpty()
        if (ov.isNotEmpty()) return ov
        val direct = student.x[X_KEY_MOTHER]?.trim().orEmpty()
        if (direct.isNotEmpty()) return direct
        val fromKeywords = resolveExtraByKeywords(student, settings, hintKey, MOTHER_KEYWORDS)
        if (fromKeywords.isNotEmpty()) return fromKeywords
        return StudentProfileHelper.resolveMotherName(student, settings)
    }

    fun resolveGuardianName(
        student: Student,
        settings: Settings,
        hintKey: String = "",
        override: TestimonialStudentOverride? = null
    ): String {
        val ov = override?.guardianName?.trim().orEmpty()
        if (ov.isNotEmpty()) return ov
        if (hintKey.isNotBlank()) {
            val hinted = student.x[hintKey]?.trim().orEmpty()
            if (hinted.isNotEmpty()) return hinted
        }
        settings.customFields.forEach { cf ->
            val labelLower = cf.label.lowercase()
            val keyLower = cf.key.lowercase()
            val isFatherOnly = labelLower.contains("পিতা") || keyLower.contains("father")
            if (!isFatherOnly && GUARDIAN_KEYWORDS.any { kw -> labelLower.contains(kw) || keyLower.contains(kw) }) {
                val v = student.x[cf.key]?.trim().orEmpty()
                if (v.isNotEmpty()) return v
            }
        }
        student.x.entries.forEach { (k, v) ->
            val keyLower = k.lowercase()
            val isFatherOnly = keyLower.contains("father")
            if (!isFatherOnly && GUARDIAN_KEYWORDS.any { kw -> keyLower.contains(kw) } && v.trim().isNotEmpty()) {
                return v.trim()
            }
        }
        return student.guardian.trim()
    }

    fun resolveDob(
        student: Student,
        settings: Settings,
        hintKey: String = "",
        mode: SeatPlanNumeralMode = SeatPlanNumeralMode.BENGALI,
        override: TestimonialStudentOverride? = null
    ): String {
        val ov = override?.dob?.trim().orEmpty()
        val raw = if (ov.isNotEmpty()) ov else {
            val direct = student.x[X_KEY_DOB]?.trim().orEmpty()
            if (direct.isNotEmpty()) direct else resolveExtraByKeywords(student, settings, hintKey, DOB_KEYWORDS)
        }
        if (raw.isBlank()) return ""
        val withSuffix = if (raw.contains("খ্রি") || raw.contains("AD", ignoreCase = true)) {
            raw
        } else if (mode == SeatPlanNumeralMode.BENGALI) {
            "$raw খ্রি."
        } else {
            raw
        }
        return formatDigits(withSuffix, mode)
    }

    fun resolveStudentAddress(student: Student): String {
        val parts = buildList {
            student.village.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
            student.post.trim().takeIf { it.isNotEmpty() && it !in this }?.let { add(it) }
            student.upazila.trim().takeIf { it.isNotEmpty() && it !in this }?.let { add(it) }
            student.district.trim().takeIf { it.isNotEmpty() && it !in this }?.let { add(it) }
        }
        return parts.joinToString(", ")
    }

    fun resolveSerial(
        indexZeroBased: Int,
        roll: Int?,
        cfg: TestimonialConfig,
        cls: Int = cfg.selectedClass,
        sessionYear: String = cfg.sessionYear
    ): String {
        val rawBase = fromBn(cfg.serialStartOrPrefix.trim()).filter { it.isDigit() }
        val result = when (cfg.serialMode) {
            TestimonialSerialMode.BLANK -> ""
            TestimonialSerialMode.SESSION_CLASS_ROLL -> {
                if (roll == null || roll <= 0) {
                    ""
                } else {
                    val yrDigits = fromBn(sessionYear.trim()).filter { it.isDigit() }.ifBlank { "2026" }
                    val clsDigits = cls.coerceAtLeast(1).toString()
                    val rStr = if (cfg.padRollTwoDigits) roll.toString().padStart(2, '0') else roll.toString()
                    "$yrDigits$clsDigits$rStr"
                }
            }
            TestimonialSerialMode.AUTO_INCREMENT -> {
                val startNum = rawBase.toLongOrNull() ?: 2026001L
                val valNum = startNum + indexZeroBased
                val padded = if (rawBase.length > valNum.toString().length) {
                    valNum.toString().padStart(rawBase.length, '0')
                } else {
                    valNum.toString()
                }
                padded
            }
            TestimonialSerialMode.BASE_PLUS_ROLL -> {
                val prefix = rawBase.ifBlank { "20265" }
                if (roll == null || roll <= 0) {
                    ""
                } else {
                    val rStr = if (cfg.padRollTwoDigits) roll.toString().padStart(2, '0') else roll.toString()
                    "$prefix$rStr"
                }
            }
        }
        return if (result.isBlank()) "" else formatDigits(result, cfg.numeralMode)
    }

    fun parseBodyTokens(
        item: TestimonialItem,
        cfg: TestimonialConfig,
        settings: Settings
    ): List<TestimonialBodyToken> {
        val template = resolvedBodyTemplate(cfg)
        val classLabel = classShortBn(item.cls, settings).ifBlank { classNameBn(item.cls, settings) }
        val formattedRoll = if (item.isBlank) "" else formatRoll(item.roll, cfg)
        val yearLabel = if (item.isBlank) "" else item.sessionYear

        val replacements = mapOf(
            "{{NAME}}" to (item.studentName to 210f),
            "{{FATHER}}" to (item.fatherName to 210f),
            "{{MOTHER}}" to (item.motherName to 210f),
            "{{GUARDIAN}}" to (item.guardianName to 205f),
            "{{DOB}}" to (item.dateOfBirth to 118f),
            "{{ROLL}}" to (formattedRoll to 62f),
            "{{YEAR}}" to (yearLabel to 78f),
            "{{CLASS}}" to (classLabel to 66f)
        )

        val pattern = Regex("\\{\\{(NAME|FATHER|MOTHER|GUARDIAN|DOB|ROLL|YEAR|CLASS)\\}\\}")
        val tokens = mutableListOf<TestimonialBodyToken>()
        var cursor = 0
        pattern.findAll(template).forEach { match ->
            if (match.range.first > cursor) {
                val plain = template.substring(cursor, match.range.first)
                if (plain.isNotEmpty()) tokens.add(TestimonialBodyToken.Plain(plain))
            }
            val (fieldVal, minW) = replacements[match.value] ?: ("" to 80f)
            tokens.add(TestimonialBodyToken.Field(value = fieldVal, minWidthPt = minW))
            cursor = match.range.last + 1
        }
        if (cursor < template.length) {
            val tail = template.substring(cursor)
            if (tail.isNotEmpty()) tokens.add(TestimonialBodyToken.Plain(tail))
        }
        return tokens
    }

    fun buildPages(
        students: List<Student>,
        settings: Settings,
        config: TestimonialConfig,
        overrides: Map<String, TestimonialStudentOverride> = emptyMap(),
        allowedClassIds: List<Int> = activeClassIds(settings),
        serialOffset: Int = 0
    ): List<TestimonialPageSpec> {
        val cls = config.selectedClass.takeIf { it in allowedClassIds }
            ?: allowedClassIds.firstOrNull()
            ?: return emptyList()

        val sessionYear = resolvedSessionYear(config, settings)
        val items = mutableListOf<TestimonialItem>()

        when (config.selectionMode) {
            TestimonialSelectionMode.BLANK_ONLY -> {
                val blankCount = config.extraBlankCount.coerceIn(1, 100)
                repeat(blankCount) { bIdx ->
                    items.add(
                        TestimonialItem(
                            studentId = "blank_only_${cls}_$bIdx",
                            studentName = "",
                            fatherName = "",
                            motherName = "",
                            dateOfBirth = "",
                            cls = cls,
                            roll = null,
                            serialText = resolveSerial(serialOffset + bIdx, null, config, cls = cls, sessionYear = sessionYear),
                            sessionYear = sessionYear,
                            isBlank = true
                        )
                    )
                }
            }
            TestimonialSelectionMode.SINGLE_STUDENT -> {
                val allowedPool = students.filter { it.cls in allowedClassIds }
                val targetStudent = allowedPool.firstOrNull { it.id == config.singleStudentId }
                    ?: allowedPool.filter { it.cls == cls }.minWithOrNull(compareBy<Student> { it.roll }.thenBy { it.name })
                    ?: allowedPool.minWithOrNull(compareBy<Student> { classSortOrder(it.cls, settings) }.thenBy { it.roll }.thenBy { it.name })
                if (targetStudent != null) {
                    val ov = overrides[targetStudent.id]
                    items.add(
                        TestimonialItem(
                            studentId = targetStudent.id,
                            studentName = targetStudent.name.ifBlank { "(নাম নেই)" },
                            fatherName = resolveFatherName(targetStudent, settings, ov),
                            motherName = resolveMotherName(targetStudent, settings, config.motherFieldKeyHint, ov),
                            guardianName = resolveGuardianName(targetStudent, settings, config.guardianFieldKeyHint, ov),
                            dateOfBirth = resolveDob(targetStudent, settings, config.dobFieldKeyHint, config.numeralMode, ov),
                            cls = targetStudent.cls,
                            roll = targetStudent.roll,
                            serialText = resolveSerial(serialOffset, targetStudent.roll, config, cls = targetStudent.cls, sessionYear = sessionYear),
                            sessionYear = sessionYear,
                            isBlank = false,
                            studentAddress = resolveStudentAddress(targetStudent)
                        )
                    )
                }
                val extraBlanks = config.extraBlankCount.coerceIn(0, 100)
                repeat(extraBlanks) { bIdx ->
                    val bCls = targetStudent?.cls ?: cls
                    items.add(
                        TestimonialItem(
                            studentId = "blank_single_${bCls}_$bIdx",
                            studentName = "",
                            fatherName = "",
                            motherName = "",
                            dateOfBirth = "",
                            cls = bCls,
                            roll = null,
                            serialText = resolveSerial(serialOffset + items.size, null, config, cls = bCls, sessionYear = sessionYear),
                            sessionYear = sessionYear,
                            isBlank = true
                        )
                    )
                }
            }
            TestimonialSelectionMode.ALL_IN_RANGE -> {
                val minRoll = config.rollFrom?.coerceAtLeast(1)
                val maxRoll = config.rollTo?.coerceAtLeast(1)
                val filtered = students.filter { st ->
                    st.cls == cls &&
                        (minRoll == null || st.roll >= minRoll) &&
                        (maxRoll == null || st.roll <= maxRoll)
                }
                val ordered = when (config.rollOrder) {
                    SeatPlanRollOrder.DESCENDING -> filtered.sortedWith(compareByDescending<Student> { it.roll }.thenBy { it.name })
                    SeatPlanRollOrder.ASCENDING -> filtered.sortedWith(compareBy<Student> { it.roll }.thenBy { it.name })
                }

                ordered.forEachIndexed { idx, st ->
                    val ov = overrides[st.id]
                    items.add(
                        TestimonialItem(
                            studentId = st.id,
                            studentName = st.name.ifBlank { "(নাম নেই)" },
                            fatherName = resolveFatherName(st, settings, ov),
                            motherName = resolveMotherName(st, settings, config.motherFieldKeyHint, ov),
                            guardianName = resolveGuardianName(st, settings, config.guardianFieldKeyHint, ov),
                            dateOfBirth = resolveDob(st, settings, config.dobFieldKeyHint, config.numeralMode, ov),
                            cls = st.cls,
                            roll = st.roll,
                            serialText = resolveSerial(serialOffset + idx, st.roll, config, cls = st.cls, sessionYear = sessionYear),
                            sessionYear = sessionYear,
                            isBlank = false,
                            studentAddress = resolveStudentAddress(st)
                        )
                    )
                }

                val blankCount = config.extraBlankCount.coerceIn(0, 100)
                repeat(blankCount) { bIdx ->
                    items.add(
                        TestimonialItem(
                            studentId = "blank_${cls}_$bIdx",
                            studentName = "",
                            fatherName = "",
                            motherName = "",
                            dateOfBirth = "",
                            cls = cls,
                            roll = null,
                            serialText = resolveSerial(serialOffset + ordered.size + bIdx, null, config, cls = cls, sessionYear = sessionYear),
                            sessionYear = sessionYear,
                            isBlank = true
                        )
                    )
                }
            }
        }

        if (items.isEmpty()) return emptyList()
        val total = items.size
        return items.mapIndexed { idx, item ->
            TestimonialPageSpec(
                pageNumber = idx + 1,
                totalPages = total,
                item = item,
                config = config
            )
        }
    }

    fun buildMultiClassPages(
        students: List<Student>,
        settings: Settings,
        baseConfig: TestimonialConfig,
        selectedClasses: List<Int>,
        overrides: Map<String, TestimonialStudentOverride> = emptyMap(),
        allowedClassIds: List<Int> = activeClassIds(settings)
    ): List<TestimonialPageSpec> {
        if (baseConfig.selectionMode != TestimonialSelectionMode.ALL_IN_RANGE) {
            return buildPages(
                students = students,
                settings = settings,
                config = baseConfig,
                overrides = overrides,
                allowedClassIds = allowedClassIds,
                serialOffset = 0
            )
        }

        val orderedClasses = allowedClassIds.filter { it in selectedClasses }.ifEmpty {
            selectedClasses.filter { it in allowedClassIds }.distinct()
        }
        if (orderedClasses.isEmpty()) return emptyList()

        val combined = mutableListOf<TestimonialPageSpec>()
        orderedClasses.forEach { cls ->
            val clsConfig = baseConfig.copy(selectedClass = cls)
            val clsPages = buildPages(
                students = students,
                settings = settings,
                config = clsConfig,
                overrides = overrides,
                allowedClassIds = allowedClassIds,
                serialOffset = combined.size
            )
            combined.addAll(clsPages)
        }

        val total = combined.size
        if (total == 0) return emptyList()
        return combined.mapIndexed { idx, page ->
            page.copy(pageNumber = idx + 1, totalPages = total)
        }
    }
}

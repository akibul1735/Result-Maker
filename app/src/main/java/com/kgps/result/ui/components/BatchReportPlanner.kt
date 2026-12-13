package com.kgps.result.ui.components

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.kgps.result.BatchPdfStepGroupInfo
import com.kgps.result.BatchPdfStepMarkerMode
import com.kgps.result.BatchPdfStepOptions
import com.kgps.result.MarkPrecisionRegistry
import com.kgps.result.RankedStudentResult
import com.kgps.result.ReportCardDesign
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentEvalSummary
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classSortOrder
import com.kgps.result.fmt
import com.kgps.result.sortClassIds
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.OrangeAccent
import com.kgps.result.ui.theme.OrangeSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.VioletAccent
import com.kgps.result.ui.theme.VioletSoft
import org.json.JSONArray
import org.json.JSONObject

enum class BatchPaperColor(
    val id: String,
    val labelBn: String
) {
    NONE("none", "রঙ ছাড়া"),
    YELLOW("yellow", "হলুদ"),
    GREEN("green", "সবুজ"),
    SKY("sky", "আকাশি"),
    BLUE("blue", "নীল"),
    ORANGE("orange", "কমলা"),
    PINK("pink", "গোলাপি"),
    VIOLET("violet", "বেগুনি"),
    WHITE("white", "সাদা");

    fun swatchColor(): Color = when (this) {
        NONE -> SlateMuted
        YELLOW -> AmberBorder
        GREEN -> EmeraldGrade
        SKY -> SkyInfo
        BLUE -> IndigoOffice
        ORANGE -> OrangeAccent
        PINK -> RoseDanger
        VIOLET -> VioletAccent
        WHITE -> SlateOutline
    }

    fun softBg(): Color = when (this) {
        NONE -> SlateBg
        YELLOW -> AmberBg
        GREEN -> EmeraldSoft
        SKY -> SkySoft
        BLUE -> IndigoSoft
        ORANGE -> OrangeSoft
        PINK -> RoseBg
        VIOLET -> VioletSoft
        WHITE -> SlateBg
    }

    fun fgColor(): Color = when (this) {
        NONE -> SlateMuted
        YELLOW -> AmberNotice
        GREEN -> EmeraldGrade
        SKY -> SkyInfo
        BLUE -> IndigoOffice
        ORANGE -> OrangeAccent
        PINK -> RoseDanger
        VIOLET -> VioletAccent
        WHITE -> SlateText
    }

    fun borderColor(): Color = when (this) {
        NONE -> SlateOutline
        YELLOW -> AmberBorder
        GREEN -> EmeraldGrade.copy(alpha = 0.42f)
        SKY -> SkyInfo.copy(alpha = 0.42f)
        BLUE -> IndigoOffice.copy(alpha = 0.42f)
        ORANGE -> OrangeAccent.copy(alpha = 0.42f)
        PINK -> RoseDanger.copy(alpha = 0.42f)
        VIOLET -> VioletAccent.copy(alpha = 0.42f)
        WHITE -> SlateOutline
    }

    fun englishInitial(): String = when (this) {
        NONE -> ""
        YELLOW -> "Y"
        GREEN -> "G"
        SKY -> "S"
        BLUE -> "B"
        ORANGE -> "O"
        PINK -> "P"
        VIOLET -> "V"
        WHITE -> "W"
    }

    fun nextCycle(): BatchPaperColor {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun fromId(raw: String?): BatchPaperColor =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: NONE
    }
}

enum class BatchPassFilter(
    val id: String,
    val labelBn: String
) {
    ANY("any", "যেকোনো ফলাফল"),
    ALL_SUBJECTS_PASS("all_pass", "সব বিষয়ে পাস"),
    AVG_PASS_ONLY("avg_pass", "গড়ে পাস (বিবেচনায়)"),
    PROMOTED_ANY("promoted", "সকল উত্তীর্ণ (পাস)"),
    FAIL_EXACT_1("fail_1", "শুধু ১ বিষয়ে ফেল"),
    FAIL_1_TO_2("fail_1_2", "১–২ বিষয়ে ফেল"),
    FAIL_2_PLUS("fail_2_plus", "২+ বিষয়ে ফেল"),
    FAIL_ANY("fail_any", "ফেল / অকৃতকার্য"),
    ABSENT_SUBJECT("absent_sub", "অনুপস্থিত বিষয় আছে"),
    NO_MARKS("no_marks", "নম্বর এন্ট্রি নেই");

    companion object {
        fun fromId(raw: String?): BatchPassFilter =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: ANY
    }
}

enum class BatchWithinStepSort(
    val id: String,
    val labelBn: String
) {
    ROLL_ASC("roll_asc", "রোল ক্রমে"),
    MERIT_DESC("merit_desc", "বেশি নম্বর আগে"),
    PCT_ASC("pct_asc", "কম নম্বর আগে"),
    CLASS_ROLL("class_roll", "শ্রেণি ও রোল");

    companion object {
        fun fromId(raw: String?): BatchWithinStepSort =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: ROLL_ASC
    }
}

enum class BatchMultiClassGrouping(
    val id: String,
    val labelBn: String,
    val shortBn: String
) {
    STEP_FIRST("step_first", "ধাপ আগে (সব শ্রেণি মিলিয়ে)", "ধাপ আগে"),
    CLASS_FIRST("class_first", "শ্রেণি আগে (প্রতি শ্রেণির ধাপ)", "শ্রেণি আগে");

    companion object {
        fun fromId(raw: String?): BatchMultiClassGrouping =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: STEP_FIRST
    }
}

enum class BatchStepPreset(
    val id: String,
    val labelBn: String,
    val subtitleBn: String
) {
    RESULT_RAINBOW(
        id = "result_rainbow",
        labelBn = "ফলাফল ও মান",
        subtitleBn = "মেধা, গ্রেড, গড়ে পাস ও ফেল (৭ রঙ)"
    ),
    GRADE_RAINBOW(
        id = "grade_rainbow",
        labelBn = "গ্রেড ভিত্তিক",
        subtitleBn = "৯০%+, A, B, C, D, ফেল ও নম্বরহীন"
    ),
    DETAILED_CUSTOM(
        id = "detailed_custom",
        labelBn = "বিস্তারিত",
        subtitleBn = "উপস্থিতি, ১-ফেল ও অনুপস্থিত আলাদা"
    ),
    PASS_FAIL_SIMPLE(
        id = "pass_fail_simple",
        labelBn = "সহজ ৩ ধাপ",
        subtitleBn = "মেধা, সব উত্তীর্ণ ও অকৃতকার্য"
    );

    companion object {
        fun fromId(raw: String?): BatchStepPreset =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: RESULT_RAINBOW
    }
}

data class BatchStepCondition(
    val passFilter: BatchPassFilter = BatchPassFilter.ANY,
    val minPct: Double? = null,
    val maxPct: Double? = null,
    val maxPctExclusive: Boolean = false,
    val maxMeritRank: Int? = null,
    val minAttendancePct: Double? = null,
    val minTraitScore: Double? = null,
    val rollFrom: Int? = null,
    val rollTo: Int? = null
) {
    fun matches(ranked: RankedStudentResult): Boolean {
        val st = ranked.student
        val ev = ranked.eval

        if (rollFrom != null && st.roll < rollFrom) return false
        if (rollTo != null && st.roll > rollTo) return false

        if (maxMeritRank != null) {
            if (ranked.rank <= 0 || ranked.rank > maxMeritRank) return false
        }

        val passOk = when (passFilter) {
            BatchPassFilter.ANY -> true
            BatchPassFilter.ALL_SUBJECTS_PASS -> ev.hasAnyData && ev.allSubjectsPassed
            BatchPassFilter.AVG_PASS_ONLY -> ev.hasAnyData && ev.isPromoted && !ev.allSubjectsPassed
            BatchPassFilter.PROMOTED_ANY -> ev.hasAnyData && ev.isPromoted
            BatchPassFilter.FAIL_EXACT_1 -> ev.hasAnyData && !ev.isPromoted && ev.failedSubjectKeys.size == 1
            BatchPassFilter.FAIL_1_TO_2 -> ev.hasAnyData && !ev.isPromoted && ev.failedSubjectKeys.size in 1..2
            BatchPassFilter.FAIL_2_PLUS -> ev.hasAnyData && !ev.isPromoted && ev.failedSubjectKeys.size >= 2
            BatchPassFilter.FAIL_ANY -> ev.hasAnyData && !ev.isPromoted
            BatchPassFilter.ABSENT_SUBJECT -> ev.hasAnyData && ev.absentSubjectKeys.isNotEmpty()
            BatchPassFilter.NO_MARKS -> !ev.hasAnyData
        }
        if (!passOk) return false

        if (minPct != null) {
            if (!ev.hasAnyData || ev.pct + 1e-6 < minPct) return false
        }
        if (maxPct != null) {
            if (!ev.hasAnyData) return false
            if (maxPctExclusive) {
                if (ev.pct + 1e-6 >= maxPct) return false
            } else {
                if (ev.pct - 1e-6 > maxPct) return false
            }
        }

        if (minAttendancePct != null) {
            val att = ev.attendancePct ?: return false
            if (att + 1e-6 < minAttendancePct) return false
        }

        if (minTraitScore != null) {
            if (ev.traitCount <= 0 || ev.traitScore + 1e-6 < minTraitScore) return false
        }

        return true
    }

    fun describeBn(): String {
        val parts = mutableListOf<String>()
        val precision = MarkPrecisionRegistry.current()
        if (maxMeritRank != null) {
            parts.add("মেধাক্রম ১–${bn(maxMeritRank.toString())}")
        }
        if (minPct != null || maxPct != null) {
            val lo = minPct?.let { "${fmt(it, precision)}%" }
            val hi = maxPct?.let {
                if (maxPctExclusive) "${fmt(it, precision)}%-এর কম" else "${fmt(it, precision)}%"
            }
            when {
                lo != null && maxPct != null && maxPctExclusive -> parts.add("$lo থেকে $hi")
                lo != null && hi != null -> parts.add("$lo–$hi")
                lo != null -> parts.add("$lo+")
                hi != null -> parts.add(hi)
            }
        }
        if (passFilter != BatchPassFilter.ANY) {
            parts.add(passFilter.labelBn)
        }
        if (minAttendancePct != null) {
            parts.add("উপস্থিতি ${fmt(minAttendancePct, precision)}%+")
        }
        if (minTraitScore != null) {
            parts.add("উত্তম আচরণ (ক)")
        }
        if (rollFrom != null || rollTo != null) {
            val rf = rollFrom?.let { bn(it.toString()) } ?: "১"
            val rt = rollTo?.let { bn(it.toString()) } ?: "শেষ"
            parts.add("রোল $rf–$rt")
        }
        return if (parts.isEmpty()) "সকল শিক্ষার্থী" else parts.joinToString(" · ")
    }
}

data class BatchPrintStep(
    val id: String,
    val titleBn: String,
    val subtitleBn: String = "",
    val enabled: Boolean = true,
    val paperColor: BatchPaperColor = BatchPaperColor.NONE,
    val customColorName: String = "",
    val isCustom: Boolean = false,
    val condition: BatchStepCondition = BatchStepCondition()
) {
    fun displaySubtitle(): String =
        subtitleBn.ifBlank { condition.describeBn() }

    fun hasColorTag(): Boolean =
        customColorName.isNotBlank() || paperColor != BatchPaperColor.NONE

    fun colorDisplayLabelBn(): String = when {
        customColorName.isNotBlank() -> customColorName.trim()
        paperColor != BatchPaperColor.NONE -> "${paperColor.labelBn} কাগজ"
        else -> "কাগজের রঙ"
    }

    fun pdfInitialCode(): String {
        val custom = customColorName.trim()
        if (custom.isNotEmpty()) {
            val asciiLetter = custom.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }
            if (asciiLetter != null) return asciiLetter.uppercaseChar().toString()
            val mappedBn = when {
                custom.contains("লাল") -> "R"
                custom.contains("হলুদ") || custom.contains("সোনালি") -> "Y"
                custom.contains("সবুজ") -> "G"
                custom.contains("আকাশি") -> "S"
                custom.contains("নীল") -> "B"
                custom.contains("কমলা") -> "O"
                custom.contains("গোলাপি") -> "P"
                custom.contains("বেগুনি") -> "V"
                custom.contains("সাদা") -> "W"
                custom.contains("কালো") -> "K"
                custom.contains("ক্রিম") -> "C"
                custom.contains("ধূসর") -> "G"
                else -> ""
            }
            if (mappedBn.isNotEmpty()) return mappedBn
            val fallbackPreset = paperColor.englishInitial()
            if (fallbackPreset.isNotEmpty()) return fallbackPreset
            return custom.first().toString()
        }
        return paperColor.englishInitial()
    }
}

data class EvaluatedBatchStepGroup(
    val step: BatchPrintStep,
    val students: List<RankedStudentResult>,
    val pagesPerStudent: Int
) {
    val studentCount: Int get() = students.size
    val pageCount: Int get() = students.size * pagesPerStudent
}

data class BatchPrintPlanResult(
    val groups: List<EvaluatedBatchStepGroup>,
    val orderedStudents: List<RankedStudentResult>,
    val unmatchedStudents: List<RankedStudentResult>,
    val totalPoolCount: Int,
    val pagesPerStudent: Int
) {
    val selectedStudentCount: Int get() = orderedStudents.size
    val totalPages: Int get() = orderedStudents.size * pagesPerStudent
}

data class CustomBatchStepTemplate(
    val id: String,
    val titleBn: String,
    val paperColor: BatchPaperColor,
    val condition: BatchStepCondition
)

object BatchReportPlanner {

    val EXTRA_CUSTOM_TEMPLATES: List<CustomBatchStepTemplate> = listOf(
        CustomBatchStepTemplate(
            id = "tpl_elite_90",
            titleBn = "৯০%+ সুপার এলিট",
            paperColor = BatchPaperColor.YELLOW,
            condition = BatchStepCondition(passFilter = BatchPassFilter.ALL_SUBJECTS_PASS, minPct = 90.0)
        ),
        CustomBatchStepTemplate(
            id = "tpl_att_90_pass",
            titleBn = "উপস্থিতি ৯০%+ ও পাস",
            paperColor = BatchPaperColor.GREEN,
            condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY, minAttendancePct = 90.0)
        ),
        CustomBatchStepTemplate(
            id = "tpl_top_10",
            titleBn = "প্রথম ১০ মেধা (১–১০)",
            paperColor = BatchPaperColor.SKY,
            condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY, maxMeritRank = 10)
        ),
        CustomBatchStepTemplate(
            id = "tpl_good_conduct",
            titleBn = "উত্তম আচরণ (ক-মান)",
            paperColor = BatchPaperColor.BLUE,
            condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY, minTraitScore = 2.5)
        ),
        CustomBatchStepTemplate(
            id = "tpl_fail_1",
            titleBn = "শুধু ১ বিষয়ে ফেল",
            paperColor = BatchPaperColor.ORANGE,
            condition = BatchStepCondition(passFilter = BatchPassFilter.FAIL_EXACT_1)
        ),
        CustomBatchStepTemplate(
            id = "tpl_roll_1_20",
            titleBn = "রোল ১ থেকে ২০",
            paperColor = BatchPaperColor.WHITE,
            condition = BatchStepCondition(rollFrom = 1, rollTo = 20)
        )
    )

    fun defaultStepsFor(preset: BatchStepPreset): List<BatchPrintStep> = when (preset) {
        BatchStepPreset.RESULT_RAINBOW -> listOf(
            BatchPrintStep(
                id = "res_top3",
                titleBn = "মেধাতালিকা (১ম–৩য় স্থান)",
                subtitleBn = "শ্রেণিতে শীর্ষ ৩ উত্তীর্ণ শিক্ষার্থী",
                paperColor = BatchPaperColor.YELLOW,
                condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY, maxMeritRank = 3)
            ),
            BatchPrintStep(
                id = "res_a_pass",
                titleBn = "A গ্রেড — সব বিষয়ে পাস",
                subtitleBn = "৮০%+ নম্বর ও সকল বিষয়ে কৃতকার্য",
                paperColor = BatchPaperColor.GREEN,
                condition = BatchStepCondition(passFilter = BatchPassFilter.ALL_SUBJECTS_PASS, minPct = 80.0)
            ),
            BatchPrintStep(
                id = "res_b_pass",
                titleBn = "B গ্রেড — সব বিষয়ে পাস",
                subtitleBn = "৬০%–৭৯.৯% নম্বর ও সব বিষয়ে পাস",
                paperColor = BatchPaperColor.SKY,
                condition = BatchStepCondition(
                    passFilter = BatchPassFilter.ALL_SUBJECTS_PASS,
                    minPct = 60.0,
                    maxPct = 80.0,
                    maxPctExclusive = true
                )
            ),
            BatchPrintStep(
                id = "res_cd_pass",
                titleBn = "C ও D গ্রেড — সব বিষয়ে পাস",
                subtitleBn = "৬০%-এর কম তবে সব বিষয়ে পাস",
                paperColor = BatchPaperColor.WHITE,
                condition = BatchStepCondition(
                    passFilter = BatchPassFilter.ALL_SUBJECTS_PASS,
                    maxPct = 60.0,
                    maxPctExclusive = true
                )
            ),
            BatchPrintStep(
                id = "res_avg_pass",
                titleBn = "গড়ে পাস (বিবেচনায় উত্তীর্ণ)",
                subtitleBn = "১ বা কিছু বিষয়ে কম থাকলেও গড়ে পাস",
                paperColor = BatchPaperColor.BLUE,
                condition = BatchStepCondition(passFilter = BatchPassFilter.AVG_PASS_ONLY)
            ),
            BatchPrintStep(
                id = "res_fail_1_2",
                titleBn = "১–২ বিষয়ে ফেল",
                subtitleBn = "অল্প ঘাটতি — বাড়তি সহায়তা প্রয়োজন",
                paperColor = BatchPaperColor.ORANGE,
                condition = BatchStepCondition(passFilter = BatchPassFilter.FAIL_1_TO_2)
            ),
            BatchPrintStep(
                id = "res_fail_rest",
                titleBn = "একাধিক বিষয়ে ফেল",
                subtitleBn = "৩ বা ততোধিক বিষয়ে অকৃতকার্য / ফেল",
                paperColor = BatchPaperColor.PINK,
                condition = BatchStepCondition(passFilter = BatchPassFilter.FAIL_ANY)
            ),
            BatchPrintStep(
                id = "res_no_marks",
                titleBn = "অনুপস্থিত / নম্বর নেই",
                subtitleBn = "কোনো মূল্যায়ন নম্বর এন্ট্রি হয়নি",
                paperColor = BatchPaperColor.VIOLET,
                condition = BatchStepCondition(passFilter = BatchPassFilter.NO_MARKS)
            )
        )

        BatchStepPreset.GRADE_RAINBOW -> listOf(
            BatchPrintStep(
                id = "grd_90",
                titleBn = "৯০%+ সুপার এলিট (A+ মান)",
                subtitleBn = "৯০% বা তার বেশি ও সব বিষয়ে পাস",
                paperColor = BatchPaperColor.YELLOW,
                condition = BatchStepCondition(passFilter = BatchPassFilter.ALL_SUBJECTS_PASS, minPct = 90.0)
            ),
            BatchPrintStep(
                id = "grd_a",
                titleBn = "A গ্রেড (অতি উত্তম · ৮০%+)",
                subtitleBn = "৮০% থেকে ৮৯.৯% উত্তীর্ণ",
                paperColor = BatchPaperColor.GREEN,
                condition = BatchStepCondition(
                    passFilter = BatchPassFilter.PROMOTED_ANY,
                    minPct = 80.0,
                    maxPct = 90.0,
                    maxPctExclusive = true
                )
            ),
            BatchPrintStep(
                id = "grd_b",
                titleBn = "B গ্রেড (উত্তম · ৬০–৭৯%)",
                subtitleBn = "৬০% থেকে ৭৯.৯% উত্তীর্ণ",
                paperColor = BatchPaperColor.SKY,
                condition = BatchStepCondition(
                    passFilter = BatchPassFilter.PROMOTED_ANY,
                    minPct = 60.0,
                    maxPct = 80.0,
                    maxPctExclusive = true
                )
            ),
            BatchPrintStep(
                id = "grd_c",
                titleBn = "C গ্রেড (সন্তোষজনক · ৪০–৫৯%)",
                subtitleBn = "৪০% থেকে ৫৯.৯% উত্তীর্ণ",
                paperColor = BatchPaperColor.ORANGE,
                condition = BatchStepCondition(
                    passFilter = BatchPassFilter.PROMOTED_ANY,
                    minPct = 40.0,
                    maxPct = 60.0,
                    maxPctExclusive = true
                )
            ),
            BatchPrintStep(
                id = "grd_d",
                titleBn = "D গ্রেড (৪০%-এর নিচে পাস)",
                subtitleBn = "৪০%-এর কম তবে নিয়মানুসারে উত্তীর্ণ",
                paperColor = BatchPaperColor.BLUE,
                condition = BatchStepCondition(
                    passFilter = BatchPassFilter.PROMOTED_ANY,
                    maxPct = 40.0,
                    maxPctExclusive = true
                )
            ),
            BatchPrintStep(
                id = "grd_fail",
                titleBn = "ফেল / অকৃতকার্য",
                subtitleBn = "যে কোনো বিষয়ে বা গড়ে অনুত্তীর্ণ",
                paperColor = BatchPaperColor.PINK,
                condition = BatchStepCondition(passFilter = BatchPassFilter.FAIL_ANY)
            ),
            BatchPrintStep(
                id = "grd_empty",
                titleBn = "নম্বর এন্ট্রি নেই",
                subtitleBn = "মূল্যায়ন তথ্য পাওয়া যায়নি",
                paperColor = BatchPaperColor.VIOLET,
                condition = BatchStepCondition(passFilter = BatchPassFilter.NO_MARKS)
            )
        )

        BatchStepPreset.DETAILED_CUSTOM -> listOf(
            BatchPrintStep(
                id = "det_top3",
                titleBn = "শীর্ষ মেধা (১ম–৩য় স্থান)",
                paperColor = BatchPaperColor.YELLOW,
                condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY, maxMeritRank = 3)
            ),
            BatchPrintStep(
                id = "det_a_att",
                titleBn = "A গ্রেড ও ৮০%+ উপস্থিতি",
                paperColor = BatchPaperColor.GREEN,
                condition = BatchStepCondition(
                    passFilter = BatchPassFilter.ALL_SUBJECTS_PASS,
                    minPct = 80.0,
                    minAttendancePct = 80.0
                )
            ),
            BatchPrintStep(
                id = "det_all_pass",
                titleBn = "অন্যান্য সব বিষয়ে পাস",
                paperColor = BatchPaperColor.SKY,
                condition = BatchStepCondition(passFilter = BatchPassFilter.ALL_SUBJECTS_PASS)
            ),
            BatchPrintStep(
                id = "det_avg_pass",
                titleBn = "গড়ে পাস (বিবেচনায় উত্তীর্ণ)",
                paperColor = BatchPaperColor.BLUE,
                condition = BatchStepCondition(passFilter = BatchPassFilter.AVG_PASS_ONLY)
            ),
            BatchPrintStep(
                id = "det_fail_1",
                titleBn = "শুধু ১ বিষয়ে ফেল",
                paperColor = BatchPaperColor.ORANGE,
                condition = BatchStepCondition(passFilter = BatchPassFilter.FAIL_EXACT_1)
            ),
            BatchPrintStep(
                id = "det_fail_2p",
                titleBn = "২ বা ততোধিক বিষয়ে ফেল",
                paperColor = BatchPaperColor.PINK,
                condition = BatchStepCondition(passFilter = BatchPassFilter.FAIL_2_PLUS)
            ),
            BatchPrintStep(
                id = "det_absent_sub",
                titleBn = "অনুপস্থিত বিষয় আছে",
                paperColor = BatchPaperColor.VIOLET,
                condition = BatchStepCondition(passFilter = BatchPassFilter.ABSENT_SUBJECT)
            ),
            BatchPrintStep(
                id = "det_no_marks",
                titleBn = "কোনো নম্বর এন্ট্রি নেই",
                paperColor = BatchPaperColor.WHITE,
                condition = BatchStepCondition(passFilter = BatchPassFilter.NO_MARKS)
            )
        )

        BatchStepPreset.PASS_FAIL_SIMPLE -> listOf(
            BatchPrintStep(
                id = "smp_top5",
                titleBn = "মেধাতালিকা (১ম–৫ম স্থান)",
                paperColor = BatchPaperColor.YELLOW,
                condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY, maxMeritRank = 5)
            ),
            BatchPrintStep(
                id = "smp_pass",
                titleBn = "সকল উত্তীর্ণ শিক্ষার্থী (পাস)",
                paperColor = BatchPaperColor.GREEN,
                condition = BatchStepCondition(passFilter = BatchPassFilter.PROMOTED_ANY)
            ),
            BatchPrintStep(
                id = "smp_fail",
                titleBn = "অকৃতকার্য / অসম্পূর্ণ",
                paperColor = BatchPaperColor.PINK,
                condition = BatchStepCondition(passFilter = BatchPassFilter.ANY)
            )
        )
    }

    fun buildPlan(
        pool: List<Student>,
        allSchoolStudents: List<Student>,
        settings: Settings,
        steps: List<BatchPrintStep>,
        withinStepSort: BatchWithinStepSort,
        multiClassGrouping: BatchMultiClassGrouping,
        reportDesign: ReportCardDesign,
        singleTerm: Int
    ): BatchPrintPlanResult {
        val pagesPerStudent = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) 1 else 2
        if (pool.isEmpty()) {
            return BatchPrintPlanResult(
                groups = steps.map { EvaluatedBatchStepGroup(it, emptyList(), pagesPerStudent) },
                orderedStudents = emptyList(),
                unmatchedStudents = emptyList(),
                totalPoolCount = 0,
                pagesPerStudent = pagesPerStudent
            )
        }

        val scopedTerm = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) singleTerm else 0
        val rules = settings.resultRules
        val poolClasses = pool.map { it.cls }.distinct().sortedBy { classSortOrder(it, settings) }

        val rankedById = LinkedHashMap<String, RankedStudentResult>(pool.size)
        poolClasses.forEach { clsId ->
            val clsAll = allSchoolStudents.filter { it.cls == clsId }.ifEmpty { pool.filter { it.cls == clsId } }
            val rankMap = ResultRulesEngine.rankMapForClass(
                classStudents = clsAll,
                rules = rules,
                scopedTerm = scopedTerm,
                settings = settings
            )
            pool.filter { it.cls == clsId }.forEach { st ->
                val ranked = rankMap[st.id] ?: RankedStudentResult(
                    student = st,
                    eval = StudentEvalSummary(
                        hasAnyData = false,
                        activeTerms = emptyList(),
                        obtainedAvgTotal = 0.0,
                        maxTotal = 0.0,
                        pct = 0.0,
                        grade = "D",
                        passPctUsed = 40.0,
                        allSubjectsPassed = false,
                        failedSubjectKeys = emptySet(),
                        absentSubjectKeys = emptySet(),
                        attendancePct = null,
                        attendancePassed = true,
                        traitScore = 0.0,
                        traitCount = 0,
                        isPromoted = false,
                        promotionFailureReasons = emptyList(),
                        meritTier = 99
                    ),
                    rank = 0,
                    isJointRank = false
                )
                rankedById[st.id] = ranked
            }
        }

        val allRankedPool = pool.mapNotNull { rankedById[it.id] }
        val assignedIds = HashSet<String>(allRankedPool.size)
        val matchedByStepId = LinkedHashMap<String, MutableList<RankedStudentResult>>()
        steps.forEach { matchedByStepId[it.id] = mutableListOf() }

        // Mutual exclusion (first-match-wins) strictly in the user's chosen step order
        steps.filter { it.enabled }.forEach { step ->
            val matched = allRankedPool.filter { r ->
                r.student.id !in assignedIds && step.condition.matches(r)
            }
            matched.forEach { assignedIds.add(it.student.id) }
            matchedByStepId[step.id]?.addAll(matched)
        }

        val comparator = comparatorFor(withinStepSort, settings)

        val groups = steps.map { step ->
            val raw = matchedByStepId[step.id].orEmpty()
            val sortedList = if (step.enabled) {
                sortWithinGroup(raw, comparator, multiClassGrouping, poolClasses.size > 1, settings)
            } else {
                emptyList()
            }
            EvaluatedBatchStepGroup(
                step = step,
                students = sortedList,
                pagesPerStudent = pagesPerStudent
            )
        }

        val orderedStudents = if (poolClasses.size > 1 && multiClassGrouping == BatchMultiClassGrouping.CLASS_FIRST) {
            buildList {
                poolClasses.forEach { clsId ->
                    groups.filter { it.step.enabled }.forEach { g ->
                        addAll(g.students.filter { it.student.cls == clsId }.sortedWith(comparator))
                    }
                }
            }
        } else {
            groups.filter { it.step.enabled }.flatMap { it.students }
        }

        val unmatched = allRankedPool.filter { it.student.id !in assignedIds }.sortedWith(comparator)

        return BatchPrintPlanResult(
            groups = groups,
            orderedStudents = orderedStudents,
            unmatchedStudents = unmatched,
            totalPoolCount = allRankedPool.size,
            pagesPerStudent = pagesPerStudent
        )
    }

    private fun sortWithinGroup(
        items: List<RankedStudentResult>,
        comparator: Comparator<RankedStudentResult>,
        multiClassGrouping: BatchMultiClassGrouping,
        hasMultipleClasses: Boolean,
        settings: Settings
    ): List<RankedStudentResult> {
        if (items.size <= 1) return items
        return if (hasMultipleClasses && multiClassGrouping == BatchMultiClassGrouping.CLASS_FIRST) {
            items.sortedWith { a, b ->
                val clsCmp = classSortOrder(a.student.cls, settings).compareTo(classSortOrder(b.student.cls, settings))
                if (clsCmp != 0) clsCmp else comparator.compare(a, b)
            }
        } else {
            items.sortedWith(comparator)
        }
    }

    private fun comparatorFor(
        sort: BatchWithinStepSort,
        settings: Settings
    ): Comparator<RankedStudentResult> = Comparator { a, b ->
        when (sort) {
            BatchWithinStepSort.ROLL_ASC -> {
                val cCmp = classSortOrder(a.student.cls, settings).compareTo(classSortOrder(b.student.cls, settings))
                if (cCmp != 0) cCmp else a.student.roll.compareTo(b.student.roll)
            }
            BatchWithinStepSort.MERIT_DESC -> {
                val dataCmp = b.eval.hasAnyData.compareTo(a.eval.hasAnyData)
                if (dataCmp != 0) return@Comparator dataCmp
                val pCmp = b.eval.pct.compareTo(a.eval.pct)
                if (pCmp != 0) return@Comparator pCmp
                val mCmp = b.eval.obtainedAvgTotal.compareTo(a.eval.obtainedAvgTotal)
                if (mCmp != 0) return@Comparator mCmp
                val cCmp = classSortOrder(a.student.cls, settings).compareTo(classSortOrder(b.student.cls, settings))
                if (cCmp != 0) cCmp else a.student.roll.compareTo(b.student.roll)
            }
            BatchWithinStepSort.PCT_ASC -> {
                val dataCmp = b.eval.hasAnyData.compareTo(a.eval.hasAnyData)
                if (dataCmp != 0) return@Comparator dataCmp
                val pCmp = a.eval.pct.compareTo(b.eval.pct)
                if (pCmp != 0) return@Comparator pCmp
                val cCmp = classSortOrder(a.student.cls, settings).compareTo(classSortOrder(b.student.cls, settings))
                if (cCmp != 0) cCmp else a.student.roll.compareTo(b.student.roll)
            }
            BatchWithinStepSort.CLASS_ROLL -> {
                val cCmp = classSortOrder(a.student.cls, settings).compareTo(classSortOrder(b.student.cls, settings))
                if (cCmp != 0) cCmp else a.student.roll.compareTo(b.student.roll)
            }
        }
    }

    fun buildPdfStepOptions(
        plan: BatchPrintPlanResult,
        markerMode: BatchPdfStepMarkerMode,
        settings: Settings,
        multiClassGrouping: BatchMultiClassGrouping
    ): BatchPdfStepOptions {
        if (markerMode == BatchPdfStepMarkerMode.NONE) return BatchPdfStepOptions()
        val enabledGroups = plan.groups.filter { it.step.enabled && it.students.isNotEmpty() }
        if (enabledGroups.isEmpty()) return BatchPdfStepOptions(markerMode = markerMode)

        val initialMap = LinkedHashMap<String, String>()
        enabledGroups.forEach { g ->
            val code = g.step.pdfInitialCode()
            if (code.isNotEmpty()) {
                g.students.forEach { ranked ->
                    initialMap[ranked.student.id] = code
                }
            }
        }

        val orderedIds = plan.orderedStudents.map { it.student.id }
        val poolClasses = sortClassIds(plan.orderedStudents.map { it.student.cls }, settings)
        val groupInfos = if (poolClasses.size > 1 && multiClassGrouping == BatchMultiClassGrouping.CLASS_FIRST) {
            val rawBlocks = mutableListOf<BatchPdfStepGroupInfo>()
            val totalStepCount = enabledGroups.size
            val orderIndexById = orderedIds.withIndex().associate { (i, id) -> id to i }
            poolClasses.forEach { clsId ->
                enabledGroups.forEachIndexed { stepIdx, g ->
                    val clsStudents = g.students
                        .filter { it.student.cls == clsId }
                        .sortedBy { orderIndexById[it.student.id] ?: Int.MAX_VALUE }
                    if (clsStudents.isNotEmpty()) {
                        rawBlocks.add(
                            BatchPdfStepGroupInfo(
                                stepNumber = stepIdx + 1,
                                totalSteps = totalStepCount,
                                stepTitleBn = "${classNameBn(clsId, settings)} · ${g.step.titleBn}",
                                conditionSummaryBn = g.step.displaySubtitle(),
                                colorLabelBn = if (g.step.hasColorTag()) g.step.colorDisplayLabelBn() else "রঙ নির্ধারিত নয়",
                                colorInitial = g.step.pdfInitialCode(),
                                studentIds = clsStudents.map { it.student.id },
                                classBreakdownBn = ""
                            )
                        )
                    }
                }
            }
            rawBlocks
        } else {
            enabledGroups.mapIndexed { idx, g ->
                val counts = g.students.groupingBy { it.student.cls }.eachCount()
                val clsBreakdown = if (counts.size > 1) {
                    sortClassIds(counts.keys, settings).joinToString(" · ") { c ->
                        "${classNameBn(c, settings)}: ${bn((counts[c] ?: 0).toString())}"
                    }
                } else {
                    ""
                }
                BatchPdfStepGroupInfo(
                    stepNumber = idx + 1,
                    totalSteps = enabledGroups.size,
                    stepTitleBn = g.step.titleBn,
                    conditionSummaryBn = g.step.displaySubtitle(),
                    colorLabelBn = if (g.step.hasColorTag()) g.step.colorDisplayLabelBn() else "রঙ নির্ধারিত নয়",
                    colorInitial = g.step.pdfInitialCode(),
                    studentIds = g.students.map { it.student.id },
                    classBreakdownBn = clsBreakdown
                )
            }
        }

        return BatchPdfStepOptions(
            markerMode = markerMode,
            groups = groupInfos,
            studentInitialById = initialMap
        )
    }

    fun buildSingleGroupPdfStepOptions(
        group: EvaluatedBatchStepGroup,
        markerMode: BatchPdfStepMarkerMode,
        settings: Settings
    ): BatchPdfStepOptions {
        if (markerMode == BatchPdfStepMarkerMode.NONE || group.students.isEmpty()) {
            return BatchPdfStepOptions()
        }
        val code = group.step.pdfInitialCode()
        val initialMap = if (code.isNotEmpty()) {
            group.students.associate { it.student.id to code }
        } else {
            emptyMap()
        }
        val counts = group.students.groupingBy { it.student.cls }.eachCount()
        val clsBreakdown = if (counts.size > 1) {
            sortClassIds(counts.keys, settings).joinToString(" · ") { c ->
                "${classNameBn(c, settings)}: ${bn((counts[c] ?: 0).toString())}"
            }
        } else {
            ""
        }
        val info = BatchPdfStepGroupInfo(
            stepNumber = 1,
            totalSteps = 1,
            stepTitleBn = group.step.titleBn,
            conditionSummaryBn = group.step.displaySubtitle(),
            colorLabelBn = if (group.step.hasColorTag()) group.step.colorDisplayLabelBn() else "রঙ নির্ধারিত নয়",
            colorInitial = code,
            studentIds = group.students.map { it.student.id },
            classBreakdownBn = clsBreakdown
        )
        return BatchPdfStepOptions(
            markerMode = markerMode,
            groups = listOf(info),
            studentInitialById = initialMap
        )
    }
}

data class SavedBatchPrintState(
    val preset: BatchStepPreset = BatchStepPreset.RESULT_RAINBOW,
    val activeSavedArrangementId: String? = null,
    val steps: List<BatchPrintStep> = BatchReportPlanner.defaultStepsFor(BatchStepPreset.RESULT_RAINBOW),
    val withinStepSort: BatchWithinStepSort = BatchWithinStepSort.ROLL_ASC,
    val multiClassGrouping: BatchMultiClassGrouping = BatchMultiClassGrouping.STEP_FIRST,
    val pdfMarkerMode: BatchPdfStepMarkerMode = BatchPdfStepMarkerMode.NONE
)

data class SavedBatchArrangement(
    val id: String,
    val nameBn: String,
    val steps: List<BatchPrintStep>,
    val withinStepSort: BatchWithinStepSort = BatchWithinStepSort.ROLL_ASC,
    val multiClassGrouping: BatchMultiClassGrouping = BatchMultiClassGrouping.STEP_FIRST,
    val savedAtMs: Long = System.currentTimeMillis()
)

object BatchPrintConfigStore {
    private const val PREF_NAME = "batch_report_print_prefs_v1"
    private const val KEY_JSON = "saved_state_json"
    private const val KEY_ARRANGEMENTS = "saved_arrangements_json"

    fun load(context: Context): SavedBatchPrintState {
        val raw = runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_JSON, null)
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return SavedBatchPrintState()

        return runCatching {
            val obj = JSONObject(raw)
            val preset = BatchStepPreset.fromId(obj.optString("preset"))
            val savedArrId = obj.optString("activeSavedArrangementId").trim().ifEmpty { null }
            val withinSort = BatchWithinStepSort.fromId(obj.optString("withinSort"))
            val grouping = BatchMultiClassGrouping.fromId(obj.optString("grouping"))
            val markerMode = BatchPdfStepMarkerMode.fromId(obj.optString("pdfMarkerMode"))
            val arr = obj.optJSONArray("steps")
            val parsedSteps = if (arr != null && arr.length() > 0) {
                (0 until arr.length()).mapNotNull { idx ->
                    parseStep(arr.optJSONObject(idx))
                }
            } else {
                emptyList()
            }
            SavedBatchPrintState(
                preset = preset,
                activeSavedArrangementId = savedArrId,
                steps = parsedSteps.ifEmpty { BatchReportPlanner.defaultStepsFor(preset) },
                withinStepSort = withinSort,
                multiClassGrouping = grouping,
                pdfMarkerMode = markerMode
            )
        }.getOrElse { SavedBatchPrintState() }
    }

    fun save(context: Context, state: SavedBatchPrintState) {
        runCatching {
            val obj = JSONObject().apply {
                put("preset", state.preset.id)
                if (!state.activeSavedArrangementId.isNullOrBlank()) {
                    put("activeSavedArrangementId", state.activeSavedArrangementId)
                }
                put("withinSort", state.withinStepSort.id)
                put("grouping", state.multiClassGrouping.id)
                put("pdfMarkerMode", state.pdfMarkerMode.id)
                put("steps", JSONArray().apply {
                    state.steps.forEach { put(serializeStep(it)) }
                })
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_JSON, obj.toString())
                .apply()
        }
    }

    fun loadArrangements(context: Context): List<SavedBatchArrangement> {
        val raw = runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_ARRANGEMENTS, null)
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return emptyList()

        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").trim()
                val name = o.optString("nameBn").trim()
                val stepsArr = o.optJSONArray("steps")
                val steps = if (stepsArr != null) {
                    (0 until stepsArr.length()).mapNotNull { parseStep(stepsArr.optJSONObject(it)) }
                } else {
                    emptyList()
                }
                if (id.isEmpty() || name.isEmpty() || steps.isEmpty()) return@mapNotNull null
                SavedBatchArrangement(
                    id = id,
                    nameBn = name,
                    steps = steps,
                    withinStepSort = BatchWithinStepSort.fromId(o.optString("withinSort")),
                    multiClassGrouping = BatchMultiClassGrouping.fromId(o.optString("grouping")),
                    savedAtMs = o.optLong("savedAtMs", 0L)
                )
            }
        }.getOrElse { emptyList() }
    }

    fun saveArrangements(context: Context, list: List<SavedBatchArrangement>) {
        runCatching {
            val arr = JSONArray().apply {
                list.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("nameBn", item.nameBn)
                            put("withinSort", item.withinStepSort.id)
                            put("grouping", item.multiClassGrouping.id)
                            put("savedAtMs", item.savedAtMs)
                            put("steps", JSONArray().apply {
                                item.steps.forEach { put(serializeStep(it)) }
                            })
                        }
                    )
                }
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ARRANGEMENTS, arr.toString())
                .apply()
        }
    }

    private fun serializeStep(step: BatchPrintStep): JSONObject = JSONObject().apply {
        put("id", step.id)
        put("titleBn", step.titleBn)
        put("subtitleBn", step.subtitleBn)
        put("enabled", step.enabled)
        put("paperColor", step.paperColor.id)
        if (step.customColorName.isNotBlank()) put("customColorName", step.customColorName.trim())
        put("isCustom", step.isCustom)
        put("cond", JSONObject().apply {
            val c = step.condition
            put("passFilter", c.passFilter.id)
            if (c.minPct != null) put("minPct", c.minPct)
            if (c.maxPct != null) put("maxPct", c.maxPct)
            put("maxPctExclusive", c.maxPctExclusive)
            if (c.maxMeritRank != null) put("maxMeritRank", c.maxMeritRank)
            if (c.minAttendancePct != null) put("minAttendancePct", c.minAttendancePct)
            if (c.minTraitScore != null) put("minTraitScore", c.minTraitScore)
            if (c.rollFrom != null) put("rollFrom", c.rollFrom)
            if (c.rollTo != null) put("rollTo", c.rollTo)
        })
    }

    private fun parseStep(obj: JSONObject?): BatchPrintStep? {
        if (obj == null) return null
        val id = obj.optString("id").trim()
        val title = obj.optString("titleBn").trim()
        if (id.isEmpty() || title.isEmpty()) return null
        val cObj = obj.optJSONObject("cond")
        val cond = if (cObj != null) {
            BatchStepCondition(
                passFilter = BatchPassFilter.fromId(cObj.optString("passFilter")),
                minPct = if (cObj.has("minPct")) cObj.optDouble("minPct") else null,
                maxPct = if (cObj.has("maxPct")) cObj.optDouble("maxPct") else null,
                maxPctExclusive = cObj.optBoolean("maxPctExclusive", false),
                maxMeritRank = if (cObj.has("maxMeritRank")) cObj.optInt("maxMeritRank") else null,
                minAttendancePct = if (cObj.has("minAttendancePct")) cObj.optDouble("minAttendancePct") else null,
                minTraitScore = if (cObj.has("minTraitScore")) cObj.optDouble("minTraitScore") else null,
                rollFrom = if (cObj.has("rollFrom")) cObj.optInt("rollFrom") else null,
                rollTo = if (cObj.has("rollTo")) cObj.optInt("rollTo") else null
            )
        } else {
            BatchStepCondition()
        }
        return BatchPrintStep(
            id = id,
            titleBn = title,
            subtitleBn = obj.optString("subtitleBn"),
            enabled = obj.optBoolean("enabled", true),
            paperColor = BatchPaperColor.fromId(obj.optString("paperColor")),
            customColorName = obj.optString("customColorName", "").trim(),
            isCustom = obj.optBoolean("isCustom", false),
            condition = cond
        )
    }
}

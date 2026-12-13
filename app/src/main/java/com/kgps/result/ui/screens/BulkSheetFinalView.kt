package com.kgps.result.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.MarkDecimalPrecision
import com.kgps.result.RankedStudentResult
import com.kgps.result.ResultEvaluationRules
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.Sub
import com.kgps.result.bn
import com.kgps.result.fmt
import com.kgps.result.fmtEn
import com.kgps.result.fromBn
import com.kgps.result.gradeLabelBn
import com.kgps.result.gradeOf
import com.kgps.result.hasSub
import com.kgps.result.isSubTermAbsent
import com.kgps.result.ordinalBn
import com.kgps.result.subjectsFor
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealPrimary

@Composable
internal fun FinalResultSheetHeaderRow(
    evalSubs: List<Sub>,
    useBnDigits: Boolean,
    height: Dp
) {
    fun fmtDigits(raw: String): String = if (useBnDigits) bn(fromBn(raw)) else fromBn(raw)
    val maxTotal = evalSubs.sumOf { it.max }

    FinalHeaderCell("গড় মোট", if (maxTotal > 0) "সর্বোচ্চ ${fmtDigits(maxTotal.toString())}" else "", 84.dp, height)
    FinalHeaderCell("শতকরা", "%", 72.dp, height)
    FinalHeaderCell("সমন্বিত গ্রেড", "অবস্থানগত মান", 116.dp, height)
    FinalHeaderCell("মেধাক্রম", "চূড়ান্ত", 82.dp, height)
    FinalHeaderCell("ফলাফল", "উত্তীর্ণ/অকৃ.", 84.dp, height)
    FinalHeaderCell("উপস্থিতি", "গড় %", 74.dp, height)

    evalSubs.forEach { sub ->
        val shortName = finalSubShortName(sub)
        FinalHeaderCell(shortName, "গড় (${fmtDigits(sub.max.toString())})", 86.dp, height)
        FinalHeaderCell("গ্রেড", shortName, 58.dp, height)
    }
}

@Composable
internal fun FinalResultSheetRowCells(
    student: Student,
    ranked: RankedStudentResult?,
    evalSubs: List<Sub>,
    activeTerms: List<Int>,
    rules: ResultEvaluationRules,
    settings: Settings,
    precision: MarkDecimalPrecision,
    useBnDigits: Boolean
) {
    fun fmtNum(v: Double): String = if (useBnDigits) fmt(v, precision) else fmtEn(v, precision)
    fun fmtDigits(raw: String): String = if (useBnDigits) bn(fromBn(raw)) else fromBn(raw)

    val eval = ranked?.eval
    val hasData = eval != null && eval.hasAnyData

    val avgTotalText = if (hasData) fmtNum(eval!!.obtainedAvgTotal) else "—"
    val pctText = if (hasData) "${fmtNum(eval!!.pct)}%" else "—"
    val gradeText = if (hasData) "${eval!!.grade} · ${gradeLabelBn(eval.grade)}" else "—"
    val rankText = when {
        !hasData || ranked.rank <= 0 -> "—"
        ranked.isJointRank -> "${fmtDigits(ordinalBn(ranked.rank))} (যৌথ)"
        else -> fmtDigits(ordinalBn(ranked.rank))
    }
    val statusText = when {
        !hasData -> "—"
        eval!!.isPromoted -> "উত্তীর্ণ"
        else -> "অকৃতকার্য"
    }
    val attText = eval?.attendancePct?.let { "${fmtNum(it)}%" } ?: "—"

    val failFlag = hasData && !eval!!.isPromoted
    val attFail = eval?.attendancePct != null && !eval.attendancePassed

    FinalValueCell(
        text = avgTotalText,
        width = 84.dp,
        bg = when {
            !hasData -> SlateBg
            failFlag -> RoseBg
            else -> TealContainer.copy(alpha = 0.25f)
        },
        fg = when {
            !hasData -> SlateMuted
            failFlag -> RoseDanger
            else -> TealPrimary
        },
        bold = hasData
    )
    FinalValueCell(
        text = pctText,
        width = 72.dp,
        bg = when {
            !hasData -> SlateBg
            failFlag -> RoseBg
            else -> IndigoSoft
        },
        fg = when {
            !hasData -> SlateMuted
            failFlag -> RoseDanger
            else -> IndigoOffice
        },
        bold = hasData
    )
    FinalValueCell(
        text = gradeText,
        width = 116.dp,
        bg = SlateBg,
        fg = when {
            !hasData -> SlateMuted
            failFlag -> RoseDanger
            else -> TealPrimary
        },
        bold = hasData
    )
    FinalValueCell(
        text = rankText,
        width = 82.dp,
        bg = when {
            !hasData || ranked.rank <= 0 -> SlateBg
            ranked.rank <= 3 -> AmberBg
            else -> SlateBg
        },
        fg = when {
            !hasData || ranked.rank <= 0 -> SlateMuted
            ranked.rank <= 3 -> AmberNotice
            else -> SlateText
        },
        bold = hasData && ranked.rank > 0
    )
    FinalValueCell(
        text = statusText,
        width = 84.dp,
        bg = when {
            !hasData -> SlateBg
            eval!!.isPromoted -> EmeraldSoft
            else -> RoseBg
        },
        fg = when {
            !hasData -> SlateMuted
            eval!!.isPromoted -> EmeraldGrade
            else -> RoseDanger
        },
        bold = hasData
    )
    FinalValueCell(
        text = attText,
        width = 74.dp,
        bg = when {
            eval?.attendancePct == null -> SlateBg
            attFail -> RoseBg
            else -> SlateBg
        },
        fg = when {
            eval?.attendancePct == null -> SlateMuted
            attFail -> RoseDanger
            else -> SlateText
        },
        bold = eval?.attendancePct != null
    )

    val studentSubs = subjectsFor(student.cls, student.religion, settings)
    evalSubs.forEach { headerSub ->
        val sub = studentSubs.find { it.key == headerSub.key } ?: headerSub
        val effTerms = if (activeTerms.isNotEmpty()) activeTerms else (1..3).filter { student.hasSub(sub, it) }
        val enteredTerms = effTerms.filter { student.hasSub(sub, it) }
        val hasSubData = enteredTerms.isNotEmpty()
        if (!hasSubData) {
            FinalValueCell("—", 86.dp, SlateBg, SlateMuted, bold = false)
            FinalValueCell("—", 58.dp, SlateBg, SlateMuted, bold = false)
        } else {
            val subAvg = ResultRulesEngine.subjectAvg(student, sub, effTerms, precision)
            val allTermsAbsent = enteredTerms.all { student.isSubTermAbsent(sub, it) }
            val subFailed = ResultRulesEngine.isSubjectAnnualDisplayFailed(
                student = student,
                sub = sub,
                activeTerms = effTerms,
                rules = rules,
                settings = settings
            )
            val showFail = subFailed && rules.showFailIndicator
            val rawText = if (allTermsAbsent) "A" else fmtNum(subAvg)
            val avgDisplay = ResultRulesEngine.formatTermTotalCell(rawText, subFailed, rules)
            val subGrade = gradeOf((subAvg / sub.max.toDouble()) * 100.0)

            FinalValueCell(
                text = avgDisplay,
                width = 86.dp,
                bg = if (showFail) RoseBg else SlateBg,
                fg = if (showFail) RoseDanger else SlateText,
                bold = showFail || allTermsAbsent
            )
            FinalValueCell(
                text = subGrade,
                width = 58.dp,
                bg = if (showFail) RoseBg else SlateBg,
                fg = if (showFail) RoseDanger else TealPrimary,
                bold = true
            )
        }
    }
}

private fun finalSubShortName(sub: Sub): String = when (sub.key) {
    "SOC" -> "সামাজিক/বিজ্ঞান"
    "BGW" -> "বাওবি"
    "PE" -> "শারীরিক শিক্ষা"
    "REL" -> "ধর্ম"
    else -> sub.bn
}

@Composable
private fun FinalHeaderCell(
    label: String,
    subLabel: String,
    width: Dp,
    height: Dp
) {
    Column(
        Modifier
            .width(width)
            .height(height)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Text(
            label,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = SlateText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subLabel.isNotBlank()) {
            Text(
                subLabel,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    Box(Modifier.width(1.dp).height(height).background(SlateOutline))
}

@Composable
private fun FinalValueCell(
    text: String,
    width: Dp,
    bg: Color,
    fg: Color,
    bold: Boolean
) {
    Box(
        Modifier
            .width(width)
            .fillMaxHeight()
            .background(bg)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
    Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
}

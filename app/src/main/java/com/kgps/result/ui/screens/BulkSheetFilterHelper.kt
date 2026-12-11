package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.Sub
import com.kgps.result.cont
import com.kgps.result.fromBn
import com.kgps.result.isCompAbsent
import com.kgps.result.isSubFullyAbsent
import com.kgps.result.mk
import com.kgps.result.subjectsFor
import com.kgps.result.total
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.abs

internal enum class SheetRowFilter(val key: String, val labelBn: String) {
    ALL("all", "সব"),
    FAIL("fail", "ফেইল"),
    PASS("pass", "পাস"),
    ZERO("zero", "০"),
    ABSENT("absent", "অনুপস্থিত"),
    EMPTY("empty", "ফাঁকা"),
    PARTIAL("partial", "আংশিক")
}

internal fun availableFiltersForSheetMode(
    mode: String,
    activeSub: Sub?
): List<SheetRowFilter> = when (mode) {
    "subject", "sub_cont_detail" -> buildList {
        add(SheetRowFilter.ALL)
        add(SheetRowFilter.FAIL)
        add(SheetRowFilter.PASS)
        add(SheetRowFilter.ZERO)
        add(SheetRowFilter.ABSENT)
        add(SheetRowFilter.EMPTY)
        if (activeSub == null || (mode == "subject" && activeSub.written > 0) || activeSub.comps.size > 1) {
            add(SheetRowFilter.PARTIAL)
        }
    }
    "term_summary", "sub_both" -> buildList {
        add(SheetRowFilter.ALL)
        add(SheetRowFilter.FAIL)
        add(SheetRowFilter.PASS)
        add(SheetRowFilter.ZERO)
        add(SheetRowFilter.ABSENT)
        add(SheetRowFilter.EMPTY)
        if (activeSub == null || activeSub.written > 0) {
            add(SheetRowFilter.PARTIAL)
        }
    }
    "sub_cont_only", "sub_wr_only" -> listOf(
        SheetRowFilter.ALL,
        SheetRowFilter.FAIL,
        SheetRowFilter.PASS,
        SheetRowFilter.ZERO,
        SheetRowFilter.ABSENT,
        SheetRowFilter.EMPTY
    )
    "three_term", "three_term_total", "all", "all_cont", "all_both", "all_total", "all_full_tab" -> listOf(
        SheetRowFilter.ALL,
        SheetRowFilter.FAIL,
        SheetRowFilter.PASS,
        SheetRowFilter.ZERO,
        SheetRowFilter.ABSENT,
        SheetRowFilter.EMPTY,
        SheetRowFilter.PARTIAL
    )
    "final_view" -> listOf(
        SheetRowFilter.ALL,
        SheetRowFilter.FAIL,
        SheetRowFilter.PASS,
        SheetRowFilter.ZERO,
        SheetRowFilter.ABSENT,
        SheetRowFilter.EMPTY
    )
    "attendance" -> listOf(
        SheetRowFilter.ALL,
        SheetRowFilter.ZERO,
        SheetRowFilter.EMPTY,
        SheetRowFilter.PARTIAL
    )
    "traits", "info" -> listOf(
        SheetRowFilter.ALL,
        SheetRowFilter.EMPTY,
        SheetRowFilter.PARTIAL
    )
    "remarks" -> listOf(
        SheetRowFilter.ALL,
        SheetRowFilter.EMPTY
    )
    else -> listOf(SheetRowFilter.ALL, SheetRowFilter.EMPTY)
}

private data class SubjectTermStatus(
    val hasAny: Boolean,
    val isPartial: Boolean,
    val isAbsent: Boolean,
    val hasZero: Boolean,
    val isFail: Boolean
)

private fun isZeroValue(v: Double?): Boolean = v != null && abs(v) < 1e-6

private fun inspectSubjectTerm(
    student: Student,
    sub: Sub,
    term: Int,
    checkComponentBreakdown: Boolean,
    settings: Settings
): SubjectTermStatus {
    val rules = settings.resultRules
    val precision = rules.markDecimalPrecision
    val contAbs = student.isCompAbsent(sub.key, term, "CONT")
    val wrAbs = sub.written > 0 && student.isCompAbsent(sub.key, term, "WR")
    val directCont = student.m[mk(sub.key, term, "CONT")]
    val directTotal = student.m[mk(sub.key, term, "TOTAL")]
    val compValues = sub.comps.map { c -> student.m[mk(sub.key, term, c.key)] }
    val wrVal = if (sub.written > 0) student.m[mk(sub.key, term, "WR")] else null

    val hasCont = contAbs || directCont != null || directTotal != null || compValues.any { it != null }
    val hasWr = sub.written > 0 && (wrAbs || wrVal != null)
    val hasAny = hasCont || hasWr
    val hasAllSides = if (sub.written > 0) (hasCont && hasWr) else hasCont

    val breakdownPartial = checkComponentBreakdown &&
        !contAbs &&
        directCont == null &&
        sub.comps.size > 1 &&
        compValues.any { it != null } &&
        compValues.any { it == null }

    val isPartial = hasAny && (!hasAllSides || breakdownPartial)
    val isAbsent = contAbs || wrAbs

    val totalIsZero = hasAny && !student.isSubFullyAbsent(sub, term) &&
        isZeroValue(student.total(sub, term, precision))
    val hasZero = if (checkComponentBreakdown) {
        isZeroValue(directCont) ||
            isZeroValue(directTotal) ||
            isZeroValue(wrVal) ||
            compValues.any { isZeroValue(it) } ||
            totalIsZero
    } else {
        (hasCont && !contAbs && isZeroValue(student.cont(sub, term, precision))) ||
            (hasWr && !wrAbs && isZeroValue(wrVal)) ||
            totalIsZero
    }

    val isFail = hasAny && ResultRulesEngine.isSubjectTermDisplayFailed(
        student = student,
        sub = sub,
        term = term,
        rules = rules,
        settings = settings
    )

    return SubjectTermStatus(
        hasAny = hasAny,
        isPartial = isPartial,
        isAbsent = isAbsent,
        hasZero = hasZero,
        isFail = isFail
    )
}

internal fun matchesSheetRowFilter(
    student: Student,
    filter: SheetRowFilter,
    mode: String,
    term: Int,
    subKey: String,
    visibleSubKeys: Set<String>,
    classActiveTerms: List<Int>,
    settings: Settings
): Boolean {
    if (filter == SheetRowFilter.ALL) return true
    val studentSubs = subjectsFor(student.cls, student.religion, settings)
    val activeStudentSub = studentSubs.find { it.key == subKey }

    return when (mode) {
        "subject", "sub_cont_detail", "term_summary", "sub_cont_only", "sub_wr_only", "sub_both" -> {
            val sub = activeStudentSub ?: return filter == SheetRowFilter.EMPTY
            val st = inspectSubjectTerm(
                student = student,
                sub = sub,
                term = term,
                checkComponentBreakdown = mode == "subject" || mode == "sub_cont_detail",
                settings = settings
            )
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.FAIL -> st.isFail
                SheetRowFilter.PASS -> st.hasAny && !st.isFail
                SheetRowFilter.ZERO -> st.hasZero
                SheetRowFilter.ABSENT -> st.isAbsent
                SheetRowFilter.EMPTY -> !st.hasAny
                SheetRowFilter.PARTIAL -> st.isPartial
            }
        }
        "three_term", "three_term_total" -> {
            val sub = activeStudentSub ?: return filter == SheetRowFilter.EMPTY
            val statuses = (1..3).map { t ->
                inspectSubjectTerm(student, sub, t, checkComponentBreakdown = false, settings = settings)
            }
            val anyData = statuses.any { it.hasAny }
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.FAIL -> statuses.any { it.isFail }
                SheetRowFilter.PASS -> anyData && statuses.none { it.isFail }
                SheetRowFilter.ZERO -> statuses.any { it.hasZero }
                SheetRowFilter.ABSENT -> statuses.any { it.isAbsent }
                SheetRowFilter.EMPTY -> !anyData
                SheetRowFilter.PARTIAL -> anyData && (statuses.any { !it.hasAny } || statuses.any { it.isPartial })
            }
        }
        "all", "all_cont", "all_both", "all_total", "all_full_tab" -> {
            val targetSubs = studentSubs.filter { visibleSubKeys.isEmpty() || it.key in visibleSubKeys }
            if (targetSubs.isEmpty()) return filter == SheetRowFilter.EMPTY
            val statuses = targetSubs.map { sub ->
                inspectSubjectTerm(student, sub, term, checkComponentBreakdown = false, settings = settings)
            }
            val anyData = statuses.any { it.hasAny }
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.FAIL -> statuses.any { it.isFail }
                SheetRowFilter.PASS -> anyData && statuses.none { it.isFail }
                SheetRowFilter.ZERO -> statuses.any { it.hasZero }
                SheetRowFilter.ABSENT -> statuses.any { it.isAbsent }
                SheetRowFilter.EMPTY -> !anyData
                SheetRowFilter.PARTIAL -> anyData && (statuses.any { !it.hasAny } || statuses.any { it.isPartial })
            }
        }
        "final_view" -> {
            val eval = ResultRulesEngine.evaluateStudent(
                student = student,
                rules = settings.resultRules,
                classActiveTerms = classActiveTerms,
                settings = settings
            )
            val termsToCheck = classActiveTerms.ifEmpty { listOf(1, 2, 3) }
            val targetSubs = studentSubs.filter { visibleSubKeys.isEmpty() || it.key in visibleSubKeys }
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.FAIL -> eval.hasAnyData && !eval.isPromoted
                SheetRowFilter.PASS -> eval.hasAnyData && eval.isPromoted
                SheetRowFilter.ZERO -> termsToCheck.any { t ->
                    targetSubs.any { sub ->
                        inspectSubjectTerm(student, sub, t, checkComponentBreakdown = false, settings = settings).hasZero
                    }
                }
                SheetRowFilter.ABSENT -> termsToCheck.any { t ->
                    targetSubs.any { sub ->
                        inspectSubjectTerm(student, sub, t, checkComponentBreakdown = false, settings = settings).isAbsent
                    }
                }
                SheetRowFilter.EMPTY -> !eval.hasAnyData
                SheetRowFilter.PARTIAL -> false
            }
        }
        "attendance" -> {
            val days = student.x["DAYS_$term"]?.trim().orEmpty()
            val pres = student.x["PRES_$term"]?.trim().orEmpty()
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.EMPTY -> days.isEmpty() && pres.isEmpty()
                SheetRowFilter.PARTIAL -> days.isEmpty() != pres.isEmpty()
                SheetRowFilter.ZERO -> isZeroValue(fromBn(pres).toDoubleOrNull()) || isZeroValue(fromBn(days).toDoubleOrNull())
                else -> true
            }
        }
        "traits" -> {
            val vals = listOf("ACT_$term", "DISC_$term", "COND_$term").map { student.x[it]?.trim().orEmpty() }
            val filled = vals.count { it.isNotEmpty() }
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.EMPTY -> filled == 0
                SheetRowFilter.PARTIAL -> filled in 1 until vals.size
                else -> true
            }
        }
        "remarks" -> {
            val rem = student.x["REM_$term"]?.trim().orEmpty()
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.EMPTY -> rem.isEmpty()
                else -> true
            }
        }
        "info" -> {
            val vals = listOf(student.guardian, student.mobile, student.village, student.religion).map { it.trim() }
            val filled = vals.count { it.isNotEmpty() }
            when (filter) {
                SheetRowFilter.ALL -> true
                SheetRowFilter.EMPTY -> filled == 0
                SheetRowFilter.PARTIAL -> filled in 1 until vals.size
                else -> true
            }
        }
        else -> true
    }
}

@Composable
internal fun BulkSheetFilterBar(
    filters: List<SheetRowFilter>,
    activeFilter: SheetRowFilter,
    counts: Map<SheetRowFilter, Int>,
    formatDigits: (String) -> String,
    onSelectFilter: (SheetRowFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.FilterList,
            contentDescription = "ফিল্টার",
            tint = if (activeFilter == SheetRowFilter.ALL) SlateMuted else TealPrimary,
            modifier = Modifier.size(13.dp)
        )
        filters.forEach { filter ->
            val selected = filter == activeFilter
            val count = counts[filter] ?: 0
            val (selectedBg, selectedFg, unselectedBorder) = when (filter) {
                SheetRowFilter.FAIL -> Triple(RoseDanger, Color.White, if (count > 0) RoseDanger.copy(alpha = 0.45f) else SlateOutline)
                SheetRowFilter.PASS -> Triple(EmeraldGrade, Color.White, if (count > 0) EmeraldGrade.copy(alpha = 0.4f) else SlateOutline)
                SheetRowFilter.ZERO,
                SheetRowFilter.ABSENT,
                SheetRowFilter.PARTIAL -> Triple(AmberNotice, Color.White, if (count > 0) AmberNotice.copy(alpha = 0.45f) else SlateOutline)
                SheetRowFilter.EMPTY -> Triple(SlateText, Color.White, SlateOutline)
                SheetRowFilter.ALL -> Triple(TealPrimary, Color.White, TealContainer)
            }
            val unselectedBg = when {
                count == 0 && filter != SheetRowFilter.ALL -> SlateBg.copy(alpha = 0.65f)
                filter == SheetRowFilter.FAIL -> RoseBg.copy(alpha = 0.55f)
                filter == SheetRowFilter.PASS -> EmeraldSoft.copy(alpha = 0.65f)
                filter == SheetRowFilter.ZERO || filter == SheetRowFilter.ABSENT || filter == SheetRowFilter.PARTIAL -> AmberBg.copy(alpha = 0.55f)
                filter == SheetRowFilter.ALL -> TealSoft
                else -> MaterialTheme.colorScheme.surface
            }
            val unselectedFg = when {
                count == 0 && filter != SheetRowFilter.ALL -> SlateMuted
                filter == SheetRowFilter.FAIL -> RoseDanger
                filter == SheetRowFilter.PASS -> EmeraldGrade
                filter == SheetRowFilter.ZERO || filter == SheetRowFilter.ABSENT || filter == SheetRowFilter.PARTIAL -> AmberNotice
                filter == SheetRowFilter.ALL -> TealDark
                else -> SlateText
            }
            Surface(
                onClick = { onSelectFilter(if (selected && filter != SheetRowFilter.ALL) SheetRowFilter.ALL else filter) },
                color = if (selected) selectedBg else unselectedBg,
                border = BorderStroke(1.dp, if (selected) selectedBg else unselectedBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(25.dp)
                    .testTag("sheet_filter_${filter.key}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "${filter.labelBn} (${formatDigits(count.toString())})",
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = if (selected || (count > 0 && filter == SheetRowFilter.FAIL)) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) selectedFg else unselectedFg,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

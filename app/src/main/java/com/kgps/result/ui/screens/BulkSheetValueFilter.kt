package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentEvalSummary
import com.kgps.result.Sub
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.hasSub
import com.kgps.result.isCompAbsent
import com.kgps.result.isSubFullyAbsent
import com.kgps.result.mk
import com.kgps.result.subjectsFor
import com.kgps.result.total
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.abs

internal enum class SheetSortOrder(val labelBn: String) {
    DEFAULT_ROLL("রোল (ডিফল্ট)"),
    HIGH_TO_LOW("বেশি → কম"),
    LOW_TO_HIGH("কম → বেশি")
}

internal enum class SheetValueMetric(
    val key: String,
    val labelBn: String,
    val shortLabelBn: String,
    val isPercent: Boolean,
    val unitHintBn: String
) {
    PRIMARY_MARK("mark", "নম্বর", "নম্বর", false, "যেমন: ৩৩ থেকে ১০০"),
    TOTAL_MARK("total", "মোট নম্বর", "মোট", false, "যেমন: ১৫০ থেকে ৫০০"),
    AVG_MARK("avg", "গড় নম্বর", "গড়", false, "যেমন: ৪০ থেকে ৯৫"),
    PERCENT("pct", "শতকরা হার (%)", "হার %", true, "০ থেকে ১০০"),
    ATT_PRESENT("att_pres", "উপস্থিতি (দিন)", "উপ.", false, "যেমন: ৩০ থেকে ৬৫"),
    ATT_AVG("att_avg", "গড় উপস্থিতি (দিন)", "গড় উপ.", false, "যেমন: ৩০ থেকে ৬৫"),
    ATT_RATE("att_rate", "উপস্থিতির হার (%)", "হার %", true, "০ থেকে ১০০")
}

internal data class SheetValueFilterState(
    val sortOrder: SheetSortOrder = SheetSortOrder.DEFAULT_ROLL,
    val metric: SheetValueMetric = SheetValueMetric.PRIMARY_MARK,
    val minText: String = "",
    val maxText: String = ""
) {
    val minVal: Double? get() = parseSheetNumericInput(minText)
    val maxVal: Double? get() = parseSheetNumericInput(maxText)
    val isInvalidRange: Boolean get() = minVal != null && maxVal != null && minVal!! > maxVal!!
    val isRangeActive: Boolean get() = (minVal != null || maxVal != null) && !isInvalidRange
    val isSortActive: Boolean get() = sortOrder != SheetSortOrder.DEFAULT_ROLL
    val isAnyActive: Boolean get() = isSortActive || isRangeActive

    fun formatRangeBadge(formatDigits: (String) -> String): String {
        val suffix = if (metric.isPercent) "%" else ""
        val min = minVal
        val max = maxVal
        fun fmtBound(v: Double): String {
            val asLong = v.toLong()
            val raw = if (abs(v - asLong.toDouble()) < 1e-6) {
                asLong.toString()
            } else {
                String.format(Locale.US, "%.1f", v).removeSuffix(".0")
            }
            return formatDigits(raw)
        }
        return when {
            min != null && max != null -> "${fmtBound(min)}–${fmtBound(max)}$suffix"
            min != null -> "≥ ${fmtBound(min)}$suffix"
            max != null -> "≤ ${fmtBound(max)}$suffix"
            else -> ""
        }
    }

    fun clearedRange(): SheetValueFilterState = copy(minText = "", maxText = "")
    fun resetAll(defaultMetric: SheetValueMetric = metric): SheetValueFilterState =
        SheetValueFilterState(sortOrder = SheetSortOrder.DEFAULT_ROLL, metric = defaultMetric)
}

internal fun parseSheetNumericInput(raw: String): Double? {
    val normalized = fromBn(raw).trim()
    if (normalized.isEmpty()) return null
    val parsed = normalized.toDoubleOrNull() ?: return null
    return if (parsed.isFinite()) parsed else null
}

internal fun availableValueMetricsForMode(mode: String): List<SheetValueMetric> = when (mode) {
    "subject", "term_summary", "sub_both", "sub_cont_only", "sub_cont_detail", "sub_wr_only" ->
        listOf(SheetValueMetric.PRIMARY_MARK, SheetValueMetric.PERCENT)
    "three_term", "three_term_total" ->
        listOf(SheetValueMetric.AVG_MARK, SheetValueMetric.TOTAL_MARK, SheetValueMetric.PERCENT)
    "all_cont", "all", "all_both", "all_total", "all_full_tab" ->
        listOf(SheetValueMetric.TOTAL_MARK, SheetValueMetric.PERCENT)
    "final_view" ->
        listOf(SheetValueMetric.AVG_MARK, SheetValueMetric.PERCENT, SheetValueMetric.ATT_RATE)
    "attendance" ->
        listOf(SheetValueMetric.ATT_PRESENT, SheetValueMetric.ATT_RATE)
    "three_term_attendance" ->
        listOf(SheetValueMetric.ATT_RATE, SheetValueMetric.ATT_AVG, SheetValueMetric.ATT_PRESENT)
    "class_attendance_summary" ->
        listOf(SheetValueMetric.ATT_RATE, SheetValueMetric.ATT_AVG)
    else -> emptyList()
}

internal fun valueFilterGroupKey(mode: String): String = when (mode) {
    "subject", "term_summary", "sub_both", "sub_cont_only", "sub_cont_detail", "sub_wr_only" -> "single_sub"
    "three_term", "three_term_total" -> "three_term_sub"
    "all_cont", "all", "all_both", "all_total", "all_full_tab" -> "all_sub"
    "final_view" -> "final"
    "attendance" -> "att_single"
    "three_term_attendance" -> "att_three"
    "class_attendance_summary" -> "att_class"
    else -> "none"
}

internal fun sanitizeValueFilterForMode(
    current: SheetValueFilterState,
    mode: String,
    groupChanged: Boolean
): SheetValueFilterState {
    val metrics = availableValueMetricsForMode(mode)
    if (metrics.isEmpty()) {
        return SheetValueFilterState()
    }
    val defaultMetric = metrics.first()
    if (groupChanged) {
        return SheetValueFilterState(metric = defaultMetric)
    }
    val safeMetric = if (current.metric in metrics) current.metric else defaultMetric
    return if (safeMetric == current.metric) current else current.copy(metric = safeMetric, minText = "", maxText = "")
}

internal fun extractStudentMetricValue(
    student: Student,
    mode: String,
    term: Int,
    subKey: String,
    visibleSubKeys: Set<String>,
    classActiveTerms: List<Int>,
    settings: Settings,
    metric: SheetValueMetric,
    precomputedEval: StudentEvalSummary? = null,
    activeSubFallback: Sub? = null
): Double? {
    val precision = settings.resultRules.markDecimalPrecision
    val studentSubs = subjectsFor(student.cls, student.religion, settings)
    val sub = studentSubs.find { it.key == subKey } ?: activeSubFallback

    return when (mode) {
        "subject", "term_summary", "sub_both" -> {
            val sDef = sub ?: return null
            if (!student.hasSub(sDef, term) || student.isSubFullyAbsent(sDef, term)) return null
            val tot = student.total(sDef, term, precision)
            if (metric == SheetValueMetric.PERCENT) {
                if (sDef.max > 0) (tot / sDef.max.toDouble()) * 100.0 else null
            } else tot
        }
        "sub_cont_only", "sub_cont_detail" -> {
            val sDef = sub ?: return null
            val contVal = resolveContinuousRawTotalOrNull(student, sDef, term) ?: return null
            val contMax = sDef.comps.sumOf { it.max }.takeIf { it > 0 } ?: sDef.max
            if (metric == SheetValueMetric.PERCENT) {
                if (contMax > 0) (contVal / contMax.toDouble()) * 100.0 else null
            } else contVal
        }
        "sub_wr_only" -> {
            val sDef = sub ?: return null
            if (sDef.written > 0) {
                if (student.isCompAbsent(sDef.key, term, "WR")) return null
                val wrVal = student.m[mk(sDef.key, term, "WR")] ?: return null
                if (metric == SheetValueMetric.PERCENT) {
                    (wrVal / sDef.written.toDouble()) * 100.0
                } else wrVal
            } else {
                val contVal = resolveContinuousRawTotalOrNull(student, sDef, term) ?: return null
                if (metric == SheetValueMetric.PERCENT) {
                    if (sDef.max > 0) (contVal / sDef.max.toDouble()) * 100.0 else null
                } else contVal
            }
        }
        "three_term", "three_term_total" -> {
            val sDef = sub ?: return null
            val entered = (1..3).filter { t -> student.hasSub(sDef, t) && !student.isSubFullyAbsent(sDef, t) }
            if (entered.isEmpty()) return null
            val sum = entered.sumOf { t -> student.total(sDef, t, precision) }
            val avg = sum / entered.size.toDouble()
            when (metric) {
                SheetValueMetric.TOTAL_MARK -> sum
                SheetValueMetric.PERCENT -> if (sDef.max > 0) (avg / sDef.max.toDouble()) * 100.0 else null
                else -> avg
            }
        }
        "all_cont", "all", "all_both", "all_total", "all_full_tab" -> {
            val targetSubs = studentSubs.filter { visibleSubKeys.isEmpty() || it.key in visibleSubKeys }
            var obtained = 0.0
            var maxSum = 0
            var hasAny = false
            targetSubs.forEach { stSub ->
                if (student.hasSub(stSub, term)) {
                    hasAny = true
                    obtained += student.total(stSub, term, precision)
                    maxSum += stSub.max
                }
            }
            if (!hasAny) return null
            if (metric == SheetValueMetric.PERCENT) {
                if (maxSum > 0) (obtained / maxSum.toDouble()) * 100.0 else null
            } else obtained
        }
        "final_view" -> {
            val eval = precomputedEval ?: ResultRulesEngine.evaluateStudent(
                student = student,
                rules = settings.resultRules,
                classActiveTerms = classActiveTerms,
                settings = settings
            )
            if (!eval.hasAnyData) return null
            when (metric) {
                SheetValueMetric.PERCENT -> eval.pct
                SheetValueMetric.ATT_RATE -> eval.attendancePct
                else -> eval.obtainedAvgTotal
            }
        }
        "attendance" -> {
            val entry = BulkSheetAttendanceCalc.computeStudentTerm(student, term)
            when (metric) {
                SheetValueMetric.ATT_RATE -> entry.ratePct
                else -> entry.present
            }
        }
        "three_term_attendance" -> {
            val summary = BulkSheetAttendanceCalc.computeStudentAttendance(student)
            when (metric) {
                SheetValueMetric.ATT_AVG -> summary.avgPresentPerTerm
                SheetValueMetric.ATT_PRESENT -> summary.totalPresent
                else -> summary.overallRatePct
            }
        }
        else -> null
    }
}

internal fun extractClassAttendanceMetricValue(
    summary: ClassAttendanceSummary,
    metric: SheetValueMetric
): Double? = when (metric) {
    SheetValueMetric.ATT_AVG -> summary.avgPresentPerStudentPerTerm
    else -> summary.overallRatePct
}

internal fun <T> applyValueFilterAndSort(
    items: List<T>,
    filter: SheetValueFilterState,
    tieBreakKey: (T) -> Int,
    valueProvider: (T) -> Double?
): List<T> {
    if (!filter.isAnyActive || items.isEmpty()) return items
    val paired = items.map { it to valueProvider(it) }
    val min = if (filter.isRangeActive) filter.minVal else null
    val max = if (filter.isRangeActive) filter.maxVal else null
    val epsilon = 1e-9

    val filtered = if (filter.isRangeActive) {
        paired.filter { (_, v) ->
            v != null &&
                (min == null || v >= min - epsilon) &&
                (max == null || v <= max + epsilon)
        }
    } else {
        paired
    }

    return when (filter.sortOrder) {
        SheetSortOrder.DEFAULT_ROLL -> filtered.map { it.first }
        SheetSortOrder.HIGH_TO_LOW -> {
            val (withVal, withoutVal) = filtered.partition { it.second != null }
            val sortedWith = withVal.sortedWith(
                compareByDescending<Pair<T, Double?>> { it.second!! }
                    .thenBy { tieBreakKey(it.first) }
            )
            val sortedWithout = withoutVal.sortedBy { tieBreakKey(it.first) }
            (sortedWith + sortedWithout).map { it.first }
        }
        SheetSortOrder.LOW_TO_HIGH -> {
            val (withVal, withoutVal) = filtered.partition { it.second != null }
            val sortedWith = withVal.sortedWith(
                compareBy<Pair<T, Double?>> { it.second!! }
                    .thenBy { tieBreakKey(it.first) }
            )
            val sortedWithout = withoutVal.sortedBy { tieBreakKey(it.first) }
            (sortedWith + sortedWithout).map { it.first }
        }
    }
}

@Composable
internal fun BulkSheetValueFilterChips(
    valueFilter: SheetValueFilterState,
    availableMetrics: List<SheetValueMetric>,
    formatDigits: (String) -> String,
    onToggleSort: (SheetSortOrder) -> Unit,
    onOpenRangeDialog: () -> Unit,
    onClearAll: () -> Unit
) {
    if (availableMetrics.isEmpty()) return
    val isHighLow = valueFilter.sortOrder == SheetSortOrder.HIGH_TO_LOW
    val isLowHigh = valueFilter.sortOrder == SheetSortOrder.LOW_TO_HIGH
    val isRangeActive = valueFilter.isRangeActive
    val rangeLabel = if (isRangeActive) {
        "${valueFilter.metric.shortLabelBn}: ${valueFilter.formatRangeBadge(formatDigits)}"
    } else {
        "মান ফিল্টার"
    }

    ValueFilterChipButton(
        selected = isHighLow,
        selectedBg = IndigoOffice,
        unselectedBg = IndigoSoft.copy(alpha = 0.7f),
        unselectedBorder = IndigoOffice.copy(alpha = 0.35f),
        unselectedFg = IndigoOffice,
        testTag = "sheet_sort_high_low",
        onClick = {
            onToggleSort(if (isHighLow) SheetSortOrder.DEFAULT_ROLL else SheetSortOrder.HIGH_TO_LOW)
        }
    ) { fg ->
        Icon(Icons.Rounded.ArrowDownward, contentDescription = "বেশি থেকে কম সাজান", tint = fg, modifier = Modifier.size(12.dp))
        Text("বেশি→কম", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, softWrap = false)
    }

    ValueFilterChipButton(
        selected = isLowHigh,
        selectedBg = IndigoOffice,
        unselectedBg = IndigoSoft.copy(alpha = 0.7f),
        unselectedBorder = IndigoOffice.copy(alpha = 0.35f),
        unselectedFg = IndigoOffice,
        testTag = "sheet_sort_low_high",
        onClick = {
            onToggleSort(if (isLowHigh) SheetSortOrder.DEFAULT_ROLL else SheetSortOrder.LOW_TO_HIGH)
        }
    ) { fg ->
        Icon(Icons.Rounded.ArrowUpward, contentDescription = "কম থেকে বেশি সাজান", tint = fg, modifier = Modifier.size(12.dp))
        Text("কম→বেশি", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, softWrap = false)
    }

    ValueFilterChipButton(
        selected = isRangeActive,
        selectedBg = TealPrimary,
        unselectedBg = TealSoft,
        unselectedBorder = TealContainer,
        unselectedFg = TealDark,
        testTag = "sheet_value_range_btn",
        onClick = onOpenRangeDialog
    ) { fg ->
        Icon(Icons.Rounded.Tune, contentDescription = "মান পরিসর ফিল্টার", tint = fg, modifier = Modifier.size(12.dp))
        Text(rangeLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, softWrap = false)
    }

    if (valueFilter.isAnyActive) {
        ValueFilterChipButton(
            selected = false,
            selectedBg = RoseDanger,
            unselectedBg = MaterialTheme.colorScheme.surface,
            unselectedBorder = SlateOutline,
            unselectedFg = SlateMuted,
            testTag = "sheet_value_clear_btn",
            onClick = onClearAll
        ) { fg ->
            Icon(Icons.Rounded.Close, contentDescription = "মান ফিল্টার ও সাজানো রিসেট", tint = fg, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun ValueFilterChipButton(
    selected: Boolean,
    selectedBg: Color,
    unselectedBg: Color,
    unselectedBorder: Color,
    unselectedFg: Color,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val fg = if (selected) Color.White else unselectedFg
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            color = if (selected) selectedBg else unselectedBg,
            border = BorderStroke(1.dp, if (selected) selectedBg else unselectedBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(27.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                content(fg)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BulkSheetValueRangeDialog(
    initialState: SheetValueFilterState,
    availableMetrics: List<SheetValueMetric>,
    isAttendanceMode: Boolean,
    useBnDigits: Boolean,
    formatDigits: (String) -> String,
    onDismiss: () -> Unit,
    onApply: (SheetValueFilterState) -> Unit
) {
    val defaultMetric = availableMetrics.firstOrNull() ?: SheetValueMetric.PRIMARY_MARK
    var selectedMetric by remember(initialState.metric) {
        mutableStateOf(if (initialState.metric in availableMetrics) initialState.metric else defaultMetric)
    }
    var selectedSort by remember(initialState.sortOrder) { mutableStateOf(initialState.sortOrder) }
    var minText by remember(initialState.minText) {
        mutableStateOf(if (initialState.minText.isNotEmpty()) formatDigits(initialState.minText) else "")
    }
    var maxText by remember(initialState.maxText) {
        mutableStateOf(if (initialState.maxText.isNotEmpty()) formatDigits(initialState.maxText) else "")
    }

    fun sanitizeInput(raw: String): String {
        val en = fromBn(raw)
        val sb = StringBuilder()
        var dotSeen = false
        for (ch in en) {
            when {
                ch.isDigit() -> sb.append(ch)
                ch == '.' && !dotSeen -> {
                    dotSeen = true
                    sb.append(ch)
                }
            }
        }
        val clean = sb.toString().take(7)
        return if (useBnDigits) bn(clean) else clean
    }

    val parsedMin = parseSheetNumericInput(minText)
    val parsedMax = parseSheetNumericInput(maxText)
    val rangeInvalid = parsedMin != null && parsedMax != null && parsedMin > parsedMax

    val quickPresets: List<Triple<String, String, String>> = when {
        selectedMetric == SheetValueMetric.ATT_RATE -> listOf(
            Triple("৯০%+", "90", ""),
            Triple("৭৫%+", "75", ""),
            Triple("৫০–৭৪%", "50", "74.9"),
            Triple("< ৭৫%", "", "74.9"),
            Triple("< ৫০%", "", "49.9")
        )
        selectedMetric == SheetValueMetric.PERCENT -> listOf(
            Triple("৮০%+", "80", ""),
            Triple("৬০–৭৯%", "60", "79.9"),
            Triple("৩৩–৫৯%", "33", "59.9"),
            Triple("< ৩৩%", "", "32.9")
        )
        !isAttendanceMode && (selectedMetric == SheetValueMetric.PRIMARY_MARK || selectedMetric == SheetValueMetric.AVG_MARK) -> listOf(
            Triple("৮০+", "80", ""),
            Triple("৬০–৭৯", "60", "79.9"),
            Triple("৪০–৫৯", "40", "59.9"),
            Triple("< ৩৩", "", "32.9")
        )
        else -> emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "মান ফিল্টার ও সাজানো",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SlateText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (availableMetrics.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "কোন মানের ওপর ভিত্তি করে:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            availableMetrics.forEach { m ->
                                val active = m == selectedMetric
                                ValueFilterChipButton(
                                    selected = active,
                                    selectedBg = TealPrimary,
                                    unselectedBg = TealSoft,
                                    unselectedBorder = TealContainer,
                                    unselectedFg = TealDark,
                                    testTag = "sheet_value_metric_${m.key}",
                                    onClick = { selectedMetric = m }
                                ) { fg ->
                                    Text(m.shortLabelBn, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "সাজানোর ক্রম:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        SheetSortOrder.entries.forEach { order ->
                            val active = order == selectedSort
                            ValueFilterChipButton(
                                selected = active,
                                selectedBg = IndigoOffice,
                                unselectedBg = IndigoSoft.copy(alpha = 0.7f),
                                unselectedBorder = IndigoOffice.copy(alpha = 0.3f),
                                unselectedFg = IndigoOffice,
                                testTag = "sheet_value_sort_${order.name.lowercase(Locale.US)}",
                                onClick = { selectedSort = order }
                            ) { fg ->
                                Text(order.labelBn, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = fg)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${selectedMetric.labelBn} পরিসর (Low – High):",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = sanitizeInput(it) },
                            label = { Text("সর্বনিম্ন (Low)", fontSize = 11.sp) },
                            placeholder = { Text(formatDigits("0"), fontSize = 12.sp) },
                            singleLine = true,
                            isError = rangeInvalid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_value_min_input")
                        )
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = { maxText = sanitizeInput(it) },
                            label = { Text("সর্বোচ্চ (High)", fontSize = 11.sp) },
                            placeholder = {
                                Text(
                                    formatDigits(if (selectedMetric.isPercent) "100" else "100"),
                                    fontSize = 12.sp
                                )
                            },
                            singleLine = true,
                            isError = rangeInvalid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_value_max_input")
                        )
                    }
                    Text(
                        text = if (rangeInvalid) {
                            "সর্বনিম্ন মান সর্বোচ্চ মানের চেয়ে বেশি হতে পারবে না"
                        } else {
                            "${selectedMetric.unitHintBn} · যেকোনো একটি ঘর ফাঁকা রাখা যাবে"
                        },
                        fontSize = 10.5.sp,
                        color = if (rangeInvalid) RoseDanger else SlateMuted
                    )
                }

                if (quickPresets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "দ্রুত বাছাই:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            quickPresets.forEach { (label, lo, hi) ->
                                ValueFilterChipButton(
                                    selected = fromBn(minText).trim() == lo && fromBn(maxText).trim() == hi,
                                    selectedBg = TealPrimary,
                                    unselectedBg = MaterialTheme.colorScheme.surface,
                                    unselectedBorder = SlateOutline,
                                    unselectedFg = SlateText,
                                    testTag = "sheet_value_preset_${lo}_${hi}",
                                    onClick = {
                                        minText = if (lo.isNotEmpty()) formatDigits(lo) else ""
                                        maxText = if (hi.isNotEmpty()) formatDigits(hi) else ""
                                    }
                                ) { fg ->
                                    Text(formatDigits(label), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = fg)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        SheetValueFilterState(
                            sortOrder = selectedSort,
                            metric = selectedMetric,
                            minText = fromBn(minText).trim(),
                            maxText = fromBn(maxText).trim()
                        )
                    )
                },
                enabled = !rangeInvalid,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sheet_value_filter_apply_btn")
            ) {
                Text("প্রয়োগ", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (minText.isNotEmpty() || maxText.isNotEmpty() || selectedSort != SheetSortOrder.DEFAULT_ROLL) {
                    OutlinedButton(
                        onClick = {
                            onApply(SheetValueFilterState(sortOrder = SheetSortOrder.DEFAULT_ROLL, metric = defaultMetric))
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sheet_value_filter_reset_btn")
                    ) {
                        Text("রিসেট", fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        }
    )
}

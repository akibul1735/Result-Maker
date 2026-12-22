package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.fromBn
import com.kgps.result.termNameBn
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
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.abs

internal data class StudentTermAttendance(
    val term: Int,
    val days: Double?,
    val present: Double?,
    val ratePct: Double?,
    val isInvalid: Boolean
)

internal data class StudentThreeTermAttendance(
    val terms: List<StudentTermAttendance>,
    val totalDays: Double?,
    val totalPresent: Double?,
    val enteredDaysTerms: Int,
    val enteredPresentTerms: Int,
    val avgDaysPerTerm: Double?,
    val avgPresentPerTerm: Double?,
    val overallRatePct: Double?,
    val hasInvalidTerm: Boolean
) {
    fun termEntry(term: Int): StudentTermAttendance =
        terms.firstOrNull { it.term == term } ?: StudentTermAttendance(term, null, null, null, false)
}

internal data class ClassTermAttendance(
    val term: Int,
    val enteredPresentCount: Int,
    val enteredDaysCount: Int,
    val totalDays: Double,
    val totalPresent: Double,
    val matchedDays: Double,
    val matchedPresent: Double,
    val commonDays: Int?,
    val avgDaysPerStudent: Double?,
    val avgPresentPerStudent: Double?,
    val ratePct: Double?
)

internal data class ClassAttendanceSummary(
    val cls: Int,
    val labelBn: String,
    val shortLabelBn: String,
    val studentCount: Int,
    val terms: List<ClassTermAttendance>,
    val totalDays: Double,
    val totalPresent: Double,
    val matchedDays: Double,
    val matchedPresent: Double,
    val activeTermCount: Int,
    val avgDaysPerStudentPerTerm: Double?,
    val avgPresentPerStudentPerTerm: Double?,
    val avgTotalDaysPerStudent: Double?,
    val avgTotalPresentPerStudent: Double?,
    val overallRatePct: Double?
) {
    fun termEntry(term: Int): ClassTermAttendance =
        terms.firstOrNull { it.term == term } ?: ClassTermAttendance(
            term = term,
            enteredPresentCount = 0,
            enteredDaysCount = 0,
            totalDays = 0.0,
            totalPresent = 0.0,
            matchedDays = 0.0,
            matchedPresent = 0.0,
            commonDays = null,
            avgDaysPerStudent = null,
            avgPresentPerStudent = null,
            ratePct = null
        )
}

internal object BulkSheetAttendanceCalc {

    fun parseNonNegNumber(raw: String?): Double? {
        val clean = fromBn(raw.orEmpty()).trim()
        if (clean.isEmpty()) return null
        val parsed = clean.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed < 0.0) return null
        return parsed
    }

    fun computeStudentTerm(student: Student, term: Int): StudentTermAttendance {
        val days = parseNonNegNumber(student.x["DAYS_$term"])
        val present = parseNonNegNumber(student.x["PRES_$term"])
        val validDays = days?.takeIf { it > 0.0 }
        val isInvalid = days != null && present != null && present > days
        val ratePct = if (validDays != null && present != null) {
            (present.coerceAtMost(validDays) / validDays) * 100.0
        } else {
            null
        }
        return StudentTermAttendance(
            term = term,
            days = days,
            present = present,
            ratePct = ratePct,
            isInvalid = isInvalid
        )
    }

    fun computeStudentAttendance(student: Student): StudentThreeTermAttendance {
        val termEntries = (1..3).map { t -> computeStudentTerm(student, t) }
        val daysList = termEntries.mapNotNull { it.days }
        val presList = termEntries.mapNotNull { it.present }
        val totalDays = if (daysList.isNotEmpty()) daysList.sum() else null
        val totalPresent = if (presList.isNotEmpty()) presList.sum() else null
        val avgDays = if (daysList.isNotEmpty()) daysList.sum() / daysList.size.toDouble() else null
        val avgPres = if (presList.isNotEmpty()) presList.sum() / presList.size.toDouble() else null
        val overallRate = ResultRulesEngine.attendancePctFor(student, listOf(1, 2, 3))
        return StudentThreeTermAttendance(
            terms = termEntries,
            totalDays = totalDays,
            totalPresent = totalPresent,
            enteredDaysTerms = daysList.size,
            enteredPresentTerms = presList.size,
            avgDaysPerTerm = avgDays,
            avgPresentPerTerm = avgPres,
            overallRatePct = overallRate,
            hasInvalidTerm = termEntries.any { it.isInvalid }
        )
    }

    fun computeClassAttendance(
        cls: Int,
        classStudents: List<Student>,
        settings: Settings
    ): ClassAttendanceSummary {
        val studentSummaries = classStudents.map { computeStudentAttendance(it) }
        val termSummaries = (1..3).map { t ->
            var enteredPres = 0
            var enteredDays = 0
            var sumDays = 0.0
            var sumPres = 0.0
            var matchedDays = 0.0
            var matchedPres = 0.0
            val dayFreq = mutableMapOf<Int, Int>()
            studentSummaries.forEach { st ->
                val e = st.termEntry(t)
                if (e.days != null && e.days > 0.0) {
                    enteredDays++
                    sumDays += e.days
                    val rounded = e.days.toInt()
                    dayFreq[rounded] = (dayFreq[rounded] ?: 0) + 1
                }
                if (e.present != null) {
                    enteredPres++
                    sumPres += e.present
                }
                if (e.days != null && e.days > 0.0 && e.present != null) {
                    matchedDays += e.days
                    matchedPres += e.present.coerceAtMost(e.days)
                }
            }
            val commonDays = dayFreq.entries
                .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenByDescending { it.key })
                .firstOrNull()?.key
            ClassTermAttendance(
                term = t,
                enteredPresentCount = enteredPres,
                enteredDaysCount = enteredDays,
                totalDays = sumDays,
                totalPresent = sumPres,
                matchedDays = matchedDays,
                matchedPresent = matchedPres,
                commonDays = commonDays,
                avgDaysPerStudent = if (enteredDays > 0) sumDays / enteredDays.toDouble() else null,
                avgPresentPerStudent = if (enteredPres > 0) sumPres / enteredPres.toDouble() else null,
                ratePct = if (matchedDays > 0.0) (matchedPres / matchedDays) * 100.0 else null
            )
        }

        val totalDays = termSummaries.sumOf { it.totalDays }
        val totalPres = termSummaries.sumOf { it.totalPresent }
        val matchedDays = termSummaries.sumOf { it.matchedDays }
        val matchedPres = termSummaries.sumOf { it.matchedPresent }
        val activeTermCount = termSummaries.count { it.enteredPresentCount > 0 || it.enteredDaysCount > 0 }

        val studentAvgDays = studentSummaries.mapNotNull { it.avgDaysPerTerm }
        val studentAvgPres = studentSummaries.mapNotNull { it.avgPresentPerTerm }
        val studentTotDays = studentSummaries.mapNotNull { it.totalDays }
        val studentTotPres = studentSummaries.mapNotNull { it.totalPresent }

        return ClassAttendanceSummary(
            cls = cls,
            labelBn = classNameBn(cls, settings),
            shortLabelBn = classShortBn(cls, settings),
            studentCount = classStudents.count { it.name.isNotBlank() },
            terms = termSummaries,
            totalDays = totalDays,
            totalPresent = totalPres,
            matchedDays = matchedDays,
            matchedPresent = matchedPres,
            activeTermCount = activeTermCount,
            avgDaysPerStudentPerTerm = if (studentAvgDays.isNotEmpty()) studentAvgDays.average() else null,
            avgPresentPerStudentPerTerm = if (studentAvgPres.isNotEmpty()) studentAvgPres.average() else null,
            avgTotalDaysPerStudent = if (studentTotDays.isNotEmpty()) studentTotDays.average() else null,
            avgTotalPresentPerStudent = if (studentTotPres.isNotEmpty()) studentTotPres.average() else null,
            overallRatePct = if (matchedDays > 0.0) (matchedPres / matchedDays) * 100.0 else null
        )
    }

    fun computeSchoolAttendanceTotal(
        classSummaries: List<ClassAttendanceSummary>,
        labelBn: String = "মোট / গড় (বিদ্যালয়)"
    ): ClassAttendanceSummary {
        val totalStudents = classSummaries.sumOf { it.studentCount }
        val termSummaries = (1..3).map { t ->
            val entries = classSummaries.map { it.termEntry(t) }
            val enteredPres = entries.sumOf { it.enteredPresentCount }
            val enteredDays = entries.sumOf { it.enteredDaysCount }
            val sumDays = entries.sumOf { it.totalDays }
            val sumPres = entries.sumOf { it.totalPresent }
            val matchedDays = entries.sumOf { it.matchedDays }
            val matchedPres = entries.sumOf { it.matchedPresent }
            val commonDays = entries.mapNotNull { it.commonDays }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
            ClassTermAttendance(
                term = t,
                enteredPresentCount = enteredPres,
                enteredDaysCount = enteredDays,
                totalDays = sumDays,
                totalPresent = sumPres,
                matchedDays = matchedDays,
                matchedPresent = matchedPres,
                commonDays = commonDays,
                avgDaysPerStudent = if (enteredDays > 0) sumDays / enteredDays.toDouble() else null,
                avgPresentPerStudent = if (enteredPres > 0) sumPres / enteredPres.toDouble() else null,
                ratePct = if (matchedDays > 0.0) (matchedPres / matchedDays) * 100.0 else null
            )
        }
        val totalDays = termSummaries.sumOf { it.totalDays }
        val totalPres = termSummaries.sumOf { it.totalPresent }
        val matchedDays = termSummaries.sumOf { it.matchedDays }
        val matchedPres = termSummaries.sumOf { it.matchedPresent }
        val totalEnteredDaysSlots = termSummaries.sumOf { it.enteredDaysCount }
        val totalEnteredPresSlots = termSummaries.sumOf { it.enteredPresentCount }
        val activeTermCount = termSummaries.count { it.enteredPresentCount > 0 || it.enteredDaysCount > 0 }
        val classAvgTotDays = classSummaries.mapNotNull { it.avgTotalDaysPerStudent }
        val classAvgTotPres = classSummaries.mapNotNull { it.avgTotalPresentPerStudent }
        return ClassAttendanceSummary(
            cls = -1,
            labelBn = labelBn,
            shortLabelBn = "মোট",
            studentCount = totalStudents,
            terms = termSummaries,
            totalDays = totalDays,
            totalPresent = totalPres,
            matchedDays = matchedDays,
            matchedPresent = matchedPres,
            activeTermCount = activeTermCount,
            avgDaysPerStudentPerTerm = if (totalEnteredDaysSlots > 0) totalDays / totalEnteredDaysSlots.toDouble() else null,
            avgPresentPerStudentPerTerm = if (totalEnteredPresSlots > 0) totalPres / totalEnteredPresSlots.toDouble() else null,
            avgTotalDaysPerStudent = if (classAvgTotDays.isNotEmpty()) classAvgTotDays.average() else null,
            avgTotalPresentPerStudent = if (classAvgTotPres.isNotEmpty()) classAvgTotPres.average() else null,
            overallRatePct = if (matchedDays > 0.0) (matchedPres / matchedDays) * 100.0 else null
        )
    }
}

internal fun formatAttendanceNumber(value: Double?, formatDigits: (String) -> String, decimals: Int = 1): String {
    if (value == null || !value.isFinite()) return "—"
    val roundedInt = value.toLong()
    val raw = if (abs(value - roundedInt.toDouble()) < 0.05) {
        roundedInt.toString()
    } else {
        String.format(Locale.US, "%.${decimals}f", value).removeSuffix(".0")
    }
    return formatDigits(raw)
}

internal fun formatAttendanceRate(value: Double?, formatDigits: (String) -> String): String {
    if (value == null || !value.isFinite()) return "—"
    return "${formatAttendanceNumber(value, formatDigits, decimals = 1)}%"
}

private fun attendanceRateColors(ratePct: Double?, isInvalid: Boolean = false): Pair<Color, Color> = when {
    isInvalid -> AmberBg to AmberNotice
    ratePct == null -> SlateBg to SlateMuted
    ratePct >= 80.0 -> EmeraldSoft to EmeraldGrade
    ratePct >= 60.0 -> TealContainer.copy(alpha = 0.28f) to TealPrimary
    else -> RoseBg to RoseDanger
}

internal val ATT_3T_DAYS_COL_W = 58.dp
internal val ATT_3T_PRES_COL_W = 58.dp
internal val ATT_3T_RATE_COL_W = 56.dp
internal val ATT_3T_SUM_DAYS_W = 56.dp
internal val ATT_3T_SUM_PRES_W = 56.dp
internal val ATT_3T_SUM_AVG_W = 58.dp
internal val ATT_3T_SUM_RATE_W = 60.dp

@Composable
internal fun BulkSheetAttendanceSummaryStrip(
    mode: String,
    term: Int,
    classSummary: ClassAttendanceSummary,
    schoolSummary: ClassAttendanceSummary,
    canEditAttendance: Boolean,
    formatDigits: (String) -> String,
    onSelectMode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TealContainer),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sheet_att_summary_strip")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canEditAttendance) {
                    AttendanceModeTabChip(
                        label = "একক প্রান্তিক",
                        selected = mode == "attendance",
                        testTag = "sheet_att_tab_single",
                        onClick = { onSelectMode("attendance") }
                    )
                    AttendanceModeTabChip(
                        label = "৩ প্রান্তিক",
                        selected = mode == "three_term_attendance",
                        testTag = "sheet_att_tab_three_term",
                        onClick = { onSelectMode("three_term_attendance") }
                    )
                }
                AttendanceModeTabChip(
                    label = "শ্রেণিভেদে",
                    selected = mode == "class_attendance_summary",
                    testTag = "sheet_att_tab_class_wise",
                    onClick = { onSelectMode("class_attendance_summary") }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (mode) {
                    "attendance" -> {
                        val tEntry = classSummary.termEntry(term)
                        AttKpiPill(
                            label = "এন্ট্রি",
                            value = "${formatDigits(tEntry.enteredPresentCount.toString())}/${formatDigits(classSummary.studentCount.toString())}",
                            bg = SlateBg,
                            fg = SlateText,
                            modifier = Modifier.weight(1f)
                        )
                        AttKpiPill(
                            label = "গড় উপ.",
                            value = tEntry.avgPresentPerStudent?.let { "${formatAttendanceNumber(it, formatDigits)} দিন" } ?: "—",
                            bg = TealSoft,
                            fg = TealDark,
                            modifier = Modifier.weight(1f)
                        )
                        val (rBg, rFg) = attendanceRateColors(tEntry.ratePct)
                        val termRateLabel = when (term) {
                            1 -> "১ম প্রা. হার"
                            2 -> "২য় প্রা. হার"
                            else -> "৩য় প্রা. হার"
                        }
                        AttKpiPill(
                            label = termRateLabel,
                            value = formatAttendanceRate(tEntry.ratePct, formatDigits),
                            bg = rBg,
                            fg = rFg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    "three_term_attendance" -> {
                        AttKpiPill(
                            label = "শিক্ষার্থী",
                            value = "${formatDigits(classSummary.studentCount.toString())} জন",
                            bg = SlateBg,
                            fg = SlateText,
                            modifier = Modifier.weight(0.9f)
                        )
                        AttKpiPill(
                            label = "গড়/প্রা.",
                            value = classSummary.avgPresentPerStudentPerTerm?.let { "${formatAttendanceNumber(it, formatDigits)} দিন" } ?: "—",
                            bg = TealSoft,
                            fg = TealDark,
                            modifier = Modifier.weight(1.05f)
                        )
                        val (rBg, rFg) = attendanceRateColors(classSummary.overallRatePct)
                        AttKpiPill(
                            label = "৩ প্রা. হার",
                            value = formatAttendanceRate(classSummary.overallRatePct, formatDigits),
                            bg = rBg,
                            fg = rFg,
                            modifier = Modifier.weight(1.05f)
                        )
                    }
                    else -> {
                        AttKpiPill(
                            label = "মোট ছাত্র",
                            value = "${formatDigits(schoolSummary.studentCount.toString())} জন",
                            bg = SlateBg,
                            fg = SlateText,
                            modifier = Modifier.weight(0.95f)
                        )
                        AttKpiPill(
                            label = "গড়/প্রা.",
                            value = schoolSummary.avgPresentPerStudentPerTerm?.let { "${formatAttendanceNumber(it, formatDigits)} দিন" } ?: "—",
                            bg = IndigoSoft,
                            fg = IndigoOffice,
                            modifier = Modifier.weight(1f)
                        )
                        val (rBg, rFg) = attendanceRateColors(schoolSummary.overallRatePct)
                        AttKpiPill(
                            label = "মোট হার",
                            value = formatAttendanceRate(schoolSummary.overallRatePct, formatDigits),
                            bg = rBg,
                            fg = rFg,
                            modifier = Modifier.weight(1.05f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceModeTabChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            color = if (selected) TealPrimary else TealSoft,
            border = BorderStroke(1.dp, if (selected) TealPrimary else TealContainer),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.height(30.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else TealDark,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun AttKpiPill(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(7.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = value,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun ThreeTermAttendanceHeaderRow(
    canEdit: Boolean,
    height: Dp
) {
    (1..3).forEach { t ->
        val groupW = ATT_3T_DAYS_COL_W + 1.dp + ATT_3T_PRES_COL_W + 1.dp + ATT_3T_RATE_COL_W
        Column(Modifier.width(groupW).height(height)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .background(TealSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = termNameBn(t),
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = SlateOutline)
            Row(Modifier.fillMaxWidth().weight(1f)) {
                GroupedSubHeaderCell("কার্য.", if (canEdit) "দিন" else "দেখা", ATT_3T_DAYS_COL_W, isComputed = false)
                Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                GroupedSubHeaderCell("উপ.", if (canEdit) "দিন" else "দেখা", ATT_3T_PRES_COL_W, isComputed = false)
                Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                GroupedSubHeaderCell("হার %", "শতাংশ", ATT_3T_RATE_COL_W, isComputed = true)
            }
        }
        Box(Modifier.width(1.dp).height(height).background(SlateOutline))
    }

    val summaryGroupW = ATT_3T_SUM_DAYS_W + 1.dp + ATT_3T_SUM_PRES_W + 1.dp + ATT_3T_SUM_AVG_W + 1.dp + ATT_3T_SUM_RATE_W
    Column(Modifier.width(summaryGroupW).height(height)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(IndigoSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "৩ প্রান্তিক মোট, গড় ও হার",
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                color = IndigoOffice,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(color = SlateOutline)
        Row(Modifier.fillMaxWidth().weight(1f)) {
            GroupedSubHeaderCell("মোট কা.", "দিন", ATT_3T_SUM_DAYS_W, isComputed = true)
            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
            GroupedSubHeaderCell("মোট উপ.", "দিন", ATT_3T_SUM_PRES_W, isComputed = true)
            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
            GroupedSubHeaderCell("গড় উপ.", "দিন/প্রা.", ATT_3T_SUM_AVG_W, isComputed = true)
            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
            GroupedSubHeaderCell("হার %", "মোট", ATT_3T_SUM_RATE_W, isComputed = true)
        }
    }
    Box(Modifier.width(1.dp).height(height).background(SlateOutline))
}

@Composable
private fun GroupedSubHeaderCell(
    title: String,
    sub: String,
    width: Dp,
    isComputed: Boolean
) {
    Column(
        Modifier
            .width(width)
            .fillMaxHeight()
            .background(if (isComputed) TealContainer.copy(alpha = 0.22f) else Color.Transparent)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color = if (isComputed) TealDark else SlateText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            color = if (isComputed) TealPrimary else SlateMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ThreeTermAttendanceStudentTermRateCell(
    student: Student,
    term: Int,
    isRowSelected: Boolean,
    formatDigits: (String) -> String
) {
    val entry = BulkSheetAttendanceCalc.computeStudentTerm(student, term)
    val (bg, fg) = if (isRowSelected) {
        TealContainer to TealDark
    } else {
        attendanceRateColors(entry.ratePct, entry.isInvalid)
    }
    SheetComputedCell(
        text = formatAttendanceRate(entry.ratePct, formatDigits),
        bg = bg,
        fg = fg,
        bold = entry.ratePct != null,
        width = ATT_3T_RATE_COL_W
    )
}

@Composable
internal fun ThreeTermAttendanceStudentSummaryCells(
    student: Student,
    isRowSelected: Boolean,
    formatDigits: (String) -> String
) {
    val summary = BulkSheetAttendanceCalc.computeStudentAttendance(student)
    val baseBg = if (isRowSelected) TealContainer else SlateBg
    SheetComputedCell(
        text = formatAttendanceNumber(summary.totalDays, formatDigits, decimals = 0),
        bg = baseBg,
        fg = if (summary.totalDays != null) SlateText else SlateMuted,
        bold = summary.totalDays != null,
        width = ATT_3T_SUM_DAYS_W
    )
    SheetComputedCell(
        text = formatAttendanceNumber(summary.totalPresent, formatDigits, decimals = 0),
        bg = if (isRowSelected) TealContainer else TealSoft,
        fg = if (summary.totalPresent != null) TealDark else SlateMuted,
        bold = summary.totalPresent != null,
        width = ATT_3T_SUM_PRES_W
    )
    SheetComputedCell(
        text = formatAttendanceNumber(summary.avgPresentPerTerm, formatDigits, decimals = 1),
        bg = if (isRowSelected) TealContainer else IndigoSoft,
        fg = if (summary.avgPresentPerTerm != null) IndigoOffice else SlateMuted,
        bold = summary.avgPresentPerTerm != null,
        width = ATT_3T_SUM_AVG_W
    )
    val (rBg, rFg) = if (isRowSelected) {
        TealContainer to TealDark
    } else {
        attendanceRateColors(summary.overallRatePct, summary.hasInvalidTerm)
    }
    SheetComputedCell(
        text = formatAttendanceRate(summary.overallRatePct, formatDigits),
        bg = rBg,
        fg = rFg,
        bold = summary.overallRatePct != null,
        width = ATT_3T_SUM_RATE_W
    )
}

@Composable
internal fun AttendanceClassFooterRow(
    mode: String,
    term: Int,
    summary: ClassAttendanceSummary,
    hScroll: ScrollState,
    formatDigits: (String) -> String
) {
    val rowHeight = 46.dp
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .background(TealSoft),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier
                    .width(136.dp)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "শ্রেণির গড় ও হার",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "শিক্ষার্থী: ${formatDigits(summary.studentCount.toString())} জন",
                    fontSize = 9.5.sp,
                    color = TealPrimary,
                    maxLines = 1
                )
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
            Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(hScroll)) {
                if (mode == "attendance") {
                    val tEntry = summary.termEntry(term)
                    SheetComputedCell(
                        text = tEntry.avgDaysPerStudent?.let { formatAttendanceNumber(it, formatDigits) } ?: "—",
                        bg = TealSoft,
                        fg = TealDark,
                        bold = true,
                        width = 96.dp
                    )
                    SheetComputedCell(
                        text = tEntry.avgPresentPerStudent?.let { formatAttendanceNumber(it, formatDigits) } ?: "—",
                        bg = TealSoft,
                        fg = TealDark,
                        bold = true,
                        width = 96.dp
                    )
                    val (rBg, rFg) = attendanceRateColors(tEntry.ratePct)
                    SheetComputedCell(
                        text = formatAttendanceRate(tEntry.ratePct, formatDigits),
                        bg = rBg,
                        fg = rFg,
                        bold = true,
                        width = 74.dp
                    )
                } else {
                    (1..3).forEach { t ->
                        val tEntry = summary.termEntry(t)
                        SheetComputedCell(
                            text = formatAttendanceNumber(tEntry.avgDaysPerStudent, formatDigits),
                            bg = TealSoft,
                            fg = TealDark,
                            bold = true,
                            width = ATT_3T_DAYS_COL_W
                        )
                        SheetComputedCell(
                            text = formatAttendanceNumber(tEntry.avgPresentPerStudent, formatDigits),
                            bg = TealSoft,
                            fg = TealDark,
                            bold = true,
                            width = ATT_3T_PRES_COL_W
                        )
                        val (rBg, rFg) = attendanceRateColors(tEntry.ratePct)
                        SheetComputedCell(
                            text = formatAttendanceRate(tEntry.ratePct, formatDigits),
                            bg = rBg,
                            fg = rFg,
                            bold = true,
                            width = ATT_3T_RATE_COL_W
                        )
                    }
                    SheetComputedCell(
                        text = formatAttendanceNumber(summary.avgTotalDaysPerStudent, formatDigits),
                        bg = IndigoSoft,
                        fg = IndigoOffice,
                        bold = true,
                        width = ATT_3T_SUM_DAYS_W
                    )
                    SheetComputedCell(
                        text = formatAttendanceNumber(summary.avgTotalPresentPerStudent, formatDigits),
                        bg = IndigoSoft,
                        fg = IndigoOffice,
                        bold = true,
                        width = ATT_3T_SUM_PRES_W
                    )
                    SheetComputedCell(
                        text = formatAttendanceNumber(summary.avgPresentPerStudentPerTerm, formatDigits),
                        bg = IndigoSoft,
                        fg = IndigoOffice,
                        bold = true,
                        width = ATT_3T_SUM_AVG_W
                    )
                    val (rBg, rFg) = attendanceRateColors(summary.overallRatePct)
                    SheetComputedCell(
                        text = formatAttendanceRate(summary.overallRatePct, formatDigits),
                        bg = rBg,
                        fg = rFg,
                        bold = true,
                        width = ATT_3T_SUM_RATE_W
                    )
                }
            }
        }
        HorizontalDivider(color = SlateOutline)
    }
}

@Composable
internal fun ClassWiseAttendanceSheetView(
    allClassSummaries: List<ClassAttendanceSummary>,
    displayedSummaries: List<ClassAttendanceSummary>,
    isFiltered: Boolean,
    canOpenClassAttendance: Boolean,
    listState: LazyListState,
    formatDigits: (String) -> String,
    onOpenClassAttendance: (Int) -> Unit,
    onResetFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (allClassSummaries.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "উপস্থিতি দেখানোর মতো কোনো শ্রেণি নির্ধারিত নেই",
                color = SlateMuted,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    if (displayedSummaries.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "নির্বাচিত মান ফিল্টারে কোনো শ্রেণি পাওয়া যায়নি",
                color = SlateMuted,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onResetFilter,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sheet_class_att_reset_filter_btn")
            ) {
                Text("সব শ্রেণি দেখুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        return
    }

    val hScroll = rememberScrollState()
    val headerHeight = 64.dp
    val stickyWidth = 118.dp
    val termAvgW = 54.dp
    val termRateW = 56.dp
    val totDaysW = 62.dp
    val totPresW = 62.dp
    val avgPerTermW = 60.dp
    val overallRateW = 62.dp
    val footerSummary = remember(displayedSummaries, isFiltered) {
        BulkSheetAttendanceCalc.computeSchoolAttendanceTotal(
            classSummaries = displayedSummaries,
            labelBn = if (isFiltered) "ফিল্টারকৃত মোট" else "মোট (বিদ্যালয়)"
        )
    }

    Column(modifier = modifier.fillMaxSize().testTag("sheet_class_attendance_view")) {
        Row(Modifier.fillMaxWidth().background(SlateSurfaceVariant)) {
            Box(
                Modifier.width(stickyWidth).height(headerHeight).padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "শ্রেণি · ছাত্র",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = SlateText
                )
            }
            Box(Modifier.width(1.dp).height(headerHeight).background(SlateOutline))
            Row(Modifier.weight(1f).horizontalScroll(hScroll)) {
                (1..3).forEach { t ->
                    val groupW = termAvgW + 1.dp + termRateW
                    Column(Modifier.width(groupW).height(headerHeight)) {
                        Box(
                            Modifier.fillMaxWidth().height(22.dp).background(TealSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (t) {
                                    1 -> "১ম প্রান্তিক"
                                    2 -> "২য় প্রান্তিক"
                                    else -> "৩য় প্রান্তিক"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                maxLines = 1
                            )
                        }
                        HorizontalDivider(color = SlateOutline)
                        Row(Modifier.fillMaxWidth().weight(1f)) {
                            GroupedSubHeaderCell("গড় উপ.", "দিন/জন", termAvgW, isComputed = false)
                            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                            GroupedSubHeaderCell("হার %", "শতাংশ", termRateW, isComputed = true)
                        }
                    }
                    Box(Modifier.width(1.dp).height(headerHeight).background(SlateOutline))
                }
                val sumGroupW = totDaysW + 1.dp + totPresW + 1.dp + avgPerTermW + 1.dp + overallRateW
                Column(Modifier.width(sumGroupW).height(headerHeight)) {
                    Box(
                        Modifier.fillMaxWidth().height(22.dp).background(IndigoSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "৩ প্রান্তিক সর্বমোট ও গড়",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = IndigoOffice,
                            maxLines = 1
                        )
                    }
                    HorizontalDivider(color = SlateOutline)
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        GroupedSubHeaderCell("মোট কা.", "ছাত্র-দিন", totDaysW, isComputed = true)
                        Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                        GroupedSubHeaderCell("মোট উপ.", "ছাত্র-দিন", totPresW, isComputed = true)
                        Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                        GroupedSubHeaderCell("গড় উপ.", "দিন/প্রা.", avgPerTermW, isComputed = true)
                        Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                        GroupedSubHeaderCell("হার %", "মোট", overallRateW, isComputed = true)
                    }
                }
                Box(Modifier.width(1.dp).height(headerHeight).background(SlateOutline))
            }
        }
        HorizontalDivider(color = SlateOutline)

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 76.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(displayedSummaries, key = { _, item -> item.cls }) { _, item ->
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .height(52.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            Modifier
                                .width(stickyWidth)
                                .fillMaxHeight()
                                .clickable(enabled = canOpenClassAttendance) {
                                    onOpenClassAttendance(item.cls)
                                }
                                .padding(horizontal = 7.dp)
                                .testTag("sheet_class_att_row_${item.cls}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.labelBn,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canOpenClassAttendance) TealDark else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatDigits(item.studentCount.toString())} জন",
                                    fontSize = 10.sp,
                                    color = SlateMuted,
                                    maxLines = 1
                                )
                            }
                            if (canOpenClassAttendance) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "${item.labelBn} বিস্তারিত উপস্থিতি",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                        ClassAttendanceMetricsCells(
                            summary = item,
                            hScroll = hScroll,
                            isTotalRow = false,
                            termAvgW = termAvgW,
                            termRateW = termRateW,
                            totDaysW = totDaysW,
                            totPresW = totPresW,
                            avgPerTermW = avgPerTermW,
                            overallRateW = overallRateW,
                            formatDigits = formatDigits,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = SlateOutline)
                }
            }

            item(key = "class_att_school_total") {
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(TealSoft),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier
                                .width(stickyWidth)
                                .fillMaxHeight()
                                .padding(horizontal = 7.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = footerSummary.labelBn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatDigits(footerSummary.studentCount.toString())} জন",
                                fontSize = 9.5.sp,
                                color = TealPrimary,
                                maxLines = 1
                            )
                        }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                        ClassAttendanceMetricsCells(
                            summary = footerSummary,
                            hScroll = hScroll,
                            isTotalRow = true,
                            termAvgW = termAvgW,
                            termRateW = termRateW,
                            totDaysW = totDaysW,
                            totPresW = totPresW,
                            avgPerTermW = avgPerTermW,
                            overallRateW = overallRateW,
                            formatDigits = formatDigits,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = SlateOutline)
                }
            }
        }
    }
}

@Composable
private fun ClassAttendanceMetricsCells(
    summary: ClassAttendanceSummary,
    hScroll: ScrollState,
    isTotalRow: Boolean,
    termAvgW: Dp,
    termRateW: Dp,
    totDaysW: Dp,
    totPresW: Dp,
    avgPerTermW: Dp,
    overallRateW: Dp,
    formatDigits: (String) -> String,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxHeight().horizontalScroll(hScroll)) {
        (1..3).forEach { t ->
            val tEntry = summary.termEntry(t)
            SheetComputedCell(
                text = formatAttendanceNumber(tEntry.avgPresentPerStudent, formatDigits),
                bg = if (isTotalRow) TealSoft else MaterialTheme.colorScheme.surface,
                fg = if (tEntry.avgPresentPerStudent != null) SlateText else SlateMuted,
                bold = isTotalRow || tEntry.avgPresentPerStudent != null,
                width = termAvgW
            )
            val (rBg, rFg) = attendanceRateColors(tEntry.ratePct)
            SheetComputedCell(
                text = formatAttendanceRate(tEntry.ratePct, formatDigits),
                bg = rBg,
                fg = rFg,
                bold = isTotalRow || tEntry.ratePct != null,
                width = termRateW
            )
        }
        SheetComputedCell(
            text = if (summary.totalDays > 0.0) formatAttendanceNumber(summary.totalDays, formatDigits, decimals = 0) else "—",
            bg = if (isTotalRow) IndigoSoft else SlateBg,
            fg = if (summary.totalDays > 0.0) SlateText else SlateMuted,
            bold = isTotalRow || summary.totalDays > 0.0,
            width = totDaysW
        )
        SheetComputedCell(
            text = if (summary.totalPresent > 0.0 || summary.terms.any { it.enteredPresentCount > 0 }) {
                formatAttendanceNumber(summary.totalPresent, formatDigits, decimals = 0)
            } else "—",
            bg = if (isTotalRow) IndigoSoft else TealSoft,
            fg = if (summary.terms.any { it.enteredPresentCount > 0 }) TealDark else SlateMuted,
            bold = true,
            width = totPresW
        )
        SheetComputedCell(
            text = formatAttendanceNumber(summary.avgPresentPerStudentPerTerm, formatDigits),
            bg = IndigoSoft,
            fg = if (summary.avgPresentPerStudentPerTerm != null) IndigoOffice else SlateMuted,
            bold = true,
            width = avgPerTermW
        )
        val (oBg, oFg) = attendanceRateColors(summary.overallRatePct)
        SheetComputedCell(
            text = formatAttendanceRate(summary.overallRatePct, formatDigits),
            bg = oBg,
            fg = oFg,
            bold = true,
            width = overallRateW
        )
    }
}

@Composable
internal fun AttendanceBatchTermSelector(
    selectedTerm: Int,
    onSelectTerm: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "প্রান্তিক:",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted
        )
        (1..3).forEach { t ->
            val selected = t == selectedTerm
            val label = when (t) {
                1 -> "১ম প্রান্তিক"
                2 -> "২য় প্রান্তিক"
                else -> "৩য় প্রান্তিক"
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.RadioButton) { onSelectTerm(t) }
                    .testTag("sheet_att_batch_term_$t")
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (selected) TealPrimary else TealSoft,
                    border = BorderStroke(1.dp, if (selected) TealPrimary else TealContainer),
                    modifier = Modifier.height(28.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 9.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else TealDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

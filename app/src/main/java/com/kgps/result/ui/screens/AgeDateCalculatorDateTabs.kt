package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AgeCalcNumeralMode
import com.kgps.result.AgeCalcWeekendMode
import com.kgps.result.AgeDateCalculatorEngine
import com.kgps.result.ClassAgeRow
import com.kgps.result.CutoffStatus
import com.kgps.result.Settings
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.Student
import com.kgps.result.classShortBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.abs

@Composable
internal fun AgeCalcDiffTab(
    startSubject: AgeSubjectSelection,
    start: SimpleCalendarDate,
    end: SimpleCalendarDate,
    today: SimpleCalendarDate,
    jan1Cutoff: SimpleCalendarDate,
    weekendMode: AgeCalcWeekendMode,
    numeralMode: AgeCalcNumeralMode,
    onPickStartStudent: () -> Unit,
    onClearStartSubject: () -> Unit,
    onStartChange: (SimpleCalendarDate) -> Unit,
    onEndChange: (SimpleCalendarDate) -> Unit,
    onSwap: () -> Unit,
    onWeekendModeChange: (AgeCalcWeekendMode) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val monthStart = remember(today) { today.copy(day = 1) }
    val diff = remember(start, end, weekendMode) {
        AgeDateCalculatorEngine.diffExact(start, end, weekendMode)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AgeDatePickerField(
                label = "শুরুর তারিখ",
                date = start,
                numeralMode = numeralMode,
                accent = TealPrimary,
                testTag = "age_calc_diff_start",
                pickedLabel = startSubject.label.takeIf { startSubject.kind != AgeSubjectKind.CUSTOM },
                onPickStudent = onPickStartStudent,
                studentPickTestTag = "age_calc_diff_start_pick_student",
                onSelect = onStartChange
            )
            if (startSubject.kind != AgeSubjectKind.CUSTOM) {
                Surface(
                    color = TealSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${startSubject.label}${if (startSubject.subLabel.isNotBlank()) " · ${startSubject.subLabel}" else ""}",
                            fontSize = 10.sp,
                            color = TealDark,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearStartSubject) {
                            Icon(Icons.Rounded.Clear, contentDescription = "নির্বাচন বাতিল", tint = SlateMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onSwap)
                ) {
                    Surface(
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "অদল-বদল", tint = TealDark, modifier = Modifier.size(15.dp))
                            Text("অদল-বদল", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                        }
                    }
                }
            }

            AgeDatePickerField("শেষ তারিখ", end, numeralMode, IndigoOffice, "age_calc_diff_end", onSelect = onEndChange)

            AgeChipRow(
                items = listOf(
                    "মাসের শুরু → আজ" to { onStartChange(monthStart); onEndChange(today) },
                    "বছরের শুরু → আজ" to { onStartChange(jan1Cutoff); onEndChange(today) }
                ),
                accent = TealDark,
                bg = TealSoft
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("ছুটি বাদ:", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AgeCalcWeekendMode.entries.forEach { wm ->
                        AgeSmallTogglePill(
                            label = wm.labelBn,
                            selected = weekendMode == wm,
                            selectedColor = TealPrimary,
                            testTag = "age_calc_weekend_${wm.name.lowercase()}",
                            onClick = { onWeekendModeChange(wm) }
                        )
                    }
                }
            }
        }
    }

    Surface(
        color = TealSoft.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("age_calc_diff_result")
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("দুই তারিখের ব্যবধান", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
            Text(
                text = AgeDateCalculatorEngine.formatYmd(diff.years, diff.months, diff.days, numeralMode),
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TealDark
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                AgeMetricTile("মোট দিন", "${AgeDateCalculatorEngine.formatNum(diff.totalDays, numeralMode)} দিন", modifier = Modifier.weight(1f))
                AgeMetricTile("সপ্তাহ ও দিন", "${AgeDateCalculatorEngine.formatNum(diff.totalWeeks, numeralMode)} সপ্তাহ ${AgeDateCalculatorEngine.formatNum(diff.remainingDaysAfterWeeks, numeralMode)} দিন", modifier = Modifier.weight(1f))
            }
            if (weekendMode != AgeCalcWeekendMode.NONE) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AgeMetricTile("কর্মদিবস", "${AgeDateCalculatorEngine.formatNum(diff.workingDays, numeralMode)} দিন", EmeraldGrade, EmeraldSoft, Modifier.weight(1f))
                    AgeMetricTile("ছুটি (${weekendMode.labelBn})", "${AgeDateCalculatorEngine.formatNum(diff.weekendDays, numeralMode)} দিন", IndigoOffice, IndigoSoft, Modifier.weight(1f))
                }
            }
            AgeCopyShareRow(
                summaryText = AgeDateCalculatorEngine.formatDiffSummaryText(diff, weekendMode, numeralMode),
                shareTitle = "তারিখের ব্যবধান",
                onShowMessage = onShowMessage
            )
        }
    }
}

@Composable
internal fun AgeCalcAddSubTab(
    baseSubject: AgeSubjectSelection,
    baseDate: SimpleCalendarDate,
    today: SimpleCalendarDate,
    subtract: Boolean,
    years: Int,
    months: Int,
    weeks: Int,
    days: Int,
    numeralMode: AgeCalcNumeralMode,
    onPickBaseStudent: () -> Unit,
    onClearBaseSubject: () -> Unit,
    onBaseChange: (SimpleCalendarDate) -> Unit,
    onSubtractChange: (Boolean) -> Unit,
    onValuesChange: (Int, Int, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val result = remember(baseDate, years, months, weeks, days, subtract, today) {
        AgeDateCalculatorEngine.shiftDate(baseDate, years, months, weeks, days, subtract, today)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            AgeDatePickerField(
                label = "শুরুর তারিখ",
                date = baseDate,
                numeralMode = numeralMode,
                accent = TealPrimary,
                testTag = "age_calc_shift_base",
                pickedLabel = baseSubject.label.takeIf { baseSubject.kind != AgeSubjectKind.CUSTOM },
                onPickStudent = onPickBaseStudent,
                studentPickTestTag = "age_calc_shift_base_pick_student",
                onSelect = onBaseChange
            )
            if (baseSubject.kind != AgeSubjectKind.CUSTOM) {
                Surface(
                    color = TealSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${baseSubject.label}${if (baseSubject.subLabel.isNotBlank()) " · ${baseSubject.subLabel}" else ""}",
                            fontSize = 10.sp,
                            color = TealDark,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearBaseSubject) {
                            Icon(Icons.Rounded.Clear, contentDescription = "নির্বাচন বাতিল", tint = SlateMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AgeSmallTogglePill(
                    label = "+ যোগ করুন",
                    selected = !subtract,
                    selectedColor = TealPrimary,
                    modifier = Modifier.weight(1f),
                    testTag = "age_calc_shift_add_btn",
                    onClick = { onSubtractChange(false) }
                )
                AgeSmallTogglePill(
                    label = "− বিয়োগ করুন",
                    selected = subtract,
                    selectedColor = IndigoOffice,
                    modifier = Modifier.weight(1f),
                    testTag = "age_calc_shift_sub_btn",
                    onClick = { onSubtractChange(true) }
                )
            }

            AgeChipRow(
                items = listOf(
                    "+১৫ দিন" to { onSubtractChange(false); onValuesChange(0, 0, 0, 15) },
                    "+১ মাস" to { onSubtractChange(false); onValuesChange(0, 1, 0, 0) },
                    "+৩ মাস" to { onSubtractChange(false); onValuesChange(0, 3, 0, 0) },
                    "+৬ মাস" to { onSubtractChange(false); onValuesChange(0, 6, 0, 0) },
                    "+১ বছর" to { onSubtractChange(false); onValuesChange(1, 0, 0, 0) },
                    "+৫৯ বছর (অবসর)" to { onSubtractChange(false); onValuesChange(59, 0, 0, 0) },
                    "−৬ বছর" to { onSubtractChange(true); onValuesChange(6, 0, 0, 0) }
                ),
                accent = IndigoOffice,
                bg = IndigoSoft
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                AgeSmallStepper("বছর", years, 0, 100, numeralMode, Modifier.weight(1f)) { onValuesChange(it, months, weeks, days) }
                AgeSmallStepper("মাস", months, 0, 119, numeralMode, Modifier.weight(1f)) { onValuesChange(years, it, weeks, days) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                AgeSmallStepper("সপ্তাহ", weeks, 0, 520, numeralMode, Modifier.weight(1f)) { onValuesChange(years, months, it, days) }
                AgeSmallStepper("দিন", days, 0, 3650, numeralMode, Modifier.weight(1f)) { onValuesChange(years, months, weeks, it) }
            }
        }
    }

    Surface(
        color = if (subtract) IndigoSoft.copy(alpha = 0.72f) else TealSoft.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, (if (subtract) IndigoOffice else TealPrimary).copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("age_calc_shift_result")
    ) {
        val accent = if (subtract) IndigoOffice else TealDark
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val headerPrefix = if (baseSubject.kind != AgeSubjectKind.CUSTOM && baseSubject.label.isNotBlank()) "${baseSubject.label} · " else ""
            Text("$headerPrefix${if (subtract) "বিয়োগের পরের তারিখ" else "যোগের পরের তারিখ"}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = AgeDateCalculatorEngine.formatDateReadable(result.resultDate, numeralMode),
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            val fromTodayText = when {
                result.dayDiffFromToday == 0L -> "আজকের তারিখ"
                result.dayDiffFromToday > 0L -> "আজ থেকে ${AgeDateCalculatorEngine.formatNum(result.dayDiffFromToday, numeralMode)} দিন পরে"
                else -> "আজ থেকে ${AgeDateCalculatorEngine.formatNum(abs(result.dayDiffFromToday), numeralMode)} দিন আগে"
            }
            Text(
                text = "${AgeDateCalculatorEngine.formatDateNumeric(result.resultDate, numeralMode)} · ${result.weekdayBn} · $fromTodayText",
                fontSize = 10.5.sp,
                color = SlateText,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AgeCopyShareRow(
                summaryText = AgeDateCalculatorEngine.formatShiftSummaryText(result, years, months, weeks, days, numeralMode),
                shareTitle = "তারিখ হিসাব",
                onShowMessage = onShowMessage
            )
        }
    }
}

@Composable
internal fun AgeCalcClassCheckTab(
    students: List<Student>,
    settings: Settings,
    availableClassIds: List<Int>,
    selectedClassId: Int?,
    cutoffDate: SimpleCalendarDate,
    today: SimpleCalendarDate,
    jan1Cutoff: SimpleCalendarDate,
    configuredBase: SimpleCalendarDate,
    minYears: Int,
    minMonths: Int,
    useMax: Boolean,
    maxYears: Int,
    maxMonths: Int,
    numeralMode: AgeCalcNumeralMode,
    onClassChange: (Int?) -> Unit,
    onCutoffDateChange: (SimpleCalendarDate) -> Unit,
    onCutoffRuleChange: (Int, Int, Boolean, Int, Int) -> Unit,
    onOpenStudent: (ClassAgeRow) -> Unit
) {
    var filterMode by rememberSaveable { mutableIntStateOf(0) } // 0=all, 1=eligible, 2=ineligible, 3=missing
    var sortMode by rememberSaveable { mutableIntStateOf(0) } // 0=roll, 1=oldest, 2=youngest
    var applyCutoff by rememberSaveable { mutableStateOf(true) }

    val allRows = remember(students, settings, selectedClassId, cutoffDate, minYears, minMonths, useMax, maxYears, maxMonths, applyCutoff, sortMode) {
        AgeDateCalculatorEngine.buildClassAgeReport(
            students = students,
            settings = settings,
            classId = selectedClassId,
            cutoffDate = cutoffDate,
            minYears = minYears,
            minMonths = minMonths,
            maxYears = if (useMax) maxYears else null,
            maxMonths = if (useMax) maxMonths else 0,
            useCutoffCheck = applyCutoff,
            sortMode = sortMode
        )
    }

    val eligibleCount = allRows.count { it.cutoffResult?.status == CutoffStatus.ELIGIBLE }
    val issueCount = allRows.count { it.cutoffResult?.status == CutoffStatus.TOO_YOUNG || it.cutoffResult?.status == CutoffStatus.TOO_OLD }
    val missingCount = allRows.count { it.dob == null }

    val displayRows = remember(allRows, filterMode) {
        when (filterMode) {
            1 -> allRows.filter { it.cutoffResult?.status == CutoffStatus.ELIGIBLE }
            2 -> allRows.filter { it.cutoffResult?.status == CutoffStatus.TOO_YOUNG || it.cutoffResult?.status == CutoffStatus.TOO_OLD }
            3 -> allRows.filter { it.dob == null }
            else -> allRows
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AgeSmallTogglePill("সকল শ্রেণি", selectedClassId == null, TealPrimary) { onClassChange(null) }
                availableClassIds.forEach { cid ->
                    AgeSmallTogglePill(classShortBn(cid, settings), selectedClassId == cid, TealPrimary) { onClassChange(cid) }
                }
            }

            AgeDatePickerField("হিসাব / বয়স সীমার তারিখ", cutoffDate, numeralMode, IndigoOffice, "age_calc_class_cutoff", onSelect = onCutoffDateChange)
            AgeChipRow(
                items = listOf(
                    "ভিত্তি তারিখ" to { onCutoffDateChange(configuredBase) },
                    "১ জানুয়ারি" to { onCutoffDateChange(jan1Cutoff) },
                    "আজ" to { onCutoffDateChange(today) }
                ),
                accent = IndigoOffice,
                bg = IndigoSoft
            )

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (useMax) "বয়স সীমা: ${AgeDateCalculatorEngine.formatNum(minYears, numeralMode)}–${AgeDateCalculatorEngine.formatNum(maxYears, numeralMode)} বছর"
                    else "বয়স সীমা: ন্যূনতম ${AgeDateCalculatorEngine.formatNum(minYears, numeralMode)} বছর",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateText
                )
                Switch(checked = applyCutoff, onCheckedChange = { applyCutoff = it })
            }

            if (applyCutoff) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AgeSmallTogglePill("৪+", minYears == 4 && !useMax, IndigoOffice) { onCutoffRuleChange(4, 0, false, maxYears, maxMonths) }
                    AgeSmallTogglePill("৫+", minYears == 5 && !useMax, IndigoOffice) { onCutoffRuleChange(5, 0, false, maxYears, maxMonths) }
                    AgeSmallTogglePill("৬+", minYears == 6 && !useMax, IndigoOffice) { onCutoffRuleChange(6, 0, false, maxYears, maxMonths) }
                    AgeSmallTogglePill("১০–১৩", minYears == 10 && useMax && maxYears == 13, IndigoOffice) { onCutoffRuleChange(10, 0, true, 13, 0) }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AgeMetricTile("মোট", AgeDateCalculatorEngine.formatNum(allRows.size, numeralMode), SlateText, SlateBg, Modifier.weight(1f))
                if (applyCutoff) {
                    AgeMetricTile("যোগ্য", AgeDateCalculatorEngine.formatNum(eligibleCount, numeralMode), EmeraldGrade, EmeraldSoft, Modifier.weight(1f))
                    AgeMetricTile("অযোগ্য", AgeDateCalculatorEngine.formatNum(issueCount, numeralMode), RoseDanger, RoseDanger.copy(alpha = 0.1f), Modifier.weight(1f))
                }
                AgeMetricTile("নেই", AgeDateCalculatorEngine.formatNum(missingCount, numeralMode), AmberNotice, AmberBg, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AgeSmallTogglePill("সবাই", filterMode == 0, TealPrimary) { filterMode = 0 }
                if (applyCutoff) {
                    AgeSmallTogglePill("যোগ্য", filterMode == 1, EmeraldGrade) { filterMode = 1 }
                    AgeSmallTogglePill("কম/বেশি", filterMode == 2, RoseDanger) { filterMode = 2 }
                }
                AgeSmallTogglePill("তারিখ নেই", filterMode == 3, AmberNotice) { filterMode = 3 }
                Spacer(Modifier.width(2.dp))
                AgeSmallTogglePill(
                    label = when (sortMode) {
                        1 -> "সাজানো: বড়→ছোট"
                        2 -> "সাজানো: ছোট→বড়"
                        else -> "সাজানো: রোল"
                    },
                    selected = sortMode != 0,
                    selectedColor = IndigoOffice
                ) { sortMode = (sortMode + 1) % 3 }
            }
        }
    }

    if (displayRows.isEmpty()) {
        Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, SlateOutline), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text("এই ফিল্টারে কোনো শিক্ষার্থী পাওয়া যায়নি।", fontSize = 11.5.sp, color = SlateMuted, modifier = Modifier.padding(12.dp))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            displayRows.forEach { row ->
                val st = row.student
                val badge = when {
                    row.dob == null -> "তারিখ নেই" to (AmberBg to AmberNotice)
                    row.cutoffResult?.status == CutoffStatus.ELIGIBLE -> "যোগ্য" to (EmeraldSoft to EmeraldGrade)
                    row.cutoffResult?.status == CutoffStatus.TOO_YOUNG -> "বয়স কম" to (AmberBg to AmberNotice)
                    row.cutoffResult?.status == CutoffStatus.TOO_OLD -> "বয়স বেশি" to (RoseDanger.copy(alpha = 0.12f) to RoseDanger)
                    else -> null
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenStudent(row) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(st.name.ifBlank { "নামহীন" }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = buildList {
                                add("${classShortBn(st.cls, settings)} · রোল ${AgeDateCalculatorEngine.formatNum(st.roll, numeralMode)}")
                                row.dob?.let { add(AgeDateCalculatorEngine.formatDateNumeric(it, numeralMode)) }
                            }.joinToString(" · ")
                            Text(sub, fontSize = 10.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            if (row.age != null) {
                                Text(
                                    text = AgeDateCalculatorEngine.formatYmdCompact(row.age.years, row.age.months, row.age.days, numeralMode),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark
                                )
                            }
                            badge?.let { (lbl, cols) ->
                                Surface(color = cols.first, shape = RoundedCornerShape(999.dp)) {
                                    Text(lbl, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = cols.second, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

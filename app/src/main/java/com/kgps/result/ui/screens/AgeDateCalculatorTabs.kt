package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AgeCalcNumeralMode
import com.kgps.result.AgeDateCalculatorEngine
import com.kgps.result.CutoffEligibilityResult
import com.kgps.result.CutoffStatus
import com.kgps.result.Settings
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.Student
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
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

@Composable
internal fun AgeCalcAgeTab(
    subject: AgeSubjectSelection,
    dob: SimpleCalendarDate,
    asOf: SimpleCalendarDate,
    today: SimpleCalendarDate,
    jan1Cutoff: SimpleCalendarDate,
    configuredBase: SimpleCalendarDate,
    students: List<Student>,
    settings: Settings,
    numeralMode: AgeCalcNumeralMode,
    cutoffEnabled: Boolean,
    cutoffMinY: Int,
    cutoffMinM: Int,
    cutoffUseMax: Boolean,
    cutoffMaxY: Int,
    cutoffMaxM: Int,
    onPickStudentOrSurvey: () -> Unit,
    onSelectStudentDirect: (Student) -> Unit,
    onClearSubject: () -> Unit,
    onDobChange: (SimpleCalendarDate) -> Unit,
    onAsOfChange: (SimpleCalendarDate) -> Unit,
    onCutoffEnabledChange: (Boolean) -> Unit,
    onCutoffRuleChange: (Int, Int, Boolean, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val selectedStudentIdx = remember(students, subject) {
        if (subject.kind == AgeSubjectKind.STUDENT) students.indexOfFirst { it.id == subject.id } else -1
    }

    val isInvalidRange = dob > asOf
    val diff = remember(dob, asOf, isInvalidRange) {
        if (isInvalidRange) null else AgeDateCalculatorEngine.diffExact(dob, asOf)
    }
    val nextBday = remember(dob, asOf) { AgeDateCalculatorEngine.nextBirthday(dob, asOf) }
    val cutoff = remember(dob, asOf, cutoffEnabled, cutoffMinY, cutoffMinM, cutoffUseMax, cutoffMaxY, cutoffMaxM) {
        if (!cutoffEnabled) null
        else AgeDateCalculatorEngine.checkCutoffAge(
            dob = dob,
            cutoffDate = asOf,
            minYears = cutoffMinY,
            minMonths = cutoffMinM,
            maxYears = if (cutoffUseMax) cutoffMaxY else null,
            maxMonths = if (cutoffUseMax) cutoffMaxM else 0
        )
    }

    // 1. Compact Input Card
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val canPrev = subject.kind == AgeSubjectKind.STUDENT && selectedStudentIdx > 0
                val canNext = subject.kind == AgeSubjectKind.STUDENT && selectedStudentIdx in 0 until students.lastIndex
                if (subject.kind == AgeSubjectKind.STUDENT) {
                    Surface(
                        onClick = { if (canPrev) onSelectStudentDirect(students[selectedStudentIdx - 1]) },
                        enabled = canPrev,
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "আগের শিক্ষার্থী", tint = if (canPrev) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Button(
                    onClick = onPickStudentOrSurvey,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("age_calc_pick_student_btn")
                ) {
                    Icon(Icons.Rounded.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (subject.kind == AgeSubjectKind.CUSTOM) "শিক্ষার্থী বা জরিপ থেকে বাছুন" else "বদলান: ${subject.label}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (subject.kind == AgeSubjectKind.STUDENT) {
                    Surface(
                        onClick = { if (canNext) onSelectStudentDirect(students[selectedStudentIdx + 1]) },
                        enabled = canNext,
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "পরের শিক্ষার্থী", tint = if (canNext) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (subject.kind != AgeSubjectKind.CUSTOM) {
                Surface(
                    color = if (subject.missingDob) AmberBg else TealSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (subject.missingDob) AmberBorder else TealPrimary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(vertical = 3.dp)) {
                            Text(subject.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (subject.missingDob) "${subject.subLabel} · জন্মতারিখ নেই" else subject.subLabel,
                                fontSize = 9.5.sp,
                                color = if (subject.missingDob) AmberNotice else SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onClearSubject) {
                            Icon(Icons.Rounded.Clear, contentDescription = "নির্বাচন বাতিল", tint = SlateMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            AgeDatePickerField(
                label = "জন্মতারিখ",
                date = dob,
                numeralMode = numeralMode,
                accent = TealPrimary,
                testTag = "age_calc_dob_field",
                onSelect = onDobChange
            )

            AgeDatePickerField(
                label = "কোন তারিখ অনুযায়ী হিসাব",
                date = asOf,
                numeralMode = numeralMode,
                accent = IndigoOffice,
                testTag = "age_calc_asof_field",
                onSelect = onAsOfChange
            )

            AgeChipRow(
                items = listOf(
                    "আজ" to { onAsOfChange(today) },
                    "১ জানুয়ারি (${AgeDateCalculatorEngine.formatNum(jan1Cutoff.year, numeralMode)})" to { onAsOfChange(jan1Cutoff) },
                    "ভিত্তি তারিখ (${AgeDateCalculatorEngine.formatDateNumeric(configuredBase, numeralMode)})" to { onAsOfChange(configuredBase) }
                ),
                accent = IndigoOffice,
                bg = IndigoSoft
            )
        }
    }

    // 2. Compact Hero Age Result Card
    if (isInvalidRange || diff == null) {
        Surface(
            color = AmberBg,
            border = BorderStroke(1.dp, AmberBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
                Text("জন্মতারিখ হিসাবের তারিখের পরে হতে পারে না। সঠিক তারিখ বাছুন।", fontSize = 11.5.sp, color = SlateText, fontWeight = FontWeight.SemiBold)
            }
        }
    } else {
        Surface(
            color = TealSoft.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("age_calc_result_card")
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (subject.label.isNotBlank() && subject.kind != AgeSubjectKind.CUSTOM) "${subject.label}-এর বয়স" else "মোট বয়স",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(color = Color.White.copy(alpha = 0.85f), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "জন্মবার: ${AgeDateCalculatorEngine.weekdayNameBn(dob)}",
                            fontSize = 9.5.sp,
                            color = TealDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = AgeDateCalculatorEngine.formatYmd(diff.years, diff.months, diff.days, numeralMode),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TealDark
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AgeMetricTile(
                        label = "মোট মাস",
                        value = "${AgeDateCalculatorEngine.formatNum(diff.totalMonths, numeralMode)} মাস",
                        modifier = Modifier.weight(1f)
                    )
                    AgeMetricTile(
                        label = "সপ্তাহ ও দিন",
                        value = "${AgeDateCalculatorEngine.formatNum(diff.totalWeeks, numeralMode)} সপ্তাহ ${AgeDateCalculatorEngine.formatNum(diff.remainingDaysAfterWeeks, numeralMode)} দিন",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AgeMetricTile(
                        label = "মোট দিন",
                        value = "${AgeDateCalculatorEngine.formatNum(diff.totalDays, numeralMode)} দিন",
                        modifier = Modifier.weight(1f)
                    )
                    AgeMetricTile(
                        label = "মোট ঘণ্টা (প্রায়)",
                        value = AgeDateCalculatorEngine.formatNum(diff.approxTotalHours, numeralMode),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Compact Next birthday banner
                Surface(
                    color = if (nextBday.isToday) EmeraldSoft else Color.White,
                    border = BorderStroke(1.dp, if (nextBday.isToday) EmeraldGrade.copy(alpha = 0.4f) else SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Cake,
                            contentDescription = null,
                            tint = if (nextBday.isToday) EmeraldGrade else IndigoOffice,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (nextBday.isToday) {
                                    "আজ শুভ জন্মদিন! (${AgeDateCalculatorEngine.formatNum(nextBday.turningAge, numeralMode)} বছর পূর্ণ)"
                                } else {
                                    "পরবর্তী জন্মদিন: ${AgeDateCalculatorEngine.formatDateReadable(nextBday.date, numeralMode)}"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (nextBday.isToday) EmeraldGrade else SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!nextBday.isToday) {
                                Text(
                                    text = "${nextBday.weekdayBn} · ${AgeDateCalculatorEngine.formatNum(nextBday.daysRemaining, numeralMode)} দিন বাকি (${AgeDateCalculatorEngine.formatNum(nextBday.turningAge, numeralMode)} বছর হবে)",
                                    fontSize = 9.5.sp,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                AgeCopyShareRow(
                    summaryText = AgeDateCalculatorEngine.formatAgeSummaryText(subject.label, dob, asOf, diff, nextBday, cutoff, numeralMode),
                    shareTitle = "বয়স হিসাব",
                    onShowMessage = onShowMessage
                )
            }
        }
    }

    // 3. Compact Cutoff Age Eligibility Card
    AgeCalcCutoffCard(
        enabled = cutoffEnabled,
        cutoffDate = asOf,
        minYears = cutoffMinY,
        minMonths = cutoffMinM,
        useMax = cutoffUseMax,
        maxYears = cutoffMaxY,
        maxMonths = cutoffMaxM,
        result = cutoff,
        numeralMode = numeralMode,
        onToggleEnabled = onCutoffEnabledChange,
        onRuleChange = onCutoffRuleChange
    )
}

@Composable
internal fun AgeCalcCutoffCard(
    enabled: Boolean,
    cutoffDate: SimpleCalendarDate,
    minYears: Int,
    minMonths: Int,
    useMax: Boolean,
    maxYears: Int,
    maxMonths: Int,
    result: CutoffEligibilityResult?,
    numeralMode: AgeCalcNumeralMode,
    onToggleEnabled: (Boolean) -> Unit,
    onRuleChange: (Int, Int, Boolean, Int, Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("age_calc_cutoff_card")
    ) {
        Column(Modifier.padding(horizontal = 9.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Verified, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text("বয়স সীমা যাচাই (ভর্তি / পরীক্ষা)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("তারিখ: ${AgeDateCalculatorEngine.formatDateNumeric(cutoffDate, numeralMode)}", fontSize = 9.5.sp, color = SlateMuted)
                }
                Switch(checked = enabled, onCheckedChange = onToggleEnabled)
            }

            if (enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AgeSmallTogglePill("৪+ বছর", minYears == 4 && minMonths == 0 && !useMax, IndigoOffice) { onRuleChange(4, 0, false, maxYears, maxMonths) }
                    AgeSmallTogglePill("৫+ বছর", minYears == 5 && minMonths == 0 && !useMax, IndigoOffice) { onRuleChange(5, 0, false, maxYears, maxMonths) }
                    AgeSmallTogglePill("৬+ বছর", minYears == 6 && minMonths == 0 && !useMax, IndigoOffice) { onRuleChange(6, 0, false, maxYears, maxMonths) }
                    AgeSmallTogglePill("১০–১৩ বছর", minYears == 10 && useMax && maxYears == 13, IndigoOffice) { onRuleChange(10, 0, true, 13, 0) }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AgeSmallStepper("সর্বনিম্ন বছর", minYears, 0, 80, numeralMode, Modifier.weight(1f)) { y ->
                        onRuleChange(y, minMonths, useMax, maxYears.coerceAtLeast(y), maxMonths)
                    }
                    AgeSmallStepper("মাস", minMonths, 0, 11, numeralMode, Modifier.weight(1f)) { m ->
                        onRuleChange(minYears, m, useMax, maxYears, maxMonths)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("সর্বোচ্চ বয়স সীমা যোগ করুন", fontSize = 11.sp, color = SlateText, fontWeight = FontWeight.Medium)
                    Switch(checked = useMax, onCheckedChange = { onRuleChange(minYears, minMonths, it, maxYears.coerceAtLeast(minYears), maxMonths) })
                }

                if (useMax) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        AgeSmallStepper("সর্বোচ্চ বছর", maxYears, minYears, 100, numeralMode, Modifier.weight(1f)) { y ->
                            onRuleChange(minYears, minMonths, true, y, maxMonths)
                        }
                        AgeSmallStepper("মাস", maxMonths, 0, 11, numeralMode, Modifier.weight(1f)) { m ->
                            onRuleChange(minYears, minMonths, true, maxYears, m)
                        }
                    }
                }

                if (result != null) {
                    val (bg, fg) = when (result.status) {
                        CutoffStatus.ELIGIBLE -> EmeraldSoft to EmeraldGrade
                        CutoffStatus.TOO_YOUNG -> AmberBg to AmberNotice
                        CutoffStatus.TOO_OLD -> RoseDanger.copy(alpha = 0.12f) to RoseDanger
                    }
                    Surface(
                        color = bg,
                        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = when (result.status) {
                                    CutoffStatus.ELIGIBLE -> "✓ ফলাফল: যোগ্য"
                                    CutoffStatus.TOO_YOUNG -> "⚠ ফলাফল: বয়স কম (${AgeDateCalculatorEngine.formatNum(result.daysGapFromBoundary, numeralMode)} দিন বাকি)"
                                    CutoffStatus.TOO_OLD -> "✕ ফলাফল: বয়স বেশি (${AgeDateCalculatorEngine.formatNum(result.daysGapFromBoundary, numeralMode)} দিন বেশি)"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg
                            )
                            val dobWindowText = if (result.earliestValidDob != null) {
                                "বৈধ জন্মতারিখ: ${AgeDateCalculatorEngine.formatDateNumeric(result.earliestValidDob, numeralMode)} থেকে ${AgeDateCalculatorEngine.formatDateNumeric(result.latestValidDob, numeralMode)}"
                            } else {
                                "সর্বশেষ বৈধ জন্মতারিখ: ${AgeDateCalculatorEngine.formatDateNumeric(result.latestValidDob, numeralMode)} বা তার আগে"
                            }
                            Text(dobWindowText, fontSize = 9.5.sp, color = SlateText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AgeCalcCompareTab(
    subjectA: AgeSubjectSelection,
    dobA: SimpleCalendarDate,
    subjectB: AgeSubjectSelection,
    dobB: SimpleCalendarDate,
    asOf: SimpleCalendarDate,
    today: SimpleCalendarDate,
    jan1Cutoff: SimpleCalendarDate,
    numeralMode: AgeCalcNumeralMode,
    onPickA: () -> Unit,
    onPickB: () -> Unit,
    onDobAChange: (SimpleCalendarDate) -> Unit,
    onDobBChange: (SimpleCalendarDate) -> Unit,
    onSwap: () -> Unit,
    onAsOfChange: (SimpleCalendarDate) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val labelA = subjectA.label.ifBlank { "১ম ব্যক্তি" }
    val labelB = subjectB.label.ifBlank { "২য় ব্যক্তি" }
    val result = remember(dobA, dobB, labelA, labelB, asOf) {
        AgeDateCalculatorEngine.compareAges(dobA, labelA, dobB, labelB, asOf)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("১ম (ক): $labelA", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TealDark, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                OutlinedButton(
                    onClick = onPickA,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("বাছুন", fontSize = 10.5.sp) }
            }
            AgeDatePickerField("জন্মতারিখ (ক)", dobA, numeralMode, TealPrimary, "age_calc_cmp_a_date", onDobAChange)

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onSwap).testTag("age_calc_cmp_swap_btn")
                ) {
                    Surface(
                        color = IndigoSoft,
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "বদল করুন", tint = IndigoOffice, modifier = Modifier.size(15.dp))
                            Text("অদল-বদল", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = IndigoOffice)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("২য় (খ): $labelB", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = IndigoOffice, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                OutlinedButton(
                    onClick = onPickB,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("বাছুন", fontSize = 10.5.sp) }
            }
            AgeDatePickerField("জন্মতারিখ (খ)", dobB, numeralMode, IndigoOffice, "age_calc_cmp_b_date", onDobBChange)

            AgeChipRow(
                items = listOf(
                    "আজ (${AgeDateCalculatorEngine.formatDateNumeric(today, numeralMode)})" to { onAsOfChange(today) },
                    "১ জানুয়ারি (${AgeDateCalculatorEngine.formatNum(jan1Cutoff.year, numeralMode)})" to { onAsOfChange(jan1Cutoff) }
                ),
                accent = TealDark,
                bg = TealSoft
            )
        }
    }

    Surface(
        color = IndigoSoft.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("age_calc_compare_result")
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (result.sameDay) {
                Text("দুজনের জন্মতারিখ একই দিন!", fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, color = IndigoOffice)
            } else {
                val olderName = if (result.olderIsA == true) result.labelA else result.labelB
                val youngerName = if (result.olderIsA == true) result.labelB else result.labelA
                Text("$olderName, $youngerName এর চেয়ে বড়", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                Text(
                    text = AgeDateCalculatorEngine.formatYmd(result.gap.years, result.gap.months, result.gap.days, numeralMode),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = IndigoOffice
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AgeMetricTile("মোট দিনের পার্থক্য", "${AgeDateCalculatorEngine.formatNum(result.gap.totalDays, numeralMode)} দিন", IndigoOffice, Color.White, Modifier.weight(1f))
                    AgeMetricTile("সপ্তাহ ও দিন", "${AgeDateCalculatorEngine.formatNum(result.gap.totalWeeks, numeralMode)} সপ্তাহ ${AgeDateCalculatorEngine.formatNum(result.gap.remainingDaysAfterWeeks, numeralMode)} দিন", IndigoOffice, Color.White, Modifier.weight(1f))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                AgeMetricTile(
                    label = result.labelA,
                    value = result.ageA?.let { AgeDateCalculatorEngine.formatYmdCompact(it.years, it.months, it.days, numeralMode) } ?: "ভবিষ্যৎ তারিখ",
                    accent = TealDark,
                    bg = Color.White,
                    modifier = Modifier.weight(1f)
                )
                AgeMetricTile(
                    label = result.labelB,
                    value = result.ageB?.let { AgeDateCalculatorEngine.formatYmdCompact(it.years, it.months, it.days, numeralMode) } ?: "ভবিষ্যৎ তারিখ",
                    accent = IndigoOffice,
                    bg = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }

            AgeCopyShareRow(
                summaryText = AgeDateCalculatorEngine.formatCompareSummaryText(result, asOf, numeralMode),
                shareTitle = "বয়সের তুলনা",
                onShowMessage = onShowMessage
            )
        }
    }
}

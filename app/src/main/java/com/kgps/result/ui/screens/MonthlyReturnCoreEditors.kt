@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AttendanceDayStatus
import com.kgps.result.MonthlyReturnGovtHoliday
import com.kgps.result.MonthlyReturnPlanner
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.MonthlyReturnTeacher
import com.kgps.result.MonthlyReturnTeacherDayOverride
import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.ReturnCalendarDay
import com.kgps.result.bn
import com.kgps.result.daysInGregorianMonth
import com.kgps.result.fromBn
import com.kgps.result.pad2Bn
import com.kgps.result.returnIsoDateKey
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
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
import java.util.Calendar
import java.util.UUID

// 1. এ মাসের তথ্য
@Composable
fun ThisMonthGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val ws = resolved.workingDayStats
    val m = r.meta

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard(
            title = "কার্যদিবস ও পাঠদিবস হিসাব (${r.monthTitleBn})",
            subtitle = "প্রথম পাতায় ১ থেকে ${bn(ws.totalDaysInMonth.toString())} তারিখের হিসাব প্রদর্শিত হবে"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReturnSummaryStatPill(
                    label = "মোট দিন",
                    value = "${pad2Bn(ws.totalDaysInMonth)} দিন",
                    tint = SlateText,
                    modifier = Modifier.weight(1f)
                )
                ReturnSummaryStatPill(
                    label = "সাপ্তাহিক (শুক্র-শনি)",
                    value = "${pad2Bn(ws.weeklyHolidayDays)} দিন",
                    tint = AmberNotice,
                    modifier = Modifier.weight(1f)
                )
                ReturnSummaryStatPill(
                    label = "অটো কার্যদিবস",
                    value = "${pad2Bn(ws.autoWorkingDays)} দিন",
                    tint = TealPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnIntField(
                    label = "কার্য দিবস (ফাঁকা = অটো ${pad2Bn(ws.autoWorkingDays)})",
                    value = r.manualWorkingDays ?: 0,
                    onValueChange = { v ->
                        onUpdateReport(r.copy(manualWorkingDays = if (v == 0) null else v))
                    },
                    modifier = Modifier.weight(1f)
                )
                ReturnIntField(
                    label = "পাঠ দিবস (ফাঁকা = ${pad2Bn(ws.effectiveWorkingDays)})",
                    value = r.manualTeachingDays ?: 0,
                    onValueChange = { v ->
                        onUpdateReport(r.copy(manualTeachingDays = if (v == 0) null else v))
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (r.manualWorkingDays != null || r.manualTeachingDays != null) {
                TextButton(
                    onClick = { onUpdateReport(r.copy(manualWorkingDays = null, manualTeachingDays = null)) },
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("অটো কার্য/পাঠদিবসে ফিরিয়ে নিন", fontSize = 12.sp)
                }
            }
        }

        ReturnSectionCard(
            title = "শিরোনামের দ্রুত তথ্য",
            subtitle = "মাসিক রিটার্নের উপরের ডান দিকের বাক্স"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnTextField(
                    label = "বিদ্যালয় নং",
                    value = m.schoolNumber,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(schoolNumber = it))) },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.schoolNumber),
                        listOf("৩৮", "০১", "০৫", "১০")
                    )
                )
                ReturnTextField(
                    label = "উপজেলা থেকে দূরত্ব",
                    value = m.distanceFromUpazila,
                    placeholder = "যেমন: ০৩ কি. মি.",
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(distanceFromUpazila = it))) },
                    modifier = Modifier.weight(1.3f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.distanceFromUpazila),
                        listOf("০৩ কি. মি.", "০২ কি. মি.", "০৫ কি. মি.", "১০ কি. মি.")
                    )
                )
            }
        }
    }
}

// 2. ছুটির হিসাব
@Composable
fun HolidayLeaveGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val (nextY, nextM) = MonthlyReturnPlanner.nextMonthYear(r.year, r.month)
    var showNextMonthDates by remember { mutableStateOf(false) }
    var editingHolidayDay by remember { mutableStateOf<ReturnCalendarDay?>(null) }
    var holidayTitleDraft by remember { mutableStateOf("") }
    var selectedTeacherIdForCl by remember(r.teachers) {
        mutableStateOf(r.teachers.firstOrNull()?.id.orEmpty())
    }

    val govtMap = remember(r.govtHolidays) { r.govtHolidays.associateBy { it.dateIso } }
    val activeMonthDays = remember(r.year, r.month, nextY, nextM, showNextMonthDates, govtMap) {
        val targetY = if (showNextMonthDates) nextY else r.year
        val targetM = if (showNextMonthDates) nextM else r.month
        MonthlyReturnPlanner.buildMonthCalendarDays(
            year = targetY,
            month = targetM,
            govtHolidayMap = govtMap.mapValues { it.value.title }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard(
            title = "সাপ্তাহিক (শুক্র-শনি) ও সরকারি ছুটি",
            subtitle = "কর্মদিবসে ট্যাপ করে সরকারি ছুটি দিন/বাতিল করুন (১–১০ পরের মাস ২য় পাতার হাজিরার জন্য)"
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !showNextMonthDates,
                    onClick = { showNextMonthDates = false },
                    label = { Text("${returnMonthNameBn(r.month)} (${bn(r.year.toString())})", fontSize = 11.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                )
                FilterChip(
                    selected = showNextMonthDates,
                    onClick = { showNextMonthDates = true },
                    label = { Text("${returnMonthNameBn(nextM)} ১–১০ (হাজিরা)", fontSize = 11.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                )
            }

            val daysToShow = if (showNextMonthDates) activeMonthDays.take(10) else activeMonthDays
            ReturnSevenDayCalendarGrid(
                days = daysToShow,
                isDaySelected = { d -> d.isGovtHoliday },
                isDayDisabled = { d -> d.isWeeklyHoliday },
                cellSubLabel = { d ->
                    when {
                        d.isGovtHoliday -> "সরকারি"
                        d.isWeeklyHoliday -> dayShortBn(d.dayOfWeek)
                        else -> ""
                    }
                },
                selectedBg = RoseBg,
                selectedBorder = RoseDanger,
                selectedTextColor = RoseDanger,
                weeklyBg = AmberBg,
                weeklyBorder = AmberBorder,
                weeklyTextColor = AmberNotice,
                onDayClick = { d ->
                    if (!d.isWeeklyHoliday) {
                        editingHolidayDay = d
                        holidayTitleDraft = govtMap[d.dateIso]?.title ?: "সরকারি ছুটি"
                    }
                }
            )

            if (r.govtHolidays.isNotEmpty()) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
                Text("নির্বাচিত সরকারি ছুটিসমূহ:", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = SlateText)
                r.govtHolidays.sortedBy { it.dateIso }.forEach { gh ->
                    Surface(
                        color = RoseBg.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${formatIsoDisplayBn(gh.dateIso)} — ${gh.title}",
                                fontSize = 11.sp,
                                color = SlateText,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    onUpdateReport(
                                        r.copy(govtHolidays = r.govtHolidays.filterNot { it.dateIso == gh.dateIso })
                                    )
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বাদ দিন", tint = RoseDanger, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        // Personal CL Section (1..31 affects Page 1 CL & 11..next 10 affects Page 2 attendance)
        ReturnSectionCard(
            title = "ব্যক্তিগত / নৈমিত্তিক ছুটি (CL)",
            subtitle = "১–৩১ (১ম পাতা) ও ১১–১০ (২য় পাতা) একসাথে সমন্বয় ও পাশের মাসে অটো-সিঙ্ক"
        ) {
            if (r.teachers.isEmpty()) {
                Text(
                    "এখনো কোনো শিক্ষক যোগ করা হয়নি। 'শিক্ষকের তথ্য' থেকে শিক্ষক যোগ করুন অথবা অ্যাপ থেকে আনুন।",
                    fontSize = 11.5.sp,
                    color = SlateMuted
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    r.teachers.forEachIndexed { idx, t ->
                        val name = t.splitLinesNameAndMobile().first.ifBlank { "শিক্ষক ${bn((idx + 1).toString())}" }
                        FilterChip(
                            selected = selectedTeacherIdForCl == t.id,
                            onClick = { selectedTeacherIdForCl = t.id },
                            label = { Text("${bn((idx + 1).toString())}. $name", fontSize = 11.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                        )
                    }
                }

                val selectedTeacher = r.teachers.firstOrNull { it.id == selectedTeacherIdForCl } ?: r.teachers.first()
                val summary = resolved.teacherSummaries.firstOrNull { it.teacher.id == selectedTeacher.id }
                val nextMonthCycleDays = remember(resolved.attendanceCycleDays, nextY, nextM) {
                    resolved.attendanceCycleDays.filter { it.year == nextY && it.month == nextM }
                }

                fun isEffectiveCl(teacher: MonthlyReturnTeacher, dateIso: String): Boolean {
                    val ov = teacher.attendanceOverrides[dateIso]
                    return ov?.status == AttendanceDayStatus.PERSONAL_LEAVE ||
                        (ov == null && dateIso in teacher.personalLeaveDates)
                }

                fun toggleClDate(teacher: MonthlyReturnTeacher, d: ReturnCalendarDay) {
                    if (d.isHoliday) return
                    val currentlyCl = isEffectiveCl(teacher, d.dateIso)
                    val nextSet = if (currentlyCl) {
                        teacher.personalLeaveDates - d.dateIso
                    } else {
                        teacher.personalLeaveDates + d.dateIso
                    }
                    val nextOverrides = teacher.attendanceOverrides - d.dateIso
                    onUpdateReport(
                        r.copy(
                            teachers = r.teachers.map { t ->
                                if (t.id == teacher.id) {
                                    t.copy(
                                        personalLeaveDates = nextSet,
                                        attendanceOverrides = nextOverrides
                                    )
                                } else t
                            }
                        )
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ReturnSummaryStatPill(
                        label = "১ম পাতা (১–৩১)",
                        value = "${pad2Bn(summary?.casualLeaveCurrentMonth ?: 0)} দিন",
                        tint = TealPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    ReturnSummaryStatPill(
                        label = "১ম পাতা (এ পর্যন্ত)",
                        value = "${pad2Bn(summary?.casualLeaveYtd ?: 0)} দিন",
                        tint = AmberNotice,
                        modifier = Modifier.weight(1f)
                    )
                    ReturnSummaryStatPill(
                        label = "২য় পাতা (১১–১০)",
                        value = "${pad2Bn(summary?.casualLeaveAttendanceCycleCount ?: 0)} দিন",
                        tint = EmeraldGrade,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    color = SlateBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "১–১০: শুধু ১ম পাতা (আগের মাসে সিঙ্ক) · ১১–৩১: ১ম+২য় পাতা · পরের ১–১০: ২য় পাতা (পরের মাসে সিঙ্ক)",
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = SlateMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                Text(
                    "${returnMonthNameBn(r.month)} (১–${bn(resolved.monthDays.size.toString())} তারিখ — ১ম পাতা ও ১১ থেকে ২য় পাতা):",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateText
                )
                ReturnSevenDayCalendarGrid(
                    days = resolved.monthDays,
                    isDaySelected = { d -> isEffectiveCl(selectedTeacher, d.dateIso) },
                    isDayDisabled = { d -> d.isHoliday },
                    cellSubLabel = { d ->
                        val isCl = isEffectiveCl(selectedTeacher, d.dateIso)
                        when {
                            d.isGovtHoliday -> "সর."
                            d.isWeeklyHoliday -> dayShortBn(d.dayOfWeek)
                            isCl && d.day <= 10 -> "১ম"
                            isCl -> "১ম+২য়"
                            else -> ""
                        }
                    },
                    selectedBg = TealContainer,
                    selectedBorder = TealPrimary,
                    selectedTextColor = TealDark,
                    weeklyBg = SlateBg,
                    weeklyBorder = SlateOutline.copy(alpha = 0.55f),
                    weeklyTextColor = SlateMuted.copy(alpha = 0.55f),
                    onDayClick = { d -> toggleClDate(selectedTeacher, d) }
                )

                if (nextMonthCycleDays.isNotEmpty()) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                    Text(
                        "পরের মাস: ${returnMonthNameBn(nextM)} ১–১০ তারিখ (২য় পাতার হাজিরা + পরের মাসে অটো-সিঙ্ক):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGrade
                    )
                    ReturnSevenDayCalendarGrid(
                        days = nextMonthCycleDays,
                        isDaySelected = { d -> isEffectiveCl(selectedTeacher, d.dateIso) },
                        isDayDisabled = { d -> d.isHoliday },
                        cellSubLabel = { d ->
                            val isCl = isEffectiveCl(selectedTeacher, d.dateIso)
                            when {
                                d.isGovtHoliday -> "সর."
                                d.isWeeklyHoliday -> dayShortBn(d.dayOfWeek)
                                isCl -> "২য়"
                                else -> ""
                            }
                        },
                        selectedBg = EmeraldGrade.copy(alpha = 0.14f),
                        selectedBorder = EmeraldGrade,
                        selectedTextColor = EmeraldGrade,
                        weeklyBg = SlateBg,
                        weeklyBorder = SlateOutline.copy(alpha = 0.55f),
                        weeklyTextColor = SlateMuted.copy(alpha = 0.55f),
                        onDayClick = { d -> toggleClDate(selectedTeacher, d) }
                    )
                }
            }
        }
    }

    val targetDay = editingHolidayDay
    if (targetDay != null) {
        val exists = govtMap.containsKey(targetDay.dateIso)
        AlertDialog(
            onDismissRequest = { editingHolidayDay = null },
            title = { Text("সরকারি ছুটি: ${formatIsoDisplayBn(targetDay.dateIso)}", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                ReturnTextField(
                    label = "ছুটির কারণ/নাম",
                    value = holidayTitleDraft,
                    onValueChange = { holidayTitleDraft = it },
                    suggestions = mergeMinSuggestions(
                        listOf(holidayTitleDraft),
                        listOf(
                            "সরকারি ছুটি",
                            "ঈদুল ফিতর",
                            "ঈদুল আযহা",
                            "শারদীয় দুর্গাপূজা",
                            "স্বাধীনতা দিবস",
                            "বিজয় দিবস"
                        )
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = r.govtHolidays.filterNot { it.dateIso == targetDay.dateIso } +
                            MonthlyReturnGovtHoliday(targetDay.dateIso, holidayTitleDraft.ifBlank { "সরকারি ছুটি" })
                        onUpdateReport(r.copy(govtHolidays = cleaned))
                        editingHolidayDay = null
                    }
                ) {
                    Text(if (exists) "আপডেট করুন" else "ছুটি যোগ করুন")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (exists) {
                        TextButton(
                            onClick = {
                                onUpdateReport(
                                    r.copy(govtHolidays = r.govtHolidays.filterNot { it.dateIso == targetDay.dateIso })
                                )
                                editingHolidayDay = null
                            }
                        ) {
                            Text("ছুটি বাতিল", color = RoseDanger)
                        }
                    }
                    TextButton(onClick = { editingHolidayDay = null }) {
                        Text("বন্ধ")
                    }
                }
            }
        )
    }
}

// 3. শিক্ষক হাজিরা (১১ থেকে ১০ তারিখ)
@Composable
fun TeacherAttendance11To10GroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val m = r.meta
    var selectedTeacherId by remember(r.teachers) {
        mutableStateOf(r.teachers.firstOrNull()?.id.orEmpty())
    }
    var editingCellPair by remember { mutableStateOf<Pair<MonthlyReturnTeacher, ReturnCalendarDay>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard(
            title = "সময়সূচি ও কলাম সেটিংস",
            subtitle = "${resolved.cycleStartDateBn} হতে ${resolved.cycleEndDateBn} পর্যন্ত"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnTextField(
                    label = "কলাম কোড",
                    value = m.scheduleCode,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(scheduleCode = it))) },
                    modifier = Modifier.weight(0.8f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.scheduleCode),
                        listOf("০২", "০১", "০৩")
                    )
                )
                ReturnTextField(
                    label = "ডিফল্ট আগমন",
                    value = m.defaultInTime,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(defaultInTime = it))) },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.defaultInTime),
                        listOf("০৯", "০৯:১৫", "১০")
                    )
                )
                ReturnTextField(
                    label = "ডিফল্ট প্রস্থান",
                    value = m.defaultOutTime,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(defaultOutTime = it))) },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.defaultOutTime),
                        listOf("০৪", "০৩:১৫", "০২")
                    )
                )
            }

            Surface(
                color = SlateBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ফাঁকা শিক্ষক কলাম/সারি বাদ দিন", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = SlateText)
                        Text(
                            if (m.trimEmptyTeacherSlots) "শুধু কর্মরত শিক্ষকদের কলাম দেখাবে" else "কমপক্ষে ${bn(m.minTeacherSlots.toString())}টি কলাম/সারি (ফাঁকা জায়গাসহ) রাখবে",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    Switch(
                        checked = m.trimEmptyTeacherSlots,
                        onCheckedChange = { onUpdateReport(r.copy(meta = m.copy(trimEmptyTeacherSlots = it))) }
                    )
                }
            }
        }

        ReturnSectionCard(
            title = "১১–১০ তারিখ দৈনিক হাজিরা",
            subtitle = "যে কোনো তারিখে ট্যাপ করে উপস্থিতি বা ছুটি পরিবর্তন করুন",
            trailing = {
                if (r.teachers.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            onUpdateReport(
                                r.copy(
                                    teachers = r.teachers.map { it.copy(attendanceOverrides = emptyMap()) }
                                )
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("অটো রিসেট", fontSize = 11.5.sp)
                    }
                }
            }
        ) {
            if (r.teachers.isEmpty()) {
                Text("হাজিরা সম্পাদনার জন্য প্রথমে কমপক্ষে একজন শিক্ষক যোগ করুন।", fontSize = 12.sp, color = SlateMuted)
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    r.teachers.forEachIndexed { idx, t ->
                        val label = t.splitLinesNameAndMobile().first.ifBlank { "শিক্ষক ${bn((idx + 1).toString())}" }
                        FilterChip(
                            selected = selectedTeacherId == t.id,
                            onClick = { selectedTeacherId = t.id },
                            label = { Text("${bn((idx + 1).toString())}. $label", fontSize = 11.5.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        )
                    }
                }

                val activeTeacher = r.teachers.firstOrNull { it.id == selectedTeacherId } ?: r.teachers.first()
                val cells = resolved.teacherGrid[activeTeacher.id].orEmpty()

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    resolved.attendanceCycleDays.forEach { day ->
                        val cell = cells[day.dateIso]
                        val status = cell?.status ?: AttendanceDayStatus.PRESENT
                        val isHoliday = status != AttendanceDayStatus.PRESENT
                        Surface(
                            onClick = { editingCellPair = activeTeacher to day },
                            color = when (status) {
                                AttendanceDayStatus.PRESENT -> Color.White
                                AttendanceDayStatus.WEEKLY_HOLIDAY -> AmberBg
                                AttendanceDayStatus.GOVT_HOLIDAY -> RoseBg
                                AttendanceDayStatus.PERSONAL_LEAVE, AttendanceDayStatus.OTHER_LEAVE -> TealSoft
                            },
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${pad2Bn(day.day)} ${returnMonthNameBn(day.month)} (${dayShortBn(day.dayOfWeek)})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = SlateText
                                    )
                                    Text(
                                        text = when {
                                            !cell?.note.isNullOrBlank() -> cell!!.note
                                            status == AttendanceDayStatus.GOVT_HOLIDAY -> day.govtHolidayTitle ?: status.labelBn
                                            else -> status.labelBn
                                        },
                                        fontSize = 10.sp,
                                        color = if (isHoliday) AmberNotice else EmeraldGrade
                                    )
                                }
                                Text(
                                    text = if (status == AttendanceDayStatus.PRESENT) {
                                        "আগমন ${bn(cell?.inTime.orEmpty())} · প্রস্থান ${bn(cell?.outTime.orEmpty())}"
                                    } else {
                                        "—"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = if (status == AttendanceDayStatus.PRESENT) TealDark else SlateMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pair = editingCellPair
    if (pair != null) {
        val (teacher, day) = pair
        val current = resolved.teacherGrid[teacher.id]?.get(day.dateIso)
        var statusDraft by remember(pair) { mutableStateOf(current?.status ?: AttendanceDayStatus.PRESENT) }
        var inDraft by remember(pair) { mutableStateOf(current?.inTime?.ifBlank { m.defaultInTime } ?: m.defaultInTime) }
        var outDraft by remember(pair) { mutableStateOf(current?.outTime?.ifBlank { m.defaultOutTime } ?: m.defaultOutTime) }

        AlertDialog(
            onDismissRequest = { editingCellPair = null },
            title = {
                Text(
                    "${pad2Bn(day.day)} ${returnMonthNameBn(day.month)} — ${teacher.splitLinesNameAndMobile().first}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AttendanceDayStatus.entries.forEach { st ->
                            FilterChip(
                                selected = statusDraft == st,
                                onClick = { statusDraft = st },
                                label = { Text(st.labelBn, fontSize = 11.sp) }
                            )
                        }
                    }
                    if (statusDraft == AttendanceDayStatus.PRESENT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReturnTextField(
                                label = "আগমন",
                                value = inDraft,
                                onValueChange = { inDraft = it },
                                modifier = Modifier.weight(1f),
                                suggestions = mergeMinSuggestions(
                                    listOf(m.defaultInTime),
                                    listOf("০৯", "০৯:১৫", "০৯:৩০", "১০")
                                )
                            )
                            ReturnTextField(
                                label = "প্রস্থান",
                                value = outDraft,
                                onValueChange = { outDraft = it },
                                modifier = Modifier.weight(1f),
                                suggestions = mergeMinSuggestions(
                                    listOf(m.defaultOutTime),
                                    listOf("০৪", "০৩:১৫", "০২", "০১")
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nextOv = teacher.attendanceOverrides.toMutableMap()
                        nextOv[day.dateIso] = MonthlyReturnTeacherDayOverride(
                            status = statusDraft,
                            inTime = if (statusDraft == AttendanceDayStatus.PRESENT) inDraft else "",
                            outTime = if (statusDraft == AttendanceDayStatus.PRESENT) outDraft else ""
                        )
                        // ব্যক্তিগত ছুটি হলে সিঙ্ক করি; অন্য যেকোনো স্ট্যাটাস হলে তালিকা থেকে বাদ দেই
                        val nextLeaves = if (statusDraft == AttendanceDayStatus.PERSONAL_LEAVE) {
                            teacher.personalLeaveDates + day.dateIso
                        } else {
                            teacher.personalLeaveDates - day.dateIso
                        }
                        onUpdateReport(
                            r.copy(
                                teachers = r.teachers.map { t ->
                                    if (t.id == teacher.id) {
                                        t.copy(attendanceOverrides = nextOv, personalLeaveDates = nextLeaves)
                                    } else t
                                }
                            )
                        )
                        editingCellPair = null
                    }
                ) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onUpdateReport(
                                r.copy(
                                    teachers = r.teachers.map { t ->
                                        if (t.id == teacher.id) {
                                            t.copy(attendanceOverrides = t.attendanceOverrides - day.dateIso)
                                        } else t
                                    }
                                )
                            )
                            editingCellPair = null
                        }
                    ) { Text("অটো") }
                    TextButton(onClick = { editingCellPair = null }) { Text("বাতিল") }
                }
            }
        )
    }
}

// 4. শিক্ষকের তথ্য
@Composable
fun TeachersInfoGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val m = r.meta
    var editingTeacher by remember { mutableStateOf<MonthlyReturnTeacher?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard(
            title = "পদসংখ্যা ও শূন্যপদ",
            subtitle = "কর্মরত: ${pad2Bn(r.teachers.size)} জন (স্বয়ংক্রিয়)"
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField(
                    label = "অনুমোদিত পদ",
                    value = m.sanctionedTeacherPosts,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(sanctionedTeacherPosts = it))) },
                    allowEmptyZero = false,
                    modifier = Modifier.weight(1f)
                )
                ReturnIntField(
                    label = "শূন্যপদ (প্র. শি.)",
                    value = m.vacantHeadTeacher,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(vacantHeadTeacher = it))) },
                    allowEmptyZero = false,
                    modifier = Modifier.weight(1f)
                )
                ReturnIntField(
                    label = "শূন্যপদ (সহ. শি.)",
                    value = m.vacantAssistantTeacher,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(vacantAssistantTeacher = it))) },
                    allowEmptyZero = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        ReturnSectionCard(
            title = "শিক্ষক তালিকা (${bn(r.teachers.size.toString())} জন)",
            subtitle = "প্রথম পাতার ১৬ কলামের তথ্য ও নৈমিত্তিক ছুটির জের",
            trailing = {
                Button(
                    onClick = {
                        editingTeacher = MonthlyReturnTeacher(
                            id = UUID.randomUUID().toString(),
                            designation = if (r.teachers.isEmpty()) "প্র. শি." else "সহ. শি."
                        )
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 42.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন শিক্ষক", fontSize = 12.sp)
                }
            }
        ) {
            if (r.teachers.isEmpty()) {
                Text(
                    "এখনো কোনো শিক্ষক যুক্ত নেই। '+ নতুন শিক্ষক' চাপুন বা উপরের 'অ্যাপ থেকে আনুন' ব্যবহার করুন।",
                    fontSize = 12.sp,
                    color = SlateMuted
                )
            } else {
                r.teachers.forEachIndexed { idx, t ->
                    val summary = resolved.teacherSummaries.getOrNull(idx)
                    val (tName, tMob) = t.splitLinesNameAndMobile()
                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${pad2Bn(idx + 1)}. ${tName.ifBlank { "নামহীন শিক্ষক" }} (${t.designation})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = SlateText
                                    )
                                    Text(
                                        buildString {
                                            if (tMob.isNotBlank()) append("মোবাইল: ${bn(tMob)} · ")
                                            append("CL চলতি: ${pad2Bn(summary?.casualLeaveCurrentMonth ?: 0)} · এ পর্যন্ত: ${pad2Bn(summary?.casualLeaveYtd ?: 0)}")
                                        },
                                        fontSize = 11.sp,
                                        color = TealDark
                                    )
                                }
                                Row {
                                    if (idx > 0) {
                                        IconButton(
                                            onClick = {
                                                val mut = r.teachers.toMutableList()
                                                val item = mut.removeAt(idx)
                                                mut.add(idx - 1, item)
                                                onUpdateReport(r.copy(teachers = mut))
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) { Icon(Icons.Rounded.ArrowUpward, "উপরে তুলুন", modifier = Modifier.size(16.dp)) }
                                    }
                                    if (idx < r.teachers.lastIndex) {
                                        IconButton(
                                            onClick = {
                                                val mut = r.teachers.toMutableList()
                                                val item = mut.removeAt(idx)
                                                mut.add(idx + 1, item)
                                                onUpdateReport(r.copy(teachers = mut))
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) { Icon(Icons.Rounded.ArrowDownward, "নিচে নামান", modifier = Modifier.size(16.dp)) }
                                    }
                                    IconButton(
                                        onClick = { editingTeacher = t },
                                        modifier = Modifier.size(36.dp)
                                    ) { Icon(Icons.Rounded.Edit, "সম্পাদনা", tint = TealPrimary, modifier = Modifier.size(17.dp)) }
                                    IconButton(
                                        onClick = { onUpdateReport(r.copy(teachers = r.teachers.filterNot { it.id == t.id })) },
                                        modifier = Modifier.size(36.dp)
                                    ) { Icon(Icons.Rounded.DeleteOutline, "মুছুন", tint = RoseDanger, modifier = Modifier.size(17.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val draft = editingTeacher
    if (draft != null) {
        var nameMob by remember(draft.id) { mutableStateOf(draft.nameAndMobile) }
        var desig by remember(draft.id) { mutableStateOf(draft.designation) }
        var bank by remember(draft.id) { mutableStateOf(draft.bankAccount) }
        var qual by remember(draft.id) { mutableStateOf(draft.qualificationAndTraining) }
        var dob by remember(draft.id) { mutableStateOf(draft.birthDate) }
        var priorCl by remember(draft.id) { mutableStateOf(draft.priorCasualLeaveOffset) }
        var firstJoin by remember(draft.id) { mutableStateOf(draft.firstJoiningDate) }
        var govtJoin by remember(draft.id) { mutableStateOf(draft.govtJoiningDate) }
        var schoolJoin by remember(draft.id) { mutableStateOf(draft.currentSchoolJoiningDate) }
        var postJoin by remember(draft.id) { mutableStateOf(draft.currentPostJoiningDate) }
        var pay by remember(draft.id) { mutableStateOf(draft.basicPay) }
        var train by remember(draft.id) { mutableStateOf(draft.subjectTraining) }

        AlertDialog(
            onDismissRequest = { editingTeacher = null },
            title = { Text("শিক্ষকের তথ্য", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().height(420.dp).let { mod ->
                        // verticalScroll inside dialog body
                        mod
                    }
                ) {
                    val reusableTeacherNames = remember(r.teachers) {
                        mergeMinSuggestions(
                            r.teachers.map { it.nameAndMobile },
                            listOf(
                                "শাহনাজ পারভীন\n০১৭১৮২৯০৮৭৮",
                                "রাশিদা খানম\n০১৬২২৯৫০১০০",
                                "সহকারী শিক্ষক\n০১৭"
                            )
                        )
                    }
                    val reusableDesignations = remember(r.teachers, desig) {
                        mergeMinSuggestions(
                            listOf(desig) + r.teachers.map { it.designation },
                            listOf("প্র. শি.", "সহ. শি.", "চ. দা. প্র. শি.")
                        )
                    }
                    val reusableBanks = remember(r.teachers, bank) {
                        mergeMinSuggestions(
                            listOf(bank) + r.teachers.map { it.bankAccount },
                            listOf("৩৪০১৪৫৩২", "৩৪০৭৯৯৩৯", "২০৩০৫০১০০৭৬৭৬")
                        )
                    }
                    val reusableQuals = remember(r.teachers, qual) {
                        mergeMinSuggestions(
                            listOf(qual) + r.teachers.map { it.qualificationAndTraining },
                            listOf(
                                "এম. এস. এস.,\nসি. ইন. এড.",
                                "এম. এ.,\nসি. ইন. এড.",
                                "বি. এ.,\nডি. পি. এড.",
                                "এম. এস. সি.,\nডি. পি. এড.",
                                "এম. বি. এ.",
                                "বি. টি. পি. টি."
                            )
                        )
                    }
                    val reusableDobs = remember(r.teachers, dob) {
                        mergeMinSuggestions(
                            listOf(dob) + r.teachers.map { it.birthDate },
                            listOf("২৫/০৭/১৯৮১", "১৫/০৫/১৯৮২", "২১/১০/১৯৯১")
                        )
                    }
                    val reusableJoinDates = remember(r.teachers, firstJoin, govtJoin, schoolJoin, postJoin) {
                        mergeMinSuggestions(
                            listOf(firstJoin, govtJoin, schoolJoin, postJoin) +
                                r.teachers.flatMap {
                                    listOf(
                                        it.firstJoiningDate,
                                        it.govtJoiningDate,
                                        it.currentSchoolJoiningDate,
                                        it.currentPostJoiningDate
                                    )
                                },
                            listOf("১৬/০১/২০০৫", "৩০/০৪/২০০৯", "২২/০১/২০২৩")
                        )
                    }
                    val reusablePays = remember(r.teachers, pay) {
                        mergeMinSuggestions(
                            listOf(pay) + r.teachers.map { it.basicPay },
                            listOf("২৪,৮৭০/-", "২১,৩৮০/-", "২০,৮১০/-", "১৭,৯৬০/-", "১২,৭৪০/-")
                        )
                    }
                    val reusableTrainings = remember(r.teachers) {
                        mergeMinSuggestions(
                            emptyList(),
                            listOf("ICT", "গণিত", "বাংলা", "বিজ্ঞান", "ইংরেজি", "বাওবি", "TMTE", "সংগীত")
                        )
                    }

                    androidx.compose.foundation.lazy.LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ReturnTextField(
                                label = "নাম ও মোবাইল (২য় লাইনে মোবাইল)",
                                value = nameMob,
                                onValueChange = { nameMob = it },
                                singleLine = false,
                                placeholder = "শাহনাজ পারভীন\n০১৭১৮২৯০৮৭৮",
                                suggestions = reusableTeacherNames
                            )
                        }
                        item {
                            ReturnQuickChipSelector(
                                label = "পদবী",
                                value = desig,
                                options = listOf("প্র. শি.", "সহ. শি.", "চ. দা. প্র. শি."),
                                onSelect = { desig = it }
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "পদবী (কাস্টম)",
                                value = desig,
                                onValueChange = { desig = it },
                                suggestions = reusableDesignations
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "ব্যাংক হিসাব নম্বর",
                                value = bank,
                                onValueChange = { bank = it },
                                suggestions = reusableBanks
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "সর্বোচ্চ শিক্ষাগত যোগ্যতা ও প্রশিক্ষণ",
                                value = qual,
                                onValueChange = { qual = it },
                                singleLine = false,
                                suggestions = reusableQuals
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "জন্মতারিখ",
                                value = dob,
                                onValueChange = { dob = it },
                                placeholder = "২৫/০৭/১৯৮১",
                                suggestions = reusableDobs
                            )
                        }
                        item { ReturnIntField("পূর্বের নৈমিত্তিক ছুটির জের (যদি পূর্বের মাস না থাকে)", priorCl, { priorCl = it }, allowEmptyZero = false) }
                        item {
                            ReturnTextField(
                                label = "চাকুরীতে প্রথম যোগদান",
                                value = firstJoin,
                                onValueChange = { firstJoin = it },
                                suggestions = reusableJoinDates
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "সরকারী চাকুরীতে প্রথম যোগদান",
                                value = govtJoin,
                                onValueChange = { govtJoin = it },
                                suggestions = reusableJoinDates
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "এ বিদ্যালয়ে যোগদান",
                                value = schoolJoin,
                                onValueChange = { schoolJoin = it },
                                suggestions = reusableJoinDates
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "বর্তমান পদে যোগদান",
                                value = postJoin,
                                onValueChange = { postJoin = it },
                                suggestions = reusableJoinDates
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "মূল বেতন",
                                value = pay,
                                onValueChange = { pay = it },
                                placeholder = "২৪,৮৭০/-",
                                suggestions = reusablePays
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "বিষয়ভিত্তিক প্রশিক্ষণ (ICT সহ)",
                                value = train,
                                onValueChange = { train = it },
                                singleLine = false,
                                suggestions = reusableTrainings,
                                appendCommaOnSuggestion = true
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = draft.copy(
                            nameAndMobile = nameMob.trim(),
                            designation = desig.trim().ifBlank { "সহ. শি." },
                            bankAccount = bank.trim(),
                            qualificationAndTraining = qual.trim(),
                            birthDate = dob.trim(),
                            priorCasualLeaveOffset = priorCl,
                            firstJoiningDate = firstJoin.trim(),
                            govtJoiningDate = govtJoin.trim(),
                            currentSchoolJoiningDate = schoolJoin.trim(),
                            currentPostJoiningDate = postJoin.trim(),
                            basicPay = pay.trim(),
                            subjectTraining = train.trim()
                        )
                        val exists = r.teachers.any { it.id == updated.id }
                        val nextList = if (exists) {
                            r.teachers.map { if (it.id == updated.id) updated else it }
                        } else {
                            r.teachers + updated
                        }
                        onUpdateReport(r.copy(teachers = nextList))
                        editingTeacher = null
                    }
                ) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { editingTeacher = null }) { Text("বাতিল") }
            }
        )
    }
}

// 5. ছাত্র-ছাত্রীর তথ্য ও গড় উপস্থিতি
@Composable
fun StudentsAndAttendanceGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val g = resolved.studentGrandTotal
    val teachingDaysDefault = resolved.workingDayStats.effectiveTeachingDays

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard(
            title = "সারাংশ (স্বয়ংক্রিয় মোট)",
            subtitle = "মাসিক হাজিরা বসালে পাঠদিবস (${pad2Bn(teachingDaysDefault)} দিন) দিয়ে গড় ও হার অটো হিসাব হবে"
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnSummaryStatPill(
                    label = "মোট শিক্ষার্থী",
                    value = "${bn(g.total.toString())} (ছাত্র ${bn(g.boys.toString())} · ছাত্রী ${bn(g.girls.toString())})",
                    tint = TealPrimary,
                    modifier = Modifier.weight(1.2f)
                )
                ReturnSummaryStatPill(
                    label = "গড় উপস্থিতি",
                    value = "${bn(g.avgTotal.toString())} (${g.rateTotalPct?.let { "${bn(it.toString())}%" } ?: "—"})",
                    tint = EmeraldGrade,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        resolved.studentStats.forEachIndexed { idx, st ->
            val row = st.row
            var expanded by remember(row.classId) { mutableStateOf(idx in 1..6) }
            ReturnSectionCard(
                title = "${row.classLabel} শ্রেণি — মোট ${bn(st.totalStudents.toString())} জন",
                subtitle = "গড় উপস্থিতি: ${bn(st.avgTotal.toString())} জন (${st.rateTotalPct?.let { "${bn(it.toString())}%" } ?: "—"})",
                trailing = {
                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(40.dp)) {
                        Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, "বিস্তারিত")
                    }
                }
            ) {
                if (expanded) {
                    fun updateRow(transform: (com.kgps.result.MonthlyReturnClassStudentRow) -> com.kgps.result.MonthlyReturnClassStudentRow) {
                        val next = r.studentRows.mapIndexed { i, cur -> if (i == idx) transform(cur) else cur }
                        onUpdateReport(r.copy(studentRows = next))
                    }

                    Text("মোট ছাত্র-ছাত্রী", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReturnIntField("ছাত্র", row.boys, { v -> updateRow { it.copy(boys = v) } }, Modifier.weight(1f))
                        ReturnIntField("ছাত্রী", row.girls, { v -> updateRow { it.copy(girls = v) } }, Modifier.weight(1f))
                        ReturnSummaryStatPill("মোট", bn(st.totalStudents.toString()), TealDark, Modifier.weight(0.75f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReturnIntField("হিন্দু (ছাত্র)", row.hinduBoys, { v -> updateRow { it.copy(hinduBoys = v) } }, Modifier.weight(1f))
                        ReturnIntField("হিন্দু (ছাত্রী)", row.hinduGirls, { v -> updateRow { it.copy(hinduGirls = v) } }, Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReturnIntField("বিশেষ চাহিদা (ছাত্র)", row.specialBoys, { v -> updateRow { it.copy(specialBoys = v) } }, Modifier.weight(1f))
                        ReturnIntField("বিশেষ চাহিদা (ছাত্রী)", row.specialGirls, { v -> updateRow { it.copy(specialGirls = v) } }, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            if (row.useManualAverage) "সরাসরি গড় উপস্থিতি এন্ট্রি" else "মাসিক মোট হাজিরা (পাঠদিবস: ${pad2Bn(st.teachingDaysUsed)})",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark
                        )
                        FilterChip(
                            selected = row.useManualAverage,
                            onClick = { updateRow { it.copy(useManualAverage = !it.useManualAverage) } },
                            label = { Text(if (row.useManualAverage) "মাসিক মোট এন্ট্রি করুন" else "সরাসরি গড় দিন", fontSize = 10.5.sp) }
                        )
                    }

                    if (row.useManualAverage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReturnIntField("গড় ছাত্র", row.manualAvgBoys, { v -> updateRow { it.copy(manualAvgBoys = v) } }, Modifier.weight(1f))
                            ReturnIntField("গড় ছাত্রী", row.manualAvgGirls, { v -> updateRow { it.copy(manualAvgGirls = v) } }, Modifier.weight(1f))
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReturnIntField("মাসিক হাজিরা (ছাত্র)", row.monthlyPresentBoysSum, { v -> updateRow { it.copy(monthlyPresentBoysSum = v) } }, Modifier.weight(1f))
                            ReturnIntField("মাসিক হাজিরা (ছাত্রী)", row.monthlyPresentGirlsSum, { v -> updateRow { it.copy(monthlyPresentGirlsSum = v) } }, Modifier.weight(1f))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReturnSummaryStatPill(
                            "অটো গড়",
                            "${bn(st.avgBoys.toString())} + ${bn(st.avgGirls.toString())} = ${bn(st.avgTotal.toString())}",
                            EmeraldGrade,
                            Modifier.weight(1f)
                        )
                        ReturnSummaryStatPill(
                            "অটো হার",
                            "${st.rateBoysPct?.let { "${bn(it.toString())}%" } ?: "—"} / ${st.rateGirlsPct?.let { "${bn(it.toString())}%" } ?: "—"} · ${st.rateTotalPct?.let { "${bn(it.toString())}%" } ?: "—"}",
                            TealPrimary,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReturnSevenDayCalendarGrid(
    days: List<ReturnCalendarDay>,
    isDaySelected: (ReturnCalendarDay) -> Boolean,
    isDayDisabled: (ReturnCalendarDay) -> Boolean,
    cellSubLabel: (ReturnCalendarDay) -> String,
    selectedBg: Color,
    selectedBorder: Color,
    selectedTextColor: Color,
    weeklyBg: Color,
    weeklyBorder: Color,
    weeklyTextColor: Color,
    onDayClick: (ReturnCalendarDay) -> Unit
) {
    val weekdayHeaders = remember {
        listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
    }
    val leadingBlanks = remember(days) {
        if (days.isEmpty()) 0
        else (days.first().dayOfWeek - Calendar.SUNDAY).coerceIn(0, 6)
    }
    val slots = remember(days, leadingBlanks) {
        val raw: MutableList<ReturnCalendarDay?> = MutableList(leadingBlanks) { null }
        raw.addAll(days)
        val rem = raw.size % 7
        if (rem != 0) {
            repeat(7 - rem) { raw.add(null) }
        }
        raw
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekdayHeaders.forEachIndexed { idx, label ->
                val isWeekend = idx == 5 || idx == 6
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isWeekend) AmberNotice else SlateMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        slots.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { d ->
                    if (d == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        )
                    } else {
                        val selected = isDaySelected(d)
                        val disabled = isDayDisabled(d)
                        val sub = cellSubLabel(d)
                        val bg = when {
                            selected -> selectedBg
                            disabled -> weeklyBg
                            else -> Color.White
                        }
                        val border = when {
                            selected -> selectedBorder
                            disabled -> weeklyBorder
                            else -> SlateOutline
                        }
                        val txtColor = when {
                            selected -> selectedTextColor
                            disabled -> weeklyTextColor
                            else -> SlateText
                        }

                        Surface(
                            onClick = { if (!disabled) onDayClick(d) },
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 34.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 2.dp, horizontal = 2.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = pad2Bn(d.day),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = txtColor,
                                        lineHeight = 12.sp
                                    )
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            fontSize = 7.5.sp,
                                            color = txtColor,
                                            maxLines = 1,
                                            lineHeight = 8.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun dayShortBn(dow: Int): String = when (dow) {
    Calendar.SATURDAY -> "শনি"
    Calendar.SUNDAY -> "রবি"
    Calendar.MONDAY -> "সোম"
    Calendar.TUESDAY -> "মঙ্গল"
    Calendar.WEDNESDAY -> "বুধ"
    Calendar.THURSDAY -> "বৃহঃ"
    Calendar.FRIDAY -> "শুক্র"
    else -> ""
}

internal fun formatIsoDisplayBn(dateIso: String): String {
    val parts = dateIso.split("-")
    return if (parts.size == 3) "${bn(parts[2])}/${bn(parts[1])}/${bn(parts[0])}" else bn(dateIso)
}

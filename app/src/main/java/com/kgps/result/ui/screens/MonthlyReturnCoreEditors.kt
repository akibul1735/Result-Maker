@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.kgps.result.MonthlyReturnClassStudentRow
import com.kgps.result.MonthlyReturnGovtHoliday
import com.kgps.result.MonthlyReturnPlanner
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.MonthlyReturnTeacher
import com.kgps.result.MonthlyReturnTeacherDayOverride
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.ReturnCalendarDay
import com.kgps.result.bn
import com.kgps.result.pad2Bn
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.CompactOptionDropdown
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
    val isEditMode = LocalReturnEditMode.current
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    val r = resolved.report
    val ws = resolved.workingDayStats
    val m = r.meta
    var showConfirmAutoDays by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReturnSummaryStatPill(
                label = "মোট দিন ও সাপ্তাহিক",
                value = "${pad2Bn(ws.totalDaysInMonth)} দিন · ছুটি ${pad2Bn(ws.weeklyHolidayDays)}",
                tint = SlateText,
                modifier = Modifier.weight(1f)
            )
            ReturnSummaryStatPill(
                label = "কার্য / পাঠদিবস",
                value = "${pad2Bn(ws.effectiveWorkingDays)} / ${pad2Bn(ws.effectiveTeachingDays)} দিন",
                tint = TealPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        ReturnSectionCard(
            title = "কার্যদিবস ও পাঠদিবস হিসাব (${r.monthTitleBn})",
            subtitle = "১–${bn(ws.totalDaysInMonth.toString())} তারিখ · অটো ${pad2Bn(ws.autoWorkingDays)} দিন",
            collapsible = true,
            defaultExpanded = false
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnIntField(
                    label = "কার্য দিবস (অটো ${pad2Bn(ws.autoWorkingDays)})",
                    value = r.manualWorkingDays ?: 0,
                    onValueChange = { v ->
                        onUpdateReport(r.copy(manualWorkingDays = if (v == 0) null else v))
                    },
                    scriptKey = "THIS_MONTH:working_days",
                    parentScriptKeys = listOf("THIS_MONTH"),
                    modifier = Modifier.weight(1f)
                )
                ReturnIntField(
                    label = "পাঠ দিবস (${pad2Bn(ws.effectiveWorkingDays)})",
                    value = r.manualTeachingDays ?: 0,
                    onValueChange = { v ->
                        onUpdateReport(r.copy(manualTeachingDays = if (v == 0) null else v))
                    },
                    scriptKey = "THIS_MONTH:teaching_days",
                    parentScriptKeys = listOf("THIS_MONTH"),
                    modifier = Modifier.weight(1f)
                )
            }
            if (r.manualWorkingDays != null || r.manualTeachingDays != null) {
                TextButton(
                    onClick = {
                        if (isEditMode) {
                            showConfirmAutoDays = true
                        } else {
                            onLockedAttempt?.invoke()
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("অটো কার্য/পাঠদিবসে ফিরিয়ে নিন", fontSize = 13.sp)
                }
            }
        }

        ReturnSectionCard(
            title = "শিরোনামের দ্রুত তথ্য",
            subtitle = "নং: ${m.schoolNumber.ifBlank { "—" }} · দূরত্ব: ${m.distanceFromUpazila.ifBlank { "—" }}",
            collapsible = true,
            defaultExpanded = false
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnTextField(
                    label = "বিদ্যালয় নং",
                    value = m.schoolNumber,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(schoolNumber = it))) },
                    scriptKey = "THIS_MONTH:school_no",
                    parentScriptKeys = listOf("THIS_MONTH"),
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "উপজেলা থেকে দূরত্ব",
                    value = m.distanceFromUpazila,
                    placeholder = "যেমন: ০৩ কি. মি.",
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(distanceFromUpazila = it))) },
                    scriptKey = "THIS_MONTH:distance",
                    parentScriptKeys = listOf("THIS_MONTH"),
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }

    if (showConfirmAutoDays) {
        AlertDialog(
            onDismissRequest = { showConfirmAutoDays = false },
            title = { Text("অটো কার্য ও পাঠদিবস সেট করবেন?", fontSize = 16.5.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "হাতে লেখা কার্য ও পাঠদিবস বাদ দিয়ে ক্যালেন্ডার অনুযায়ী অটো ${pad2Bn(ws.autoWorkingDays)} দিনে ফিরিয়ে আনা হবে।",
                    fontSize = 13.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReport(r.copy(manualWorkingDays = null, manualTeachingDays = null))
                        showConfirmAutoDays = false
                    }
                ) { Text("অটো করুন", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmAutoDays = false }) {
                    Text("বাতিল", fontSize = 13.5.sp)
                }
            }
        )
    }
}

// 2. ছুটির হিসাব
@Composable
fun HolidayLeaveGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val isEditMode = LocalReturnEditMode.current
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    val r = resolved.report
    val ws = resolved.workingDayStats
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnSectionCard(
            title = "সাপ্তাহিক (শুক্র-শনি) ও সরকারি ছুটি",
            subtitle = "সাপ্তাহিক ${pad2Bn(ws.weeklyHolidayDays)} দিন · সরকারি ${pad2Bn(ws.totalGovtHolidayDays)} দিন (ট্যাপ করে ছুটি দিন/বাতিল করুন)",
            collapsible = true,
            defaultExpanded = false,
            accentTint = AmberNotice
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showNextMonthDates,
                    onClick = { showNextMonthDates = false },
                    label = { Text("${returnMonthNameBn(r.month)} (${bn(r.year.toString())})", fontSize = 12.5.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                )
                FilterChip(
                    selected = showNextMonthDates,
                    onClick = { showNextMonthDates = true },
                    label = { Text("${returnMonthNameBn(nextM)} ১–১০ (হাজিরা)", fontSize = 12.5.sp) },
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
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
                        if (isEditMode) {
                            editingHolidayDay = d
                            holidayTitleDraft = govtMap[d.dateIso]?.title ?: "সরকারি ছুটি"
                        } else {
                            onLockedAttempt?.invoke()
                        }
                    }
                }
            )

            if (r.govtHolidays.isNotEmpty()) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
                Text("নির্বাচিত সরকারি ছুটিসমূহ:", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = SlateText)
                r.govtHolidays.sortedBy { it.dateIso }.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { gh ->
                            Surface(
                                color = RoseBg.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 9.dp, end = 3.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = formatIsoDisplayBn(gh.dateIso),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RoseDanger
                                        )
                                        Text(
                                            text = gh.title,
                                            fontSize = 11.5.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isEditMode) {
                                                onUpdateReport(
                                                    r.copy(govtHolidays = r.govtHolidays.filterNot { it.dateIso == gh.dateIso })
                                                )
                                            } else {
                                                onLockedAttempt?.invoke()
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "বাদ দিন", tint = RoseDanger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Personal CL Section
        val totalMonthlyCl = resolved.teacherSummaries.sumOf { it.casualLeaveCurrentMonth }
        ReturnSectionCard(
            title = "ব্যক্তিগত / নৈমিত্তিক ছুটি (CL)",
            subtitle = "চলতি মাসে মোট CL ${pad2Bn(totalMonthlyCl)} দিন · ১–৩১ (১ম পাতা) ও ১১–১০ (২য় পাতা)",
            collapsible = true,
            defaultExpanded = false,
            accentTint = TealPrimary
        ) {
            if (r.teachers.isEmpty()) {
                Text(
                    "এখনো কোনো শিক্ষক যোগ করা হয়নি। 'শিক্ষকের তথ্য' থেকে শিক্ষক যোগ করুন অথবা অ্যাপ থেকে আনুন।",
                    fontSize = 13.sp,
                    color = SlateMuted
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    r.teachers.forEachIndexed { idx, t ->
                        val name = t.splitLinesNameAndMobile().first.ifBlank { "শিক্ষক ${bn((idx + 1).toString())}" }
                        FilterChip(
                            selected = selectedTeacherIdForCl == t.id,
                            onClick = { selectedTeacherIdForCl = t.id },
                            label = { Text("${bn((idx + 1).toString())}. $name", fontSize = 12.5.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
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
                    if (!isEditMode) {
                        onLockedAttempt?.invoke()
                        return
                    }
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnSummaryStatPill(
                        label = "১ম পাতা (১–৩১)",
                        value = "${pad2Bn(summary?.casualLeaveCurrentMonth ?: 0)} দিন",
                        tint = TealPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    ReturnSummaryStatPill(
                        label = "এ পর্যন্ত (মোট)",
                        value = "${pad2Bn(summary?.casualLeaveYtd ?: 0)} দিন",
                        tint = AmberNotice,
                        modifier = Modifier.weight(1f)
                    )
                }
                ReturnSummaryStatPill(
                    label = "২য় পাতা হাজিরা চক্র (১১–১০)",
                    value = "${pad2Bn(summary?.casualLeaveAttendanceCycleCount ?: 0)} দিন",
                    tint = EmeraldGrade,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = SlateBg,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "১–১০: শুধু ১ম পাতা (আগের মাসে সিঙ্ক) · ১১–৩১: ১ম+২য় পাতা · পরের ১–১০: ২য় পাতা (পরের মাসে সিঙ্ক)",
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = SlateMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                Text(
                    "${returnMonthNameBn(r.month)} (১–${bn(resolved.monthDays.size.toString())} তারিখ):",
                    fontSize = 12.5.sp,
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
                        "পরের মাস: ${returnMonthNameBn(nextM)} ১–১০ তারিখ (২য় পাতা ও পরের মাসে সিঙ্ক):",
                        fontSize = 12.5.sp,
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
            title = { Text("সরকারি ছুটি: ${formatIsoDisplayBn(targetDay.dateIso)}", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                ReturnTextField(
                    label = "ছুটির কারণ/নাম",
                    value = holidayTitleDraft,
                    onValueChange = { holidayTitleDraft = it },
                    enabled = true,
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
                    Text(if (exists) "আপডেট করুন" else "ছুটি যোগ করুন", fontSize = 13.5.sp)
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
                            Text("ছুটি বাতিল", color = RoseDanger, fontSize = 13.5.sp)
                        }
                    }
                    TextButton(onClick = { editingHolidayDay = null }) {
                        Text("বন্ধ", fontSize = 13.5.sp)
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
    val isEditMode = LocalReturnEditMode.current
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    val r = resolved.report
    val m = r.meta
    var selectedTeacherId by remember(r.teachers) {
        mutableStateOf(r.teachers.firstOrNull()?.id.orEmpty())
    }
    var editingCellPair by remember { mutableStateOf<Pair<MonthlyReturnTeacher, ReturnCalendarDay>?>(null) }
    var showConfirmBulkAuto by remember { mutableStateOf(false) }
    var pendingSingleDayAuto by remember { mutableStateOf<Pair<MonthlyReturnTeacher, ReturnCalendarDay>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnSectionCard(
            title = "সময়সূচি ও কলাম সেটিংস",
            subtitle = "আগমন ${bn(m.defaultInTime)} · প্রস্থান ${bn(m.defaultOutTime)} · কোড ${m.scheduleCode}",
            collapsible = true,
            defaultExpanded = false,
            accentTint = EmeraldGrade
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnTextField(
                    label = "ডিফল্ট আগমন",
                    value = m.defaultInTime,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(defaultInTime = it))) },
                    scriptKey = "TEACHER_ATTENDANCE_11_10:in_time",
                    parentScriptKeys = listOf("TEACHER_ATTENDANCE_11_10"),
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
                    scriptKey = "TEACHER_ATTENDANCE_11_10:out_time",
                    parentScriptKeys = listOf("TEACHER_ATTENDANCE_11_10"),
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.defaultOutTime),
                        listOf("০৪", "০৩:১৫", "০২")
                    )
                )
            }

            ReturnTextField(
                label = "কলাম কোড",
                value = m.scheduleCode,
                onValueChange = { onUpdateReport(r.copy(meta = m.copy(scheduleCode = it))) }
            )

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
                        Text("ফাঁকা শিক্ষক কলাম/সারি বাদ দিন", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = SlateText)
                        Text(
                            if (m.trimEmptyTeacherSlots) "শুধু কর্মরত শিক্ষকদের কলাম দেখাবে" else "কমপক্ষে ${bn(m.minTeacherSlots.toString())}টি কলাম/সারি (ফাঁকা জায়গাসহ) রাখবে",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                    Switch(
                        checked = m.trimEmptyTeacherSlots,
                        onCheckedChange = { checked ->
                            if (isEditMode) {
                                onUpdateReport(r.copy(meta = m.copy(trimEmptyTeacherSlots = checked)))
                            } else {
                                onLockedAttempt?.invoke()
                            }
                        }
                    )
                }
            }
        }

        ReturnSectionCard(
            title = "১১–১০ তারিখ দৈনিক হাজিরা",
            subtitle = "${resolved.cycleStartDateBn} হতে ${resolved.cycleEndDateBn} (${bn(resolved.attendanceCycleDays.size.toString())} দিন)",
            collapsible = true,
            defaultExpanded = false,
            accentTint = EmeraldGrade,
            trailing = {
                if (r.teachers.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            if (isEditMode) {
                                showConfirmBulkAuto = true
                            } else {
                                onLockedAttempt?.invoke()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("অটো", fontSize = 12.sp)
                    }
                }
            }
        ) {
            if (r.teachers.isEmpty()) {
                Text("হাজিরা সম্পাদনার জন্য প্রথমে কমপক্ষে একজন শিক্ষক যোগ করুন।", fontSize = 13.sp, color = SlateMuted)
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
                            label = { Text("${bn((idx + 1).toString())}. $label", fontSize = 12.5.sp) },
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        )
                    }
                }

                val activeTeacher = r.teachers.firstOrNull { it.id == selectedTeacherId } ?: r.teachers.first()
                val cells = resolved.teacherGrid[activeTeacher.id].orEmpty()

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    resolved.attendanceCycleDays.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { day ->
                                val cell = cells[day.dateIso]
                                val status = cell?.status ?: AttendanceDayStatus.PRESENT
                                val isHoliday = status != AttendanceDayStatus.PRESENT
                                Surface(
                                    onClick = {
                                        if (isEditMode) {
                                            editingCellPair = activeTeacher to day
                                        } else {
                                            onLockedAttempt?.invoke()
                                        }
                                    },
                                    color = when (status) {
                                        AttendanceDayStatus.PRESENT -> Color.White
                                        AttendanceDayStatus.WEEKLY_HOLIDAY -> AmberBg
                                        AttendanceDayStatus.GOVT_HOLIDAY -> RoseBg
                                        AttendanceDayStatus.PERSONAL_LEAVE, AttendanceDayStatus.OTHER_LEAVE -> TealSoft
                                    },
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 56.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            "${pad2Bn(day.day)} ${returnMonthNameBn(day.month)} (${dayShortBn(day.dayOfWeek)})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (status == AttendanceDayStatus.PRESENT) {
                                                "${bn(cell?.inTime.orEmpty())} – ${bn(cell?.outTime.orEmpty())}"
                                            } else {
                                                when {
                                                    !cell?.note.isNullOrBlank() -> cell!!.note
                                                    status == AttendanceDayStatus.GOVT_HOLIDAY -> day.govtHolidayTitle ?: status.labelBn
                                                    else -> status.labelBn
                                                }
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            color = if (isHoliday) AmberNotice else EmeraldGrade,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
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
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactOptionDropdown(
                        label = "উপস্থিতির ধরন",
                        valueText = statusDraft.labelBn,
                        options = AttendanceDayStatus.entries,
                        isSelected = { statusDraft == it },
                        optionLabel = { it.labelBn },
                        onSelect = { statusDraft = it },
                        testTag = "attendance_status_dropdown"
                    )
                    if (statusDraft == AttendanceDayStatus.PRESENT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReturnTextField(
                                label = "আগমন",
                                value = inDraft,
                                onValueChange = { inDraft = it },
                                enabled = true,
                                scriptKey = "TEACHER_ATTENDANCE_11_10:in_time",
                                parentScriptKeys = listOf("TEACHER_ATTENDANCE_11_10"),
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
                                enabled = true,
                                scriptKey = "TEACHER_ATTENDANCE_11_10:out_time",
                                parentScriptKeys = listOf("TEACHER_ATTENDANCE_11_10"),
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
                ) { Text("সংরক্ষণ", fontSize = 13.5.sp) }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            pendingSingleDayAuto = teacher to day
                        }
                    ) { Text("অটো", fontSize = 13.5.sp) }
                    TextButton(onClick = { editingCellPair = null }) { Text("বাতিল", fontSize = 13.5.sp) }
                }
            }
        )
    }

    if (showConfirmBulkAuto) {
        AlertDialog(
            onDismissRequest = { showConfirmBulkAuto = false },
            title = { Text("সব হাজিরা অটো করবেন?", fontSize = 16.5.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "সকল শিক্ষকের ম্যানুয়াল হাজিরা ও সময়ের পরিবর্তন মুছে ক্যালেন্ডার ও ডিফল্ট সময়সূচি অনুযায়ী অটো সেট হবে।",
                    fontSize = 13.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReport(
                            r.copy(
                                teachers = r.teachers.map { it.copy(attendanceOverrides = emptyMap()) }
                            )
                        )
                        showConfirmBulkAuto = false
                    }
                ) { Text("হ্যাঁ, অটো করুন", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmBulkAuto = false }) {
                    Text("বাতিল", fontSize = 13.5.sp)
                }
            }
        )
    }

    val singleAutoPair = pendingSingleDayAuto
    if (singleAutoPair != null) {
        val (autoTeacher, autoDay) = singleAutoPair
        AlertDialog(
            onDismissRequest = { pendingSingleDayAuto = null },
            title = { Text("এই দিনের হাজিরা অটো করবেন?", fontSize = 16.5.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${pad2Bn(autoDay.day)} ${returnMonthNameBn(autoDay.month)} তারিখের (${autoTeacher.splitLinesNameAndMobile().first}) ম্যানুয়াল পরিবর্তন বাদ দিয়ে অটো নিয়মে ফিরিয়ে আনা হবে।",
                    fontSize = 13.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReport(
                            r.copy(
                                teachers = r.teachers.map { t ->
                                    if (t.id == autoTeacher.id) {
                                        t.copy(attendanceOverrides = t.attendanceOverrides - autoDay.dateIso)
                                    } else t
                                }
                            )
                        )
                        pendingSingleDayAuto = null
                        editingCellPair = null
                    }
                ) { Text("অটো করুন", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSingleDayAuto = null }) {
                    Text("বাতিল", fontSize = 13.5.sp)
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
    val isEditMode = LocalReturnEditMode.current
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    val r = resolved.report
    val m = r.meta
    var editingTeacher by remember { mutableStateOf<MonthlyReturnTeacher?>(null) }
    var pendingDeleteTeacher by remember { mutableStateOf<MonthlyReturnTeacher?>(null) }
    var showConfirmAddTeacher by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnSectionCard(
            title = "পদসংখ্যা ও শূন্যপদ",
            subtitle = "অনুমোদিত ${pad2Bn(m.sanctionedTeacherPosts)} · কর্মরত ${pad2Bn(r.teachers.size)} · শূন্যপদ ${pad2Bn(m.vacantHeadTeacher + m.vacantAssistantTeacher)} জন",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF0369A1)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField(
                    label = "অনুমোদিত পদ",
                    value = m.sanctionedTeacherPosts,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(sanctionedTeacherPosts = it))) },
                    allowEmptyZero = false,
                    scriptKey = "TEACHERS_INFO:sanctioned_posts",
                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:banner_stats"),
                    modifier = Modifier.weight(1f)
                )
                ReturnIntField(
                    label = "শূন্যপদ (প্র. শি.)",
                    value = m.vacantHeadTeacher,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(vacantHeadTeacher = it))) },
                    allowEmptyZero = false,
                    scriptKey = "TEACHERS_INFO:vacant_head",
                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:banner_stats"),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField(
                    label = "শূন্যপদ (সহ. শি.)",
                    value = m.vacantAssistantTeacher,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(vacantAssistantTeacher = it))) },
                    allowEmptyZero = false,
                    scriptKey = "TEACHERS_INFO:vacant_asst",
                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:banner_stats"),
                    modifier = Modifier.weight(1f)
                )
                ReturnSummaryStatPill(
                    label = "কর্মরত শিক্ষক (স্বয়ংক্রিয়)",
                    value = "${pad2Bn(r.teachers.size)} জন",
                    tint = Color(0xFF0369A1),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        ReturnSectionCard(
            title = "শিক্ষক তালিকা (${bn(r.teachers.size.toString())} জন)",
            subtitle = "প্রথম পাতার ১৬ কলামের তথ্য ও নৈমিত্তিক ছুটির জের",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF0369A1),
            trailing = {
                Button(
                    onClick = {
                        if (isEditMode) {
                            showConfirmAddTeacher = true
                        } else {
                            onLockedAttempt?.invoke()
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন শিক্ষক", fontSize = 12.5.sp)
                }
            }
        ) {
            if (r.teachers.isEmpty()) {
                Text(
                    "এখনো কোনো শিক্ষক যুক্ত নেই। '+ নতুন শিক্ষক' চাপুন বা উপরের 'অ্যাপ থেকে আনুন' ব্যবহার করুন।",
                    fontSize = 13.sp,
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
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${pad2Bn(idx + 1)}. ${tName.ifBlank { "নামহীন শিক্ষক" }} (${t.designation})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = SlateText
                                    )
                                    Text(
                                        buildString {
                                            if (tMob.isNotBlank()) append("মোবাইল: ${bn(tMob)} · ")
                                            append("CL চলতি: ${pad2Bn(summary?.casualLeaveCurrentMonth ?: 0)} · এ পর্যন্ত: ${pad2Bn(summary?.casualLeaveYtd ?: 0)}")
                                        },
                                        fontSize = 12.sp,
                                        color = TealDark
                                    )
                                }
                                Row {
                                    if (idx > 0) {
                                        IconButton(
                                            onClick = {
                                                if (isEditMode) {
                                                    val mut = r.teachers.toMutableList()
                                                    val item = mut.removeAt(idx)
                                                    mut.add(idx - 1, item)
                                                    onUpdateReport(r.copy(teachers = mut))
                                                } else {
                                                    onLockedAttempt?.invoke()
                                                }
                                            },
                                            modifier = Modifier.size(38.dp)
                                        ) { Icon(Icons.Rounded.ArrowUpward, "উপরে তুলুন", modifier = Modifier.size(18.dp)) }
                                    }
                                    if (idx < r.teachers.lastIndex) {
                                        IconButton(
                                            onClick = {
                                                if (isEditMode) {
                                                    val mut = r.teachers.toMutableList()
                                                    val item = mut.removeAt(idx)
                                                    mut.add(idx + 1, item)
                                                    onUpdateReport(r.copy(teachers = mut))
                                                } else {
                                                    onLockedAttempt?.invoke()
                                                }
                                            },
                                            modifier = Modifier.size(38.dp)
                                        ) { Icon(Icons.Rounded.ArrowDownward, "নিচে নামান", modifier = Modifier.size(18.dp)) }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isEditMode) editingTeacher = t else onLockedAttempt?.invoke()
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) { Icon(Icons.Rounded.Edit, "সম্পাদনা", tint = TealPrimary, modifier = Modifier.size(19.dp)) }
                                    IconButton(
                                        onClick = {
                                            if (isEditMode) pendingDeleteTeacher = t else onLockedAttempt?.invoke()
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) { Icon(Icons.Rounded.DeleteOutline, "মুছুন", tint = RoseDanger, modifier = Modifier.size(19.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmAddTeacher) {
        AlertDialog(
            onDismissRequest = { showConfirmAddTeacher = false },
            title = { Text("নতুন শিক্ষক যোগ করবেন?", fontSize = 16.5.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "মাসিক রিটার্নের শিক্ষক তালিকায় নতুন শিক্ষক যুক্ত করতে এগিয়ে যাবেন?",
                    fontSize = 13.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmAddTeacher = false
                        editingTeacher = MonthlyReturnTeacher(
                            id = UUID.randomUUID().toString(),
                            designation = if (r.teachers.isEmpty()) "প্র. শি." else "সহ. শি."
                        )
                    }
                ) { Text("হ্যাঁ, যোগ করুন", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmAddTeacher = false }) {
                    Text("বাতিল", fontSize = 13.5.sp)
                }
            }
        )
    }

    pendingDeleteTeacher?.let { delTeacher ->
        val teacherLabel = delTeacher.splitLinesNameAndMobile().first.ifBlank { "শিক্ষক" }
        BiometricDeleteConfirmDialog(
            title = "শিক্ষকের তথ্য মুছবেন?",
            description = "“$teacherLabel” এর মাসিক রিটার্নের তথ্য, বেতন ও ছুটির হিসাব তালিকা থেকে মুছে ফেলা হবে।",
            warningDescription = "শিক্ষক “$teacherLabel” এর তথ্য স্থায়ীভাবে মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmButtonTestTag = "monthly_return_confirm_delete_teacher_btn",
            onDismiss = { pendingDeleteTeacher = null },
            onConfirmedDelete = {
                onUpdateReport(r.copy(teachers = r.teachers.filterNot { it.id == delTeacher.id }))
            }
        )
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
            title = { Text("শিক্ষকের তথ্য", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().height(430.dp)) {
                    val reusableTrainings = remember {
                        listOf("ICT", "গণিত", "বাংলা", "বিজ্ঞান", "ইংরেজি", "বাওবি", "TMTE", "সংগীত")
                    }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ReturnTextField(
                                label = "নাম ও মোবাইল (২য় লাইনে মোবাইল)",
                                value = nameMob,
                                onValueChange = { nameMob = it },
                                singleLine = false,
                                enabled = true,
                                scriptKey = "TEACHERS_INFO:t_${draft.id}:name_mobile",
                                parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_name_mobile"),
                                placeholder = "শাহনাজ পারভীন\n০১৭১৮২৯০৮৭৮"
                            )
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField(
                                    label = "পদবী",
                                    value = desig,
                                    onValueChange = { desig = it },
                                    enabled = true,
                                    scriptKey = "TEACHERS_INFO:t_${draft.id}:designation",
                                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_designation"),
                                    placeholder = "প্র. শি. / সহ. শি.",
                                    suggestions = listOf("প্র. শি.", "সহ. শি.", "চ. দা. প্র. শি."),
                                    modifier = Modifier.weight(1f)
                                )
                                ReturnTextField(
                                    label = "মূল বেতন",
                                    value = pay,
                                    onValueChange = { pay = it },
                                    enabled = true,
                                    scriptKey = "TEACHERS_INFO:t_${draft.id}:pay",
                                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_pay"),
                                    placeholder = "২৪,৮৭০/-",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            ReturnTextField(
                                label = "ব্যাংক হিসাব নম্বর",
                                value = bank,
                                onValueChange = { bank = it },
                                enabled = true,
                                scriptKey = "TEACHERS_INFO:t_${draft.id}:bank",
                                parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_bank")
                            )
                        }
                        item {
                            ReturnTextField(
                                label = "সর্বোচ্চ শিক্ষাগত যোগ্যতা ও প্রশিক্ষণ",
                                value = qual,
                                onValueChange = { qual = it },
                                singleLine = false,
                                enabled = true,
                                scriptKey = "TEACHERS_INFO:t_${draft.id}:qual",
                                parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_qualification")
                            )
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField(
                                    label = "জন্মতারিখ",
                                    value = dob,
                                    onValueChange = { dob = it },
                                    enabled = true,
                                    isDateField = true,
                                    scriptKey = "TEACHERS_INFO:t_${draft.id}:dob",
                                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_dob"),
                                    placeholder = "২৫/০৭/১৯৮১ খ্রি.",
                                    modifier = Modifier.weight(1f)
                                )
                                ReturnIntField(
                                    label = "পূর্বের CL জের",
                                    value = priorCl,
                                    onValueChange = { priorCl = it },
                                    allowEmptyZero = false,
                                    enabled = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField(
                                    label = "চাকুরীতে প্রথম যোগদান",
                                    value = firstJoin,
                                    onValueChange = { firstJoin = it },
                                    enabled = true,
                                    isDateField = true,
                                    scriptKey = "TEACHERS_INFO:t_${draft.id}:first_join",
                                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_joining"),
                                    modifier = Modifier.weight(1f)
                                )
                                ReturnTextField(
                                    label = "সরকারী চাকুরীতে যোগদান",
                                    value = govtJoin,
                                    onValueChange = { govtJoin = it },
                                    enabled = true,
                                    isDateField = true,
                                    scriptKey = "TEACHERS_INFO:t_${draft.id}:govt_join",
                                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_joining"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField(
                                    label = "এ বিদ্যালয়ে যোগদান",
                                    value = schoolJoin,
                                    onValueChange = { schoolJoin = it },
                                    enabled = true,
                                    isDateField = true,
                                    scriptKey = "TEACHERS_INFO:t_${draft.id}:school_join",
                                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_joining"),
                                    modifier = Modifier.weight(1f)
                                )
                                ReturnTextField(
                                    label = "বর্তমান পদে যোগদান",
                                    value = postJoin,
                                    onValueChange = { postJoin = it },
                                    enabled = true,
                                    isDateField = true,
                                    scriptKey = "TEACHERS_INFO:t_${draft.id}:post_join",
                                    parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_joining"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            ReturnTextField(
                                label = "বিষয়ভিত্তিক প্রশিক্ষণ (ICT সহ)",
                                value = train,
                                onValueChange = { train = it },
                                singleLine = false,
                                enabled = true,
                                scriptKey = "TEACHERS_INFO:t_${draft.id}:training",
                                parentScriptKeys = listOf("TEACHERS_INFO", "TEACHERS_INFO:col_training"),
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
                ) { Text("সংরক্ষণ", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { editingTeacher = null }) { Text("বাতিল", fontSize = 13.5.sp) }
            }
        )
    }
}

// 5A. শিক্ষার্থীর সংখ্যা
@Composable
fun StudentsCountGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val g = resolved.studentGrandTotal
    val hinduTotal = r.studentRows.sumOf { it.hinduBoys + it.hinduGirls }
    val specialTotal = r.studentRows.sumOf { it.specialBoys + it.specialGirls }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnSummaryStatPill(
                    label = "মোট শিক্ষার্থী",
                    value = "${bn(g.total.toString())} জন",
                    tint = TealDark,
                    modifier = Modifier.weight(1f)
                )
                ReturnSummaryStatPill(
                    label = "ছাত্র ও ছাত্রী",
                    value = "${bn(g.boys.toString())} + ${bn(g.girls.toString())} জন",
                    tint = TealPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnSummaryStatPill(
                    label = "হিন্দু শিক্ষার্থী",
                    value = "${bn(hinduTotal.toString())} জন",
                    tint = Color(0xFF0369A1),
                    modifier = Modifier.weight(1f)
                )
                ReturnSummaryStatPill(
                    label = "বিশেষ চাহিদাসম্পন্ন",
                    value = "${bn(specialTotal.toString())} জন",
                    tint = AmberNotice,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        resolved.studentStats.forEachIndexed { idx, st ->
            val row = st.row
            fun updateRow(transform: (MonthlyReturnClassStudentRow) -> MonthlyReturnClassStudentRow) {
                val next = r.studentRows.mapIndexed { i, cur -> if (i == idx) transform(cur) else cur }
                onUpdateReport(r.copy(studentRows = next))
            }

            ReturnSectionCard(
                title = "${row.classLabel} শ্রেণি — মোট ${bn(st.totalStudents.toString())} জন",
                subtitle = "ছাত্র ${bn(row.boys.toString())} · ছাত্রী ${bn(row.girls.toString())} · হিন্দু ${bn((row.hinduBoys + row.hinduGirls).toString())} · বিশেষ ${bn((row.specialBoys + row.specialGirls).toString())}",
                collapsible = true,
                defaultExpanded = false,
                accentTint = TealDark
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField(
                        "ছাত্র", row.boys, { v -> updateRow { it.copy(boys = v) } }, Modifier.weight(1f),
                        scriptKey = "STUDENTS_COUNT:row_${row.classId}",
                        parentScriptKeys = listOf("STUDENTS_COUNT", "STUDENTS_COUNT:col_boys_girls")
                    )
                    ReturnIntField(
                        "ছাত্রী", row.girls, { v -> updateRow { it.copy(girls = v) } }, Modifier.weight(1f),
                        scriptKey = "STUDENTS_COUNT:row_${row.classId}",
                        parentScriptKeys = listOf("STUDENTS_COUNT", "STUDENTS_COUNT:col_boys_girls")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField(
                        "হিন্দু (ছাত্র)", row.hinduBoys, { v -> updateRow { it.copy(hinduBoys = v) } }, Modifier.weight(1f),
                        scriptKey = "STUDENTS_COUNT:col_hindu",
                        parentScriptKeys = listOf("STUDENTS_COUNT", "STUDENTS_COUNT:row_${row.classId}")
                    )
                    ReturnIntField(
                        "হিন্দু (ছাত্রী)", row.hinduGirls, { v -> updateRow { it.copy(hinduGirls = v) } }, Modifier.weight(1f),
                        scriptKey = "STUDENTS_COUNT:col_hindu",
                        parentScriptKeys = listOf("STUDENTS_COUNT", "STUDENTS_COUNT:row_${row.classId}")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField(
                        "বিশেষ চাহিদা (ছাত্র)", row.specialBoys, { v -> updateRow { it.copy(specialBoys = v) } }, Modifier.weight(1f),
                        scriptKey = "STUDENTS_COUNT:col_special",
                        parentScriptKeys = listOf("STUDENTS_COUNT", "STUDENTS_COUNT:row_${row.classId}")
                    )
                    ReturnIntField(
                        "বিশেষ চাহিদা (ছাত্রী)", row.specialGirls, { v -> updateRow { it.copy(specialGirls = v) } }, Modifier.weight(1f),
                        scriptKey = "STUDENTS_COUNT:col_special",
                        parentScriptKeys = listOf("STUDENTS_COUNT", "STUDENTS_COUNT:row_${row.classId}")
                    )
                }
            }
        }
    }
}

// 5B. শিক্ষার্থীর উপস্থিতি
@Composable
fun StudentsAttendanceGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val isEditMode = LocalReturnEditMode.current
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    val r = resolved.report
    val g = resolved.studentGrandTotal
    val teachingDaysDefault = resolved.workingDayStats.effectiveTeachingDays

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnSummaryStatPill(
                label = "গড় উপস্থিতি (মোট)",
                value = "${bn(g.avgTotal.toString())} জন (${bn(g.avgBoys.toString())}+${bn(g.avgGirls.toString())})",
                tint = EmeraldGrade,
                modifier = Modifier.weight(1.1f)
            )
            ReturnSummaryStatPill(
                label = "গড় হার · পাঠদিবস ${pad2Bn(teachingDaysDefault)}",
                value = g.rateTotalPct?.let { "${bn(it.toString())}%" } ?: "—",
                tint = TealPrimary,
                modifier = Modifier.weight(0.9f)
            )
        }

        resolved.studentStats.forEachIndexed { idx, st ->
            val row = st.row
            fun updateRow(transform: (MonthlyReturnClassStudentRow) -> MonthlyReturnClassStudentRow) {
                val next = r.studentRows.mapIndexed { i, cur -> if (i == idx) transform(cur) else cur }
                onUpdateReport(r.copy(studentRows = next))
            }

            ReturnSectionCard(
                title = "${row.classLabel} শ্রেণি — গড় ${bn(st.avgTotal.toString())} জন",
                subtitle = "ভর্তি ${bn(st.totalStudents.toString())} · হার ${st.rateTotalPct?.let { "${bn(it.toString())}%" } ?: "—"} · ${if (row.useManualAverage) "সরাসরি গড়" else "মাসিক মোট"}",
                collapsible = true,
                defaultExpanded = false,
                accentTint = EmeraldGrade
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (row.useManualAverage) "সরাসরি গড় এন্ট্রি" else "মাসিক হাজিরা (পাঠদিবস ${pad2Bn(st.teachingDaysUsed)})",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark
                    )
                    FilterChip(
                        selected = row.useManualAverage,
                        onClick = {
                            if (isEditMode) {
                                updateRow { it.copy(useManualAverage = !it.useManualAverage) }
                            } else {
                                onLockedAttempt?.invoke()
                            }
                        },
                        label = {
                            Text(
                                if (row.useManualAverage) "মাসিক মোট দিন" else "সরাসরি গড় দিন",
                                fontSize = 11.5.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealContainer,
                            selectedLabelColor = TealDark
                        )
                    )
                }

                if (row.useManualAverage) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReturnIntField(
                            "গড় ছাত্র", row.manualAvgBoys, { v -> updateRow { it.copy(manualAvgBoys = v) } }, Modifier.weight(1f),
                            scriptKey = "STUDENTS_ATTENDANCE:row_${row.classId}",
                            parentScriptKeys = listOf("STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:col_avg", "STUDENTS_ATTENDANCE:col_rate")
                        )
                        ReturnIntField(
                            "গড় ছাত্রী", row.manualAvgGirls, { v -> updateRow { it.copy(manualAvgGirls = v) } }, Modifier.weight(1f),
                            scriptKey = "STUDENTS_ATTENDANCE:row_${row.classId}",
                            parentScriptKeys = listOf("STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:col_avg", "STUDENTS_ATTENDANCE:col_rate")
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReturnIntField(
                            "মাসিক হাজিরা (ছাত্র)", row.monthlyPresentBoysSum, { v -> updateRow { it.copy(monthlyPresentBoysSum = v) } }, Modifier.weight(1f),
                            scriptKey = "STUDENTS_ATTENDANCE:row_${row.classId}",
                            parentScriptKeys = listOf("STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:col_avg", "STUDENTS_ATTENDANCE:col_rate")
                        )
                        ReturnIntField(
                            "মাসিক হাজিরা (ছাত্রী)", row.monthlyPresentGirlsSum, { v -> updateRow { it.copy(monthlyPresentGirlsSum = v) } }, Modifier.weight(1f),
                            scriptKey = "STUDENTS_ATTENDANCE:row_${row.classId}",
                            parentScriptKeys = listOf("STUDENTS_ATTENDANCE", "STUDENTS_ATTENDANCE:col_avg", "STUDENTS_ATTENDANCE:col_rate")
                        )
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
                        "অটো হার (ছাত্র/ছাত্রী/মোট)",
                        "${st.rateBoysPct?.let { "${bn(it.toString())}%" } ?: "—"} / ${st.rateGirlsPct?.let { "${bn(it.toString())}%" } ?: "—"} · ${st.rateTotalPct?.let { "${bn(it.toString())}%" } ?: "—"}",
                        TealPrimary,
                        Modifier.weight(1f)
                    )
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

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekdayHeaders.forEachIndexed { idx, label ->
                val isWeekend = idx == 5 || idx == 6
                Text(
                    text = label,
                    fontSize = 11.5.sp,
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
                                .height(42.dp)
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
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 42.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 3.dp, horizontal = 2.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = pad2Bn(d.day),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = txtColor,
                                        lineHeight = 14.sp
                                    )
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            fontSize = 9.sp,
                                            color = txtColor,
                                            maxLines = 1,
                                            lineHeight = 10.sp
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

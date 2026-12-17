package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.Settings
import com.kgps.result.Sub
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal enum class SheetPresetGroup(val labelBn: String) {
    SINGLE_SUBJECT("একক বিষয়"),
    ALL_SUBJECTS("সব বিষয় একসাথে"),
    TERM_AND_ANNUAL("৩ প্রান্তিক ও বার্ষিক"),
    OTHER("অন্যান্য এন্ট্রি")
}

internal data class SheetPresetSpec(
    val id: String,
    val labelBn: String,
    val shortLabelBn: String,
    val group: SheetPresetGroup,
    val isMarkMode: Boolean,
    val isSingleSubject: Boolean = false,
    val isAllSubjects: Boolean = false,
    val isReadOnly: Boolean = false,
    val usesTerm: Boolean = true
)

internal val ALL_SHEET_PRESETS: List<SheetPresetSpec> = listOf(
    // ১. একক বিষয় (নির্বাচিত প্রান্তিক)
    SheetPresetSpec("sub_cont_only", "শুধু ধারাবাহিক", "শুধু ধা", SheetPresetGroup.SINGLE_SUBJECT, isMarkMode = true, isSingleSubject = true),
    SheetPresetSpec("sub_cont_detail", "শুধু ধারাবাহিক (বিস্তারিত)", "ধা (বি.)", SheetPresetGroup.SINGLE_SUBJECT, isMarkMode = true, isSingleSubject = true),
    SheetPresetSpec("sub_wr_only", "শুধু সামষ্টিক (লিখিত)", "শুধু সা", SheetPresetGroup.SINGLE_SUBJECT, isMarkMode = true, isSingleSubject = true),
    SheetPresetSpec("sub_both", "ধারাবাহিক + সামষ্টিক", "ধা+সা", SheetPresetGroup.SINGLE_SUBJECT, isMarkMode = true, isSingleSubject = true),
    SheetPresetSpec("term_summary", "উভয় + মোট ও গ্রেড", "ধা+সা+মোট", SheetPresetGroup.SINGLE_SUBJECT, isMarkMode = true, isSingleSubject = true),
    SheetPresetSpec("subject", "পূর্ণাঙ্গ বিস্তারিত", "বিস্তারিত", SheetPresetGroup.SINGLE_SUBJECT, isMarkMode = true, isSingleSubject = true),

    // ২. সব বিষয় একসাথে (নির্বাচিত প্রান্তিক)
    SheetPresetSpec("all_cont", "সব বিষয় — শুধু ধারাবাহিক", "শুধু ধা", SheetPresetGroup.ALL_SUBJECTS, isMarkMode = true, isAllSubjects = true),
    SheetPresetSpec("all", "সব বিষয় — শুধু সামষ্টিক", "শুধু সা", SheetPresetGroup.ALL_SUBJECTS, isMarkMode = true, isAllSubjects = true),
    SheetPresetSpec("all_both", "সব বিষয় — ধা + সা", "ধা+সা", SheetPresetGroup.ALL_SUBJECTS, isMarkMode = true, isAllSubjects = true),
    SheetPresetSpec("all_total", "সব বিষয় — শুধু মোট", "শুধু মোট", SheetPresetGroup.ALL_SUBJECTS, isMarkMode = true, isAllSubjects = true, isReadOnly = true),
    SheetPresetSpec("all_full_tab", "সব বিষয় — ধা+সা+মোট", "পূর্ণ ট্যাবু.", SheetPresetGroup.ALL_SUBJECTS, isMarkMode = true, isAllSubjects = true),

    // ৩. ৩ প্রান্তিক ও বার্ষিক
    SheetPresetSpec("three_term_total", "৩ প্রান্তিক — শুধু মোট", "৩ প্রা. মোট", SheetPresetGroup.TERM_AND_ANNUAL, isMarkMode = true, isSingleSubject = true, isReadOnly = true, usesTerm = false),
    SheetPresetSpec("three_term", "৩ প্রান্তিক — উভয় + মোট", "৩ প্রা. পূর্ণ", SheetPresetGroup.TERM_AND_ANNUAL, isMarkMode = true, isSingleSubject = true, usesTerm = false),
    SheetPresetSpec("final_view", "চূড়ান্ত ফলাফল (ভিউ)", "চূড়ান্ত", SheetPresetGroup.TERM_AND_ANNUAL, isMarkMode = true, isReadOnly = true, usesTerm = false),

    // ৪. অন্যান্য এন্ট্রি
    SheetPresetSpec("attendance", "উপস্থিতি এন্ট্রি", "উপস্থিতি", SheetPresetGroup.OTHER, isMarkMode = false, usesTerm = true),
    SheetPresetSpec("three_term_attendance", "৩ প্রান্তিক উপস্থিতি (গড় ও হার)", "৩ প্রা. উপ.", SheetPresetGroup.OTHER, isMarkMode = false, usesTerm = false),
    SheetPresetSpec("class_attendance_summary", "শ্রেণিভেদে উপস্থিতি (গড় ও হার)", "শ্রেণি উপ.", SheetPresetGroup.OTHER, isMarkMode = false, isReadOnly = true, usesTerm = false),
    SheetPresetSpec("traits", "গুণাবলি এন্ট্রি", "গুণাবলি", SheetPresetGroup.OTHER, isMarkMode = false, usesTerm = true),
    SheetPresetSpec("remarks", "মন্তব্য অটো-ফিল", "মন্তব্য", SheetPresetGroup.OTHER, isMarkMode = false, usesTerm = true),
    SheetPresetSpec("info", "তথ্য ও কাস্টম", "তথ্য", SheetPresetGroup.OTHER, isMarkMode = false, usesTerm = false)
)

internal fun sheetPresetById(id: String): SheetPresetSpec =
    ALL_SHEET_PRESETS.firstOrNull { it.id == id } ?: ALL_SHEET_PRESETS.first { it.id == "subject" }

internal fun isSingleSubjectSheetMode(mode: String): Boolean = sheetPresetById(mode).isSingleSubject

internal fun isAllSubjectsSheetMode(mode: String): Boolean = sheetPresetById(mode).isAllSubjects

internal fun isAnyMarkSheetMode(mode: String): Boolean = sheetPresetById(mode).isMarkMode

internal fun isEditableMarkSheetMode(mode: String): Boolean {
    val p = sheetPresetById(mode)
    return p.isMarkMode && !p.isReadOnly
}

internal fun isReadOnlySheetMode(mode: String): Boolean = sheetPresetById(mode).isReadOnly

internal fun isAttendanceSheetMode(mode: String): Boolean =
    mode == "attendance" || mode == "three_term_attendance" || mode == "class_attendance_summary"

internal fun switchModeToAllSubjects(currentMode: String): String = when (currentMode) {
    "sub_cont_only", "sub_cont_detail" -> "all_cont"
    "sub_wr_only" -> "all"
    "sub_both" -> "all_both"
    "three_term_total" -> "all_total"
    "term_summary", "subject", "three_term" -> "all_full_tab"
    else -> if (isAllSubjectsSheetMode(currentMode)) currentMode else "all_full_tab"
}

internal fun switchModeToSingleSubject(currentMode: String): String = when (currentMode) {
    "all_cont" -> "sub_cont_only"
    "all" -> "sub_wr_only"
    "all_both" -> "sub_both"
    "all_total", "all_full_tab" -> "term_summary"
    else -> if (isSingleSubjectSheetMode(currentMode)) currentMode else "term_summary"
}

internal fun shortSubjectLabelBn(sub: Sub): String = when (sub.key) {
    "SOC" -> "সামাজিক/বি."
    "BGW" -> "বাওবি"
    "PE" -> "শা. শিক্ষা"
    "REL" -> "ধর্ম"
    else -> sub.bn
}

private fun shortTermLabelBn(term: Int): String = when (term) {
    1 -> "১ম প্রা."
    2 -> "২য় প্রা."
    else -> "৩য় প্রা."
}

internal fun formatSheetClassPillLabel(cls: Int, settings: Settings): String {
    if (cls <= 0) return classShortBn(cls, settings)
    val shortLabel = classShortBn(cls, settings).trim()
    return when {
        shortLabel.isBlank() -> "শ্রেণি"
        shortLabel.endsWith("শ্রেণি") || shortLabel.endsWith("শ্রেণী") -> shortLabel
        else -> "$shortLabel শ্রেণি"
    }
}

@Composable
internal fun BulkSheetSingleRowBottomBar(
    mode: String,
    term: Int,
    activeCls: Int,
    allowedClasses: List<Int>,
    studentCountByClass: Map<Int, Int>,
    activeSub: Sub?,
    visibleSubs: List<Sub>,
    subKey: String,
    availablePresets: List<SheetPresetSpec>,
    permissions: TeacherPermissions,
    settings: Settings,
    formatDigits: (String) -> String,
    termMenuOpen: Boolean,
    classMenuOpen: Boolean,
    subjectMenuOpen: Boolean,
    presetMenuOpen: Boolean,
    onTermMenuChange: (Boolean) -> Unit,
    onClassMenuChange: (Boolean) -> Unit,
    onSubjectMenuChange: (Boolean) -> Unit,
    onPresetMenuChange: (Boolean) -> Unit,
    onSelectTerm: (Int) -> Unit,
    onSelectClass: (Int) -> Unit,
    onSelectSubKey: (String) -> Unit,
    onSelectMode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePreset = sheetPresetById(mode)
    val showSubjectPill = (activePreset.isSingleSubject || activePreset.isAllSubjects) && activeSub != null
    val canAllSubjects = availablePresets.any { it.isAllSubjects }
    val canThreeTerm = availablePresets.any { it.id == "three_term" }
    val canThreeTermTotal = availablePresets.any { it.id == "three_term_total" }
    val canFinalView = availablePresets.any { it.id == "final_view" }
    val canThreeTermAtt = availablePresets.any { it.id == "three_term_attendance" }
    val canClassAtt = availablePresets.any { it.id == "class_attendance_summary" }
    val isAttMode = isAttendanceSheetMode(mode)

    val termPillText = when (mode) {
        "three_term", "three_term_total", "three_term_attendance", "class_attendance_summary" -> "৩ প্রা."
        "final_view" -> "বার্ষিক"
        "info" -> "তথ্য"
        else -> shortTermLabelBn(term)
    }
    val classPillText = if (mode == "class_attendance_summary") {
        "সব শ্রেণি"
    } else {
        formatSheetClassPillLabel(activeCls, settings)
    }
    val subjectPillText = when {
        activePreset.isAllSubjects -> "সব বিষয়"
        activeSub != null -> shortSubjectLabelBn(activeSub)
        else -> "বিষয়"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, TealContainer),
        shape = RoundedCornerShape(15.dp),
        shadowElevation = 8.dp,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sheet_bottom_selector_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // ১. শ্রেণি (বামে)
            Box(modifier = Modifier.weight(if (showSubjectPill) 0.95f else 1.05f)) {
                Surface(
                    onClick = { onClassMenuChange(true) },
                    shape = RoundedCornerShape(10.dp),
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("sheet_class_dropdown")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 5.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = classPillText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = "শ্রেণি বাছাই",
                            modifier = Modifier.size(14.dp),
                            tint = TealDark
                        )
                    }
                }
                DropdownMenu(expanded = classMenuOpen, onDismissRequest = { onClassMenuChange(false) }) {
                    if (isAttMode && canClassAtt) {
                        val allClsSelected = mode == "class_attendance_summary"
                        val totalStudents = allowedClasses.sumOf { studentCountByClass[it] ?: 0 }
                        DropdownMenuItem(
                            modifier = Modifier.background(if (allClsSelected) IndigoSoft else Color.Transparent),
                            text = {
                                Text(
                                    "সব শ্রেণি — একসাথে (${formatDigits(totalStudents.toString())} জন)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoOffice
                                )
                            },
                            trailingIcon = if (allClsSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = { onSelectMode("class_attendance_summary"); onClassMenuChange(false) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = SlateOutline)
                    }
                    allowedClasses.forEach { c ->
                        val count = studentCountByClass[c] ?: 0
                        val isSelected = mode != "class_attendance_summary" && c == activeCls
                        DropdownMenuItem(
                            modifier = Modifier.background(if (isSelected) TealContainer else Color.Transparent),
                            text = {
                                Text(
                                    "${classNameBn(c, settings)} (${formatDigits(count.toString())} জন)",
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) TealDark else SlateText
                                )
                            },
                            trailingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onSelectClass(c)
                                if (mode == "class_attendance_summary") {
                                    when {
                                        canThreeTermAtt -> onSelectMode("three_term_attendance")
                                        availablePresets.any { it.id == "attendance" } -> onSelectMode("attendance")
                                    }
                                }
                                onClassMenuChange(false)
                            }
                        )
                    }
                }
            }

            // ২. প্রান্তিক
            Box(modifier = Modifier.weight(if (showSubjectPill) 0.78f else 0.95f)) {
                Surface(
                    onClick = { onTermMenuChange(true) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("sheet_term_dropdown")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = termPillText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = "প্রান্তিক বাছাই",
                            modifier = Modifier.size(14.dp),
                            tint = SlateMuted
                        )
                    }
                }
                DropdownMenu(expanded = termMenuOpen, onDismissRequest = { onTermMenuChange(false) }) {
                    (1..3).forEach { t ->
                        val isSelected = activePreset.usesTerm && t == term
                        DropdownMenuItem(
                            modifier = Modifier.background(if (isSelected) TealContainer else Color.Transparent),
                            text = {
                                Text(
                                    termNameBn(t),
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) TealDark else SlateText
                                )
                            },
                            trailingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                onSelectTerm(t)
                                if (!activePreset.usesTerm) {
                                    val fallback = when (mode) {
                                        "three_term", "three_term_total" -> "term_summary"
                                        "three_term_attendance", "class_attendance_summary" ->
                                            if (availablePresets.any { it.id == "attendance" }) "attendance"
                                            else availablePresets.firstOrNull { it.usesTerm }?.id ?: "subject"
                                        "final_view" -> "all_total"
                                        else -> availablePresets.firstOrNull { it.usesTerm }?.id ?: "subject"
                                    }
                                    onSelectMode(fallback)
                                }
                                onTermMenuChange(false)
                            }
                        )
                    }
                    if (isAttMode) {
                        if (canThreeTermAtt || canClassAtt) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = SlateOutline)
                        }
                        if (canThreeTermAtt) {
                            val sel = mode == "three_term_attendance"
                            DropdownMenuItem(
                                modifier = Modifier.background(if (sel) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "৩ প্রান্তিক উপস্থিতি (গড় ও হার)",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) TealDark else SlateText
                                    )
                                },
                                trailingIcon = if (sel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = { onSelectMode("three_term_attendance"); onTermMenuChange(false) }
                            )
                        }
                        if (canClassAtt) {
                            val sel = mode == "class_attendance_summary"
                            DropdownMenuItem(
                                modifier = Modifier.background(if (sel) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "শ্রেণিভেদে উপস্থিতি (গড় ও হার)",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) TealDark else SlateText
                                    )
                                },
                                trailingIcon = if (sel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = { onSelectMode("class_attendance_summary"); onTermMenuChange(false) }
                            )
                        }
                    } else {
                        if (canThreeTermTotal || canThreeTerm || canFinalView) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = SlateOutline)
                        }
                        if (canThreeTermTotal) {
                            val sel = mode == "three_term_total"
                            DropdownMenuItem(
                                modifier = Modifier.background(if (sel) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "৩ প্রান্তিক — শুধু মোট",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) TealDark else SlateText
                                    )
                                },
                                trailingIcon = if (sel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = { onSelectMode("three_term_total"); onTermMenuChange(false) }
                            )
                        }
                        if (canThreeTerm) {
                            val sel = mode == "three_term"
                            DropdownMenuItem(
                                modifier = Modifier.background(if (sel) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "৩ প্রান্তিক — উভয় + মোট",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) TealDark else SlateText
                                    )
                                },
                                trailingIcon = if (sel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = { onSelectMode("three_term"); onTermMenuChange(false) }
                            )
                        }
                        if (canFinalView) {
                            val sel = mode == "final_view"
                            DropdownMenuItem(
                                modifier = Modifier.background(if (sel) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "চূড়ান্ত ফলাফল (ভিউ)",
                                        fontSize = 12.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) TealDark else SlateText
                                    )
                                },
                                trailingIcon = if (sel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = { onSelectMode("final_view"); onTermMenuChange(false) }
                            )
                        }
                    }
                }
            }

            // ৩. বিষয় (সব বিষয়সহ)
            if (showSubjectPill) {
                Box(modifier = Modifier.weight(0.90f)) {
                    Surface(
                        onClick = { onSubjectMenuChange(true) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (activePreset.isAllSubjects) IndigoSoft else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (activePreset.isAllSubjects) IndigoOffice.copy(alpha = 0.35f) else SlateOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                            .testTag("sheet_subject_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = subjectPillText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activePreset.isAllSubjects) IndigoOffice else SlateText,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Rounded.ArrowDropDown,
                                contentDescription = "বিষয় বাছাই",
                                modifier = Modifier.size(14.dp),
                                tint = if (activePreset.isAllSubjects) IndigoOffice else SlateMuted
                            )
                        }
                    }
                    DropdownMenu(expanded = subjectMenuOpen, onDismissRequest = { onSubjectMenuChange(false) }) {
                        if (canAllSubjects) {
                            val allSelected = activePreset.isAllSubjects
                            DropdownMenuItem(
                                modifier = Modifier.background(if (allSelected) IndigoSoft else Color.Transparent),
                                text = {
                                    Text(
                                        "সব বিষয় (একসাথে)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoOffice
                                    )
                                },
                                trailingIcon = if (allSelected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    onSelectMode(switchModeToAllSubjects(mode))
                                    onSubjectMenuChange(false)
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = SlateOutline)
                        }
                        visibleSubs.forEach { s ->
                            val editableSub = permissions.canEditSubject(s.key)
                            val isSelected = activePreset.isSingleSubject && subKey == s.key
                            DropdownMenuItem(
                                modifier = Modifier.background(if (isSelected) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "${s.bn} (${formatDigits(s.max.toString())})" + if (!editableSub) " · দেখা" else "",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) TealDark else if (editableSub) SlateText else SlateMuted
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    onSelectSubKey(s.key)
                                    if (activePreset.isAllSubjects) {
                                        onSelectMode(switchModeToSingleSubject(mode))
                                    }
                                    onSubjectMenuChange(false)
                                }
                            )
                        }
                    }
                }
            }

            // ৪. সব প্রিসেট (এক মেনুতে গ্রুপ করে সাজানো)
            Box(modifier = Modifier.weight(if (showSubjectPill) 1.07f else 1.20f)) {
                Surface(
                    onClick = { onPresetMenuChange(true) },
                    shape = RoundedCornerShape(10.dp),
                    color = TealPrimary,
                    border = BorderStroke(1.dp, TealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("sheet_mode_dropdown")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ViewColumn,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            text = activePreset.shortLabelBn,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = "প্রিসেট বাছাই",
                            modifier = Modifier.size(14.dp),
                            tint = Color.White
                        )
                    }
                }
                DropdownMenu(
                    expanded = presetMenuOpen,
                    onDismissRequest = { onPresetMenuChange(false) },
                    modifier = Modifier.heightIn(max = 420.dp)
                ) {
                    val grouped = SheetPresetGroup.entries.mapNotNull { group ->
                        val items = availablePresets.filter { it.group == group }
                        if (items.isEmpty()) null else group to items
                    }
                    grouped.forEachIndexed { gIdx, (group, items) ->
                        if (gIdx > 0) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = SlateOutline)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SlateSurfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = group.labelBn,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                        }
                        items.forEach { preset ->
                            val isSelected = mode == preset.id
                            DropdownMenuItem(
                                modifier = Modifier
                                    .background(if (isSelected) TealContainer else Color.Transparent)
                                    .testTag("sheet_preset_item_${preset.id}"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                text = {
                                    Text(
                                        text = preset.labelBn,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) TealDark else SlateText
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    onSelectMode(preset.id)
                                    onPresetMenuChange(false)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

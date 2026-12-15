package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fmt
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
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

@Composable
fun TotalMarksTieDetailsDialog(
    tieGroups: List<ClassTotalTieGroup>,
    termLabel: String,
    settings: Settings,
    canPreviewReport: Boolean,
    onOpenStudent: (Student) -> Unit,
    onPreviewStudent: (Student) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = AmberBg, shape = RoundedCornerShape(9.dp)) {
                        Icon(
                            Icons.Rounded.CompareArrows,
                            contentDescription = null,
                            tint = AmberNotice,
                            modifier = Modifier.padding(6.dp).size(18.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "মোট নম্বরে সমতা (Tie) বিস্তারিত",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = SlateText
                        )
                        val totalStudents = tieGroups.sumOf { it.students.size }
                        Text(
                            if (tieGroups.isEmpty()) "$termLabel · কোনো Tie নেই"
                            else "$termLabel · ${bn(tieGroups.size.toString())}টি ক্ষেত্রে ${bn(totalStudents.toString())} জন শিক্ষার্থী",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("tie_dialog_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                HorizontalDivider(color = SlateOutline)

                if (tieGroups.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "নির্বাচিত শ্রেণি ও প্রান্তিকে কোনো শিক্ষার্থীর মোট নম্বর এক হয়নি।",
                            fontSize = 12.5.sp,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        tieGroups.forEach { group ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = SlateBg),
                                border = BorderStroke(1.dp, AmberBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = TealSoft,
                                            border = BorderStroke(1.dp, TealContainer),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "${classNameBn(group.cls, settings)} শ্রেণি",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealDark,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            color = AmberBg,
                                            border = BorderStroke(1.dp, AmberBorder),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "মোট ${fmt(group.obtained)}/${fmt(group.maxMarks)} (${fmt(group.pct)}%)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AmberNotice,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            "${bn(group.students.size.toString())} জন",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateText
                                        )
                                    }

                                    group.students.forEach { detail ->
                                        val rankText = detail.classRank?.let { r ->
                                            if (detail.isJointRank) "মেধা ${bn(r.toString())} (যৌথ)" else "মেধা ${bn(r.toString())}"
                                        } ?: "রোল ${bn(detail.student.roll.toString().padStart(2, '0'))}"
                                        Surface(
                                            onClick = {
                                                onDismiss()
                                                onOpenStudent(detail.student)
                                            },
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, SlateOutline),
                                            shape = RoundedCornerShape(9.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("tie_student_row_${detail.student.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Surface(
                                                    color = if (detail.isJointRank) AmberBg else TealSoft,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        rankText,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (detail.isJointRank) AmberNotice else TealDark,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                                ) {
                                                    Text(
                                                        detail.student.name.ifBlank { "(নাম নেই)" },
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 12.5.sp,
                                                        color = SlateText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val meta = buildString {
                                                        append("রোল ${bn(detail.student.roll.toString().padStart(2, '0'))} · গ্রেড ${detail.grade}")
                                                        detail.attendancePct?.let { append(" · উপস্থিতি ${fmt(it)}%") }
                                                        if (detail.traitScore > 0.0) append(" · গুণাবলি ${fmt(detail.traitScore)}")
                                                        if (!detail.isPromoted) append(" · অনুত্তীর্ণ")
                                                    }
                                                    Text(
                                                        meta,
                                                        fontSize = 10.sp,
                                                        color = if (!detail.isPromoted) RoseDanger else SlateMuted,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (canPreviewReport) {
                                                    IconButton(
                                                        onClick = {
                                                            onDismiss()
                                                            onPreviewStudent(detail.student)
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Visibility,
                                                            contentDescription = "রিপোর্ট দেখুন",
                                                            tint = TealPrimary,
                                                            modifier = Modifier.size(18.dp)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("বন্ধ করুন", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private data class GradeBandUiMeta(
    val grade: String,
    val titleBn: String,
    val shortTitleBn: String,
    val rangeBn: String,
    val accent: androidx.compose.ui.graphics.Color
)

@Composable
fun DashboardGradeStudentsDialog(
    selectedGrade: String,
    studentsByGrade: Map<String, List<MeritEntry>>,
    scopeLabel: String,
    termLabel: String,
    settings: Settings,
    canPreviewReport: Boolean,
    onSelectGrade: (String) -> Unit,
    onOpenStudent: (Student) -> Unit,
    onPreviewStudent: (Student) -> Unit,
    onDismiss: () -> Unit
) {
    val gradeBands = listOf(
        GradeBandUiMeta("A", "অতি উত্তম", "অতি উত্তম", "৮০%–১০০%", EmeraldGrade),
        GradeBandUiMeta("B", "উত্তম", "উত্তম", "৬০%–৭৯%", TealPrimary),
        GradeBandUiMeta("C", "সন্তোষজনক", "সন্তোষজনক", "৪০%–৫৯%", AmberNotice),
        GradeBandUiMeta("D", "সহায়তা প্রয়োজন", "সহায়তা", "০%–৩৯%", RoseDanger)
    )
    val activeMeta = gradeBands.firstOrNull { it.grade == selectedGrade } ?: gradeBands.first()
    val entries = studentsByGrade[activeMeta.grade].orEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = 620.dp)
                .testTag("dash_grade_students_dialog")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = activeMeta.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, activeMeta.accent.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeMeta.grade,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = activeMeta.accent
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${activeMeta.titleBn} (${activeMeta.rangeBn})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$scopeLabel · $termLabel · ${bn(entries.size.toString())} জন শিক্ষার্থী",
                            fontSize = 11.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("grade_dialog_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                // Quick grade switcher inside the dialog
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    gradeBands.forEach { band ->
                        val isSelected = band.grade == activeMeta.grade
                        val count = studentsByGrade[band.grade]?.size ?: 0
                        Surface(
                            onClick = { onSelectGrade(band.grade) },
                            color = if (isSelected) band.accent.copy(alpha = 0.16f) else SlateSurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) band.accent else SlateOutline.copy(alpha = 0.7f)
                            ),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("grade_dialog_tab_${band.grade}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "${band.grade} (${bn(count.toString())})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) band.accent else SlateText,
                                    maxLines = 1
                                )
                                Text(
                                    text = band.shortTitleBn,
                                    fontSize = 9.sp,
                                    color = if (isSelected) band.accent else SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                if (entries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.School,
                            contentDescription = null,
                            tint = SlateMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "নির্বাচিত পরিসরে '${activeMeta.titleBn}' মানের কোনো শিক্ষার্থী নেই।",
                            fontSize = 12.5.sp,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entries.forEach { entry ->
                            val badgeText = when {
                                entry.rank > 0 && entry.isJointRank -> "#${bn(entry.rank.toString())} (যৌথ)"
                                entry.rank > 0 -> "#${bn(entry.rank.toString())}"
                                else -> "রোল ${bn(entry.student.roll.toString().padStart(2, '0'))}"
                            }
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onOpenStudent(entry.student)
                                },
                                color = SlateBg,
                                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("grade_dialog_student_row_${entry.student.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        start = 8.dp,
                                        end = if (canPreviewReport) 2.dp else 8.dp,
                                        top = 6.dp,
                                        bottom = 6.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = if (!entry.isPromoted) {
                                            RoseDanger.copy(alpha = 0.12f)
                                        } else {
                                            activeMeta.accent.copy(alpha = 0.14f)
                                        },
                                        shape = RoundedCornerShape(7.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            color = if (!entry.isPromoted) RoseDanger else activeMeta.accent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = entry.student.name.ifBlank { "(নাম নেই)" },
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val meta = buildString {
                                            append("${classNameBn(entry.student.cls, settings)} · রোল ${bn(entry.student.roll.toString().padStart(2, '0'))}")
                                            append(" · ${fmt(entry.obtained)}/${fmt(entry.maxMarks)}")
                                            if (entry.isSpecialNeeds) append(" · বিশেষ")
                                            if (!entry.isPromoted) append(" · অনুত্তীর্ণ")
                                        }
                                        Text(
                                            text = meta,
                                            fontSize = 10.sp,
                                            color = if (!entry.isPromoted) RoseDanger else SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.termPassFailText.isNotBlank()) {
                                            Text(
                                                text = entry.termPassFailText,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = TealDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        color = activeMeta.accent.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${fmt(entry.pct)}%",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeMeta.accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (canPreviewReport) {
                                        IconButton(
                                            onClick = {
                                                onDismiss()
                                                onPreviewStudent(entry.student)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Visibility,
                                                contentDescription = "রিপোর্ট দেখুন",
                                                tint = TealPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("বন্ধ করুন", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

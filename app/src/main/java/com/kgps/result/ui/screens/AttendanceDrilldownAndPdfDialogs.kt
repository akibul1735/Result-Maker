@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceEntryMode
import com.kgps.result.AttendanceMonthReportSummary
import com.kgps.result.AttendancePdfGen
import com.kgps.result.AttendancePdfPayload
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.MonthlyReturnPlanner
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.daysInGregorianMonth
import com.kgps.result.returnIsoDateKey
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.theme.AppThemeState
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
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import java.util.Calendar
import java.util.GregorianCalendar

@Composable
internal fun AttendanceDrilldownDialog(
    summary: AttendanceMonthReportSummary,
    initialBucketId: String?,
    onJumpToEdit: (dateIso: String, bucketId: String?) -> Unit,
    onDeleteRecord: (dateIso: String, bucketId: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedBucketId by remember(initialBucketId) { mutableStateOf(initialBucketId) }
    var pendingDelete by remember { mutableStateOf<Pair<String, String>?>(null) }

    val selectedClassSummary = remember(summary, selectedBucketId) {
        selectedBucketId?.let { id -> summary.classRows.firstOrNull { it.bucket.id == id } }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TealSoft)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "উপস্থিতির বিস্তারিত ড্রিলডাউন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = SlateText
                        )
                        Text(
                            text = "${summary.monthTitleBn} • মোট কর্মদিবস: ${AttendanceEngine.formatCountBn(summary.workingDays)} দিন",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("attendance_drilldown_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = SlateText
                        )
                    }
                }

                // Class filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedBucketId == null,
                        onClick = { selectedBucketId = null },
                        label = { Text("সকল শ্রেণি", fontSize = 12.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected = selectedBucketId == null),
                        modifier = Modifier.testTag("attendance_drill_filter_all")
                    )
                    summary.classRows.forEach { cr ->
                        val isSel = selectedBucketId == cr.bucket.id
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedBucketId = cr.bucket.id },
                            label = {
                                val daysTag = if (cr.workingDays > 0) " (${AttendanceEngine.formatCountBn(cr.workingDays)})" else ""
                                Text("${cr.bucket.shortBn}$daysTag", fontSize = 12.sp)
                            },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = isSel),
                            modifier = Modifier.testTag("attendance_drill_filter_${cr.bucket.id}")
                        )
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedClassSummary == null) {
                        // School-wide daily summaries
                        if (summary.dailySummaries.isEmpty()) {
                            EmptyAttendanceDrilldownBox(
                                message = "${summary.monthTitleBn} মাসে এখনো কোনো দৈনিক হাজিরা এন্ট্রি করা হয়নি।"
                            )
                        } else {
                            summary.dailySummaries.reversed().forEach { dayItem ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = SlateBg),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${dayItem.dateLabelBn} (${dayItem.weekdayBn})",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = SlateText
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "এন্ট্রি: ${AttendanceEngine.formatCountBn(dayItem.classesEnteredCount)} শ্রেণি  •  ছাত্র ${AttendanceEngine.formatCountBn(dayItem.present.boys)} | ছাত্রী ${AttendanceEngine.formatCountBn(dayItem.present.girls)} | মোট ${AttendanceEngine.formatCountBn(dayItem.present.total)}",
                                                fontSize = 12.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Surface(
                                                color = EmeraldSoft,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = AttendanceEngine.formatPercentBn(dayItem.ratePct),
                                                    color = EmeraldGrade,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            TextButton(
                                                onClick = {
                                                    onJumpToEdit(dayItem.dateIso, null)
                                                    onDismiss()
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("attendance_drill_edit_${dayItem.dateIso}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "সম্পাদনা",
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("সম্পাদনা", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Selected class summary card + daily records + absent students
                        Surface(
                            color = IndigoSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${selectedClassSummary.bucket.labelBn} শ্রেণি",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = SlateText
                                    )
                                    Text(
                                        text = "ভর্তি: ${AttendanceEngine.formatCountBn(selectedClassSummary.enrolled.total)} (ছাত্র ${AttendanceEngine.formatCountBn(selectedClassSummary.enrolled.boys)}, ছাত্রী ${AttendanceEngine.formatCountBn(selectedClassSummary.enrolled.girls)})",
                                        fontSize = 11.5.sp,
                                        color = SlateMuted
                                    )
                                    Text(
                                        text = "কার্যদিবস: ${AttendanceEngine.formatCountBn(selectedClassSummary.workingDays)} দিন • গড় উপস্থিতি: ${AttendanceEngine.formatDecimal1Bn(selectedClassSummary.avgPresent.total)} জন",
                                        fontSize = 11.5.sp,
                                        color = SlateMuted
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = AttendanceEngine.formatPercentBn(selectedClassSummary.ratePct.totalPct),
                                        color = IndigoOffice,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (selectedClassSummary.dailyItems.isEmpty()) {
                            EmptyAttendanceDrilldownBox(
                                message = "${selectedClassSummary.bucket.labelBn} শ্রেণিতে ${summary.monthTitleBn} মাসে কোনো হাজিরা এন্ট্রি নেই।"
                            )
                        } else {
                            selectedClassSummary.dailyItems.reversed().forEach { item ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = SlateBg),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${item.dateLabelBn} (${item.weekdayBn})",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp,
                                                        color = SlateText
                                                    )
                                                    Surface(
                                                        color = TealSoft,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = item.mode.labelBn,
                                                            fontSize = 10.sp,
                                                            color = TealPrimary,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "উপস্থিত: ছাত্র ${AttendanceEngine.formatCountBn(item.present.boys)} • ছাত্রী ${AttendanceEngine.formatCountBn(item.present.girls)} • মোট ${AttendanceEngine.formatCountBn(item.present.total)}/${AttendanceEngine.formatCountBn(item.enrolled.total)} (${AttendanceEngine.formatPercentBn(item.ratePct)})",
                                                    fontSize = 12.sp,
                                                    color = SlateMuted
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    onJumpToEdit(item.dateIso, selectedClassSummary.bucket.id)
                                                    onDismiss()
                                                },
                                                modifier = Modifier.testTag("attendance_class_drill_edit_${item.dateIso}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "সম্পাদনা করুন",
                                                    tint = TealPrimary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    pendingDelete = item.dateIso to selectedClassSummary.bucket.id
                                                },
                                                modifier = Modifier.testTag("attendance_class_drill_delete_${item.dateIso}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "এন্ট্রি মুছুন",
                                                    tint = RoseDanger
                                                )
                                            }
                                        }

                                        if (item.absentStudentNames.isNotEmpty()) {
                                            Surface(
                                                color = RoseBg,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PersonOff,
                                                        contentDescription = "অনুপস্থিত শিক্ষার্থী",
                                                        tint = RoseDanger,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "অনুপস্থিত (${AttendanceEngine.formatCountBn(item.absentStudentNames.size)} জন): ${item.absentStudentNames.joinToString(", ")}",
                                                        fontSize = 11.5.sp,
                                                        color = RoseDanger
                                                    )
                                                }
                                            }
                                        }

                                        if (item.note.isNotBlank()) {
                                            Text(
                                                text = "মন্তব্য: ${item.note}",
                                                fontSize = 11.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("বন্ধ করুন")
                    }
                }
            }
        }
    }

    pendingDelete?.let { (dateIso, bucketId) ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("হাজিরা এন্ট্রি মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("এই তারিখের শ্রেণিভিত্তিক হাজিরা রেকর্ড মুছে ফেলা হবে এবং মাসিক গড় পুনরায় হিসাব হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecord(dateIso, bucketId)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun EmptyAttendanceDrilldownBox(message: String) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = message,
                fontSize = 13.sp,
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun AttendanceDatePickerDialog(
    selectedDateIso: String,
    monthFile: MonthlyAttendanceFile,
    onSelectDate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val parsed = AttendanceEngine.parseIsoDate(selectedDateIso) ?: Triple(monthFile.year, monthFile.month, 1)
    val year = parsed.first
    val month = parsed.second
    val daysInMonth = daysInGregorianMonth(year, month)
    val firstCal = GregorianCalendar(year, (month - 1).coerceIn(0, 11), 1)
    // Sunday = 1 .. Saturday = 7 -> column index 0..6 (রবি..শনি)
    val firstOffset = (firstCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    val totalCells = firstOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "তারিখ নির্বাচন (${returnMonthNameBn(month)} ${bn(year.toString())})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "সবুজ বিন্দু চিহ্নিত দিনগুলোতে হাজিরা সংরক্ষিত আছে",
                    fontSize = 11.5.sp,
                    color = SlateMuted
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি").forEachIndexed { i, wd ->
                        val isHol = i == 5 || i == 6
                        Text(
                            text = wd,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isHol) RoseDanger else SlateMuted
                        )
                    }
                }
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (c in 0 until 7) {
                            val idx = r * 7 + c
                            val dayNum = idx - firstOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val iso = returnIsoDateKey(year, month, dayNum)
                                val isSel = iso == selectedDateIso
                                val hasEntries = !monthFile.records[iso].isNullOrEmpty()
                                val isWkHol = MonthlyReturnPlanner.isWeeklyHoliday(year, month, dayNum)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isSel -> TealPrimary
                                                hasEntries -> EmeraldSoft
                                                isWkHol -> RoseBg.copy(alpha = 0.6f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable {
                                            onSelectDate(iso)
                                            onDismiss()
                                        }
                                        .testTag("attendance_cal_day_$dayNum"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = bn(dayNum.toString()),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel || hasEntries) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSel -> Color.White
                                                isWkHol -> RoseDanger
                                                else -> SlateText
                                            }
                                        )
                                        if (hasEntries) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSel) Color.White else EmeraldGrade)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ")
            }
        }
    )
}

@Composable
internal fun AttendancePdfPreviewDialog(
    summary: AttendanceMonthReportSummary,
    settings: Settings,
    students: List<Student>,
    onExportPdf: (payload: AttendancePdfPayload, fileName: String) -> Unit,
    onPrintPdf: (payload: AttendancePdfPayload, jobName: String) -> Unit,
    onEmailPdf: (payload: AttendancePdfPayload, fileName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val darkPreview = AppThemeState.isDark
    val payload = remember(summary, settings, students) {
        AttendancePdfPayload(
            summary = summary,
            settings = settings,
            students = students,
            includeDailyBreakdownPage = true
        )
    }
    val totalPages = remember(payload) { AttendancePdfGen.pageCount(payload) }
    var pageIdx by remember(totalPages) { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    val pageBmp = remember(payload, pageIdx, darkPreview) {
        AttendancePdfGen.renderPageBitmap(ctx, payload, pageIdx.coerceIn(0, totalPages - 1), scale = 2.4f, darkPreview = darkPreview)
    }
    val defaultFileName = remember(summary) {
        "Attendance_${summary.year}_${summary.month.toString().padStart(2, '0')}.pdf"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 740.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TealSoft)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "অফিশিয়াল হাজিরা PDF প্রিভিউ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = SlateText
                        )
                        Text(
                            text = "${summary.monthTitleBn} • পৃষ্ঠা ${bn((pageIdx + 1).toString())}/${bn(totalPages.toString())}",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "জুম আউট", tint = SlateText)
                    }
                    IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.5f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "জুম ইন", tint = SlateText)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .background(SlateBg)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Image(
                            bitmap = pageBmp.asImageBitmap(),
                            contentDescription = "হাজিরা PDF প্রিভিউ পৃষ্ঠা",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .width((320 * zoom).dp)
                                .aspectRatio(AttendancePdfGen.PAGE_W.toFloat() / AttendancePdfGen.PAGE_H.toFloat())
                        )
                    }
                }

                if (totalPages > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (pageIdx > 0) pageIdx-- },
                            enabled = pageIdx > 0
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের পৃষ্ঠা")
                        }
                        Text(
                            text = if (pageIdx == 0) "পৃষ্ঠা ১: মাসিক বিবরণী" else "পৃষ্ঠা ২: দৈনিক সারসংক্ষেপ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText
                        )
                        IconButton(
                            onClick = { if (pageIdx < totalPages - 1) pageIdx++ },
                            enabled = pageIdx < totalPages - 1
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের পৃষ্ঠা")
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onEmailPdf(payload, defaultFileName) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attendance_pdf_email_btn")
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ইমেইল", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onExportPdf(payload, defaultFileName) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attendance_pdf_save_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("সেভ PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onPrintPdf(payload, "হাজিরা প্রতিবেদন - ${summary.monthTitleBn}") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attendance_pdf_print_btn")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("প্রিন্ট", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

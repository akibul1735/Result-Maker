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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kgps.result.AttendanceBucketDef
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceEntryMode
import com.kgps.result.AttendanceMetricTriple
import com.kgps.result.AttendanceMonthReportSummary
import com.kgps.result.AttendancePdfGen
import com.kgps.result.AttendancePdfPayload
import com.kgps.result.DailyClassAttendanceRecord
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.MonthlyReturnPlanner
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.daysInGregorianMonth
import com.kgps.result.fromBn
import com.kgps.result.returnIsoDateKey
import com.kgps.result.returnMonthNameBn
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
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
import com.kgps.result.ui.theme.TealDark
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

                                        if (item.conflict?.hasBothModes == true) {
                                            val isErr = item.conflict.isMismatch || item.conflict.isSummaryOverridingStudentWise
                                            val sw = item.conflict.studentWiseCounts ?: AttendanceMetricTriple()
                                            val sm = item.conflict.summaryCounts ?: AttendanceMetricTriple()
                                            Surface(
                                                color = if (isErr) RoseBg else AmberBg,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isErr) RoseDanger.copy(alpha = 0.4f) else AmberBorder
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Icon(
                                                        imageVector = if (item.conflict.isMismatch) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                                                        contentDescription = "দ্বৈত এন্ট্রি সতর্কতা",
                                                        tint = if (isErr) RoseDanger else AmberNotice,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = if (item.conflict.isMismatch) {
                                                            "ত্রুটি (গরমিল): শিক্ষার্থীভিত্তিক (ছাত্র ${AttendanceEngine.formatCountBn(sw.boys)}, ছাত্রী ${AttendanceEngine.formatCountBn(sw.girls)}) ও দৈনিক মোট (ছাত্র ${AttendanceEngine.formatCountBn(sm.boys)}, ছাত্রী ${AttendanceEngine.formatCountBn(sm.girls)}) মিলছে না। শিক্ষার্থীভিত্তিক তথ্য সংরক্ষিত আছে এবং সর্বশেষ '${item.mode.labelBn}' ব্যবহৃত হচ্ছে।"
                                                        } else {
                                                            "সতর্কতা: শিক্ষার্থীভিত্তিক ও দৈনিক মোট উভয় তথ্যই সংরক্ষিত (ছাত্র ${AttendanceEngine.formatCountBn(sm.boys)}, ছাত্রী ${AttendanceEngine.formatCountBn(sm.girls)}); সর্বশেষ '${item.mode.labelBn}' ব্যবহৃত হচ্ছে।"
                                                        },
                                                        fontSize = 11.5.sp,
                                                        color = if (isErr) RoseDanger else AmberNotice
                                                    )
                                                }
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

@Composable
internal fun AttendanceSummaryEntryDialog(
    dateIso: String,
    monthFile: MonthlyAttendanceFile,
    buckets: List<AttendanceBucketDef>,
    initialBucketId: String,
    students: List<Student>,
    settings: Settings,
    onOpenDatePicker: () -> Unit,
    onSaveRecord: (DailyClassAttendanceRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val parsed = AttendanceEngine.parseIsoDate(dateIso) ?: Triple(monthFile.year, monthFile.month, 1)
    val datePillBn = "${bn(parsed.third.toString())} ${returnMonthNameBn(parsed.second)}, ${bn(parsed.first.toString())}"

    var currentBucketId by remember(initialBucketId, buckets) {
        mutableStateOf(
            buckets.firstOrNull { it.id == initialBucketId }?.id
                ?: buckets.firstOrNull()?.id
                ?: "pre4"
        )
    }
    val currentIndex = remember(buckets, currentBucketId) {
        buckets.indexOfFirst { it.id == currentBucketId }.coerceAtLeast(0)
    }
    val currentBucket = buckets.getOrElse(currentIndex) { buckets.first() }
    val dayRecords = monthFile.records[dateIso].orEmpty()
    val savedRecord = dayRecords[currentBucket.id]

    val bucketStudents = remember(currentBucket, students, settings) {
        AttendanceEngine.studentsForBucket(currentBucket, students, settings)
    }
    val rosterCounts = remember(bucketStudents, settings) {
        AttendanceEngine.splitBoysGirls(bucketStudents, settings)
    }

    val initialBoysStr = remember(dateIso, currentBucket.id, savedRecord, bucketStudents) {
        savedRecord?.let { rec ->
            AttendanceEngine.resolveRecordPresentCounts(rec, bucketStudents, settings).boys.toString()
        } ?: ""
    }
    val initialGirlsStr = remember(dateIso, currentBucket.id, savedRecord, bucketStudents) {
        savedRecord?.let { rec ->
            AttendanceEngine.resolveRecordPresentCounts(rec, bucketStudents, settings).girls.toString()
        } ?: ""
    }
    var boysText by remember(dateIso, currentBucket.id, savedRecord) {
        mutableStateOf(initialBoysStr)
    }
    var girlsText by remember(dateIso, currentBucket.id, savedRecord) {
        mutableStateOf(initialGirlsStr)
    }
    var overrideEnrolledBoysText by remember(dateIso, currentBucket.id, savedRecord) {
        mutableStateOf(savedRecord?.enrolledBoysOverride?.toString().orEmpty())
    }
    var overrideEnrolledGirlsText by remember(dateIso, currentBucket.id, savedRecord) {
        mutableStateOf(savedRecord?.enrolledGirlsOverride?.toString().orEmpty())
    }

    val pBoys = fromBn(boysText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val pGirls = fromBn(girlsText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val ovBoys = fromBn(overrideEnrolledBoysText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0)
    val ovGirls = fromBn(overrideEnrolledGirlsText).filter { it in '0'..'9' }.toIntOrNull()?.coerceAtLeast(0)

    val effBoys = if (rosterCounts.boys > 0) rosterCounts.boys else (ovBoys ?: 0)
    val effGirls = if (rosterCounts.girls > 0) rosterCounts.girls else (ovGirls ?: 0)
    val effTotal = effBoys + effGirls
    val totalPresent = pBoys + pGirls
    val absentCount = (effTotal - totalPresent).coerceAtLeast(0)
    val ratePct = if (effTotal > 0) {
        ((totalPresent.toDouble() / effTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    } else 0.0

    val studentWiseCounts = remember(savedRecord, bucketStudents, settings) {
        AttendanceEngine.resolveStudentWiseCounts(savedRecord, bucketStudents, settings)
    }
    val hasAnyTypedInput = boysText.isNotBlank() || girlsText.isNotBlank()
    val isDirty = boysText != initialBoysStr ||
        girlsText != initialGirlsStr ||
        overrideEnrolledBoysText != savedRecord?.enrolledBoysOverride?.toString().orEmpty() ||
        overrideEnrolledGirlsText != savedRecord?.enrolledGirlsOverride?.toString().orEmpty()

    fun buildAndSaveCurrentSummary() {
        val rec = AttendanceEngine.buildSummaryTotalRecord(
            dateIso = dateIso,
            bucketId = currentBucket.id,
            presentBoys = pBoys,
            presentGirls = pGirls,
            enrolledBoysOverride = if (rosterCounts.total == 0) ovBoys else null,
            enrolledGirlsOverride = if (rosterCounts.total == 0) ovGirls else null,
            existingRecord = savedRecord
        )
        onSaveRecord(rec)
    }

    fun commitCurrentClassIfChanged(): Boolean {
        if (savedRecord == null) {
            if (!hasAnyTypedInput) return false
            buildAndSaveCurrentSummary()
            return true
        }
        if (!isDirty) return false
        buildAndSaveCurrentSummary()
        return true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Title + Date chip on left, Close on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "হাজিরা এন্ট্রি",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Surface(
                            color = TealSoft,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenDatePicker)
                                .testTag("attendance_modal_date_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "তারিখ পরিবর্তন করুন",
                                    tint = TealDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = datePillBn,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("attendance_modal_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = SlateText
                        )
                    }
                }

                // Horizontal Class Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    buckets.forEach { b ->
                        val isSel = b.id == currentBucket.id
                        val rec = dayRecords[b.id]
                        val isSaved = rec != null
                        val bStudents = remember(b.id, students, settings) {
                            AttendanceEngine.studentsForBucket(b, students, settings)
                        }
                        val bConflict = AttendanceEngine.resolveConflictInfo(rec, bStudents, settings)
                        val hasConflict = bConflict?.let { it.isMismatch || it.isSummaryOverridingStudentWise } == true
                        Surface(
                            color = when {
                                isSel -> TealPrimary
                                hasConflict -> RoseBg
                                isSaved -> EmeraldSoft
                                else -> SlateBg
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    isSel -> TealPrimary
                                    hasConflict -> RoseDanger.copy(alpha = 0.55f)
                                    isSaved -> EmeraldGrade.copy(alpha = 0.45f)
                                    else -> SlateOutline
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { currentBucketId = b.id }
                                .testTag("attendance_modal_chip_${b.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (hasConflict && !isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = "দ্বৈত এন্ট্রি ত্রুটি",
                                        tint = RoseDanger,
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else if (isSaved && !isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "সংরক্ষিত",
                                        tint = EmeraldGrade,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = b.shortBn,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSel || isSaved) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSel -> Color.White
                                        hasConflict -> RoseDanger
                                        isSaved -> EmeraldGrade
                                        else -> SlateText
                                    }
                                )
                            }
                        }
                    }
                }

                // Selected Class Info Card (Matches attached screenshot)
                Surface(
                    color = TealSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = currentBucket.labelBn,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "(${bn((currentIndex + 1).toString())}/${bn(buckets.size.toString())})",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SlateMuted
                                )
                            }
                            Surface(
                                color = AmberBg,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "হার: ${AttendanceEngine.formatPercentBn(ratePct)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberNotice,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = TealPrimary,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { buildAndSaveCurrentSummary() }
                                    .testTag("attendance_modal_inline_save_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Save,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "সেভ",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ভর্তি: ${bn(effTotal.toString())} জন (ছাত্র ${bn(effBoys.toString())}, ছাত্রী ${bn(effGirls.toString())})",
                                fontSize = 12.sp,
                                color = SlateText
                            )
                            Text(
                                text = "অনুপস্থিত: ${bn(absentCount.toString())} জন",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (absentCount > 0) RoseDanger else EmeraldGrade
                            )
                        }
                    }
                }

                // Warning / Error Box when Student-wise Attendance already exists for this class
                if (studentWiseCounts != null && savedRecord != null) {
                    val liveMismatch = (pBoys != studentWiseCounts.boys || pGirls != studentWiseCounts.girls) &&
                        (hasAnyTypedInput || savedRecord.hasSummaryTotalData)
                    val isErrorState = liveMismatch || savedRecord.mode == AttendanceEntryMode.SUMMARY_TOTAL
                    Surface(
                        color = if (isErrorState) RoseBg else AmberBg,
                        border = BorderStroke(
                            1.dp,
                            if (isErrorState) RoseDanger.copy(alpha = 0.5f) else AmberBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_modal_conflict_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isErrorState) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (isErrorState) RoseDanger else AmberNotice,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = when {
                                        liveMismatch ->
                                            "ত্রুটি: শিক্ষার্থীভিত্তিক হাজিরার সাথে গরমিল!"
                                        savedRecord.mode == AttendanceEntryMode.SUMMARY_TOTAL ->
                                            "ত্রুটি: শিক্ষার্থীভিত্তিকের পর দৈনিক মোট সংরক্ষিত"
                                        else ->
                                            "সতর্কতা: শিক্ষার্থীভিত্তিক হাজিরা ইতিমধ্যে রয়েছে"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isErrorState) RoseDanger else AmberNotice
                                )
                                Text(
                                    text = "সংরক্ষিত শিক্ষার্থীভিত্তিক: ছাত্র ${bn(studentWiseCounts.boys.toString())}, ছাত্রী ${bn(studentWiseCounts.girls.toString())} জন। দৈনিক মোট সেভ করলে সর্বশেষ এন্ট্রি হিসেবে দৈনিক মোট ব্যবহৃত হবে এবং শিক্ষার্থীভিত্তিক তথ্য সংরক্ষিত থাকবে।",
                                    fontSize = 11.sp,
                                    color = SlateText,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // Side-by-side Boys / Girls Numeric Input Fields
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = boysText,
                            onValueChange = { boysText = it },
                            label = { Text("উপস্থিত ছাত্র", fontSize = 13.sp) },
                            placeholder = {
                                Text(
                                    text = if (effBoys > 0) "সর্বোচ্চ ${bn(effBoys.toString())}" else "ছাত্র সংখ্যা",
                                    fontSize = 13.sp,
                                    color = SlateMuted
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TealPrimary,
                                unfocusedBorderColor = SlateOutline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attendance_modal_boys_input")
                        )
                        Text(
                            text = "ভর্তি: ${bn(effBoys.toString())}",
                            fontSize = 11.5.sp,
                            color = SlateMuted,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = girlsText,
                            onValueChange = { girlsText = it },
                            label = { Text("উপস্থিত ছাত্রী", fontSize = 13.sp) },
                            placeholder = {
                                Text(
                                    text = if (effGirls > 0) "সর্বোচ্চ ${bn(effGirls.toString())}" else "ছাত্রী সংখ্যা",
                                    fontSize = 13.sp,
                                    color = SlateMuted
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TealPrimary,
                                unfocusedBorderColor = SlateOutline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attendance_modal_girls_input")
                        )
                        Text(
                            text = "ভর্তি: ${bn(effGirls.toString())}",
                            fontSize = 11.5.sp,
                            color = SlateMuted,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }

                // Optional Enrolled Override if student roster is empty for this bucket
                if (rosterCounts.total == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = overrideEnrolledBoysText,
                            onValueChange = { overrideEnrolledBoysText = it },
                            label = { Text("ভর্তি ছাত্র (ঐচ্ছিক)", fontSize = 11.5.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("attendance_modal_ov_boys")
                        )
                        OutlinedTextField(
                            value = overrideEnrolledGirlsText,
                            onValueChange = { overrideEnrolledGirlsText = it },
                            label = { Text("ভর্তি ছাত্রী (ঐচ্ছিক)", fontSize = 11.5.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("attendance_modal_ov_girls")
                        )
                    }
                }

                if ((effBoys > 0 && pBoys > effBoys) || (effGirls > 0 && pGirls > effGirls)) {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "সতর্কতা: প্রবেশকৃত সংখ্যা ভর্তিকৃত শিক্ষার্থীর চেয়ে বেশি।",
                            fontSize = 11.5.sp,
                            color = AmberNotice,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Quick Fill Row: "✓✓ সকলকে উপস্থিত ধরুন" | "সব শূন্য করুন"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = effTotal > 0) {
                                boysText = effBoys.toString()
                                girlsText = effGirls.toString()
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .testTag("attendance_modal_fill_all_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = if (effTotal > 0) TealPrimary else SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "সকলকে উপস্থিত ধরুন",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (effTotal > 0) TealPrimary else SlateMuted
                        )
                    }

                    Text(
                        text = "সব শূন্য করুন",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RoseDanger,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                boysText = "0"
                                girlsText = "0"
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("attendance_modal_clear_all_btn")
                    )
                }

                // Bottom 3-button Action Row: ← পূর্ববর্তী | সেভ | পরবর্তী →
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            commitCurrentClassIfChanged()
                            if (currentIndex > 0) {
                                currentBucketId = buckets[currentIndex - 1].id
                            }
                        },
                        enabled = currentIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("attendance_modal_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("পূর্ববর্তী", fontSize = 13.sp, maxLines = 1)
                    }

                    Button(
                        onClick = { buildAndSaveCurrentSummary() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberBg,
                            contentColor = SlateText
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("attendance_modal_save_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            tint = SlateText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("সেভ", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    val isLastClass = currentIndex >= buckets.lastIndex
                    Button(
                        onClick = {
                            commitCurrentClassIfChanged()
                            if (!isLastClass) {
                                currentBucketId = buckets[currentIndex + 1].id
                            } else {
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.05f)
                            .heightIn(min = 48.dp)
                            .testTag("attendance_modal_next_btn")
                    ) {
                        Text(
                            text = if (isLastClass) "সম্পন্ন" else "পরবর্তী",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isLastClass) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AttendanceMonthlyReturnSyncConfirmDialog(
    summary: AttendanceMonthReportSummary,
    onOpenMonthlyReturn: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirmedSync: () -> Unit
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var biometricAvailability by remember {
        mutableStateOf(BiometricResetAuthenticator.checkFingerprintAvailability(ctx))
    }
    var hasDeviceLockFallback by remember {
        mutableStateOf(BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx))
    }
    var authStatusMsg by remember { mutableStateOf<String?>(null) }
    var authStatusIsError by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailability = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
                hasDeviceLockFallback = BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val payloadWarningText =
        "${summary.monthTitleBn} মাসের মাসিক রিটার্নে মোট ${AttendanceEngine.formatCountBn(summary.workingDays)} কার্যদিবস, সর্বমোট ভর্তি ${AttendanceEngine.formatCountBn(summary.totalEnrolled.total)} জন এবং মাসিক উপস্থিতি যোগফল ${AttendanceEngine.formatCountBn(summary.totalPresentSum.total)} পাঠানো হবে।"

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .widthIn(max = 640.dp),
        icon = {
            Surface(
                shape = CircleShape,
                color = IndigoSoft,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "ফিঙ্গারপ্রিন্ট যাচাই",
                        tint = IndigoOffice,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "মাসিক রিটার্নে সিঙ্ক নিশ্চিত করুন",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = SlateText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Detailed breakdown of WHAT data is being sent
                Surface(
                    color = IndigoSoft,
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = IndigoOffice,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "মাসিক রিটার্নে যা পাঠানো হচ্ছে (${summary.monthTitleBn})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = SlateText
                            )
                        }
                        Text(
                            text = "• মোট কার্যদিবস: ${AttendanceEngine.formatCountBn(summary.workingDays)} দিন\n" +
                                "• সর্বমোট ভর্তি: ছাত্র ${AttendanceEngine.formatCountBn(summary.totalEnrolled.boys)} জন, ছাত্রী ${AttendanceEngine.formatCountBn(summary.totalEnrolled.girls)} জন (মোট ${AttendanceEngine.formatCountBn(summary.totalEnrolled.total)} জন)\n" +
                                "• মাসিক উপস্থিতি যোগফল: ছাত্র ${AttendanceEngine.formatCountBn(summary.totalPresentSum.boys)}, ছাত্রী ${AttendanceEngine.formatCountBn(summary.totalPresentSum.girls)} (মোট ${AttendanceEngine.formatCountBn(summary.totalPresentSum.total)})\n" +
                                "• শ্রেণিভিত্তিক হিন্দু ও বিশেষ চাহিদাসম্পন্ন শিক্ষার্থীর সংখ্যা রোস্টার থেকে হালনাগাদ হবে",
                            fontSize = 11.5.sp,
                            color = SlateText,
                            lineHeight = 16.5.sp
                        )
                    }
                }

                // Class-by-class compact summary
                Surface(
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "শ্রেণিভিত্তিক সংক্ষিপ্ত তালিকা",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SlateText
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("শ্রেণি", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SlateMuted, modifier = Modifier.weight(1.3f))
                            Text("ভর্তি (ব/মে)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SlateMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            Text("উপস্থিতি যোগ", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SlateMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                            Text("দিন", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = SlateMuted, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                        }
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                        summary.classRows.forEach { cr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cr.bucket.shortBn,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText,
                                    modifier = Modifier.weight(1.3f)
                                )
                                Text(
                                    text = "${bn(cr.enrolled.boys.toString())}/${bn(cr.enrolled.girls.toString())}",
                                    fontSize = 11.5.sp,
                                    color = SlateText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${bn(cr.totalPresent.boys.toString())}/${bn(cr.totalPresent.girls.toString())}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1.1f)
                                )
                                Text(
                                    text = bn(cr.workingDays.toString()),
                                    fontSize = 11.5.sp,
                                    color = SlateMuted,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.55f)
                                )
                            }
                        }
                    }
                }

                // Fingerprint Authentication Gate
                Surface(
                    color = SlateBg,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ফিঙ্গারপ্রিন্ট নিরাপত্তা যাচাই",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = SlateText
                            )
                        }
                        Text(
                            text = when (biometricAvailability) {
                                BiometricAvailability.READY ->
                                    "মাসিক রিটার্নে তথ্য পাঠানোর আগে আপনার ফিঙ্গারপ্রিন্ট যাচাই করুন।"
                                else ->
                                    BiometricResetAuthenticator.availabilityHintBn(biometricAvailability)
                            },
                            fontSize = 11.5.sp,
                            color = SlateMuted,
                            lineHeight = 15.sp
                        )

                        authStatusMsg?.let { msg ->
                            Surface(
                                color = if (authStatusIsError) RoseBg else AmberBg,
                                border = BorderStroke(1.dp, if (authStatusIsError) RoseDanger.copy(alpha = 0.45f) else AmberBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = msg,
                                    fontSize = 11.5.sp,
                                    color = if (authStatusIsError) RoseDanger else AmberNotice,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        if (biometricAvailability == BiometricAvailability.READY) {
                            Button(
                                onClick = {
                                    authStatusMsg = null
                                    BiometricResetAuthenticator.authenticateWithFingerprint(
                                        context = ctx,
                                        titleBn = "ফিঙ্গারপ্রিন্ট যাচাই",
                                        subtitleBn = "${summary.monthTitleBn}-এর মাসিক রিটার্ন সিঙ্ক",
                                        warningDescriptionBn = payloadWarningText,
                                        useDeviceCredentialFallback = false
                                    ) { res ->
                                        when (res) {
                                            BiometricVerificationResult.Verified -> {
                                                onConfirmedSync()
                                                onDismiss()
                                            }
                                            BiometricVerificationResult.Cancelled -> {
                                                authStatusIsError = false
                                                authStatusMsg = "ফিঙ্গারপ্রিন্ট যাচাই বাতিল করা হয়েছে। সিঙ্ক করা হয়নি।"
                                            }
                                            is BiometricVerificationResult.FailedAttempt -> {
                                                authStatusIsError = true
                                                authStatusMsg = res.messageBn
                                            }
                                            is BiometricVerificationResult.Error -> {
                                                authStatusIsError = true
                                                authStatusMsg = res.messageBn
                                            }
                                            is BiometricVerificationResult.Unavailable -> {
                                                biometricAvailability = res.availability
                                                authStatusIsError = true
                                                authStatusMsg = res.messageBn
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_sync_biometric_btn")
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("ফিঙ্গারপ্রিন্ট দিয়ে সিঙ্ক করুন", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        } else {
                            if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                                OutlinedButton(
                                    onClick = { BiometricResetAuthenticator.openBiometricEnrollSettings(ctx) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("সেটিংস থেকে ফিঙ্গারপ্রিন্ট যোগ করুন", fontSize = 12.sp)
                                }
                            }
                            if (hasDeviceLockFallback) {
                                Button(
                                    onClick = {
                                        authStatusMsg = null
                                        BiometricResetAuthenticator.authenticateWithFingerprint(
                                            context = ctx,
                                            titleBn = "নিরাপত্তা যাচাই",
                                            subtitleBn = "${summary.monthTitleBn}-এর মাসিক রিটার্ন সিঙ্ক",
                                            warningDescriptionBn = payloadWarningText,
                                            useDeviceCredentialFallback = true
                                        ) { res ->
                                            when (res) {
                                                BiometricVerificationResult.Verified -> {
                                                    onConfirmedSync()
                                                    onDismiss()
                                                }
                                                BiometricVerificationResult.Cancelled -> {
                                                    authStatusIsError = false
                                                    authStatusMsg = "যাচাই বাতিল করা হয়েছে।"
                                                }
                                                is BiometricVerificationResult.FailedAttempt -> {
                                                    authStatusIsError = true
                                                    authStatusMsg = res.messageBn
                                                }
                                                is BiometricVerificationResult.Error -> {
                                                    authStatusIsError = true
                                                    authStatusMsg = res.messageBn
                                                }
                                                is BiometricVerificationResult.Unavailable -> {
                                                    authStatusIsError = true
                                                    authStatusMsg = res.messageBn
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("attendance_sync_credential_btn")
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("ডিভাইস লক দিয়ে যাচাই ও সিঙ্ক", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onConfirmedSync()
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("attendance_sync_confirm_fallback_btn")
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("নিশ্চিত করে মাসিক রিটার্নে সিঙ্ক করুন", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (onOpenMonthlyReturn != null) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenMonthlyReturn()
                    }
                ) {
                    Text("রিটার্ন খুলুন")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

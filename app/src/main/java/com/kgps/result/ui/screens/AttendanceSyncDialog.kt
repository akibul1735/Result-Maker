package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.SavedAttendanceMonthSummary
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.bn
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceSyncAndExportDialog(
    currentMonthTitleBn: String,
    currentMonthEntriesCount: Int,
    savedMonthSummaries: List<SavedAttendanceMonthSummary>,
    backupStatus: AutoBackupStatus,
    onSyncDriveNow: () -> Unit,
    onRestoreDriveNow: () -> Unit,
    onBackupLocalNow: () -> Unit,
    onBackupCsvNow: () -> Unit,
    onExportCsv: (allMonths: Boolean) -> Unit,
    onExportExcel: (allMonths: Boolean) -> Unit,
    onImportSpreadsheet: () -> Unit,
    onExportAttendanceJson: () -> Unit,
    onImportAttendanceJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var exportAllMonths by remember { mutableStateOf(savedMonthSummaries.size > 1) }

    val nonEmptyMonths = remember(savedMonthSummaries) {
        savedMonthSummaries.filter { it.entryCount > 0 }
    }
    val totalDays = remember(nonEmptyMonths) { nonEmptyMonths.sumOf { it.workingDays } }
    val totalEntries = remember(nonEmptyMonths) { nonEmptyMonths.sumOf { it.entryCount } }

    fun fmtTimeBn(ms: Long): String {
        if (ms <= 0L) return "কখনো নয়"
        return bn(SimpleDateFormat("dd/MM/yy hh:mm a", Locale.getDefault()).format(Date(ms)))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "হাজিরা সিঙ্ক ও ব্যাকআপ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            text = "Drive · অফলাইন · CSV / Excel (.xlsx)",
                            fontSize = 11.5.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("attendance_sync_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = SlateMuted
                        )
                    }
                }

                // Local Data Summary Strip
                Surface(
                    color = SlateBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "সংরক্ষিত হাজিরা: ${bn(nonEmptyMonths.size.toString())} মাস • ${bn(totalDays.toString())} দিন",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Text(
                                text = "মোট শ্রেণি এন্ট্রি ${bn(totalEntries.toString())}টি (চলতি মাসে ${bn(currentMonthEntriesCount.toString())}টি)",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }
                }

                // 1. Google Drive Modular Sync Card
                Surface(
                    color = IndigoSoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = IndigoOffice,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Google Drive সিঙ্ক",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText
                            )
                        }

                        if (backupStatus.driveSyncBusy) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "ড্রাইভের সাথে হাজিরা সিঙ্ক হচ্ছে...",
                                fontSize = 11.sp,
                                color = IndigoOffice
                            )
                        } else if (!backupStatus.lastDriveSyncError.isNullOrBlank()) {
                            Text(
                                text = "ত্রুটি: ${backupStatus.lastDriveSyncError}",
                                fontSize = 11.sp,
                                color = RoseDanger
                            )
                        } else {
                            val syncDesc = when {
                                backupStatus.driveSyncPending -> "স্বয়ংক্রিয় ড্রাইভ সিঙ্ক অপেক্ষমান..."
                                backupStatus.lastDriveSyncMs > 0L ->
                                    "সর্বশেষ সিঙ্ক: ${fmtTimeBn(backupStatus.lastDriveSyncMs)}"
                                else -> "হাজিরা পরিবর্তন হলে স্বয়ংক্রিয়ভাবে ড্রাইভে (tool_attendance) সিঙ্ক হয়"
                            }
                            Text(
                                text = syncDesc,
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSyncDriveNow,
                                enabled = !backupStatus.driveSyncBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_drive_sync_now_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudSync,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "ড্রাইভে সিঙ্ক",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onRestoreDriveNow,
                                enabled = !backupStatus.driveSyncBusy,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_drive_restore_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "ড্রাইভ রিস্টোর",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 2. Offline / Local Backup & JSON Card
                Surface(
                    color = EmeraldSoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Backup,
                                contentDescription = null,
                                tint = EmeraldGrade,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "অফলাইন ব্যাকআপ ও হাজিরা JSON",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText
                            )
                        }
                        Text(
                            text = if (backupStatus.lastLocalBackupMs > 0L) {
                                "সর্বশেষ অফলাইন ব্যাকআপ: ${fmtTimeBn(backupStatus.lastLocalBackupMs)}"
                            } else {
                                "ফোনের Downloads/ResultMaker ফোল্ডারে অফলাইন ব্যাকআপ সংরক্ষণ ও রিস্টোর করুন"
                            },
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onBackupLocalNow,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrade),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_offline_backup_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SaveAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("অফলাইন ব্যাকআপ", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onExportAttendanceJson,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_json_export_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("JSON সেভ", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onImportAttendanceJson,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_json_import_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("JSON রিস্টোর", fontSize = 12.sp)
                            }
                        }
                    }
                }

                // 3. CSV & Excel (.xlsx) Export / Import Card
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TableChart,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "CSV ও Excel (.xlsx) সিঙ্ক",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateText
                                )
                            }
                            TextButton(
                                onClick = onBackupCsvNow,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("attendance_auto_csv_now_btn")
                            ) {
                                Text("ফোল্ডারে সিঙ্ক", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (backupStatus.lastCsvBackupMs > 0L) {
                            Text(
                                text = "সর্বশেষ CSV/Excel ব্যাকআপ: ${fmtTimeBn(backupStatus.lastCsvBackupMs)}",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !exportAllMonths,
                                onClick = { exportAllMonths = false },
                                label = {
                                    Text(
                                        text = "চলতি মাস ($currentMonthTitleBn)",
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = !exportAllMonths),
                                modifier = Modifier.testTag("attendance_export_scope_current")
                            )
                            FilterChip(
                                selected = exportAllMonths,
                                onClick = { exportAllMonths = true },
                                label = {
                                    Text(
                                        text = "সকল মাস (${bn(nonEmptyMonths.size.toString())})",
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = exportAllMonths),
                                modifier = Modifier.testTag("attendance_export_scope_all")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onExportExcel(exportAllMonths) },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_excel_export_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Excel (.xlsx)", fontSize = 12.sp, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { onExportCsv(exportAllMonths) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attendance_csv_export_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("CSV ফাইল", fontSize = 12.sp)
                            }
                        }

                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))

                        OutlinedButton(
                            onClick = onImportSpreadsheet,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("attendance_spreadsheet_import_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "CSV বা Excel থেকে হাজিরা ইমপোর্ট করুন",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = "শিক্ষার্থীভিত্তিক ও দৈনিক মোট—উভয় ধরনের তথ্যই CSV ও Excel (.xlsx) ফাইলে সংরক্ষিত ও পুনঃইমপোর্টযোগ্য।",
                            fontSize = 10.5.sp,
                            color = SlateMuted
                        )
                    }
                }
            }
        }
    }
}

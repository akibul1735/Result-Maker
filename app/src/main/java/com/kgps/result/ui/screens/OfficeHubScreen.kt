package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.PdfGen
import com.kgps.result.ReportSummaryColumn
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.bn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fiscalYearRangeLabelBn
import com.kgps.result.ui.components.BatchReportDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private data class OfficeModuleItem(
    val title: String,
    val subtitle: String,
    val badgeText: String? = null,
    val icon: ImageVector,
    val accent: Color,
    val softBg: Color,
    val enabled: Boolean = true,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun OfficeHubScreen(
    students: List<Student>,
    settings: Settings,
    selectedClass: Int,
    permissions: TeacherPermissions,
    backupStatus: AutoBackupStatus,
    includeClassHighest: Boolean = false,
    onToggleClassHighest: (Boolean) -> Unit = {},
    includeSummaryTable: Boolean = false,
    summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
    onToggleSummaryTable: (Boolean) -> Unit = {},
    onUpdateSummaryColumns: (List<ReportSummaryColumn>) -> Unit = {},
    onOpenStudio: () -> Unit,
    onOpenTabulationPdf: () -> Unit,
    onOpenAdmitCardPdf: () -> Unit,
    onOpenSeatPlanPdf: () -> Unit,
    onOpenBlankSheetPdf: () -> Unit,
    onOpenMonthlyReturnPdf: () -> Unit,
    onOpenTestimonialPdf: () -> Unit,
    onPrintBatch: (List<Student>, String) -> Unit,
    onExportBatchPdf: (List<Student>, String) -> Unit,
    onOpenSettings: () -> Unit,
    onBackupNowAll: () -> Unit
) {
    val context = LocalContext.current
    var showBatchDialog by remember { mutableStateOf(false) }

    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val visibleClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds)
    }
    val sortedAllowedStudents = remember(students, visibleClasses) {
        val allowed = visibleClasses.toSet()
        students.filter { it.cls in allowed }.sortedWith(compareBy({ it.cls }, { it.roll }))
    }
    val logoBitmap = remember(context, settings.dpeLogo) {
        PdfGen.resolveLogoBitmap(context, settings.dpeLogo)
    }
    val fiscalStartMonth = remember(context, settings.year) {
        MonthlyReturnLocalStore.loadFiscalYearStartMonth(context)
    }
    val canPrint = permissions.canExportPdf
    val latestBackupMs = maxOf(
        backupStatus.lastLocalBackupMs,
        backupStatus.lastCsvBackupMs,
        backupStatus.lastDriveBackupMs
    )

    val examModules = remember(canPrint, onOpenAdmitCardPdf, onOpenSeatPlanPdf, onOpenBlankSheetPdf) {
        listOf(
            OfficeModuleItem(
                title = "প্রবেশপত্র (Admit)",
                subtitle = "পরীক্ষার রুটিন ও স্বাক্ষরসহ প্রিন্ট",
                badgeText = "PDF",
                icon = Icons.Rounded.Badge,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "office_admit_card_btn",
                onClick = onOpenAdmitCardPdf
            ),
            OfficeModuleItem(
                title = "আসন বিন্যাস",
                subtitle = "কক্ষ ও বেঞ্চ অনুযায়ী সিট প্ল্যান",
                badgeText = "PDF",
                icon = Icons.Rounded.EventSeat,
                accent = SkyInfo,
                softBg = SkySoft,
                enabled = canPrint,
                testTag = "office_seat_plan_btn",
                onClick = onOpenSeatPlanPdf
            ),
            OfficeModuleItem(
                title = "ফাঁকা ফর্ম শিট",
                subtitle = "হাতে নম্বর তোলার প্রিন্টযোগ্য ফর্ম",
                badgeText = "ফর্ম",
                icon = Icons.Rounded.TableChart,
                accent = TealDark,
                softBg = TealSoft,
                enabled = canPrint,
                testTag = "office_blank_sheet_btn",
                onClick = onOpenBlankSheetPdf
            )
        )
    }

    val resultModules = remember(canPrint, onOpenStudio, onOpenTabulationPdf) {
        listOf(
            OfficeModuleItem(
                title = "রিপোর্ট কার্ড স্টুডিও",
                subtitle = "একক শিক্ষার্থীর বিস্তারিত প্রিভিউ ও প্রিন্ট",
                badgeText = "স্টুডিও",
                icon = Icons.Rounded.LibraryBooks,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = canPrint,
                testTag = "office_report_studio_btn",
                onClick = onOpenStudio
            ),
            OfficeModuleItem(
                title = "ব্যাচ রিপোর্ট কার্ড",
                subtitle = "শ্রেণি বা সব শিক্ষার্থীর একসাথে PDF",
                badgeText = "ব্যাচ",
                icon = Icons.Rounded.Print,
                accent = AmberNotice,
                softBg = AmberBg,
                enabled = canPrint,
                testTag = "office_batch_report_btn",
                onClick = { showBatchDialog = true }
            ),
            OfficeModuleItem(
                title = "ফলাফল টেবিল",
                subtitle = "শ্রেণিভিত্তিক সম্মিলিত ট্যাবুলেশন শিট",
                badgeText = "টেবিল",
                icon = Icons.Rounded.TableView,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "office_tabulation_btn",
                onClick = onOpenTabulationPdf
            )
        )
    }

    val adminModules = remember(canPrint, latestBackupMs, onOpenMonthlyReturnPdf, onOpenTestimonialPdf, onOpenSettings, onBackupNowAll) {
        listOf(
            OfficeModuleItem(
                title = "মাসিক রিটার্ন",
                subtitle = "সরকারি অর্থবছর ও মাসভিত্তিক বিবরণী",
                badgeText = "দাপ্তরিক",
                icon = Icons.Rounded.Description,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "office_monthly_return_btn",
                onClick = onOpenMonthlyReturnPdf
            ),
            OfficeModuleItem(
                title = "প্রশংসাপত্র মেকার",
                subtitle = "প্রশংসাপত্র ও অধ্যয়ন প্রত্যয়নপত্র",
                badgeText = "সনদ",
                icon = Icons.Rounded.WorkspacePremium,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = canPrint,
                testTag = "office_testimonial_btn",
                onClick = onOpenTestimonialPdf
            ),
            OfficeModuleItem(
                title = "দ্রুত ব্যাকআপ",
                subtitle = if (latestBackupMs > 0L) "স্থানীয় ও Drive কপি সংরক্ষণ করুন" else "এখনই নিরাপদ ব্যাকআপ নিন",
                badgeText = if (latestBackupMs > 0L) "সক্রিয়" else "ব্যাকআপ",
                icon = if (latestBackupMs > 0L) Icons.Rounded.CloudDone else Icons.Rounded.Backup,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = true,
                testTag = "office_backup_now_btn",
                onClick = onBackupNowAll
            ),
            OfficeModuleItem(
                title = "বিদ্যালয় সেটিংস",
                subtitle = "প্রোফাইল, শ্রেণি, লোগো, অর্থবছর ও সিঙ্ক",
                badgeText = "সেটআপ",
                icon = Icons.Rounded.Settings,
                accent = SlateText,
                softBg = Color(0xFFF1F5F9),
                enabled = true,
                testTag = "office_settings_btn",
                onClick = onOpenSettings
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBg),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "office_header") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0F2F4F),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF0F3D5E), TealDark)
                                )
                            )
                            .drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.06f),
                                    radius = size.height * 0.8f,
                                    center = Offset(size.width * 0.92f, size.height * 0.15f)
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                if (logoBitmap != null) {
                                    Image(
                                        bitmap = logoBitmap.asImageBitmap(),
                                        contentDescription = "বিদ্যালয়ের লোগো",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.AccountBalance,
                                        contentDescription = "বিদ্যালয় অফিস",
                                        tint = Color.White,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                        }

                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "বিদ্যালয় অফিস ও প্রিন্ট হাব",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${settings.school.ifBlank { "বিদ্যালয়" }} · শিক্ষাবর্ষ ${bn(settings.year)}",
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OfficeHeaderBadge("অর্থবছর: ${fiscalYearRangeLabelBn(fiscalStartMonth)}")
                                OfficeHeaderBadge("${bn(visibleClasses.size.toString())} শ্রেণি · ${bn(sortedAllowedStudents.size.toString())} জন")
                            }
                        }
                    }
                }
            }

            if (!canPrint) {
                item(key = "office_permission_notice") {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
                            Text(
                                text = "বর্তমানে আপনার অ্যাকাউন্টে PDF ও প্রিন্ট অনুমতি বন্ধ আছে; নিচের সেটিংস ও ব্যাকআপ ব্যবহার করতে পারবেন।",
                                fontSize = 11.5.sp,
                                color = SlateText
                            )
                        }
                    }
                }
            }

            item(key = "office_exam_section") {
                OfficeSectionCard(
                    title = "পরীক্ষা ব্যবস্থাপনা",
                    subtitle = "পরীক্ষার পূর্বপ্রস্তুতি ও কক্ষ ব্যবস্থাপনা",
                    accentColor = IndigoOffice,
                    items = examModules,
                    twoColumns = isWide
                )
            }

            item(key = "office_result_section") {
                OfficeSectionCard(
                    title = "ফলাফল ও প্রিন্ট",
                    subtitle = "নম্বরপত্র, ট্যাবুলেশন ও রিপোর্ট কার্ড PDF",
                    accentColor = TealPrimary,
                    items = resultModules,
                    twoColumns = isWide
                )
            }

            item(key = "office_admin_section") {
                OfficeSectionCard(
                    title = "প্রশাসন, দপ্তর ও সেটআপ",
                    subtitle = "সরকারি রিটার্ন, প্রশংসাপত্র, ব্যাকআপ ও বিদ্যালয় সেটিংস",
                    accentColor = EmeraldGrade,
                    items = adminModules,
                    twoColumns = isWide
                )
            }
        }
    }

    if (showBatchDialog) {
        BatchReportDialog(
            sortedStudents = sortedAllowedStudents,
            initialClass = selectedClass,
            includeClassHighest = includeClassHighest,
            onToggleClassHighest = onToggleClassHighest,
            includeSummaryTable = includeSummaryTable,
            summaryColumns = summaryColumns,
            onToggleSummaryTable = onToggleSummaryTable,
            onUpdateSummaryColumns = onUpdateSummaryColumns,
            onPrintBatch = onPrintBatch,
            onExportBatchPdf = onExportBatchPdf,
            onDismiss = { showBatchDialog = false }
        )
    }
}

@Composable
private fun OfficeHeaderBadge(text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.94f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun OfficeSectionCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    items: List<OfficeModuleItem>,
    twoColumns: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 28.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = SlateText
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
            }

            if (twoColumns) {
                items.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            OfficeModuleTile(
                                item = item,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items.forEach { item ->
                        OfficeModuleTile(
                            item = item,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficeModuleTile(
    item: OfficeModuleItem,
    modifier: Modifier = Modifier
) {
    val contentAlpha = if (item.enabled) 1f else 0.56f
    Surface(
        onClick = item.onClick,
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(13.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .minimumInteractiveComponentSize()
            .testTag(item.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = item.softBg.copy(alpha = contentAlpha),
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accent.copy(alpha = contentAlpha),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SlateText.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!item.enabled) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "সীমিত",
                            tint = AmberNotice,
                            modifier = Modifier.size(13.dp)
                        )
                    } else if (item.badgeText != null) {
                        Surface(
                            color = item.softBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = item.badgeText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = item.accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }
                Text(
                    text = item.subtitle,
                    fontSize = 11.sp,
                    color = SlateMuted.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = SlateMuted.copy(alpha = contentAlpha),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

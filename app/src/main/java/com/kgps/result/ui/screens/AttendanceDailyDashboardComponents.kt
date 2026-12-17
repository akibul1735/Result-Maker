@file:OptIn(ExperimentalMaterial3Api::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AttendanceBucketDef
import com.kgps.result.AttendanceDailyBucketDetail
import com.kgps.result.AttendanceDailySchoolSnapshot
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceLocalStore
import com.kgps.result.AttendanceMetricTriple
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.returnIsoDateKey
import com.kgps.result.ui.theme.AmberBg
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import java.util.Calendar
import kotlin.math.abs

@Composable
fun AttendanceDailyDashboardCardPager(
    dateIso: String,
    activeMonthFile: MonthlyAttendanceFile,
    buckets: List<AttendanceBucketDef>,
    students: List<Student>,
    settings: Settings,
    onSelectDate: (String) -> Unit,
    onCardClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val initialDayIndex = remember { AttendanceEngine.dayIndexForIsoDate(dateIso) }
    val dayPagerState = rememberPagerState(initialPage = initialDayIndex) {
        AttendanceEngine.DAY_PAGER_TOTAL_DAYS
    }

    val targetDayIndex = remember(dateIso) { AttendanceEngine.dayIndexForIsoDate(dateIso) }
    val latestDateIso by rememberUpdatedState(dateIso)
    val latestOnSelectDate by rememberUpdatedState(onSelectDate)

    val todayIso = remember {
        val cal = Calendar.getInstance()
        returnIsoDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    LaunchedEffect(targetDayIndex) {
        if (dayPagerState.currentPage != targetDayIndex) {
            val diff = abs(dayPagerState.currentPage - targetDayIndex)
            if (diff <= 5) {
                dayPagerState.animateScrollToPage(targetDayIndex)
            } else {
                dayPagerState.scrollToPage(targetDayIndex)
            }
        }
    }

    LaunchedEffect(dayPagerState) {
        snapshotFlow { dayPagerState.settledPage to dayPagerState.isScrollInProgress }
            .filter { !it.second }
            .map { it.first }
            .distinctUntilChanged()
            .collect { settled ->
                val settledIso = AttendanceEngine.isoDateForDayIndex(settled)
                if (settledIso != latestDateIso) {
                    latestOnSelectDate(settledIso)
                }
            }
    }

    HorizontalPager(
        state = dayPagerState,
        beyondViewportPageCount = 1,
        pageSpacing = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("attendance_daily_swipe_card_pager")
    ) { pageIndex ->
        val pageIso = remember(pageIndex) { AttendanceEngine.isoDateForDayIndex(pageIndex) }
        val pageTriple = remember(pageIso) { AttendanceEngine.parseIsoDate(pageIso) }
        val pageMonthFile = remember(
            pageTriple,
            activeMonthFile.year,
            activeMonthFile.month,
            activeMonthFile.updatedAtMs,
            activeMonthFile.records
        ) {
            if (pageTriple != null &&
                (pageTriple.first != activeMonthFile.year || pageTriple.second != activeMonthFile.month)
            ) {
                AttendanceLocalStore.loadMonth(ctx, pageTriple.first, pageTriple.second)
            } else {
                activeMonthFile
            }
        }
        val snapshot = remember(pageIso, pageMonthFile, students, settings, buckets) {
            AttendanceEngine.resolveDailySchoolSnapshot(
                dateIso = pageIso,
                monthFile = pageMonthFile,
                students = students,
                settings = settings,
                buckets = buckets
            )
        }
        AttendanceDailySchoolHeroCard(
            snapshot = snapshot,
            isToday = pageIso == todayIso,
            onClick = { onCardClick(pageIso) }
        )
    }
}

@Composable
fun AttendanceDailySchoolHeroCard(
    snapshot: AttendanceDailySchoolSnapshot,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = AppThemeState.isDark
    val boyAccent = if (isDark) Color(0xFF60A5FA) else IndigoOffice
    val girlAccent = if (isDark) Color(0xFFF472B6) else Color(0xFFBE185D)
    val heroTopBrush = Brush.horizontalGradient(
        colors = listOf(
            TealSoft.copy(alpha = if (isDark) 0.45f else 0.9f),
            IndigoSoft.copy(alpha = if (isDark) 0.35f else 0.65f)
        )
    )
    val hasConflictError = snapshot.conflictErrorCount > 0

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.2.dp,
            color = when {
                hasConflictError -> RoseDanger.copy(alpha = 0.6f)
                snapshot.hasAnyEntry -> TealPrimary.copy(alpha = 0.38f)
                else -> SlateOutline
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("attendance_daily_school_dashboard_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Hero Header: Date + Entry Progress + Overall Rate Badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroTopBrush)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = TealDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${snapshot.dateLabelBn} (${snapshot.weekdayBn})",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isToday) {
                                Surface(
                                    color = TealPrimary,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "আজ",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (snapshot.hasAnyEntry) EmeraldSoft else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (snapshot.hasAnyEntry) EmeraldGrade.copy(alpha = 0.35f) else SlateOutline
                                )
                            ) {
                                Text(
                                    text = if (snapshot.hasAnyEntry) {
                                        val suffix = if (snapshot.enteredClassCount < snapshot.totalClassCount) " (আংশিক)" else " (সম্পন্ন)"
                                        "এন্ট্রি: ${bn(snapshot.enteredClassCount.toString())}/${bn(snapshot.totalClassCount.toString())} শ্রেণি$suffix"
                                    } else {
                                        "হাজিরা এন্ট্রি হয়নি"
                                    },
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (snapshot.hasAnyEntry) EmeraldGrade else SlateMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (snapshot.hasAnyEntry) EmeraldGrade.copy(alpha = 0.4f) else SlateOutline
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = if (snapshot.hasAnyEntry) {
                                    AttendanceEngine.formatPercentBn(snapshot.ratePct.totalPct)
                                } else "০.০%",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (snapshot.hasAnyEntry) EmeraldGrade else SlateMuted
                            )
                            Text(
                                text = "মোট উপস্থিতির হার",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }

            // Matrix: ছাত্র / ছাত্রী / মোট ভেদে বিদ্যালয়ের ৪টি মূল তথ্য
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SlateBg.copy(alpha = if (isDark) 0.55f else 0.7f),
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Matrix Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TealSoft.copy(alpha = if (isDark) 0.25f else 0.55f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "বিদ্যালয়ের তথ্য",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                modifier = Modifier.weight(1.4f)
                            )
                            Text(
                                text = "ছাত্র",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = boyAccent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "ছাত্রী",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = girlAccent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "মোট",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                        // Row 1: মোট শিক্ষার্থী
                        SchoolMatrixMetricRow(
                            label = "শিক্ষার্থী সংখ্যা",
                            boysText = bn(snapshot.enrolled.boys.toString()),
                            girlsText = bn(snapshot.enrolled.girls.toString()),
                            totalText = bn(snapshot.enrolled.total.toString()),
                            boysColor = SlateText,
                            girlsColor = SlateText,
                            totalColor = SlateText,
                            backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                        )

                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))

                        // Row 2: উপস্থিতি
                        SchoolMatrixMetricRow(
                            label = "উপস্থিতি",
                            boysText = bn(snapshot.present.boys.toString()),
                            girlsText = bn(snapshot.present.girls.toString()),
                            totalText = bn(snapshot.present.total.toString()),
                            boysColor = if (snapshot.hasAnyEntry) EmeraldGrade else SlateMuted,
                            girlsColor = if (snapshot.hasAnyEntry) EmeraldGrade else SlateMuted,
                            totalColor = if (snapshot.hasAnyEntry) EmeraldGrade else SlateMuted,
                            backgroundColor = EmeraldSoft.copy(alpha = if (isDark) 0.16f else 0.35f)
                        )

                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))

                        // Row 3: অনুপস্থিতি
                        val absentBoysTxt = if (snapshot.hasAnyEntry) bn(snapshot.absent.boys.toString()) else "—"
                        val absentGirlsTxt = if (snapshot.hasAnyEntry) bn(snapshot.absent.girls.toString()) else "—"
                        val absentTotalTxt = if (snapshot.hasAnyEntry) bn(snapshot.absent.total.toString()) else "—"
                        SchoolMatrixMetricRow(
                            label = "অনুপস্থিতি",
                            boysText = absentBoysTxt,
                            girlsText = absentGirlsTxt,
                            totalText = absentTotalTxt,
                            boysColor = if (snapshot.hasAnyEntry && snapshot.absent.boys > 0) RoseDanger else SlateMuted,
                            girlsColor = if (snapshot.hasAnyEntry && snapshot.absent.girls > 0) RoseDanger else SlateMuted,
                            totalColor = if (snapshot.hasAnyEntry && snapshot.absent.total > 0) RoseDanger else SlateMuted,
                            backgroundColor = RoseBg.copy(alpha = if (isDark) 0.12f else 0.25f)
                        )

                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))

                        // Row 4: উপস্থিতির হার (%)
                        SchoolMatrixMetricRow(
                            label = "উপস্থিতির হার",
                            boysText = AttendanceEngine.formatPercentBn(snapshot.ratePct.boysPct),
                            girlsText = AttendanceEngine.formatPercentBn(snapshot.ratePct.girlsPct),
                            totalText = AttendanceEngine.formatPercentBn(snapshot.ratePct.totalPct),
                            boysColor = if (snapshot.hasAnyEntry) boyAccent else SlateMuted,
                            girlsColor = if (snapshot.hasAnyEntry) girlAccent else SlateMuted,
                            totalColor = if (snapshot.hasAnyEntry) TealDark else SlateMuted,
                            backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                        )
                    }
                }

                // Visual Progress Bars: ছাত্র vs ছাত্রী
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GenderRateProgressMini(
                        label = "ছাত্র উপস্থিতি",
                        pct = snapshot.ratePct.boysPct,
                        accent = boyAccent,
                        hasEntry = snapshot.hasAnyEntry,
                        modifier = Modifier.weight(1f)
                    )
                    GenderRateProgressMini(
                        label = "ছাত্রী উপস্থিতি",
                        pct = snapshot.ratePct.girlsPct,
                        accent = girlAccent,
                        hasEntry = snapshot.hasAnyEntry,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (hasConflictError) {
                    Surface(
                        color = RoseBg,
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_daily_summary_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "দ্বৈত এন্ট্রি ত্রুটি",
                                tint = RoseDanger,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ত্রুটি: ${bn(snapshot.conflictErrorCount.toString())}টি শ্রেণিতে শিক্ষার্থীভিত্তিক ও দৈনিক মোট উভয় এন্ট্রি রয়েছে (সর্বশেষ এন্ট্রি ব্যবহৃত হচ্ছে ও শিক্ষার্থীভিত্তিক ডেটা সংরক্ষিত আছে)।",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RoseDanger,
                                lineHeight = 14.5.sp
                            )
                        }
                    }
                }
            }

            // Interactive Hint Footer
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateBg.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Swipe,
                        contentDescription = null,
                        tint = SlateMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "বামে/ডানে সোয়াইপ করে দিন বদলান",
                        fontSize = 10.5.sp,
                        color = SlateMuted
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "শ্রেণিভেদে বিস্তারিত",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SchoolMatrixMetricRow(
    label: String,
    boysText: String,
    girlsText: String,
    totalText: String,
    boysColor: Color,
    girlsColor: Color,
    totalColor: Color,
    backgroundColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateText,
            modifier = Modifier.weight(1.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = boysText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = boysColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = girlsText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = girlsColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = totalText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = totalColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GenderRateProgressMini(
    label: String,
    pct: Double,
    accent: Color,
    hasEntry: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = SlateMuted
            )
            Text(
                text = AttendanceEngine.formatPercentBn(pct),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (hasEntry) accent else SlateMuted
            )
        }
        LinearProgressIndicator(
            progress = { if (hasEntry) (pct / 100.0).toFloat().coerceIn(0f, 1f) else 0f },
            color = accent,
            trackColor = SlateOutline.copy(alpha = 0.35f),
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun AttendanceDailyClassBreakdownDialog(
    snapshot: AttendanceDailySchoolSnapshot,
    onEditBucket: (bucketId: String) -> Unit,
    onDeleteBucket: (dateIso: String, bucketId: String) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingDeleteDetail by remember { mutableStateOf<AttendanceDailyBucketDetail?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .widthIn(max = 640.dp)
                .heightIn(max = 720.dp)
                .testTag("attendance_daily_breakdown_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Dialog Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TealSoft.copy(alpha = 0.65f))
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "শ্রেণিভেদে দৈনিক বিস্তারিত",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            text = "${snapshot.dateLabelBn} (${snapshot.weekdayBn}) • এন্ট্রি ${bn(snapshot.enteredClassCount.toString())}/${bn(snapshot.totalClassCount.toString())} শ্রেণি",
                            fontSize = 11.5.sp,
                            color = TealDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("attendance_breakdown_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = SlateText
                        )
                    }
                }

                // Compact Whole-School Strip at Top of Breakdown
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateBg)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BreakdownTopMiniStat(
                        label = "মোট শিক্ষার্থী",
                        value = bn(snapshot.enrolled.total.toString()),
                        sub = "ব:${bn(snapshot.enrolled.boys.toString())} মে:${bn(snapshot.enrolled.girls.toString())}",
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    BreakdownTopMiniStat(
                        label = "উপস্থিত",
                        value = bn(snapshot.present.total.toString()),
                        sub = "ব:${bn(snapshot.present.boys.toString())} মে:${bn(snapshot.present.girls.toString())}",
                        color = EmeraldGrade,
                        modifier = Modifier.weight(1f)
                    )
                    BreakdownTopMiniStat(
                        label = "অনুপস্থিত",
                        value = if (snapshot.hasAnyEntry) bn(snapshot.absent.total.toString()) else "—",
                        sub = if (snapshot.hasAnyEntry) "ব:${bn(snapshot.absent.boys.toString())} মে:${bn(snapshot.absent.girls.toString())}" else "অপেক্ষমান",
                        color = if (snapshot.hasAnyEntry) RoseDanger else SlateMuted,
                        modifier = Modifier.weight(1f)
                    )
                    BreakdownTopMiniStat(
                        label = "হার",
                        value = AttendanceEngine.formatPercentBn(snapshot.ratePct.totalPct),
                        sub = "ব:${AttendanceEngine.formatPercentBn(snapshot.ratePct.boysPct)}",
                        color = IndigoOffice,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (snapshot.conflictErrorCount > 0) {
                    Surface(
                        color = RoseBg,
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "দ্বৈত এন্ট্রি ত্রুটি",
                                tint = RoseDanger,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ত্রুটি: ${bn(snapshot.conflictErrorCount.toString())}টি শ্রেণিতে শিক্ষার্থীভিত্তিক ও দৈনিক মোট উভয় এন্ট্রি রয়েছে (সর্বশেষ এন্ট্রি ব্যবহৃত হচ্ছে)।",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RoseDanger
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(snapshot.classDetails, key = { it.bucket.id }) { detail ->
                        val isEntered = detail.isEntered
                        val conflict = detail.conflict
                        val hasBothModes = conflict?.hasBothModes == true
                        val hasErrorState = conflict?.let { it.hasBothModes && (it.isMismatch || it.isSummaryOverridingStudentWise) } == true

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    hasErrorState -> RoseDanger.copy(alpha = 0.65f)
                                    hasBothModes -> AmberNotice.copy(alpha = 0.55f)
                                    isEntered -> EmeraldGrade.copy(alpha = 0.45f)
                                    else -> SlateOutline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attendance_breakdown_class_${detail.bucket.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = when {
                                            hasErrorState -> RoseBg
                                            hasBothModes -> AmberBg
                                            isEntered -> EmeraldSoft
                                            else -> SlateBg
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when {
                                                    hasErrorState -> Icons.Rounded.ErrorOutline
                                                    hasBothModes -> Icons.Rounded.WarningAmber
                                                    isEntered -> Icons.Rounded.CheckCircle
                                                    else -> Icons.Rounded.Edit
                                                },
                                                contentDescription = null,
                                                tint = when {
                                                    hasErrorState -> RoseDanger
                                                    hasBothModes -> AmberNotice
                                                    isEntered -> EmeraldGrade
                                                    else -> SlateMuted
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = detail.bucket.labelBn,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SlateText
                                            )
                                            if (detail.record != null) {
                                                Surface(
                                                    color = TealSoft,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "সর্বশেষ: ${detail.record.mode.shortBn}",
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TealDark,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = "অপেক্ষমান",
                                                    fontSize = 10.5.sp,
                                                    color = SlateMuted
                                                )
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onEditBucket(detail.bucket.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("attendance_breakdown_edit_${detail.bucket.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isEntered) "এডিট" else "এন্ট্রি",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    if (isEntered) {
                                        IconButton(
                                            onClick = { pendingDeleteDetail = detail },
                                            modifier = Modifier.testTag("attendance_breakdown_delete_${detail.bucket.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "${detail.bucket.shortBn} এন্ট্রি মুছুন",
                                                tint = RoseDanger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Class Gender-wise Breakdown Grid
                                Surface(
                                    color = SlateBg.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        ClassBreakdownRow(
                                            label = "",
                                            col1 = "ছাত্র",
                                            col2 = "ছাত্রী",
                                            col3 = "মোট",
                                            isHeader = true
                                        )
                                        ClassBreakdownRow(
                                            label = "ভর্তি",
                                            col1 = bn(detail.enrolled.boys.toString()),
                                            col2 = bn(detail.enrolled.girls.toString()),
                                            col3 = bn(detail.enrolled.total.toString())
                                        )
                                        ClassBreakdownRow(
                                            label = "উপস্থিত",
                                            col1 = if (isEntered) bn(detail.present.boys.toString()) else "—",
                                            col2 = if (isEntered) bn(detail.present.girls.toString()) else "—",
                                            col3 = if (isEntered) bn(detail.present.total.toString()) else "—",
                                            valueColor = if (isEntered) EmeraldGrade else SlateMuted
                                        )
                                        ClassBreakdownRow(
                                            label = "অনুপস্থিত",
                                            col1 = if (isEntered) bn(detail.absent.boys.toString()) else "—",
                                            col2 = if (isEntered) bn(detail.absent.girls.toString()) else "—",
                                            col3 = if (isEntered) bn(detail.absent.total.toString()) else "—",
                                            valueColor = if (isEntered && detail.absent.total > 0) RoseDanger else SlateMuted
                                        )
                                        ClassBreakdownRow(
                                            label = "উপস্থিতির হার",
                                            col1 = if (isEntered) AttendanceEngine.formatPercentBn(detail.ratePct.boysPct) else "—",
                                            col2 = if (isEntered) AttendanceEngine.formatPercentBn(detail.ratePct.girlsPct) else "—",
                                            col3 = if (isEntered) AttendanceEngine.formatPercentBn(detail.ratePct.totalPct) else "—",
                                            valueColor = if (isEntered) IndigoOffice else SlateMuted
                                        )
                                    }
                                }

                                if (hasBothModes && conflict != null) {
                                    val sw = conflict.studentWiseCounts ?: AttendanceMetricTriple()
                                    val sm = conflict.summaryCounts ?: AttendanceMetricTriple()
                                    Surface(
                                        color = if (hasErrorState) RoseBg else AmberBg,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (hasErrorState) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = if (hasErrorState) RoseDanger else AmberNotice,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = when {
                                                    conflict.isMismatch ->
                                                        "ত্রুটি (গরমিল): শিক্ষার্থীভিত্তিক (ব:${bn(sw.boys.toString())}, মে:${bn(sw.girls.toString())}) ও দৈনিক মোট (ব:${bn(sm.boys.toString())}, মে:${bn(sm.girls.toString())}) মিলছে না • শিক্ষার্থীভিত্তিক সংরক্ষিত"
                                                    conflict.isSummaryOverridingStudentWise ->
                                                        "ত্রুটি/সতর্কতা: শিক্ষার্থীভিত্তিকের পর দৈনিক মোট দেওয়া হয়েছে (ব:${bn(sm.boys.toString())}, মে:${bn(sm.girls.toString())}) • শিক্ষার্থীভিত্তিক তথ্য সংরক্ষিত"
                                                    else ->
                                                        "সতর্কতা: উভয় মোডের তথ্য সংরক্ষিত (ব:${bn(sw.boys.toString())}, মে:${bn(sw.girls.toString())})"
                                                },
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (hasErrorState) RoseDanger else AmberNotice,
                                                lineHeight = 14.sp
                                            )
                                        }
                                    }
                                }

                                if (detail.absentStudentNames.isNotEmpty()) {
                                    Text(
                                        text = "অনুপস্থিত (${bn(detail.absentStudentNames.size.toString())}): ${detail.absentStudentNames.joinToString(", ")}",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteDetail?.let { d ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDetail = null },
            title = { Text("${d.bucket.labelBn} হাজিরা মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("${snapshot.dateLabelBn} তারিখের ${d.bucket.labelBn} শ্রেণির সংরক্ষিত হাজিরা মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBucket(snapshot.dateIso, d.bucket.id)
                        pendingDeleteDetail = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDetail = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun BreakdownTopMiniStat(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 9.5.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1
            )
            Text(
                text = sub,
                fontSize = 9.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ClassBreakdownRow(
    label: String,
    col1: String,
    col2: String,
    col3: String,
    isHeader: Boolean = false,
    valueColor: Color = SlateText
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = if (isHeader) 10.sp else 11.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Medium,
            color = if (isHeader) SlateMuted else SlateText,
            modifier = Modifier.weight(1.3f)
        )
        Text(
            text = col1,
            fontSize = if (isHeader) 10.sp else 11.5.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.SemiBold,
            color = if (isHeader) SlateMuted else valueColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = col2,
            fontSize = if (isHeader) 10.sp else 11.5.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.SemiBold,
            color = if (isHeader) SlateMuted else valueColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = col3,
            fontSize = if (isHeader) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isHeader) SlateMuted else valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

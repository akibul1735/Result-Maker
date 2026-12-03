@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.MonthlyReturnImportOptions
import com.kgps.result.MonthlyReturnPdfGen
import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.SavedMonthlyReturnSummary
import com.kgps.result.bn
import com.kgps.result.pad2Bn
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val RETURN_PAGE_ASPECT_RATIO =
    MonthlyReturnPdfGen.PAGE_W.toFloat() / MonthlyReturnPdfGen.PAGE_H.toFloat()

private fun clampReturnPanOffset(offset: Offset, scale: Float, size: IntSize): Offset {
    if (scale <= 1.02f || size.width <= 0 || size.height <= 0) return Offset.Zero
    val maxX = (size.width * (scale - 1f)) / 2f + size.width * 0.10f
    val maxY = (size.height * (scale - 1f)) / 2f + size.height * 0.22f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

@Composable
internal fun MonthlyReturnRenderedPage(
    ctx: Context,
    resolved: ResolvedMonthlyReturn,
    pageIndex: Int,
    renderScale: Float,
    modifier: Modifier = Modifier,
    pageAlignment: Alignment = Alignment.Center
) {
    val bmp by produceState<Bitmap?>(
        initialValue = null,
        key1 = resolved,
        key2 = pageIndex,
        key3 = renderScale
    ) {
        value = withContext(Dispatchers.Default) {
            MonthlyReturnPdfGen.renderPageBitmap(
                ctx = ctx,
                resolved = resolved,
                pageIndex = pageIndex,
                scale = renderScale
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = pageAlignment
    ) {
        val availableRatio = if (maxHeight.value > 0f) {
            maxWidth.value / maxHeight.value
        } else {
            RETURN_PAGE_ASPECT_RATIO
        }
        val paperModifier = if (availableRatio > RETURN_PAGE_ASPECT_RATIO) {
            Modifier.fillMaxHeight().aspectRatio(RETURN_PAGE_ASPECT_RATIO)
        } else {
            Modifier.fillMaxWidth().aspectRatio(RETURN_PAGE_ASPECT_RATIO)
        }

        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.9f)),
            shadowElevation = 4.dp,
            shape = RoundedCornerShape(6.dp),
            modifier = paperModifier
        ) {
            val loaded = bmp
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = "মাসিক রিটার্ন পৃষ্ঠা ${bn((pageIndex + 1).toString())}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealPrimary, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
internal fun MonthlyReturnFullscreenPreviewDialog(
    ctx: Context,
    resolved: ResolvedMonthlyReturn,
    initialPageIndex: Int,
    onPageChanged: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val fsPagerState = rememberPagerState(
        initialPage = initialPageIndex.coerceIn(0, 1),
        pageCount = { 2 }
    )
    var fsScale by remember { mutableFloatStateOf(1f) }
    var fsPan by remember { mutableStateOf(Offset.Zero) }
    var fsSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(fsPagerState.currentPage) {
        fsScale = 1f
        fsPan = Offset.Zero
        onPageChanged(fsPagerState.currentPage)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                HorizontalPager(
                    state = fsPagerState,
                    userScrollEnabled = fsScale <= 1.05f,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 60.dp, bottom = 54.dp, start = 8.dp, end = 8.dp)
                        .testTag("monthly_return_fullscreen_pager")
                ) { pageIdx ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onSizeChanged { fsSize = it }
                            .pointerInput(pageIdx) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (fsScale > 1.05f) {
                                            fsScale = 1f
                                            fsPan = Offset.Zero
                                        } else {
                                            fsScale = 2.3f
                                        }
                                    }
                                )
                            }
                            .pointerInput(pageIdx) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val pointerCount = event.changes.count { it.pressed }
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (pointerCount >= 2 || fsScale > 1.02f) {
                                            val nextScale = (fsScale * zoomChange).coerceIn(1f, 4.5f)
                                            fsScale = nextScale
                                            fsPan = clampReturnPanOffset(fsPan + panChange, nextScale, fsSize)
                                            if (pointerCount >= 2 || abs(zoomChange - 1f) > 0.01f || fsScale > 1.02f) {
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MonthlyReturnRenderedPage(
                            ctx = ctx,
                            resolved = resolved,
                            pageIndex = pageIdx,
                            renderScale = 2.4f,
                            modifier = Modifier.graphicsLayer(
                                scaleX = fsScale,
                                scaleY = fsScale,
                                translationX = fsPan.x,
                                translationY = fsPan.y
                            )
                        )
                    }
                }

                // Top Header Bar (Page badge + Close)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        val pageLabel = if (fsPagerState.currentPage == 0) "মূল রিটার্ন" else "হাজিরা ও ফলাফল"
                        Text(
                            text = "পৃষ্ঠা ${bn((fsPagerState.currentPage + 1).toString())}/২ ($pageLabel) · ডাবল ট্যাপে জুম",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                            .testTag("monthly_return_fullscreen_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "ফুল স্ক্রিন বন্ধ করুন", tint = Color.White)
                    }
                }

                // Bottom Page Switch Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                fsPagerState.animateScrollToPage((fsPagerState.currentPage - 1).coerceAtLeast(0))
                            }
                        },
                        enabled = fsPagerState.currentPage > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "আগের পৃষ্ঠা",
                            tint = if (fsPagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }
                    Text(
                        text = "${bn((fsPagerState.currentPage + 1).toString())} / ২",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            scope.launch {
                                fsPagerState.animateScrollToPage((fsPagerState.currentPage + 1).coerceAtMost(1))
                            }
                        },
                        enabled = fsPagerState.currentPage < 1,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "পরের পৃষ্ঠা",
                            tint = if (fsPagerState.currentPage < 1) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MonthlyReturnMonthManagerDialog(
    currentYear: Int,
    currentMonth: Int,
    savedMonths: List<SavedMonthlyReturnSummary>,
    onSwitchMonth: (year: Int, month: Int, copyCurrentBaseline: Boolean) -> Unit,
    onDeleteMonth: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pickYear by remember { mutableIntStateOf(currentYear) }
    var pickMonth by remember { mutableIntStateOf(currentMonth) }
    var copyFromCurrent by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মাস নির্বাচন ও সংরক্ষিত রিটার্ন", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("নতুন বা কাঙ্ক্ষিত মাস বেছে নিন:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (2024..2028).forEach { y ->
                        FilterChip(
                            selected = pickYear == y,
                            onClick = { pickYear = y },
                            label = { Text(bn(y.toString()), fontSize = 11.sp) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RETURN_MONTH_NAMES_BN.forEachIndexed { idx, name ->
                        val m = idx + 1
                        FilterChip(
                            selected = pickMonth == m,
                            onClick = { pickMonth = m },
                            label = { Text(name, fontSize = 10.5.sp) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = copyFromCurrent, onCheckedChange = { copyFromCurrent = it })
                    Text("নতুন মাস হলে বর্তমান মাসের স্থায়ী ও স্কুল তথ্য কপি করবে", fontSize = 11.sp, color = SlateMuted)
                }

                if (savedMonths.isNotEmpty()) {
                    HorizontalDivider(color = SlateOutline)
                    Text("ইতিমধ্যে সংরক্ষিত মাসসমূহ:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Box(modifier = Modifier.fillMaxWidth().height(135.dp)) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(savedMonths, key = { it.monthKey }) { item ->
                                val isCur = item.year == currentYear && item.month == currentMonth
                                Surface(
                                    onClick = { onSwitchMonth(item.year, item.month, false) },
                                    color = if (isCur) TealSoft else SlateBg,
                                    border = BorderStroke(1.dp, if (isCur) TealPrimary else SlateOutline),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${returnMonthNameBn(item.month)}/ ${bn(item.year.toString())}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (isCur) TealDark else SlateText
                                            )
                                            Text(
                                                "শিক্ষক ${pad2Bn(item.teacherCount)} · শিক্ষার্থী ${bn(item.totalStudents.toString())}",
                                                fontSize = 10.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteMonth(item.year, item.month) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, "মুছুন", tint = RoseDanger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSwitchMonth(pickYear, pickMonth, copyFromCurrent) }) {
                Text("এই মাস খুলুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ") }
        }
    )
}

@Composable
internal fun MonthlyReturnAppImportDialog(
    studentCount: Int,
    teacherCount: Int,
    schoolName: String,
    onConfirmImport: (MonthlyReturnImportOptions) -> Unit,
    onDismiss: () -> Unit
) {
    var impSchool by remember { mutableStateOf(true) }
    var impTeachers by remember { mutableStateOf(true) }
    var impStudents by remember { mutableStateOf(true) }
    var impLastExam by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("অ্যাপ থেকে তথ্য আনুন", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    "এটি একমুখী (Read-Only) আমদানি। এখানে আনলেও বা পরিবর্তন করলেও মূল অ্যাপের কোনো ডেটা বদলাবে না।",
                    fontSize = 11.sp,
                    color = TealDark
                )
                ImportOptionCheckRow(
                    checked = impSchool,
                    onCheckedChange = { impSchool = it },
                    title = "বিদ্যালয়ের নাম, উপজেলা ও জেলা",
                    subtitle = schoolName.ifBlank { "অ্যাপ সেটিংস থেকে" }
                )
                ImportOptionCheckRow(
                    checked = impTeachers,
                    onCheckedChange = { impTeachers = it },
                    title = "শিক্ষক তালিকা ও মোবাইল নম্বর",
                    subtitle = "অ্যাপে সংরক্ষিত ${bn(teacherCount.toString())} জন শিক্ষক"
                )
                ImportOptionCheckRow(
                    checked = impStudents,
                    onCheckedChange = { impStudents = it },
                    title = "শ্রেণিভিত্তিক ছাত্র-ছাত্রী ও হিন্দু/বিশেষ সংখ্যা",
                    subtitle = "অ্যাপের মোট ${bn(studentCount.toString())} জন শিক্ষার্থী থেকে"
                )
                ImportOptionCheckRow(
                    checked = impLastExam,
                    onCheckedChange = { impLastExam = it },
                    title = "গত চূড়ান্ত মূল্যায়নের ফলাফল",
                    subtitle = "মূল্যায়িত পাশ-ফেল হিসাব"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmImport(
                        MonthlyReturnImportOptions(
                            importSchoolProfile = impSchool,
                            importTeachers = impTeachers,
                            importStudentCounts = impStudents,
                            importLastFinalResults = impLastExam
                        )
                    )
                }
            ) {
                Text("তথ্য আনুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun ImportOptionCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SlateText)
                Text(subtitle, fontSize = 10.sp, color = SlateMuted)
            }
        }
    }
}

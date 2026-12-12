package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.bn
import com.kgps.result.daysInGregorianMonth
import com.kgps.result.formatBanglaDateKhri
import com.kgps.result.pad2Bn
import com.kgps.result.parseDateTripleOrNull
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Custom Material 3 Bengali-font Calendar Date Picker Dialog.
 * Formats selected date as `০৯/১২/২০২৬ খ্রি.`.
 */
@Composable
fun BengaliDatePickerDialog(
    title: String,
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val bengaliFamily = remember(ctx) {
        try {
            FontFamily(
                Font(assetManager = ctx.assets, path = "fonts/NotoSansBengali-Regular.ttf", weight = FontWeight.Normal),
                Font(assetManager = ctx.assets, path = "fonts/NotoSansBengali-Bold.ttf", weight = FontWeight.Bold)
            )
        } catch (_: Throwable) {
            FontFamily.Default
        }
    }

    val todayCal = remember { Calendar.getInstance() }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayMonth = todayCal.get(Calendar.MONTH) + 1
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

    val parsed = remember(initialValue) { parseDateTripleOrNull(initialValue) }
    var viewYear by remember(initialValue) {
        mutableIntStateOf((parsed?.first ?: todayYear).coerceIn(1940, 2050))
    }
    var viewMonth by remember(initialValue) {
        mutableIntStateOf((parsed?.second ?: todayMonth).coerceIn(1, 12))
    }
    var selectedYear by remember(initialValue) {
        mutableIntStateOf((parsed?.first ?: todayYear).coerceIn(1940, 2050))
    }
    var selectedMonth by remember(initialValue) {
        mutableIntStateOf((parsed?.second ?: todayMonth).coerceIn(1, 12))
    }
    var selectedDay by remember(initialValue) {
        mutableIntStateOf(
            (parsed?.third ?: todayDay).coerceIn(
                1,
                daysInGregorianMonth(
                    (parsed?.first ?: todayYear).coerceIn(1940, 2050),
                    (parsed?.second ?: todayMonth).coerceIn(1, 12)
                )
            )
        )
    }

    var monthDropdownOpen by remember { mutableStateOf(false) }
    var yearDropdownOpen by remember { mutableStateOf(false) }

    val daysCount = remember(viewYear, viewMonth) { daysInGregorianMonth(viewYear, viewMonth) }
    val leadingBlanks = remember(viewYear, viewMonth) {
        val firstDow = GregorianCalendar(viewYear, viewMonth - 1, 1).get(Calendar.DAY_OF_WEEK)
        (firstDow - Calendar.SUNDAY).coerceIn(0, 6)
    }
    val daySlots = remember(daysCount, leadingBlanks) {
        val list = MutableList<Int?>(leadingBlanks) { null }
        for (d in 1..daysCount) list.add(d)
        val rem = list.size % 7
        if (rem != 0) repeat(7 - rem) { list.add(null) }
        list
    }
    val weekdayHeaders = remember { listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি") }
    val yearsList = remember { (2050 downTo 1940).toList() }
    val previewFormatted = formatBanglaDateKhri(selectedYear, selectedMonth, selectedDay)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 12.dp)
                .testTag("bengali_date_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = TealContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = TealDark,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = title.ifBlank { "তারিখ নির্বাচন করুন" },
                                fontFamily = bengaliFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = SlateText
                            )
                            Text(
                                text = previewFormatted,
                                fontFamily = bengaliFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = TealDark,
                                modifier = Modifier.testTag("bengali_date_picker_preview")
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            viewYear = todayYear.coerceIn(1940, 2050)
                            viewMonth = todayMonth
                            selectedYear = todayYear.coerceIn(1940, 2050)
                            selectedMonth = todayMonth
                            selectedDay = todayDay.coerceIn(1, daysInGregorianMonth(selectedYear, selectedMonth))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("bengali_date_picker_today_btn")
                    ) {
                        Text("আজ", fontFamily = bengaliFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TealPrimary)
                    }
                }

                // Month & Year Controls with < and >
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            if (viewMonth > 1) {
                                viewMonth -= 1
                            } else if (viewYear > 1940) {
                                viewYear -= 1
                                viewMonth = 12
                            }
                        },
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের মাস", tint = SlateText)
                        }
                    }

                    // Month Selector
                    Box(modifier = Modifier.weight(1.25f)) {
                        Surface(
                            onClick = { monthDropdownOpen = true },
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = returnMonthNameBn(viewMonth),
                                    fontFamily = bengaliFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = TealDark
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TealDark)
                            }
                        }
                        DropdownMenu(
                            expanded = monthDropdownOpen,
                            onDismissRequest = { monthDropdownOpen = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            RETURN_MONTH_NAMES_BN.forEachIndexed { idx, name ->
                                val mNum = idx + 1
                                val sel = mNum == viewMonth
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = name,
                                            fontFamily = bengaliFamily,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sel) TealDark else SlateText
                                        )
                                    },
                                    onClick = {
                                        viewMonth = mNum
                                        monthDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Year Selector
                    Box(modifier = Modifier.weight(0.95f)) {
                        Surface(
                            onClick = { yearDropdownOpen = true },
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = bn(viewYear.toString()),
                                    fontFamily = bengaliFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = TealDark
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TealDark)
                            }
                        }
                        DropdownMenu(
                            expanded = yearDropdownOpen,
                            onDismissRequest = { yearDropdownOpen = false },
                            modifier = Modifier.heightIn(max = 300.dp)
                        ) {
                            yearsList.forEach { yr ->
                                val sel = yr == viewYear
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = bn(yr.toString()),
                                            fontFamily = bengaliFamily,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sel) TealDark else SlateText
                                        )
                                    },
                                    onClick = {
                                        viewYear = yr
                                        yearDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (viewMonth < 12) {
                                viewMonth += 1
                            } else if (viewYear < 2050) {
                                viewYear += 1
                                viewMonth = 1
                            }
                        },
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের মাস", tint = SlateText)
                        }
                    }
                }

                // Weekday headers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weekdayHeaders.forEachIndexed { idx, label ->
                        val isWeekend = idx == 5 || idx == 6
                        Text(
                            text = label,
                            fontFamily = bengaliFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isWeekend) AmberNotice else SlateMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 7-day calendar grid
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    daySlots.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEachIndexed { colIdx, dayNum ->
                                if (dayNum == null) {
                                    Spacer(Modifier.weight(1f).height(40.dp))
                                } else {
                                    val isSelected = selectedYear == viewYear && selectedMonth == viewMonth && selectedDay == dayNum
                                    val isToday = todayYear == viewYear && todayMonth == viewMonth && todayDay == dayNum
                                    val isWeekend = colIdx == 5 || colIdx == 6
                                    val bg = when {
                                        isSelected -> TealPrimary
                                        isToday -> TealSoft
                                        isWeekend -> AmberNotice.copy(alpha = 0.08f)
                                        else -> SlateBg.copy(alpha = 0.65f)
                                    }
                                    val borderCol = when {
                                        isSelected -> TealDark
                                        isToday -> TealPrimary
                                        isWeekend -> AmberNotice.copy(alpha = 0.35f)
                                        else -> SlateOutline.copy(alpha = 0.8f)
                                    }
                                    val txtCol = when {
                                        isSelected -> Color.White
                                        isToday -> TealDark
                                        isWeekend -> AmberNotice
                                        else -> SlateText
                                    }
                                    Surface(
                                        onClick = {
                                            selectedYear = viewYear
                                            selectedMonth = viewMonth
                                            selectedDay = dayNum
                                        },
                                        color = bg,
                                        border = BorderStroke(if (isSelected || isToday) 1.5.dp else 1.dp, borderCol),
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 40.dp)
                                            .testTag("bengali_date_day_$dayNum")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = pad2Bn(dayNum),
                                                fontFamily = bengaliFamily,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 13.5.sp,
                                                color = txtCol
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Actions row: মুছুন | বাতিল + নিশ্চিত
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            onConfirm("")
                            onDismiss()
                        },
                        modifier = Modifier.testTag("bengali_date_picker_clear_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = SlateMuted)
                        Spacer(Modifier.width(4.dp))
                        Text("মুছুন", fontFamily = bengaliFamily, color = SlateMuted, fontSize = 13.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("বাতিল", fontFamily = bengaliFamily, fontSize = 13.5.sp)
                        }
                        Button(
                            onClick = {
                                onConfirm(previewFormatted)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("bengali_date_picker_confirm_btn")
                        ) {
                            Text("নিশ্চিত", fontFamily = bengaliFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
    }
}

package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.bn
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Calendar

private val BN_MONTHS = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল",
    "মে", "জুন", "জুলাই", "আগস্ট",
    "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

private val BN_WEEKDAYS = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")

private fun daysInGregorianMonth(year: Int, month1Based: Int): Int = when (month1Based) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    else -> 30
}

private fun firstWeekdayIndex(year: Int, month1Based: Int): Int {
    val cal = Calendar.getInstance()
    cal.clear()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, (month1Based - 1).coerceIn(0, 11))
    cal.set(Calendar.DAY_OF_MONTH, 1)
    // Calendar.SUNDAY == 1 -> index 0
    return (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
}

/**
 * Pure-Compose Bengali Calendar Date Picker so Bangla month names, weekdays, and digits
 * render consistently with the app's bundled Bangla font regardless of device locale.
 */
@Composable
fun BengaliDatePickerDialog(
    title: String = "তারিখ নির্বাচন করুন",
    initialDate: SimpleCalendarDate?,
    yearRange: IntRange = 1995..2035,
    onSelectDate: (SimpleCalendarDate) -> Unit,
    onClear: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val today = remember { StudentProfileHelper.todayLocalDate() }
    val seed = initialDate ?: today
    val safeYears = remember(yearRange, seed.year) {
        val minY = minOf(yearRange.first, seed.year)
        val maxY = maxOf(yearRange.last, seed.year)
        (maxY downTo minY).toList()
    }

    var displayYear by remember { mutableIntStateOf(seed.year) }
    var displayMonth by remember { mutableIntStateOf(seed.month) }
    var pickedDate by remember { mutableStateOf(initialDate ?: today) }

    val startOffset = remember(displayYear, displayMonth) { firstWeekdayIndex(displayYear, displayMonth) }
    val daysCount = remember(displayYear, displayMonth) { daysInGregorianMonth(displayYear, displayMonth) }
    val totalCells = remember(startOffset, daysCount) {
        val raw = startOffset + daysCount
        ((raw + 6) / 7) * 7
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .widthIn(max = 390.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Surface(
                    color = TealSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(title, fontSize = 11.sp, color = TealDark, fontWeight = FontWeight.Medium)
                            val monthName = BN_MONTHS[(pickedDate.month - 1).coerceIn(0, 11)]
                            Text(
                                text = "${bn(pickedDate.day.toString())} $monthName, ${bn(pickedDate.year.toString())}",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                        }
                        TextButton(
                            onClick = {
                                pickedDate = today
                                displayYear = today.year
                                displayMonth = today.month
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("আজ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TealPrimary)
                        }
                    }
                }

                // Month & Year Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth <= 1) {
                                displayMonth = 12
                                displayYear -= 1
                            } else {
                                displayMonth -= 1
                            }
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "আগের মাস",
                            tint = SlateText
                        )
                    }
                    CompactOptionDropdown(
                        valueText = BN_MONTHS[(displayMonth - 1).coerceIn(0, 11)],
                        options = (1..12).toList(),
                        isSelected = { it == displayMonth },
                        optionLabel = { BN_MONTHS[it - 1] },
                        onSelect = { displayMonth = it },
                        testTag = "bn_date_picker_month_dropdown",
                        modifier = Modifier.weight(1.15f)
                    )
                    CompactOptionDropdown(
                        valueText = bn(displayYear.toString()),
                        options = safeYears,
                        isSelected = { it == displayYear },
                        optionLabel = { bn(it.toString()) },
                        onSelect = { displayYear = it },
                        testTag = "bn_date_picker_year_dropdown",
                        modifier = Modifier.weight(0.85f)
                    )
                    IconButton(
                        onClick = {
                            if (displayMonth >= 12) {
                                displayMonth = 1
                                displayYear += 1
                            } else {
                                displayMonth += 1
                            }
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "পরের মাস",
                            tint = SlateText
                        )
                    }
                }

                // Weekday Headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    BN_WEEKDAYS.forEachIndexed { idx, dayName ->
                        Text(
                            text = dayName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (idx == 5 || idx == 6) RoseDanger.copy(alpha = 0.85f) else SlateMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Calendar Grid
                val rows = totalCells / 7
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - startOffset + 1
                                if (dayNum !in 1..daysCount) {
                                    Spacer(Modifier.weight(1f).height(44.dp))
                                } else {
                                    val cellDate = SimpleCalendarDate(displayYear, displayMonth, dayNum)
                                    val isSelected = cellDate == pickedDate
                                    val isToday = cellDate == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> TealPrimary
                                                    isToday -> TealSoft
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { pickedDate = cellDate },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = bn(dayNum.toString()),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSelected -> Color.White
                                                isToday -> TealDark
                                                c == 5 || c == 6 -> RoseDanger.copy(alpha = 0.9f)
                                                else -> SlateText
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onClear != null) {
                        TextButton(
                            onClick = {
                                onClear()
                                onDismiss()
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("মুছুন", fontSize = 12.sp, color = RoseDanger)
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("বাতিল", fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = {
                                onSelectDate(pickedDate)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("bn_date_picker_confirm_btn")
                        ) {
                            Text("ঠিক আছে", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Text field that accepts normal typing (Bangla/English digits, `/`, `-`, `.`, space, or 8 digits)
 * AND provides a trailing Calendar icon button opening [BengaliDatePickerDialog].
 */
@Composable
fun BengaliDateTextField(
    label: String,
    value: String,
    enabled: Boolean = true,
    placeholder: String = "১৫/০৩/২০১৯",
    pickerTitle: String = label,
    yearRange: IntRange = 1995..2035,
    testTag: String? = null,
    calendarButtonTestTag: String? = null,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val parsed = remember(value) { StudentProfileHelper.parseDateTriple(value) }
    val showFormatHint = value.isNotBlank() && parsed == null && !isFocused

    OutlinedTextField(
        value = value,
        onValueChange = { if (enabled) onValueChange(it) },
        enabled = enabled,
        singleLine = true,
        isError = showFormatHint,
        label = { Text(label, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text(placeholder, fontSize = 10.5.sp) },
        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = when {
            showFormatHint -> ({
                Text("উদাহরণ: ১৫/০৩/২০১৯ বা 15032019", fontSize = 9.5.sp, color = RoseDanger)
            })
            parsed != null && value.trim() != parsed.toBnDdMmYyyy() -> ({
                Text("তারিখ: ${parsed.toBnDdMmYyyy()}", fontSize = 9.5.sp, color = TealDark)
            })
            else -> null
        },
        trailingIcon = {
            IconButton(
                onClick = { if (enabled) showPicker = true },
                enabled = enabled,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .let { mod ->
                        if (!calendarButtonTestTag.isNullOrBlank()) mod.testTag(calendarButtonTestTag) else mod
                    }
            ) {
                Icon(
                    Icons.Rounded.CalendarMonth,
                    contentDescription = "বাংলা ক্যালেন্ডার খুলুন",
                    tint = if (enabled) TealPrimary else SlateMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { fs ->
                val wasFocused = isFocused
                isFocused = fs.isFocused
                if (wasFocused && !fs.isFocused && parsed != null) {
                    val formatted = parsed.toBnDdMmYyyy()
                    if (value != formatted) onValueChange(formatted)
                }
            }
            .let { mod -> if (!testTag.isNullOrBlank()) mod.testTag(testTag) else mod }
    )

    if (showPicker) {
        BengaliDatePickerDialog(
            title = pickerTitle,
            initialDate = parsed,
            yearRange = yearRange,
            onSelectDate = { picked -> onValueChange(picked.toBnDdMmYyyy()) },
            onClear = if (value.isNotBlank()) ({ onValueChange("") }) else null,
            onDismiss = { showPicker = false }
        )
    }
}

data class AddressPreset(
    val village: String,
    val post: String,
    val union: String,
    val upazila: String,
    val district: String
) {
    fun displaySummary(): String = listOf(village, post, union, upazila, district)
        .filter { it.isNotBlank() }
        .joinToString(", ")
}

data class AddressSuggestions(
    val villages: List<String> = emptyList(),
    val posts: List<String> = emptyList(),
    val unions: List<String> = emptyList(),
    val upazilas: List<String> = emptyList(),
    val districts: List<String> = emptyList(),
    val presets: List<AddressPreset> = emptyList()
)

fun buildAddressSuggestions(students: List<Student>): AddressSuggestions {
    fun topDistinct(values: List<String>): List<String> =
        values.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
            .take(40)

    val presets = students.asSequence()
        .map {
            AddressPreset(
                village = it.village.trim(),
                post = it.post.trim(),
                union = it.union.trim(),
                upazila = it.upazila.trim(),
                district = it.district.trim()
            )
        }
        .filter { it.village.isNotEmpty() || it.post.isNotEmpty() || it.union.isNotEmpty() }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<AddressPreset, Int>> { it.value }.thenBy { it.key.displaySummary() })
        .map { it.key }
        .take(25)

    return AddressSuggestions(
        villages = topDistinct(students.map { it.village }),
        posts = topDistinct(students.map { it.post }),
        unions = topDistinct(students.map { it.union }),
        upazilas = topDistinct(students.map { it.upazila }),
        districts = topDistinct(students.map { it.district }),
        presets = presets
    )
}

/**
 * One-tap dropdown to pick a previously entered complete address from the student database.
 */
@Composable
fun SavedAddressPresetDropdown(
    presets: List<AddressPreset>,
    enabled: Boolean = true,
    testTag: String? = null,
    onSelectPreset: (AddressPreset) -> Unit
) {
    if (presets.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = TealSoft.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, TealContainer),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .let { mod -> if (!testTag.isNullOrBlank()) mod.testTag(testTag) else mod }
                .clickable(enabled = enabled) { expanded = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = TealDark,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "আগের ঠিকানা থেকে বাছুন (${bn(presets.size.toString())}টি)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Rounded.ArrowDropDown,
                    contentDescription = "ঠিকানা সাজেশন খুলুন",
                    tint = TealDark
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 240.dp, max = 340.dp)
                .heightIn(max = 280.dp)
        ) {
            presets.forEach { preset ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = preset.displaySummary(),
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectPreset(preset)
                    }
                )
            }
        }
    }
}

/**
 * Editable text field with a trailing dropdown listing previously entered values from the student database.
 */
@Composable
fun AddressSuggestionTextField(
    label: String,
    value: String,
    suggestions: List<String>,
    enabled: Boolean = true,
    testTag: String? = null,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(suggestions, value) {
        val q = value.trim().lowercase()
        if (q.isEmpty()) suggestions
        else {
            val matches = suggestions.filter { it.lowercase().contains(q) && it.trim() != value.trim() }
            if (matches.isNotEmpty()) matches else suggestions
        }
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = { if (enabled) onValueChange(it) },
            enabled = enabled,
            singleLine = true,
            label = { Text(label, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
            trailingIcon = if (suggestions.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { if (enabled) expanded = !expanded },
                        enabled = enabled,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = "$label সাজেশন দেখুন",
                            tint = if (enabled) TealPrimary else SlateMuted
                        )
                    }
                }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .let { mod -> if (!testTag.isNullOrBlank()) mod.testTag(testTag) else mod }
        )
        if (suggestions.isNotEmpty()) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .widthIn(min = 160.dp, max = 280.dp)
                    .heightIn(max = 240.dp)
            ) {
                filtered.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        onClick = {
                            expanded = false
                            onValueChange(option)
                        }
                    )
                }
            }
        }
    }
}

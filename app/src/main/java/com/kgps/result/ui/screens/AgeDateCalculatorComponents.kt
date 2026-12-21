package com.kgps.result.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AgeCalcNumeralMode
import com.kgps.result.AgeDateCalculatorEngine
import com.kgps.result.Settings
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.SurveyChildRecord
import com.kgps.result.SurveyHousehold
import com.kgps.result.classShortBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal enum class AgeSubjectKind { STUDENT, SURVEY, CUSTOM }

internal data class AgeSubjectSelection(
    val kind: AgeSubjectKind = AgeSubjectKind.CUSTOM,
    val id: String = "",
    val label: String = "",
    val subLabel: String = "",
    val dob: SimpleCalendarDate? = null,
    val missingDob: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AgeDatePickerField(
    label: String,
    date: SimpleCalendarDate,
    numeralMode: AgeCalcNumeralMode,
    accent: Color = TealPrimary,
    testTag: String = "",
    pickedLabel: String? = null,
    onPickStudent: (() -> Unit)? = null,
    studentPickTestTag: String = "",
    onSelect: (SimpleCalendarDate) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }

    Surface(
        onClick = { showPicker = true },
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(accent.copy(alpha = 0.12f), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f).padding(vertical = 3.dp)) {
                val topLine = buildString {
                    append(label)
                    if (!pickedLabel.isNullOrBlank()) {
                        append(" · ")
                        append(pickedLabel)
                    }
                    append(" · ")
                    append(AgeDateCalculatorEngine.weekdayNameBn(date))
                }
                Text(
                    text = topLine,
                    fontSize = 9.5.sp,
                    color = if (!pickedLabel.isNullOrBlank()) accent else SlateMuted,
                    fontWeight = if (!pickedLabel.isNullOrBlank()) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${AgeDateCalculatorEngine.formatDateReadable(date, numeralMode)} (${AgeDateCalculatorEngine.formatDateNumeric(date, numeralMode)})",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onPickStudent != null) {
                IconButton(
                    onClick = onPickStudent,
                    modifier = if (studentPickTestTag.isNotEmpty()) Modifier.testTag(studentPickTestTag) else Modifier
                ) {
                    Icon(
                        Icons.Rounded.PersonSearch,
                        contentDescription = "শিক্ষার্থী বা শিশু বাছুন",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(onClick = { showManual = true }) {
                Icon(Icons.Rounded.Edit, contentDescription = "তারিখ লিখুন", tint = accent, modifier = Modifier.size(16.dp))
            }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toUtcMidnightMillis())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { ms ->
                            onSelect(StudentProfileHelper.utcPickerMillisToDate(ms))
                        }
                        showPicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("নিশ্চিত করুন", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("বাতিল")
                }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showManual) {
        var input by remember { mutableStateOf(AgeDateCalculatorEngine.formatDateNumeric(date, numeralMode)) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showManual = false },
            title = { Text("$label লিখুন", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; err = null },
                        label = { Text("দিন/মাস/বছর (যেমন ১৫/০৩/২০১৬)", fontSize = 11.5.sp) },
                        singleLine = true,
                        isError = err != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err.orEmpty(), color = RoseDanger, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = AgeDateCalculatorEngine.parseFlexibleDate(input)
                        if (parsed == null) {
                            err = "সঠিক তারিখ লিখুন (যেমন ১৫/০৩/২০১৬ বা 15/03/2016)"
                        } else {
                            onSelect(parsed)
                            showManual = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("বসান", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showManual = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
internal fun AgeMetricTile(
    label: String,
    value: String,
    accent: Color = TealDark,
    bg: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f)),
        shape = RoundedCornerShape(9.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(label, fontSize = 9.5.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun AgeCopyShareRow(
    summaryText: String,
    shareTitle: String,
    onShowMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedButton(
            onClick = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText(shareTitle, summaryText))
                onShowMessage("ফলাফল কপি হয়েছে")
            },
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(9.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("age_calc_copy_btn")
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TealDark, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text("কপি করুন", color = TealDark, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1)
        }
        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                    putExtra(Intent.EXTRA_TEXT, summaryText)
                }
                runCatching {
                    ctx.startActivity(Intent.createChooser(intent, shareTitle))
                }.onFailure {
                    onShowMessage("শেয়ার করা যায়নি")
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
            shape = RoundedCornerShape(9.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("age_calc_share_btn")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text("শেয়ার করুন", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1)
        }
    }
}

@Composable
internal fun AgeSmallStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    numeralMode: AgeCalcNumeralMode,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            IconButton(
                enabled = value > min,
                onClick = { onChange((value - 1).coerceIn(min, max)) }
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "$label কমান", tint = if (value > min) TealDark else SlateMuted, modifier = Modifier.size(16.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, fontSize = 9.sp, color = SlateMuted, maxLines = 1)
                Text(
                    text = AgeDateCalculatorEngine.formatNum(value, numeralMode),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateText,
                    maxLines = 1
                )
            }
            IconButton(
                enabled = value < max,
                onClick = { onChange((value + 1).coerceIn(min, max)) }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "$label বাড়ান", tint = if (value < max) TealDark else SlateMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun AgeSubjectPickerDialog(
    title: String,
    students: List<Student>,
    surveyChildren: List<SurveyChildRecord>,
    surveyHouseholds: List<SurveyHousehold>,
    settings: Settings,
    availableClassIds: List<Int>,
    numeralMode: AgeCalcNumeralMode,
    onPick: (AgeSubjectSelection) -> Unit,
    onDismiss: () -> Unit
) {
    var tabSurvey by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var classFilter by remember { mutableStateOf<Int?>(null) }

    val houseById = remember(surveyHouseholds) { surveyHouseholds.associateBy { it.id } }

    val filteredStudents = remember(students, query, classFilter, settings) {
        val q = query.trim().lowercase()
        students.filter { st ->
            (classFilter == null || st.cls == classFilter) &&
                (q.isEmpty() || st.name.lowercase().contains(q) || st.roll.toString().contains(q))
        }
    }
    val filteredSurvey = remember(surveyChildren, query, houseById) {
        val q = query.trim().lowercase()
        surveyChildren.filter { ch ->
            val houseNo = houseById[ch.householdId]?.houseNo.orEmpty()
            q.isEmpty() || ch.name.lowercase().contains(q) || houseNo.contains(q) || ch.fatherName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("age_calc_subject_picker_dialog"),
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateText) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgeSmallTogglePill(
                        label = "শিক্ষার্থী (${AgeDateCalculatorEngine.formatNum(students.size, numeralMode)})",
                        selected = !tabSurvey,
                        selectedColor = TealPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { tabSurvey = false }
                    )
                    AgeSmallTogglePill(
                        label = "জরিপ শিশু (${AgeDateCalculatorEngine.formatNum(surveyChildren.size, numeralMode)})",
                        selected = tabSurvey,
                        selectedColor = IndigoOffice,
                        modifier = Modifier.weight(1f),
                        onClick = { tabSurvey = true }
                    )
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (tabSurvey) "নাম বা খানা নং খুঁজুন" else "নাম বা রোল খুঁজুন", fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!tabSurvey && availableClassIds.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AgeSmallTogglePill("সবাই", classFilter == null, TealPrimary) { classFilter = null }
                        availableClassIds.forEach { cid ->
                            AgeSmallTogglePill(classShortBn(cid, settings), classFilter == cid, TealPrimary) { classFilter = cid }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!tabSurvey) {
                        if (filteredStudents.isEmpty()) {
                            item { Text("কোনো শিক্ষার্থী পাওয়া যায়নি", fontSize = 12.sp, color = SlateMuted, modifier = Modifier.padding(10.dp)) }
                        } else {
                            items(filteredStudents, key = { "st_${it.id}" }) { st ->
                                val parsed = AgeDateCalculatorEngine.parseFlexibleDate(StudentProfileHelper.resolveDob(st, settings))
                                val sub = "${classShortBn(st.cls, settings)} · রোল ${AgeDateCalculatorEngine.formatNum(st.roll, numeralMode)}"
                                AgePickerRowCard(
                                    name = st.name.ifBlank { "নামহীন" },
                                    sub = sub,
                                    dobLabel = parsed?.let { AgeDateCalculatorEngine.formatDateNumeric(it, numeralMode) },
                                    accent = TealPrimary,
                                    onClick = {
                                        onPick(AgeSubjectSelection(AgeSubjectKind.STUDENT, st.id, st.name.ifBlank { "নামহীন" }, sub, parsed, parsed == null))
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    } else {
                        if (filteredSurvey.isEmpty()) {
                            item { Text("শিশু জরিপে কোনো রেকর্ড পাওয়া যায়নি", fontSize = 12.sp, color = SlateMuted, modifier = Modifier.padding(10.dp)) }
                        } else {
                            items(filteredSurvey, key = { "sv_${it.id}" }) { ch ->
                                val parsed = AgeDateCalculatorEngine.parseFlexibleDate(ch.dob)
                                val houseNo = houseById[ch.householdId]?.houseNo.orEmpty()
                                val sub = buildList {
                                    if (houseNo.isNotBlank()) add("খানা ${AgeDateCalculatorEngine.formatDigits(houseNo, numeralMode)}")
                                    if (ch.fatherName.isNotBlank()) add("পিতা: ${ch.fatherName}")
                                }.joinToString(" · ").ifBlank { "জরিপ শিশু" }
                                AgePickerRowCard(
                                    name = ch.name.ifBlank { "নামহীন" },
                                    sub = sub,
                                    dobLabel = parsed?.let { AgeDateCalculatorEngine.formatDateNumeric(it, numeralMode) },
                                    accent = IndigoOffice,
                                    onClick = {
                                        onPick(AgeSubjectSelection(AgeSubjectKind.SURVEY, ch.id, ch.name.ifBlank { "নামহীন" }, sub, parsed, parsed == null))
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("বন্ধ করুন")
            }
        }
    )
}

@Composable
private fun AgePickerRowCard(
    name: String,
    sub: String,
    dobLabel: String?,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = if (dobLabel != null) accent else SlateMuted, modifier = Modifier.size(16.dp))
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, fontSize = 10.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(color = if (dobLabel != null) EmeraldSoft else AmberBg, shape = RoundedCornerShape(999.dp)) {
                Text(
                    text = dobLabel ?: "তারিখ নেই",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dobLabel != null) EmeraldGrade else AmberNotice,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
internal fun AgeSmallTogglePill(
    label: String,
    selected: Boolean,
    selectedColor: Color = TealPrimary,
    modifier: Modifier = Modifier,
    testTag: String = "",
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .clickable(onClick = onClick)
    ) {
        Surface(
            color = if (selected) selectedColor else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (selected) selectedColor else SlateOutline),
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
internal fun AgeChipRow(
    items: List<Pair<String, () -> Unit>>,
    accent: Color = TealDark,
    bg: Color = TealSoft
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items.forEach { (label, onClick) ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onClick)
            ) {
                Surface(
                    color = bg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

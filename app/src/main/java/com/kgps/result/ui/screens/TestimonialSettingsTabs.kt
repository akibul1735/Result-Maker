@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.CornerAcademicDisplayStyle
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.SeatPlanNumeralMode
import com.kgps.result.SeatPlanRollOrder
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.TestimonialAssetSlot
import com.kgps.result.TestimonialBodyPreset
import com.kgps.result.TestimonialBorderStyle
import com.kgps.result.TestimonialConfig
import com.kgps.result.TestimonialCustomAssets
import com.kgps.result.TestimonialLayoutTemplate
import com.kgps.result.TestimonialPageSize
import com.kgps.result.TestimonialPlanner
import com.kgps.result.TestimonialSelectionMode
import com.kgps.result.TestimonialSerialMode
import com.kgps.result.TestimonialSideDesignMode
import com.kgps.result.TestimonialType
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun formatTestimonialInchesBn(inches: Float): String {
    val scaled100 = inches * 100f
    val raw = if (abs(scaled100 - scaled100.roundToInt()) > 0.08f) {
        String.format(Locale.US, "%.3f", inches)
    } else {
        String.format(Locale.US, "%.2f", inches)
    }
    return "${bn(raw)}\""
}

private fun formatTestimonialFontPtBn(pt: Float): String {
    val rounded = (pt * 10f).roundToInt() / 10f
    val raw = if (abs(rounded - rounded.roundToInt()) < 0.05f) {
        rounded.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
    return "${bn(raw)}pt"
}

@Composable
internal fun TestimonialClassAndRollTab(
    config: TestimonialConfig,
    settings: Settings,
    allowedClasses: List<Int>,
    allAllowedStudents: List<Student>,
    countByClass: Map<Int, Int>,
    rollFromText: String,
    rollToText: String,
    missingInfoCount: Int,
    selectedStudentsCount: Int,
    onSelectClasses: (selectedClasses: List<Int>, primaryClass: Int) -> Unit,
    onUpdateConfig: (TestimonialConfig) -> Unit,
    onRollFromChange: (String) -> Unit,
    onRollToChange: (String) -> Unit,
    onOpenStudentInfoEditor: () -> Unit
) {
    val selectedSet = config.resolvedSelectedClasses.toSet()
    val allSelected = allowedClasses.isNotEmpty() && allowedClasses.all { it in selectedSet }
    var showSinglePickerDialog by remember { mutableStateOf(false) }

    AdmitSectionGroupCard(title = "তৈরির ধরন (একজন / তালিকা / ফাঁকা)") {
        AdmitSegmentedOptionBar(
            items = TestimonialSelectionMode.entries.map { it to it.labelBn },
            selected = config.selectionMode,
            onSelect = { nextMode ->
                when (nextMode) {
                    TestimonialSelectionMode.ALL_IN_RANGE -> {
                        onUpdateConfig(config.copy(selectionMode = nextMode))
                    }
                    TestimonialSelectionMode.SINGLE_STUDENT -> {
                        val existing = allAllowedStudents.firstOrNull { it.id == config.singleStudentId }
                        val fallback = existing
                            ?: allAllowedStudents.firstOrNull { it.cls == config.selectedClass }
                            ?: allAllowedStudents.firstOrNull()
                        onUpdateConfig(
                            config.copy(
                                selectionMode = nextMode,
                                singleStudentId = fallback?.id.orEmpty(),
                                selectedClass = fallback?.cls ?: config.selectedClass
                            )
                        )
                    }
                    TestimonialSelectionMode.BLANK_ONLY -> {
                        onUpdateConfig(
                            config.copy(
                                selectionMode = nextMode,
                                extraBlankCount = config.extraBlankCount.coerceAtLeast(1)
                            )
                        )
                    }
                }
            },
            tagPrefix = "testimonial_sel_mode"
        )
    }

    when (config.selectionMode) {
        TestimonialSelectionMode.SINGLE_STUDENT -> {
            val selectedStudent = allAllowedStudents.firstOrNull { it.id == config.singleStudentId }
                ?: allAllowedStudents.firstOrNull { it.cls == config.selectedClass }
                ?: allAllowedStudents.firstOrNull()

            AdmitSectionGroupCard(title = "একজন শিক্ষার্থী নির্বাচন") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (selectedStudent != null) {
                                Text(
                                    text = selectedStudent.name.ifBlank { "(নাম নেই)" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${classShortBn(selectedStudent.cls, settings)} শ্রেণি · রোল ${bn(selectedStudent.roll.toString().padStart(2, '0'))}" +
                                        if (selectedStudent.guardian.isNotBlank()) " · পিতা: ${selectedStudent.guardian}" else "",
                                    fontSize = 10.sp,
                                    color = SlateMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "কোনো শিক্ষার্থী পাওয়া যায়নি",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateMuted
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showSinglePickerDialog = true },
                            enabled = allAllowedStudents.isNotEmpty(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 40.dp).testTag("testimonial_single_pick_btn")
                        ) {
                            Icon(Icons.Rounded.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("বাছাই করুন", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("অতিরিক্ত ফাঁকা ফর্ম", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                        Text("চাইলে সাথে খালি প্রশংসাপত্রও যোগ করুন", fontSize = 9.5.sp, color = SlateMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            IconButton(
                                onClick = { onUpdateConfig(config.copy(extraBlankCount = (config.extraBlankCount - 1).coerceAtLeast(0))) },
                                enabled = config.extraBlankCount > 0,
                                modifier = Modifier.size(34.dp).testTag("testimonial_blank_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "কমান", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            bn(config.extraBlankCount.toString()),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TealDark
                        )
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            IconButton(
                                onClick = { onUpdateConfig(config.copy(extraBlankCount = (config.extraBlankCount + 1).coerceAtMost(100))) },
                                modifier = Modifier.size(34.dp).testTag("testimonial_blank_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            if (selectedStudent != null) {
                Surface(
                    color = if (missingInfoCount > 0) AmberBg else TealSoft,
                    border = BorderStroke(1.dp, if (missingInfoCount > 0) AmberBorder else TealPrimary.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (missingInfoCount > 0) {
                                    "এই শিক্ষার্থীর পিতা/মাতা বা জন্মতারিখ বাকি আছে"
                                } else {
                                    "শিক্ষার্থীর তথ্য প্রস্তুত আছে"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (missingInfoCount > 0) AmberNotice else TealDark
                            )
                            Text(
                                text = "সরাসরি পিতার নাম, মাতার নাম ও জন্মতারিখ পূরণ বা সংশোধন করুন",
                                fontSize = 9.5.sp,
                                color = SlateMuted
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenStudentInfoEditor,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 38.dp).testTag("testimonial_edit_students_info_btn")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("তথ্য পূরণ", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        TestimonialSelectionMode.BLANK_ONLY -> {
            AdmitSectionGroupCard(title = "ফাঁকা প্রশংসাপত্র সেটিংস") {
                val blankCount = config.extraBlankCount.coerceIn(1, 100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ফাঁকা প্রশংসাপত্র সংখ্যা", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SlateText)
                        Text("নাম, রোল ও অন্যান্য ঘর হাতে লেখার জন্য খালি থাকবে", fontSize = 9.5.sp, color = SlateMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            IconButton(
                                onClick = { onUpdateConfig(config.copy(extraBlankCount = (blankCount - 1).coerceAtLeast(1))) },
                                enabled = blankCount > 1,
                                modifier = Modifier.size(36.dp).testTag("testimonial_blank_only_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "কমান", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            bn(blankCount.toString()),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TealDark
                        )
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            IconButton(
                                onClick = { onUpdateConfig(config.copy(extraBlankCount = (blankCount + 1).coerceAtMost(100))) },
                                modifier = Modifier.size(36.dp).testTag("testimonial_blank_only_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (allowedClasses.size > 1) {
                    Text("প্রযোজ্য শ্রেণি (অফিস কপির জন্য)", fontSize = 10.sp, color = SlateMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        allowedClasses.forEach { c ->
                            val isSel = config.selectedClass == c
                            Surface(
                                onClick = { onSelectClasses(listOf(c), c) },
                                color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.heightIn(min = 32.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = classShortBn(c, settings),
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color.White else SlateText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        TestimonialSelectionMode.ALL_IN_RANGE -> {
            AdmitSectionGroupCard(title = "শ্রেণি নির্বাচন (এক বা একাধিক)") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (allowedClasses.size > 1) {
                        Surface(
                            onClick = {
                                val next = if (allSelected) {
                                    listOf(config.selectedClass.takeIf { it in allowedClasses } ?: allowedClasses.first())
                                } else {
                                    allowedClasses
                                }
                                onSelectClasses(next, next.first())
                            },
                            color = if (allSelected) TealPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (allSelected) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.heightIn(min = 32.dp).testTag("testimonial_cls_all")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (allSelected) "সব ✓" else "সব শ্রেণি",
                                    fontSize = 10.5.sp,
                                    fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (allSelected) Color.White else SlateText
                                )
                            }
                        }
                    }
                    allowedClasses.forEach { c ->
                        val isSel = c in selectedSet
                        val count = countByClass[c] ?: 0
                        Surface(
                            onClick = {
                                val next = if (isSel) {
                                    if (selectedSet.size > 1) (selectedSet - c).toList() else selectedSet.toList()
                                } else {
                                    (selectedSet + c).toList()
                                }
                                val ordered = allowedClasses.filter { it in next }.ifEmpty { next }
                                val nextPrimary = if (config.selectedClass in ordered) config.selectedClass else ordered.first()
                                onSelectClasses(ordered, nextPrimary)
                            },
                            color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.heightIn(min = 32.dp).testTag("testimonial_cls_$c")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${classShortBn(c, settings)} (${bn(count.toString())})",
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) Color.White else SlateText
                                )
                            }
                        }
                    }
                }
            }

            AdmitSectionGroupCard(title = "রোল ক্রম ও পরিসর") {
                AdmitSegmentedOptionBar(
                    items = listOf(
                        SeatPlanRollOrder.ASCENDING to "রোল ছোট → বড়",
                        SeatPlanRollOrder.DESCENDING to "রোল বড় → ছোট"
                    ),
                    selected = config.rollOrder,
                    onSelect = { onUpdateConfig(config.copy(rollOrder = it)) },
                    tagPrefix = "testimonial_order"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdmitCompactTextInput(
                        label = "শুরু রোল",
                        value = rollFromText,
                        onValueChange = onRollFromChange,
                        placeholder = "যেমন: ১",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                        testTag = "testimonial_roll_from"
                    )
                    AdmitCompactTextInput(
                        label = "শেষ রোল",
                        value = rollToText,
                        onValueChange = onRollToChange,
                        placeholder = "সব",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                        testTag = "testimonial_roll_to"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("অতিরিক্ত ফাঁকা ফর্ম", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                        Text("হাতে লেখার জন্য খালি প্রশংসাপত্র যোগ", fontSize = 9.5.sp, color = SlateMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            IconButton(
                                onClick = { onUpdateConfig(config.copy(extraBlankCount = (config.extraBlankCount - 1).coerceAtLeast(0))) },
                                enabled = config.extraBlankCount > 0,
                                modifier = Modifier.size(34.dp).testTag("testimonial_blank_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "কমান", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            bn(config.extraBlankCount.toString()),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TealDark
                        )
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            IconButton(
                                onClick = { onUpdateConfig(config.copy(extraBlankCount = (config.extraBlankCount + 1).coerceAtMost(100))) },
                                modifier = Modifier.size(34.dp).testTag("testimonial_blank_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", tint = SlateText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Surface(
                color = if (missingInfoCount > 0) AmberBg else TealSoft,
                border = BorderStroke(1.dp, if (missingInfoCount > 0) AmberBorder else TealPrimary.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (missingInfoCount > 0) {
                                "${bn(missingInfoCount.toString())} জন শিক্ষার্থীর পিতা/মাতা বা জন্মতারিখ বাকি আছে"
                            } else {
                                "নির্বাচিত ${bn(selectedStudentsCount.toString())} জন শিক্ষার্থীর তথ্য প্রস্তুত"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (missingInfoCount > 0) AmberNotice else TealDark
                        )
                        Text(
                            text = "সরাসরি এখান থেকেই শিক্ষার্থীর পিতার নাম, মাতার নাম ও জন্মতারিখ পূরণ বা সংশোধন করুন",
                            fontSize = 9.5.sp,
                            color = SlateMuted
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenStudentInfoEditor,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 38.dp).testTag("testimonial_edit_students_info_btn")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("তথ্য পূরণ", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showSinglePickerDialog) {
        TestimonialSingleStudentPickerDialog(
            students = allAllowedStudents,
            settings = settings,
            allowedClasses = allowedClasses,
            selectedStudentId = config.singleStudentId,
            onSelect = { st ->
                onUpdateConfig(
                    config.copy(
                        selectionMode = TestimonialSelectionMode.SINGLE_STUDENT,
                        singleStudentId = st.id,
                        selectedClass = st.cls
                    )
                )
                showSinglePickerDialog = false
            },
            onDismiss = { showSinglePickerDialog = false }
        )
    }
}

@Composable
private fun TestimonialSingleStudentPickerDialog(
    students: List<Student>,
    settings: Settings,
    allowedClasses: List<Int>,
    selectedStudentId: String,
    onSelect: (Student) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var classFilter by remember { mutableStateOf<Int?>(null) }

    val filtered = remember(students, searchQuery, classFilter, settings) {
        val q = fromBn(searchQuery.trim().lowercase())
        students.filter { st ->
            val matchClass = classFilter == null || st.cls == classFilter
            if (!matchClass) return@filter false
            if (q.isBlank()) return@filter true
            val rollStr = st.roll.toString()
            val clsLabel = classShortBn(st.cls, settings).lowercase()
            st.name.lowercase().contains(q) ||
                st.guardian.lowercase().contains(q) ||
                rollStr.contains(q) ||
                clsLabel.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("শিক্ষার্থী বাছাই করুন", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("নাম বা রোল দিয়ে খুঁজুন...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("testimonial_single_search_input")
                )
                if (allowedClasses.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = { classFilter = null },
                            color = if (classFilter == null) TealPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (classFilter == null) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                "সব",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (classFilter == null) Color.White else SlateText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        allowedClasses.forEach { c ->
                            val active = classFilter == c
                            Surface(
                                onClick = { classFilter = if (active) null else c },
                                color = if (active) TealPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(
                                    classShortBn(c, settings),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else SlateText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(filtered, key = { it.id }) { st ->
                        val isSel = st.id == selectedStudentId
                        Surface(
                            onClick = { onSelect(st) },
                            color = if (isSel) TealSoft else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth().testTag("testimonial_single_item_${st.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = if (isSel) TealPrimary else SlateBg,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = bn(st.roll.toString().padStart(2, '0')),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) Color.White else SlateText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = st.name.ifBlank { "(নাম নেই)" },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${classShortBn(st.cls, settings)} শ্রেণি" +
                                            if (st.guardian.isNotBlank()) " · পিতা: ${st.guardian}" else "",
                                        fontSize = 10.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSel) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "নির্বাচিত",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                "কোনো শিক্ষার্থী মেলেনি",
                                fontSize = 12.sp,
                                color = SlateMuted,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}

@Composable
internal fun TestimonialContentAndBodyTab(
    config: TestimonialConfig,
    settings: Settings,
    onUpdateConfig: (TestimonialConfig) -> Unit,
    onSwitchTestimonialType: (TestimonialType) -> Unit
) {
    AdmitSectionGroupCard(title = "ধরন ও শিরোনাম") {
        AdmitSegmentedOptionBar(
            items = TestimonialType.entries.map { it to it.labelBn },
            selected = config.testimonialType,
            onSelect = onSwitchTestimonialType,
            tagPrefix = "testimonial_type"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AdmitCompactTextInput(
                label = "ব্যানার শিরোনাম (ঐচ্ছিক)",
                value = config.customBannerTitle,
                onValueChange = { onUpdateConfig(config.copy(customBannerTitle = it)) },
                placeholder = config.testimonialType.defaultBannerTitle.replace("\n", " "),
                modifier = Modifier.weight(1.1f),
                testTag = "testimonial_banner_title_input"
            )
            AdmitCompactTextInput(
                label = "শিক্ষাবর্ষ",
                value = config.sessionYear,
                onValueChange = { onUpdateConfig(config.copy(sessionYear = it)) },
                placeholder = settings.year.ifBlank { "২০২৬" },
                modifier = Modifier.weight(0.9f),
                testTag = "testimonial_session_year_input"
            )
        }
        AdmitCompactSwitchRow(
            label = "বাম পাশে অফিস কপি (মুড়ি অংশ) যুক্ত করুন",
            checked = config.showCounterfoil,
            onCheckedChange = { onUpdateConfig(config.copy(showCounterfoil = it)) },
            testTag = "testimonial_content_opt_counterfoil"
        )
    }

    AdmitSectionGroupCard(title = "সিরিয়াল নম্বর ও ইস্যু তারিখ") {
        AdmitCompactPickerBox(
            label = "সিরিয়াল নম্বর ধরন",
            valueText = config.serialMode.labelBn,
            options = TestimonialSerialMode.entries,
            selectedValue = config.serialMode,
            optionLabel = { it.labelBn },
            onSelect = { onUpdateConfig(config.copy(serialMode = it)) },
            testTag = "testimonial_serial_mode_picker"
        )
        if (config.serialMode == TestimonialSerialMode.SESSION_CLASS_ROLL) {
            val previewSession = TestimonialPlanner.resolvedSessionYear(config, settings)
            val previewSerial = TestimonialPlanner.resolveSerial(
                indexZeroBased = 0,
                roll = 1,
                cfg = config,
                cls = config.selectedClass,
                sessionYear = previewSession
            )
            Text(
                text = "স্বয়ংক্রিয় ফরম্যাট: সেশন + শ্রেণি + রোল (যেমন: ${previewSession} সেশন, ${classShortBn(config.selectedClass, settings)} শ্রেণি, রোল ০১ = ${previewSerial})",
                fontSize = 10.sp,
                color = TealDark
            )
        } else if (config.serialMode != TestimonialSerialMode.BLANK) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdmitCompactTextInput(
                    label = if (config.serialMode == TestimonialSerialMode.BASE_PLUS_ROLL) "সিরিয়াল Prefix (যার পরে রোল বসবে)" else "শুরুর সিরিয়াল নম্বর",
                    value = config.serialStartOrPrefix,
                    onValueChange = { onUpdateConfig(config.copy(serialStartOrPrefix = it)) },
                    placeholder = if (config.serialMode == TestimonialSerialMode.BASE_PLUS_ROLL) "২০২৬৫" else "২০২৬০০১",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_serial_base_input"
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdmitCompactTextInput(
                label = "ইস্যু ডেট / তারিখ (ফাঁকা থাকলে আজকের তারিখ)",
                value = config.issueDate,
                onValueChange = { onUpdateConfig(config.copy(issueDate = it)) },
                placeholder = TestimonialPlanner.todayBanglaDateString(config.numeralMode),
                modifier = Modifier.weight(1f),
                testTag = "testimonial_issue_date_input"
            )
            OutlinedButton(
                onClick = {
                    onUpdateConfig(
                        config.copy(issueDate = TestimonialPlanner.todayBanglaDateString(config.numeralMode))
                    )
                },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 38.dp).testTag("testimonial_today_date_btn")
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("আজকের", fontSize = 10.5.sp)
            }
        }
        AdmitCompactSwitchRow(
            label = "ব্যানারের নিচে সিরিয়াল ও তারিখ দেখান",
            checked = config.showTopMetaRow,
            onCheckedChange = { onUpdateConfig(config.copy(showTopMetaRow = it)) },
            testTag = "testimonial_opt_top_meta_row"
        )
    }

    AdmitCollapsibleGroupCard(
        title = "মূল বক্তব্য ও সমাপনী লাইন",
        summary = config.bodyPreset.labelBn,
        icon = Icons.Rounded.Description,
        initiallyExpanded = true,
        testTag = "testimonial_grp_body"
    ) {
        AdmitCompactPickerBox(
            label = "বক্তব্যের ধরন",
            valueText = config.bodyPreset.labelBn,
            options = TestimonialBodyPreset.entries,
            selectedValue = config.bodyPreset,
            optionLabel = { it.labelBn },
            onSelect = { preset ->
                onUpdateConfig(
                    config.copy(
                        bodyPreset = preset,
                        customBodyTemplate = if (preset == TestimonialBodyPreset.CUSTOM && config.customBodyTemplate.isBlank()) {
                            preset.bodyTemplate
                        } else {
                            config.customBodyTemplate
                        }
                    )
                )
            },
            testTag = "testimonial_body_preset_picker"
        )
        if (config.bodyPreset == TestimonialBodyPreset.CUSTOM) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "কাস্টম বক্তব্য (ট্যাগ: {{NAME}}, {{FATHER}}, {{MOTHER}}, {{GUARDIAN}}, {{DOB}}, {{ROLL}}, {{YEAR}}, {{CLASS}})",
                        fontSize = 9.sp,
                        color = SlateMuted
                    )
                    BasicTextField(
                        value = config.customBodyTemplate,
                        onValueChange = { onUpdateConfig(config.copy(customBodyTemplate = it)) },
                        textStyle = TextStyle(fontSize = 11.5.sp, color = SlateText, lineHeight = 16.sp),
                        cursorBrush = SolidColor(TealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 66.dp)
                            .testTag("testimonial_custom_body_input")
                    )
                }
            }
        }
        AdmitCompactTextInput(
            label = "সমাপনী লাইন (ঐচ্ছিক)",
            value = config.customClosingLine,
            onValueChange = { onUpdateConfig(config.copy(customClosingLine = it)) },
            placeholder = config.bodyPreset.defaultClosing,
            testTag = "testimonial_closing_line_input"
        )
        if (config.layoutTemplate.isClassic) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    AdmitCompactSliderControl(
                        label = "মূল বক্তব্য উপরে ↔ নিচে (গ্যাপ)",
                        value = config.safeBodyTopGapPt,
                        defaultValue = if (config.isCompletionMode) 36f else 52f,
                        valueRange = 22f..130f,
                        snapStep = 1f,
                        resetThreshold = 0.5f,
                        onValueChange = { onUpdateConfig(config.copy(bodyTopGapPt = it)) },
                        sliderTestTag = "testimonial_body_top_gap_slider",
                        resetTestTag = "testimonial_body_top_gap_reset"
                    )
                }
            }
        }
    }
}

private val TESTIMONIAL_SIDE_SIZE_OPTIONS = listOf(64f, 76f, 88f, 104f, 120f, 140f)

@Composable
internal fun TestimonialSchoolAndSignTab(
    config: TestimonialConfig,
    settings: Settings,
    signatureBitmap: Bitmap?,
    customAssets: TestimonialCustomAssets,
    isAdmin: Boolean = true,
    onSaveClassTeacher: ((clsId: Int, teacherName: String) -> Unit)? = null,
    onUpdateConfig: (TestimonialConfig) -> Unit,
    onCaptureSignatureFromCamera: () -> Unit = {},
    onPickSignatureFromGallery: () -> Unit,
    onPickSignatureFromFiles: () -> Unit,
    onClearSignature: () -> Unit,
    onCaptureCustomAssetFromCamera: (TestimonialAssetSlot) -> Unit = {},
    onPickCustomAssetFromGallery: (TestimonialAssetSlot) -> Unit,
    onPickCustomAssetFromFiles: (TestimonialAssetSlot) -> Unit,
    onClearCustomAsset: (TestimonialAssetSlot) -> Unit,
    signatureVersion: Int = 0,
    onOpenSignatureHub: () -> Unit = {}
) {
    val ctx = LocalContext.current
    AdmitCollapsibleGroupCard(
        title = "বিদ্যালয় ও সরকারি শিরোনাম",
        summary = TestimonialPlanner.resolvedSchoolName(config, settings),
        icon = Icons.Rounded.School,
        initiallyExpanded = true,
        testTag = "testimonial_grp_school"
    ) {
        AdmitCompactTextInput(
            label = "বিদ্যালয়ের নাম (ফাঁকা রাখলে সেটিংস থেকে নেবে)",
            value = config.customSchoolName,
            onValueChange = { onUpdateConfig(config.copy(customSchoolName = it)) },
            placeholder = settings.school.ifBlank { "বিদ্যালয়ের নাম" },
            testTag = "testimonial_school_name_input"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            AdmitCompactTextInput(
                label = "ঠিকানা (উপজেলা ও জেলা)",
                value = config.customSchoolAddress,
                onValueChange = { onUpdateConfig(config.copy(customSchoolAddress = it)) },
                placeholder = settings.schoolAddress.ifBlank { "উপজেলা: আলফাডাঙ্গা, জেলা: ফরিদপুর।" },
                modifier = Modifier.weight(1.3f),
                testTag = "testimonial_school_addr_input"
            )
            AdmitCompactTextInput(
                label = "স্থাপিত (ঐচ্ছিক)",
                value = config.establishedYear,
                onValueChange = { onUpdateConfig(config.copy(establishedYear = it)) },
                placeholder = "১৯৭৩",
                modifier = Modifier.weight(0.7f),
                testTag = "testimonial_estd_input"
            )
        }
        AdmitCompactTextInput(
            label = "নিচের স্কুলের ঠিকানা / স্থান (ঐচ্ছিক)",
            value = config.customSignPlace,
            onValueChange = { onUpdateConfig(config.copy(customSignPlace = it)) },
            placeholder = "উপজেলা, জেলা।",
            testTag = "testimonial_sign_place_input"
        )
        AdmitCompactSwitchRow(
            label = "সরকারি শিরোনাম (গণপ্রজাতন্ত্রী বাংলাদেশ সরকার...)",
            checked = config.showGovtHeader,
            onCheckedChange = { onUpdateConfig(config.copy(showGovtHeader = it)) },
            testTag = "testimonial_opt_govt_header"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            AdmitCompactTogglePill(
                label = "সরকারি সিল",
                checked = config.showGovtSeal,
                onCheckedChange = { onUpdateConfig(config.copy(showGovtSeal = it)) },
                modifier = Modifier.weight(1f),
                testTag = "testimonial_opt_govt_seal"
            )
            AdmitCompactTogglePill(
                label = "DPE লোগো",
                checked = config.showDpeLogo,
                onCheckedChange = { onUpdateConfig(config.copy(showDpeLogo = it)) },
                modifier = Modifier.weight(1f),
                testTag = "testimonial_opt_dpe_logo"
            )
            AdmitCompactTogglePill(
                label = "জলছাপ",
                checked = config.showWatermark,
                onCheckedChange = { onUpdateConfig(config.copy(showWatermark = it)) },
                modifier = Modifier.weight(1f),
                testTag = "testimonial_opt_watermark"
            )
        }
    }

    val uploadedLogoCount = listOfNotNull(
        customAssets.leftLogo,
        customAssets.rightLogo,
        customAssets.watermarkLogo
    ).size
    AdmitCollapsibleGroupCard(
        title = "কাস্টম লোগো ও জলছাপ আপলোড",
        summary = if (uploadedLogoCount > 0) "${bn(uploadedLogoCount.toString())}টি আপলোড" else "ডিফল্ট সিল ও লোগো",
        icon = Icons.Rounded.Image,
        initiallyExpanded = false,
        testTag = "testimonial_grp_custom_logos"
    ) {
        Text(
            text = "চাইলে সরকারি সিল, DPE বা নিজস্ব বিদ্যালয়ের লোগো এবং জলছাপের ছবি আলাদাভাবে আপলোড করতে পারেন।",
            fontSize = 10.sp,
            color = SlateMuted
        )
        TestimonialCustomAssetSlotCard(
            slot = TestimonialAssetSlot.LEFT_LOGO,
            subtitle = "ফাঁকা রাখলে সরকারি সিল দেখাবে",
            bitmap = customAssets.leftLogo,
            onCaptureCamera = { onCaptureCustomAssetFromCamera(TestimonialAssetSlot.LEFT_LOGO) },
            onPickGallery = { onPickCustomAssetFromGallery(TestimonialAssetSlot.LEFT_LOGO) },
            onPickFile = { onPickCustomAssetFromFiles(TestimonialAssetSlot.LEFT_LOGO) },
            onClear = { onClearCustomAsset(TestimonialAssetSlot.LEFT_LOGO) }
        )
        TestimonialCustomAssetSlotCard(
            slot = TestimonialAssetSlot.RIGHT_LOGO,
            subtitle = "ফাঁকা রাখলে প্রাথমিক শিক্ষা অধিদপ্তরের লোগো দেখাবে",
            bitmap = customAssets.rightLogo,
            onCaptureCamera = { onCaptureCustomAssetFromCamera(TestimonialAssetSlot.RIGHT_LOGO) },
            onPickGallery = { onPickCustomAssetFromGallery(TestimonialAssetSlot.RIGHT_LOGO) },
            onPickFile = { onPickCustomAssetFromFiles(TestimonialAssetSlot.RIGHT_LOGO) },
            onClear = { onClearCustomAsset(TestimonialAssetSlot.RIGHT_LOGO) }
        )
        TestimonialCustomAssetSlotCard(
            slot = TestimonialAssetSlot.WATERMARK,
            subtitle = "সাদা ব্যাকগ্রাউন্ড স্বয়ংক্রিয়ভাবে স্বচ্ছ হবে",
            bitmap = customAssets.watermarkLogo,
            onCaptureCamera = { onCaptureCustomAssetFromCamera(TestimonialAssetSlot.WATERMARK) },
            onPickGallery = { onPickCustomAssetFromGallery(TestimonialAssetSlot.WATERMARK) },
            onPickFile = { onPickCustomAssetFromFiles(TestimonialAssetSlot.WATERMARK) },
            onClear = { onClearCustomAsset(TestimonialAssetSlot.WATERMARK) }
        )
        if (customAssets.watermarkLogo == null && customAssets.rightLogo != null) {
            AdmitCompactSwitchRow(
                label = "ডান লোগোটিকে জলছাপ হিসেবেও ব্যবহার করুন",
                checked = config.watermarkUseRightLogo,
                onCheckedChange = { onUpdateConfig(config.copy(watermarkUseRightLogo = it)) },
                testTag = "testimonial_wm_use_right_logo"
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("লোগো ও জলছাপ সমন্বয়", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                AdmitCompactSliderControl(
                    label = "লোগোর আকার (সমন্বিত)",
                    value = config.safeLogoSizePt,
                    defaultValue = 52f,
                    valueRange = 34f..80f,
                    snapStep = 1f,
                    resetThreshold = 0.5f,
                    onValueChange = { onUpdateConfig(config.copy(logoSizePt = it)) },
                    sliderTestTag = "testimonial_logo_size_slider",
                    resetTestTag = "testimonial_logo_size_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "লোগো মাঝের দিকে (সমন্বিত)",
                    value = config.safeLogoCenterPullPt,
                    defaultValue = 26f,
                    valueRange = 0f..110f,
                    snapStep = 1f,
                    resetThreshold = 0.5f,
                    onValueChange = { onUpdateConfig(config.copy(logoCenterPullPt = it)) },
                    sliderTestTag = "testimonial_logo_pull_slider",
                    resetTestTag = "testimonial_logo_pull_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "লোগো উপরে ↔ নিচে (সমন্বিত)",
                    value = config.safeLogoOffsetYPt,
                    defaultValue = 2f,
                    valueRange = -16f..40f,
                    snapStep = 1f,
                    resetThreshold = 0.5f,
                    onValueChange = { onUpdateConfig(config.copy(logoOffsetYPt = it)) },
                    sliderTestTag = "testimonial_logo_offset_y_slider",
                    resetTestTag = "testimonial_logo_offset_y_reset"
                )
                if (config.showWatermark) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
                    AdmitCompactSliderControl(
                        label = "জলছাপ গাঢ়ত্ব",
                        value = config.safeWatermarkAlpha,
                        defaultValue = 0.11f,
                        valueRange = 0.04f..0.30f,
                        snapStep = 0.01f,
                        resetThreshold = 0.008f,
                        valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                        onValueChange = { onUpdateConfig(config.copy(watermarkAlpha = it)) },
                        sliderTestTag = "testimonial_wm_alpha_slider",
                        resetTestTag = "testimonial_wm_alpha_reset"
                    )
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                    AdmitCompactSliderControl(
                        label = "জলছাপ উপরে ↔ নিচে",
                        value = config.safeWatermarkOffsetYPt,
                        defaultValue = -18f,
                        valueRange = -110f..90f,
                        snapStep = 1f,
                        resetThreshold = 0.5f,
                        onValueChange = { onUpdateConfig(config.copy(watermarkOffsetYPt = it)) },
                        sliderTestTag = "testimonial_wm_offset_y_slider",
                        resetTestTag = "testimonial_wm_offset_y_reset"
                    )
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                    AdmitCompactSliderControl(
                        label = "জলছাপ আকার (ছোট ↔ বড়)",
                        value = config.safeWatermarkScale,
                        defaultValue = 1.0f,
                        valueRange = 0.45f..1.80f,
                        snapStep = 0.05f,
                        resetThreshold = 0.03f,
                        valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                        onValueChange = { onUpdateConfig(config.copy(watermarkScale = it)) },
                        sliderTestTag = "testimonial_wm_scale_slider",
                        resetTestTag = "testimonial_wm_scale_reset"
                    )
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                    AdmitCompactSliderControl(
                        label = "জলছাপ চওড়া (স্ট্রেচ X)",
                        value = config.safeWatermarkStretchX,
                        defaultValue = 1.0f,
                        valueRange = 0.50f..1.80f,
                        snapStep = 0.05f,
                        resetThreshold = 0.03f,
                        valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                        onValueChange = { onUpdateConfig(config.copy(watermarkStretchX = it)) },
                        sliderTestTag = "testimonial_wm_stretch_x_slider",
                        resetTestTag = "testimonial_wm_stretch_x_reset"
                    )
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                    AdmitCompactSliderControl(
                        label = "জলছাপ লম্বা (স্ট্রেচ Y)",
                        value = config.safeWatermarkStretchY,
                        defaultValue = 1.0f,
                        valueRange = 0.50f..1.80f,
                        snapStep = 0.05f,
                        resetThreshold = 0.03f,
                        valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                        onValueChange = { onUpdateConfig(config.copy(watermarkStretchY = it)) },
                        sliderTestTag = "testimonial_wm_stretch_y_slider",
                        resetTestTag = "testimonial_wm_stretch_y_reset"
                    )
                }
            }
        }
    }

    AdmitCollapsibleGroupCard(
        title = "স্বাক্ষর ও তারিখ (প্রধান ও শ্রেণি শিক্ষক)",
        summary = buildString {
            append(
                when {
                    !config.showSignatureImage -> "ছবি বন্ধ"
                    signatureBitmap != null -> "স্বাক্ষর যুক্ত"
                    else -> "ছবি চালু"
                }
            )
            if (config.showClassTeacherSignature) append(" · শ্রেণি শিক্ষক")
            append(" · ")
            append(if (config.showSignatureLine) "লাইন চালু" else "লাইন বন্ধ")
        },
        icon = Icons.Rounded.Draw,
        initiallyExpanded = false,
        testTag = "testimonial_grp_signature"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AdmitCompactTextInput(
                label = "প্রধান শিক্ষকের নাম (ঐচ্ছিক)",
                value = config.headTeacherName,
                onValueChange = { onUpdateConfig(config.copy(headTeacherName = it)) },
                placeholder = "মোঃ আব্দুর রহমান",
                modifier = Modifier.weight(1.05f),
                testTag = "testimonial_head_teacher_name_input"
            )
            AdmitCompactTextInput(
                label = "পদবি টেক্সট",
                value = config.headTeacherTitle,
                onValueChange = { onUpdateConfig(config.copy(headTeacherTitle = it)) },
                placeholder = "প্রধান শিক্ষক",
                modifier = Modifier.weight(0.95f),
                testTag = "testimonial_sig_title_input"
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "ডিজিটাল স্বাক্ষর (ছবি)",
                    checked = config.showSignatureImage,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureImage = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_show_sig_img_switch"
                )
                AdmitCompactTogglePill(
                    label = "স্বাক্ষরের লাইন",
                    checked = config.showSignatureLine,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureLine = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_sig_line_toggle"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "স্বাক্ষর ও তারিখ",
                    checked = config.showSignatureDateLine,
                    onCheckedChange = { onUpdateConfig(config.copy(showSignatureDateLine = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_sig_date_line_toggle"
                )
                AdmitCompactTogglePill(
                    label = "স্বাক্ষরের লেখা বোল্ড",
                    checked = config.boldSignatureText,
                    onCheckedChange = { onUpdateConfig(config.copy(boldSignatureText = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_sig_bold_toggle"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "নিচের স্কুলের নাম",
                    checked = config.showSchoolNameInSignature,
                    onCheckedChange = { onUpdateConfig(config.copy(showSchoolNameInSignature = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_sig_school_name_toggle"
                )
                AdmitCompactTogglePill(
                    label = "নিচের স্কুলের ঠিকানা",
                    checked = config.showSchoolAddressInSignature,
                    onCheckedChange = { onUpdateConfig(config.copy(showSchoolAddressInSignature = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_sig_school_addr_toggle"
                )
            }
            AdmitCompactTogglePill(
                label = "শ্রেণি শিক্ষকের স্বাক্ষর",
                checked = config.showClassTeacherSignature,
                onCheckedChange = { enabled ->
                    onUpdateConfig(
                        config.copy(
                            showClassTeacherSignature = enabled,
                            showSignatureDateLine = if (enabled) true else config.showSignatureDateLine
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(0.5f),
                testTag = "testimonial_class_teacher_sig_toggle"
            )
        }
        if (config.showClassTeacherSignature) {
            val settingsTeacherName = settings.teachers[config.selectedClass]?.trim().orEmpty()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AdmitCompactTextInput(
                    label = "শ্রেণি শিক্ষকের নাম (ঐচ্ছিক)",
                    value = config.classTeacherName,
                    onValueChange = { onUpdateConfig(config.copy(classTeacherName = it)) },
                    placeholder = settingsTeacherName.ifBlank { "নওরিন আলম শোভা" },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_class_teacher_name_input"
                )
                AdmitCompactTextInput(
                    label = "শ্রেণি শিক্ষকের পদবি",
                    value = config.classTeacherTitle,
                    onValueChange = { onUpdateConfig(config.copy(classTeacherTitle = it)) },
                    placeholder = "শ্রেণি শিক্ষক",
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_class_teacher_title_input"
                )
            }
            if (config.classTeacherName.isBlank() && settingsTeacherName.isNotBlank()) {
                Text(
                    text = "মূল সেটিংস (${classShortBn(config.selectedClass, settings)}) থেকে স্বয়ংক্রিয়ভাবে নেওয়া হচ্ছে: $settingsTeacherName",
                    fontSize = 9.5.sp,
                    color = TealDark
                )
            }
            val enteredTeacher = config.classTeacherName.trim()
            if (isAdmin && onSaveClassTeacher != null && enteredTeacher.isNotBlank() && enteredTeacher != settingsTeacherName) {
                OutlinedButton(
                    onClick = { onSaveClassTeacher(config.selectedClass, enteredTeacher) },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("testimonial_save_class_teacher_settings_btn")
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${classShortBn(config.selectedClass, settings)} শ্রেণির শিক্ষক হিসেবে সেটিংসে সংরক্ষণ করুন",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            val classTeacherSigBmp = remember(signatureVersion, config.selectedClass) {
                SignatureHubStore.loadClassTeacherSignatureBitmap(ctx, config.selectedClass)
            }
            Surface(
                color = TealSoft.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${classShortBn(config.selectedClass, settings)} শ্রেণি শিক্ষকের স্বাক্ষর হাব",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark
                        )
                        Text(
                            text = if (classTeacherSigBmp != null) {
                                "ডিজিটাল স্বাক্ষর যুক্ত আছে"
                            } else {
                                "স্বাক্ষরের ছবি যুক্ত নেই (মূল সেটিংস থেকে যোগ করুন)"
                            },
                            fontSize = 9.2.sp,
                            color = SlateMuted
                        )
                    }
                    if (classTeacherSigBmp != null) {
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(28.dp)
                                .background(Color.White, RoundedCornerShape(5.dp))
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = classTeacherSigBmp.asImageBitmap(),
                                contentDescription = "${classShortBn(config.selectedClass, settings)} শ্রেণি শিক্ষকের স্বাক্ষর",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(24.dp)
                            )
                        }
                    }
                }
            }
        }
        OutlinedButton(
            onClick = onOpenSignatureHub,
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("testimonial_open_sig_hub_btn")
        ) {
            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp), tint = TealPrimary)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "মূল সেটিংস (স্বাক্ষর হাব)-এ প্রধান ও শ্রেণি শিক্ষকের স্বাক্ষর পরিবর্তন",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (signatureBitmap != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(42.dp).padding(4.dp)
                ) {
                    Image(
                        bitmap = signatureBitmap.asImageBitmap(),
                        contentDescription = "প্রধান শিক্ষকের স্বাক্ষর",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(34.dp)
                    )
                }
            }
        } else if (config.showSignatureImage) {
            Text(
                text = "ডিজিটাল স্বাক্ষর চালু — নিচে থেকে স্বাক্ষরের ছবি যুক্ত করুন",
                fontSize = 9.2.sp,
                color = TealDark
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCaptureSignatureFromCamera,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_camera_sig_btn")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("ক্যামেরা", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onPickSignatureFromGallery,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_pick_gallery_btn")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("গ্যালারি", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onPickSignatureFromFiles,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_pick_file_btn")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("ফাইল", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (signatureBitmap != null) {
                OutlinedButton(
                    onClick = onClearSignature,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = 38.dp).testTag("testimonial_clear_sig_btn")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "স্বাক্ষর মুছুন", modifier = Modifier.size(14.dp))
                }
            }
        }
        if (signatureBitmap != null) {
            AdmitCompactPickerBox(
                label = "স্বাক্ষরের ছবি সাইজ",
                valueText = "${bn(String.format(Locale.US, "%.2g", config.safeSignatureScale))}×",
                options = ADMIT_SIG_SCALE_OPTIONS,
                selectedValue = config.safeSignatureScale,
                optionLabel = { "${bn(String.format(Locale.US, "%.2g", it))}×" },
                onSelect = { onUpdateConfig(config.copy(signatureScale = it)) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "testimonial_sig_scale_picker"
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                AdmitCompactSliderControl(
                    label = "স্বাক্ষর বাম ↔ ডান (ভেতরে)",
                    value = config.safeSignatureHorizontalInsetPt,
                    defaultValue = 48f,
                    valueRange = 0f..140f,
                    snapStep = 2f,
                    resetThreshold = 1.5f,
                    onValueChange = { onUpdateConfig(config.copy(signatureHorizontalInsetPt = it)) },
                    sliderTestTag = "testimonial_sig_inset_slider",
                    resetTestTag = "testimonial_sig_inset_reset"
                )
                if (config.showSignatureLine) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                    AdmitCompactSliderControl(
                        label = "লেখা → লাইন গ্যাপ",
                        value = config.safeSignatureLabelToLineGapPt,
                        defaultValue = 4.2f,
                        valueRange = 0f..24f,
                        onValueChange = { onUpdateConfig(config.copy(signatureLabelToLineGapPt = it)) },
                        sliderTestTag = "testimonial_sig_label_line_gap_slider",
                        resetTestTag = "testimonial_sig_label_line_gap_reset"
                    )
                }
                if (config.showSignatureLine || (config.showSignatureImage && signatureBitmap != null)) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                    AdmitCompactSliderControl(
                        label = if (config.showSignatureLine) "লাইন → স্বাক্ষর গ্যাপ" else "লেখা → স্বাক্ষর গ্যাপ",
                        value = config.safeSignatureLineToImageGapPt,
                        defaultValue = 4.8f,
                        valueRange = 0f..24f,
                        onValueChange = { onUpdateConfig(config.copy(signatureLineToImageGapPt = it)) },
                        sliderTestTag = "testimonial_sig_line_img_gap_slider",
                        resetTestTag = "testimonial_sig_line_img_gap_reset"
                    )
                }
            }
        }
    }
}

@Composable
internal fun TestimonialDesignAndFontTab(
    config: TestimonialConfig,
    customAssets: TestimonialCustomAssets,
    onUpdateConfig: (TestimonialConfig) -> Unit,
    onSelectLayoutTemplate: (TestimonialLayoutTemplate) -> Unit,
    onCaptureCustomAssetFromCamera: (TestimonialAssetSlot) -> Unit = {},
    onPickCustomAssetFromGallery: (TestimonialAssetSlot) -> Unit,
    onPickCustomAssetFromFiles: (TestimonialAssetSlot) -> Unit,
    onClearCustomAsset: (TestimonialAssetSlot) -> Unit,
    onOpenBnFontPicker: () -> Unit,
    onOpenEnFontPicker: () -> Unit
) {
    val bnFontName = BENGALI_PDF_FONT_LIST.find { it.id == config.bnFontId }?.labelBn ?: "নোতো সেরিফ বাংলা"
    val enFontName = ENGLISH_PDF_FONT_LIST.find { it.id == config.enFontId }?.labelBn ?: "টাইমস নিউ রোমান"
    val isClassic = config.layoutTemplate.isClassic

    AdmitSectionGroupCard(title = "প্রশংসাপত্রের টেমপ্লেট ও রঙ") {
        Text(
            text = "টেমপ্লেট ১: ক্লাসিক (রিবন ব্যানার ও বর্ডার)",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = SlateText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TestimonialTemplateVariantCard(
                title = "রঙিন (বর্তমান)",
                subtitle = "রঙিন সিল ও লোগো",
                selected = config.layoutTemplate == TestimonialLayoutTemplate.CLASSIC_SCROLL,
                swatchBorder = Color(0xFF1E293B),
                swatchAccent = Color(0xFF006A4E),
                swatchBg = Color(0xFFF8FAFC),
                onClick = { onSelectLayoutTemplate(TestimonialLayoutTemplate.CLASSIC_SCROLL) },
                modifier = Modifier.weight(1f),
                testTag = "testimonial_layout_tpl_classic_scroll"
            )
            TestimonialTemplateVariantCard(
                title = "সাদা-কালো",
                subtitle = "কম কালিতে প্রিন্ট",
                selected = config.layoutTemplate == TestimonialLayoutTemplate.CLASSIC_SCROLL_BW,
                swatchBorder = Color(0xFF111111),
                swatchAccent = Color(0xFF666666),
                swatchBg = Color(0xFFF3F4F6),
                onClick = { onSelectLayoutTemplate(TestimonialLayoutTemplate.CLASSIC_SCROLL_BW) },
                modifier = Modifier.weight(1f),
                testTag = "testimonial_layout_tpl_classic_scroll_bw"
            )
        }

        HorizontalDivider(color = SlateOutline.copy(alpha = 0.4f))

        Text(
            text = "টেমপ্লেট ২: আধুনিক কর্নার (কোণা ও কার্ড)",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = SlateText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TestimonialTemplateVariantCard(
                title = "রঙিন (মেরুন)",
                subtitle = "মেরুন ও সোনালি নকশা",
                selected = config.layoutTemplate == TestimonialLayoutTemplate.MODERN_CORNER_COLOR,
                swatchBorder = Color(0xFF7A1F2B),
                swatchAccent = Color(0xFFB8913A),
                swatchBg = Color(0xFFFBF5EA),
                onClick = { onSelectLayoutTemplate(TestimonialLayoutTemplate.MODERN_CORNER_COLOR) },
                modifier = Modifier.weight(1f),
                testTag = "testimonial_layout_tpl_modern_corner_color"
            )
            TestimonialTemplateVariantCard(
                title = "সাদা-কালো",
                subtitle = "আউটলাইন ও সাদা-কালো",
                selected = config.layoutTemplate == TestimonialLayoutTemplate.MODERN_CORNER_BW,
                swatchBorder = Color(0xFF222222),
                swatchAccent = Color(0xFF8A8A8A),
                swatchBg = Color(0xFFF7F7F7),
                onClick = { onSelectLayoutTemplate(TestimonialLayoutTemplate.MODERN_CORNER_BW) },
                modifier = Modifier.weight(1f),
                testTag = "testimonial_layout_tpl_modern_corner_bw"
            )
        }
        Text(
            text = "নোট: ক্লাসিক, আধুনিক কর্নার এবং সমাপ্তি প্রত্যয়নপত্রের সেটিংস আলাদাভাবে সংরক্ষিত হয়।",
            fontSize = 9.5.sp,
            color = TealDark
        )
        if (!isClassic) {
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.4f))
            AdmitCompactPickerBox(
                label = "তথ্য কার্ড ও শ্রেণি-রোল বিন্যাস",
                valueText = config.cornerAcademicStyle.labelBn,
                options = CornerAcademicDisplayStyle.entries,
                selectedValue = config.cornerAcademicStyle,
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(cornerAcademicStyle = it)) },
                testTag = "testimonial_corner_academic_style_picker"
            )
            Text(
                text = config.cornerAcademicStyle.subtitleBn,
                fontSize = 9.5.sp,
                color = SlateMuted
            )
        }
    }

    AdmitSectionGroupCard(title = "কাগজ, মার্জিন ও কাঠামো") {
        AdmitSegmentedOptionBar(
            items = TestimonialPageSize.entries.map { it to it.labelBn },
            selected = config.pageSize,
            onSelect = { onUpdateConfig(config.copy(pageSize = it)) },
            tagPrefix = "testimonial_page_size"
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "অফিস কপি (মুড়ি)",
                    checked = config.showCounterfoil,
                    onCheckedChange = { onUpdateConfig(config.copy(showCounterfoil = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_opt_counterfoil"
                )
                AdmitCompactTogglePill(
                    label = "বাম বাইন্ডিং মার্জিন",
                    checked = config.useBindingMargin,
                    onCheckedChange = { onUpdateConfig(config.copy(useBindingMargin = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_use_binding_margin_toggle"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "২-অঙ্কের রোল (০১)",
                    checked = config.padRollTwoDigits,
                    onCheckedChange = { onUpdateConfig(config.copy(padRollTwoDigits = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_opt_pad_roll"
                )
                AdmitCompactTogglePill(
                    label = "বাংলা সংখ্যা (১২৩)",
                    checked = config.numeralMode == SeatPlanNumeralMode.BENGALI,
                    onCheckedChange = { checked ->
                        onUpdateConfig(
                            config.copy(
                                numeralMode = if (checked) SeatPlanNumeralMode.BENGALI else SeatPlanNumeralMode.ENGLISH
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_opt_bn_num"
                )
            }
        }
        if (isClassic) {
            AdmitCompactPickerBox(
                label = "বর্ডার স্টাইল",
                valueText = config.borderStyle.labelBn,
                options = TestimonialBorderStyle.entries,
                selectedValue = config.borderStyle,
                optionLabel = { it.labelBn },
                onSelect = { onUpdateConfig(config.copy(borderStyle = it)) },
                testTag = "testimonial_border_style_picker"
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (config.useBindingMargin) {
                    AdmitCompactSliderControl(
                        label = "বাম বাইন্ডিং মার্জিন",
                        value = config.safeLeftBindingMarginInches,
                        defaultValue = if (config.isCompletionMode) 0.50f else 1.00f,
                        valueRange = 0.50f..2.00f,
                        snapStep = 0.05f,
                        resetThreshold = 0.02f,
                        valueFormatter = { formatTestimonialInchesBn(it) },
                        onValueChange = { onUpdateConfig(config.copy(leftBindingMarginInches = it)) },
                        sliderTestTag = "testimonial_left_margin_slider",
                        resetTestTag = "testimonial_left_margin_reset"
                    )
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                } else {
                    Text(
                        text = "বাইন্ডিং মার্জিন বন্ধ — শুধু চারপাশের পেজ মার্জিন প্রযোজ্য",
                        fontSize = 9.2.sp,
                        color = SlateMuted
                    )
                }
                AdmitCompactSliderControl(
                    label = "পেজ মার্জিন (চারপাশে)",
                    value = config.safeMarginInches,
                    defaultValue = if (config.isCompletionMode) 0.25f else 0.125f,
                    valueRange = 0.125f..2.00f,
                    snapStep = 0.025f,
                    resetThreshold = 0.015f,
                    valueFormatter = { formatTestimonialInchesBn(it) },
                    onValueChange = { onUpdateConfig(config.copy(marginInches = it)) },
                    sliderTestTag = "testimonial_margin_slider",
                    resetTestTag = "testimonial_margin_reset"
                )
            }
        }
    }

    val boldActiveCount = listOf(
        config.boldGovtAndAddress,
        config.boldBodyText,
        config.boldFieldValues,
        config.boldSignatureText,
        config.boldCounterfoilText
    ).count { it }
    AdmitCollapsibleGroupCard(
        title = "লেখার গাঢ়ত্ব ও বোল্ডনেস",
        summary = "গাঢ়ত্ব ${bn((config.safeTextBoldnessLevel * 100f).roundToInt().toString())}% · বোল্ড ${bn(boldActiveCount.toString())}টি অংশ",
        icon = Icons.Rounded.Tune,
        initiallyExpanded = false,
        testTag = "testimonial_grp_boldness"
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                AdmitCompactSliderControl(
                    label = "সামগ্রিক গাঢ়ত্ব (Boldness)",
                    value = config.safeTextBoldnessLevel,
                    defaultValue = 0f,
                    valueRange = 0f..1f,
                    snapStep = 0.05f,
                    resetThreshold = 0.03f,
                    valueFormatter = { "${bn((it * 100f).roundToInt().toString())}%" },
                    onValueChange = { onUpdateConfig(config.copy(textBoldnessLevel = it)) },
                    sliderTestTag = "testimonial_text_boldness_slider",
                    resetTestTag = "testimonial_text_boldness_reset"
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "সরকারি ও ঠিকানা",
                    checked = config.boldGovtAndAddress,
                    onCheckedChange = { onUpdateConfig(config.copy(boldGovtAndAddress = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_bold_govt_toggle"
                )
                AdmitCompactTogglePill(
                    label = "মূল বক্তব্য",
                    checked = config.boldBodyText,
                    onCheckedChange = { onUpdateConfig(config.copy(boldBodyText = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_bold_body_toggle"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdmitCompactTogglePill(
                    label = "তথ্য ও নাম",
                    checked = config.boldFieldValues,
                    onCheckedChange = { onUpdateConfig(config.copy(boldFieldValues = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_bold_field_toggle"
                )
                AdmitCompactTogglePill(
                    label = "স্বাক্ষরের লেখা",
                    checked = config.boldSignatureText,
                    onCheckedChange = { onUpdateConfig(config.copy(boldSignatureText = it)) },
                    modifier = Modifier.weight(1f),
                    testTag = "testimonial_bold_sig_toggle"
                )
            }
            AdmitCompactTogglePill(
                label = "অফিস কপি বোল্ড",
                checked = config.boldCounterfoilText,
                onCheckedChange = { onUpdateConfig(config.copy(boldCounterfoilText = it)) },
                modifier = Modifier.fillMaxWidth(0.5f),
                testTag = "testimonial_bold_stub_toggle"
            )
        }
    }

    if (isClassic) {
        AdmitSectionGroupCard(title = "পাশের / কর্নার ডিজাইন আপলোড") {
            Text(
                text = "নিজস্ব কোণার নকশা (কর্নার অর্নামেন্ট) বা সম্পূর্ণ বর্ডার ফ্রেম ছবি আপলোড করলে ৪ কোণায়/ফ্রেমে স্বয়ংক্রিয়ভাবে বসবে।",
                fontSize = 10.sp,
                color = SlateMuted
            )
            TestimonialCustomAssetSlotCard(
                slot = TestimonialAssetSlot.SIDE_ORNAMENT,
                subtitle = "PNG বা সাদা ব্যাকগ্রাউন্ডের নকশা (৪ কোণা বা পুরো ফ্রেম)",
                bitmap = customAssets.sideOrnament,
                onCaptureCamera = { onCaptureCustomAssetFromCamera(TestimonialAssetSlot.SIDE_ORNAMENT) },
                onPickGallery = { onPickCustomAssetFromGallery(TestimonialAssetSlot.SIDE_ORNAMENT) },
                onPickFile = { onPickCustomAssetFromFiles(TestimonialAssetSlot.SIDE_ORNAMENT) },
                onClear = { onClearCustomAsset(TestimonialAssetSlot.SIDE_ORNAMENT) }
            )
            if (customAssets.sideOrnament != null) {
                AdmitSegmentedOptionBar(
                    items = TestimonialSideDesignMode.entries.map { it to it.labelBn },
                    selected = config.sideDesignMode,
                    onSelect = { onUpdateConfig(config.copy(sideDesignMode = it)) },
                    tagPrefix = "testimonial_side_design_mode"
                )
                if (config.sideDesignMode == TestimonialSideDesignMode.FOUR_CORNERS) {
                    AdmitCompactPickerBox(
                        label = "কর্নার ডিজাইনের আকার",
                        valueText = "${bn(config.safeSideDesignSizePt.toInt().toString())}pt",
                        options = TESTIMONIAL_SIDE_SIZE_OPTIONS,
                        selectedValue = TESTIMONIAL_SIDE_SIZE_OPTIONS.minByOrNull { kotlin.math.abs(it - config.safeSideDesignSizePt) } ?: 88f,
                        optionLabel = { "${bn(it.toInt().toString())}pt" },
                        onSelect = { onUpdateConfig(config.copy(sideDesignSizePt = it)) },
                        testTag = "testimonial_side_size_picker"
                    )
                }
            }
        }
    }

    AdmitSectionGroupCard(title = "ফন্ট") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onOpenBnFontPicker,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_bn_font_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("বাংলা ফন্ট", fontSize = 9.sp, color = SlateMuted)
                        Text(bnFontName, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                }
            }
            Surface(
                onClick = onOpenEnFontPicker,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_en_font_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ইংরেজি ফন্ট", fontSize = 9.sp, color = SlateMuted)
                        Text(enFontName, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                }
            }
        }
    }

    val anyMainFontChanged = abs(config.safeGovtHeaderFontPt - 12f) >= 0.2f ||
        abs(config.safeAddressFontPt - 12f) >= 0.2f ||
        abs(config.safeSerialFontPt - 12f) >= 0.2f ||
        abs(config.safeDateFontPt - 12f) >= 0.2f ||
        abs(config.safeBodyFontPt - 12f) >= 0.2f ||
        abs(config.safeSignatureTextFontPt - 12f) >= 0.2f ||
        abs(config.safeSchoolFontPt - 18.8f) >= 0.2f ||
        abs(config.safeBannerFontPt - 20.5f) >= 0.2f

    AdmitCollapsibleGroupCard(
        title = "মূল প্রশংসাপত্রের ফন্ট সাইজ",
        summary = "বডি ${formatTestimonialFontPtBn(config.safeBodyFontPt)} · বিদ্যালয় ${formatTestimonialFontPtBn(config.safeSchoolFontPt)}",
        icon = Icons.Rounded.TextFields,
        initiallyExpanded = true,
        testTag = "testimonial_grp_main_font_sizes"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "বিদ্যালয় ও ব্যানার ছাড়া বাকি সব অংশের ডিফল্ট সাইজ ১২pt",
                fontSize = 9.5.sp,
                color = SlateMuted,
                modifier = Modifier.weight(1f)
            )
            if (anyMainFontChanged) {
                Surface(
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                govtHeaderFontPt = 12.0f,
                                schoolFontPt = 18.8f,
                                addressFontPt = 12.0f,
                                bannerFontPt = 20.5f,
                                serialFontPt = 12.0f,
                                dateFontPt = 12.0f,
                                bodyFontPt = 12.0f,
                                signatureTextFontPt = 12.0f
                            )
                        )
                    },
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.testTag("testimonial_reset_all_main_fonts")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TealDark, modifier = Modifier.size(12.dp))
                        Text("সব ডিফল্ট", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TealDark)
                    }
                }
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AdmitCompactSliderControl(
                    label = "উপরের সরকারি লেখা",
                    value = config.safeGovtHeaderFontPt,
                    defaultValue = 12.0f,
                    valueRange = 7f..18f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(govtHeaderFontPt = it)) },
                    sliderTestTag = "testimonial_font_govt_slider",
                    resetTestTag = "testimonial_font_govt_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "বিদ্যালয়ের নাম",
                    value = config.safeSchoolFontPt,
                    defaultValue = 18.8f,
                    valueRange = 11f..28f,
                    snapStep = 0.2f,
                    resetThreshold = 0.15f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(schoolFontPt = it)) },
                    sliderTestTag = "testimonial_font_school_slider",
                    resetTestTag = "testimonial_font_school_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "ঠিকানা ও স্থাপিত",
                    value = config.safeAddressFontPt,
                    defaultValue = 12.0f,
                    valueRange = 7f..18f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(addressFontPt = it)) },
                    sliderTestTag = "testimonial_font_address_slider",
                    resetTestTag = "testimonial_font_address_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = if (isClassic) "ব্যানার শিরোনাম (প্রশংসাপত্র)" else "শিরোনাম (প্রশংসাপত্র/প্রত্যয়ন)",
                    value = config.safeBannerFontPt,
                    defaultValue = 20.5f,
                    valueRange = 12f..28f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(bannerFontPt = it)) },
                    sliderTestTag = "testimonial_font_banner_slider",
                    resetTestTag = "testimonial_font_banner_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "সিরিয়াল নম্বর",
                    value = config.safeSerialFontPt,
                    defaultValue = 12.0f,
                    valueRange = 7f..18f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(serialFontPt = it)) },
                    sliderTestTag = "testimonial_font_serial_slider",
                    resetTestTag = "testimonial_font_serial_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "তারিখ",
                    value = config.safeDateFontPt,
                    defaultValue = 12.0f,
                    valueRange = 7f..18f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(dateFontPt = it)) },
                    sliderTestTag = "testimonial_font_date_slider",
                    resetTestTag = "testimonial_font_date_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "মূল লেখা ও সমাপনী",
                    value = config.safeBodyFontPt,
                    defaultValue = 12.0f,
                    valueRange = 8f..18f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(bodyFontPt = it)) },
                    sliderTestTag = "testimonial_font_body_slider",
                    resetTestTag = "testimonial_font_body_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "নিচে স্বাক্ষরের সাথে লেখা",
                    value = config.safeSignatureTextFontPt,
                    defaultValue = 12.0f,
                    valueRange = 7f..18f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(signatureTextFontPt = it)) },
                    sliderTestTag = "testimonial_font_sig_text_slider",
                    resetTestTag = "testimonial_font_sig_text_reset"
                )
            }
        }
    }

    AdmitCollapsibleGroupCard(
        title = "অফিস কপির ফন্ট সাইজ",
        summary = "বাকি সব লেখা ${formatTestimonialFontPtBn(config.safeCounterfoilBodyFontPt)}",
        icon = Icons.Rounded.Badge,
        initiallyExpanded = false,
        testTag = "testimonial_grp_stub_font_sizes"
    ) {
        Text(
            text = "বিদ্যালয়ের নাম ও শিরোনাম বাদে অফিস কপির বাকি সব লেখা একসাথে একই ফন্ট সাইজে ছোট-বড় হবে।",
            fontSize = 9.5.sp,
            color = SlateMuted
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AdmitCompactSliderControl(
                    label = "বিদ্যালয়ের নাম (অফিস কপি)",
                    value = config.safeCounterfoilSchoolFontPt,
                    defaultValue = 10.5f,
                    valueRange = 7f..16f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(counterfoilSchoolFontPt = it)) },
                    sliderTestTag = "testimonial_stub_font_school_slider",
                    resetTestTag = "testimonial_stub_font_school_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "শিরোনাম (অফিস কপি)",
                    value = config.safeCounterfoilBannerFontPt,
                    defaultValue = 11.2f,
                    valueRange = 7f..16f,
                    snapStep = 0.2f,
                    resetThreshold = 0.15f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(counterfoilBannerFontPt = it)) },
                    sliderTestTag = "testimonial_stub_font_banner_slider",
                    resetTestTag = "testimonial_stub_font_banner_reset"
                )
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                AdmitCompactSliderControl(
                    label = "অফিস কপির বাকি সব লেখা (সমন্বিত)",
                    value = config.safeCounterfoilBodyFontPt,
                    defaultValue = 9.0f,
                    valueRange = 6.5f..13.5f,
                    snapStep = 0.5f,
                    resetThreshold = 0.3f,
                    valueFormatter = ::formatTestimonialFontPtBn,
                    onValueChange = { onUpdateConfig(config.copy(counterfoilBodyFontPt = it)) },
                    sliderTestTag = "testimonial_stub_font_body_slider",
                    resetTestTag = "testimonial_stub_font_body_reset"
                )
            }
        }
    }
}

@Composable
private fun TestimonialTemplateVariantCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    swatchBorder: Color,
    swatchAccent: Color,
    swatchBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (selected) TealSoft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) TealPrimary else SlateOutline
        ),
        shape = RoundedCornerShape(9.dp),
        modifier = modifier
            .heightIn(min = 50.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                color = swatchBg,
                border = BorderStroke(1.6.dp, swatchBorder),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.size(width = 28.dp, height = 22.dp)
            ) {
                Box(modifier = Modifier.padding(2.5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .align(Alignment.TopStart)
                            .background(swatchAccent, RoundedCornerShape(bottomEnd = 4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(2.5.dp)
                            .align(Alignment.Center)
                            .background(swatchBorder, RoundedCornerShape(1.dp))
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 10.8.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) TealDark else SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 8.8.sp,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "নির্বাচিত",
                    tint = TealPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun TestimonialCustomAssetSlotCard(
    slot: TestimonialAssetSlot,
    subtitle: String,
    bitmap: Bitmap?,
    onCaptureCamera: () -> Unit = {},
    onPickGallery: () -> Unit,
    onPickFile: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = if (bitmap != null) Color.White else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = slot.labelBn,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(34.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Image,
                                contentDescription = null,
                                tint = SlateMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(slot.labelBn, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateText)
                    Text(
                        text = if (bitmap != null) "কাস্টম ছবি যুক্ত আছে" else subtitle,
                        fontSize = 9.2.sp,
                        color = if (bitmap != null) TealDark else SlateMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCaptureCamera,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_asset_${slot.name.lowercase()}_camera")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("ক্যামেরা", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_asset_${slot.name.lowercase()}_gallery")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("গ্যালারি", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onPickFile,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("testimonial_asset_${slot.name.lowercase()}_file")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("ফাইল", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (bitmap != null) {
                    OutlinedButton(
                        onClick = onClear,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger),
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.heightIn(min = 38.dp).testTag("testimonial_asset_${slot.name.lowercase()}_clear")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "${slot.labelBn} মুছুন", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

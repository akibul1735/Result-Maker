package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ReportCardDesign
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
internal fun BatchClassScopePanel(
    availableClasses: List<Int>,
    classCounts: Map<Int, Int>,
    selectedClass: Int,
    onSelectClass: (Int) -> Unit,
    reportDesign: ReportCardDesign,
    singleTerm: Int,
    pagesPerStudent: Int,
    onOpenStepsForClass: () -> Unit,
    onOpenCustomRollForClass: () -> Unit,
    scrollState: androidx.compose.foundation.ScrollState,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "কোন শ্রেণির প্রতিবেদন তৈরি করবেন?",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateText
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            availableClasses.forEach { c ->
                val isSel = selectedClass == c
                val count = classCounts[c] ?: 0
                FilterChip(
                    selected = isSel,
                    onClick = { onSelectClass(c) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isSel),
                    modifier = Modifier.testTag("batch_class_chip_$c"),
                    label = {
                        Text(
                            "${classNameBn(c)} (${bn(count.toString())})",
                            fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        val clsCount = classCounts[selectedClass] ?: 0
        Surface(
            color = TealSoft.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, TealContainer),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                    Text(
                        "${classNameBn(selectedClass)} শ্রেণির পূর্ণাঙ্গ ব্যাচ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TealDark
                    )
                }
                val formatDesc = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                    "A4 পোর্ট্রেট · ${termNameBn(singleTerm)}"
                } else {
                    "A4 ডাবল-পেজ বুকলেট"
                }
                Text(
                    "মোট ${bn(clsCount.toString())} জন শিক্ষার্থী · রোল ক্রমানুসারে মোট ${bn((clsCount * pagesPerStudent).toString())} পৃষ্ঠা ($formatDesc)",
                    fontSize = 12.sp,
                    color = SlateText,
                    lineHeight = 18.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(
                        onClick = onOpenStepsForClass,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("ধাপ ও রঙ অনুযায়ী সাজান →", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                    }
                    TextButton(
                        onClick = onOpenCustomRollForClass,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("batch_customize_this_class_btn")
                    ) {
                        Text("রোল বাছাই করুন →", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatchCustomTopControls(
    availableClasses: List<Int>,
    classCounts: Map<Int, Int>,
    customFilterCls: Int?,
    onSelectFilterCls: (Int?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    rollFromText: String,
    onRollFromChange: (String) -> Unit,
    rollToText: String,
    onRollToChange: (String) -> Unit,
    filteredStudents: List<Student>,
    selectedIds: Set<String>,
    onUpdateSelectedIds: (Set<String>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            FilterChip(
                selected = customFilterCls == null,
                onClick = { onSelectFilterCls(null) },
                colors = appFilterChipColors(),
                border = appFilterChipBorder(customFilterCls == null),
                modifier = Modifier.height(30.dp),
                label = { Text("সব শ্রেণি", fontSize = 11.sp) }
            )
            availableClasses.forEach { c ->
                val isSel = customFilterCls == c
                FilterChip(
                    selected = isSel,
                    onClick = { onSelectFilterCls(c) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isSel),
                    modifier = Modifier.height(30.dp),
                    label = { Text("${classNameBn(c)} (${bn((classCounts[c] ?: 0).toString())})", fontSize = 11.sp) }
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("নাম বা রোল দিয়ে খুঁজুন...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp)) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(16.dp))
                    }
                }
            } else null,
            singleLine = true,
            textStyle = TextStyle(fontSize = 12.5.sp),
            modifier = Modifier.fillMaxWidth().testTag("batch_custom_search_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text("রোল:", fontSize = 11.sp, color = SlateMuted, fontWeight = FontWeight.Medium)
            OutlinedTextField(
                value = rollFromText,
                onValueChange = { onRollFromChange(it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(4)) },
                placeholder = { Text("১", fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(fontSize = 11.5.sp, textAlign = TextAlign.Center),
                modifier = Modifier.width(56.dp).testTag("batch_roll_from_input")
            )
            Text("–", fontSize = 12.sp, color = SlateMuted)
            OutlinedTextField(
                value = rollToText,
                onValueChange = { onRollToChange(it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(4)) },
                placeholder = { Text("১৫", fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(fontSize = 11.5.sp, textAlign = TextAlign.Center),
                modifier = Modifier.width(56.dp).testTag("batch_roll_to_input")
            )
            OutlinedButton(
                onClick = {
                    val fromRoll = fromBn(rollFromText.trim()).toIntOrNull() ?: 1
                    val toRoll = fromBn(rollToText.trim()).toIntOrNull() ?: Int.MAX_VALUE
                    val lo = minOf(fromRoll, toRoll)
                    val hi = maxOf(fromRoll, toRoll)
                    val matched = filteredStudents.filter { it.roll in lo..hi }.map { it.id }
                    onUpdateSelectedIds(selectedIds + matched)
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier.testTag("batch_apply_roll_range_btn")
            ) {
                Text("যোগ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = {
                    val visibleIds = filteredStudents.map { it.id }.toSet()
                    val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }
                    onUpdateSelectedIds(if (allVisibleSelected) selectedIds - visibleIds else selectedIds + visibleIds)
                },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.testTag("batch_toggle_visible_btn")
            ) {
                val allSel = filteredStudents.isNotEmpty() && filteredStudents.all { it.id in selectedIds }
                Text(if (allSel) "বাদ দিন" else "সবগুলো", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            if (selectedIds.isNotEmpty()) {
                TextButton(
                    onClick = { onUpdateSelectedIds(emptySet()) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("batch_clear_all_btn")
                ) {
                    Text("মুছুন", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
internal fun BatchCustomStudentListArea(
    listState: LazyListState,
    filteredStudents: List<Student>,
    selectedIds: Set<String>,
    onToggleStudent: (String, Boolean) -> Unit,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (filteredStudents.isEmpty()) {
            item {
                Text(
                    "এই ফিল্টারে কোনো শিক্ষার্থী পাওয়া যায়নি",
                    color = SlateMuted,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(filteredStudents, key = { it.id }) { s ->
                val checked = s.id in selectedIds
                Surface(
                    color = if (checked) TealSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (checked) TealPrimary else SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleStudent(s.id, !checked) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleStudent(s.id, it) }
                        )
                        Surface(
                            color = if (checked) TealPrimary else SlateBg,
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                bn(s.roll.toString().padStart(2, '0')),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = if (checked) Color.White else TealPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            s.name.ifBlank { "(নাম নেই)" },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${classNameBn(s.cls)} শ্রেণি",
                            fontSize = 10.5.sp,
                            color = SlateMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatchAllScopePanel(
    availableClasses: List<Int>,
    classCounts: Map<Int, Int>,
    totalStudentsCount: Int,
    pagesPerStudent: Int,
    onOpenStepsForAll: () -> Unit,
    scrollState: androidx.compose.foundation.ScrollState,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = TealSoft.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, TealContainer),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(21.dp))
                    Text(
                        "সকল শ্রেণি একইসাথে (${bn(availableClasses.size.toString())}টি শ্রেণি)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TealDark
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableClasses.forEach { c ->
                        val count = classCounts[c] ?: 0
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, TealContainer),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                "${classNameBn(c)}: ${bn(count.toString())} জন",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    "সব শ্রেণির মোট ${bn(totalStudentsCount.toString())} জন শিক্ষার্থীর রিপোর্ট কার্ড (শ্রেণি ও রোল ক্রমে) মোট ${bn((totalStudentsCount * pagesPerStudent).toString())}টি A4 পৃষ্ঠায় তৈরি হবে।",
                    fontSize = 12.sp,
                    color = SlateText,
                    lineHeight = 18.sp
                )
                TextButton(
                    onClick = onOpenStepsForAll,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text("সব শ্রেণি ধাপ ও রঙ অনুযায়ী সাজিয়ে প্রিন্ট করুন →", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                }
            }
        }

        if (totalStudentsCount > 60) {
            Surface(
                color = AmberBg,
                border = BorderStroke(1.dp, AmberBorder),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "শিক্ষার্থী সংখ্যা বেশি (${bn(totalStudentsCount.toString())} জন) হওয়ায় PDF বা প্রিন্ট প্রিভিউ তৈরি হতে কয়েক সেকেন্ড সময় লাগতে পারে।",
                    fontSize = 11.5.sp,
                    color = AmberNotice,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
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
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import com.kgps.result.sortClassIds
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@Composable
internal fun BatchNormalModeSection(
    listState: LazyListState,
    poolStudents: List<Student>,
    selectedClasses: Set<Int>,
    settings: Settings,
    reportDesign: ReportCardDesign,
    singleTerm: Int,
    pagesPerStudent: Int,
    pickCustomStudents: Boolean,
    onTogglePickCustomStudents: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    rollFromText: String,
    onRollFromChange: (String) -> Unit,
    rollToText: String,
    onRollToChange: (String) -> Unit,
    filteredCustomStudents: List<Student>,
    selectedIds: Set<String>,
    onUpdateSelectedIds: (Set<String>) -> Unit,
    onPickSingleStudent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedClassIds = sortClassIds(selectedClasses, settings)
    val classCounts = poolStudents.groupingBy { it.cls }.eachCount()

    Column(modifier = modifier.fillMaxSize()) {
        // Static control card: All vs Specific/Single Student Toggle (+ Search/Range when picking specific)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = SlateSurfaceVariant,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val allActive = !pickCustomStudents
                        Surface(
                            color = if (allActive) TealPrimary else Color.Transparent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onTogglePickCustomStudents(false) }
                                .testTag("batch_normal_all_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = if (allActive) Color.White else SlateMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "সবাই (রোল ক্রম)",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (allActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (allActive) Color.White else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            color = if (!allActive) TealPrimary else Color.Transparent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onTogglePickCustomStudents(true) }
                                .testTag("batch_normal_custom_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = if (!allActive) Color.White else SlateMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "নির্দিষ্ট / ১ জন বাছাই",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (!allActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (!allActive) Color.White else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (pickCustomStudents) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("নাম বা রোল দিয়ে খুঁজুন...", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(16.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.5.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_custom_search_input")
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
                            modifier = Modifier
                                .width(54.dp)
                                .testTag("batch_roll_from_input")
                        )
                        Text("–", fontSize = 12.sp, color = SlateMuted)
                        OutlinedTextField(
                            value = rollToText,
                            onValueChange = { onRollToChange(it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(4)) },
                            placeholder = { Text("১৫", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 11.5.sp, textAlign = TextAlign.Center),
                            modifier = Modifier
                                .width(54.dp)
                                .testTag("batch_roll_to_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val fromRoll = fromBn(rollFromText.trim()).toIntOrNull() ?: 1
                                val toRoll = fromBn(rollToText.trim()).toIntOrNull() ?: Int.MAX_VALUE
                                val lo = minOf(fromRoll, toRoll)
                                val hi = maxOf(fromRoll, toRoll)
                                val matched = filteredCustomStudents.filter { it.roll in lo..hi }.map { it.id }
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
                                val visibleIds = filteredCustomStudents.map { it.id }.toSet()
                                val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }
                                onUpdateSelectedIds(if (allVisibleSelected) selectedIds - visibleIds else selectedIds + visibleIds)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("batch_toggle_visible_btn")
                        ) {
                            val allSel = filteredCustomStudents.isNotEmpty() && filteredCustomStudents.all { it.id in selectedIds }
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
        }

        // Scrollable body
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!pickCustomStudents) {
                item(key = "normal_summary_card") {
                    Surface(
                        color = TealSoft.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, TealContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val formatDesc = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                "A4 পোর্ট্রেট · ${termNameBn(singleTerm)}"
                            } else {
                                "A4 ডাবল-পেজ বুকলেট"
                            }
                            val scopeTitle = if (orderedClassIds.size == 1) {
                                "${classNameBn(orderedClassIds.first())} শ্রেণি"
                            } else {
                                "${bn(orderedClassIds.size.toString())}টি শ্রেণি নির্বাচিত"
                            }
                            Text(
                                text = "$scopeTitle — ${bn(poolStudents.size.toString())} জন (${bn((poolStudents.size * pagesPerStudent).toString())} পৃষ্ঠা)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = TealDark
                            )
                            Text(
                                text = if (orderedClassIds.size > 1) {
                                    "ক্রম: একাধিক শ্রেণির ক্রমানুসারে এবং প্রতিটি শ্রেণির ভেতরে রোল নম্বর অনুযায়ী ($formatDesc)"
                                } else {
                                    "ক্রম: রোল নম্বর অনুযায়ী সাজানো ($formatDesc)"
                                },
                                fontSize = 11.5.sp,
                                color = SlateText,
                                lineHeight = 16.sp
                            )
                            if (orderedClassIds.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    orderedClassIds.forEach { c ->
                                        val cnt = classCounts[c] ?: 0
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, TealContainer),
                                            shape = RoundedCornerShape(7.dp)
                                        ) {
                                            Text(
                                                text = "${classNameBn(c)}: ${bn(cnt.toString())} জন",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TealDark,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (poolStudents.size > 60) {
                    item(key = "normal_large_notice") {
                        Surface(
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "শিক্ষার্থী সংখ্যা বেশি (${bn(poolStudents.size.toString())} জন) হওয়ায় PDF বা প্রিন্ট তৈরি হতে কয়েক সেকেন্ড সময় লাগতে পারে।",
                                fontSize = 11.sp,
                                color = AmberNotice,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                if (poolStudents.isEmpty()) {
                    item(key = "normal_empty") {
                        Text(
                            text = "নির্বাচিত শ্রেণিতে কোনো শিক্ষার্থী পাওয়া যায়নি।",
                            color = SlateMuted,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    itemsIndexed(poolStudents, key = { _, s -> s.id }) { idx, s ->
                        val pStart = idx * pagesPerStudent + 1
                        val pEnd = pStart + pagesPerStudent - 1
                        val pLabel = if (pStart == pEnd) {
                            "পৃ. ${bn(pStart.toString())}"
                        } else {
                            "পৃ. ${bn(pStart.toString())}–${bn(pEnd.toString())}"
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = TealSoft,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "#${bn((idx + 1).toString())}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    color = SlateBg,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = bn(s.roll.toString().padStart(2, '0')),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = s.name.ifBlank { "(নাম নেই)" },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${classNameBn(s.cls)} শ্রেণি · $pLabel",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }
                                Surface(
                                    onClick = { onPickSingleStudent(s.id) },
                                    color = SlateBg,
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("batch_pick_single_${s.id}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "শুধু ১ জন",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (filteredCustomStudents.isEmpty()) {
                    item(key = "custom_empty") {
                        Text(
                            text = "এই ফিল্টারে কোনো শিক্ষার্থী পাওয়া যায়নি।",
                            color = SlateMuted,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(filteredCustomStudents, key = { it.id }) { s ->
                        val checked = s.id in selectedIds
                        Surface(
                            color = if (checked) TealSoft else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (checked) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = if (checked) selectedIds - s.id else selectedIds + s.id
                                    onUpdateSelectedIds(next)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        onUpdateSelectedIds(if (isChecked) selectedIds + s.id else selectedIds - s.id)
                                    }
                                )
                                Surface(
                                    color = if (checked) TealPrimary else SlateBg,
                                    shape = RoundedCornerShape(5.dp)
                                ) {
                                    Text(
                                        text = bn(s.roll.toString().padStart(2, '0')),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = if (checked) Color.White else TealPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = s.name.ifBlank { "(নাম নেই)" },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${classNameBn(s.cls)} শ্রেণি",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }
                                Surface(
                                    onClick = { onPickSingleStudent(s.id) },
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("batch_pick_only_${s.id}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "শুধু ১ জন",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

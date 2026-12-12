package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import com.kgps.result.MarkPrecisionRegistry
import com.kgps.result.RankedStudentResult
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fmt
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomBatchStepBuilderDialog(
    initialStep: BatchPrintStep? = null,
    onSave: (BatchPrintStep) -> Unit,
    onDismiss: () -> Unit
) {
    var titleText by remember(initialStep) {
        mutableStateOf(initialStep?.titleBn ?: "")
    }
    var paperColor by remember(initialStep) {
        mutableStateOf(initialStep?.paperColor ?: BatchPaperColor.YELLOW)
    }
    var customColorNameText by remember(initialStep) {
        mutableStateOf(initialStep?.customColorName ?: "")
    }
    var passFilter by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.passFilter ?: BatchPassFilter.PROMOTED_ANY)
    }
    var minPctText by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.minPct?.let { fmt(it, MarkPrecisionRegistry.current()) } ?: "")
    }
    var maxPctText by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.maxPct?.let { fmt(it, MarkPrecisionRegistry.current()) } ?: "")
    }
    var maxRankText by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.maxMeritRank?.toString() ?: "")
    }
    var minAttText by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.minAttendancePct?.let { fmt(it, MarkPrecisionRegistry.current()) } ?: "")
    }
    var rollFromText by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.rollFrom?.toString() ?: "")
    }
    var rollToText by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.rollTo?.toString() ?: "")
    }
    var minTraitScore by remember(initialStep) {
        mutableStateOf(initialStep?.condition?.minTraitScore)
    }

    fun parseDoubleOrNull(raw: String): Double? =
        fromBn(raw.trim()).replace(",", "").toDoubleOrNull()

    fun parseIntOrNull(raw: String): Int? =
        fromBn(raw.trim()).filter { it.isDigit() }.toIntOrNull()

    val builtCondition = BatchStepCondition(
        passFilter = passFilter,
        minPct = parseDoubleOrNull(minPctText)?.coerceIn(0.0, 100.0),
        maxPct = parseDoubleOrNull(maxPctText)?.coerceIn(0.0, 100.0),
        maxPctExclusive = false,
        maxMeritRank = parseIntOrNull(maxRankText)?.coerceAtLeast(1),
        minAttendancePct = parseDoubleOrNull(minAttText)?.coerceIn(0.0, 100.0),
        minTraitScore = minTraitScore,
        rollFrom = parseIntOrNull(rollFromText)?.coerceAtLeast(0),
        rollTo = parseIntOrNull(rollToText)?.coerceAtLeast(0)
    )
    val effectiveTitle = titleText.trim().ifBlank { builtCondition.describeBn().take(28) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                            color = TealSoft,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column {
                            Text(
                                text = if (initialStep != null) "কাস্টম ধাপ সম্পাদনা" else "নতুন কাস্টম ধাপ তৈরি",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = SlateText
                            )
                            Text(
                                text = "শর্ত ও কাগজের রঙ দিয়ে আলাদা প্রিন্ট ধাপ বানান",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("custom_step_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (initialStep == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(14.dp))
                                Text("প্রস্তুত কাস্টম টেমপ্লেট (১ ক্লিকে বসান):", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BatchReportPlanner.EXTRA_CUSTOM_TEMPLATES.forEach { tpl ->
                                    Surface(
                                        onClick = {
                                            titleText = tpl.titleBn
                                            paperColor = tpl.paperColor
                                            passFilter = tpl.condition.passFilter
                                            minPctText = tpl.condition.minPct?.let { fmt(it, MarkPrecisionRegistry.current()) } ?: ""
                                            maxPctText = tpl.condition.maxPct?.let { fmt(it, MarkPrecisionRegistry.current()) } ?: ""
                                            maxRankText = tpl.condition.maxMeritRank?.toString() ?: ""
                                            minAttText = tpl.condition.minAttendancePct?.let { fmt(it, MarkPrecisionRegistry.current()) } ?: ""
                                            rollFromText = tpl.condition.rollFrom?.toString() ?: ""
                                            rollToText = tpl.condition.rollTo?.toString() ?: ""
                                            minTraitScore = tpl.condition.minTraitScore
                                        },
                                        color = tpl.paperColor.softBg(),
                                        border = BorderStroke(1.dp, tpl.paperColor.borderColor()),
                                        shape = RoundedCornerShape(9.dp),
                                        modifier = Modifier.testTag("custom_step_tpl_${tpl.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(tpl.paperColor.swatchColor())
                                            )
                                            Text(tpl.titleBn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("ধাপের নাম (যেমন: ৯০%+ সুপার এলিট)", fontSize = 12.sp) },
                        placeholder = { Text(builtCondition.describeBn().take(28), fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth().testTag("custom_step_title_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("কাগজের রঙ ট্যাগ", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BatchPaperColor.entries.forEach { c ->
                                val selected = paperColor == c
                                Surface(
                                    onClick = { paperColor = c },
                                    color = if (selected) c.softBg() else SlateBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) c.fgColor() else SlateOutline
                                    ),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier.testTag("custom_step_color_${c.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(c.swatchColor())
                                        )
                                        Text(
                                            text = c.labelBn,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) c.fgColor() else SlateText
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = customColorNameText,
                            onValueChange = { customColorNameText = it.take(28) },
                            label = { Text("কাস্টম কালার নেম (ঐচ্ছিক)", fontSize = 11.sp) },
                            placeholder = { Text("যেমন: লেমন ইয়েলো, ক্রিম, পিস্তা সবুজ", fontSize = 11.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 12.5.sp),
                            modifier = Modifier.fillMaxWidth().testTag("custom_step_color_name_input")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("ফলাফলের অবস্থা", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BatchPassFilter.entries.forEach { f ->
                                val selected = passFilter == f
                                Surface(
                                    onClick = { passFilter = f },
                                    color = if (selected) TealSoft else SlateBg,
                                    border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("custom_step_pass_${f.id}")
                                ) {
                                    Text(
                                        text = f.labelBn,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) TealDark else SlateText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = minPctText,
                            onValueChange = { minPctText = it.take(6) },
                            label = { Text("ন্যূনতম %", fontSize = 11.sp) },
                            placeholder = { Text("যেমন ৮০", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 12.5.sp),
                            modifier = Modifier.weight(1f).testTag("custom_step_min_pct")
                        )
                        OutlinedTextField(
                            value = maxPctText,
                            onValueChange = { maxPctText = it.take(6) },
                            label = { Text("সর্বোচ্চ %", fontSize = 11.sp) },
                            placeholder = { Text("যেমন ১০০", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 12.5.sp),
                            modifier = Modifier.weight(1f).testTag("custom_step_max_pct")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = maxRankText,
                            onValueChange = { maxRankText = it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(3) },
                            label = { Text("শীর্ষ মেধা (১ থেকে)", fontSize = 11.sp) },
                            placeholder = { Text("যেমন ৩ বা ১০", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 12.5.sp),
                            modifier = Modifier.weight(1f).testTag("custom_step_max_rank")
                        )
                        OutlinedTextField(
                            value = minAttText,
                            onValueChange = { minAttText = it.take(6) },
                            label = { Text("উপস্থিতি % (+)", fontSize = 11.sp) },
                            placeholder = { Text("যেমন ৮৫", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 12.5.sp),
                            modifier = Modifier.weight(1f).testTag("custom_step_min_att")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = rollFromText,
                            onValueChange = { rollFromText = it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(4) },
                            label = { Text("রোল শুরু", fontSize = 11.sp) },
                            placeholder = { Text("১", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 12.5.sp),
                            modifier = Modifier.weight(1f).testTag("custom_step_roll_from")
                        )
                        OutlinedTextField(
                            value = rollToText,
                            onValueChange = { rollToText = it.filter { ch -> ch.isDigit() || ch in '০'..'৯' }.take(4) },
                            label = { Text("রোল শেষ", fontSize = 11.sp) },
                            placeholder = { Text("২০", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 12.5.sp),
                            modifier = Modifier.weight(1f).testTag("custom_step_roll_to")
                        )
                    }

                    Surface(
                        onClick = { minTraitScore = if (minTraitScore == null) 2.5 else null },
                        color = if (minTraitScore != null) TealSoft else SlateBg,
                        border = BorderStroke(1.dp, if (minTraitScore != null) TealPrimary else SlateOutline),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "শুধু উত্তম আচরণ ও শৃঙ্খলা (ক-মান)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (minTraitScore != null) TealDark else SlateText
                            )
                            Text(
                                text = if (minTraitScore != null) "চালু" else "ঐচ্ছিক",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (minTraitScore != null) TealPrimary else SlateMuted
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("বাতিল", fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = {
                            val saved = BatchPrintStep(
                                id = initialStep?.id ?: "custom_${System.currentTimeMillis()}",
                                titleBn = effectiveTitle,
                                subtitleBn = "",
                                enabled = initialStep?.enabled ?: true,
                                paperColor = paperColor,
                                customColorName = customColorNameText.trim(),
                                isCustom = true,
                                condition = builtCondition
                            )
                            onSave(saved)
                        },
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("custom_step_save_btn")
                    ) {
                        Text(if (initialStep != null) "আপডেট করুন" else "ধাপ যোগ করুন", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BatchStepColorPickerDialog(
    stepTitle: String,
    currentColor: BatchPaperColor,
    currentCustomColorName: String = "",
    onSaveColor: (BatchPaperColor, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSwatch by remember(currentColor) { mutableStateOf(currentColor) }
    var customName by remember(currentCustomColorName) { mutableStateOf(currentCustomColorName) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text("কাগজের রঙ ও কাস্টম নাম", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SlateText)
                        Text(stepTitle, fontSize = 11.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    BatchPaperColor.entries.forEach { color ->
                        val isSel = selectedSwatch == color
                        Surface(
                            onClick = { selectedSwatch = color },
                            color = if (isSel) color.softBg() else SlateBg,
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) color.fgColor() else SlateOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("step_color_pick_${color.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(color.swatchColor())
                                )
                                Text(
                                    text = color.labelBn,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) color.fgColor() else SlateText
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it.take(28) },
                    label = { Text("কাস্টম কালার নেম (ঐচ্ছিক)", fontSize = 11.5.sp) },
                    placeholder = { Text("যেমন: ক্রিম, পিস্তা, সোনালি হলুদ", fontSize = 11.5.sp) },
                    trailingIcon = if (customName.isNotEmpty()) {
                        {
                            IconButton(onClick = { customName = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.5.sp),
                    modifier = Modifier.fillMaxWidth().testTag("step_custom_color_name_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("বাতিল", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onSaveColor(selectedSwatch, customName.trim()) },
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1.2f).heightIn(min = 44.dp).testTag("step_color_save_btn")
                    ) {
                        Text("সংরক্ষণ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatchPlanOrderPreviewDialog(
    plan: BatchPrintPlanResult,
    onDismiss: () -> Unit
) {
    val precision = MarkPrecisionRegistry.current()
    // Pair of (step label & color, list of RankedStudentResult) or flat ordered entries with step metadata
    val stepByStudentId = remember(plan) {
        buildMap<String, BatchPrintStep> {
            plan.groups.filter { it.step.enabled }.forEach { grp ->
                grp.students.forEach { put(it.student.id, grp.step) }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                            color = TealSoft,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.FormatListNumbered, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column {
                            Text("প্রিন্ট পেজ সাজানো প্রিভিউ", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = SlateText)
                            Text(
                                "মোট ${bn(plan.selectedStudentCount.toString())} জন · ${bn(plan.totalPages.toString())} পৃষ্ঠা (ক্রমানুসারে)",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                HorizontalDivider(color = SlateOutline)

                if (plan.orderedStudents.isEmpty()) {
                    Text(
                        "সক্রিয় ধাপগুলোতে কোনো শিক্ষার্থী পাওয়া যায়নি।",
                        fontSize = 12.5.sp,
                        color = SlateMuted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(max = 460.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        itemsIndexed(plan.orderedStudents, key = { idx, r -> "${idx}_${r.student.id}" }) { index, ranked ->
                            val st = ranked.student
                            val ev = ranked.eval
                            val step = stepByStudentId[st.id]
                            val startPage = index * plan.pagesPerStudent + 1
                            val endPage = startPage + plan.pagesPerStudent - 1
                            val pageLabel = if (startPage == endPage) {
                                "পৃষ্ঠা ${bn(startPage.toString())}"
                            } else {
                                "পৃষ্ঠা ${bn(startPage.toString())}–${bn(endPage.toString())}"
                            }

                            Surface(
                                color = SlateBg,
                                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = TealSoft,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "#${bn((index + 1).toString())}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = st.name.ifBlank { "(নাম নেই)" },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Text(
                                                text = "${classNameBn(st.cls)} · রোল ${bn(st.roll.toString())}",
                                                fontSize = 10.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (step != null) {
                                                Surface(
                                                    color = step.paperColor.softBg(),
                                                    border = BorderStroke(1.dp, step.paperColor.borderColor()),
                                                    shape = RoundedCornerShape(5.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        if (step.hasColorTag()) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(step.paperColor.swatchColor())
                                                            )
                                                        }
                                                        val colorTag = if (step.hasColorTag()) " · ${step.colorDisplayLabelBn()}" else ""
                                                        Text(
                                                            text = "${step.titleBn}$colorTag",
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = step.paperColor.fgColor(),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (ev.hasAnyData) {
                                                Text(
                                                    text = "${fmt(ev.pct, precision)}% (${ev.grade})",
                                                    fontSize = 10.sp,
                                                    color = SlateMuted
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, SlateOutline),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = pageLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) {
                    Text("ঠিক আছে", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SaveBatchArrangementDialog(
    initialName: String = "",
    activeStepsCount: Int,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameText by remember(initialName) { mutableStateOf(initialName) }
    val suggestions = listOf("৭ রঙের বার্ষিক সেট", "মেধা ও পাস সেট", "প্রান্তিক প্রিন্ট", "অভিভাবক সভা সেট")
    var suggestionsExpanded by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(19.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("কাস্টম সাজানো সেভ করুন", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SlateText)
                        Text(
                            "${bn(activeStepsCount.toString())}টি সক্রিয় ধাপ ও রঙের ট্যাগ স্থায়ীভাবে সংরক্ষিত হবে",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = {
                            suggestionsExpanded = false
                            nameText = it.take(36)
                        },
                        label = { Text("সাজানো সেটের নাম", fontSize = 12.sp) },
                        placeholder = { Text("যেমন: ৭ রঙের বার্ষিক প্রিন্ট", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp),
                        trailingIcon = {
                            IconButton(
                                onClick = { suggestionsExpanded = !suggestionsExpanded },
                                modifier = Modifier.testTag("save_arrangement_suggestions_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = "প্রস্তাবনা দেখুন",
                                    tint = if (suggestionsExpanded) TealPrimary else SlateMuted,
                                    modifier = Modifier.rotate(if (suggestionsExpanded) 180f else 0f)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused && !wasFocused) {
                                    suggestionsExpanded = true
                                } else if (!focusState.isFocused) {
                                    suggestionsExpanded = false
                                }
                                wasFocused = focusState.isFocused
                            }
                            .testTag("save_arrangement_name_input")
                    )

                    DropdownMenu(
                        expanded = suggestionsExpanded,
                        onDismissRequest = { suggestionsExpanded = false },
                        properties = PopupProperties(focusable = false),
                        modifier = Modifier.widthIn(min = 200.dp, max = 320.dp)
                    ) {
                        suggestions.forEach { sug ->
                            val isSel = nameText.trim() == sug
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = sug,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) TealDark else SlateText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSel) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "নির্বাচিত",
                                                tint = TealPrimary,
                                                modifier = Modifier
                                                    .padding(start = 8.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    nameText = sug
                                    suggestionsExpanded = false
                                },
                                modifier = Modifier.background(if (isSel) TealSoft.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) {
                        Text("বাতিল", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val clean = nameText.trim().ifBlank { "কাস্টম সেট (${bn(activeStepsCount.toString())} ধাপ)" }
                            onSave(clean)
                        },
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1.2f).heightIn(min = 46.dp).testTag("save_arrangement_confirm_btn")
                    ) {
                        Text("সেভ করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

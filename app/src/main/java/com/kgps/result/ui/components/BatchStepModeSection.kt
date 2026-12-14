package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BatchPdfStepMarkerMode
import com.kgps.result.Settings
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.sortClassIds
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@Composable
internal fun BatchStepModeSection(
    listState: LazyListState,
    settings: Settings,
    selectedClassCount: Int,
    plan: BatchPrintPlanResult,
    activePreset: BatchStepPreset,
    activeSavedArrangementId: String?,
    savedArrangements: List<SavedBatchArrangement>,
    withinStepSort: BatchWithinStepSort,
    multiClassGrouping: BatchMultiClassGrouping,
    pdfMarkerMode: BatchPdfStepMarkerMode = BatchPdfStepMarkerMode.NONE,
    onSelectPreset: (BatchStepPreset) -> Unit,
    onSelectSavedArrangement: (SavedBatchArrangement) -> Unit,
    onDeleteSavedArrangement: (String) -> Unit,
    onSelectWithinStepSort: (BatchWithinStepSort) -> Unit,
    onToggleMultiClassGrouping: () -> Unit,
    onRequestAddCustomStep: () -> Unit,
    onRequestSaveArrangement: () -> Unit,
    onOpenOrderPreview: () -> Unit,
    onResetPreset: () -> Unit,
    onToggleStepEnabled: (String, Boolean) -> Unit,
    onMoveStep: (Int, Int) -> Unit,
    onRequestColorPick: (BatchPrintStep) -> Unit,
    onRequestEditCustomStep: (BatchPrintStep) -> Unit,
    onDeleteCustomStep: (String) -> Unit,
    onPrintSingleStep: (EvaluatedBatchStepGroup) -> Unit,
    onExportSingleStepPdf: (EvaluatedBatchStepGroup) -> Unit,
    onEmailSingleStep: (EvaluatedBatchStepGroup) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Static slim toolbar strip (never auto-hides)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            BatchStepToolbarRow(
                selectedClassCount = selectedClassCount,
                withinStepSort = withinStepSort,
                onSelectWithinStepSort = onSelectWithinStepSort,
                multiClassGrouping = multiClassGrouping,
                onToggleMultiClassGrouping = onToggleMultiClassGrouping,
                onRequestAddCustomStep = onRequestAddCustomStep,
                onRequestSaveArrangement = onRequestSaveArrangement,
                onOpenOrderPreview = onOpenOrderPreview,
                onResetPreset = onResetPreset,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }

        // Unobstructed full-height scrollable step list + presets
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "step_presets_and_saved") {
                BatchStepPresetAndSavedRow(
                    activePreset = activePreset,
                    activeSavedArrangementId = activeSavedArrangementId,
                    savedArrangements = savedArrangements,
                    onSelectPreset = onSelectPreset,
                    onSelectSavedArrangement = onSelectSavedArrangement,
                    onDeleteSavedArrangement = onDeleteSavedArrangement
                )
            }

            itemsIndexed(plan.groups, key = { _, g -> g.step.id }) { index, group ->
                BatchStepRowCard(
                    index = index,
                    totalSteps = plan.groups.size,
                    group = group,
                    settings = settings,
                    showClassBreakdown = selectedClassCount > 1,
                    pdfMarkerMode = pdfMarkerMode,
                    onToggleEnabled = { onToggleStepEnabled(group.step.id, it) },
                    onMoveUp = { onMoveStep(index, index - 1) },
                    onMoveDown = { onMoveStep(index, index + 1) },
                    onPickColor = { onRequestColorPick(group.step) },
                    onEditCustom = { onRequestEditCustomStep(group.step) },
                    onDeleteCustom = { onDeleteCustomStep(group.step.id) },
                    onPrintStep = { onPrintSingleStep(group) },
                    onExportStepPdf = { onExportSingleStepPdf(group) },
                    onEmailStep = { onEmailSingleStep(group) }
                )
            }

            if (plan.unmatchedStudents.isNotEmpty()) {
                item(key = "unmatched_notice") {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "সক্রিয় ধাপগুলোর বাইরে বাকি আছে ${bn(plan.unmatchedStudents.size.toString())} জন শিক্ষার্থী (প্রয়োজনে উপরের ধাপ চালু করুন বা কাস্টম ধাপ যোগ করুন)।",
                            fontSize = 11.5.sp,
                            color = AmberNotice,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchStepPresetAndSavedRow(
    activePreset: BatchStepPreset,
    activeSavedArrangementId: String?,
    savedArrangements: List<SavedBatchArrangement>,
    onSelectPreset: (BatchStepPreset) -> Unit,
    onSelectSavedArrangement: (SavedBatchArrangement) -> Unit,
    onDeleteSavedArrangement: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = "প্রস্তুত সেট ও সেভকৃত সাজানো",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            savedArrangements.forEach { arr ->
                val isSel = activeSavedArrangementId == arr.id
                Surface(
                    onClick = { onSelectSavedArrangement(arr) },
                    color = if (isSel) EmeraldSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isSel) EmeraldGrade else EmeraldGrade.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.testTag("batch_saved_arr_${arr.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = EmeraldGrade,
                            modifier = Modifier.size(13.dp)
                        )
                        Column {
                            Text(
                                text = arr.nameBn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) EmeraldGrade else SlateText,
                                maxLines = 1
                            )
                            Text(
                                text = "সেভকৃত · ${bn(arr.steps.count { it.enabled }.toString())} ধাপ",
                                fontSize = 9.5.sp,
                                color = EmeraldGrade,
                                maxLines = 1
                            )
                        }
                        Surface(
                            onClick = { onDeleteSavedArrangement(arr.id) },
                            color = Color.Transparent,
                            shape = CircleShape,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "সেভ করা সেট মুছুন",
                                    tint = SlateMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            BatchStepPreset.entries.forEach { preset ->
                val isSel = activeSavedArrangementId == null && activePreset == preset
                Surface(
                    onClick = { onSelectPreset(preset) },
                    color = if (isSel) TealSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.testTag("batch_preset_${preset.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = preset.labelBn,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSel) TealDark else SlateText,
                            maxLines = 1
                        )
                        Text(
                            text = preset.subtitleBn,
                            fontSize = 9.5.sp,
                            color = if (isSel) TealPrimary else SlateMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchStepToolbarRow(
    selectedClassCount: Int,
    withinStepSort: BatchWithinStepSort,
    onSelectWithinStepSort: (BatchWithinStepSort) -> Unit,
    multiClassGrouping: BatchMultiClassGrouping,
    onToggleMultiClassGrouping: () -> Unit,
    onRequestAddCustomStep: () -> Unit,
    onRequestSaveArrangement: () -> Unit,
    onOpenOrderPreview: () -> Unit,
    onResetPreset: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onRequestAddCustomStep,
            color = TealPrimary,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(32.dp).testTag("batch_add_custom_step_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text("কাস্টম ধাপ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Surface(
            onClick = onRequestSaveArrangement,
            color = EmeraldSoft,
            border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(32.dp).testTag("batch_save_arrangement_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(13.dp))
                Text("সাজানো সেভ", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = EmeraldGrade)
            }
        }

        Box {
            Surface(
                onClick = { sortMenuOpen = true },
                color = SlateSurfaceVariant,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(32.dp).testTag("batch_within_sort_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Sort, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(13.dp))
                    Text(withinStepSort.labelBn, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                }
            }
            DropdownMenu(
                expanded = sortMenuOpen,
                onDismissRequest = { sortMenuOpen = false }
            ) {
                BatchWithinStepSort.entries.forEach { opt ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                opt.labelBn,
                                fontWeight = if (opt == withinStepSort) FontWeight.Bold else FontWeight.Normal,
                                color = if (opt == withinStepSort) TealPrimary else SlateText
                            )
                        },
                        onClick = {
                            sortMenuOpen = false
                            onSelectWithinStepSort(opt)
                        }
                    )
                }
            }
        }

        if (selectedClassCount > 1) {
            Surface(
                onClick = onToggleMultiClassGrouping,
                color = TealSoft,
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(32.dp).testTag("batch_multiclass_group_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = TealDark, modifier = Modifier.size(13.dp))
                    Text(multiClassGrouping.shortBn, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                }
            }
        }

        Surface(
            onClick = onOpenOrderPreview,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(32.dp).testTag("batch_order_preview_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.FormatListNumbered, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(13.dp))
                Text("ক্রম প্রিভিউ", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
            }
        }

        Surface(
            onClick = onResetPreset,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(32.dp).testTag("batch_reset_steps_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "রিসেট", tint = SlateMuted, modifier = Modifier.size(13.dp))
                Text("রিসেট", fontSize = 10.sp, color = SlateMuted)
            }
        }
    }
}

@Composable
private fun BatchStepRowCard(
    index: Int,
    totalSteps: Int,
    group: EvaluatedBatchStepGroup,
    settings: Settings,
    showClassBreakdown: Boolean,
    pdfMarkerMode: BatchPdfStepMarkerMode = BatchPdfStepMarkerMode.NONE,
    onToggleEnabled: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onPickColor: () -> Unit,
    onEditCustom: () -> Unit,
    onDeleteCustom: () -> Unit,
    onPrintStep: () -> Unit,
    onExportStepPdf: () -> Unit,
    onEmailStep: () -> Unit = {}
) {
    val step = group.step
    val active = step.enabled
    val hasStudents = active && group.studentCount > 0
    val accent = if (active) step.paperColor.swatchColor() else SlateOutline

    val classBreakdownText = remember(group.students, showClassBreakdown, hasStudents, settings) {
        if (!showClassBreakdown || !hasStudents) ""
        else {
            val counts = group.students.groupingBy { it.student.cls }.eachCount()
            sortClassIds(counts.keys, settings).joinToString(" · ") { c ->
                "${classNameBn(c)}: ${bn((counts[c] ?: 0).toString())}"
            }
        }
    }

    Surface(
        color = if (active) MaterialTheme.colorScheme.surface else SlateBg.copy(alpha = 0.7f),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasStudents) step.paperColor.borderColor() else SlateOutline
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_step_card_${step.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left color accent strip
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Row 1: Checkbox, step order, title, live student/page count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Checkbox(
                        checked = active,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.size(24.dp).testTag("batch_step_check_${step.id}")
                    )
                    Surface(
                        color = if (active) TealSoft else SlateSurfaceVariant,
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = bn((index + 1).toString()),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) TealDark else SlateMuted,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                        )
                    }
                    Text(
                        text = step.titleBn,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) SlateText else SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = if (hasStudents) step.paperColor.softBg() else SlateBg,
                        border = BorderStroke(1.dp, if (hasStudents) step.paperColor.borderColor() else SlateOutline),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (!active) "বন্ধ"
                            else if (group.studentCount == 0) "০ জন"
                            else "${bn(group.studentCount.toString())} জন · ${bn(group.pageCount.toString())} পৃ.",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasStudents) step.paperColor.fgColor() else SlateMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Row 2: Full readable rule description
                Text(
                    text = step.displaySubtitle(),
                    fontSize = 11.sp,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 30.dp)
                )

                if (classBreakdownText.isNotEmpty()) {
                    Text(
                        text = classBreakdownText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = TealDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 30.dp)
                    )
                }

                // Row 3: Paper color picker chip + Move Up/Down + Single-step Print/Email/PDF + Custom Edit/Delete
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 30.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = onPickColor,
                            color = step.paperColor.softBg(),
                            border = BorderStroke(1.dp, step.paperColor.borderColor()),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(27.dp).testTag("batch_step_color_btn_${step.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(step.paperColor.swatchColor())
                                )
                                val colorCode = step.pdfInitialCode()
                                val chipLabel = if (pdfMarkerMode == BatchPdfStepMarkerMode.COLOR_INITIAL && colorCode.isNotEmpty()) {
                                    "${step.colorDisplayLabelBn()} · $colorCode"
                                } else {
                                    step.colorDisplayLabelBn()
                                }
                                Text(
                                    text = chipLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = step.paperColor.fgColor(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (step.isCustom) {
                            Surface(
                                onClick = onEditCustom,
                                color = SlateBg,
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.size(27.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = TealPrimary, modifier = Modifier.size(13.dp))
                                }
                            }
                            Surface(
                                onClick = onDeleteCustom,
                                color = SlateBg,
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.size(27.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(13.dp))
                                }
                            }
                        }

                        if (hasStudents) {
                            Surface(
                                onClick = onPrintStep,
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(27.dp).testTag("batch_step_print_${step.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = "এই ধাপ প্রিন্ট", tint = TealDark, modifier = Modifier.size(12.dp))
                                    Text("প্রিন্ট", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                            }
                            Surface(
                                onClick = onEmailStep,
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(27.dp).testTag("batch_step_email_${step.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "এই ধাপ শেয়ার / ইমেইল", tint = TealDark, modifier = Modifier.size(12.dp))
                                    Text("ইমেইল", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                            }
                            Surface(
                                onClick = onExportStepPdf,
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(27.dp).testTag("batch_step_pdf_${step.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = "এই ধাপ PDF", tint = TealDark, modifier = Modifier.size(12.dp))
                                    Text("PDF", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onMoveUp,
                        enabled = index > 0,
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.size(27.dp).testTag("batch_step_up_${step.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "উপরে তুলুন",
                                tint = if (index > 0) SlateText else SlateOutline,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onMoveDown,
                        enabled = index < totalSteps - 1,
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.size(27.dp).testTag("batch_step_down_${step.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "নিচে নামান",
                                tint = if (index < totalSteps - 1) SlateText else SlateOutline,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

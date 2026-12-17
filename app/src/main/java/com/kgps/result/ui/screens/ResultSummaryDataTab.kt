@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ResultSummaryComputedRow
import com.kgps.result.ResultSummaryConfig
import com.kgps.result.ResultSummaryDataSourceTerm
import com.kgps.result.ResultSummaryDocumentSpec
import com.kgps.result.ResultSummaryExamPreset
import com.kgps.result.ResultSummaryPlanner
import com.kgps.result.ResultSummaryRowEntry
import com.kgps.result.ResultSummaryYearOption
import com.kgps.result.Settings
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
internal fun ResultSummaryDataTab(
    config: ResultSummaryConfig,
    docSpec: ResultSummaryDocumentSpec,
    sessionSettings: Settings,
    yearOptions: List<ResultSummaryYearOption>,
    availableClassIds: List<Int>,
    needsFetchHint: Boolean,
    onSelectYear: (String) -> Unit,
    onSelectExamPreset: (ResultSummaryExamPreset) -> Unit,
    onSelectDataSource: (ResultSummaryDataSourceTerm) -> Unit,
    onUpdateConfig: (ResultSummaryConfig) -> Unit,
    onRequestFetchAll: () -> Unit,
    onFetchSingleClass: (Int) -> Unit,
    onToggleClassIncluded: (Int) -> Unit,
    onUpdateRow: (Int, (ResultSummaryRowEntry) -> ResultSummaryRowEntry) -> Unit
) {
    var headerFieldsExpanded by rememberSaveable { mutableStateOf(false) }

    val selectedYearOption = remember(config.selectedYearKey, yearOptions) {
        yearOptions.firstOrNull { it.key == config.selectedYearKey } ?: yearOptions.firstOrNull()
    }
    val yearDropdownOptions = remember(yearOptions) {
        yearOptions.map { it.key } + ResultSummaryPlanner.CUSTOM_YEAR_KEY
    }
    val yearValueText = if (config.selectedYearKey == ResultSummaryPlanner.CUSTOM_YEAR_KEY) {
        val custom = config.customYearText.trim()
        if (custom.isNotEmpty()) "কাস্টম: $custom" else "কাস্টম শিক্ষাবর্ষ"
    } else {
        selectedYearOption?.let { opt ->
            buildString {
                append(opt.yearText)
                if (opt.isLiveSelected) append(" (বর্তমান)")
                append(" · ${bn(opt.studentCount.toString())} জন")
            }
        } ?: docSpec.resolvedYearDisplay
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Academic Year, Exam & Fetch Controls
        SummarySectionCard(title = "শিক্ষাবর্ষ, পরীক্ষা ও ডেটা ফেচ") {
            CompactOptionDropdown(
                label = "শিক্ষাবর্ষ",
                valueText = yearValueText,
                options = yearDropdownOptions,
                isSelected = { key ->
                    if (config.selectedYearKey == ResultSummaryPlanner.CUSTOM_YEAR_KEY) {
                        key == ResultSummaryPlanner.CUSTOM_YEAR_KEY
                    } else {
                        key == (selectedYearOption?.key ?: "")
                    }
                },
                optionLabel = { key ->
                    if (key == ResultSummaryPlanner.CUSTOM_YEAR_KEY) {
                        "কাস্টম শিক্ষাবর্ষ লিখুন..."
                    } else {
                        val opt = yearOptions.firstOrNull { it.key == key }
                        if (opt != null) {
                            buildString {
                                append(opt.yearText)
                                if (opt.isLiveSelected) append(" (বর্তমান)")
                                append(" — ${bn(opt.studentCount.toString())} জন")
                            }
                        } else {
                            key
                        }
                    }
                },
                onSelect = onSelectYear,
                testTag = "result_summary_year_dropdown"
            )

            if (config.selectedYearKey == ResultSummaryPlanner.CUSTOM_YEAR_KEY) {
                OutlinedTextField(
                    value = config.customYearText,
                    onValueChange = { onUpdateConfig(config.copy(customYearText = it)) },
                    label = { Text("কাস্টম শিক্ষাবর্ষ (যেমন: ২০২৫)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("result_summary_custom_year_input")
                )
            }

            CompactOptionDropdown(
                label = "পরীক্ষার নাম",
                valueText = config.examPreset.labelBn,
                options = ResultSummaryExamPreset.entries,
                isSelected = { it == config.examPreset },
                optionLabel = { it.labelBn },
                onSelect = onSelectExamPreset,
                testTag = "result_summary_exam_dropdown"
            )

            if (config.examPreset == ResultSummaryExamPreset.CUSTOM) {
                OutlinedTextField(
                    value = config.customExamName,
                    onValueChange = { onUpdateConfig(config.copy(customExamName = it)) },
                    label = { Text("কাস্টম পরীক্ষার নাম (যেমন: অর্ধবার্ষিক পরীক্ষা)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("result_summary_custom_exam_input")
                )
            }

            CompactOptionDropdown(
                label = "অটো ফেচ ডেটা উৎস",
                valueText = config.dataSourceTerm.labelBn,
                options = ResultSummaryDataSourceTerm.entries,
                isSelected = { it == config.dataSourceTerm },
                optionLabel = { it.labelBn },
                onSelect = onSelectDataSource,
                testTag = "result_summary_source_dropdown"
            )

            if (needsFetchHint) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberNotice,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "ম্যানুয়াল সম্পাদনা থাকায় ডেটা নিজে থেকে বদলায়নি। নতুন ফলাফল আনতে নিচের ফেচ বাটন চাপুন।",
                            fontSize = 11.5.sp,
                            color = SlateText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = onRequestFetchAll,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("result_summary_fetch_btn")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (config.dataSourceTerm == ResultSummaryDataSourceTerm.NONE) {
                        "ফাঁকা ছক তৈরি / শিক্ষার্থী সংখ্যা আনুন"
                    } else {
                        "রেজাল্ট ডেটা পুনরায় ফেচ করুন"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White
                )
            }
        }

        // 2. Collapsible School & Title Overrides
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { headerFieldsExpanded = !headerFieldsExpanded }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("result_summary_header_edit_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "বিদ্যালয় নাম, ঠিকানা ও শিরোনাম এডিট",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = SlateText
                        )
                        Text(
                            text = docSpec.titleLine,
                            fontSize = 11.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (headerFieldsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (headerFieldsExpanded) "সংকুচিত করুন" else "বিস্তারিত খুলুন",
                        tint = SlateMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                AnimatedVisibility(visible = headerFieldsExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
                        OutlinedTextField(
                            value = config.schoolNameOverride,
                            onValueChange = { onUpdateConfig(config.copy(schoolNameOverride = it)) },
                            label = { Text("বিদ্যালয়ের নাম (ফাঁকা = সেটিংস থেকে)", fontSize = 11.5.sp) },
                            placeholder = { Text(sessionSettings.school.ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" }, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("result_summary_school_input")
                        )
                        OutlinedTextField(
                            value = config.schoolAddressOverride,
                            onValueChange = { onUpdateConfig(config.copy(schoolAddressOverride = it)) },
                            label = { Text("ঠিকানা (ফাঁকা = সেটিংস থেকে)", fontSize = 11.5.sp) },
                            placeholder = { Text(sessionSettings.schoolAddress, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("result_summary_address_input")
                        )
                        OutlinedTextField(
                            value = config.customTitle,
                            onValueChange = { onUpdateConfig(config.copy(customTitle = it)) },
                            label = { Text("কাস্টম শিরোনাম (ফাঁকা = অটো)", fontSize = 11.5.sp) },
                            placeholder = {
                                Text(
                                    config.examPreset.composeTitle(docSpec.resolvedYearDisplay, config.customExamName),
                                    fontSize = 12.sp
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("result_summary_title_input")
                        )
                    }
                }
            }
        }

        // 3. Class Inclusion Chips
        val rowByClass = remember(config.rows) { config.rows.associateBy { it.classId } }
        SummarySectionCard(title = "কোন শ্রেণিগুলো থাকবে") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                availableClassIds.forEach { clsId ->
                    val included = rowByClass[clsId]?.included ?: (clsId in 1..5)
                    FilterChip(
                        selected = included,
                        onClick = { onToggleClassIncluded(clsId) },
                        label = { Text(classShortBn(clsId, sessionSettings), fontSize = 12.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected = included),
                        modifier = Modifier.testTag("result_summary_cls_chip_$clsId")
                    )
                }
            }
        }

        // 4. Class-wise Editable Rows
        SummarySectionCard(
            title = "শ্রেণিভিত্তিক ফলাফল (এডিট যোগ্য)",
            subtitle = "নম্বর তোলা না থাকলে সারি ফাঁকা থাকে। অকৃতকার্য ও কৃতকার্যের হার স্বয়ংক্রিয়ভাবে হিসাব হবে।"
        ) {
            if (docSpec.rows.isEmpty()) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "উপরের তালিকা থেকে কমপক্ষে একটি শ্রেণি নির্বাচন করুন।",
                        fontSize = 12.sp,
                        color = SlateText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    docSpec.rows.forEach { computed ->
                        ResultSummaryRowEditorCard(
                            computed = computed,
                            onFetchRow = { onFetchSingleClass(computed.entry.classId) },
                            onUpdate = { transform -> onUpdateRow(computed.entry.classId, transform) }
                        )
                    }
                }
            }
        }

        // 5. Total Row Summary & Overrides
        SummarySectionCard(title = "মোট সারি (অটো যোগফল)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TotalStatPill("মোট", docSpec.totals.totalDisplay.ifBlank { "—" }, Modifier.weight(1f))
                TotalStatPill("অংশগ্রহণ", docSpec.totals.appearedDisplay.ifBlank { "—" }, Modifier.weight(1f))
                TotalStatPill("কৃতকার্য", docSpec.totals.passedDisplay.ifBlank { "—" }, Modifier.weight(1f))
                TotalStatPill("অকৃতকার্য", docSpec.totals.failedDisplay.ifBlank { "—" }, Modifier.weight(1f))
                TotalStatPill("হার", docSpec.totals.passRateDisplay.ifBlank { "—" }, Modifier.weight(1f), highlight = true)
            }

            SummarySwitchRow(
                title = "মোট সারিতে কৃতকার্যের হার দেখান",
                subtitle = "বন্ধ করলে মোট ঘরের হার ফাঁকা থাকবে",
                checked = config.showTotalPassRate,
                onCheckedChange = { onUpdateConfig(config.copy(showTotalPassRate = it)) },
                testTag = "result_summary_total_rate_switch"
            )

            if (config.showTotalPassRate) {
                OutlinedTextField(
                    value = config.totalPassRateOverrideText,
                    onValueChange = { onUpdateConfig(config.copy(totalPassRateOverrideText = it)) },
                    label = { Text("মোট হার কাস্টম (ফাঁকা = অটো)", fontSize = 11.5.sp) },
                    placeholder = { Text(docSpec.totals.passRateDisplay.ifBlank { "যেমন: ৮২%" }, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("result_summary_total_rate_input")
                )
            }

            OutlinedTextField(
                value = config.totalRemarkText,
                onValueChange = { onUpdateConfig(config.copy(totalRemarkText = it)) },
                label = { Text("মোট সারির মন্তব্য (ঐচ্ছিক)", fontSize = 11.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("result_summary_total_remark_input")
            )
        }
    }
}

@Composable
private fun TotalStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        color = if (highlight) TealSoft else SlateSurfaceVariant,
        border = BorderStroke(1.dp, if (highlight) TealPrimary.copy(alpha = 0.35f) else SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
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
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (highlight) TealDark else SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ResultSummaryRowEditorCard(
    computed: ResultSummaryComputedRow,
    onFetchRow: () -> Unit,
    onUpdate: ((ResultSummaryRowEntry) -> ResultSummaryRowEntry) -> Unit
) {
    val entry = computed.entry
    var showOverrides by rememberSaveable(entry.classId) {
        mutableStateOf(entry.failedOverrideText.isNotBlank() || entry.passRateOverrideText.isNotBlank())
    }

    Surface(
        color = SlateBg,
        border = BorderStroke(
            1.dp,
            if (computed.validationWarning != null) RoseDanger.copy(alpha = 0.65f) else SlateOutline
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("result_summary_row_card_${entry.classId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${computed.serialText}. ${computed.classLabelText} শ্রেণি",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = SlateText
                )
                val (badgeText, badgeBg, badgeFg) = when {
                    entry.isManuallyEdited -> Triple("সম্পাদিত", AmberBg, AmberNotice)
                    computed.isBlankMarksRow -> Triple("ফাঁকা", SlateSurfaceVariant, SlateMuted)
                    else -> Triple("অটো", EmeraldSoft, EmeraldGrade)
                }
                Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (computed.failedDisplay.isNotEmpty() || computed.passRateDisplay.isNotEmpty()) {
                    Text(
                        text = buildString {
                            if (computed.failedDisplay.isNotEmpty()) append("অকৃত: ${computed.failedDisplay}")
                            if (computed.failedDisplay.isNotEmpty() && computed.passRateDisplay.isNotEmpty()) append(" · ")
                            if (computed.passRateDisplay.isNotEmpty()) append(computed.passRateDisplay)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onFetchRow,
                    modifier = Modifier.testTag("result_summary_row_fetch_${entry.classId}")
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "${computed.classLabelText} শ্রেণির ডেটা পুনরায় ফেচ করুন",
                        tint = TealPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = entry.totalText,
                    onValueChange = { v ->
                        onUpdate { it.copy(totalText = v.take(6), isManuallyEdited = true) }
                    },
                    label = { Text("মোট", fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_summary_total_${entry.classId}")
                )
                OutlinedTextField(
                    value = entry.appearedText,
                    onValueChange = { v ->
                        onUpdate { it.copy(appearedText = v.take(6), isManuallyEdited = true) }
                    },
                    label = { Text("অংশগ্রহণ", fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_summary_appeared_${entry.classId}")
                )
                OutlinedTextField(
                    value = entry.passedText,
                    onValueChange = { v ->
                        onUpdate { it.copy(passedText = v.take(6), isManuallyEdited = true) }
                    },
                    label = { Text("কৃতকার্য", fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_summary_passed_${entry.classId}")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = entry.remark,
                    onValueChange = { v ->
                        onUpdate { it.copy(remark = v, isManuallyEdited = true) }
                    },
                    label = { Text("মন্তব্য (ঐচ্ছিক)", fontSize = 10.5.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_summary_remark_${entry.classId}")
                )
                TextButton(
                    onClick = { showOverrides = !showOverrides },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("result_summary_override_toggle_${entry.classId}")
                ) {
                    Text(
                        text = if (showOverrides) "কম" else "কাস্টম\nহার",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        lineHeight = 13.sp
                    )
                }
            }

            AnimatedVisibility(visible = showOverrides) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp, top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = entry.failedOverrideText,
                            onValueChange = { v ->
                                onUpdate { it.copy(failedOverrideText = v.take(6), isManuallyEdited = true) }
                            },
                            label = { Text("অকৃতকার্য (অটো)", fontSize = 10.5.sp, maxLines = 1) },
                            placeholder = { Text(computed.failedDisplay.ifBlank { "অটো" }, fontSize = 11.5.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = entry.passRateOverrideText,
                            onValueChange = { v ->
                                onUpdate { it.copy(passRateOverrideText = v.take(10), isManuallyEdited = true) }
                            },
                            label = { Text("হার (অটো)", fontSize = 10.5.sp, maxLines = 1) },
                            placeholder = { Text(computed.passRateDisplay.ifBlank { "অটো" }, fontSize = 11.5.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (computed.validationWarning != null) {
                Surface(
                    color = RoseBg,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp)
                ) {
                    Text(
                        text = "সতর্কতা: ${computed.validationWarning}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = RoseDanger,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

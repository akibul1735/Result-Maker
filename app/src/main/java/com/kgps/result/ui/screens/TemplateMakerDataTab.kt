package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.ResultSummaryYearOption
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateColumnDef
import com.kgps.result.TemplateColumnGroup
import com.kgps.result.TemplateDataSource
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.TemplateTotalMode
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private val TERM_OPTIONS = listOf(
    1 to "১ম প্রান্তিক",
    2 to "২য় প্রান্তিক",
    3 to "৩য় প্রান্তিক",
    0 to "বার্ষিক চূড়ান্ত (গড়)"
)

@Composable
internal fun TemplateMakerDataTab(
    template: SavedTemplate,
    docSpec: TemplateDocumentSpec,
    settings: Settings,
    yearOptions: List<ResultSummaryYearOption>,
    availableClassIds: List<Int>,
    attendanceMonths: List<MonthlyAttendanceFile>,
    focusRowsRequest: Int,
    onRequestFetchData: () -> Unit,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val fieldOptions = remember(template.dataSource, settings, template.selectedClassId) {
        TemplateFieldCatalog.optionsFor(template.dataSource, settings, template.selectedClassId)
    }
    var expandSource by rememberSaveable { mutableStateOf(true) }
    var expandRows by rememberSaveable { mutableStateOf(false) }
    var expandCols by rememberSaveable { mutableStateOf(false) }
    var expandGroups by rememberSaveable { mutableStateOf(false) }

    var expandedColId by remember(template.id) { mutableStateOf<String?>(null) }
    var newGroupLabel by remember { mutableStateOf("") }
    var newGroupStart by remember { mutableIntStateOf(0) }
    var newGroupSpan by remember { mutableIntStateOf(2) }

    LaunchedEffect(focusRowsRequest) {
        if (focusRowsRequest > 0) {
            expandRows = true
            expandSource = false
            expandCols = false
            expandGroups = false
        }
    }

    val allExpanded = expandSource && (!template.showTable || (expandRows && expandCols && expandGroups))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TmTabExpandBar(
            hint = "${template.dataSource.shortBn} · ${bn(docSpec.rows.size.toString())} সারি · ${bn(docSpec.columns.size.toString())} কলাম",
            allExpanded = allExpanded,
            onToggleAll = {
                val target = !allExpanded
                expandSource = target
                expandRows = target
                expandCols = target
                expandGroups = target
            }
        )

        // 1. Source & Filters
        val sourceSummary = buildString {
            append(template.dataSource.shortBn)
            append(" · ${docSpec.resolvedYearDisplay}")
            if (template.dataSource == TemplateDataSource.STUDENTS) {
                append(" · ${template.selectedClassId?.let { classNameBn(it, settings) } ?: "সকল"}")
            }
        }
        TmCollapsibleGroupCard(
            title = "তথ্যের উৎস ও ফিল্টার",
            summary = sourceSummary,
            icon = Icons.Rounded.FilterList,
            expanded = expandSource,
            onToggle = { expandSource = !expandSource }
        ) {
            CompactOptionDropdown(
                label = "ডেটা উৎস",
                valueText = template.dataSource.labelBn,
                options = TemplateDataSource.entries,
                isSelected = { it == template.dataSource },
                optionLabel = { it.labelBn },
                onSelect = { src ->
                    if (src != template.dataSource) {
                        onUpdateTemplate(
                            template.copy(
                                dataSource = src,
                                cellOverrides = emptyMap(),
                                excludedRowKeys = emptySet(),
                                customRows = emptyList()
                            )
                        )
                    }
                },
                testTag = "template_maker_datasource_dropdown"
            )

            if (template.dataSource != TemplateDataSource.CUSTOM_BLANK && template.dataSource != TemplateDataSource.CHILD_SURVEY) {
                val activeYear = yearOptions.firstOrNull { it.key == template.selectedYearKey } ?: yearOptions.firstOrNull()
                if (yearOptions.isNotEmpty()) {
                    CompactOptionDropdown(
                        label = "শিক্ষাবর্ষ",
                        valueText = activeYear?.let { "${bn(it.yearText)} (${bn(it.studentCount.toString())} জন)" } ?: bn(settings.year),
                        options = yearOptions,
                        isSelected = { it.key == activeYear?.key },
                        optionLabel = { "${bn(it.yearText)} (${bn(it.studentCount.toString())} জন)" },
                        onSelect = { opt -> onUpdateTemplate(template.copy(selectedYearKey = opt.key)) }
                    )
                }
            }

            if (template.dataSource == TemplateDataSource.STUDENTS) {
                val classChoices: List<Int?> = listOf(null) + availableClassIds
                CompactOptionDropdown(
                    label = "শ্রেণি",
                    valueText = template.selectedClassId?.let { classNameBn(it, settings) } ?: "সকল শ্রেণি",
                    options = classChoices,
                    isSelected = { it == template.selectedClassId },
                    optionLabel = { cls -> cls?.let { classNameBn(it, settings) } ?: "সকল শ্রেণি" },
                    onSelect = { cls -> onUpdateTemplate(template.copy(selectedClassId = cls)) }
                )
            }

            if (template.dataSource == TemplateDataSource.STUDENTS || template.dataSource == TemplateDataSource.CLASS_SUMMARY) {
                val activeTerm = TERM_OPTIONS.firstOrNull { it.first == template.selectedTerm } ?: TERM_OPTIONS[2]
                CompactOptionDropdown(
                    label = "পরীক্ষা / প্রান্তিক",
                    valueText = activeTerm.second,
                    options = TERM_OPTIONS,
                    isSelected = { it.first == activeTerm.first },
                    optionLabel = { it.second },
                    onSelect = { (t, _) -> onUpdateTemplate(template.copy(selectedTerm = t)) }
                )
            }

            if (template.dataSource == TemplateDataSource.ATTENDANCE_CLASS) {
                if (attendanceMonths.isEmpty()) {
                    Text(
                        text = "এখনো কোনো মাসের হাজিরা সংরক্ষিত নেই।",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                } else {
                    val activeAtt = attendanceMonths.firstOrNull {
                        it.year == template.attendanceYear && it.month == template.attendanceMonth
                    } ?: attendanceMonths.first()
                    CompactOptionDropdown(
                        label = "হাজিরার মাস",
                        valueText = "${returnMonthNameBn(activeAtt.month)} ${bn(activeAtt.year.toString())}",
                        options = attendanceMonths,
                        isSelected = { it.year == activeAtt.year && it.month == activeAtt.month },
                        optionLabel = { "${returnMonthNameBn(it.month)} ${bn(it.year.toString())}" },
                        onSelect = { mf ->
                            onUpdateTemplate(template.copy(attendanceYear = mf.year, attendanceMonth = mf.month))
                        }
                    )
                }
            }

            if (template.dataSource == TemplateDataSource.CUSTOM_BLANK) {
                SummaryStepperRow(
                    label = "ন্যূনতম ফাঁকা সারি",
                    valueText = bn(template.safeMinBlankRows.toString()),
                    onDecrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows - 1).coerceAtLeast(1))) },
                    onIncrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows + 1).coerceAtMost(60))) },
                    canDecrement = template.safeMinBlankRows > 1,
                    canIncrement = template.safeMinBlankRows < 60
                )
            }

            SummarySegmentedRow(
                label = "সংখ্যার ভাষা",
                options = TabulationNumeralMode.entries,
                selected = template.numeralMode,
                optionLabel = { if (it == TabulationNumeralMode.BENGALI) "বাংলা (১২৩)" else "English (123)" },
                onSelect = { onUpdateTemplate(template.copy(numeralMode = it)) }
            )

            OutlinedButton(
                onClick = onRequestFetchData,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("অ্যাপের ডেটা পুনরায় ফেচ করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
            }
        }

        if (template.showTable) {
            // 2. Rows & Cell Data Editor
            val rowSummary = buildList {
                add("${bn(docSpec.rows.size.toString())} চালু")
                if (docSpec.excludedRowCount > 0) add("${bn(docSpec.excludedRowCount.toString())} বাদ")
                if (template.customRows.isNotEmpty()) add("${bn(template.customRows.size.toString())} নতুন")
            }.joinToString(" · ")
            TmCollapsibleGroupCard(
                title = "সারি ও ডেটা এডিট",
                summary = rowSummary.ifBlank { "কোনো সারি নেই" },
                icon = Icons.Rounded.EditNote,
                badgeText = bn(docSpec.rows.size.toString()),
                expanded = expandRows,
                onToggle = { expandRows = !expandRows },
                testTag = "template_maker_rows_group"
            ) {
                TemplateMakerRowsEditor(
                    template = template,
                    docSpec = docSpec,
                    onUpdateTemplate = onUpdateTemplate,
                    onShowMessage = onShowMessage
                )
            }

            // 3. Columns (show/hide, add, duplicate, reorder, default value, delete)
            val cols = template.columns
            val visibleCount = cols.count { it.visible }
            val colSummary = buildList {
                add("${bn(docSpec.mappedColumnCount.toString())} অটো")
                if (docSpec.unmappedColumnCount > 0) add("${bn(docSpec.unmappedColumnCount.toString())} ফাঁকা")
                if (docSpec.hiddenColumnCount > 0) add("${bn(docSpec.hiddenColumnCount.toString())} বাদ")
            }.joinToString(" · ")
            TmCollapsibleGroupCard(
                title = "কলাম ব্যবস্থাপনা",
                summary = colSummary,
                icon = Icons.Rounded.ViewColumn,
                badgeText = "${bn(visibleCount.toString())}/${bn(cols.size.toString())}",
                expanded = expandCols,
                onToggle = { expandCols = !expandCols },
                testTag = "template_maker_cols_group"
            ) {
                cols.forEachIndexed { idx, col ->
                    val expanded = expandedColId == col.id
                    val isMapped = TemplateFieldCatalog.isKnownAutoMappedKey(col.fieldKey)
                    val fieldLabel = TemplateFieldCatalog.labelFor(col.fieldKey, template.dataSource, settings)
                    val canHide = !col.visible || visibleCount > 1

                    fun updateCol(transform: (TemplateColumnDef) -> TemplateColumnDef) {
                        onUpdateTemplate(
                            template.copy(columns = cols.mapIndexed { i, c -> if (i == idx) transform(c) else c })
                        )
                    }

                    Surface(
                        color = if (col.visible) SlateBg else AmberBg.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (col.visible) SlateOutline else AmberNotice.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { expandedColId = if (expanded) null else col.id }
                                    .padding(start = 10.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f).padding(vertical = 5.dp)) {
                                    Text(
                                        text = "${bn((idx + 1).toString())}. ${col.header.ifBlank { "কলাম ${idx + 1}" }}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (col.visible) SlateText else SlateMuted,
                                        textDecoration = if (col.visible) TextDecoration.None else TextDecoration.LineThrough,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = when {
                                            !col.visible -> AmberBg
                                            isMapped -> EmeraldSoft
                                            else -> AmberBg
                                        },
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = when {
                                                !col.visible -> "লুকানো (বাদ দেওয়া)"
                                                isMapped -> "অটো: $fieldLabel"
                                                col.defaultValue.isNotBlank() -> "স্থির: ${col.defaultValue}"
                                                else -> "ফাঁকা (হাতে পূরণ)"
                                            },
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (col.visible && isMapped) EmeraldGrade else AmberNotice,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    enabled = canHide,
                                    onClick = { updateCol { it.copy(visible = !it.visible) } },
                                    modifier = Modifier.testTag("template_maker_toggle_col_${col.id}")
                                ) {
                                    Icon(
                                        imageVector = if (col.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = if (col.visible) "কলাম বাদ দিন" else "কলাম দেখান",
                                        tint = if (!canHide) SlateOutline else if (col.visible) TealDark else AmberNotice,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (expanded) "সংকুচিত করুন" else "সম্পাদনা করুন",
                                    tint = SlateMuted,
                                    modifier = Modifier.padding(end = 6.dp).size(19.dp)
                                )
                            }

                            if (expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = col.header,
                                        onValueChange = { txt -> updateCol { it.copy(header = txt) } },
                                        label = { Text("কলাম শিরোনাম", fontSize = 11.5.sp) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    CompactOptionDropdown(
                                        label = "অ্যাপের কোন তথ্য বসবে",
                                        valueText = fieldLabel,
                                        options = fieldOptions,
                                        isSelected = { it.key == col.fieldKey },
                                        optionLabel = { it.labelBn },
                                        onSelect = { opt -> updateCol { it.copy(fieldKey = opt.key) } }
                                    )
                                    if (col.fieldKey.isBlank() || col.fieldKey == "blank") {
                                        OutlinedTextField(
                                            value = col.defaultValue,
                                            onValueChange = { txt -> updateCol { it.copy(defaultValue = txt) } },
                                            label = { Text("ডিফল্ট মান / টোকেন (ঐচ্ছিক)", fontSize = 11.sp) },
                                            placeholder = { Text("যেমন: ১০০ বা {{year}} বা ফাঁকা", fontSize = 11.sp) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    SummarySegmentedRow(
                                        label = "অ্যালাইনমেন্ট",
                                        options = TemplateAlign.entries,
                                        selected = col.align,
                                        optionLabel = { it.labelBn },
                                        onSelect = { a -> updateCol { it.copy(align = a) } }
                                    )
                                    SummaryStepperRow(
                                        label = "আপেক্ষিক প্রস্থ",
                                        valueText = bn(String.format(Locale.US, "%.1f", col.widthWeight)),
                                        onDecrement = {
                                            val next = (((col.widthWeight - 0.2f) * 10f).roundToInt() / 10f).coerceAtLeast(0.4f)
                                            updateCol { it.copy(widthWeight = next) }
                                        },
                                        onIncrement = {
                                            val next = (((col.widthWeight + 0.2f) * 10f).roundToInt() / 10f).coerceAtMost(5.0f)
                                            updateCol { it.copy(widthWeight = next) }
                                        },
                                        canDecrement = col.widthWeight > 0.45f,
                                        canIncrement = col.widthWeight < 4.95f
                                    )
                                    SummarySwitchRow(
                                        title = "লেখা বোল্ড (Bold)",
                                        checked = col.bold,
                                        onCheckedChange = { b -> updateCol { it.copy(bold = b) } }
                                    )
                                    if (template.showTotalRow) {
                                        CompactOptionDropdown(
                                            label = "মোট সারির হিসাব",
                                            valueText = col.totalMode.labelBn,
                                            options = TemplateTotalMode.entries,
                                            isSelected = { it == col.totalMode },
                                            optionLabel = { it.labelBn },
                                            onSelect = { tm -> updateCol { it.copy(totalMode = tm) } }
                                        )
                                        if (col.totalMode == TemplateTotalMode.CUSTOM) {
                                            OutlinedTextField(
                                                value = col.totalCustomText,
                                                onValueChange = { txt -> updateCol { it.copy(totalCustomText = txt) } },
                                                label = { Text("নিজস্ব মোট লেখা", fontSize = 11.5.sp) },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                val mutable = cols.toMutableList()
                                                mutable.add(idx - 1, mutable.removeAt(idx))
                                                onUpdateTemplate(template.copy(columns = mutable, headerGroups = emptyList()))
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "বামে নিন", tint = if (idx > 0) TealDark else SlateMuted)
                                        }
                                        IconButton(
                                            enabled = idx < cols.lastIndex,
                                            onClick = {
                                                val mutable = cols.toMutableList()
                                                mutable.add(idx + 1, mutable.removeAt(idx))
                                                onUpdateTemplate(template.copy(columns = mutable, headerGroups = emptyList()))
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "ডানে নিন", tint = if (idx < cols.lastIndex) TealDark else SlateMuted)
                                        }
                                        if (cols.size < 24) {
                                            IconButton(
                                                onClick = {
                                                    val copy = col.copy(
                                                        id = "c_${UUID.randomUUID().toString().take(6)}",
                                                        header = "${col.header} ২",
                                                        visible = true
                                                    )
                                                    val mutable = cols.toMutableList()
                                                    mutable.add(idx + 1, copy)
                                                    onUpdateTemplate(template.copy(columns = mutable, headerGroups = emptyList()))
                                                    expandedColId = copy.id
                                                }
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "কলাম কপি করুন", tint = TealDark, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (cols.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    val remaining = cols.filterIndexed { i, _ -> i != idx }
                                                    val ensured = if (remaining.none { it.visible }) {
                                                        remaining.mapIndexed { i, c -> if (i == 0) c.copy(visible = true) else c }
                                                    } else remaining
                                                    onUpdateTemplate(template.copy(columns = ensured, headerGroups = emptyList()))
                                                }
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "কলাম মুছুন", tint = RoseDanger)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (cols.size < 24) {
                    OutlinedButton(
                        onClick = {
                            val newCol = TemplateColumnDef(
                                id = "c_${UUID.randomUUID().toString().take(6)}",
                                header = "কলাম ${bn((cols.size + 1).toString())}"
                            )
                            onUpdateTemplate(template.copy(columns = cols + newCol))
                            expandedColId = newCol.id
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_add_col_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("নতুন কলাম যোগ করুন", fontSize = 12.sp)
                    }
                }
                if (docSpec.hiddenColumnCount > 0) {
                    OutlinedButton(
                        onClick = {
                            onUpdateTemplate(template.copy(columns = cols.map { it.copy(visible = true) }))
                            onShowMessage("সব লুকানো কলাম ফিরিয়ে আনা হয়েছে")
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("সব লুকানো কলাম দেখান (${bn(docSpec.hiddenColumnCount.toString())})", fontSize = 11.5.sp)
                    }
                }
            }

            // 4. Merged / Grouped Headers
            if (cols.size >= 2) {
                TmCollapsibleGroupCard(
                    title = "যুক্ত হেডার (Merged)",
                    summary = if (template.headerGroups.isEmpty()) "কোনো গ্রুপ নেই" else "${bn(template.headerGroups.size.toString())}টি গ্রুপ",
                    icon = Icons.Rounded.ViewWeek,
                    badgeText = if (template.headerGroups.isEmpty()) null else bn(template.headerGroups.size.toString()),
                    expanded = expandGroups,
                    onToggle = { expandGroups = !expandGroups }
                ) {
                    template.headerGroups.forEachIndexed { gIdx, g ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${g.label} (কলাম ${bn((g.startCol + 1).toString())}–${bn((g.startCol + g.span).toString())})",
                                fontSize = 12.sp,
                                color = SlateText,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    onUpdateTemplate(template.copy(headerGroups = template.headerGroups.filterIndexed { i, _ -> i != gIdx }))
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "গ্রুপ মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newGroupLabel,
                        onValueChange = { newGroupLabel = it },
                        label = { Text("নতুন গ্রুপ শিরোনাম", fontSize = 11.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val safeStart = newGroupStart.coerceIn(0, (cols.size - 2).coerceAtLeast(0))
                    val maxSpan = (cols.size - safeStart).coerceAtLeast(2)
                    val safeSpan = newGroupSpan.coerceIn(2, maxSpan)
                    SummaryStepperRow(
                        label = "শুরুর কলাম",
                        valueText = bn((safeStart + 1).toString()),
                        onDecrement = { newGroupStart = (safeStart - 1).coerceAtLeast(0) },
                        onIncrement = { newGroupStart = (safeStart + 1).coerceAtMost(cols.size - 2) },
                        canDecrement = safeStart > 0,
                        canIncrement = safeStart < cols.size - 2
                    )
                    SummaryStepperRow(
                        label = "কয়টি কলাম যুক্ত হবে",
                        valueText = bn(safeSpan.toString()),
                        onDecrement = { newGroupSpan = (safeSpan - 1).coerceAtLeast(2) },
                        onIncrement = { newGroupSpan = (safeSpan + 1).coerceAtMost(maxSpan) },
                        canDecrement = safeSpan > 2,
                        canIncrement = safeSpan < maxSpan
                    )
                    OutlinedButton(
                        enabled = newGroupLabel.isNotBlank(),
                        onClick = {
                            val next = template.headerGroups + TemplateColumnGroup(newGroupLabel.trim(), safeStart, safeSpan)
                            onUpdateTemplate(template.copy(headerGroups = next))
                            newGroupLabel = ""
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("+ যুক্ত হেডার যোগ করুন", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

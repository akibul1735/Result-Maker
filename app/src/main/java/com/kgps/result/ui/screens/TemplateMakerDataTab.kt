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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
    onUpdateTemplate: (SavedTemplate) -> Unit
) {
    val fieldOptions = remember(template.dataSource, settings, template.selectedClassId) {
        TemplateFieldCatalog.optionsFor(template.dataSource, settings, template.selectedClassId)
    }
    var expandedColId by remember(template.id) { mutableStateOf<String?>(null) }
    var editingRowIndex by remember(template.id, docSpec.rows.size) {
        mutableIntStateOf(0)
    }
    var newGroupLabel by remember { mutableStateOf("") }
    var newGroupStart by remember { mutableIntStateOf(0) }
    var newGroupSpan by remember { mutableIntStateOf(2) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Data Source & Filters
        SummarySectionCard(
            title = "ডেটা উৎস ও ফিল্টার",
            subtitle = "কোন ডেটা দিয়ে টেমপ্লেট অটো-ফিল হবে তা নির্বাচন করুন।"
        ) {
            CompactOptionDropdown(
                label = "ডেটা উৎস",
                valueText = template.dataSource.labelBn,
                options = TemplateDataSource.entries,
                isSelected = { it == template.dataSource },
                optionLabel = { it.labelBn },
                onSelect = { src -> onUpdateTemplate(template.copy(dataSource = src, cellOverrides = emptyMap())) },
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
                    onSelect = { cls -> onUpdateTemplate(template.copy(selectedClassId = cls, cellOverrides = emptyMap())) }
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
                        text = "এখনো কোনো মাসের হাজিরা সংরক্ষিত নেই। হাজিরা মডিউলে ডেটা দিলে এখানে দেখাবে।",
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

            SummarySegmentedRow(
                label = "সংখ্যার ভাষা",
                options = TabulationNumeralMode.entries,
                selected = template.numeralMode,
                optionLabel = { if (it == TabulationNumeralMode.BENGALI) "বাংলা (১২৩)" else "English (123)" },
                onSelect = { onUpdateTemplate(template.copy(numeralMode = it)) }
            )
        }

        // 2. Columns & Field Mapping
        if (template.showTable) {
            SummarySectionCard(
                title = "কলাম ও ডেটা ম্যাপিং (${bn(template.columns.size.toString())})",
                subtitle = "${bn(docSpec.mappedColumnCount.toString())}টি অটো-ম্যাপড · ${bn(docSpec.unmappedColumnCount.toString())}টি ফাঁকা/ম্যানুয়াল"
            ) {
                val cols = template.columns
                cols.forEachIndexed { idx, col ->
                    val expanded = expandedColId == col.id
                    val isMapped = TemplateFieldCatalog.isKnownAutoMappedKey(col.fieldKey)
                    val fieldLabel = TemplateFieldCatalog.labelFor(col.fieldKey, template.dataSource, settings)
                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { expandedColId = if (expanded) null else col.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${bn((idx + 1).toString())}. ${col.header.ifBlank { "কলাম ${idx + 1}" }}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = if (isMapped) EmeraldSoft else AmberBg,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (isMapped) "অটো: $fieldLabel" else "ফাঁকা (হাতে পূরণ)",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isMapped) EmeraldGrade else AmberNotice,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (expanded) "সংকুচিত করুন" else "সম্পাদনা করুন",
                                    tint = SlateMuted
                                )
                            }

                            if (expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    fun updateCol(transform: (TemplateColumnDef) -> TemplateColumnDef) {
                                        onUpdateTemplate(
                                            template.copy(columns = cols.mapIndexed { i, c -> if (i == idx) transform(c) else c })
                                        )
                                    }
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
                                    SummarySegmentedRow(
                                        label = "অ্যালাইনমেন্ট",
                                        options = TemplateAlign.entries,
                                        selected = col.align,
                                        optionLabel = { it.labelBn },
                                        onSelect = { a -> updateCol { it.copy(align = a) } }
                                    )
                                    SummaryStepperRow(
                                        label = "কলামের আপেক্ষিক প্রস্থ",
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                val mutable = cols.toMutableList()
                                                val item = mutable.removeAt(idx)
                                                mutable.add(idx - 1, item)
                                                onUpdateTemplate(template.copy(columns = mutable, headerGroups = emptyList()))
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "বামে নিন", tint = if (idx > 0) TealDark else SlateMuted)
                                        }
                                        IconButton(
                                            enabled = idx < cols.lastIndex,
                                            onClick = {
                                                val mutable = cols.toMutableList()
                                                val item = mutable.removeAt(idx)
                                                mutable.add(idx + 1, item)
                                                onUpdateTemplate(template.copy(columns = mutable, headerGroups = emptyList()))
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "ডানে নিন", tint = if (idx < cols.lastIndex) TealDark else SlateMuted)
                                        }
                                        if (cols.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    onUpdateTemplate(
                                                        template.copy(
                                                            columns = cols.filterIndexed { i, _ -> i != idx },
                                                            headerGroups = emptyList()
                                                        )
                                                    )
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

                if (cols.size < 18) {
                    OutlinedButton(
                        onClick = {
                            val newCol = TemplateColumnDef(
                                id = "c_${UUID.randomUUID().toString().take(6)}",
                                header = "কলাম ${bn((cols.size + 1).toString())}"
                            )
                            onUpdateTemplate(template.copy(columns = cols + newCol))
                            expandedColId = newCol.id
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("নতুন কলাম যোগ করুন", fontSize = 12.sp)
                    }
                }
            }

            // 3. Grouped / Merged Headers
            if (template.columns.size >= 2) {
                SummarySectionCard(
                    title = "যুক্ত হেডার (Merged Header)",
                    subtitle = "যেমন: ছাত্র, ছাত্রী, মোট কলামের উপরে একসাথে 'শিক্ষার্থী সংখ্যা' শিরোনাম।"
                ) {
                    docSpec.headerGroups.forEach { g ->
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
                                    onUpdateTemplate(template.copy(headerGroups = template.headerGroups.filterNot { it == g }))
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
                    val safeStart = newGroupStart.coerceIn(0, (template.columns.size - 2).coerceAtLeast(0))
                    val maxSpan = (template.columns.size - safeStart).coerceAtLeast(2)
                    val safeSpan = newGroupSpan.coerceIn(2, maxSpan)
                    SummaryStepperRow(
                        label = "শুরুর কলাম",
                        valueText = bn((safeStart + 1).toString()),
                        onDecrement = { newGroupStart = (safeStart - 1).coerceAtLeast(0) },
                        onIncrement = { newGroupStart = (safeStart + 1).coerceAtMost(template.columns.size - 2) },
                        canDecrement = safeStart > 0,
                        canIncrement = safeStart < template.columns.size - 2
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

            // 4. Quick Single-Row Cell Override Editor
            if (docSpec.rows.isNotEmpty()) {
                val safeRowIdx = editingRowIndex.coerceIn(0, docSpec.rows.lastIndex)
                val rowOptions = (0 until docSpec.rows.size).toList()
                SummarySectionCard(
                    title = "যেকোনো ঘর হাতে এডিট করুন",
                    subtitle = "অটো-ফিলের পর কোনো ঘর বদলাতে চাইলে সারি বেছে লিখে দিন।"
                ) {
                    CompactOptionDropdown(
                        label = "সারি নির্বাচন",
                        valueText = "সারি ${bn((safeRowIdx + 1).toString())}",
                        options = rowOptions,
                        isSelected = { it == safeRowIdx },
                        optionLabel = { i ->
                            val preview = docSpec.rows[i].cells.firstOrNull { it.isNotBlank() && it != bn((i + 1).toString()) }
                                ?.take(18).orEmpty()
                            if (preview.isNotEmpty()) "সারি ${bn((i + 1).toString())} — $preview"
                            else "সারি ${bn((i + 1).toString())}"
                        },
                        onSelect = { editingRowIndex = it }
                    )
                    docSpec.columns.forEachIndexed { cIdx, col ->
                        val key = "${safeRowIdx}_${col.id}"
                        val currentVal = docSpec.rows[safeRowIdx].cells.getOrNull(cIdx).orEmpty()
                        OutlinedTextField(
                            value = currentVal,
                            onValueChange = { txt ->
                                val nextMap = template.cellOverrides.toMutableMap()
                                nextMap[key] = txt
                                onUpdateTemplate(template.copy(cellOverrides = nextMap))
                            },
                            label = { Text(col.header.ifBlank { "কলাম ${cIdx + 1}" }, fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (template.cellOverrides.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onUpdateTemplate(template.copy(cellOverrides = emptyMap())) },
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("সব ম্যানুয়াল ঘর এডিট মুছুন", color = RoseDanger, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

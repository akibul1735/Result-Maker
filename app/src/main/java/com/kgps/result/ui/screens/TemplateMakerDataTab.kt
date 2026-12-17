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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateColumnDef
import com.kgps.result.TemplateColumnGroup
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.TemplateTotalMode
import com.kgps.result.bn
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
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@Composable
internal fun TmTableDisabledEmptyCard(
    message: String,
    onEnableTable: () -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.TableRows, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(28.dp))
            Text(message, fontSize = 12.sp, color = SlateMuted)
            Button(
                onClick = onEnableTable,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("ছক (টেবিল) চালু করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
internal fun TemplateMakerRowsTab(
    template: SavedTemplate,
    docSpec: TemplateDocumentSpec,
    onEnableTable: () -> Unit,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!template.showTable) {
            TmTableDisabledEmptyCard(
                message = "এই টেমপ্লেটে ছক (টেবিল) বন্ধ আছে। সারি বদলাতে ছক চালু করুন (অথবা প্রত্যয়ন পত্রের জন্য 'লেখা' ট্যাবে যান)।",
                onEnableTable = onEnableTable
            )
            return
        }
        val summary = buildList {
            add("${bn(docSpec.rows.size.toString())} দেখানো")
            if (docSpec.excludedRowCount > 0) add("${bn(docSpec.excludedRowCount.toString())} বাদ")
            if (template.customRows.isNotEmpty()) add("${bn(template.customRows.size.toString())} নতুন")
        }.joinToString(" · ")
        Text(
            text = "${template.dataSource.shortBn} · ${summary.ifBlank { "কোনো সারি নেই" }}",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        TemplateMakerRowsEditor(
            template = template,
            docSpec = docSpec,
            onUpdateTemplate = onUpdateTemplate,
            onRequestConfirm = onRequestConfirm,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
internal fun TemplateMakerColumnsTab(
    template: SavedTemplate,
    docSpec: TemplateDocumentSpec,
    settings: Settings,
    onEnableTable: () -> Unit,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!template.showTable) {
            TmTableDisabledEmptyCard(
                message = "এই টেমপ্লেটে ছক (টেবিল) বন্ধ আছে। কলাম সাজাতে বা নতুন কলাম যোগ করতে ছক চালু করুন।",
                onEnableTable = onEnableTable
            )
            return
        }

        val fieldOptions = remember(template.dataSource, settings, template.selectedClassId) {
            TemplateFieldCatalog.optionsFor(template.dataSource, settings, template.selectedClassId)
        }
        var expandCols by rememberSaveable { mutableStateOf(true) }
        var expandGroups by rememberSaveable { mutableStateOf(false) }
        var expandedColId by remember(template.id) { mutableStateOf<String?>(null) }
        var newGroupLabel by remember { mutableStateOf("") }
        var newGroupStart by remember { mutableIntStateOf(0) }
        var newGroupSpan by remember { mutableIntStateOf(2) }

        val cols = template.columns
        val visibleCount = cols.count { it.visible }
        val colSummary = buildList {
            add("${bn(docSpec.mappedColumnCount.toString())} অটো")
            if (docSpec.unmappedColumnCount > 0) add("${bn(docSpec.unmappedColumnCount.toString())} ফাঁকা")
            if (docSpec.hiddenColumnCount > 0) add("${bn(docSpec.hiddenColumnCount.toString())} বাদ")
        }.joinToString(" · ")

        TmCollapsibleGroupCard(
            title = "কলামের তালিকা (উপরের ঘর)",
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
                                    text = "${bn((idx + 1).toString())}. ${col.header.ifBlank { "কলাম ${bn((idx + 1).toString())}" }}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (col.visible) SlateText else SlateMuted,
                                    textDecoration = if (col.visible) TextDecoration.None else TextDecoration.LineThrough,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = if (col.visible && isMapped) EmeraldSoft else AmberBg,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = when {
                                            !col.visible -> "বাদ দেওয়া"
                                            isMapped -> "অটো: $fieldLabel"
                                            col.defaultValue.isNotBlank() -> "সব ঘরে: ${col.defaultValue}"
                                            else -> "ফাঁকা (হাতে লিখুন)"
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
                                onClick = {
                                    if (!col.visible) {
                                        updateCol { it.copy(visible = true) }
                                    } else {
                                        onRequestConfirm(
                                            TmConfirmAction(
                                                title = "কলামটি বাদ দেবেন?",
                                                message = "\"${col.header.ifBlank { "কলাম ${bn((idx + 1).toString())}" }}\" ছক থেকে বাদ দেওয়া হবে (পরে আবার ফিরিয়ে আনা যাবে)।",
                                                confirmLabel = "বাদ দিন",
                                                isDestructive = true,
                                                onConfirm = { updateCol { it.copy(visible = false) } }
                                            )
                                        )
                                    }
                                },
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
                                contentDescription = if (expanded) "বন্ধ করুন" else "এডিট করুন",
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
                                    label = { Text("কলামের নাম", fontSize = 11.5.sp) },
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
                                        label = { Text("সব ঘরে একই লেখা (ঐচ্ছিক)", fontSize = 11.sp) },
                                        placeholder = { Text("যেমন: ১০০ বা ফাঁকা রাখুন", fontSize = 11.sp) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                SummarySegmentedRow(
                                    label = "লেখার অবস্থান",
                                    options = TemplateAlign.BASIC_3,
                                    selected = if (col.align == TemplateAlign.JUSTIFY) TemplateAlign.LEFT else col.align,
                                    optionLabel = { it.labelBn },
                                    onSelect = { a -> updateCol { it.copy(align = a) } }
                                )
                                SummaryStepperRow(
                                    label = "কলাম কতটুকু চওড়া",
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
                                    title = "লেখা মোটা করুন",
                                    checked = col.bold,
                                    onCheckedChange = { b -> updateCol { it.copy(bold = b) } }
                                )
                                if (template.showTotalRow) {
                                    CompactOptionDropdown(
                                        label = "নিচের 'মোট' ঘরে কী দেখাবে",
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
                                            label = { Text("নিজের মতো লেখা", fontSize = 11.5.sp) },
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
                                                onRequestConfirm(
                                                    TmConfirmAction(
                                                        title = "কলামটি মুছবেন?",
                                                        message = "\"${col.header.ifBlank { "কলাম ${bn((idx + 1).toString())}" }}\" স্থায়ীভাবে মুছে ফেলা হবে।",
                                                        confirmLabel = "মুছুন",
                                                        isDestructive = true,
                                                        onConfirm = {
                                                            val remaining = cols.filterIndexed { i, _ -> i != idx }
                                                            val ensured = if (remaining.none { it.visible }) {
                                                                remaining.mapIndexed { i, c -> if (i == 0) c.copy(visible = true) else c }
                                                            } else remaining
                                                            onUpdateTemplate(template.copy(columns = ensured, headerGroups = emptyList()))
                                                        }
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
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "বাদ দেওয়া সব কলাম ফেরাবেন?",
                                message = "বাদ দেওয়া ${bn(docSpec.hiddenColumnCount.toString())}টি কলাম আবার ছকে যোগ হবে।",
                                confirmLabel = "ফিরিয়ে আনুন",
                                isDestructive = false,
                                onConfirm = {
                                    onUpdateTemplate(template.copy(columns = cols.map { it.copy(visible = true) }))
                                    onShowMessage("বাদ দেওয়া সব কলাম ফিরিয়ে আনা হয়েছে")
                                }
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("বাদ দেওয়া সব কলাম ফেরান (${bn(docSpec.hiddenColumnCount.toString())})", fontSize = 11.5.sp)
                }
            }
        }

        if (cols.size >= 2) {
            TmCollapsibleGroupCard(
                title = "একাধিক কলামের এক শিরোনাম",
                summary = if (template.headerGroups.isEmpty()) "উপরে একত্র শিরোনাম যোগ করুন" else "${bn(template.headerGroups.size.toString())}টি শিরোনাম",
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
                                onRequestConfirm(
                                    TmConfirmAction(
                                        title = "একত্র শিরোনাম মুছবেন?",
                                        message = "\"${g.label}\" শিরোনামটি মুছে ফেলা হবে।",
                                        confirmLabel = "মুছুন",
                                        isDestructive = true,
                                        onConfirm = {
                                            onUpdateTemplate(template.copy(headerGroups = template.headerGroups.filterIndexed { i, _ -> i != gIdx }))
                                        }
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "শিরোনাম মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = newGroupLabel,
                    onValueChange = { newGroupLabel = it },
                    label = { Text("একত্র শিরোনামের নাম", fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val safeStart = newGroupStart.coerceIn(0, (cols.size - 2).coerceAtLeast(0))
                val maxSpan = (cols.size - safeStart).coerceAtLeast(2)
                val safeSpan = newGroupSpan.coerceIn(2, maxSpan)
                SummaryStepperRow(
                    label = "কোন কলাম থেকে শুরু",
                    valueText = bn((safeStart + 1).toString()),
                    onDecrement = { newGroupStart = (safeStart - 1).coerceAtLeast(0) },
                    onIncrement = { newGroupStart = (safeStart + 1).coerceAtMost(cols.size - 2) },
                    canDecrement = safeStart > 0,
                    canIncrement = safeStart < cols.size - 2
                )
                SummaryStepperRow(
                    label = "কয়টি কলাম মিলে হবে",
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
                    Text("+ একত্র শিরোনাম যোগ করুন", fontSize = 12.sp)
                }
            }
        }
    }
}

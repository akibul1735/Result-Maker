package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.kgps.result.TemplateCustomRow
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateMakerPlanner
import com.kgps.result.TemplateResolvedRow
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.UUID

private enum class RowFilterMode { ALL, VISIBLE, EXCLUDED }

@Composable
internal fun TemplateMakerRowsEditor(
    template: SavedTemplate,
    docSpec: TemplateDocumentSpec,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var filterMode by remember(template.id) { mutableStateOf(RowFilterMode.ALL) }
    var searchQuery by remember(template.id) { mutableStateOf("") }
    var expandedRowKey by remember(template.id) { mutableStateOf<String?>(null) }
    var visibleLimit by remember(template.id) { mutableIntStateOf(25) }

    val allRows = docSpec.allRows
    val filteredRows = remember(allRows, filterMode, searchQuery) {
        val q = searchQuery.trim()
        allRows.filter { row ->
            val matchFilter = when (filterMode) {
                RowFilterMode.ALL -> true
                RowFilterMode.VISIBLE -> !row.isExcluded
                RowFilterMode.EXCLUDED -> row.isExcluded
            }
            if (!matchFilter) return@filter false
            if (q.isEmpty()) return@filter true
            row.previewLabel.contains(q, true) || row.cells.any { it.contains(q, true) }
        }
    }

    fun addCustomRow(afterRowKey: String?) {
        val newRow = TemplateCustomRow(
            id = "r_${UUID.randomUUID().toString().take(6)}",
            insertAfterRowKey = afterRowKey,
            cells = emptyMap()
        )
        onUpdateTemplate(template.copy(customRows = template.customRows + newRow))
        if (filterMode == RowFilterMode.EXCLUDED) filterMode = RowFilterMode.ALL
        expandedRowKey = TemplateMakerPlanner.customRowKey(newRow.id)
        if (afterRowKey == null && allRows.size >= visibleLimit) {
            visibleLimit = allRows.size + 5
        }
        onShowMessage("নতুন সারি যোগ হয়েছে")
    }

    fun toggleExcludeRow(row: TemplateResolvedRow) {
        val next = if (row.isExcluded) {
            template.excludedRowKeys - row.rowKey
        } else {
            template.excludedRowKeys + row.rowKey
        }
        onUpdateTemplate(template.copy(excludedRowKeys = next))
    }

    fun deleteCustomRow(row: TemplateResolvedRow) {
        val customId = row.rowKey.removePrefix("custom:")
        onUpdateTemplate(
            template.copy(
                customRows = template.customRows.filterNot { it.id == customId },
                excludedRowKeys = template.excludedRowKeys - row.rowKey
            )
        )
        if (expandedRowKey == row.rowKey) expandedRowKey = null
        onShowMessage("যোগ করা সারি মুছে ফেলা হয়েছে")
    }

    fun updateCell(row: TemplateResolvedRow, colId: String, value: String) {
        if (row.isCustom) {
            val customId = row.rowKey.removePrefix("custom:")
            val nextCustom = template.customRows.map { cr ->
                if (cr.id == customId) cr.copy(cells = cr.cells + (colId to value)) else cr
            }
            onUpdateTemplate(template.copy(customRows = nextCustom))
        } else {
            val stableKey = TemplateMakerPlanner.cellOverrideKey(row.rowKey, colId)
            val nextMap = template.cellOverrides.toMutableMap()
            nextMap[stableKey] = value
            nextMap.remove("${row.index}_$colId")
            onUpdateTemplate(template.copy(cellOverrides = nextMap))
        }
    }

    fun resetCell(row: TemplateResolvedRow, colId: String) {
        if (row.isCustom) {
            val customId = row.rowKey.removePrefix("custom:")
            val nextCustom = template.customRows.map { cr ->
                if (cr.id == customId) cr.copy(cells = cr.cells - colId) else cr
            }
            onUpdateTemplate(template.copy(customRows = nextCustom))
        } else {
            val stableKey = TemplateMakerPlanner.cellOverrideKey(row.rowKey, colId)
            val nextMap = template.cellOverrides.toMutableMap()
            nextMap.remove(stableKey)
            nextMap.remove("${row.index}_$colId")
            onUpdateTemplate(template.copy(cellOverrides = nextMap))
        }
    }

    fun resetRow(row: TemplateResolvedRow) {
        val prefix = "${row.rowKey}::"
        val legacyPrefix = "${row.index}_"
        val nextMap = template.cellOverrides.filterKeys { k ->
            !k.startsWith(prefix) && !(template.excludedRowKeys.isEmpty() && template.customRows.isEmpty() && k.startsWith(legacyPrefix))
        }
        onUpdateTemplate(template.copy(cellOverrides = nextMap))
        onShowMessage("সারিটি আগের অবস্থায় ফিরেছে")
    }

    // Filter chips
    if (allRows.isNotEmpty() || docSpec.excludedRowCount > 0) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val chips = listOf(
                Triple(RowFilterMode.ALL, "সব (${bn(allRows.size.toString())})", TealPrimary),
                Triple(RowFilterMode.VISIBLE, "চালু (${bn(docSpec.rows.size.toString())})", TealDark),
                Triple(RowFilterMode.EXCLUDED, "বাদ (${bn(docSpec.excludedRowCount.toString())})", AmberNotice)
            )
            chips.forEach { (mode, label, accent) ->
                val selected = filterMode == mode
                Surface(
                    onClick = { filterMode = mode },
                    color = if (selected) accent else SlateBg,
                    border = BorderStroke(1.dp, if (selected) accent else SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (allRows.size > 6) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it; visibleLimit = 25 },
            label = { Text("সারি খুঁজুন (নাম বা রোল)", fontSize = 11.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "খোঁজা মুছুন", modifier = Modifier.size(17.dp))
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (filteredRows.isEmpty()) {
        Text(
            text = if (allRows.isEmpty()) "কোনো সারি নেই। নিচে 'নতুন সারি যোগ করুন' চাপুন।" else "কোনো মিলে যাওয়া সারি পাওয়া যায়নি।",
            fontSize = 11.5.sp,
            color = SlateMuted
        )
    } else {
        filteredRows.take(visibleLimit).forEach { row ->
            val expanded = expandedRowKey == row.rowKey
            val bg = when {
                row.isExcluded -> AmberBg.copy(alpha = 0.45f)
                row.isCustom -> IndigoSoft.copy(alpha = 0.65f)
                expanded -> TealSoft.copy(alpha = 0.35f)
                else -> SlateBg
            }
            val border = when {
                row.isExcluded -> AmberNotice.copy(alpha = 0.45f)
                row.isCustom -> IndigoOffice.copy(alpha = 0.45f)
                expanded -> TealPrimary
                else -> SlateOutline
            }
            Surface(
                color = bg,
                border = BorderStroke(1.dp, border),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { expandedRowKey = if (expanded) null else row.rowKey }
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                val badge = when {
                                    row.isExcluded -> "বাদ"
                                    row.isCustom -> "নতুন"
                                    else -> bn((row.index + 1).toString())
                                }
                                Surface(
                                    color = when {
                                        row.isExcluded -> AmberNotice
                                        row.isCustom -> IndigoOffice
                                        else -> TealSoft
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = badge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (row.isExcluded || row.isCustom) Color.White else TealDark,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = row.previewLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (row.isExcluded) SlateMuted else SlateText,
                                    textDecoration = if (row.isExcluded) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (row.hasManualOverride && !row.isExcluded) {
                                    Text("বদলানো", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TealPrimary)
                                }
                            }
                        }
                        if (row.isCustom) {
                            IconButton(
                                onClick = {
                                    onRequestConfirm(
                                        TmConfirmAction(
                                            title = "যোগ করা সারি মুছবেন?",
                                            message = "\"${row.previewLabel.take(40)}\" স্থায়ীভাবে মুছে ফেলা হবে।",
                                            confirmLabel = "মুছুন",
                                            isDestructive = true,
                                            onConfirm = { deleteCustomRow(row) }
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("template_maker_delete_row_${row.rowKey}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "সারি মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (row.isExcluded) {
                                        toggleExcludeRow(row)
                                    } else {
                                        onRequestConfirm(
                                            TmConfirmAction(
                                                title = "সারিটি বাদ দেবেন?",
                                                message = "\"${row.previewLabel.take(40)}\" PDF থেকে বাদ দেওয়া হবে (পরে ফিরিয়ে আনা যাবে)।",
                                                confirmLabel = "বাদ দিন",
                                                isDestructive = true,
                                                onConfirm = { toggleExcludeRow(row) }
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("template_maker_toggle_row_${row.rowKey}")
                            ) {
                                Icon(
                                    imageVector = if (row.isExcluded) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (row.isExcluded) "সারি ফিরিয়ে আনুন" else "সারি বাদ দিন",
                                    tint = if (row.isExcluded) AmberNotice else TealDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "বন্ধ করুন" else "এডিট করুন",
                            tint = SlateMuted,
                            modifier = Modifier.padding(end = 6.dp).size(19.dp)
                        )
                    }

                    if (expanded) {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (docSpec.hiddenColumnCount > 0) {
                                Text(
                                    text = "${bn(docSpec.hiddenColumnCount.toString())}টি কলাম বর্তমানে বাদ দেওয়া আছে ('কলাম' ট্যাব থেকে ফেরানো যাবে)।",
                                    fontSize = 10.sp,
                                    color = SlateMuted
                                )
                            }
                            docSpec.columns.forEachIndexed { cIdx, col ->
                                val currentVal = row.cells.getOrNull(cIdx).orEmpty()
                                val stableKey = TemplateMakerPlanner.cellOverrideKey(row.rowKey, col.id)
                                val isOverridden = !row.isCustom && (
                                    template.cellOverrides.containsKey(stableKey) ||
                                        (template.excludedRowKeys.isEmpty() && template.customRows.isEmpty() &&
                                            template.cellOverrides.containsKey("${row.index}_${col.id}"))
                                    )
                                OutlinedTextField(
                                    value = currentVal,
                                    onValueChange = { txt -> updateCell(row, col.id, txt) },
                                    label = {
                                        Text(
                                            text = col.header.ifBlank { "কলাম ${bn((cIdx + 1).toString())}" } +
                                                if (isOverridden) " (বদলানো)" else "",
                                            fontSize = 10.5.sp
                                        )
                                    },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isOverridden) {
                                                IconButton(
                                                    onClick = {
                                                        onRequestConfirm(
                                                            TmConfirmAction(
                                                                title = "ঘরটি আগের মতো করবেন?",
                                                                message = "হাতে লেখা মুছে অ্যাপের আগের তথ্য ফেরত আসবে।",
                                                                confirmLabel = "ফেরান",
                                                                isDestructive = true,
                                                                onConfirm = { resetCell(row, col.id) }
                                                            )
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "আগের তথ্য ফেরান", tint = TealPrimary, modifier = Modifier.size(17.dp))
                                                }
                                            }
                                            if (currentVal.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        onRequestConfirm(
                                                            TmConfirmAction(
                                                                title = "ঘরটি ফাঁকা করবেন?",
                                                                message = "এই ঘরের বর্তমান লেখা মুছে ফাঁকা করা হবে।",
                                                                confirmLabel = "ফাঁকা করুন",
                                                                isDestructive = true,
                                                                onConfirm = { updateCell(row, col.id, "") }
                                                            )
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.Clear, contentDescription = "ঘর ফাঁকা করুন", tint = SlateMuted, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { addCustomRow(afterRowKey = row.rowKey) },
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("নিচে নতুন সারি", fontSize = 11.5.sp)
                                }
                                if (row.hasManualOverride) {
                                    TextButton(
                                        onClick = {
                                            onRequestConfirm(
                                                TmConfirmAction(
                                                    title = "সারিটি আগের মতো করবেন?",
                                                    message = "\"${row.previewLabel.take(40)}\" সারির হাতে লেখা সব পরিবর্তন মুছে অ্যাপের আগের তথ্য বসবে।",
                                                    confirmLabel = "ফেরান",
                                                    isDestructive = true,
                                                    onConfirm = { resetRow(row) }
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoseDanger)
                                        Spacer(Modifier.width(3.dp))
                                        Text("আগের তথ্য", fontSize = 11.5.sp, color = RoseDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filteredRows.size > visibleLimit) {
            val remaining = filteredRows.size - visibleLimit
            OutlinedButton(
                onClick = { visibleLimit += 25 },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("আরও দেখান (বাকি ${bn(remaining.toString())}টি)", fontSize = 11.5.sp)
            }
        }
    }

    OutlinedButton(
        onClick = { addCustomRow(afterRowKey = null) },
        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_add_row_btn")
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text("নতুন সারি যোগ করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
    }

    if (docSpec.excludedRowCount > 0) {
        OutlinedButton(
            onClick = {
                onRequestConfirm(
                    TmConfirmAction(
                        title = "বাদ দেওয়া সব সারি ফেরাবেন?",
                        message = "বাদ দেওয়া ${bn(docSpec.excludedRowCount.toString())}টি সারি আবার PDF-এ যুক্ত হবে।",
                        confirmLabel = "ফিরিয়ে আনুন",
                        isDestructive = false,
                        onConfirm = {
                            onUpdateTemplate(template.copy(excludedRowKeys = emptySet()))
                            onShowMessage("বাদ দেওয়া সব সারি ফিরিয়ে আনা হয়েছে")
                        }
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("বাদ দেওয়া সব সারি ফিরান (${bn(docSpec.excludedRowCount.toString())})", fontSize = 11.5.sp)
        }
    }

    if (template.cellOverrides.isNotEmpty()) {
        OutlinedButton(
            onClick = {
                onRequestConfirm(
                    TmConfirmAction(
                        title = "সব হাতে লেখা পরিবর্তন মুছবেন?",
                        message = "${bn(template.cellOverrides.size.toString())}টি ঘরের হাতে লেখা মুছে অ্যাপের আসল তথ্য বসবে।",
                        confirmLabel = "মুছুন",
                        isDestructive = true,
                        onConfirm = {
                            onUpdateTemplate(template.copy(cellOverrides = emptyMap()))
                            onShowMessage("সব হাতে লেখা পরিবর্তন মুছে ফেলা হয়েছে")
                        }
                    )
                )
            },
            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text("সব হাতে লেখা পরিবর্তন মুছুন (${bn(template.cellOverrides.size.toString())})", color = RoseDanger, fontSize = 11.5.sp)
        }
    }
}

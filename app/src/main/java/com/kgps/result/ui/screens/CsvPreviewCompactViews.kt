package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.CsvRowStatus
import com.kgps.result.CsvValidatedRow
import com.kgps.result.RELIGIONS
import com.kgps.result.Repo
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.fmt
import com.kgps.result.fromBn
import com.kgps.result.termOrdinalBn
import com.kgps.result.ui.components.CompactSmartSuggestionPill
import com.kgps.result.ui.components.CompactTableCellInput
import com.kgps.result.ui.components.findBestMatchingStudentByName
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
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

internal data class CsvEditableColumnSpec(
    val colIndex: Int,
    val labelBn: String,
    val targetType: String,
    val targetKey: String,
    val isNumeric: Boolean,
    val widthDp: Dp
)

internal data class CsvCompactFieldChip(
    val label: String,
    val value: String,
    val isMark: Boolean,
    val isWarning: Boolean
)

internal data class CsvRowCompactSummary(
    val fieldChips: List<CsvCompactFieldChip>,
    val totalBadges: List<String>
)

internal fun computeCsvRowCompactSummary(
    row: CsvValidatedRow,
    extraSpecs: List<CsvEditableColumnSpec>
): CsvRowCompactSummary {
    val chips = mutableListOf<CsvCompactFieldChip>()
    val markBuckets = linkedMapOf<Pair<String, Int?>, MutableMap<String, Double>>()
    val markColCountPerBucket = linkedMapOf<Pair<String, Int?>, MutableSet<String>>()
    var presCount = 0
    var presSum = 0.0

    extraSpecs.forEach { spec ->
        val raw = row.rawCells.getOrNull(spec.colIndex)?.trim().orEmpty()
        if (raw.isBlank() || Repo.isBlankOrDashPlaceholder(raw)) return@forEach

        val hasWarn = row.messages.any {
            it.contains(spec.targetKey, ignoreCase = true) ||
                it.contains(spec.labelBn, ignoreCase = true) ||
                (spec.targetKey == "mobile" && it.contains("মোবাইল")) ||
                (spec.targetKey == "religion" && it.contains("ধর্ম"))
        }

        val num = if (spec.isNumeric) fromBn(raw.replace(Regex("\\s*(দিন|days?)\\s*$", RegexOption.IGNORE_CASE), "")).toDoubleOrNull() else null
        val displayVal = when {
            spec.targetType == "mark" && num != null -> fmt(num)
            spec.isNumeric && num != null -> bn(raw)
            else -> raw
        }

        chips.add(
            CsvCompactFieldChip(
                label = spec.labelBn,
                value = displayVal,
                isMark = spec.targetType == "mark",
                isWarning = hasWarn
            )
        )

        if (spec.targetType == "mark" && num != null && num >= 0.0) {
            val parts = spec.targetKey.split("_")
            val bucketKey: Pair<String, Int?>
            val compKey: String
            if (parts.size == 3) {
                bucketKey = parts[0] to parts[1].toIntOrNull()
                compKey = parts[2]
            } else {
                bucketKey = spec.targetKey to null
                compKey = "TOTAL"
            }
            markBuckets.getOrPut(bucketKey) { linkedMapOf() }[compKey] = num
            markColCountPerBucket.getOrPut(bucketKey) { linkedSetOf() }.add(compKey)
        } else if (spec.targetType == "text" && spec.targetKey.startsWith("PRES_") && num != null && num >= 0.0) {
            presCount++
            presSum += num
        }
    }

    val totalBadges = mutableListOf<String>()
    if (markBuckets.isNotEmpty()) {
        val termTotals = linkedMapOf<Int?, Double>()
        markBuckets.forEach { (bucket, comps) ->
            val subTotal = when {
                comps.containsKey("TOTAL") -> comps["TOTAL"] ?: 0.0
                comps.containsKey("GRAND") -> comps["GRAND"] ?: 0.0
                else -> {
                    val wr = comps["WR"] ?: 0.0
                    val cont = comps["CONT"]
                        ?: comps.filterKeys { it != "WR" && it != "TOTAL" && it != "GRAND" }.values.sum()
                    wr + cont
                }
            }
            val term = bucket.second
            termTotals[term] = (termTotals[term] ?: 0.0) + subTotal
        }

        val singleBucket = markBuckets.size == 1
        val singleBucketComps = if (singleBucket) markColCountPerBucket.values.firstOrNull().orEmpty() else emptySet()
        val onlySingleTotalCol = singleBucket && singleBucketComps.size == 1 &&
            (singleBucketComps.contains("TOTAL") || singleBucketComps.contains("GRAND"))

        if (!onlySingleTotalCol) {
            val distinctTerms = termTotals.keys.filterNotNull().sorted()
            if (distinctTerms.size >= 2) {
                distinctTerms.forEach { t ->
                    val sum = termTotals[t] ?: 0.0
                    totalBadges.add("${termOrdinalBn(t)} মোট: ${fmt(sum)}")
                }
                val grand = termTotals.values.sum()
                totalBadges.add("সর্বমোট: ${fmt(grand)}")
            } else {
                val grand = termTotals.values.sum()
                totalBadges.add("মোট: ${fmt(grand)}")
            }
        }
    } else if (presCount >= 2) {
        totalBadges.add("মোট উপস্থিতি: ${fmt(presSum)}")
    }

    return CsvRowCompactSummary(fieldChips = chips, totalBadges = totalBadges)
}

internal fun buildEditableCsvColumns(columns: List<Repo.CsvColMapping>): List<CsvEditableColumnSpec> {
    val active = columns.filter { it.targetType != "skip" }
    val priorityOrder = { col: Repo.CsvColMapping ->
        when {
            col.targetType == "standard" && col.targetKey == "roll" -> 0
            col.targetType == "standard" && col.targetKey == "name" -> 1
            col.targetType == "standard" && col.targetKey == "cls" -> 2
            col.targetType == "mark" -> 3
            col.targetType == "text" -> 4
            col.targetType == "standard" -> 5
            else -> 6
        }
    }
    return active.sortedWith(compareBy<Repo.CsvColMapping> { priorityOrder(it) }.thenBy { it.colIndex })
        .map { col ->
            val shortLabel = when (col.targetType) {
                "standard" -> Repo.friendlyCsvColumnHeaderBn("standard", col.targetKey, col.header.take(14))
                "mark", "text" -> Repo.friendlyCsvColumnHeaderBn(col.targetType, col.targetKey, col.header)
                "create_new" -> col.newLabel.ifBlank { col.header }.take(14)
                else -> col.header.take(14)
            }
            val isNumeric = col.targetType == "mark" ||
                (col.targetType == "standard" && (col.targetKey == "roll" || col.targetKey == "mobile")) ||
                (col.targetType == "text" && (col.targetKey.startsWith("DAYS_") || col.targetKey.startsWith("PRES_")))
            val widthDp = when {
                col.targetType == "standard" && col.targetKey == "roll" -> 52.dp
                col.targetType == "standard" && col.targetKey == "cls" -> 58.dp
                col.targetType == "standard" && col.targetKey == "name" -> 124.dp
                col.targetType == "standard" && (col.targetKey == "guardian" || col.targetKey == "village") -> 105.dp
                col.targetType == "standard" && col.targetKey == "mobile" -> 96.dp
                col.targetType == "mark" -> 104.dp
                col.targetType == "text" && col.targetKey.startsWith("REM_") -> 124.dp
                col.targetType == "text" -> 92.dp
                else -> 94.dp
            }
            CsvEditableColumnSpec(
                colIndex = col.colIndex,
                labelBn = shortLabel,
                targetType = col.targetType,
                targetKey = col.targetKey,
                isNumeric = isNumeric,
                widthDp = widthDp
            )
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompactCsvEditableRowCard(
    row: CsvValidatedRow,
    selected: Boolean,
    skipDuplicates: Boolean,
    editableColumns: List<CsvEditableColumnSpec>,
    existingStudents: List<Student>,
    forceExpanded: Boolean,
    editMode: Boolean,
    onToggle: () -> Unit,
    onEditCell: ((dataRowIndex: Int, colIndex: Int, newValue: String) -> Unit)?,
    onEnableUpdatesForDuplicates: () -> Unit
) {
    val isError = row.status == CsvRowStatus.ERROR
    val isExcluded = row.isExcludedNonClass
    val isDupBlocked = !isError && !isExcluded && (row.isDuplicateWithinCsv || (skipDuplicates && row.isDuplicateInExisting))
    val isInteractive = !isError && !isDupBlocked
    val hasIssues = row.status != CsvRowStatus.VALID || isDupBlocked

    var expanded by remember(row.dataRowIndex, forceExpanded, editMode) {
        mutableStateOf(editMode && (forceExpanded || hasIssues))
    }

    val bg = when {
        isExcluded || isDupBlocked -> SlateBg
        row.status == CsvRowStatus.ERROR -> RoseBg
        row.status == CsvRowStatus.WARNING -> AmberBg
        selected -> TealContainer.copy(alpha = 0.34f)
        else -> Color.White
    }
    val border = when {
        isExcluded || isDupBlocked -> SlateOutline
        row.status == CsvRowStatus.ERROR -> RoseDanger.copy(alpha = 0.48f)
        row.status == CsvRowStatus.WARNING -> if (selected) AmberNotice else AmberBorder
        selected -> TealPrimary
        else -> SlateOutline
    }
    val badgeText = when {
        isExcluded -> "বাদ"
        isDupBlocked -> "ডুপ্লিকেট"
        isError -> "ত্রুটি"
        row.isUpdate -> "হালনাগাদ"
        else -> "নতুন"
    }
    val badgeColor = when {
        isExcluded || isDupBlocked -> SlateMuted
        isError -> RoseDanger
        row.isUpdate -> TealPrimary
        else -> EmeraldGrade
    }

    val rollSpec = editableColumns.firstOrNull { it.targetType == "standard" && it.targetKey == "roll" }
    val nameSpec = editableColumns.firstOrNull { it.targetType == "standard" && it.targetKey == "name" }
    val clsSpec = editableColumns.firstOrNull { it.targetType == "standard" && it.targetKey == "cls" }
    val extraSpecs = remember(editableColumns) {
        editableColumns.filterNot {
            it.targetType == "standard" && (it.targetKey == "roll" || it.targetKey == "name" || it.targetKey == "cls")
        }
    }
    val compactSummary = remember(row.rawCells, row.messages, extraSpecs) {
        computeCsvRowCompactSummary(row, extraSpecs)
    }

    val nextFreeRoll = remember(row.resolvedCls, existingStudents, row.resolvedRoll) {
        val cls = row.resolvedCls
        if (cls == null || cls !in 1..20) null
        else {
            val used = existingStudents.filter { it.cls == cls }.map { it.roll }.toSet()
            var candidate = 1
            while (candidate in used) candidate++
            candidate
        }
    }
    val nameMatchedStudent = remember(row.resolvedCls, row.resolvedName, row.resolvedRoll, existingStudents) {
        val cls = row.resolvedCls ?: return@remember null
        findBestMatchingStudentByName(
            cls = cls,
            rawName = row.resolvedName,
            existingStudents = existingStudents,
            excludeRoll = row.resolvedRoll
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(if (isInteractive && selected) 1.4.dp else 1.dp, border),
        shape = RoundedCornerShape(9.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            // Ultra-compact Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Checkbox(
                    checked = isInteractive && selected,
                    onCheckedChange = { if (editMode && isInteractive) onToggle() },
                    enabled = editMode && isInteractive,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(0.80f)
                        .testTag("csv_row_check_${row.dataRowIndex}")
                )
                val clsStr = row.resolvedClassLabel.ifBlank { row.resolvedCls?.let { classShortBn(it) } ?: "?" }
                val rollStr = row.resolvedRoll?.let { "রোল ${bn(it.toString())}" } ?: "স্বয়ংক্রিয়"
                val nameStr = row.resolvedName.ifBlank { "(নাম নেই)" }
                Text(
                    "$clsStr · $rollStr · $nameStr",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (row.isAutoCreatedClass) {
                    Surface(color = TealContainer, shape = RoundedCornerShape(4.dp)) {
                        Text(
                            "নতুন শ্রেণি",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Surface(color = badgeColor.copy(alpha = 0.14f), shape = RoundedCornerShape(4.dp)) {
                    Text(
                        badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                if (editMode && onEditCell != null && editableColumns.isNotEmpty()) {
                    Surface(
                        onClick = { expanded = !expanded },
                        color = if (expanded) TealSoft else Color.White,
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(1.dp, if (expanded) TealPrimary.copy(alpha = 0.5f) else SlateOutline),
                        modifier = Modifier.testTag("csv_row_edit_toggle_${row.dataRowIndex}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = TealDark, modifier = Modifier.size(11.dp))
                            Icon(
                                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = TealDark,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            // Compact wrapped view showing ALL scanned fields across multiple rows + Total when applicable
            if (!expanded && (compactSummary.fieldChips.isNotEmpty() || compactSummary.totalBadges.isNotEmpty())) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    compactSummary.fieldChips.forEach { chip ->
                        val chipBg = when {
                            chip.isWarning -> AmberBg
                            chip.isMark -> EmeraldSoft.copy(alpha = 0.72f)
                            else -> SlateSurfaceVariant
                        }
                        val chipBorder = when {
                            chip.isWarning -> AmberBorder
                            chip.isMark -> EmeraldGrade.copy(alpha = 0.25f)
                            else -> SlateOutline
                        }
                        val valueColor = when {
                            chip.isWarning -> AmberNotice
                            chip.isMark -> TealDark
                            else -> SlateText
                        }
                        Surface(
                            color = chipBg,
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(0.75.dp, chipBorder)
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = SlateMuted, fontWeight = FontWeight.Medium)) {
                                        append("${chip.label}: ")
                                    }
                                    withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.Bold)) {
                                        append(chip.value)
                                    }
                                },
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    compactSummary.totalBadges.forEach { totText ->
                        Surface(
                            color = TealContainer,
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(0.85.dp, TealPrimary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = totText,
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Inline compact editable fields when editMode & expanded
            AnimatedVisibility(visible = editMode && expanded && onEditCell != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (clsSpec != null || rollSpec != null || nameSpec != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            clsSpec?.let { spec ->
                                Column(Modifier.width(56.dp)) {
                                    Text(spec.labelBn, fontSize = 8.5.sp, color = SlateMuted)
                                    CompactTableCellInput(
                                        value = row.rawCells.getOrNull(spec.colIndex).orEmpty(),
                                        onValueChange = { onEditCell?.invoke(row.dataRowIndex, spec.colIndex, it) },
                                        isNumeric = false,
                                        isError = row.resolvedCls == null,
                                        enabled = editMode,
                                        centered = true
                                    )
                                }
                            }
                            rollSpec?.let { spec ->
                                Column(Modifier.width(52.dp)) {
                                    Text(spec.labelBn, fontSize = 8.5.sp, color = SlateMuted)
                                    CompactTableCellInput(
                                        value = row.rawCells.getOrNull(spec.colIndex).orEmpty(),
                                        onValueChange = { onEditCell?.invoke(row.dataRowIndex, spec.colIndex, it) },
                                        isNumeric = true,
                                        isError = row.messages.any { it.contains("রোল") } && row.resolvedRoll == null,
                                        isWarning = isDupBlocked,
                                        isSure = !isError && !isDupBlocked && row.resolvedRoll != null,
                                        enabled = editMode,
                                        centered = true
                                    )
                                }
                            }
                            nameSpec?.let { spec ->
                                Column(Modifier.weight(1f)) {
                                    Text(spec.labelBn, fontSize = 8.5.sp, color = SlateMuted)
                                    CompactTableCellInput(
                                        value = row.rawCells.getOrNull(spec.colIndex).orEmpty(),
                                        onValueChange = { onEditCell?.invoke(row.dataRowIndex, spec.colIndex, it) },
                                        isNumeric = false,
                                        isError = row.resolvedName.isBlank() && row.resolvedRoll == null,
                                        isWarning = row.resolvedName.isBlank() && !row.isUpdate,
                                        isSure = row.resolvedName.isNotBlank() && !isError,
                                        enabled = editMode,
                                        centered = false
                                    )
                                }
                            }
                        }
                    }

                    if (extraSpecs.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            extraSpecs.forEach { spec ->
                                val raw = row.rawCells.getOrNull(spec.colIndex).orEmpty()
                                val hasKeyWarn = row.messages.any {
                                    it.contains(spec.targetKey, ignoreCase = true) ||
                                        it.contains(spec.labelBn, ignoreCase = true) ||
                                        (spec.targetKey == "mobile" && it.contains("মোবাইল")) ||
                                        (spec.targetKey == "religion" && it.contains("ধর্ম"))
                                }
                                Column(modifier = Modifier.widthIn(min = 90.dp, max = 165.dp)) {
                                    Text(
                                        spec.labelBn,
                                        fontSize = 8.5.sp,
                                        lineHeight = 11.sp,
                                        color = if (hasKeyWarn) AmberNotice else SlateMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    CompactTableCellInput(
                                        value = raw,
                                        onValueChange = { onEditCell?.invoke(row.dataRowIndex, spec.colIndex, it) },
                                        isNumeric = spec.isNumeric,
                                        isWarning = hasKeyWarn,
                                        isSure = raw.isNotBlank() && !hasKeyWarn && !isError,
                                        enabled = editMode,
                                        centered = spec.isNumeric
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Messages + 1-tap Smart Suggestions (actionable only in editMode)
            if (row.messages.isNotEmpty()) {
                val msgIcon = when {
                    isExcluded -> Icons.Rounded.DoNotDisturbOn
                    isError -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.WarningAmber
                }
                val msgColor = when {
                    isExcluded -> SlateText
                    isError -> RoseDanger
                    else -> AmberNotice
                }
                row.messages.forEach { msg ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(start = 26.dp)
                    ) {
                        Icon(msgIcon, contentDescription = null, tint = msgColor, modifier = Modifier.size(11.dp))
                        Text(msg, fontSize = 10.sp, color = msgColor, lineHeight = 13.sp)
                    }
                }
            } else if (compactSummary.fieldChips.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(start = 26.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(11.dp))
                    Text("সারি ${bn(row.lineNumber.toString())} · বৈধ", fontSize = 9.5.sp, color = EmeraldGrade)
                }
            }

            if (editMode && onEditCell != null) {
                val relSpec = editableColumns.firstOrNull { it.targetType == "standard" && it.targetKey == "religion" }
                val hasRelWarn = relSpec != null && row.messages.any { it.contains("ধর্ম") }
                val showDupSuggestions = isDupBlocked && row.isDuplicateInExisting && !row.isDuplicateWithinCsv
                val showRollMatchSuggestion = rollSpec != null && nameMatchedStudent != null &&
                    (row.resolvedRoll == null || row.messages.any { it.contains("আগেই আছে") })

                if (showDupSuggestions || showRollMatchSuggestion || hasRelWarn) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showDupSuggestions) {
                            CompactSmartSuggestionPill(
                                label = "হালনাগাদ চালু করুন",
                                onClick = onEnableUpdatesForDuplicates,
                                accentColor = TealDark,
                                bgColor = TealSoft
                            )
                            if (rollSpec != null && nextFreeRoll != null) {
                                CompactSmartSuggestionPill(
                                    label = "ফাঁকা রোল ${bn(nextFreeRoll.toString())} দিন",
                                    onClick = {
                                        onEditCell(row.dataRowIndex, rollSpec.colIndex, nextFreeRoll.toString())
                                    },
                                    accentColor = EmeraldGrade,
                                    bgColor = Color.White
                                )
                            }
                        }
                        if (showRollMatchSuggestion) {
                            val matchedStu = nameMatchedStudent
                            val rSpec = rollSpec
                            if (matchedStu != null && rSpec != null) {
                                CompactSmartSuggestionPill(
                                    label = "প্রস্তাব: রোল ${bn(matchedStu.roll.toString())} (${matchedStu.name.take(12)})",
                                    onClick = {
                                        onEditCell(row.dataRowIndex, rSpec.colIndex, matchedStu.roll.toString())
                                    },
                                    accentColor = TealPrimary,
                                    bgColor = TealSoft
                                )
                            }
                        }
                        if (hasRelWarn) {
                            relSpec?.let { rSpec ->
                                CompactSmartSuggestionPill(
                                    label = "ধর্ম → ${RELIGIONS.first()}",
                                    onClick = {
                                        onEditCell(row.dataRowIndex, rSpec.colIndex, RELIGIONS.first())
                                    },
                                    accentColor = AmberNotice,
                                    bgColor = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CsvCompactTableHeaderRow(
    editableColumns: List<CsvEditableColumnSpec>,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    tableZoom: Float = 1f
) {
    val hdrSp = (9.5f * tableZoom).coerceIn(7.5f, 14f).sp
    val hdrLine = (11.5f * tableZoom).coerceIn(9f, 16.5f).sp
    val checkW = (24f * tableZoom).coerceIn(18f, 38f).dp
    val statusW = (44f * tableZoom).coerceIn(32f, 68f).dp
    val hPad = (6f * tableZoom).coerceIn(4f, 10f).dp
    val vPad = (5f * tableZoom).coerceIn(3f, 8f).dp
    val gap = (4f * tableZoom).coerceIn(2.5f, 7f).dp

    Surface(
        color = SlateSurfaceVariant,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(horizontalScrollState)
                .padding(horizontal = hPad, vertical = vPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            Text(
                "✓",
                fontSize = hdrSp,
                fontWeight = FontWeight.Bold,
                color = TealDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(checkW)
            )
            Text(
                "অবস্থা",
                fontSize = hdrSp,
                fontWeight = FontWeight.Bold,
                color = TealDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(statusW)
            )
            editableColumns.forEach { col ->
                Text(
                    col.labelBn,
                    fontSize = hdrSp,
                    lineHeight = hdrLine,
                    fontWeight = FontWeight.Bold,
                    color = TealDark,
                    textAlign = if (col.isNumeric || col.targetKey == "cls") TextAlign.Center else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(col.widthDp * tableZoom)
                )
            }
        }
    }
}

@Composable
internal fun CsvCompactTableDataRow(
    row: CsvValidatedRow,
    selected: Boolean,
    skipDuplicates: Boolean,
    editableColumns: List<CsvEditableColumnSpec>,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    editMode: Boolean,
    tableZoom: Float = 1f,
    onToggle: () -> Unit,
    onEditCell: ((dataRowIndex: Int, colIndex: Int, newValue: String) -> Unit)?
) {
    val isError = row.status == CsvRowStatus.ERROR
    val isExcluded = row.isExcludedNonClass
    val isDupBlocked = !isError && !isExcluded && (row.isDuplicateWithinCsv || (skipDuplicates && row.isDuplicateInExisting))
    val isInteractive = !isError && !isDupBlocked

    val rowBg = when {
        isExcluded || isDupBlocked -> SlateBg
        isError -> RoseBg.copy(alpha = 0.7f)
        row.status == CsvRowStatus.WARNING -> AmberBg.copy(alpha = 0.7f)
        selected -> Color.White
        else -> SlateBg.copy(alpha = 0.5f)
    }
    val statusDotColor = when {
        isExcluded || isDupBlocked -> SlateMuted
        isError -> RoseDanger
        row.status == CsvRowStatus.WARNING -> AmberNotice
        row.isUpdate -> TealPrimary
        else -> EmeraldGrade
    }
    val shortBadge = when {
        isExcluded -> "বাদ"
        isDupBlocked -> "ডুপ"
        isError -> "ত্রু"
        row.isUpdate -> "আপ"
        else -> "নতু"
    }

    val checkW = (24f * tableZoom).coerceIn(18f, 38f).dp
    val statusW = (44f * tableZoom).coerceIn(32f, 68f).dp
    val hPad = (6f * tableZoom).coerceIn(4f, 10f).dp
    val vPad = (3f * tableZoom).coerceIn(2f, 6f).dp
    val gap = (4f * tableZoom).coerceIn(2.5f, 7f).dp
    val badgeSp = (8.5f * tableZoom).coerceIn(7f, 12.5f).sp
    val msgSp = (9.5f * tableZoom).coerceIn(7.5f, 13f).sp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(horizontalScrollState)
                .padding(horizontal = hPad, vertical = vPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            Box(modifier = Modifier.width(checkW), contentAlignment = Alignment.Center) {
                Checkbox(
                    checked = isInteractive && selected,
                    onCheckedChange = { if (editMode && isInteractive) onToggle() },
                    enabled = editMode && isInteractive,
                    modifier = Modifier
                        .size(24.dp)
                        .scale((0.8f * tableZoom).coerceIn(0.6f, 1.05f))
                        .testTag("csv_table_check_${row.dataRowIndex}")
                )
            }
            Surface(
                color = statusDotColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.width(statusW)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(statusDotColor))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        shortBadge,
                        fontSize = badgeSp,
                        fontWeight = FontWeight.Bold,
                        color = statusDotColor,
                        maxLines = 1
                    )
                }
            }
            editableColumns.forEach { col ->
                val valStr = row.rawCells.getOrNull(col.colIndex).orEmpty()
                val cellErr = isError && (
                    (col.targetKey == "roll" && row.resolvedRoll == null) ||
                        (col.targetKey == "cls" && row.resolvedCls == null) ||
                        (col.targetKey == "name" && row.resolvedName.isBlank() && row.resolvedRoll == null)
                    )
                val cellWarn = !cellErr && row.messages.any {
                    it.contains(col.targetKey, ignoreCase = true) ||
                        it.contains(col.labelBn, ignoreCase = true) ||
                        (col.targetKey == "roll" && isDupBlocked) ||
                        (col.targetKey == "mobile" && it.contains("মোবাইল")) ||
                        (col.targetKey == "religion" && it.contains("ধর্ম"))
                }
                CompactTableCellInput(
                    value = valStr,
                    onValueChange = { newTxt ->
                        onEditCell?.invoke(row.dataRowIndex, col.colIndex, newTxt)
                    },
                    isNumeric = col.isNumeric,
                    isError = cellErr,
                    isWarning = cellWarn,
                    isSure = !cellErr && !cellWarn && !isDupBlocked && valStr.isNotBlank(),
                    readOnly = !editMode || onEditCell == null,
                    enabled = editMode && onEditCell != null,
                    zoom = tableZoom,
                    centered = col.isNumeric || col.targetKey == "cls",
                    modifier = Modifier.width(col.widthDp * tableZoom)
                )
            }
        }
        if (row.messages.isNotEmpty()) {
            Text(
                text = "⚠ ${row.messages.first()}",
                fontSize = msgSp,
                color = if (isError) RoseDanger else AmberNotice,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 34.dp, end = 8.dp, bottom = 3.dp)
            )
        }
        HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
    }
}

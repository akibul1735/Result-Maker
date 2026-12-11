package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.kgps.result.fmtExactEn
import com.kgps.result.fromBn
import com.kgps.result.isAbsentToken
import com.kgps.result.parseMarkNumberOrNull
import com.kgps.result.ui.components.InlineCellConflictsStrip
import com.kgps.result.ui.components.computeCsvRowConflicts
import com.kgps.result.termOrdinalBn
import com.kgps.result.ui.components.CompactGridCell
import com.kgps.result.ui.components.CompactSmartSuggestionPill
import com.kgps.result.ui.components.CompactStructuredGridRow
import com.kgps.result.ui.components.CompactTableCellInput
import com.kgps.result.ui.components.CompactWorkingDaysStrip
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

internal data class CsvStructuredBreakdownItem(
    val label: String,
    val value: String,
    val isWarning: Boolean = false
)

internal data class CsvStructuredMarkRow(
    val subjectKey: String,
    val subjectShortBn: String,
    val term: Int?,
    val badgeText: String,
    val cells: List<CompactGridCell>,
    val breakdownItems: List<CsvStructuredBreakdownItem> = emptyList(),
    val rowTotal: Double? = null
)

internal data class CsvStructuredTraitTermRow(
    val term: Int,
    val termBadge: String,
    val cells: List<CompactGridCell>,
    val remark: String? = null
)

internal data class CsvRowStructuredSummary(
    val markRows: List<CsvStructuredMarkRow>,
    val workingDaysByTerm: List<Pair<Int, String>>,
    val traitRows: List<CsvStructuredTraitTermRow>,
    val extraChips: List<CsvCompactFieldChip>,
    val grandTotalBadges: List<String>
)

private fun csvSpecHasWarning(row: CsvValidatedRow, spec: CsvEditableColumnSpec): Boolean {
    return row.messages.any {
        it.contains(spec.targetKey, ignoreCase = true) ||
            it.contains(spec.labelBn, ignoreCase = true) ||
            (spec.targetKey == "mobile" && it.contains("মোবাইল")) ||
            (spec.targetKey == "religion" && it.contains("ধর্ম"))
    }
}

private fun csvParseCleanNum(raw: String): Double? {
    if (raw.isBlank() || Repo.isBlankOrDashPlaceholder(raw)) return null
    val cleaned = raw.replace(Regex("\\s*(দিন|days?)\\s*$", RegexOption.IGNORE_CASE), "")
    return parseMarkNumberOrNull(cleaned)
}

internal fun computeCsvRowStructuredSummary(
    row: CsvValidatedRow,
    extraSpecs: List<CsvEditableColumnSpec>,
    sharedWorkingDaysByTerm: Map<Int, String> = emptyMap()
): CsvRowStructuredSummary {
    val breakdownLabels = mapOf(
        "TB" to "পাঠ্য",
        "ACT" to "সক্রি",
        "LANG" to "ভাষা",
        "CT" to "টেস্ট"
    )
    val traitPrefixes = setOf("PRES_", "ACT_", "DISC_", "COND_", "DAYS_", "REM_")

    // 1. Group mark columns by (subjectKey, term?)
    val markSpecsByBucket = linkedMapOf<Pair<String, Int?>, LinkedHashMap<String, CsvEditableColumnSpec>>()
    val markRawByBucket = linkedMapOf<Pair<String, Int?>, LinkedHashMap<String, Pair<CsvEditableColumnSpec, String>>>()

    // 2. Group trait columns by term (1..3)
    val traitSpecsByTerm = linkedMapOf<Int, LinkedHashMap<String, CsvEditableColumnSpec>>()

    // 3. Remaining fields (standard extras, custom fields, monthly attendance, remarks, etc.)
    val otherSpecs = mutableListOf<CsvEditableColumnSpec>()

    extraSpecs.forEach { spec ->
        when {
            spec.targetType == "mark" -> {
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
                markSpecsByBucket.getOrPut(bucketKey) { linkedMapOf() }[compKey] = spec
                val raw = row.rawCells.getOrNull(spec.colIndex)?.trim().orEmpty()
                if (raw.isNotBlank() && !Repo.isBlankOrDashPlaceholder(raw)) {
                    markRawByBucket.getOrPut(bucketKey) { linkedMapOf() }[compKey] = spec to raw
                }
            }
            spec.targetType == "text" && traitPrefixes.any { spec.targetKey.startsWith(it) } -> {
                val term = spec.targetKey.substringAfterLast('_').toIntOrNull()?.takeIf { it in 1..3 }
                if (term != null) {
                    val prefix = spec.targetKey.substringBeforeLast('_')
                    traitSpecsByTerm.getOrPut(term) { linkedMapOf() }[prefix] = spec
                } else {
                    otherSpecs.add(spec)
                }
            }
            else -> otherSpecs.add(spec)
        }
    }

    // Active subjects: include buckets that have data OR share subject with an active bucket when multi-term
    val subjectsWithData = markRawByBucket.keys.map { it.first }.toSet()
    val distinctSubjects = markSpecsByBucket.keys.map { it.first }.filter { it in subjectsWithData }.distinct()
    val multiSubject = distinctSubjects.size > 1

    val activeMarkBuckets = markSpecsByBucket.entries.filter { (bucket, _) ->
        markRawByBucket.containsKey(bucket) || (bucket.first in subjectsWithData && bucket.second in 1..3)
    }

    val markRows = mutableListOf<CsvStructuredMarkRow>()
    activeMarkBuckets.forEach { (bucket, specsMap) ->
        val subKey = bucket.first
        val term = bucket.second
        val rawMap = markRawByBucket[bucket].orEmpty()
        val subShort = Repo.friendlySubjectBn(subKey).ifBlank { subKey }

        // Breakdowns (TB, ACT, LANG, CT)
        val breakdownOrder = listOf("TB", "ACT", "LANG", "CT")
        val breakdownItems = mutableListOf<CsvStructuredBreakdownItem>()
        var breakdownSum = 0.0
        var hasBreakdownNumeric = false
        breakdownOrder.forEach { ck ->
            val entry = rawMap[ck]
            val spec = entry?.first ?: specsMap[ck]
            val raw = entry?.second.orEmpty()
            val hasWarn = spec != null && csvSpecHasWarning(row, spec)
            if (raw.isNotBlank()) {
                val isAbs = isAbsentToken(raw)
                val num = if (isAbs) null else csvParseCleanNum(raw)
                if (num != null) {
                    breakdownSum += num
                    hasBreakdownNumeric = true
                }
                breakdownItems.add(
                    CsvStructuredBreakdownItem(
                        label = breakdownLabels[ck] ?: ck,
                        value = when {
                            isAbs -> "A"
                            num != null -> fmt(num)
                            else -> bn(raw)
                        },
                        isWarning = hasWarn && !isAbs
                    )
                )
            } else if (hasWarn) {
                breakdownItems.add(
                    CsvStructuredBreakdownItem(
                        label = breakdownLabels[ck] ?: ck,
                        value = "—",
                        isWarning = true
                    )
                )
            }
        }

        val contSpec = specsMap["CONT"]
        val contRaw = rawMap["CONT"]?.second.orEmpty()
        val contIsAbs = contSpec != null && isAbsentToken(contRaw)
        val contNumDirect = if (contSpec != null && contRaw.isNotBlank() && !contIsAbs) csvParseCleanNum(contRaw) else null
        val contAuto = contRaw.isBlank() && hasBreakdownNumeric
        val effContNum = contNumDirect ?: if (hasBreakdownNumeric) breakdownSum else null
        val contDisp = when {
            contIsAbs -> "A"
            contNumDirect != null -> fmt(contNumDirect)
            contRaw.isNotBlank() -> bn(contRaw)
            contAuto -> fmt(breakdownSum)
            else -> "—"
        }
        val contWarn = (!contIsAbs && contSpec != null && csvSpecHasWarning(row, contSpec)) ||
            (contRaw.isBlank() && breakdownItems.any { it.isWarning })

        val wrSpec = specsMap["WR"]
        val wrRaw = rawMap["WR"]?.second.orEmpty()
        val wrIsAbs = wrSpec != null && isAbsentToken(wrRaw)
        val wrNum = if (wrSpec != null && wrRaw.isNotBlank() && !wrIsAbs) csvParseCleanNum(wrRaw) else null
        val wrDisp = when {
            wrIsAbs -> "A"
            wrNum != null -> fmt(wrNum)
            wrRaw.isNotBlank() -> bn(wrRaw)
            else -> "—"
        }
        val wrWarn = !wrIsAbs && wrSpec != null && csvSpecHasWarning(row, wrSpec)

        val totalSpec = specsMap["TOTAL"] ?: specsMap["GRAND"]
        val totalRaw = rawMap["TOTAL"]?.second ?: rawMap["GRAND"]?.second.orEmpty()
        val totalIsAbs = totalSpec != null && isAbsentToken(totalRaw)
        val totalNumDirect = if (totalSpec != null && totalRaw.isNotBlank() && !totalIsAbs) csvParseCleanNum(totalRaw) else null
        val calcTotalNum = if (effContNum != null || wrNum != null) {
            (effContNum ?: 0.0) + (wrNum ?: 0.0)
        } else null
        val totalAuto = totalRaw.isBlank() && calcTotalNum != null
        val effTotalNum = totalNumDirect ?: calcTotalNum
        val totalDisp = when {
            totalIsAbs -> "A"
            totalNumDirect != null -> fmt(totalNumDirect)
            totalRaw.isNotBlank() -> bn(totalRaw)
            calcTotalNum != null -> fmt(calcTotalNum)
            else -> "—"
        }
        val totalWarn = !totalIsAbs && totalSpec != null && csvSpecHasWarning(row, totalSpec)

        val hasContSide = contSpec != null || breakdownOrder.any { specsMap.containsKey(it) }
        val hasWrSide = wrSpec != null
        val cells = buildList {
            if (!hasContSide && !hasWrSide) {
                add(
                    CompactGridCell(
                        label = "মোট",
                        value = totalDisp,
                        isHighlighted = true,
                        isAutoCalculated = false,
                        isWarning = totalWarn
                    )
                )
            } else {
                if (hasContSide) {
                    add(
                        CompactGridCell(
                            label = "ধারা.",
                            value = contDisp,
                            isAutoCalculated = contAuto,
                            isWarning = contWarn
                        )
                    )
                }
                if (hasWrSide) {
                    add(
                        CompactGridCell(
                            label = "সাম.",
                            value = wrDisp,
                            isWarning = wrWarn
                        )
                    )
                }
                add(
                    CompactGridCell(
                        label = "মোট",
                        value = totalDisp,
                        isHighlighted = true,
                        isAutoCalculated = totalAuto,
                        isWarning = totalWarn
                    )
                )
            }
        }

        val badgeText = when {
            multiSubject && term in 1..3 -> "$subShort · ${termOrdinalBn(term!!)}"
            multiSubject -> subShort
            term in 1..3 -> termOrdinalBn(term!!)
            else -> subShort
        }

        markRows.add(
            CsvStructuredMarkRow(
                subjectKey = subKey,
                subjectShortBn = subShort,
                term = term,
                badgeText = badgeText,
                cells = cells,
                breakdownItems = breakdownItems,
                rowTotal = effTotalNum
            )
        )
    }

    // Traits & Working Days
    val traitKeysOrdered = listOf("PRES" to "উপস্থিতি", "ACT" to "সক্রিয়তা", "DISC" to "শৃঙ্খলা", "COND" to "আচরণ")
    val termsWithAnyTraitData = traitSpecsByTerm.entries.filter { (_, specMap) ->
        specMap.entries.any { (prefix, spec) ->
            prefix in setOf("PRES", "ACT", "DISC", "COND", "DAYS", "REM") &&
                row.rawCells.getOrNull(spec.colIndex)?.trim()?.let { it.isNotBlank() && !Repo.isBlankOrDashPlaceholder(it) } == true
        }
    }.map { it.key }.toSet()

    val hasTraitGridCols = traitSpecsByTerm.values.any { specMap ->
        specMap.keys.any { it in setOf("PRES", "ACT", "DISC", "COND") }
    }
    val traitRows = mutableListOf<CsvStructuredTraitTermRow>()
    val workingDaysByTerm = mutableListOf<Pair<Int, String>>()

    if (hasTraitGridCols || termsWithAnyTraitData.isNotEmpty() ||
        (traitSpecsByTerm.isNotEmpty() && sharedWorkingDaysByTerm.isNotEmpty())
    ) {
        val visibleTraitTerms = if (traitSpecsByTerm.size >= 2) {
            traitSpecsByTerm.keys.sorted()
        } else {
            traitSpecsByTerm.keys.filter { it in termsWithAnyTraitData || it in sharedWorkingDaysByTerm.keys }.sorted()
        }

        visibleTraitTerms.forEach { t ->
            val specMap = traitSpecsByTerm[t].orEmpty()
            val daysSpec = specMap["DAYS"]
            val rowDaysRaw = daysSpec?.let { row.rawCells.getOrNull(it.colIndex)?.trim() }
                ?.takeIf { it.isNotBlank() && !Repo.isBlankOrDashPlaceholder(it) }
            val effDays = rowDaysRaw ?: sharedWorkingDaysByTerm[t]?.takeIf { it.isNotBlank() }
            if (effDays != null || daysSpec != null) {
                workingDaysByTerm.add(t to (effDays ?: "—"))
            }

            val hasTraitCellsInTerm = specMap.keys.any { it in setOf("PRES", "ACT", "DISC", "COND") }
            val remSpec = specMap["REM"]
            val remRaw = remSpec?.let { row.rawCells.getOrNull(it.colIndex)?.trim() }
                ?.takeIf { it.isNotBlank() && !Repo.isBlankOrDashPlaceholder(it) }

            if (hasTraitCellsInTerm) {
                val tCells = traitKeysOrdered.map { (prefix, label) ->
                    val sp = specMap[prefix]
                    val raw = sp?.let { row.rawCells.getOrNull(it.colIndex)?.trim() }
                        ?.takeIf { it.isNotBlank() && !Repo.isBlankOrDashPlaceholder(it) }
                    val warn = sp != null && csvSpecHasWarning(row, sp)
                    val disp = when {
                        raw == null -> "—"
                        prefix == "PRES" -> {
                            val n = csvParseCleanNum(raw)
                            n?.let { fmt(it) } ?: bn(raw)
                        }
                        else -> raw
                    }
                    CompactGridCell(
                        label = label,
                        value = disp,
                        isWarning = warn
                    )
                }
                traitRows.add(
                    CsvStructuredTraitTermRow(
                        term = t,
                        termBadge = termOrdinalBn(t),
                        cells = tCells,
                        remark = remRaw
                    )
                )
            } else if (remRaw != null) {
                otherSpecs.add(remSpec)
            }
        }
    }

    // Remaining non-mark, non-trait specs as compact chips (with monthly attendance sum if applicable)
    val extraChips = mutableListOf<CsvCompactFieldChip>()
    var presMonthlyCount = 0
    var presMonthlySum = 0.0
    otherSpecs.forEach { spec ->
        val raw = row.rawCells.getOrNull(spec.colIndex)?.trim().orEmpty()
        if (raw.isBlank() || Repo.isBlankOrDashPlaceholder(raw)) return@forEach
        val hasWarn = csvSpecHasWarning(row, spec)
        val num = if (spec.isNumeric) csvParseCleanNum(raw) else null
        val displayVal = if (spec.isNumeric && num != null) bn(raw) else raw
        extraChips.add(
            CsvCompactFieldChip(
                label = spec.labelBn,
                value = displayVal,
                isMark = false,
                isWarning = hasWarn
            )
        )
        if (spec.targetKey.startsWith("ATT_M") && num != null && num >= 0.0) {
            presMonthlyCount++
            presMonthlySum += num
        }
    }

    val grandTotalBadges = mutableListOf<String>()
    if (markRows.size >= 2) {
        val sum = markRows.mapNotNull { it.rowTotal }.sum()
        if (markRows.any { it.rowTotal != null }) {
            grandTotalBadges.add("সর্বমোট: ${fmt(sum)}")
        }
    } else if (presMonthlyCount >= 2) {
        grandTotalBadges.add("মোট উপস্থিতি: ${fmt(presMonthlySum)}")
    }

    return CsvRowStructuredSummary(
        markRows = markRows,
        workingDaysByTerm = workingDaysByTerm,
        traitRows = traitRows,
        extraChips = extraChips,
        grandTotalBadges = grandTotalBadges
    )
}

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

        val num = if (spec.isNumeric) parseMarkNumberOrNull(raw.replace(Regex("\\s*(দিন|days?)\\s*$", RegexOption.IGNORE_CASE), "")) else null
        val displayVal = when {
            spec.targetType == "mark" && num != null -> bn(fmtExactEn(num))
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
    sharedWorkingDaysByTerm: Map<Int, String> = emptyMap(),
    forceExpanded: Boolean,
    editMode: Boolean,
    onToggle: () -> Unit,
    onEditCell: ((dataRowIndex: Int, colIndex: Int, newValue: String) -> Unit)?,
    onEnableUpdatesForDuplicates: () -> Unit,
    constraintCheck: CsvRowConstraintCheck? = null
) {
    val isError = row.status == CsvRowStatus.ERROR
    val isExcluded = row.isExcludedNonClass
    val isDupBlocked = !isError && !isExcluded && (row.isDuplicateWithinCsv || (skipDuplicates && row.isDuplicateInExisting))
    val isInteractive = !isError && !isDupBlocked
    val hasSolverIssues = constraintCheck?.hasIssues == true
    val hasIssues = row.status != CsvRowStatus.VALID || isDupBlocked || hasSolverIssues

    val existingStudent = remember(existingStudents, row.resolvedCls, row.resolvedRoll) {
        val c = row.resolvedCls
        val r = row.resolvedRoll
        if (c != null && r != null && r > 0) {
            existingStudents.firstOrNull { it.cls == c && it.roll == r }
        } else null
    }
    val rowConflicts = remember(row.rawCells, editableColumns, existingStudent) {
        computeCsvRowConflicts(
            row = row,
            editableColumns = editableColumns,
            existing = existingStudent
        )
    }
    val hasConflicts = !isExcluded && !isDupBlocked && rowConflicts.isNotEmpty()

    var expanded by remember(row.dataRowIndex, forceExpanded, editMode) {
        mutableStateOf(editMode && (forceExpanded || hasIssues))
    }

    val bg = when {
        isExcluded || isDupBlocked -> SlateBg
        row.status == CsvRowStatus.ERROR -> RoseBg
        row.status == CsvRowStatus.WARNING || hasSolverIssues -> AmberBg
        hasConflicts -> AmberBg.copy(alpha = 0.48f)
        selected -> TealContainer.copy(alpha = 0.34f)
        else -> Color.White
    }
    val border = when {
        isExcluded || isDupBlocked -> SlateOutline
        row.status == CsvRowStatus.ERROR -> RoseDanger.copy(alpha = 0.48f)
        row.status == CsvRowStatus.WARNING || hasSolverIssues -> if (selected) AmberNotice else AmberBorder
        hasConflicts -> if (selected) AmberNotice else AmberBorder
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
    val compactSummary = remember(row.rawCells, row.messages, extraSpecs, sharedWorkingDaysByTerm) {
        computeCsvRowStructuredSummary(row, extraSpecs, sharedWorkingDaysByTerm)
    }
    val hasStructuredContent = compactSummary.markRows.isNotEmpty() ||
        compactSummary.workingDaysByTerm.isNotEmpty() ||
        compactSummary.traitRows.isNotEmpty() ||
        compactSummary.extraChips.isNotEmpty() ||
        compactSummary.grandTotalBadges.isNotEmpty()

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
                        color = if (expanded) TealSoft else MaterialTheme.colorScheme.surface,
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

            // Structured compact view: Marks (ধারা. | সাম. | মোট), 3-Term rows, Working Days + Traits grid, and Extra Chips
            if (!expanded && hasStructuredContent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (compactSummary.markRows.isNotEmpty()) {
                        val singleSubjectSingleRow = compactSummary.markRows.size == 1 &&
                            compactSummary.markRows.first().term == null
                        val singleSubjectName = compactSummary.markRows
                            .map { it.subjectShortBn }
                            .distinct()
                            .singleOrNull()
                        if (singleSubjectName != null && !singleSubjectSingleRow && compactSummary.markRows.first().term in 1..3) {
                            Text(
                                text = "বিষয়: $singleSubjectName",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        compactSummary.markRows.forEach { mRow ->
                            if (mRow.breakdownItems.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    mRow.breakdownItems.forEach { bd ->
                                        Surface(
                                            color = if (bd.isWarning) AmberBg else SlateSurfaceVariant,
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(0.6.dp, if (bd.isWarning) AmberBorder else SlateOutline)
                                        ) {
                                            Text(
                                                text = "${bd.label}: ${bd.value}",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (bd.isWarning) AmberNotice else SlateText,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            CompactStructuredGridRow(
                                termBadge = mRow.badgeText,
                                cells = mRow.cells
                            )
                        }
                    }

                    if (compactSummary.workingDaysByTerm.isNotEmpty()) {
                        CompactWorkingDaysStrip(daysByTerm = compactSummary.workingDaysByTerm)
                    }

                    compactSummary.traitRows.forEach { tRow ->
                        CompactStructuredGridRow(
                            termBadge = tRow.termBadge,
                            cells = tRow.cells
                        )
                        if (!tRow.remark.isNullOrBlank()) {
                            Text(
                                text = "${tRow.termBadge} মন্তব্য: ${tRow.remark}",
                                fontSize = 9.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (compactSummary.extraChips.isNotEmpty() || compactSummary.grandTotalBadges.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            compactSummary.extraChips.forEach { chip ->
                                val chipBg = if (chip.isWarning) AmberBg else SlateSurfaceVariant
                                val chipBorder = if (chip.isWarning) AmberBorder else SlateOutline
                                val valueColor = if (chip.isWarning) AmberNotice else SlateText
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
                            compactSummary.grandTotalBadges.forEach { totText ->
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
                                val hasKeyWarn = (constraintCheck != null &&
                                    (spec.colIndex in constraintCheck.suspectColIndices ||
                                        spec.colIndex in constraintCheck.mismatchColIndices)) ||
                                    row.messages.any {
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
            } else if (!hasStructuredContent && !hasSolverIssues) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(start = 26.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(11.dp))
                    Text("সারি ${bn(row.lineNumber.toString())} · বৈধ", fontSize = 9.5.sp, color = EmeraldGrade)
                }
            }

            if (constraintCheck != null && (constraintCheck.warnings.isNotEmpty() || constraintCheck.deducedHints.isNotEmpty() || constraintCheck.fixSuggestions.isNotEmpty())) {
                constraintCheck.warnings.forEach { warn ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(start = 26.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(11.dp))
                        Text(warn, fontSize = 10.sp, color = AmberNotice, lineHeight = 13.sp)
                    }
                }
                constraintCheck.deducedHints.forEach { hint ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(start = 26.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(11.dp))
                        Text("অনুমিত: $hint", fontSize = 9.5.sp, color = TealDark, lineHeight = 12.5.sp)
                    }
                }
                if (onEditCell != null && constraintCheck.fixSuggestions.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        constraintCheck.fixSuggestions.forEach { fix ->
                            CompactSmartSuggestionPill(
                                label = fix.labelBn,
                                onClick = {
                                    onEditCell(row.dataRowIndex, fix.colIndex, fix.newValue)
                                },
                                accentColor = if (fix.isConfidenceConfirm) EmeraldGrade else TealDark,
                                bgColor = if (fix.isConfidenceConfirm) Color.White else TealSoft
                            )
                        }
                    }
                }
            }

            if (hasConflicts) {
                InlineCellConflictsStrip(
                    conflicts = rowConflicts,
                    onlyImportNewCells = false,
                    onKeepSaved = onEditCell?.let { cb ->
                        { item ->
                            if (item.colIndex >= 0) cb(row.dataRowIndex, item.colIndex, item.savedRawForApply)
                        }
                    },
                    modifier = Modifier.padding(start = 26.dp)
                )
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
                            CompactSmartSuggestionPill(
                                label = "প্রস্তাব: রোল ${bn(matchedStu.roll.toString())} (${matchedStu.name.take(12)})",
                                onClick = {
                                    onEditCell(row.dataRowIndex, rSpec.colIndex, matchedStu.roll.toString())
                                },
                                accentColor = TealPrimary,
                                bgColor = TealSoft
                            )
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

private fun csvColDisplayWidth(col: CsvEditableColumnSpec, tableZoom: Float): Dp {
    return when {
        col.targetType == "standard" && col.targetKey == "roll" -> (44f * tableZoom).coerceIn(24f, 72f).dp
        col.targetType == "standard" && col.targetKey == "name" -> (96f * tableZoom).coerceIn(52f, 160f).dp
        else -> (col.widthDp.value * tableZoom).coerceIn(28f, 210f).dp
    }
}

@Composable
internal fun CsvCompactTableHeaderRow(
    editableColumns: List<CsvEditableColumnSpec>,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    tableZoom: Float = 1f
) {
    val hdrSp = (9.5f * tableZoom).coerceIn(6.5f, 14f).sp
    val hdrLine = (11.5f * tableZoom).coerceIn(8f, 16.5f).sp
    val checkW = (22f * tableZoom).coerceIn(13f, 36f).dp
    val statusW = (36f * tableZoom).coerceIn(22f, 58f).dp
    val hPad = (5f * tableZoom).coerceIn(2.5f, 9f).dp
    val vPad = (5f * tableZoom).coerceIn(2.5f, 8f).dp
    val gap = (3.5f * tableZoom).coerceIn(2f, 7f).dp

    val frozenCols = remember(editableColumns) {
        editableColumns.filter {
            it.targetType == "standard" && (it.targetKey == "roll" || it.targetKey == "name")
        }.sortedBy { if (it.targetKey == "roll") 0 else 1 }
    }
    val scrollableCols = remember(editableColumns) {
        editableColumns.filterNot {
            it.targetType == "standard" && (it.targetKey == "roll" || it.targetKey == "name")
        }
    }

    Surface(
        color = SlateSurfaceVariant,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Frozen Left Pane: Check + Status + Roll + Name
            Row(
                modifier = Modifier.padding(horizontal = hPad, vertical = vPad),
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
                    maxLines = 1,
                    modifier = Modifier.width(statusW)
                )
                frozenCols.forEach { col ->
                    Text(
                        col.labelBn,
                        fontSize = hdrSp,
                        lineHeight = hdrLine,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        textAlign = if (col.isNumeric) TextAlign.Center else TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(csvColDisplayWidth(col, tableZoom))
                    )
                }
            }
            if (scrollableCols.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(TealPrimary.copy(alpha = 0.30f))
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    scrollableCols.forEach { col ->
                        Text(
                            col.labelBn,
                            fontSize = hdrSp,
                            lineHeight = hdrLine,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            textAlign = if (col.isNumeric || col.targetKey == "cls") TextAlign.Center else TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(csvColDisplayWidth(col, tableZoom))
                        )
                    }
                }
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
    onEditCell: ((dataRowIndex: Int, colIndex: Int, newValue: String) -> Unit)?,
    constraintCheck: CsvRowConstraintCheck? = null
) {
    val isError = row.status == CsvRowStatus.ERROR
    val isExcluded = row.isExcludedNonClass
    val isDupBlocked = !isError && !isExcluded && (row.isDuplicateWithinCsv || (skipDuplicates && row.isDuplicateInExisting))
    val isInteractive = !isError && !isDupBlocked
    val hasSolverIssues = constraintCheck?.hasIssues == true

    val rowBg = when {
        isExcluded || isDupBlocked -> SlateBg
        isError -> RoseBg.copy(alpha = 0.7f)
        row.status == CsvRowStatus.WARNING || hasSolverIssues -> AmberBg.copy(alpha = 0.7f)
        selected -> Color.White
        else -> SlateBg.copy(alpha = 0.5f)
    }
    val statusDotColor = when {
        isExcluded || isDupBlocked -> SlateMuted
        isError -> RoseDanger
        row.status == CsvRowStatus.WARNING || hasSolverIssues -> AmberNotice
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

    val checkW = (22f * tableZoom).coerceIn(13f, 36f).dp
    val statusW = (36f * tableZoom).coerceIn(22f, 58f).dp
    val hPad = (5f * tableZoom).coerceIn(2.5f, 9f).dp
    val vPad = (3f * tableZoom).coerceIn(1.5f, 6f).dp
    val gap = (3.5f * tableZoom).coerceIn(2f, 7f).dp
    val badgeSp = (8.5f * tableZoom).coerceIn(6f, 12.5f).sp
    val msgSp = (9.5f * tableZoom).coerceIn(7f, 13f).sp

    val frozenCols = remember(editableColumns) {
        editableColumns.filter {
            it.targetType == "standard" && (it.targetKey == "roll" || it.targetKey == "name")
        }.sortedBy { if (it.targetKey == "roll") 0 else 1 }
    }
    val scrollableCols = remember(editableColumns) {
        editableColumns.filterNot {
            it.targetType == "standard" && (it.targetKey == "roll" || it.targetKey == "name")
        }
    }

    @Composable
    fun renderCsvCell(col: CsvEditableColumnSpec) {
        val valStr = row.rawCells.getOrNull(col.colIndex).orEmpty()
        val cellErr = isError && (
            (col.targetKey == "roll" && row.resolvedRoll == null) ||
                (col.targetKey == "cls" && row.resolvedCls == null) ||
                (col.targetKey == "name" && row.resolvedName.isBlank() && row.resolvedRoll == null)
            )
        val cellWarn = !cellErr && (
            (constraintCheck != null &&
                (col.colIndex in constraintCheck.suspectColIndices ||
                    col.colIndex in constraintCheck.mismatchColIndices)) ||
                row.messages.any {
                    it.contains(col.targetKey, ignoreCase = true) ||
                        it.contains(col.labelBn, ignoreCase = true) ||
                        (col.targetKey == "roll" && isDupBlocked) ||
                        (col.targetKey == "mobile" && it.contains("মোবাইল")) ||
                        (col.targetKey == "religion" && it.contains("ধর্ম"))
                }
            )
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
            modifier = Modifier.width(csvColDisplayWidth(col, tableZoom))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Frozen Left Pane: Check + Status + Roll + Name
            Row(
                modifier = Modifier.padding(horizontal = hPad, vertical = vPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                Box(modifier = Modifier.width(checkW), contentAlignment = Alignment.Center) {
                    Checkbox(
                        checked = isInteractive && selected,
                        onCheckedChange = { if (editMode && isInteractive) onToggle() },
                        enabled = editMode && isInteractive,
                        modifier = Modifier
                            .size((22f * tableZoom).coerceIn(13f, 28f).dp)
                            .scale((0.8f * tableZoom).coerceIn(0.50f, 1.05f))
                            .testTag("csv_table_check_${row.dataRowIndex}")
                    )
                }
                Surface(
                    color = statusDotColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.width(statusW)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(Modifier.size((4.5f * tableZoom).coerceIn(3f, 6f).dp).clip(CircleShape).background(statusDotColor))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            shortBadge,
                            fontSize = badgeSp,
                            fontWeight = FontWeight.Bold,
                            color = statusDotColor,
                            maxLines = 1
                        )
                    }
                }
                frozenCols.forEach { col -> renderCsvCell(col) }
            }

            if (scrollableCols.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(TealPrimary.copy(alpha = 0.25f))
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    scrollableCols.forEach { col -> renderCsvCell(col) }
                }
            }
        }
        if (row.messages.isNotEmpty()) {
            Text(
                text = "⚠ ${row.messages.first()}",
                fontSize = msgSp,
                color = if (isError) RoseDanger else AmberNotice,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 28.dp, end = 8.dp, bottom = 3.dp)
            )
        }
        HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
    }
}

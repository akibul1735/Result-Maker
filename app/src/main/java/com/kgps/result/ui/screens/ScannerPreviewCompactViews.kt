package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.kgps.result.ui.theme.AmberBg
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BlankNumeralStyle
import com.kgps.result.BlankSheetCatalog
import com.kgps.result.Repo
import com.kgps.result.SavedCustomFormRecord
import com.kgps.result.Student
import com.kgps.result.Sub
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ExtractedClassSheet
import com.kgps.result.ai.FieldConfidence
import com.kgps.result.ai.RowValidationReport
import com.kgps.result.ai.ScannedSheetMergeHelper
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.termOrdinalBn
import com.kgps.result.ui.components.CompactSmartSuggestionPill
import com.kgps.result.ui.components.CompactTableCellInput
import com.kgps.result.ui.components.CompactTableZoomControls
import com.kgps.result.ui.components.findBestMatchingStudentByName
import com.kgps.result.ui.components.pinchToZoomTable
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

enum class ScannerPreviewFilter(val id: String) {
    ALL("all"),
    NEW("new"),
    UPDATE("update"),
    ISSUES("issues")
}

private data class ScannerTableColSpec(
    val key: String,
    val labelBn: String,
    val widthDp: Dp,
    val isNumeric: Boolean,
    val isContField: Boolean = false,
    val isGrandField: Boolean = false,
    val isTraitField: Boolean = false
)

internal fun findNextFreeRollForClass(
    cls: Int,
    existingStudents: List<Student>,
    sheetRows: List<ScannedStudentRow>
): Int {
    val usedRolls = buildSet {
        existingStudents.filter { it.cls == cls && it.roll > 0 }.forEach { add(it.roll) }
        sheetRows.forEach { r ->
            fromBn(r.rollText.trim()).toIntOrNull()?.takeIf { it > 0 }?.let { add(it) }
        }
    }
    var candidate = 1
    while (candidate in usedRolls && candidate < 9999) candidate++
    return candidate
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScannerCompactTableSection(
    sheet: ExtractedClassSheet,
    rows: List<ScannedStudentRow>,
    activeSub: Sub,
    hasOtherTermTraitData: Boolean,
    reportsByRowId: Map<String, RowValidationReport>,
    existingStudents: List<Student>,
    canManageStudents: Boolean,
    canEditAttendance: Boolean = true,
    numeralStyle: BlankNumeralStyle = BlankNumeralStyle.BENGALI,
    onlyImportNewCells: Boolean = false,
    savedCustomForms: List<SavedCustomFormRecord> = emptyList(),
    editMode: Boolean = false,
    tableZoom: Float = 1.0f,
    onTableZoomChange: (Float) -> Unit = {},
    onToggleRowSelected: (String) -> Unit,
    onUpdateRowField: (rowId: String, rollText: String?, name: String?, markEntry: Pair<String, String>?, verifyField: String?) -> Unit,
    onRemoveRow: (String) -> Unit,
    onRowEditStart: (rowId: String) -> Unit = {}
) {
    val hScroll = rememberScrollState()
    val fInt: (Int) -> String = { v -> BlankSheetCatalog.formatInt(v, numeralStyle) }
    val showRollCol = sheet.hasRollColumn || rows.any {
        it.rollText.isNotBlank() || reportsByRowId[it.id]?.hardErrors?.get("roll") != null
    }
    val showNameCol = sheet.hasNameColumn || rows.any {
        it.name.isNotBlank() || reportsByRowId[it.id]?.hardErrors?.get("name") != null
    }

    val dynamicCols = remember(
        sheet.sheetKind,
        sheet.scope,
        sheet.term,
        sheet.rows,
        sheet.templateColumnIds,
        sheet.monthlyWorkingDays,
        sheet.customColumnTitles,
        activeSub,
        hasOtherTermTraitData,
        numeralStyle
    ) {
        val isArt = activeSub.comps.size == 1 && activeSub.comps.first().key == "TOTAL" && activeSub.written == 0
        when (sheet.sheetKind) {
            ClassSheetKind.SINGLE_TERM_MARKS -> {
                val showContinuous = sheet.scope != ClassSheetImportScope.WR_ONLY
                val showWritten = activeSub.written > 0 && sheet.scope != ClassSheetImportScope.CONT_ONLY
                val showGrand = sheet.scope == ClassSheetImportScope.BOTH
                val anyBreakdown = showContinuous && activeSub.comps.any { c ->
                    rows.any { r ->
                        !r.marksText[c.key].isNullOrBlank() ||
                            reportsByRowId[r.id]?.hardErrors?.get(c.key) != null ||
                            reportsByRowId[r.id]?.uncertainWarnings?.get(c.key) != null
                    }
                }
                val allGrandOnly = rows.isNotEmpty() && rows.all { r ->
                    reportsByRowId[r.id]?.isGrandTotalOnlyMode == true
                }
                buildList {
                    if (isArt) {
                        add(ScannerTableColSpec("TOTAL", "শিল্পকলা (${fInt(activeSub.max)})", 82.dp, isNumeric = true))
                        if (showGrand) add(ScannerTableColSpec("GRAND", "মোট", 64.dp, isNumeric = true, isGrandField = true))
                    } else if (allGrandOnly) {
                        add(ScannerTableColSpec("GRAND", "মোট (${fInt(activeSub.max)})", 72.dp, isNumeric = true, isGrandField = true))
                    } else {
                        if (anyBreakdown) {
                            activeSub.comps.forEach { c ->
                                val full = when (c.key) {
                                    "TB" -> "পাঠ্যপুস্তক"
                                    "ACT" -> "সক্রিয়তা"
                                    "LANG" -> "ভাষাদক্ষতা"
                                    "CT" -> "ক্লাস টেস্ট"
                                    else -> "মোট"
                                }
                                add(ScannerTableColSpec(c.key, "$full (${fInt(c.max)})", 78.dp, isNumeric = true))
                            }
                        }
                        if (showContinuous) {
                            add(ScannerTableColSpec("CONT", "ধারা. (${fInt(activeSub.comps.sumOf { it.max })})", 68.dp, isNumeric = true, isContField = true))
                        }
                        if (showWritten) {
                            add(ScannerTableColSpec("WR", "সাম. (${fInt(activeSub.written)})", 66.dp, isNumeric = true))
                        }
                        if (showGrand) {
                            add(ScannerTableColSpec("GRAND", "মোট (${fInt(activeSub.max)})", 62.dp, isNumeric = true, isGrandField = true))
                        }
                    }
                }
            }
            ClassSheetKind.THREE_TERM_MARKS -> {
                buildList {
                    (1..3).forEach { t ->
                        val tp = termOrdinalBn(t)
                        if (!isArt) {
                            add(ScannerTableColSpec("T${t}_CONT", "$tp ধারা.", 64.dp, isNumeric = true))
                            if (activeSub.written > 0) {
                                add(ScannerTableColSpec("T${t}_WR", "$tp সাম.", 64.dp, isNumeric = true))
                            }
                        }
                        add(ScannerTableColSpec("T${t}_TOTAL", "$tp মোট", 58.dp, isNumeric = true))
                    }
                }
            }
            ClassSheetKind.ATTENDANCE_TRAITS -> {
                val visibleTerms = if (hasOtherTermTraitData || sheet.term !in 1..3) listOf(1, 2, 3) else listOf(sheet.term.coerceIn(1, 3))
                val multi = visibleTerms.size > 1
                buildList {
                    visibleTerms.forEach { t ->
                        val prefix = if (multi) "${termOrdinalBn(t)} · " else ""
                        add(ScannerTableColSpec("PRES_$t", "${prefix}উপস্থিতি", if (multi) 84.dp else 72.dp, isNumeric = true, isTraitField = true))
                        add(ScannerTableColSpec("ACT_$t", "${prefix}সহপাঠক্রমিক", if (multi) 88.dp else 76.dp, isNumeric = false, isTraitField = true))
                        add(ScannerTableColSpec("DISC_$t", "${prefix}শৃঙ্খলা", if (multi) 80.dp else 68.dp, isNumeric = false, isTraitField = true))
                        add(ScannerTableColSpec("COND_$t", "${prefix}আচরণ", if (multi) 76.dp else 64.dp, isNumeric = false, isTraitField = true))
                        val hasDays = rows.any { !it.traitValues["DAYS_$t"].isNullOrBlank() }
                        if (hasDays) {
                            add(ScannerTableColSpec("DAYS_$t", "${prefix}কার্যদিবস", if (multi) 84.dp else 72.dp, isNumeric = true, isTraitField = true))
                        }
                    }
                }
            }
            ClassSheetKind.MONTHLY_ATTENDANCE -> {
                val months = run {
                    val fromTpl = sheet.templateColumnIds.mapNotNull { BlankSheetCatalog.monthFromColId(it) }
                    val fromRows = rows.flatMap { r -> r.marksText.keys.mapNotNull { BlankSheetCatalog.monthFromColId(it) } }
                    val fromWd = sheet.monthlyWorkingDays.keys
                    (fromTpl + fromRows + fromWd).distinct().sorted().ifEmpty { (1..5).toList() }
                }
                buildList {
                    months.forEach { m ->
                        add(ScannerTableColSpec(BlankSheetCatalog.monthColId(m), BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1], 54.dp, isNumeric = true))
                    }
                    add(ScannerTableColSpec(BlankSheetCatalog.MONTHLY_TOTAL_ID, "মোট", 58.dp, isNumeric = true))
                }
            }
            ClassSheetKind.CUSTOM_FORM -> {
                val fromTpl = sheet.templateColumnIds.filter { it.startsWith("CUS:") }.map { "CUS_" + it.removePrefix("CUS:") }
                val fromRows = rows.flatMap { r -> r.marksText.keys.filter { it.startsWith("CUS_") } }
                val fromTitles = sheet.customColumnTitles.indices.map { idx -> "CUS_$idx" }
                val keys = (fromTpl + fromTitles + fromRows).distinct().sortedBy {
                    it.removePrefix("CUS_").toIntOrNull() ?: 999
                }.ifEmpty { listOf("CUS_0", "CUS_1") }
                keys.map { k ->
                    val idx = k.removePrefix("CUS_").toIntOrNull()
                    val title = idx?.let { sheet.customColumnTitles.getOrNull(it) }?.takeIf { it.isNotBlank() }
                        ?: idx?.let { "কলাম ${bn((it + 1).toString())}" }
                        ?: k
                    ScannerTableColSpec(k, title.take(11), 84.dp, isNumeric = false)
                }
            }
        }
    }

    val checkW = (24f * tableZoom).coerceIn(14f, 38f).dp
    val statusW = (34f * tableZoom).coerceIn(22f, 54f).dp
    val rollW = (44f * tableZoom).coerceIn(24f, 70f).dp
    val nameW = (96f * tableZoom).coerceIn(52f, 160f).dp
    val hPad = (5f * tableZoom).coerceIn(2.5f, 9f).dp
    val vPad = (5f * tableZoom).coerceIn(2.5f, 8f).dp
    val gap = (3.5f * tableZoom).coerceIn(2f, 7f).dp
    val hdrSp = (9.5f * tableZoom).coerceIn(6.5f, 14f).sp
    val hdrLine = (11.5f * tableZoom).coerceIn(8f, 16.5f).sp
    val badgeSp = (8.5f * tableZoom).coerceIn(6f, 12.5f).sp

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .pinchToZoomTable(zoom = tableZoom, onZoomChange = onTableZoomChange)
            .testTag("scanner_compact_table")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateSurfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "টেবিল (${fInt(rows.size)} জন) · পিঞ্চ/বোতামে জুম",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                CompactTableZoomControls(
                    zoom = tableZoom,
                    onZoomChange = onTableZoomChange,
                    testTagPrefix = "scanner_table_zoom"
                )
            }
            HorizontalDivider(color = SlateOutline)

            // Sticky Header Row: Frozen Check + Status + Roll + Name on left | Scrollable data columns on right
            Surface(color = TealSoft, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = hPad, vertical = vPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        Text("✓", fontSize = hdrSp, fontWeight = FontWeight.Bold, color = TealDark, textAlign = TextAlign.Center, modifier = Modifier.width(checkW))
                        Text("অবস্থা", fontSize = hdrSp, fontWeight = FontWeight.Bold, color = TealDark, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.width(statusW))
                        if (showRollCol) {
                            Text("রোল", fontSize = hdrSp, fontWeight = FontWeight.Bold, color = TealDark, textAlign = TextAlign.Center, modifier = Modifier.width(rollW))
                        }
                        if (showNameCol) {
                            Text("নাম", fontSize = hdrSp, fontWeight = FontWeight.Bold, color = TealDark, maxLines = 1, modifier = Modifier.width(nameW))
                        }
                    }
                    if (dynamicCols.isNotEmpty() || editMode) {
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(TealPrimary.copy(alpha = 0.30f))
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(hScroll)
                                .padding(horizontal = hPad, vertical = vPad),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            dynamicCols.forEach { col ->
                                Text(
                                    text = col.labelBn,
                                    fontSize = hdrSp,
                                    lineHeight = hdrLine,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width((col.widthDp.value * tableZoom).coerceIn(28f, 200f).dp)
                                )
                            }
                            if (editMode) {
                                Spacer(Modifier.width((24f * tableZoom).coerceIn(18f, 34f).dp))
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = TealPrimary.copy(alpha = 0.25f))

            rows.forEachIndexed { idx, row ->
                key(row.id) {
                val report = reportsByRowId[row.id] ?: RowValidationReport(emptyMap(), emptyMap())
                val rollInt = fromBn(row.rollText.trim()).toIntOrNull()
                val normName = Repo.normalizeStudentNameForDup(row.name)
                val matchedExisting = (rollInt?.let { r -> existingStudents.find { it.cls == sheet.cls && it.roll == r } })
                    ?: normName.takeIf { it.isNotEmpty() }?.let { nn ->
                        existingStudents.find { it.cls == sheet.cls && Repo.normalizeStudentNameForDup(it.name) == nn }
                    }
                val isNewUnauthorized = sheet.sheetKind != ClassSheetKind.MONTHLY_ATTENDANCE &&
                    sheet.sheetKind != ClassSheetKind.CUSTOM_FORM &&
                    matchedExisting == null &&
                    !canManageStudents

                val hasSuspect = report.hasAnyIssue || report.fieldConfidences.values.any { it == FieldConfidence.SUSPECT }
                val rowBg = when {
                    !row.selected -> SlateBg.copy(alpha = 0.7f)
                    hasSuspect -> RoseBg.copy(alpha = 0.42f)
                    idx % 2 == 1 -> SlateSurfaceVariant.copy(alpha = 0.45f)
                    else -> Color.White
                }

                val fuzzyMatch = remember(row.id, row.name, sheet.cls, matchedExisting, existingStudents) {
                    if (matchedExisting == null && row.name.isNotBlank()) {
                        findBestMatchingStudentByName(sheet.cls, row.name, existingStudents)
                    } else null
                }
                val nextFreeRoll = remember(row.id, report.hardErrors["roll"], sheet.cls, existingStudents, sheet.rows) {
                    if (report.hardErrors["roll"] != null) {
                        findNextFreeRollForClass(sheet.cls, existingStudents, sheet.rows)
                    } else null
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rowBg)
                ) {
                    val rowVPad = (3.5f * tableZoom).coerceIn(1.5f, 6f).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Frozen Left Pane: Check + Status + Roll + Name
                        Row(
                            modifier = Modifier.padding(horizontal = hPad, vertical = rowVPad),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            Box(modifier = Modifier.width(checkW), contentAlignment = Alignment.Center) {
                                Checkbox(
                                    checked = row.selected,
                                    onCheckedChange = { if (editMode) onToggleRowSelected(row.id) },
                                    enabled = editMode,
                                    modifier = Modifier
                                        .scale((0.80f * tableZoom).coerceIn(0.50f, 1.05f))
                                        .size((20f * tableZoom).coerceIn(13f, 26f).dp)
                                )
                            }
                            val matchingCustomRecord = remember(sheet.cls, sheet.term, sheet.hideTermInHeader, sheet.sheetKind, savedCustomForms) {
                                if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheet.sheetKind == ClassSheetKind.CUSTOM_FORM) {
                                    val effTerm = if (sheet.hideTermInHeader) -1 else sheet.term.coerceIn(1, 3)
                                    savedCustomForms.firstOrNull {
                                        it.cls == sheet.cls && it.term == effTerm && it.sheetKindName == sheet.sheetKind.name
                                    }
                                } else null
                            }
                            val newCellsCount = remember(onlyImportNewCells, row, matchedExisting, sheet, matchingCustomRecord, canManageStudents, canEditAttendance) {
                                if (!onlyImportNewCells) -1
                                else ScannedSheetMergeHelper.countNewCellsForPreview(
                                    existingStudent = matchedExisting,
                                    row = row,
                                    sheet = sheet,
                                    existingCustomRecord = matchingCustomRecord,
                                    canManageStudents = canManageStudents,
                                    canEditAttendance = canEditAttendance
                                )
                            }
                            val (stLabel, stColor, stBg) = when {
                                isNewUnauthorized -> Triple("অনু!", RoseDanger, RoseBg)
                                report.hasHardError -> Triple("ত্রু", RoseDanger, RoseBg)
                                onlyImportNewCells && newCellsCount == 0 && (matchedExisting != null || matchingCustomRecord != null) ->
                                    Triple("পূর্ণ", SlateMuted, SlateSurfaceVariant)
                                onlyImportNewCells && newCellsCount > 0 ->
                                    Triple("+${fInt(newCellsCount)}", TealDark, TealSoft)
                                sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheet.sheetKind == ClassSheetKind.CUSTOM_FORM ->
                                    Triple("জমা", TealDark, TealSoft)
                                matchedExisting != null -> Triple("আপ", TealDark, TealSoft)
                                else -> Triple("নতু", EmeraldGrade, EmeraldSoft)
                            }
                            Surface(
                                color = stBg,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.width(statusW)
                            ) {
                                Text(
                                    text = stLabel,
                                    fontSize = badgeSp,
                                    fontWeight = FontWeight.Bold,
                                    color = stColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 2.5.dp)
                                )
                            }

                            if (showRollCol) {
                                val rConf = report.fieldConfidences["roll"] ?: FieldConfidence.SURE
                                val rErr = report.hardErrors["roll"] != null
                                val rWarn = !rErr && (report.uncertainWarnings["roll"] != null || rConf == FieldConfidence.SUSPECT)
                                val displayRoll = if (editMode) row.rollText else BlankSheetCatalog.formatDigits(row.rollText, numeralStyle)
                                CompactTableCellInput(
                                    value = displayRoll,
                                    onValueChange = {
                                        onRowEditStart(row.id)
                                        onUpdateRowField(row.id, it, null, null, null)
                                    },
                                    isNumeric = true,
                                    isError = rErr,
                                    isWarning = rWarn,
                                    isSure = !rErr && !rWarn && rConf == FieldConfidence.SURE && row.rollText.isNotBlank(),
                                    readOnly = !editMode,
                                    enabled = editMode,
                                    zoom = tableZoom,
                                    placeholder = "রোল",
                                    onFocusGained = { onRowEditStart(row.id) },
                                    modifier = Modifier.width(rollW)
                                )
                            }

                            if (showNameCol) {
                                val hasDbName = matchedExisting != null && matchedExisting.name.isNotBlank()
                                val useDbName = hasDbName && !row.useScannedNameForExisting
                                val displayedName = if (useDbName) matchedExisting.name else row.name
                                val nConf = report.fieldConfidences["name"] ?: FieldConfidence.SURE
                                val nErr = !useDbName && report.hardErrors["name"] != null
                                val nWarn = !useDbName && !nErr && (report.uncertainWarnings["name"] != null || nConf == FieldConfidence.SUSPECT)
                                CompactTableCellInput(
                                    value = displayedName,
                                    onValueChange = {
                                        if (!useDbName) {
                                            onRowEditStart(row.id)
                                            onUpdateRowField(row.id, null, it, null, null)
                                        }
                                    },
                                    isNumeric = false,
                                    isError = nErr,
                                    isWarning = nWarn,
                                    isSure = useDbName || (!nErr && !nWarn && nConf == FieldConfidence.SURE && displayedName.isNotBlank()),
                                    readOnly = useDbName || !editMode,
                                    enabled = editMode && !useDbName,
                                    zoom = tableZoom,
                                    centered = false,
                                    placeholder = "নাম",
                                    onFocusGained = { if (!useDbName) onRowEditStart(row.id) },
                                    modifier = Modifier.width(nameW)
                                )
                            }
                        }

                        if (dynamicCols.isNotEmpty() || editMode) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .fillMaxHeight()
                                    .background(TealPrimary.copy(alpha = 0.25f))
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(hScroll)
                                    .padding(horizontal = hPad, vertical = rowVPad),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                dynamicCols.forEach { col ->
                                    val rawVal = when {
                                        col.isContField -> row.sheetContinuousTotal.orEmpty()
                                        col.isGrandField -> row.sheetGrandTotal.orEmpty()
                                        col.isTraitField -> row.traitValues[col.key].orEmpty()
                                        else -> row.marksText[col.key].orEmpty()
                                    }
                                    val fConf = report.fieldConfidences[col.key] ?: FieldConfidence.NEUTRAL
                                    val fErr = report.hardErrors[col.key] != null
                                    val fWarn = !fErr && (report.uncertainWarnings[col.key] != null || fConf == FieldConfidence.SUSPECT || col.key in report.mismatchFields)
                                    val updateKey = if (col.isTraitField) "TRAIT:${col.key}" else col.key
                                    val displayCellVal = if (!editMode && (col.isNumeric || rawVal.any { it.isDigit() })) {
                                        BlankSheetCatalog.formatDigits(rawVal, numeralStyle)
                                    } else rawVal
                                    CompactTableCellInput(
                                        value = displayCellVal,
                                        onValueChange = { v ->
                                            onRowEditStart(row.id)
                                            onUpdateRowField(row.id, null, null, updateKey to v, null)
                                        },
                                        isNumeric = col.isNumeric,
                                        isError = fErr,
                                        isWarning = fWarn,
                                        isSure = !fErr && !fWarn && fConf == FieldConfidence.SURE && rawVal.isNotBlank(),
                                        readOnly = !editMode,
                                        enabled = editMode,
                                        zoom = tableZoom,
                                        centered = col.isNumeric || col.isTraitField,
                                        placeholder = "—",
                                        onFocusGained = { onRowEditStart(row.id) },
                                        modifier = Modifier.width((col.widthDp.value * tableZoom).coerceIn(28f, 200f).dp)
                                    )
                                }

                                if (editMode) {
                                    IconButton(
                                        onClick = { onRemoveRow(row.id) },
                                        modifier = Modifier.size((24f * tableZoom).coerceIn(18f, 34f).dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "সারি মুছুন", tint = SlateMuted, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    val hasFirstIssue = report.hardErrors.values.firstOrNull()
                        ?: report.uncertainWarnings.values.firstOrNull()
                        ?: report.arithmeticWarning
                    if (hasFirstIssue != null || (editMode && (fuzzyMatch != null || nextFreeRoll != null || report.quickFixes.isNotEmpty()))) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 8.dp, bottom = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (hasFirstIssue != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = hasFirstIssue,
                                        fontSize = 10.sp,
                                        color = RoseDanger,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (editMode) {
                                report.quickFixes.take(2).forEach { fix ->
                                    CompactSmartSuggestionPill(
                                        label = fix.labelBn,
                                        accentColor = EmeraldGrade,
                                        bgColor = EmeraldSoft,
                                        onClick = { onUpdateRowField(row.id, null, null, fix.targetField to fix.newValue, null) }
                                    )
                                }
                                if (nextFreeRoll != null) {
                                    CompactSmartSuggestionPill(
                                        label = "ফাঁকা রোল ${bn(nextFreeRoll.toString())} দিন",
                                        accentColor = AmberNotice,
                                        bgColor = AmberBg,
                                        onClick = { onUpdateRowField(row.id, nextFreeRoll.toString(), null, null, "roll") }
                                    )
                                }
                                if (fuzzyMatch != null) {
                                    CompactSmartSuggestionPill(
                                        label = "প্রস্তাব: রোল ${bn(fuzzyMatch.roll.toString())} (${fuzzyMatch.name.take(12)})",
                                        onClick = { onUpdateRowField(row.id, fuzzyMatch.roll.toString(), null, null, "roll") }
                                    )
                                }
                                if (report.uncertainWarnings.isNotEmpty() || report.arithmeticWarning != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                                        modifier = Modifier.clickable {
                                            onRowEditStart(row.id)
                                            report.uncertainWarnings.keys.forEach { k ->
                                                onUpdateRowField(row.id, null, null, null, k)
                                            }
                                            if (report.arithmeticWarning != null) {
                                                onUpdateRowField(row.id, null, null, null, "arithmetic")
                                            }
                                        }
                                    ) {
                                        Text(
                                            "✓ সব ঠিক",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RoseDanger,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f))
                }
                }
            }
        }
    }
}

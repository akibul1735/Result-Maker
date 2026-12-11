package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.CsvValidatedRow
import com.kgps.result.Repo
import com.kgps.result.Student
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.bn
import com.kgps.result.fmtExactEn
import com.kgps.result.fromBn
import com.kgps.result.isAbsentToken
import com.kgps.result.isCompAbsent
import com.kgps.result.parseMarkNumberOrNull
import com.kgps.result.termOrdinalBn
import com.kgps.result.ui.screens.CsvEditableColumnSpec
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.abs

data class CellConflictItem(
    val fieldKey: String,
    val labelBn: String,
    val savedDisplayBn: String,
    val savedRawForApply: String,
    val scannedDisplayBn: String,
    val colIndex: Int = -1
)

private fun shortCompLabelBn(comp: String): String = when (comp) {
    "TB" -> "পাঠ্য"
    "ACT" -> "সক্রি."
    "LANG" -> "ভাষা"
    "CT" -> "টেস্ট"
    "CONT" -> "ধারাবাহিক"
    "WR" -> "সামষ্টিক"
    "TOTAL", "GRAND" -> "মোট"
    else -> comp
}

private fun compareMarkCell(
    existing: Student,
    uiKey: String,
    dbKey: String,
    subKey: String,
    term: Int,
    absComp: String,
    labelBn: String,
    rawScanned: String?,
    colIndex: Int = -1
): CellConflictItem? {
    val clean = rawScanned?.trim().orEmpty()
    if (clean.isEmpty() || Repo.isBlankOrDashPlaceholder(clean)) return null
    val savedNum = existing.m[dbKey]
    val savedAbs = existing.isCompAbsent(subKey, term, absComp)
    if (savedNum == null && !savedAbs) return null

    if (isAbsentToken(clean)) {
        if (savedAbs) return null
        val num = savedNum ?: return null
        return CellConflictItem(
            fieldKey = uiKey,
            labelBn = labelBn,
            savedDisplayBn = bn(fmtExactEn(num)),
            savedRawForApply = fmtExactEn(num),
            scannedDisplayBn = "A (অনু.)",
            colIndex = colIndex
        )
    }

    val stripped = clean.replace(Regex("\\s*(দিন|days?)\\s*$", RegexOption.IGNORE_CASE), "")
    val scannedNum = parseMarkNumberOrNull(stripped) ?: return null
    return when {
        savedAbs -> CellConflictItem(
            fieldKey = uiKey,
            labelBn = labelBn,
            savedDisplayBn = "A (অনু.)",
            savedRawForApply = "A",
            scannedDisplayBn = bn(fmtExactEn(scannedNum)),
            colIndex = colIndex
        )
        savedNum != null && abs(savedNum - scannedNum) > 0.005 -> CellConflictItem(
            fieldKey = uiKey,
            labelBn = labelBn,
            savedDisplayBn = bn(fmtExactEn(savedNum)),
            savedRawForApply = fmtExactEn(savedNum),
            scannedDisplayBn = bn(fmtExactEn(scannedNum)),
            colIndex = colIndex
        )
        else -> null
    }
}

private fun compareTextCell(
    uiKey: String,
    labelBn: String,
    savedRaw: String?,
    scannedRaw: String?,
    numericCompare: Boolean = false,
    colIndex: Int = -1
): CellConflictItem? {
    val saved = savedRaw?.trim().orEmpty()
    val scanned = scannedRaw?.trim().orEmpty()
    if (saved.isEmpty() || scanned.isEmpty() || Repo.isBlankOrDashPlaceholder(scanned)) return null
    val same = if (numericCompare) {
        val s1 = fromBn(saved.replace(Regex("\\s*(দিন|days?)\\s*$", RegexOption.IGNORE_CASE), "")).trim()
        val s2 = fromBn(scanned.replace(Regex("\\s*(দিন|days?)\\s*$", RegexOption.IGNORE_CASE), "")).trim()
        s1 == s2
    } else {
        saved.equals(scanned, ignoreCase = true)
    }
    if (same) return null
    return CellConflictItem(
        fieldKey = uiKey,
        labelBn = labelBn,
        savedDisplayBn = if (numericCompare) bn(saved) else saved,
        savedRawForApply = saved,
        scannedDisplayBn = if (numericCompare) bn(scanned) else scanned,
        colIndex = colIndex
    )
}

fun computeScannedRowConflicts(
    row: ScannedStudentRow,
    existing: Student?,
    subKey: String,
    activeTerm: Int,
    sheetKind: ClassSheetKind
): List<CellConflictItem> {
    if (existing == null) return emptyList()
    val out = mutableListOf<CellConflictItem>()
    when (sheetKind) {
        ClassSheetKind.SINGLE_TERM_MARKS -> {
            listOf("TB", "ACT", "LANG", "CT").forEach { c ->
                compareMarkCell(
                    existing = existing,
                    uiKey = c,
                    dbKey = "${subKey}_${activeTerm}_$c",
                    subKey = subKey,
                    term = activeTerm,
                    absComp = "CONT",
                    labelBn = shortCompLabelBn(c),
                    rawScanned = row.marksText[c]
                )?.let(out::add)
            }
            compareMarkCell(
                existing = existing,
                uiKey = "CONT",
                dbKey = "${subKey}_${activeTerm}_CONT",
                subKey = subKey,
                term = activeTerm,
                absComp = "CONT",
                labelBn = "ধারাবাহিক",
                rawScanned = row.sheetContinuousTotal
            )?.let(out::add)
            compareMarkCell(
                existing = existing,
                uiKey = "WR",
                dbKey = "${subKey}_${activeTerm}_WR",
                subKey = subKey,
                term = activeTerm,
                absComp = "WR",
                labelBn = "সামষ্টিক",
                rawScanned = row.marksText["WR"]
            )?.let(out::add)
            compareMarkCell(
                existing = existing,
                uiKey = "TOTAL",
                dbKey = "${subKey}_${activeTerm}_TOTAL",
                subKey = subKey,
                term = activeTerm,
                absComp = "CONT",
                labelBn = "মোট",
                rawScanned = row.marksText["TOTAL"]
            )?.let(out::add)
        }

        ClassSheetKind.THREE_TERM_MARKS -> {
            (1..3).forEach { t ->
                val tShort = "${termOrdinalBn(t)} প্রান্তিক"
                listOf("CONT" to "CONT", "WR" to "WR", "TOTAL" to "CONT").forEach { (comp, absComp) ->
                    val uiKey = "T${t}_$comp"
                    compareMarkCell(
                        existing = existing,
                        uiKey = uiKey,
                        dbKey = "${subKey}_${t}_$comp",
                        subKey = subKey,
                        term = t,
                        absComp = absComp,
                        labelBn = "$tShort ${shortCompLabelBn(comp)}",
                        rawScanned = row.marksText[uiKey]
                    )?.let(out::add)
                }
            }
        }

        ClassSheetKind.ATTENDANCE_TRAITS -> {
            row.traitValues.forEach { (xKey, scannedVal) ->
                val isNum = xKey.startsWith("DAYS_") || xKey.startsWith("PRES_")
                compareTextCell(
                    uiKey = "TRAIT:$xKey",
                    labelBn = Repo.friendlyCsvPreviewLabelBn("text", xKey),
                    savedRaw = existing.x[xKey],
                    scannedRaw = scannedVal,
                    numericCompare = isNum
                )?.let(out::add)
            }
            if (row.remark.isNotBlank()) {
                val remKey = "REM_$activeTerm"
                compareTextCell(
                    uiKey = "REMARK",
                    labelBn = "মন্তব্য",
                    savedRaw = existing.x[remKey],
                    scannedRaw = row.remark
                )?.let(out::add)
            }
        }

        else -> Unit
    }
    return out
}

internal fun computeCsvRowConflicts(
    row: CsvValidatedRow,
    editableColumns: List<CsvEditableColumnSpec>,
    existing: Student?
): List<CellConflictItem> {
    if (existing == null) return emptyList()
    val out = mutableListOf<CellConflictItem>()
    editableColumns.forEach { spec ->
        val raw = row.rawCells.getOrNull(spec.colIndex)?.trim().orEmpty()
        if (raw.isEmpty() || Repo.isBlankOrDashPlaceholder(raw)) return@forEach
        when (spec.targetType) {
            "mark" -> {
                val parts = spec.targetKey.split('_')
                if (parts.size == 3) {
                    val subKey = parts[0]
                    val term = parts[1].toIntOrNull() ?: return@forEach
                    val comp = parts[2]
                    val absComp = if (comp == "WR") "WR" else "CONT"
                    compareMarkCell(
                        existing = existing,
                        uiKey = spec.targetKey,
                        dbKey = spec.targetKey,
                        subKey = subKey,
                        term = term,
                        absComp = absComp,
                        labelBn = Repo.friendlyCsvPreviewLabelBn("mark", spec.targetKey),
                        rawScanned = raw,
                        colIndex = spec.colIndex
                    )?.let(out::add)
                }
            }
            "text", "custom" -> {
                val isNum = spec.targetKey.startsWith("DAYS_") || spec.targetKey.startsWith("PRES_")
                compareTextCell(
                    uiKey = spec.targetKey,
                    labelBn = spec.labelBn.ifBlank { Repo.friendlyCsvPreviewLabelBn("text", spec.targetKey) },
                    savedRaw = existing.x[spec.targetKey],
                    scannedRaw = raw,
                    numericCompare = isNum,
                    colIndex = spec.colIndex
                )?.let(out::add)
            }
            "standard" -> {
                val saved = when (spec.targetKey) {
                    "guardian" -> existing.guardian
                    "mobile" -> existing.mobile
                    "village" -> existing.village
                    "religion" -> existing.religion
                    else -> null
                }
                if (saved != null) {
                    compareTextCell(
                        uiKey = spec.targetKey,
                        labelBn = spec.labelBn,
                        savedRaw = saved,
                        scannedRaw = raw,
                        colIndex = spec.colIndex
                    )?.let(out::add)
                }
            }
        }
    }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineCellConflictsStrip(
    conflicts: List<CellConflictItem>,
    onlyImportNewCells: Boolean = false,
    onKeepSaved: ((CellConflictItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (conflicts.isEmpty()) return
    Surface(
        color = AmberBg,
        border = BorderStroke(1.dp, AmberBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_cell_conflicts_strip")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                    contentDescription = "সংরক্ষিত ও স্ক্যান মানের অমিল",
                    tint = AmberNotice,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = buildString {
                        append("অমিল (${bn(conflicts.size.toString())}টি)")
                        if (onlyImportNewCells) append(" · ফাঁকা ঘর মোডে বদলাবে না")
                    },
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AmberNotice
                )
            }

            conflicts.forEach { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, AmberBorder.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${item.labelBn}:",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Surface(
                            color = TealSoft,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "সংরক্ষিত: ${item.savedDisplayBn}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = AmberBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "স্ক্যান: ${item.scannedDisplayBn}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberNotice,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (onKeepSaved != null && !onlyImportNewCells) {
                            Surface(
                                color = TealDark,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .clickable { onKeepSaved(item) }
                                    .testTag("keep_saved_${item.fieldKey}")
                            ) {
                                Text(
                                    text = "${item.savedDisplayBn} রাখুন",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
fun InlineSavedValueMicroTag(
    savedDisplayBn: String,
    onKeepSaved: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AmberBg,
        border = BorderStroke(0.6.dp, AmberBorder),
        shape = RoundedCornerShape(5.dp),
        modifier = if (onKeepSaved != null) {
            modifier.clickable { onKeepSaved() }
        } else {
            modifier
        }
    ) {
        Text(
            text = "আগে: $savedDisplayBn",
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = AmberNotice,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

package com.kgps.result.ui.screens

import com.kgps.result.BlankSheetCatalog
import com.kgps.result.BlankSheetQrMeta
import com.kgps.result.CsvImportAssistant
import com.kgps.result.CsvImportModule
import com.kgps.result.CsvPromptConfig
import com.kgps.result.CsvValidatedRow
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ScanConstraintSolver
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.ai.SheetScanDetection
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.validateScannedStudentRow
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.defaultSelectedColumnKeys
import com.kgps.result.effectiveTermsForConfig
import com.kgps.result.fromBn
import com.kgps.result.subjectsFor
import com.kgps.result.termOrdinalBn

const val CSV_MAX_QUEUED_PHOTOS = 15
const val CSV_MAX_SHARE_BATCH_PHOTOS = 10
const val CSV_UNGROUPED_KEY = "UNGROUPED"

data class CsvPhotoGroup(
    val key: String,
    val labelBn: String,
    val shortLabelBn: String,
    val meta: BlankSheetQrMeta?,
    val primaryDetection: SheetScanDetection?,
    val primarySourceLabelBn: String?,
    val photoIds: List<String>,
    val isUngrouped: Boolean = false
)

data class CsvBridgeGroupDraft(
    val rawText: String = "",
    val editedRowCells: Map<Int, List<String>> = emptyMap(),
    val promptConfigOverride: CsvPromptConfig? = null,
    val isSaved: Boolean = false,
    val savedSummaryBn: String? = null
)

data class CsvBridgeSessionState(
    val attachedPhotos: List<AttachedSheetPhoto> = emptyList(),
    val selectedPhotoId: String? = null,
    val activeGroupKey: String? = null,
    val groupDrafts: Map<String, CsvBridgeGroupDraft> = emptyMap(),
    val activeTab: CsvImportTabMode = CsvImportTabMode.AI_BRIDGE,
    val filterMode: VisionFilterMode = VisionFilterMode.DOCUMENT_CLEAN,
    val attachImageWithShare: Boolean = true,
    val promptConfig: CsvPromptConfig? = null,
    val awaitingAiReturnFrom: ExternalAiTarget? = null,
    val lastCopiedPrompt: String = "",
    val shareBatchIndexByGroup: Map<String, Int> = emptyMap()
) {
    val hasActiveWork: Boolean
        get() = attachedPhotos.isNotEmpty() || groupDrafts.values.any { it.rawText.isNotBlank() }
}

data class CsvBatchMergeResult(
    val mergedCsv: String,
    val addedRowCount: Int,
    val updatedRowCount: Int,
    val totalRowCount: Int
)

data class CsvCellFixSuggestion(
    val labelBn: String,
    val colIndex: Int,
    val newValue: String,
    val isConfidenceConfirm: Boolean = false
)

data class CsvRowConstraintCheck(
    val suspectColIndices: Set<Int> = emptySet(),
    val mismatchColIndices: Set<Int> = emptySet(),
    val deducedHints: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val fixSuggestions: List<CsvCellFixSuggestion> = emptyList()
) {
    val hasIssues: Boolean
        get() = suspectColIndices.isNotEmpty() || mismatchColIndices.isNotEmpty() || warnings.isNotEmpty()
}

private val UNCERTAIN_MARKER_REGEX = Regex("\\s*\\[\\?\\]\\s*")

fun hasUncertaintyMarker(raw: String): Boolean = raw.contains("[?]")

fun stripUncertaintyMarker(raw: String): String =
    if (raw.contains("[?]")) UNCERTAIN_MARKER_REGEX.replace(raw, "").trim() else raw

fun stripUncertaintyMarkersFromRows(rows: List<List<String>>): List<List<String>> {
    if (rows.isEmpty()) return rows
    var changed = false
    val cleaned = rows.mapIndexed { rowIdx, row ->
        if (rowIdx == 0) row
        else row.map { cell ->
            val next = stripUncertaintyMarker(cell)
            if (next != cell) changed = true
            next
        }
    }
    return if (changed) cleaned else rows
}

fun buildCsvPhotoGroupKey(meta: BlankSheetQrMeta?): String {
    if (meta == null) return CSV_UNGROUPED_KEY
    val cleanSub = meta.subjectKey?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
        ?: BlankSheetCatalog.ALL_SUBJECTS_KEY
    val termPart = when (meta.sheetKind) {
        ClassSheetKind.THREE_TERM_MARKS, ClassSheetKind.MONTHLY_ATTENDANCE -> 0
        else -> meta.term.coerceIn(1, 3)
    }
    val customSig = if (meta.sheetKind == ClassSheetKind.CUSTOM_FORM) {
        meta.customColumnTitles.joinToString("|").trim()
    } else ""
    return "${meta.sheetKind.name}:${meta.cls.coerceIn(1, 20)}:$termPart:$cleanSub:$customSig"
}

private fun buildShortGroupLabelBn(meta: BlankSheetQrMeta, settings: Settings): String {
    val clsShort = classShortBn(meta.cls.coerceIn(1, 20), settings)
    val cleanSub = meta.subjectKey?.trim()?.uppercase()?.takeIf {
        it.isNotBlank() && it != BlankSheetCatalog.ALL_SUBJECTS_KEY
    }
    val subShort = cleanSub?.let { sk ->
        subjectsFor(meta.cls.coerceIn(1, 20), "ইসলাম", settings)
            .find { it.key == sk }?.bn?.substringBefore(" (")
            ?: Repo.friendlySubjectBn(sk)
    }
    return when (meta.sheetKind) {
        ClassSheetKind.THREE_TERM_MARKS -> "$clsShort · ${subShort ?: "সব বিষয়"} (৩ প্রা.)"
        ClassSheetKind.ATTENDANCE_TRAITS -> "$clsShort · উপস্থিতি"
        ClassSheetKind.MONTHLY_ATTENDANCE -> "$clsShort · মাসিক হাজিরা"
        ClassSheetKind.CUSTOM_FORM -> "$clsShort · কাস্টম ফর্ম"
        ClassSheetKind.SINGLE_TERM_MARKS -> "$clsShort · ${subShort ?: "সব বিষয়"} · ${termOrdinalBn(meta.term.coerceIn(1, 3))}"
    }
}

fun groupAttachedSheetPhotos(
    photos: List<AttachedSheetPhoto>,
    settings: Settings
): List<CsvPhotoGroup> {
    if (photos.isEmpty()) return emptyList()
    val qrBuckets = linkedMapOf<String, MutableList<AttachedSheetPhoto>>()
    val ungrouped = mutableListOf<AttachedSheetPhoto>()

    photos.forEach { photo ->
        val meta = photo.resolvedMeta
        if (meta == null) {
            ungrouped.add(photo)
        } else {
            val key = buildCsvPhotoGroupKey(meta)
            qrBuckets.getOrPut(key) { mutableListOf() }.add(photo)
        }
    }

    // If every QR-matched photo belongs to a single sheet group, keep QR-less continuation
    // pages together in that same group so multi-page capture feels seamless.
    if (qrBuckets.size == 1 && ungrouped.isNotEmpty()) {
        val soleKey = qrBuckets.keys.first()
        val ordered = photos.map { it.id }
        val firstQr = qrBuckets.getValue(soleKey).first()
        val meta = firstQr.resolvedMeta!!
        return listOf(
            CsvPhotoGroup(
                key = soleKey,
                labelBn = CsvImportAssistant.buildScannedSheetSummaryBn(meta, settings),
                shortLabelBn = buildShortGroupLabelBn(meta, settings),
                meta = meta,
                primaryDetection = firstQr.detection,
                primarySourceLabelBn = firstQr.qrSourceLabel,
                photoIds = ordered,
                isUngrouped = false
            )
        )
    }

    val groups = mutableListOf<CsvPhotoGroup>()
    qrBuckets.forEach { (key, list) ->
        val first = list.first()
        val meta = first.resolvedMeta!!
        groups += CsvPhotoGroup(
            key = key,
            labelBn = CsvImportAssistant.buildScannedSheetSummaryBn(meta, settings),
            shortLabelBn = buildShortGroupLabelBn(meta, settings),
            meta = meta,
            primaryDetection = first.detection,
            primarySourceLabelBn = first.qrSourceLabel,
            photoIds = list.map { it.id },
            isUngrouped = false
        )
    }
    if (ungrouped.isNotEmpty()) {
        groups += CsvPhotoGroup(
            key = CSV_UNGROUPED_KEY,
            labelBn = if (groups.isEmpty()) "সংযুক্ত শীট" else "QR-বিহীন পাতা",
            shortLabelBn = if (groups.isEmpty()) "সব পাতা" else "QR-বিহীন",
            meta = null,
            primaryDetection = ungrouped.firstOrNull { (it.detection?.detectedCount ?: 0) > 0 }?.detection,
            primarySourceLabelBn = null,
            photoIds = ungrouped.map { it.id },
            isUngrouped = true
        )
    }
    return groups
}

fun shareBatchCount(totalPhotos: Int, batchSize: Int = CSV_MAX_SHARE_BATCH_PHOTOS): Int {
    if (totalPhotos <= 0) return 0
    return ((totalPhotos - 1) / batchSize.coerceAtLeast(1)) + 1
}

fun sliceShareBatch(
    photos: List<AttachedSheetPhoto>,
    batchIndex: Int,
    batchSize: Int = CSV_MAX_SHARE_BATCH_PHOTOS
): List<AttachedSheetPhoto> {
    if (photos.isEmpty()) return emptyList()
    val safeSize = batchSize.coerceAtLeast(1)
    val totalBatches = shareBatchCount(photos.size, safeSize)
    val safeIdx = batchIndex.coerceIn(0, totalBatches - 1)
    val start = safeIdx * safeSize
    val end = (start + safeSize).coerceAtMost(photos.size)
    return photos.subList(start, end)
}

fun csvImportScopeLabelBn(scope: ClassSheetImportScope): String = when (scope) {
    ClassSheetImportScope.AUTO -> "অটো"
    ClassSheetImportScope.BOTH -> "উভয়"
    ClassSheetImportScope.CONT_ONLY -> "ধারাবাহিক"
    ClassSheetImportScope.WR_ONLY -> "সামষ্টিক"
}

fun applyImportScopeToConfig(
    config: CsvPromptConfig,
    scope: ClassSheetImportScope,
    settings: Settings
): CsvPromptConfig {
    if (config.module != CsvImportModule.TERM_MARKS && config.module != CsvImportModule.SUBJECT_ALL_TERMS) {
        return config.copy(importScope = scope)
    }
    val safeCls = if (config.targetCls in 1..20) config.targetCls else 1
    val baseCols = defaultSelectedColumnKeys(
        module = config.module,
        targetCls = safeCls,
        targetTerm = config.targetTerm,
        customFields = settings.customFields,
        selectedSubjects = config.selectedSubjectKeys,
        allTermsSelection = config.allTermsSelection,
        multiTermSelection = config.multiTermSelection,
        conciseMarks = config.conciseMarks
    )
    val contComps = setOf("TB", "ACT", "LANG", "CT", "CONT")
    val filteredCols = when (scope) {
        ClassSheetImportScope.AUTO, ClassSheetImportScope.BOTH -> baseCols
        ClassSheetImportScope.CONT_ONLY -> baseCols.filterTo(linkedSetOf()) { key ->
            val parts = key.split("_")
            if (parts.size == 3 && parts[1].toIntOrNull() in 1..3) parts[2] in contComps else true
        }
        ClassSheetImportScope.WR_ONLY -> {
            val wrOnly = baseCols.filterTo(linkedSetOf()) { key ->
                val parts = key.split("_")
                if (parts.size == 3 && parts[1].toIntOrNull() in 1..3) parts[2] == "WR" else true
            }
            if (wrOnly.any { it.endsWith("_WR") }) wrOnly else baseCols
        }
    }
    return config.copy(
        importScope = scope,
        selectedColumnKeys = filteredCols
    )
}

fun appendScannerBridgeGuidanceToPrompt(
    basePrompt: String,
    module: CsvImportModule,
    scope: ClassSheetImportScope = ClassSheetImportScope.AUTO,
    groupMeta: BlankSheetQrMeta? = null
): String {
    val extraLines = buildList {
        if (module == CsvImportModule.TERM_MARKS ||
            module == CsvImportModule.SUBJECT_ALL_TERMS ||
            module == CsvImportModule.ATTENDANCE_TRAITS ||
            module == CsvImportModule.FULL_RECORD
        ) {
            add("অস্পষ্ট লেখা: কোনো হাতের লেখা অস্পষ্ট বা সন্দেহজনক হলে সংখ্যার শেষে [?] দিন (যেমন 18[?]) — আন্দাজ করবেন না।")
        }
        if (module == CsvImportModule.TERM_MARKS || module == CsvImportModule.SUBJECT_ALL_TERMS) {
            when (scope) {
                ClassSheetImportScope.CONT_ONLY ->
                    add("অংশ সীমা: শুধু ধারাবাহিক মূল্যায়নের নম্বর দিন (সামষ্টিক / লিখিত বাদ দিন)।")
                ClassSheetImportScope.WR_ONLY ->
                    add("অংশ সীমা: শুধু সামষ্টিক / লিখিত মূল্যায়নের নম্বর দিন (ধারাবাহিক বাদ দিন)।")
                else -> {}
            }
        }
        if (groupMeta?.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE && groupMeta.monthlyWorkingDays.isNotEmpty()) {
            val summary = groupMeta.monthlyWorkingDays.toSortedMap().entries
                .joinToString(", ") { (m, d) -> "${bn(m.toString())}ম=${bn(d)}" }
            add("মাসিক কার্যদিবস: $summary।")
        }
        if (groupMeta?.sheetKind == ClassSheetKind.CUSTOM_FORM && groupMeta.customColumnTitles.isNotEmpty()) {
            add("কাস্টম ফর্মের কলাম: ${groupMeta.customColumnTitles.joinToString(", ")}।")
        }
    }
    if (extraLines.isEmpty()) return basePrompt
    val insertion = extraLines.joinToString("\n")
    val anchor = "শুধু ```csv ব্লকে আউটপুট দিন"
    val idx = basePrompt.indexOf(anchor)
    return if (idx > 0) {
        basePrompt.substring(0, idx) + insertion + "\n" + basePrompt.substring(idx)
    } else {
        "$basePrompt\n$insertion"
    }
}

private fun escapeCsvCell(value: String): String {
    val clean = value.replace("\r\n", " ").replace("\n", " ").trim()
    return if (clean.contains(',') || clean.contains('"')) {
        "\"${clean.replace("\"", "\"\"")}\""
    } else clean
}

private fun normalizeHeaderToken(header: String): String =
    header.trim().lowercase().replace(Regex("\\s+"), " ")

private fun findIdentityColumnIndex(headers: List<String>, aliases: Set<String>): Int? {
    val normalized = headers.map { normalizeHeaderToken(it) }
    normalized.forEachIndexed { idx, h ->
        if (h in aliases) return idx
    }
    normalized.forEachIndexed { idx, h ->
        if (aliases.any { alias -> alias.length >= 2 && h.contains(alias) }) return idx
    }
    return null
}

private fun normalizeRollMatchKey(raw: String): String {
    val en = fromBn(stripUncertaintyMarker(raw)).trim()
    val digits = en.filter { it.isDigit() }
    return digits.trimStart('0').ifEmpty { if (digits.isNotEmpty()) "0" else en.lowercase() }
}

fun mergeCsvBatchTexts(
    existingRaw: String,
    incomingRaw: String,
    columns: List<Repo.CsvColMapping> = emptyList(),
    fallbackCls: Int = 1
): CsvBatchMergeResult {
    val existingRows = Repo.parseSmartCsvSheet(existingRaw).rows
    val incomingRows = Repo.parseSmartCsvSheet(incomingRaw).rows

    if (existingRows.size < 2) {
        val total = (incomingRows.size - 1).coerceAtLeast(0)
        return CsvBatchMergeResult(
            mergedCsv = incomingRaw.trim(),
            addedRowCount = total,
            updatedRowCount = 0,
            totalRowCount = total
        )
    }
    if (incomingRows.size < 2) {
        val total = (existingRows.size - 1).coerceAtLeast(0)
        return CsvBatchMergeResult(
            mergedCsv = existingRaw.trim(),
            addedRowCount = 0,
            updatedRowCount = 0,
            totalRowCount = total
        )
    }

    val mergedHeaders = existingRows.first().toMutableList()
    val headerIndexByNorm = linkedMapOf<String, Int>()
    mergedHeaders.forEachIndexed { idx, h ->
        val norm = normalizeHeaderToken(h)
        if (norm.isNotEmpty() && !headerIndexByNorm.containsKey(norm)) {
            headerIndexByNorm[norm] = idx
        }
    }

    val incomingHeaders = incomingRows.first()
    val incomingToMergedIdx = incomingHeaders.mapIndexed { idx, h ->
        val norm = normalizeHeaderToken(h)
        val matched = if (norm.isNotEmpty()) headerIndexByNorm[norm] else null
        if (matched != null) {
            matched
        } else if (incomingHeaders.size == existingRows.first().size && idx < mergedHeaders.size && norm.isEmpty()) {
            idx
        } else {
            val newIdx = mergedHeaders.size
            mergedHeaders.add(h.trim().ifEmpty { "col_${newIdx + 1}" })
            if (norm.isNotEmpty()) headerIndexByNorm[norm] = newIdx
            newIdx
        }
    }

    val rollAliases = setOf("roll", "রোল", "রোল নং", "রোল নম্বর", "roll no", "roll_no")
    val clsAliases = setOf("cls", "class", "শ্রেণি", "শ্রেণী", "শ্রেণি/ক্লাস")

    val existingRollIdx = columns.firstOrNull { it.targetType == "standard" && it.targetKey == "roll" }?.colIndex
        ?.takeIf { it in mergedHeaders.indices }
        ?: findIdentityColumnIndex(mergedHeaders, rollAliases)
    val existingClsIdx = columns.firstOrNull { it.targetType == "standard" && it.targetKey == "cls" }?.colIndex
        ?.takeIf { it in mergedHeaders.indices }
        ?: findIdentityColumnIndex(mergedHeaders, clsAliases)

    val mergedData = existingRows.drop(1)
        .filter { row -> row.any { it.isNotBlank() } }
        .map { row -> MutableList(mergedHeaders.size) { i -> row.getOrNull(i).orEmpty().trim() } }
        .toMutableList()

    val rowIndexByKey = linkedMapOf<String, Int>()
    fun buildRowKey(cells: List<String>): String? {
        val rIdx = existingRollIdx ?: return null
        val rollKey = normalizeRollMatchKey(cells.getOrNull(rIdx).orEmpty())
        if (rollKey.isBlank()) return null
        val clsKey = existingClsIdx?.let { normalizeRollMatchKey(cells.getOrNull(it).orEmpty()) }
            ?.takeIf { it.isNotBlank() }
            ?: fallbackCls.toString()
        return "$clsKey#$rollKey"
    }

    mergedData.forEachIndexed { idx, row ->
        buildRowKey(row)?.let { key -> rowIndexByKey.putIfAbsent(key, idx) }
    }

    var added = 0
    var updated = 0
    incomingRows.drop(1)
        .filter { row -> row.any { it.isNotBlank() } }
        .forEach { inRow ->
            val aligned = MutableList(mergedHeaders.size) { "" }
            inRow.forEachIndexed { inIdx, cell ->
                val targetIdx = incomingToMergedIdx.getOrNull(inIdx) ?: return@forEachIndexed
                if (targetIdx in aligned.indices) {
                    aligned[targetIdx] = cell.trim()
                }
            }
            val key = buildRowKey(aligned)
            val existingRowPos = if (key != null) rowIndexByKey[key] else null
            if (existingRowPos != null) {
                val target = mergedData[existingRowPos]
                var rowChanged = false
                for (c in aligned.indices) {
                    val incomingVal = aligned[c]
                    if (incomingVal.isNotBlank() && target[c] != incomingVal) {
                        target[c] = incomingVal
                        rowChanged = true
                    }
                }
                if (rowChanged) updated++
            } else {
                val newPos = mergedData.size
                mergedData.add(aligned)
                if (key != null) rowIndexByKey[key] = newPos
                added++
            }
        }

    val out = buildString {
        appendLine(mergedHeaders.joinToString(",") { escapeCsvCell(it) })
        mergedData.forEachIndexed { idx, row ->
            append(row.joinToString(",") { escapeCsvCell(it) })
            if (idx < mergedData.lastIndex) appendLine()
        }
    }
    return CsvBatchMergeResult(
        mergedCsv = out,
        addedRowCount = added,
        updatedRowCount = updated,
        totalRowCount = mergedData.size
    )
}

fun evaluateCsvRowWithSolver(
    row: CsvValidatedRow,
    rawUnstrippedCells: List<String>,
    columns: List<Repo.CsvColMapping>,
    fallbackCls: Int,
    scope: ClassSheetImportScope = ClassSheetImportScope.AUTO,
    sharedWorkingDaysByTerm: Map<Int, String> = emptyMap(),
    duplicateRollsByCls: Map<Int, Set<Int>> = emptyMap()
): CsvRowConstraintCheck {
    val activeCols = columns.filter { it.targetType != "skip" }
    if (activeCols.isEmpty()) return CsvRowConstraintCheck()

    val suspectCols = linkedSetOf<Int>()
    val mismatchCols = linkedSetOf<Int>()
    val deducedHints = linkedSetOf<String>()
    val warnings = linkedSetOf<String>()
    val suggestions = mutableListOf<CsvCellFixSuggestion>()
    val seenFixes = mutableSetOf<Pair<Int, String>>()

    fun addSuggestion(labelBn: String, colIndex: Int, newValue: String, isConfidenceConfirm: Boolean = false) {
        if (colIndex < 0) return
        val key = colIndex to newValue.trim()
        if (seenFixes.add(key)) {
            suggestions += CsvCellFixSuggestion(
                labelBn = labelBn,
                colIndex = colIndex,
                newValue = newValue.trim(),
                isConfidenceConfirm = isConfidenceConfirm
            )
        }
    }

    // Detect explicit [?] uncertainty annotations emitted by external AI
    activeCols.forEach { col ->
        val raw = rawUnstrippedCells.getOrNull(col.colIndex).orEmpty()
        if (hasUncertaintyMarker(raw)) {
            suspectCols += col.colIndex
            val label = Repo.friendlyCsvPreviewLabelBn(col.targetType, col.targetKey).ifBlank { col.header.take(14) }
            val cleanVal = stripUncertaintyMarker(raw)
            warnings += "অস্পষ্ট লেখা ($label): যাচাই করুন"
            if (cleanVal.isNotBlank()) {
                addSuggestion(
                    labelBn = "$label = ${bn(cleanVal)} নিশ্চিত",
                    colIndex = col.colIndex,
                    newValue = cleanVal,
                    isConfidenceConfirm = true
                )
            }
        }
    }

    // Trait code normalization pills (ATTENDANCE_TRAITS)
    activeCols.forEach { col ->
        if (col.targetType == "text" &&
            (col.targetKey.startsWith("ACT_") || col.targetKey.startsWith("DISC_") || col.targetKey.startsWith("COND_"))
        ) {
            val raw = stripUncertaintyMarker(rawUnstrippedCells.getOrNull(col.colIndex).orEmpty()).trim()
            if (raw.isNotEmpty()) {
                val normalized = ScanConstraintSolver.normalizeTraitCode(raw)
                if (normalized in setOf("ক", "খ", "গ") && normalized != raw) {
                    val label = Repo.friendlyCsvPreviewLabelBn(col.targetType, col.targetKey)
                    addSuggestion("$label → $normalized", col.colIndex, normalized)
                }
            }
        }
    }

    val cls = (row.resolvedCls ?: fallbackCls).coerceIn(1, 20)
    val dupRolls = duplicateRollsByCls[cls].orEmpty()
    val rollText = row.resolvedRoll?.toString().orEmpty()
    val nameText = row.resolvedName

    // Group mapped mark columns by subjectKey -> term -> compKey -> CsvColMapping
    val bySubject = linkedMapOf<String, MutableMap<Int, MutableMap<String, Repo.CsvColMapping>>>()
    activeCols.forEach { col ->
        if (col.targetType == "mark") {
            val parts = col.targetKey.split("_")
            val term = parts.getOrNull(1)?.toIntOrNull()
            if (parts.size == 3 && term in 1..3) {
                bySubject
                    .getOrPut(parts[0]) { linkedMapOf() }
                    .getOrPut(term!!) { linkedMapOf() }[parts[2]] = col
            }
        }
    }

    val multiSubject = bySubject.size > 1
    bySubject.forEach { (subKey, termMap) ->
        val subPrefix = if (multiSubject) "${Repo.friendlySubjectBn(subKey)}: " else ""
        val isThreeTermLayout = termMap.size >= 2 &&
            termMap.values.all { comps -> comps.keys.all { it in setOf("CONT", "WR", "TOTAL") } }

        if (isThreeTermLayout) {
            val marksText = linkedMapOf<String, String>()
            val aiIssues = linkedMapOf<String, String>()
            val colByField = linkedMapOf<String, Repo.CsvColMapping>()

            termMap.forEach { (term, comps) ->
                comps.forEach { (compKey, col) ->
                    val fieldKey = "T${term}_$compKey"
                    colByField[fieldKey] = col
                    val raw = rawUnstrippedCells.getOrNull(col.colIndex).orEmpty()
                    val clean = stripUncertaintyMarker(raw).trim()
                    if (clean.isNotEmpty()) marksText[fieldKey] = clean
                    if (hasUncertaintyMarker(raw)) aiIssues[fieldKey] = "অস্পষ্ট লেখা"
                }
            }

            if (marksText.isNotEmpty() || aiIssues.isNotEmpty()) {
                val scanned = ScannedStudentRow(
                    rollText = rollText,
                    name = nameText,
                    marksText = marksText,
                    aiIssues = aiIssues
                )
                val reconciled = ScanConstraintSolver.reconcileInterdependencies(
                    row = scanned,
                    cls = cls,
                    subKey = subKey,
                    scope = scope,
                    sheetKind = ClassSheetKind.THREE_TERM_MARKS
                )
                reconciled.deducedFields.forEach { (fieldKey, reason) ->
                    val col = colByField[fieldKey] ?: return@forEach
                    val deducedVal = reconciled.marksText[fieldKey].orEmpty()
                    val currentClean = stripUncertaintyMarker(rawUnstrippedCells.getOrNull(col.colIndex).orEmpty()).trim()
                    if (deducedVal.isNotBlank() && (currentClean.isBlank() || col.colIndex in suspectCols)) {
                        val fLabel = Repo.friendlyCsvPreviewLabelBn("mark", col.targetKey)
                        deducedHints += "$subPrefix$fLabel ≈ ${bn(deducedVal)} ($reason)"
                        addSuggestion("$fLabel → ${bn(deducedVal)}", col.colIndex, deducedVal)
                    }
                }
                val report = validateScannedStudentRow(
                    row = scanned,
                    cls = cls,
                    subKey = subKey,
                    duplicateRolls = dupRolls,
                    hasExistingDbName = row.isDuplicateInExisting,
                    scope = scope,
                    sheetKind = ClassSheetKind.THREE_TERM_MARKS,
                    sharedWorkingDaysByTerm = sharedWorkingDaysByTerm
                )
                report.arithmeticWarning?.takeIf { it.isNotBlank() }?.let { warnings += "$subPrefix$it" }
                report.mismatchFields.forEach { fk -> colByField[fk]?.colIndex?.let { mismatchCols += it } }
                report.quickFixes.forEach { fix ->
                    val targetCol = colByField[fix.targetField.uppercase()] ?: return@forEach
                    addSuggestion("$subPrefix${fix.labelBn}", targetCol.colIndex, fix.newValue)
                }
            }
        } else {
            val multiTerm = termMap.size > 1
            termMap.forEach { (term, comps) ->
                if (comps.size < 2 && comps.values.none { it.colIndex in suspectCols }) return@forEach
                val termPrefix = if (multiTerm) "${termOrdinalBn(term)} " else ""
                val labelPrefix = "$subPrefix$termPrefix"
                val hasGranular = comps.keys.any { it in setOf("TB", "ACT", "LANG", "CT") }
                val hasCont = comps.containsKey("CONT")
                val hasWr = comps.containsKey("WR")
                val hasTotal = comps.containsKey("TOTAL")

                val marksText = linkedMapOf<String, String>()
                val aiIssues = linkedMapOf<String, String>()
                val colByField = linkedMapOf<String, Repo.CsvColMapping>()
                var sheetContTotal: String? = null
                var sheetGrandTotal: String? = null

                comps.forEach { (compKey, col) ->
                    val raw = rawUnstrippedCells.getOrNull(col.colIndex).orEmpty()
                    val clean = stripUncertaintyMarker(raw).trim()
                    val isSuspect = hasUncertaintyMarker(raw)
                    when {
                        compKey == "CONT" && hasGranular -> {
                            colByField["CONT"] = col
                            if (clean.isNotEmpty()) sheetContTotal = clean
                            if (isSuspect) aiIssues["CONT"] = "অস্পষ্ট লেখা"
                        }
                        compKey == "TOTAL" && (hasGranular || hasCont || hasWr) -> {
                            colByField["GRAND"] = col
                            colByField["TOTAL"] = col
                            if (clean.isNotEmpty()) sheetGrandTotal = clean
                            if (isSuspect) aiIssues["GRAND"] = "অস্পষ্ট লেখা"
                        }
                        else -> {
                            colByField[compKey] = col
                            if (clean.isNotEmpty()) marksText[compKey] = clean
                            if (isSuspect) aiIssues[compKey] = "অস্পষ্ট লেখা"
                        }
                    }
                }

                if (marksText.isEmpty() && sheetContTotal == null && sheetGrandTotal == null) return@forEach

                val scanned = ScannedStudentRow(
                    rollText = rollText,
                    name = nameText,
                    marksText = marksText,
                    sheetContinuousTotal = sheetContTotal,
                    sheetGrandTotal = sheetGrandTotal,
                    aiIssues = aiIssues
                )
                val reconciled = ScanConstraintSolver.reconcileInterdependencies(
                    row = scanned,
                    cls = cls,
                    subKey = subKey,
                    scope = scope,
                    sheetKind = ClassSheetKind.SINGLE_TERM_MARKS
                )
                reconciled.deducedFields.forEach { (fieldKey, reason) ->
                    val col = colByField[fieldKey.uppercase()] ?: return@forEach
                    val deducedVal = when (fieldKey.uppercase()) {
                        "CONT" -> reconciled.sheetContinuousTotal ?: reconciled.marksText["CONT"]
                        "GRAND", "TOTAL" -> reconciled.sheetGrandTotal ?: reconciled.marksText["TOTAL"]
                        else -> reconciled.marksText[fieldKey.uppercase()]
                    }.orEmpty()
                    val currentClean = stripUncertaintyMarker(rawUnstrippedCells.getOrNull(col.colIndex).orEmpty()).trim()
                    if (deducedVal.isNotBlank() && (currentClean.isBlank() || col.colIndex in suspectCols)) {
                        val fLabel = Repo.friendlyCsvPreviewLabelBn("mark", col.targetKey)
                        deducedHints += "$labelPrefix$fLabel ≈ ${bn(deducedVal)} ($reason)"
                        addSuggestion("$labelPrefix$fLabel → ${bn(deducedVal)}", col.colIndex, deducedVal)
                    }
                }

                val report = validateScannedStudentRow(
                    row = scanned,
                    cls = cls,
                    subKey = subKey,
                    duplicateRolls = dupRolls,
                    hasExistingDbName = row.isDuplicateInExisting,
                    scope = scope,
                    sheetKind = ClassSheetKind.SINGLE_TERM_MARKS,
                    sharedWorkingDaysByTerm = sharedWorkingDaysByTerm
                )
                report.arithmeticWarning?.takeIf { it.isNotBlank() }?.let { warnings += "$labelPrefix$it" }
                report.mismatchFields.forEach { fk ->
                    colByField[fk.uppercase()]?.colIndex?.let { mismatchCols += it }
                }
                report.quickFixes.forEach { fix ->
                    val key = fix.targetField.uppercase()
                    val targetCol = (colByField[key]
                        ?: if (key == "GRAND" && hasTotal) comps["TOTAL"] else null)
                        ?: return@forEach
                    addSuggestion("$labelPrefix${fix.labelBn}", targetCol.colIndex, fix.newValue)
                }
            }
        }
    }

    return CsvRowConstraintCheck(
        suspectColIndices = suspectCols,
        mismatchColIndices = mismatchCols,
        deducedHints = deducedHints.toList(),
        warnings = warnings.toList(),
        fixSuggestions = suggestions
    )
}

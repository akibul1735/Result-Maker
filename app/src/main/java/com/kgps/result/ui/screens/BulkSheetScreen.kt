package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BulkSheetUiState
import com.kgps.result.MarkDecimalPrecision
import com.kgps.result.RELIGIONS
import com.kgps.result.Repo
import com.kgps.result.ResultEvaluationRules
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.Sub
import com.kgps.result.TeacherRemarkEngine
import com.kgps.result.X_KEY_FATHER
import com.kgps.result.X_KEY_SPECIAL_NEEDS
import com.kgps.result.absKey
import com.kgps.result.activeClassIds
import com.kgps.result.avg
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.cont
import com.kgps.result.fmt
import com.kgps.result.fmtEn
import com.kgps.result.fmtExactEn
import com.kgps.result.fromBn
import com.kgps.result.gradeLabelBn
import com.kgps.result.gradeOf
import com.kgps.result.hasSub
import com.kgps.result.isAbsentToken
import com.kgps.result.isAbsentXKey
import com.kgps.result.isCompAbsent
import com.kgps.result.isStudentProfileXKey
import com.kgps.result.isSubFullyAbsent
import com.kgps.result.isSystemAuditXKey
import com.kgps.result.mk
import com.kgps.result.ordinalBn
import com.kgps.result.parseMarkNumberOrNull
import com.kgps.result.roundMark
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
import com.kgps.result.total
import com.kgps.result.ui.components.StudentRemarkContextSummary
import com.kgps.result.ui.components.TeacherRemarkPickerDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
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
import com.kgps.result.util.CommentGenerator

private data class SheetColDef(
    val key: String,
    val label: String,
    val subLabel: String = "",
    val max: Int = 100,
    val width: Dp = 74.dp,
    val isMark: Boolean = false,
    val markSubKey: String? = null,
    val markCompKey: String? = null,
    val markTerm: Int? = null,
    val xKey: String? = null,
    val infoFieldKey: String? = null,
    val isNumeric: Boolean = true,
    val isTraitCycle: Boolean = false,
    val isComputedSubTotal: Boolean = false,
    val isComputedSubAvg: Boolean = false
)

internal fun hasStudentSubjectContinuousData(student: Student, sub: Sub, term: Int): Boolean {
    if (student.isCompAbsent(sub.key, term, "CONT")) return true
    if (student.m.containsKey(mk(sub.key, term, "CONT"))) return true
    if (sub.comps.any { student.m.containsKey(mk(sub.key, term, it.key)) }) return true
    if ((sub.key == "ART" || sub.written == 0) && student.m.containsKey(mk(sub.key, term, "TOTAL"))) return true
    return false
}

internal fun resolveContinuousRawTotalOrNull(student: Student, sub: Sub, term: Int): Double? {
    if (student.isCompAbsent(sub.key, term, "CONT")) return null
    val hasBreakdown = sub.comps.any { student.m.containsKey(mk(sub.key, term, it.key)) }
    if (hasBreakdown) {
        return sub.comps.sumOf { student.m[mk(sub.key, term, it.key)] ?: 0.0 }
    }
    student.m[mk(sub.key, term, "CONT")]?.let { return it }
    if (sub.key == "ART" || sub.written == 0) {
        student.m[mk(sub.key, term, "TOTAL")]?.let { return it }
    }
    return null
}

internal fun resolveSheetMarkCellDisplay(
    student: Student,
    subKey: String,
    compKey: String,
    term: Int,
    settings: Settings,
    isEditMode: Boolean,
    useBnDigits: Boolean,
    precision: MarkDecimalPrecision
): String {
    val cellAbsComp = if (compKey == "WR") "WR" else "CONT"
    if (student.isCompAbsent(subKey, term, cellAbsComp)) return "A"

    fun fmtVal(v: Double): String = if (isEditMode) {
        if (useBnDigits) bn(fmtExactEn(v)) else fmtExactEn(v)
    } else {
        if (useBnDigits) fmt(v, precision) else fmtEn(v, precision)
    }

    val explicit = student.m[mk(subKey, term, compKey)]
    if (explicit != null) return fmtVal(explicit)

    if (compKey == "CONT") {
        val subDef = subjectsFor(student.cls, student.religion, settings).find { it.key == subKey }
        if (subDef != null) {
            val derivedCont = resolveContinuousRawTotalOrNull(student, subDef, term)
            if (derivedCont != null) return fmtVal(derivedCont)
        }
    }
    return ""
}

internal fun resolveSheetInfoCellValue(
    student: Student,
    infoFieldKey: String,
    settings: Settings
): String = when (infoFieldKey) {
    "guardian" -> StudentProfileHelper.resolveFatherName(student, settings)
    "mother" -> StudentProfileHelper.resolveMotherName(student, settings)
    "dob" -> StudentProfileHelper.resolveDob(student, settings)
    "mobile" -> student.mobile
    "email" -> StudentProfileHelper.resolveEmail(student, settings)
    "village" -> student.village
    "union" -> student.union.ifBlank { student.x["UNION"].orEmpty() }
    "post" -> student.post
    "upazila" -> student.upazila.ifBlank { com.kgps.result.DEFAULT_UPAZILA }
    "district" -> student.district.ifBlank { com.kgps.result.DEFAULT_DISTRICT }
    "religion" -> student.religion
    else -> ""
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkSheetScreen(
    students: List<Student>,
    settings: Settings,
    cls: Int,
    permissions: TeacherPermissions,
    sheetState: BulkSheetUiState = BulkSheetUiState(),
    onChangeMode: (String) -> Unit = {},
    onChangeTerm: (Int) -> Unit = {},
    onChangeSubKey: (String) -> Unit = {},
    onChangeNavDir: (String) -> Unit = {},
    onChangeUseBnDigits: (Boolean) -> Unit = {},
    onSelectClass: (Int) -> Unit,
    onUpsertStudent: (Student) -> Unit,
    onPatchStudentField: (studentId: String, fieldPath: String, value: Any?) -> Unit,
    onOpenStudent: (Student) -> Unit,
    onClassPdf: () -> Unit,
    onEmailClassPdf: () -> Unit = {},
    onBatchEdit: (Int) -> Unit = {},
    onBatchPatchTraits: (studentIds: Set<String>, xKeys: Set<String>, value: String?) -> Unit = { _, _, _ -> },
    onBatchPatchAttendance: (studentIds: Set<String>, term: Int, workingDays: Int?, presentDays: Int?) -> Unit = { _, _, _, _ -> },
    onBatchPatchRemarks: (term: Int, remarksByStudentId: Map<String, String?>) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit,
    onAiScan: (() -> Unit)? = null,
    onOpenTabulationPdf: (() -> Unit)? = null
) {
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val allowedClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds)
    }
    val activeCls = if (cls in allowedClasses) cls else (allowedClasses.firstOrNull() ?: cls)

    val availablePresets = remember(permissions) {
        ALL_SHEET_PRESETS.filter { preset ->
            when {
                preset.isMarkMode ->
                    permissions.allSubjects || permissions.effectiveSubjects().isNotEmpty() || permissions.canViewOtherSubjects
                preset.id in listOf("attendance", "three_term_attendance", "traits", "remarks") -> permissions.canEditAttendance
                preset.id == "class_attendance_summary" ->
                    permissions.canEditAttendance || permissions.allSubjects || permissions.canViewOtherSubjects
                preset.id == "info" -> permissions.canManageStudents
                else -> true
            }
        }
    }
    val availableModes = remember(availablePresets) {
        availablePresets.map { it.id to it.labelBn }
    }

    val term = sheetState.term.coerceIn(1, 3)
    val mode = remember(sheetState.mode, availablePresets) {
        if (availablePresets.any { it.id == sheetState.mode }) sheetState.mode
        else availablePresets.firstOrNull()?.id ?: "subject"
    }
    val navDir = if (sheetState.navDir == "right") "right" else "down"
    val useBnDigits = sheetState.useBnDigits
    var isEditMode by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(SheetRowFilter.ALL) }
    var valueFilter by remember { mutableStateOf(SheetValueFilterState()) }
    var valueFilterDialogOpen by remember { mutableStateOf(false) }
    var lastValueFilterGroup by remember { mutableStateOf(valueFilterGroupKey(mode)) }
    var absentTapMode by remember { mutableStateOf(false) }
    var traitBatchSelectMode by remember { mutableStateOf(false) }
    var selectedTraitStudentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedTraitCols by remember(term) {
        mutableStateOf(setOf("ACT_$term", "DISC_$term", "COND_$term"))
    }
    var selectedTraitValue by remember { mutableStateOf<String?>("ক") }
    var activeTraitMenuCellKey by remember { mutableStateOf<String?>(null) }

    var attBatchFillMode by remember { mutableStateOf(false) }
    var batchAttTerm by remember { mutableStateOf(term) }
    var selectedAttStudentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var batchWorkingDaysInput by remember { mutableStateOf("") }
    var batchPresentDaysInput by remember { mutableStateOf("") }
    var remarkPickerStudent by remember { mutableStateOf<Student?>(null) }

    LaunchedEffect(term) {
        batchAttTerm = term
    }

    LaunchedEffect(activeCls, mode) {
        absentTapMode = false
        traitBatchSelectMode = false
        selectedTraitStudentIds = emptySet()
        activeTraitMenuCellKey = null
        attBatchFillMode = false
        selectedAttStudentIds = emptySet()
        batchWorkingDaysInput = ""
        batchPresentDaysInput = ""
    }
    LaunchedEffect(useBnDigits) {
        if (batchWorkingDaysInput.isNotEmpty()) {
            batchWorkingDaysInput = if (useBnDigits) bn(fromBn(batchWorkingDaysInput)) else fromBn(batchWorkingDaysInput)
        }
        if (batchPresentDaysInput.isNotEmpty()) {
            batchPresentDaysInput = if (useBnDigits) bn(fromBn(batchPresentDaysInput)) else fromBn(batchPresentDaysInput)
        }
    }
    LaunchedEffect(isEditMode) {
        if (!isEditMode) {
            activeTraitMenuCellKey = null
            absentTapMode = false
        }
    }

    val precision = settings.resultRules.markDecimalPrecision
    fun fmtSheetNum(v: Double): String = if (useBnDigits) fmt(v, precision) else fmtEn(v, precision)
    fun fmtSheetExactNum(v: Double): String = if (useBnDigits) bn(fmtExactEn(v)) else fmtExactEn(v)
    fun fmtSheetDigits(raw: String): String = if (useBnDigits) bn(fromBn(raw)) else fromBn(raw)

    LaunchedEffect(availableModes, sheetState.mode) {
        if (availableModes.isNotEmpty() && availableModes.none { it.first == sheetState.mode }) {
            onChangeMode(availableModes.first().first)
        }
    }
    LaunchedEffect(mode) {
        if (isReadOnlySheetMode(mode) && isEditMode) {
            isEditMode = false
        }
        val nextGroup = valueFilterGroupKey(mode)
        val groupChanged = nextGroup != lastValueFilterGroup
        lastValueFilterGroup = nextGroup
        valueFilter = sanitizeValueFilterForMode(valueFilter, mode, groupChanged)
        if (groupChanged || availableValueMetricsForMode(mode).isEmpty()) {
            valueFilterDialogOpen = false
        }
    }

    var classMenuOpen by remember { mutableStateOf(false) }
    var termMenuOpen by remember { mutableStateOf(false) }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var subjectMenuOpen by remember { mutableStateOf(false) }

    val allSubsForClass = remember(activeCls, settings.customClasses) { subjectsFor(activeCls, RELIGIONS.first(), settings) }
    val visibleSubs = remember(allSubsForClass, permissions) {
        allSubsForClass.filter { permissions.canViewSubject(it.key) }
    }
    val subKey = remember(sheetState.subKey, visibleSubs, permissions, allSubsForClass) {
        visibleSubs.find { it.key == sheetState.subKey }?.key
            ?: visibleSubs.firstOrNull { permissions.canEditSubject(it.key) }?.key
            ?: visibleSubs.firstOrNull()?.key
            ?: allSubsForClass.first().key
    }
    val activeSub = visibleSubs.find { it.key == subKey } ?: visibleSubs.firstOrNull()

    fun isColumnEditable(col: SheetColDef): Boolean {
        if (isReadOnlySheetMode(mode) || col.isComputedSubTotal || col.isComputedSubAvg) return false
        return when {
            col.isMark && col.markSubKey != null -> permissions.canEditSubject(col.markSubKey)
            col.xKey != null && (mode == "attendance" || mode == "three_term_attendance" || mode == "traits") -> permissions.canEditAttendance
            col.xKey != null || col.infoFieldKey != null -> permissions.canManageStudents
            else -> false
        }
    }

    val classStudents = remember(students, activeCls) {
        students.filter { it.cls == activeCls }.sortedBy { it.roll }
    }
    val visibleSubKeys = remember(visibleSubs) { visibleSubs.map { it.key }.toSet() }
    val classActiveTerms = remember(classStudents, settings.resultRules, settings) {
        ResultRulesEngine.activeTermsForClass(
            classStudents = classStudents,
            rules = settings.resultRules,
            settings = settings
        )
    }
    val availableFilters = remember(mode, activeSub) {
        availableFiltersForSheetMode(mode, activeSub)
    }
    LaunchedEffect(availableFilters) {
        if (activeFilter !in availableFilters) {
            activeFilter = SheetRowFilter.ALL
        }
    }
    val filterCounts = remember(classStudents, availableFilters, mode, term, subKey, visibleSubKeys, classActiveTerms, settings) {
        availableFilters.associateWith { f ->
            if (f == SheetRowFilter.ALL) classStudents.size
            else classStudents.count { st ->
                matchesSheetRowFilter(st, f, mode, term, subKey, visibleSubKeys, classActiveTerms, settings)
            }
        }
    }
    val rankedByStudentId = remember(mode, classStudents, settings.resultRules, settings) {
        if (mode == "final_view") {
            ResultRulesEngine.rankMapForClass(
                classStudents = classStudents,
                rules = settings.resultRules,
                settings = settings
            )
        } else {
            emptyMap()
        }
    }
    val availableValueMetrics = remember(mode) { availableValueMetricsForMode(mode) }
    val statusFilteredStudents = remember(classStudents, activeFilter, mode, term, subKey, visibleSubKeys, classActiveTerms, settings) {
        if (activeFilter == SheetRowFilter.ALL) classStudents
        else classStudents.filter { st ->
            matchesSheetRowFilter(st, activeFilter, mode, term, subKey, visibleSubKeys, classActiveTerms, settings)
        }
    }
    val displayedStudents = remember(
        statusFilteredStudents,
        valueFilter,
        mode,
        term,
        subKey,
        visibleSubKeys,
        classActiveTerms,
        settings,
        rankedByStudentId,
        activeSub
    ) {
        applyValueFilterAndSort(
            items = statusFilteredStudents,
            filter = valueFilter,
            tieBreakKey = { it.roll }
        ) { st ->
            extractStudentMetricValue(
                student = st,
                mode = mode,
                term = term,
                subKey = subKey,
                visibleSubKeys = visibleSubKeys,
                classActiveTerms = classActiveTerms,
                settings = settings,
                metric = valueFilter.metric,
                precomputedEval = rankedByStudentId[st.id]?.eval,
                activeSubFallback = activeSub
            )
        }
    }
    val allClassAttendanceSummaries = remember(mode, students, allowedClasses, settings) {
        if (!isAttendanceSheetMode(mode)) emptyList()
        else {
            val byClass = students.groupBy { it.cls }
            allowedClasses.map { c ->
                BulkSheetAttendanceCalc.computeClassAttendance(c, byClass[c].orEmpty(), settings)
            }
        }
    }
    val activeClassAttendanceSummary = remember(allClassAttendanceSummaries, activeCls, classStudents, settings) {
        allClassAttendanceSummaries.firstOrNull { it.cls == activeCls }
            ?: BulkSheetAttendanceCalc.computeClassAttendance(activeCls, classStudents, settings)
    }
    val schoolAttendanceSummary = remember(allClassAttendanceSummaries) {
        BulkSheetAttendanceCalc.computeSchoolAttendanceTotal(allClassAttendanceSummaries)
    }
    val displayedClassAttendanceSummaries = remember(mode, allClassAttendanceSummaries, valueFilter) {
        if (mode != "class_attendance_summary") emptyList()
        else applyValueFilterAndSort(
            items = allClassAttendanceSummaries,
            filter = valueFilter,
            tieBreakKey = { it.cls }
        ) { extractClassAttendanceMetricValue(it, valueFilter.metric) }
    }

    val registeredCustomKeySet = remember(settings.customFields) { settings.customFields.map { it.key }.toSet() }
    val orphanInfoKeys = remember(classStudents, registeredCustomKeySet) {
        val textKeySet = Repo.TEXT_KEYS.toSet()
        classStudents
            .flatMap { it.x.entries }
            .asSequence()
            .filter { (k, v) ->
                v.isNotBlank() &&
                    k !in registeredCustomKeySet &&
                    k !in textKeySet &&
                    k != X_KEY_SPECIAL_NEEDS &&
                    k != "UNION" &&
                    !isStudentProfileXKey(k) &&
                    !isSystemAuditXKey(k) &&
                    !isAbsentXKey(k)
            }
            .map { it.key }
            .distinct()
            .sorted()
            .toList()
    }

    val cols: List<SheetColDef> = remember(mode, activeSub, term, visibleSubs, settings.customFields, orphanInfoKeys, useBnDigits) {
        when (mode) {
            "subject", "sub_cont_detail" -> if (activeSub == null) emptyList() else buildList {
                activeSub.comps.forEach { c ->
                    val short = when (c.key) {
                        "TB" -> "পাঠ্যবই"
                        "ACT" -> "সক্রিয়তা"
                        "LANG" -> "ভাষা"
                        "CT" -> "ক্লাস টেস্ট"
                        else -> "মোট"
                    }
                    add(
                        SheetColDef(
                            key = "${activeSub.key}_${c.key}",
                            label = short,
                            subLabel = "সর্বোচ্চ ${fmtSheetDigits(c.max.toString())}",
                            max = c.max,
                            width = 76.dp,
                            isMark = true,
                            markSubKey = activeSub.key,
                            markCompKey = c.key
                        )
                    )
                }
                if (mode == "subject" && activeSub.written > 0) {
                    add(
                        SheetColDef(
                            key = "${activeSub.key}_WR",
                            label = "সামষ্টিক",
                            subLabel = "সর্বোচ্চ ${fmtSheetDigits(activeSub.written.toString())}",
                            max = activeSub.written,
                            width = 76.dp,
                            isMark = true,
                            markSubKey = activeSub.key,
                            markCompKey = "WR"
                        )
                    )
                }
            }
            "sub_cont_only" -> if (activeSub == null) emptyList() else listOf(
                SheetColDef(
                    key = "${activeSub.key}_CONT_ONLY",
                    label = "ধারাবাহিক",
                    subLabel = "সর্বোচ্চ ${fmtSheetDigits(activeSub.comps.sumOf { it.max }.toString())}",
                    max = activeSub.comps.sumOf { it.max },
                    width = 104.dp,
                    isMark = true,
                    markSubKey = activeSub.key,
                    markCompKey = "CONT"
                )
            )
            "sub_wr_only" -> if (activeSub == null) emptyList() else listOf(
                if (activeSub.written > 0) {
                    SheetColDef(
                        key = "${activeSub.key}_WR_ONLY",
                        label = "সামষ্টিক",
                        subLabel = "সর্বোচ্চ ${fmtSheetDigits(activeSub.written.toString())}",
                        max = activeSub.written,
                        width = 104.dp,
                        isMark = true,
                        markSubKey = activeSub.key,
                        markCompKey = "WR"
                    )
                } else {
                    SheetColDef(
                        key = "${activeSub.key}_WR_FALLBACK_CONT",
                        label = "ধারাবাহিক",
                        subLabel = "লিখিত নেই (${fmtSheetDigits(activeSub.max.toString())})",
                        max = activeSub.max,
                        width = 112.dp,
                        isMark = true,
                        markSubKey = activeSub.key,
                        markCompKey = "CONT"
                    )
                }
            )
            "term_summary", "sub_both" -> if (activeSub == null) emptyList() else buildList {
                val contMax = activeSub.comps.sumOf { it.max }
                add(
                    SheetColDef(
                        key = "${activeSub.key}_CONT",
                        label = "ধারাবাহিক",
                        subLabel = "সর্বোচ্চ ${fmtSheetDigits(contMax.toString())}",
                        max = contMax,
                        width = 86.dp,
                        isMark = true,
                        markSubKey = activeSub.key,
                        markCompKey = "CONT"
                    )
                )
                if (activeSub.written > 0) {
                    add(
                        SheetColDef(
                            key = "${activeSub.key}_WR",
                            label = "সামষ্টিক",
                            subLabel = "সর্বোচ্চ ${fmtSheetDigits(activeSub.written.toString())}",
                            max = activeSub.written,
                            width = 86.dp,
                            isMark = true,
                            markSubKey = activeSub.key,
                            markCompKey = "WR"
                        )
                    )
                }
            }
            "three_term" -> if (activeSub == null) emptyList() else buildList {
                val contMax = activeSub.comps.sumOf { it.max }
                (1..3).forEach { t ->
                    add(
                        SheetColDef(
                            key = "T${t}_${activeSub.key}_CONT",
                            label = "ধারাবাহিক",
                            subLabel = "সর্বোচ্চ ${fmtSheetDigits(contMax.toString())}",
                            max = contMax,
                            width = 76.dp,
                            isMark = true,
                            markSubKey = activeSub.key,
                            markCompKey = "CONT",
                            markTerm = t
                        )
                    )
                    if (activeSub.written > 0) {
                        add(
                            SheetColDef(
                                key = "T${t}_${activeSub.key}_WR",
                                label = "সামষ্টিক",
                                subLabel = "সর্বোচ্চ ${fmtSheetDigits(activeSub.written.toString())}",
                                max = activeSub.written,
                                width = 76.dp,
                                isMark = true,
                                markSubKey = activeSub.key,
                                markCompKey = "WR",
                                markTerm = t
                            )
                        )
                    }
                }
            }
            "three_term_total" -> if (activeSub == null) emptyList() else buildList {
                (1..3).forEach { t ->
                    add(
                        SheetColDef(
                            key = "T${t}_${activeSub.key}_TOT",
                            label = termNameBn(t),
                            subLabel = "মোট (${fmtSheetDigits(activeSub.max.toString())})",
                            max = activeSub.max,
                            width = 80.dp,
                            isMark = false,
                            markSubKey = activeSub.key,
                            markTerm = t,
                            isComputedSubTotal = true
                        )
                    )
                }
                add(
                    SheetColDef(
                        key = "TAVG_${activeSub.key}",
                        label = "গড়",
                        subLabel = fmtSheetDigits(activeSub.max.toString()),
                        max = activeSub.max,
                        width = 74.dp,
                        isMark = false,
                        markSubKey = activeSub.key,
                        isComputedSubAvg = true
                    )
                )
            }
            "final_view" -> emptyList()
            "all_cont" -> visibleSubs.map { sub ->
                val contMax = sub.comps.sumOf { it.max }
                SheetColDef(
                    key = "all_cont_${sub.key}",
                    label = shortSubjectLabelBn(sub),
                    subLabel = "ধা. (${fmtSheetDigits(contMax.toString())})",
                    max = contMax,
                    width = 82.dp,
                    isMark = true,
                    markSubKey = sub.key,
                    markCompKey = "CONT"
                )
            }
            "all" -> visibleSubs.map { sub ->
                val hasWritten = sub.written > 0
                SheetColDef(
                    key = "all_${sub.key}",
                    label = shortSubjectLabelBn(sub),
                    subLabel = "${if (hasWritten) "সা." else "ধা."} (${fmtSheetDigits((if (hasWritten) sub.written else sub.max).toString())})",
                    max = if (hasWritten) sub.written else sub.max,
                    width = 82.dp,
                    isMark = true,
                    markSubKey = sub.key,
                    markCompKey = if (hasWritten) "WR" else "CONT"
                )
            }
            "all_both" -> buildList {
                visibleSubs.forEach { sub ->
                    val contMax = sub.comps.sumOf { it.max }
                    add(
                        SheetColDef(
                            key = "allb_${sub.key}_CONT",
                            label = "ধারাবাহিক",
                            subLabel = fmtSheetDigits(contMax.toString()),
                            max = contMax,
                            width = 66.dp,
                            isMark = true,
                            markSubKey = sub.key,
                            markCompKey = "CONT"
                        )
                    )
                    if (sub.written > 0) {
                        add(
                            SheetColDef(
                                key = "allb_${sub.key}_WR",
                                label = "সামষ্টিক",
                                subLabel = fmtSheetDigits(sub.written.toString()),
                                max = sub.written,
                                width = 66.dp,
                                isMark = true,
                                markSubKey = sub.key,
                                markCompKey = "WR"
                            )
                        )
                    }
                }
            }
            "all_total" -> visibleSubs.map { sub ->
                SheetColDef(
                    key = "alltot_${sub.key}",
                    label = shortSubjectLabelBn(sub),
                    subLabel = "মোট (${fmtSheetDigits(sub.max.toString())})",
                    max = sub.max,
                    width = 76.dp,
                    isMark = false,
                    markSubKey = sub.key,
                    isComputedSubTotal = true
                )
            }
            "all_full_tab" -> buildList {
                visibleSubs.forEach { sub ->
                    val contMax = sub.comps.sumOf { it.max }
                    add(
                        SheetColDef(
                            key = "allf_${sub.key}_CONT",
                            label = "ধারাবাহিক",
                            subLabel = fmtSheetDigits(contMax.toString()),
                            max = contMax,
                            width = 62.dp,
                            isMark = true,
                            markSubKey = sub.key,
                            markCompKey = "CONT"
                        )
                    )
                    if (sub.written > 0) {
                        add(
                            SheetColDef(
                                key = "allf_${sub.key}_WR",
                                label = "সামষ্টিক",
                                subLabel = fmtSheetDigits(sub.written.toString()),
                                max = sub.written,
                                width = 62.dp,
                                isMark = true,
                                markSubKey = sub.key,
                                markCompKey = "WR"
                            )
                        )
                    }
                    add(
                        SheetColDef(
                            key = "allf_${sub.key}_TOT",
                            label = "মোট",
                            subLabel = fmtSheetDigits(sub.max.toString()),
                            max = sub.max,
                            width = 62.dp,
                            isMark = false,
                            markSubKey = sub.key,
                            isComputedSubTotal = true
                        )
                    )
                }
            }
            "attendance" -> listOf(
                SheetColDef("DAYS_$term", "কার্যদিবস", "সর্বোচ্চ ${fmtSheetDigits("365")}", max = 365, width = 96.dp, xKey = "DAYS_$term"),
                SheetColDef("PRES_$term", "উপস্থিতি", "সর্বোচ্চ ${fmtSheetDigits("365")}", max = 365, width = 96.dp, xKey = "PRES_$term")
            )
            "three_term_attendance" -> buildList {
                (1..3).forEach { t ->
                    add(SheetColDef("DAYS_$t", "কার্য.", "দিন", max = 365, width = ATT_3T_DAYS_COL_W, xKey = "DAYS_$t"))
                    add(SheetColDef("PRES_$t", "উপ.", "দিন", max = 365, width = ATT_3T_PRES_COL_W, xKey = "PRES_$t"))
                }
            }
            "class_attendance_summary" -> emptyList()
            "traits" -> listOf(
                SheetColDef("ACT_$term", "সক্রিয়তা", "হালকা চেপে ধরুন", width = 94.dp, xKey = "ACT_$term", isNumeric = false, isTraitCycle = true),
                SheetColDef("DISC_$term", "শৃঙ্খলা", "হালকা চেপে ধরুন", width = 94.dp, xKey = "DISC_$term", isNumeric = false, isTraitCycle = true),
                SheetColDef("COND_$term", "আচরণ", "হালকা চেপে ধরুন", width = 94.dp, xKey = "COND_$term", isNumeric = false, isTraitCycle = true)
            )
            "remarks" -> emptyList()
            else -> buildList {
                add(SheetColDef("info_guardian", "পিতা / অভিভাবক", "তথ্য", width = 132.dp, infoFieldKey = "guardian", isNumeric = false))
                add(SheetColDef("info_mother", "মাতার নাম", "তথ্য", width = 128.dp, infoFieldKey = "mother", isNumeric = false))
                add(SheetColDef("info_dob", "জন্মতারিখ", "দিন/মাস/সাল", width = 104.dp, infoFieldKey = "dob", isNumeric = false))
                add(SheetColDef("info_mobile", "মোবাইল", "নম্বর", width = 108.dp, infoFieldKey = "mobile", isNumeric = true))
                add(SheetColDef("info_email", "ইমেইল", "ঐচ্ছিক", width = 136.dp, infoFieldKey = "email", isNumeric = false))
                add(SheetColDef("info_village", "গ্রাম", "ঠিকানা", width = 104.dp, infoFieldKey = "village", isNumeric = false))
                add(SheetColDef("info_union", "ইউনিয়ন", "ঐচ্ছিক", width = 100.dp, infoFieldKey = "union", isNumeric = false))
                add(SheetColDef("info_post", "ডাকঘর", "ঐচ্ছিক", width = 100.dp, infoFieldKey = "post", isNumeric = false))
                add(SheetColDef("info_upazila", "উপজেলা", "ডিফল্ট আলফাডাঙ্গা", width = 104.dp, infoFieldKey = "upazila", isNumeric = false))
                add(SheetColDef("info_district", "জেলা", "ডিফল্ট ফরিদপুর", width = 96.dp, infoFieldKey = "district", isNumeric = false))
                add(SheetColDef("info_religion", "ধর্ম", "ইসলাম/হিন্দু...", width = 84.dp, infoFieldKey = "religion", isNumeric = false))
                settings.customFields
                    .filterNot { StudentProfileHelper.isHandledProfileCustomField(it) }
                    .forEach { cf ->
                        add(SheetColDef("cf_${cf.key}", cf.label, "কাস্টম", width = 114.dp, xKey = cf.key, isNumeric = false))
                    }
                orphanInfoKeys.forEach { k ->
                    add(SheetColDef("x_$k", k, "অতিরিক্ত", width = 110.dp, xKey = k, isNumeric = false))
                }
            }
        }
    }

    val focusMatrix = remember(displayedStudents.size, cols.size) {
        List(displayedStudents.size) { List(cols.size) { FocusRequester() } }
    }

    fun moveFocusFrom(r: Int, c: Int) {
        if (displayedStudents.isEmpty() || cols.isEmpty()) return
        var curR = r
        var curC = c
        val totalCells = displayedStudents.size * cols.size
        repeat(totalCells) {
            if (navDir == "down") {
                if (curR + 1 < displayedStudents.size) {
                    curR++
                } else if (curC + 1 < cols.size) {
                    curR = 0
                    curC++
                } else return
            } else {
                if (curC + 1 < cols.size) {
                    curC++
                } else if (curR + 1 < displayedStudents.size) {
                    curR++
                    curC = 0
                } else return
            }
            if (isColumnEditable(cols[curC])) {
                runCatching { focusMatrix[curR][curC].requestFocus() }
                return
            }
        }
    }

    fun applyClipboardPaste() {
        val raw = clipboard.getText()?.text?.trim().orEmpty()
        if (raw.isEmpty()) {
            onShowMessage("ক্লিপবোর্ডে কোনো ডাটা পাওয়া যায়নি (Excel থেকে কপি করে পেস্ট করুন)")
            return
        }
        val lines = raw.split(Regex("\\r?\\n")).filter { it.isNotBlank() }
        if (lines.isEmpty() || classStudents.isEmpty() || cols.isEmpty()) return

        var updatedCells = 0
        lines.forEachIndexed { rIdx, line ->
            val targetStudent = classStudents.getOrNull(rIdx) ?: return@forEachIndexed
            val parts = if (line.contains('\t')) line.split('\t') else line.split(',')
            var nextStudent = targetStudent
            val nextM = nextStudent.m.toMutableMap()
            val nextX = nextStudent.x.toMutableMap()

            parts.forEachIndexed { cIdx, rawVal ->
                val col = cols.getOrNull(cIdx) ?: return@forEachIndexed
                if (!isColumnEditable(col)) return@forEachIndexed
                val trimmed = rawVal.trim()
                if (col.isMark && col.markSubKey != null && col.markCompKey != null) {
                    val colTerm = col.markTerm ?: term
                    val absComp = if (col.markCompKey == "WR") "WR" else "CONT"
                    val aKey = absKey(col.markSubKey, colTerm, absComp)
                    if (isAbsentToken(trimmed)) {
                        nextX[aKey] = "1"
                        if (absComp == "WR") {
                            nextM.remove(mk(col.markSubKey, colTerm, "WR"))
                        } else {
                            listOf("TB", "ACT", "LANG", "CT", "CONT", "TOTAL").forEach { comp ->
                                nextM.remove(mk(col.markSubKey, colTerm, comp))
                            }
                        }
                        updatedCells++
                    } else {
                        val d = parseMarkNumberOrNull(trimmed)
                        if (d != null && d in 0.0..col.max.toDouble()) {
                            nextX.remove(aKey)
                            nextM[mk(col.markSubKey, colTerm, col.markCompKey)] = d
                            if (col.markCompKey == "CONT") {
                                listOf("TB", "ACT", "LANG", "CT", "TOTAL").forEach { comp ->
                                    nextM.remove(mk(col.markSubKey, colTerm, comp))
                                }
                            } else if (col.markCompKey in listOf("TB", "ACT", "LANG", "CT")) {
                                nextM.remove(mk(col.markSubKey, colTerm, "CONT"))
                                nextM.remove(mk(col.markSubKey, colTerm, "TOTAL"))
                            }
                            updatedCells++
                        }
                    }
                } else if (col.xKey != null) {
                    if (col.isNumeric) {
                        val iv = fromBn(trimmed).toIntOrNull()
                        if (iv != null && iv in 0..col.max) {
                            nextX[col.xKey] = iv.toString()
                            updatedCells++
                        }
                    } else if (trimmed.isNotEmpty()) {
                        nextX[col.xKey] = trimmed
                        updatedCells++
                    }
                } else if (col.infoFieldKey != null && trimmed.isNotEmpty()) {
                    nextStudent = when (col.infoFieldKey) {
                        "guardian" -> nextStudent.copy(guardian = trimmed)
                        "mother" -> StudentProfileHelper.withMotherName(nextStudent, settings, trimmed)
                        "dob" -> StudentProfileHelper.withDob(nextStudent, settings, trimmed)
                        "email" -> StudentProfileHelper.withEmail(nextStudent, settings, trimmed)
                        "mobile" -> nextStudent.copy(mobile = trimmed)
                        "village" -> nextStudent.copy(village = trimmed)
                        "union" -> nextStudent.copy(union = trimmed)
                        "post" -> nextStudent.copy(post = trimmed)
                        "upazila" -> nextStudent.copy(upazila = trimmed)
                        "district" -> nextStudent.copy(district = trimmed)
                        "religion" -> nextStudent.copy(religion = trimmed)
                        else -> nextStudent
                    }
                    updatedCells++
                }
            }
            onUpsertStudent(nextStudent.copy(m = nextM, x = nextX))
        }
        onShowMessage(
            if (updatedCells > 0) "ক্লিপবোর্ড থেকে ${bn(updatedCells.toString())}টি অনুমোদিত ঘর আপডেট হয়েছে"
            else "সম্পাদনার অনুমতিপ্রাপ্ত কোনো ঘর আপডেট হয়নি"
        )
    }

    if (allowedClasses.isEmpty() || availableModes.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                "ব্যাচ এন্ট্রির জন্য কোনো শ্রেণি বা বিষয় নির্ধারিত নেই",
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = SlateText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "বিদ্যালয়ের অ্যাডমিন আপনার শ্রেণি ও বিষয়ের অ্যাক্সেস চালু করলে এখানে ব্যাচ এন্ট্রি করতে পারবেন।",
                fontSize = 12.sp,
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val hScroll = rememberScrollState()
    val canPasteCurrentSheet = cols.any { isColumnEditable(it) }
    val sheetListState = rememberLazyListState()
    val remarksListState = rememberLazyListState()
    val classAttListState = rememberLazyListState()
    val activeListState = when (mode) {
        "remarks" -> remarksListState
        "class_attendance_summary" -> classAttListState
        else -> sheetListState
    }
    val anySelectorMenuOpen = classMenuOpen || termMenuOpen || modeMenuOpen || subjectMenuOpen
    var floatingBarVisible by remember { mutableStateOf(true) }

    LaunchedEffect(activeCls, mode, activeFilter, valueFilter) {
        floatingBarVisible = true
    }
    LaunchedEffect(anySelectorMenuOpen) {
        if (anySelectorMenuOpen) {
            floatingBarVisible = true
        }
    }
    LaunchedEffect(activeListState) {
        snapshotFlow { activeListState.canScrollBackward }
            .collect { canScrollBack ->
                if (!canScrollBack) {
                    floatingBarVisible = true
                }
            }
    }

    val floatingScrollConnection = remember(activeListState, anySelectorMenuOpen) {
        object : NestedScrollConnection {
            private var accumulatedDy = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (anySelectorMenuOpen) {
                    floatingBarVisible = true
                    accumulatedDy = 0f
                    return Offset.Zero
                }
                val dy = consumed.y
                if (dy == 0f) return Offset.Zero
                if ((dy < 0f && accumulatedDy > 0f) || (dy > 0f && accumulatedDy < 0f)) {
                    accumulatedDy = 0f
                }
                accumulatedDy += dy
                if (accumulatedDy < -18f && activeListState.canScrollBackward) {
                    floatingBarVisible = false
                    accumulatedDy = 0f
                } else if (accumulatedDy > 14f) {
                    floatingBarVisible = true
                    accumulatedDy = 0f
                }
                return Offset.Zero
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .imePadding()
            .nestedScroll(floatingScrollConnection)
    ) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Compact Single-Row Top Toolbar with pinned far-right Edit button
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.fillMaxWidth().testTag("sheet_top_toolbar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isReadOnlySheetMode(mode)) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = IndigoSoft,
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                            modifier = Modifier.height(28.dp).testTag("sheet_final_readonly_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(13.dp))
                                Text("শুধু ভিউ", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = IndigoOffice, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    if (mode == "info" && permissions.canManageStudents) {
                        Surface(
                            onClick = { onBatchEdit(activeCls) },
                            shape = RoundedCornerShape(7.dp),
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            modifier = Modifier.height(28.dp).testTag("sheet_batch_update_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(14.dp))
                                Text("ব্যাচ আপডেট", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TealPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    } else if (mode == "traits" && permissions.canEditAttendance) {
                        Surface(
                            onClick = {
                                traitBatchSelectMode = !traitBatchSelectMode
                                if (!traitBatchSelectMode) selectedTraitStudentIds = emptySet()
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = if (traitBatchSelectMode) TealPrimary else TealSoft,
                            border = BorderStroke(1.dp, if (traitBatchSelectMode) TealPrimary else TealContainer),
                            modifier = Modifier.height(28.dp).testTag("sheet_trait_batch_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    if (traitBatchSelectMode) Icons.Rounded.Close else Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    tint = if (traitBatchSelectMode) Color.White else TealPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    if (traitBatchSelectMode) "সিলেক্ট শেষ" else "ব্যাচ সিলেক্ট",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (traitBatchSelectMode) Color.White else TealPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    } else if ((mode == "attendance" || mode == "three_term_attendance") && permissions.canEditAttendance) {
                        Surface(
                            onClick = {
                                val next = !attBatchFillMode
                                attBatchFillMode = next
                                selectedAttStudentIds = if (next) {
                                    classStudents.map { it.id }.toSet()
                                } else {
                                    emptySet()
                                }
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = if (attBatchFillMode) TealPrimary else TealSoft,
                            border = BorderStroke(1.dp, if (attBatchFillMode) TealPrimary else TealContainer),
                            modifier = Modifier.height(28.dp).testTag("sheet_att_batch_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    if (attBatchFillMode) Icons.Rounded.Close else Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    tint = if (attBatchFillMode) Color.White else TealPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    if (attBatchFillMode) "ফিল শেষ" else "কার্যদিবস/ব্যাচ",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (attBatchFillMode) Color.White else TealPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    } else if (mode == "remarks" && permissions.canEditAttendance && classStudents.isNotEmpty()) {
                        Surface(
                            onClick = {
                                val updates = classStudents.mapNotNull { st ->
                                    val existingRem = st.x["REM_$term"]?.trim().orEmpty()
                                    if (existingRem.isNotEmpty()) return@mapNotNull null
                                    val autoRem = TeacherRemarkEngine.autoPrefillIfApplicable(
                                        student = st,
                                        term = term,
                                        rules = settings.resultRules,
                                        settings = settings
                                    ) ?: return@mapNotNull null
                                    st.id to autoRem
                                }.toMap()
                                if (updates.isEmpty()) {
                                    onShowMessage("ফাঁকা অবস্থায় থাকা কোনো শিক্ষার্থীর নম্বর, উপস্থিতি বা গুণাবলি পাওয়া যায়নি")
                                } else {
                                    onBatchPatchRemarks(term, updates)
                                }
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = TealPrimary,
                            modifier = Modifier.height(28.dp).testTag("sheet_remarks_autofill_blank_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "ফাঁকা অটো পূরণ",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (isEditableMarkSheetMode(mode) && canPasteCurrentSheet) {
                        Surface(
                            onClick = {
                                if (!absentTapMode) {
                                    focusManager.clearFocus(force = true)
                                    isEditMode = true
                                    absentTapMode = true
                                    onShowMessage("নম্বরের ঘরে ট্যাপ করলে 'A' (অনুপস্থিত) চালু/বন্ধ হবে")
                                } else {
                                    absentTapMode = false
                                }
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = if (absentTapMode) RoseDanger else RoseBg,
                            border = BorderStroke(1.dp, if (absentTapMode) RoseDanger else RoseDanger.copy(alpha = 0.35f)),
                            modifier = Modifier.height(28.dp).testTag("sheet_absent_tap_toggle")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (absentTapMode) "A চালু ✓" else "A অনুপস্থিত",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (absentTapMode) Color.White else RoseDanger,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (mode !in listOf("traits", "remarks") && !isReadOnlySheetMode(mode)) {
                        Surface(
                            onClick = { onChangeNavDir(if (navDir == "down") "right" else "down") },
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.height(28.dp).testTag("sheet_nav_dir_chip")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (navDir == "down") "↓ নিচে" else "→ ডানে",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Compact Digit Toggle (০-৯ | 0-9)
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(if (useBnDigits) TealPrimary else Color.Transparent)
                                    .clickable { onChangeUseBnDigits(true) }
                                    .padding(horizontal = 5.dp)
                                    .testTag("sheet_digit_bn_chip"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "০-৯",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (useBnDigits) Color.White else SlateMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .background(if (!useBnDigits) TealPrimary else Color.Transparent)
                                    .clickable { onChangeUseBnDigits(false) }
                                    .padding(horizontal = 5.dp)
                                    .testTag("sheet_digit_en_chip"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "0-9",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!useBnDigits) Color.White else SlateMuted
                                )
                            }
                        }
                    }

                    if (isEditMode && canPasteCurrentSheet) {
                        Surface(
                            onClick = { applyClipboardPaste() },
                            shape = RoundedCornerShape(7.dp),
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            modifier = Modifier.height(28.dp).testTag("sheet_paste_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = "ক্লিপবোর্ড পেস্ট",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "পেস্ট",
                                    fontSize = 10.5.sp,
                                    color = TealPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (isAnyMarkSheetMode(mode) && !isReadOnlySheetMode(mode) && onAiScan != null) {
                        Surface(
                            onClick = onAiScan,
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.height(28.dp).testTag("sheet_ai_scan_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DocumentScanner,
                                    contentDescription = "AI স্ক্যান",
                                    tint = EmeraldGrade,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "AI স্ক্যান",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldGrade,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (isAnyMarkSheetMode(mode) && onOpenTabulationPdf != null && permissions.canExportPdf) {
                        Surface(
                            onClick = onOpenTabulationPdf,
                            color = IndigoSoft,
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.height(28.dp).testTag("sheet_tabulation_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.TableView,
                                    contentDescription = "ফলাফল টেবিল",
                                    tint = IndigoOffice,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "টেবিল",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IndigoOffice,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (permissions.canExportPdf) {
                        Surface(
                            onClick = onEmailClassPdf,
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.size(28.dp).testTag("sheet_email_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "শ্রেণির PDF শেয়ার / ইমেইল",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onClassPdf,
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.size(28.dp).testTag("sheet_pdf_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Description,
                                    contentDescription = "শ্রেণির PDF",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                if (canPasteCurrentSheet) {
                    Surface(
                        onClick = {
                            if (isEditMode) {
                                focusManager.clearFocus(force = true)
                                isEditMode = false
                                onShowMessage("এডিট মোড বন্ধ করা হয়েছে")
                            } else {
                                isEditMode = true
                            }
                        },
                        color = if (isEditMode) TealPrimary else TealSoft,
                        border = BorderStroke(1.dp, if (isEditMode) TealPrimary else TealContainer),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.height(28.dp).testTag("sheet_edit_toggle_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                if (isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (isEditMode) "এডিট সম্পন্ন" else "এডিট চালু",
                                tint = if (isEditMode) Color.White else TealPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                if (isEditMode) "সম্পন্ন" else "এডিট",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isEditMode) Color.White else TealPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Filter chip bar (High/Low মান ফিল্টার + সব, ফেইল, পাস, ০, অনুপস্থিত, ফাঁকা, আংশিক) — auto-hides on scroll down
        val hasFilterableContent = if (mode == "class_attendance_summary") {
            allClassAttendanceSummaries.isNotEmpty()
        } else {
            classStudents.isNotEmpty()
        }
        AnimatedVisibility(
            visible = hasFilterableContent && !traitBatchSelectMode && !attBatchFillMode && floatingBarVisible,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            BulkSheetFilterBar(
                filters = availableFilters,
                activeFilter = activeFilter,
                counts = filterCounts,
                formatDigits = { fmtSheetDigits(it) },
                onSelectFilter = { activeFilter = it },
                leadingContent = if (availableValueMetrics.isNotEmpty()) {
                    {
                        BulkSheetValueFilterChips(
                            valueFilter = valueFilter,
                            availableMetrics = availableValueMetrics,
                            formatDigits = { fmtSheetDigits(it) },
                            onToggleSort = { nextOrder ->
                                valueFilter = valueFilter.copy(sortOrder = nextOrder)
                            },
                            onOpenRangeDialog = { valueFilterDialogOpen = true },
                            onClearAll = {
                                valueFilter = valueFilter.resetAll(
                                    availableValueMetrics.firstOrNull() ?: SheetValueMetric.PRIMARY_MARK
                                )
                            }
                        )
                    }
                } else null
            )
        }

        AnimatedVisibility(
            visible = isAttendanceSheetMode(mode) && !traitBatchSelectMode && !attBatchFillMode && floatingBarVisible,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            BulkSheetAttendanceSummaryStrip(
                mode = mode,
                term = term,
                classSummary = activeClassAttendanceSummary,
                schoolSummary = schoolAttendanceSummary,
                canEditAttendance = permissions.canEditAttendance,
                formatDigits = { fmtSheetDigits(it) },
                onSelectMode = { nextMode ->
                    focusManager.clearFocus(force = true)
                    onChangeMode(nextMode)
                }
            )
        }

        // Notice strip outside top toolbar so top bar remains strictly 1 row
        if (!traitBatchSelectMode && !attBatchFillMode) {
            if (isSingleSubjectSheetMode(mode) && activeSub != null && !permissions.canEditSubject(activeSub.key)) {
                Surface(
                    color = AmberBg,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "\"${activeSub.bn}\" বিষয়ে শুধুমাত্র দেখার অনুমতি আছে",
                        fontSize = 10.sp,
                        color = AmberNotice,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else if (isEditMode && mode == "traits") {
                Surface(
                    color = TealSoft,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "ঘরে ০.৫ সে. চেপে ধরে ক/খ/গ বাছাই করুন অথবা 'ব্যাচ সিলেক্ট' চাপুন",
                        fontSize = 10.sp,
                        color = TealPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (mode == "attendance" && !attBatchFillMode && permissions.canEditAttendance && classStudents.isNotEmpty()) {
            val commonDays = remember(classStudents, term) {
                classStudents.mapNotNull { st ->
                    fromBn(st.x["DAYS_$term"].orEmpty()).filter { it.isDigit() }.takeIf { it.isNotEmpty() }
                }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            }
            Surface(
                color = TealSoft,
                border = BorderStroke(1.dp, TealContainer),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (batchWorkingDaysInput.isBlank() && !commonDays.isNullOrBlank()) {
                            batchWorkingDaysInput = fmtSheetDigits(commonDays)
                        }
                        selectedAttStudentIds = classStudents.map { it.id }.toSet()
                        attBatchFillMode = true
                    }
                    .testTag("sheet_att_quick_days_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (commonDays != null) {
                            "${termNameBn(term)}র কার্যদিবস: ${fmtSheetDigits(commonDays)} দিন · সবার জন্য একসাথে বদলাতে ট্যাপ করুন"
                        } else {
                            "সবার মোট কার্যদিবস বারবার লিখতে হবে না — এখানে একবার বসালেই সবার হবে"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TealPrimary
                    ) {
                        Text(
                            "একসাথে বসান",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        if (mode == "traits" && traitBatchSelectMode && permissions.canEditAttendance && classStudents.isNotEmpty()) {
            val allSelected = selectedTraitStudentIds.size == classStudents.size && classStudents.isNotEmpty()
            val traitColOptions = listOf(
                "ACT_$term" to "সক্রিয়তা",
                "DISC_$term" to "শৃঙ্খলা",
                "COND_$term" to "আচরণ"
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "নির্বাচিত: ${fmtSheetDigits(selectedTraitStudentIds.size.toString())}/${fmtSheetDigits(classStudents.size.toString())} জন (নামে ট্যাপ করুন)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                selectedTraitStudentIds = if (allSelected) {
                                    emptySet()
                                } else {
                                    classStudents.map { it.id }.toSet()
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = if (allSelected) TealPrimary else TealSoft,
                            border = BorderStroke(1.dp, if (allSelected) TealPrimary else TealContainer),
                            modifier = Modifier.height(28.dp).testTag("sheet_trait_select_all_btn")
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (allSelected) "সব বাদ" else "সবাই",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allSelected) Color.White else TealPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        traitColOptions.forEach { (colKey, colLabel) ->
                            val picked = colKey in selectedTraitCols
                            Surface(
                                onClick = {
                                    selectedTraitCols = if (picked && selectedTraitCols.size > 1) {
                                        selectedTraitCols - colKey
                                    } else {
                                        selectedTraitCols + colKey
                                    }
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = if (picked) TealPrimary else SlateBg,
                                border = BorderStroke(1.dp, if (picked) TealPrimary else SlateOutline),
                                modifier = Modifier.weight(1f).height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (picked) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                    }
                                    Text(
                                        colLabel,
                                        fontSize = 11.sp,
                                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (picked) Color.White else SlateText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf("ক" to "ক", "খ" to "খ", "গ" to "গ", null to "ফাঁকা").forEach { (v, lbl) ->
                            val isSelectedVal = selectedTraitValue == v
                            val accentColor = when (v) {
                                "ক" -> EmeraldGrade
                                "খ" -> AmberNotice
                                "গ" -> RoseDanger
                                else -> SlateText
                            }
                            Surface(
                                onClick = { selectedTraitValue = v },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isSelectedVal) accentColor else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (isSelectedVal) 1.5.dp else 1.dp,
                                    if (isSelectedVal) accentColor else accentColor.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.height(32.dp).testTag("sheet_trait_val_${lbl}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (isSelectedVal) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        lbl,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelectedVal) Color.White else accentColor
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        Button(
                            onClick = {
                                onBatchPatchTraits(
                                    selectedTraitStudentIds,
                                    selectedTraitCols,
                                    selectedTraitValue
                                )
                                selectedTraitStudentIds = emptySet()
                            },
                            enabled = selectedTraitStudentIds.isNotEmpty() && selectedTraitCols.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp).testTag("sheet_trait_batch_apply_btn")
                        ) {
                            Text(
                                "প্রয়োগ করুন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        if ((mode == "attendance" || mode == "three_term_attendance") && attBatchFillMode && permissions.canEditAttendance && classStudents.isNotEmpty()) {
            val allAttSelected = selectedAttStudentIds.size == classStudents.size && classStudents.isNotEmpty()
            val cleanDaysStr = fromBn(batchWorkingDaysInput.trim())
            val cleanPresStr = fromBn(batchPresentDaysInput.trim())
            val parsedDays = if (cleanDaysStr.isEmpty()) null else cleanDaysStr.toIntOrNull()
            val parsedPres = if (cleanPresStr.isEmpty()) null else cleanPresStr.toIntOrNull()
            val daysInvalid = cleanDaysStr.isNotEmpty() && (parsedDays == null || parsedDays !in 0..365)
            val presInvalid = cleanPresStr.isNotEmpty() && (parsedPres == null || parsedPres !in 0..365)
            val crossInvalid = parsedDays != null && parsedPres != null && parsedPres > parsedDays
            val hasAnyAttVal = parsedDays != null || parsedPres != null
            val canApplyAtt = selectedAttStudentIds.isNotEmpty() && hasAnyAttVal && !daysInvalid && !presInvalid && !crossInvalid

            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "নির্বাচিত: ${fmtSheetDigits(selectedAttStudentIds.size.toString())}/${fmtSheetDigits(classStudents.size.toString())} জন (নামে ট্যাপ করুন)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                selectedAttStudentIds = if (allAttSelected) {
                                    emptySet()
                                } else {
                                    classStudents.map { it.id }.toSet()
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = if (allAttSelected) TealPrimary else TealSoft,
                            border = BorderStroke(1.dp, if (allAttSelected) TealPrimary else TealContainer),
                            modifier = Modifier.height(28.dp).testTag("sheet_att_select_all_btn")
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (allAttSelected) "সব বাদ" else "সবাই",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allAttSelected) Color.White else TealPrimary
                                )
                            }
                        }
                    }

                    if (mode == "three_term_attendance") {
                        AttendanceBatchTermSelector(
                            selectedTerm = batchAttTerm,
                            onSelectTerm = { batchAttTerm = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = batchWorkingDaysInput,
                            onValueChange = { raw ->
                                val filtered = fromBn(raw).filter { it.isDigit() }.take(3)
                                batchWorkingDaysInput = if (useBnDigits) bn(filtered) else filtered
                            },
                            label = { Text("কার্যদিবস", fontSize = 11.sp) },
                            placeholder = { Text(fmtSheetDigits("65"), fontSize = 12.sp) },
                            singleLine = true,
                            isError = daysInvalid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("sheet_att_batch_days_input")
                        )
                        OutlinedTextField(
                            value = batchPresentDaysInput,
                            onValueChange = { raw ->
                                val filtered = fromBn(raw).filter { it.isDigit() }.take(3)
                                batchPresentDaysInput = if (useBnDigits) bn(filtered) else filtered
                            },
                            label = { Text("উপস্থিতি", fontSize = 11.sp) },
                            placeholder = { Text(fmtSheetDigits("60"), fontSize = 12.sp) },
                            singleLine = true,
                            isError = presInvalid || crossInvalid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("sheet_att_batch_pres_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val hintText = when {
                            daysInvalid || presInvalid -> "সংখ্যা ০ থেকে ${fmtSheetDigits("365")} এর মধ্যে হতে হবে"
                            crossInvalid -> "উপস্থিতি কার্যদিবসের চেয়ে বেশি হতে পারবে না"
                            else -> "১টি বা উভয় ঘরে সংখ্যা লিখে প্রয়োগ করুন"
                        }
                        Text(
                            hintText,
                            fontSize = 10.5.sp,
                            color = if (daysInvalid || presInvalid || crossInvalid) RoseDanger else SlateMuted,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                onBatchPatchAttendance(
                                    selectedAttStudentIds,
                                    if (mode == "three_term_attendance") batchAttTerm else term,
                                    parsedDays,
                                    parsedPres
                                )
                            },
                            enabled = canApplyAtt,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp).testTag("sheet_att_batch_apply_btn")
                        ) {
                            Text(
                                "প্রয়োগ করুন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Frozen Roll+Name Column + Horizontally Scrollable Grid
        Card(
            Modifier.weight(1f).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (mode == "class_attendance_summary") {
                ClassWiseAttendanceSheetView(
                    allClassSummaries = allClassAttendanceSummaries,
                    displayedSummaries = displayedClassAttendanceSummaries,
                    isFiltered = valueFilter.isRangeActive,
                    canOpenClassAttendance = permissions.canEditAttendance,
                    listState = classAttListState,
                    formatDigits = { fmtSheetDigits(it) },
                    onOpenClassAttendance = { targetCls ->
                        onSelectClass(targetCls)
                        if (permissions.canEditAttendance) {
                            onChangeMode("three_term_attendance")
                        }
                    },
                    onResetFilter = {
                        valueFilter = valueFilter.clearedRange()
                    }
                )
            } else if (classStudents.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "${classNameBn(activeCls, settings)} শ্রেণিতে এখনো কোনো শিক্ষার্থী নেই",
                        color = SlateMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (permissions.canManageStudents) "শিক্ষার্থী ট্যাব থেকে নতুন শিক্ষার্থী যোগ করুন অথবা CSV ইমপোর্ট করুন"
                        else "অ্যাডমিন বা অনুমোদিত শিক্ষক শিক্ষার্থী যোগ করলে এখানে তালিকা দেখাবে",
                        color = SlateMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (displayedStudents.isEmpty()) {
                val emptyFilterMsg = when {
                    activeFilter != SheetRowFilter.ALL && valueFilter.isRangeActive ->
                        "\"${activeFilter.labelBn}\" ও মান ফিল্টারে (${valueFilter.formatRangeBadge(::fmtSheetDigits)}) কোনো শিক্ষার্থী পাওয়া যায়নি"
                    valueFilter.isRangeActive ->
                        "মান ফিল্টারে (${valueFilter.formatRangeBadge(::fmtSheetDigits)}) কোনো শিক্ষার্থী পাওয়া যায়নি"
                    else ->
                        "\"${activeFilter.labelBn}\" ফিল্টারে কোনো শিক্ষার্থী পাওয়া যায়নি"
                }
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        emptyFilterMsg,
                        color = SlateMuted,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            activeFilter = SheetRowFilter.ALL
                            valueFilter = valueFilter.clearedRange()
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sheet_filter_reset_btn")
                    ) {
                        Text("সব শিক্ষার্থী দেখুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else if (mode == "remarks") {
                BulkRemarksPanel(
                    classStudents = displayedStudents,
                    term = term,
                    canEdit = permissions.canEditAttendance,
                    rules = settings.resultRules,
                    settings = settings,
                    listState = remarksListState,
                    onApplySingle = { studentId, text ->
                        onPatchStudentField(studentId, "x.REM_$term", text)
                    },
                    onOpenPicker = { student -> remarkPickerStudent = student },
                    onBatchFillAllWithData = {
                        val updates = classStudents.mapNotNull { st ->
                            val existingRem = st.x["REM_$term"]?.trim().orEmpty()
                            if (existingRem.isNotEmpty()) return@mapNotNull null // Never overwrite manually edited or existing comments
                            val autoRem = TeacherRemarkEngine.autoPrefillIfApplicable(
                                student = st,
                                term = term,
                                rules = settings.resultRules,
                                settings = settings
                            ) ?: return@mapNotNull null
                            st.id to autoRem
                        }.toMap()
                        if (updates.isEmpty()) {
                            onShowMessage("ফাঁকা মন্তব্যযুক্ত ও তথ্যসম্পন্ন কোনো শিক্ষার্থী নেই")
                        } else {
                            onBatchPatchRemarks(term, updates)
                        }
                    },
                    onOpenStudent = onOpenStudent
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    val headerHeight = if ((mode == "three_term" && activeSub != null) || mode == "three_term_attendance" || mode == "all_both" || mode == "all_full_tab") 66.dp else 50.dp
                    val evalSubsForFinal = remember(activeCls, settings.resultRules, settings) {
                        ResultRulesEngine.evaluatedSubjectsForClass(
                            cls = activeCls,
                            religion = com.kgps.result.RELIGIONS.first(),
                            rules = settings.resultRules,
                            settings = settings
                        )
                    }
                    // Header row
                    Row(Modifier.fillMaxWidth().background(SlateSurfaceVariant)) {
                        Box(
                            Modifier.width(136.dp).height(headerHeight).padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text("রোল · শিক্ষার্থী", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SlateText)
                        }
                        Box(Modifier.width(1.dp).height(headerHeight).background(SlateOutline))
                        Row(Modifier.weight(1f).horizontalScroll(hScroll)) {
                            if (mode == "final_view") {
                                FinalResultSheetHeaderRow(
                                    evalSubs = evalSubsForFinal,
                                    useBnDigits = useBnDigits,
                                    height = headerHeight
                                )
                            } else if (mode == "three_term_attendance") {
                                ThreeTermAttendanceHeaderRow(
                                    canEdit = permissions.canEditAttendance,
                                    height = headerHeight
                                )
                            } else if (mode == "three_term" && activeSub != null) {
                                val hasWr = activeSub.written > 0
                                val contMax = activeSub.comps.sumOf { it.max }
                                (1..3).forEach { t ->
                                    val contCol = cols.find { it.markTerm == t && it.markCompKey == "CONT" }
                                    val wrCol = if (hasWr) cols.find { it.markTerm == t && it.markCompKey == "WR" } else null
                                    val contEditable = contCol != null && isColumnEditable(contCol)
                                    val wrEditable = wrCol != null && isColumnEditable(wrCol)
                                    val groupW = (contCol?.width ?: 76.dp) + 1.dp + (if (wrCol != null) wrCol.width + 1.dp else 0.dp) + 76.dp
                                    Column(Modifier.width(groupW).height(headerHeight)) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .height(22.dp)
                                                .background(TealSoft),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                termNameBn(t),
                                                fontSize = 10.5.sp,
                                                lineHeight = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TealDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        HorizontalDivider(color = SlateOutline)
                                        Row(Modifier.fillMaxWidth().weight(1f)) {
                                            Column(
                                                Modifier
                                                    .width(contCol?.width ?: 76.dp)
                                                    .fillMaxHeight()
                                                    .padding(horizontal = 3.dp, vertical = 3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                            ) {
                                                Text(
                                                    "ধারাবাহিক",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                    lineHeight = 13.sp,
                                                    color = if (contEditable) SlateText else SlateMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    if (!contEditable) "দেখা" else fmtSheetDigits(contMax.toString()),
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 12.sp,
                                                    color = SlateMuted,
                                                    maxLines = 1
                                                )
                                            }
                                            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                                            if (wrCol != null) {
                                                Column(
                                                    Modifier
                                                        .width(wrCol.width)
                                                        .fillMaxHeight()
                                                        .padding(horizontal = 3.dp, vertical = 3.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                                ) {
                                                    Text(
                                                        "সামষ্টিক",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp,
                                                        lineHeight = 13.sp,
                                                        color = if (wrEditable) SlateText else SlateMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        if (!wrEditable) "দেখা" else fmtSheetDigits(activeSub.written.toString()),
                                                        fontSize = 9.5.sp,
                                                        lineHeight = 12.sp,
                                                        color = SlateMuted,
                                                        maxLines = 1
                                                    )
                                                }
                                                Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                                            }
                                            Column(
                                                Modifier
                                                    .width(76.dp)
                                                    .fillMaxHeight()
                                                    .background(TealContainer.copy(alpha = 0.25f))
                                                    .padding(horizontal = 3.dp, vertical = 3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                            ) {
                                                Text(
                                                    "মোট",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp,
                                                    lineHeight = 13.sp,
                                                    color = TealDark,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    fmtSheetDigits(activeSub.max.toString()),
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 12.sp,
                                                    color = TealPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Box(Modifier.width(1.dp).height(headerHeight).background(SlateOutline))
                                }
                            } else if (mode == "all_both" || mode == "all_full_tab") {
                                val includeTot = mode == "all_full_tab"
                                visibleSubs.forEach { sub ->
                                    val subCols = cols.filter { it.markSubKey == sub.key }
                                    if (subCols.isNotEmpty()) {
                                        val groupW = subCols.fold(0.dp) { acc, c -> acc + c.width } +
                                            (subCols.size - 1).coerceAtLeast(0).dp
                                        Column(Modifier.width(groupW).height(headerHeight)) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(22.dp)
                                                    .background(TealSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = shortSubjectLabelBn(sub),
                                                    fontSize = 10.5.sp,
                                                    lineHeight = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TealDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 3.dp)
                                                )
                                            }
                                            HorizontalDivider(color = SlateOutline)
                                            Row(Modifier.fillMaxWidth().weight(1f)) {
                                                subCols.forEachIndexed { idx, col ->
                                                    val isComp = col.isComputedSubTotal
                                                    val colEditable = isColumnEditable(col)
                                                    Column(
                                                        Modifier
                                                            .width(col.width)
                                                            .fillMaxHeight()
                                                            .background(if (isComp) TealContainer.copy(alpha = 0.25f) else Color.Transparent)
                                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
                                                    ) {
                                                        Text(
                                                            text = when {
                                                                isComp -> "মোট"
                                                                col.markCompKey == "CONT" -> "ধা."
                                                                col.markCompKey == "WR" -> "সা."
                                                                else -> col.label
                                                            },
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp,
                                                            lineHeight = 12.sp,
                                                            color = if (isComp) TealDark else if (colEditable) SlateText else SlateMuted,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (!isComp && !colEditable) "দেখা" else col.subLabel,
                                                            fontSize = 9.sp,
                                                            lineHeight = 11.sp,
                                                            color = if (isComp) TealPrimary else SlateMuted,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    if (idx < subCols.lastIndex) {
                                                        Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                                                    }
                                                }
                                            }
                                        }
                                        Box(Modifier.width(1.dp).height(headerHeight).background(SlateOutline))
                                    }
                                }
                                if (permissions.allSubjects || permissions.canViewOtherSubjects) {
                                    SheetComputedHeader("সর্বমোট", width = 68.dp, height = headerHeight)
                                    SheetComputedHeader("হার %", width = 62.dp, height = headerHeight)
                                    if (includeTot) {
                                        SheetComputedHeader("ফেল", width = 50.dp, height = headerHeight)
                                    }
                                }
                            } else {
                                var renderedContHeader = false
                                val contMaxForSub = activeSub?.comps?.sumOf { it.max } ?: 0
                                cols.forEach { col ->
                                    if (mode == "subject" && col.markCompKey == "WR" && !renderedContHeader) {
                                        renderedContHeader = true
                                        SheetComputedHeader(
                                            label = "ধারাবাহিক",
                                            subLabel = if (contMaxForSub > 0) "সর্বোচ্চ ${fmtSheetDigits(contMaxForSub.toString())}" else "",
                                            height = headerHeight
                                        )
                                    }
                                    val isComputed = col.isComputedSubTotal || col.isComputedSubAvg
                                    val colEditable = isColumnEditable(col)
                                    Column(
                                        Modifier
                                            .width(col.width)
                                            .height(headerHeight)
                                            .background(if (isComputed) TealContainer.copy(alpha = 0.25f) else Color.Transparent)
                                            .padding(horizontal = 4.dp, vertical = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                    ) {
                                        Text(
                                            col.label,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            color = if (isComputed) TealDark else if (colEditable) SlateText else SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val subLbl = if (!isComputed && !colEditable && col.subLabel.isNotBlank()) "দেখা" else col.subLabel
                                        if (subLbl.isNotBlank()) {
                                            Text(
                                                subLbl,
                                                fontSize = 10.sp,
                                                lineHeight = 13.sp,
                                                color = if (isComputed) TealPrimary else SlateMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Box(Modifier.width(1.dp).height(headerHeight).background(SlateOutline))
                                }
                                when (mode) {
                                    "subject" -> {
                                        if (!renderedContHeader) {
                                            SheetComputedHeader(
                                                label = "ধারাবাহিক",
                                                subLabel = if (contMaxForSub > 0) "সর্বোচ্চ ${fmtSheetDigits(contMaxForSub.toString())}" else "",
                                                height = headerHeight
                                            )
                                        }
                                        val totalMax = activeSub?.max ?: 0
                                        SheetComputedHeader(
                                            label = "মোট",
                                            subLabel = if (totalMax > 0) "সর্বোচ্চ ${fmtSheetDigits(totalMax.toString())}" else "",
                                            height = headerHeight
                                        )
                                        SheetComputedHeader("গ্রেড", height = headerHeight)
                                    }
                                    "sub_cont_detail" -> {
                                        SheetComputedHeader(
                                            label = "ধারাবাহিক",
                                            subLabel = if (contMaxForSub > 0) "সর্বোচ্চ ${fmtSheetDigits(contMaxForSub.toString())}" else "",
                                            width = 82.dp,
                                            height = headerHeight
                                        )
                                    }
                                    "term_summary" -> {
                                        val totalMax = activeSub?.max ?: 0
                                        SheetComputedHeader(
                                            label = "মোট",
                                            subLabel = if (totalMax > 0) "সর্বোচ্চ ${fmtSheetDigits(totalMax.toString())}" else "",
                                            width = 80.dp,
                                            height = headerHeight
                                        )
                                        SheetComputedHeader("গ্রেড", width = 62.dp, height = headerHeight)
                                    }
                                    "all_total" -> if (permissions.allSubjects || permissions.canViewOtherSubjects) {
                                        SheetComputedHeader("সর্বমোট", width = 68.dp, height = headerHeight)
                                        SheetComputedHeader("হার %", width = 62.dp, height = headerHeight)
                                        SheetComputedHeader("ফেল", width = 50.dp, height = headerHeight)
                                    }
                                    "all", "all_cont" -> if (permissions.allSubjects || permissions.canViewOtherSubjects) {
                                        SheetComputedHeader("মোট", width = 68.dp, height = headerHeight)
                                        SheetComputedHeader("হার %", width = 62.dp, height = headerHeight)
                                    }
                                    "attendance" -> SheetComputedHeader("হার %", height = headerHeight)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = SlateOutline)

                    LazyColumn(
                        state = sheetListState,
                        contentPadding = PaddingValues(bottom = 72.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(displayedStudents, key = { _, s -> s.id }) { rIdx, s ->
                            val rowHeight = 48.dp
                            val isTraitRowSelected = mode == "traits" && traitBatchSelectMode && (s.id in selectedTraitStudentIds)
                            val isAttRowSelected = (mode == "attendance" || mode == "three_term_attendance") && attBatchFillMode && (s.id in selectedAttStudentIds)
                            val isRowSelected = isTraitRowSelected || isAttRowSelected
                            val isAnyBatchSelect = (mode == "traits" && traitBatchSelectMode && permissions.canEditAttendance) ||
                                ((mode == "attendance" || mode == "three_term_attendance") && attBatchFillMode && permissions.canEditAttendance)
                            Column {
                                Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        Modifier
                                            .width(136.dp)
                                            .fillMaxHeight()
                                            .background(if (isRowSelected) TealContainer else Color.Transparent)
                                            .clickable {
                                                when {
                                                    mode == "traits" && traitBatchSelectMode && permissions.canEditAttendance -> {
                                                        selectedTraitStudentIds = if (isTraitRowSelected) {
                                                            selectedTraitStudentIds - s.id
                                                        } else {
                                                            selectedTraitStudentIds + s.id
                                                        }
                                                    }
                                                    (mode == "attendance" || mode == "three_term_attendance") && attBatchFillMode && permissions.canEditAttendance -> {
                                                        selectedAttStudentIds = if (isAttRowSelected) {
                                                            selectedAttStudentIds - s.id
                                                        } else {
                                                            selectedAttStudentIds + s.id
                                                        }
                                                    }
                                                    else -> onOpenStudent(s)
                                                }
                                            }
                                            .padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isAnyBatchSelect) {
                                            Checkbox(
                                                checked = isRowSelected,
                                                onCheckedChange = null,
                                                colors = CheckboxDefaults.colors(checkedColor = TealPrimary),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            fmtSheetDigits(s.roll.toString().padStart(2, '0')),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (isRowSelected) TealDark else TealPrimary
                                        )
                                        Text(
                                            s.name.ifBlank { "(নাম নেই)" },
                                            fontSize = 12.sp,
                                            fontWeight = if (isRowSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isRowSelected) TealDark else SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))

                                    Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(hScroll)) {
                                        if (mode == "final_view") {
                                            FinalResultSheetRowCells(
                                                student = s,
                                                ranked = rankedByStudentId[s.id],
                                                evalSubs = evalSubsForFinal,
                                                activeTerms = classActiveTerms,
                                                rules = settings.resultRules,
                                                settings = settings,
                                                precision = precision,
                                                useBnDigits = useBnDigits
                                            )
                                        } else {
                                        val subForStudent = if (isSingleSubjectSheetMode(mode) && activeSub != null) {
                                            subjectsFor(s.cls, s.religion, settings).find { it.key == activeSub.key } ?: activeSub
                                        } else null
                                        var renderedContCell = false
                                        cols.forEachIndexed { cIdx, col ->
                                            key(mode, col.key) {
                                            if (mode == "subject" && col.markCompKey == "WR" && !renderedContCell && subForStudent != null) {
                                                renderedContCell = true
                                                val hasCont = hasStudentSubjectContinuousData(s, subForStudent, term)
                                                val cScore = s.cont(subForStudent, term, precision)
                                                val contAbs = s.isCompAbsent(subForStudent.key, term, "CONT")
                                                SheetComputedCell(
                                                    text = when {
                                                        !hasCont -> "—"
                                                        contAbs -> "A"
                                                        else -> fmtSheetNum(cScore)
                                                    },
                                                    bg = if (contAbs) RoseBg else SlateBg,
                                                    fg = if (contAbs) RoseDanger else SlateMuted,
                                                    bold = contAbs
                                                )
                                            }
                                            val hasPerm = isColumnEditable(col)
                                            val colEditable = isEditMode && hasPerm

                                            if (col.isComputedSubTotal && col.markSubKey != null) {
                                                val targetTerm = col.markTerm ?: term
                                                val targetSub = subjectsFor(s.cls, s.religion, settings).find { it.key == col.markSubKey }
                                                    ?: visibleSubs.find { it.key == col.markSubKey }
                                                if (targetSub == null) {
                                                    SheetComputedCell("—", SlateBg, SlateMuted, width = col.width)
                                                } else {
                                                    val hasTermSub = s.hasSub(targetSub, targetTerm)
                                                    val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(
                                                        cls = s.cls,
                                                        subKey = targetSub.key,
                                                        rules = settings.resultRules,
                                                        settings = settings
                                                    )
                                                    val tScore = s.total(targetSub, targetTerm, precision)
                                                    val subAbs = s.isSubFullyAbsent(targetSub, targetTerm)
                                                    val subFailed = hasTermSub && ResultRulesEngine.isSubjectTermDisplayFailed(
                                                        student = s,
                                                        sub = targetSub,
                                                        term = targetTerm,
                                                        rules = settings.resultRules,
                                                        settings = settings
                                                    )
                                                    val rawTotText = when {
                                                        !hasTermSub -> "—"
                                                        subAbs -> "A"
                                                        else -> fmtSheetNum(tScore)
                                                    }
                                                    val displayTotText = if (!hasTermSub) {
                                                        "—"
                                                    } else {
                                                        ResultRulesEngine.formatTermTotalCell(
                                                            rawValueText = rawTotText,
                                                            failed = subFailed,
                                                            rules = settings.resultRules
                                                        )
                                                    }
                                                    val showFailHighlight = hasTermSub && subFailed && settings.resultRules.showFailIndicator
                                                    SheetComputedCell(
                                                        text = displayTotText,
                                                        bg = when {
                                                            !hasTermSub -> SlateBg
                                                            showFailHighlight || (subAbs && showAbsAsFail) -> RoseBg
                                                            else -> TealContainer.copy(alpha = 0.25f)
                                                        },
                                                        fg = when {
                                                            !hasTermSub -> SlateMuted
                                                            showFailHighlight || (subAbs && showAbsAsFail) -> RoseDanger
                                                            else -> TealPrimary
                                                        },
                                                        bold = hasTermSub,
                                                        width = col.width
                                                    )
                                                }
                                            } else if (col.isComputedSubAvg && col.markSubKey != null) {
                                                val targetSub = subjectsFor(s.cls, s.religion, settings).find { it.key == col.markSubKey }
                                                    ?: visibleSubs.find { it.key == col.markSubKey }
                                                val termScores = if (targetSub != null) {
                                                    (1..3).filter { t -> s.hasSub(targetSub, t) }.map { t ->
                                                        s.total(targetSub, t, precision)
                                                    }
                                                } else emptyList()
                                                val avgVal = if (termScores.isNotEmpty()) termScores.average() else null
                                                SheetComputedCell(
                                                    text = avgVal?.let { fmtSheetNum(it) } ?: "—",
                                                    bg = if (avgVal != null) TealSoft else SlateBg,
                                                    fg = if (avgVal != null) TealDark else SlateMuted,
                                                    bold = avgVal != null,
                                                    width = col.width
                                                )
                                            } else if (col.isTraitCycle && col.xKey != null) {
                                                val currentVal = s.x[col.xKey]?.trim().orEmpty()
                                                val badgeBg = when {
                                                    isTraitRowSelected -> TealContainer
                                                    currentVal == "ক" -> TealSoft
                                                    currentVal == "খ" -> AmberBg
                                                    currentVal == "গ" -> RoseDanger.copy(alpha = 0.1f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                                val badgeFg = when (currentVal) {
                                                    "ক" -> EmeraldGrade
                                                    "খ" -> AmberNotice
                                                    "গ" -> RoseDanger
                                                    else -> SlateMuted
                                                }

                                                val cellMenuKey = "${s.id}__${col.xKey}"
                                                var holdProgress by remember(s.id, col.xKey) { mutableFloatStateOf(0f) }
                                                var isHolding by remember(s.id, col.xKey) { mutableStateOf(false) }
                                                val latestCanEdit by rememberUpdatedState(colEditable)
                                                val latestHasPerm by rememberUpdatedState(hasPerm)
                                                val latestBatchSelect by rememberUpdatedState(traitBatchSelectMode)
                                                val latestToggleBatchRow by rememberUpdatedState {
                                                    selectedTraitStudentIds = if (s.id in selectedTraitStudentIds) {
                                                        selectedTraitStudentIds - s.id
                                                    } else {
                                                        selectedTraitStudentIds + s.id
                                                    }
                                                }
                                                val latestOpenMenu by rememberUpdatedState {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    activeTraitMenuCellKey = cellMenuKey
                                                }

                                                Box(
                                                    Modifier
                                                        .width(col.width)
                                                        .fillMaxHeight()
                                                        .background(if (hasPerm) badgeBg else SlateBg)
                                                        .pointerInput(s.id, col.xKey) {
                                                            coroutineScope {
                                                                val holdScope = this
                                                                awaitEachGesture {
                                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                                    if (latestBatchSelect && latestHasPerm) {
                                                                        val up = waitForUpOrCancellation()
                                                                        if (up != null) {
                                                                            latestToggleBatchRow()
                                                                        }
                                                                        return@awaitEachGesture
                                                                    }
                                                                    if (!latestCanEdit) {
                                                                        val up = waitForUpOrCancellation()
                                                                        if (up != null) {
                                                                            onShowMessage(
                                                                                if (!latestHasPerm) "গুণাবলি সম্পাদনার অনুমতি নেই"
                                                                                else "পরিবর্তন করতে উপরের 'এডিট' বা 'ব্যাচ সিলেক্ট' চাপুন"
                                                                            )
                                                                        }
                                                                        return@awaitEachGesture
                                                                    }

                                                                    val startPos = down.position
                                                                    val startTime = System.currentTimeMillis()
                                                                    var completed = false
                                                                    var movedAway = false
                                                                    isHolding = true
                                                                    holdProgress = 0f

                                                                    val holdDurationMs = 450L
                                                                    val timerJob = holdScope.launch {
                                                                        while (isActive) {
                                                                            val elapsed = System.currentTimeMillis() - startTime
                                                                            holdProgress = (elapsed.toFloat() / holdDurationMs).coerceIn(0f, 1f)
                                                                            if (elapsed >= holdDurationMs) {
                                                                                completed = true
                                                                                isHolding = false
                                                                                holdProgress = 0f
                                                                                latestOpenMenu()
                                                                                break
                                                                            }
                                                                            delay(16L)
                                                                        }
                                                                    }

                                                                    try {
                                                                        while (!completed) {
                                                                            val event = awaitPointerEvent()
                                                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                                            if (change == null || !change.pressed || change.isConsumed) {
                                                                                break
                                                                            }
                                                                            if ((change.position - startPos).getDistance() > viewConfiguration.touchSlop) {
                                                                                movedAway = true
                                                                                break
                                                                            }
                                                                        }
                                                                    } finally {
                                                                        timerJob.cancel()
                                                                        val heldDuration = System.currentTimeMillis() - startTime
                                                                        isHolding = false
                                                                        holdProgress = 0f
                                                                        if (!completed && !movedAway && heldDuration < holdDurationMs) {
                                                                            onShowMessage("বিকল্প খুলতে ০.৫ সেকেন্ড চেপে ধরুন")
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isHolding && holdProgress > 0f) {
                                                        Box(
                                                            Modifier
                                                                .align(Alignment.CenterStart)
                                                                .fillMaxHeight()
                                                                .fillMaxWidth(holdProgress)
                                                                .background(TealPrimary.copy(alpha = 0.22f))
                                                        )
                                                        Box(
                                                            Modifier
                                                                .align(Alignment.BottomStart)
                                                                .height(3.dp)
                                                                .fillMaxWidth(holdProgress)
                                                                .background(TealPrimary)
                                                        )
                                                    }
                                                    if (isHolding) {
                                                        Text(
                                                            "ধরুন...",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = TealPrimary
                                                        )
                                                    } else {
                                                        Text(
                                                            currentVal.ifEmpty { "—" },
                                                            fontSize = 13.sp,
                                                            fontWeight = if (currentVal.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                                                            color = badgeFg
                                                        )
                                                    }

                                                    DropdownMenu(
                                                        expanded = activeTraitMenuCellKey == cellMenuKey,
                                                        onDismissRequest = { activeTraitMenuCellKey = null }
                                                    ) {
                                                        listOf(
                                                            Triple("ক", "ক · সর্বোত্তম", EmeraldGrade),
                                                            Triple("খ", "খ · উত্তম", AmberNotice),
                                                            Triple("গ", "গ · অগ্রগতি প্রয়োজন", RoseDanger)
                                                        ).forEach { (optVal, optLabel, optColor) ->
                                                            DropdownMenuItem(
                                                                modifier = Modifier.background(if (currentVal == optVal) TealContainer.copy(alpha = 0.7f) else Color.Transparent),
                                                                text = {
                                                                    Text(
                                                                        optLabel,
                                                                        fontSize = 13.sp,
                                                                        fontWeight = if (currentVal == optVal) FontWeight.Bold else FontWeight.Medium,
                                                                        color = optColor
                                                                    )
                                                                },
                                                                trailingIcon = if (currentVal == optVal) {
                                                                    {
                                                                        Icon(
                                                                            Icons.Rounded.Check,
                                                                            contentDescription = null,
                                                                            tint = optColor,
                                                                            modifier = Modifier.size(16.dp)
                                                                        )
                                                                    }
                                                                } else null,
                                                                onClick = {
                                                                    activeTraitMenuCellKey = null
                                                                    onPatchStudentField(s.id, "x.${col.xKey}", optVal)
                                                                }
                                                            )
                                                        }
                                                        HorizontalDivider()
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    "ফাঁকা (মুছুন)",
                                                                    fontSize = 12.5.sp,
                                                                    color = SlateMuted
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                Icon(
                                                                    Icons.Rounded.DeleteOutline,
                                                                    contentDescription = null,
                                                                    tint = SlateMuted,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            },
                                                            onClick = {
                                                                activeTraitMenuCellKey = null
                                                                onPatchStudentField(s.id, "x.${col.xKey}", null)
                                                            }
                                                        )
                                                    }
                                                }
                                                Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                                            } else {
                                            val effTerm = col.markTerm ?: term
                                            val cellAbsComp = if (col.markCompKey == "WR") "WR" else "CONT"
                                            val cellIsAbsent = col.isMark && col.markSubKey != null && col.markCompKey != null &&
                                                s.isCompAbsent(col.markSubKey, effTerm, cellAbsComp)

                                            val initialVal = remember(
                                                mode,
                                                s.id,
                                                s.m,
                                                s.x,
                                                s.guardian,
                                                s.mobile,
                                                s.village,
                                                s.union,
                                                s.post,
                                                s.upazila,
                                                s.district,
                                                s.religion,
                                                col.key,
                                                effTerm,
                                                useBnDigits,
                                                cellIsAbsent,
                                                isEditMode,
                                                precision,
                                                settings
                                            ) {
                                                when {
                                                    col.isMark && col.markSubKey != null && col.markCompKey != null -> {
                                                        resolveSheetMarkCellDisplay(
                                                            student = s,
                                                            subKey = col.markSubKey,
                                                            compKey = col.markCompKey,
                                                            term = effTerm,
                                                            settings = settings,
                                                            isEditMode = isEditMode,
                                                            useBnDigits = useBnDigits,
                                                            precision = precision
                                                        )
                                                    }
                                                    col.xKey != null -> {
                                                        val rawX = s.x[col.xKey].orEmpty()
                                                        if (col.isNumeric && rawX.isNotBlank()) fmtSheetDigits(rawX) else rawX
                                                    }
                                                    col.infoFieldKey != null -> resolveSheetInfoCellValue(s, col.infoFieldKey, settings)
                                                    else -> ""
                                                }
                                            }
                                            var isFocused by remember(mode, s.id, col.key, effTerm) { mutableStateOf(false) }
                                            var draft by remember(mode, s.id, col.key, effTerm) { mutableStateOf(initialVal) }

                                            LaunchedEffect(initialVal, isFocused, colEditable) {
                                                if (!isFocused || !colEditable) {
                                                    draft = initialVal
                                                }
                                            }

                                            val draftIsAbsent = col.isMark && isAbsentToken(draft)
                                            val parsedNum = if (col.isNumeric && col.infoFieldKey != "mobile" && !draftIsAbsent) {
                                                if (col.isMark) parseMarkNumberOrNull(draft) else fromBn(draft.trim()).toDoubleOrNull()
                                            } else null
                                            val invalid = col.isNumeric && col.infoFieldKey != "mobile" && !draftIsAbsent && draft.isNotBlank() &&
                                                (parsedNum == null || parsedNum < 0 || parsedNum > col.max)

                                            fun toggleCellAbsent() {
                                                if (!hasPerm || !col.isMark || col.markSubKey == null || col.markCompKey == null) return
                                                val aKey = absKey(col.markSubKey, effTerm, cellAbsComp)
                                                if (cellIsAbsent) {
                                                    onPatchStudentField(s.id, "x.$aKey", null)
                                                } else {
                                                    onPatchStudentField(s.id, "x.$aKey", "1")
                                                    if (cellAbsComp == "WR") {
                                                        val k = mk(col.markSubKey, effTerm, "WR")
                                                        if (s.m.containsKey(k)) onPatchStudentField(s.id, "m.$k", null)
                                                    } else {
                                                        listOf("TB", "ACT", "LANG", "CT", "CONT", "TOTAL").forEach { comp ->
                                                            val ck = mk(col.markSubKey, effTerm, comp)
                                                            if (s.m.containsKey(ck)) onPatchStudentField(s.id, "m.$ck", null)
                                                        }
                                                    }
                                                }
                                            }

                                            fun commitDraft(text: String) {
                                                if (!hasPerm) return
                                                val rawTrimmed = text.trim()
                                                if (rawTrimmed == initialVal.trim()) return
                                                val clean = fromBn(rawTrimmed)
                                                if (col.isMark && col.markSubKey != null && col.markCompKey != null) {
                                                    val k = mk(col.markSubKey, effTerm, col.markCompKey)
                                                    val aKey = absKey(col.markSubKey, effTerm, cellAbsComp)
                                                    val subDef = subjectsFor(s.cls, s.religion, settings).find { it.key == col.markSubKey }
                                                    if (isAbsentToken(rawTrimmed)) {
                                                        if (!cellIsAbsent) {
                                                            onPatchStudentField(s.id, "x.$aKey", "1")
                                                        }
                                                        if (cellAbsComp == "WR") {
                                                            if (s.m.containsKey(k)) onPatchStudentField(s.id, "m.$k", null)
                                                        } else {
                                                            listOf("TB", "ACT", "LANG", "CT", "CONT", "TOTAL").forEach { comp ->
                                                                val ck = mk(col.markSubKey, effTerm, comp)
                                                                if (s.m.containsKey(ck)) onPatchStudentField(s.id, "m.$ck", null)
                                                            }
                                                        }
                                                    } else if (clean.isEmpty()) {
                                                        if (cellIsAbsent) {
                                                            onPatchStudentField(s.id, "x.$aKey", null)
                                                        }
                                                        if (s.m.containsKey(k)) {
                                                            onPatchStudentField(s.id, "m.$k", null)
                                                        }
                                                        if (col.markCompKey == "CONT") {
                                                            listOf("TB", "ACT", "LANG", "CT", "TOTAL").forEach { comp ->
                                                                val ck = mk(col.markSubKey, effTerm, comp)
                                                                if (s.m.containsKey(ck)) onPatchStudentField(s.id, "m.$ck", null)
                                                            }
                                                        }
                                                    } else {
                                                        val parsed = parseMarkNumberOrNull(rawTrimmed)
                                                        if (parsed == null) {
                                                            onShowMessage("মিশ্র ভগ্নাংশ বা দশমিক \"$rawTrimmed\" পার্স করা যায়নি — অনুগ্রহ করে চেক করুন")
                                                        } else if (parsed !in 0.0..col.max.toDouble()) {
                                                            onShowMessage("নম্বর ০ থেকে ${fmtSheetDigits(col.max.toString())} এর মধ্যে হতে হবে — অনুগ্রহ করে চেক করুন")
                                                        } else {
                                                            if (cellIsAbsent) {
                                                                onPatchStudentField(s.id, "x.$aKey", null)
                                                            }
                                                            val currentShown = s.m[k] ?: if (col.markCompKey == "CONT" && subDef != null) {
                                                                resolveContinuousRawTotalOrNull(s, subDef, effTerm)
                                                            } else null
                                                            val isChanged = currentShown == null || kotlin.math.abs(currentShown - parsed) > 1e-9
                                                            if (isChanged || cellIsAbsent) {
                                                                onPatchStudentField(s.id, "m.$k", parsed)
                                                                if (col.markCompKey == "CONT") {
                                                                    listOf("TB", "ACT", "LANG", "CT", "TOTAL").forEach { comp ->
                                                                        val ck = mk(col.markSubKey, effTerm, comp)
                                                                        if (s.m.containsKey(ck)) onPatchStudentField(s.id, "m.$ck", null)
                                                                    }
                                                                } else if (col.markCompKey in listOf("TB", "ACT", "LANG", "CT")) {
                                                                    val contK = mk(col.markSubKey, effTerm, "CONT")
                                                                    if (s.m.containsKey(contK)) onPatchStudentField(s.id, "m.$contK", null)
                                                                    val totK = mk(col.markSubKey, effTerm, "TOTAL")
                                                                    if (s.m.containsKey(totK)) onPatchStudentField(s.id, "m.$totK", null)
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else if (col.xKey != null) {
                                                    val rawTrim = text.trim()
                                                    if (rawTrim.isEmpty()) {
                                                        if (s.x.containsKey(col.xKey)) {
                                                            onPatchStudentField(s.id, "x.${col.xKey}", null)
                                                        }
                                                    } else if (col.isNumeric) {
                                                        clean.toIntOrNull()?.let { iv ->
                                                            if (iv in 0..col.max && s.x[col.xKey] != iv.toString()) {
                                                                onPatchStudentField(s.id, "x.${col.xKey}", iv.toString())
                                                            }
                                                        }
                                                    } else if (s.x[col.xKey] != rawTrim) {
                                                        onPatchStudentField(s.id, "x.${col.xKey}", rawTrim)
                                                    }
                                                } else if (col.infoFieldKey != null) {
                                                    val v = text.trim()
                                                    when (col.infoFieldKey) {
                                                        "guardian" -> {
                                                            val prevFather = StudentProfileHelper.resolveFatherName(s, settings)
                                                            if (v != prevFather) {
                                                                onPatchStudentField(s.id, "guardian", v)
                                                                if (v.isEmpty() && s.x.containsKey(X_KEY_FATHER)) {
                                                                    onPatchStudentField(s.id, "x.$X_KEY_FATHER", null)
                                                                }
                                                            }
                                                        }
                                                        "mother" -> {
                                                            val prevMother = StudentProfileHelper.resolveMotherName(s, settings)
                                                            if (v != prevMother) {
                                                                val mKey = StudentProfileHelper.resolveMotherWriteKey(s, settings)
                                                                onPatchStudentField(s.id, "x.$mKey", v.ifEmpty { null })
                                                            }
                                                        }
                                                        "dob" -> {
                                                            val prevDob = StudentProfileHelper.resolveDob(s, settings)
                                                            if (v != prevDob) {
                                                                val dKey = StudentProfileHelper.resolveDobWriteKey(s, settings)
                                                                onPatchStudentField(s.id, "x.$dKey", v.ifEmpty { null })
                                                            }
                                                        }
                                                        "email" -> {
                                                            val prevEmail = StudentProfileHelper.resolveEmail(s, settings)
                                                            if (v != prevEmail) {
                                                                val eKey = StudentProfileHelper.resolveEmailWriteKey(s, settings)
                                                                onPatchStudentField(s.id, "x.$eKey", v.ifEmpty { null })
                                                            }
                                                        }
                                                        "mobile" -> if (v != s.mobile) onPatchStudentField(s.id, "mobile", v)
                                                        "village" -> if (v != s.village) onPatchStudentField(s.id, "village", v)
                                                        "union" -> {
                                                            val prevUnion = s.union.ifBlank { s.x["UNION"].orEmpty() }
                                                            if (v != prevUnion) onPatchStudentField(s.id, "union", v)
                                                        }
                                                        "post" -> if (v != s.post) onPatchStudentField(s.id, "post", v)
                                                        "upazila" -> {
                                                            val safeUp = v.ifBlank { com.kgps.result.DEFAULT_UPAZILA }
                                                            if (safeUp != s.upazila) onPatchStudentField(s.id, "upazila", safeUp)
                                                        }
                                                        "district" -> {
                                                            val safeDist = v.ifBlank { com.kgps.result.DEFAULT_DISTRICT }
                                                            if (safeDist != s.district) onPatchStudentField(s.id, "district", safeDist)
                                                        }
                                                        "religion" -> {
                                                            val safeRel = v.ifBlank { s.religion }
                                                            if (safeRel != s.religion) onPatchStudentField(s.id, "religion", safeRel)
                                                        }
                                                    }
                                                }
                                            }

                                            val useAbsentTapHere = absentTapMode && colEditable && col.isMark
                                            Box(
                                                Modifier
                                                    .width(col.width)
                                                    .fillMaxHeight()
                                                    .background(
                                                        when {
                                                            cellIsAbsent -> RoseBg
                                                            invalid -> RoseDanger.copy(alpha = 0.08f)
                                                            isRowSelected -> TealContainer.copy(alpha = 0.7f)
                                                            !colEditable -> SlateBg
                                                            isFocused -> TealContainer.copy(alpha = 0.35f)
                                                            else -> MaterialTheme.colorScheme.surface
                                                        }
                                                    )
                                                    .then(
                                                        if (useAbsentTapHere) {
                                                            Modifier.clickable { toggleCellAbsent() }
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .padding(horizontal = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (useAbsentTapHere) {
                                                    Text(
                                                        text = if (cellIsAbsent) "A" else draft.ifEmpty { "—" },
                                                        fontSize = 13.sp,
                                                        fontWeight = if (cellIsAbsent) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (cellIsAbsent) RoseDanger else if (draft.isEmpty()) SlateOutline else SlateText,
                                                        textAlign = TextAlign.Center
                                                    )
                                                } else if (!colEditable) {
                                                    val displayText = initialVal.trim().ifEmpty { "—" }
                                                    Text(
                                                        text = displayText,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = if (cellIsAbsent) FontWeight.Bold else FontWeight.Medium,
                                                        color = when {
                                                            cellIsAbsent -> RoseDanger
                                                            initialVal.isBlank() -> SlateOutline
                                                            else -> SlateText
                                                        },
                                                        textAlign = if (col.isNumeric) TextAlign.Center else TextAlign.Start,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                } else {
                                                    BasicTextField(
                                                        value = draft,
                                                        onValueChange = { v ->
                                                            if (colEditable) {
                                                                draft = if (col.isMark && isAbsentToken(v)) {
                                                                    "A"
                                                                } else if (col.isNumeric && col.infoFieldKey != "mobile") {
                                                                    if (useBnDigits) bn(v) else fromBn(v)
                                                                } else {
                                                                    v
                                                                }
                                                            }
                                                        },
                                                        enabled = colEditable,
                                                        readOnly = !colEditable,
                                                        singleLine = true,
                                                        textStyle = TextStyle(
                                                            fontSize = 13.sp,
                                                            fontWeight = if (cellIsAbsent) FontWeight.Bold else FontWeight.Medium,
                                                            color = when {
                                                                cellIsAbsent -> RoseDanger
                                                                !colEditable -> SlateMuted
                                                                invalid -> RoseDanger
                                                                else -> SlateText
                                                            },
                                                            textAlign = if (col.isNumeric) TextAlign.Center else TextAlign.Start
                                                        ),
                                                        cursorBrush = SolidColor(TealPrimary),
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = if (col.isNumeric) KeyboardType.Decimal else KeyboardType.Text,
                                                            imeAction = ImeAction.Next
                                                        ),
                                                        keyboardActions = KeyboardActions(
                                                            onNext = {
                                                                commitDraft(draft)
                                                                moveFocusFrom(rIdx, cIdx)
                                                            }
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .focusRequester(focusMatrix[rIdx][cIdx])
                                                            .onFocusChanged { fs ->
                                                                if (isFocused && !fs.isFocused) commitDraft(draft)
                                                                isFocused = fs.isFocused
                                                            }
                                                    )
                                                    if (draft.isEmpty() && !isFocused) {
                                                        Text("—", fontSize = 12.sp, color = SlateOutline)
                                                    }
                                                }
                                            }
                                            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
                                            val isThreeTermEndOfTermCol = mode == "three_term" && subForStudent != null && (
                                                ((activeSub?.written ?: 0) > 0 && col.markCompKey == "WR") ||
                                                    ((activeSub?.written ?: 0) == 0 && col.markCompKey == "CONT")
                                                )
                                            if (isThreeTermEndOfTermCol && subForStudent != null) {
                                                val hasTermSub = s.hasSub(subForStudent, effTerm)
                                                val tScore = s.total(subForStudent, effTerm, precision)
                                                val subAbs = s.isSubFullyAbsent(subForStudent, effTerm)
                                                val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(
                                                    cls = s.cls,
                                                    subKey = subForStudent.key,
                                                    rules = settings.resultRules,
                                                    settings = settings
                                                )
                                                val subFailed = hasTermSub && ResultRulesEngine.isSubjectTermDisplayFailed(
                                                    student = s,
                                                    sub = subForStudent,
                                                    term = effTerm,
                                                    rules = settings.resultRules,
                                                    settings = settings
                                                )
                                                val rawTotText = when {
                                                    !hasTermSub -> "—"
                                                    subAbs -> "A"
                                                    else -> fmtSheetNum(tScore)
                                                }
                                                val displayTotText = if (!hasTermSub) {
                                                    "—"
                                                } else {
                                                    ResultRulesEngine.formatTermTotalCell(
                                                        rawValueText = rawTotText,
                                                        failed = subFailed,
                                                        rules = settings.resultRules
                                                    )
                                                }
                                                val showFailHighlight = hasTermSub && subFailed && settings.resultRules.showFailIndicator
                                                SheetComputedCell(
                                                    text = displayTotText,
                                                    bg = when {
                                                        !hasTermSub -> SlateBg
                                                        showFailHighlight || (subAbs && showAbsAsFail) -> RoseBg
                                                        else -> TealContainer.copy(alpha = 0.25f)
                                                    },
                                                    fg = when {
                                                        !hasTermSub -> SlateMuted
                                                        showFailHighlight || (subAbs && showAbsAsFail) -> RoseDanger
                                                        else -> TealPrimary
                                                    },
                                                    bold = hasTermSub,
                                                    width = 76.dp
                                                )
                                            }
                                            val attPresTerm = if (mode == "three_term_attendance") {
                                                col.xKey?.removePrefix("PRES_")?.toIntOrNull()
                                            } else null
                                            if (attPresTerm != null) {
                                                ThreeTermAttendanceStudentTermRateCell(
                                                    student = s,
                                                    term = attPresTerm,
                                                    isRowSelected = isRowSelected,
                                                    formatDigits = { fmtSheetDigits(it) }
                                                )
                                            }
                                            }
                                            }
                                        }

                                        if (mode == "subject" && subForStudent != null) {
                                            val hasTermSub = s.hasSub(subForStudent, term)
                                            val hasCont = hasStudentSubjectContinuousData(s, subForStudent, term)
                                            val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(
                                                cls = s.cls,
                                                subKey = subForStudent.key,
                                                rules = settings.resultRules,
                                                settings = settings
                                            )
                                            if (!renderedContCell) {
                                                val cScore = s.cont(subForStudent, term, precision)
                                                val contAbs = s.isCompAbsent(subForStudent.key, term, "CONT")
                                                SheetComputedCell(
                                                    text = when {
                                                        !hasCont -> "—"
                                                        contAbs -> "A"
                                                        else -> fmtSheetNum(cScore)
                                                    },
                                                    bg = if (contAbs && showAbsAsFail) RoseBg else SlateBg,
                                                    fg = if (contAbs && showAbsAsFail) RoseDanger else SlateMuted,
                                                    bold = contAbs && showAbsAsFail
                                                )
                                            }
                                            val tScore = s.total(subForStudent, term, precision)
                                            val subAbs = s.isSubFullyAbsent(subForStudent, term)
                                            val subFailed = hasTermSub && ResultRulesEngine.isSubjectTermDisplayFailed(
                                                student = s,
                                                sub = subForStudent,
                                                term = term,
                                                rules = settings.resultRules,
                                                settings = settings
                                            )
                                            val rawTotText = when {
                                                !hasTermSub -> "—"
                                                subAbs -> "A"
                                                else -> fmtSheetNum(tScore)
                                            }
                                            val displayTotText = if (!hasTermSub) {
                                                "—"
                                            } else {
                                                ResultRulesEngine.formatTermTotalCell(
                                                    rawValueText = rawTotText,
                                                    failed = subFailed,
                                                    rules = settings.resultRules
                                                )
                                            }
                                            val showFailHighlight = hasTermSub && subFailed && settings.resultRules.showFailIndicator
                                            val grade = if (!hasTermSub) "—" else gradeOf((tScore / subForStudent.max.toDouble()) * 100.0)
                                            SheetComputedCell(
                                                text = displayTotText,
                                                bg = when {
                                                    !hasTermSub -> SlateBg
                                                    showFailHighlight || (subAbs && showAbsAsFail) -> RoseBg
                                                    else -> TealContainer.copy(alpha = 0.25f)
                                                },
                                                fg = when {
                                                    !hasTermSub -> SlateMuted
                                                    showFailHighlight || (subAbs && showAbsAsFail) -> RoseDanger
                                                    else -> TealPrimary
                                                },
                                                bold = hasTermSub
                                            )
                                            SheetComputedCell(
                                                text = grade,
                                                bg = SlateBg,
                                                fg = if (!hasTermSub) SlateMuted else if (showFailHighlight) RoseDanger else TealPrimary,
                                                bold = hasTermSub
                                            )
                                        } else if (mode == "sub_cont_detail" && subForStudent != null) {
                                            val cScore = s.cont(subForStudent, term, precision)
                                            val contAbs = s.isCompAbsent(subForStudent.key, term, "CONT")
                                            val hasCont = hasStudentSubjectContinuousData(s, subForStudent, term)
                                            SheetComputedCell(
                                                text = when {
                                                    !hasCont -> "—"
                                                    contAbs -> "A"
                                                    else -> fmtSheetNum(cScore)
                                                },
                                                bg = if (contAbs) RoseBg else if (hasCont) TealContainer.copy(alpha = 0.25f) else SlateBg,
                                                fg = if (contAbs) RoseDanger else if (hasCont) TealPrimary else SlateMuted,
                                                bold = hasCont,
                                                width = 82.dp
                                            )
                                        } else if (mode == "term_summary" && subForStudent != null) {
                                            val hasTermSub = s.hasSub(subForStudent, term)
                                            val showAbsAsFail = ResultRulesEngine.shouldShowAbsentAsFail(
                                                cls = s.cls,
                                                subKey = subForStudent.key,
                                                rules = settings.resultRules,
                                                settings = settings
                                            )
                                            val tScore = s.total(subForStudent, term, precision)
                                            val subAbs = s.isSubFullyAbsent(subForStudent, term)
                                            val subFailed = hasTermSub && ResultRulesEngine.isSubjectTermDisplayFailed(
                                                student = s,
                                                sub = subForStudent,
                                                term = term,
                                                rules = settings.resultRules,
                                                settings = settings
                                            )
                                            val rawTotText = when {
                                                !hasTermSub -> "—"
                                                subAbs -> "A"
                                                else -> fmtSheetNum(tScore)
                                            }
                                            val displayTotText = if (!hasTermSub) {
                                                "—"
                                            } else {
                                                ResultRulesEngine.formatTermTotalCell(
                                                    rawValueText = rawTotText,
                                                    failed = subFailed,
                                                    rules = settings.resultRules
                                                )
                                            }
                                            val showFailHighlight = hasTermSub && subFailed && settings.resultRules.showFailIndicator
                                            val grade = if (!hasTermSub) "—" else gradeOf((tScore / subForStudent.max.toDouble()) * 100.0)
                                            SheetComputedCell(
                                                text = displayTotText,
                                                bg = when {
                                                    !hasTermSub -> SlateBg
                                                    showFailHighlight || (subAbs && showAbsAsFail) -> RoseBg
                                                    else -> TealContainer.copy(alpha = 0.25f)
                                                },
                                                fg = when {
                                                    !hasTermSub -> SlateMuted
                                                    showFailHighlight || (subAbs && showAbsAsFail) -> RoseDanger
                                                    else -> TealPrimary
                                                },
                                                bold = hasTermSub,
                                                width = 80.dp
                                            )
                                            SheetComputedCell(
                                                text = grade,
                                                bg = SlateBg,
                                                fg = if (!hasTermSub) SlateMuted else if (showFailHighlight) RoseDanger else TealPrimary,
                                                bold = hasTermSub,
                                                width = 62.dp
                                            )
                                        } else if (isAllSubjectsSheetMode(mode) && (permissions.allSubjects || permissions.canViewOtherSubjects)) {
                                            val studentSubs = subjectsFor(s.cls, s.religion, settings).filter { it.key in visibleSubKeys }
                                            var termObtained = 0.0
                                            var termMax = 0
                                            var termHasAny = false
                                            var termFailCount = 0
                                            studentSubs.forEach { stSub ->
                                                if (s.hasSub(stSub, term)) {
                                                    termHasAny = true
                                                    termObtained += s.total(stSub, term, precision)
                                                    termMax += stSub.max
                                                    if (ResultRulesEngine.isSubjectTermDisplayFailed(s, stSub, term, settings.resultRules, settings)) {
                                                        termFailCount++
                                                    }
                                                }
                                            }
                                            val pctText = if (termHasAny && termMax > 0) "${fmtSheetNum((termObtained / termMax.toDouble()) * 100.0)}%" else "—"
                                            val hasFail = termFailCount > 0
                                            SheetComputedCell(
                                                text = if (termHasAny) fmtSheetNum(termObtained) else "—",
                                                bg = if (!termHasAny) SlateBg else if (hasFail) RoseBg else TealSoft,
                                                fg = if (!termHasAny) SlateMuted else if (hasFail) RoseDanger else TealDark,
                                                bold = termHasAny,
                                                width = 68.dp
                                            )
                                            SheetComputedCell(
                                                text = pctText,
                                                bg = if (!termHasAny) SlateBg else if (hasFail) RoseBg else TealContainer.copy(alpha = 0.25f),
                                                fg = if (!termHasAny) SlateMuted else if (hasFail) RoseDanger else TealPrimary,
                                                bold = termHasAny,
                                                width = 62.dp
                                            )
                                            if (mode == "all_total" || mode == "all_full_tab") {
                                                SheetComputedCell(
                                                    text = if (!termHasAny) "—" else fmtSheetDigits(termFailCount.toString()),
                                                    bg = when {
                                                        !termHasAny -> SlateBg
                                                        hasFail -> RoseBg
                                                        else -> EmeraldSoft
                                                    },
                                                    fg = when {
                                                        !termHasAny -> SlateMuted
                                                        hasFail -> RoseDanger
                                                        else -> EmeraldGrade
                                                    },
                                                    bold = termHasAny,
                                                    width = 50.dp
                                                )
                                            }
                                        } else if (mode == "attendance") {
                                            val dVal = s.x["DAYS_$term"]?.let { fromBn(it).toDoubleOrNull() }
                                            val pVal = s.x["PRES_$term"]?.let { fromBn(it).toDoubleOrNull() }
                                            val pctStr = if (dVal != null && pVal != null && dVal > 0) "${fmtSheetNum((pVal / dVal) * 100)}%" else "—"
                                            SheetComputedCell(
                                                pctStr,
                                                if (isRowSelected) TealContainer else TealContainer.copy(alpha = 0.25f),
                                                if (isRowSelected) TealDark else TealPrimary,
                                                bold = true
                                            )
                                        } else if (mode == "three_term_attendance") {
                                            ThreeTermAttendanceStudentSummaryCells(
                                                student = s,
                                                isRowSelected = isRowSelected,
                                                formatDigits = { fmtSheetDigits(it) }
                                            )
                                        }
                                        }
                                    }
                                }
                                HorizontalDivider(color = SlateOutline)
                            }
                        }
                        if (mode == "attendance" || mode == "three_term_attendance") {
                            item(key = "att_class_footer_${mode}_${activeCls}_${term}") {
                                AttendanceClassFooterRow(
                                    mode = mode,
                                    term = term,
                                    summary = activeClassAttendanceSummary,
                                    hScroll = hScroll,
                                    formatDigits = { fmtSheetDigits(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        // Single-row floating bottom bar: প্রান্তিক · শ্রেণি · বিষয় (সব বিষয়সহ) · প্রিসেট
        val studentCountByClass = remember(students) { students.groupingBy { it.cls }.eachCount() }

        AnimatedVisibility(
            visible = floatingBarVisible,
            enter = slideInVertically(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(180)
            ) { it } + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            BulkSheetSingleRowBottomBar(
                mode = mode,
                term = term,
                activeCls = activeCls,
                allowedClasses = allowedClasses,
                studentCountByClass = studentCountByClass,
                activeSub = activeSub,
                visibleSubs = visibleSubs,
                subKey = subKey,
                availablePresets = availablePresets,
                permissions = permissions,
                settings = settings,
                formatDigits = { fmtSheetDigits(it) },
                termMenuOpen = termMenuOpen,
                classMenuOpen = classMenuOpen,
                subjectMenuOpen = subjectMenuOpen,
                presetMenuOpen = modeMenuOpen,
                onTermMenuChange = { termMenuOpen = it },
                onClassMenuChange = { classMenuOpen = it },
                onSubjectMenuChange = { subjectMenuOpen = it },
                onPresetMenuChange = { modeMenuOpen = it },
                onSelectTerm = { t -> focusManager.clearFocus(force = true); onChangeTerm(t) },
                onSelectClass = { c -> focusManager.clearFocus(force = true); onSelectClass(c) },
                onSelectSubKey = { sk -> focusManager.clearFocus(force = true); onChangeSubKey(sk) },
                onSelectMode = { m -> focusManager.clearFocus(force = true); onChangeMode(m) }
            )
        }
    }

    if (valueFilterDialogOpen && availableValueMetrics.isNotEmpty()) {
        BulkSheetValueRangeDialog(
            initialState = valueFilter,
            availableMetrics = availableValueMetrics,
            isAttendanceMode = isAttendanceSheetMode(mode),
            useBnDigits = useBnDigits,
            formatDigits = { fmtSheetDigits(it) },
            onDismiss = { valueFilterDialogOpen = false },
            onApply = { updated ->
                valueFilter = updated
                valueFilterDialogOpen = false
            }
        )
    }

    remarkPickerStudent?.let { targetStudent ->
        TeacherRemarkPickerDialog(
            student = targetStudent,
            term = term,
            currentRemark = targetStudent.x["REM_$term"].orEmpty(),
            onSelect = { chosen ->
                onPatchStudentField(targetStudent.id, "x.REM_$term", chosen)
                remarkPickerStudent = null
            },
            onDismiss = { remarkPickerStudent = null },
            rules = settings.resultRules,
            settings = settings
        )
    }
}

@Composable
private fun BulkRemarksPanel(
    classStudents: List<Student>,
    term: Int,
    canEdit: Boolean,
    rules: ResultEvaluationRules,
    settings: Settings,
    listState: LazyListState = rememberLazyListState(),
    onApplySingle: (studentId: String, remark: String) -> Unit,
    onOpenPicker: (Student) -> Unit,
    onBatchFillAllWithData: () -> Unit,
    onOpenStudent: (Student) -> Unit
) {
    val filledCount = remember(classStudents, term) {
        classStudents.count { !it.x["REM_$term"].isNullOrBlank() }
    }
    val emptyReadyCount = remember(classStudents, term, rules, settings) {
        classStudents.count { st ->
            st.x["REM_$term"].isNullOrBlank() &&
                TeacherRemarkEngine.autoPrefillIfApplicable(st, term, rules, settings) != null
        }
    }
    var askBatchAutoGenerate by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Surface(color = SlateSurfaceVariant) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${termNameBn(term)} · মন্তব্য সম্পন্ন: ${bn(filledCount.toString())}/${bn(classStudents.size.toString())} জন",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    if (canEdit) {
                        Surface(
                            onClick = { askBatchAutoGenerate = true },
                            shape = RoundedCornerShape(7.dp),
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            modifier = Modifier.testTag("sheet_remarks_reset_all_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "সব শিক্ষার্থীর জন্য অটো মন্তব্য তৈরি করুন",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = SlateOutline)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, top = 10.dp, end = 10.dp, bottom = 76.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(classStudents, key = { _, s -> s.id }) { _, student ->
                val currentRem = student.x["REM_$term"]?.trim().orEmpty()
                val profile = remember(student, term, rules, settings) {
                    TeacherRemarkEngine.analyzeProfile(student, term, rules, settings)
                }
                val rankedOptions = remember(student, term, rules, settings) {
                    TeacherRemarkEngine.getRankedAlternatives(student, term, rules = rules, settings = settings)
                }
                val topOpt = rankedOptions.firstOrNull()
                val isUsingTop = topOpt != null && currentRem == topOpt.text.trim()

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (currentRem.isNotEmpty()) TealContainer else SlateOutline
                    ),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenStudent(student) }
                                    .padding(vertical = 2.dp)
                            ) {
                                Surface(
                                    color = TealSoft,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        bn(student.roll.toString()),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealPrimary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    student.name.ifBlank { "নামহীন শিক্ষার্থী" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                color = when {
                                    isUsingTop -> TealSoft
                                    currentRem.isNotEmpty() -> SlateSurfaceVariant
                                    else -> AmberBg
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = when {
                                        isUsingTop -> "সেরা অটো ম্যাচ"
                                        currentRem.isNotEmpty() -> "নির্বাচিত"
                                        else -> "অপেক্ষমান"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        isUsingTop -> TealDark
                                        currentRem.isNotEmpty() -> SlateText
                                        else -> AmberNotice
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        StudentRemarkContextSummary(profile = profile)

                        if (currentRem.isNotEmpty()) {
                            val curWc = CommentGenerator.countWords(currentRem)
                            val curOver = curWc > CommentGenerator.MAX_WORDS
                            Surface(
                                color = SlateBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (curOver) RoseDanger else SlateOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = currentRem,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = SlateText
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Text(
                                            text = "${bn(curWc.toString())}/${bn(CommentGenerator.MAX_WORDS.toString())} শব্দ",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (curOver) RoseDanger else SlateMuted
                                        )
                                    }
                                }
                            }
                        } else if (topOpt != null) {
                            Surface(
                                color = TealSoft.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, TealContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        if (profile.hasAnyData) "অটো প্রস্তাবনা (সেরা ম্যাচ):" else "সাধারণ প্রস্তাবনা (তথ্য দিলে আরও নির্ভুল হবে):",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealPrimary
                                    )
                                    Text(
                                        text = topOpt.text,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = SlateText
                                    )
                                }
                            }
                        }

                        if (canEdit) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (topOpt != null && currentRem != topOpt.text.trim()) {
                                    Surface(
                                        onClick = { onApplySingle(student.id, topOpt.text) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = TealPrimary,
                                        modifier = Modifier.testTag("sheet_remark_apply_top_${student.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                if (currentRem.isEmpty()) "ব্যবহার করুন" else "সেরা অটো",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                if (rankedOptions.size > 1) {
                                    Surface(
                                        onClick = {
                                            val curIdx = rankedOptions.indexOfFirst { it.text.trim() == currentRem }
                                            val pool = rankedOptions.size.coerceAtMost(8)
                                            val nextIdx = if (curIdx < 0) 0 else (curIdx + 1) % pool
                                            onApplySingle(student.id, rankedOptions[nextIdx].text)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = SlateSurfaceVariant,
                                        border = BorderStroke(1.dp, SlateOutline),
                                        modifier = Modifier.testTag("sheet_remark_next_${student.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                tint = SlateText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                "অন্য বিকল্প",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { onOpenPicker(student) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = TealSoft,
                                    border = BorderStroke(1.dp, TealContainer),
                                    modifier = Modifier.testTag("sheet_remark_all_${student.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Tune,
                                            contentDescription = null,
                                            tint = TealPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            "সব বিকল্প (${bn(rankedOptions.size.toString())})",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (askBatchAutoGenerate) {
        AlertDialog(
            onDismissRequest = { askBatchAutoGenerate = false },
            title = { Text("অটো মন্তব্য তৈরি করবেন?") },
            text = {
                Text(
                    buildString {
                        append("${termNameBn(term)}-এ যে ${bn(emptyReadyCount.toString())} জন শিক্ষার্থীর মন্তব্য এখনো খালি আছে ও নম্বর/উপস্থিতি দেওয়া আছে, তাদের জন্য অটো মন্তব্য তৈরি হবে।\n\n")
                        append("আগে থেকে থাকা বা ম্যানুয়ালি এডিট করা ${bn(filledCount.toString())}টি মন্তব্য অপরিবর্তিত থাকবে।")
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        askBatchAutoGenerate = false
                        onBatchFillAllWithData()
                    },
                    enabled = emptyReadyCount > 0,
                    modifier = Modifier.testTag("sheet_remarks_confirm_batch_btn")
                ) {
                    Text("তৈরি করুন (${bn(emptyReadyCount.toString())} জন)")
                }
            },
            dismissButton = {
                TextButton(onClick = { askBatchAutoGenerate = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
internal fun SheetComputedHeader(
    label: String,
    subLabel: String = "",
    width: Dp = 74.dp,
    height: Dp = 50.dp
) {
    Column(
        Modifier.width(width).height(height).padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Text(
            label,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = SlateText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subLabel.isNotBlank()) {
            Text(
                subLabel,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    Box(Modifier.width(1.dp).height(height).background(SlateOutline))
}

@Composable
internal fun SheetComputedCell(
    text: String,
    bg: Color,
    fg: Color,
    bold: Boolean = false,
    width: Dp = 74.dp
) {
    Box(Modifier.width(width).fillMaxHeight().background(bg), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = fg)
    }
    Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
}

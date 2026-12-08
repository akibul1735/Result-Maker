@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BlankBottomCodeStyle
import com.kgps.result.BlankColAlign
import com.kgps.result.BlankColFill
import com.kgps.result.BlankHeaderSplitMode
import com.kgps.result.BlankNumeralStyle
import com.kgps.result.BlankRollNameMode
import com.kgps.result.BlankSheetCatalog
import com.kgps.result.BlankSheetColumn
import com.kgps.result.BlankSheetConfig
import com.kgps.result.BlankSheetOrientation
import com.kgps.result.BlankSheetPlanner
import com.kgps.result.BlankSheetPreset
import com.kgps.result.BlankSheetRow
import com.kgps.result.BlankSheetRowFitMode
import com.kgps.result.BlankSubjectOption
import com.kgps.result.SavedBlankSheetPreset
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.fromBn
import com.kgps.result.termNameBn
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun BlankSheetUnifiedSettingsPanel(
    config: BlankSheetConfig,
    students: List<Student>,
    settings: Settings,
    allowedClasses: List<Int>,
    countByClass: Map<Int, Int>,
    isThreeTermMarks: Boolean,
    hasThreeTermTotal: Boolean,
    isThreeTermTraits: Boolean,
    isClassLevelTraitsOnly: Boolean,
    selectedSubjectLabel: String,
    selectedTermLabel: String,
    sharedWorkingDaysTerms: List<Int>,
    commonWorkingDays: Map<Int, String>,
    savedCustomPresets: List<SavedBlankSheetPreset> = emptyList(),
    activeCustomPresetId: String? = null,
    onSelectSavedPreset: (SavedBlankSheetPreset) -> Unit = {},
    onSaveOrUpdateCustomPreset: (SavedBlankSheetPreset) -> Unit = {},
    onDeleteSavedPreset: (String) -> Unit = {},
    onClearActiveSavedPreset: () -> Unit = {},
    onUpdateConfig: (BlankSheetConfig) -> Unit,
    onResetPageIndex: () -> Unit,
    onRequestReset: () -> Unit
) {
    var showMoreOptions by remember { mutableStateOf(false) }
    val allCount = countByClass.values.sum()
    val activeClasses = remember(config.selectedClasses, allowedClasses) {
        config.selectedClasses.filter { it in allowedClasses }.distinct()
    }
    val isAllMode = activeClasses.isEmpty() && config.selectedClass == null
    val selectedSet = remember(activeClasses, config.selectedClass, isAllMode) {
        when {
            isAllMode -> emptySet()
            activeClasses.isNotEmpty() -> activeClasses.toSet()
            config.selectedClass != null -> setOf(config.selectedClass)
            else -> emptySet()
        }
    }

    val moreSummary = buildString {
        append(config.numeralStyle.shortLabelBn)
        if (config.extraBlankRowsPerClass > 0) {
            append(" · +${bn(config.extraBlankRowsPerClass.toString())} সারি")
        }
        append(" · ")
        append(if (config.includeQrCode || config.includeBarcode) "QR চালু" else "QR বন্ধ")
        append(" · ")
        append(if (config.autoFillRollAndName) "অটো-ফিল" else "ফাঁকা")
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // 1. Single-row horizontal swipeable Multi-Class chips
        BlankSheetClassSwipeRow(
            config = config,
            settings = settings,
            allowedClasses = allowedClasses,
            countByClass = countByClass,
            allCount = allCount,
            isAllMode = isAllMode,
            selectedSet = selectedSet,
            onUpdateConfig = onUpdateConfig,
            onResetPageIndex = onResetPageIndex
        )

        // 2. Subject & Term side-by-side
        BlankSheetSubjectTermRow(
            config = config,
            isThreeTermMarks = isThreeTermMarks,
            hasThreeTermTotal = hasThreeTermTotal,
            isThreeTermTraits = isThreeTermTraits,
            isClassLevelTraitsOnly = isClassLevelTraitsOnly,
            selectedSubjectLabel = selectedSubjectLabel,
            selectedTermLabel = selectedTermLabel,
            onUpdateConfig = onUpdateConfig,
            onResetPageIndex = onResetPageIndex
        )

        // 3. Paper Orientation + Row Mode / Count (compact)
        BlankSheetPaperAndRowsCompact(
            config = config,
            students = students,
            settings = settings,
            allowedClasses = allowedClasses,
            onUpdateConfig = onUpdateConfig,
            onResetPageIndex = onResetPageIndex
        )

        // 4. Form Presets + Active Column Order/Width/Sub-column (each on 1 swipeable row)
        BlankSheetPresetsAndColumnsCompact(
            config = config,
            isThreeTermMarks = isThreeTermMarks,
            hasThreeTermTotal = hasThreeTermTotal,
            selectedSubjectLabel = selectedSubjectLabel,
            savedCustomPresets = savedCustomPresets,
            activeCustomPresetId = activeCustomPresetId,
            onSelectSavedPreset = onSelectSavedPreset,
            onSaveOrUpdateCustomPreset = onSaveOrUpdateCustomPreset,
            onDeleteSavedPreset = onDeleteSavedPreset,
            onClearActiveSavedPreset = onClearActiveSavedPreset,
            onUpdateConfig = onUpdateConfig,
            onResetPageIndex = onResetPageIndex
        )

        // 5. "More" toggle button for less-frequently used settings
        Surface(
            onClick = { showMoreOptions = !showMoreOptions },
            color = if (showMoreOptions) TealSoft else SlateBg.copy(alpha = 0.75f),
            border = BorderStroke(
                1.dp,
                if (showMoreOptions) TealPrimary.copy(alpha = 0.45f) else SlateOutline
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .testTag("blank_more_options_btn")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = TealDark,
                    modifier = Modifier.size(15.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "আরও অপশন (More)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    if (!showMoreOptions) {
                        Text(
                            text = moreSummary,
                            fontSize = 9.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = if (showMoreOptions) "কম" else "খুলুন",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark
                )
                Icon(
                    imageVector = if (showMoreOptions) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = if (showMoreOptions) "কম দেখুন" else "আরও অপশন দেখুন",
                    tint = TealDark,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 6. Collapsible Secondary / Less-Used Options
        AnimatedVisibility(visible = showMoreOptions) {
            Surface(
                color = SlateBg.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.fillMaxWidth().testTag("blank_more_options_container")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    BlankSheetMoreOptionsSection(
                        config = config,
                        sharedWorkingDaysTerms = sharedWorkingDaysTerms,
                        commonWorkingDays = commonWorkingDays,
                        onUpdateConfig = onUpdateConfig,
                        onResetPageIndex = onResetPageIndex,
                        onRequestReset = onRequestReset
                    )
                }
            }
        }
    }
}

@Composable
private fun BlankSheetClassSwipeRow(
    config: BlankSheetConfig,
    settings: Settings,
    allowedClasses: List<Int>,
    countByClass: Map<Int, Int>,
    allCount: Int,
    isAllMode: Boolean,
    selectedSet: Set<Int>,
    onUpdateConfig: (BlankSheetConfig) -> Unit,
    onResetPageIndex: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "শ্রেণি:",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted,
            modifier = Modifier.padding(end = 2.dp)
        )
        Surface(
            onClick = {
                onUpdateConfig(config.copy(selectedClass = null, selectedClasses = emptyList()))
                onResetPageIndex()
            },
            color = if (isAllMode) TealPrimary else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (isAllMode) TealPrimary else SlateOutline),
            shape = RoundedCornerShape(7.dp),
            modifier = Modifier.heightIn(min = 28.dp).testTag("blank_class_all_chip")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    "সব (${bn(allCount.toString())})",
                    fontSize = 10.sp,
                    fontWeight = if (isAllMode) FontWeight.Bold else FontWeight.Medium,
                    color = if (isAllMode) Color.White else SlateText,
                    maxLines = 1
                )
            }
        }
        allowedClasses.forEach { c ->
            val isSel = c in selectedSet
            val cnt = countByClass[c] ?: 0
            Surface(
                onClick = {
                    val toggled = if (isSel) selectedSet - c else selectedSet + c
                    val ordered = allowedClasses.filter { it in toggled }
                    if (ordered.isEmpty()) {
                        onUpdateConfig(config.copy(selectedClass = null, selectedClasses = emptyList()))
                    } else {
                        onUpdateConfig(
                            config.copy(
                                selectedClass = ordered.first(),
                                selectedClasses = ordered
                            )
                        )
                    }
                    onResetPageIndex()
                },
                color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier.heightIn(min = 28.dp).testTag("blank_class_chip_$c")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        "${classShortBn(c, settings)} (${bn(cnt.toString())})",
                        fontSize = 10.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) Color.White else SlateText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private const val BLANK_TRAITS_MODE_KEY = "__TRAITS_MODE__"
private const val BLANK_THREE_TERM_SENTINEL = -2
private const val BLANK_NO_TERM_SENTINEL = -3

@Composable
private fun BlankSheetSubjectTermRow(
    config: BlankSheetConfig,
    isThreeTermMarks: Boolean,
    hasThreeTermTotal: Boolean,
    isThreeTermTraits: Boolean,
    isClassLevelTraitsOnly: Boolean,
    selectedSubjectLabel: String,
    selectedTermLabel: String,
    onUpdateConfig: (BlankSheetConfig) -> Unit,
    onResetPageIndex: () -> Unit
) {
    val traitsOption = remember { BlankSubjectOption(BLANK_TRAITS_MODE_KEY, "উপস্থিতি ও গুণাবলি") }
    val subjectPickerOptions = remember(traitsOption) {
        BlankSheetCatalog.SUBJECT_OPTIONS + traitsOption
    }
    val selectedSubjectOption = remember(isClassLevelTraitsOnly, config.subjectKey, traitsOption) {
        if (isClassLevelTraitsOnly) {
            traitsOption
        } else {
            BlankSheetCatalog.SUBJECT_OPTIONS.find { it.key == config.subjectKey }
                ?: BlankSheetCatalog.SUBJECT_OPTIONS.last()
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        AdmitCompactPickerBox(
            label = if (isClassLevelTraitsOnly) "ধরন / বিষয়" else "বিষয়",
            valueText = selectedSubjectLabel,
            options = subjectPickerOptions,
            selectedValue = selectedSubjectOption,
            optionLabel = { it.labelBn },
            onSelect = { opt ->
                if (opt.key == BLANK_TRAITS_MODE_KEY) {
                    if (!isClassLevelTraitsOnly) {
                        val targetPreset = if (isThreeTermMarks) {
                            BlankSheetPreset.THREE_TERM_ATTENDANCE_TRAITS
                        } else {
                            BlankSheetPreset.SINGLE_TERM_ATTENDANCE_TRAITS
                        }
                        val cols = BlankSheetCatalog.presetColumns(targetPreset)
                        val nextOri = if (cols.size >= 9) BlankSheetOrientation.LANDSCAPE else BlankSheetOrientation.PORTRAIT
                        onUpdateConfig(config.copy(columns = cols, orientation = nextOri, hideTermInHeader = false))
                        onResetPageIndex()
                    }
                } else {
                    if (isClassLevelTraitsOnly) {
                        val targetPreset = if (isThreeTermTraits) {
                            BlankSheetPreset.THREE_TERM_MARKS
                        } else {
                            BlankSheetPreset.FULL_MARKS
                        }
                        val cols = BlankSheetCatalog.presetColumns(targetPreset)
                        val nextOri = if (cols.size >= 9) BlankSheetOrientation.LANDSCAPE else BlankSheetOrientation.PORTRAIT
                        onUpdateConfig(
                            config.copy(
                                subjectKey = opt.key,
                                columns = cols,
                                orientation = nextOri
                            )
                        )
                    } else {
                        onUpdateConfig(config.copy(subjectKey = opt.key))
                    }
                    onResetPageIndex()
                }
            },
            modifier = Modifier.weight(1.1f),
            testTag = "blank_subject_dropdown"
        )

        val termOptions = listOf(
            BLANK_THREE_TERM_SENTINEL to "৩ প্রান্তিক (একসাথে)",
            1 to termNameBn(1),
            2 to termNameBn(2),
            3 to termNameBn(3),
            0 to "চূড়ান্ত মূল্যায়ন",
            -1 to "কাস্টম শিরোনাম",
            BLANK_NO_TERM_SENTINEL to "প্রান্তিক ছাড়া (লুকান)"
        )
        val activeTermSelection = when {
            isThreeTermMarks || isThreeTermTraits -> BLANK_THREE_TERM_SENTINEL
            config.hideTermInHeader -> BLANK_NO_TERM_SENTINEL
            else -> config.term
        }
        AdmitCompactPickerBox(
            label = "প্রান্তিক / পরীক্ষা",
            valueText = selectedTermLabel,
            options = termOptions.map { it.first },
            selectedValue = activeTermSelection,
            optionLabel = { tVal -> termOptions.find { it.first == tVal }?.second ?: "" },
            onSelect = { tVal ->
                when (tVal) {
                    BLANK_THREE_TERM_SENTINEL -> {
                        if (!isThreeTermMarks && !isThreeTermTraits) {
                            val cols = if (isClassLevelTraitsOnly) {
                                BlankSheetCatalog.presetColumns(BlankSheetPreset.THREE_TERM_ATTENDANCE_TRAITS)
                            } else {
                                BlankSheetCatalog.threeTermMarksColumns(hasThreeTermTotal)
                            }
                            val nextOri = if (cols.size >= 9) BlankSheetOrientation.LANDSCAPE else BlankSheetOrientation.PORTRAIT
                            onUpdateConfig(config.copy(columns = cols, orientation = nextOri, hideTermInHeader = false))
                            onResetPageIndex()
                        }
                    }
                    BLANK_NO_TERM_SENTINEL -> {
                        when {
                            isThreeTermTraits -> {
                                val cols = BlankSheetCatalog.presetColumns(BlankSheetPreset.SINGLE_TERM_ATTENDANCE_TRAITS)
                                onUpdateConfig(
                                    config.copy(
                                        term = -1,
                                        hideTermInHeader = true,
                                        columns = cols,
                                        orientation = BlankSheetOrientation.PORTRAIT
                                    )
                                )
                                onResetPageIndex()
                            }
                            isThreeTermMarks -> {
                                val cols = BlankSheetCatalog.presetColumns(BlankSheetPreset.FULL_MARKS)
                                onUpdateConfig(
                                    config.copy(
                                        term = -1,
                                        hideTermInHeader = true,
                                        columns = cols,
                                        orientation = BlankSheetOrientation.LANDSCAPE
                                    )
                                )
                                onResetPageIndex()
                            }
                            else -> {
                                onUpdateConfig(config.copy(term = -1, hideTermInHeader = true))
                            }
                        }
                    }
                    else -> {
                        when {
                            isThreeTermTraits -> {
                                val cols = BlankSheetCatalog.presetColumns(BlankSheetPreset.SINGLE_TERM_ATTENDANCE_TRAITS)
                                onUpdateConfig(
                                    config.copy(
                                        term = tVal,
                                        hideTermInHeader = false,
                                        columns = cols,
                                        orientation = BlankSheetOrientation.PORTRAIT
                                    )
                                )
                                onResetPageIndex()
                            }
                            isThreeTermMarks -> {
                                val cols = BlankSheetCatalog.presetColumns(BlankSheetPreset.FULL_MARKS)
                                onUpdateConfig(
                                    config.copy(
                                        term = tVal,
                                        hideTermInHeader = false,
                                        columns = cols,
                                        orientation = BlankSheetOrientation.LANDSCAPE
                                    )
                                )
                                onResetPageIndex()
                            }
                            else -> {
                                onUpdateConfig(config.copy(term = tVal, hideTermInHeader = false))
                            }
                        }
                    }
                }
            },
            enabled = true,
            modifier = Modifier.weight(0.95f),
            testTag = "blank_term_dropdown"
        )
    }

    val showCustomSubject = !isClassLevelTraitsOnly && config.subjectKey == null
    val showCustomTerm = !isThreeTermMarks && !isThreeTermTraits && !config.hideTermInHeader && config.term == -1
    if (showCustomSubject || showCustomTerm) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showCustomSubject) {
                AdmitCompactTextInput(
                    label = "কাস্টম বিষয়",
                    value = config.customSubjectTitle,
                    onValueChange = { onUpdateConfig(config.copy(customSubjectTitle = it)) },
                    placeholder = if (BlankSheetCatalog.isMonthlyAttendanceActive(config.columns)) "যেমন: মাসিক উপস্থিতি" else "ফাঁকা = শূন্যস্থান",
                    modifier = Modifier.weight(1f).testTag("blank_custom_subject_input")
                )
            }
            if (showCustomTerm) {
                AdmitCompactTextInput(
                    label = "পরীক্ষার শিরোনাম",
                    value = config.customTermTitle,
                    onValueChange = { onUpdateConfig(config.copy(customTermTitle = it)) },
                    placeholder = "যেমন: মাসিক",
                    modifier = Modifier.weight(1f).testTag("blank_custom_term_input")
                )
            }
        }
    }
}

@Composable
private fun BlankSheetPaperAndRowsCompact(
    config: BlankSheetConfig,
    students: List<Student>,
    settings: Settings,
    allowedClasses: List<Int>,
    onUpdateConfig: (BlankSheetConfig) -> Unit,
    onResetPageIndex: () -> Unit
) {
    var rowsMenuOpen by remember { mutableStateOf(false) }
    var customPageFitMenuOpen by remember { mutableStateOf(false) }
    var openClassFitMenuFor by remember { mutableStateOf<Int?>(null) }

    val activeFitClasses = remember(config.selectedClasses, config.selectedClass, allowedClasses, students) {
        when {
            config.selectedClasses.isNotEmpty() -> config.resolvedClasses(allowedClasses)
            config.selectedClass != null -> listOf(config.selectedClass)
            else -> allowedClasses.filter { cls -> students.any { it.cls == cls } }.ifEmpty { allowedClasses }
        }
    }
    val singleClassTarget = config.primarySelectedClass
    val currentFitCount = remember(config.autoFitPageCount, config.autoFitPagesByClass, singleClassTarget) {
        if (singleClassTarget != null) {
            config.effectiveAutoFitPagesFor(singleClassTarget)
        } else {
            config.autoFitPageCount.coerceIn(1, 20)
        }
    }
    var customPageFitOpen by remember(currentFitCount) {
        mutableStateOf(currentFitCount > 3)
    }

    val previewSplitHint = remember(config, students, settings, activeFitClasses, currentFitCount) {
        if (config.rowFitMode != BlankSheetRowFitMode.AUTO_FIT_PAGES) return@remember null
        val selCls = config.primarySelectedClass
        when {
            activeFitClasses.size > 1 -> {
                val hasOverrides = activeFitClasses.map { config.effectiveAutoFitPagesFor(it) }.distinct().size > 1
                if (hasOverrides) {
                    val details = activeFitClasses.joinToString(", ") { cls ->
                        val p = config.effectiveAutoFitPagesFor(cls)
                        val totalRows = students.count { it.cls == cls } + config.extraBlankRowsPerClass.coerceIn(0, 20)
                        if (totalRows <= 0) {
                            "${classShortBn(cls, settings)}:${bn(p.toString())}প"
                        } else {
                            val dummy = List(totalRows) { BlankSheetRow("", "", true) }
                            val (_, chunks) = BlankSheetPlanner.partitionBalancedPages(dummy, p, fillRemaining = false)
                            val perPage = chunks.joinToString("+") { bn(it.size.toString()) }
                            "${classShortBn(cls, settings)}(${bn(p.toString())}প·$perPage)"
                        }
                    }
                    "ভিন্ন পেজ: $details"
                } else {
                    val scopeLabel = if (config.selectedClasses.size > 1) {
                        "নির্বাচিত ${bn(activeFitClasses.size.toString())} শ্রেণির প্রতিটি"
                    } else {
                        "সব শ্রেণির প্রতিটি সমানভাবে"
                    }
                    "$scopeLabel ${bn(currentFitCount.toString())} পেজে ভাগ"
                }
            }
            selCls == null ->
                "সব শ্রেণির প্রতিটি সমানভাবে ${bn(currentFitCount.toString())} পেজে ভাগ"
            else -> {
                val stuCount = students.count { it.cls == selCls }
                val totalRows = stuCount + config.extraBlankRowsPerClass.coerceIn(0, 20)
                if (totalRows <= 0) {
                    "${classShortBn(selCls, settings)}: ${bn(currentFitCount.toString())} পেজে ফাঁকা ফর্ম"
                } else {
                    val dummyRows = List(totalRows) { BlankSheetRow("", "", true) }
                    val (_, chunks) = BlankSheetPlanner.partitionBalancedPages(
                        rows = dummyRows,
                        targetPages = currentFitCount,
                        fillRemaining = false
                    )
                    val breakdown = chunks.joinToString("+") { bn(it.size.toString()) }
                    val densityWarn = if (chunks.any { it.size > 45 }) " (ঘন সারি)" else ""
                    "${classShortBn(selCls, settings)}: ${bn(totalRows.toString())} সারি → $breakdown/পেজ$densityWarn"
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AdmitSegmentedOptionBar(
            items = listOf(
                BlankSheetOrientation.PORTRAIT to "খাড়া A4",
                BlankSheetOrientation.LANDSCAPE to "আড়াআড়ি"
            ),
            selected = config.orientation,
            onSelect = { onUpdateConfig(config.copy(orientation = it)) },
            modifier = Modifier.weight(0.95f),
            tagPrefix = "blank_ori"
        )
        AdmitSegmentedOptionBar(
            items = BlankSheetRowFitMode.entries.map {
                it to if (it == BlankSheetRowFitMode.FIXED_ROWS) "নির্দিষ্ট সারি" else "অটোফিট"
            },
            selected = config.rowFitMode,
            onSelect = { mode ->
                onUpdateConfig(config.copy(rowFitMode = mode))
                onResetPageIndex()
            },
            modifier = Modifier.weight(1.05f),
            tagPrefix = "blank_row_mode"
        )
    }

    if (config.rowFitMode == BlankSheetRowFitMode.FIXED_ROWS) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    "প্রতি পেজে সারি",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = SlateText,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = {
                        onUpdateConfig(
                            config.copy(rowsPerPage = (config.rowsPerPage - 1).coerceAtLeast(5))
                        )
                        onResetPageIndex()
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.size(30.dp).testTag("blank_rows_dec_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "কমান", modifier = Modifier.size(15.dp), tint = SlateText)
                    }
                }
                Box {
                    Surface(
                        onClick = { rowsMenuOpen = true },
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .padding(horizontal = 5.dp)
                            .height(30.dp)
                            .testTag("blank_rows_value_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                "${bn(config.rowsPerPage.toString())} জন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = rowsMenuOpen,
                        onDismissRequest = { rowsMenuOpen = false }
                    ) {
                        listOf(10, 15, 20, 25, 30, 35, 40, 45, 50).forEach { count ->
                            val isSel = config.rowsPerPage == count
                            DropdownMenuItem(
                                modifier = Modifier.background(if (isSel) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "প্রতি পেজে ${bn(count.toString())} জন",
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) TealDark else SlateText
                                    )
                                },
                                onClick = {
                                    rowsMenuOpen = false
                                    onUpdateConfig(config.copy(rowsPerPage = count))
                                    onResetPageIndex()
                                }
                            )
                        }
                    }
                }
                Surface(
                    onClick = {
                        onUpdateConfig(
                            config.copy(rowsPerPage = (config.rowsPerPage + 1).coerceAtMost(50))
                        )
                        onResetPageIndex()
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.size(30.dp).testTag("blank_rows_inc_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", modifier = Modifier.size(15.dp), tint = SlateText)
                    }
                }
            }
        }
    } else {
        fun applyDefaultOrSingleFitCount(nextCount: Int) {
            val clean = nextCount.coerceIn(1, 20)
            val updatedOverrides = if (singleClassTarget != null) {
                config.autoFitPagesByClass - singleClassTarget
            } else {
                config.autoFitPagesByClass
            }
            onUpdateConfig(
                config.copy(
                    autoFitPageCount = clean,
                    autoFitPagesByClass = updatedOverrides
                )
            )
            onResetPageIndex()
        }

        val isCustomSelected = customPageFitOpen || currentFitCount > 3
        val selectedFitChip = if (isCustomSelected) -1 else currentFitCount
        AdmitSegmentedOptionBar(
            items = listOf(
                1 to "১ পেজ",
                2 to "২ পেজ",
                3 to "৩ পেজ",
                -1 to if (currentFitCount > 3) "কাস্টম (${bn(currentFitCount.toString())})" else "কাস্টম"
            ),
            selected = selectedFitChip,
            onSelect = { pagesTarget ->
                if (pagesTarget == -1) {
                    customPageFitOpen = true
                    if (currentFitCount <= 3) {
                        applyDefaultOrSingleFitCount(4)
                    } else {
                        onResetPageIndex()
                    }
                } else {
                    customPageFitOpen = false
                    applyDefaultOrSingleFitCount(pagesTarget)
                }
            },
            useLightActivePill = true,
            tagPrefix = "blank_autofit_pages"
        )
        if (isCustomSelected) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("blank_autofit_custom_box")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "কাস্টম পেজ ফিট",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { applyDefaultOrSingleFitCount(currentFitCount - 1) },
                        shape = RoundedCornerShape(6.dp),
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.size(30.dp).testTag("blank_autofit_custom_dec_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Remove, contentDescription = "পেজ কমান", modifier = Modifier.size(15.dp), tint = SlateText)
                        }
                    }
                    Box {
                        Surface(
                            onClick = { customPageFitMenuOpen = true },
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .padding(horizontal = 5.dp)
                                .height(30.dp)
                                .testTag("blank_autofit_custom_value_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    "${bn(currentFitCount.toString())} পেজ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = customPageFitMenuOpen,
                            onDismissRequest = { customPageFitMenuOpen = false }
                        ) {
                            listOf(1, 2, 3, 4, 5, 6, 8, 10, 12, 15, 20).forEach { count ->
                                val isSel = currentFitCount == count
                                DropdownMenuItem(
                                    modifier = Modifier.background(if (isSel) TealContainer else Color.Transparent),
                                    text = {
                                        Text(
                                            "${bn(count.toString())} পেজে ফিট",
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) TealDark else SlateText
                                        )
                                    },
                                    onClick = {
                                        customPageFitMenuOpen = false
                                        customPageFitOpen = count > 3
                                        applyDefaultOrSingleFitCount(count)
                                    }
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { applyDefaultOrSingleFitCount(currentFitCount + 1) },
                        shape = RoundedCornerShape(6.dp),
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.size(30.dp).testTag("blank_autofit_custom_inc_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "পেজ বাড়ান", modifier = Modifier.size(15.dp), tint = SlateText)
                        }
                    }
                }
            }
        }
        if (activeFitClasses.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ভিন্ন পেজ:",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateMuted,
                    modifier = Modifier.padding(end = 2.dp)
                )
                Surface(
                    onClick = {
                        val (baseCount, overrides) = BlankSheetPlanner.suggestAutoFitPagesByClass(
                            students = students,
                            config = config,
                            activeClasses = activeFitClasses
                        )
                        customPageFitOpen = baseCount > 3
                        onUpdateConfig(
                            config.copy(
                                autoFitPageCount = baseCount,
                                autoFitPagesByClass = overrides
                            )
                        )
                        onResetPageIndex()
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.heightIn(min = 26.dp).testTag("blank_autofit_smart_per_class_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "প্রতি শ্রেণিতে স্মার্ট পেজ ফিট",
                            tint = TealDark,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            "স্মার্ট ফিট",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            maxLines = 1
                        )
                    }
                }
                activeFitClasses.forEach { cls ->
                    val effPages = config.effectiveAutoFitPagesFor(cls)
                    val isOverridden = cls in config.autoFitPagesByClass &&
                        config.autoFitPagesByClass[cls] != config.autoFitPageCount.coerceIn(1, 20)
                    Box {
                        Surface(
                            onClick = { openClassFitMenuFor = cls },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOverridden) TealPrimary else SlateBg,
                            border = BorderStroke(1.dp, if (isOverridden) TealPrimary else SlateOutline),
                            modifier = Modifier.heightIn(min = 26.dp).testTag("blank_class_fit_chip_$cls")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 6.dp, top = 3.dp, end = 3.dp, bottom = 3.dp)
                            ) {
                                Text(
                                    "${classShortBn(cls, settings)}·${bn(effPages.toString())}প",
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isOverridden) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isOverridden) Color.White else SlateText,
                                    maxLines = 1
                                )
                                Icon(
                                    Icons.Rounded.ArrowDropDown,
                                    contentDescription = "${classShortBn(cls, settings)} পেজ নির্বাচন",
                                    tint = if (isOverridden) Color.White else SlateMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = openClassFitMenuFor == cls,
                            onDismissRequest = { openClassFitMenuFor = null }
                        ) {
                            val totalRows = students.count { it.cls == cls } + config.extraBlankRowsPerClass.coerceIn(0, 20)
                            val defPages = config.autoFitPageCount.coerceIn(1, 20)
                            DropdownMenuItem(
                                modifier = Modifier.background(if (cls !in config.autoFitPagesByClass) TealContainer else Color.Transparent),
                                text = {
                                    Text(
                                        "${classShortBn(cls, settings)}: ডিফল্ট (${bn(defPages.toString())} পেজ)",
                                        fontWeight = if (cls !in config.autoFitPagesByClass) FontWeight.Bold else FontWeight.Normal,
                                        color = if (cls !in config.autoFitPagesByClass) TealDark else SlateText
                                    )
                                },
                                onClick = {
                                    openClassFitMenuFor = null
                                    onUpdateConfig(config.copy(autoFitPagesByClass = config.autoFitPagesByClass - cls))
                                    onResetPageIndex()
                                }
                            )
                            HorizontalDivider()
                            listOf(1, 2, 3, 4, 5, 6, 8, 10).forEach { p ->
                                val isSel = effPages == p && cls in config.autoFitPagesByClass
                                val breakdown = if (totalRows > 0) {
                                    val dummy = List(totalRows) { BlankSheetRow("", "", true) }
                                    val (_, chunks) = BlankSheetPlanner.partitionBalancedPages(dummy, p, fillRemaining = false)
                                    " (${chunks.joinToString("+") { bn(it.size.toString()) }})"
                                } else {
                                    ""
                                }
                                DropdownMenuItem(
                                    modifier = Modifier.background(if (isSel) TealContainer else Color.Transparent),
                                    text = {
                                        Text(
                                            "${bn(p.toString())} পেজ$breakdown",
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) TealDark else SlateText
                                        )
                                    },
                                    onClick = {
                                        openClassFitMenuFor = null
                                        val nextMap = if (p == defPages) {
                                            config.autoFitPagesByClass - cls
                                        } else {
                                            config.autoFitPagesByClass + (cls to p)
                                        }
                                        onUpdateConfig(config.copy(autoFitPagesByClass = nextMap))
                                        onResetPageIndex()
                                    }
                                )
                            }
                        }
                    }
                }
                if (config.autoFitPagesByClass.isNotEmpty()) {
                    Surface(
                        onClick = {
                            onUpdateConfig(config.copy(autoFitPagesByClass = emptyMap()))
                            onResetPageIndex()
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.heightIn(min = 26.dp).testTag("blank_autofit_clear_overrides_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.RestartAlt,
                                contentDescription = "সব শ্রেণি একই পেজ",
                                tint = SlateMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                "একই",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = SlateMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        previewSplitHint?.let { hint ->
            Text(
                text = hint,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TealSoft, RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp)
                    .testTag("blank_autofit_summary_badge")
            )
        }
    }
}

@Composable
private fun BlankSheetPresetsAndColumnsCompact(
    config: BlankSheetConfig,
    isThreeTermMarks: Boolean,
    hasThreeTermTotal: Boolean,
    selectedSubjectLabel: String,
    savedCustomPresets: List<SavedBlankSheetPreset>,
    activeCustomPresetId: String?,
    onSelectSavedPreset: (SavedBlankSheetPreset) -> Unit,
    onSaveOrUpdateCustomPreset: (SavedBlankSheetPreset) -> Unit,
    onDeleteSavedPreset: (String) -> Unit,
    onClearActiveSavedPreset: () -> Unit,
    onUpdateConfig: (BlankSheetConfig) -> Unit,
    onResetPageIndex: () -> Unit
) {
    var showCustomColumnInput by remember { mutableStateOf(false) }
    var customColText by remember { mutableStateOf("") }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var savePresetNameInput by remember { mutableStateOf("") }
    var editingPresetTarget by remember { mutableStateOf<SavedBlankSheetPreset?>(null) }
    var editingPresetIsDefault by remember { mutableStateOf(false) }
    var editingDefaultSourceName by remember { mutableStateOf("") }
    var editPresetNameInput by remember { mutableStateOf("") }
    var editPresetSubjectInput by remember { mutableStateOf("") }
    var editPresetOrientation by remember { mutableStateOf(BlankSheetOrientation.PORTRAIT) }
    var editPresetRollNameMode by remember { mutableStateOf(BlankRollNameMode.BOTH) }
    var editPresetHideTerm by remember { mutableStateOf(false) }
    var editPresetReplaceWithCurrent by remember { mutableStateOf(false) }

    var focusedColId by remember { mutableStateOf<String?>(null) }
    var subColTargetId by remember { mutableStateOf<String?>(null) }
    var groupTitleInput by remember { mutableStateOf("") }
    var firstSubTitleInput by remember { mutableStateOf("") }
    var newSubNamesInput by remember { mutableStateOf("") }
    var editColTargetId by remember { mutableStateOf<String?>(null) }
    var editTitleInput by remember { mutableStateOf("") }
    var editGroupInput by remember { mutableStateOf("") }
    var editSplitMode by remember { mutableStateOf(BlankHeaderSplitMode.NONE) }
    var editSplitParts by remember { mutableStateOf(listOf("", "")) }

    val focusedIndex = remember(config.columns, focusedColId) {
        config.columns.indexOfFirst { it.id == focusedColId }
    }
    val focusedCol = config.columns.getOrNull(focusedIndex)

    // Single-row swipeable Form Presets + Quick Save Preset button
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "ফর্ম:",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted,
            modifier = Modifier.padding(end = 2.dp)
        )
        Surface(
            onClick = {
                savePresetNameInput = when {
                    config.customSubjectTitle.isNotBlank() -> config.customSubjectTitle.trim()
                    BlankSheetCatalog.isMonthlyAttendanceActive(config.columns) -> "মাসিক উপস্থিতি (কাস্টম)"
                    BlankSheetCatalog.isCustomOnlyForm(config.columns) -> "আমার কাস্টম ফর্ম"
                    else -> "$selectedSubjectLabel (কাস্টম)"
                }
                showSavePresetDialog = true
            },
            shape = RoundedCornerShape(7.dp),
            color = TealSoft,
            border = BorderStroke(1.dp, TealPrimary),
            modifier = Modifier.heightIn(min = 28.dp).testTag("blank_save_custom_preset_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Rounded.BookmarkAdd,
                    contentDescription = "কাস্টম প্রিসেট সেভ",
                    tint = TealDark,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    "সেভ",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealDark,
                    maxLines = 1
                )
            }
        }
        val currentRollMode = remember(config.columns) {
            BlankSheetCatalog.rollNameMode(config.columns)
        }
        BlankSheetPreset.entries.forEach { preset ->
            val presetBaseIds = BlankSheetCatalog.withRollNameMode(
                BlankSheetCatalog.presetColumns(preset),
                currentRollMode
            ).map { it.id }
            val isExact = when (preset) {
                BlankSheetPreset.THREE_TERM_MARKS -> isThreeTermMarks
                BlankSheetPreset.THREE_TERM_ATTENDANCE_TRAITS ->
                    BlankSheetCatalog.isThreeTermAttendanceTraitsActive(config.columns) && !isThreeTermMarks
                BlankSheetPreset.MONTHLY_ATTENDANCE ->
                    BlankSheetCatalog.isMonthlyAttendanceActive(config.columns)
                BlankSheetPreset.CUSTOM_FORM ->
                    BlankSheetCatalog.isCustomOnlyForm(config.columns)
                else -> config.columns.map { it.id } == presetBaseIds ||
                    config.columns.map { it.id } == preset.columnIds
            }
            val isBuiltInActive = isExact && activeCustomPresetId == null
            Surface(
                onClick = {
                    val cols = BlankSheetCatalog.withRollNameMode(
                        BlankSheetCatalog.presetColumns(preset),
                        currentRollMode
                    )
                    val suggestedOri = if (cols.size >= 8) {
                        BlankSheetOrientation.LANDSCAPE
                    } else {
                        BlankSheetOrientation.PORTRAIT
                    }
                    val nextSubKey = if (
                        preset == BlankSheetPreset.MONTHLY_ATTENDANCE ||
                        preset == BlankSheetPreset.CUSTOM_FORM
                    ) {
                        null
                    } else {
                        config.subjectKey
                    }
                    onClearActiveSavedPreset()
                    onUpdateConfig(
                        config.copy(
                            columns = cols,
                            orientation = suggestedOri,
                            subjectKey = nextSubKey
                        )
                    )
                    focusedColId = if (preset == BlankSheetPreset.CUSTOM_FORM) {
                        cols.firstOrNull { it.isCustom }?.id
                    } else {
                        null
                    }
                    onResetPageIndex()
                },
                shape = RoundedCornerShape(7.dp),
                color = if (isBuiltInActive) TealPrimary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isBuiltInActive) TealPrimary else SlateOutline),
                modifier = Modifier.heightIn(min = 28.dp).testTag("blank_preset_${preset.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 7.dp, top = 3.dp, end = 4.dp, bottom = 3.dp)
                ) {
                    Text(
                        preset.labelBn,
                        fontSize = 10.sp,
                        fontWeight = if (isBuiltInActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isBuiltInActive) Color.White else SlateText,
                        maxLines = 1
                    )
                    Surface(
                        onClick = {
                            val baseCols = BlankSheetCatalog.withRollNameMode(
                                BlankSheetCatalog.presetColumns(preset),
                                currentRollMode
                            )
                            val suggestedOri = if (baseCols.size >= 8) {
                                BlankSheetOrientation.LANDSCAPE
                            } else {
                                BlankSheetOrientation.PORTRAIT
                            }
                            val baseSubKey = if (
                                preset == BlankSheetPreset.MONTHLY_ATTENDANCE ||
                                preset == BlankSheetPreset.CUSTOM_FORM
                            ) {
                                null
                            } else {
                                config.subjectKey
                            }
                            val baseCfg = config.copy(
                                selectedClass = null,
                                selectedClasses = emptyList(),
                                columns = baseCols,
                                orientation = suggestedOri,
                                subjectKey = baseSubKey
                            )
                            editingPresetIsDefault = true
                            editingDefaultSourceName = preset.labelBn
                            editingPresetTarget = SavedBlankSheetPreset(
                                id = "DEFAULT_${preset.name}",
                                nameBn = preset.labelBn,
                                config = baseCfg
                            )
                            editPresetNameInput = "${preset.labelBn} (কাস্টম)"
                            editPresetSubjectInput = baseCfg.customSubjectTitle
                            editPresetOrientation = baseCfg.orientation
                            editPresetRollNameMode = BlankSheetCatalog.rollNameMode(baseCfg.columns)
                            editPresetHideTerm = baseCfg.hideTermInHeader
                            editPresetReplaceWithCurrent = false
                        },
                        shape = RoundedCornerShape(5.dp),
                        color = if (isBuiltInActive) Color.White.copy(alpha = 0.22f) else TealSoft.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp).testTag("blank_preset_edit_${preset.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "${preset.labelBn} এডিট করে নতুন প্রিসেট সেভ",
                                tint = if (isBuiltInActive) Color.White else TealDark,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Saved User Custom Presets Row (Apply + Edit/Update/Delete)
    if (savedCustomPresets.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("blank_saved_presets_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "সেভড:",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark,
                modifier = Modifier.padding(end = 2.dp)
            )
            savedCustomPresets.forEach { preset ->
                val isActiveSaved = activeCustomPresetId == preset.id
                Surface(
                    onClick = {
                        onSelectSavedPreset(preset)
                        focusedColId = null
                    },
                    shape = RoundedCornerShape(7.dp),
                    color = if (isActiveSaved) TealDark else TealSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, if (isActiveSaved) TealDark else TealPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier.heightIn(min = 28.dp).testTag("blank_saved_preset_${preset.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 7.dp, top = 3.dp, end = 4.dp, bottom = 3.dp)
                    ) {
                        Text(
                            text = preset.nameBn,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActiveSaved) Color.White else TealDark,
                            maxLines = 1
                        )
                        Surface(
                            onClick = {
                                editingPresetIsDefault = false
                                editingDefaultSourceName = ""
                                editingPresetTarget = preset
                                editPresetNameInput = preset.nameBn
                                editPresetSubjectInput = preset.config.customSubjectTitle
                                editPresetOrientation = preset.config.orientation
                                editPresetRollNameMode = BlankSheetCatalog.rollNameMode(preset.config.columns)
                                editPresetHideTerm = preset.config.hideTermInHeader
                                editPresetReplaceWithCurrent = false
                            },
                            shape = RoundedCornerShape(5.dp),
                            color = if (isActiveSaved) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(22.dp).testTag("blank_saved_preset_edit_${preset.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "${preset.nameBn} প্রিসেট এডিট",
                                    tint = if (isActiveSaved) Color.White else TealDark,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Compact 1-row Roll / Name visibility mode selector
    val rollNameMode = remember(config.columns) { BlankSheetCatalog.rollNameMode(config.columns) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "রোল/নাম:",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted,
            modifier = Modifier.padding(end = 2.dp)
        )
        BlankRollNameMode.entries.forEach { mode ->
            val isSel = rollNameMode == mode
            Surface(
                onClick = {
                    val nextCols = BlankSheetCatalog.withRollNameMode(config.columns, mode)
                    if (nextCols.isNotEmpty()) {
                        onUpdateConfig(config.copy(columns = nextCols))
                        if (focusedColId in setOf("ROLL", "NAME") && nextCols.none { it.id == focusedColId }) {
                            focusedColId = null
                        }
                    }
                },
                shape = RoundedCornerShape(6.dp),
                color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                modifier = Modifier.heightIn(min = 26.dp).testTag("blank_roll_name_${mode.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        mode.labelBn,
                        fontSize = 9.5.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) Color.White else SlateText,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Compact 2-line Monthly Attendance & Split Working Days bar
    val isMonthlyAtt = remember(config.columns) {
        BlankSheetCatalog.isMonthlyAttendanceActive(config.columns)
    }
    if (isMonthlyAtt) {
        val activeMonths = remember(config.columns) {
            BlankSheetCatalog.activeMonthlyNumbers(config.columns)
        }
        val hasMonthlyTotal = remember(config.columns) {
            config.columns.any { it.id == BlankSheetCatalog.MONTHLY_TOTAL_ID }
        }
        val totalWd = remember(config.columns, config.monthlyWorkingDays) {
            BlankSheetCatalog.sumActiveMonthWorkingDays(config.columns, config.monthlyWorkingDays)
        }
        Surface(
            color = TealSoft.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, TealContainer),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("blank_monthly_att_bar")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "মাস:",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    (1..12).forEach { m ->
                        val isOn = m in activeMonths
                        Surface(
                            onClick = {
                                val nextCols = BlankSheetCatalog.toggleMonthlyColumn(config.columns, m)
                                onUpdateConfig(config.copy(columns = nextCols))
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOn) TealPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isOn) TealPrimary else SlateOutline),
                            modifier = Modifier.heightIn(min = 25.dp).testTag("blank_month_chip_$m")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1],
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isOn) Color.White else SlateText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val nextCols = BlankSheetCatalog.toggleMonthlyTotalColumn(config.columns, !hasMonthlyTotal)
                            onUpdateConfig(config.copy(columns = nextCols))
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = if (hasMonthlyTotal) TealDark else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (hasMonthlyTotal) TealDark else SlateOutline),
                        modifier = Modifier.heightIn(min = 25.dp).testTag("blank_month_total_toggle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                "মোট",
                                fontSize = 9.5.sp,
                                fontWeight = if (hasMonthlyTotal) FontWeight.Bold else FontWeight.Medium,
                                color = if (hasMonthlyTotal) Color.White else SlateText,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (activeMonths.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "কার্যদিবস:",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark
                        )
                        activeMonths.forEach { m ->
                            val rawVal = config.monthlyWorkingDays[m].orEmpty()
                            val dispVal = if (rawVal.isEmpty()) "" else BlankSheetCatalog.formatDigits(rawVal, config.numeralStyle)
                            AdmitCompactTextInput(
                                label = BlankSheetCatalog.MONTH_SHORT_NAMES_BN[m - 1],
                                value = dispVal,
                                onValueChange = { txt ->
                                    val clean = fromBn(txt).filter { it.isDigit() }.take(2)
                                    val nextMap = config.monthlyWorkingDays.toMutableMap()
                                    if (clean.isEmpty()) nextMap.remove(m) else nextMap[m] = clean
                                    onUpdateConfig(config.copy(monthlyWorkingDays = nextMap))
                                },
                                placeholder = "দিন",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.width(62.dp),
                                testTag = "blank_month_wd_$m"
                            )
                        }
                        if (totalWd != null) {
                            Surface(
                                color = TealPrimary,
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.testTag("blank_month_wd_total_badge")
                            ) {
                                Text(
                                    text = "মোট কা: ${BlankSheetCatalog.formatInt(totalWd, config.numeralStyle)} দিন",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isThreeTermMarks) {
        Surface(
            onClick = {
                val nextCols = BlankSheetCatalog.toggleThreeTermTotals(config.columns, !hasThreeTermTotal)
                onUpdateConfig(config.copy(columns = nextCols))
            },
            shape = RoundedCornerShape(7.dp),
            color = if (hasThreeTermTotal) TealSoft else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (hasThreeTermTotal) TealPrimary else SlateOutline),
            modifier = Modifier.fillMaxWidth().testTag("blank_3term_total_toggle")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Checkbox(
                    checked = hasThreeTermTotal,
                    onCheckedChange = { checked ->
                        val nextCols = BlankSheetCatalog.toggleThreeTermTotals(config.columns, checked)
                        onUpdateConfig(config.copy(columns = nextCols))
                    },
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    "প্রতি প্রান্তিকে ঐচ্ছিক 'মোট' কলাম যোগ করুন",
                    fontSize = 10.sp,
                    fontWeight = if (hasThreeTermTotal) FontWeight.Bold else FontWeight.Medium,
                    color = if (hasThreeTermTotal) TealDark else SlateText
                )
            }
        }
    }

    // Single-row swipeable Column Toggles (+ Custom Column)
    val pickerColumns = remember(config.columns) {
        BlankSheetCatalog.pickerColumnsFor(config.columns)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "কলাম:",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted,
            modifier = Modifier.padding(end = 2.dp)
        )
        pickerColumns.forEach { catalogCol ->
            val isAdded = config.columns.any { it.id == catalogCol.id }
            Surface(
                onClick = {
                    val updated = if (isAdded) {
                        if (config.columns.size > 1) config.columns.filterNot { it.id == catalogCol.id }
                        else config.columns
                    } else {
                        insertBlankColumnInOrder(config.columns, catalogCol)
                    }
                    onUpdateConfig(config.copy(columns = updated))
                    if (isAdded && focusedColId == catalogCol.id) focusedColId = null
                },
                shape = RoundedCornerShape(6.dp),
                color = if (isAdded) TealPrimary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isAdded) TealPrimary else SlateOutline),
                modifier = Modifier.heightIn(min = 27.dp).testTag("blank_col_toggle_${catalogCol.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    if (isAdded) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                    }
                    Text(
                        catalogCol.pickerLabelBn,
                        fontSize = 9.8.sp,
                        fontWeight = if (isAdded) FontWeight.Bold else FontWeight.Medium,
                        color = if (isAdded) Color.White else SlateText,
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            onClick = { showCustomColumnInput = !showCustomColumnInput },
            shape = RoundedCornerShape(6.dp),
            color = if (showCustomColumnInput) TealContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, TealPrimary),
            modifier = Modifier.heightIn(min = 27.dp).testTag("blank_toggle_custom_col_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                Text("কাস্টম", fontSize = 9.8.sp, fontWeight = FontWeight.Bold, color = TealPrimary, maxLines = 1)
            }
        }
    }

    AnimatedVisibility(visible = showCustomColumnInput) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AdmitCompactTextInput(
                label = "নতুন কলামের নাম",
                value = customColText,
                onValueChange = { customColText = it },
                placeholder = "যেমন: মৌখিক / স্বাক্ষর",
                modifier = Modifier.weight(1f).testTag("blank_custom_col_input")
            )
            Button(
                onClick = {
                    val clean = customColText.trim()
                    if (clean.isNotEmpty()) {
                        val newCol = BlankSheetCatalog.createCustomColumn(clean)
                        onUpdateConfig(config.copy(columns = config.columns + newCol))
                        focusedColId = newCol.id
                        customColText = ""
                        showCustomColumnInput = false
                    }
                },
                enabled = customColText.isNotBlank(),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.height(38.dp).testTag("blank_add_custom_col_btn")
            ) {
                Text("যোগ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Single-row swipeable Column Order / Width / Sub-column selector
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "প্রস্থ/ক্রম:",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateMuted,
            modifier = Modifier.padding(end = 2.dp)
        )
        config.columns.forEachIndexed { idx, col ->
            val isFocused = focusedColId == col.id
            val splitTag = when (col.headerSplitMode) {
                BlankHeaderSplitMode.HORIZONTAL -> " ⇅"
                BlankHeaderSplitMode.VERTICAL -> " ⇄"
                BlankHeaderSplitMode.NONE -> ""
            }
            Surface(
                onClick = { focusedColId = if (isFocused) null else col.id },
                shape = RoundedCornerShape(6.dp),
                color = if (isFocused) TealPrimary else SlateBg,
                border = BorderStroke(1.dp, if (isFocused) TealPrimary else SlateOutline),
                modifier = Modifier.heightIn(min = 26.dp).testTag("blank_col_order_chip_$idx")
            ) {
                Text(
                    "${bn((idx + 1).toString())}.${col.pickerLabelBn}$splitTag",
                    fontSize = 9.5.sp,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                    color = if (isFocused) Color.White else SlateText,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }

    if (focusedCol != null && focusedIndex in config.columns.indices) {
        val defaultWeight = BlankSheetCatalog.byId(focusedCol.id)?.widthWeight ?: 1.0f
        val activeGroup = focusedCol.groupBn?.trim().orEmpty()
        val groupSiblings = if (activeGroup.isNotEmpty()) {
            config.columns.filter { it.groupBn?.trim() == activeGroup }
        } else {
            emptyList()
        }
        Surface(
            color = TealSoft.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("blank_focused_col_editor")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val headerSummary = focusedCol.resolvedHeaderLabel()
                        Text(
                            text = if (activeGroup.isNotEmpty()) {
                                "$activeGroup › $headerSummary"
                            } else {
                                headerSummary
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "স্লাইডারে মসৃণ সাইজ · বাকি কলাম অটো-ফিট",
                            fontSize = 8.5.sp,
                            color = SlateMuted
                        )
                    }
                    if (focusedIndex > 0) {
                        Surface(
                            onClick = {
                                val list = config.columns.toMutableList()
                                val item = list.removeAt(focusedIndex)
                                list.add(focusedIndex - 1, item)
                                onUpdateConfig(config.copy(columns = list))
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.size(30.dp).testTag("blank_col_move_left_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "বামে সরান",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (focusedIndex < config.columns.lastIndex) {
                        Surface(
                            onClick = {
                                val list = config.columns.toMutableList()
                                val item = list.removeAt(focusedIndex)
                                list.add(focusedIndex + 1, item)
                                onUpdateConfig(config.copy(columns = list))
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.size(30.dp).testTag("blank_col_move_right_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "ডানে সরান",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            editColTargetId = focusedCol.id
                            editTitleInput = focusedCol.titleBn
                            editGroupInput = focusedCol.groupBn.orEmpty()
                            editSplitMode = focusedCol.headerSplitMode
                            editSplitParts = defaultSplitPartsForColumn(focusedCol)
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier.size(30.dp).testTag("blank_col_edit_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "কলাম বা সাব-কলাম এডিট",
                                tint = TealDark,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            subColTargetId = focusedCol.id
                            groupTitleInput = activeGroup.ifBlank { focusedCol.titleBn }
                            firstSubTitleInput = if (activeGroup.isBlank()) focusedCol.titleBn else ""
                            newSubNamesInput = ""
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.65f)),
                        modifier = Modifier.height(30.dp).testTag("blank_col_add_sub_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(13.dp))
                            Text("সাব", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TealDark)
                        }
                    }
                    if (config.columns.size > 1) {
                        Surface(
                            onClick = {
                                val nextCols = config.columns.filterNot { it.id == focusedCol.id }
                                val nextFocus = nextCols.getOrNull(focusedIndex.coerceAtMost(nextCols.lastIndex))?.id
                                onUpdateConfig(config.copy(columns = nextCols))
                                focusedColId = nextFocus
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            modifier = Modifier.size(30.dp).testTag("blank_col_remove_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "কলাম বাদ দিন",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Inline Sub-Column Quick Switch / Rename / Remove strip when editing any grouped column
                if (activeGroup.isNotEmpty() && groupSiblings.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "সাব-কলাম:",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark
                        )
                        groupSiblings.forEach { sib ->
                            val isSibFocused = sib.id == focusedCol.id
                            Surface(
                                onClick = { focusedColId = sib.id },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSibFocused) TealPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSibFocused) TealPrimary else SlateOutline),
                                modifier = Modifier.heightIn(min = 26.dp).testTag("blank_subcol_chip_${sib.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(start = 6.dp, end = if (config.columns.size > 1) 3.dp else 6.dp, top = 3.dp, bottom = 3.dp)
                                ) {
                                    Text(
                                        text = sib.titleBn,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (isSibFocused) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSibFocused) Color.White else SlateText,
                                        maxLines = 1
                                    )
                                    if (config.columns.size > 1) {
                                        Surface(
                                            onClick = {
                                                val nextCols = config.columns.filterNot { it.id == sib.id }
                                                val fallbackSib = nextCols.firstOrNull { it.groupBn?.trim() == activeGroup }?.id
                                                onUpdateConfig(config.copy(columns = nextCols))
                                                if (focusedColId == sib.id) {
                                                    focusedColId = fallbackSib
                                                }
                                            },
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (isSibFocused) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                            modifier = Modifier.size(18.dp).testTag("blank_subcol_quick_remove_${sib.id}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "${sib.titleBn} রিমুভ",
                                                    tint = if (isSibFocused) Color.White else MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (groupSiblings.size == 1) {
                            Surface(
                                onClick = {
                                    val updated = config.columns.map { c ->
                                        if (c.id == focusedCol.id) {
                                            c.copy(groupBn = null, pickerLabelBn = c.titleBn)
                                        } else c
                                    }
                                    onUpdateConfig(config.copy(columns = updated))
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.heightIn(min = 26.dp).testTag("blank_subcol_ungroup_btn")
                            ) {
                                Text(
                                    text = "গ্রুপ সরান",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Compact Header-Only Divide (Horizontal / Vertical) controls
                BlankHeaderSplitCompactBar(
                    column = focusedCol,
                    onUpdateColumn = { updatedCol ->
                        val updated = config.columns.map { c ->
                            if (c.id == focusedCol.id) updatedCol else c
                        }
                        onUpdateConfig(config.copy(columns = updated))
                    }
                )

                AdmitCompactSliderControl(
                    label = "কলামের প্রস্থ (অটো-ফিট)",
                    value = focusedCol.widthWeight.coerceIn(0.4f, 4.0f),
                    defaultValue = defaultWeight.coerceIn(0.4f, 4.0f),
                    valueRange = 0.4f..4.0f,
                    snapStep = null,
                    resetThreshold = 0.03f,
                    onValueChange = { raw ->
                        val smooth = ((raw * 100f).roundToInt() / 100f).coerceIn(0.4f, 4.0f)
                        val updated = config.columns.map { c ->
                            if (c.id == focusedCol.id) c.copy(widthWeight = smooth) else c
                        }
                        onUpdateConfig(config.copy(columns = updated))
                    },
                    sliderTestTag = "blank_col_width_slider",
                    resetTestTag = "blank_col_width_reset",
                    valueFormatter = { w ->
                        val raw = String.format(Locale.US, "%.2f", w).trimEnd('0').trimEnd('.')
                        "${bn(raw)}×"
                    }
                )
            }
        }
    }

    val subTarget = remember(subColTargetId, config.columns) {
        config.columns.find { it.id == subColTargetId }
    }
    if (subTarget != null) {
        val wasUngrouped = subTarget.groupBn.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { subColTargetId = null },
            title = {
                Text(
                    "সাব-কলাম যোগ করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    AdmitCompactTextInput(
                        label = "মূল / গ্রুপ শিরোনাম",
                        value = groupTitleInput,
                        onValueChange = { groupTitleInput = it },
                        placeholder = "যেমন: ${subTarget.titleBn}",
                        modifier = Modifier.fillMaxWidth().testTag("blank_subcol_group_input")
                    )
                    if (wasUngrouped) {
                        AdmitCompactTextInput(
                            label = "বর্তমান কলামের সাব-নাম",
                            value = firstSubTitleInput,
                            onValueChange = { firstSubTitleInput = it },
                            placeholder = "যেমন: ১ম / লিখিত",
                            modifier = Modifier.fillMaxWidth().testTag("blank_subcol_first_input")
                        )
                    }
                    AdmitCompactTextInput(
                        label = "নতুন সাব-কলাম (কমা দিয়ে একাধিক)",
                        value = newSubNamesInput,
                        onValueChange = { newSubNamesInput = it },
                        placeholder = "যেমন: ২য় অথবা ক, খ",
                        modifier = Modifier.fillMaxWidth().testTag("blank_subcol_new_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            Triple("১ম / ২য়", "১ম", "২য়"),
                            Triple("লিখিত / মৌখিক", "লিখিত", "মৌখিক"),
                            Triple("ক / খ", "ক", "খ")
                        ).forEach { (chipLabel, p1, p2) ->
                            Surface(
                                onClick = {
                                    if (wasUngrouped) {
                                        firstSubTitleInput = p1
                                        newSubNamesInput = p2
                                    } else {
                                        newSubNamesInput = "$p1, $p2"
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealContainer)
                            ) {
                                Text(
                                    chipLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val grpName = groupTitleInput.trim().ifBlank { subTarget.titleBn }
                        val newNames = newSubNamesInput
                            .split(',', '،', '/')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        val updatedList = config.columns.toMutableList()
                        val targetPos = updatedList.indexOfFirst { it.id == subTarget.id }
                        if (targetPos >= 0 && newNames.isNotEmpty()) {
                            val currentTarget = updatedList[targetPos]
                            val firstSub = if (wasUngrouped) {
                                firstSubTitleInput.trim().ifBlank { currentTarget.titleBn }
                            } else {
                                currentTarget.titleBn
                            }
                            updatedList[targetPos] = currentTarget.copy(
                                titleBn = firstSub,
                                groupBn = grpName,
                                pickerLabelBn = "$grpName-$firstSub"
                            )
                            var insertAfter = targetPos
                            while (insertAfter + 1 < updatedList.size &&
                                updatedList[insertAfter + 1].groupBn?.trim() == grpName
                            ) {
                                insertAfter++
                            }
                            val baseNano = System.nanoTime()
                            val created = newNames.mapIndexed { idx, sName ->
                                BlankSheetColumn(
                                    id = "CUSTOM_${baseNano}_$idx",
                                    titleBn = sName,
                                    widthWeight = 0.85f,
                                    fillWith = BlankColFill.NONE,
                                    align = BlankColAlign.CENTER,
                                    compKey = null,
                                    isCustom = true,
                                    groupBn = grpName,
                                    pickerLabelBn = "$grpName-$sName"
                                )
                            }
                            updatedList.addAll(insertAfter + 1, created)
                            onUpdateConfig(config.copy(columns = updatedList))
                        }
                        subColTargetId = null
                    },
                    enabled = newSubNamesInput.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("blank_subcol_confirm_btn")
                ) {
                    Text("যোগ করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { subColTargetId = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    val editTarget = remember(editColTargetId, config.columns) {
        config.columns.find { it.id == editColTargetId }
    }
    if (editTarget != null) {
        val currentGroup = editTarget.groupBn?.trim().orEmpty()
        AlertDialog(
            onDismissRequest = { editColTargetId = null },
            title = {
                Text(
                    text = if (currentGroup.isNotEmpty()) "সাব-কলাম এডিট" else "কলাম এডিট",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    AdmitCompactTextInput(
                        label = if (currentGroup.isNotEmpty()) "সাব-কলামের নাম" else "কলামের নাম",
                        value = editTitleInput,
                        onValueChange = { editTitleInput = it },
                        placeholder = "যেমন: লিখিত / মৌখিক",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "blank_edit_col_title_input"
                    )
                    AdmitCompactTextInput(
                        label = "গ্রুপ / মূল শিরোনাম (সাব-কলামের জন্য, ঐচ্ছিক)",
                        value = editGroupInput,
                        onValueChange = { editGroupInput = it },
                        placeholder = "গ্রুপ না চাইলে ফাঁকা রাখুন",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "blank_edit_col_group_input"
                    )
                    if (editGroupInput.isNotBlank()) {
                        Surface(
                            onClick = { editGroupInput = "" },
                            shape = RoundedCornerShape(6.dp),
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealContainer),
                            modifier = Modifier.testTag("blank_edit_clear_group_btn")
                        ) {
                            Text(
                                text = "গ্রুপ শিরোনাম সরান (সাধারণ কলাম করুন)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                    BlankHeaderSplitSection(
                        splitMode = editSplitMode,
                        splitParts = editSplitParts,
                        onModeChange = { nextMode ->
                            editSplitMode = nextMode
                            if (nextMode != BlankHeaderSplitMode.NONE && editSplitParts.size < 2) {
                                editSplitParts = defaultSplitPartsForColumn(editTarget.copy(titleBn = editTitleInput.ifBlank { editTarget.titleBn }))
                            }
                        },
                        onPartsChange = { nextParts -> editSplitParts = nextParts },
                        tagPrefix = "blank_edit_header_split"
                    )
                    if (config.columns.size > 1) {
                        OutlinedButton(
                            onClick = {
                                val nextCols = config.columns.filterNot { it.id == editTarget.id }
                                onUpdateConfig(config.copy(columns = nextCols))
                                if (focusedColId == editTarget.id) focusedColId = null
                                editColTargetId = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp).testTag("blank_edit_col_remove_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (currentGroup.isNotEmpty()) "এই সাব-কলামটি রিমুভ করুন" else "এই কলামটি রিমুভ করুন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanTitle = editTitleInput.trim()
                        val cleanGroup = editGroupInput.trim().takeIf { it.isNotEmpty() }
                        val cleanedParts = if (editSplitMode == BlankHeaderSplitMode.NONE) {
                            emptyList()
                        } else {
                            editSplitParts.map { it.trim() }.take(4)
                        }
                        if (cleanTitle.isNotEmpty()) {
                            val updatedCols = config.columns.map { c ->
                                if (c.id == editTarget.id) {
                                    val newPicker = if (cleanGroup != null) "$cleanGroup-$cleanTitle" else cleanTitle
                                    c.copy(
                                        titleBn = cleanTitle,
                                        groupBn = cleanGroup,
                                        pickerLabelBn = newPicker,
                                        headerSplitMode = editSplitMode,
                                        headerSplitParts = cleanedParts
                                    )
                                } else c
                            }
                            onUpdateConfig(config.copy(columns = updatedCols))
                        }
                        editColTargetId = null
                    },
                    enabled = editTitleInput.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("blank_edit_col_save_btn")
                ) {
                    Text("সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editColTargetId = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showSavePresetDialog) {
        val activeTarget = savedCustomPresets.find { it.id == activeCustomPresetId }
        val pageFitSummary = if (config.rowFitMode == BlankSheetRowFitMode.AUTO_FIT_PAGES) {
            config.autoFitSummaryBn()
        } else {
            "${bn(config.rowsPerPage.toString())} সারি/পেজ"
        }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = {
                Text(
                    "কাস্টম প্রিসেট সেভ করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdmitCompactTextInput(
                        label = "প্রিসেটের নাম",
                        value = savePresetNameInput,
                        onValueChange = { savePresetNameInput = it },
                        placeholder = "যেমন: ৩ প্রান্তিক হাজিরা / মাসিক ফর্ম",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "blank_save_preset_name_input"
                    )
                    Surface(
                        color = TealSoft.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${bn(config.columns.size.toString())} কলাম · $selectedSubjectLabel · ${config.orientation.labelBn} · $pageFitSummary",
                            fontSize = 10.5.sp,
                            color = TealDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    if (activeTarget != null) {
                        OutlinedButton(
                            onClick = {
                                onSaveOrUpdateCustomPreset(
                                    activeTarget.copy(
                                        nameBn = savePresetNameInput.trim().ifBlank { activeTarget.nameBn },
                                        config = config
                                    )
                                )
                                showSavePresetDialog = false
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TealPrimary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("blank_update_active_preset_btn")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "চলমান '${activeTarget.nameBn}' আপডেট করুন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = savePresetNameInput.trim().ifBlank { "কাস্টম প্রিসেট" }
                        onSaveOrUpdateCustomPreset(
                            SavedBlankSheetPreset(
                                id = "BP_${System.currentTimeMillis()}",
                                nameBn = cleanName,
                                config = config
                            )
                        )
                        showSavePresetDialog = false
                    },
                    enabled = savePresetNameInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("blank_save_preset_confirm_btn")
                ) {
                    Text("নতুন সেভ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSavePresetDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    editingPresetTarget?.let { target ->
        val cleanNewName = editPresetNameInput.trim()
        val collidesWithDefaultName = editingPresetIsDefault && (
            cleanNewName.equals(editingDefaultSourceName.trim(), ignoreCase = true) ||
                BlankSheetPreset.entries.any { it.labelBn.equals(cleanNewName, ignoreCase = true) }
            )
        val canSubmitEdit = cleanNewName.isNotEmpty() && !collidesWithDefaultName

        AlertDialog(
            onDismissRequest = { editingPresetTarget = null },
            title = {
                Text(
                    if (editingPresetIsDefault) "ডিফল্ট প্রিসেট এডিট করুন" else "প্রিসেট এডিট করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    if (editingPresetIsDefault) {
                        Surface(
                            color = TealSoft.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, TealContainer),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.fillMaxWidth().testTag("blank_edit_default_preset_notice")
                        ) {
                            Text(
                                text = "অ্যাপের ডিফল্ট '${editingDefaultSourceName}' ডিলিট বা পরিবর্তন হবে না — এডিট করে নতুন প্রিসেট নামে সেভ হবে।",
                                fontSize = 10.5.sp,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                    AdmitCompactTextInput(
                        label = if (editingPresetIsDefault) "নতুন প্রিসেটের নাম" else "প্রিসেটের নাম",
                        value = editPresetNameInput,
                        onValueChange = { editPresetNameInput = it },
                        placeholder = "নতুন প্রিসেটের নাম লিখুন",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "blank_edit_preset_name_input"
                    )
                    if (collidesWithDefaultName) {
                        Text(
                            text = "ডিফল্ট প্রিসেটের নামের বদলে একটি নতুন নাম দিন।",
                            fontSize = 10.sp,
                            color = RoseDanger,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("blank_edit_preset_name_error")
                        )
                    }
                    if (target.config.subjectKey == null) {
                        AdmitCompactTextInput(
                            label = "কাস্টম বিষয়ের শিরোনাম",
                            value = editPresetSubjectInput,
                            onValueChange = { editPresetSubjectInput = it },
                            placeholder = "যেমন: মাসিক উপস্থিতি",
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "blank_edit_preset_subject_input"
                        )
                    }
                    AdmitSegmentedOptionBar(
                        items = listOf(
                            BlankSheetOrientation.PORTRAIT to "খাড়া A4",
                            BlankSheetOrientation.LANDSCAPE to "আড়াআড়ি"
                        ),
                        selected = editPresetOrientation,
                        onSelect = { editPresetOrientation = it },
                        tagPrefix = "blank_edit_preset_ori"
                    )
                    Text("রোল/নাম কলাম:", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BlankRollNameMode.entries.forEach { mode ->
                            val isSel = editPresetRollNameMode == mode
                            Surface(
                                onClick = { editPresetRollNameMode = mode },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                modifier = Modifier.heightIn(min = 32.dp).testTag("blank_edit_preset_rn_${mode.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        mode.labelBn,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color.White else SlateText
                                    )
                                }
                            }
                        }
                    }
                    AdmitCompactSwitchRow(
                        label = "প্রান্তিক শিরোনাম লুকিয়ে রাখুন",
                        checked = editPresetHideTerm,
                        onCheckedChange = { editPresetHideTerm = it },
                        testTag = "blank_edit_preset_hideterm"
                    )
                    AdmitCompactSwitchRow(
                        label = if (editingPresetIsDefault) {
                            "বর্তমান শিটের কলাম ও লেআউট নিন"
                        } else {
                            "বর্তমান শিটের কলাম ও লেআউট দিয়ে আপডেট করুন"
                        },
                        checked = editPresetReplaceWithCurrent,
                        onCheckedChange = { editPresetReplaceWithCurrent = it },
                        testTag = "blank_edit_preset_replace_current"
                    )
                    if (!editingPresetIsDefault) {
                        OutlinedButton(
                            onClick = {
                                onDeleteSavedPreset(target.id)
                                editingPresetTarget = null
                            },
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("blank_edit_preset_delete_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "প্রিসেট মুছুন", tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("এই প্রিসেট মুছুন", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RoseDanger)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sourceCfg = if (editPresetReplaceWithCurrent) config else target.config
                        val nextCols = BlankSheetCatalog.withRollNameMode(
                            sourceCfg.columns,
                            editPresetRollNameMode
                        ).ifEmpty { sourceCfg.columns }
                        val updatedCfg = sourceCfg.copy(
                            columns = nextCols,
                            customSubjectTitle = if (sourceCfg.subjectKey == null) editPresetSubjectInput else sourceCfg.customSubjectTitle,
                            orientation = editPresetOrientation,
                            hideTermInHeader = editPresetHideTerm
                        )
                        val presetToSave = if (editingPresetIsDefault) {
                            SavedBlankSheetPreset(
                                id = "BP_${System.currentTimeMillis()}",
                                nameBn = cleanNewName,
                                config = updatedCfg
                            )
                        } else {
                            target.copy(
                                nameBn = cleanNewName.ifBlank { target.nameBn },
                                config = updatedCfg
                            )
                        }
                        onSaveOrUpdateCustomPreset(presetToSave)
                        if (editingPresetIsDefault || activeCustomPresetId == target.id || editPresetReplaceWithCurrent) {
                            onSelectSavedPreset(presetToSave)
                        }
                        editingPresetTarget = null
                    },
                    enabled = canSubmitEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("blank_edit_preset_save_btn")
                ) {
                    Text(if (editingPresetIsDefault) "নতুন প্রিসেট সেভ" else "আপডেট করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingPresetTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }
}

private fun defaultSplitPartsForColumn(col: BlankSheetColumn): List<String> {
    val existing = col.headerSplitParts.map { it.trim() }
    if (existing.size >= 2 && existing.any { it.isNotEmpty() }) {
        return existing.take(4)
    }
    val fromTitle = col.titleBn.split('\n', '|', '/')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (fromTitle.size >= 2) return fromTitle.take(4)
    return listOf(col.titleBn.trim(), "")
}

@Composable
private fun BlankHeaderSplitCompactBar(
    column: BlankSheetColumn,
    onUpdateColumn: (BlankSheetColumn) -> Unit
) {
    val activeParts = remember(column.id, column.headerSplitMode, column.headerSplitParts, column.titleBn) {
        defaultSplitPartsForColumn(column)
    }
    BlankHeaderSplitSection(
        splitMode = column.headerSplitMode,
        splitParts = activeParts,
        onModeChange = { nextMode ->
            val nextParts = if (nextMode == BlankHeaderSplitMode.NONE) {
                column.headerSplitParts
            } else {
                defaultSplitPartsForColumn(column)
            }
            onUpdateColumn(
                column.copy(
                    headerSplitMode = nextMode,
                    headerSplitParts = nextParts
                )
            )
        },
        onPartsChange = { nextParts ->
            onUpdateColumn(column.copy(headerSplitParts = nextParts))
        },
        tagPrefix = "blank_col_split"
    )
}

@Composable
private fun BlankHeaderSplitSection(
    splitMode: BlankHeaderSplitMode,
    splitParts: List<String>,
    onModeChange: (BlankHeaderSplitMode) -> Unit,
    onPartsChange: (List<String>) -> Unit,
    tagPrefix: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "শুধু হেডার ভাগ:",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark
            )
            BlankHeaderSplitMode.entries.forEach { mode ->
                val isSel = splitMode == mode
                Surface(
                    onClick = { onModeChange(mode) },
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                    modifier = Modifier.heightIn(min = 27.dp).testTag("${tagPrefix}_${mode.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = mode.labelBn,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) Color.White else SlateText,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (splitMode != BlankHeaderSplitMode.NONE) {
            val safeParts = if (splitParts.size >= 2) splitParts else listOf(splitParts.firstOrNull().orEmpty(), "")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                safeParts.forEachIndexed { idx, partVal ->
                    val hintLabel = when (splitMode) {
                        BlankHeaderSplitMode.HORIZONTAL -> when (idx) {
                            0 -> "উপর"
                            safeParts.lastIndex -> "নিচ"
                            else -> "মাঝ-${bn((idx + 1).toString())}"
                        }
                        BlankHeaderSplitMode.VERTICAL -> when (idx) {
                            0 -> "বাম"
                            safeParts.lastIndex -> "ডান"
                            else -> "অংশ-${bn((idx + 1).toString())}"
                        }
                        BlankHeaderSplitMode.NONE -> "অংশ"
                    }
                    AdmitCompactTextInput(
                        label = hintLabel,
                        value = partVal,
                        onValueChange = { txt ->
                            val next = safeParts.toMutableList()
                            next[idx] = txt
                            onPartsChange(next)
                        },
                        placeholder = hintLabel,
                        modifier = Modifier.weight(1f),
                        testTag = "${tagPrefix}_part_$idx"
                    )
                }
                if (safeParts.size < 4) {
                    Surface(
                        onClick = { onPartsChange(safeParts + "") },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, TealPrimary),
                        modifier = Modifier.size(30.dp).testTag("${tagPrefix}_add_part_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "আরও ভাগ যোগ",
                                tint = TealPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (safeParts.size > 2) {
                    Surface(
                        onClick = { onPartsChange(safeParts.dropLast(1)) },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.size(30.dp).testTag("${tagPrefix}_remove_part_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "শেষ ভাগ বাদ",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = "শুধু কলাম হেডার ${if (splitMode == BlankHeaderSplitMode.HORIZONTAL) "উপর-নিচ" else "পাশাপাশি"} ভাগ হবে — নিচের সারি এক ঘর থাকবে",
                fontSize = 8.5.sp,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun BlankSheetMoreOptionsSection(
    config: BlankSheetConfig,
    sharedWorkingDaysTerms: List<Int>,
    commonWorkingDays: Map<Int, String>,
    onUpdateConfig: (BlankSheetConfig) -> Unit,
    onResetPageIndex: () -> Unit,
    onRequestReset: () -> Unit
) {
    AdmitSegmentedOptionBar(
        items = listOf(
            BlankNumeralStyle.BENGALI to "বাংলা অঙ্ক (১২৩)",
            BlankNumeralStyle.ENGLISH to "English (123)"
        ),
        selected = config.numeralStyle,
        onSelect = { onUpdateConfig(config.copy(numeralStyle = it)) },
        tagPrefix = "blank_num"
    )

    // Single-row Extra Blank Rows selector
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            "অতিরিক্ত সারি:",
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = SlateMuted
        )
        listOf(0 to "নেই", 2 to "+২", 5 to "+৫", 10 to "+১০").forEachIndexed { idx, (extra, label) ->
            val isSel = config.extraBlankRowsPerClass == extra
            Surface(
                onClick = {
                    onUpdateConfig(config.copy(extraBlankRowsPerClass = extra))
                    onResetPageIndex()
                },
                shape = RoundedCornerShape(6.dp),
                color = if (isSel) TealPrimary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                modifier = Modifier.heightIn(min = 28.dp).testTag("blank_extra_rows_$idx")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        label,
                        fontSize = 10.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) Color.White else SlateText
                    )
                }
            }
        }
    }

    AdmitCompactSwitchRow(
        label = "পেজের বাকি অংশ ফাঁকা সারি দিয়ে পূর্ণ করো",
        checked = config.fillRemainingPageRows,
        onCheckedChange = { onUpdateConfig(config.copy(fillRemainingPageRows = it)) },
        testTag = "blank_fill_remaining_switch"
    )
    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
    AdmitCompactSwitchRow(
        label = "উপরের স্মার্ট QR কোড (বাম ও ডান কোণায়)",
        checked = config.includeQrCode,
        onCheckedChange = { onUpdateConfig(config.copy(includeQrCode = it)) },
        testTag = "blank_sheet_qr_toggle"
    )
    AdmitCompactSwitchRow(
        label = "নিচের কোড (ছোট QR / বারকোড)",
        checked = config.includeBarcode,
        onCheckedChange = { onUpdateConfig(config.copy(includeBarcode = it)) },
        testTag = "blank_sheet_barcode_toggle"
    )
    if (config.includeBarcode) {
        AdmitSegmentedOptionBar(
            items = listOf(
                BlankBottomCodeStyle.THIN_QR to "নিচে ছোট QR",
                BlankBottomCodeStyle.CODE_128 to "নিচে বারকোড"
            ),
            selected = config.bottomCodeStyle,
            onSelect = { onUpdateConfig(config.copy(bottomCodeStyle = it)) },
            useLightActivePill = true,
            tagPrefix = "blank_sheet_bottom_style"
        )
    }

    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
    AdmitCompactSwitchRow(
        label = "রোল ও শিক্ষার্থীর নাম অটো-ফিল",
        checked = config.autoFillRollAndName,
        onCheckedChange = { onUpdateConfig(config.copy(autoFillRollAndName = it)) },
        testTag = "blank_autofill_switch"
    )
    AdmitCompactSwitchRow(
        label = "কলাম হেডারে সর্বোচ্চ নম্বর দেখাও",
        checked = config.showSubjectMaxInHeader,
        onCheckedChange = { onUpdateConfig(config.copy(showSubjectMaxInHeader = it)) },
        testTag = "blank_max_header_switch"
    )

    val isMonthlyActive = remember(config.columns) {
        BlankSheetCatalog.isMonthlyAttendanceActive(config.columns)
    }
    if (isMonthlyActive) {
        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
        AdmitCompactSwitchRow(
            label = "উপরে মাসিক কার্যদিবস সারসংক্ষেপ বার",
            checked = config.showSharedWorkingDaysHeader,
            onCheckedChange = { onUpdateConfig(config.copy(showSharedWorkingDaysHeader = it)) },
            testTag = "blank_monthly_wd_strip_switch"
        )
    }
    if (sharedWorkingDaysTerms.isNotEmpty()) {
        HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
        AdmitCompactSwitchRow(
            label = "উপরে মোট কার্যদিবস ব্যানার",
            checked = config.showSharedWorkingDaysHeader,
            onCheckedChange = { onUpdateConfig(config.copy(showSharedWorkingDaysHeader = it)) },
            testTag = "blank_shared_wd_toggle_chip"
        )
        if (config.showSharedWorkingDaysHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val hasAnyFromData = sharedWorkingDaysTerms.any { !commonWorkingDays[it].isNullOrBlank() }
                if (hasAnyFromData) {
                    Surface(
                        onClick = {
                            val next = config.workingDaysByTerm.toMutableMap()
                            sharedWorkingDaysTerms.forEach { t ->
                                commonWorkingDays[t]?.let { next[t] = it }
                            }
                            onUpdateConfig(config.copy(workingDaysByTerm = next))
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealContainer),
                        modifier = Modifier.testTag("blank_wd_autofill_btn")
                    ) {
                        Text(
                            "ডাটা থেকে নিন",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (sharedWorkingDaysTerms.any { !config.workingDaysByTerm[it].isNullOrBlank() }) {
                    Surface(
                        onClick = {
                            val next = config.workingDaysByTerm.toMutableMap()
                            sharedWorkingDaysTerms.forEach { t -> next.remove(t) }
                            onUpdateConfig(config.copy(workingDaysByTerm = next))
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.testTag("blank_wd_clear_btn")
                    ) {
                        Text(
                            "লাইন রাখুন",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = SlateMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                sharedWorkingDaysTerms.forEach { t ->
                    val rawVal = config.workingDaysByTerm[t].orEmpty()
                    val displayVal = if (rawVal.isEmpty()) {
                        ""
                    } else {
                        BlankSheetCatalog.formatDigits(rawVal, config.numeralStyle)
                    }
                    AdmitCompactTextInput(
                        label = termNameBn(t),
                        value = displayVal,
                        onValueChange = { txt ->
                            val clean = fromBn(txt).filter { it.isDigit() }.take(3)
                            val next = config.workingDaysByTerm.toMutableMap()
                            if (clean.isEmpty()) next.remove(t) else next[t] = clean
                            onUpdateConfig(config.copy(workingDaysByTerm = next))
                        },
                        placeholder = "লাইন",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f).testTag("blank_wd_input_$t")
                    )
                }
            }
        }
    }

    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
    OutlinedButton(
        onClick = onRequestReset,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp).testTag("blank_sheet_reset_btn")
    ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text("ডিফল্ট সেটিংস রিসেট করুন", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
    }
}

private fun insertBlankColumnInOrder(
    current: List<BlankSheetColumn>,
    toAdd: BlankSheetColumn
): List<BlankSheetColumn> {
    val catalogOrder = BlankSheetCatalog.ALL_COLUMNS.mapIndexed { idx, c -> c.id to idx }.toMap()
    val targetIdx = catalogOrder[toAdd.id] ?: return current + toAdd
    val insertPos = current.indexOfFirst { (catalogOrder[it.id] ?: Int.MAX_VALUE) > targetIdx }
    return if (insertPos < 0) current + toAdd
    else current.toMutableList().apply { add(insertPos, toAdd) }
}

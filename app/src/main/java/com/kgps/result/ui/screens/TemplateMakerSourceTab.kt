package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.MonthlyAttendanceFile
import com.kgps.result.ResultSummaryYearOption
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.SurveyChildRecord
import com.kgps.result.SurveyHousehold
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.TemplateDataSource
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateFetchGroup
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.TemplateMakerDataBindings
import com.kgps.result.X_KEY_FATHER
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.returnMonthNameBn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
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

private val TM_TERM_OPTIONS = listOf(
    1 to "১ম প্রান্তিক",
    2 to "২য় প্রান্তিক",
    3 to "৩য় প্রান্তিক",
    0 to "বার্ষিক চূড়ান্ত (গড়)"
)

@Composable
internal fun TemplateMakerSourceTab(
    template: SavedTemplate,
    docSpec: TemplateDocumentSpec,
    settings: Settings,
    allSortedStudents: List<Student>,
    surveyChildren: List<SurveyChildRecord>,
    surveyHouseholds: List<SurveyHousehold>,
    yearOptions: List<ResultSummaryYearOption>,
    availableClassIds: List<Int>,
    attendanceMonths: List<MonthlyAttendanceFile>,
    onOpenStudentPicker: () -> Unit,
    onOpenSurveyPicker: () -> Unit,
    onSelectStudentDirect: (Student) -> Unit,
    onRequestFetchData: () -> Unit,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val needsRecordDefault = !template.showTable ||
        docSpec.usedTokens.any { it.startsWith("student_") || it.startsWith("survey_") }

    var expandSource by rememberSaveable(template.id) { mutableStateOf(!needsRecordDefault) }
    var expandRecord by rememberSaveable(template.id) { mutableStateOf(needsRecordDefault) }
    var expandGroups by rememberSaveable { mutableStateOf(false) }
    var expandReplace by rememberSaveable { mutableStateOf(false) }
    var expandFields by rememberSaveable { mutableStateOf(false) }

    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var showReplaceTokenPicker by remember { mutableStateOf(false) }
    var showAllTokens by remember { mutableStateOf(false) }

    val selectedStudent = remember(allSortedStudents, template.selectedStudentId) {
        template.selectedStudentId.takeIf { it.isNotBlank() }?.let { sid ->
            allSortedStudents.firstOrNull { it.id == sid }
        }
    }
    val selectedStudentIdx = remember(allSortedStudents, selectedStudent) {
        if (selectedStudent == null) -1 else allSortedStudents.indexOfFirst { it.id == selectedStudent.id }
    }
    val selectedSurveyChild = remember(surveyChildren, template.selectedSurveyChildId) {
        template.selectedSurveyChildId.takeIf { it.isNotBlank() }?.let { cid ->
            surveyChildren.firstOrNull { it.id == cid }
        }
    }
    val selectedSurveyHouse = remember(surveyHouseholds, selectedSurveyChild) {
        selectedSurveyChild?.let { c -> surveyHouseholds.firstOrNull { it.id == c.householdId }?.houseNo.orEmpty() }.orEmpty()
    }

    val allExpanded = expandSource && expandRecord && expandGroups && expandReplace && expandFields

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TmTabExpandBar(
            hint = "তথ্য, শিক্ষার্থী বাছাই ও লেখা বদলান",
            allExpanded = allExpanded,
            onToggleAll = {
                val target = !allExpanded
                expandSource = target; expandRecord = target; expandGroups = target
                expandReplace = target; expandFields = target
            }
        )

        if (docSpec.missingTokens.isNotEmpty()) {
            Surface(
                color = AmberBg,
                border = BorderStroke(1.dp, AmberBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${bn(docSpec.missingTokens.size.toString())}টি তথ্য এখনো পাওয়া যায়নি (প্রিন্টে ফাঁকা থাকবে)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { expandFields = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("লিখুন", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AmberNotice)
                    }
                }
            }
        }

        // 1. Single Student & Record Picker
        val recordSummary = selectedStudent?.let { "${it.name} (${classShortBn(it.cls, settings)})" }
            ?: selectedSurveyChild?.let { "জরিপ: ${it.name}" }
            ?: "প্রত্যয়ন পত্র বা একজনের ফরমের জন্য"
        TmCollapsibleGroupCard(
            title = "একজন শিক্ষার্থী বা শিশু বাছুন",
            summary = recordSummary,
            icon = Icons.Rounded.PersonSearch,
            expanded = expandRecord,
            onToggle = { expandRecord = !expandRecord },
            testTag = "template_maker_group_record_picker"
        ) {
            // Student picker card
            Surface(
                color = if (selectedStudent != null) TealSoft.copy(alpha = 0.55f) else SlateBg,
                border = BorderStroke(1.dp, if (selectedStudent != null) TealPrimary.copy(alpha = 0.45f) else SlateOutline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("নির্বাচিত শিক্ষার্থী", fontSize = 10.sp, color = SlateMuted)
                            if (selectedStudent != null) {
                                Text(
                                    text = selectedStudent.name.ifBlank { "নামহীন" },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val father = selectedStudent.x[X_KEY_FATHER].orEmpty().trim()
                                val sub = buildList {
                                    add("রোল ${bn(selectedStudent.roll.toString())}")
                                    add(classShortBn(selectedStudent.cls, settings))
                                    if (father.isNotBlank()) add("পিতা: $father")
                                }.joinToString(" · ")
                                Text(sub, fontSize = 10.5.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Text("কেউ নির্বাচিত নয়", fontSize = 12.sp, color = SlateMuted)
                            }
                        }
                        if (selectedStudent != null) {
                            IconButton(
                                onClick = {
                                    onRequestConfirm(
                                        TmConfirmAction(
                                            title = "শিক্ষার্থী নির্বাচন বাতিল করবেন?",
                                            message = "\"${selectedStudent.name}\" সরিয়ে দেওয়া হবে।",
                                            confirmLabel = "বাতিল করুন",
                                            isDestructive = true,
                                            onConfirm = { onUpdateTemplate(template.copy(selectedStudentId = "")) }
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = "শিক্ষার্থী নির্বাচন বাতিল", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val canPrev = allSortedStudents.isNotEmpty() && selectedStudentIdx > 0
                        val canNext = allSortedStudents.isNotEmpty() && selectedStudentIdx < allSortedStudents.lastIndex
                        Surface(
                            onClick = { if (canPrev) onSelectStudentDirect(allSortedStudents[selectedStudentIdx - 1]) },
                            enabled = canPrev,
                            color = Color.White,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "আগের শিক্ষার্থী", tint = if (canPrev) TealDark else SlateMuted)
                            }
                        }
                        Button(
                            onClick = onOpenStudentPicker,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("template_maker_pick_student_btn")
                        ) {
                            Text(
                                text = if (selectedStudent == null) "শিক্ষার্থী বাছুন" else "বদলান",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            onClick = {
                                if (canNext) {
                                    val nextIdx = if (selectedStudentIdx < 0) 0 else selectedStudentIdx + 1
                                    onSelectStudentDirect(allSortedStudents[nextIdx])
                                }
                            },
                            enabled = canNext,
                            color = Color.White,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "পরের শিক্ষার্থী", tint = if (canNext) TealDark else SlateMuted)
                            }
                        }
                    }
                }
            }

            // Survey child picker card
            Surface(
                color = if (selectedSurveyChild != null) IndigoSoft.copy(alpha = 0.55f) else SlateBg,
                border = BorderStroke(1.dp, if (selectedSurveyChild != null) IndigoOffice.copy(alpha = 0.4f) else SlateOutline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("শিশু জরিপের তথ্য", fontSize = 10.sp, color = SlateMuted)
                        if (selectedSurveyChild != null) {
                            Text(selectedSurveyChild.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IndigoOffice, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = buildList {
                                if (selectedSurveyHouse.isNotBlank()) add("খানা ${bn(selectedSurveyHouse)}")
                                if (selectedSurveyChild.fatherName.isNotBlank()) add("পিতা: ${selectedSurveyChild.fatherName}")
                            }.joinToString(" · ")
                            if (sub.isNotBlank()) Text(sub, fontSize = 10.sp, color = SlateMuted, maxLines = 1)
                        } else {
                            Text("কেউ নির্বাচিত নয়", fontSize = 11.5.sp, color = SlateMuted)
                        }
                    }
                    if (selectedSurveyChild != null) {
                        IconButton(
                            onClick = {
                                onRequestConfirm(
                                    TmConfirmAction(
                                        title = "শিশু নির্বাচন বাতিল করবেন?",
                                        message = "\"${selectedSurveyChild.name}\" সরিয়ে দেওয়া হবে।",
                                        confirmLabel = "বাতিল করুন",
                                        isDestructive = true,
                                        onConfirm = { onUpdateTemplate(template.copy(selectedSurveyChildId = "")) }
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Clear, contentDescription = "নির্বাচন বাতিল", tint = RoseDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSurveyPicker,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (selectedSurveyChild == null) "বাছুন" else "বদলান", fontSize = 11.5.sp)
                    }
                }
            }
        }

        // 2. Base Source & Filters
        val sourceSummary = buildString {
            append(template.dataSource.shortBn)
            append(" · ${docSpec.resolvedYearDisplay}")
            if (template.dataSource == TemplateDataSource.STUDENTS) {
                append(" · ${template.selectedClassId?.let { classNameBn(it, settings) } ?: "সকল"}")
            }
        }
        TmCollapsibleGroupCard(
            title = "কোন তথ্য নেবেন",
            summary = sourceSummary,
            icon = Icons.Rounded.FilterList,
            expanded = expandSource,
            onToggle = { expandSource = !expandSource },
            testTag = "template_maker_group_source_filters"
        ) {
            CompactOptionDropdown(
                label = "তথ্যের তালিকা",
                valueText = template.dataSource.labelBn,
                options = TemplateDataSource.entries,
                isSelected = { it == template.dataSource },
                optionLabel = { it.labelBn },
                onSelect = { src ->
                    if (src != template.dataSource) {
                        val hasRowEdits = template.cellOverrides.isNotEmpty() ||
                            template.excludedRowKeys.isNotEmpty() ||
                            template.customRows.isNotEmpty()
                        val apply = {
                            onUpdateTemplate(
                                template.copy(
                                    dataSource = src,
                                    cellOverrides = emptyMap(),
                                    excludedRowKeys = emptySet(),
                                    customRows = emptyList()
                                )
                            )
                        }
                        if (hasRowEdits) {
                            onRequestConfirm(
                                TmConfirmAction(
                                    title = "তথ্যের তালিকা বদলাবেন?",
                                    message = "এটি বদলালে সারিতে হাতে করা পরিবর্তন, বাদ দেওয়া সারি ও নতুন যোগ করা সারি মুছে যাবে।",
                                    confirmLabel = "বদলান",
                                    isDestructive = true,
                                    onConfirm = apply
                                )
                            )
                        } else apply()
                    }
                },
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

            if (template.dataSource == TemplateDataSource.STUDENTS || !template.showTable) {
                val classChoices: List<Int?> = listOf(null) + availableClassIds
                CompactOptionDropdown(
                    label = "শ্রেণি",
                    valueText = template.selectedClassId?.let { classNameBn(it, settings) } ?: "সকল শ্রেণি",
                    options = classChoices,
                    isSelected = { it == template.selectedClassId },
                    optionLabel = { cls -> cls?.let { classNameBn(it, settings) } ?: "সকল শ্রেণি" },
                    onSelect = { cls -> onUpdateTemplate(template.copy(selectedClassId = cls)) }
                )
            }

            if (template.dataSource == TemplateDataSource.STUDENTS || template.dataSource == TemplateDataSource.CLASS_SUMMARY || !template.showTable) {
                val activeTerm = TM_TERM_OPTIONS.firstOrNull { it.first == template.selectedTerm } ?: TM_TERM_OPTIONS[2]
                CompactOptionDropdown(
                    label = "পরীক্ষা / প্রান্তিক",
                    valueText = activeTerm.second,
                    options = TM_TERM_OPTIONS,
                    isSelected = { it.first == activeTerm.first },
                    optionLabel = { it.second },
                    onSelect = { (t, _) -> onUpdateTemplate(template.copy(selectedTerm = t)) }
                )
            }

            if (template.dataSource == TemplateDataSource.ATTENDANCE_CLASS) {
                if (attendanceMonths.isEmpty()) {
                    Text("এখনো কোনো মাসের হাজিরা সংরক্ষিত নেই।", fontSize = 11.sp, color = SlateMuted)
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
                        onSelect = { mf -> onUpdateTemplate(template.copy(attendanceYear = mf.year, attendanceMonth = mf.month)) }
                    )
                }
            }

            if (template.dataSource == TemplateDataSource.CUSTOM_BLANK) {
                SummaryStepperRow(
                    label = "কমপক্ষে কতটি ফাঁকা সারি",
                    valueText = bn(template.safeMinBlankRows.toString()),
                    onDecrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows - 1).coerceAtLeast(1))) },
                    onIncrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows + 1).coerceAtMost(60))) },
                    canDecrement = template.safeMinBlankRows > 1,
                    canIncrement = template.safeMinBlankRows < 60
                )
            }

            SummarySegmentedRow(
                label = "সংখ্যার ভাষা",
                options = TabulationNumeralMode.entries,
                selected = template.numeralMode,
                optionLabel = { if (it == TabulationNumeralMode.BENGALI) "বাংলা (১২৩)" else "English (123)" },
                onSelect = { onUpdateTemplate(template.copy(numeralMode = it)) }
            )
        }

        // 3. Selective Fetch Groups
        val enabledCount = TemplateFetchGroup.entries.count { template.isFetchGroupEnabled(it) }
        TmCollapsibleGroupCard(
            title = "কোন তথ্য নিজে থেকেই বসবে",
            summary = "${bn(enabledCount.toString())}/${bn(TemplateFetchGroup.entries.size.toString())}টি চালু",
            badgeText = "${bn(enabledCount.toString())}/${bn(TemplateFetchGroup.entries.size.toString())}",
            icon = Icons.Rounded.ToggleOn,
            expanded = expandGroups,
            onToggle = { expandGroups = !expandGroups },
            testTag = "template_maker_group_fetch_toggles"
        ) {
            TemplateFetchGroup.entries.forEach { group ->
                val enabled = template.isFetchGroupEnabled(group)
                SummarySwitchRow(
                    title = group.labelBn,
                    subtitle = if (enabled) "চালু — আপনার তথ্য (${group.descBn})" else "বন্ধ — আগের লেখা বা ফাঁকা থাকবে",
                    checked = enabled,
                    onCheckedChange = { on ->
                        val next = if (on) template.disabledFetchGroups - group.name else template.disabledFetchGroups + group.name
                        onUpdateTemplate(template.copy(disabledFetchGroups = next))
                    }
                )
            }
        }

        // 4. Replace Another School's Info / Find & Replace
        TmCollapsibleGroupCard(
            title = "অন্য স্কুলের তথ্য বদলান",
            summary = if (template.detectedSamples.isEmpty()) "পুরোনো লেখা খুঁজে নিজেরটা বসান" else "${bn(template.detectedSamples.size.toString())}টি পুরোনো লেখা পাওয়া গেছে",
            badgeText = if (template.detectedSamples.isEmpty()) null else bn(template.detectedSamples.size.toString()),
            icon = Icons.Rounded.FindReplace,
            iconTint = IndigoOffice,
            iconBg = IndigoSoft,
            expanded = expandReplace,
            onToggle = { expandReplace = !expandReplace },
            testTag = "template_maker_group_replace_info"
        ) {
            val quickFinds = remember(template.detectedSamples, template.headerLines) {
                val list = linkedSetOf<String>()
                template.detectedSamples.values.forEach { v -> val t = v.trim(); if (t.length >= 2) list.add(t) }
                template.headerLines.forEach { h -> val t = h.text.trim(); if (t.length >= 3 && !t.contains("{{")) list.add(t) }
                list.toList()
            }
            if (quickFinds.isNotEmpty()) {
                Text("পাওয়া লেখা (ট্যাপ করে বাছুন):", fontSize = 10.5.sp, color = SlateMuted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    quickFinds.forEach { sample ->
                        Surface(
                            onClick = { findText = sample },
                            color = IndigoSoft.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(sample, fontSize = 11.sp, color = IndigoOffice, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            Button(
                enabled = template.enabledFetchGroups().isNotEmpty(),
                onClick = {
                    val groups = template.enabledFetchGroups()
                    onRequestConfirm(
                        TmConfirmAction(
                            title = "নিজের তথ্যে বদলাবেন?",
                            message = "চালু থাকা ${bn(groups.size.toString())}টি অংশের পুরোনো নমুনা লেখা বদলে আপনার বিদ্যালয় ও শিক্ষার্থীর আসল তথ্য বসবে।",
                            confirmLabel = "বদলান",
                            isDestructive = false,
                            onConfirm = {
                                val (updated, hits) = TemplateMakerDataBindings.applySmartSampleReplacement(template, groups)
                                onUpdateTemplate(updated)
                                onShowMessage(
                                    if (hits > 0) "${bn(hits.toString())}টি জায়গায় আপনার আসল তথ্য বসানো হয়েছে"
                                    else "বদলানোর মতো নতুন নমুনা লেখা পাওয়া যায়নি"
                                )
                            }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("নিজের স্কুলের তথ্যে বদলান", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            OutlinedTextField(
                value = findText,
                onValueChange = { findText = it },
                label = { Text("পুরোনো লেখা খুঁজুন (স্কুল বা ছাত্রের নাম)", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = replaceText,
                    onValueChange = { replaceText = it },
                    label = { Text("নতুন লেখা বা স্বয়ংক্রিয় তথ্য", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { showReplaceTokenPicker = true },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = "স্বয়ংক্রিয় তথ্য যোগ করুন", tint = IndigoOffice, modifier = Modifier.size(18.dp))
                }
            }
            OutlinedButton(
                enabled = findText.trim().isNotEmpty(),
                onClick = {
                    val needle = findText.trim()
                    val rep = replaceText
                    onRequestConfirm(
                        TmConfirmAction(
                            title = "সব জায়গায় বদলাবেন?",
                            message = "\"${needle.take(40)}\" এর পরিবর্তে \"${rep.ifBlank { "(ফাঁকা)" }.take(40)}\" বসানো হবে।",
                            confirmLabel = "বদলান",
                            isDestructive = false,
                            onConfirm = {
                                val (updated, count) = TemplateMakerDataBindings.replaceLiteralEverywhere(template, needle, rep)
                                onUpdateTemplate(updated)
                                onShowMessage(
                                    if (count > 0) "${bn(count.toString())}টি জায়গায় বদলানো হয়েছে"
                                    else "এই লেখাটি টেমপ্লেটে পাওয়া যায়নি"
                                )
                            }
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("সব জায়গায় বদলান", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onRequestFetchData,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("নতুন করে তথ্য আনুন / আগের অবস্থায় ফিরুন", fontSize = 11.5.sp, color = TealDark)
            }
        }

        // 5. Editable Fetched Fields
        val displayKeys = remember(docSpec.usedTokens, showAllTokens, template.fetchedFieldOverrides) {
            val set = linkedSetOf<String>()
            set.addAll(docSpec.usedTokens)
            set.addAll(template.fetchedFieldOverrides.keys)
            if (showAllTokens) {
                TemplateFieldCatalog.ALL_TOKENS.forEach { if (it.group != null) set.add(it.key) }
            }
            set.toList()
        }
        TmCollapsibleGroupCard(
            title = "স্বয়ংক্রিয় তথ্য ঠিক করুন",
            summary = "${bn(docSpec.usedTokens.size.toString())}টি ব্যবহৃত · ${bn(template.fetchedFieldOverrides.size.toString())}টি বদলানো",
            badgeText = if (template.fetchedFieldOverrides.isEmpty()) null else bn(template.fetchedFieldOverrides.size.toString()),
            icon = Icons.Rounded.EditNote,
            expanded = expandFields,
            onToggle = { expandFields = !expandFields },
            testTag = "template_maker_group_fetched_fields"
        ) {
            SummarySwitchRow(
                title = "সব তথ্যের ঘর দেখান",
                checked = showAllTokens,
                onCheckedChange = { showAllTokens = it }
            )
            if (displayKeys.isEmpty()) {
                Text("এই টেমপ্লেটে এখনো কোনো স্বয়ংক্রিয় তথ্য যোগ করা হয়নি।", fontSize = 11.5.sp, color = SlateMuted)
            } else {
                displayKeys.forEach { key ->
                    val isEdited = template.fetchedFieldOverrides.containsKey(key)
                    val grp = TemplateFieldCatalog.tokenGroup(key)
                    val isGroupOff = grp != null && !template.isFetchGroupEnabled(grp)
                    val isMissing = key in docSpec.missingTokens
                    val currentVal = if (isEdited) template.fetchedFieldOverrides[key].orEmpty() else docSpec.resolvedPlaceholders[key].orEmpty()
                    val badge = when {
                        isEdited -> "বদলানো" to (IndigoSoft to IndigoOffice)
                        isGroupOff -> "বন্ধ" to (SlateBg to SlateMuted)
                        isMissing || currentVal.isBlank() -> "ফাঁকা" to (AmberBg to AmberNotice)
                        else -> "অটো" to (EmeraldSoft to EmeraldGrade)
                    }
                    OutlinedTextField(
                        value = currentVal,
                        onValueChange = { txt ->
                            onUpdateTemplate(template.copy(fetchedFieldOverrides = template.fetchedFieldOverrides + (key to txt)))
                        },
                        label = {
                            Text("${TemplateFieldCatalog.tokenLabel(key, settings)} (${badge.first})", fontSize = 10.5.sp)
                        },
                        trailingIcon = if (isEdited) {
                            {
                                IconButton(
                                    onClick = {
                                        onRequestConfirm(
                                            TmConfirmAction(
                                                title = "আগের তথ্যে ফিরবেন?",
                                                message = "\"${TemplateFieldCatalog.tokenLabel(key, settings)}\" এর হাতে লেখা পরিবর্তন মুছে অ্যাপের আসল তথ্য বসবে।",
                                                confirmLabel = "ফেরান",
                                                isDestructive = true,
                                                onConfirm = {
                                                    onUpdateTemplate(template.copy(fetchedFieldOverrides = template.fetchedFieldOverrides - key))
                                                }
                                            )
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "আগের অটো তথ্য ফেরান", tint = TealPrimary, modifier = Modifier.size(17.dp))
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (template.fetchedFieldOverrides.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "সব পরিবর্তন মুছবেন?",
                                message = "${bn(template.fetchedFieldOverrides.size.toString())}টি ঘরের হাতে লেখা পরিবর্তন মুছে অ্যাপের আসল তথ্য বসবে।",
                                confirmLabel = "মুছুন",
                                isDestructive = true,
                                onConfirm = {
                                    onUpdateTemplate(template.copy(fetchedFieldOverrides = emptyMap()))
                                    onShowMessage("সব পরিবর্তন মুছে আগের তথ্য ফেরানো হয়েছে")
                                }
                            )
                        )
                    },
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("সব পরিবর্তন মুছে আগের তথ্য ফেরান (${bn(template.fetchedFieldOverrides.size.toString())})", color = RoseDanger, fontSize = 11.5.sp)
                }
            }
        }
    }

    if (showReplaceTokenPicker) {
        TmTokenPickerDialog(
            settings = settings,
            onPickToken = { token -> replaceText += token },
            onDismiss = { showReplaceTokenPicker = false }
        )
    }
}

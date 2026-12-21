package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AgeCalcNumeralMode
import com.kgps.result.AgeCalcTab
import com.kgps.result.AgeCalcWeekendMode
import com.kgps.result.ChildSurveyLocalStore
import com.kgps.result.Settings
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.activeClassIds
import com.kgps.result.classSortOrder
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private fun ageCalcTabIcon(tab: AgeCalcTab): ImageVector = when (tab) {
    AgeCalcTab.AGE -> Icons.Rounded.Cake
    AgeCalcTab.COMPARE -> Icons.Rounded.CompareArrows
    AgeCalcTab.DIFF -> Icons.Rounded.DateRange
    AgeCalcTab.ADD_SUB -> Icons.Rounded.AddCircleOutline
    AgeCalcTab.CLASS_CHECK -> Icons.Rounded.Groups
}

@Composable
fun AgeDateCalculatorScreen(
    students: List<Student>,
    settings: Settings,
    allowedClassIds: List<Int>,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)

    val today = remember { StudentProfileHelper.todayLocalDate() }
    val academicYear = remember(settings.year) { StudentProfileHelper.resolveAcademicYearNumber(settings) }
    val jan1Cutoff = remember(academicYear) { SimpleCalendarDate(academicYear, 1, 1) }
    val configuredBase = remember(settings.resultRules.ageBaseDate, academicYear) {
        StudentProfileHelper.resolveEffectiveAgeBaseDate(settings)
    }

    val safeClassIds = remember(allowedClassIds, settings.customClasses) {
        allowedClassIds.ifEmpty { activeClassIds(settings) }
    }
    val sortedStudents = remember(students, settings, safeClassIds) {
        val allowedSet = safeClassIds.toSet()
        students.filter { it.cls in allowedSet }
            .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }, { it.name }))
    }

    var activeTab by rememberSaveable { mutableStateOf(AgeCalcTab.AGE) }
    var numeralMode by rememberSaveable { mutableStateOf(AgeCalcNumeralMode.BENGALI) }
    var weekendMode by rememberSaveable { mutableStateOf(AgeCalcWeekendMode.FRI_SAT) }

    // Lazy-load Child Survey only when user opens a picker
    var surveyRequested by rememberSaveable { mutableStateOf(false) }
    val surveyDb = remember(ctx, settings, surveyRequested) {
        if (surveyRequested) ChildSurveyLocalStore.load(ctx, settings) else null
    }

    // Age tab state
    var ageSubject by remember {
        mutableStateOf(
            AgeSubjectSelection(
                kind = AgeSubjectKind.CUSTOM,
                label = "",
                dob = SimpleCalendarDate((today.year - 6).coerceAtLeast(1950), 1, 1)
            )
        )
    }
    var ageDob by remember { mutableStateOf(SimpleCalendarDate((today.year - 6).coerceAtLeast(1950), 1, 1)) }
    var ageAsOf by remember { mutableStateOf(today) }
    var cutoffEnabled by rememberSaveable { mutableStateOf(true) }
    var cutoffMinY by rememberSaveable { mutableIntStateOf(6) }
    var cutoffMinM by rememberSaveable { mutableIntStateOf(0) }
    var cutoffUseMax by rememberSaveable { mutableStateOf(false) }
    var cutoffMaxY by rememberSaveable { mutableIntStateOf(12) }
    var cutoffMaxM by rememberSaveable { mutableIntStateOf(0) }

    // Compare tab state
    var cmpSubjectA by remember {
        mutableStateOf(AgeSubjectSelection(label = "১ম ব্যক্তি", dob = SimpleCalendarDate((today.year - 8).coerceAtLeast(1950), 3, 15)))
    }
    var cmpDobA by remember { mutableStateOf(SimpleCalendarDate((today.year - 8).coerceAtLeast(1950), 3, 15)) }
    var cmpSubjectB by remember {
        mutableStateOf(AgeSubjectSelection(label = "২য় ব্যক্তি", dob = SimpleCalendarDate((today.year - 6).coerceAtLeast(1950), 7, 10)))
    }
    var cmpDobB by remember { mutableStateOf(SimpleCalendarDate((today.year - 6).coerceAtLeast(1950), 7, 10)) }
    var cmpAsOf by remember { mutableStateOf(today) }

    // Diff tab state
    var diffStart by remember { mutableStateOf(jan1Cutoff) }
    var diffEnd by remember { mutableStateOf(today) }

    // Add/Sub tab state
    var shiftBase by remember { mutableStateOf(today) }
    var shiftSubtract by rememberSaveable { mutableStateOf(false) }
    var shiftY by rememberSaveable { mutableIntStateOf(0) }
    var shiftM by rememberSaveable { mutableIntStateOf(0) }
    var shiftW by rememberSaveable { mutableIntStateOf(0) }
    var shiftD by rememberSaveable { mutableIntStateOf(30) }

    // Class check tab state
    var classFilterId by rememberSaveable { mutableStateOf<Int?>(safeClassIds.firstOrNull()) }
    var classCutoffDate by remember { mutableStateOf(configuredBase) }

    var pickerTarget by remember { mutableStateOf<String?>(null) } // "age", "cmpA", "cmpB"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header strip with Bangla / English numeral toggle (default Bangla)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "বয়স ও তারিখ হিসাব",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "শিক্ষার্থী বা যেকোনো তারিখে তাৎক্ষণিক হিসাব",
                        fontSize = 10.5.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(modifier = Modifier.padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        AgeCalcNumeralMode.entries.forEach { m ->
                            val selected = numeralMode == m
                            Surface(
                                onClick = { numeralMode = m },
                                color = if (selected) TealPrimary else Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("age_calc_numeral_${m.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(
                                        text = m.toggleShort,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else SlateText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5-Tab Bar (all visible without horizontal scrolling)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp).testTag("age_calc_tab_row"),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                AgeCalcTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        onClick = { activeTab = tab },
                        color = if (selected) TealPrimary else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("age_calc_tab_${tab.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = ageCalcTabIcon(tab),
                                contentDescription = null,
                                tint = if (selected) Color.White else TealDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = tab.labelBn,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) Color.White else SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Tab Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                AgeCalcTab.AGE -> AgeCalcAgeTab(
                    subject = ageSubject,
                    dob = ageDob,
                    asOf = ageAsOf,
                    today = today,
                    jan1Cutoff = jan1Cutoff,
                    configuredBase = configuredBase,
                    students = sortedStudents,
                    settings = settings,
                    numeralMode = numeralMode,
                    cutoffEnabled = cutoffEnabled,
                    cutoffMinY = cutoffMinY,
                    cutoffMinM = cutoffMinM,
                    cutoffUseMax = cutoffUseMax,
                    cutoffMaxY = cutoffMaxY,
                    cutoffMaxM = cutoffMaxM,
                    onPickStudentOrSurvey = {
                        surveyRequested = true
                        pickerTarget = "age"
                    },
                    onSelectStudentDirect = { st ->
                        val parsed = com.kgps.result.AgeDateCalculatorEngine.parseFlexibleDate(
                            StudentProfileHelper.resolveDob(st, settings)
                        )
                        ageSubject = AgeSubjectSelection(
                            kind = AgeSubjectKind.STUDENT,
                            id = st.id,
                            label = st.name.ifBlank { "নামহীন" },
                            subLabel = "${com.kgps.result.classShortBn(st.cls, settings)} · রোল ${com.kgps.result.AgeDateCalculatorEngine.formatNum(st.roll, numeralMode)}",
                            dob = parsed,
                            missingDob = parsed == null
                        )
                        if (parsed != null) ageDob = parsed
                    },
                    onClearSubject = {
                        ageSubject = AgeSubjectSelection(kind = AgeSubjectKind.CUSTOM, dob = ageDob)
                    },
                    onDobChange = { next ->
                        ageDob = next
                        ageSubject = AgeSubjectSelection(kind = AgeSubjectKind.CUSTOM, dob = next)
                    },
                    onAsOfChange = { ageAsOf = it },
                    onCutoffEnabledChange = { cutoffEnabled = it },
                    onCutoffRuleChange = { minY, minM, useMax, maxY, maxM ->
                        cutoffMinY = minY; cutoffMinM = minM; cutoffUseMax = useMax; cutoffMaxY = maxY; cutoffMaxM = maxM
                    },
                    onShowMessage = onShowMessage
                )

                AgeCalcTab.COMPARE -> AgeCalcCompareTab(
                    subjectA = cmpSubjectA,
                    dobA = cmpDobA,
                    subjectB = cmpSubjectB,
                    dobB = cmpDobB,
                    asOf = cmpAsOf,
                    today = today,
                    jan1Cutoff = jan1Cutoff,
                    numeralMode = numeralMode,
                    onPickA = { surveyRequested = true; pickerTarget = "cmpA" },
                    onPickB = { surveyRequested = true; pickerTarget = "cmpB" },
                    onDobAChange = {
                        cmpDobA = it
                        cmpSubjectA = AgeSubjectSelection(label = "১ম তারিখ", dob = it)
                    },
                    onDobBChange = {
                        cmpDobB = it
                        cmpSubjectB = AgeSubjectSelection(label = "২য় তারিখ", dob = it)
                    },
                    onSwap = {
                        val tmpS = cmpSubjectA; val tmpD = cmpDobA
                        cmpSubjectA = cmpSubjectB; cmpDobA = cmpDobB
                        cmpSubjectB = tmpS; cmpDobB = tmpD
                    },
                    onAsOfChange = { cmpAsOf = it },
                    onShowMessage = onShowMessage
                )

                AgeCalcTab.DIFF -> AgeCalcDiffTab(
                    start = diffStart,
                    end = diffEnd,
                    today = today,
                    jan1Cutoff = jan1Cutoff,
                    weekendMode = weekendMode,
                    numeralMode = numeralMode,
                    onStartChange = { diffStart = it },
                    onEndChange = { diffEnd = it },
                    onSwap = { val t = diffStart; diffStart = diffEnd; diffEnd = t },
                    onWeekendModeChange = { weekendMode = it },
                    onShowMessage = onShowMessage
                )

                AgeCalcTab.ADD_SUB -> AgeCalcAddSubTab(
                    baseDate = shiftBase,
                    today = today,
                    subtract = shiftSubtract,
                    years = shiftY,
                    months = shiftM,
                    weeks = shiftW,
                    days = shiftD,
                    numeralMode = numeralMode,
                    onBaseChange = { shiftBase = it },
                    onSubtractChange = { shiftSubtract = it },
                    onValuesChange = { y, m, w, d -> shiftY = y; shiftM = m; shiftW = w; shiftD = d },
                    onShowMessage = onShowMessage
                )

                AgeCalcTab.CLASS_CHECK -> AgeCalcClassCheckTab(
                    students = sortedStudents,
                    settings = settings,
                    availableClassIds = safeClassIds,
                    selectedClassId = classFilterId,
                    cutoffDate = classCutoffDate,
                    today = today,
                    jan1Cutoff = jan1Cutoff,
                    configuredBase = configuredBase,
                    minYears = cutoffMinY,
                    minMonths = cutoffMinM,
                    useMax = cutoffUseMax,
                    maxYears = cutoffMaxY,
                    maxMonths = cutoffMaxM,
                    numeralMode = numeralMode,
                    onClassChange = { classFilterId = it },
                    onCutoffDateChange = { classCutoffDate = it },
                    onCutoffRuleChange = { minY, minM, uMax, maxY, maxM ->
                        cutoffMinY = minY; cutoffMinM = minM; cutoffUseMax = uMax; cutoffMaxY = maxY; cutoffMaxM = maxM
                    },
                    onOpenStudent = { row ->
                        val st = row.student
                        ageSubject = AgeSubjectSelection(
                            kind = AgeSubjectKind.STUDENT,
                            id = st.id,
                            label = st.name.ifBlank { "নামহীন" },
                            subLabel = "${com.kgps.result.classShortBn(st.cls, settings)} · রোল ${com.kgps.result.AgeDateCalculatorEngine.formatNum(st.roll, numeralMode)}",
                            dob = row.dob,
                            missingDob = row.dob == null
                        )
                        if (row.dob != null) ageDob = row.dob
                        ageAsOf = classCutoffDate
                        activeTab = AgeCalcTab.AGE
                    }
                )
            }
        }
    }

    pickerTarget?.let { target ->
        val title = when (target) {
            "cmpA" -> "১ম ব্যক্তি বাছুন"
            "cmpB" -> "২য় ব্যক্তি বাছুন"
            else -> "শিক্ষার্থী বা শিশু বাছুন"
        }
        AgeSubjectPickerDialog(
            title = title,
            students = sortedStudents,
            surveyChildren = surveyDb?.children.orEmpty(),
            surveyHouseholds = surveyDb?.households.orEmpty(),
            settings = settings,
            availableClassIds = safeClassIds,
            numeralMode = numeralMode,
            onPick = { sel ->
                when (target) {
                    "age" -> {
                        ageSubject = sel
                        if (sel.dob != null) ageDob = sel.dob
                        else onShowMessage("এই রেকর্ডে জন্মতারিখ দেওয়া নেই")
                    }
                    "cmpA" -> {
                        cmpSubjectA = sel
                        if (sel.dob != null) cmpDobA = sel.dob
                        else onShowMessage("১ম ব্যক্তির জন্মতারিখ দেওয়া নেই")
                    }
                    "cmpB" -> {
                        cmpSubjectB = sel
                        if (sel.dob != null) cmpDobB = sel.dob
                        else onShowMessage("২য় ব্যক্তির জন্মতারিখ দেওয়া নেই")
                    }
                }
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AbsentFailPolicy
import com.kgps.result.AnnualPassAggregationMode
import com.kgps.result.DEFAULT_CORE_LOWER_SUBJECTS
import com.kgps.result.DEFAULT_CORE_UPPER_SUBJECTS
import com.kgps.result.FailIndicatorStyle
import com.kgps.result.MarkDecimalPrecision
import com.kgps.result.OFFICIAL_EVAL_GUIDELINES
import com.kgps.result.ResultEvaluationRules
import com.kgps.result.ResultRulesEngine
import com.kgps.result.RollOrderSequence
import com.kgps.result.SubjectComponentPassMode
import com.kgps.result.TermPassFailFormat
import com.kgps.result.TermPassFailSummary
import com.kgps.result.bn
import com.kgps.result.fmt
import com.kgps.result.fmtEn
import com.kgps.result.fromBn
import com.kgps.result.roundMark
import com.kgps.result.subjectsFor
import com.kgps.result.ui.components.TrackedGroupBox
import com.kgps.result.ui.components.TrackedGroupInfo
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

private const val GROUP_PASS = "pass"
private const val GROUP_CORE_SUBJECTS = "core_subjects"
private const val GROUP_MERIT = "merit"
private const val GROUP_ATTENDANCE_TERM = "attendance_term"
private const val GROUP_GUIDELINES = "guidelines"

private val ALL_RULE_GROUPS = setOf(
    GROUP_PASS,
    GROUP_CORE_SUBJECTS,
    GROUP_MERIT,
    GROUP_ATTENDANCE_TERM,
    GROUP_GUIDELINES
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsRulesTab(
    rules: ResultEvaluationRules,
    isAdmin: Boolean,
    onUpdateRules: (ResultEvaluationRules) -> Unit,
    onShowMessage: (String) -> Unit,
    contentRootY: () -> Float = { 0f },
    trackedGroups: MutableMap<String, TrackedGroupInfo>? = null,
    activeRuleGroupKey: String? = null,
    onOpenRuleGroup: ((String) -> Unit)? = null,
    isScrolling: () -> Boolean = { false },
    browseLocked: Boolean = false,
    onBlockedTap: () -> Unit = {},
    onUnlockBrowseLock: (() -> Unit)? = null,
    focusedGroupRequest: Pair<String, Long>? = null
) {
    val chromeDrillDown = onOpenRuleGroup != null
    var expandedGroups by remember { mutableStateOf(emptySet<String>()) }
    var expandedGuidelineId by remember { mutableStateOf<String?>(null) }
    var showCustomCoreSubjectPicker by remember { mutableStateOf(false) }
    var attendanceInputText by remember(rules.minAttendancePct) {
        mutableStateOf(fmtEn(rules.minAttendancePct))
    }
    var confirmDisablePrevRoll by remember { mutableStateOf(false) }
    var confirmResetDefaults by remember { mutableStateOf(false) }

    val lowerAllSubs = remember { subjectsFor(1, "ইসলাম") }
    val upperAllSubs = remember { subjectsFor(3, "ইসলাম") }
    val activeLowerKeys = rules.effectiveLowerCoreKeys()
    val activeUpperKeys = rules.effectiveUpperCoreKeys()
    val lowerSelectedSubs = remember(activeLowerKeys, lowerAllSubs) {
        lowerAllSubs.filter { it.key in activeLowerKeys }.ifEmpty { lowerAllSubs }
    }
    val upperSelectedSubs = remember(activeUpperKeys, upperAllSubs) {
        upperAllSubs.filter { it.key in activeUpperKeys }.ifEmpty { upperAllSubs }
    }
    val lowerEvalFullMarks = lowerSelectedSubs.sumOf { it.max }
    val upperEvalFullMarks = upperSelectedSubs.sumOf { it.max }

    LaunchedEffect(rules.minAttendancePct) {
        attendanceInputText = fmtEn(rules.minAttendancePct)
    }

    LaunchedEffect(focusedGroupRequest) {
        val rawKey = focusedGroupRequest?.first?.trim()?.lowercase().orEmpty()
        if (rawKey.isEmpty()) return@LaunchedEffect
        val normalized = rawKey.removePrefix("rules_")
        val target = when {
            normalized == "pass" || normalized == GROUP_PASS -> GROUP_PASS
            normalized == "core" || normalized == "core_subjects" || normalized == GROUP_CORE_SUBJECTS -> GROUP_CORE_SUBJECTS
            normalized == "merit" || normalized == GROUP_MERIT -> GROUP_MERIT
            normalized == "attendance" || normalized == "attendance_terms" || normalized == "attendance_term" || normalized == GROUP_ATTENDANCE_TERM -> GROUP_ATTENDANCE_TERM
            normalized == "guidelines" || normalized == GROUP_GUIDELINES -> GROUP_GUIDELINES
            else -> null
        }
        if (target != null) {
            expandedGroups = setOf(target)
        }
    }

    fun applyRulesUpdate(next: ResultEvaluationRules, toast: String? = null) {
        if (!isAdmin) {
            onShowMessage("শর্তাবলী পরিবর্তনের অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        onUpdateRules(next)
        if (toast != null) onShowMessage(toast)
    }

    fun toggleGroup(groupId: String) {
        expandedGroups = if (groupId in expandedGroups) emptySet() else setOf(groupId)
    }

    val allExpanded = expandedGroups.containsAll(ALL_RULE_GROUPS)

    val effAbsentPolicy = rules.effectiveAbsentFailPolicy()
    val passActiveCount = listOf(
        rules.subjectPassRuleEnabled,
        rules.specialNeedsRuleEnabled,
        effAbsentPolicy != AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
    ).count { it }

    val safeMaxFailLimit = rules.meritMaxFailSubCount.coerceIn(-1, 12)
    val meritLimitBadge = when {
        safeMaxFailLimit == 0 -> "০ ফেল (সব পাশ)"
        safeMaxFailLimit > 0 -> "≤${bn(safeMaxFailLimit.toString())} ফেল"
        else -> null
    }
    val meritTierLabel = when {
        !rules.meritRankForFailedStudents -> "শুধু উত্তীর্ণ"
        rules.meritTierAllSubPassFirst && rules.meritTierAvgPassEnabled -> "৩ স্তর"
        rules.meritTierAllSubPassFirst || rules.meritTierAvgPassEnabled -> "২ স্তর"
        else -> "শুধু নম্বর"
    }

    val attendanceOn = rules.attendanceRuleEnabled && rules.promotionCheckAttendance
    val ignoredCount = OFFICIAL_EVAL_GUIDELINES.count { item ->
        when (item.id) {
            "GOVT_3_1_ATTENDANCE" -> item.id in rules.ignoredGuidelineIds || !rules.attendanceRuleEnabled
            "GOVT_3_2_PASS" -> item.id in rules.ignoredGuidelineIds ||
                (!rules.subjectPassRuleEnabled && !rules.promotionCheckAvgPass)
            "GOVT_3_4_ABSENT" -> item.id in rules.ignoredGuidelineIds || effAbsentPolicy == AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
            "GOVT_4_2_PROGRESS" -> item.id in rules.ignoredGuidelineIds || !rules.dynamicTermAveraging
            else -> item.id in rules.ignoredGuidelineIds
        }
    }
    val activeGuidelineCount = OFFICIAL_EVAL_GUIDELINES.size - ignoredCount

    val isDefaultPreset = rules == ResultEvaluationRules()
    val isStrictPreset = rules.attendanceRuleEnabled &&
        rules.promotionCheckAttendance &&
        rules.promotionCheckAllSubjects &&
        rules.promotionCheckAvgPass &&
        rules.subjectPassRuleEnabled &&
        rules.subjectComponentPassMode == SubjectComponentPassMode.COMBINED &&
        rules.annualPassAggregationMode == AnnualPassAggregationMode.ANNUAL_AVG_TOTAL &&
        effAbsentPolicy == AbsentFailPolicy.ANY_ABSENT_IS_FAIL &&
        rules.meritTierAllSubPassFirst &&
        rules.meritTierAvgPassEnabled
    val isFlexiblePreset = !rules.attendanceRuleEnabled &&
        !rules.promotionCheckAttendance &&
        !rules.promotionCheckAllSubjects &&
        rules.promotionCheckAvgPass &&
        !rules.meritTierAllSubPassFirst &&
        rules.meritTierAvgPassEnabled &&
        rules.subjectComponentPassMode == SubjectComponentPassMode.COMBINED &&
        rules.annualPassAggregationMode == AnnualPassAggregationMode.ANNUAL_AVG_TOTAL &&
        effAbsentPolicy == AbsentFailPolicy.ANY_ABSENT_IS_FAIL
    val isCombinedAvgPassPreset = !rules.attendanceRuleEnabled &&
        !rules.promotionCheckAttendance &&
        rules.promotionCheckAvgPass &&
        !rules.promotionCheckAllSubjects &&
        rules.subjectPassRuleEnabled &&
        rules.subjectComponentPassMode == SubjectComponentPassMode.COMBINED &&
        rules.annualPassAggregationMode == AnnualPassAggregationMode.ANNUAL_AVG_TOTAL &&
        effAbsentPolicy == AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES &&
        rules.meritTierAllSubPassFirst &&
        rules.meritTierAvgPassEnabled &&
        rules.meritFailSubCountPriority &&
        rules.meritRankForFailedStudents
    val isComponentStrictPreset = rules.subjectPassRuleEnabled &&
        rules.subjectComponentPassMode == SubjectComponentPassMode.BOTH_SEPARATE &&
        rules.annualPassAggregationMode == AnnualPassAggregationMode.ANNUAL_AVG_COMPONENTS &&
        effAbsentPolicy == AbsentFailPolicy.ANY_ABSENT_IS_FAIL

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isAdmin) {
            Surface(
                color = AmberBg,
                border = BorderStroke(1.dp, AmberBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "আপনি 'শিক্ষক' ভূমিকায় আছেন — শর্তাবলী দেখতে পারবেন, তবে পরিবর্তন শুধুমাত্র অ্যাডমিন করতে পারবেন।",
                    fontSize = 11.sp,
                    color = AmberNotice,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        // ১. এক নজরে সক্রিয় শর্তসার ও দ্রুত প্রিসেট
        if (!chromeDrillDown || activeRuleGroupKey == null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "সক্রিয় শর্তসার",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SlateText
                        )
                    }
                    if (!chromeDrillDown) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 32.dp)
                                .clickable {
                                    expandedGroups = if (allExpanded) emptySet() else ALL_RULE_GROUPS
                                }
                                .testTag("rules_toggle_all_groups_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                    contentDescription = null,
                                    tint = TealDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    if (allExpanded) "সব বন্ধ" else "সব খুলুন",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark
                                )
                            }
                        }
                    }
                }

                // লাইভ স্ট্যাটাস চিপস
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SummaryChip(
                        text = if (rules.subjectPassRuleEnabled) {
                            "পাশ ${fmt(rules.regularPassPct)}% · ${rules.subjectComponentPassMode.shortLabelBn}"
                        } else {
                            "বিষয় পাশ অফ"
                        },
                        active = rules.subjectPassRuleEnabled
                    )
                    if (rules.subjectPassRuleEnabled) {
                        SummaryChip(
                            text = rules.annualPassAggregationMode.shortLabelBn,
                            active = rules.annualPassAggregationMode != AnnualPassAggregationMode.ANNUAL_AVG_TOTAL
                        )
                    }
                    SummaryChip(
                        text = if (rules.specialNeedsRuleEnabled) "বিশেষ ${fmt(rules.specialNeedsPassPct)}%" else "বিশেষ অফ",
                        active = rules.specialNeedsRuleEnabled
                    )
                    SummaryChip(
                        text = if (attendanceOn) "উপস্থিতি ${fmt(rules.minAttendancePct)}%" else "উপস্থিতি অফ",
                        active = attendanceOn
                    )
                    SummaryChip(
                        text = buildString {
                            append("মেধাক্রম: ")
                            append(meritTierLabel)
                            if (meritLimitBadge != null) append(" · $meritLimitBadge")
                            if (!rules.meritRankForFailedStudents) append(" · ফেল ক্রম অফ")
                            if (rules.jointMeritEnabled) append(" · যৌথ")
                        },
                        active = rules.meritTierAllSubPassFirst || rules.meritTierAvgPassEnabled || safeMaxFailLimit >= 0
                    )
                    SummaryChip(
                        text = if (rules.dynamicTermAveraging) "১/২/৩ প্রান্তিক গড়" else "স্থির ÷৩",
                        active = rules.dynamicTermAveraging
                    )
                    SummaryChip(
                        text = effAbsentPolicy.shortLabelBn,
                        active = effAbsentPolicy != AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
                    )
                    SummaryChip(
                        text = when {
                            !rules.coreSubjectsOnlyEnabled -> "সব বিষয় (৫০০/৭০০)"
                            rules.useCustomSubjectSelection ->
                                "কাস্টম বিষয় (${bn(lowerEvalFullMarks.toString())}/${bn(upperEvalFullMarks.toString())})"
                            else ->
                                "মূল বিষয় (${bn(lowerEvalFullMarks.toString())}/${bn(upperEvalFullMarks.toString())})"
                        },
                        active = rules.coreSubjectsOnlyEnabled
                    )
                    SummaryChip(
                        text = "দশমিক: ${rules.markDecimalPrecision.shortLabelBn}",
                        active = true
                    )
                    if (rules.anyTermPassFailDisplayEnabled()) {
                        SummaryChip(
                            text = "প্রান্তিক পা/ফে (${bn(rules.enabledTermPassFailPlaceCount().toString())} জায়গা · ${rules.termPassFailFormat.labelBn})",
                            active = true
                        )
                    }
                }

                // দ্রুত প্রিসেট
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "প্রিসেট:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted
                    )
                    FilterChip(
                        selected = isDefaultPreset,
                        enabled = isAdmin,
                        onClick = {
                            applyRulesUpdate(
                                ResultEvaluationRules(),
                                "সরকারি ডিফল্ট প্রিসেট চালু হয়েছে"
                            )
                        },
                        label = { Text("সরকারি ডিফল্ট", fontSize = 11.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(isDefaultPreset),
                        modifier = Modifier.testTag("rules_preset_default")
                    )
                    FilterChip(
                        selected = isCombinedAvgPassPreset,
                        enabled = isAdmin,
                        onClick = {
                            applyRulesUpdate(
                                rules.copy(
                                    attendanceRuleEnabled = false,
                                    promotionCheckAttendance = false,
                                    promotionCheckAvgPass = true,
                                    promotionCheckAllSubjects = false,
                                    subjectPassRuleEnabled = true,
                                    subjectComponentPassMode = SubjectComponentPassMode.COMBINED,
                                    annualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_TOTAL,
                                    absentCountsAsFail = false,
                                    absentFailPolicy = AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES,
                                    meritTierAllSubPassFirst = true,
                                    meritTierAvgPassEnabled = true,
                                    meritFailSubCountPriority = true,
                                    meritRankForFailedStudents = true,
                                    ignoredGuidelineIds = (rules.ignoredGuidelineIds - "GOVT_3_2_PASS") + "GOVT_3_4_ABSENT"
                                ),
                                "মিলিত গড়-পাস (ধারাবাহিক+সামষ্টিক ৪০%, A = ০) চালু হয়েছে"
                            )
                        },
                        label = { Text("মিলিত গড়-পাস (A = ০)", fontSize = 11.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(isCombinedAvgPassPreset),
                        modifier = Modifier.testTag("rules_preset_combined_avg_pass")
                    )
                    FilterChip(
                        selected = isComponentStrictPreset,
                        enabled = isAdmin,
                        onClick = {
                            applyRulesUpdate(
                                rules.copy(
                                    subjectPassRuleEnabled = true,
                                    subjectComponentPassMode = SubjectComponentPassMode.BOTH_SEPARATE,
                                    annualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_COMPONENTS,
                                    absentCountsAsFail = true,
                                    absentFailPolicy = AbsentFailPolicy.ANY_ABSENT_IS_FAIL,
                                    promotionCheckAvgPass = true,
                                    meritTierAllSubPassFirst = true,
                                    meritTierAvgPassEnabled = true,
                                    meritFailSubCountPriority = true,
                                    ignoredGuidelineIds = rules.ignoredGuidelineIds - setOf("GOVT_3_2_PASS", "GOVT_3_4_ABSENT")
                                ),
                                "অংশভিত্তিক কঠোর (ধারাবাহিক ৪০% + সামষ্টিক ৪০%) চালু হয়েছে"
                            )
                        },
                        label = { Text("অংশভিত্তিক (৪০% + ৪০%)", fontSize = 11.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(isComponentStrictPreset),
                        modifier = Modifier.testTag("rules_preset_component_strict")
                    )
                    FilterChip(
                        selected = isStrictPreset,
                        enabled = isAdmin,
                        onClick = {
                            applyRulesUpdate(
                                rules.copy(
                                    attendanceRuleEnabled = true,
                                    promotionCheckAttendance = true,
                                    promotionCheckAvgPass = true,
                                    promotionCheckAllSubjects = true,
                                    subjectPassRuleEnabled = true,
                                    subjectComponentPassMode = SubjectComponentPassMode.COMBINED,
                                    annualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_TOTAL,
                                    absentCountsAsFail = true,
                                    absentFailPolicy = AbsentFailPolicy.ANY_ABSENT_IS_FAIL,
                                    meritTierAllSubPassFirst = true,
                                    meritTierAvgPassEnabled = true,
                                    ignoredGuidelineIds = rules.ignoredGuidelineIds - setOf("GOVT_3_1_ATTENDANCE", "GOVT_3_2_PASS", "GOVT_3_4_ABSENT")
                                ),
                                "কঠোর নীতি (উপস্থিতি + সব বিষয় পাশ) চালু হয়েছে"
                            )
                        },
                        label = { Text("কঠোর (উপস্থিতি + সব বিষয়)", fontSize = 11.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(isStrictPreset),
                        modifier = Modifier.testTag("rules_preset_strict")
                    )
                    FilterChip(
                        selected = isFlexiblePreset,
                        enabled = isAdmin,
                        onClick = {
                            applyRulesUpdate(
                                rules.copy(
                                    attendanceRuleEnabled = false,
                                    promotionCheckAttendance = false,
                                    promotionCheckAvgPass = true,
                                    promotionCheckAllSubjects = false,
                                    subjectComponentPassMode = SubjectComponentPassMode.COMBINED,
                                    annualPassAggregationMode = AnnualPassAggregationMode.ANNUAL_AVG_TOTAL,
                                    absentCountsAsFail = true,
                                    absentFailPolicy = AbsentFailPolicy.ANY_ABSENT_IS_FAIL,
                                    meritTierAllSubPassFirst = false,
                                    meritTierAvgPassEnabled = true,
                                    ignoredGuidelineIds = rules.ignoredGuidelineIds + "GOVT_3_1_ATTENDANCE"
                                ),
                                "নমনীয় (গড় নম্বর ভিত্তিক) প্রিসেট চালু হয়েছে"
                            )
                        },
                        label = { Text("নমনীয় (শুধু গড় ৪০%)", fontSize = 11.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(isFlexiblePreset),
                        modifier = Modifier.testTag("rules_preset_flexible")
                    )
                }
            }
        }
        }

        // গ্রুপ ১: পাশ নম্বর, নির্দেশক ও অনুপস্থিতি (শর্ত ২, ৩, ৭)
        TrackedGroupBox(
            key = "rules_$GROUP_PASS",
            title = "পাশ নম্বর ও অনুপস্থিতি",
            badgeText = "${bn(passActiveCount.toString())}/৩ অন",
            icon = Icons.Rounded.VerifiedUser,
            expanded = !chromeDrillDown && GROUP_PASS in expandedGroups,
            contentRootY = contentRootY,
            trackedGroups = trackedGroups,
            onCollapse = { expandedGroups = expandedGroups - GROUP_PASS }
        ) {
        RuleGroupCard(
            title = "পাশ নম্বর ও অনুপস্থিতি",
            subtitle = "শর্ত ২ (বিষয় ${fmt(rules.regularPassPct)}%) · শর্ত ৩ (বিশেষ ৩৩%) · শর্ত ৭ (অনুপস্থিত A)",
            icon = Icons.Rounded.VerifiedUser,
            badgeText = "${bn(passActiveCount.toString())}/৩ অন",
            badgeActive = passActiveCount > 0,
            expanded = GROUP_PASS in expandedGroups,
            headerTestTag = "rules_group_pass",
            isScrolling = isScrolling,
            browseLocked = browseLocked,
            onBlockedTap = onBlockedTap,
            onUnlockBrowseLock = onUnlockBrowseLock,
            chromeDisplayMode = when {
                !chromeDrillDown -> RuleCardDisplayMode.ACCORDION
                activeRuleGroupKey == null -> RuleCardDisplayMode.CHROME_MENU_ROW
                activeRuleGroupKey == GROUP_PASS -> RuleCardDisplayMode.CHROME_SUBPAGE_BODY
                else -> RuleCardDisplayMode.HIDDEN
            },
            onToggle = {
                if (onOpenRuleGroup != null) onOpenRuleGroup(GROUP_PASS) else toggleGroup(GROUP_PASS)
            }
        ) {
            CompactRuleHeader(numberBn = "২", title = "বিষয়ভিত্তিক ${fmt(rules.regularPassPct)}% পাশ ও ফেইল নির্দেশক", icon = Icons.Rounded.Warning)
            RuleSwitchRow(
                label = "বিষয়ভিত্তিক পাশ নম্বর যাচাই (${fmt(rules.regularPassPct)}%)",
                checked = rules.subjectPassRuleEnabled,
                enabled = isAdmin,
                testTag = "rule_2_subject_pass_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(subjectPassRuleEnabled = checked))
                }
            )
            AnimatedVisibility(visible = rules.subjectPassRuleEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    RuleSwitchRow(
                        label = "নম্বর সেলে ফেইল নির্দেশক দেখান",
                        checked = rules.showFailIndicator,
                        enabled = isAdmin,
                        testTag = "rule_2_fail_indicator_switch",
                        onCheckedChange = { checked ->
                            applyRulesUpdate(rules.copy(showFailIndicator = checked))
                        }
                    )
                    if (rules.showFailIndicator) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            FailIndicatorStyle.entries.forEach { style ->
                                val selected = rules.failIndicatorStyle == style
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (isAdmin) {
                                            applyRulesUpdate(rules.copy(failIndicatorStyle = style))
                                        }
                                    },
                                    enabled = isAdmin,
                                    label = { Text(style.labelBn, fontSize = 10.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected),
                                    modifier = Modifier.testTag("rule_2_style_${style.id}")
                                )
                            }
                        }
                        Surface(
                            color = RoseBg,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("নমুনা সেল (১০০-তে ৩৪):", fontSize = 10.5.sp, color = SlateText)
                                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(5.dp)) {
                                    Text(
                                        ResultRulesEngine.formatTermTotalCell("৩৪", true, rules),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoseDanger,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "বিষয়ের অংশভিত্তিক পাস ধরন:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SubjectComponentPassMode.entries.forEach { mode ->
                            RuleRadioOptionCard(
                                title = mode.labelBn,
                                description = mode.descriptionBn,
                                selected = rules.subjectComponentPassMode == mode,
                                enabled = isAdmin,
                                testTag = "rule_2_comp_mode_${mode.id}",
                                onSelect = {
                                    applyRulesUpdate(
                                        rules.copy(subjectComponentPassMode = mode),
                                        "অংশভিত্তিক পাস ধরন '${mode.shortLabelBn}' নির্ধারিত হয়েছে"
                                    )
                                }
                            )
                        }
                    }

                    Text(
                        text = "প্রান্তিক থেকে বার্ষিক পাস হিসাব:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        AnnualPassAggregationMode.entries.forEach { mode ->
                            RuleRadioOptionCard(
                                title = mode.labelBn,
                                description = mode.descriptionBn,
                                selected = rules.annualPassAggregationMode == mode,
                                enabled = isAdmin,
                                testTag = "rule_2_annual_mode_${mode.id}",
                                onSelect = {
                                    applyRulesUpdate(
                                        rules.copy(annualPassAggregationMode = mode),
                                        "বার্ষিক পাস হিসাব '${mode.shortLabelBn}' নির্ধারিত হয়েছে"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            GroupDivider()

            CompactRuleHeader(numberBn = "৩", title = "বিশেষ চাহিদাসম্পন্ন শিক্ষার্থীর ৩৩%", icon = Icons.Rounded.AccessibilityNew)
            RuleSwitchRow(
                label = "বিশেষ শিক্ষার্থীর ৩৩% পাশ নীতি",
                sub = "৩৩% পেয়ে পাশ করলে স্বাভাবিকের আগেও রোল/মেধাক্রমে আসতে পারবে",
                checked = rules.specialNeedsRuleEnabled,
                enabled = isAdmin,
                testTag = "rule_3_special_needs_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(specialNeedsRuleEnabled = checked))
                }
            )

            GroupDivider()

            CompactRuleHeader(numberBn = "৭", title = "অনুপস্থিত (A) এবং ০ নম্বরের পার্থক্য", icon = Icons.Rounded.FactCheck)
            RuleSwitchRow(
                label = "অনুপস্থিত 'A' থাকলে বিষয় অকৃতকার্য ধরুন",
                sub = "নম্বর ঘরে 'A' এবং প্রাপ্ত '0' আলাদাভাবে সংরক্ষিত থাকে; নিচে বিস্তারিত নীতি নির্বাচন করা যাবে",
                checked = effAbsentPolicy != AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES,
                enabled = isAdmin,
                testTag = "rule_7_absent_fail_switch",
                onCheckedChange = { checked ->
                    val nextPolicy = if (checked) {
                        if (rules.absentFailPolicy == AbsentFailPolicy.WRITTEN_ABSENT_ONLY_FAIL) {
                            AbsentFailPolicy.WRITTEN_ABSENT_ONLY_FAIL
                        } else {
                            AbsentFailPolicy.ANY_ABSENT_IS_FAIL
                        }
                    } else {
                        AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
                    }
                    val nextIgnored = if (checked) {
                        rules.ignoredGuidelineIds - "GOVT_3_4_ABSENT"
                    } else {
                        rules.ignoredGuidelineIds + "GOVT_3_4_ABSENT"
                    }
                    applyRulesUpdate(
                        rules.copy(
                            absentCountsAsFail = checked,
                            absentFailPolicy = nextPolicy,
                            ignoredGuidelineIds = nextIgnored
                        )
                    )
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                AbsentFailPolicy.entries.forEach { policy ->
                    val selected = effAbsentPolicy == policy
                    RuleRadioOptionCard(
                        title = policy.labelBn,
                        description = policy.descriptionBn,
                        selected = selected,
                        enabled = isAdmin,
                        testTag = "rule_7_absent_policy_${policy.id}",
                        onSelect = {
                            val countsAsFail = policy != AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
                            val nextIgnored = if (countsAsFail) {
                                rules.ignoredGuidelineIds - "GOVT_3_4_ABSENT"
                            } else {
                                rules.ignoredGuidelineIds + "GOVT_3_4_ABSENT"
                            }
                            applyRulesUpdate(
                                rules.copy(
                                    absentFailPolicy = policy,
                                    absentCountsAsFail = countsAsFail,
                                    ignoredGuidelineIds = nextIgnored
                                ),
                                "অনুপস্থিত নীতি '${policy.shortLabelBn}' নির্ধারিত হয়েছে"
                            )
                        }
                    )
                }
            }

            GroupDivider()

            CompactRuleHeader(
                numberBn = "৭খ",
                title = "প্রান্তিক-ভেদে বিষয় পাশ/ফেল সংখ্যা (ঐচ্ছিক)",
                icon = Icons.Rounded.FactCheck
            )
            Text(
                text = "বিষয়ে মিলিত গড়ে পাশ থাকলেও ১ম, ২য় ও ৩য় প্রান্তিকে আলাদাভাবে কয়টি বিষয়ে পাশ ও ফেল করেছে তা ঐচ্ছিকভাবে দেখাবে। এতে চূড়ান্ত পাশ/ফেল বা মেধাক্রমে কোনো পরিবর্তন হবে না।",
                fontSize = 10.5.sp,
                color = SlateMuted,
                lineHeight = 14.sp
            )
            val allTermPfOn = rules.showTermPassFailInEditor &&
                rules.showTermPassFailInDashboard &&
                rules.showTermPassFailInTabulation &&
                rules.showTermPassFailInReportCard
            val noneTermPfOn = !rules.anyTermPassFailDisplayEnabled()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = allTermPfOn,
                    enabled = isAdmin,
                    onClick = {
                        applyRulesUpdate(
                            rules.copy(
                                showTermPassFailInEditor = true,
                                showTermPassFailInDashboard = true,
                                showTermPassFailInTabulation = true,
                                showTermPassFailInReportCard = true
                            ),
                            "প্রান্তিক পাশ/ফেল সব জায়গায় চালু হয়েছে"
                        )
                    },
                    label = { Text("সব জায়গায় চালু", fontSize = 10.5.sp) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(allTermPfOn),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("rule_term_pf_enable_all")
                )
                FilterChip(
                    selected = noneTermPfOn,
                    enabled = isAdmin,
                    onClick = {
                        applyRulesUpdate(
                            rules.copy(
                                showTermPassFailInEditor = false,
                                showTermPassFailInDashboard = false,
                                showTermPassFailInTabulation = false,
                                showTermPassFailInReportCard = false
                            ),
                            "প্রান্তিক পাশ/ফেল সব জায়গায় বন্ধ হয়েছে"
                        )
                    },
                    label = { Text("সব বন্ধ রাখুন", fontSize = 10.5.sp) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(noneTermPfOn),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("rule_term_pf_disable_all")
                )
            }
            RuleCheckboxRow(
                label = "১) শিক্ষার্থী এডিটর (নম্বর এন্ট্রি কার্ড)",
                sub = "শিক্ষার্থীর ফলাফল কার্ডের নিচে ১ম/২য়/৩য় প্রান্তিক অনুযায়ী পাশ-ফেল চিপ দেখাবে",
                checked = rules.showTermPassFailInEditor,
                enabled = isAdmin,
                testTag = "rule_term_pf_editor_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(showTermPassFailInEditor = checked))
                }
            )
            RuleCheckboxRow(
                label = "২) ড্যাশবোর্ড ও শিক্ষার্থী রোস্টার কার্ড",
                sub = "ড্যাশবোর্ডের মেধাক্রম সারি ও রোস্টার প্রান্তিক কার্ডে পাশ/ফেল সংখ্যা দেখাবে",
                checked = rules.showTermPassFailInDashboard,
                enabled = isAdmin,
                testTag = "rule_term_pf_dashboard_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(showTermPassFailInDashboard = checked))
                }
            )
            RuleCheckboxRow(
                label = "৩) ট্যাবুলেশন শিট (বার্ষিক ছক)",
                sub = "ট্যাবুলেশন শিটে প্রান্তিক পাশ/ফেল কলাম দেখাবে (প্রিন্ট সেটিংস থেকেও আলাদা টগল করা যাবে)",
                checked = rules.showTermPassFailInTabulation,
                enabled = isAdmin,
                testTag = "rule_term_pf_tabulation_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(showTermPassFailInTabulation = checked))
                }
            )
            RuleCheckboxRow(
                label = "৪) প্রগতিপত্র (রিপোর্ট কার্ড PDF)",
                sub = "রিপোর্ট কার্ডে প্রান্তিক-ভিত্তিক বিষয় পাশ/ফেল সারসংক্ষেপ লাইন যুক্ত করবে",
                checked = rules.showTermPassFailInReportCard,
                enabled = isAdmin,
                testTag = "rule_term_pf_report_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(showTermPassFailInReportCard = checked))
                }
            )
            Text(
                text = "প্রদর্শনের ধরন নির্বাচন করুন:",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark,
                modifier = Modifier.padding(top = 2.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TermPassFailFormat.entries.forEach { pfFormat ->
                    val selected = rules.termPassFailFormat == pfFormat
                    FilterChip(
                        selected = selected,
                        enabled = isAdmin,
                        onClick = {
                            applyRulesUpdate(
                                rules.copy(termPassFailFormat = pfFormat),
                                "প্রদর্শন ধরন: ${pfFormat.labelBn}"
                            )
                        },
                        label = { Text("${pfFormat.labelBn} (${pfFormat.exampleBn})", fontSize = 10.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("rule_term_pf_fmt_${pfFormat.id}")
                    )
                }
            }
            val sampleBreakdown = listOf(
                TermPassFailSummary(term = 1, evaluatedCount = 8, passedCount = 6, failedCount = 2),
                TermPassFailSummary(term = 2, evaluatedCount = 8, passedCount = 7, failedCount = 1),
                TermPassFailSummary(term = 3, evaluatedCount = 8, passedCount = 8, failedCount = 0)
            )
            val samplePreviewText = ResultRulesEngine.formatTermPassFailLine(
                breakdown = sampleBreakdown,
                format = rules.termPassFailFormat,
                useBengaliDigits = true
            )
            Surface(
                color = TealSoft,
                border = BorderStroke(1.dp, TealContainer),
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "নমুনা: $samplePreviewText",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
        }

        // গ্রুপ ১খ: মূল বিষয়ভিত্তিক ফলাফল ও মোট গণনা (শর্ত ৯)
        val coreBadgeText = when {
            !rules.coreSubjectsOnlyEnabled -> "সব বিষয়"
            rules.useCustomSubjectSelection ->
                "কাস্টম (${bn(lowerEvalFullMarks.toString())}/${bn(upperEvalFullMarks.toString())})"
            else ->
                "${bn(lowerEvalFullMarks.toString())}/${bn(upperEvalFullMarks.toString())} অন"
        }
        TrackedGroupBox(
            key = "rules_$GROUP_CORE_SUBJECTS",
            title = "মূল বিষয়ভিত্তিক ফলাফল",
            badgeText = coreBadgeText,
            icon = Icons.Rounded.Tune,
            expanded = !chromeDrillDown && GROUP_CORE_SUBJECTS in expandedGroups,
            contentRootY = contentRootY,
            trackedGroups = trackedGroups,
            onCollapse = { expandedGroups = expandedGroups - GROUP_CORE_SUBJECTS }
        ) {
        RuleGroupCard(
            title = "মূল বিষয়ভিত্তিক ফলাফল (${bn(lowerEvalFullMarks.toString())} / ${bn(upperEvalFullMarks.toString())})",
            subtitle = "শর্ত ৯ — শুধু মূল বিষয়ের নম্বরে মোট, গড়, পাশ/ফেল ও মেধাক্রম",
            icon = Icons.Rounded.Tune,
            badgeText = coreBadgeText,
            badgeActive = rules.coreSubjectsOnlyEnabled,
            expanded = GROUP_CORE_SUBJECTS in expandedGroups,
            headerTestTag = "rules_group_core_subjects",
            isScrolling = isScrolling,
            browseLocked = browseLocked,
            onBlockedTap = onBlockedTap,
            onUnlockBrowseLock = onUnlockBrowseLock,
            chromeDisplayMode = when {
                !chromeDrillDown -> RuleCardDisplayMode.ACCORDION
                activeRuleGroupKey == null -> RuleCardDisplayMode.CHROME_MENU_ROW
                activeRuleGroupKey == GROUP_CORE_SUBJECTS -> RuleCardDisplayMode.CHROME_SUBPAGE_BODY
                else -> RuleCardDisplayMode.HIDDEN
            },
            onToggle = {
                if (onOpenRuleGroup != null) onOpenRuleGroup(GROUP_CORE_SUBJECTS) else toggleGroup(GROUP_CORE_SUBJECTS)
            }
        ) {
            CompactRuleHeader(
                numberBn = "৯",
                title = "শুধু মূল বিষয়ের নম্বর দিয়ে ফলাফল ও মোট নির্ণয়",
                icon = Icons.Rounded.Tune
            )
            RuleSwitchRow(
                label = "শুধু মূল বিষয়ভিত্তিক ফলাফল ও মোট গণনা",
                sub = "সব বিষয়ের নম্বর প্রবেশ ও মার্কশিটে দেখাবে; তবে যোগফল, গড়, পাশ/ফেল, মেধাক্রম ও বিশ্লেষণে শুধু নির্বাচিত মূল বিষয় গণ্য হবে",
                checked = rules.coreSubjectsOnlyEnabled,
                enabled = isAdmin,
                testTag = "rule_9_core_subjects_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(coreSubjectsOnlyEnabled = checked))
                }
            )

            AnimatedVisibility(visible = rules.coreSubjectsOnlyEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (rules.useCustomSubjectSelection) {
                                    "সক্রিয় ধরন: কাস্টম নির্বাচিত বিষয়"
                                } else {
                                    "সক্রিয় ধরন: ফিক্সড নিয়ম (ডিফল্ট)"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                            Text(
                                text = "১ম–২য় শ্রেণি (${bn(lowerSelectedSubs.size.toString())} বিষয় · পূর্ণমান ${bn(lowerEvalFullMarks.toString())}): " +
                                    lowerSelectedSubs.joinToString(", ") { it.bn },
                                fontSize = 10.5.sp,
                                color = SlateText,
                                lineHeight = 14.5.sp
                            )
                            Text(
                                text = "৩য়–৫ম শ্রেণি (${bn(upperSelectedSubs.size.toString())} বিষয় · পূর্ণমান ${bn(upperEvalFullMarks.toString())}): " +
                                    upperSelectedSubs.joinToString(", ") {
                                        if (it.key == "REL") "ধর্ম শিক্ষা" else it.bn
                                    },
                                fontSize = 10.5.sp,
                                color = SlateText,
                                lineHeight = 14.5.sp
                            )
                            Text(
                                text = "অন্যান্য বিষয়ের নম্বর মার্কশিট ও ট্যাবুলেশন শিটে দেখাবে, কিন্তু মোট নম্বরে যোগ হবে না।",
                                fontSize = 10.sp,
                                color = SlateMuted,
                                lineHeight = 13.5.sp
                            )
                        }
                    }

                    RuleSwitchRow(
                        label = "গণনা-বহির্ভূত বিষয়ে ফেইল চিহ্ন দেখান",
                        sub = if (rules.excludedSubjectsShowFailIndicator) {
                            "অন — গণনা-বহির্ভূত বিষয়ে কম নম্বর বা 'A' থাকলে লাল রঙ/ফেইল চিহ্ন দেখাবে (ফলাফলে প্রভাব ফেলবে না)"
                        } else {
                            "অফ — গণনা-বহির্ভূত বিষয়ে শুধু প্রাপ্ত নম্বর/'A' দেখাবে, কোনো ফেইল চিহ্ন বা লাল রঙ আসবে না"
                        },
                        checked = rules.excludedSubjectsShowFailIndicator,
                        enabled = isAdmin,
                        testTag = "rule_9_excluded_fail_switch",
                        onCheckedChange = { checked ->
                            applyRulesUpdate(rules.copy(excludedSubjectsShowFailIndicator = checked))
                        }
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { showCustomCoreSubjectPicker = !showCustomCoreSubjectPicker }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("rule_9_custom_expand_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (rules.useCustomSubjectSelection) {
                                            "বিষয় নির্বাচনের ধরন: কাস্টম (পরিবর্তনযোগ্য)"
                                        } else {
                                            "বিষয় নির্বাচনের ধরন: ফিক্সড নিয়ম (ডিফল্ট)"
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateText
                                    )
                                    Text(
                                        text = if (showCustomCoreSubjectPicker) {
                                            "তালিকা বন্ধ করতে এখানে ট্যাপ করুন"
                                        } else {
                                            "চাইলে শ্রেণি অনুযায়ী নিজস্ব বিষয় নির্বাচন করতে ট্যাপ করুন"
                                        },
                                        fontSize = 10.sp,
                                        color = SlateMuted
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        color = if (rules.useCustomSubjectSelection) AmberBg else TealSoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (rules.useCustomSubjectSelection) AmberBorder else TealContainer
                                        ),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (rules.useCustomSubjectSelection) "কাস্টম" else "ফিক্সড",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (rules.useCustomSubjectSelection) AmberNotice else TealDark,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showCustomCoreSubjectPicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showCustomCoreSubjectPicker) "সংকুচিত করুন" else "বিস্তারিত খুলুন",
                                        tint = SlateMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showCustomCoreSubjectPicker) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))

                                    if (rules.useCustomSubjectSelection ||
                                        rules.customLowerCoreKeys != DEFAULT_CORE_LOWER_SUBJECTS ||
                                        rules.customUpperCoreKeys != DEFAULT_CORE_UPPER_SUBJECTS
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                applyRulesUpdate(
                                                    rules.copy(
                                                        useCustomSubjectSelection = false,
                                                        customLowerCoreKeys = DEFAULT_CORE_LOWER_SUBJECTS,
                                                        customUpperCoreKeys = DEFAULT_CORE_UPPER_SUBJECTS
                                                    ),
                                                    "ফিক্সড নিয়মে (১ম–২য়: ৩০০, ৩য়–৫ম: ৬০০) ফিরে গেছে"
                                                )
                                            },
                                            enabled = isAdmin,
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("rule_9_reset_fixed_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.RestartAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("ডিফল্ট ফিক্সড নিয়মে ফিরুন (৩০০ / ৬০০)", fontSize = 11.5.sp)
                                        }
                                    }

                                    Text(
                                        text = "১ম ও ২য় শ্রেণির মূল বিষয় (মোট পূর্ণমান: ${bn(lowerEvalFullMarks.toString())})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                    lowerAllSubs.forEach { sub ->
                                        val isChecked = sub.key in activeLowerKeys
                                        val labelName = if (sub.key == "REL") "ধর্ম ও নৈতিক শিক্ষা" else sub.bn
                                        RuleCheckboxRow(
                                            label = "$labelName (${bn(sub.max.toString())} নম্বর)",
                                            sub = if (isChecked) "মোট ও ফলাফলে গণ্য হবে" else "শুধু দেখাবে (গণনা-বহির্ভূত)",
                                            checked = isChecked,
                                            enabled = isAdmin,
                                            testTag = "rule_9_lower_${sub.key}",
                                            onCheckedChange = { checked ->
                                                val nextKeys = if (checked) {
                                                    activeLowerKeys + sub.key
                                                } else {
                                                    activeLowerKeys - sub.key
                                                }
                                                if (nextKeys.isEmpty()) {
                                                    onShowMessage("কমপক্ষে ১টি বিষয় নির্বাচিত থাকতে হবে")
                                                } else {
                                                    applyRulesUpdate(
                                                        rules.copy(
                                                            useCustomSubjectSelection = true,
                                                            customLowerCoreKeys = nextKeys
                                                        )
                                                    )
                                                }
                                            }
                                        )
                                    }

                                    GroupDivider()

                                    Text(
                                        text = "৩য়, ৪র্থ ও ৫ম শ্রেণির মূল বিষয় (মোট পূর্ণমান: ${bn(upperEvalFullMarks.toString())})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    upperAllSubs.forEach { sub ->
                                        val isChecked = sub.key in activeUpperKeys
                                        val labelName = if (sub.key == "REL") "ধর্ম ও নৈতিক শিক্ষা" else sub.bn
                                        RuleCheckboxRow(
                                            label = "$labelName (${bn(sub.max.toString())} নম্বর)",
                                            sub = if (isChecked) "মোট ও ফলাফলে গণ্য হবে" else "শুধু দেখাবে (গণনা-বহির্ভূত)",
                                            checked = isChecked,
                                            enabled = isAdmin,
                                            testTag = "rule_9_upper_${sub.key}",
                                            onCheckedChange = { checked ->
                                                val nextKeys = if (checked) {
                                                    activeUpperKeys + sub.key
                                                } else {
                                                    activeUpperKeys - sub.key
                                                }
                                                if (nextKeys.isEmpty()) {
                                                    onShowMessage("কমপক্ষে ১টি বিষয় নির্বাচিত থাকতে হবে")
                                                } else {
                                                    applyRulesUpdate(
                                                        rules.copy(
                                                            useCustomSubjectSelection = true,
                                                            customUpperCoreKeys = nextKeys
                                                        )
                                                    )
                                                }
                                            }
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

        // গ্রুপ ২: উত্তীর্ণ ও মেধাক্রম বিন্যাস (শর্ত ৪, ৫, ৮)
        TrackedGroupBox(
            key = "rules_$GROUP_MERIT",
            title = "উত্তীর্ণ ও মেধাক্রম বিন্যাস",
            badgeText = "$meritTierLabel${if (meritLimitBadge != null) " · $meritLimitBadge" else ""}${if (rules.jointMeritEnabled) " · যৌথ" else ""}",
            icon = Icons.Rounded.Leaderboard,
            expanded = !chromeDrillDown && GROUP_MERIT in expandedGroups,
            contentRootY = contentRootY,
            trackedGroups = trackedGroups,
            onCollapse = { expandedGroups = expandedGroups - GROUP_MERIT }
        ) {
        RuleGroupCard(
            title = "উত্তীর্ণ ও মেধাক্রম বিন্যাস",
            subtitle = "শর্ত ৪ (উত্তীর্ণ) · শর্ত ৫ (অনুত্তীর্ণ ক্রম: $meritTierLabel) · শর্ত ৮ (যৌথ ও টাই-ব্রেকার)",
            icon = Icons.Rounded.Leaderboard,
            badgeText = "$meritTierLabel${if (meritLimitBadge != null) " · $meritLimitBadge" else ""}${if (rules.jointMeritEnabled) " · যৌথ" else ""}",
            badgeActive = rules.promotionCheckAvgPass || rules.meritTierAllSubPassFirst || rules.meritTierAvgPassEnabled,
            expanded = GROUP_MERIT in expandedGroups,
            headerTestTag = "rules_group_merit",
            isScrolling = isScrolling,
            browseLocked = browseLocked,
            onBlockedTap = onBlockedTap,
            onUnlockBrowseLock = onUnlockBrowseLock,
            chromeDisplayMode = when {
                !chromeDrillDown -> RuleCardDisplayMode.ACCORDION
                activeRuleGroupKey == null -> RuleCardDisplayMode.CHROME_MENU_ROW
                activeRuleGroupKey == GROUP_MERIT -> RuleCardDisplayMode.CHROME_SUBPAGE_BODY
                else -> RuleCardDisplayMode.HIDDEN
            },
            onToggle = {
                if (onOpenRuleGroup != null) onOpenRuleGroup(GROUP_MERIT) else toggleGroup(GROUP_MERIT)
            }
        ) {
            CompactRuleHeader(numberBn = "৪", title = "পরবর্তী শ্রেণিতে উত্তীর্ণ হওয়ার শর্ত", icon = Icons.Rounded.School)
            RuleCheckboxRow(
                label = "গড়ে ৪০% পাস (বিশেষ চাহিদাসম্পন্ন: ৩৩%)",
                sub = "ডিফল্ট অন — গড় ৪০%-এর নিচে থাকলে অনুত্তীর্ণ",
                checked = rules.promotionCheckAvgPass,
                enabled = isAdmin,
                testTag = "rule_4_avg_pass_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(promotionCheckAvgPass = checked))
                }
            )
            RuleCheckboxRow(
                label = "উপস্থিতি বিবেচনা (ন্যূনতম ${fmt(rules.minAttendancePct)}%)",
                sub = if (attendanceOn) "সক্রিয় — উপস্থিতি কম হলে অনুত্তীর্ণ" else "অন করলে শর্ত ১-এর উপস্থিতির শর্তও অন হবে",
                checked = attendanceOn,
                enabled = isAdmin,
                testTag = "rule_4_attendance_check",
                onCheckedChange = { checked ->
                    val nextIgnored = if (checked) {
                        rules.ignoredGuidelineIds - "GOVT_3_1_ATTENDANCE"
                    } else {
                        rules.ignoredGuidelineIds + "GOVT_3_1_ATTENDANCE"
                    }
                    applyRulesUpdate(
                        rules.copy(
                            attendanceRuleEnabled = checked,
                            promotionCheckAttendance = checked,
                            ignoredGuidelineIds = nextIgnored
                        )
                    )
                }
            )
            RuleCheckboxRow(
                label = "সব বিষয়ে আলাদাভাবে পাস (ঐচ্ছিক কঠোর নিয়ম)",
                sub = "বন্ধ থাকলে ১–২ বিষয়ে ফেল করলেও গড় ৪০% হলে উত্তীর্ণ",
                checked = rules.promotionCheckAllSubjects,
                enabled = isAdmin,
                testTag = "rule_4_all_subjects_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(promotionCheckAllSubjects = checked))
                }
            )

            GroupDivider()

            CompactRuleHeader(numberBn = "৫", title = "অনুত্তীর্ণ শিক্ষার্থী ও মেধাক্রম স্তর", icon = Icons.Rounded.Leaderboard)
            Text(
                text = "মেধাক্রম বিন্যাস মোড (দ্রুত নির্বাচন):",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isTieredFailCount = rules.meritTierAllSubPassFirst &&
                    rules.meritTierAvgPassEnabled &&
                    rules.meritFailSubCountPriority &&
                    rules.meritRankForFailedStudents
                val isTieredTotal = rules.meritTierAllSubPassFirst &&
                    rules.meritTierAvgPassEnabled &&
                    !rules.meritFailSubCountPriority &&
                    rules.meritRankForFailedStudents
                val isPureTotal = !rules.meritTierAllSubPassFirst &&
                    !rules.meritTierAvgPassEnabled &&
                    !rules.meritFailSubCountPriority &&
                    rules.meritRankForFailedStudents
                val isPassedOnly = !rules.meritRankForFailedStudents

                FilterChip(
                    selected = isTieredFailCount,
                    enabled = isAdmin,
                    onClick = {
                        applyRulesUpdate(
                            rules.copy(
                                meritTierAllSubPassFirst = true,
                                meritTierAvgPassEnabled = true,
                                meritFailSubCountPriority = true,
                                meritRankForFailedStudents = true
                            ),
                            "মেধাক্রম মোড: স্তরভিত্তিক + কম ফেল আগে"
                        )
                    },
                    label = { Text("স্তরভিত্তিক + কম ফেল আগে", fontSize = 10.5.sp) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isTieredFailCount),
                    modifier = Modifier.testTag("rule_5_merit_mode_tiered_fail_count")
                )
                FilterChip(
                    selected = isTieredTotal,
                    enabled = isAdmin,
                    onClick = {
                        applyRulesUpdate(
                            rules.copy(
                                meritTierAllSubPassFirst = true,
                                meritTierAvgPassEnabled = true,
                                meritFailSubCountPriority = false,
                                meritRankForFailedStudents = true
                            ),
                            "মেধাক্রম মোড: স্তরভিত্তিক + বেশি নম্বর আগে"
                        )
                    },
                    label = { Text("স্তরভিত্তিক + বেশি নম্বর আগে", fontSize = 10.5.sp) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isTieredTotal),
                    modifier = Modifier.testTag("rule_5_merit_mode_tiered_total")
                )
                FilterChip(
                    selected = isPureTotal,
                    enabled = isAdmin,
                    onClick = {
                        applyRulesUpdate(
                            rules.copy(
                                meritTierAllSubPassFirst = false,
                                meritTierAvgPassEnabled = false,
                                meritFailSubCountPriority = false,
                                meritRankForFailedStudents = true
                            ),
                            "মেধাক্রম মোড: শুধু মোট নম্বর ভিত্তিক"
                        )
                    },
                    label = { Text("শুধু মোট নম্বর ভিত্তিক", fontSize = 10.5.sp) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isPureTotal),
                    modifier = Modifier.testTag("rule_5_merit_mode_pure_total")
                )
                FilterChip(
                    selected = isPassedOnly,
                    enabled = isAdmin,
                    onClick = {
                        applyRulesUpdate(
                            rules.copy(
                                meritTierAvgPassEnabled = true,
                                meritRankForFailedStudents = false
                            ),
                            "মেধাক্রম মোড: শুধু উত্তীর্ণদের মেধাক্রম"
                        )
                    },
                    label = { Text("শুধু উত্তীর্ণদের মেধাক্রম", fontSize = 10.5.sp) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isPassedOnly),
                    modifier = Modifier.testTag("rule_5_merit_mode_passed_only")
                )
            }
            RuleSwitchRow(
                label = "১) সব বিষয়ে ৪০% পেয়ে পাশ আগে থাকবে",
                checked = rules.meritTierAllSubPassFirst,
                enabled = isAdmin,
                testTag = "rule_5_all_sub_first_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(meritTierAllSubPassFirst = checked))
                }
            )
            RuleSwitchRow(
                label = "২) গড়ে ৪০% পেয়ে পাশ (৪০%-এর নিচের আগে)",
                checked = rules.meritTierAvgPassEnabled,
                enabled = isAdmin,
                testTag = "rule_5_avg_pass_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(meritTierAvgPassEnabled = checked))
                }
            )
            RuleSwitchRow(
                label = "৩) অকৃতকার্যে কম বিষয়ে ফেল আগে (১ বিষয়ে ফেল → ২ বিষয়ে ফেল...)",
                sub = "প্রতি বিষয়ের চূড়ান্ত গড় % অনুযায়ী ১ বিষয়ে ফেল আগে, তারপর ২ বিষয়ে ফেল এভাবে ক্রম হবে",
                checked = rules.meritFailSubCountPriority,
                enabled = isAdmin && (rules.meritTierAllSubPassFirst || rules.meritTierAvgPassEnabled),
                testTag = "rule_5_fail_sub_count_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(meritFailSubCountPriority = checked))
                }
            )
            RuleSwitchRow(
                label = "৪) ফেল (অনুত্তীর্ণ) শিক্ষার্থীদের মেধাক্রম দেওয়া হবে",
                sub = if (rules.meritRankForFailedStudents) {
                    "অন — অনুত্তীর্ণ শিক্ষার্থীরাও মেধাক্রম নম্বর পাবে"
                } else {
                    "অফ — অনুত্তীর্ণ শিক্ষার্থীরা মেধাক্রম নম্বর পাবে না (শুধু উত্তীর্ণরা পাবে)"
                },
                checked = rules.meritRankForFailedStudents,
                enabled = isAdmin,
                testTag = "rule_5_failed_merit_rank_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(meritRankForFailedStudents = checked))
                }
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = "৫) কয় বিষয়ের ফেল পর্যন্ত মেধাক্রম দেওয়া হবে:",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateText
                )
                Text(
                    text = when {
                        !rules.meritRankForFailedStudents && safeMaxFailLimit == 0 ->
                            "শুধু সব বিষয়ে পাশ উত্তীর্ণ শিক্ষার্থীরা মেধাক্রম পাবে"
                        !rules.meritRankForFailedStudents && safeMaxFailLimit > 0 ->
                            "শুধু উত্তীর্ণ এবং সর্বোচ্চ ${bn(safeMaxFailLimit.toString())} বিষয়ে ফেল পর্যন্ত মেধাক্রম পাবে"
                        safeMaxFailLimit == 0 ->
                            "শুধু ০ বিষয়ে ফেল (সব বিষয়ে পাশ) শিক্ষার্থীরা মেধাক্রম পাবে — ১+ বিষয়ে ফেল করলে মেধাক্রম ফাঁকা থাকবে"
                        safeMaxFailLimit > 0 ->
                            "সর্বোচ্চ ${bn(safeMaxFailLimit.toString())} বিষয়ে ফেল পর্যন্ত মেধাক্রম পাবে; ${bn((safeMaxFailLimit + 1).toString())}+ বিষয়ে ফেল করলে মেধাক্রম থাকবে না"
                        else ->
                            "সীমাহীন — উত্তীর্ণ/ফেল সীমা ছাড়াই মেধাক্রম নির্ধারিত হবে"
                    },
                    fontSize = 10.5.sp,
                    color = SlateMuted,
                    lineHeight = 14.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val maxFailOptions = listOf(-1, 0, 1, 2, 3, 4, 5)
                    maxFailOptions.forEach { limit ->
                        val selected = safeMaxFailLimit == limit
                        val chipLabel = when (limit) {
                            -1 -> "সবাই (সীমাহীন)"
                            0 -> "০ বিষয় (সব পাশ)"
                            else -> "${bn(limit.toString())} বিষয়"
                        }
                        val tagSuffix = if (limit < 0) "all" else limit.toString()
                        FilterChip(
                            selected = selected,
                            enabled = isAdmin,
                            onClick = {
                                applyRulesUpdate(
                                    rules.copy(meritMaxFailSubCount = limit),
                                    when {
                                        limit < 0 -> "মেধাক্রম: সব শিক্ষার্থীর জন্য উন্মুক্ত"
                                        limit == 0 -> "মেধাক্রম: শুধু ০ বিষয়ে ফেল (সব বিষয়ে পাশ)"
                                        else -> "মেধাক্রম: সর্বোচ্চ ${bn(limit.toString())} বিষয়ে ফেল পর্যন্ত"
                                    }
                                )
                            },
                            label = { Text(chipLabel, fontSize = 10.5.sp) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("rule_5_max_fail_chip_$tagSuffix")
                        )
                    }
                }
            }
            val baseTierText = when {
                rules.meritTierAllSubPassFirst && rules.meritTierAvgPassEnabled ->
                    "ক্রম: ① সব বিষয়ে ৪০%+ → ② গড়ে ৪০%+ → ③ গড়ে ৪০%-এর নিচে"
                rules.meritTierAllSubPassFirst && !rules.meritTierAvgPassEnabled ->
                    "ক্রম: ① সব বিষয়ে ৪০%+ → ② অবশিষ্ট সবাই"
                !rules.meritTierAllSubPassFirst && rules.meritTierAvgPassEnabled ->
                    "ক্রম: ① গড়ে ৪০%+ → ② ৪০%-এর নিচে"
                else ->
                    "ক্রম: শুধু মোট প্রাপ্ত নম্বরের সিরিয়াল"
            }
            val flowPreview = buildString {
                append(baseTierText)
                if (rules.meritFailSubCountPriority && (rules.meritTierAllSubPassFirst || rules.meritTierAvgPassEnabled)) {
                    append(" (১ বিষয় ফেল আগে → ২ বিষয়...)")
                }
                append(" · ফেলদের মেধাক্রম: ")
                append(if (rules.meritRankForFailedStudents) "অন" else "অফ (শুধু উত্তীর্ণ)")
                if (safeMaxFailLimit == 0) {
                    append(" · সীমা: ০ ফেল (সব বিষয়ে পাশ)")
                } else if (safeMaxFailLimit > 0) {
                    append(" · সীমা: সর্বোচ্চ ${bn(safeMaxFailLimit.toString())} বিষয় ফেল")
                }
            }
            Surface(
                color = TealSoft,
                border = BorderStroke(1.dp, TealContainer),
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    flowPreview,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }

            GroupDivider()

            CompactRuleHeader(numberBn = "৮", title = "যৌথ মেধাক্রম ও সমান নম্বরে টাই-ব্রেকার", icon = Icons.Rounded.EmojiEvents)
            RuleSwitchRow(
                label = "মেধাক্রম যৌথ হতে পারে (সমান অবস্থানে একই স্থান)",
                checked = rules.jointMeritEnabled,
                enabled = isAdmin,
                testTag = "rule_8_joint_merit_switch",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(jointMeritEnabled = checked))
                }
            )
            RuleCheckboxRow(
                label = "উপস্থিতি বিবেচ্য (বেশি উপস্থিতি এগিয়ে)",
                sub = "নম্বর সমান হলে শ্রেণি উপস্থিতির হার যাচাই হবে",
                checked = rules.tieBreakAttendance,
                enabled = isAdmin,
                testTag = "rule_8_tie_attendance_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(tieBreakAttendance = checked))
                }
            )
            RuleCheckboxRow(
                label = "গুণাবলি বিবেচ্য (ক > খ > গ)",
                sub = "সক্রিয়তা, শৃঙ্খলা ও আচরণে 'ক' অর্জনকারী এগিয়ে",
                checked = rules.tieBreakTraits,
                enabled = isAdmin,
                testTag = "rule_8_tie_traits_check",
                onCheckedChange = { checked ->
                    applyRulesUpdate(rules.copy(tieBreakTraits = checked))
                }
            )
            RuleCheckboxRow(
                label = "পূর্বের রোল বিবেচ্য (ডিফল্ট অন)",
                sub = "পূর্বের ছোট রোল এগিয়ে থাকবে (অফ করলে সতর্কতা দেখাবে)",
                checked = rules.tieBreakPrevRoll,
                enabled = isAdmin,
                testTag = "rule_8_tie_prev_roll_check",
                onCheckedChange = { checked ->
                    if (!checked && rules.tieBreakPrevRoll) {
                        confirmDisablePrevRoll = true
                    } else {
                        applyRulesUpdate(rules.copy(tieBreakPrevRoll = checked))
                    }
                }
            )
            if (rules.jointMeritEnabled && rules.tieBreakPrevRoll) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "টিপস: সত্যিকারের যৌথ মেধাক্রম (১, ১, ৩) পেতে 'পূর্বের রোল বিবেচ্য' অফ করুন।",
                        fontSize = 10.5.sp,
                        color = AmberNotice,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            GroupDivider()

            CompactRuleHeader(
                numberBn = "৯",
                title = "প্রমোশন ও নতুন ভর্তির রোল বিন্যাস ক্রম",
                icon = Icons.Rounded.Tune
            )
            Text(
                text = "নতুন শিক্ষাবর্ষে উত্তীর্ণ শিক্ষার্থী, রিপিটার এবং নতুন ভর্তির রোল কোন ক্রমে সাজানো হবে তা নির্বাচন করুন:",
                fontSize = 11.sp,
                color = SlateMuted
            )
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                RollOrderSequence.entries.forEach { seq ->
                    val selected = rules.rollOrderSequence == seq
                    Surface(
                        color = if (selected) TealSoft else SlateBg,
                        border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isAdmin) {
                                applyRulesUpdate(rules.copy(rollOrderSequence = seq))
                            }
                            .testTag("rule_roll_seq_${seq.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    if (isAdmin) {
                                        applyRulesUpdate(rules.copy(rollOrderSequence = seq))
                                    }
                                },
                                enabled = isAdmin
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = seq.labelBn,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) TealDark else SlateText
                                )
                                Text(
                                    text = seq.descriptionBn,
                                    fontSize = 10.5.sp,
                                    color = SlateMuted,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // গ্রুপ ৩: উপস্থিতি, প্রান্তিক গড় ও দশমিক (শর্ত ১, ৬ ও ১০)
        TrackedGroupBox(
            key = "rules_$GROUP_ATTENDANCE_TERM",
            title = "উপস্থিতি, প্রান্তিক গড় ও দশমিক",
            badgeText = "${rules.markDecimalPrecision.shortLabelBn} · ${bn(listOf(rules.attendanceRuleEnabled, rules.dynamicTermAveraging).count { it }.toString())}/২ অন",
            icon = Icons.Rounded.DateRange,
            expanded = !chromeDrillDown && GROUP_ATTENDANCE_TERM in expandedGroups,
            contentRootY = contentRootY,
            trackedGroups = trackedGroups,
            onCollapse = { expandedGroups = expandedGroups - GROUP_ATTENDANCE_TERM }
        ) {
        RuleGroupCard(
            title = "উপস্থিতি, প্রান্তিক গড় ও দশমিক",
            subtitle = "দশমিক: ${rules.markDecimalPrecision.labelBn} · শর্ত ১ (${if (rules.attendanceRuleEnabled) "${fmt(rules.minAttendancePct)}% অন" else "অফ"}) · শর্ত ৬ (${if (rules.dynamicTermAveraging) "১/২/৩ প্রান্তিক গড়" else "স্থির ÷৩"})",
            icon = Icons.Rounded.DateRange,
            badgeText = rules.markDecimalPrecision.shortLabelBn,
            badgeActive = rules.attendanceRuleEnabled || rules.dynamicTermAveraging || rules.markDecimalPrecision != MarkDecimalPrecision.TWO_DECIMALS,
            expanded = GROUP_ATTENDANCE_TERM in expandedGroups,
            headerTestTag = "rules_group_attendance_terms",
            isScrolling = isScrolling,
            browseLocked = browseLocked,
            onBlockedTap = onBlockedTap,
            onUnlockBrowseLock = onUnlockBrowseLock,
            chromeDisplayMode = when {
                !chromeDrillDown -> RuleCardDisplayMode.ACCORDION
                activeRuleGroupKey == null -> RuleCardDisplayMode.CHROME_MENU_ROW
                activeRuleGroupKey == GROUP_ATTENDANCE_TERM -> RuleCardDisplayMode.CHROME_SUBPAGE_BODY
                else -> RuleCardDisplayMode.HIDDEN
            },
            onToggle = {
                if (onOpenRuleGroup != null) onOpenRuleGroup(GROUP_ATTENDANCE_TERM) else toggleGroup(GROUP_ATTENDANCE_TERM)
            }
        ) {
            CompactRuleHeader(numberBn = "১", title = "ন্যূনতম উপস্থিতির শর্ত (${fmt(rules.minAttendancePct)}%)", icon = Icons.Rounded.FactCheck)
            RuleSwitchRow(
                label = "ন্যূনতম উপস্থিতির হার যাচাই",
                sub = "ডিফল্ট অফ; অন করলে শর্ত ৪-এও উপস্থিতি যাচাই চালু হয়",
                checked = rules.attendanceRuleEnabled,
                enabled = isAdmin,
                testTag = "rule_1_attendance_switch",
                onCheckedChange = { checked ->
                    val nextIgnored = if (checked) {
                        rules.ignoredGuidelineIds - "GOVT_3_1_ATTENDANCE"
                    } else {
                        rules.ignoredGuidelineIds + "GOVT_3_1_ATTENDANCE"
                    }
                    applyRulesUpdate(
                        rules.copy(
                            attendanceRuleEnabled = checked,
                            promotionCheckAttendance = checked,
                            ignoredGuidelineIds = nextIgnored
                        )
                    )
                }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ChromeTextField(
                    value = attendanceInputText,
                    onValueChange = { raw ->
                        attendanceInputText = fromBn(raw).filter { it.isDigit() || it == '.' }
                    },
                    enabled = isAdmin,
                    label = { Text("উপস্থিতির হার (%)", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rule_1_attendance_pct_input")
                )
                Button(
                    onClick = {
                        val parsed = fromBn(attendanceInputText).toDoubleOrNull()
                        if (parsed == null || parsed < 1.0 || parsed > 100.0) {
                            onShowMessage("১ থেকে ১০০-এর মধ্যে সঠিক শতাংশ লিখুন")
                        } else {
                            applyRulesUpdate(
                                rules.copy(minAttendancePct = parsed),
                                "ন্যূনতম উপস্থিতির হার ${fmt(parsed)}% নির্ধারিত হয়েছে"
                            )
                        }
                    },
                    enabled = isAdmin,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("rule_1_attendance_save_btn")
                ) {
                    Text("নির্ধারণ", fontSize = 12.sp)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(75.0, 80.0, 85.0, 90.0).forEach { preset ->
                    val selected = kotlin.math.abs(rules.minAttendancePct - preset) < 0.01
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (isAdmin) {
                                attendanceInputText = fmtEn(preset)
                                applyRulesUpdate(rules.copy(minAttendancePct = preset))
                            }
                        },
                        enabled = isAdmin,
                        label = { Text("${fmt(preset)}%", fontSize = 11.sp) },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected)
                    )
                }
            }

            GroupDivider()

            CompactRuleHeader(numberBn = "৬", title = "প্রান্তিকভিত্তিক ফলাফল ও গড় হিসাব", icon = Icons.Rounded.DateRange)
            RuleSwitchRow(
                label = "১, ২ বা ৩ প্রান্তিকের ভিত্তিতে গড় হিসাব",
                sub = "১ বা ২ প্রান্তিক দিলে সে অনুযায়ী গড়; ৩ প্রান্তিক পূর্ণ হলে ফাইনাল",
                checked = rules.dynamicTermAveraging,
                enabled = isAdmin,
                testTag = "rule_6_dynamic_term_switch",
                onCheckedChange = { checked ->
                    val nextIgnored = if (checked) {
                        rules.ignoredGuidelineIds - "GOVT_4_2_PROGRESS"
                    } else {
                        rules.ignoredGuidelineIds + "GOVT_4_2_PROGRESS"
                    }
                    applyRulesUpdate(
                        rules.copy(
                            dynamicTermAveraging = checked,
                            ignoredGuidelineIds = nextIgnored
                        )
                    )
                }
            )

            GroupDivider()

            CompactRuleHeader(numberBn = "১০", title = "নম্বর ও ফলাফলের দশমিক ঘর", icon = Icons.Rounded.Tune)
            MarkDecimalPrecisionSelectorBody(
                selectedPrecision = rules.markDecimalPrecision,
                enabled = isAdmin,
                onSelect = { prec ->
                    applyRulesUpdate(
                        rules.copy(markDecimalPrecision = prec),
                        "নম্বর হিসাবের দশমিক ঘর '${prec.labelBn}' নির্ধারিত হয়েছে"
                    )
                }
            )
        }
        }

        // গ্রুপ ৪: সরকারি মূল্যায়ন নির্দেশিকা (৭টি ধারা)
        TrackedGroupBox(
            key = "rules_$GROUP_GUIDELINES",
            title = "সরকারি মূল্যায়ন নির্দেশিকা",
            badgeText = "${bn(activeGuidelineCount.toString())}/${bn(OFFICIAL_EVAL_GUIDELINES.size.toString())} সচল",
            icon = Icons.Rounded.Gavel,
            expanded = !chromeDrillDown && GROUP_GUIDELINES in expandedGroups,
            contentRootY = contentRootY,
            trackedGroups = trackedGroups,
            onCollapse = { expandedGroups = expandedGroups - GROUP_GUIDELINES }
        ) {
        RuleGroupCard(
            title = "সরকারি মূল্যায়ন নির্দেশিকা",
            subtitle = "শিরোনামে ট্যাপে বিস্তারিত · 'এই শর্ত এপ্লাই হবে না' টিক দেওয়া যাবে",
            icon = Icons.Rounded.Gavel,
            badgeText = "${bn(activeGuidelineCount.toString())}/${bn(OFFICIAL_EVAL_GUIDELINES.size.toString())} সচল",
            badgeActive = ignoredCount == 0,
            badgeWarning = ignoredCount > 0,
            expanded = GROUP_GUIDELINES in expandedGroups,
            headerTestTag = "rules_group_guidelines",
            isScrolling = isScrolling,
            browseLocked = browseLocked,
            onBlockedTap = onBlockedTap,
            onUnlockBrowseLock = onUnlockBrowseLock,
            chromeDisplayMode = when {
                !chromeDrillDown -> RuleCardDisplayMode.ACCORDION
                activeRuleGroupKey == null -> RuleCardDisplayMode.CHROME_MENU_ROW
                activeRuleGroupKey == GROUP_GUIDELINES -> RuleCardDisplayMode.CHROME_SUBPAGE_BODY
                else -> RuleCardDisplayMode.HIDDEN
            },
            onToggle = {
                if (onOpenRuleGroup != null) onOpenRuleGroup(GROUP_GUIDELINES) else toggleGroup(GROUP_GUIDELINES)
            }
        ) {
            OFFICIAL_EVAL_GUIDELINES.forEach { item ->
                val isExpanded = expandedGuidelineId == item.id
                val isIgnored = when (item.id) {
                    "GOVT_3_1_ATTENDANCE" -> item.id in rules.ignoredGuidelineIds || !rules.attendanceRuleEnabled
                    "GOVT_3_2_PASS" -> item.id in rules.ignoredGuidelineIds ||
                        (!rules.subjectPassRuleEnabled && !rules.promotionCheckAvgPass)
                    "GOVT_3_4_ABSENT" -> item.id in rules.ignoredGuidelineIds || effAbsentPolicy == AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
                    "GOVT_4_2_PROGRESS" -> item.id in rules.ignoredGuidelineIds || !rules.dynamicTermAveraging
                    else -> item.id in rules.ignoredGuidelineIds
                }

                fun toggleGuidelineIgnored(checked: Boolean) {
                    val nextIgnored = if (checked) {
                        rules.ignoredGuidelineIds + item.id
                    } else {
                        rules.ignoredGuidelineIds - item.id
                    }
                    val nextRules = when (item.id) {
                        "GOVT_3_1_ATTENDANCE" -> rules.copy(
                            ignoredGuidelineIds = nextIgnored,
                            attendanceRuleEnabled = !checked,
                            promotionCheckAttendance = !checked
                        )
                        "GOVT_3_2_PASS" -> rules.copy(
                            ignoredGuidelineIds = nextIgnored,
                            subjectPassRuleEnabled = !checked,
                            promotionCheckAvgPass = !checked,
                            specialNeedsRuleEnabled = !checked
                        )
                        "GOVT_3_4_ABSENT" -> rules.copy(
                            ignoredGuidelineIds = nextIgnored,
                            absentCountsAsFail = !checked,
                            absentFailPolicy = if (checked) {
                                AbsentFailPolicy.PASS_IF_AVG_OR_TOTAL_PASSES
                            } else {
                                AbsentFailPolicy.ANY_ABSENT_IS_FAIL
                            }
                        )
                        "GOVT_4_2_PROGRESS" -> rules.copy(
                            ignoredGuidelineIds = nextIgnored,
                            dynamicTermAveraging = !checked
                        )
                        else -> rules.copy(ignoredGuidelineIds = nextIgnored)
                    }
                    applyRulesUpdate(nextRules)
                }

                Surface(
                    color = if (isIgnored) AmberBg.copy(alpha = 0.65f) else SlateBg,
                    border = BorderStroke(
                        1.dp,
                        if (isIgnored) AmberBorder else SlateOutline.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guideline_card_${item.id}")
                ) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 40.dp)
                                .clickable {
                                    expandedGuidelineId = if (isExpanded) null else item.id
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (isIgnored) AmberBorder.copy(alpha = 0.35f) else TealContainer,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    item.sectionLabelBn,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIgnored) AmberNotice else TealDark,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.shortTitleBn,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isIgnored) SlateMuted else SlateText,
                                    textDecoration = if (isIgnored) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.summaryBn,
                                    fontSize = 10.5.sp,
                                    color = SlateMuted,
                                    maxLines = if (isExpanded) 4 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(active = !isIgnored)
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "বিস্তারিত",
                                tint = SlateMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                                Text(
                                    item.fullDetailsBn,
                                    fontSize = 11.sp,
                                    color = SlateText,
                                    lineHeight = 16.sp
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        item.linkedRuleHintBn,
                                        fontSize = 10.sp,
                                        color = TealDark,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = isAdmin) { toggleGuidelineIgnored(!isIgnored) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isIgnored,
                                enabled = isAdmin,
                                onCheckedChange = { checked -> toggleGuidelineIgnored(checked) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("guideline_ignore_${item.id}")
                            )
                            Text(
                                "এই শর্ত এপ্লাই হবে না",
                                fontSize = 11.sp,
                                fontWeight = if (isIgnored) FontWeight.Bold else FontWeight.Medium,
                                color = if (isIgnored) AmberNotice else SlateMuted
                            )
                        }
                    }
                }
            }
        }
        }

        if (isAdmin && (!chromeDrillDown || activeRuleGroupKey == null)) {
            FilledTonalButton(
                onClick = { confirmResetDefaults = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rules_reset_defaults_btn")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ডিফল্ট শর্তাবলীতে ফিরে যান", fontSize = 12.sp)
            }
        }
    }

    if (confirmDisablePrevRoll) {
        AlertDialog(
            onDismissRequest = { confirmDisablePrevRoll = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp),
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = AmberNotice) },
            title = { Text("পূর্বের রোল বিবেচ্য বন্ধ করবেন?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "এটি বন্ধ করলে দুইজন শিক্ষার্থীর নম্বর (এবং সক্রিয় থাকলে উপস্থিতি ও গুণাবলি) সমান হয়ে গেলে পূর্বের রোল অনুযায়ী সিরিয়াল ভাঙা হবে না।\n\n• 'মেধাক্রম যৌথ' চালু থাকলে দুজনেই একই যৌথ মেধাক্রম (যেমন: ১, ১, ৩) পাবে।\n• 'মেধাক্রম যৌথ' বন্ধ থাকলে তালিকা প্রদর্শনে রোল/আইডি ক্রমে সাজানো হবে।",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDisablePrevRoll = false
                        applyRulesUpdate(
                            rules.copy(tieBreakPrevRoll = false),
                            "পূর্বের রোল বিবেচ্য বন্ধ করা হয়েছে"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberNotice,
                        contentColor = com.kgps.result.ui.theme.OnSoftAccentContent
                    ),
                    modifier = Modifier.testTag("confirm_disable_prev_roll_btn")
                ) { Text("হ্যাঁ, বন্ধ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisablePrevRoll = false }) { Text("বাতিল") }
            }
        )
    }

    if (confirmResetDefaults) {
        AlertDialog(
            onDismissRequest = { confirmResetDefaults = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = { Text("ডিফল্ট শর্তে ফিরবেন?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = { Text("শর্ত ১ থেকে ৯ পর্যন্ত সকল সেটিংস প্রাথমিক ডিফল্ট অবস্থায় ফিরে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmResetDefaults = false
                        applyRulesUpdate(ResultEvaluationRules(), "শর্তাবলী ডিফল্টে রিসেট হয়েছে")
                    },
                    modifier = Modifier.testTag("confirm_reset_rules_btn")
                ) { Text("হ্যাঁ, রিসেট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetDefaults = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun SummaryChip(text: String, active: Boolean) {
    Surface(
        color = if (active) TealSoft else SlateBg,
        border = BorderStroke(
            1.dp,
            if (active) TealContainer else SlateOutline.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) TealDark else SlateMuted,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

private enum class RuleCardDisplayMode {
    ACCORDION,
    CHROME_MENU_ROW,
    CHROME_SUBPAGE_BODY,
    HIDDEN
}

@Composable
private fun RuleGroupCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String,
    badgeActive: Boolean,
    badgeWarning: Boolean = false,
    expanded: Boolean,
    headerTestTag: String,
    chromeDisplayMode: RuleCardDisplayMode = RuleCardDisplayMode.ACCORDION,
    isScrolling: () -> Boolean = { false },
    browseLocked: Boolean = false,
    onBlockedTap: () -> Unit = {},
    onUnlockBrowseLock: (() -> Unit)? = null,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    when (chromeDisplayMode) {
        RuleCardDisplayMode.HIDDEN -> return
        RuleCardDisplayMode.CHROME_MENU_ROW -> {
            ChromePreferenceGroup {
                ChromePreferenceRow(
                    title = title,
                    subtitle = subtitle,
                    icon = icon,
                    iconTint = if (badgeWarning) AmberNotice else null,
                    badgeText = badgeText,
                    badgeColor = when {
                        badgeWarning -> AmberNotice
                        badgeActive -> TealDark
                        else -> SlateMuted
                    },
                    badgeContainerColor = when {
                        badgeWarning -> AmberBg
                        badgeActive -> TealSoft
                        else -> SlateBg
                    },
                    testTag = headerTestTag,
                    onClick = onToggle
                )
            }
            return
        }
        RuleCardDisplayMode.CHROME_SUBPAGE_BODY -> {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(26.dp),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    content()
                }
            }
            return
        }
        RuleCardDisplayMode.ACCORDION -> Unit
    }

    ModernAccordionCard(
        title = title,
        subtitle = subtitle,
        badgeText = badgeText,
        badgeColor = when {
            badgeWarning -> AmberNotice
            badgeActive -> TealDark
            else -> SlateMuted
        },
        badgeContainerColor = when {
            badgeWarning -> AmberBg
            badgeActive -> TealContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        icon = icon,
        iconTint = when {
            badgeWarning -> AmberNotice
            badgeActive -> TealDark
            else -> SlateMuted
        },
        iconContainerColor = when {
            badgeWarning -> AmberBg
            badgeActive -> TealSoft
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        expanded = expanded,
        isScrolling = isScrolling,
        headerTestTag = headerTestTag,
        onToggle = onToggle
    ) {
        BrowseLockShield(
            locked = browseLocked,
            onBlockedTap = onBlockedTap,
            onUnlock = onUnlockBrowseLock
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun CompactRuleHeader(
    numberBn: String,
    title: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Icon(icon, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(14.dp))
        Text(
            "$numberBn। $title",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = TealDark
        )
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        color = SlateOutline.copy(alpha = 0.28f),
        modifier = Modifier.padding(vertical = 3.dp)
    )
}

@Composable
private fun StatusPill(active: Boolean) {
    Surface(
        color = if (active) TealSoft else RoseBg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            if (active) "অন" else "অফ",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) TealDark else RoseDanger,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun RuleSwitchRow(
    label: String,
    sub: String? = null,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) SlateText else SlateMuted
            )
            if (!sub.isNullOrBlank()) {
                Text(
                    sub,
                    fontSize = 10.sp,
                    color = SlateMuted,
                    lineHeight = 13.5.sp
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = if (checked) TealSoft else SlateBg,
                border = BorderStroke(1.dp, if (checked) TealPrimary.copy(alpha = 0.45f) else SlateOutline.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (checked) "অন" else "অফ",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (checked) TealDark else SlateMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier
                    .scale(0.88f)
                    .minimumInteractiveComponentSize()
                    .testTag(testTag)
            )
        }
    }
}

@Composable
private fun RuleCheckboxRow(
    label: String,
    sub: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
        Column(Modifier.weight(1f).padding(start = 2.dp)) {
            Text(
                label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) SlateText else SlateMuted
            )
            Text(
                sub,
                fontSize = 10.sp,
                color = SlateMuted,
                lineHeight = 13.5.sp
            )
        }
    }
}

@Composable
internal fun MarkDecimalPrecisionSelectorBody(
    selectedPrecision: MarkDecimalPrecision,
    enabled: Boolean,
    onSelect: (MarkDecimalPrecision) -> Unit
) {
    val sampleContRaw = 45.5 // যেমন: ৪৫ ১/২ -> ৪৫.৫
    val sampleWrRaw = 39.16
    val sampleContAdj = roundMark(sampleContRaw, selectedPrecision)
    val sampleWrAdj = roundMark(sampleWrRaw, selectedPrecision)
    val sampleTotAdj = roundMark(sampleContAdj + sampleWrAdj, selectedPrecision)
    val cleanZeroDemo1 = fmt(84.80, selectedPrecision)
    val cleanZeroDemo2 = fmt(84.00, selectedPrecision)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ChromePreferenceGroup {
            MarkDecimalPrecision.entries.forEachIndexed { idx, prec ->
                if (idx > 0) ChromeRadioDivider()
                ChromeRadioOptionRow(
                    title = prec.labelBn,
                    subtitle = prec.descriptionBn,
                    selected = selectedPrecision == prec,
                    enabled = enabled,
                    testTag = "mark_precision_${prec.id}",
                    onClick = { onSelect(prec) }
                )
            }
        }
        Surface(
            color = TealSoft.copy(alpha = 0.65f),
            border = BorderStroke(0.75.dp, TealPrimary.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "উদাহরণ: ৪৫ ১/২ + ৩৯.১৬",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark
                )
                Text(
                    "ধারাবাহিক ${fmt(sampleContAdj, selectedPrecision)} + সামষ্টিক ${fmt(sampleWrAdj, selectedPrecision)} = মোট ${fmt(sampleTotAdj, selectedPrecision)} · শূন্য ছাঁটাই: ৮৪.৮০ → $cleanZeroDemo1, ৮৪.০০ → $cleanZeroDemo2",
                    fontSize = 11.sp,
                    color = SlateText,
                    lineHeight = 15.5.sp
                )
            }
        }
        ChromeSubpageFooterNote(
            text = "মিশ্র ভগ্নাংশ স্বয়ংক্রিয়ভাবে দশমিকে (.৫) রূপান্তরিত হবে এবং মূল নম্বর সংরক্ষিত থাকে — সেটিং বদলালে ফলাফল সাথে সাথে সমন্বয় হয়।"
        )
    }
}

@Composable
private fun RuleRadioOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onSelect: () -> Unit
) {
    Surface(
        color = if (selected) TealSoft else SlateBg,
        border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(enabled = enabled) { onSelect() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = { if (enabled) onSelect() },
                enabled = enabled
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) TealDark else SlateText
                )
                Text(
                    text = description,
                    fontSize = 10.sp,
                    color = SlateMuted,
                    lineHeight = 13.5.sp
                )
            }
        }
    }
}


package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TempleHindu
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.SurveyAuditReport
import com.kgps.result.SurveyEducationStatus
import com.kgps.result.SurveyGender
import com.kgps.result.SurveyInstitutionGroup
import com.kgps.result.SurveyResolvedItem
import com.kgps.result.SurveyYearConfig
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.roundToInt

internal enum class SurveyBreakdownDimension(
    val id: String,
    val labelBn: String
) {
    INSTITUTION("institution", "প্রতিষ্ঠান"),
    CLASS("class", "শ্রেণি"),
    STATUS("status", "শিক্ষা অবস্থা"),
    VILLAGE("village", "গ্রাম"),
    AGE("age", "বয়স"),
    GENDER("gender", "লিঙ্গ"),
    RELIGION("religion", "ধর্ম")
}

internal enum class SurveyBreakdownAccent {
    EMERALD,
    INDIGO,
    AMBER,
    ROSE,
    SKY,
    TEAL,
    SLATE
}

internal data class SurveyBreakdownGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val accent: SurveyBreakdownAccent,
    val items: List<SurveyResolvedItem>,
    val boys: Int,
    val girls: Int,
    val otherOrUnknown: Int
) {
    val total: Int get() = items.size
}

private fun SurveyBreakdownAccent.toColor(): Color = when (this) {
    SurveyBreakdownAccent.EMERALD -> EmeraldGrade
    SurveyBreakdownAccent.INDIGO -> IndigoOffice
    SurveyBreakdownAccent.AMBER -> AmberNotice
    SurveyBreakdownAccent.ROSE -> RoseDanger
    SurveyBreakdownAccent.SKY -> SkyInfo
    SurveyBreakdownAccent.TEAL -> TealPrimary
    SurveyBreakdownAccent.SLATE -> SlateMuted
}

private fun SurveyBreakdownDimension.icon(): ImageVector = when (this) {
    SurveyBreakdownDimension.INSTITUTION -> Icons.Rounded.School
    SurveyBreakdownDimension.CLASS -> Icons.Rounded.Class
    SurveyBreakdownDimension.STATUS -> Icons.AutoMirrored.Rounded.FactCheck
    SurveyBreakdownDimension.VILLAGE -> Icons.Rounded.LocationOn
    SurveyBreakdownDimension.AGE -> Icons.Rounded.Cake
    SurveyBreakdownDimension.GENDER -> Icons.Rounded.Wc
    SurveyBreakdownDimension.RELIGION -> Icons.Rounded.TempleHindu
}

private fun SurveyEducationStatus.toAccent(): SurveyBreakdownAccent = when (this) {
    SurveyEducationStatus.OWN_SCHOOL -> SurveyBreakdownAccent.EMERALD
    SurveyEducationStatus.OTHER_SCHOOL -> SurveyBreakdownAccent.INDIGO
    SurveyEducationStatus.NOT_ENROLLED -> SurveyBreakdownAccent.AMBER
    SurveyEducationStatus.DROPOUT -> SurveyBreakdownAccent.ROSE
    SurveyEducationStatus.HOLD_OR_COMPLETED -> SurveyBreakdownAccent.SLATE
}

private fun summarizeStatusShort(list: List<SurveyResolvedItem>): String {
    val own = list.count { it.snapshot.educationStatus == SurveyEducationStatus.OWN_SCHOOL }
    val other = list.count { it.snapshot.educationStatus == SurveyEducationStatus.OTHER_SCHOOL }
    val out = list.count {
        it.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED ||
            it.snapshot.educationStatus == SurveyEducationStatus.DROPOUT
    }
    return buildList {
        if (own > 0) add("নিজ ${bn(own.toString())}")
        if (other > 0) add("অন্য ${bn(other.toString())}")
        if (out > 0) add("বাইরে ${bn(out.toString())}")
    }.joinToString(" · ").ifEmpty { "মোট ${bn(list.size.toString())} জন" }
}

private fun makeBreakdownGroup(
    key: String,
    title: String,
    subtitle: String,
    accent: SurveyBreakdownAccent,
    groupItems: List<SurveyResolvedItem>
): SurveyBreakdownGroup {
    val sortedItems = groupItems.sortedWith(
        compareBy<SurveyResolvedItem>(
            { ChildSurveyEngine.normalizeClassRank(it.snapshot.classLabel) ?: 99 },
            { it.resolvedAgeYears ?: 99 },
            { it.child.name }
        )
    )
    val boys = sortedItems.count { it.child.gender == SurveyGender.BOY }
    val girls = sortedItems.count { it.child.gender == SurveyGender.GIRL }
    val other = sortedItems.size - boys - girls
    return SurveyBreakdownGroup(
        key = key,
        title = title,
        subtitle = subtitle,
        accent = accent,
        items = sortedItems,
        boys = boys,
        girls = girls,
        otherOrUnknown = other
    )
}

internal fun buildSurveyBreakdownGroups(
    items: List<SurveyResolvedItem>,
    dimension: SurveyBreakdownDimension,
    institutions: List<SurveyInstitutionGroup>
): List<SurveyBreakdownGroup> {
    if (items.isEmpty()) return emptyList()
    val totalCount = items.size.coerceAtLeast(1)

    return when (dimension) {
        SurveyBreakdownDimension.INSTITUTION -> {
            institutions.map { grp ->
                SurveyBreakdownGroup(
                    key = "inst_${grp.status.id}_${grp.institutionName}",
                    title = grp.institutionName,
                    subtitle = grp.status.shortBn,
                    accent = grp.status.toAccent(),
                    items = grp.items,
                    boys = grp.boys,
                    girls = grp.girls,
                    otherOrUnknown = grp.other
                )
            }
        }

        SurveyBreakdownDimension.CLASS -> {
            data class ClassKey(val rank: Int, val label: String)
            val grouped = items.groupBy { item ->
                val raw = item.snapshot.classLabel.trim()
                val rank = ChildSurveyEngine.normalizeClassRank(raw)
                when {
                    rank == 0 -> ClassKey(0, "প্রাক-প্রাথমিক")
                    rank == 1 -> ClassKey(1, "১ম শ্রেণি")
                    rank == 2 -> ClassKey(2, "২য় শ্রেণি")
                    rank == 3 -> ClassKey(3, "৩য় শ্রেণি")
                    rank == 4 -> ClassKey(4, "৪র্থ শ্রেণি")
                    rank == 5 -> ClassKey(5, "৫ম শ্রেণি")
                    rank != null && rank in 6..12 -> ClassKey(rank, raw.ifBlank { "${bn(rank.toString())}ষ্ঠ+ শ্রেণি" })
                    raw.isNotBlank() -> ClassKey(800, raw)
                    item.snapshot.educationStatus == SurveyEducationStatus.NOT_ENROLLED ->
                        ClassKey(901, "অভর্তি (শ্রেণি প্রযোজ্য নয়)")
                    item.snapshot.educationStatus == SurveyEducationStatus.DROPOUT ->
                        ClassKey(902, "ঝরে পড়া")
                    else -> ClassKey(900, "শ্রেণি অনির্ধারিত")
                }
            }
            grouped.entries
                .sortedWith(compareBy<Map.Entry<ClassKey, List<SurveyResolvedItem>>> { it.key.rank }.thenBy { it.key.label })
                .map { (k, list) ->
                    val accent = when {
                        k.rank == 901 -> SurveyBreakdownAccent.AMBER
                        k.rank == 902 -> SurveyBreakdownAccent.ROSE
                        k.rank == 900 -> SurveyBreakdownAccent.SLATE
                        k.rank == 0 -> SurveyBreakdownAccent.TEAL
                        k.rank in 1..5 -> SurveyBreakdownAccent.EMERALD
                        else -> SurveyBreakdownAccent.INDIGO
                    }
                    makeBreakdownGroup(
                        key = "cls_${k.rank}_${k.label}",
                        title = k.label,
                        subtitle = summarizeStatusShort(list),
                        accent = accent,
                        groupItems = list
                    )
                }
        }

        SurveyBreakdownDimension.STATUS -> {
            val statusOrder = listOf(
                SurveyEducationStatus.OWN_SCHOOL,
                SurveyEducationStatus.OTHER_SCHOOL,
                SurveyEducationStatus.NOT_ENROLLED,
                SurveyEducationStatus.DROPOUT,
                SurveyEducationStatus.HOLD_OR_COMPLETED
            )
            val byStatus = items.groupBy { it.snapshot.educationStatus }
            statusOrder.mapNotNull { status ->
                val list = byStatus[status].orEmpty()
                if (list.isEmpty()) return@mapNotNull null
                val pct = ((list.size * 100f) / totalCount).roundToInt()
                makeBreakdownGroup(
                    key = "status_${status.id}",
                    title = status.labelBn,
                    subtitle = "মোট জরিপের ${bn(pct.toString())}%",
                    accent = status.toAccent(),
                    groupItems = list
                )
            }
        }

        SurveyBreakdownDimension.VILLAGE -> {
            items.groupBy { it.child.village.trim().ifBlank { "অনির্ধারিত গ্রাম" } }
                .entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, List<SurveyResolvedItem>>> { it.value.size }
                        .thenBy { it.key }
                )
                .map { (village, list) ->
                    makeBreakdownGroup(
                        key = "village_$village",
                        title = village,
                        subtitle = summarizeStatusShort(list),
                        accent = if (village == "অনির্ধারিত গ্রাম") SurveyBreakdownAccent.SLATE else SurveyBreakdownAccent.TEAL,
                        groupItems = list
                    )
                }
        }

        SurveyBreakdownDimension.AGE -> {
            data class AgeKey(val sortOrder: Int, val label: String)
            val grouped = items.groupBy { item ->
                val age = item.resolvedAgeYears
                when {
                    age == null || age < 0 -> AgeKey(999, "বয়স / জন্মতারিখ অজানা")
                    age in 0..3 -> AgeKey(3, "০–৩+ বছর (ভর্তি-পূর্ব)")
                    age in 4..15 -> AgeKey(age, "${bn(age.toString())}+ বছর")
                    else -> AgeKey(16, "১৬+ বছর")
                }
            }
            grouped.entries
                .sortedBy { it.key.sortOrder }
                .map { (k, list) ->
                    val accent = when (k.sortOrder) {
                        3 -> SurveyBreakdownAccent.SKY
                        4, 5 -> SurveyBreakdownAccent.TEAL
                        in 6..10 -> SurveyBreakdownAccent.EMERALD
                        999 -> SurveyBreakdownAccent.AMBER
                        else -> SurveyBreakdownAccent.INDIGO
                    }
                    makeBreakdownGroup(
                        key = "age_${k.sortOrder}",
                        title = k.label,
                        subtitle = summarizeStatusShort(list),
                        accent = accent,
                        groupItems = list
                    )
                }
        }

        SurveyBreakdownDimension.GENDER -> {
            val genderOrder = listOf(
                SurveyGender.BOY,
                SurveyGender.GIRL,
                SurveyGender.OTHER,
                SurveyGender.UNKNOWN
            )
            val byGender = items.groupBy { it.child.gender }
            genderOrder.mapNotNull { gender ->
                val list = byGender[gender].orEmpty()
                if (list.isEmpty()) return@mapNotNull null
                val accent = when (gender) {
                    SurveyGender.BOY -> SurveyBreakdownAccent.SKY
                    SurveyGender.GIRL -> SurveyBreakdownAccent.ROSE
                    SurveyGender.OTHER -> SurveyBreakdownAccent.INDIGO
                    SurveyGender.UNKNOWN -> SurveyBreakdownAccent.AMBER
                }
                makeBreakdownGroup(
                    key = "gender_${gender.id}",
                    title = gender.labelBn,
                    subtitle = summarizeStatusShort(list),
                    accent = accent,
                    groupItems = list
                )
            }
        }

        SurveyBreakdownDimension.RELIGION -> {
            items.groupBy { it.child.religion.trim().ifBlank { "অনির্ধারিত ধর্ম" } }
                .entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, List<SurveyResolvedItem>>> { it.value.size }
                        .thenBy { it.key }
                )
                .map { (religion, list) ->
                    val accent = when {
                        religion.contains("ইসলাম") -> SurveyBreakdownAccent.EMERALD
                        religion.contains("হিন্দু") -> SurveyBreakdownAccent.AMBER
                        religion.contains("বৌদ্ধ") -> SurveyBreakdownAccent.INDIGO
                        religion.contains("খ্রীষ্ট") || religion.contains("খ্রিস্ট") -> SurveyBreakdownAccent.SKY
                        else -> SurveyBreakdownAccent.SLATE
                    }
                    makeBreakdownGroup(
                        key = "rel_$religion",
                        title = religion,
                        subtitle = summarizeStatusShort(list),
                        accent = accent,
                        groupItems = list
                    )
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SurveyBreakdownTab(
    items: List<SurveyResolvedItem>,
    institutions: List<SurveyInstitutionGroup>,
    auditReport: SurveyAuditReport,
    config: SurveyYearConfig,
    formerStudentsCount: Int = 0,
    holdCount: Int = 0,
    onOpenFormerStudents: () -> Unit = {},
    onOpenHoldChildren: () -> Unit = {},
    onEditChild: (SurveyResolvedItem) -> Unit = {}
) {
    var selectedDimension by remember { mutableStateOf(SurveyBreakdownDimension.INSTITUTION) }
    var expandedGroupKey by remember(selectedDimension) { mutableStateOf<String?>(null) }
    var showFullGroupKeys by remember(selectedDimension) { mutableStateOf<Set<String>>(emptySet()) }
    var showAuditPanel by remember { mutableStateOf(false) }

    val groups = remember(items, selectedDimension, institutions) {
        buildSurveyBreakdownGroups(
            items = items,
            dimension = selectedDimension,
            institutions = institutions
        )
    }

    val totalBoys = remember(items) { items.count { it.child.gender == SurveyGender.BOY } }
    val totalGirls = remember(items) { items.count { it.child.gender == SurveyGender.GIRL } }
    val auditIssuesTotal = remember(auditReport) {
        auditReport.missingDobCount +
            auditReport.unknownGenderCount +
            auditReport.age6PlusNotEnrolledCount +
            auditReport.ownSchoolMissingClassCount
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact Overview + Quick Reference Pills (Former / Hold / Audit — no Import button here)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurveyThemeTokens.cardSurface(),
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "মোট ${bn(items.size.toString())} জন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SlateText
                        )
                        GenderDotMetric(label = "বালক ${bn(totalBoys.toString())}", color = SkyInfo)
                        GenderDotMetric(label = "বালিকা ${bn(totalGirls.toString())}", color = RoseDanger)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "${bn(groups.size.toString())}টি ভাগ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .blockParentHorizontalPagerSwipe()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactUtilityBadge(
                        icon = Icons.Rounded.HistoryEdu,
                        label = "প্রাক্তন (${bn(formerStudentsCount.toString())})",
                        accent = IndigoOffice,
                        containerColor = IndigoSoft,
                        onClick = onOpenFormerStudents,
                        modifier = Modifier.testTag("survey_breakdown_former_open_btn")
                    )
                    CompactUtilityBadge(
                        icon = Icons.Rounded.Archive,
                        label = "হোল্ড (${bn(holdCount.toString())})",
                        accent = AmberNotice,
                        containerColor = AmberBg,
                        onClick = onOpenHoldChildren,
                        modifier = Modifier.testTag("survey_breakdown_hold_card")
                    )
                    if (auditIssuesTotal > 0) {
                        CompactUtilityBadge(
                            icon = Icons.Rounded.WarningAmber,
                            label = "অডিট (${bn(auditIssuesTotal.toString())}) ${if (showAuditPanel) "▲" else "▼"}",
                            accent = AmberNotice,
                            containerColor = if (showAuditPanel) AmberNotice.copy(alpha = 0.16f) else AmberBg,
                            onClick = { showAuditPanel = !showAuditPanel },
                            modifier = Modifier.testTag("survey_breakdown_audit_toggle_btn")
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showAuditPanel && auditIssuesTotal > 0,
                    enter = expandVertically(tween(160)) + fadeIn(tween(140)),
                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "অডিট (${bn(config.surveyYear.toString())}):",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = AmberNotice
                            )
                            Text(
                                "জন্মতারিখ নেই ${bn(auditReport.missingDobCount.toString())}",
                                fontSize = 11.sp,
                                color = SlateText
                            )
                            Text(
                                "লিঙ্গ অজানা ${bn(auditReport.unknownGenderCount.toString())}",
                                fontSize = 11.sp,
                                color = SlateText
                            )
                            Text(
                                "৬+ অভর্তি ${bn(auditReport.age6PlusNotEnrolledCount.toString())}",
                                fontSize = 11.sp,
                                color = SlateText
                            )
                            Text(
                                "নিজ স্কুলে শ্রেণি ফাঁকা ${bn(auditReport.ownSchoolMissingClassCount.toString())}",
                                fontSize = 11.sp,
                                color = SlateText
                            )
                        }
                    }
                }
            }
        }

        // Grouping Dimension Switcher (1 compact horizontal scrollable row)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .blockParentHorizontalPagerSwipe()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SurveyBreakdownDimension.entries.forEach { dim ->
                val isSelected = selectedDimension == dim
                SurveyCompactPill(
                    label = dim.labelBn,
                    selected = isSelected,
                    accent = if (isSelected) TealPrimary else IndigoOffice,
                    showCheck = false,
                    icon = dim.icon(),
                    onClick = { selectedDimension = dim },
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .testTag("survey_breakdown_dim_${dim.id}")
                )
            }
        }

        // Modern Compact Breakdown Cards
        if (groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.People,
                        contentDescription = null,
                        tint = SlateMuted,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        "এই বিভাগে দেখানোর মতো কোনো শিশু নেই",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted
                    )
                }
            }
        } else {
            val totalPool = items.size.coerceAtLeast(1)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(groups, key = { it.key }) { grp ->
                    val expanded = expandedGroupKey == grp.key
                    val accentColor = grp.accent.toColor()
                    val pct = ((grp.total * 100f) / totalPool).roundToInt().coerceIn(0, 100)

                    Card(
                        onClick = { expandedGroupKey = if (expanded) null else grp.key },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
                        border = BorderStroke(
                            width = if (expanded) 1.4.dp else 1.dp,
                            color = if (expanded) accentColor.copy(alpha = 0.6f) else SurveyThemeTokens.cardBorder()
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("survey_breakdown_group_${grp.key}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accentColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = selectedDimension.icon(),
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = grp.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = grp.subtitle,
                                            fontSize = 11.sp,
                                            color = SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${bn(pct.toString())}%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = accentColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = "${bn(grp.total.toString())} জন",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (expanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                                        tint = SlateMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Gender breakdown pills + proportional distribution bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GenderDotMetric("বালক ${bn(grp.boys.toString())}", SkyInfo)
                                    GenderDotMetric("বালিকা ${bn(grp.girls.toString())}", RoseDanger)
                                    if (grp.otherOrUnknown > 0) {
                                        GenderDotMetric("অন্য ${bn(grp.otherOrUnknown.toString())}", SlateMuted)
                                    }
                                }

                                val barFill = (grp.total.toFloat() / totalPool.toFloat()).coerceIn(0.03f, 1f)
                                val boysFrac = (grp.boys.toFloat() / grp.total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                val girlsFrac = (grp.girls.toFloat() / grp.total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f - boysFrac)
                                val otherFrac = (1f - boysFrac - girlsFrac).coerceAtLeast(0f)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(SurveyThemeTokens.pillSurface())
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth(barFill)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(99.dp))
                                    ) {
                                        if (boysFrac > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(boysFrac)
                                                    .fillMaxHeight()
                                                    .background(SkyInfo)
                                            )
                                        }
                                        if (girlsFrac > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(girlsFrac)
                                                    .fillMaxHeight()
                                                    .background(RoseDanger)
                                            )
                                        }
                                        if (otherFrac > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(otherFrac)
                                                    .fillMaxHeight()
                                                    .background(SlateMuted.copy(alpha = 0.6f))
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(tween(170)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                            ) {
                                val showAll = grp.key in showFullGroupKeys
                                val previewLimit = 30
                                val visibleItems = if (showAll) grp.items else grp.items.take(previewLimit)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                                    Spacer(Modifier.height(2.dp))
                                    visibleItems.forEach { childItem ->
                                        val genderColor = when (childItem.child.gender) {
                                            SurveyGender.BOY -> SkyInfo
                                            SurveyGender.GIRL -> RoseDanger
                                            else -> SlateMuted
                                        }
                                        val meta = buildList {
                                            add(childItem.ageBucketLabel)
                                            if (childItem.snapshot.classLabel.isNotBlank()) add(childItem.snapshot.classLabel)
                                            if (selectedDimension != SurveyBreakdownDimension.VILLAGE && childItem.child.village.isNotBlank()) {
                                                add(childItem.child.village)
                                            }
                                            if (selectedDimension != SurveyBreakdownDimension.STATUS) {
                                                add(childItem.snapshot.educationStatus.shortBn)
                                            }
                                        }.joinToString(" · ")

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(7.dp))
                                                .clickable { onEditChild(childItem) }
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(genderColor)
                                            )
                                            Text(
                                                text = childItem.child.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(0.95f)
                                            )
                                            Text(
                                                text = meta,
                                                fontSize = 11.sp,
                                                color = SlateMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1.1f)
                                            )
                                        }
                                    }

                                    if (!showAll && grp.items.size > previewLimit) {
                                        TextButton(
                                            onClick = { showFullGroupKeys = showFullGroupKeys + grp.key },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(
                                                "আরও ${bn((grp.items.size - previewLimit).toString())} জন দেখুন",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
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
    }
}

@Composable
private fun GenderDotMetric(
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = SlateMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactUtilityBadge(
    icon: ImageVector,
    label: String,
    accent: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.heightIn(min = 30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.5.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

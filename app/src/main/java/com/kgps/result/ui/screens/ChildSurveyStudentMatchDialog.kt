@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveyEngine.SurveyUnlistedBatchSourceMode
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.SurveyChildRecord
import com.kgps.result.SurveyEnrollmentSource
import com.kgps.result.SurveyStudentMatchSuggestion
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private enum class BatchMatchActionKind {
    CLASS_AND_AGE,
    AGE_ONLY
}

internal fun buildMatchReasonSummaryLine(sg: SurveyStudentMatchSuggestion): String {
    val curCls = sg.snapshot?.classLabel?.trim().orEmpty()
    val curRoll = sg.snapshot?.rollNo?.trim().orEmpty()
    val curClsRoll = when {
        curCls.isNotBlank() && curRoll.isNotBlank() -> "$curCls, রোল ${bn(curRoll)}"
        curCls.isNotBlank() -> curCls
        else -> "তথ্য নেই"
    }
    val schoolClsRoll = if (sg.yearDelta == 0 && sg.student.roll > 0) {
        "${sg.studentClassLabel}, রোল ${bn(sg.student.roll.toString())}"
    } else {
        sg.studentClassLabel
    }
    val curAgeText = sg.currentSurveyAgeYears?.takeIf { it >= 0 }?.let { "${bn(it.toString())} বছর" } ?: "অজানা"
    val stAgeText = sg.studentAgeYears?.takeIf { it >= 0 }?.let { "${bn(it.toString())} বছর" } ?: "অজানা"
    val reasonTag = sg.matchReasonBn.ifBlank { "তথ্য মিলেছে" }

    if (sg.isPrimaryGraduatedInSurveyYear) {
        val sourceNote = sg.sourceSessionYear?.let {
            "${bn(it.toString())} সেশনে ${sg.sourceStudentClassLabel}"
        } ?: "স্কুলে ${sg.sourceStudentClassLabel}"
        val targetDesc = "${sg.studentClassLabel} (অন্য বিদ্যালয়/মাধ্যমিক)"
        val gradVerb = if (sg.terminalClassRank <= 5) {
            "প্রাইমারি শেষ করায়"
        } else {
            "বিদ্যালয়ের শেষ শ্রেণি (${bn(sg.terminalClassRank.toString())}ম) শেষ করায়"
        }
        return when {
            !sg.needsUpdate ->
                "$reasonTag — $sourceNote সমাপ্ত করে জরিপে '${curCls.ifBlank { sg.studentClassLabel }}' (অন্য বিদ্যালয়/মাধ্যমিক) ও বয়স ($stAgeText) ঠিকভাবে মিলানো আছে।"
            !sg.hasClassChange && sg.hasAgeChange ->
                "$reasonTag — $sourceNote সমাপ্ত শিক্ষার্থী; জন্মতারিখ অনুযায়ী বয়স ($curAgeText → $stAgeText) হালনাগাদ করতে মিলানো হচ্ছে।"
            else ->
                "$reasonTag — $sourceNote সমাপ্ত করে $gradVerb জরিপে '$curClsRoll' আপডেট করে '$targetDesc' ও বয়স ($curAgeText → $stAgeText) মিলানো হচ্ছে।"
        }
    }

    if (sg.yearDelta != 0) {
        val sessionNote = sg.sourceSessionYear?.let {
            "${bn(it.toString())} সেশনের ${sg.sourceStudentClassLabel} থেকে "
        }.orEmpty()
        return when {
            !sg.isStatusAlignedInSurvey ->
                "$reasonTag — ${sessionNote}জরিপে 'নিজ বিদ্যালয়' (${sg.studentClassLabel}) হিসেবে যুক্ত করতে শ্রেণি ($curClsRoll → ${sg.studentClassLabel}) ও বয়স ($curAgeText → $stAgeText) মিলানো হচ্ছে।"
            sg.hasClassChange && sg.hasAgeChange ->
                "$reasonTag — ${sessionNote}শ্রেণি ($curClsRoll → ${sg.studentClassLabel}) ও বয়স ($curAgeText → $stAgeText) হিসাব অনুযায়ী আপডেট করতে মিলানো হচ্ছে।"
            sg.hasClassChange ->
                "$reasonTag — ${sessionNote}হিসাব অনুযায়ী জরিপের '$curClsRoll' আপডেট করে '${sg.studentClassLabel}' বসাতে মিলানো হচ্ছে।"
            sg.hasAgeChange ->
                "$reasonTag — জন্মতারিখ অনুযায়ী বয়স ($curAgeText → $stAgeText) হালনাগাদ করতে মিলানো হচ্ছে (${sg.studentClassLabel})।"
            else ->
                "$reasonTag — ${sessionNote}জরিপে '${sg.studentClassLabel}' ও বয়স ($stAgeText) ঠিকভাবে মিলানো আছে।"
        }
    }

    if (sg.isRepeaterInSurveyYear) {
        return when {
            !sg.isAlreadyOwnSchoolLinked ->
                "$reasonTag — মূল অ্যাপে রিপিটার থাকায় জরিপে 'নিজ বিদ্যালয়' ($schoolClsRoll) ও রিপিটার টিক অন করে বয়স ($curAgeText → $stAgeText) মিলানো হচ্ছে।"
            sg.hasClassChange || sg.hasRepeaterChange || sg.hasAgeChange ->
                "$reasonTag — মূল অ্যাপে রিপিটার থাকায় জরিপে একই শ্রেণি ($schoolClsRoll) ও রিপিটার টিক আপডেট করে বয়স ($curAgeText → $stAgeText) মিলানো হচ্ছে।"
            else ->
                "$reasonTag — রিপিটার হিসেবে জরিপ ও স্কুলের খাতায় $schoolClsRoll এবং বয়স ($stAgeText) হুবহু মিলানো আছে।"
        }
    }

    return when {
        !sg.isAlreadyOwnSchoolLinked ->
            "$reasonTag — জরিপে 'নিজ বিদ্যালয়' হিসেবে যুক্ত করতে শ্রেণি ($curClsRoll → $schoolClsRoll) ও বয়স ($curAgeText → $stAgeText) মিলানো হচ্ছে।"
        sg.hasClassChange && sg.hasAgeChange ->
            "$reasonTag — শ্রেণি/রোল ($curClsRoll → $schoolClsRoll) ও বয়স ($curAgeText → $stAgeText) স্কুলের খাতার সাথে মিলিয়ে আপডেট করতে মিলানো হচ্ছে।"
        sg.hasClassChange ->
            "$reasonTag — স্কুলের খাতায় শ্রেণি/রোল বদলানোয় জরিপের '$curClsRoll' আপডেট করে '$schoolClsRoll' বসাতে মিলানো হচ্ছে।"
        sg.hasAgeChange ->
            "$reasonTag — স্কুলের জন্মতারিখ অনুযায়ী বয়স ($curAgeText → $stAgeText) হালনাগাদ করতে মিলানো হচ্ছে ($schoolClsRoll)।"
        else ->
            "$reasonTag — জরিপ ও স্কুলের খাতায় $schoolClsRoll এবং বয়স ($stAgeText) হুবহু মিলানো আছে।"
    }
}

@Composable
fun ChildSurveyStudentMatchDialog(
    surveyYear: Int,
    suggestions: List<SurveyStudentMatchSuggestion>,
    unlistedStudents: List<Student>,
    allStudents: List<Student> = unlistedStudents,
    catchmentVillages: List<String> = emptyList(),
    settings: Settings,
    sourceSessionYear: Int? = null,
    yearDelta: Int = 0,
    highestOwnClassRank: Int = 5,
    onDismiss: () -> Unit,
    onApplySingleMatch: (SurveyStudentMatchSuggestion, updateClassAndRoll: Boolean, updateAge: Boolean) -> Unit,
    onApplyAllMatches: (targets: List<SurveyStudentMatchSuggestion>, updateClassAndRoll: Boolean, updateAge: Boolean) -> Unit,
    onEditSurveyChild: (SurveyChildRecord) -> Unit = {},
    onRelinkMatchedStudent: (SurveyChildRecord, Student?) -> Unit = { _, _ -> },
    onAddUnlistedStudent: (Student, SurveyEnrollmentSource) -> Unit,
    onAddAllUnlistedStudents: (SurveyUnlistedBatchSourceMode) -> Unit = {},
    onEditUnlistedStudent: (Student) -> Unit = {},
    onOpenGuide: (() -> Unit)? = null
) {
    var innerTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyPendingFilter by remember(suggestions) {
        mutableStateOf(suggestions.any { it.needsUpdate })
    }
    var dismissedPairKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingBatchAction by remember { mutableStateOf<BatchMatchActionKind?>(null) }
    var showBatchAddUnlistedConfirm by remember { mutableStateOf(false) }
    var selectedBatchSourceMode by remember { mutableStateOf(SurveyUnlistedBatchSourceMode.AUTO_BY_VILLAGE) }
    var editingSuggestion by remember { mutableStateOf<SurveyStudentMatchSuggestion?>(null) }

    val activeSuggestions = remember(suggestions, dismissedPairKeys) {
        suggestions.filterNot { "${it.child.id}_${it.student.id}" in dismissedPairKeys }
    }
    val pendingSuggestions = remember(activeSuggestions) {
        activeSuggestions.filter { it.needsUpdate }
    }

    val filteredSuggestions = remember(activeSuggestions, pendingSuggestions, onlyPendingFilter, searchQuery) {
        val base = if (onlyPendingFilter) pendingSuggestions else activeSuggestions
        val q = searchQuery.trim().lowercase()
        val qAscii = fromBn(q)
        if (q.isEmpty()) base
        else base.filter { sg ->
            sg.child.name.lowercase().contains(q) ||
                sg.child.fatherName.lowercase().contains(q) ||
                sg.student.name.lowercase().contains(q) ||
                sg.studentClassLabel.lowercase().contains(q) ||
                fromBn(sg.student.roll.toString()).contains(qAscii)
        }
    }

    val filteredUnlisted = remember(unlistedStudents, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val qAscii = fromBn(q)
        if (q.isEmpty()) unlistedStudents
        else unlistedStudents.filter { st ->
            st.name.lowercase().contains(q) ||
                st.village.lowercase().contains(q) ||
                fromBn(st.mobile).contains(qAscii) ||
                fromBn(st.roll.toString()).contains(qAscii)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.98f)
                .widthIn(max = 920.dp)
                .fillMaxHeight(0.94f),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "স্কুল মিলাও (${bn(surveyYear.toString())})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = SlateText
                            )
                            Text(
                                "স্কুলের মূল খাতা অপরিবর্তিত রেখে শুধু জরিপ আপডেট হবে",
                                fontSize = 11.sp,
                                color = TealPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onOpenGuide != null) {
                                MatchCompactPillButton(
                                    label = "নির্দেশিকা",
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    containerColor = IndigoSoft,
                                    contentColor = IndigoOffice,
                                    borderColor = IndigoOffice.copy(alpha = 0.35f),
                                    heightDp = 32,
                                    onClick = onOpenGuide,
                                    modifier = Modifier.testTag("survey_match_guide_btn")
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("survey_match_close_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                            }
                        }
                    }
                }

                TabRow(selectedTabIndex = innerTab) {
                    Tab(
                        selected = innerTab == 0,
                        onClick = { innerTab = 0 },
                        text = {
                            Text(
                                "মিল (${bn(activeSuggestions.size.toString())})",
                                fontSize = 12.5.sp,
                                fontWeight = if (innerTab == 0) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                    Tab(
                        selected = innerTab == 1,
                        onClick = { innerTab = 1 },
                        text = {
                            Text(
                                "জরিপে নেই (${bn(unlistedStudents.size.toString())})",
                                fontSize = 12.5.sp,
                                fontWeight = if (innerTab == 1) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }

                // Clear compact guide banner + search
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (innerTab == 0) IndigoSoft.copy(alpha = 0.65f) else TealSoft.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (innerTab == 0) IndigoOffice.copy(alpha = 0.25f) else TealPrimary.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (innerTab == 0) IndigoOffice else TealPrimary,
                                modifier = Modifier.padding(top = 1.dp).size(15.dp)
                            )
                            Text(
                                text = if (innerTab == 0) {
                                    "নির্দেশনা: একসাথে করতে '১-ক্লিকে সব মিলান' চাপুন (কনফার্মেশন চাইবে)। এককভাবে 'শুধু বয়স', 'বয়স ও শ্রেণি', ফর্ম সংশোধনে 'এডিট', এবং ভুল ম্যাচ হলে 'ভুল মিল' চাপুন।"
                                } else {
                                    "নির্দেশনা: স্কুলের নতুন/অতালিকাভুক্ত শিক্ষার্থী যোগ করতে '১-ক্লিকে সব যোগ' চাপুন (কনফার্মেশন চাইবে), অথবা কার্ড থেকে 'জরিপ এলাকা', 'বাহিরের' বা 'এডিট' ব্যবহার করুন।"
                                },
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = SlateText
                            )
                        }
                    }

                    if (sourceSessionYear != null && yearDelta != 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("survey_match_session_projection_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = AmberNotice,
                                    modifier = Modifier.padding(top = 1.dp).size(15.dp)
                                )
                                Text(
                                    text = if (yearDelta > 0) {
                                        val gradLabel = when (highestOwnClassRank) {
                                            5 -> "৫ম সমাপ্ত → ৬ষ্ঠ/অন্য বিদ্যালয়"
                                            8 -> "৮ম সমাপ্ত → ৯ম/অন্য বিদ্যালয়"
                                            else -> "${bn(highestOwnClassRank.toString())}ম সমাপ্ত → ${bn((highestOwnClassRank + 1).toString())}ম/অন্য বিদ্যালয়"
                                        }
                                        "সেশন মিল নীতি: স্কুলের ${bn(sourceSessionYear.toString())} সেশনের শ্রেণিকে +${bn(yearDelta.toString())} বছর ধরে ${bn(surveyYear.toString())} জরিপের শ্রেণিতে হিসাব করা হচ্ছে ($gradLabel) এবং পুরোনো রোল চাপানো হবে না।"
                                    } else {
                                        "সেশন মিল নীতি: স্কুলের ${bn(sourceSessionYear.toString())} সেশন থেকে ${bn(surveyYear.toString())} জরিপের পূর্ববর্তী শ্রেণিতে হিসাব করে মিলানো হচ্ছে।"
                                    },
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = SlateText,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if ((innerTab == 0 && activeSuggestions.size > 4) || (innerTab == 1 && unlistedStudents.size > 4)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("নাম, রোল বা গ্রাম দিয়ে খুঁজুন...", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(15.dp))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("survey_match_search_input")
                        )
                    }
                }

                if (innerTab == 0) {
                    // Compact Filter + 1-Click Bar (low-height buttons)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .padding(bottom = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SurveyCompactPill(
                            label = "বাকি (${bn(pendingSuggestions.size.toString())})",
                            selected = onlyPendingFilter,
                            accent = AmberNotice,
                            onClick = { onlyPendingFilter = true },
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .testTag("survey_match_filter_pending")
                        )
                        SurveyCompactPill(
                            label = "সব (${bn(activeSuggestions.size.toString())})",
                            selected = !onlyPendingFilter,
                            accent = IndigoOffice,
                            onClick = { onlyPendingFilter = false },
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .testTag("survey_match_filter_all")
                        )

                        if (activeSuggestions.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(SurveyThemeTokens.cardBorder())
                            )
                            MatchCompactPillButton(
                                label = "১-ক্লিকে সব মিলান",
                                icon = Icons.Rounded.DoneAll,
                                containerColor = TealPrimary,
                                contentColor = Color.White,
                                borderColor = TealPrimary,
                                heightDp = 33,
                                onClick = { pendingBatchAction = BatchMatchActionKind.CLASS_AND_AGE },
                                modifier = Modifier.testTag("survey_apply_all_both_btn")
                            )
                            MatchCompactPillButton(
                                label = "সবার শুধু বয়স",
                                icon = Icons.Rounded.Sync,
                                containerColor = IndigoSoft,
                                contentColor = IndigoOffice,
                                borderColor = IndigoOffice.copy(alpha = 0.35f),
                                heightDp = 33,
                                onClick = { pendingBatchAction = BatchMatchActionKind.AGE_ONLY },
                                modifier = Modifier.testTag("survey_apply_all_age_btn")
                            )
                        }
                    }

                    HorizontalDivider(color = SurveyThemeTokens.cardBorder())

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (filteredSuggestions.isEmpty()) {
                            item {
                                Text(
                                    if (onlyPendingFilter && activeSuggestions.isNotEmpty()) {
                                        "আপডেট বাকি আছে এমন কোনো মিল নেই — আগেরগুলো দেখতে 'সব' ট্যাবে যান।"
                                    } else {
                                        "এই মুহূর্তে মিলানোর মতো কোনো শিক্ষার্থী পাওয়া যায়নি।"
                                    },
                                    color = SlateMuted,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        items(filteredSuggestions, key = { "${it.child.id}_${it.student.id}" }) { sg ->
                            val needsUpdate = sg.needsUpdate
                            val summaryLine = remember(sg) { buildMatchReasonSummaryLine(sg) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (needsUpdate) SurveyThemeTokens.cardBorder() else EmeraldGrade.copy(alpha = 0.35f)
                                ),
                                color = SurveyThemeTokens.cardSurface()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sg.child.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (sg.isRepeaterInSurveyYear) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = RoseBg,
                                                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        text = "রিপিটার",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = RoseDanger,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                    )
                                                }
                                            }
                                            if (sg.isPrimaryGraduatedInSurveyYear) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = IndigoSoft,
                                                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.3f))
                                                ) {
                                                    Text(
                                                        text = if (sg.isArchivedAlumniMatch) {
                                                            "প্রাক্তন → ${sg.studentClassLabel}"
                                                        } else {
                                                            "${bn(sg.terminalClassRank.toString())}ম সমাপ্ত → ${sg.studentClassLabel}"
                                                        },
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = IndigoOffice,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (needsUpdate) AmberBg else EmeraldSoft,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (needsUpdate) AmberBorder else EmeraldGrade.copy(alpha = 0.35f)
                                                )
                                            ) {
                                                Text(
                                                    text = if (needsUpdate) "আপডেট বাকি" else "মিলানো আছে",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (needsUpdate) AmberNotice else EmeraldGrade,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = summaryLine,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.5.sp,
                                        color = if (needsUpdate) SlateText else EmeraldGrade
                                    )

                                    // Low-height reliable 1-tap action buttons (no horizontalScroll interception)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        MatchCompactPillButton(
                                            label = "শুধু বয়স",
                                            icon = null,
                                            containerColor = IndigoSoft,
                                            contentColor = IndigoOffice,
                                            borderColor = IndigoOffice.copy(alpha = 0.32f),
                                            heightDp = 31,
                                            onClick = { onApplySingleMatch(sg, false, true) },
                                            modifier = Modifier.testTag("survey_match_age_btn_${sg.child.id}")
                                        )
                                        MatchCompactPillButton(
                                            label = "বয়স ও শ্রেণি",
                                            icon = Icons.Rounded.Check,
                                            containerColor = TealPrimary,
                                            contentColor = Color.White,
                                            borderColor = TealPrimary,
                                            heightDp = 31,
                                            onClick = { onApplySingleMatch(sg, true, true) },
                                            modifier = Modifier.testTag("survey_match_both_btn_${sg.child.id}")
                                        )
                                        MatchCompactPillButton(
                                            label = "এডিট",
                                            icon = Icons.Rounded.Edit,
                                            containerColor = SurveyThemeTokens.pillSurface(),
                                            contentColor = SlateText,
                                            borderColor = SurveyThemeTokens.cardBorder(),
                                            heightDp = 31,
                                            onClick = { onEditSurveyChild(sg.child) },
                                            modifier = Modifier.testTag("survey_match_edit_btn_${sg.child.id}")
                                        )
                                        MatchCompactPillButton(
                                            label = "ভুল মিল",
                                            icon = Icons.Rounded.LinkOff,
                                            containerColor = RoseBg,
                                            contentColor = RoseDanger,
                                            borderColor = RoseDanger.copy(alpha = 0.35f),
                                            heightDp = 31,
                                            onClick = { editingSuggestion = sg },
                                            modifier = Modifier.testTag("survey_match_wrong_btn_${sg.child.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Tab 1: Unlisted students (Compact 1-Click Add All + per-card multiple buttons)
                    if (unlistedStudents.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "মোট ${bn(filteredUnlisted.size.toString())} জন শিক্ষার্থী বাকি",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateMuted
                            )
                            MatchCompactPillButton(
                                label = "১-ক্লিকে সব যোগ (${bn(unlistedStudents.size.toString())})",
                                icon = Icons.Rounded.PersonAdd,
                                containerColor = TealPrimary,
                                contentColor = Color.White,
                                borderColor = TealPrimary,
                                heightDp = 33,
                                onClick = { showBatchAddUnlistedConfirm = true },
                                modifier = Modifier.testTag("survey_add_all_unlisted_btn")
                            )
                        }
                    }

                    HorizontalDivider(color = SurveyThemeTokens.cardBorder())

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (filteredUnlisted.isEmpty()) {
                            item {
                                Text(
                                    "বিদ্যালয়ের সব শিক্ষার্থী ইতোমধ্যে জরিপের সাথে যুক্ত আছে।",
                                    color = EmeraldGrade,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        items(filteredUnlisted, key = { it.id }) { st ->
                            val projection = remember(st, settings, yearDelta, highestOwnClassRank) {
                                ChildSurveyEngine.projectStudentForSurveyYear(
                                    student = st,
                                    settings = settings,
                                    yearDelta = yearDelta,
                                    highestOwnClassRank = highestOwnClassRank
                                )
                            }
                            val suggestedSource = remember(st.village, catchmentVillages) {
                                ChildSurveyEngine.resolveCatchmentEnrollmentSource(st.village, catchmentVillages)
                            }
                            val isSuggestedInArea = suggestedSource == SurveyEnrollmentSource.IN_CATCHMENT_SURVEY

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                                color = SurveyThemeTokens.cardSurface()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val titleText = if (yearDelta == 0) {
                                            "${st.name} — ${projection.targetClassLabel} (রোল ${bn(st.roll.toString())})"
                                        } else {
                                            "${st.name} — ${projection.targetClassLabel}${if (projection.isGraduatedPrimary) " (অন্য বিদ্যালয়)" else ""}"
                                        }
                                        Text(
                                            text = titleText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (projection.isGraduatedPrimary) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = AmberBg,
                                                    border = BorderStroke(1.dp, AmberBorder)
                                                ) {
                                                    Text(
                                                        text = "${bn(highestOwnClassRank.toString())}ম সমাপ্ত → ${projection.targetClassLabel}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = AmberNotice,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                    )
                                                }
                                            }
                                            if (catchmentVillages.isNotEmpty() && st.village.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (isSuggestedInArea) EmeraldSoft else IndigoSoft,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isSuggestedInArea) EmeraldGrade.copy(alpha = 0.3f) else IndigoOffice.copy(alpha = 0.25f)
                                                    )
                                                ) {
                                                    Text(
                                                        text = if (isSuggestedInArea) "এলাকার গ্রাম" else "বাহিরের গ্রাম",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isSuggestedInArea) EmeraldGrade else IndigoOffice,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    val fatherName = StudentProfileHelper.resolveFatherName(st, settings)
                                    val subText = if (sourceSessionYear != null && yearDelta != 0) {
                                        val rollNote = if (st.roll > 0) ", রোল ${bn(st.roll.toString())}" else ""
                                        val targetDesc = if (projection.isGraduatedPrimary) {
                                            "${projection.targetClassLabel} (অন্য বিদ্যালয়/মাধ্যমিক)"
                                        } else {
                                            projection.targetClassLabel
                                        }
                                        "${bn(sourceSessionYear.toString())} সেশনে ${projection.sourceClassLabel}$rollNote · ${bn(surveyYear.toString())} জরিপে $targetDesc হিসেবে যুক্ত হবে (পিতা: ${fatherName.ifBlank { "-" }}, গ্রাম: ${st.village.ifBlank { "-" }})।"
                                    } else {
                                        "স্কুলের খাতায় থাকলেও ${bn(surveyYear.toString())} সালের জরিপে নেই (পিতা: ${fatherName.ifBlank { "-" }}, গ্রাম: ${st.village.ifBlank { "-" }}) — জরিপে যুক্ত করতে বাছাই করুন।"
                                    }
                                    Text(
                                        text = subText,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.5.sp,
                                        color = SlateMuted
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        MatchCompactPillButton(
                                            label = "জরিপ এলাকা",
                                            icon = Icons.Rounded.Check,
                                            containerColor = if (isSuggestedInArea) TealPrimary else TealSoft,
                                            contentColor = if (isSuggestedInArea) Color.White else TealPrimary,
                                            borderColor = TealPrimary.copy(alpha = 0.45f),
                                            heightDp = 31,
                                            onClick = { onAddUnlistedStudent(st, SurveyEnrollmentSource.IN_CATCHMENT_SURVEY) },
                                            modifier = Modifier.testTag("survey_unlisted_in_btn_${st.id}")
                                        )
                                        MatchCompactPillButton(
                                            label = "বাহিরের",
                                            icon = null,
                                            containerColor = if (!isSuggestedInArea && catchmentVillages.isNotEmpty()) IndigoOffice else IndigoSoft,
                                            contentColor = if (!isSuggestedInArea && catchmentVillages.isNotEmpty()) Color.White else IndigoOffice,
                                            borderColor = IndigoOffice.copy(alpha = 0.35f),
                                            heightDp = 31,
                                            onClick = { onAddUnlistedStudent(st, SurveyEnrollmentSource.OUTSIDE_SURVEY) },
                                            modifier = Modifier.testTag("survey_unlisted_out_btn_${st.id}")
                                        )
                                        MatchCompactPillButton(
                                            label = "এডিট",
                                            icon = Icons.Rounded.Edit,
                                            containerColor = SurveyThemeTokens.pillSurface(),
                                            contentColor = SlateText,
                                            borderColor = SurveyThemeTokens.cardBorder(),
                                            heightDp = 31,
                                            onClick = { onEditUnlistedStudent(st) },
                                            modifier = Modifier.testTag("survey_unlisted_edit_btn_${st.id}")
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

    // Confirmation Dialog for Tab 0 1-Click Batch Match
    pendingBatchAction?.let { action ->
        val targets = if (onlyPendingFilter && pendingSuggestions.isNotEmpty()) {
            pendingSuggestions
        } else {
            activeSuggestions
        }
        val classChanges = targets.count { it.hasClassChange }
        val ageChanges = targets.count { it.hasAgeChange }
        val isClassAndAge = action == BatchMatchActionKind.CLASS_AND_AGE

        AlertDialog(
            onDismissRequest = { pendingBatchAction = null },
            title = {
                Text(
                    text = if (isClassAndAge) "১-ক্লিকে সব তথ্য মিলাবেন?" else "সবার শুধু বয়স আপডেট করবেন?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isClassAndAge) {
                            "মোট ${bn(targets.size.toString())} জন শিশুর জরিপ তথ্য স্কুলের খাতা অনুযায়ী আপডেট হবে (শ্রেণি/রোল পরিবর্তন: ${bn(classChanges.toString())} জন, বয়স পরিবর্তন: ${bn(ageChanges.toString())} জন)।"
                        } else {
                            "মোট ${bn(targets.size.toString())} জন শিশুর জন্মতারিখ ও বয়স স্কুল থেকে আপডেট হবে (${bn(ageChanges.toString())} জনের বয়স পরিবর্তন)।"
                        },
                        fontSize = 13.sp,
                        color = SlateText
                    )
                    Text(
                        text = "স্কুলের মূল খাতার কোনো তথ্য বদলাবে না। কোনো ভুল হলে পরে কার্ডের 'এডিট' বাটনে তথ্য বদলাতে বা 'ভুল মিল' বাটনে লিংক বাতিল করতে পারবেন।",
                        fontSize = 11.5.sp,
                        color = SlateMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApplyAllMatches(targets, isClassAndAge, true)
                        pendingBatchAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 36.dp).testTag("survey_match_batch_confirm_btn")
                ) {
                    Text("নিশ্চিত করুন ও মিলান", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingBatchAction = null },
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Text("বাতিল", fontSize = 12.sp)
                }
            }
        )
    }

    // Confirmation Dialog for Tab 1 1-Click Batch Add Unlisted
    if (showBatchAddUnlistedConfirm) {
        val autoInCount = remember(unlistedStudents, catchmentVillages) {
            unlistedStudents.count {
                ChildSurveyEngine.resolveCatchmentEnrollmentSource(it.village, catchmentVillages) ==
                    SurveyEnrollmentSource.IN_CATCHMENT_SURVEY
            }
        }
        val autoOutCount = unlistedStudents.size - autoInCount

        AlertDialog(
            onDismissRequest = { showBatchAddUnlistedConfirm = false },
            title = {
                Text(
                    "১-ক্লিকে ${bn(unlistedStudents.size.toString())} জনকে জরিপে যোগ করবেন?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "এরা কোন এলাকার শিশু হিসেবে জরিপে যুক্ত হবে তা বাছাই করুন:",
                        fontSize = 12.5.sp,
                        color = SlateText
                    )
                    SurveyUnlistedBatchSourceMode.entries.forEach { mode ->
                        val isSel = selectedBatchSourceMode == mode
                        val sub = when (mode) {
                            SurveyUnlistedBatchSourceMode.AUTO_BY_VILLAGE ->
                                if (catchmentVillages.isEmpty()) {
                                    "জরিপ এলাকার গ্রাম সেট করা না থাকায় সবাই জরিপ এলাকা হিসেবে যুক্ত হবে"
                                } else {
                                    "জরিপ এলাকা ${bn(autoInCount.toString())} জন · বাহির থেকে আগত ${bn(autoOutCount.toString())} জন"
                                }
                            SurveyUnlistedBatchSourceMode.ALL_IN_CATCHMENT ->
                                "সবাই নিজ জরিপ এলাকার শিশু হিসেবে যুক্ত হবে"
                            SurveyUnlistedBatchSourceMode.ALL_OUTSIDE ->
                                "সবাই জরিপের বাহির থেকে আগত হিসেবে যুক্ত হবে"
                        }
                        Surface(
                            onClick = { selectedBatchSourceMode = mode },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) TealSoft else SurveyThemeTokens.pillSurface(),
                            border = BorderStroke(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) TealPrimary else SurveyThemeTokens.cardBorder()
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("survey_unlisted_batch_mode_${mode.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSel) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isSel) TealPrimary else SlateMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        mode.labelBn,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateText
                                    )
                                    Text(
                                        sub,
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddAllUnlistedStudents(selectedBatchSourceMode)
                        showBatchAddUnlistedConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 36.dp).testTag("survey_unlisted_batch_confirm_btn")
                ) {
                    Text("নিশ্চিত করুন ও যোগ করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBatchAddUnlistedConfirm = false },
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Text("বাতিল", fontSize = 12.sp)
                }
            }
        )
    }

    // Error Correction / Manual Edit / Relink / Unlink Dialog for Tab 0
    editingSuggestion?.let { sg ->
        MatchSuggestionCorrectionDialog(
            suggestion = sg,
            allStudents = allStudents,
            settings = settings,
            onDismiss = { editingSuggestion = null },
            onEditChildRecord = {
                editingSuggestion = null
                onEditSurveyChild(sg.child)
            },
            onRelinkStudent = { chosenStudent ->
                onRelinkMatchedStudent(sg.child, chosenStudent)
                editingSuggestion = null
            },
            onUnlinkWrongMatch = {
                dismissedPairKeys = dismissedPairKeys + "${sg.child.id}_${sg.student.id}"
                onRelinkMatchedStudent(sg.child, null)
                editingSuggestion = null
            }
        )
    }
}

@Composable
private fun MatchSuggestionCorrectionDialog(
    suggestion: SurveyStudentMatchSuggestion,
    allStudents: List<Student>,
    settings: Settings,
    onDismiss: () -> Unit,
    onEditChildRecord: () -> Unit,
    onRelinkStudent: (Student) -> Unit,
    onUnlinkWrongMatch: () -> Unit
) {
    var relinkQuery by remember { mutableStateOf("") }
    var showRelinkPicker by remember { mutableStateOf(false) }

    val matchedStudents = remember(allStudents, relinkQuery, suggestion.student.id) {
        val q = relinkQuery.trim().lowercase()
        val qAscii = fromBn(q)
        allStudents
            .filter { st ->
                q.isEmpty() ||
                    st.name.lowercase().contains(q) ||
                    fromBn(st.roll.toString()).contains(qAscii) ||
                    st.village.lowercase().contains(q)
            }
            .take(30)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(16.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ভুল সংশোধন ও এডিট",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = SlateText
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurveyThemeTokens.cardSurface(),
                    border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "জরিপের শিশু: ${suggestion.child.name}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SlateText
                        )
                        Text(
                            "পিতা: ${suggestion.child.fatherName.ifBlank { "-" }} · শ্রেণি: ${suggestion.snapshot?.classLabel?.ifBlank { "-" } ?: "-"}",
                            fontSize = 11.5.sp,
                            color = SlateMuted
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = SurveyThemeTokens.cardBorder())
                        Text(
                            text = if (suggestion.yearDelta != 0 && suggestion.sourceSessionYear != null) {
                                "মিলানো স্কুল শিক্ষার্থী: ${suggestion.student.name} (${bn(suggestion.sourceSessionYear.toString())} সেশন: ${suggestion.sourceStudentClassLabel}, রোল ${bn(suggestion.student.roll.toString())} → ${suggestion.studentClassLabel})"
                            } else {
                                "মিলানো স্কুল শিক্ষার্থী: ${suggestion.student.name} (${suggestion.studentClassLabel}, রোল ${bn(suggestion.student.roll.toString())})"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MatchCompactPillButton(
                        label = "শিশুর তথ্য এডিট",
                        icon = Icons.Rounded.Edit,
                        containerColor = IndigoOffice,
                        contentColor = Color.White,
                        borderColor = IndigoOffice,
                        heightDp = 36,
                        fillWidth = true,
                        onClick = onEditChildRecord,
                        modifier = Modifier.weight(1f).testTag("survey_match_edit_child_form_btn")
                    )
                    MatchCompactPillButton(
                        label = if (showRelinkPicker) "তালিকা লুকান" else "অন্য ছাত্র বাছুন",
                        icon = Icons.Rounded.Search,
                        containerColor = TealSoft,
                        contentColor = TealPrimary,
                        borderColor = TealPrimary.copy(alpha = 0.4f),
                        heightDp = 36,
                        fillWidth = true,
                        onClick = { showRelinkPicker = !showRelinkPicker },
                        modifier = Modifier.weight(1f).testTag("survey_match_relink_toggle_btn")
                    )
                }

                if (showRelinkPicker) {
                    OutlinedTextField(
                        value = relinkQuery,
                        onValueChange = { relinkQuery = it },
                        placeholder = { Text("সঠিক শিক্ষার্থীর নাম বা রোল লিখুন...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(matchedStudents, key = { it.id }) { st ->
                            val clsLbl = ChildSurveyEngine.surveyClassLabelForStudent(st.cls, settings)
                            Surface(
                                onClick = { onRelinkStudent(st) },
                                shape = RoundedCornerShape(9.dp),
                                color = SurveyThemeTokens.cardSurface(),
                                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${st.name} ($clsLbl · রোল ${bn(st.roll.toString())})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateText
                                        )
                                        if (st.village.isNotBlank()) {
                                            Text(st.village, fontSize = 10.5.sp, color = SlateMuted)
                                        }
                                    }
                                    Text("বাছুন", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TealPrimary)
                                }
                            }
                        }
                    }
                }

                MatchCompactPillButton(
                    label = "এই মিলটি ভুল — লিংক বাতিল করুন",
                    icon = Icons.Rounded.LinkOff,
                    containerColor = RoseBg,
                    contentColor = RoseDanger,
                    borderColor = RoseDanger.copy(alpha = 0.4f),
                    heightDp = 35,
                    fillWidth = true,
                    onClick = onUnlinkWrongMatch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_match_unlink_btn")
                )
            }
        }
    }
}

@Composable
private fun MatchCompactPillButton(
    label: String,
    icon: ImageVector?,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    heightDp: Int = 32,
    fillWidth: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val focusManager = LocalFocusManager.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 42.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    focusManager.clearFocus()
                    onClick()
                }
            )
    ) {
        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .height(heightDp.dp)
                .clip(shape)
                .indication(interactionSource, ripple(bounded = true))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

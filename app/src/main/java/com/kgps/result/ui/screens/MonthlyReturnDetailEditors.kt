@file:OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.DEFAULT_MONTHLY_RETURN_ATTESTATION
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.MonthlyReturnFontSizeSettings
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.PdfGen
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.ReturnTableFontConfig
import com.kgps.result.bn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.roundToInt

/**
 * Steps Monthly Return PDF font size through `.0, .2, .5, .7, +1.0` tenths sequence
 * (e.g., 1.0 -> 1.2 -> 1.5 -> 1.7 -> 2.0 -> 2.2 -> 2.5 -> 2.7 -> 3.0).
 */
internal fun stepMonthlyReturnFontSize(
    value: Float,
    deltaDirection: Int,
    minPt: Float,
    maxPt: Float
): Float {
    val minTenth = (minPt * 10f).roundToInt()
    val maxTenth = (maxPt * 10f).roundToInt().coerceAtLeast(minTenth)
    val cur = (value * 10f).roundToInt().coerceIn(minTenth, maxTenth)
    val nextTenth = when {
        deltaDirection > 0 -> {
            val base = (cur / 10) * 10
            val mod = cur % 10
            val candidate = when {
                mod < 2 -> base + 2
                mod < 5 -> base + 5
                mod < 7 -> base + 7
                else -> base + 10
            }
            candidate.coerceAtMost(maxTenth)
        }
        deltaDirection < 0 -> {
            val base = (cur / 10) * 10
            val mod = cur % 10
            val candidate = when {
                mod > 7 -> base + 7
                mod > 5 -> base + 5
                mod > 2 -> base + 2
                mod > 0 -> base
                else -> base - 3
            }
            candidate.coerceAtLeast(minTenth)
        }
        else -> cur
    }
    return nextTenth / 10f
}

// 6. বিদ্যালয়ের পরিচয় ও ব্যাংক
@Composable
fun SchoolProfileGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val m = r.meta
    fun setMeta(update: (com.kgps.result.MonthlyReturnSchoolMeta) -> com.kgps.result.MonthlyReturnSchoolMeta) {
        onUpdateReport(r.copy(meta = update(m)))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnSectionCard(
            title = "বিদ্যালয় ও ঠিকানা",
            subtitle = m.schoolName.ifBlank { "বিদ্যালয়, গ্রাম, ডাকঘর ও ই-মেইল" },
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF4338CA)
        ) {
            ReturnTextField(
                label = "বিদ্যালয়ের নাম",
                value = m.schoolName,
                onValueChange = { v -> setMeta { it.copy(schoolName = v) } },
                scriptKey = "SCHOOL_PROFILE:school_name",
                parentScriptKeys = listOf("SCHOOL_PROFILE")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "গ্রাম",
                    value = m.village,
                    onValueChange = { v -> setMeta { it.copy(village = v) } },
                    scriptKey = "SCHOOL_PROFILE:village",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip"),
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "ডাকঘর",
                    value = m.postOffice,
                    onValueChange = { v -> setMeta { it.copy(postOffice = v) } },
                    scriptKey = "SCHOOL_PROFILE:post_office",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip"),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "ইউনিয়ন/ পৌরসভা",
                    value = m.unionOrPourashava,
                    onValueChange = { v -> setMeta { it.copy(unionOrPourashava = v) } },
                    scriptKey = "SCHOOL_PROFILE:union",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip"),
                    modifier = Modifier.weight(1.3f)
                )
                ReturnTextField(
                    label = "ওয়ার্ড নং",
                    value = m.wardNo,
                    onValueChange = { v -> setMeta { it.copy(wardNo = v) } },
                    scriptKey = "SCHOOL_PROFILE:ward_no",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip"),
                    modifier = Modifier.weight(0.7f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "উপজেলা",
                    value = m.upazila,
                    onValueChange = { v -> setMeta { it.copy(upazila = v) } },
                    scriptKey = "SCHOOL_PROFILE:upazila",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip"),
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "জেলা",
                    value = m.district,
                    onValueChange = { v -> setMeta { it.copy(district = v) } },
                    scriptKey = "SCHOOL_PROFILE:district",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:address_strip"),
                    modifier = Modifier.weight(1f)
                )
            }
            ReturnTextField(
                label = "বিদ্যালয়ের ই-মেইল",
                value = m.email,
                onValueChange = { v -> setMeta { it.copy(email = v) } }
            )
        }

        ReturnSectionCard(
            title = "কোড, স্থাপন ও গ্রেড",
            subtitle = "EMIS ${m.emisCode.ifBlank { "—" }} · কোড ${m.schoolCode.ifBlank { "—" }} · গ্রেড ${m.schoolGrade.ifBlank { "—" }}",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF4338CA)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "স্থাপিত",
                    value = m.establishedYear,
                    onValueChange = { v -> setMeta { it.copy(establishedYear = v) } },
                    scriptKey = "SCHOOL_PROFILE:established_year",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:established_box"),
                    modifier = Modifier.weight(1f),
                    placeholder = "১৯৭৩ খ্রি."
                )
                ReturnTextField(
                    label = "বিদ্যালয়ের গ্রেড",
                    value = m.schoolGrade,
                    onValueChange = { v -> setMeta { it.copy(schoolGrade = v) } },
                    scriptKey = "SCHOOL_PROFILE:school_grade",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:codes_box"),
                    modifier = Modifier.weight(1f),
                    placeholder = "\"এ\""
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "EMIS কোড",
                    value = m.emisCode,
                    onValueChange = { v -> setMeta { it.copy(emisCode = v) } },
                    scriptKey = "SCHOOL_PROFILE:emis_code",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:codes_box"),
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "বিদ্যালয়ের কোড",
                    value = m.schoolCode,
                    onValueChange = { v -> setMeta { it.copy(schoolCode = v) } },
                    scriptKey = "SCHOOL_PROFILE:school_code",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:codes_box"),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "নির্মাণ সন",
                    value = m.constructionYears,
                    onValueChange = { v -> setMeta { it.copy(constructionYears = v) } },
                    scriptKey = "SCHOOL_PROFILE:construction_years",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:established_box"),
                    placeholder = "১৯৯১, ২০০৯ খ্রি.",
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "পুনঃনির্মাণ সন",
                    value = m.reconstructionYears,
                    onValueChange = { v -> setMeta { it.copy(reconstructionYears = v) } },
                    scriptKey = "SCHOOL_PROFILE:reconstruction_years",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:established_box"),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        ReturnSectionCard(
            title = "ব্যাংক হিসাব নম্বরসমূহ",
            subtitle = "স্লিপ, বিদ্যালয় ও প্রধান শিক্ষকের ব্যাংক হিসাব",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF4338CA)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "স্লিপ হিসাব নম্বর",
                    value = m.slipAccountNo,
                    onValueChange = { v -> setMeta { it.copy(slipAccountNo = v) } },
                    scriptKey = "SCHOOL_PROFILE:slip_account",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:bank_box"),
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "বিদ্যালয়ের হিসাব নম্বর",
                    value = m.schoolAccountNo,
                    onValueChange = { v -> setMeta { it.copy(schoolAccountNo = v) } },
                    scriptKey = "SCHOOL_PROFILE:school_account",
                    parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:bank_box"),
                    modifier = Modifier.weight(1f)
                )
            }
            ReturnTextField(
                label = "প্রধান শিক্ষকের হিসাব নম্বর",
                value = m.headTeacherAccountNo,
                onValueChange = { v -> setMeta { it.copy(headTeacherAccountNo = v) } },
                scriptKey = "SCHOOL_PROFILE:head_account",
                parentScriptKeys = listOf("SCHOOL_PROFILE", "SCHOOL_PROFILE:bank_box")
            )
        }
    }
}

// 7. কর্তা/পরিদর্শক, সভা ও বৃত্তি
@Composable
fun OfficersInspectionGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val m = r.meta
    val sc = m.scholarship
    fun setMeta(update: (com.kgps.result.MonthlyReturnSchoolMeta) -> com.kgps.result.MonthlyReturnSchoolMeta) {
        onUpdateReport(r.copy(meta = update(m)))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnSectionCard(
            title = "ক্লাস্টার ও কর্মকর্তা",
            subtitle = m.uapeoName.ifBlank { "ক্লাস্টার ও UAPEO তথ্য" },
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF0F766E)
        ) {
            ReturnTextField(
                label = "ক্লাস্টার",
                value = m.cluster,
                onValueChange = { v -> setMeta { it.copy(cluster = v) } },
                scriptKey = "OFFICERS_INSPECTION:cluster",
                parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:cluster_uapeo")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "UAPEO নাম",
                    value = m.uapeoName,
                    onValueChange = { v -> setMeta { it.copy(uapeoName = v) } },
                    scriptKey = "OFFICERS_INSPECTION:uapeo_name",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:cluster_uapeo"),
                    modifier = Modifier.weight(1.1f)
                )
                ReturnTextField(
                    label = "মোবাইল",
                    value = m.uapeoMobile,
                    onValueChange = { v -> setMeta { it.copy(uapeoMobile = v) } },
                    scriptKey = "OFFICERS_INSPECTION:uapeo_mobile",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:cluster_uapeo"),
                    modifier = Modifier.weight(0.9f)
                )
            }
        }

        ReturnSectionCard(
            title = "SMC, স্টাফ সভা ও পরিদর্শন",
            subtitle = "শেষ পরিদর্শন: ${m.lastInspectionDate.ifBlank { "—" }}",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF0F766E)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "SMC অনুমোদন",
                    value = m.smcApprovalDate,
                    onValueChange = { v -> setMeta { it.copy(smcApprovalDate = v) } },
                    scriptKey = "OFFICERS_INSPECTION:smc_approval",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:meetings"),
                    placeholder = "২৪/০৯/২০২৪ খ্রি.",
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "SMC শেষ সভা",
                    value = m.smcLastMeetingDate,
                    onValueChange = { v -> setMeta { it.copy(smcLastMeetingDate = v) } },
                    scriptKey = "OFFICERS_INSPECTION:smc_meeting",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:meetings"),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "স্টাফ শেষ সভা",
                    value = m.staffLastMeetingDate,
                    onValueChange = { v -> setMeta { it.copy(staffLastMeetingDate = v) } },
                    scriptKey = "OFFICERS_INSPECTION:staff_meeting",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:meetings"),
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "শেষ পরিদর্শন",
                    value = m.lastInspectionDate,
                    onValueChange = { v -> setMeta { it.copy(lastInspectionDate = v) } },
                    scriptKey = "OFFICERS_INSPECTION:last_inspection",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:inspection"),
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "পরিদর্শকের নাম",
                    value = m.inspectorName,
                    onValueChange = { v -> setMeta { it.copy(inspectorName = v) } },
                    scriptKey = "OFFICERS_INSPECTION:inspector_name",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:inspection"),
                    modifier = Modifier.weight(1.1f)
                )
                ReturnTextField(
                    label = "পদবী",
                    value = m.inspectorDesignation,
                    onValueChange = { v -> setMeta { it.copy(inspectorDesignation = v) } },
                    scriptKey = "OFFICERS_INSPECTION:inspector_desig",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:inspection"),
                    modifier = Modifier.weight(0.9f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.inspectorDesignation),
                        listOf("UAPEO", "UEO", "AUEO", "DPEO", "PTI ইন্সট্রাক্টর")
                    )
                )
            }
        }

        ReturnSectionCard(
            title = "বৃত্তি পরীক্ষা ও ফলাফল",
            subtitle = "অংশগ্রহণ ${sc.appearedCount.ifBlank { "—" }} · পাশ ${sc.passedCount.ifBlank { "—" }}",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF0F766E)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    "ডি আর ভুক্ত", sc.drCount, { v -> setMeta { it.copy(scholarship = sc.copy(drCount = v)) } },
                    Modifier.weight(1f),
                    scriptKey = "OFFICERS_INSPECTION:sc_dr",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship")
                )
                ReturnTextField(
                    "অংশগ্রহণ", sc.appearedCount, { v -> setMeta { it.copy(scholarship = sc.copy(appearedCount = v)) } },
                    Modifier.weight(1f),
                    scriptKey = "OFFICERS_INSPECTION:sc_appeared",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    "পাশ", sc.passedCount, { v -> setMeta { it.copy(scholarship = sc.copy(passedCount = v)) } },
                    Modifier.weight(1f),
                    scriptKey = "OFFICERS_INSPECTION:sc_passed",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship")
                )
                ReturnTextField(
                    "ট্যালেন্ট", sc.talentCount, { v -> setMeta { it.copy(scholarship = sc.copy(talentCount = v)) } },
                    Modifier.weight(1f),
                    scriptKey = "OFFICERS_INSPECTION:sc_talent",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    "সাধারণ", sc.generalCount, { v -> setMeta { it.copy(scholarship = sc.copy(generalCount = v)) } },
                    Modifier.weight(1f),
                    scriptKey = "OFFICERS_INSPECTION:sc_general",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship")
                )
                ReturnTextField(
                    "সম্পূরক", sc.supplementaryCount, { v -> setMeta { it.copy(scholarship = sc.copy(supplementaryCount = v)) } },
                    Modifier.weight(1f),
                    scriptKey = "OFFICERS_INSPECTION:sc_supp",
                    parentScriptKeys = listOf("OFFICERS_INSPECTION", "OFFICERS_INSPECTION:scholarship")
                )
            }
        }
    }
}

// 8. বিদ্যালয়ের তথ্যাবলী (৩৯টি বিবরণ)
@Composable
fun SchoolFacilitiesGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val m = r.meta
    var query by remember { mutableStateOf("") }
    val filtered = remember(m.schoolInfoItems, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) m.schoolInfoItems
        else m.schoolInfoItems.filter { it.label.lowercase().contains(q) || it.value.lowercase().contains(q) }
    }

    val binaryKeys = remember {
        setOf(
            "monitoring_board_updated", "shaheed_minar", "boundary_wall",
            "little_doctor_team", "teacher_work_distribution", "freedom_corner",
            "general_book_corner", "satata_store", "cub_scouts_team",
            "holde_pakhi_team", "sound_system_speaker", "srm_usage"
        )
    }

    val filledCount = remember(m.schoolInfoItems) { m.schoolInfoItems.count { it.value.isNotBlank() } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Search field always stays enabled even when Edit Mode is OFF
        ReturnTextField(
            label = "তালিকায় খুঁজুন",
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = "৩৯টি আইটেমের মধ্যে খুঁজুন...",
            enabled = true
        )

        val compactItems = remember(filtered) { filtered.filter { it.key != "cub_scouts_leaders" } }
        val leaderItem = remember(filtered) { filtered.firstOrNull { it.key == "cub_scouts_leaders" } }

        ReturnSectionCard(
            title = "বিদ্যালয়ের তথ্যাবলী (${bn(filtered.size.toString())} টি)",
            subtitle = "পূরণকৃত ${bn(filledCount.toString())}/${bn(m.schoolInfoItems.size.toString())} টি · ২-কলাম তালিকা",
            collapsible = true,
            defaultExpanded = false,
            forceExpanded = query.isNotBlank(),
            accentTint = Color(0xFF0E7490)
        ) {
            compactItems.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { item ->
                        val isBinary = item.key in binaryKeys
                        ReturnTextField(
                            label = item.label,
                            value = item.value,
                            onValueChange = { newVal ->
                                val nextItems = m.schoolInfoItems.map { cur ->
                                    if (cur.key == item.key) cur.copy(value = newVal) else cur
                                }
                                onUpdateReport(r.copy(meta = m.copy(schoolInfoItems = nextItems)))
                            },
                            singleLine = false,
                            scriptKey = "SCHOOL_FACILITIES:item_${item.key}",
                            parentScriptKeys = listOf("SCHOOL_FACILITIES"),
                            suggestions = if (isBinary) listOf("আছে", "নাই", "হ্যাঁ", "না") else emptyList(),
                            appendCommaOnSuggestion = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (leaderItem != null) {
                ReturnTextField(
                    label = leaderItem.label,
                    value = leaderItem.value,
                    onValueChange = { newVal ->
                        val nextItems = m.schoolInfoItems.map { cur ->
                            if (cur.key == leaderItem.key) cur.copy(value = newVal) else cur
                        }
                        onUpdateReport(r.copy(meta = m.copy(schoolInfoItems = nextItems)))
                    },
                    singleLine = false,
                    scriptKey = "SCHOOL_FACILITIES:item_${leaderItem.key}",
                    parentScriptKeys = listOf("SCHOOL_FACILITIES")
                )
            }
        }
    }
}

// 9. জমি, বৃক্ষ ও নলকূপ
@Composable
fun LandTreeTubewellGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val isEditMode = LocalReturnEditMode.current
    val r = resolved.report
    val m = r.meta
    fun setMeta(update: (com.kgps.result.MonthlyReturnSchoolMeta) -> com.kgps.result.MonthlyReturnSchoolMeta) {
        onUpdateReport(r.copy(meta = update(m)))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReturnSectionCard(
            title = "জমি সংক্রান্ত তথ্য",
            subtitle = "পরিমাণ ${m.landAmount.ifBlank { "—" }} · নামজারী: ${m.mutationDone.ifBlank { "—" }}",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF15803D)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "জমির পরিমাণ",
                    value = m.landAmount,
                    onValueChange = { v -> setMeta { it.copy(landAmount = v) } },
                    scriptKey = "LAND_TREE_TUBEWELL:land_amount",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land"),
                    placeholder = "৩৩ শতক",
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "দাগ নং",
                    value = m.dagNo,
                    onValueChange = { v -> setMeta { it.copy(dagNo = v) } },
                    scriptKey = "LAND_TREE_TUBEWELL:dag_no",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land"),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "দলিল নং",
                    value = m.deedNo,
                    onValueChange = { v -> setMeta { it.copy(deedNo = v) } },
                    scriptKey = "LAND_TREE_TUBEWELL:deed_no",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land"),
                    modifier = Modifier.weight(1f)
                )
                ReturnTextField(
                    label = "খতিয়ান নং",
                    value = m.khatianNo,
                    onValueChange = { v -> setMeta { it.copy(khatianNo = v) } },
                    scriptKey = "LAND_TREE_TUBEWELL:khatian_no",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_land"),
                    modifier = Modifier.weight(1f)
                )
            }
            CompactOptionDropdown(
                label = "নামজারী হয়েছে কিনা",
                valueText = m.mutationDone.ifBlank { "নির্বাচন করুন" },
                options = listOf("হ্যাঁ", "না", "প্রক্রিয়াধীন"),
                isSelected = { m.mutationDone.trim() == it },
                optionLabel = { it },
                onSelect = { v -> setMeta { it.copy(mutationDone = v) } },
                enabled = isEditMode,
                testTag = "return_mutation_done_dropdown"
            )
        }

        val totalTrees = m.treesFruit + m.treesTimber + m.treesMedicinal + m.treesOrnamental
        ReturnSectionCard(
            title = "বৃক্ষ সংক্রান্ত তথ্য",
            subtitle = "মোট বৃক্ষ ${bn(totalTrees.toString())} টি",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF15803D)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField(
                    "ফলজ", m.treesFruit, { v -> setMeta { it.copy(treesFruit = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:trees_fruit",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree")
                )
                ReturnIntField(
                    "বনজ", m.treesTimber, { v -> setMeta { it.copy(treesTimber = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:trees_timber",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField(
                    "ঔষধি", m.treesMedicinal, { v -> setMeta { it.copy(treesMedicinal = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:trees_medicinal",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree")
                )
                ReturnIntField(
                    "সৌন্দর্য বর্ধক", m.treesOrnamental, { v -> setMeta { it.copy(treesOrnamental = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:trees_ornamental",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tree")
                )
            }
        }

        val totalWells = m.tubewellWorking + m.tubewellBroken + m.tubewellDeepSafe + m.tubewellSubmersible
        ReturnSectionCard(
            title = "নলকূপ সংক্রান্ত তথ্য",
            subtitle = "মোট ${bn(totalWells.toString())} টি (সচল ${bn(m.tubewellWorking.toString())}, সাবমার্সিবল ${bn(m.tubewellSubmersible.toString())})",
            collapsible = true,
            defaultExpanded = false,
            accentTint = Color(0xFF15803D)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField(
                    "সচল", m.tubewellWorking, { v -> setMeta { it.copy(tubewellWorking = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:well_working",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell")
                )
                ReturnIntField(
                    "অচল", m.tubewellBroken, { v -> setMeta { it.copy(tubewellBroken = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:well_broken",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField(
                    "নিরাপদ (গভীর)", m.tubewellDeepSafe, { v -> setMeta { it.copy(tubewellDeepSafe = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:well_deep",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell")
                )
                ReturnIntField(
                    "সাবমার্সিবল", m.tubewellSubmersible, { v -> setMeta { it.copy(tubewellSubmersible = v) } }, Modifier.weight(1f),
                    scriptKey = "LAND_TREE_TUBEWELL:well_sub",
                    parentScriptKeys = listOf("LAND_TREE_TUBEWELL", "LAND_TREE_TUBEWELL:table_tubewell")
                )
            }
        }
    }
}

// 10. জরিপ তথ্য
@Composable
fun SurveyInfoGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val totalSurveyed = r.surveyRows.sumOf { it.surveyedBoys + it.surveyedGirls }
    val totalAdmittedOwn = r.surveyRows.sumOf { it.admittedOwnBoys + it.admittedOwnGirls }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnSummaryStatPill(
                label = "মোট জরিপকৃত শিশু",
                value = "${bn(totalSurveyed.toString())} জন",
                tint = Color(0xFF7C3AED),
                modifier = Modifier.weight(1f)
            )
            ReturnSummaryStatPill(
                label = "নিজ বিদ্যালয়ে ভর্তি",
                value = "${bn(totalAdmittedOwn.toString())} জন",
                tint = TealPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        r.surveyRows.forEachIndexed { idx, sv ->
            fun updateSv(fn: (com.kgps.result.MonthlyReturnSurveyRow) -> com.kgps.result.MonthlyReturnSurveyRow) {
                val next = r.surveyRows.mapIndexed { i, cur -> if (i == idx) fn(cur) else cur }
                onUpdateReport(r.copy(surveyRows = next))
            }
            val surveyRowKey = "SURVEY_INFO:row_${4 + idx}"
            ReturnSectionCard(
                title = "বয়স ${sv.ageLabel}",
                subtitle = "জরিপকৃত: ${bn((sv.surveyedBoys + sv.surveyedGirls).toString())} · নিজ বিঃ ভর্তি: ${bn((sv.admittedOwnBoys + sv.admittedOwnGirls).toString())}",
                collapsible = true,
                defaultExpanded = false,
                accentTint = Color(0xFF7C3AED)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("জরিপকৃত বালক", sv.surveyedBoys, { v -> updateSv { it.copy(surveyedBoys = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_surveyed", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                    ReturnIntField("জরিপকৃত বালিকা", sv.surveyedGirls, { v -> updateSv { it.copy(surveyedGirls = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_surveyed", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("নিজ বিঃ ছাত্র", sv.admittedOwnBoys, { v -> updateSv { it.copy(admittedOwnBoys = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_own", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                    ReturnIntField("নিজ বিঃ ছাত্রী", sv.admittedOwnGirls, { v -> updateSv { it.copy(admittedOwnGirls = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_own", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অন্য বিঃ ছাত্র", sv.admittedOtherBoys, { v -> updateSv { it.copy(admittedOtherBoys = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_other", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                    ReturnIntField("অন্য বিঃ ছাত্রী", sv.admittedOtherGirls, { v -> updateSv { it.copy(admittedOtherGirls = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_other", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অভর্তি বালক", sv.unadmittedBoys, { v -> updateSv { it.copy(unadmittedBoys = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_unadmitted", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                    ReturnIntField("অভর্তি বালিকা", sv.unadmittedGirls, { v -> updateSv { it.copy(unadmittedGirls = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_unadmitted", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("ঝরে পড়া ছাত্র", sv.dropoutBoys, { v -> updateSv { it.copy(dropoutBoys = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_dropout", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                    ReturnIntField("ঝরে পড়া ছাত্রী", sv.dropoutGirls, { v -> updateSv { it.copy(dropoutGirls = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_dropout", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("বাহির হতে আগত ছাত্র", sv.outsideIncomingBoys, { v -> updateSv { it.copy(outsideIncomingBoys = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_outside", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                    ReturnIntField("বাহির হতে আগত ছাত্রী", sv.outsideIncomingGirls, { v -> updateSv { it.copy(outsideIncomingGirls = v) } }, Modifier.weight(1f), scriptKey = "SURVEY_INFO:col_outside", parentScriptKeys = listOf("SURVEY_INFO", surveyRowKey))
                }
            }
        }
    }
}

// 11. ঝরে পড়ার তথ্য
@Composable
fun DropoutInfoGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val d = r.dropoutSummary
    fun setD(fn: (com.kgps.result.MonthlyReturnDropoutSummary) -> com.kgps.result.MonthlyReturnDropoutSummary) {
        onUpdateReport(r.copy(dropoutSummary = fn(d)))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnSummaryStatPill(
                label = "৫ বছর আগে ১ম শ্রেণিতে",
                value = "${bn((d.enrolled5YearsAgoBoys + d.enrolled5YearsAgoGirls).toString())} জন",
                tint = SlateText,
                modifier = Modifier.weight(1f)
            )
            ReturnSummaryStatPill(
                label = "ঝরে পড়া ও হার",
                value = "${bn((d.dropoutCountBoys + d.dropoutCountGirls).toString())} জন · ${d.dropoutRateTotal.ifBlank { "—" }}",
                tint = RoseDanger,
                modifier = Modifier.weight(1f)
            )
        }

        ReturnSectionCard(
            title = "ঝরে পড়ার বিস্তারিত তথ্য",
            subtitle = "মোট অটো যোগ হবে · ২-কলাম এন্ট্রি",
            collapsible = true,
            defaultExpanded = false,
            accentTint = RoseDanger
        ) {
            Text("৫ বছর আগে ১ম শ্রেণিতে ভর্তিকৃত শিশু", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("ছাত্র", d.enrolled5YearsAgoBoys, { v -> setD { it.copy(enrolled5YearsAgoBoys = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_enrolled_5y", parentScriptKeys = listOf("DROPOUT_INFO"))
                ReturnIntField("ছাত্রী", d.enrolled5YearsAgoGirls, { v -> setD { it.copy(enrolled5YearsAgoGirls = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_enrolled_5y", parentScriptKeys = listOf("DROPOUT_INFO"))
            }

            Text("গত বছর চূড়ান্ত মূল্যায়নে অংশগ্রহণকারী", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("ছাত্র", d.lastYearFinalExamBoys, { v -> setD { it.copy(lastYearFinalExamBoys = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_last_exam", parentScriptKeys = listOf("DROPOUT_INFO"))
                ReturnIntField("ছাত্রী", d.lastYearFinalExamGirls, { v -> setD { it.copy(lastYearFinalExamGirls = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_last_exam", parentScriptKeys = listOf("DROPOUT_INFO"))
            }

            Text("পুনরাবৃত্তি শিশুর সংখ্যা", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("ছাত্র", d.repeaterBoys, { v -> setD { it.copy(repeaterBoys = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_repeater", parentScriptKeys = listOf("DROPOUT_INFO"))
                ReturnIntField("ছাত্রী", d.repeaterGirls, { v -> setD { it.copy(repeaterGirls = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_repeater", parentScriptKeys = listOf("DROPOUT_INFO"))
            }

            Text("গত ৫ বছরে অন্য বিদ্যালয়ে গমনকৃত শিশু", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("ছাত্র", d.transferredOut5YearsBoys, { v -> setD { it.copy(transferredOut5YearsBoys = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_transferred", parentScriptKeys = listOf("DROPOUT_INFO"))
                ReturnIntField("ছাত্রী", d.transferredOut5YearsGirls, { v -> setD { it.copy(transferredOut5YearsGirls = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_transferred", parentScriptKeys = listOf("DROPOUT_INFO"))
            }

            Text("ঝরে পড়া শিশুর সংখ্যা", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("ছাত্র", d.dropoutCountBoys, { v -> setD { it.copy(dropoutCountBoys = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_dropout_count", parentScriptKeys = listOf("DROPOUT_INFO"))
                ReturnIntField("ছাত্রী", d.dropoutCountGirls, { v -> setD { it.copy(dropoutCountGirls = v) } }, Modifier.weight(1f), scriptKey = "DROPOUT_INFO:col_dropout_count", parentScriptKeys = listOf("DROPOUT_INFO"))
            }

            Text("ঝরে পড়ার হার", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("ছাত্র হার", d.dropoutRateBoys, { v -> setD { it.copy(dropoutRateBoys = v) } }, Modifier.weight(1f), placeholder = "-", scriptKey = "DROPOUT_INFO:rate_boys", parentScriptKeys = listOf("DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate"))
                ReturnTextField("ছাত্রী হার", d.dropoutRateGirls, { v -> setD { it.copy(dropoutRateGirls = v) } }, Modifier.weight(1f), placeholder = "-", scriptKey = "DROPOUT_INFO:rate_girls", parentScriptKeys = listOf("DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate"))
            }
            ReturnTextField("মোট হার", d.dropoutRateTotal, { v -> setD { it.copy(dropoutRateTotal = v) } }, placeholder = "-", scriptKey = "DROPOUT_INFO:rate_total", parentScriptKeys = listOf("DROPOUT_INFO", "DROPOUT_INFO:col_dropout_rate"))
        }
    }
}

// 12. পঠন দক্ষতা সংক্রান্ত তথ্য
@Composable
fun ReadingFluencyGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val totalRead = r.readingRows.sumOf { it.studentCount }
    val totalFluentBn = r.readingRows.sumOf { it.fluentBn }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnSummaryStatPill(
                label = "মোট মূল্যায়িত",
                value = "${bn(totalRead.toString())} জন",
                tint = Color(0xFFB45309),
                modifier = Modifier.weight(1f)
            )
            ReturnSummaryStatPill(
                label = "সাবলীল (বাংলা)",
                value = "${bn(totalFluentBn.toString())} জন",
                tint = TealPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        r.readingRows.forEachIndexed { idx, rr ->
            fun updateR(fn: (com.kgps.result.MonthlyReturnReadingRow) -> com.kgps.result.MonthlyReturnReadingRow) {
                val next = r.readingRows.mapIndexed { i, cur -> if (i == idx) fn(cur) else cur }
                onUpdateReport(r.copy(readingRows = next))
            }
            val readRowKey = "READING_FLUENCY:row_${idx + 1}"
            ReturnSectionCard(
                title = "${rr.classLabel} শ্রেণি — পঠন দক্ষতা",
                subtitle = "শিক্ষার্থী ${bn(rr.studentCount.toString())} · সাবলীল (বাং ${bn(rr.fluentBn.toString())}, ইং ${bn(rr.fluentEn.toString())})",
                collapsible = true,
                defaultExpanded = false,
                accentTint = Color(0xFFB45309)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("শিক্ষার্থী সংখ্যা", rr.studentCount, { v -> updateR { it.copy(studentCount = v) } }, Modifier.weight(1f), scriptKey = "READING_FLUENCY:col_count", parentScriptKeys = listOf("READING_FLUENCY", readRowKey))
                    ReturnSummaryStatPill(
                        label = "সাবলীল (বাং+ইং)",
                        value = "${bn(rr.fluentBn.toString())} / ${bn(rr.fluentEn.toString())}",
                        tint = Color(0xFFB45309),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("সাবলীল (বাংলা)", rr.fluentBn, { v -> updateR { it.copy(fluentBn = v) } }, Modifier.weight(1f), scriptKey = "READING_FLUENCY:col_fluent", parentScriptKeys = listOf("READING_FLUENCY", readRowKey))
                    ReturnIntField("সাবলীল (ইংরেজি)", rr.fluentEn, { v -> updateR { it.copy(fluentEn = v) } }, Modifier.weight(1f), scriptKey = "READING_FLUENCY:col_fluent", parentScriptKeys = listOf("READING_FLUENCY", readRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("সহায়তায় (বাংলা)", rr.assistedBn, { v -> updateR { it.copy(assistedBn = v) } }, Modifier.weight(1f), scriptKey = "READING_FLUENCY:col_assisted", parentScriptKeys = listOf("READING_FLUENCY", readRowKey))
                    ReturnIntField("সহায়তায় (ইংরেজি)", rr.assistedEn, { v -> updateR { it.copy(assistedEn = v) } }, Modifier.weight(1f), scriptKey = "READING_FLUENCY:col_assisted", parentScriptKeys = listOf("READING_FLUENCY", readRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("পারে না (বাংলা)", rr.unableBn, { v -> updateR { it.copy(unableBn = v) } }, Modifier.weight(1f), scriptKey = "READING_FLUENCY:col_unable", parentScriptKeys = listOf("READING_FLUENCY", readRowKey))
                    ReturnIntField("পারে না (ইংরেজি)", rr.unableEn, { v -> updateR { it.copy(unableEn = v) } }, Modifier.weight(1f), scriptKey = "READING_FLUENCY:col_unable", parentScriptKeys = listOf("READING_FLUENCY", readRowKey))
                }
            }
        }
    }
}

// 13. গত চূড়ান্ত মূল্যায়নের ফলাফল
@Composable
fun LastFinalExamGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnSummaryStatPill(
                label = "ভর্তি ও অংশগ্রহণ",
                value = "${bn(r.lastExamRows.sumOf { it.admittedTotal }.toString())} / ${bn(r.lastExamRows.sumOf { it.appearedTotal }.toString())}",
                tint = Color(0xFF047857),
                modifier = Modifier.weight(1f)
            )
            ReturnSummaryStatPill(
                label = "উত্তীর্ণ / অনুত্তীর্ণ",
                value = "${bn(r.lastExamRows.sumOf { it.passedTotal }.toString())} / ${bn(r.lastExamRows.sumOf { it.failedTotal }.toString())}",
                tint = TealPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        r.lastExamRows.forEachIndexed { idx, er ->
            fun updateE(fn: (com.kgps.result.MonthlyReturnLastExamRow) -> com.kgps.result.MonthlyReturnLastExamRow) {
                val next = r.lastExamRows.mapIndexed { i, cur -> if (i == idx) fn(cur) else cur }
                onUpdateReport(r.copy(lastExamRows = next))
            }
            val examRowKey = "LAST_FINAL_EXAM:row_${er.classId}"
            ReturnSectionCard(
                title = "${er.classLabel} শ্রেণি",
                subtitle = "অংশগ্রহণ ${bn(er.appearedTotal.toString())} · উত্তীর্ণ ${bn(er.passedTotal.toString())} · অনুত্তীর্ণ ${bn(er.failedTotal.toString())}",
                collapsible = true,
                defaultExpanded = false,
                accentTint = Color(0xFF047857)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("মোট ভর্তিকৃত", er.admittedTotal, { v -> updateE { it.copy(admittedTotal = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_admitted", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                    ReturnIntField("ভর্তিকৃত ছাত্রী", er.admittedGirls, { v -> updateE { it.copy(admittedGirls = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_admitted", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অংশগ্রহণ (মোট)", er.appearedTotal, { v -> updateE { it.copy(appearedTotal = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_appeared", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                    ReturnIntField("অংশগ্রহণ (ছাত্রী)", er.appearedGirls, { v -> updateE { it.copy(appearedGirls = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_appeared", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("উত্তীর্ণ (মোট)", er.passedTotal, { v -> updateE { it.copy(passedTotal = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_passed", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                    ReturnIntField("উত্তীর্ণ (ছাত্রী)", er.passedGirls, { v -> updateE { it.copy(passedGirls = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_passed", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অনুত্তীর্ণ (মোট)", er.failedTotal, { v -> updateE { it.copy(failedTotal = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_failed", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                    ReturnIntField("অনুত্তীর্ণ (ছাত্রী)", er.failedGirls, { v -> updateE { it.copy(failedGirls = v) } }, Modifier.weight(1f), scriptKey = "LAST_FINAL_EXAM:col_failed", parentScriptKeys = listOf("LAST_FINAL_EXAM", examRowKey))
                }
            }
        }
    }
}

// 14. বেস লাইন সার্ভে বিবরণী
@Composable
fun BaselineSurveyGroupEditor(
    resolved: ResolvedMonthlyReturn,
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        r.baselineRows.forEachIndexed { clsIdx, br ->
            val clsRowKey = "BASELINE_SURVEY:row_class_${clsIdx + 3}"
            ReturnSectionCard(
                title = "${br.classLabel} শ্রেণি — বেস লাইন সার্ভে",
                subtitle = "ভর্তিকৃত শিক্ষার্থী ${bn(br.admittedCount.toString())} জন · ${bn(br.subjects.size.toString())} টি বিষয়",
                collapsible = true,
                defaultExpanded = false,
                accentTint = Color(0xFF1D4ED8)
            ) {
                ReturnIntField(
                    label = "ভর্তিকৃত শিক্ষার্থী",
                    value = br.admittedCount,
                    onValueChange = { v ->
                        val next = r.baselineRows.mapIndexed { i, cur -> if (i == clsIdx) cur.copy(admittedCount = v) else cur }
                        onUpdateReport(r.copy(baselineRows = next))
                    },
                    scriptKey = "BASELINE_SURVEY:col_admitted",
                    parentScriptKeys = listOf("BASELINE_SURVEY", clsRowKey)
                )
                br.subjects.forEachIndexed { subIdx, sub ->
                    val subKey = when (subIdx) {
                        0 -> "BASELINE_SURVEY:sub_bn"
                        1 -> "BASELINE_SURVEY:sub_math"
                        else -> "BASELINE_SURVEY:sub_en"
                    }
                    fun updateSub(fn: (com.kgps.result.MonthlyReturnBaselineSubjectRow) -> com.kgps.result.MonthlyReturnBaselineSubjectRow) {
                        val nextSubs = br.subjects.mapIndexed { j, curS -> if (j == subIdx) fn(curS) else curS }
                        val nextRows = r.baselineRows.mapIndexed { i, curC -> if (i == clsIdx) curC.copy(subjects = nextSubs) else curC }
                        onUpdateReport(r.copy(baselineRows = nextRows))
                    }
                    Surface(
                        color = SlateBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("বিষয়: ${sub.subjectLabel}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TealDark)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField("সম্পূর্ণকারী", sub.completed, { v -> updateSub { it.copy(completed = v) } }, Modifier.weight(1f), scriptKey = "BASELINE_SURVEY:col_completed", parentScriptKeys = listOf("BASELINE_SURVEY", clsRowKey, subKey))
                                ReturnTextField("উত্তম", sub.good, { v -> updateSub { it.copy(good = v) } }, Modifier.weight(1f), scriptKey = "BASELINE_SURVEY:col_good", parentScriptKeys = listOf("BASELINE_SURVEY", clsRowKey, subKey))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField("চলতিমান", sub.average, { v -> updateSub { it.copy(average = v) } }, Modifier.weight(1f), scriptKey = "BASELINE_SURVEY:col_average", parentScriptKeys = listOf("BASELINE_SURVEY", clsRowKey, subKey))
                                ReturnTextField("চলতিমানের নিচে", sub.belowAverage, { v -> updateSub { it.copy(belowAverage = v) } }, Modifier.weight(1f), scriptKey = "BASELINE_SURVEY:col_below", parentScriptKeys = listOf("BASELINE_SURVEY", clsRowKey, subKey))
                            }
                            ReturnTextField("বহির্ভূত", sub.excluded, { v -> updateSub { it.copy(excluded = v) } }, scriptKey = "BASELINE_SURVEY:col_excluded", parentScriptKeys = listOf("BASELINE_SURVEY", clsRowKey, subKey))
                        }
                    }
                }
            }
        }
    }
}

// 15. বিবিধ, প্রত্যয়ন ও PDF সেটিংস
@Composable
fun MiscAndPdfSettingsGroupEditor(
    resolved: ResolvedMonthlyReturn,
    fiscalStartMonth: Int = com.kgps.result.DEFAULT_FISCAL_YEAR_START_MONTH,
    onUpdateFiscalStartMonth: (Int) -> Unit = {},
    onUpdateReport: (MonthlyReturnReport) -> Unit,
    onOpenVisibilitySettings: (MonthlyReturnGroupId) -> Unit = {},
    onRequestFullReset: () -> Unit = {}
) {
    val isEditMode = LocalReturnEditMode.current
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    val ctx = LocalContext.current
    val r = resolved.report
    val m = r.meta
    val fs = m.fontSizes
    var showConfirmResetFontSizes by remember { mutableStateOf(false) }
    var showConfirmShowAllHidden by remember { mutableStateOf(false) }

    fun updateFs(transform: (MonthlyReturnFontSizeSettings) -> MonthlyReturnFontSizeSettings) {
        onUpdateReport(r.copy(meta = m.copy(fontSizes = transform(fs))))
    }

    val activeBnName = remember(m.bnFontId) {
        BENGALI_PDF_FONT_LIST.find { it.id == m.bnFontId }?.labelBn?.substringBefore(" (") ?: m.bnFontId
    }
    val activeEnName = remember(m.enFontId) {
        ENGLISH_PDF_FONT_LIST.find { it.id == m.enFontId }?.labelBn?.substringBefore(" (") ?: m.enFontId
    }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        // 0. বাৎসরিক/সরকারি অর্থবছর (ডিফল্ট ক্লোজড)
        ReturnSectionCard(
            title = "বাৎসরিক রিটার্ন বছর (অর্থবছর)",
            subtitle = "সক্রিয় বছর: ${com.kgps.result.fiscalYearLabelBn(r.year, r.month, fiscalStartMonth)} (${com.kgps.result.fiscalYearRangeLabelBn(fiscalStartMonth)})",
            collapsible = true,
            defaultExpanded = false,
            accentTint = TealPrimary
        ) {
            CompactOptionDropdown(
                label = "অর্থবছরের শুরু–শেষ মাস",
                valueText = com.kgps.result.fiscalYearRangeLabelBn(fiscalStartMonth),
                options = (1..12).toList(),
                isSelected = { fiscalStartMonth == it },
                optionLabel = { monthNum ->
                    "${com.kgps.result.returnMonthNameBn(monthNum)}–${com.kgps.result.returnMonthNameBn(com.kgps.result.fiscalYearEndMonth(monthNum))}"
                },
                onSelect = onUpdateFiscalStartMonth,
                enabled = isEditMode,
                testTag = "return_fiscal_year_dropdown",
                optionTestTag = { monthNum -> "return_fiscal_start_month_$monthNum" }
            )
            Text(
                text = "নৈমিত্তিক ছুটি ও বার্ষিক ব্যাকআপ এই অর্থবছর হিসেবে গণনা হয়",
                fontSize = 12.sp,
                color = SlateMuted
            )
        }

        // 1. Font Family & Teacher Column Card (ডিফল্ট ক্লোজড)
        ReturnSectionCard(
            title = "ফন্ট ও শিক্ষক কলাম",
            subtitle = "$activeBnName · $activeEnName · ${if (m.trimEmptyTeacherSlots) "ফাঁকা কলাম বাদ" else "${bn(m.minTeacherSlots.toString())} স্লট"}",
            collapsible = true,
            defaultExpanded = false,
            accentTint = TealPrimary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnCompactFontDropdown(
                    label = "বাংলা PDF ফন্ট",
                    valueText = activeBnName,
                    options = BENGALI_PDF_FONT_LIST.map { it.id to it.labelBn.substringBefore(" (") },
                    selectedId = m.bnFontId,
                    onSelect = { onUpdateReport(r.copy(meta = m.copy(bnFontId = it))) },
                    resolveFamily = { id ->
                        FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, id, false)))
                    },
                    enabled = isEditMode,
                    onLockedAttempt = onLockedAttempt,
                    modifier = Modifier.weight(1f)
                )
                ReturnCompactFontDropdown(
                    label = "ইংরেজি PDF ফন্ট",
                    valueText = activeEnName,
                    options = ENGLISH_PDF_FONT_LIST.map { it.id to it.labelBn.substringBefore(" (") },
                    selectedId = m.enFontId,
                    onSelect = { onUpdateReport(r.copy(meta = m.copy(enFontId = it))) },
                    resolveFamily = { id ->
                        FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, id, false)))
                    },
                    enabled = isEditMode,
                    onLockedAttempt = onLockedAttempt,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = SlateBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ফাঁকা শিক্ষক কলাম/সারি বাদ দিন", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = SlateText)
                        Text(
                            if (m.trimEmptyTeacherSlots) "শুধু কর্মরত শিক্ষক দেখাবে" else "ন্যূনতম ${bn(m.minTeacherSlots.toString())}টি স্লট দেখাবে",
                            fontSize = 11.5.sp,
                            color = SlateMuted
                        )
                    }
                    Switch(
                        checked = m.trimEmptyTeacherSlots,
                        onCheckedChange = { checked ->
                            if (isEditMode) {
                                onUpdateReport(r.copy(meta = m.copy(trimEmptyTeacherSlots = checked)))
                            } else {
                                onLockedAttempt?.invoke()
                            }
                        }
                    )
                }
            }

            if (!m.trimEmptyTeacherSlots) {
                SingleIntStepperRow(
                    label = "ন্যূনতম শিক্ষক স্লট (ডিফল্ট ৭)",
                    value = m.minTeacherSlots,
                    minVal = 1,
                    maxVal = 20,
                    enabled = isEditMode,
                    onLockedAttempt = onLockedAttempt,
                    onChange = { onUpdateReport(r.copy(meta = m.copy(minTeacherSlots = it))) }
                )
            }
        }

        // 2. Collapsible Per-Table Header & Body Font Sizes (ডিফল্ট ক্লোজড!)
        ReturnSectionCard(
            title = "টেবিল ভেদে ফন্ট সাইজ (pt)",
            subtitle = "(.০, .২, .৫, .৭, +১.০ ধাপ) · লাইভ প্রিভিউ পরিবর্তন",
            collapsible = true,
            defaultExpanded = false,
            accentTint = TealPrimary,
            trailing = {
                TextButton(
                    onClick = {
                        if (isEditMode) {
                            showConfirmResetFontSizes = true
                        } else {
                            onLockedAttempt?.invoke()
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp).testTag("reset_return_font_sizes_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "ডিফল্ট ফন্ট সাইজ রিসেট", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("ডিফল্ট", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        ) {
            // 2-Column Grid for Single Header / Footer Font Sizes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleFontSizeGridTile(
                    label = "উপরের শিরোনাম",
                    value = fs.topHeaderTitlePt,
                    minPt = 7.0f,
                    maxPt = 18.0f,
                    enabled = isEditMode,
                    onLockedAttempt = onLockedAttempt,
                    onChange = { v -> updateFs { it.copy(topHeaderTitlePt = v) } },
                    modifier = Modifier.weight(1f)
                )
                SingleFontSizeGridTile(
                    label = "বিদ্যালয়ের নাম",
                    value = fs.topSchoolNamePt,
                    minPt = 9.0f,
                    maxPt = 22.0f,
                    enabled = isEditMode,
                    onLockedAttempt = onLockedAttempt,
                    onChange = { v -> updateFs { it.copy(topSchoolNamePt = v) } },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleFontSizeGridTile(
                    label = "ঠিকানা সারি",
                    value = fs.addressStripPt,
                    minPt = 5.0f,
                    maxPt = 14.0f,
                    enabled = isEditMode,
                    onLockedAttempt = onLockedAttempt,
                    onChange = { v -> updateFs { it.copy(addressStripPt = v) } },
                    modifier = Modifier.weight(1f)
                )
                SingleFontSizeGridTile(
                    label = "স্বাক্ষর ও প্রত্যয়ন",
                    value = fs.footerAndAttestationPt,
                    minPt = 5.0f,
                    maxPt = 14.0f,
                    enabled = isEditMode,
                    onLockedAttempt = onLockedAttempt,
                    onChange = { v -> updateFs { it.copy(footerAndAttestationPt = v) } },
                    modifier = Modifier.weight(1f)
                )
            }

            TableFontPairCard(
                title = "১. সাধারণ তথ্য বক্স (পৃষ্ঠা ১)",
                cfg = fs.upperMeta,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(upperMeta = c) } }
            )
            TableFontPairCard(
                title = "২. শিক্ষক তথ্য টেবিল",
                cfg = fs.teacherTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(teacherTable = c) } }
            )
            TableFontPairCard(
                title = "৩. বিদ্যালয়ের তথ্যাবলী (ডান)",
                cfg = fs.schoolInfoTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(schoolInfoTable = c) } }
            )
            TableFontPairCard(
                title = "৪. ছাত্র-ছাত্রীর তথ্য টেবিল",
                cfg = fs.studentTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(studentTable = c) } }
            )
            TableFontPairCard(
                title = "৫. জরিপ তথ্য টেবিল",
                cfg = fs.surveyTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(surveyTable = c) } }
            )
            TableFontPairCard(
                title = "৬. জমি, বৃক্ষ ও নলকূপ",
                cfg = fs.bottomSmallTables,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(bottomSmallTables = c) } }
            )
            TableFontPairCard(
                title = "৭. ঝরে পড়ার তথ্য টেবিল",
                cfg = fs.dropoutTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(dropoutTable = c) } }
            )
            TableFontPairCard(
                title = "৮. শিক্ষক উপস্থিতি তালিকা (পৃষ্ঠা ২)",
                cfg = fs.attendanceTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(attendanceTable = c) } }
            )
            TableFontPairCard(
                title = "৯. পঠন দক্ষতা সংক্রান্ত তথ্য",
                cfg = fs.readingTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(readingTable = c) } }
            )
            TableFontPairCard(
                title = "১০. গত চূড়ান্ত মূল্যায়নের ফলাফল",
                cfg = fs.lastExamTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(lastExamTable = c) } }
            )
            TableFontPairCard(
                title = "১১. বেস লাইন সার্ভে বিবরণী",
                cfg = fs.baselineTable,
                enabled = isEditMode,
                onLockedAttempt = onLockedAttempt,
                onChange = { c -> updateFs { it.copy(baselineTable = c) } }
            )
        }

        // 3. Collapsible Attestation Section (ডিফল্ট ক্লোজড)
        ReturnSectionCard(
            title = "প্রত্যয়ন বক্তব্য (২য় পাতার নিচে ডানে)",
            subtitle = r.attestationText.ifBlank { "প্রত্যয়ন বক্তব্য লিখতে ট্যাপ করুন" },
            collapsible = true,
            defaultExpanded = false,
            accentTint = SlateMuted
        ) {
            ReturnTextField(
                label = "প্রত্যয়ন অনুচ্ছেদ",
                value = r.attestationText,
                onValueChange = { onUpdateReport(r.copy(attestationText = it)) },
                singleLine = false,
                scriptKey = "MISC_SETTINGS:attestation_body",
                parentScriptKeys = listOf("MISC_SETTINGS"),
                suggestions = mergeMinSuggestions(
                    listOf(DEFAULT_MONTHLY_RETURN_ATTESTATION),
                    listOf(
                        "১ । এই মাসিক বিবরণী বিদ্যালয়ের মূল হাজিরা ও রেজিস্টার অনুযায়ী প্রস্তুত করা হয়েছে ।\n২ । যাবতীয় তথ্য সম্পূর্ণ সত্য ।",
                        "১ । বিবরণীর সকল তথ্য যাচাইপূর্বক দাখিল করা হলো ।"
                    )
                )
            )
        }

        // Hidden subtle footer trigger (long-press or 5 quick taps -> 3-step full reset)
        var versionTapCount by remember { mutableIntStateOf(0) }
        var lastVersionTapMs by remember { mutableLongStateOf(0L) }
        Text(
            text = "মাসিক রিটার্ন ফরম্যাট · সংস্করণ ৪.০",
            fontSize = 11.sp,
            color = SlateMuted.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        val now = System.currentTimeMillis()
                        versionTapCount = if (now - lastVersionTapMs <= 1600L) versionTapCount + 1 else 1
                        lastVersionTapMs = now
                        if (versionTapCount >= 5) {
                            versionTapCount = 0
                            onRequestFullReset()
                        }
                    },
                    onLongClick = {
                        versionTapCount = 0
                        onRequestFullReset()
                    }
                )
                .testTag("monthly_return_hidden_reset_trigger")
        )

        // 4. Concise Preview & PDF Value Hiding Summary Card (সম্পূর্ণ অংশ অথবা নির্দিষ্ট কলাম/রো/টেবিল হাইড)
        val totalHiddenGroups = m.hiddenPdfGroupIds.size
        val totalHiddenSubs = m.hiddenPdfSubIds.size
        val hasAnyPdfMask = totalHiddenGroups > 0 || totalHiddenSubs > 0
        ReturnSectionCard(
            title = "প্রিভিউ ও PDF-এ তথ্য হাইড/শো (শুধু ছক)",
            subtitle = when {
                !hasAnyPdfMask -> "সব অংশের তথ্য দেখাচ্ছে · কলাম, রো বা পুরো ছক হাইড করুন"
                totalHiddenGroups > 0 && totalHiddenSubs > 0 ->
                    "${bn(totalHiddenGroups.toString())}টি সম্পূর্ণ ও ${bn(totalHiddenSubs.toString())}টি অংশ হাইড · ডেটা সেভ আছে"
                totalHiddenGroups > 0 ->
                    "${bn(totalHiddenGroups.toString())}টি সম্পূর্ণ অংশ হাইড (শুধু ছক) · ডেটা সেভ আছে"
                else ->
                    "${bn(totalHiddenSubs.toString())}টি কলাম/রো হাইড (শুধু ছক) · ডেটা সেভ আছে"
            },
            collapsible = true,
            defaultExpanded = false,
            accentTint = when {
                totalHiddenGroups > 0 -> RoseDanger
                totalHiddenSubs > 0 -> AmberNotice
                else -> TealPrimary
            },
            trailing = {
                if (hasAnyPdfMask) {
                    TextButton(
                        onClick = {
                            if (isEditMode) showConfirmShowAllHidden = true else onLockedAttempt?.invoke()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp).testTag("show_all_hidden_return_sections_btn")
                    ) {
                        Text("সব দেখান", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        ) {
            Text(
                text = "কার্ডে ট্যাপ করলে পুরো অংশ হাইড/শো হবে; ডানের সেটিংস আইকন থেকে টেবিলের নির্দিষ্ট কলাম, রো বা অংশ বেছে হাইড করতে পারবেন।",
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = SlateMuted
            )
            MonthlyReturnGroupId.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { group ->
                        val isHidden = m.isPdfGroupHidden(group.name)
                        val subCount = m.hiddenSubCountForGroup(group.name)
                        val isPartial = !isHidden && subCount > 0
                        Surface(
                            onClick = {
                                if (isEditMode) {
                                    onUpdateReport(r.copy(meta = m.withPdfGroupHidden(group.name, !isHidden)))
                                } else {
                                    onLockedAttempt?.invoke()
                                }
                            },
                            color = when {
                                isHidden -> RoseDanger.copy(alpha = 0.08f)
                                isPartial -> AmberNotice.copy(alpha = 0.08f)
                                else -> SlateBg
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isHidden -> RoseDanger.copy(alpha = 0.5f)
                                    isPartial -> AmberNotice.copy(alpha = 0.5f)
                                    else -> SlateOutline
                                }
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("settings_pdf_mask_tile_${group.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 8.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHidden || isPartial) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isHidden) "হাইড করা" else "প্রদর্শিত",
                                    tint = when {
                                        isHidden -> RoseDanger
                                        isPartial -> AmberNotice
                                        else -> TealPrimary
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = group.titleBn,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isHidden -> RoseDanger
                                            isPartial -> AmberNotice
                                            else -> SlateText
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            isHidden -> "সব হাইড (শুধু ছক)"
                                            isPartial -> "${bn(subCount.toString())} অংশ হাইড"
                                            else -> "সব তথ্য শো"
                                        },
                                        fontSize = 10.sp,
                                        color = when {
                                            isHidden -> RoseDanger
                                            isPartial -> AmberNotice
                                            else -> SlateMuted
                                        },
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Surface(
                                    onClick = { onOpenVisibilitySettings(group) },
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("settings_pdf_mask_parts_btn_${group.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = "${group.titleBn} কলাম ও রো সেটিংস",
                                            tint = when {
                                                isHidden -> RoseDanger
                                                isPartial -> AmberNotice
                                                else -> TealDark
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // 5. English Values / Digits & Line Breaks Control Card
        val quickEnglishTargets = remember {
            listOf(
                "SCHOOL_PROFILE:codes_box" to "EMIS, কোড ও গ্রেড",
                "SCHOOL_PROFILE:bank_box" to "বিদ্যালয় ব্যাংক হিসাব",
                "TEACHERS_INFO:col_bank" to "শিক্ষকের ব্যাংক হিসাব",
                "TEACHERS_INFO:col_pay" to "শিক্ষকের মূল বেতন",
                "TEACHER_ATTENDANCE_11_10:in_time" to "আগমন সময় (১১–১০)",
                "TEACHER_ATTENDANCE_11_10:out_time" to "প্রস্থান সময় (১১–১০)",
                "THIS_MONTH" to "মাস, নং ও কর্মদিবস",
                "STUDENTS_COUNT" to "শিক্ষার্থীর সংখ্যা",
                "STUDENTS_ATTENDANCE" to "শিক্ষার্থীর উপস্থিতি",
                "BASELINE_SURVEY" to "বেস লাইন সার্ভে",
                "LAND_TREE_TUBEWELL" to "জমি, বৃক্ষ ও নলকূপ",
                "SCHOOL_FACILITIES" to "৩৯টি তথ্যাবলী"
            )
        }
        ReturnSectionCard(
            title = "ইংরেজি সংখ্যা ও লাইন ব্রেক (EN)",
            subtitle = if (m.englishDigitFieldIds.isEmpty()) {
                "ডিফল্ট বাংলা সংখ্যা · নির্দিষ্ট ঘরে EN ও এন্টার লাইন ব্রেক সক্রিয়"
            } else {
                "${bn(m.englishDigitFieldIds.size.toString())}টি অংশে ইংরেজি সংখ্যা/লেখা সক্রিয়"
            },
            collapsible = true,
            defaultExpanded = false,
            accentTint = TealPrimary,
            trailing = {
                if (m.englishDigitFieldIds.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            if (isEditMode) {
                                onUpdateReport(r.copy(meta = m.copy(englishDigitFieldIds = emptySet())))
                            } else {
                                onLockedAttempt?.invoke()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp).testTag("reset_all_english_fields_btn")
                    ) {
                        Text("সব বাংলা", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        ) {
            Text(
                text = "• লাইন ব্রেক: যেকোনো তথ্য ঘরে কীবোর্ডের এন্টার (Enter) চাপলে নতুন লাইন হবে এবং PDF-এও থাকবে।\n• ইংরেজি রাখা: তথ্য এন্ট্রির সময় ঘর সিলেক্ট করে উপরে ডানের 'বাং / EN' ব্যাজে ট্যাপ করলে কেবল ওই ঘর বা কলামটি ইংরেজিতে (0–9 সহ) থাকবে।",
                fontSize = 11.5.sp,
                lineHeight = 16.5.sp,
                color = SlateMuted
            )
            quickEnglishTargets.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (key, label) ->
                        val active = key in m.englishDigitFieldIds
                        Surface(
                            onClick = {
                                if (isEditMode) {
                                    onUpdateReport(r.copy(meta = m.withEnglishPreserved(key, !active)))
                                } else {
                                    onLockedAttempt?.invoke()
                                }
                            },
                            color = if (active) TealSoft else SlateBg,
                            border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("settings_en_toggle_${key.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) TealDark else SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = if (active) TealContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (active) "EN" else "বাং",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) TealDark else SlateMuted,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    if (showConfirmResetFontSizes) {
        AlertDialog(
            onDismissRequest = { showConfirmResetFontSizes = false },
            title = { Text("ফন্ট সাইজ ডিফল্টে রিসেট করবেন?", fontSize = 16.5.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "সকল টেবিল ও শিরোনামের পরিবর্তিত ফন্ট সাইজ বাদ দিয়ে পূর্বের ডিফল্ট মাপে ফিরিয়ে আনা হবে।",
                    fontSize = 13.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReport(r.copy(meta = m.copy(fontSizes = MonthlyReturnFontSizeSettings())))
                        showConfirmResetFontSizes = false
                    }
                ) { Text("হ্যাঁ, রিসেট করুন", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmResetFontSizes = false }) {
                    Text("বাতিল", fontSize = 13.5.sp)
                }
            }
        )
    }

    if (showConfirmShowAllHidden) {
        AlertDialog(
            onDismissRequest = { showConfirmShowAllHidden = false },
            title = { Text("সব হাইড অংশ প্রদর্শন করবেন?", fontSize = 16.5.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "প্রিভিউ ও PDF-এ হাইড রাখা সকল অংশ, কলাম ও রো-এর তথ্য আবার দেখানো হবে।",
                    fontSize = 13.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReport(
                            r.copy(
                                meta = m.copy(
                                    hiddenPdfGroupIds = emptySet(),
                                    hiddenPdfSubIds = emptySet()
                                )
                            )
                        )
                        showConfirmShowAllHidden = false
                    }
                ) { Text("হ্যাঁ, সব দেখান", fontSize = 13.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmShowAllHidden = false }) {
                    Text("বাতিল", fontSize = 13.5.sp)
                }
            }
        )
    }
}

@Composable
private fun ReturnCompactFontDropdown(
    label: String,
    valueText: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    resolveFamily: (String) -> FontFamily,
    enabled: Boolean,
    onLockedAttempt: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            onClick = {
                if (enabled) expanded = true else onLockedAttempt?.invoke()
            },
            color = if (enabled) SlateBg else SlateBg.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label, fontSize = 11.sp, color = SlateMuted, maxLines = 1)
                    Text(
                        text = valueText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) TealDark else SlateText.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (enabled) Icons.Rounded.ArrowDropDown else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (enabled) TealPrimary else SlateMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(if (enabled) 20.dp else 15.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                val isSel = id == selectedId
                DropdownMenuItem(
                    text = {
                        Text(
                            text = name,
                            fontFamily = resolveFamily(id),
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) TealDark else SlateText,
                            fontSize = 14.sp
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(id)
                    }
                )
            }
        }
    }
}

private fun formatPtLabel(value: Float): String {
    val tenth = (value * 10f).roundToInt()
    return "${tenth / 10}.${tenth % 10}pt"
}

@Composable
private fun SingleIntStepperRow(
    label: String,
    value: Int,
    minVal: Int,
    maxVal: Int,
    enabled: Boolean,
    onLockedAttempt: (() -> Unit)?,
    onChange: (Int) -> Unit
) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = SlateText,
                modifier = Modifier.weight(1f)
            )
            CompactPillStepper(
                valueLabel = bn(value.toString()),
                canDecrement = value > minVal,
                canIncrement = value < maxVal,
                enabled = enabled,
                onLockedAttempt = onLockedAttempt,
                onDecrement = { onChange((value - 1).coerceIn(minVal, maxVal)) },
                onIncrement = { onChange((value + 1).coerceIn(minVal, maxVal)) }
            )
        }
    }
}

@Composable
private fun SingleFontSizeGridTile(
    label: String,
    value: Float,
    minPt: Float,
    maxPt: Float,
    enabled: Boolean,
    onLockedAttempt: (() -> Unit)?,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FontSizeStepper(
                value = value,
                minPt = minPt,
                maxPt = maxPt,
                enabled = enabled,
                onLockedAttempt = onLockedAttempt,
                onChange = onChange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TableFontPairCard(
    title: String,
    cfg: ReturnTableFontConfig,
    enabled: Boolean,
    onLockedAttempt: (() -> Unit)?,
    onChange: (ReturnTableFontConfig) -> Unit
) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("হেডার", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = SlateMuted)
                    FontSizeStepper(
                        value = cfg.headerPt,
                        minPt = 4.5f,
                        maxPt = 16.0f,
                        enabled = enabled,
                        onLockedAttempt = onLockedAttempt,
                        onChange = { onChange(cfg.copy(headerPt = it)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("তথ্য", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = SlateMuted)
                    FontSizeStepper(
                        value = cfg.bodyPt,
                        minPt = 4.5f,
                        maxPt = 16.0f,
                        enabled = enabled,
                        onLockedAttempt = onLockedAttempt,
                        onChange = { onChange(cfg.copy(bodyPt = it)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun FontSizeStepper(
    value: Float,
    minPt: Float,
    maxPt: Float,
    enabled: Boolean,
    onLockedAttempt: (() -> Unit)?,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val decCandidate = stepMonthlyReturnFontSize(value, -1, minPt, maxPt)
    val incCandidate = stepMonthlyReturnFontSize(value, +1, minPt, maxPt)
    val curRounded = (value * 10f).roundToInt()
    val canDec = (decCandidate * 10f).roundToInt() < curRounded
    val canInc = (incCandidate * 10f).roundToInt() > curRounded

    CompactPillStepper(
        valueLabel = formatPtLabel(value),
        canDecrement = canDec,
        canIncrement = canInc,
        enabled = enabled,
        onLockedAttempt = onLockedAttempt,
        onDecrement = { onChange(decCandidate) },
        onIncrement = { onChange(incCandidate) },
        modifier = modifier
    )
}

@Composable
private fun CompactPillStepper(
    valueLabel: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    enabled: Boolean,
    onLockedAttempt: (() -> Unit)?,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (enabled) MaterialTheme.colorScheme.surface else SlateBg.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = {
                    if (!enabled) onLockedAttempt?.invoke()
                    else if (canDecrement) onDecrement()
                },
                color = if (enabled && canDecrement) TealSoft.copy(alpha = 0.85f) else Color.Transparent,
                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 34.dp, minHeight = 34.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = "কমান",
                        tint = if (enabled && canDecrement) TealDark else SlateMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = valueLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) SlateText else SlateMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Surface(
                onClick = {
                    if (!enabled) onLockedAttempt?.invoke()
                    else if (canIncrement) onIncrement()
                },
                color = if (enabled && canIncrement) TealSoft.copy(alpha = 0.85f) else Color.Transparent,
                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 34.dp, minHeight = 34.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "বাড়ান",
                        tint = if (enabled && canIncrement) TealDark else SlateMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@file:OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.roundToInt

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

    val accountSuggestions = remember(m.slipAccountNo, m.schoolAccountNo, m.headTeacherAccountNo) {
        mergeMinSuggestions(
            listOf(m.slipAccountNo, m.schoolAccountNo, m.headTeacherAccountNo),
            listOf("২০০১৬৩৪০২৬৩০৫", "২০০১৬০২০০১৩৬৯", "২০০১৬৩৪০১৪৩৫২")
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard("বিদ্যালয় ও ঠিকানা (এই রিটার্নে স্বতন্ত্রভাবে সংরক্ষিত)") {
            ReturnTextField(
                label = "বিদ্যালয়ের নাম",
                value = m.schoolName,
                onValueChange = { v -> setMeta { it.copy(schoolName = v) } },
                suggestions = mergeMinSuggestions(
                    listOf(m.schoolName),
                    listOf(
                        "৩৮ নং কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়",
                        "সরকারি প্রাথমিক বিদ্যালয়",
                        "মডেল সরকারি প্রাথমিক বিদ্যালয়"
                    )
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "গ্রাম",
                    value = m.village,
                    onValueChange = { v -> setMeta { it.copy(village = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.village, m.postOffice),
                        listOf("হেলেন্চাহাটি", "কটুরাকান্দি", "কুচিয়াগ্রাম")
                    )
                )
                ReturnTextField(
                    label = "ডাকঘর",
                    value = m.postOffice,
                    onValueChange = { v -> setMeta { it.copy(postOffice = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.postOffice, m.village),
                        listOf("কুচিয়াগ্রাম", "আলফাডাঙ্গা", "বুড়াইচ")
                    )
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "ইউনিয়ন/ পৌরসভা",
                    value = m.unionOrPourashava,
                    onValueChange = { v -> setMeta { it.copy(unionOrPourashava = v) } },
                    modifier = Modifier.weight(1.4f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.unionOrPourashava),
                        listOf("বুড়াইচ", "আলফাডাঙ্গা", "গোপালপুর", "টগরবন্দ")
                    )
                )
                ReturnTextField(
                    label = "ওয়ার্ড নং",
                    value = m.wardNo,
                    onValueChange = { v -> setMeta { it.copy(wardNo = v) } },
                    modifier = Modifier.weight(0.7f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.wardNo),
                        listOf("০৪", "০১", "০২", "০৩", "০৫")
                    )
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "উপজেলা",
                    value = m.upazila,
                    onValueChange = { v -> setMeta { it.copy(upazila = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.upazila),
                        listOf("আলফাডাঙ্গা", "বোয়ালমারী", "মধুখালী", "ফরিদপুর সদর")
                    )
                )
                ReturnTextField(
                    label = "জেলা",
                    value = m.district,
                    onValueChange = { v -> setMeta { it.copy(district = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.district),
                        listOf("ফরিদপুর", "ঢাকা", "গোপালগঞ্জ", "মাগুরা")
                    )
                )
            }
            ReturnTextField(
                label = "বিদ্যালয়ের ই-মেইল",
                value = m.email,
                onValueChange = { v -> setMeta { it.copy(email = v) } },
                suggestions = mergeMinSuggestions(
                    listOf(m.email),
                    listOf("koturakandigps1973@gmail.com", "gps.office@gmail.com", "school@dpe.gov.bd")
                )
            )
        }

        ReturnSectionCard("কোড, স্থাপন ও গ্রেড") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "স্থাপিত",
                    value = m.establishedYear,
                    onValueChange = { v -> setMeta { it.copy(establishedYear = v) } },
                    modifier = Modifier.weight(1f),
                    placeholder = "১৯৭৩ খ্রি.",
                    suggestions = mergeMinSuggestions(
                        listOf(m.establishedYear),
                        listOf("১৯৭৩ খ্রি.", "১৯৭২ খ্রি.", "২০১৩ খ্রি.")
                    )
                )
                ReturnTextField(
                    label = "বিদ্যালয়ের গ্রেড",
                    value = m.schoolGrade,
                    onValueChange = { v -> setMeta { it.copy(schoolGrade = v) } },
                    modifier = Modifier.weight(1f),
                    placeholder = "\"এ\"",
                    suggestions = mergeMinSuggestions(
                        listOf(m.schoolGrade),
                        listOf("\"এ\"", "\"বি\"", "\"সি\"")
                    )
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "EMIS কোড",
                    value = m.emisCode,
                    onValueChange = { v -> setMeta { it.copy(emisCode = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.emisCode),
                        listOf("৩১৪০৭০১০৭", "৯১২৩৪৫৬৭৮", "নাই")
                    )
                )
                ReturnTextField(
                    label = "বিদ্যালয়ের কোড",
                    value = m.schoolCode,
                    onValueChange = { v -> setMeta { it.copy(schoolCode = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.schoolCode),
                        listOf("১৩২৬৭৬", "১০০১", "নাই")
                    )
                )
            }
            ReturnTextField(
                label = "নির্মাণ সন",
                value = m.constructionYears,
                onValueChange = { v -> setMeta { it.copy(constructionYears = v) } },
                placeholder = "১৯৯১, ২০০১, ২০০৯ খ্রি.",
                suggestions = mergeMinSuggestions(
                    listOf(m.constructionYears),
                    listOf("১৯৯১, ২০০১, ২০০৯ খ্রি.", "২০০৫, ২০১৮ খ্রি.", "নাই")
                )
            )
            ReturnTextField(
                label = "পুনঃনির্মাণ সন",
                value = m.reconstructionYears,
                onValueChange = { v -> setMeta { it.copy(reconstructionYears = v) } },
                suggestions = mergeMinSuggestions(
                    listOf(m.reconstructionYears),
                    listOf("নাই", "২০২২ খ্রি.", "২০২৪ খ্রি.")
                )
            )
        }

        ReturnSectionCard("ব্যাংক হিসাব নম্বরসমূহ") {
            ReturnTextField(
                label = "স্লিপ হিসাব নম্বর",
                value = m.slipAccountNo,
                onValueChange = { v -> setMeta { it.copy(slipAccountNo = v) } },
                suggestions = accountSuggestions
            )
            ReturnTextField(
                label = "বিদ্যালয়ের হিসাব নম্বর",
                value = m.schoolAccountNo,
                onValueChange = { v -> setMeta { it.copy(schoolAccountNo = v) } },
                suggestions = accountSuggestions
            )
            ReturnTextField(
                label = "প্রধান শিক্ষকের হিসাব নম্বর",
                value = m.headTeacherAccountNo,
                onValueChange = { v -> setMeta { it.copy(headTeacherAccountNo = v) } },
                suggestions = accountSuggestions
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

    val reusableOfficerNames = remember(m.uapeoName, m.inspectorName, r.teachers) {
        mergeMinSuggestions(
            listOf(m.uapeoName, m.inspectorName) + r.teachers.map { it.splitLinesNameAndMobile().first },
            listOf("সুব্রত কুমার লস্কর", "উপজেলা শিক্ষা অফিসার", "সহকারী উপজেলা শিক্ষা অফিসার")
        )
    }
    val reusableMobiles = remember(m.uapeoMobile, r.teachers) {
        mergeMinSuggestions(
            listOf(m.uapeoMobile) + r.teachers.map { it.splitLinesNameAndMobile().second },
            listOf("০১৭২০১৬০৩৭২", "০১৭১৮২৯০৮৭৮", "০১৭")
        )
    }
    val reusableDates = remember(m.smcApprovalDate, m.smcLastMeetingDate, m.staffLastMeetingDate, m.lastInspectionDate) {
        mergeMinSuggestions(
            listOf(m.smcApprovalDate, m.smcLastMeetingDate, m.staffLastMeetingDate, m.lastInspectionDate),
            listOf("২৪/০৯/২০২৪ খ্রি.", "০৬/০৫/২০২৬ খ্রি.", "১৮/০৫/২০২৬ খ্রি.", "১৬/০৯/২০২৬")
        )
    }
    val scholarshipSuggestions = remember { listOf("-", "০০", "০১", "০২", "০৫") }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard("ক্লাস্টার ও কর্মকর্তা") {
            ReturnTextField(
                label = "ক্লাস্টার",
                value = m.cluster,
                onValueChange = { v -> setMeta { it.copy(cluster = v) } },
                suggestions = mergeMinSuggestions(
                    listOf(m.cluster, m.unionOrPourashava),
                    listOf("শিরগ্রাম", "আলফাডাঙ্গা সদর", "বুড়াইচ", "গোপালপুর")
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "UAPEO নাম",
                    value = m.uapeoName,
                    onValueChange = { v -> setMeta { it.copy(uapeoName = v) } },
                    modifier = Modifier.weight(1.2f),
                    suggestions = reusableOfficerNames
                )
                ReturnTextField(
                    label = "মোবাইল",
                    value = m.uapeoMobile,
                    onValueChange = { v -> setMeta { it.copy(uapeoMobile = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = reusableMobiles
                )
            }
        }

        ReturnSectionCard("SMC, স্টাফ সভা ও পরিদর্শন") {
            ReturnTextField(
                label = "SMC অনুমোদনের তারিখ",
                value = m.smcApprovalDate,
                onValueChange = { v -> setMeta { it.copy(smcApprovalDate = v) } },
                placeholder = "২৪/০৯/২০২৪ খ্রি.",
                suggestions = reusableDates
            )
            ReturnTextField(
                label = "SMC শেষ সভার তারিখ",
                value = m.smcLastMeetingDate,
                onValueChange = { v -> setMeta { it.copy(smcLastMeetingDate = v) } },
                suggestions = reusableDates
            )
            ReturnTextField(
                label = "স্টাফ শেষ সভার তারিখ",
                value = m.staffLastMeetingDate,
                onValueChange = { v -> setMeta { it.copy(staffLastMeetingDate = v) } },
                suggestions = reusableDates
            )
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "শেষ পরিদর্শন",
                    value = m.lastInspectionDate,
                    onValueChange = { v -> setMeta { it.copy(lastInspectionDate = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = reusableDates
                )
                ReturnTextField(
                    label = "পদবী",
                    value = m.inspectorDesignation,
                    onValueChange = { v -> setMeta { it.copy(inspectorDesignation = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.inspectorDesignation),
                        listOf("UAPEO", "UEO", "AUEO", "DPEO", "PTI ইন্সট্রাক্টর")
                    )
                )
            }
            ReturnTextField(
                label = "পরিদর্শক",
                value = m.inspectorName,
                onValueChange = { v -> setMeta { it.copy(inspectorName = v) } },
                suggestions = reusableOfficerNames
            )
        }

        ReturnSectionCard("বৃত্তি পরীক্ষা ও ফলাফল") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("ডি আর ভুক্ত", sc.drCount, { v -> setMeta { it.copy(scholarship = sc.copy(drCount = v)) } }, Modifier.weight(1f), suggestions = scholarshipSuggestions)
                ReturnTextField("অংশগ্রহণ", sc.appearedCount, { v -> setMeta { it.copy(scholarship = sc.copy(appearedCount = v)) } }, Modifier.weight(1f), suggestions = scholarshipSuggestions)
                ReturnTextField("পাশ", sc.passedCount, { v -> setMeta { it.copy(scholarship = sc.copy(passedCount = v)) } }, Modifier.weight(1f), suggestions = scholarshipSuggestions)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("ট্যালেন্ট", sc.talentCount, { v -> setMeta { it.copy(scholarship = sc.copy(talentCount = v)) } }, Modifier.weight(1f), suggestions = scholarshipSuggestions)
                ReturnTextField("সাধারণ", sc.generalCount, { v -> setMeta { it.copy(scholarship = sc.copy(generalCount = v)) } }, Modifier.weight(1f), suggestions = scholarshipSuggestions)
                ReturnTextField("সম্পূরক", sc.supplementaryCount, { v -> setMeta { it.copy(scholarship = sc.copy(supplementaryCount = v)) } }, Modifier.weight(1f), suggestions = scholarshipSuggestions)
            }
        }
    }
}

private fun suggestionsForSchoolInfoItem(
    key: String,
    currentValue: String,
    report: MonthlyReturnReport
): List<String> = when (key) {
    "nationalization_year" -> mergeMinSuggestions(listOf(currentValue, report.meta.establishedYear.take(4)), listOf("১৯৭৩", "২০১৩", "১৯৭৪"))
    "uniform_rate" -> mergeMinSuggestions(listOf(currentValue), listOf("৯৯% ।", "১০০% ।", "৯৫% ।", "৯০% ।"))
    "laptop_count" -> mergeMinSuggestions(listOf(currentValue), listOf("০২, সচল", "০১, সচল", "নাই"))
    "projector_count" -> mergeMinSuggestions(listOf(currentValue), listOf("১টি সচল, ১টি অচল", "০১, সচল", "নাই"))
    "cub_scouts_leaders" -> {
        val teacherLines = report.teachers.mapIndexedNotNull { idx, t ->
            val (name, mob) = t.splitLinesNameAndMobile()
            if (name.isBlank()) null
            else if (mob.isNotBlank()) "${bn((idx + 1).toString())} । $name, ${bn(mob)} ।"
            else "${bn((idx + 1).toString())} । $name ।"
        }
        val pairTemplate = if (report.teachers.size >= 2) {
            val t5 = report.teachers.getOrNull(4)?.splitLinesNameAndMobile()
            val t6 = report.teachers.getOrNull(5)?.splitLinesNameAndMobile()
            if (t5 != null && t6 != null && t5.first.isNotBlank() && t6.first.isNotBlank()) {
                "১ । ${t5.first}, ${bn(t5.second)} ।\n২ । ${t6.first}, ${bn(t6.second)} ।"
            } else {
                ""
            }
        } else {
            ""
        }
        mergeMinSuggestions(
            listOf(currentValue, pairTemplate) + teacherLines,
            listOf(
                "১ । নওরীন আলম শোভা, ০১৭৪৯৫৫৬৪১৫ ।\n২ । এম. এম. আশিকুজ্জামান, ০১৭৪৭৫২৮৩৬৭ ।",
                "১ । শাহনাজ পারভীন, ০১৭১৮২৯০৮৭৮ ।",
                "১ । রাশিদা খানম, ০১৬২২৯৫০১০০ ।"
            )
        )
    }
    else -> mergeMinSuggestions(listOf(currentValue), listOf("০১", "০২", "০৩", "০৫", "০৭", "নাই"))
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

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnTextField(
            label = "তালিকায় খুঁজুন",
            value = query,
            onValueChange = { query = it },
            placeholder = "৩৯টি আইটেমের মধ্যে খুঁজুন..."
        )

        ReturnSectionCard(
            title = "বিদ্যালয়ের তথ্যাবলী (${bn(filtered.size.toString())} টি)",
            subtitle = "ডান পাশের কলামের সাল/সংখ্যা/সচল/অচল/আছে/নাই লিখুন"
        ) {
            filtered.forEach { item ->
                val isLastLeader = item.key == "cub_scouts_leaders"
                val isBinary = item.key in binaryKeys
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReturnTextField(
                        label = item.label,
                        value = item.value,
                        onValueChange = { newVal ->
                            val nextItems = m.schoolInfoItems.map { cur ->
                                if (cur.key == item.key) cur.copy(value = newVal) else cur
                            }
                            onUpdateReport(r.copy(meta = m.copy(schoolInfoItems = nextItems)))
                        },
                        singleLine = !isLastLeader,
                        suggestions = if (isBinary) emptyList() else suggestionsForSchoolInfoItem(item.key, item.value, r),
                        appendCommaOnSuggestion = false
                    )
                    if (isBinary) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("আছে", "নাই", "হ্যাঁ", "না").forEach { opt ->
                                FilterChip(
                                    selected = item.value.trim() == opt,
                                    onClick = {
                                        val nextItems = m.schoolInfoItems.map { cur ->
                                            if (cur.key == item.key) cur.copy(value = opt) else cur
                                        }
                                        onUpdateReport(r.copy(meta = m.copy(schoolInfoItems = nextItems)))
                                    },
                                    label = { Text(opt, fontSize = 10.5.sp) }
                                )
                            }
                        }
                    }
                }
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
    val r = resolved.report
    val m = r.meta
    fun setMeta(update: (com.kgps.result.MonthlyReturnSchoolMeta) -> com.kgps.result.MonthlyReturnSchoolMeta) {
        onUpdateReport(r.copy(meta = update(m)))
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard("জমি সংক্রান্ত তথ্য") {
            ReturnTextField(
                label = "জমির পরিমাণ",
                value = m.landAmount,
                onValueChange = { v -> setMeta { it.copy(landAmount = v) } },
                placeholder = "৩৩ শতক",
                suggestions = mergeMinSuggestions(
                    listOf(m.landAmount),
                    listOf("৩৩ শতক", "৫০ শতক", "১০০ শতক")
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField(
                    label = "দলিল নং",
                    value = m.deedNo,
                    onValueChange = { v -> setMeta { it.copy(deedNo = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.deedNo),
                        listOf("১৪৯৮", "নাই", "সংগ্রহীত")
                    )
                )
                ReturnTextField(
                    label = "খতিয়ান নং",
                    value = m.khatianNo,
                    onValueChange = { v -> setMeta { it.copy(khatianNo = v) } },
                    modifier = Modifier.weight(1f),
                    suggestions = mergeMinSuggestions(
                        listOf(m.khatianNo),
                        listOf("০২", "০১", "০৩")
                    )
                )
            }
            ReturnTextField(
                label = "দাগ নং",
                value = m.dagNo,
                onValueChange = { v -> setMeta { it.copy(dagNo = v) } },
                suggestions = mergeMinSuggestions(
                    listOf(m.dagNo),
                    listOf("৮৭২, ৮৭৬, ৮৭৮", "১০১, ১০২", "০০১")
                )
            )
            ReturnQuickChipSelector(
                label = "নামজারী হয়েছে কিনা",
                value = m.mutationDone,
                options = listOf("হ্যাঁ", "না", "প্রক্রিয়াধীন"),
                onSelect = { v -> setMeta { it.copy(mutationDone = v) } }
            )
        }

        ReturnSectionCard("বৃক্ষ সংক্রান্ত তথ্য") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("ফলজ", m.treesFruit, { v -> setMeta { it.copy(treesFruit = v) } }, Modifier.weight(1f))
                ReturnIntField("বনজ", m.treesTimber, { v -> setMeta { it.copy(treesTimber = v) } }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("ঔষধি", m.treesMedicinal, { v -> setMeta { it.copy(treesMedicinal = v) } }, Modifier.weight(1f))
                ReturnIntField("সৌন্দর্য বর্ধক", m.treesOrnamental, { v -> setMeta { it.copy(treesOrnamental = v) } }, Modifier.weight(1f))
            }
        }

        ReturnSectionCard("নলকূপ সংক্রান্ত তথ্য") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("সচল", m.tubewellWorking, { v -> setMeta { it.copy(tubewellWorking = v) } }, Modifier.weight(1f))
                ReturnIntField("অচল", m.tubewellBroken, { v -> setMeta { it.copy(tubewellBroken = v) } }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnIntField("নিরাপদ (গভীর)", m.tubewellDeepSafe, { v -> setMeta { it.copy(tubewellDeepSafe = v) } }, Modifier.weight(1f))
                ReturnIntField("সাবমার্সিবল", m.tubewellSubmersible, { v -> setMeta { it.copy(tubewellSubmersible = v) } }, Modifier.weight(1f))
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
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        r.surveyRows.forEachIndexed { idx, sv ->
            fun updateSv(fn: (com.kgps.result.MonthlyReturnSurveyRow) -> com.kgps.result.MonthlyReturnSurveyRow) {
                val next = r.surveyRows.mapIndexed { i, cur -> if (i == idx) fn(cur) else cur }
                onUpdateReport(r.copy(surveyRows = next))
            }
            ReturnSectionCard(
                title = "বয়স ${sv.ageLabel}",
                subtitle = "জরিপকৃত: ${bn((sv.surveyedBoys + sv.surveyedGirls).toString())} · নিজ বিদ্যালয়ে ভর্তি: ${bn((sv.admittedOwnBoys + sv.admittedOwnGirls).toString())}"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("জরিপকৃত বালক", sv.surveyedBoys, { v -> updateSv { it.copy(surveyedBoys = v) } }, Modifier.weight(1f))
                    ReturnIntField("জরিপকৃত বালিকা", sv.surveyedGirls, { v -> updateSv { it.copy(surveyedGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("নিজ বিঃ ছাত্র", sv.admittedOwnBoys, { v -> updateSv { it.copy(admittedOwnBoys = v) } }, Modifier.weight(1f))
                    ReturnIntField("নিজ বিঃ ছাত্রী", sv.admittedOwnGirls, { v -> updateSv { it.copy(admittedOwnGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অন্য বিঃ ছাত্র", sv.admittedOtherBoys, { v -> updateSv { it.copy(admittedOtherBoys = v) } }, Modifier.weight(1f))
                    ReturnIntField("অন্য বিঃ ছাত্রী", sv.admittedOtherGirls, { v -> updateSv { it.copy(admittedOtherGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অভর্তি বালক", sv.unadmittedBoys, { v -> updateSv { it.copy(unadmittedBoys = v) } }, Modifier.weight(1f))
                    ReturnIntField("অভর্তি বালিকা", sv.unadmittedGirls, { v -> updateSv { it.copy(unadmittedGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("ঝরে পড়া ছাত্র", sv.dropoutBoys, { v -> updateSv { it.copy(dropoutBoys = v) } }, Modifier.weight(1f))
                    ReturnIntField("ঝরে পড়া ছাত্রী", sv.dropoutGirls, { v -> updateSv { it.copy(dropoutGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("বাহির হতে আগত ছাত্র", sv.outsideIncomingBoys, { v -> updateSv { it.copy(outsideIncomingBoys = v) } }, Modifier.weight(1f))
                    ReturnIntField("বাহির হতে আগত ছাত্রী", sv.outsideIncomingGirls, { v -> updateSv { it.copy(outsideIncomingGirls = v) } }, Modifier.weight(1f))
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

    ReturnSectionCard("ঝরে পড়ার তথ্য (মোট অটো যোগ হবে)") {
        Text("৫ বছর আগে ১ম শ্রেণিতে ভর্তিকৃত শিশু", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnIntField("ছাত্র", d.enrolled5YearsAgoBoys, { v -> setD { it.copy(enrolled5YearsAgoBoys = v) } }, Modifier.weight(1f))
            ReturnIntField("ছাত্রী", d.enrolled5YearsAgoGirls, { v -> setD { it.copy(enrolled5YearsAgoGirls = v) } }, Modifier.weight(1f))
        }

        Text("গত বছর চূড়ান্ত মূল্যায়নে অংশগ্রহণকারী", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnIntField("ছাত্র", d.lastYearFinalExamBoys, { v -> setD { it.copy(lastYearFinalExamBoys = v) } }, Modifier.weight(1f))
            ReturnIntField("ছাত্রী", d.lastYearFinalExamGirls, { v -> setD { it.copy(lastYearFinalExamGirls = v) } }, Modifier.weight(1f))
        }

        Text("পুনরাবৃত্তি শিশুর সংখ্যা", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnIntField("ছাত্র", d.repeaterBoys, { v -> setD { it.copy(repeaterBoys = v) } }, Modifier.weight(1f))
            ReturnIntField("ছাত্রী", d.repeaterGirls, { v -> setD { it.copy(repeaterGirls = v) } }, Modifier.weight(1f))
        }

        Text("গত ৫ বছরে অন্য বিদ্যালয়ে গমনকৃত শিশু", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnIntField("ছাত্র", d.transferredOut5YearsBoys, { v -> setD { it.copy(transferredOut5YearsBoys = v) } }, Modifier.weight(1f))
            ReturnIntField("ছাত্রী", d.transferredOut5YearsGirls, { v -> setD { it.copy(transferredOut5YearsGirls = v) } }, Modifier.weight(1f))
        }

        Text("ঝরে পড়া শিশুর সংখ্যা", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnIntField("ছাত্র", d.dropoutCountBoys, { v -> setD { it.copy(dropoutCountBoys = v) } }, Modifier.weight(1f))
            ReturnIntField("ছাত্রী", d.dropoutCountGirls, { v -> setD { it.copy(dropoutCountGirls = v) } }, Modifier.weight(1f))
        }

        Text("ঝরে পড়ার হার", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
        val dropoutRateSuggestions = remember { listOf("-", "০%", "২%", "৫%") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnTextField("ছাত্র হার", d.dropoutRateBoys, { v -> setD { it.copy(dropoutRateBoys = v) } }, Modifier.weight(1f), placeholder = "-", suggestions = dropoutRateSuggestions)
            ReturnTextField("ছাত্রী হার", d.dropoutRateGirls, { v -> setD { it.copy(dropoutRateGirls = v) } }, Modifier.weight(1f), placeholder = "-", suggestions = dropoutRateSuggestions)
            ReturnTextField("মোট হার", d.dropoutRateTotal, { v -> setD { it.copy(dropoutRateTotal = v) } }, Modifier.weight(1f), placeholder = "-", suggestions = dropoutRateSuggestions)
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
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        r.readingRows.forEachIndexed { idx, rr ->
            fun updateR(fn: (com.kgps.result.MonthlyReturnReadingRow) -> com.kgps.result.MonthlyReturnReadingRow) {
                val next = r.readingRows.mapIndexed { i, cur -> if (i == idx) fn(cur) else cur }
                onUpdateReport(r.copy(readingRows = next))
            }
            ReturnSectionCard("${rr.classLabel} শ্রেণি — পঠন দক্ষতা") {
                ReturnIntField("শিক্ষার্থী সংখ্যা", rr.studentCount, { v -> updateR { it.copy(studentCount = v) } })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("সাবলীল (বাংলা)", rr.fluentBn, { v -> updateR { it.copy(fluentBn = v) } }, Modifier.weight(1f))
                    ReturnIntField("সাবলীল (ইংরেজি)", rr.fluentEn, { v -> updateR { it.copy(fluentEn = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("সহায়তায় (বাংলা)", rr.assistedBn, { v -> updateR { it.copy(assistedBn = v) } }, Modifier.weight(1f))
                    ReturnIntField("সহায়তায় (ইংরেজি)", rr.assistedEn, { v -> updateR { it.copy(assistedEn = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("পারে না (বাংলা)", rr.unableBn, { v -> updateR { it.copy(unableBn = v) } }, Modifier.weight(1f))
                    ReturnIntField("পারে না (ইংরেজি)", rr.unableEn, { v -> updateR { it.copy(unableEn = v) } }, Modifier.weight(1f))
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
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ReturnSectionCard(
            title = "সারাংশ (স্বয়ংক্রিয় মোট)",
            subtitle = "ভর্তি ${bn(r.lastExamRows.sumOf { it.admittedTotal }.toString())} · অংশগ্রহণ ${bn(r.lastExamRows.sumOf { it.appearedTotal }.toString())} · উত্তীর্ণ ${bn(r.lastExamRows.sumOf { it.passedTotal }.toString())} · অনুত্তীর্ণ ${bn(r.lastExamRows.sumOf { it.failedTotal }.toString())}"
        ) {}

        r.lastExamRows.forEachIndexed { idx, er ->
            fun updateE(fn: (com.kgps.result.MonthlyReturnLastExamRow) -> com.kgps.result.MonthlyReturnLastExamRow) {
                val next = r.lastExamRows.mapIndexed { i, cur -> if (i == idx) fn(cur) else cur }
                onUpdateReport(r.copy(lastExamRows = next))
            }
            ReturnSectionCard("${er.classLabel} শ্রেণি") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("মোট ভর্তিকৃত", er.admittedTotal, { v -> updateE { it.copy(admittedTotal = v) } }, Modifier.weight(1f))
                    ReturnIntField("ভর্তিকৃত ছাত্রী", er.admittedGirls, { v -> updateE { it.copy(admittedGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অংশগ্রহণ (মোট)", er.appearedTotal, { v -> updateE { it.copy(appearedTotal = v) } }, Modifier.weight(1f))
                    ReturnIntField("অংশগ্রহণ (ছাত্রী)", er.appearedGirls, { v -> updateE { it.copy(appearedGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("উত্তীর্ণ (মোট)", er.passedTotal, { v -> updateE { it.copy(passedTotal = v) } }, Modifier.weight(1f))
                    ReturnIntField("উত্তীর্ণ (ছাত্রী)", er.passedGirls, { v -> updateE { it.copy(passedGirls = v) } }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReturnIntField("অনুত্তীর্ণ (মোট)", er.failedTotal, { v -> updateE { it.copy(failedTotal = v) } }, Modifier.weight(1f))
                    ReturnIntField("অনুত্তীর্ণ (ছাত্রী)", er.failedGirls, { v -> updateE { it.copy(failedGirls = v) } }, Modifier.weight(1f))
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
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        r.baselineRows.forEachIndexed { clsIdx, br ->
            ReturnSectionCard("${br.classLabel} শ্রেণি — বেস লাইন সার্ভে") {
                ReturnIntField(
                    label = "ভর্তিকৃত শিক্ষার্থী",
                    value = br.admittedCount,
                    onValueChange = { v ->
                        val next = r.baselineRows.mapIndexed { i, cur -> if (i == clsIdx) cur.copy(admittedCount = v) else cur }
                        onUpdateReport(r.copy(baselineRows = next))
                    }
                )
                br.subjects.forEachIndexed { subIdx, sub ->
                    fun updateSub(fn: (com.kgps.result.MonthlyReturnBaselineSubjectRow) -> com.kgps.result.MonthlyReturnBaselineSubjectRow) {
                        val nextSubs = br.subjects.mapIndexed { j, curS -> if (j == subIdx) fn(curS) else curS }
                        val nextRows = r.baselineRows.mapIndexed { i, curC -> if (i == clsIdx) curC.copy(subjects = nextSubs) else curC }
                        onUpdateReport(r.copy(baselineRows = nextRows))
                    }
                    Surface(
                        color = SlateBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("বিষয়: ${sub.subjectLabel}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = TealDark)
                            val baselineSuggestions = remember(br.admittedCount) {
                                mergeMinSuggestions(
                                    emptyList(),
                                    listOf("-", "০", br.admittedCount.takeIf { it > 0 }?.let { bn(it.toString()) } ?: "১০", "২০")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField("সম্পূর্ণকারী", sub.completed, { v -> updateSub { it.copy(completed = v) } }, Modifier.weight(1f), suggestions = baselineSuggestions)
                                ReturnTextField("উত্তম", sub.good, { v -> updateSub { it.copy(good = v) } }, Modifier.weight(1f), suggestions = baselineSuggestions)
                                ReturnTextField("চলতিমান", sub.average, { v -> updateSub { it.copy(average = v) } }, Modifier.weight(1f), suggestions = baselineSuggestions)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField("চলতিমানের নিচে", sub.belowAverage, { v -> updateSub { it.copy(belowAverage = v) } }, Modifier.weight(1f), suggestions = baselineSuggestions)
                                ReturnTextField("বহির্ভূত", sub.excluded, { v -> updateSub { it.copy(excluded = v) } }, Modifier.weight(1f), suggestions = baselineSuggestions)
                            }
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
    onRequestFullReset: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val r = resolved.report
    val m = r.meta
    val fs = m.fontSizes

    var fontSizesExpanded by remember { mutableStateOf(true) }
    var attestationExpanded by remember { mutableStateOf(false) }

    fun updateFs(transform: (MonthlyReturnFontSizeSettings) -> MonthlyReturnFontSizeSettings) {
        onUpdateReport(r.copy(meta = m.copy(fontSizes = transform(fs))))
    }

    val activeBnName = remember(m.bnFontId) {
        BENGALI_PDF_FONT_LIST.find { it.id == m.bnFontId }?.labelBn?.substringBefore(" (") ?: m.bnFontId
    }
    val activeEnName = remember(m.enFontId) {
        ENGLISH_PDF_FONT_LIST.find { it.id == m.enFontId }?.labelBn?.substringBefore(" (") ?: m.enFontId
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // 0. বাৎসরিক/সরকারি অর্থবছর (জুলাই–জুন ডিফল্ট, এডিটেবল)
        ReturnSectionCard(
            title = "বাৎসরিক রিটার্ন বছর (অর্থবছর)",
            subtitle = "সক্রিয় বছর: ${com.kgps.result.fiscalYearLabelBn(r.year, r.month, fiscalStartMonth)} · নৈমিত্তিক ছুটি ও বার্ষিক ব্যাকআপ এই হিসেবে গণনা হয়"
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                com.kgps.result.RETURN_MONTH_NAMES_BN.forEachIndexed { idx, name ->
                    val monthNum = idx + 1
                    FilterChip(
                        selected = fiscalStartMonth == monthNum,
                        onClick = { onUpdateFiscalStartMonth(monthNum) },
                        label = {
                            Text(
                                text = "$name–${com.kgps.result.returnMonthNameBn(com.kgps.result.fiscalYearEndMonth(monthNum))}",
                                fontSize = 10.sp
                            )
                        },
                        modifier = Modifier.testTag("return_fiscal_start_month_$monthNum")
                    )
                }
            }
        }

        // 1. Compact Font Family & Teacher Column Card
        ReturnSectionCard("ফন্ট ও শিক্ষক কলাম") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    modifier = Modifier.weight(1.1f)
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
                    modifier = Modifier.weight(0.95f)
                )
            }

            Surface(
                color = SlateBg,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, SlateOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ফাঁকা শিক্ষক কলাম/সারি বাদ দিন", fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = SlateText)
                        Text(
                            if (m.trimEmptyTeacherSlots) "শুধু কর্মরত শিক্ষক দেখাবে" else "ন্যূনতম ${bn(m.minTeacherSlots.toString())}টি স্লট দেখাবে",
                            fontSize = 9.5.sp,
                            color = SlateMuted
                        )
                    }
                    Switch(
                        checked = m.trimEmptyTeacherSlots,
                        onCheckedChange = { onUpdateReport(r.copy(meta = m.copy(trimEmptyTeacherSlots = it))) }
                    )
                }
            }

            if (!m.trimEmptyTeacherSlots) {
                SingleIntStepperRow(
                    label = "ন্যূনতম শিক্ষক স্লট (ডিফল্ট ৭)",
                    value = m.minTeacherSlots,
                    minVal = 1,
                    maxVal = 20,
                    onChange = { onUpdateReport(r.copy(meta = m.copy(minTeacherSlots = it))) }
                )
            }
        }

        // 2. Compact Per-Table Header & Body Font Sizes
        ReturnSectionCard(
            title = "টেবিল ভেদে ফন্ট সাইজ (pt)",
            subtitle = "হেডার ও তথ্যাবলীর সাইজ কমালে-বাড়ালে উপরে লাইভ প্রিভিউ বদলাবে",
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { onUpdateReport(r.copy(meta = m.copy(fontSizes = MonthlyReturnFontSizeSettings()))) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp).testTag("reset_return_font_sizes_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "ডিফল্ট ফন্ট সাইজ রিসেট", modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("ডিফল্ট", fontSize = 10.5.sp)
                    }
                    IconButton(
                        onClick = { fontSizesExpanded = !fontSizesExpanded },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            if (fontSizesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "সংকুচিত বা প্রসারিত করুন",
                            tint = SlateMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        ) {
            if (fontSizesExpanded) {
                SingleFontSizeRow(
                    label = "উপরের শিরোনাম (উপজেলা অফিস)",
                    value = fs.topHeaderTitlePt,
                    minPt = 7.0f,
                    maxPt = 18.0f,
                    onChange = { v -> updateFs { it.copy(topHeaderTitlePt = v) } }
                )
                SingleFontSizeRow(
                    label = "বিদ্যালয়ের নাম (মূল শিরোনাম)",
                    value = fs.topSchoolNamePt,
                    minPt = 9.0f,
                    maxPt = 22.0f,
                    onChange = { v -> updateFs { it.copy(topSchoolNamePt = v) } }
                )
                SingleFontSizeRow(
                    label = "ঠিকানা সারি (গ্রাম..ই-মেইল)",
                    value = fs.addressStripPt,
                    minPt = 5.0f,
                    maxPt = 14.0f,
                    onChange = { v -> updateFs { it.copy(addressStripPt = v) } }
                )

                TableFontPairCard(
                    title = "১. সাধারণ তথ্য বক্স (পৃষ্ঠা ১)",
                    cfg = fs.upperMeta,
                    onChange = { c -> updateFs { it.copy(upperMeta = c) } }
                )
                TableFontPairCard(
                    title = "২. শিক্ষক তথ্য টেবিল",
                    cfg = fs.teacherTable,
                    onChange = { c -> updateFs { it.copy(teacherTable = c) } }
                )
                TableFontPairCard(
                    title = "৩. বিদ্যালয়ের তথ্যাবলী (ডান)",
                    cfg = fs.schoolInfoTable,
                    onChange = { c -> updateFs { it.copy(schoolInfoTable = c) } }
                )
                TableFontPairCard(
                    title = "৪. ছাত্র-ছাত্রীর তথ্য টেবিল",
                    cfg = fs.studentTable,
                    onChange = { c -> updateFs { it.copy(studentTable = c) } }
                )
                TableFontPairCard(
                    title = "৫. জরিপ তথ্য টেবিল",
                    cfg = fs.surveyTable,
                    onChange = { c -> updateFs { it.copy(surveyTable = c) } }
                )
                TableFontPairCard(
                    title = "৬. জমি, বৃক্ষ ও নলকূপ",
                    cfg = fs.bottomSmallTables,
                    onChange = { c -> updateFs { it.copy(bottomSmallTables = c) } }
                )
                TableFontPairCard(
                    title = "৭. ঝরে পড়ার তথ্য টেবিল",
                    cfg = fs.dropoutTable,
                    onChange = { c -> updateFs { it.copy(dropoutTable = c) } }
                )
                TableFontPairCard(
                    title = "৮. শিক্ষক উপস্থিতি তালিকা (পৃষ্ঠা ২)",
                    cfg = fs.attendanceTable,
                    onChange = { c -> updateFs { it.copy(attendanceTable = c) } }
                )
                TableFontPairCard(
                    title = "৯. পঠন দক্ষতা সংক্রান্ত তথ্য",
                    cfg = fs.readingTable,
                    onChange = { c -> updateFs { it.copy(readingTable = c) } }
                )
                TableFontPairCard(
                    title = "১০. গত চূড়ান্ত মূল্যায়নের ফলাফল",
                    cfg = fs.lastExamTable,
                    onChange = { c -> updateFs { it.copy(lastExamTable = c) } }
                )
                TableFontPairCard(
                    title = "১১. বেস লাইন সার্ভে বিবরণী",
                    cfg = fs.baselineTable,
                    onChange = { c -> updateFs { it.copy(baselineTable = c) } }
                )

                SingleFontSizeRow(
                    label = "পৃষ্ঠা ২ স্বাক্ষর ও প্রত্যয়ন লেখা",
                    value = fs.footerAndAttestationPt,
                    minPt = 5.0f,
                    maxPt = 14.0f,
                    onChange = { v -> updateFs { it.copy(footerAndAttestationPt = v) } }
                )
            }
        }

        // 3. Collapsible Attestation Section
        ReturnSectionCard(
            title = "প্রত্যয়ন বক্তব্য (২য় পাতার নিচে ডানে)",
            trailing = {
                IconButton(
                    onClick = { attestationExpanded = !attestationExpanded },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        if (attestationExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "প্রত্যয়ন সম্পাদনা",
                        tint = SlateMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        ) {
            if (attestationExpanded) {
                ReturnTextField(
                    label = "প্রত্যয়ন অনুচ্ছেদ",
                    value = r.attestationText,
                    onValueChange = { onUpdateReport(r.copy(attestationText = it)) },
                    singleLine = false,
                    suggestions = mergeMinSuggestions(
                        listOf(DEFAULT_MONTHLY_RETURN_ATTESTATION),
                        listOf(
                            "১ । এই মাসিক বিবরণী বিদ্যালয়ের মূল হাজিরা ও রেজিস্টার অনুযায়ী প্রস্তুত করা হয়েছে ।\n২ । যাবতীয় তথ্য সম্পূর্ণ সত্য ।",
                            "১ । বিবরণীর সকল তথ্য যাচাইপূর্বক দাখিল করা হলো ।"
                        )
                    )
                )
            } else {
                Text(
                    text = r.attestationText.ifBlank { "প্রত্যয়ন বক্তব্য লিখতে ডান পাশে চাপুন" },
                    fontSize = 10.5.sp,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Hidden subtle footer trigger (long-press or 5 quick taps -> 3-step full reset)
        var versionTapCount by remember { mutableIntStateOf(0) }
        var lastVersionTapMs by remember { mutableLongStateOf(0L) }
        Text(
            text = "মাসিক রিটার্ন ফরম্যাট · সংস্করণ ৪.০",
            fontSize = 9.5.sp,
            color = SlateMuted.copy(alpha = 0.55f),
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
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            color = SlateBg,
            border = BorderStroke(1.dp, SlateOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label, fontSize = 8.5.sp, color = SlateMuted, maxLines = 1)
                    Text(
                        text = valueText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                val isSel = id == selectedId
                DropdownMenuItem(
                    text = {
                        Text(
                            text = name,
                            fontFamily = resolveFamily(id),
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) TealDark else SlateText,
                            fontSize = 13.sp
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

private fun roundPt(value: Float, minPt: Float, maxPt: Float): Float =
    ((value.coerceIn(minPt, maxPt) * 10f).roundToInt() / 10f)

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
    onChange: (Int) -> Unit
) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = SlateText,
                modifier = Modifier.weight(1f)
            )
            CompactPillStepper(
                valueLabel = bn(value.toString()),
                canDecrement = value > minVal,
                canIncrement = value < maxVal,
                onDecrement = { onChange((value - 1).coerceIn(minVal, maxVal)) },
                onIncrement = { onChange((value + 1).coerceIn(minVal, maxVal)) }
            )
        }
    }
}

@Composable
private fun SingleFontSizeRow(
    label: String,
    value: Float,
    minPt: Float,
    maxPt: Float,
    onChange: (Float) -> Unit
) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = SlateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            FontSizeStepper(
                value = value,
                minPt = minPt,
                maxPt = maxPt,
                onChange = onChange
            )
        }
    }
}

@Composable
private fun TableFontPairCard(
    title: String,
    cfg: ReturnTableFontConfig,
    onChange: (ReturnTableFontConfig) -> Unit
) {
    Surface(
        color = SlateBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TealDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("হেডার", fontSize = 9.5.sp, color = SlateMuted)
                    FontSizeStepper(
                        value = cfg.headerPt,
                        minPt = 4.5f,
                        maxPt = 16.0f,
                        onChange = { onChange(cfg.copy(headerPt = it)) }
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("তথ্য", fontSize = 9.5.sp, color = SlateMuted)
                    FontSizeStepper(
                        value = cfg.bodyPt,
                        minPt = 4.5f,
                        maxPt = 16.0f,
                        onChange = { onChange(cfg.copy(bodyPt = it)) }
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
    onChange: (Float) -> Unit
) {
    CompactPillStepper(
        valueLabel = formatPtLabel(value),
        canDecrement = value > minPt + 0.05f,
        canIncrement = value < maxPt - 0.05f,
        onDecrement = { onChange(roundPt(value - 0.2f, minPt, maxPt)) },
        onIncrement = { onChange(roundPt(value + 0.2f, minPt, maxPt)) }
    )
}

@Composable
private fun CompactPillStepper(
    valueLabel: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = onDecrement,
                enabled = canDecrement,
                color = if (canDecrement) TealSoft.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp),
                modifier = Modifier.defaultMinSize(minWidth = 26.dp, minHeight = 28.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 3.dp)) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = "কমান",
                        tint = if (canDecrement) TealDark else SlateMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = valueLabel,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SlateText,
                modifier = Modifier.padding(horizontal = 5.dp)
            )
            Surface(
                onClick = onIncrement,
                enabled = canIncrement,
                color = if (canIncrement) TealSoft.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp),
                modifier = Modifier.defaultMinSize(minWidth = 26.dp, minHeight = 28.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 3.dp)) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "বাড়ান",
                        tint = if (canIncrement) TealDark else SlateMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

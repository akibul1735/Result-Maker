@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.MonthlyReturnFontSizeSettings
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.ReturnTableFontConfig
import com.kgps.result.bn
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ReturnSectionCard("বিদ্যালয় ও ঠিকানা (এই রিটার্নে স্বতন্ত্রভাবে সংরক্ষিত)") {
            ReturnTextField("বিদ্যালয়ের নাম", m.schoolName, { v -> setMeta { it.copy(schoolName = v) } })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("গ্রাম", m.village, { v -> setMeta { it.copy(village = v) } }, Modifier.weight(1f))
                ReturnTextField("ডাকঘর", m.postOffice, { v -> setMeta { it.copy(postOffice = v) } }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("ইউনিয়ন/ পৌরসভা", m.unionOrPourashava, { v -> setMeta { it.copy(unionOrPourashava = v) } }, Modifier.weight(1.4f))
                ReturnTextField("ওয়ার্ড নং", m.wardNo, { v -> setMeta { it.copy(wardNo = v) } }, Modifier.weight(0.7f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("উপজেলা", m.upazila, { v -> setMeta { it.copy(upazila = v) } }, Modifier.weight(1f))
                ReturnTextField("জেলা", m.district, { v -> setMeta { it.copy(district = v) } }, Modifier.weight(1f))
            }
            ReturnTextField("বিদ্যালয়ের ই-মেইল", m.email, { v -> setMeta { it.copy(email = v) } })
        }

        ReturnSectionCard("কোড, স্থাপন ও গ্রেড") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("স্থাপিত", m.establishedYear, { v -> setMeta { it.copy(establishedYear = v) } }, Modifier.weight(1f), placeholder = "১৯৭৩ খ্রি.")
                ReturnTextField("বিদ্যালয়ের গ্রেড", m.schoolGrade, { v -> setMeta { it.copy(schoolGrade = v) } }, Modifier.weight(1f), placeholder = "\"এ\"")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("EMIS কোড", m.emisCode, { v -> setMeta { it.copy(emisCode = v) } }, Modifier.weight(1f))
                ReturnTextField("বিদ্যালয়ের কোড", m.schoolCode, { v -> setMeta { it.copy(schoolCode = v) } }, Modifier.weight(1f))
            }
            ReturnTextField("নির্মাণ সন", m.constructionYears, { v -> setMeta { it.copy(constructionYears = v) } }, placeholder = "১৯৯১, ২০০১, ২০০৯ খ্রি.")
            ReturnTextField("পুনঃনির্মাণ সন", m.reconstructionYears, { v -> setMeta { it.copy(reconstructionYears = v) } })
        }

        ReturnSectionCard("ব্যাংক হিসাব নম্বরসমূহ") {
            ReturnTextField("স্লিপ হিসাব নম্বর", m.slipAccountNo, { v -> setMeta { it.copy(slipAccountNo = v) } })
            ReturnTextField("বিদ্যালয়ের হিসাব নম্বর", m.schoolAccountNo, { v -> setMeta { it.copy(schoolAccountNo = v) } })
            ReturnTextField("প্রধান শিক্ষকের হিসাব নম্বর", m.headTeacherAccountNo, { v -> setMeta { it.copy(headTeacherAccountNo = v) } })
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ReturnSectionCard("ক্লাস্টার ও কর্মকর্তা") {
            ReturnTextField("ক্লাস্টার", m.cluster, { v -> setMeta { it.copy(cluster = v) } })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("UAPEO নাম", m.uapeoName, { v -> setMeta { it.copy(uapeoName = v) } }, Modifier.weight(1.2f))
                ReturnTextField("মোবাইল", m.uapeoMobile, { v -> setMeta { it.copy(uapeoMobile = v) } }, Modifier.weight(1f))
            }
        }

        ReturnSectionCard("SMC, স্টাফ সভা ও পরিদর্শন") {
            ReturnTextField("SMC অনুমোদনের তারিখ", m.smcApprovalDate, { v -> setMeta { it.copy(smcApprovalDate = v) } }, placeholder = "২৪/০৯/২০২৪ খ্রি.")
            ReturnTextField("SMC শেষ সভার তারিখ", m.smcLastMeetingDate, { v -> setMeta { it.copy(smcLastMeetingDate = v) } })
            ReturnTextField("স্টাফ শেষ সভার তারিখ", m.staffLastMeetingDate, { v -> setMeta { it.copy(staffLastMeetingDate = v) } })
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("শেষ পরিদর্শন", m.lastInspectionDate, { v -> setMeta { it.copy(lastInspectionDate = v) } }, Modifier.weight(1f))
                ReturnTextField("পদবী", m.inspectorDesignation, { v -> setMeta { it.copy(inspectorDesignation = v) } }, Modifier.weight(1f))
            }
            ReturnTextField("পরিদর্শক", m.inspectorName, { v -> setMeta { it.copy(inspectorName = v) } })
        }

        ReturnSectionCard("বৃত্তি পরীক্ষা ও ফলাফল") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("ডি আর ভুক্ত", sc.drCount, { v -> setMeta { it.copy(scholarship = sc.copy(drCount = v)) } }, Modifier.weight(1f))
                ReturnTextField("অংশগ্রহণ", sc.appearedCount, { v -> setMeta { it.copy(scholarship = sc.copy(appearedCount = v)) } }, Modifier.weight(1f))
                ReturnTextField("পাশ", sc.passedCount, { v -> setMeta { it.copy(scholarship = sc.copy(passedCount = v)) } }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("ট্যালেন্ট", sc.talentCount, { v -> setMeta { it.copy(scholarship = sc.copy(talentCount = v)) } }, Modifier.weight(1f))
                ReturnTextField("সাধারণ", sc.generalCount, { v -> setMeta { it.copy(scholarship = sc.copy(generalCount = v)) } }, Modifier.weight(1f))
                ReturnTextField("সম্পূরক", sc.supplementaryCount, { v -> setMeta { it.copy(scholarship = sc.copy(supplementaryCount = v)) } }, Modifier.weight(1f))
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("৩৯টি আইটেমের মধ্যে খুঁজুন...", fontSize = 12.5.sp) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        ReturnSectionCard(
            title = "বিদ্যালয়ের তথ্যাবলী (${bn(filtered.size.toString())} টি)",
            subtitle = "ডান পাশের কলামের সাল/সংখ্যা/সচল/অচল/আছে/নাই লিখুন"
        ) {
            filtered.forEach { item ->
                val isLastLeader = item.key == "cub_scouts_leaders"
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
                        singleLine = !isLastLeader
                    )
                    if (item.key in binaryKeys) {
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ReturnSectionCard("জমি সংক্রান্ত তথ্য") {
            ReturnTextField("জমির পরিমাণ", m.landAmount, { v -> setMeta { it.copy(landAmount = v) } }, placeholder = "৩৩ শতক")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReturnTextField("দলিল নং", m.deedNo, { v -> setMeta { it.copy(deedNo = v) } }, Modifier.weight(1f))
                ReturnTextField("খতিয়ান নং", m.khatianNo, { v -> setMeta { it.copy(khatianNo = v) } }, Modifier.weight(1f))
            }
            ReturnTextField("দাগ নং", m.dagNo, { v -> setMeta { it.copy(dagNo = v) } })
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReturnTextField("ছাত্র হার", d.dropoutRateBoys, { v -> setD { it.copy(dropoutRateBoys = v) } }, Modifier.weight(1f), placeholder = "-")
            ReturnTextField("ছাত্রী হার", d.dropoutRateGirls, { v -> setD { it.copy(dropoutRateGirls = v) } }, Modifier.weight(1f), placeholder = "-")
            ReturnTextField("মোট হার", d.dropoutRateTotal, { v -> setD { it.copy(dropoutRateTotal = v) } }, Modifier.weight(1f), placeholder = "-")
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField("সম্পূর্ণকারী", sub.completed, { v -> updateSub { it.copy(completed = v) } }, Modifier.weight(1f))
                                ReturnTextField("উত্তম", sub.good, { v -> updateSub { it.copy(good = v) } }, Modifier.weight(1f))
                                ReturnTextField("চলতিমান", sub.average, { v -> updateSub { it.copy(average = v) } }, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReturnTextField("চলতিমানের নিচে", sub.belowAverage, { v -> updateSub { it.copy(belowAverage = v) } }, Modifier.weight(1f))
                                ReturnTextField("বহির্ভূত", sub.excluded, { v -> updateSub { it.copy(excluded = v) } }, Modifier.weight(1f))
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
    onUpdateReport: (MonthlyReturnReport) -> Unit
) {
    val r = resolved.report
    val m = r.meta

    val fs = m.fontSizes
    fun updateFs(transform: (MonthlyReturnFontSizeSettings) -> MonthlyReturnFontSizeSettings) {
        onUpdateReport(r.copy(meta = m.copy(fontSizes = transform(fs))))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ReturnSectionCard("শিক্ষক কলাম সেটিংস") {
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
                        Text("ফাঁকা শিক্ষক কলাম/সারি বাদ দিন", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = SlateText)
                        Text("চালু থাকলে অতিরিক্ত ফাঁকা স্লট দেখাবে না", fontSize = 11.sp, color = SlateMuted)
                    }
                    Switch(
                        checked = m.trimEmptyTeacherSlots,
                        onCheckedChange = { onUpdateReport(r.copy(meta = m.copy(trimEmptyTeacherSlots = it))) }
                    )
                }
            }

            if (!m.trimEmptyTeacherSlots) {
                ReturnIntField(
                    label = "ন্যূনতম শিক্ষক স্লট সংখ্যা (ডিফল্ট ৭)",
                    value = m.minTeacherSlots,
                    onValueChange = { onUpdateReport(r.copy(meta = m.copy(minTeacherSlots = it.coerceIn(1, 20)))) },
                    allowEmptyZero = false
                )
            }
        }

        ReturnSectionCard("প্রত্যয়ন বক্তব্য (২য় পাতার নিচে ডানে)") {
            ReturnTextField(
                label = "প্রত্যয়ন অনুচ্ছেদ",
                value = r.attestationText,
                onValueChange = { onUpdateReport(r.copy(attestationText = it)) },
                singleLine = false
            )
        }

        ReturnSectionCard("PDF ফন্ট পছন্দ") {
            Text("বাংলা PDF ফন্ট", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BENGALI_PDF_FONT_LIST.forEach { f ->
                    FilterChip(
                        selected = m.bnFontId == f.id,
                        onClick = { onUpdateReport(r.copy(meta = m.copy(bnFontId = f.id))) },
                        label = { Text(f.labelBn.substringBefore(" ("), fontSize = 11.sp) }
                    )
                }
            }
            HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))
            Text("ইংরেজি PDF ফন্ট", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ENGLISH_PDF_FONT_LIST.forEach { f ->
                    FilterChip(
                        selected = m.enFontId == f.id,
                        onClick = { onUpdateReport(r.copy(meta = m.copy(enFontId = f.id))) },
                        label = { Text(f.labelBn.substringBefore(" ("), fontSize = 11.sp) }
                    )
                }
            }
        }

        ReturnSectionCard("প্রতি টেবিল ভেদে ফন্ট সাইজ (হেডার ও তথ্যাবলী)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "প্রতিটি টেবিলের হেডার এবং ভেতরের তথ্যের ফন্ট সাইজ আলাদাভাবে পরিবর্তন করা যাবে।",
                    fontSize = 11.sp,
                    color = SlateMuted,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { onUpdateReport(r.copy(meta = m.copy(fontSizes = MonthlyReturnFontSizeSettings()))) },
                    modifier = Modifier.testTag("reset_return_font_sizes_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "ডিফল্ট ফন্ট সাইজ রিসেট")
                    Spacer(Modifier.width(4.dp))
                    Text("ডিফল্ট", fontSize = 11.5.sp)
                }
            }

            SingleFontSizeRow(
                label = "উপরের শিরোনাম (উপজেলা অফিস)",
                value = fs.topHeaderTitlePt,
                minPt = 7.0f,
                maxPt = 14.0f,
                onChange = { v -> updateFs { it.copy(topHeaderTitlePt = v) } }
            )
            SingleFontSizeRow(
                label = "বিদ্যালয়ের নাম (মূল শিরোনাম)",
                value = fs.topSchoolNamePt,
                minPt = 9.0f,
                maxPt = 17.0f,
                onChange = { v -> updateFs { it.copy(topSchoolNamePt = v) } }
            )
            SingleFontSizeRow(
                label = "ঠিকানা সারি (গ্রাম..ই-মেইল)",
                value = fs.addressStripPt,
                minPt = 5.0f,
                maxPt = 10.5f,
                onChange = { v -> updateFs { it.copy(addressStripPt = v) } }
            )

            TableFontPairCard(
                title = "১. সাধারণ তথ্য বক্স (পৃষ্ঠা ১ উপরে)",
                cfg = fs.upperMeta,
                onChange = { c -> updateFs { it.copy(upperMeta = c) } }
            )
            TableFontPairCard(
                title = "২. শিক্ষক তথ্য টেবিল",
                cfg = fs.teacherTable,
                onChange = { c -> updateFs { it.copy(teacherTable = c) } }
            )
            TableFontPairCard(
                title = "৩. বিদ্যালয়ের তথ্যাবলী (ডান পাশ)",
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
                maxPt = 10.5f,
                onChange = { v -> updateFs { it.copy(footerAndAttestationPt = v) } }
            )
        }
    }
}

private fun roundPt(value: Float, minPt: Float, maxPt: Float): Float =
    ((value.coerceIn(minPt, maxPt) * 10f).roundToInt() / 10f)

private fun formatPtLabel(value: Float): String {
    val tenth = (value * 10f).roundToInt()
    return "${tenth / 10}.${tenth % 10} pt"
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
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SlateText,
                modifier = Modifier.weight(1f)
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
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("হেডার", fontSize = 11.5.sp, color = SlateMuted)
                FontSizeStepper(
                    value = cfg.headerPt,
                    minPt = 4.5f,
                    maxPt = 12.0f,
                    onChange = { onChange(cfg.copy(headerPt = it)) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("তথ্যাবলী", fontSize = 11.5.sp, color = SlateMuted)
                FontSizeStepper(
                    value = cfg.bodyPt,
                    minPt = 4.5f,
                    maxPt = 12.0f,
                    onChange = { onChange(cfg.copy(bodyPt = it)) }
                )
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = { onChange(roundPt(value - 0.2f, minPt, maxPt)) },
            enabled = value > minPt + 0.05f
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "ফন্ট ছোট করুন")
        }
        Text(
            formatPtLabel(value),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = SlateText
        )
        IconButton(
            onClick = { onChange(roundPt(value + 0.2f, minPt, maxPt)) },
            enabled = value < maxPt - 0.05f
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "ফন্ট বড় করুন")
        }
    }
}

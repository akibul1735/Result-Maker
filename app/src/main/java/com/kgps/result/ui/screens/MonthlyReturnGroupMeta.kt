@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.kgps.result.ResolvedMonthlyReturn
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.pad2Bn
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

/**
 * Universal edit mode state for Monthly Return panels.
 * When false, data fields and controls are locked until the user taps the floating Edit button.
 */
val LocalReturnEditMode = compositionLocalOf { true }
val LocalOnLockedEditAttempt = compositionLocalOf<(() -> Unit)?> { null }
val LocalReturnEnglishIds = compositionLocalOf<Set<String>> { emptySet() }
val LocalOnToggleReturnEnglishId = compositionLocalOf<((String) -> Unit)?> { null }

enum class MonthlyReturnGroupId(
    val titleBn: String,
    val subtitleHint: String,
    val icon: ImageVector,
    val tint: Color,
    val keywords: String
) {
    THIS_MONTH(
        titleBn = "এ মাসের তথ্য",
        subtitleHint = "মাস, সাল, কার্যদিবস ও পাঠদিবস",
        icon = Icons.Rounded.CalendarMonth,
        tint = TealPrimary,
        keywords = "মাস সাল কার্যদিবস পাঠদিবস কর্মদিবস দূরত্ব বিদ্যালয় নং"
    ),
    HOLIDAY_LEAVE(
        titleBn = "ছুটির হিসাব",
        subtitleHint = "সাপ্তাহিক (শুক্র-শনি), সরকারি ও ব্যক্তিগত ছুটি",
        icon = Icons.Rounded.EventBusy,
        tint = AmberNotice,
        keywords = "ছুটি সাপ্তাহিক শুক্র শনি সরকারি নৈমিত্তিক ব্যক্তিগত ক্যালেন্ডার"
    ),
    TEACHER_ATTENDANCE_11_10(
        titleBn = "শিক্ষক হাজিরা (১১–১০ তারিখ)",
        subtitleHint = "১১ থেকে পরের মাসের ১০ তারিখ পর্যন্ত আগমন ও প্রস্থান",
        icon = Icons.Rounded.HowToReg,
        tint = EmeraldGrade,
        keywords = "হাজিরা উপস্থিতি আগমন প্রস্থান ১১ ১০ শিক্ষক স্বাক্ষর সময়সূচি"
    ),
    TEACHERS_INFO(
        titleBn = "শিক্ষকের তথ্য",
        subtitleHint = "শিক্ষক তালিকা, পদবী, যোগদান, ব্যাংক, বেতন ও নৈমিত্তিক ছুটি",
        icon = Icons.Rounded.Badge,
        tint = Color(0xFF0369A1),
        keywords = "শিক্ষক নাম পদবী মোবাইল ব্যাংক জন্ম যোগদান বেতন প্রশিক্ষণ শূন্যপদ অনুমোদিত"
    ),
    STUDENTS_COUNT(
        titleBn = "শিক্ষার্থীর সংখ্যা",
        subtitleHint = "শ্রেণিভিত্তিক ছাত্র, ছাত্রী, হিন্দু ও বিশেষ চাহিদাসম্পন্ন সংখ্যা",
        icon = Icons.Rounded.Groups,
        tint = TealDark,
        keywords = "ছাত্র ছাত্রী শিক্ষার্থী সংখ্যা হিন্দু বিশেষ চাহিদা শ্রেণি"
    ),
    STUDENTS_ATTENDANCE(
        titleBn = "শিক্ষার্থীর উপস্থিতি",
        subtitleHint = "শ্রেণিভিত্তিক মাসিক হাজিরা, গড় উপস্থিতি ও শতকরা হার",
        icon = Icons.Rounded.EventAvailable,
        tint = EmeraldGrade,
        keywords = "ছাত্র ছাত্রী শিক্ষার্থী উপস্থিতি গড় হাজিরা হার শতাংশ পাঠদিবস"
    ),
    SCHOOL_PROFILE(
        titleBn = "বিদ্যালয়ের পরিচয় ও ব্যাংক",
        subtitleHint = "ঠিকানা, EMIS, কোড, গ্রেড, স্থাপিত সন ও হিসাব নম্বর",
        icon = Icons.Rounded.AccountBalance,
        tint = Color(0xFF4338CA),
        keywords = "গ্রাম ডাকঘর ইউনিয়ন ওয়ার্ড উপজেলা জেলা ইমেইল EMIS কোড গ্রেড স্থাপিত নির্মাণ স্লিপ হিসাব"
    ),
    OFFICERS_INSPECTION(
        titleBn = "কর্তা/পরিদর্শক, সভা ও বৃত্তি",
        subtitleHint = "ক্লাস্টার, UAPEO, SMC/স্টাফ সভা, পরিদর্শন ও বৃত্তি ফলাফল",
        icon = Icons.Rounded.SupervisorAccount,
        tint = Color(0xFF0F766E),
        keywords = "ক্লাস্টার UAPEO কর্মকর্তা পরিদর্শক পরিদর্শন SMC স্টাফ সভা বৃত্তি ট্যালেন্ট"
    ),
    SCHOOL_FACILITIES(
        titleBn = "বিদ্যালয়ের তথ্যাবলী (৩৯টি বিবরণ)",
        subtitleHint = "ভবন, কক্ষ, বেঞ্চ, ল্যাপটপ, ওয়াশব্লক, কাব, সমাবেশ ও অন্যান্য",
        icon = Icons.Rounded.School,
        tint = Color(0xFF0E7490),
        keywords = "জাতীয়করণ ভবন কক্ষ বেঞ্চ টেবিল চেয়ার আলমারি মাল্টিমিডিয়া ল্যাপটপ টয়লেট ফ্যান শহীদ মিনার কাব স্কাউট সমাবেশ পিটিএ"
    ),
    LAND_TREE_TUBEWELL(
        titleBn = "জমি, বৃক্ষ ও নলকূপ",
        subtitleHint = "দলিল/খতিয়ান/দাগ/নামজারী, ফলজ-বনজ-ঔষধি বৃক্ষ ও নলকূপ",
        icon = Icons.Rounded.Park,
        tint = Color(0xFF15803D),
        keywords = "জমি দলিল খতিয়ান দাগ নামজারী বৃক্ষ গাছ ফলজ বনজ ঔষধি নলকূপ সাবমার্সিবল"
    ),
    SURVEY_INFO(
        titleBn = "জরিপ তথ্য",
        subtitleHint = "৪+ থেকে ১০+ বয়সভিত্তিক শিশু জরিপ ও ভর্তি তথ্য",
        icon = Icons.Rounded.FactCheck,
        tint = Color(0xFF7C3AED),
        keywords = "জরিপ শিশু বয়স ৪+ ৫+ ভর্তি অভর্তি ঝরে আগত"
    ),
    DROPOUT_INFO(
        titleBn = "ঝরে পড়ার তথ্য",
        subtitleHint = "৫ বছর আগে ১ম শ্রেণিতে ভর্তি, পুনরাবৃত্তি ও ঝরে পড়ার হার",
        icon = Icons.Rounded.PersonOff,
        tint = RoseDanger,
        keywords = "ঝরে পড়া পুনরাবৃত্তি গমনকৃত হার ৫ বছর"
    ),
    READING_FLUENCY(
        titleBn = "পঠন দক্ষতা সংক্রান্ত তথ্য",
        subtitleHint = "১ম–৫ম শ্রেণির বাংলা ও ইংরেজি পঠন দক্ষতা",
        icon = Icons.Rounded.MenuBook,
        tint = Color(0xFFB45309),
        keywords = "পঠন দক্ষতা সাবলীল সহায়তা পড়তে পারে না বাংলা ইংরেজি"
    ),
    LAST_FINAL_EXAM(
        titleBn = "গত চূড়ান্ত মূল্যায়নের ফলাফল",
        subtitleHint = "প্রাক ৪+ থেকে ৫ম শ্রেণির ভর্তিকৃত, অংশগ্রহণ, উত্তীর্ণ ও অনুত্তীর্ণ",
        icon = Icons.Rounded.Assessment,
        tint = Color(0xFF047857),
        keywords = "চূড়ান্ত মূল্যায়ন পরীক্ষা ফলাফল উত্তীর্ণ অনুত্তীর্ণ ছাত্রী"
    ),
    BASELINE_SURVEY(
        titleBn = "বেস লাইন সার্ভে বিবরণী",
        subtitleHint = "৩য়–৫ম শ্রেণির বাংলা, গণিত ও ইংরেজি বেসলাইন বিবরণী",
        icon = Icons.Rounded.QueryStats,
        tint = Color(0xFF1D4ED8),
        keywords = "বেসলাইন বেস লাইন সার্ভে উত্তম চলতিমান বহির্ভূত বাংলা গণিত ইংরেজি"
    ),
    MISC_SETTINGS(
        titleBn = "বিবিধ, প্রত্যয়ন ও PDF সেটিংস",
        subtitleHint = "প্রত্যয়ন বক্তব্য, ফাঁকা শিক্ষক কলাম, সময়সূচি ও PDF ফন্ট",
        icon = Icons.Rounded.Tune,
        tint = SlateMuted,
        keywords = "বিবিধ প্রত্যয়ন ফন্ট সময়সূচি ফাঁকা কলাম সেটিংস"
    );

    fun liveSummaryBn(resolved: ResolvedMonthlyReturn): String {
        val r = resolved.report
        val m = r.meta
        return when (this) {
            THIS_MONTH -> "${r.monthTitleBn} · কার্যদিবস ${pad2Bn(resolved.workingDayStats.effectiveWorkingDays)} · পাঠদিবস ${pad2Bn(resolved.workingDayStats.effectiveTeachingDays)}"
            HOLIDAY_LEAVE -> "শুক্র-শনি ${pad2Bn(resolved.workingDayStats.weeklyHolidayDays)} দিন · সরকারি ছুটি ${pad2Bn(resolved.workingDayStats.totalGovtHolidayDays)} দিন"
            TEACHER_ATTENDANCE_11_10 -> "${resolved.cycleStartDateBn} – ${resolved.cycleEndDateBn} (${bn(resolved.displayTeacherSlots.toString())} স্লট)"
            TEACHERS_INFO -> "কর্মরত ${pad2Bn(r.teachers.size)}/${pad2Bn(m.sanctionedTeacherPosts)} জন · মোট CL ${pad2Bn(resolved.teacherSummaries.sumOf { it.casualLeaveCurrentMonth })} দিন"
            STUDENTS_COUNT -> "মোট ${bn(resolved.studentGrandTotal.total.toString())} জন (ছাত্র ${bn(resolved.studentGrandTotal.boys.toString())} · ছাত্রী ${bn(resolved.studentGrandTotal.girls.toString())})"
            STUDENTS_ATTENDANCE -> "গড় উপস্থিতি ${bn(resolved.studentGrandTotal.avgTotal.toString())} জন (${resolved.studentGrandTotal.rateTotalPct?.let { "${bn(it.toString())}%" } ?: "—"})"
            SCHOOL_PROFILE -> m.schoolName.ifBlank { "বিদ্যালয়ের নাম দিন" }
            OFFICERS_INSPECTION -> if (m.uapeoName.isNotBlank()) "UAPEO: ${m.uapeoName}" else "পরিদর্শন ও সভার তথ্য"
            SCHOOL_FACILITIES -> {
                val filled = m.schoolInfoItems.count { it.value.isNotBlank() }
                "পূরণকৃত ${bn(filled.toString())}/${bn(m.schoolInfoItems.size.toString())} টি আইটেম"
            }
            LAND_TREE_TUBEWELL -> "জমি ${m.landAmount.ifBlank { "—" }} · বৃক্ষ ${bn((m.treesFruit + m.treesTimber + m.treesMedicinal + m.treesOrnamental).toString())} · নলকূপ ${bn((m.tubewellWorking + m.tubewellBroken + m.tubewellDeepSafe + m.tubewellSubmersible).toString())}"
            SURVEY_INFO -> "মোট জরিপকৃত শিশু: ${bn(r.surveyRows.sumOf { it.surveyedBoys + it.surveyedGirls }.toString())} জন"
            DROPOUT_INFO -> "১ম শ্রেণিতে ৫ বছর আগে: ${bn((r.dropoutSummary.enrolled5YearsAgoBoys + r.dropoutSummary.enrolled5YearsAgoGirls).toString())} জন"
            READING_FLUENCY -> "মোট মূল্যায়িত: ${bn(r.readingRows.sumOf { it.studentCount }.toString())} জন"
            LAST_FINAL_EXAM -> "উত্তীর্ণ: ${bn(r.lastExamRows.sumOf { it.passedTotal }.toString())} / অংশগ্রহণ ${bn(r.lastExamRows.sumOf { it.appearedTotal }.toString())}"
            BASELINE_SURVEY -> "৩য়–৫ম শ্রেণি (${bn(r.baselineRows.sumOf { it.admittedCount }.toString())} জন)"
            MISC_SETTINGS -> if (m.trimEmptyTeacherSlots) "ফাঁকা শিক্ষক স্লট লুকানো" else "ন্যূনতম ${bn(m.minTeacherSlots.toString())} শিক্ষক স্লট"
        }
    }

    fun pdfMaskShortLabelBn(): String = when (this) {
        THIS_MONTH -> "মাস, বিদ্যালয় নং, দূরত্ব ও কার্য/পাঠদিবস"
        HOLIDAY_LEAVE -> "শিক্ষকের CL সংখ্যা (১ম পাতা)"
        TEACHER_ATTENDANCE_11_10 -> "দৈনিক আগমন-প্রস্থান ও ছুটি"
        TEACHERS_INFO -> "শিক্ষক পদসংখ্যা ও ১৬ কলামের তথ্য"
        STUDENTS_COUNT -> "ছাত্র-ছাত্রী, হিন্দু ও বিশেষ চাহিদা সংখ্যা"
        STUDENTS_ATTENDANCE -> "মাসিক হাজিরা, গড় উপস্থিতি ও হার"
        SCHOOL_PROFILE -> "বিদ্যালয়ের নাম, ঠিকানা, কোড ও ব্যাংক"
        OFFICERS_INSPECTION -> "কর্মকর্তা, পরিদর্শন, সভা ও বৃত্তি"
        SCHOOL_FACILITIES -> "৩৯টি তথ্যাবলীর ডান কলামের মান"
        LAND_TREE_TUBEWELL -> "জমি, বৃক্ষ ও নলকূপের পরিমাণ/সংখ্যা"
        SURVEY_INFO -> "৪+–১০+ শিশু জরিপ ও ভর্তির সংখ্যা"
        DROPOUT_INFO -> "ঝরে পড়ার সংখ্যা ও শতকরা হার"
        READING_FLUENCY -> "বাংলা ও ইংরেজি পঠন দক্ষতার সংখ্যা"
        LAST_FINAL_EXAM -> "গত চূড়ান্ত মূল্যায়নের সংখ্যা"
        BASELINE_SURVEY -> "বেসলাইন সার্ভের সংখ্যা (শুধু ছক থাকবে)"
        MISC_SETTINGS -> "২য় পাতার প্রত্যয়ন বক্তব্য"
    }

    fun pdfMaskDescriptionBn(): String = when (this) {
        THIS_MONTH -> "ছক ও শিরোনাম থাকবে; মাস, বিদ্যালয় নং, দূরত্ব এবং কার্য ও পাঠদিবসের সংখ্যা হাইড থাকবে।"
        HOLIDAY_LEAVE -> "শিক্ষক সারির ছক থাকবে; ১ম পাতায় চলতি মাস ও এ পর্যন্ত CL সংখ্যা হাইড থাকবে।"
        TEACHER_ATTENDANCE_11_10 -> "১১–১০ তারিখের হাজিরা ছক ও তারিখ থাকবে; আগমন-প্রস্থান ও ছুটির ঘর ফাঁকা থাকবে।"
        TEACHERS_INFO -> "ক্রমিক ও কলাম শিরোনাম থাকবে; অনুমোদিত/শূন্যপদ এবং শিক্ষকদের সব তথ্য হাইড থাকবে।"
        STUDENTS_COUNT -> "শ্রেণি ও মোট সারি থাকবে; ছাত্র, ছাত্রী, হিন্দু ও বিশেষ চাহিদার সংখ্যা হাইড থাকবে।"
        STUDENTS_ATTENDANCE -> "শ্রেণি ও মোট সারি থাকবে; মাসিক হাজিরা, গড় উপস্থিতি ও হার হাইড থাকবে।"
        SCHOOL_PROFILE -> "শিরোনাম ও ডট লাইন থাকবে; বিদ্যালয়ের নাম, ঠিকানা, কোড ও ব্যাংক তথ্য হাইড থাকবে।"
        OFFICERS_INSPECTION -> "কর্মকর্তা ও বৃত্তির ছক থাকবে; নাম, তারিখ ও সংখ্যার মান হাইড থাকবে।"
        SCHOOL_FACILITIES -> "৩৯টি ক্রমিক ও বিবরণের বাম কলাম থাকবে; ডান পাশের মান/সংখ্যা হাইড থাকবে।"
        LAND_TREE_TUBEWELL -> "জমি, বৃক্ষ ও নলকূপের ছক থাকবে; সকল পরিমাণ ও সংখ্যা হাইড থাকবে।"
        SURVEY_INFO -> "৪+–১০+ বয়স ও মোট সারি থাকবে; জরিপ ও ভর্তির সকল সংখ্যা হাইড থাকবে।"
        DROPOUT_INFO -> "ঝরে পড়ার বিবরণের ছক থাকবে; শিক্ষার্থী সংখ্যা ও শতকরা হার হাইড থাকবে।"
        READING_FLUENCY -> "১ম–৫ম শ্রেণি ও মোট সারি থাকবে; পঠন দক্ষতার সব সংখ্যা হাইড থাকবে।"
        LAST_FINAL_EXAM -> "শ্রেণির সারি ও মোট সারি থাকবে; ভর্তিকৃত, অংশগ্রহণ ও উত্তীর্ণ সংখ্যা হাইড থাকবে।"
        BASELINE_SURVEY -> "৩য়–৫ম শ্রেণি ও বাংলা/গণিত/ইংরেজি বিষয় থাকবে; সব সংখ্যা হাইড থাকবে (শুধু ছক)।"
        MISC_SETTINGS -> "স্বাক্ষর ও প্রত্যয়নের ছক থাকবে; প্রত্যয়ন বক্তব্যের লেখা হাইড থাকবে।"
    }
}

@Composable
fun ReturnSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    defaultExpanded: Boolean = false,
    forceExpanded: Boolean = false,
    accentTint: Color = TealPrimary,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var expandedState by remember { mutableStateOf(defaultExpanded) }
    val isExpanded = if (!collapsible) true else (forceExpanded || expandedState)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (collapsible && isExpanded) accentTint.copy(alpha = 0.45f) else SlateOutline
        ),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 1.5.dp else 0.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val headerMod = if (collapsible) {
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { expandedState = !expandedState }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 4.dp)
            }
            Row(
                modifier = headerMod,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (collapsible && isExpanded) TealDark else SlateText
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = SlateMuted
                        )
                    }
                }
                if (trailing != null || collapsible) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (trailing != null) {
                            trailing()
                        }
                        if (collapsible) {
                            Surface(
                                color = if (isExpanded) accentTint.copy(alpha = 0.12f) else SlateBg,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (isExpanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                                    tint = if (isExpanded) accentTint else SlateMuted,
                                    modifier = Modifier.padding(4.dp).size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content
                )
            }
        }
    }
}

fun mergeMinSuggestions(
    primary: List<String>,
    fallbacks: List<String>,
    minCount: Int = 3
): List<String> {
    val seen = linkedSetOf<String>()
    primary.forEach { raw ->
        val clean = raw.trim()
        if (clean.isNotEmpty()) seen.add(clean)
    }
    fallbacks.forEach { raw ->
        val clean = raw.trim()
        if (clean.isNotEmpty()) seen.add(clean)
    }
    val out = seen.toMutableList()
    var idx = 0
    while (out.size < minCount && idx < fallbacks.size) {
        val cand = fallbacks[idx].trim()
        if (cand.isNotEmpty() && cand !in out) out.add(cand)
        idx++
    }
    return out
}

fun mergeCommaSuggestion(current: String, token: String, separator: String = ", "): String {
    val cleanToken = token.trim()
    if (cleanToken.isEmpty()) return current
    val existingTokens = current.split(",", "\n")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (existingTokens.any { it.equals(cleanToken, ignoreCase = true) }) {
        return current
    }
    val base = current.trim().trimEnd(',')
    return if (base.isEmpty()) cleanToken else "$base$separator$cleanToken"
}

@Composable
private fun ReturnFieldScriptPill(
    scriptKey: String,
    parentScriptKeys: List<String>,
    isFieldActive: Boolean,
    enabled: Boolean,
    onLockedAttempt: (() -> Unit)?
) {
    val englishIds = LocalReturnEnglishIds.current
    val onToggle = LocalOnToggleReturnEnglishId.current ?: return
    val isDirectEn = scriptKey in englishIds
    val activeParentKey = parentScriptKeys.firstOrNull { it in englishIds }
    val isEnEffective = isDirectEn || activeParentKey != null
    if (!isFieldActive && !isEnEffective) return

    val targetKey = if (isDirectEn || activeParentKey == null) scriptKey else activeParentKey
    Surface(
        onClick = {
            if (enabled) onToggle(targetKey) else onLockedAttempt?.invoke()
        },
        color = if (isEnEffective) TealContainer else SlateBg,
        border = BorderStroke(1.dp, if (isEnEffective) TealPrimary else SlateOutline),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.testTag("field_script_toggle_${scriptKey.lowercase()}")
    ) {
        Text(
            text = if (isEnEffective) "EN" else "বাং",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isEnEffective) TealDark else SlateMuted,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun ReturnTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else 6,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    suggestions: List<String> = emptyList(),
    appendCommaOnSuggestion: Boolean = false,
    enabled: Boolean = LocalReturnEditMode.current,
    scriptKey: String? = null,
    parentScriptKeys: List<String> = emptyList(),
    isDateField: Boolean = false
) {
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    var focused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    var suggestionsExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    val cleanSuggestions = remember(suggestions) {
        suggestions.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val effectivePlaceholder = placeholder ?: if (isDateField) "০৯/১২/২০২৬ খ্রি." else null
    val isActive = enabled && (focused || suggestionsExpanded || showDatePicker)

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = when {
                !enabled -> SlateBg.copy(alpha = 0.55f)
                isActive -> MaterialTheme.colorScheme.surface
                else -> SlateBg.copy(alpha = 0.78f)
            },
            border = BorderStroke(
                width = if (isActive) 1.5.dp else 1.dp,
                color = when {
                    !enabled -> SlateOutline.copy(alpha = 0.75f)
                    isActive -> TealPrimary
                    else -> SlateOutline
                }
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (singleLine) 48.dp else 52.dp)
                .let { mod ->
                    if (!enabled && onLockedAttempt != null) {
                        mod.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onLockedAttempt() }
                    } else {
                        mod
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isActive) TealDark else SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (scriptKey != null) {
                            ReturnFieldScriptPill(
                                scriptKey = scriptKey,
                                parentScriptKeys = parentScriptKeys,
                                isFieldActive = isActive,
                                enabled = enabled,
                                onLockedAttempt = onLockedAttempt
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty() && !effectivePlaceholder.isNullOrBlank()) {
                            Text(
                                text = effectivePlaceholder,
                                fontSize = 13.5.sp,
                                color = SlateMuted.copy(alpha = 0.55f),
                                maxLines = if (singleLine) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = { next ->
                                if (enabled) {
                                    suggestionsExpanded = false
                                    onValueChange(next)
                                }
                            },
                            enabled = enabled,
                            readOnly = !enabled,
                            singleLine = singleLine,
                            maxLines = maxLines,
                            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                color = if (enabled) SlateText else SlateText.copy(alpha = 0.88f),
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(TealPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    focused = focusState.isFocused
                                    if (enabled && focusState.isFocused && !wasFocused && cleanSuggestions.isNotEmpty()) {
                                        suggestionsExpanded = true
                                    } else if (!focusState.isFocused) {
                                        suggestionsExpanded = false
                                    }
                                    wasFocused = focusState.isFocused
                                }
                        )
                    }
                }
                if (!enabled) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "লক করা",
                        tint = SlateMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    if (isDateField) {
                        Surface(
                            onClick = { showDatePicker = true },
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "$label ক্যালেন্ডার থেকে নির্বাচন করুন",
                                    tint = TealDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (cleanSuggestions.isNotEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clickable { suggestionsExpanded = !suggestionsExpanded }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "প্রস্তাবনা দেখুন",
                                tint = if (suggestionsExpanded) TealPrimary else SlateMuted,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(if (suggestionsExpanded) 180f else 0f)
                            )
                        }
                    }
                }
            }
        }
        if (enabled && showDatePicker) {
            BengaliDatePickerDialog(
                title = label,
                initialValue = value,
                onConfirm = { picked -> onValueChange(picked) },
                onDismiss = { showDatePicker = false }
            )
        }
        if (enabled && cleanSuggestions.isNotEmpty()) {
            DropdownMenu(
                expanded = suggestionsExpanded,
                onDismissRequest = { suggestionsExpanded = false },
                properties = PopupProperties(focusable = false),
                modifier = Modifier.widthIn(min = 190.dp, max = 320.dp)
            ) {
                cleanSuggestions.forEach { sug ->
                    val isSel = if (appendCommaOnSuggestion) {
                        value.split(",", "\n").any { it.trim().equals(sug, ignoreCase = true) }
                    } else {
                        value.trim() == sug
                    }
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = sug.replace("\n", " · "),
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) TealDark else SlateText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "নির্বাচিত",
                                        tint = TealPrimary,
                                        modifier = Modifier
                                            .padding(start = 8.dp)
                                            .size(17.dp)
                                    )
                                }
                            }
                        },
                        onClick = {
                            if (appendCommaOnSuggestion) {
                                onValueChange(mergeCommaSuggestion(value, sug))
                            } else {
                                onValueChange(sug)
                            }
                            if (!appendCommaOnSuggestion) {
                                suggestionsExpanded = false
                            }
                        },
                        modifier = Modifier.background(if (isSel) TealSoft.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface)
                    )
                }
            }
        }
    }
}

@Composable
fun ReturnIntField(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    allowEmptyZero: Boolean = true,
    enabled: Boolean = LocalReturnEditMode.current,
    scriptKey: String? = null,
    parentScriptKeys: List<String> = emptyList()
) {
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    val englishIds = LocalReturnEnglishIds.current
    val isEnEffective = scriptKey != null && (scriptKey in englishIds || parentScriptKeys.any { it in englishIds })
    val display = if (value == 0 && allowEmptyZero) "" else value.toString()
    var focused by remember { mutableStateOf(false) }
    val isActive = enabled && focused

    Surface(
        color = when {
            !enabled -> SlateBg.copy(alpha = 0.55f)
            isActive -> MaterialTheme.colorScheme.surface
            else -> SlateBg.copy(alpha = 0.78f)
        },
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = when {
                !enabled -> SlateOutline.copy(alpha = 0.75f)
                isActive -> TealPrimary
                else -> SlateOutline
            }
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .let { mod ->
                if (!enabled && onLockedAttempt != null) {
                    mod.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onLockedAttempt() }
                } else {
                    mod
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isActive) TealDark else SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (scriptKey != null) {
                        ReturnFieldScriptPill(
                            scriptKey = scriptKey,
                            parentScriptKeys = parentScriptKeys,
                            isFieldActive = isActive,
                            enabled = enabled,
                            onLockedAttempt = onLockedAttempt
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (display.isEmpty()) {
                        Text(
                            text = if (isEnEffective) "0" else "০",
                            fontSize = 13.5.sp,
                            color = SlateMuted.copy(alpha = 0.55f),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = display,
                        onValueChange = { raw ->
                            if (enabled) {
                                val ascii = fromBn(raw).filter { it.isDigit() }
                                onValueChange(ascii.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                            }
                        },
                        enabled = enabled,
                        readOnly = !enabled,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = if (enabled) SlateText else SlateText.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(TealPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused }
                    )
                }
            }
            if (!enabled) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "লক করা",
                    tint = SlateMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun ReturnQuickChipSelector(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = LocalReturnEditMode.current
) {
    val onLockedAttempt = LocalOnLockedEditAttempt.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = SlateMuted)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { opt ->
                val sel = value.trim() == opt
                FilterChip(
                    selected = sel,
                    onClick = {
                        if (enabled) onSelect(opt) else onLockedAttempt?.invoke()
                    },
                    label = { Text(opt, fontSize = 12.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TealContainer,
                        selectedLabelColor = TealDark
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                )
            }
        }
    }
}

@Composable
fun ReturnSummaryStatPill(
    label: String,
    value: String,
    tint: Color = TealPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, fontSize = 11.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ReturnGroupCompactGridTile(
    group: MonthlyReturnGroupId,
    resolved: ResolvedMonthlyReturn,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPdfHidden: Boolean = false,
    hiddenSubCount: Int = 0,
    isEnglishEnabled: Boolean = false,
    onOpenVisibilitySettings: (() -> Unit)? = null
) {
    val hasPartialMask = !isPdfHidden && hiddenSubCount > 0
    val gearTint = when {
        isPdfHidden -> RoseDanger
        hasPartialMask -> AmberNotice
        else -> SlateMuted
    }
    Surface(
        onClick = onClick,
        color = when {
            isPdfHidden -> RoseDanger.copy(alpha = 0.04f)
            hasPartialMask -> AmberNotice.copy(alpha = 0.04f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            when {
                isPdfHidden -> RoseDanger.copy(alpha = 0.45f)
                hasPartialMask -> AmberNotice.copy(alpha = 0.45f)
                else -> SlateOutline
            }
        ),
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 0.8.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .testTag("monthly_return_group_tile_${group.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = group.tint.copy(alpha = 0.13f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = group.icon,
                        contentDescription = group.titleBn,
                        tint = group.tint,
                        modifier = Modifier.padding(5.dp).size(16.dp)
                    )
                }
                Text(
                    text = group.titleBn,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onOpenVisibilitySettings != null) {
                    Surface(
                        onClick = onOpenVisibilitySettings,
                        color = when {
                            isPdfHidden -> RoseDanger.copy(alpha = 0.12f)
                            hasPartialMask -> AmberNotice.copy(alpha = 0.14f)
                            else -> SlateBg
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isPdfHidden -> RoseDanger.copy(alpha = 0.4f)
                                hasPartialMask -> AmberNotice.copy(alpha = 0.45f)
                                else -> SlateOutline.copy(alpha = 0.8f)
                            }
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("monthly_return_group_visibility_btn_${group.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "${group.titleBn} হাইড/শো সেটিংস",
                                tint = gearTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = group.liveSummaryBn(resolved),
                    fontSize = 11.sp,
                    color = group.tint,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isEnglishEnabled) {
                    Surface(
                        color = TealContainer.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = "EN",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                if (isPdfHidden) {
                    Surface(
                        color = RoseDanger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = "হাইড",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoseDanger,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                } else if (hasPartialMask) {
                    Surface(
                        color = AmberNotice.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = "${bn(hiddenSubCount.toString())} অংশ",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberNotice,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReturnGroupTileCard(
    group: MonthlyReturnGroupId,
    resolved: ResolvedMonthlyReturn,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(13.dp),
        shadowElevation = 0.8.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = group.tint.copy(alpha = 0.13f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = group.icon,
                    contentDescription = group.titleBn,
                    tint = group.tint,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = group.titleBn,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = group.liveSummaryBn(resolved),
                    fontSize = 12.sp,
                    color = group.tint,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

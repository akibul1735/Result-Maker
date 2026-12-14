@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ChildSurveySmartAssist
import com.kgps.result.SimpleCalendarDate
import com.kgps.result.StudentProfileHelper
import com.kgps.result.SurveyCandidateSourceKind
import com.kgps.result.SurveyCrossSessionCandidate
import com.kgps.result.bn
import com.kgps.result.fromBn
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Calendar
import java.util.Locale

internal object SurveyThemeTokens {
    fun screenGradientTop(): Color = if (AppThemeState.isDark) Color(0xFF0A1220) else Color(0xFFDCEAE7)
    fun screenGradientBottom(): Color = if (AppThemeState.isDark) Color(0xFF0F172A) else Color(0xFFE7EFF4)
    fun headerSurface(): Color = if (AppThemeState.isDark) Color(0xFF132033) else Color(0xFFD5E6E3)
    fun headerSubSurface(): Color = if (AppThemeState.isDark) Color(0xFF19283E) else Color(0xFFE1EEEC)
    fun cardSurface(): Color = if (AppThemeState.isDark) Color(0xFF162033) else Color(0xFFF0F6F5)
    fun cardTonalSurface(): Color = if (AppThemeState.isDark) Color(0xFF1C2940) else Color(0xFFE5EFED)
    fun pillSurface(): Color = if (AppThemeState.isDark) Color(0xFF1E2D46) else Color(0xFFEAF2F0)
    fun bottomBarSurface(): Color = if (AppThemeState.isDark) Color(0xFF111C2E) else Color(0xFFD8E7E4)
    fun bottomBarIndicator(): Color = if (AppThemeState.isDark) Color(0xFF14B8A6).copy(alpha = 0.22f) else Color(0xFFBFE0D9)
    fun cardBorder(): Color = if (AppThemeState.isDark) Color(0xFF2B3A55) else Color(0xFFC1D6D2)
    fun promotedBg(): Color = if (AppThemeState.isDark) Color(0xFF064E3B).copy(alpha = 0.78f) else Color(0xFFCFF7E3)
    fun promotedFg(): Color = if (AppThemeState.isDark) Color(0xFF6EE7B7) else Color(0xFF046C4E)
    fun canvasBrush(): Brush = Brush.verticalGradient(
        listOf(screenGradientTop(), screenGradientBottom())
    )
}

@Composable
internal fun surveySelectedFillColor(accent: Color = TealPrimary): Color = when {
    AppThemeState.isDark -> accent
    accent == TealPrimary -> Color(0xFF0A4D48)
    accent == IndigoOffice -> Color(0xFF1E3A8A)
    accent == EmeraldGrade -> Color(0xFF065F46)
    else -> accent
}

@Composable
internal fun surveyFilterChipColors(accent: Color = TealPrimary): SelectableChipColors {
    val selectedBg = surveySelectedFillColor(accent)
    return FilterChipDefaults.filterChipColors(
        containerColor = SurveyThemeTokens.pillSurface(),
        labelColor = SlateText,
        iconColor = SlateMuted,
        selectedContainerColor = selectedBg,
        selectedLabelColor = Color.White,
        selectedLeadingIconColor = Color.White,
        selectedTrailingIconColor = Color.White,
        disabledContainerColor = SurveyThemeTokens.cardTonalSurface(),
        disabledLabelColor = SlateMuted,
        disabledLeadingIconColor = SlateMuted,
        disabledTrailingIconColor = SlateMuted,
        disabledSelectedContainerColor = TealContainer
    )
}

@Composable
internal fun surveyFilterChipBorder(
    selected: Boolean,
    accent: Color = TealPrimary,
    enabled: Boolean = true
): BorderStroke {
    val selectedBorder = surveySelectedFillColor(accent)
    return FilterChipDefaults.filterChipBorder(
        enabled = enabled,
        selected = selected,
        borderColor = SlateOutline,
        selectedBorderColor = selectedBorder,
        disabledBorderColor = SlateOutline,
        disabledSelectedBorderColor = selectedBorder.copy(alpha = 0.6f),
        borderWidth = 1.dp,
        selectedBorderWidth = 1.5.dp
    )
}

@Composable
private fun sourceKindColors(kind: SurveyCandidateSourceKind): Pair<Color, Color> = when (kind) {
    SurveyCandidateSourceKind.CURRENT_STUDENT -> EmeraldSoft to EmeraldGrade
    SurveyCandidateSourceKind.PAST_SESSION_STUDENT -> IndigoSoft to IndigoOffice
    SurveyCandidateSourceKind.ARCHIVED_LEAVER -> AmberBg to AmberNotice
    SurveyCandidateSourceKind.SURVEY_RECORD -> TealSoft to TealDark
    SurveyCandidateSourceKind.FORMER_REFERENCE -> IndigoSoft to IndigoOffice
}

@Composable
private fun PipeSeparatedRowText(
    rawPipeJoined: String,
    fontSize: TextUnit,
    textColor: Color,
    dividerColor: Color
) {
    val parts = rawPipeJoined.split(" | ").filter { it.isNotBlank() }
    if (parts.isEmpty()) return
    val annotated = buildAnnotatedString {
        parts.forEachIndexed { idx, part ->
            if (idx > 0) {
                withStyle(SpanStyle(color = dividerColor, fontWeight = FontWeight.Bold)) {
                    append("  |  ")
                }
            }
            withStyle(SpanStyle(color = textColor)) {
                append(part)
            }
        }
    }
    Text(
        text = annotated,
        fontSize = fontSize,
        lineHeight = (fontSize.value + 4f).sp
    )
}

@Composable
private fun SurveyCandidateInfoRows(
    candidate: SurveyCrossSessionCandidate,
    nameFontSize: TextUnit = 13.sp,
    detailFontSize: TextUnit = 11.5.sp,
    highlightName: Boolean = false
) {
    val parentRow = candidate.suggestionParentRow()
    val metaRow = candidate.suggestionMetaRow()
    val dividerColor = TealPrimary.copy(alpha = 0.55f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = candidate.name,
            fontSize = nameFontSize,
            lineHeight = (nameFontSize.value + 4f).sp,
            fontWeight = if (highlightName) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (highlightName) TealDark else SlateText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (parentRow.isNotBlank()) {
            PipeSeparatedRowText(
                rawPipeJoined = parentRow,
                fontSize = detailFontSize,
                textColor = SlateText.copy(alpha = 0.88f),
                dividerColor = dividerColor
            )
        }
        if (metaRow.isNotBlank()) {
            PipeSeparatedRowText(
                rawPipeJoined = metaRow,
                fontSize = (detailFontSize.value - 0.5f).sp,
                textColor = SlateMuted,
                dividerColor = dividerColor
            )
        }
        if (candidate.sourceKind == SurveyCandidateSourceKind.FORMER_REFERENCE && candidate.extraSearchText.isNotBlank()) {
            Text(
                text = "নোট: ${candidate.extraSearchText}",
                fontSize = (detailFontSize.value - 1f).sp,
                color = IndigoOffice,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ChildSurveyCandidatePickerDialog(
    candidates: List<SurveyCrossSessionCandidate>,
    initialQuery: String,
    initialSelectedKey: String? = null,
    onDismiss: () -> Unit,
    onKeepNewName: (cleanName: String) -> Unit,
    onSelectCandidate: (SurveyCrossSessionCandidate) -> Unit,
    onSelectAsSibling: ((SurveyCrossSessionCandidate) -> Unit)? = null
) {
    var query by remember { mutableStateOf(initialQuery) }
    var selectedCandidate by remember(initialSelectedKey, candidates) {
        mutableStateOf(candidates.firstOrNull { it.key == initialSelectedKey })
    }

    val filtered = remember(candidates, query) {
        ChildSurveySmartAssist.searchCandidates(candidates, query, limit = 120)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .widthIn(max = 800.dp)
                .heightIn(max = 760.dp)
                .imePadding(),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardSurface(),
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "নাম",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = SlateText
                        )
                        Text(
                            "পিতা, মাতা, মোবাইল, গ্রাম বা প্রাক্তন/ভাই-বোনের নামে খুঁজুন — প্রাক্তন তথ্য শুধু সার্চ ও প্রি-ফিলের জন্য",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("survey_picker_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                // Search bar (AppSheet-style)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search (নাম, পিতা, গ্রাম, মোবাইল, শ্রেণি, সাল...)", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("survey_picker_search_input")
                )

                // "New" row just like AppSheet reference
                Surface(
                    onClick = { onKeepNewName(query.trim()) },
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("survey_picker_new_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.EditNote,
                            contentDescription = "নতুন এন্ট্রি",
                            tint = IndigoOffice,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "New (নতুন শিশু হিসেবে লিখুন)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = IndigoOffice
                            )
                            if (query.trim().isNotEmpty()) {
                                Text(
                                    "\"${query.trim()}\" নামটি রেখে ফর্ম পূরণ করুন",
                                    fontSize = 11.sp,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))

                // Candidate radio list
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "কোনো মিল পাওয়া যায়নি",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = SlateText
                        )
                        Text(
                            "উপরের \"New\" চেপে নতুন শিশু হিসেবে এন্ট্রি করতে পারেন।",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(filtered, key = { it.key }) { cand ->
                            val isSelected = selectedCandidate?.key == cand.key
                            val (badgeBg, badgeFg) = sourceKindColors(cand.sourceKind)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedCandidate = cand }
                                    .defaultMinSize(minHeight = 56.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("survey_picker_candidate_${cand.key}"),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedCandidate = cand },
                                    colors = RadioButtonDefaults.colors(selectedColor = TealPrimary),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    SurveyCandidateInfoRows(
                                        candidate = cand,
                                        nameFontSize = 14.sp,
                                        detailFontSize = 12.sp,
                                        highlightName = isSelected
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = badgeBg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                cand.sourceKind.labelBn,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = badgeFg,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (cand.birthRegNo.isNotBlank()) {
                                            Text(
                                                "নিবন্ধন: ${bn(cand.birthRegNo.takeLast(6))}",
                                                fontSize = 10.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        if (cand.mobile.isNotBlank()) {
                                            Text(
                                                bn(cand.mobile),
                                                fontSize = 10.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.45f))
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Footer bar ("ভাই/বোন নিন" + "Done")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (selectedCandidate != null) {
                            "অটো-ফিল (পুরো তথ্য) অথবা ভাই/বোন হিসেবে শুধু পরিবার ও ঠিকানা নিন"
                        } else {
                            "মোট ${bn(filtered.size.toString())} জন পাওয়া গেছে"
                        },
                        fontSize = 11.sp,
                        color = if (selectedCandidate != null) TealDark else SlateMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text("বাতিল", fontSize = 12.sp)
                        }
                        if (onSelectAsSibling != null) {
                            OutlinedButton(
                                onClick = { selectedCandidate?.let(onSelectAsSibling) },
                                enabled = selectedCandidate != null,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedCandidate != null) IndigoOffice else SlateOutline
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("survey_picker_sibling_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.FamilyRestroom,
                                    contentDescription = null,
                                    tint = if (selectedCandidate != null) IndigoOffice else SlateMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "ভাই/বোন নিন",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedCandidate != null) IndigoOffice else SlateMuted
                                )
                            }
                        }
                        Button(
                            onClick = { selectedCandidate?.let(onSelectCandidate) },
                            enabled = selectedCandidate != null,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("survey_picker_done_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("বসান", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SurveyInlineSuggestionCard(
    matches: List<SurveyCrossSessionCandidate>,
    totalMatchCount: Int,
    onSelectCandidate: (SurveyCrossSessionCandidate) -> Unit,
    onSelectSibling: ((SurveyCrossSessionCandidate) -> Unit)? = null,
    onOpenFullPicker: () -> Unit,
    onDismiss: () -> Unit
) {
    if (matches.isEmpty()) return
    Card(
        colors = CardDefaults.cardColors(containerColor = TealSoft.copy(alpha = 0.52f)),
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = TealDark,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        "সেশন, জরিপ ও প্রাক্তন থেকে সাজেশন (${bn(totalMatchCount.toString())} জন)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("survey_inline_suggestions_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "সাজেশন বন্ধ করুন", tint = SlateMuted, modifier = Modifier.size(16.dp))
                }
            }

            matches.forEachIndexed { idx, cand ->
                val (badgeBg, badgeFg) = sourceKindColors(cand.sourceKind)
                Surface(
                    onClick = { onSelectCandidate(cand) },
                    color = SurveyThemeTokens.pillSurface(),
                    border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("survey_inline_suggestion_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            SurveyCandidateInfoRows(
                                candidate = cand,
                                nameFontSize = 13.sp,
                                detailFontSize = 11.5.sp
                            )
                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    cand.sourceKind.labelBn,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onSelectSibling != null) {
                                Surface(
                                    onClick = { onSelectSibling(cand) },
                                    color = IndigoSoft,
                                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier.testTag("survey_inline_sibling_$idx")
                                ) {
                                    Text(
                                        "ভাই/বোন",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoOffice,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                "বসান",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealPrimary
                            )
                        }
                    }
                }
            }

            if (totalMatchCount > matches.size) {
                TextButton(
                    onClick = onOpenFullPicker,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .align(Alignment.End)
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("survey_inline_open_all_btn")
                ) {
                    Text(
                        "সব সাজেশন দেখুন (${bn(totalMatchCount.toString())} জন)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = IndigoOffice
                    )
                }
            }
        }
    }
}

@Composable
fun SurveyFieldSuggestionChips(
    currentValue: String,
    suggestions: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cleanCur = currentValue.trim()
    val filtered = remember(cleanCur, suggestions) {
        if (suggestions.isEmpty()) emptyList()
        else {
            val qLow = cleanCur.lowercase(Locale.ROOT)
            val qAscii = fromBn(qLow)
            val exact = suggestions.firstOrNull { it.equals(cleanCur, ignoreCase = true) }
            val matches = if (qLow.isEmpty() || exact != null) {
                suggestions
            } else {
                suggestions.filter { item ->
                    val iLow = item.lowercase(Locale.ROOT)
                    val iAscii = fromBn(iLow)
                    iLow.contains(qLow) || (qAscii.isNotBlank() && iAscii.contains(qAscii))
                }
            }
            if (exact != null) {
                (listOf(exact) + matches.filterNot { it.equals(exact, ignoreCase = true) }).take(10)
            } else {
                matches.take(10)
            }
        }
    }
    if (filtered.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        filtered.forEach { item ->
            val isSelected = cleanCur.isNotEmpty() && item.equals(cleanCur, ignoreCase = true)
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(item) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null,
                label = {
                    Text(
                        item,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = surveyFilterChipColors(),
                border = surveyFilterChipBorder(isSelected),
                modifier = Modifier.heightIn(min = 34.dp)
            )
        }
    }
}

@Composable
fun SurveySuggestionComboField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    containerColor: Color? = null,
    borderAccent: Color? = null,
    optionHintOf: ((String) -> String?)? = null,
    optionHighlightColorOf: ((String) -> Color?)? = null,
    fieldTestTag: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val orderedSuggestions = remember(value, suggestions) {
        val clean = value.trim()
        val distinct = suggestions.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (clean.isEmpty()) {
            distinct
        } else {
            val qLow = clean.lowercase(Locale.ROOT)
            val qAscii = fromBn(qLow)
            val matching = distinct.filter { item ->
                val iLow = item.lowercase(Locale.ROOT)
                iLow.contains(qLow) || (qAscii.isNotBlank() && fromBn(iLow).contains(qAscii))
            }
            val rest = distinct.filterNot { it in matching }
            matching + rest
        }
    }

    val fieldColors = if (containerColor != null || borderAccent != null) {
        OutlinedTextFieldDefaults.colors(
            focusedContainerColor = containerColor ?: Color.Transparent,
            unfocusedContainerColor = containerColor ?: Color.Transparent,
            focusedBorderColor = borderAccent ?: TealPrimary,
            unfocusedBorderColor = borderAccent ?: SlateOutline
        )
    } else {
        OutlinedTextFieldDefaults.colors()
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = placeholder?.let { ph -> { Text(ph, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            singleLine = true,
            colors = fieldColors,
            trailingIcon = {
                if (orderedSuggestions.isNotEmpty()) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "$label সাজেশন দেখুন",
                            tint = borderAccent ?: if (expanded) TealPrimary else SlateMuted,
                            modifier = Modifier.rotate(if (expanded) 180f else 0f)
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .let { mod -> if (!fieldTestTag.isNullOrBlank()) mod.testTag(fieldTestTag) else mod }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 190.dp, max = 330.dp)
                .heightIn(max = 300.dp)
        ) {
            orderedSuggestions.take(24).forEach { item ->
                val isSelected = value.trim().equals(item, ignoreCase = true)
                val hint = optionHintOf?.invoke(item)
                val highlight = optionHighlightColorOf?.invoke(item)
                val bgTint = when {
                    highlight != null && isSelected -> highlight.copy(alpha = 0.22f)
                    highlight != null -> highlight.copy(alpha = 0.10f)
                    isSelected -> TealSoft.copy(alpha = 0.72f)
                    else -> MaterialTheme.colorScheme.surface
                }
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected || highlight != null) FontWeight.SemiBold else FontWeight.Normal,
                                color = highlight ?: if (isSelected) TealDark else SlateText,
                                modifier = Modifier.weight(1f)
                            )
                            if (!hint.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = (highlight ?: TealPrimary).copy(alpha = 0.16f),
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    Text(
                                        text = hint,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = highlight ?: TealDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "নির্বাচিত",
                                    tint = highlight ?: TealPrimary,
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        onValueChange(item)
                        expanded = false
                    },
                    modifier = Modifier.background(bgTint)
                )
            }
        }
    }
}

private val BANGLA_MONTH_NAMES = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

private val BANGLA_WEEKDAY_HEADERS = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")

private fun daysInGregorianMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    else -> 30
}

@Composable
fun SurveyBanglaCalendarDialog(
    initialDate: SimpleCalendarDate,
    titleBn: String = "জন্মতারিখ বাছুন",
    onDismiss: () -> Unit,
    onConfirm: (SimpleCalendarDate) -> Unit
) {
    val today = remember { StudentProfileHelper.todayLocalDate() }
    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }
    var displayYear by remember(initialDate) { mutableIntStateOf(initialDate.year.coerceIn(1990, 2040)) }
    var displayMonth by remember(initialDate) { mutableIntStateOf(initialDate.month.coerceIn(1, 12)) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }

    val yearRange = remember { (1990..2040).toList() }
    val yearMenuScrollState = rememberScrollState()

    LaunchedEffect(showYearMenu) {
        if (showYearMenu) {
            val idx = yearRange.indexOf(displayYear).coerceAtLeast(0)
            val approxItemPx = 110
            yearMenuScrollState.scrollTo((idx - 2).coerceAtLeast(0) * approxItemPx)
        }
    }

    val calendarGrid = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
        val totalDays = daysInGregorianMonth(displayYear, displayMonth)
        val cells = mutableListOf<Int?>()
        repeat(firstDayOffset) { cells += null }
        for (d in 1..totalDays) cells += d
        while (cells.size % 7 != 0) cells += null
        cells.chunked(7)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            color = SurveyThemeTokens.cardSurface(),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Bengali Header
                Surface(color = surveySelectedFillColor()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = titleBn,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        val monthLabel = BANGLA_MONTH_NAMES[(selectedDate.month - 1).coerceIn(0, 11)]
                        Text(
                            text = "${bn(selectedDate.day.toString())} $monthLabel ${bn(selectedDate.year.toString())}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Weekday headers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    BANGLA_WEEKDAY_HEADERS.forEachIndexed { idx, wName ->
                        Text(
                            text = wName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (idx == 5 || idx == 6) IndigoOffice else SlateMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Calendar Days Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    calendarGrid.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { dayNum ->
                                if (dayNum == null) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val cellDate = SimpleCalendarDate(displayYear, displayMonth, dayNum)
                                    val isSel = cellDate == selectedDate
                                    val isToday = cellDate == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSel -> surveySelectedFillColor()
                                                    isToday -> TealSoft
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDate = cellDate },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = bn(dayNum.toString()),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSel -> Color.White
                                                isToday -> TealDark
                                                else -> SlateText
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f), modifier = Modifier.padding(top = 6.dp))

                // Month & Year Controls (Below calendar grid; Year prefilled currentYear - 5, steppers up/down)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Month prev / dropdown / next
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (displayMonth == 1) {
                                    if (displayYear > 1990) {
                                        displayMonth = 12
                                        displayYear--
                                    }
                                } else {
                                    displayMonth--
                                }
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "পূর্বের মাস", tint = SlateText)
                        }
                        Box {
                            Surface(
                                onClick = { showMonthMenu = true },
                                shape = RoundedCornerShape(8.dp),
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = BANGLA_MONTH_NAMES[displayMonth - 1],
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TealDark
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = showMonthMenu,
                                onDismissRequest = { showMonthMenu = false },
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                BANGLA_MONTH_NAMES.forEachIndexed { idx, mName ->
                                    val mNum = idx + 1
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                mName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (mNum == displayMonth) FontWeight.Bold else FontWeight.Normal,
                                                color = if (mNum == displayMonth) TealDark else SlateText
                                            )
                                        },
                                        onClick = {
                                            displayMonth = mNum
                                            showMonthMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                if (displayMonth == 12) {
                                    if (displayYear < 2040) {
                                        displayMonth = 1
                                        displayYear++
                                    }
                                } else {
                                    displayMonth++
                                }
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের মাস", tint = SlateText)
                        }
                    }

                    // Year down / dropdown / up
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { if (displayYear > 1990) displayYear-- },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("survey_calendar_year_prev_btn")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "পূর্বের সাল", tint = IndigoOffice)
                        }
                        Box {
                            Surface(
                                onClick = { showYearMenu = true },
                                shape = RoundedCornerShape(8.dp),
                                color = IndigoSoft,
                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("survey_calendar_year_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = bn(displayYear.toString()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IndigoOffice
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = showYearMenu,
                                onDismissRequest = { showYearMenu = false },
                                scrollState = yearMenuScrollState,
                                modifier = Modifier.heightIn(max = 300.dp)
                            ) {
                                yearRange.forEach { yr ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                bn(yr.toString()),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (yr == displayYear) FontWeight.Bold else FontWeight.Normal,
                                                color = if (yr == displayYear) IndigoOffice else SlateText
                                            )
                                        },
                                        onClick = {
                                            displayYear = yr
                                            showYearMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { if (displayYear < 2040) displayYear++ },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("survey_calendar_year_next_btn")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "পরের সাল", tint = IndigoOffice)
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            selectedDate = today
                            displayYear = today.year.coerceIn(1990, 2040)
                            displayMonth = today.month
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text("আজ", style = MaterialTheme.typography.labelLarge, color = IndigoOffice)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text("বাতিল", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { onConfirm(selectedDate) },
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("survey_dob_calendar_confirm_btn")
                        ) {
                            Text("নিশ্চিত করুন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}


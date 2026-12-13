@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ChildSurveySmartAssist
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
import java.util.Locale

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
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = SlateText,
        iconColor = SlateMuted,
        selectedContainerColor = selectedBg,
        selectedLabelColor = Color.White,
        selectedLeadingIconColor = Color.White,
        selectedTrailingIconColor = Color.White,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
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
}

@Composable
fun ChildSurveyCandidatePickerDialog(
    candidates: List<SurveyCrossSessionCandidate>,
    initialQuery: String,
    initialSelectedKey: String? = null,
    onDismiss: () -> Unit,
    onKeepNewName: (cleanName: String) -> Unit,
    onSelectCandidate: (SurveyCrossSessionCandidate) -> Unit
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
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = 700.dp)
                .imePadding(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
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
                            "যেকোনো তথ্য (পিতা, মাতা, গ্রাম, মোবাইল, BRN, শ্রেণি, সাল) লিখে খুঁজুন — শুধু নাম সেভ হবে",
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
                                    Text(
                                        text = cand.formatSuggestionLine(),
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = SlateText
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
                                                "BRN: ${cand.birthRegNo.takeLast(6)}",
                                                fontSize = 10.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        if (cand.mobile.isNotBlank()) {
                                            Text(
                                                cand.mobile,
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

                // Footer bar ("Done")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (selectedCandidate != null) "অটো-ফিল হবে (শুধু নাম সেভ হবে)"
                        else "মোট ${bn(filtered.size.toString())} জন পাওয়া গেছে",
                        fontSize = 11.sp,
                        color = if (selectedCandidate != null) TealDark else SlateMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("বাতিল")
                        }
                        Button(
                            onClick = { selectedCandidate?.let(onSelectCandidate) },
                            enabled = selectedCandidate != null,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_picker_done_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Done", fontWeight = FontWeight.Bold)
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
                        "পূর্বের তথ্য থেকে সাজেশন (${bn(totalMatchCount.toString())} জন · শুধু নাম সেভ হবে)",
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
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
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
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = cand.formatSuggestionLine(),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = SlateText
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
                        Text(
                            "বসান",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealPrimary
                        )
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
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

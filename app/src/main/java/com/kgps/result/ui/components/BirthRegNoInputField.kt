package com.kgps.result.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BirthRegMiddleSuggestion
import com.kgps.result.StudentProfileHelper
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

/**
 * Birth registration number (17 digits) input with:
 * - Top 3 most-used middle prefix suggestions combined with the student's birth year.
 * - Automatic cursor-to-end focus when a suggestion is tapped.
 * - Clear remaining-digits prompt below the field.
 */
@Composable
fun BirthRegNoInputField(
    value: String,
    dobValue: String,
    suggestions: List<BirthRegMiddleSuggestion>,
    enabled: Boolean = true,
    testTag: String = "brn_input",
    suggestionTestTagPrefix: String = "brn_suggestion_chip",
    onValueChange: (String) -> Unit,
    onMissingBirthYear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cleanDigits = remember(value) { fromBn(value).filter { it.isDigit() }.take(17) }
    val dobYear = remember(dobValue) { StudentProfileHelper.parseDateTriple(dobValue)?.year?.toString() }
    val activeBirthYear = remember(cleanDigits, dobYear) {
        StudentProfileHelper.extractBirthYearForBrn(cleanDigits, dobValue)
    }
    val brnYearPrefix = if (cleanDigits.length >= 4) cleanDigits.take(4) else null
    val hasYearMismatch = cleanDigits.length == 17 && dobYear != null && brnYearPrefix != null && brnYearPrefix != dobYear

    val focusRequester = remember { FocusRequester() }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = cleanDigits, selection = TextRange(cleanDigits.length)))
    }
    var pendingFocusToEnd by remember { mutableStateOf(false) }

    LaunchedEffect(cleanDigits) {
        if (textFieldValue.text != cleanDigits) {
            textFieldValue = TextFieldValue(
                text = cleanDigits,
                selection = TextRange(cleanDigits.length)
            )
        }
    }

    LaunchedEffect(pendingFocusToEnd) {
        if (pendingFocusToEnd) {
            runCatching { focusRequester.requestFocus() }
            pendingFocusToEnd = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedTextField(
            value = textFieldValue,
            onValueChange = { next ->
                if (!enabled) return@OutlinedTextField
                val sanitized = fromBn(next.text).filter { it.isDigit() }.take(17)
                val nextCursor = if (sanitized.length == next.text.length) {
                    next.selection.end.coerceIn(0, sanitized.length)
                } else {
                    sanitized.length
                }
                textFieldValue = TextFieldValue(text = sanitized, selection = TextRange(nextCursor))
                if (sanitized != cleanDigits) {
                    onValueChange(sanitized)
                }
            },
            enabled = enabled,
            label = {
                Text(
                    "জন্ম নিবন্ধন নম্বর (১৭ অঙ্ক)",
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailingIcon = {
                if (cleanDigits.isNotEmpty()) {
                    val isComplete = cleanDigits.length == 17
                    Surface(
                        color = if (isComplete) EmeraldGrade.copy(alpha = 0.14f) else TealSoft,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = "${bn(cleanDigits.length.toString())}/১৭",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isComplete) EmeraldGrade else TealDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            },
            textStyle = LocalTextStyle.current.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
                .focusRequester(focusRequester)
                .testTag(testTag)
        )

        // Top 3 most-used middle value suggestions paired with birth year
        AnimatedVisibility(
            visible = enabled && suggestions.isNotEmpty() && cleanDigits.length < 17,
            enter = fadeIn(spring()) + expandVertically(spring()),
            exit = fadeOut(spring()) + shrinkVertically(spring())
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (activeBirthYear != null) {
                            "সাজেশন (জন্ম সাল ${bn(activeBirthYear)} + কমন মিডল কোড):"
                        } else {
                            "কমন মিডল কোড সাজেশন (আগে জন্ম সাল/জন্মতারিখ দিন):"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    suggestions.take(3).forEachIndexed { idx, suggestion ->
                        val previewFull = if (activeBirthYear != null) {
                            "$activeBirthYear${suggestion.middleDigits}"
                        } else {
                            null
                        }
                        val isApplied = previewFull != null && cleanDigits.startsWith(previewFull)
                        val remainingAfter = if (previewFull != null) (17 - previewFull.length).coerceAtLeast(0) else null

                        Surface(
                            color = if (isApplied) TealPrimary else TealSoft.copy(alpha = 0.85f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isApplied) TealPrimary else TealContainer
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("${suggestionTestTagPrefix}_$idx")
                                .clickable {
                                    if (activeBirthYear == null) {
                                        onMissingBirthYear?.invoke()
                                        pendingFocusToEnd = true
                                    } else {
                                        val nextVal = "$activeBirthYear${suggestion.middleDigits}".take(17)
                                        textFieldValue = TextFieldValue(
                                            text = nextVal,
                                            selection = TextRange(nextVal.length)
                                        )
                                        onValueChange(nextVal)
                                        pendingFocusToEnd = true
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        if (activeBirthYear != null) {
                                            withStyle(
                                                SpanStyle(
                                                    color = if (isApplied) MaterialTheme.colorScheme.onPrimary else TealPrimary,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            ) {
                                                append(activeBirthYear)
                                            }
                                            append(" ")
                                            withStyle(
                                                SpanStyle(
                                                    color = if (isApplied) MaterialTheme.colorScheme.onPrimary else SlateText,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append(suggestion.middleDigits)
                                            }
                                            if (remainingAfter != null && remainingAfter > 0) {
                                                withStyle(
                                                    SpanStyle(
                                                        color = if (isApplied) {
                                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                                        } else {
                                                            SlateMuted
                                                        },
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                ) {
                                                    append("…")
                                                }
                                            }
                                        } else {
                                            withStyle(SpanStyle(color = SlateMuted, fontWeight = FontWeight.Normal)) {
                                                append("সাল+")
                                            }
                                            withStyle(SpanStyle(color = SlateText, fontWeight = FontWeight.Bold)) {
                                                append(suggestion.middleDigits)
                                            }
                                        }
                                    },
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                                Surface(
                                    color = if (isApplied) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                    },
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "${bn(suggestion.count.toString())}",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isApplied) MaterialTheme.colorScheme.onPrimary else TealDark,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dynamic remaining-digits guidance below input / suggestions
        val remaining = (17 - cleanDigits.length).coerceAtLeast(0)
        val (statusText, statusBg, statusBorder, statusColor, statusIcon) = when {
            cleanDigits.length == 17 && hasYearMismatch -> Quintuple(
                "১৭ অঙ্ক সম্পূর্ণ — তবে শুরুর সাল (${bn(brnYearPrefix.orEmpty())}) ও জন্মতারিখের সাল (${bn(dobYear.orEmpty())}) ভিন্ন।",
                AmberBg, AmberBorder, AmberNotice, Icons.Rounded.WarningAmber
            )
            cleanDigits.length == 17 -> Quintuple(
                "১৭ অঙ্কের জন্ম নিবন্ধন নম্বর সম্পূর্ণ।",
                EmeraldGrade.copy(alpha = 0.1f), EmeraldGrade.copy(alpha = 0.35f), EmeraldGrade, Icons.Rounded.CheckCircle
            )
            cleanDigits.length in 5..16 -> Quintuple(
                "বাকি ${bn(remaining.toString())} অঙ্ক লিখুন (মোট ১৭ অঙ্কের মধ্যে ${bn(cleanDigits.length.toString())} অঙ্ক দেওয়া হয়েছে)।",
                TealSoft, TealContainer, TealDark, Icons.Rounded.Info
            )
            cleanDigits.length == 4 -> Quintuple(
                "জন্ম সাল ${bn(cleanDigits)} ঠিক আছে — উপরের সাজেশন ট্যাপ করুন অথবা বাকি ১৩ অঙ্ক লিখুন।",
                TealSoft.copy(alpha = 0.7f), TealContainer, TealDark, Icons.Rounded.Info
            )
            cleanDigits.length in 1..3 -> Quintuple(
                "জন্ম সালের আরও ${bn((4 - cleanDigits.length).toString())} অঙ্ক লিখুন (মোট বাকি ${bn(remaining.toString())} অঙ্ক)।",
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), SlateOutline.copy(alpha = 0.55f), SlateMuted, Icons.Rounded.Info
            )
            activeBirthYear != null && suggestions.isNotEmpty() -> Quintuple(
                "সাজেশন ট্যাপ করলে ${bn(activeBirthYear)} + মিডল কোড বসবে, তারপর বাকি অংশ লিখতে পারবেন।",
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f), SlateOutline.copy(alpha = 0.45f), SlateMuted, Icons.Rounded.Info
            )
            else -> return@Column
        }

        Surface(
            color = statusBg,
            border = BorderStroke(0.8.dp, statusBorder),
            shape = RoundedCornerShape(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTag}_hint")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = statusText,
                    fontSize = 10.sp,
                    color = statusColor,
                    lineHeight = 13.5.sp,
                    fontWeight = if (cleanDigits.length in 5..17) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

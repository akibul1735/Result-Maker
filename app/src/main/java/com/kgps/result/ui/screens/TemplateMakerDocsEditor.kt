package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.Settings
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateHeaderLine
import com.kgps.result.TemplateMakerDataBindings
import com.kgps.result.TemplateTextBlock
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.roundToInt

private val TM_TEXT_COLORS = listOf(
    "" to "সাধারণ",
    "#000000" to "কালো",
    "#0F172A" to "গাঢ় ধূসর",
    "#1E3A8A" to "নেভি নীল",
    "#0F766E" to "সবুজাভ",
    "#14532D" to "গাঢ় সবুজ",
    "#7F1D1D" to "মেরুন"
)

private fun parseSwatchColor(hex: String): Color {
    if (hex.isBlank()) return SlateText
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrElse { SlateText }
}

internal fun insertTokenAtCursor(tfv: TextFieldValue, token: String): TextFieldValue {
    val start = tfv.selection.min.coerceIn(0, tfv.text.length)
    val end = tfv.selection.max.coerceIn(0, tfv.text.length)
    val next = tfv.text.substring(0, start) + token + tfv.text.substring(end)
    return TextFieldValue(text = next, selection = TextRange(start + token.length))
}

internal fun wrapSelectionOrInsertMarkup(tfv: TextFieldValue, marker: String): TextFieldValue {
    val start = tfv.selection.min.coerceIn(0, tfv.text.length)
    val end = tfv.selection.max.coerceIn(0, tfv.text.length)
    val selected = tfv.text.substring(start, end)
    val wrapped = if (selected.isNotEmpty()) {
        "$marker$selected$marker"
    } else {
        "$marker$marker"
    }
    val nextText = tfv.text.substring(0, start) + wrapped + tfv.text.substring(end)
    val nextCursor = if (selected.isNotEmpty()) start + wrapped.length else start + marker.length
    return TextFieldValue(text = nextText, selection = TextRange(nextCursor))
}

@Composable
internal fun TmResolvedPreviewStrip(
    rawTemplate: String,
    resolvedPlaceholders: Map<String, String>,
    onBakeFetched: (String) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    val hasToken = rawTemplate.contains("{{")
    if (!hasToken) return

    val result = remember(rawTemplate, resolvedPlaceholders) {
        var missingCount = 0
        val rendered = TemplateMakerDataBindings.resolvePlaceholders(
            raw = rawTemplate,
            values = resolvedPlaceholders,
            preservePageTokens = false,
            onMissing = { missingCount++ }
        )
        rendered to missingCount
    }
    val preview = result.first
    val missingCount = result.second

    Surface(
        color = if (missingCount > 0) AmberBg.copy(alpha = 0.7f) else EmeraldSoft.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (missingCount > 0) AmberBorder else EmeraldGrade.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (missingCount > 0) "কাগজে যেমন দেখাবে (${bn(missingCount.toString())}টি তথ্য ফাঁকা)" else "কাগজে যেমন দেখাবে",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (missingCount > 0) AmberNotice else EmeraldGrade,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "আসল লেখা সরাসরি বসাবেন?",
                                message = "এতে স্বয়ংক্রিয় তথ্য সরে গিয়ে এখনকার আসল লেখাটি সরাসরি বসে যাবে, তারপর ইচ্ছামতো এডিট করতে পারবেন।",
                                confirmLabel = "বসান",
                                isDestructive = false,
                                onConfirm = { onBakeFetched(preview) }
                            )
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("সরাসরি এডিট", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = IndigoOffice)
                }
            }
            Text(
                text = preview.ifBlank { "(সব তথ্য বর্তমানে ফাঁকা)" },
                fontSize = 11.sp,
                color = if (preview.isBlank()) SlateMuted else SlateText,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TmToolbarBtn(
    selected: Boolean,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (selected) TealPrimary else Color.White,
        border = BorderStroke(1.dp, if (selected) TealPrimary else SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            content()
        }
    }
}

@Composable
private fun TmAlignBtn(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    TmToolbarBtn(selected = selected, contentDescription = label, onClick = onClick) {
        Icon(icon, contentDescription = label, tint = if (selected) Color.White else SlateText, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TmDocsToolbar(
    fontPt: Float,
    minPt: Float,
    maxPt: Float,
    stepPt: Float,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    align: TemplateAlign,
    showJustify: Boolean,
    lineHeightMult: Float,
    maxLineHeight: Float,
    spaceBeforePt: Float,
    spaceAfterPt: Float,
    showIndents: Boolean,
    firstLineIndentPt: Float = 0f,
    leftIndentPt: Float = 0f,
    rightIndentPt: Float = 0f,
    colorHex: String,
    isColorMode: Boolean,
    onFontPtChange: (Float) -> Unit,
    onBoldChange: (Boolean) -> Unit,
    onItalicChange: (Boolean) -> Unit,
    onUnderlineChange: (Boolean) -> Unit,
    onAlignChange: (TemplateAlign) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onSpaceBeforeChange: (Float) -> Unit,
    onSpaceAfterChange: (Float) -> Unit,
    onFirstIndentChange: (Float) -> Unit = {},
    onLeftIndentChange: (Float) -> Unit = {},
    onRightIndentChange: (Float) -> Unit = {},
    onColorChange: (String) -> Unit,
    onResetFormat: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    var showExtras by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TmToolbarBtn(
                selected = false,
                enabled = fontPt > minPt + 0.05f,
                contentDescription = "লেখা ছোট",
                onClick = { onFontPtChange((((fontPt - stepPt) * 10f).roundToInt() / 10f).coerceAtLeast(minPt)) }
            ) {
                Text("A-", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (fontPt > minPt + 0.05f) SlateText else SlateMuted)
            }
            Text(
                text = tmNum(fontPt, if (stepPt >= 1f) 0 else 1),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TealDark,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            TmToolbarBtn(
                selected = false,
                enabled = fontPt < maxPt - 0.05f,
                contentDescription = "লেখা বড়",
                onClick = { onFontPtChange((((fontPt + stepPt) * 10f).roundToInt() / 10f).coerceAtMost(maxPt)) }
            ) {
                Text("A+", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (fontPt < maxPt - 0.05f) SlateText else SlateMuted)
            }
            TmToolbarBtn(selected = bold, contentDescription = "মোটা", onClick = { onBoldChange(!bold) }) {
                Icon(Icons.Rounded.FormatBold, contentDescription = "মোটা", tint = if (bold) Color.White else SlateText, modifier = Modifier.size(18.dp))
            }
            TmToolbarBtn(selected = italic, contentDescription = "বাঁকা", onClick = { onItalicChange(!italic) }) {
                Icon(Icons.Rounded.FormatItalic, contentDescription = "বাঁকা", tint = if (italic) Color.White else SlateText, modifier = Modifier.size(18.dp))
            }
            TmToolbarBtn(selected = underline, contentDescription = "নিচে দাগ", onClick = { onUnderlineChange(!underline) }) {
                Icon(Icons.Rounded.FormatUnderlined, contentDescription = "নিচে দাগ", tint = if (underline) Color.White else SlateText, modifier = Modifier.size(18.dp))
            }
            TmAlignBtn(Icons.Rounded.FormatAlignLeft, "বামে", align == TemplateAlign.LEFT) { onAlignChange(TemplateAlign.LEFT) }
            TmAlignBtn(Icons.Rounded.FormatAlignCenter, "মাঝখানে", align == TemplateAlign.CENTER) { onAlignChange(TemplateAlign.CENTER) }
            TmAlignBtn(Icons.Rounded.FormatAlignRight, "ডানে", align == TemplateAlign.RIGHT) { onAlignChange(TemplateAlign.RIGHT) }
            if (showJustify) {
                TmAlignBtn(Icons.Rounded.FormatAlignJustify, "দুই দিক সমান", align == TemplateAlign.JUSTIFY) { onAlignChange(TemplateAlign.JUSTIFY) }
            }
        }

        Surface(
            onClick = { showExtras = !showExtras },
            color = if (showExtras) TealSoft.copy(alpha = 0.65f) else Color.White,
            border = BorderStroke(1.dp, if (showExtras) TealPrimary else SlateOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (showIndents) "আরও সাজসজ্জা (ফাঁকা, সরানো ও রঙ)" else "আরও সাজসজ্জা (ফাঁকা ও রঙ)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealDark
                    )
                }
                Icon(
                    imageVector = if (showExtras) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showExtras) "বন্ধ করুন" else "খুলুন",
                    tint = TealDark,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = showExtras) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isColorMode) {
                    Text("লেখার রঙ", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TM_TEXT_COLORS.forEach { (hex, label) ->
                            val selected = colorHex.equals(hex, ignoreCase = true)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(parseSwatchColor(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) TealPrimary else SlateOutline,
                                        shape = CircleShape
                                    )
                                    .clickable(onClickLabel = label) { onColorChange(hex) }
                            ) {
                                if (hex.isBlank()) {
                                    Text("অ", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "রঙ বদলাতে 'পৃষ্ঠা' ট্যাব থেকে 'রঙিন' চালু করুন।",
                        fontSize = 10.sp,
                        color = SlateMuted
                    )
                }

                val safeLh = lineHeightMult.coerceIn(1.0f, maxLineHeight)
                SummaryStepperRow(
                    label = "লাইনের মাঝের ফাঁকা",
                    valueText = "${bn(String.format(Locale.US, "%.2f", safeLh))}×",
                    onDecrement = { onLineHeightChange((((safeLh - 0.10f) * 100f).roundToInt() / 100f).coerceAtLeast(1.0f)) },
                    onIncrement = { onLineHeightChange((((safeLh + 0.10f) * 100f).roundToInt() / 100f).coerceAtMost(maxLineHeight)) },
                    canDecrement = safeLh > 1.02f,
                    canIncrement = safeLh < maxLineHeight - 0.02f
                )
                SummaryStepperRow(
                    label = "উপরে ফাঁকা",
                    valueText = tmNum(spaceBeforePt),
                    onDecrement = { onSpaceBeforeChange((spaceBeforePt - 2f).coerceAtLeast(0f)) },
                    onIncrement = { onSpaceBeforeChange((spaceBeforePt + 2f).coerceAtMost(48f)) },
                    canDecrement = spaceBeforePt > 0.5f,
                    canIncrement = spaceBeforePt < 47.5f
                )
                SummaryStepperRow(
                    label = "নিচে ফাঁকা",
                    valueText = tmNum(spaceAfterPt),
                    onDecrement = { onSpaceAfterChange((spaceAfterPt - 2f).coerceAtLeast(0f)) },
                    onIncrement = { onSpaceAfterChange((spaceAfterPt + 2f).coerceAtMost(48f)) },
                    canDecrement = spaceAfterPt > 0.5f,
                    canIncrement = spaceAfterPt < 47.5f
                )
                if (showIndents) {
                    SummaryStepperRow(
                        label = "প্রথম লাইন একটু ভেতরে",
                        valueText = tmNum(firstLineIndentPt),
                        onDecrement = { onFirstIndentChange((firstLineIndentPt - 4f).coerceAtLeast(0f)) },
                        onIncrement = { onFirstIndentChange((firstLineIndentPt + 4f).coerceAtMost(72f)) },
                        canDecrement = firstLineIndentPt > 0.5f,
                        canIncrement = firstLineIndentPt < 71.5f
                    )
                    SummaryStepperRow(
                        label = "বাম দিক থেকে ফাঁকা",
                        valueText = tmNum(leftIndentPt),
                        onDecrement = { onLeftIndentChange((leftIndentPt - 4f).coerceAtLeast(0f)) },
                        onIncrement = { onLeftIndentChange((leftIndentPt + 4f).coerceAtMost(120f)) },
                        canDecrement = leftIndentPt > 0.5f,
                        canIncrement = leftIndentPt < 119.5f
                    )
                    SummaryStepperRow(
                        label = "ডান দিক থেকে ফাঁকা",
                        valueText = tmNum(rightIndentPt),
                        onDecrement = { onRightIndentChange((rightIndentPt - 4f).coerceAtLeast(0f)) },
                        onIncrement = { onRightIndentChange((rightIndentPt + 4f).coerceAtMost(120f)) },
                        canDecrement = rightIndentPt > 0.5f,
                        canIncrement = rightIndentPt < 119.5f
                    )
                }
                OutlinedButton(
                    onClick = {
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "সাজসজ্জা আগের মতো করবেন?",
                                message = "আপনার লেখা ঠিক থাকবে, শুধু লেখার আকার, মোটা/বাঁকা, অবস্থান, ফাঁকা জায়গা ও রঙ সাধারণ অবস্থায় ফিরবে।",
                                confirmLabel = "ফেরান",
                                isDestructive = true,
                                onConfirm = onResetFormat
                            )
                        )
                    },
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("সাজসজ্জা আগের মতো করুন", fontSize = 11.5.sp, color = RoseDanger)
                }
            }
        }
    }
}

@Composable
internal fun TmHeaderLineDocsCard(
    index: Int,
    total: Int,
    line: TemplateHeaderLine,
    settings: Settings,
    resolvedPlaceholders: Map<String, String>,
    isColorMode: Boolean,
    initiallyExpanded: Boolean = false,
    onChange: (TemplateHeaderLine) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var showTokenPicker by remember { mutableStateOf(false) }
    var tfv by remember { mutableStateOf(TextFieldValue(line.text)) }
    LaunchedEffect(line.text) {
        if (tfv.text != line.text) {
            tfv = TextFieldValue(line.text, TextRange(line.text.length))
        }
    }

    val resolvedTitle = remember(line.text, resolvedPlaceholders) {
        TemplateMakerDataBindings.resolvePlaceholders(line.text, resolvedPlaceholders).ifBlank { line.text.ifBlank { "খালি লাইন" } }
    }

    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, if (expanded) TealPrimary.copy(alpha = 0.5f) else SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(vertical = 5.dp)) {
                    Text(
                        text = "${bn((index + 1).toString())}. $resolvedTitle",
                        fontSize = 12.sp,
                        fontWeight = if (line.bold) FontWeight.Bold else FontWeight.SemiBold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "আকার ${tmNum(line.fontPt)} · ${tmAlignShortBn(line.align)}",
                        fontSize = 10.sp,
                        color = SlateMuted
                    )
                }
                IconButton(
                    onClick = {
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "লাইনটি মুছবেন?",
                                message = "\"${resolvedTitle.take(45)}\" মুছে ফেলা হবে।",
                                confirmLabel = "মুছুন",
                                isDestructive = true,
                                onConfirm = onDelete
                            )
                        )
                    }
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "লাইন মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "বন্ধ করুন" else "এডিট করুন",
                    tint = SlateMuted,
                    modifier = Modifier.padding(end = 6.dp).size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tfv,
                            onValueChange = { next ->
                                tfv = next
                                if (next.text != line.text) onChange(line.copy(text = next.text))
                            },
                            label = { Text("লেখা", fontSize = 11.sp) },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { showTokenPicker = true },
                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("তথ্য যোগ করুন", fontSize = 11.sp, color = IndigoOffice, fontWeight = FontWeight.SemiBold)
                            }
                            if (total > 1) {
                                Row {
                                    IconButton(enabled = index > 0, onClick = onMoveUp) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", tint = if (index > 0) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(enabled = index < total - 1, onClick = onMoveDown) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", tint = if (index < total - 1) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        TmResolvedPreviewStrip(
                            rawTemplate = line.text,
                            resolvedPlaceholders = resolvedPlaceholders,
                            onBakeFetched = { baked -> onChange(line.copy(text = baked)) },
                            onRequestConfirm = onRequestConfirm
                        )
                        TmDocsToolbar(
                            fontPt = line.fontPt.coerceIn(6f, 34f),
                            minPt = 6f,
                            maxPt = 34f,
                            stepPt = 1f,
                            bold = line.bold,
                            italic = line.italic,
                            underline = line.underline,
                            align = line.align,
                            showJustify = false,
                            lineHeightMult = line.lineHeightMult,
                            maxLineHeight = 2.2f,
                            spaceBeforePt = line.spaceBeforePt,
                            spaceAfterPt = line.spaceAfterPt,
                            showIndents = false,
                            colorHex = line.colorHex,
                            isColorMode = isColorMode,
                            onFontPtChange = { onChange(line.copy(fontPt = it)) },
                            onBoldChange = { onChange(line.copy(bold = it)) },
                            onItalicChange = { onChange(line.copy(italic = it)) },
                            onUnderlineChange = { onChange(line.copy(underline = it)) },
                            onAlignChange = { onChange(line.copy(align = it)) },
                            onLineHeightChange = { onChange(line.copy(lineHeightMult = it)) },
                            onSpaceBeforeChange = { onChange(line.copy(spaceBeforePt = it)) },
                            onSpaceAfterChange = { onChange(line.copy(spaceAfterPt = it)) },
                            onColorChange = { onChange(line.copy(colorHex = it)) },
                            onResetFormat = { onChange(TemplateHeaderLine(text = line.text)) },
                            onRequestConfirm = onRequestConfirm
                        )
                    }
                }
            }
        }
    }

    if (showTokenPicker) {
        TmTokenPickerDialog(
            settings = settings,
            onPickToken = { token ->
                val next = insertTokenAtCursor(tfv, token)
                tfv = next
                onChange(line.copy(text = next.text))
            },
            onDismiss = { showTokenPicker = false }
        )
    }
}

@Composable
internal fun TmTextBlockDocsCard(
    index: Int,
    total: Int,
    canDuplicate: Boolean,
    block: TemplateTextBlock,
    settings: Settings,
    resolvedPlaceholders: Map<String, String>,
    isColorMode: Boolean,
    initiallyExpanded: Boolean = false,
    onChange: (TemplateTextBlock) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var showTokenPicker by remember { mutableStateOf(false) }
    var tfv by remember { mutableStateOf(TextFieldValue(block.text)) }
    LaunchedEffect(block.text) {
        if (tfv.text != block.text) {
            tfv = TextFieldValue(block.text, TextRange(block.text.length))
        }
    }

    val snippet = remember(block.text, resolvedPlaceholders) {
        TemplateMakerDataBindings.resolvePlaceholders(block.text, resolvedPlaceholders)
            .replace("\n", " ")
            .trim()
            .ifBlank { "খালি অনুচ্ছেদ" }
    }

    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, if (expanded) TealPrimary.copy(alpha = 0.5f) else SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(vertical = 5.dp)) {
                    Text(
                        text = "${bn((index + 1).toString())}. $snippet",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "আকার ${tmNum(block.fontPt, 1)} · ${tmAlignShortBn(block.align)}",
                        fontSize = 10.sp,
                        color = SlateMuted
                    )
                }
                IconButton(
                    onClick = {
                        onRequestConfirm(
                            TmConfirmAction(
                                title = "অনুচ্ছেদ মুছবেন?",
                                message = "অনুচ্ছেদ ${bn((index + 1).toString())} স্থায়ীভাবে মুছে ফেলা হবে।",
                                confirmLabel = "মুছুন",
                                isDestructive = true,
                                onConfirm = onDelete
                            )
                        )
                    }
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "অনুচ্ছেদ মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "বন্ধ করুন" else "এডিট করুন",
                    tint = SlateMuted,
                    modifier = Modifier.padding(end = 6.dp).size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Quick style presets
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            TmPresetPill("সাধারণ") {
                                onChange(block.copy(fontPt = 10f, bold = false, italic = false, underline = false, align = TemplateAlign.LEFT, lineHeightMult = 1.40f, firstLineIndentPt = 0f))
                            }
                            TmPresetPill("প্রত্যয়ন পত্র") {
                                onChange(block.copy(fontPt = 12f, bold = false, italic = false, underline = false, align = TemplateAlign.JUSTIFY, lineHeightMult = 1.72f, firstLineIndentPt = 28f, spaceAfterPt = 12f))
                            }
                            TmPresetPill("শিরোনাম") {
                                onChange(block.copy(fontPt = 14f, bold = true, italic = false, underline = true, align = TemplateAlign.CENTER, lineHeightMult = 1.25f, firstLineIndentPt = 0f, spaceAfterPt = 8f))
                            }
                            TmPresetPill("ছোট নোট") {
                                onChange(block.copy(fontPt = 8.5f, bold = false, italic = true, underline = false, align = TemplateAlign.LEFT, lineHeightMult = 1.30f, firstLineIndentPt = 0f))
                            }
                        }

                        OutlinedTextField(
                            value = tfv,
                            onValueChange = { next ->
                                tfv = next
                                if (next.text != block.text) onChange(block.copy(text = next.text))
                            },
                            label = { Text("অনুচ্ছেদের লেখা", fontSize = 11.sp) },
                            minLines = 3,
                            maxLines = 10,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "অংশ সাজান:",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateMuted
                            )
                            TmToolbarBtn(
                                selected = false,
                                contentDescription = "নির্বাচিত অংশ মোটা করুন",
                                onClick = {
                                    val next = wrapSelectionOrInsertMarkup(tfv, "**")
                                    tfv = next
                                    onChange(block.copy(text = next.text))
                                }
                            ) {
                                Text("B", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = SlateText)
                            }
                            TmToolbarBtn(
                                selected = false,
                                contentDescription = "নির্বাচিত অংশের নিচে দাগ",
                                onClick = {
                                    val next = wrapSelectionOrInsertMarkup(tfv, "__")
                                    tfv = next
                                    onChange(block.copy(text = next.text))
                                }
                            ) {
                                Text("U", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateText)
                            }
                            TmToolbarBtn(
                                selected = false,
                                contentDescription = "নির্বাচিত অংশ বাঁকা করুন",
                                onClick = {
                                    val next = wrapSelectionOrInsertMarkup(tfv, "*")
                                    tfv = next
                                    onChange(block.copy(text = next.text))
                                }
                            ) {
                                Text("I", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = SlateText)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { showTokenPicker = true },
                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("তথ্য যোগ করুন", fontSize = 11.sp, color = IndigoOffice, fontWeight = FontWeight.SemiBold)
                            }
                            Row {
                                if (total > 1) {
                                    IconButton(enabled = index > 0, onClick = onMoveUp) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", tint = if (index > 0) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(enabled = index < total - 1, onClick = onMoveDown) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", tint = if (index < total - 1) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (canDuplicate) {
                                    IconButton(onClick = onDuplicate) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "অনুচ্ছেদ কপি", tint = TealDark, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }

                        TmResolvedPreviewStrip(
                            rawTemplate = block.text,
                            resolvedPlaceholders = resolvedPlaceholders,
                            onBakeFetched = { baked -> onChange(block.copy(text = baked)) },
                            onRequestConfirm = onRequestConfirm
                        )

                        TmDocsToolbar(
                            fontPt = block.fontPt.coerceIn(6f, 30f),
                            minPt = 6f,
                            maxPt = 30f,
                            stepPt = 0.5f,
                            bold = block.bold,
                            italic = block.italic,
                            underline = block.underline,
                            align = block.align,
                            showJustify = true,
                            lineHeightMult = block.lineHeightMult,
                            maxLineHeight = 2.4f,
                            spaceBeforePt = block.spaceBeforePt,
                            spaceAfterPt = block.spaceAfterPt,
                            showIndents = true,
                            firstLineIndentPt = block.firstLineIndentPt,
                            leftIndentPt = block.leftIndentPt,
                            rightIndentPt = block.rightIndentPt,
                            colorHex = block.colorHex,
                            isColorMode = isColorMode,
                            onFontPtChange = { onChange(block.copy(fontPt = it)) },
                            onBoldChange = { onChange(block.copy(bold = it)) },
                            onItalicChange = { onChange(block.copy(italic = it)) },
                            onUnderlineChange = { onChange(block.copy(underline = it)) },
                            onAlignChange = { onChange(block.copy(align = it)) },
                            onLineHeightChange = { onChange(block.copy(lineHeightMult = it)) },
                            onSpaceBeforeChange = { onChange(block.copy(spaceBeforePt = it)) },
                            onSpaceAfterChange = { onChange(block.copy(spaceAfterPt = it)) },
                            onFirstIndentChange = { onChange(block.copy(firstLineIndentPt = it)) },
                            onLeftIndentChange = { onChange(block.copy(leftIndentPt = it)) },
                            onRightIndentChange = { onChange(block.copy(rightIndentPt = it)) },
                            onColorChange = { onChange(block.copy(colorHex = it)) },
                            onResetFormat = { onChange(TemplateTextBlock(text = block.text)) },
                            onRequestConfirm = onRequestConfirm
                        )
                    }
                }
            }
        }
    }

    if (showTokenPicker) {
        TmTokenPickerDialog(
            settings = settings,
            onPickToken = { token ->
                val next = insertTokenAtCursor(tfv, token)
                tfv = next
                onChange(block.copy(text = next.text))
            },
            onDismiss = { showTokenPicker = false }
        )
    }
}

@Composable
private fun TmPresetPill(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = TealSoft.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
        }
    }
}

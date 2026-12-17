package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.ResultSummaryColorMode
import com.kgps.result.SavedTemplate
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.TemplateDataSource
import com.kgps.result.TemplateOrientation
import com.kgps.result.TemplatePageSize
import com.kgps.result.bn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TM_MARGIN_MIN = 0.20f
private const val TM_MARGIN_MAX = 1.60f

private fun stepTmMargin(cur: Float, delta: Float): Float =
    (((cur.coerceIn(TM_MARGIN_MIN, TM_MARGIN_MAX) + delta) * 100f).roundToInt() / 100f)
        .coerceIn(TM_MARGIN_MIN, TM_MARGIN_MAX)

private fun fmtTmMargin(v: Float): String =
    "${bn(String.format(Locale.US, "%.2f", v.coerceIn(TM_MARGIN_MIN, TM_MARGIN_MAX)))}″"

@Composable
internal fun TemplateMakerPageTab(
    template: SavedTemplate,
    activeBnFontName: String,
    activeEnFontName: String,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var expandPage by rememberSaveable { mutableStateOf(true) }
    var expandMargin by rememberSaveable { mutableStateOf(false) }
    var expandFont by rememberSaveable { mutableStateOf(false) }

    val allExpanded = expandPage && expandMargin && expandFont
    val colorLabel = if (template.colorMode == ResultSummaryColorMode.COLOR) "রঙিন" else "সাদা-কালো"
    val pageSummary = "${template.pageSize.shortBn} ${template.orientation.shortBn} · $colorLabel"
    val marginSummary = if (template.linkMargins) {
        "${fmtTmMargin(template.marginLeftIn)} সমান"
    } else {
        "উ ${fmtTmMargin(template.marginTopIn)} · নি ${fmtTmMargin(template.marginBottomIn)} · বা ${fmtTmMargin(template.marginLeftIn)} · ডা ${fmtTmMargin(template.marginRightIn)}"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TmTabExpandBar(
            hint = "পৃষ্ঠার মাপ, মার্জিন, রঙ ও ফন্ট",
            allExpanded = allExpanded,
            onToggleAll = {
                val next = !allExpanded
                expandPage = next; expandMargin = next; expandFont = next
            }
        )

        TmCollapsibleGroupCard(
            title = "পৃষ্ঠা ও রঙ",
            summary = pageSummary,
            icon = Icons.Rounded.Description,
            expanded = expandPage,
            onToggle = { expandPage = !expandPage },
            testTag = "template_maker_group_page"
        ) {
            SummarySegmentedRow(
                label = "পৃষ্ঠার মাপ",
                options = TemplatePageSize.entries,
                selected = template.pageSize,
                optionLabel = { it.shortBn },
                onSelect = { onUpdateTemplate(template.copy(pageSize = it)) }
            )
            SummarySegmentedRow(
                label = "পৃষ্ঠার দিক",
                options = TemplateOrientation.entries,
                selected = template.orientation,
                optionLabel = { it.shortBn },
                onSelect = { onUpdateTemplate(template.copy(orientation = it)) }
            )
            SummarySegmentedRow(
                label = "ডকুমেন্টের রঙ",
                options = ResultSummaryColorMode.entries,
                selected = template.colorMode,
                optionLabel = { if (it == ResultSummaryColorMode.COLOR) "রঙিন" else "সাদা-কালো" },
                onSelect = { onUpdateTemplate(template.copy(colorMode = it)) }
            )
            SummarySegmentedRow(
                label = "সংখ্যার ভাষা",
                options = TabulationNumeralMode.entries,
                selected = template.numeralMode,
                optionLabel = { if (it == TabulationNumeralMode.BENGALI) "বাংলা (১২৩)" else "English (123)" },
                onSelect = { onUpdateTemplate(template.copy(numeralMode = it)) }
            )
            SummarySwitchRow(
                title = "পৃষ্ঠার চারপাশে বর্ডার",
                checked = template.showPageBorder,
                onCheckedChange = { onUpdateTemplate(template.copy(showPageBorder = it)) }
            )
            SummarySwitchRow(
                title = "ডেটা টেবিল দেখান",
                checked = template.showTable,
                onCheckedChange = { onUpdateTemplate(template.copy(showTable = it)) }
            )
        }

        TmCollapsibleGroupCard(
            title = "পৃষ্ঠার মার্জিন",
            summary = marginSummary,
            icon = Icons.Rounded.CropFree,
            expanded = expandMargin,
            onToggle = { expandMargin = !expandMargin },
            testTag = "template_maker_group_margin"
        ) {
            val presets = listOf("কম ০.৩৫″" to 0.35f, "মাঝারি ০.৪৫″" to 0.45f, "বেশি ০.৭০″" to 0.70f)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { (label, v) ->
                    val active = abs(template.marginTopIn - v) < 0.01f &&
                        abs(template.marginBottomIn - v) < 0.01f &&
                        abs(template.marginLeftIn - v) < 0.01f &&
                        abs(template.marginRightIn - v) < 0.01f
                    Surface(
                        onClick = {
                            onUpdateTemplate(
                                template.copy(linkMargins = true, marginTopIn = v, marginBottomIn = v, marginLeftIn = v, marginRightIn = v)
                            )
                        },
                        color = if (active) TealPrimary else TealSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            SummarySwitchRow(
                title = "সব দিকে সমান মার্জিন",
                checked = template.linkMargins,
                onCheckedChange = { linked ->
                    if (linked) {
                        val b = template.marginLeftIn.coerceIn(TM_MARGIN_MIN, TM_MARGIN_MAX)
                        onUpdateTemplate(template.copy(linkMargins = true, marginTopIn = b, marginBottomIn = b, marginLeftIn = b, marginRightIn = b))
                    } else {
                        onUpdateTemplate(template.copy(linkMargins = false))
                    }
                }
            )
            if (template.linkMargins) {
                val b = template.marginLeftIn.coerceIn(TM_MARGIN_MIN, TM_MARGIN_MAX)
                SummaryStepperRow(
                    label = "সমান মার্জিন (সব দিক)",
                    valueText = fmtTmMargin(b),
                    onDecrement = {
                        val n = stepTmMargin(b, -0.05f)
                        onUpdateTemplate(template.copy(marginTopIn = n, marginBottomIn = n, marginLeftIn = n, marginRightIn = n))
                    },
                    onIncrement = {
                        val n = stepTmMargin(b, 0.05f)
                        onUpdateTemplate(template.copy(marginTopIn = n, marginBottomIn = n, marginLeftIn = n, marginRightIn = n))
                    },
                    canDecrement = b > TM_MARGIN_MIN + 0.005f,
                    canIncrement = b < TM_MARGIN_MAX - 0.005f
                )
            } else {
                TmMarginRow("উপরের মার্জিন", template.marginTopIn) { onUpdateTemplate(template.copy(marginTopIn = it)) }
                TmMarginRow("নিচের মার্জিন", template.marginBottomIn) { onUpdateTemplate(template.copy(marginBottomIn = it)) }
                TmMarginRow("বাম মার্জিন", template.marginLeftIn) { onUpdateTemplate(template.copy(marginLeftIn = it)) }
                TmMarginRow("ডান মার্জিন", template.marginRightIn) { onUpdateTemplate(template.copy(marginRightIn = it)) }
            }
        }

        TmCollapsibleGroupCard(
            title = "ফন্ট (বাংলা ও ইংরেজি)",
            summary = activeBnFontName,
            icon = Icons.Rounded.TextFields,
            expanded = expandFont,
            onToggle = { expandFont = !expandFont },
            testTag = "template_maker_group_fonts"
        ) {
            CompactOptionDropdown(
                label = "বাংলা ফন্ট",
                valueText = activeBnFontName,
                options = BENGALI_PDF_FONT_LIST,
                isSelected = { it.id == template.bnFontId || (template.bnFontId.isBlank() && it.labelBn.startsWith(activeBnFontName)) },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateTemplate(template.copy(bnFontId = it.id)) }
            )
            CompactOptionDropdown(
                label = "ইংরেজি ফন্ট",
                valueText = activeEnFontName,
                options = ENGLISH_PDF_FONT_LIST,
                isSelected = { it.id == template.enFontId || (template.enFontId.isBlank() && it.labelBn.startsWith(activeEnFontName)) },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateTemplate(template.copy(enFontId = it.id)) }
            )
        }

        OutlinedButton(
            onClick = {
                onRequestConfirm(
                    TmConfirmAction(
                        title = "মার্জিন ও পৃষ্ঠা রিসেট করবেন?",
                        message = "পৃষ্ঠার মাপ (A4 পোর্ট্রেট), মার্জিন (০.৪৫″), রঙ (সাদা-কালো) ও বর্ডার ডিফল্ট মানে ফিরে যাবে।",
                        confirmLabel = "রিসেট করুন",
                        isDestructive = true,
                        onConfirm = {
                            onUpdateTemplate(
                                template.copy(
                                    pageSize = TemplatePageSize.A4,
                                    orientation = TemplateOrientation.PORTRAIT,
                                    linkMargins = true,
                                    marginTopIn = 0.45f,
                                    marginBottomIn = 0.45f,
                                    marginLeftIn = 0.45f,
                                    marginRightIn = 0.45f,
                                    showPageBorder = false,
                                    colorMode = ResultSummaryColorMode.BW
                                )
                            )
                            onShowMessage("পৃষ্ঠা ও মার্জিন ডিফল্টে রিসেট হয়েছে")
                        }
                    )
                )
            },
            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("মার্জিন ও পৃষ্ঠা রিসেট করুন", fontSize = 11.5.sp, color = RoseDanger)
        }
    }
}

@Composable
internal fun TemplateMakerTableTab(
    template: SavedTemplate,
    onEnableTable: () -> Unit,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit,
    onShowMessage: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!template.showTable) {
            TmTableDisabledEmptyCard(
                message = "এই টেমপ্লেটে ডেটা টেবিল বন্ধ আছে। ফন্ট, সারি উচ্চতা বা বর্ডার সাজাতে টেবিল চালু করুন।",
                onEnableTable = onEnableTable
            )
            return
        }

        val tableSummary = buildString {
            append("${bn(String.format(Locale.US, "%.1f", template.safeTableFontPt))} pt")
            append(" · সারি ${bn(template.safeRowHeightPt.roundToInt().toString())} pt")
            if (template.showTotalRow) append(" · মোট সারি")
        }
        var expandStyle by rememberSaveable { mutableStateOf(true) }

        TmCollapsibleGroupCard(
            title = "টেবিল, বর্ডার ও মোট সারি",
            summary = tableSummary,
            icon = Icons.Rounded.TableRows,
            expanded = expandStyle,
            onToggle = { expandStyle = !expandStyle },
            testTag = "template_maker_group_table_style"
        ) {
            SummaryStepperRow(
                label = "হেডার ফন্ট সাইজ",
                valueText = "${bn(String.format(Locale.US, "%.1f", template.safeHeaderFontPt))} pt",
                onDecrement = { onUpdateTemplate(template.copy(headerFontPt = (template.safeHeaderFontPt - 0.5f).coerceAtLeast(6.5f))) },
                onIncrement = { onUpdateTemplate(template.copy(headerFontPt = (template.safeHeaderFontPt + 0.5f).coerceAtMost(14f))) },
                canDecrement = template.safeHeaderFontPt > 6.6f,
                canIncrement = template.safeHeaderFontPt < 13.9f
            )
            SummaryStepperRow(
                label = "ডেটা ফন্ট সাইজ",
                valueText = "${bn(String.format(Locale.US, "%.1f", template.safeTableFontPt))} pt",
                onDecrement = { onUpdateTemplate(template.copy(tableFontPt = (template.safeTableFontPt - 0.5f).coerceAtLeast(6.5f))) },
                onIncrement = { onUpdateTemplate(template.copy(tableFontPt = (template.safeTableFontPt + 0.5f).coerceAtMost(14f))) },
                canDecrement = template.safeTableFontPt > 6.6f,
                canIncrement = template.safeTableFontPt < 13.9f
            )
            SummaryStepperRow(
                label = "হেডার উচ্চতা",
                valueText = "${bn(template.safeHeaderHeightPt.roundToInt().toString())} pt",
                onDecrement = { onUpdateTemplate(template.copy(headerHeightPt = (template.safeHeaderHeightPt - 2f).coerceAtLeast(18f))) },
                onIncrement = { onUpdateTemplate(template.copy(headerHeightPt = (template.safeHeaderHeightPt + 2f).coerceAtMost(72f))) },
                canDecrement = template.safeHeaderHeightPt > 18.5f,
                canIncrement = template.safeHeaderHeightPt < 71.5f
            )
            SummaryStepperRow(
                label = "প্রতি সারির উচ্চতা",
                valueText = "${bn(template.safeRowHeightPt.roundToInt().toString())} pt",
                onDecrement = { onUpdateTemplate(template.copy(rowHeightPt = (template.safeRowHeightPt - 2f).coerceAtLeast(16f))) },
                onIncrement = { onUpdateTemplate(template.copy(rowHeightPt = (template.safeRowHeightPt + 2f).coerceAtMost(64f))) },
                canDecrement = template.safeRowHeightPt > 16.5f,
                canIncrement = template.safeRowHeightPt < 63.5f
            )
            SummaryStepperRow(
                label = "টেবিলের উপরের ফাঁকা",
                valueText = "${bn(template.safeTableTopGapPt.roundToInt().toString())} pt",
                onDecrement = { onUpdateTemplate(template.copy(tableTopGapPt = (template.safeTableTopGapPt - 2f).coerceAtLeast(2f))) },
                onIncrement = { onUpdateTemplate(template.copy(tableTopGapPt = (template.safeTableTopGapPt + 2f).coerceAtMost(48f))) },
                canDecrement = template.safeTableTopGapPt > 2.5f,
                canIncrement = template.safeTableTopGapPt < 47.5f
            )
            SummaryStepperRow(
                label = "বর্ডারের পুরুত্ব",
                valueText = "${bn(String.format(Locale.US, "%.2f", template.safeBorderWidthPt))} pt",
                onDecrement = { onUpdateTemplate(template.copy(borderWidthPt = (template.safeBorderWidthPt - 0.15f).coerceAtLeast(0.35f))) },
                onIncrement = { onUpdateTemplate(template.copy(borderWidthPt = (template.safeBorderWidthPt + 0.15f).coerceAtMost(1.8f))) },
                canDecrement = template.safeBorderWidthPt > 0.36f,
                canIncrement = template.safeBorderWidthPt < 1.79f
            )
            if (template.dataSource == TemplateDataSource.CUSTOM_BLANK) {
                SummaryStepperRow(
                    label = "ন্যূনতম ফাঁকা সারি",
                    valueText = bn(template.safeMinBlankRows.toString()),
                    onDecrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows - 1).coerceAtLeast(1))) },
                    onIncrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows + 1).coerceAtMost(60))) },
                    canDecrement = template.safeMinBlankRows > 1,
                    canIncrement = template.safeMinBlankRows < 60
                )
            }
            SummarySwitchRow(
                title = "হেডার ও মোট ঘরে হালকা শেড",
                checked = template.headerShading,
                onCheckedChange = { onUpdateTemplate(template.copy(headerShading = it)) }
            )
            SummarySwitchRow(
                title = "সারিতে জেব্রা রঙ",
                checked = template.zebraStriping,
                onCheckedChange = { onUpdateTemplate(template.copy(zebraStriping = it)) }
            )
            SummarySwitchRow(
                title = "নিচে মোট (Total) সারি",
                checked = template.showTotalRow,
                onCheckedChange = { onUpdateTemplate(template.copy(showTotalRow = it)) }
            )
            if (template.showTotalRow) {
                OutlinedTextField(
                    value = template.totalLabel,
                    onValueChange = { onUpdateTemplate(template.copy(totalLabel = it)) },
                    label = { Text("মোট সারির লেবেল", fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val maxSpan = template.columns.size.coerceAtLeast(1).coerceAtMost(6)
                SummaryStepperRow(
                    label = "মোট লেবেলের কলাম স্প্যান",
                    valueText = bn(template.totalLabelSpan.coerceIn(1, maxSpan).toString()),
                    onDecrement = { onUpdateTemplate(template.copy(totalLabelSpan = (template.totalLabelSpan - 1).coerceAtLeast(1))) },
                    onIncrement = { onUpdateTemplate(template.copy(totalLabelSpan = (template.totalLabelSpan + 1).coerceAtMost(maxSpan))) },
                    canDecrement = template.totalLabelSpan > 1,
                    canIncrement = template.totalLabelSpan < maxSpan
                )
            }
        }

        OutlinedButton(
            onClick = {
                onRequestConfirm(
                    TmConfirmAction(
                        title = "টেবিলের স্টাইল রিসেট করবেন?",
                        message = "কলাম ও ডেটা ঠিক থাকবে, শুধু ফন্ট সাইজ, উচ্চতা, বর্ডার ও শেড ডিফল্ট মানে ফিরবে।",
                        confirmLabel = "রিসেট করুন",
                        isDestructive = true,
                        onConfirm = {
                            onUpdateTemplate(
                                template.copy(
                                    tableFontPt = 9.5f,
                                    headerFontPt = 9.5f,
                                    rowHeightPt = 24f,
                                    headerHeightPt = 28f,
                                    headerShading = true,
                                    zebraStriping = false,
                                    borderWidthPt = 0.65f,
                                    tableTopGapPt = 8f
                                )
                            )
                            onShowMessage("টেবিল স্টাইল ডিফল্টে রিসেট হয়েছে")
                        }
                    )
                )
            },
            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("টেবিল স্টাইল রিসেট করুন", fontSize = 11.5.sp, color = RoseDanger)
        }
    }
}

@Composable
private fun TmMarginRow(label: String, value: Float, onChange: (Float) -> Unit) {
    val safe = value.coerceIn(TM_MARGIN_MIN, TM_MARGIN_MAX)
    SummaryStepperRow(
        label = label,
        valueText = fmtTmMargin(safe),
        onDecrement = { onChange(stepTmMargin(safe, -0.05f)) },
        onIncrement = { onChange(stepTmMargin(safe, 0.05f)) },
        canDecrement = safe > TM_MARGIN_MIN + 0.005f,
        canIncrement = safe < TM_MARGIN_MAX - 0.005f
    )
}

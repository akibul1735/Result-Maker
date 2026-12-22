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
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.platform.testTag
import com.kgps.result.TemplateBorderStyle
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TmTabExpandBar(
            hint = "কাগজের মাপ, ফাঁকা জায়গা, রঙ ও লেখার ধরন",
            allExpanded = allExpanded,
            onToggleAll = {
                val next = !allExpanded
                expandPage = next; expandMargin = next; expandFont = next
            }
        )

        TmCollapsibleGroupCard(
            title = "কাগজ ও রঙ",
            summary = pageSummary,
            icon = Icons.Rounded.Description,
            expanded = expandPage,
            onToggle = { expandPage = !expandPage },
            testTag = "template_maker_group_page"
        ) {
            SummarySegmentedRow(
                label = "কাগজের মাপ",
                options = TemplatePageSize.entries,
                selected = template.pageSize,
                optionLabel = { it.shortBn },
                onSelect = { onUpdateTemplate(template.copy(pageSize = it)) }
            )
            SummarySegmentedRow(
                label = "কাগজের দিক",
                options = TemplateOrientation.entries,
                selected = template.orientation,
                optionLabel = { it.shortBn },
                onSelect = { onUpdateTemplate(template.copy(orientation = it)) }
            )
            SummarySegmentedRow(
                label = "রঙের ধরন",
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
                title = "কাগজের চারপাশে দাগ (বর্ডার)",
                checked = template.showPageBorder,
                onCheckedChange = { onUpdateTemplate(template.copy(showPageBorder = it)) }
            )
            SummarySwitchRow(
                title = "ছক (টেবিল) দেখান",
                checked = template.showTable,
                onCheckedChange = { onUpdateTemplate(template.copy(showTable = it)) }
            )
            if (!template.showTable) {
                SummarySwitchRow(
                    title = "লেখা বড় হলে পরের পৃষ্ঠায় নিন",
                    checked = template.allowMultiPageText,
                    onCheckedChange = { onUpdateTemplate(template.copy(allowMultiPageText = it)) }
                )
            }
            SummarySwitchRow(
                title = "ছবির ঘর দেখান (পাসপোর্ট সাইজ)",
                checked = template.showPhotoBox,
                onCheckedChange = { onUpdateTemplate(template.copy(showPhotoBox = it)) }
            )
            if (template.showPhotoBox) {
                OutlinedTextField(
                    value = template.photoBoxLabel,
                    onValueChange = { onUpdateTemplate(template.copy(photoBoxLabel = it)) },
                    label = { Text("ছবির ঘরের লেখা", fontSize = 11.5.sp) },
                    placeholder = { Text("ছবি", fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_maker_photo_box_label_input")
                )
            }
        }

        TmCollapsibleGroupCard(
            title = "চারপাশের ফাঁকা জায়গা (মার্জিন)",
            summary = marginSummary,
            icon = Icons.Rounded.CropFree,
            expanded = expandMargin,
            onToggle = { expandMargin = !expandMargin },
            testTag = "template_maker_group_margin"
        ) {
            val presets = listOf("চাপা ০.৩৫″" to 0.35f, "সাধারণ ০.৪৫″" to 0.45f, "চওড়া ০.৭০″" to 0.70f)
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
                title = "চারদিকে সমান ফাঁকা রাখুন",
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
                    label = "সব দিকে সমান",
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
                TmMarginRow("উপরে", template.marginTopIn) { onUpdateTemplate(template.copy(marginTopIn = it)) }
                TmMarginRow("নিচে", template.marginBottomIn) { onUpdateTemplate(template.copy(marginBottomIn = it)) }
                TmMarginRow("বামে", template.marginLeftIn) { onUpdateTemplate(template.copy(marginLeftIn = it)) }
                TmMarginRow("ডানে", template.marginRightIn) { onUpdateTemplate(template.copy(marginRightIn = it)) }
            }
        }

        TmCollapsibleGroupCard(
            title = "লেখার ধরন (ফন্ট)",
            summary = activeBnFontName,
            icon = Icons.Rounded.TextFields,
            expanded = expandFont,
            onToggle = { expandFont = !expandFont },
            testTag = "template_maker_group_fonts"
        ) {
            CompactOptionDropdown(
                label = "বাংলা লেখা",
                valueText = activeBnFontName,
                options = BENGALI_PDF_FONT_LIST,
                isSelected = { it.id == template.bnFontId || (template.bnFontId.isBlank() && it.labelBn.startsWith(activeBnFontName)) },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateTemplate(template.copy(bnFontId = it.id)) }
            )
            CompactOptionDropdown(
                label = "ইংরেজি লেখা",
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
                        title = "আগের অবস্থায় ফেরাবেন?",
                        message = "কাগজের মাপ (A4 লম্বা), মার্জিন (০.৪৫″), রঙ (সাদা-কালো) ও বর্ডার সাধারণ অবস্থায় ফিরে যাবে।",
                        confirmLabel = "ফেরান",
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
                            onShowMessage("কাগজ ও মার্জিন আগের অবস্থায় ফিরেছে")
                        }
                    )
                )
            },
            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("কাগজ ও মার্জিন আগের মতো করুন", fontSize = 11.5.sp, color = RoseDanger)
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!template.showTable) {
            TmTableDisabledEmptyCard(
                message = "এই টেমপ্লেটে ছক (টেবিল) বন্ধ আছে। লেখার আকার, উচ্চতা বা দাগ সাজাতে ছক চালু করুন।",
                onEnableTable = onEnableTable
            )
            return
        }

        val sizeSummary = "লেখা ${tmNum(template.safeTableFontPt, 1)} · লাইন ${tmNum(template.safeRowHeightPt)}"
        val borderSummary = buildList {
            if (template.tableBorderStyle != TemplateBorderStyle.SOLID) add(template.tableBorderStyle.labelBn)
            if (template.autoRowHeight) add("অটো উচ্চতা")
            if (template.headerShading) add("হালকা রঙ")
            if (template.showTotalRow) add("মোট সারি")
        }.joinToString(" · ").ifBlank { "সাধারণ দাগ" }
        var expandSize by rememberSaveable { mutableStateOf(true) }
        var expandLook by rememberSaveable { mutableStateOf(false) }
        val allExpanded = expandSize && expandLook

        TmTabExpandBar(
            hint = "ছকের আকার, উচ্চতা, রঙ ও মোট সারি",
            allExpanded = allExpanded,
            onToggleAll = {
                val next = !allExpanded
                expandSize = next; expandLook = next
            }
        )

        TmCollapsibleGroupCard(
            title = "লেখার আকার ও উচ্চতা",
            summary = sizeSummary,
            icon = Icons.Rounded.TableRows,
            expanded = expandSize,
            onToggle = { expandSize = !expandSize },
            testTag = "template_maker_group_table_style"
        ) {
            SummaryStepperRow(
                label = "উপরের শিরোনামের লেখার আকার",
                valueText = tmNum(template.safeHeaderFontPt, 1),
                onDecrement = { onUpdateTemplate(template.copy(headerFontPt = (template.safeHeaderFontPt - 0.5f).coerceAtLeast(6.5f))) },
                onIncrement = { onUpdateTemplate(template.copy(headerFontPt = (template.safeHeaderFontPt + 0.5f).coerceAtMost(14f))) },
                canDecrement = template.safeHeaderFontPt > 6.6f,
                canIncrement = template.safeHeaderFontPt < 13.9f
            )
            SummaryStepperRow(
                label = "ভেতরের লেখার আকার",
                valueText = tmNum(template.safeTableFontPt, 1),
                onDecrement = { onUpdateTemplate(template.copy(tableFontPt = (template.safeTableFontPt - 0.5f).coerceAtLeast(6.5f))) },
                onIncrement = { onUpdateTemplate(template.copy(tableFontPt = (template.safeTableFontPt + 0.5f).coerceAtMost(14f))) },
                canDecrement = template.safeTableFontPt > 6.6f,
                canIncrement = template.safeTableFontPt < 13.9f
            )
            SummaryStepperRow(
                label = "উপরের ঘরের উচ্চতা",
                valueText = tmNum(template.safeHeaderHeightPt),
                onDecrement = { onUpdateTemplate(template.copy(headerHeightPt = (template.safeHeaderHeightPt - 2f).coerceAtLeast(18f))) },
                onIncrement = { onUpdateTemplate(template.copy(headerHeightPt = (template.safeHeaderHeightPt + 2f).coerceAtMost(72f))) },
                canDecrement = template.safeHeaderHeightPt > 18.5f,
                canIncrement = template.safeHeaderHeightPt < 71.5f
            )
            SummarySwitchRow(
                title = "অটো রো-হাইট (লেখা কাটবে না)",
                checked = template.autoRowHeight,
                onCheckedChange = { onUpdateTemplate(template.copy(autoRowHeight = it)) }
            )
            SummaryStepperRow(
                label = "প্রতি লাইনের উচ্চতা",
                valueText = tmNum(template.safeRowHeightPt),
                onDecrement = { onUpdateTemplate(template.copy(rowHeightPt = (template.safeRowHeightPt - 2f).coerceAtLeast(16f))) },
                onIncrement = { onUpdateTemplate(template.copy(rowHeightPt = (template.safeRowHeightPt + 2f).coerceAtMost(64f))) },
                canDecrement = template.safeRowHeightPt > 16.5f,
                canIncrement = template.safeRowHeightPt < 63.5f
            )
            SummaryStepperRow(
                label = "ছকের উপরে ফাঁকা জায়গা",
                valueText = tmNum(template.safeTableTopGapPt),
                onDecrement = { onUpdateTemplate(template.copy(tableTopGapPt = (template.safeTableTopGapPt - 2f).coerceAtLeast(2f))) },
                onIncrement = { onUpdateTemplate(template.copy(tableTopGapPt = (template.safeTableTopGapPt + 2f).coerceAtMost(48f))) },
                canDecrement = template.safeTableTopGapPt > 2.5f,
                canIncrement = template.safeTableTopGapPt < 47.5f
            )
            if (template.dataSource == TemplateDataSource.CUSTOM_BLANK) {
                SummaryStepperRow(
                    label = "কমপক্ষে কতটি ফাঁকা সারি",
                    valueText = bn(template.safeMinBlankRows.toString()),
                    onDecrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows - 1).coerceAtLeast(1))) },
                    onIncrement = { onUpdateTemplate(template.copy(minBlankRows = (template.safeMinBlankRows + 1).coerceAtMost(60))) },
                    canDecrement = template.safeMinBlankRows > 1,
                    canIncrement = template.safeMinBlankRows < 60
                )
            }
        }

        TmCollapsibleGroupCard(
            title = "দাগ, রঙ ও মোট সারি",
            summary = borderSummary,
            icon = Icons.Rounded.Tune,
            expanded = expandLook,
            onToggle = { expandLook = !expandLook },
            testTag = "template_maker_group_table_look"
        ) {
            CompactOptionDropdown(
                label = "বর্ডার স্টাইল",
                valueText = template.tableBorderStyle.labelBn,
                options = TemplateBorderStyle.entries,
                isSelected = { it == template.tableBorderStyle },
                optionLabel = { it.labelBn },
                onSelect = { onUpdateTemplate(template.copy(tableBorderStyle = it)) }
            )
            if (template.tableBorderStyle != TemplateBorderStyle.NONE) {
                SummaryStepperRow(
                    label = "দাগের মোটা-চিকন",
                    valueText = tmNum(template.safeBorderWidthPt, 2),
                    onDecrement = { onUpdateTemplate(template.copy(borderWidthPt = (template.safeBorderWidthPt - 0.15f).coerceAtLeast(0.35f))) },
                    onIncrement = { onUpdateTemplate(template.copy(borderWidthPt = (template.safeBorderWidthPt + 0.15f).coerceAtMost(1.8f))) },
                    canDecrement = template.safeBorderWidthPt > 0.36f,
                    canIncrement = template.safeBorderWidthPt < 1.79f
                )
            }
            SummarySwitchRow(
                title = "শিরোনাম ও মোট ঘরে হালকা রঙ",
                checked = template.headerShading,
                onCheckedChange = { onUpdateTemplate(template.copy(headerShading = it)) }
            )
            SummarySwitchRow(
                title = "এক লাইন পরপর হালকা রঙ",
                checked = template.zebraStriping,
                onCheckedChange = { onUpdateTemplate(template.copy(zebraStriping = it)) }
            )
            SummarySwitchRow(
                title = "নিচে 'মোট' সারি দেখান",
                checked = template.showTotalRow,
                onCheckedChange = { onUpdateTemplate(template.copy(showTotalRow = it)) }
            )
            if (template.showTotalRow) {
                OutlinedTextField(
                    value = template.totalLabel,
                    onValueChange = { onUpdateTemplate(template.copy(totalLabel = it)) },
                    label = { Text("'মোট' ঘরের লেখা", fontSize = 11.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val maxSpan = template.columns.size.coerceAtLeast(1).coerceAtMost(6)
                SummaryStepperRow(
                    label = "'মোট' লেখা কয়টি ঘর জুড়ে থাকবে",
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
                        title = "ছকের সাজ আগের মতো করবেন?",
                        message = "আপনার কলাম ও লেখা ঠিক থাকবে, শুধু লেখার আকার, উচ্চতা, দাগ ও রঙ সাধারণ অবস্থায় ফিরে যাবে।",
                        confirmLabel = "ফেরান",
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
                            onShowMessage("ছকের সাজ আগের অবস্থায় ফিরেছে")
                        }
                    )
                )
            },
            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("ছকের সাজ আগের মতো করুন", fontSize = 11.5.sp, color = RoseDanger)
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

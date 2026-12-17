package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ResultSummaryColorMode
import com.kgps.result.ResultSummaryHeaderAsset
import com.kgps.result.ResultSummaryLogoColorMode
import com.kgps.result.ResultSummaryPadLineStyle
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateDocumentSpec
import com.kgps.result.TemplateHeaderLine
import com.kgps.result.TemplateMetaItem
import com.kgps.result.TemplateMetaRow
import com.kgps.result.TemplateSignatureSlot
import com.kgps.result.TemplateStarterCatalog
import com.kgps.result.TemplateTextBlock
import com.kgps.result.bn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.IndigoOffice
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

private fun <T> List<T>.swapAt(i: Int, j: Int): List<T> {
    if (i !in indices || j !in indices || i == j) return this
    val copy = toMutableList()
    val tmp = copy[i]
    copy[i] = copy[j]
    copy[j] = tmp
    return copy
}

@Composable
internal fun TemplateMakerHeaderTab(
    template: SavedTemplate,
    settings: Settings,
    docSpec: TemplateDocumentSpec,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    val isColorMode = template.colorMode == ResultSummaryColorMode.COLOR
    var expandPad by rememberSaveable { mutableStateOf(false) }
    var expandHeader by rememberSaveable { mutableStateOf(true) }
    var expandTitle by rememberSaveable { mutableStateOf(false) }
    var expandMeta by rememberSaveable { mutableStateOf(false) }
    var tokenPickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val allExpanded = expandPad && expandHeader && expandTitle && expandMeta
    val padSummary = if (!template.showHeader) {
        "হেডার লুকানো আছে"
    } else {
        val logoCount = (if (template.showLeftLogo) 1 else 0) + (if (template.showRightLogo) 1 else 0)
        "${bn(logoCount.toString())}টি সিল/লোগো · ${if (template.showPadDivider) "দাগ চালু" else "দাগ বন্ধ"}"
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TmTabExpandBar(
            hint = "প্যাড, সিল, হেডার, শিরোনাম ও তথ্য-লাইন",
            allExpanded = allExpanded,
            onToggleAll = {
                val next = !allExpanded
                expandPad = next; expandHeader = next; expandTitle = next; expandMeta = next
            }
        )

        TmCollapsibleGroupCard(
            title = "প্যাড হেডার, সিল ও দাগ",
            summary = padSummary,
            badgeText = if (template.showHeader) "চালু" else "বন্ধ",
            badgeBg = if (template.showHeader) TealSoft else SlateBg,
            badgeFg = if (template.showHeader) TealDark else SlateMuted,
            icon = Icons.Rounded.Verified,
            expanded = expandPad,
            onToggle = { expandPad = !expandPad },
            testTag = "template_maker_group_pad_header"
        ) {
            SummarySwitchRow(
                title = "উপরের হেডার অংশ দেখান",
                checked = template.showHeader,
                onCheckedChange = { onUpdateTemplate(template.copy(showHeader = it)) }
            )
            if (template.showHeader) {
                SummarySegmentedRow(
                    label = "সিল/লোগোর রঙ",
                    options = ResultSummaryLogoColorMode.entries,
                    selected = template.logoColorMode,
                    optionLabel = { it.labelBn },
                    onSelect = { onUpdateTemplate(template.copy(logoColorMode = it)) }
                )
                SummarySwitchRow(
                    title = "বামে সিল / লোগো",
                    checked = template.showLeftLogo,
                    onCheckedChange = { onUpdateTemplate(template.copy(showLeftLogo = it)) }
                )
                if (template.showLeftLogo) {
                    CompactOptionDropdown(
                        label = "বাম পাশের সিল",
                        valueText = template.leftLogoAsset.labelBn,
                        options = ResultSummaryHeaderAsset.entries,
                        isSelected = { it == template.leftLogoAsset },
                        optionLabel = { it.labelBn },
                        onSelect = { onUpdateTemplate(template.copy(leftLogoAsset = it)) }
                    )
                }
                SummarySwitchRow(
                    title = "ডানে সিল / লোগো",
                    checked = template.showRightLogo,
                    onCheckedChange = { onUpdateTemplate(template.copy(showRightLogo = it)) }
                )
                if (template.showRightLogo) {
                    CompactOptionDropdown(
                        label = "ডান পাশের লোগো",
                        valueText = template.rightLogoAsset.labelBn,
                        options = ResultSummaryHeaderAsset.entries,
                        isSelected = { it == template.rightLogoAsset },
                        optionLabel = { it.labelBn },
                        onSelect = { onUpdateTemplate(template.copy(rightLogoAsset = it)) }
                    )
                }
                if (template.showLeftLogo || template.showRightLogo) {
                    SummaryStepperRow(
                        label = "সিল / লোগোর আকার",
                        valueText = "${bn(template.safeLogoSizePt.roundToInt().toString())} pt",
                        onDecrement = { onUpdateTemplate(template.copy(logoSizePt = (template.safeLogoSizePt - 4f).coerceAtLeast(28f))) },
                        onIncrement = { onUpdateTemplate(template.copy(logoSizePt = (template.safeLogoSizePt + 4f).coerceAtMost(88f))) },
                        canDecrement = template.safeLogoSizePt > 28.5f,
                        canIncrement = template.safeLogoSizePt < 87.5f
                    )
                }
                SummarySwitchRow(
                    title = "হেডারের নিচে কালো দাগ (প্যাড)",
                    checked = template.showPadDivider,
                    onCheckedChange = { onUpdateTemplate(template.copy(showPadDivider = it)) }
                )
                if (template.showPadDivider) {
                    CompactOptionDropdown(
                        label = "দাগের ধরন",
                        valueText = template.padDividerStyle.labelBn,
                        options = ResultSummaryPadLineStyle.entries,
                        isSelected = { it == template.padDividerStyle },
                        optionLabel = { it.labelBn },
                        onSelect = { onUpdateTemplate(template.copy(padDividerStyle = it)) }
                    )
                }
                SummaryStepperRow(
                    label = "দাগের পরের স্পেস",
                    valueText = "${bn(template.safePadDividerGapBelowPt.roundToInt().toString())} pt",
                    onDecrement = { onUpdateTemplate(template.copy(padDividerGapBelowPt = (template.safePadDividerGapBelowPt - 4f).coerceAtLeast(4f))) },
                    onIncrement = { onUpdateTemplate(template.copy(padDividerGapBelowPt = (template.safePadDividerGapBelowPt + 4f).coerceAtMost(80f))) },
                    canDecrement = template.safePadDividerGapBelowPt > 4.5f,
                    canIncrement = template.safePadDividerGapBelowPt < 79.5f
                )
            }
        }

        TmCollapsibleGroupCard(
            title = "হেডার লাইন (দাগের উপরে)",
            summary = if (!template.showHeader) "হেডার বন্ধ আছে" else docSpec.headerLines.firstOrNull()?.text?.ifBlank { "খালি লাইন" } ?: "কোনো লাইন নেই",
            badgeText = if (!template.showHeader) "বন্ধ" else bn(template.headerLines.size.toString()),
            badgeBg = if (template.showHeader) TealSoft else SlateBg,
            badgeFg = if (template.showHeader) TealDark else SlateMuted,
            icon = Icons.Rounded.Title,
            expanded = expandHeader,
            onToggle = { expandHeader = !expandHeader },
            testTag = "template_maker_group_header_lines"
        ) {
            if (!template.showHeader) {
                SummarySwitchRow(
                    title = "উপরের হেডার অংশ চালু করুন",
                    checked = false,
                    onCheckedChange = { onUpdateTemplate(template.copy(showHeader = it)) }
                )
            } else {
                template.headerLines.forEachIndexed { idx, line ->
                    TmHeaderLineDocsCard(
                        index = idx,
                        total = template.headerLines.size,
                        line = line,
                        settings = settings,
                        resolvedPlaceholders = docSpec.resolvedPlaceholders,
                        isColorMode = isColorMode,
                        onChange = { next ->
                            onUpdateTemplate(template.copy(headerLines = template.headerLines.mapIndexed { i, l -> if (i == idx) next else l }))
                        },
                        onMoveUp = { onUpdateTemplate(template.copy(headerLines = template.headerLines.swapAt(idx, idx - 1))) },
                        onMoveDown = { onUpdateTemplate(template.copy(headerLines = template.headerLines.swapAt(idx, idx + 1))) },
                        onDelete = { onUpdateTemplate(template.copy(headerLines = template.headerLines.filterIndexed { i, _ -> i != idx })) },
                        onRequestConfirm = onRequestConfirm
                    )
                }
                if (template.headerLines.size < 8) {
                    OutlinedButton(
                        onClick = { onUpdateTemplate(template.copy(headerLines = template.headerLines + TemplateHeaderLine("নতুন লাইন", fontPt = 10.5f))) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("হেডার লাইন যোগ করুন", fontSize = 12.sp)
                    }
                }
            }
        }

        TmCollapsibleGroupCard(
            title = "শিরোনাম লাইন (দাগের নিচে)",
            summary = docSpec.titleLines.firstOrNull()?.text?.ifBlank { "খালি শিরোনাম" } ?: "কোনো শিরোনাম নেই",
            badgeText = bn(template.titleLines.size.toString()),
            icon = Icons.Rounded.Subject,
            expanded = expandTitle,
            onToggle = { expandTitle = !expandTitle },
            testTag = "template_maker_group_title_lines"
        ) {
            template.titleLines.forEachIndexed { idx, line ->
                TmHeaderLineDocsCard(
                    index = idx,
                    total = template.titleLines.size,
                    line = line,
                    settings = settings,
                    resolvedPlaceholders = docSpec.resolvedPlaceholders,
                    isColorMode = isColorMode,
                    onChange = { next ->
                        onUpdateTemplate(template.copy(titleLines = template.titleLines.mapIndexed { i, l -> if (i == idx) next else l }))
                    },
                    onMoveUp = { onUpdateTemplate(template.copy(titleLines = template.titleLines.swapAt(idx, idx - 1))) },
                    onMoveDown = { onUpdateTemplate(template.copy(titleLines = template.titleLines.swapAt(idx, idx + 1))) },
                    onDelete = { onUpdateTemplate(template.copy(titleLines = template.titleLines.filterIndexed { i, _ -> i != idx })) },
                    onRequestConfirm = onRequestConfirm
                )
            }
            if (template.titleLines.size < 5) {
                OutlinedButton(
                    onClick = { onUpdateTemplate(template.copy(titleLines = template.titleLines + TemplateHeaderLine("প্রতিবেদন শিরোনাম", fontPt = 12f, bold = true))) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("শিরোনাম যোগ করুন", fontSize = 12.sp)
                }
            }
        }

        TmCollapsibleGroupCard(
            title = "তথ্য-লাইন (স্মারক / তারিখ / শ্রেণি)",
            summary = if (template.metaRows.isEmpty()) "পাশাপাশি তথ্য যোগ করুন" else "${bn(template.metaRows.size.toString())}টি সারি",
            badgeText = bn(template.metaRows.size.toString()),
            icon = Icons.Rounded.Info,
            expanded = expandMeta,
            onToggle = { expandMeta = !expandMeta },
            testTag = "template_maker_group_meta_rows"
        ) {
            template.metaRows.forEachIndexed { rIdx, row ->
                fun updateRow(transform: (TemplateMetaRow) -> TemplateMetaRow) {
                    onUpdateTemplate(template.copy(metaRows = template.metaRows.mapIndexed { k, r -> if (k == rIdx) transform(r) else r }))
                }
                Surface(
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "সারি ${bn((rIdx + 1).toString())} (${bn(row.items.size.toString())}টি তথ্য)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = SlateText,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    onRequestConfirm(
                                        TmConfirmAction(
                                            title = "তথ্য-লাইন সারি মুছবেন?",
                                            message = "সারি ${bn((rIdx + 1).toString())} মুছে ফেলা হবে।",
                                            confirmLabel = "মুছুন",
                                            isDestructive = true,
                                            onConfirm = {
                                                onUpdateTemplate(template.copy(metaRows = template.metaRows.filterIndexed { i, _ -> i != rIdx }))
                                            }
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "সারি মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                        SummaryStepperRow(
                            label = "ফন্ট সাইজ",
                            valueText = "${bn(String.format(Locale.US, "%.1f", row.fontPt.coerceIn(6.5f, 18f)))} pt",
                            onDecrement = { updateRow { r -> r.copy(fontPt = (r.fontPt - 0.5f).coerceAtLeast(6.5f)) } },
                            onIncrement = { updateRow { r -> r.copy(fontPt = (r.fontPt + 0.5f).coerceAtMost(18f)) } },
                            canDecrement = row.fontPt > 6.7f,
                            canIncrement = row.fontPt < 17.8f
                        )
                        SummaryStepperRow(
                            label = "উপরে ফাঁকা",
                            valueText = "${bn(row.spaceBeforePt.roundToInt().toString())} pt",
                            onDecrement = { updateRow { r -> r.copy(spaceBeforePt = (r.spaceBeforePt - 2f).coerceAtLeast(0f)) } },
                            onIncrement = { updateRow { r -> r.copy(spaceBeforePt = (r.spaceBeforePt + 2f).coerceAtMost(48f)) } },
                            canDecrement = row.spaceBeforePt > 0.5f,
                            canIncrement = row.spaceBeforePt < 47.5f
                        )
                        SummaryStepperRow(
                            label = "নিচে ফাঁকা",
                            valueText = "${bn(row.spaceAfterPt.roundToInt().toString())} pt",
                            onDecrement = { updateRow { r -> r.copy(spaceAfterPt = (r.spaceAfterPt - 2f).coerceAtLeast(0f)) } },
                            onIncrement = { updateRow { r -> r.copy(spaceAfterPt = (r.spaceAfterPt + 2f).coerceAtMost(48f)) } },
                            canDecrement = row.spaceAfterPt > 0.5f,
                            canIncrement = row.spaceAfterPt < 47.5f
                        )
                        row.items.forEachIndexed { iIdx, item ->
                            fun updateItem(transform: (TemplateMetaItem) -> TemplateMetaItem) {
                                updateRow { r -> r.copy(items = r.items.mapIndexed { j, it -> if (j == iIdx) transform(it) else it }) }
                            }
                            Surface(
                                color = Color.White,
                                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = item.label,
                                            onValueChange = { lbl -> updateItem { it.copy(label = lbl) } },
                                            label = { Text("লেবেল", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.85f)
                                        )
                                        OutlinedTextField(
                                            value = item.valueTemplate,
                                            onValueChange = { vt -> updateItem { it.copy(valueTemplate = vt) } },
                                            label = { Text("মান / টোকেন", fontSize = 10.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.15f)
                                        )
                                        IconButton(onClick = { tokenPickerTarget = rIdx to iIdx }) {
                                            Icon(Icons.Rounded.Code, contentDescription = "টোকেন যোগ", tint = IndigoOffice, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TmMiniToggleChip("লেবেল B", item.boldLabel) { updateItem { it.copy(boldLabel = !it.boldLabel) } }
                                        TmMiniToggleChip("মান B", item.boldValue) { updateItem { it.copy(boldValue = !it.boldValue) } }
                                        TmMiniToggleChip("মান U", item.underlineValue) { updateItem { it.copy(underlineValue = !it.underlineValue) } }
                                        TmMiniToggleChip(tmAlignShortBn(item.align), true) {
                                            updateItem { it.copy(align = tmAlignNextBasic(it.align)) }
                                        }
                                        if (row.items.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    onRequestConfirm(
                                                        TmConfirmAction(
                                                            title = "তথ্যটি বাদ দেবেন?",
                                                            message = "\"${item.label.ifBlank { "এই ঘরটি" }}\" মুছে ফেলা হবে।",
                                                            confirmLabel = "বাদ দিন",
                                                            isDestructive = true,
                                                            onConfirm = {
                                                                updateRow { r -> r.copy(items = r.items.filterIndexed { j, _ -> j != iIdx }) }
                                                            }
                                                        )
                                                    )
                                                }
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "তথ্য বাদ দিন", tint = RoseDanger, modifier = Modifier.size(17.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (row.items.size < 5) {
                            OutlinedButton(
                                onClick = { updateRow { r -> r.copy(items = r.items + TemplateMetaItem("তথ্য:", "", TemplateAlign.CENTER)) } },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("নতুন তথ্য যোগ", fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
            if (template.metaRows.size < 8) {
                OutlinedButton(
                    onClick = {
                        val row = TemplateMetaRow(
                            items = listOf(
                                TemplateMetaItem("স্মারক নং:", "", TemplateAlign.LEFT),
                                TemplateMetaItem("তারিখ:", "{{today}}", TemplateAlign.RIGHT)
                            )
                        )
                        onUpdateTemplate(template.copy(metaRows = template.metaRows + row))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("তথ্য-লাইন সারি যোগ করুন", fontSize = 12.sp)
                }
            }
        }
    }

    tokenPickerTarget?.let { (rIdx, iIdx) ->
        TmTokenPickerDialog(
            settings = settings,
            onPickToken = { token ->
                val nextRows = template.metaRows.mapIndexed { kr, row ->
                    if (kr != rIdx) row else row.copy(
                        items = row.items.mapIndexed { ki, it ->
                            if (ki != iIdx) it else it.copy(valueTemplate = it.valueTemplate + token)
                        }
                    )
                }
                onUpdateTemplate(template.copy(metaRows = nextRows))
            },
            onDismiss = { tokenPickerTarget = null }
        )
    }
}

@Composable
internal fun TemplateMakerTextTab(
    template: SavedTemplate,
    settings: Settings,
    docSpec: TemplateDocumentSpec,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    val isColorMode = template.colorMode == ResultSummaryColorMode.COLOR
    var expandIntro by rememberSaveable { mutableStateOf(true) }
    var expandClosing by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TmTabExpandBar(
            hint = "ডক্স এডিটরের মতো লেখা, সাইজ ও প্যারাগ্রাফ",
            allExpanded = expandIntro && expandClosing,
            onToggleAll = {
                val next = !(expandIntro && expandClosing)
                expandIntro = next; expandClosing = next
            }
        )

        TmTextBlocksGroup(
            title = "উপরের অনুচ্ছেদ / বিবরণ",
            icon = Icons.Rounded.Notes,
            expanded = expandIntro,
            onToggle = { expandIntro = !expandIntro },
            blocks = template.introBlocks,
            settings = settings,
            resolvedPlaceholders = docSpec.resolvedPlaceholders,
            isColorMode = isColorMode,
            showCertificateSampleBtn = true,
            testTag = "template_maker_group_intro",
            onChange = { onUpdateTemplate(template.copy(introBlocks = it)) },
            onRequestConfirm = onRequestConfirm
        )

        TmTextBlocksGroup(
            title = "নিচের অনুচ্ছেদ / বিবরণ",
            icon = Icons.Rounded.ShortText,
            expanded = expandClosing,
            onToggle = { expandClosing = !expandClosing },
            blocks = template.closingBlocks,
            settings = settings,
            resolvedPlaceholders = docSpec.resolvedPlaceholders,
            isColorMode = isColorMode,
            showCertificateSampleBtn = false,
            testTag = "template_maker_group_closing",
            onChange = { onUpdateTemplate(template.copy(closingBlocks = it)) },
            onRequestConfirm = onRequestConfirm
        )
    }
}

@Composable
private fun TmTextBlocksGroup(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    blocks: List<TemplateTextBlock>,
    settings: Settings,
    resolvedPlaceholders: Map<String, String>,
    isColorMode: Boolean,
    showCertificateSampleBtn: Boolean,
    testTag: String,
    onChange: (List<TemplateTextBlock>) -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    TmCollapsibleGroupCard(
        title = title,
        summary = blocks.firstOrNull()?.text?.replace("\n", " ")?.trim()?.ifBlank { "খালি অনুচ্ছেদ" } ?: "কোনো অনুচ্ছেদ নেই",
        badgeText = if (blocks.isEmpty()) null else bn(blocks.size.toString()),
        icon = icon,
        expanded = expanded,
        onToggle = onToggle,
        testTag = testTag
    ) {
        blocks.forEachIndexed { idx, block ->
            TmTextBlockDocsCard(
                index = idx,
                total = blocks.size,
                canDuplicate = blocks.size < 10,
                block = block,
                settings = settings,
                resolvedPlaceholders = resolvedPlaceholders,
                isColorMode = isColorMode,
                initiallyExpanded = idx == 0 && blocks.size == 1,
                onChange = { next -> onChange(blocks.mapIndexed { i, it -> if (i == idx) next else it }) },
                onMoveUp = { onChange(blocks.swapAt(idx, idx - 1)) },
                onMoveDown = { onChange(blocks.swapAt(idx, idx + 1)) },
                onDuplicate = {
                    val m = blocks.toMutableList()
                    m.add(idx + 1, block.copy())
                    onChange(m)
                },
                onDelete = { onChange(blocks.filterIndexed { i, _ -> i != idx }) },
                onRequestConfirm = onRequestConfirm
            )
        }
        if (showCertificateSampleBtn && blocks.isEmpty()) {
            OutlinedButton(
                onClick = { onChange(TemplateStarterCatalog.certificateStarter().introBlocks) },
                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("+ প্রত্যয়ন পত্রের নমুনা অনুচ্ছেদ", fontSize = 11.5.sp, color = IndigoOffice, fontWeight = FontWeight.SemiBold)
            }
        }
        if (blocks.size < 10) {
            OutlinedButton(
                onClick = { onChange(blocks + TemplateTextBlock("")) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("অনুচ্ছেদ যোগ করুন", fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun TemplateMakerSignatureTab(
    template: SavedTemplate,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onOpenSignatureHub: () -> Unit,
    onRequestConfirm: (TmConfirmAction) -> Unit
) {
    var expandSig by rememberSaveable { mutableStateOf(true) }
    var expandFooter by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TmTabExpandBar(
            hint = "স্বাক্ষর, সিল, ফুটার ও পৃষ্ঠা নম্বর",
            allExpanded = expandSig && expandFooter,
            onToggleAll = {
                val next = !(expandSig && expandFooter)
                expandSig = next; expandFooter = next
            }
        )

        TmCollapsibleGroupCard(
            title = "স্বাক্ষর ও সিল অংশ",
            summary = if (!template.showSignatures) "বন্ধ করা আছে" else template.signatureSlots.joinToString(", ") { it.title.ifBlank { "স্বাক্ষর" } }.ifBlank { "কোনো স্বাক্ষর নেই" },
            badgeText = if (!template.showSignatures) "বন্ধ" else bn(template.signatureSlots.size.toString()),
            badgeBg = if (template.showSignatures) TealSoft else SlateBg,
            badgeFg = if (template.showSignatures) TealDark else SlateMuted,
            icon = Icons.Rounded.Draw,
            expanded = expandSig,
            onToggle = { expandSig = !expandSig },
            testTag = "template_maker_group_signatures"
        ) {
            SummarySwitchRow(
                title = "স্বাক্ষর অংশ দেখান",
                checked = template.showSignatures,
                onCheckedChange = { onUpdateTemplate(template.copy(showSignatures = it)) }
            )
            if (template.showSignatures) {
                SummaryStepperRow(
                    label = "স্বাক্ষরের উপরের দূরত্ব",
                    valueText = "${bn(template.safeSignatureTopGapPt.roundToInt().toString())} pt",
                    onDecrement = { onUpdateTemplate(template.copy(signatureTopGapPt = (template.safeSignatureTopGapPt - 6f).coerceAtLeast(18f))) },
                    onIncrement = { onUpdateTemplate(template.copy(signatureTopGapPt = (template.safeSignatureTopGapPt + 6f).coerceAtMost(160f))) },
                    canDecrement = template.safeSignatureTopGapPt > 19f,
                    canIncrement = template.safeSignatureTopGapPt < 159f
                )
                template.signatureSlots.forEachIndexed { idx, slot ->
                    SignatureSlotCard(
                        index = idx,
                        total = template.signatureSlots.size,
                        slot = slot,
                        onChange = { next ->
                            onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots.mapIndexed { i, s -> if (i == idx) next else s }))
                        },
                        onMoveUp = { onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots.swapAt(idx, idx - 1))) },
                        onMoveDown = { onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots.swapAt(idx, idx + 1))) },
                        onDelete = {
                            onRequestConfirm(
                                TmConfirmAction(
                                    title = "স্বাক্ষরের স্থান মুছবেন?",
                                    message = "\"${slot.title.ifBlank { "স্বাক্ষর" }}\" মুছে ফেলা হবে।",
                                    confirmLabel = "মুছুন",
                                    isDestructive = true,
                                    onConfirm = {
                                        onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots.filterIndexed { i, _ -> i != idx }))
                                    }
                                )
                            )
                        }
                    )
                }
                if (template.signatureSlots.size < 6) {
                    OutlinedButton(
                        onClick = { onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots + TemplateSignatureSlot("স্বাক্ষর"))) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("স্বাক্ষরের স্থান যোগ করুন", fontSize = 12.sp)
                    }
                }
                OutlinedButton(
                    onClick = onOpenSignatureHub,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("স্বাক্ষর হাব খুলুন", fontSize = 12.sp)
                }
            }
        }

        val footerActive = template.showFooter || template.showPageNumbers
        TmCollapsibleGroupCard(
            title = "ফুটার ও পৃষ্ঠা নম্বর",
            summary = if (footerActive) "ফুটার: ${if (template.showFooter) "চালু" else "বন্ধ"} · পৃষ্ঠা নং: ${if (template.showPageNumbers) "চালু" else "বন্ধ"}" else "সব বন্ধ আছে",
            badgeText = if (footerActive) "চালু" else "বন্ধ",
            badgeBg = if (footerActive) TealSoft else SlateBg,
            badgeFg = if (footerActive) TealDark else SlateMuted,
            icon = Icons.Rounded.ViewAgenda,
            expanded = expandFooter,
            onToggle = { expandFooter = !expandFooter },
            testTag = "template_maker_group_footer"
        ) {
            SummarySwitchRow(
                title = "ফুটার দেখান",
                checked = template.showFooter,
                onCheckedChange = { onUpdateTemplate(template.copy(showFooter = it)) }
            )
            SummarySwitchRow(
                title = "স্বয়ংক্রিয় পৃষ্ঠা নম্বর",
                checked = template.showPageNumbers,
                onCheckedChange = { onUpdateTemplate(template.copy(showPageNumbers = it)) }
            )
            if (footerActive) {
                SummaryStepperRow(
                    label = "ফুটার ফন্ট সাইজ",
                    valueText = "${bn(String.format(Locale.US, "%.1f", template.safeFooterFontPt))} pt",
                    onDecrement = { onUpdateTemplate(template.copy(footerFontPt = (template.safeFooterFontPt - 0.5f).coerceAtLeast(6.5f))) },
                    onIncrement = { onUpdateTemplate(template.copy(footerFontPt = (template.safeFooterFontPt + 0.5f).coerceAtMost(13f))) },
                    canDecrement = template.safeFooterFontPt > 6.7f,
                    canIncrement = template.safeFooterFontPt < 12.8f
                )
                SummarySwitchRow(
                    title = "ফুটার লেখা বোল্ড",
                    checked = template.footerBold,
                    onCheckedChange = { onUpdateTemplate(template.copy(footerBold = it)) }
                )
            }
            if (template.showFooter) {
                OutlinedTextField(
                    value = template.footerLeft,
                    onValueChange = { onUpdateTemplate(template.copy(footerLeft = it)) },
                    label = { Text("বাম ফুটার", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = template.footerCenter,
                    onValueChange = { onUpdateTemplate(template.copy(footerCenter = it)) },
                    label = { Text("মাঝের ফুটার", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = template.footerRight,
                    onValueChange = { onUpdateTemplate(template.copy(footerRight = it)) },
                    label = { Text("ডান ফুটার (ফাঁকা = পৃষ্ঠা নং)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TmMiniToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (active) TealSoft else SlateBg,
        border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (active) TealDark else SlateMuted)
        }
    }
}

@Composable
private fun SignatureSlotCard(
    index: Int,
    total: Int,
    slot: TemplateSignatureSlot,
    onChange: (TemplateSignatureSlot) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, if (open) TealPrimary.copy(alpha = 0.45f) else SlateOutline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { open = !open }
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${bn((index + 1).toString())}. ${slot.title.ifBlank { "স্বাক্ষর" }}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sub = buildString {
                        append(tmAlignShortBn(slot.align))
                        if (slot.useHeadSignatureImage) append(" · ছবি স্বাক্ষর")
                        if (slot.showDate) append(" · তারিখ")
                    }
                    Text(sub, fontSize = 10.sp, color = SlateMuted, maxLines = 1)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "স্বাক্ষর মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                }
                Icon(
                    imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (open) "সংকুচিত করুন" else "এডিট করুন",
                    tint = SlateMuted,
                    modifier = Modifier.padding(end = 6.dp).size(18.dp)
                )
            }
            AnimatedVisibility(visible = open) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (total > 1) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(enabled = index > 0, onClick = onMoveUp) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "বামে নিন", tint = if (index > 0) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                                }
                                IconButton(enabled = index < total - 1, onClick = onMoveDown) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "ডানে নিন", tint = if (index < total - 1) TealDark else SlateMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = slot.title,
                            onValueChange = { onChange(slot.copy(title = it)) },
                            label = { Text("শিরোনাম", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = slot.subtitleLines.joinToString("\n"),
                            onValueChange = { onChange(slot.copy(subtitleLines = it.split("\n"))) },
                            label = { Text("নিচের লাইন (প্রতি লাইনে একটি)", fontSize = 11.sp) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SummarySegmentedRow(
                            label = "অ্যালাইনমেন্ট",
                            options = TemplateAlign.BASIC_3,
                            selected = if (slot.align == TemplateAlign.JUSTIFY) TemplateAlign.CENTER else slot.align,
                            optionLabel = { tmAlignShortBn(it) },
                            onSelect = { onChange(slot.copy(align = it)) }
                        )
                        val safePt = slot.fontPt.coerceIn(6.5f, 16f)
                        SummaryStepperRow(
                            label = "ফন্ট সাইজ",
                            valueText = "${bn(String.format(Locale.US, "%.1f", safePt))} pt",
                            onDecrement = { onChange(slot.copy(fontPt = (safePt - 0.5f).coerceAtLeast(6.5f))) },
                            onIncrement = { onChange(slot.copy(fontPt = (safePt + 0.5f).coerceAtMost(16f))) },
                            canDecrement = safePt > 6.7f,
                            canIncrement = safePt < 15.8f
                        )
                        SummarySwitchRow(title = "শিরোনাম বোল্ড", checked = slot.boldTitle, onCheckedChange = { onChange(slot.copy(boldTitle = it)) })
                        SummarySwitchRow(title = "নিচের লাইন ইটালিক", checked = slot.italicSubtitle, onCheckedChange = { onChange(slot.copy(italicSubtitle = it)) })
                        SummarySwitchRow(title = "উপরে রেখা দেখান", checked = slot.showLine, onCheckedChange = { onChange(slot.copy(showLine = it)) })
                        SummarySwitchRow(title = "প্রধান শিক্ষকের স্বাক্ষরের ছবি", checked = slot.useHeadSignatureImage, onCheckedChange = { onChange(slot.copy(useHeadSignatureImage = it)) })
                        SummarySwitchRow(
                            title = "তারিখ দেখান",
                            checked = slot.showDate,
                            onCheckedChange = { v ->
                                onChange(slot.copy(showDate = v, dateText = if (v && slot.dateText.isBlank()) "{{today}}" else slot.dateText))
                            }
                        )
                        if (slot.showDate) {
                            OutlinedTextField(
                                value = slot.dateText,
                                onValueChange = { onChange(slot.copy(dateText = it)) },
                                label = { Text("তারিখ", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

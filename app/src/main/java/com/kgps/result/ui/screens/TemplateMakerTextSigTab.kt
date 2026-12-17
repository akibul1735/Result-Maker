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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SavedTemplate
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateFieldCatalog
import com.kgps.result.TemplateHeaderLine
import com.kgps.result.TemplateMetaItem
import com.kgps.result.TemplateMetaRow
import com.kgps.result.TemplateSignatureSlot
import com.kgps.result.TemplateTextBlock
import com.kgps.result.bn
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

private fun TemplateAlign.shortLabelBn(): String = when (this) {
    TemplateAlign.LEFT -> "বাম"
    TemplateAlign.CENTER -> "মাঝ"
    TemplateAlign.RIGHT -> "ডান"
}

private fun TemplateAlign.nextAlign(): TemplateAlign = when (this) {
    TemplateAlign.LEFT -> TemplateAlign.CENTER
    TemplateAlign.CENTER -> TemplateAlign.RIGHT
    TemplateAlign.RIGHT -> TemplateAlign.LEFT
}

private fun <T> List<T>.swapAt(i: Int, j: Int): List<T> {
    if (i !in indices || j !in indices || i == j) return this
    val copy = toMutableList()
    val tmp = copy[i]
    copy[i] = copy[j]
    copy[j] = tmp
    return copy
}

@Composable
internal fun TemplateMakerTextSigTab(
    template: SavedTemplate,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onOpenSignatureHub: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var expandTokens by rememberSaveable { mutableStateOf(false) }
    var expandHeader by rememberSaveable { mutableStateOf(false) }
    var expandTitle by rememberSaveable { mutableStateOf(true) }
    var expandMeta by rememberSaveable { mutableStateOf(false) }
    var expandIntro by rememberSaveable { mutableStateOf(false) }
    var expandClosing by rememberSaveable { mutableStateOf(false) }
    var expandSig by rememberSaveable { mutableStateOf(false) }
    var expandFooter by rememberSaveable { mutableStateOf(false) }

    val allExpanded = expandTokens && expandHeader && expandTitle && expandMeta &&
        expandIntro && expandClosing && expandSig && expandFooter

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TmTabExpandBar(
            hint = "যেকোনো লেখা, তথ্য বা স্বাক্ষর যোগ ও বাদ দিন",
            allExpanded = allExpanded,
            onToggleAll = {
                val next = !allExpanded
                expandTokens = next; expandHeader = next; expandTitle = next; expandMeta = next
                expandIntro = next; expandClosing = next; expandSig = next; expandFooter = next
            }
        )

        // 1. Copyable Placeholder Chips (all 21 tokens)
        TmCollapsibleGroupCard(
            title = "অটো-ফিল টোকেন (ট্যাপে কপি)",
            summary = "যেমন {{school_name}} বসালে তথ্য নিজে বসবে",
            badgeText = "${bn(TemplateFieldCatalog.PLACEHOLDER_CHIPS.size.toString())}টি",
            badgeBg = IndigoSoft,
            badgeFg = IndigoOffice,
            iconTint = IndigoOffice,
            iconBg = IndigoSoft,
            icon = Icons.Rounded.Code,
            expanded = expandTokens,
            onToggle = { expandTokens = !expandTokens },
            testTag = "template_maker_group_tokens"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TemplateFieldCatalog.PLACEHOLDER_CHIPS.forEach { (label, token) ->
                    Surface(
                        onClick = {
                            clipboard.setText(AnnotatedString(token))
                            onShowMessage("কপি হয়েছে: $token")
                        },
                        color = TealSoft.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = TealDark)
                        }
                    }
                }
            }
        }

        // 2. Header Lines
        TmCollapsibleGroupCard(
            title = "হেডার লাইন (দাগের উপরে)",
            summary = if (!template.showHeader) "হেডার বন্ধ আছে" else template.headerLines.firstOrNull()?.text?.ifBlank { "খালি লাইন" } ?: "কোনো লাইন নেই",
            badgeText = if (!template.showHeader) "বন্ধ" else bn(template.headerLines.size.toString()),
            badgeBg = if (template.showHeader) TealSoft else SlateBg,
            badgeFg = if (template.showHeader) TealDark else SlateMuted,
            icon = Icons.Rounded.Title,
            expanded = expandHeader,
            onToggle = { expandHeader = !expandHeader },
            testTag = "template_maker_group_header_lines"
        ) {
            SummarySwitchRow(
                title = "উপরের হেডার অংশ দেখান",
                checked = template.showHeader,
                onCheckedChange = { onUpdateTemplate(template.copy(showHeader = it)) }
            )
            if (template.showHeader) {
                template.headerLines.forEachIndexed { idx, line ->
                    HeaderLineEditor(
                        index = idx,
                        total = template.headerLines.size,
                        line = line,
                        onChange = { next ->
                            onUpdateTemplate(template.copy(headerLines = template.headerLines.mapIndexed { i, l -> if (i == idx) next else l }))
                        },
                        onMoveUp = { onUpdateTemplate(template.copy(headerLines = template.headerLines.swapAt(idx, idx - 1))) },
                        onMoveDown = { onUpdateTemplate(template.copy(headerLines = template.headerLines.swapAt(idx, idx + 1))) },
                        onDelete = { onUpdateTemplate(template.copy(headerLines = template.headerLines.filterIndexed { i, _ -> i != idx })) }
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

        // 3. Title Lines
        TmCollapsibleGroupCard(
            title = "শিরোনাম লাইন (দাগের নিচে)",
            summary = template.titleLines.firstOrNull()?.text?.ifBlank { "খালি শিরোনাম" } ?: "কোনো শিরোনাম নেই",
            badgeText = bn(template.titleLines.size.toString()),
            icon = Icons.Rounded.Subject,
            expanded = expandTitle,
            onToggle = { expandTitle = !expandTitle },
            testTag = "template_maker_group_title_lines"
        ) {
            template.titleLines.forEachIndexed { idx, line ->
                HeaderLineEditor(
                    index = idx,
                    total = template.titleLines.size,
                    line = line,
                    onChange = { next ->
                        onUpdateTemplate(template.copy(titleLines = template.titleLines.mapIndexed { i, l -> if (i == idx) next else l }))
                    },
                    onMoveUp = { onUpdateTemplate(template.copy(titleLines = template.titleLines.swapAt(idx, idx - 1))) },
                    onMoveDown = { onUpdateTemplate(template.copy(titleLines = template.titleLines.swapAt(idx, idx + 1))) },
                    onDelete = { onUpdateTemplate(template.copy(titleLines = template.titleLines.filterIndexed { i, _ -> i != idx })) }
                )
            }
            if (template.titleLines.size < 5) {
                OutlinedButton(
                    onClick = { onUpdateTemplate(template.copy(titleLines = template.titleLines + TemplateHeaderLine("প্রতিবেদন শিরোনাম", fontPt = 11.5f, bold = true))) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("শিরোনাম যোগ করুন", fontSize = 12.sp)
                }
            }
        }

        // 4. Meta Info Rows
        TmCollapsibleGroupCard(
            title = "তথ্য-লাইন (স্মারক / তারিখ / শ্রেণি)",
            summary = if (template.metaRows.isEmpty()) "টেবিলের উপরে পাশাপাশি তথ্য যোগ করুন" else "${bn(template.metaRows.size.toString())}টি সারি",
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
                            IconButton(onClick = {
                                onUpdateTemplate(template.copy(metaRows = template.metaRows.filterIndexed { i, _ -> i != rIdx }))
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "সারি মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                        row.items.forEachIndexed { iIdx, item ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = item.label,
                                    onValueChange = { lbl -> updateRow { r -> r.copy(items = r.items.mapIndexed { j, it -> if (j == iIdx) it.copy(label = lbl) else it }) } },
                                    label = { Text("লেবেল", fontSize = 10.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.85f)
                                )
                                OutlinedTextField(
                                    value = item.valueTemplate,
                                    onValueChange = { vt -> updateRow { r -> r.copy(items = r.items.mapIndexed { j, it -> if (j == iIdx) it.copy(valueTemplate = vt) else it }) } },
                                    label = { Text("মান / টোকেন", fontSize = 10.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.1f)
                                )
                                Surface(
                                    onClick = {
                                        updateRow { r -> r.copy(items = r.items.mapIndexed { j, it -> if (j == iIdx) it.copy(align = it.align.nextAlign()) else it }) }
                                    },
                                    color = TealSoft.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(item.align.shortLabelBn(), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                    }
                                }
                                if (row.items.size > 1) {
                                    IconButton(onClick = {
                                        updateRow { r -> r.copy(items = r.items.filterIndexed { j, _ -> j != iIdx }) }
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "তথ্য বাদ দিন", tint = RoseDanger, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                        if (row.items.size < 5) {
                            OutlinedButton(
                                onClick = {
                                    updateRow { r -> r.copy(items = r.items + TemplateMetaItem("তথ্য:", "", TemplateAlign.CENTER)) }
                                },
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
            if (template.metaRows.size < 6) {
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

        // 5 & 6. Intro & Closing Text Blocks
        TextBlocksGroup(
            title = "উপরের বিবরণ (টেবিলের আগে)",
            icon = Icons.Rounded.Notes,
            expanded = expandIntro,
            onToggle = { expandIntro = !expandIntro },
            blocks = template.introBlocks,
            testTag = "template_maker_group_intro",
            onChange = { onUpdateTemplate(template.copy(introBlocks = it)) }
        )
        TextBlocksGroup(
            title = "নিচের বিবরণ (টেবিলের পরে)",
            icon = Icons.Rounded.ShortText,
            expanded = expandClosing,
            onToggle = { expandClosing = !expandClosing },
            blocks = template.closingBlocks,
            testTag = "template_maker_group_closing",
            onChange = { onUpdateTemplate(template.copy(closingBlocks = it)) }
        )

        // 7. Signature Slots (up to 6, collapsible)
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
                        slot = slot,
                        onChange = { next ->
                            onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots.mapIndexed { i, s -> if (i == idx) next else s }))
                        },
                        onDelete = {
                            onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots.filterIndexed { i, _ -> i != idx }))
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

        // 8. Footer & Page Numbers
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
private fun HeaderLineEditor(
    index: Int,
    total: Int,
    line: TemplateHeaderLine,
    onChange: (TemplateHeaderLine) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("লাইন ${bn((index + 1).toString())}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TealDark, modifier = Modifier.weight(1f))
                if (total > 1) {
                    IconButton(enabled = index > 0, onClick = onMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(17.dp))
                    }
                    IconButton(enabled = index < total - 1, onClick = onMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(17.dp))
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "লাইন মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                }
            }
            OutlinedTextField(
                value = line.text,
                onValueChange = { onChange(line.copy(text = it)) },
                label = { Text("লেখা / টোকেন", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SummarySegmentedRow(
                label = "অ্যালাইনমেন্ট",
                options = TemplateAlign.entries,
                selected = line.align,
                optionLabel = { it.shortLabelBn() },
                onSelect = { onChange(line.copy(align = it)) }
            )
            SummaryStepperRow(
                label = "ফন্ট সাইজ",
                valueText = "${bn(line.fontPt.roundToInt().toString())} pt",
                onDecrement = { onChange(line.copy(fontPt = (line.fontPt - 1f).coerceAtLeast(7f))) },
                onIncrement = { onChange(line.copy(fontPt = (line.fontPt + 1f).coerceAtMost(22f))) },
                canDecrement = line.fontPt > 7.5f,
                canIncrement = line.fontPt < 21.5f
            )
            SummarySwitchRow(title = "বোল্ড (Bold)", checked = line.bold, onCheckedChange = { onChange(line.copy(bold = it)) })
            SummarySwitchRow(title = "আন্ডারলাইন", checked = line.underline, onCheckedChange = { onChange(line.copy(underline = it)) })
        }
    }
}

@Composable
private fun TextBlocksGroup(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    blocks: List<TemplateTextBlock>,
    testTag: String,
    onChange: (List<TemplateTextBlock>) -> Unit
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
        blocks.forEachIndexed { idx, b ->
            fun updateBlock(next: TemplateTextBlock) {
                onChange(blocks.mapIndexed { i, it -> if (i == idx) next else it })
            }
            Surface(
                color = SlateBg,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = b.text,
                            onValueChange = { updateBlock(b.copy(text = it)) },
                            label = { Text("অনুচ্ছেদ ${bn((idx + 1).toString())}", fontSize = 11.sp) },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onChange(blocks.filterIndexed { i, _ -> i != idx }) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "অনুচ্ছেদ মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                    SummarySegmentedRow(
                        label = "অ্যালাইনমেন্ট",
                        options = TemplateAlign.entries,
                        selected = b.align,
                        optionLabel = { it.shortLabelBn() },
                        onSelect = { updateBlock(b.copy(align = it)) }
                    )
                    SummaryStepperRow(
                        label = "ফন্ট সাইজ",
                        valueText = "${bn(String.format(Locale.US, "%.1f", b.fontPt))} pt",
                        onDecrement = { updateBlock(b.copy(fontPt = (b.fontPt - 0.5f).coerceAtLeast(7f))) },
                        onIncrement = { updateBlock(b.copy(fontPt = (b.fontPt + 0.5f).coerceAtMost(16f))) },
                        canDecrement = b.fontPt > 7.2f,
                        canIncrement = b.fontPt < 15.8f
                    )
                    SummarySwitchRow(title = "বোল্ড (Bold)", checked = b.bold, onCheckedChange = { updateBlock(b.copy(bold = it)) })
                }
            }
        }
        if (blocks.size < 6) {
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
private fun SignatureSlotCard(
    index: Int,
    slot: TemplateSignatureSlot,
    onChange: (TemplateSignatureSlot) -> Unit,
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
                        append(slot.align.shortLabelBn())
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
                            options = TemplateAlign.entries,
                            selected = slot.align,
                            optionLabel = { it.shortLabelBn() },
                            onSelect = { onChange(slot.copy(align = it)) }
                        )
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

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealSoft
import kotlin.math.roundToInt

@Composable
internal fun TemplateMakerTextSigTab(
    template: SavedTemplate,
    onUpdateTemplate: (SavedTemplate) -> Unit,
    onOpenSignatureHub: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Copyable Placeholder Chips
        SummarySectionCard(
            title = "অটো-ফিল টোকেন (ট্যাপ করে কপি)",
            subtitle = "যেমন {{school_name}} বসালে আপনার বিদ্যালয়ের নাম নিজে থেকে চলে আসবে।"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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
        SummarySectionCard(title = "হেডার লাইন (দাগের উপরে)") {
            template.headerLines.forEachIndexed { idx, line ->
                HeaderLineEditor(
                    index = idx,
                    line = line,
                    onChange = { next ->
                        onUpdateTemplate(template.copy(headerLines = template.headerLines.mapIndexed { i, l -> if (i == idx) next else l }))
                    },
                    onDelete = {
                        onUpdateTemplate(template.copy(headerLines = template.headerLines.filterIndexed { i, _ -> i != idx }))
                    }
                )
            }
            if (template.headerLines.size < 8) {
                OutlinedButton(
                    onClick = {
                        onUpdateTemplate(template.copy(headerLines = template.headerLines + TemplateHeaderLine("নতুন লাইন", fontPt = 10.5f)))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("হেডার লাইন যোগ করুন", fontSize = 12.sp)
                }
            }
        }

        // 3. Title Lines
        SummarySectionCard(title = "শিরোনাম লাইন (দাগের নিচে)") {
            template.titleLines.forEachIndexed { idx, line ->
                HeaderLineEditor(
                    index = idx,
                    line = line,
                    onChange = { next ->
                        onUpdateTemplate(template.copy(titleLines = template.titleLines.mapIndexed { i, l -> if (i == idx) next else l }))
                    },
                    onDelete = {
                        onUpdateTemplate(template.copy(titleLines = template.titleLines.filterIndexed { i, _ -> i != idx }))
                    }
                )
            }
            if (template.titleLines.size < 5) {
                OutlinedButton(
                    onClick = {
                        onUpdateTemplate(template.copy(titleLines = template.titleLines + TemplateHeaderLine("প্রতিবেদন শিরোনাম", fontPt = 11.5f, bold = true)))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("শিরোনাম যোগ করুন", fontSize = 12.sp)
                }
            }
        }

        // 4. Meta Info Rows
        SummarySectionCard(
            title = "তথ্য-লাইন (স্মারক / তারিখ / শ্রেণি)",
            subtitle = "টেবিলের উপরে পাশাপাশি তথ্য দেখাতে চাইলে যোগ করুন।"
        ) {
            template.metaRows.forEachIndexed { rIdx, row ->
                Surface(
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("সারি ${bn((rIdx + 1).toString())}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                onUpdateTemplate(template.copy(metaRows = template.metaRows.filterIndexed { i, _ -> i != rIdx }))
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                        row.items.forEachIndexed { iIdx, item ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = item.label,
                                    onValueChange = { lbl ->
                                        val nextItems = row.items.mapIndexed { j, it -> if (j == iIdx) it.copy(label = lbl) else it }
                                        onUpdateTemplate(template.copy(metaRows = template.metaRows.mapIndexed { k, r -> if (k == rIdx) r.copy(items = nextItems) else r }))
                                    },
                                    label = { Text("লেবেল", fontSize = 10.5.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                                OutlinedTextField(
                                    value = item.valueTemplate,
                                    onValueChange = { vt ->
                                        val nextItems = row.items.mapIndexed { j, it -> if (j == iIdx) it.copy(valueTemplate = vt) else it }
                                        onUpdateTemplate(template.copy(metaRows = template.metaRows.mapIndexed { k, r -> if (k == rIdx) r.copy(items = nextItems) else r }))
                                    },
                                    label = { Text("মান / টোকেন", fontSize = 10.5.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.2f)
                                )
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
                    Text("তথ্য-লাইন যোগ করুন", fontSize = 12.sp)
                }
            }
        }

        // 5. Intro & Closing Text Blocks
        TextBlocksCard(
            title = "উপরের বিবরণ / নোট (টেবিলের আগে)",
            blocks = template.introBlocks,
            onChange = { onUpdateTemplate(template.copy(introBlocks = it)) }
        )
        TextBlocksCard(
            title = "নিচের বিবরণ / নোট (টেবিলের পরে)",
            blocks = template.closingBlocks,
            onChange = { onUpdateTemplate(template.copy(closingBlocks = it)) }
        )

        // 6. Signature Slots
        SummarySectionCard(title = "স্বাক্ষর অংশ") {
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
                    fun updateSlot(transform: (TemplateSignatureSlot) -> TemplateSignatureSlot) {
                        onUpdateTemplate(
                            template.copy(signatureSlots = template.signatureSlots.mapIndexed { i, s -> if (i == idx) transform(s) else s })
                        )
                    }
                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("স্বাক্ষর ${bn((idx + 1).toString())}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TealDark, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots.filterIndexed { i, _ -> i != idx }))
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "স্বাক্ষর মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                            OutlinedTextField(
                                value = slot.title,
                                onValueChange = { txt -> updateSlot { it.copy(title = txt) } },
                                label = { Text("শিরোনাম", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = slot.subtitleLines.joinToString("\n"),
                                onValueChange = { txt -> updateSlot { it.copy(subtitleLines = txt.split("\n")) } },
                                label = { Text("নিচের লাইন (প্রতি লাইনে একটি)", fontSize = 11.sp) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            SummarySwitchRow(
                                title = "উপরে রেখা দেখান",
                                checked = slot.showLine,
                                onCheckedChange = { v -> updateSlot { it.copy(showLine = v) } }
                            )
                            SummarySwitchRow(
                                title = "প্রধান শিক্ষকের স্বাক্ষরের ছবি",
                                checked = slot.useHeadSignatureImage,
                                onCheckedChange = { v -> updateSlot { it.copy(useHeadSignatureImage = v) } }
                            )
                            SummarySwitchRow(
                                title = "তারিখ দেখান",
                                checked = slot.showDate,
                                onCheckedChange = { v ->
                                    updateSlot { it.copy(showDate = v, dateText = if (v && it.dateText.isBlank()) "{{today}}" else it.dateText) }
                                }
                            )
                            if (slot.showDate) {
                                OutlinedTextField(
                                    value = slot.dateText,
                                    onValueChange = { txt -> updateSlot { it.copy(dateText = txt) } },
                                    label = { Text("তারিখ", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                if (template.signatureSlots.size < 4) {
                    OutlinedButton(
                        onClick = {
                            onUpdateTemplate(template.copy(signatureSlots = template.signatureSlots + TemplateSignatureSlot("স্বাক্ষর")))
                        },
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

        // 7. Footer
        SummarySectionCard(title = "ফুটার ও পৃষ্ঠা নম্বর") {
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
    line: TemplateHeaderLine,
    onChange: (TemplateHeaderLine) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = line.text,
                    onValueChange = { onChange(line.copy(text = it)) },
                    label = { Text("লাইন ${bn((index + 1).toString())}", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "লাইন মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                }
            }
            SummaryStepperRow(
                label = "ফন্ট সাইজ",
                valueText = "${bn(line.fontPt.roundToInt().toString())} pt",
                onDecrement = { onChange(line.copy(fontPt = (line.fontPt - 1f).coerceAtLeast(7f))) },
                onIncrement = { onChange(line.copy(fontPt = (line.fontPt + 1f).coerceAtMost(22f))) },
                canDecrement = line.fontPt > 7.5f,
                canIncrement = line.fontPt < 21.5f
            )
            SummarySwitchRow(
                title = "বোল্ড (Bold)",
                checked = line.bold,
                onCheckedChange = { onChange(line.copy(bold = it)) }
            )
            SummarySwitchRow(
                title = "আন্ডারলাইন",
                checked = line.underline,
                onCheckedChange = { onChange(line.copy(underline = it)) }
            )
        }
    }
}

@Composable
private fun TextBlocksCard(
    title: String,
    blocks: List<TemplateTextBlock>,
    onChange: (List<TemplateTextBlock>) -> Unit
) {
    SummarySectionCard(title = title) {
        blocks.forEachIndexed { idx, b ->
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = b.text,
                    onValueChange = { txt -> onChange(blocks.mapIndexed { i, it -> if (i == idx) it.copy(text = txt) else it }) },
                    label = { Text("অনুচ্ছেদ ${bn((idx + 1).toString())}", fontSize = 11.sp) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onChange(blocks.filterIndexed { i, _ -> i != idx }) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (blocks.size < 5) {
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

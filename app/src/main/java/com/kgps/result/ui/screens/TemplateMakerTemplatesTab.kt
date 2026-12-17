package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SavedTemplate
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@Composable
internal fun TemplateMakerTemplatesTab(
    templates: List<SavedTemplate>,
    activeTemplate: SavedTemplate,
    isApiKeyConfigured: Boolean,
    isAnalyzing: Boolean,
    extraNote: String,
    documentEnhance: Boolean,
    onExtraNoteChange: (String) -> Unit,
    onDocumentEnhanceChange: (Boolean) -> Unit,
    onPickPhoto: () -> Unit,
    onPickPdfOrFile: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onRenameActive: (String) -> Unit,
    onSelectTemplate: (SavedTemplate) -> Unit,
    onDuplicateTemplate: (SavedTemplate) -> Unit,
    onRequestDeleteTemplate: (SavedTemplate) -> Unit,
    onCreateBlank: () -> Unit,
    onCreateRosterStarter: () -> Unit,
    onCreateSummaryStarter: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. AI Image / PDF Format Scanner Card
        SummarySectionCard(
            title = "ছবি / PDF থেকে নতুন টেমপ্লেট (AI)",
            subtitle = "শুধু ফরমেটের কাঠামো API-তে পাঠানো হবে; শিক্ষার্থীর মূল তথ্য সম্পূর্ণ অফলাইনেই বসবে।"
        ) {
            if (!isApiKeyConfigured) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ছবি দেখে ফরমেট তৈরি করতে আপনার API Key সেট করা প্রয়োজন। (নিচে আগে থেকেই থাকা বা খালি টেমপ্লেট সম্পূর্ণ অফলাইনে ব্যবহার করতে পারবেন।)",
                            fontSize = 11.5.sp,
                            color = SlateText
                        )
                        Button(
                            onClick = onOpenAiSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberNotice),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("template_maker_open_ai_settings_btn")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("API Key সেট করুন", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = extraNote,
                    onValueChange = onExtraNoteChange,
                    label = { Text("অতিরিক্ত নির্দেশনা (ঐচ্ছিক)", fontSize = 11.5.sp) },
                    placeholder = { Text("যেমন: ৫ম শ্রেণির বৃত্তি তালিকা, ল্যান্ডস্কেপ রাখুন", fontSize = 11.5.sp) },
                    singleLine = true,
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_maker_ai_note_input")
                )

                SummarySwitchRow(
                    title = "ছবি সোজা ও স্পষ্ট করুন",
                    subtitle = "বাঁকা বা কম আলোর কাগজের ছবির জন্য চালু রাখুন",
                    checked = documentEnhance,
                    onCheckedChange = { if (!isAnalyzing) onDocumentEnhanceChange(it) }
                )

                if (isAnalyzing) {
                    Surface(
                        color = TealSoft.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "AI ফরমেট, কলাম, স্পেসিং ও স্বাক্ষর বিশ্লেষণ করছে...",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark
                                )
                            }
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = TealPrimary)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onPickPhoto,
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("template_maker_scan_photo_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "ছবি বাছুন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onPickPdfOrFile,
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("template_maker_scan_file_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "PDF / ফাইল",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = IndigoOffice,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Active Template Name
        SummarySectionCard(title = "বর্তমান টেমপ্লেটের নাম") {
            OutlinedTextField(
                value = activeTemplate.name,
                onValueChange = onRenameActive,
                label = { Text("টেমপ্লেটের নাম", fontSize = 11.5.sp) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("template_maker_name_input")
            )
            Text(
                text = "সব পরিবর্তন স্বয়ংক্রিয়ভাবে অফলাইনে সংরক্ষিত হয়।",
                fontSize = 10.5.sp,
                color = SlateMuted
            )
        }

        // 3. Saved Templates Library
        SummarySectionCard(
            title = "সংরক্ষিত টেমপ্লেট (${bn(templates.size.toString())})",
            subtitle = "একবার তৈরি করলে পরের বার API ছাড়াই অফলাইনে ব্যবহার করা যাবে।"
        ) {
            templates.forEach { tpl ->
                val isSelected = tpl.id == activeTemplate.id
                Surface(
                    color = if (isSelected) TealSoft.copy(alpha = 0.7f) else SlateBg,
                    border = BorderStroke(1.dp, if (isSelected) TealPrimary else SlateOutline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTemplate(tpl) }
                        .testTag("template_maker_item_${tpl.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = tpl.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = if (isSelected) TealDark else SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tpl.pageSize.shortBn} ${tpl.orientation.shortBn} · ${tpl.dataSource.shortBn} · ${bn(tpl.columns.size.toString())} কলাম",
                                fontSize = 10.5.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDuplicateTemplate(tpl) }) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "কপি করুন",
                                tint = TealDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (templates.size > 1) {
                            IconButton(onClick = { onRequestDeleteTemplate(tpl) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "মুছুন",
                                    tint = RoseDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onCreateBlank,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("template_maker_new_blank_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("নতুন খালি ছক তৈরি করুন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCreateRosterStarter,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("+ শিক্ষার্থী নমুনা", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onCreateSummaryStarter,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("+ শ্রেণি সারাংশ", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

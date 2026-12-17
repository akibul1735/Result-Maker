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
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.kgps.result.ui.theme.IndigoSoft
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
    effectiveAiModel: String,
    isAnalyzing: Boolean,
    extraNote: String,
    documentEnhance: Boolean,
    focusScanRequest: Int,
    onExtraNoteChange: (String) -> Unit,
    onDocumentEnhanceChange: (Boolean) -> Unit,
    onOpenModelPicker: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickPdfOrFile: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onRenameActive: (String) -> Unit,
    onSelectTemplate: (SavedTemplate) -> Unit,
    onDuplicateTemplate: (SavedTemplate) -> Unit,
    onRequestDeleteTemplate: (SavedTemplate) -> Unit,
    onCreateBlank: () -> Unit,
    onCreateRosterStarter: () -> Unit,
    onCreateSummaryStarter: () -> Unit,
    onCreateCertificateStarter: () -> Unit
) {
    var expandAi by rememberSaveable { mutableStateOf(true) }
    var expandLibrary by rememberSaveable { mutableStateOf(true) }
    var expandStarters by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(focusScanRequest) {
        if (focusScanRequest > 0) {
            expandAi = true
            expandLibrary = false
            expandStarters = false
        }
    }

    val allExpanded = expandAi && expandLibrary && expandStarters

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TmTabExpandBar(
            hint = "সব পরিবর্তন অফলাইনে সংরক্ষিত হয়",
            allExpanded = allExpanded,
            onToggleAll = {
                val target = !allExpanded
                expandAi = target
                expandLibrary = target
                expandStarters = target
            }
        )

        // 1. AI Image / PDF Format Scanner
        TmCollapsibleGroupCard(
            title = "ছবি / PDF থেকে AI স্ক্যান",
            summary = if (isApiKeyConfigured) "মডেল: ${tmShortModelLabel(effectiveAiModel)}" else "API Key সেট করা নেই",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = IndigoOffice,
            iconBg = IndigoSoft,
            badgeText = "AI",
            badgeBg = IndigoSoft,
            badgeFg = IndigoOffice,
            expanded = expandAi,
            onToggle = { expandAi = !expandAi }
        ) {
            if (!isApiKeyConfigured) {
                Surface(
                    color = AmberBg,
                    border = BorderStroke(1.dp, AmberBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ছবি দেখে ফরমেট তৈরি করতে আপনার API Key সেট করা প্রয়োজন। নিচের সংরক্ষিত বা খালি টেমপ্লেট সম্পূর্ণ অফলাইনে ব্যবহার করা যাবে।",
                            fontSize = 11.5.sp,
                            color = SlateText
                        )
                        Button(
                            onClick = onOpenAiSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberNotice),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_maker_open_ai_settings_btn")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("API Key সেট করুন", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            } else {
                Surface(
                    color = IndigoSoft.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                            Text("ব্যবহৃত AI মডেল", fontSize = 9.5.sp, color = SlateMuted)
                            Text(
                                text = effectiveAiModel.ifBlank { "কোনো মডেল নির্বাচিত নেই" },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IndigoOffice,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = onOpenModelPicker, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("বদলান / ফেচ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IndigoOffice)
                        }
                    }
                }

                OutlinedTextField(
                    value = extraNote,
                    onValueChange = onExtraNoteChange,
                    label = { Text("অতিরিক্ত নির্দেশনা (ঐচ্ছিক)", fontSize = 11.5.sp) },
                    placeholder = { Text("যেমন: ৫ম শ্রেণির বৃত্তি তালিকা, ল্যান্ডস্কেপ", fontSize = 11.5.sp) },
                    singleLine = true,
                    enabled = !isAnalyzing,
                    modifier = Modifier.fillMaxWidth().testTag("template_maker_ai_note_input")
                )

                SummarySwitchRow(
                    title = "ছবি সোজা ও স্পষ্ট করুন",
                    checked = documentEnhance,
                    onCheckedChange = { if (!isAnalyzing) onDocumentEnhanceChange(it) }
                )

                if (isAnalyzing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = IndigoOffice)
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPickPhoto,
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("template_maker_scan_photo_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("ছবি বাছুন", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPickPdfOrFile,
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("template_maker_scan_file_btn")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("PDF / ফাইল", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = IndigoOffice, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 2. Saved Templates Library + Active Name
        TmCollapsibleGroupCard(
            title = "সংরক্ষিত টেমপ্লেট",
            summary = activeTemplate.name.ifBlank { "নামহীন" },
            icon = Icons.Rounded.FolderOpen,
            badgeText = "${bn(templates.size.toString())}টি",
            expanded = expandLibrary,
            onToggle = { expandLibrary = !expandLibrary }
        ) {
            OutlinedTextField(
                value = activeTemplate.name,
                onValueChange = onRenameActive,
                label = { Text("বর্তমান টেমপ্লেটের নাম", fontSize = 11.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("template_maker_name_input")
            )
            templates.forEach { tpl ->
                val isSelected = tpl.id == activeTemplate.id
                val visCols = tpl.columns.count { it.visible }.coerceAtLeast(if (tpl.columns.isEmpty()) 0 else 1)
                Surface(
                    color = if (isSelected) TealSoft.copy(alpha = 0.7f) else SlateBg,
                    border = BorderStroke(1.dp, if (isSelected) TealPrimary else SlateOutline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectTemplate(tpl) }.testTag("template_maker_item_${tpl.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                            Text(
                                text = tpl.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (isSelected) TealDark else SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val colPart = if (tpl.showTable) "${bn(visCols.toString())} কলাম" else "প্রত্যয়ন / লেখা"
                            Text(
                                text = "${tpl.pageSize.shortBn} ${tpl.orientation.shortBn} · ${tpl.dataSource.shortBn} · $colPart",
                                fontSize = 10.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDuplicateTemplate(tpl) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি করুন", tint = TealDark, modifier = Modifier.size(18.dp))
                        }
                        if (templates.size > 1) {
                            IconButton(onClick = { onRequestDeleteTemplate(tpl) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 3. New / Starter Templates
        TmCollapsibleGroupCard(
            title = "নতুন ছক / রেডিমেড নমুনা",
            summary = "খালি ছক, প্রত্যয়ন পত্র, তালিকা, সারাংশ",
            icon = Icons.Rounded.AddBox,
            expanded = expandStarters,
            onToggle = { expandStarters = !expandStarters }
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCreateBlank,
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("template_maker_new_blank_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("খালি ছক", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCreateCertificateStarter,
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("template_maker_new_certificate_btn")
                ) {
                    Text("+ প্রত্যয়ন পত্র", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice, maxLines = 1)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCreateRosterStarter,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("+ শিক্ষার্থী তালিকা", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

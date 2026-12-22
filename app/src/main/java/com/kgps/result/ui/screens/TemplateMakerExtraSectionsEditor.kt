package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SavedTemplate
import com.kgps.result.TemplateColumnDef
import com.kgps.result.TemplateExtraSection
import com.kgps.result.TemplateExtraSectionKind
import com.kgps.result.bn
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplateMakerExtraSectionsEditor(
    template: SavedTemplate,
    onUpdateTemplate: (SavedTemplate) -> Unit
) {
    val sections = template.extraSections

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "অতিরিক্ত সেকশন (ছক, তালিকা, অনুচ্ছেদ, ছবি)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TealDark
        )
        Text(
            text = "মূল ছকের নিচে দ্বিতীয় ছক, টিক-চিহ্নের তালিকা, বাড়তি নোট বা পাসপোর্ট ছবির ঘর যোগ করুন।",
            fontSize = 11.sp,
            color = SlateMuted
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple(TemplateExtraSectionKind.TEXT, "অনুচ্ছেদ", Icons.Rounded.Notes),
                Triple(TemplateExtraSectionKind.TABLE, "অতিরিক্ত ছক", Icons.Rounded.TableChart),
                Triple(TemplateExtraSectionKind.CHECKLIST, "টিক তালিকা", Icons.Rounded.CheckBox),
                Triple(TemplateExtraSectionKind.PHOTO_BOX, "ছবির ঘর", Icons.Rounded.PhotoCamera)
            ).forEach { (kind, label, icon) ->
                OutlinedButton(
                    onClick = {
                        val fresh = when (kind) {
                            TemplateExtraSectionKind.TEXT -> TemplateExtraSection(
                                id = "sec_${UUID.randomUUID().toString().take(6)}",
                                kind = kind,
                                title = "বিশেষ দ্রষ্টব্য",
                                bodyText = ""
                            )
                            TemplateExtraSectionKind.TABLE -> TemplateExtraSection(
                                id = "sec_${UUID.randomUUID().toString().take(6)}",
                                kind = kind,
                                title = "সংক্ষিপ্ত ছক",
                                columns = listOf(
                                    TemplateColumnDef("sc_1", "বিবরণ", 2f),
                                    TemplateColumnDef("sc_2", "মান", 1f)
                                ),
                                rows = listOf(listOf("", ""), listOf("", ""))
                            )
                            TemplateExtraSectionKind.CHECKLIST -> TemplateExtraSection(
                                id = "sec_${UUID.randomUUID().toString().take(6)}",
                                kind = kind,
                                title = "সংযুক্তি তালিকা",
                                items = listOf("জন্ম নিবন্ধন সনদের কপি", "পিতা-মাতার এনআইডি কপি")
                            )
                            TemplateExtraSectionKind.PHOTO_BOX -> TemplateExtraSection(
                                id = "sec_${UUID.randomUUID().toString().take(6)}",
                                kind = kind,
                                title = "",
                                bodyText = "পাসপোর্ট সাইজ ছবি"
                            )
                        }
                        onUpdateTemplate(template.copy(extraSections = sections + fresh))
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealDark),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("tm_add_extra_${kind.name.lowercase()}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (sections.isEmpty()) {
            Surface(
                color = SlateBg,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "এখনও কোনো অতিরিক্ত সেকশন যোগ করা হয়নি।",
                    fontSize = 11.5.sp,
                    color = SlateMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            sections.forEachIndexed { idx, sec ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(color = TealSoft, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "${bn((idx + 1).toString())}. ${sec.kind.labelBn}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val next = sections.toMutableList()
                                        val tmp = next[idx - 1]; next[idx - 1] = next[idx]; next[idx] = tmp
                                        onUpdateTemplate(template.copy(extraSections = next))
                                    }
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = idx < sections.lastIndex,
                                    onClick = {
                                        val next = sections.toMutableList()
                                        val tmp = next[idx + 1]; next[idx + 1] = next[idx]; next[idx] = tmp
                                        onUpdateTemplate(template.copy(extraSections = next))
                                    }
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateTemplate(template.copy(extraSections = sections.filterIndexed { i, _ -> i != idx }))
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        fun replaceSec(updated: TemplateExtraSection) {
                            onUpdateTemplate(template.copy(extraSections = sections.mapIndexed { i, s -> if (i == idx) updated else s }))
                        }

                        OutlinedTextField(
                            value = sec.title,
                            onValueChange = { replaceSec(sec.copy(title = it)) },
                            label = { Text("শিরোনাম (ঐচ্ছিক)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        when (sec.kind) {
                            TemplateExtraSectionKind.TEXT -> {
                                OutlinedTextField(
                                    value = sec.bodyText,
                                    onValueChange = { replaceSec(sec.copy(bodyText = it)) },
                                    label = { Text("লেখা (**বোল্ড**, __আন্ডারলাইন__, *ইটালিক*)", fontSize = 11.sp) },
                                    minLines = 2,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            TemplateExtraSectionKind.PHOTO_BOX -> {
                                OutlinedTextField(
                                    value = sec.bodyText,
                                    onValueChange = { replaceSec(sec.copy(bodyText = it)) },
                                    label = { Text("ছবির ঘরের ভেতরের লেখা", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            TemplateExtraSectionKind.CHECKLIST -> {
                                OutlinedTextField(
                                    value = sec.items.joinToString("\n"),
                                    onValueChange = { raw ->
                                        replaceSec(sec.copy(items = raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }))
                                    },
                                    label = { Text("প্রতি লাইনে একটি করে তালিকা আইটেম", fontSize = 11.sp) },
                                    minLines = 2,
                                    maxLines = 8,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            TemplateExtraSectionKind.TABLE -> {
                                OutlinedTextField(
                                    value = sec.columns.joinToString(" | ") { it.header },
                                    onValueChange = { raw ->
                                        val headers = raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                                        val nextCols = headers.mapIndexed { cIdx, h ->
                                            sec.columns.getOrNull(cIdx)?.copy(header = h)
                                                ?: TemplateColumnDef("sc_${idx}_${cIdx + 1}", h, 1f)
                                        }
                                        replaceSec(sec.copy(columns = nextCols))
                                    },
                                    label = { Text("কলাম শিরোনাম ('|' দিয়ে আলাদা করুন)", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = sec.rows.joinToString("\n") { it.joinToString(" | ") },
                                    onValueChange = { raw ->
                                        val nextRows = raw.split("\n").map { line ->
                                            line.split("|").map { it.trim() }
                                        }.filter { row -> row.any { it.isNotEmpty() } || raw.lines().size <= 1 }
                                        replaceSec(sec.copy(rows = nextRows))
                                    },
                                    label = { Text("সারি (প্রতি লাইন = ১ সারি, '|' দিয়ে ঘর ভাগ)", fontSize = 11.sp) },
                                    minLines = 2,
                                    maxLines = 8,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Text(
                            text = "উপরের ফাঁকা: ${bn(sec.spaceBeforePt.toInt().toString())} pt",
                            fontSize = 10.5.sp,
                            color = SlateText
                        )
                    }
                }
            }
        }
    }
}

package com.kgps.result.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.bn
import com.kgps.result.photo.BatchPhotoExporter
import com.kgps.result.photo.ExportableStudentPhoto
import com.kgps.result.photo.PhotoNamePattern
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.launch

@Composable
fun BatchPhotoDownloadDialog(
    items: List<ExportableStudentPhoto>,
    title: String = "ছবি ব্যাচ ডাউনলোড",
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var pattern by remember { mutableStateOf(PhotoNamePattern.YEAR_CLASS_ROLL_NAME) }
    var useBanglaDigits by remember { mutableStateOf(true) }
    var groupByFolders by remember { mutableStateOf(true) }
    var selectedKeys by remember(items) { mutableStateOf(items.map { it.key }.toSet()) }

    var exporting by remember { mutableStateOf(false) }
    var progressDone by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }

    val selectedItems = remember(items, selectedKeys) {
        items.filter { it.key in selectedKeys }
    }

    val sampleItem = selectedItems.firstOrNull() ?: items.firstOrNull()
    val previewName = remember(sampleItem, pattern, useBanglaDigits, groupByFolders) {
        val sample = sampleItem ?: ExportableStudentPhoto(
            key = "sample", studentId = "s", name = "রাফি", yearLabel = "২০২৬", classLabel = "পঞ্চম", roll = 1, bytesLoader = { null }
        )
        val fn = BatchPhotoExporter.buildFileName(
            yearLabel = sample.yearLabel,
            classLabel = sample.classLabel,
            roll = sample.roll,
            name = sample.name,
            pattern = pattern,
            useBanglaDigits = useBanglaDigits
        )
        if (groupByFolders) "${sample.yearLabel}/${sample.classLabel}/$fn" else fn
    }

    val zipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null || selectedItems.isEmpty()) return@rememberLauncherForActivityResult
        exporting = true
        progressDone = 0
        progressTotal = selectedItems.size
        scope.launch {
            runCatching {
                BatchPhotoExporter.exportToZip(
                    context = ctx,
                    targetUri = uri,
                    items = selectedItems,
                    pattern = pattern,
                    useBanglaDigits = useBanglaDigits,
                    groupBySubFolders = groupByFolders,
                    onProgress = { d, t -> progressDone = d; progressTotal = t }
                )
            }.onSuccess { res ->
                val missPart = if (res.missingNames.isNotEmpty()) " (${bn(res.missingNames.size.toString())}টির ছবি পাওয়া যায়নি)" else ""
                onMessage("${bn(res.exportedCount.toString())}টি ছবি ZIP ফাইলে সেভ হয়েছে$missPart")
                exporting = false
                onDismiss()
            }.onFailure { err ->
                exporting = false
                onMessage(err.message ?: "ZIP তৈরি করা যায়নি")
            }
        }
    }

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri == null || selectedItems.isEmpty()) return@rememberLauncherForActivityResult
        exporting = true
        progressDone = 0
        progressTotal = selectedItems.size
        scope.launch {
            runCatching {
                BatchPhotoExporter.exportToFolder(
                    context = ctx,
                    treeUri = treeUri,
                    items = selectedItems,
                    pattern = pattern,
                    useBanglaDigits = useBanglaDigits,
                    onProgress = { d, t -> progressDone = d; progressTotal = t }
                )
            }.onSuccess { res ->
                val missPart = if (res.missingNames.isNotEmpty()) " (${bn(res.missingNames.size.toString())}টির ছবি পাওয়া যায়নি)" else ""
                onMessage("${bn(res.exportedCount.toString())}টি ছবি ফোল্ডারে সেভ হয়েছে$missPart")
                exporting = false
                onDismiss()
            }.onFailure { err ->
                exporting = false
                onMessage(err.message ?: "ফোল্ডারে সেভ করা যায়নি")
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!exporting) onDismiss() },
        modifier = Modifier.testTag("batch_photo_download_dialog"),
        title = {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = SlateText)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("ফাইল নামের ধরন:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateText)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PhotoNamePattern.entries.forEach { p ->
                        val active = pattern == p
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.heightIn(min = 48.dp).clickable { pattern = p }
                        ) {
                            Surface(
                                color = if (active) TealPrimary else SlateBg,
                                border = BorderStroke(1.dp, if (active) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = p.labelBn,
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else SlateText,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Sample Filename Preview
                Surface(
                    color = IndigoSoft,
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                        Text("নমুনা ফাইল নাম:", fontSize = 9.5.sp, color = IndigoOffice, fontWeight = FontWeight.SemiBold)
                        Text(previewName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("বাংলা সংখ্যা ব্যবহার করুন (১২৩)", fontSize = 11.sp, color = SlateText)
                    Switch(checked = useBanglaDigits, onCheckedChange = { useBanglaDigits = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ZIP-এ বছর/শ্রেণি ফোল্ডার রাখুন", fontSize = 11.sp, color = SlateText)
                    Switch(checked = groupByFolders, onCheckedChange = { groupByFolders = it })
                }

                // Selection header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "নির্বাচিত: ${bn(selectedItems.size.toString())} / ${bn(items.size.toString())} জন",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    TextButton(
                        onClick = {
                            selectedKeys = if (selectedKeys.size == items.size) emptySet() else items.map { it.key }.toSet()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (selectedKeys.size == items.size) "সব বাদ দিন" else "সব বাছাই", fontSize = 11.sp)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(items, key = { it.key }) { item ->
                        val checked = item.key in selectedKeys
                        Surface(
                            color = if (checked) TealSoft.copy(alpha = 0.45f) else SlateBg,
                            border = BorderStroke(1.dp, if (checked) TealPrimary.copy(alpha = 0.4f) else SlateOutline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !exporting) {
                                selectedKeys = if (checked) selectedKeys - item.key else selectedKeys + item.key
                            }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { on ->
                                        selectedKeys = if (on) selectedKeys + item.key else selectedKeys - item.key
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = TealPrimary)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(item.name.ifBlank { "নামহীন" }, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.yearLabel} · ${item.classLabel} · রোল ${bn(item.roll.toString())}", fontSize = 9.5.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (item.archived) {
                                    Surface(color = EmeraldSoft, shape = RoundedCornerShape(999.dp)) {
                                        Text("প্রাক্তন", fontSize = 8.5.sp, color = EmeraldGrade, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (exporting) {
                    val frac = if (progressTotal > 0) progressDone.toFloat() / progressTotal.toFloat() else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth(), color = TealPrimary)
                        Text("সংরক্ষণ হচ্ছে: ${bn(progressDone.toString())} / ${bn(progressTotal.toString())}", fontSize = 10.5.sp, color = TealDark)
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                enabled = !exporting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("বন্ধ করুন")
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    enabled = !exporting && selectedItems.isNotEmpty(),
                    onClick = { folderLauncher.launch(null) },
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("batch_download_folder_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = IndigoOffice)
                    Spacer(Modifier.width(4.dp))
                    Text("ফোল্ডার", color = IndigoOffice, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    enabled = !exporting && selectedItems.isNotEmpty(),
                    onClick = {
                        val stamp = if (useBanglaDigits) "শিক্ষার্থীর_ছবি" else "student_photos"
                        zipLauncher.launch("${stamp}.zip")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("batch_download_zip_btn")
                ) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ZIP সেভ", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

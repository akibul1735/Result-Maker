@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ChildSurveyDatabase
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveyPdfGen
import com.kgps.result.ChildSurveyPdfPayload
import com.kgps.result.ChildSurveyRegisterPdfGen
import com.kgps.result.ChildSurveyRegisterPdfPayload
import com.kgps.result.CustomFieldDef
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.SurveyEnrollmentSource
import com.kgps.result.SurveyHousehold
import com.kgps.result.SurveyResolvedItem
import com.kgps.result.SurveyStudentMatchSuggestion
import com.kgps.result.SurveyYearConfig
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.EmeraldGrade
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ChildSurveyHouseholdDialog(
    initialHousehold: SurveyHousehold?,
    onDismiss: () -> Unit,
    onSave: (SurveyHousehold) -> Unit
) {
    var houseNo by remember { mutableStateOf(initialHousehold?.houseNo.orEmpty()) }
    var headName by remember { mutableStateOf(initialHousehold?.headName.orEmpty()) }
    var village by remember { mutableStateOf(initialHousehold?.village.orEmpty()) }
    var union by remember { mutableStateOf(initialHousehold?.union.orEmpty()) }
    var mobile by remember { mutableStateOf(initialHousehold?.mobile.orEmpty()) }
    var memberCount by remember { mutableIntStateOf(initialHousehold?.totalFamilyMembers ?: 4) }
    var isCatchment by remember { mutableStateOf(initialHousehold?.isCatchmentArea ?: true) }
    var addressNote by remember { mutableStateOf(initialHousehold?.addressNote.orEmpty()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 600.dp)
                .heightIn(max = 720.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SlateOutline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(color = IndigoSoft.copy(alpha = 0.7f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = IndigoOffice)
                            Column {
                                Text(
                                    if (initialHousehold == null) "নতুন খানা যোগ করুন" else "খানার তথ্য সম্পাদনা",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = SlateText
                                )
                                Text("পরিবারের সদস্য ও ঠিকানা তথ্য", fontSize = 11.sp, color = IndigoOffice)
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = headName,
                            onValueChange = { headName = it },
                            label = { Text("খানা প্রধানের নাম *") },
                            singleLine = true,
                            modifier = Modifier.weight(1.35f).testTag("survey_hh_head_input")
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it },
                            label = { Text("মোবাইল নম্বর") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = houseNo,
                            onValueChange = { houseNo = it },
                            label = { Text("খানা / বাড়ি নং") },
                            singleLine = true,
                            modifier = Modifier.weight(0.85f)
                        )
                        OutlinedTextField(
                            value = village,
                            onValueChange = { village = it },
                            label = { Text("গ্রাম") },
                            singleLine = true,
                            modifier = Modifier.weight(1.15f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = union,
                            onValueChange = { union = it },
                            label = { Text("ইউনিয়ন") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = addressNote,
                            onValueChange = { addressNote = it },
                            label = { Text("ঠিকানা / নোট") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("পরিবারের মোট সদস্য সংখ্যা", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SlateText)
                                Text("ছোট-বড় সব সদস্য মিলে", fontSize = 11.sp, color = SlateMuted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { if (memberCount > 1) memberCount-- },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "সদস্য কমান")
                                }
                                Text(
                                    "${bn(memberCount.toString())} জন",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TealPrimary
                                )
                                IconButton(
                                    onClick = { if (memberCount < 50) memberCount++ },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "সদস্য বাড়ান")
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ক্যাচমেন্ট / জরিপ এলাকার খানা?", fontSize = 13.sp, color = SlateText)
                        Switch(checked = isCatchment, onCheckedChange = { isCatchment = it })
                    }
                }

                HorizontalDivider(color = SlateOutline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("বাতিল") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val hh = SurveyHousehold(
                                id = initialHousehold?.id ?: "hh_${System.currentTimeMillis().toString().takeLast(6)}",
                                houseNo = houseNo.trim(),
                                headName = headName.trim(),
                                village = village.trim(),
                                union = union.trim(),
                                upazila = initialHousehold?.upazila ?: DEFAULT_UPAZILA,
                                district = initialHousehold?.district ?: DEFAULT_DISTRICT,
                                mobile = mobile.trim(),
                                totalFamilyMembers = memberCount.coerceIn(1, 50),
                                isCatchmentArea = isCatchment,
                                addressNote = addressNote.trim()
                            )
                            onSave(hh)
                        },
                        enabled = headName.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor(IndigoOffice)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("survey_save_hh_btn")
                    ) {
                        Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ChildSurveyStudentMatchDialog(
    surveyYear: Int,
    suggestions: List<SurveyStudentMatchSuggestion>,
    unlistedStudents: List<Student>,
    settings: Settings,
    onDismiss: () -> Unit,
    onApplySingleMatch: (SurveyStudentMatchSuggestion, updateClassAndRoll: Boolean, updateAge: Boolean) -> Unit,
    onApplyAllMatches: (updateClassAndRoll: Boolean, updateAge: Boolean) -> Unit,
    onAddUnlistedStudent: (Student, SurveyEnrollmentSource) -> Unit
) {
    var innerTab by remember { mutableIntStateOf(0) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(18.dp),
            color = SlateBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "বর্তমান শিক্ষার্থীর সাথে মিল (Read-Only)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = SlateText
                        )
                        Text(
                            "বিদ্যালয়ের মূল ডেটা অপরিবর্তিত রেখে শুধু জরিপ আপডেট হবে",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                TabRow(selectedTabIndex = innerTab) {
                    Tab(
                        selected = innerTab == 0,
                        onClick = { innerTab = 0 },
                        text = { Text("মিল পাওয়া গেছে (${bn(suggestions.size.toString())})") }
                    )
                    Tab(
                        selected = innerTab == 1,
                        onClick = { innerTab = 1 },
                        text = { Text("জরিপে নেই (${bn(unlistedStudents.size.toString())})") }
                    )
                }

                if (innerTab == 0) {
                    if (suggestions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onApplyAllMatches(false, true) },
                                modifier = Modifier.weight(1f).testTag("survey_apply_all_age_btn")
                            ) {
                                Text("সবার শুধু বয়স নিন", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onApplyAllMatches(true, true) },
                                modifier = Modifier.weight(1f).testTag("survey_apply_all_both_btn")
                            ) {
                                Text("সবার বয়স ও শ্রেণি নিন", fontSize = 12.sp)
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (suggestions.isEmpty()) {
                            item {
                                Text(
                                    "এই মুহূর্তে মিলানোর মতো কোনো শিক্ষার্থী পাওয়া যায়নি।",
                                    color = SlateMuted,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        items(suggestions, key = { "${it.child.id}_${it.student.id}" }) { sg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(sg.child.name, fontWeight = FontWeight.Bold, color = SlateText)
                                        Text(sg.matchReasonBn, fontSize = 11.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(
                                        "জরিপ: ${sg.snapshot?.classLabel?.ifBlank { "-" } ?: "-"} (রোল ${sg.snapshot?.rollNo?.ifBlank { "-" } ?: "-"})  ->  স্কুল: ${sg.studentClassLabel} (রোল ${bn(sg.student.roll.toString())}), বয়স: ${sg.studentAgeYears?.let { "${it}+" } ?: "—"}",
                                        fontSize = 12.sp,
                                        color = SlateMuted
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onApplySingleMatch(sg, false, true) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("শুধু বয়স আপডেট", fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = { onApplySingleMatch(sg, true, true) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("বয়স ও শ্রেণি আপডেট", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (unlistedStudents.isEmpty()) {
                            item {
                                Text(
                                    "বিদ্যালয়ের সব শিক্ষার্থী ইতোমধ্যে জরিপের সাথে যুক্ত আছে।",
                                    color = EmeraldGrade,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        items(unlistedStudents, key = { it.id }) { st ->
                            val clsLbl = ChildSurveyEngine.surveyClassLabelForStudent(st.cls, settings)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("${st.name} — $clsLbl (রোল ${bn(st.roll.toString())})", fontWeight = FontWeight.Bold, color = SlateText)
                                    Text("গ্রাম: ${st.village.ifBlank { "-" }} | মোবাইল: ${st.mobile.ifBlank { "-" }}", fontSize = 12.sp, color = SlateMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onAddUnlistedStudent(st, SurveyEnrollmentSource.OUTSIDE_SURVEY) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("জরিপের বাহির থেকে আগত", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = { onAddUnlistedStudent(st, SurveyEnrollmentSource.IN_CATCHMENT_SURVEY) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("জরিপ এলাকায় যোগ", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChildSurveyImportDialog(
    targetYear: Int,
    onDismiss: () -> Unit,
    onPickCsvFile: () -> Unit,
    onImportText: (String) -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    val previewRows = remember(rawText) {
        if (rawText.isBlank()) 0 else rawText.lines().count { it.isNotBlank() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("এক্সেল / CSV জরিপ তথ্য আমদানি", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "এক্সেল বা গুগল শিট থেকে কপি করা সারি (Unique ID, শ্রেণি, রোল, নাম, পিতা, মাতা, জন্মতারিখ, মোবাইল, গ্রাম, শিক্ষাবর্ষ, লিঙ্গ, বিশেষ চাহিদা) সরাসরি নিচে পেস্ট করুন অথবা CSV ফাইল নির্বাচন করুন।",
                    fontSize = 12.sp,
                    color = SlateMuted
                )
                OutlinedButton(
                    onClick = onPickCsvFile,
                    modifier = Modifier.fillMaxWidth().testTag("survey_pick_csv_btn")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ফোন থেকে CSV / TSV ফাইল বেছে নিন")
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("এখানে পেস্ট করুন (টার্গেট বছর: $targetYear)") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("survey_csv_paste_input")
                )
                if (previewRows > 0) {
                    Text(
                        "শনাক্তকৃত লাইন: ${bn(previewRows.toString())}টি",
                        fontSize = 12.sp,
                        color = TealPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onImportText(rawText) },
                enabled = rawText.isNotBlank(),
                modifier = Modifier.testTag("survey_confirm_import_btn")
            ) {
                Text("আমদানি করুন")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun ChildSurveyRolloverDialog(
    db: ChildSurveyDatabase,
    currentYear: Int,
    onDismiss: () -> Unit,
    onConfirmRollover: (sourceYear: Int, targetYear: Int) -> Unit
) {
    var sourceYear by remember { mutableIntStateOf(currentYear) }
    var targetYear by remember { mutableIntStateOf(currentYear + 1) }
    val sourceCount = remember(db, sourceYear) {
        db.snapshots.count { it.surveyYear == sourceYear }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন জরিপ বছর শুরু (Rollover)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "পূর্ববর্তী বছরের সকল শিশু (নিজ বিদ্যালয়, অন্য বিদ্যালয় ও অভর্তি/ঝরে পড়া সবাই) নতুন বছরে স্বয়ংক্রিয়ভাবে কপি হবে এবং নির্ধারিত তারিখ অনুযায়ী নতুন বয়স+ গণনা হবে।",
                    fontSize = 12.sp,
                    color = SlateMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = sourceYear.toString(),
                        onValueChange = { fromBn(it).filter { c -> c.isDigit() }.toIntOrNull()?.let { y -> sourceYear = y } },
                        label = { Text("কোন বছর থেকে") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    OutlinedTextField(
                        value = targetYear.toString(),
                        onValueChange = { fromBn(it).filter { c -> c.isDigit() }.toIntOrNull()?.let { y -> targetYear = y } },
                        label = { Text("নতুন বছর") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "$sourceYear সালে মোট ${bn(sourceCount.toString())} জন শিশুর রেকর্ড পাওয়া গেছে।",
                    fontSize = 12.sp,
                    color = TealPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRollover(sourceYear, targetYear) },
                enabled = sourceYear != targetYear && targetYear in 2015..2050,
                modifier = Modifier.testTag("survey_confirm_rollover_btn")
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("চালু করুন")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun ChildSurveyYearConfigDialog(
    initialConfig: SurveyYearConfig,
    availableVillages: List<String> = emptyList(),
    defaultSchoolName: String = "",
    onDismiss: () -> Unit,
    onSave: (SurveyYearConfig) -> Unit
) {
    var cutoff by remember { mutableStateOf(initialConfig.ageCutoffDate) }
    var ownSchool by remember {
        mutableStateOf(initialConfig.ownSchoolName.ifBlank { defaultSchoolName.trim() })
    }
    var admissionAgesText by remember {
        mutableStateOf(initialConfig.effectiveAdmissionAges().joinToString(", "))
    }
    var cluster by remember { mutableStateOf(initialConfig.clusterName) }
    var upazila by remember { mutableStateOf(initialConfig.upazilaName) }
    var district by remember { mutableStateOf(initialConfig.districtName) }
    var hmName by remember { mutableStateOf(initialConfig.headmasterName) }
    var villagesText by remember { mutableStateOf(initialConfig.catchmentVillages.joinToString(", ")) }
    var customFields by remember { mutableStateOf(initialConfig.customFields) }
    var newCustomFieldLabel by remember { mutableStateOf("") }

    val parsedAdmissionAges = remember(admissionAgesText) {
        fromBn(admissionAgesText)
            .split(',', ' ', '।', ';')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..18 }
            .distinct()
            .sorted()
    }
    val selectedVillageSet = remember(villagesText) {
        villagesText.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val allKnownVillages = remember(availableVillages, selectedVillageSet) {
        (selectedVillageSet + availableVillages).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("জরিপ সেটিংস ও কাস্টম ফিল্ড (${bn(initialConfig.surveyYear.toString())})", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ownSchool,
                    onValueChange = { ownSchool = it },
                    label = { Text("নিজ বিদ্যালয়ের নাম") },
                    placeholder = { Text("যেমন: কটুরাকান্দি সরকারি প্রাথমিক বিদ্যালয়") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_config_own_school_input")
                )
                Text(
                    "এন্ট্রি ফর্মে এই নামটি পূরণ হলে 'নিজ বিদ্যালয়' এবং অন্য বিদ্যালয় হলে 'অন্য বিদ্যালয়' হিসেবে অটো-নির্বাচিত হবে।",
                    fontSize = 11.sp,
                    color = SlateMuted
                )

                OutlinedTextField(
                    value = admissionAgesText,
                    onValueChange = { admissionAgesText = it },
                    label = { Text("অভর্তি বয়স নির্ধারণ (যেমন: 4, 5, 6)") },
                    placeholder = { Text("4, 5, 6") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("survey_config_admission_ages_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (3..10).forEach { ageOpt ->
                        val isSelected = ageOpt in parsedAdmissionAges
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val next = if (isSelected) {
                                    (parsedAdmissionAges - ageOpt).ifEmpty { listOf(ageOpt) }
                                } else {
                                    (parsedAdmissionAges + ageOpt).distinct().sorted()
                                }
                                admissionAgesText = next.joinToString(", ")
                            },
                            label = { Text("${bn(ageOpt.toString())} বছর", fontSize = 11.sp) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                            } else null,
                            colors = surveyFilterChipColors(TealPrimary),
                            border = surveyFilterChipBorder(isSelected, TealPrimary)
                        )
                    }
                }
                Text(
                    "কোনো প্রতিষ্ঠানে ভর্তি না থাকলে উপরের বয়সগুলোতে 'অভর্তি' এবং নির্ধারিত বয়সের বাইরে 'ঝরে পড়া' অটো সিলেক্ট হবে।",
                    fontSize = 11.sp,
                    color = SlateMuted
                )

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                OutlinedTextField(
                    value = cutoff,
                    onValueChange = { cutoff = it },
                    label = { Text("বয়স গণনার ভিত্তি তারিখ (যেমন 31/12/2025)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cluster,
                    onValueChange = { cluster = it },
                    label = { Text("ক্লাস্টারের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = upazila,
                        onValueChange = { upazila = it },
                        label = { Text("উপজেলা") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        label = { Text("জেলা") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = hmName,
                    onValueChange = { hmName = it },
                    label = { Text("প্রধান শিক্ষকের নাম (PDF স্বাক্ষরে)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = villagesText,
                    onValueChange = { villagesText = it },
                    label = { Text("জরিপ এলাকার গ্রামসমূহ (কমা দিয়ে)") },
                    placeholder = { Text("যেমন: কটুরাকান্দি, বিলমান্দলা") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "এখানে থাকা গ্রামগুলোর শিশু অটোমেটিক 'জরিপ এলাকার ভেতরে' ও অন্য গ্রামের শিশু 'জরিপ এলাকার বাহিরে' হিসেবে চিহ্নিত হবে।",
                    fontSize = 11.sp,
                    color = SlateMuted
                )
                if (allKnownVillages.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allKnownVillages.take(18).forEach { vName ->
                            val isSelected = selectedVillageSet.any { it.equals(vName, ignoreCase = true) }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val next = if (isSelected) {
                                        selectedVillageSet.filterNot { it.equals(vName, ignoreCase = true) }
                                    } else {
                                        selectedVillageSet + vName
                                    }
                                    villagesText = next.joinToString(", ")
                                },
                                label = { Text(vName, fontSize = 11.5.sp) },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                colors = surveyFilterChipColors(TealPrimary),
                                border = surveyFilterChipBorder(isSelected, TealPrimary)
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f))

                // Custom Fields Settings for Entry Form Group 4
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "কাস্টম ফিল্ড তৈরি (এন্ট্রি ফর্মের গ্রুপ ৪-এ দেখাবে)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = TealDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCustomFieldLabel,
                            onValueChange = { newCustomFieldLabel = it },
                            label = { Text("নতুন ফিল্ডের নাম") },
                            placeholder = { Text("যেমন: রক্তের গ্রুপ") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("survey_new_custom_field_input")
                        )
                        Button(
                            onClick = {
                                val trimmed = newCustomFieldLabel.trim()
                                if (trimmed.isNotEmpty() && customFields.none { it.label.equals(trimmed, ignoreCase = true) }) {
                                    val newKey = Repo.makeCustomFieldKey(trimmed, customFields.map { it.key }.toSet())
                                    customFields = customFields + CustomFieldDef(key = newKey, label = trimmed)
                                    newCustomFieldLabel = ""
                                }
                            },
                            enabled = newCustomFieldLabel.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_add_custom_field_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("যোগ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (customFields.isEmpty()) {
                        Text(
                            "এখনো কোনো কাস্টম ফিল্ড যোগ করা হয়নি। চাইলে উপরে নাম লিখে যোগ করুন।",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            customFields.forEach { cf ->
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = TealSoft.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            cf.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { customFields = customFields.filterNot { it.key == cf.key } },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "${cf.label} মুছুন",
                                                tint = RoseDanger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val vList = villagesText.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    val agesToSave = parsedAdmissionAges.ifEmpty { SurveyYearConfig.DEFAULT_ADMISSION_AGES }
                    onSave(
                        initialConfig.copy(
                            ageCutoffDate = cutoff.trim().ifBlank { "31/12/${initialConfig.surveyYear - 1}" },
                            ownSchoolName = ownSchool.trim(),
                            targetAdmissionAges = agesToSave,
                            clusterName = cluster.trim(),
                            upazilaName = upazila.trim().ifBlank { DEFAULT_UPAZILA },
                            districtName = district.trim().ifBlank { DEFAULT_DISTRICT },
                            headmasterName = hmName.trim(),
                            catchmentVillages = vList,
                            customFields = customFields
                        )
                    )
                },
                modifier = Modifier.testTag("survey_save_config_btn")
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun ChildSurveyPdfPreviewDialog(
    payload: ChildSurveyPdfPayload,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit
) {
    val ctx = LocalContext.current
    val totalPages = remember(payload) { ChildSurveyPdfGen.pageCount(payload) }
    var currentPage by remember { mutableIntStateOf(0) }
    val isDark = AppThemeState.isDark

    val pageBitmap by produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = payload,
        key2 = currentPage,
        key3 = isDark
    ) {
        value = withContext(Dispatchers.Default) {
            ChildSurveyPdfGen.renderPageBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = currentPage,
                scale = 2.0f,
                darkPreview = isDark
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "জরিপ PDF প্রিভিউ (পৃষ্ঠা ${bn((currentPage + 1).toString())}/${bn(totalPages.toString())})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onExportPdf, modifier = Modifier.testTag("survey_preview_export_btn")) {
                            Icon(Icons.Rounded.Download, contentDescription = "PDF সংরক্ষণ", tint = TealPrimary)
                        }
                        IconButton(onClick = onPrintPdf, modifier = Modifier.testTag("survey_preview_print_btn")) {
                            Icon(Icons.Rounded.Print, contentDescription = "প্রিন্ট", tint = IndigoOffice)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(SlateBg)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = pageBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "জরিপ PDF পৃষ্ঠা ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("প্রিভিউ তৈরি হচ্ছে...", color = SlateMuted)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (currentPage > 0) currentPage-- },
                        enabled = currentPage > 0
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                        Text("পূর্বের পৃষ্ঠা")
                    }
                    Button(
                        onClick = onExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF তৈরি ও সেভ")
                    }
                    OutlinedButton(
                        onClick = { if (currentPage < totalPages - 1) currentPage++ },
                        enabled = currentPage < totalPages - 1
                    ) {
                        Text("পরের পৃষ্ঠা")
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

private enum class SurveyRegisterScopeMode(val labelBn: String) {
    TODAY("আজকের এন্ট্রি"),
    SPECIFIC_DATE("নির্দিষ্ট তারিখ"),
    ALL("সকল এন্ট্রি"),
    CONFIRMED("শুধু নিশ্চিতকৃত")
}

@Composable
fun ChildSurveyRegisterPdfOptionsDialog(
    surveyYear: Int,
    items: List<SurveyResolvedItem>,
    settings: Settings,
    canExportPdf: Boolean,
    onDismiss: () -> Unit,
    onPreview: (ChildSurveyRegisterPdfPayload, String) -> Unit,
    onExportPdf: (ChildSurveyRegisterPdfPayload, String) -> Unit,
    onPrintPdf: (ChildSurveyRegisterPdfPayload, String) -> Unit
) {
    val todayStr = remember { ChildSurveyEngine.todayEntryDateStr() }
    val availableDates = remember(items) { ChildSurveyEngine.distinctEntryDates(items) }
    val todayCount = remember(items, todayStr) {
        items.count { ChildSurveyEngine.resolveSnapshotEntryDate(it.snapshot) == todayStr }
    }
    var scopeMode by remember(todayCount) {
        mutableStateOf(if (todayCount > 0) SurveyRegisterScopeMode.TODAY else SurveyRegisterScopeMode.ALL)
    }
    var selectedDate by remember(availableDates) { mutableStateOf(availableDates.firstOrNull().orEmpty()) }
    val villages = remember(items) {
        items.mapNotNull { it.child.village.trim().takeIf { v -> v.isNotEmpty() } }.distinct().sorted()
    }
    var selectedVillage by remember { mutableStateOf("") }
    var includeSubtitle by remember { mutableStateOf(true) }
    var padFullPage by remember { mutableStateOf(true) }

    val filteredItems = remember(items, scopeMode, selectedDate, selectedVillage, todayStr) {
        items.filter { item ->
            val okScope = when (scopeMode) {
                SurveyRegisterScopeMode.TODAY -> ChildSurveyEngine.resolveSnapshotEntryDate(item.snapshot) == todayStr
                SurveyRegisterScopeMode.SPECIFIC_DATE -> selectedDate.isBlank() ||
                    ChildSurveyEngine.resolveSnapshotEntryDate(item.snapshot) == selectedDate
                SurveyRegisterScopeMode.ALL -> true
                SurveyRegisterScopeMode.CONFIRMED -> item.snapshot.confirmedAtMs > 0L
            }
            val okVillage = selectedVillage.isBlank() || item.child.village.trim().equals(selectedVillage, ignoreCase = true)
            okScope && okVillage
        }
    }

    val payload = remember(filteredItems, surveyYear, settings, includeSubtitle, padFullPage, scopeMode, selectedDate, selectedVillage, todayStr) {
        val subtitle = if (!includeSubtitle) {
            ""
        } else {
            buildList {
                settings.school.trim().takeIf { it.isNotBlank() }?.let { add(it) }
                when (scopeMode) {
                    SurveyRegisterScopeMode.TODAY -> add("এন্ট্রি তারিখ: ${bn(todayStr)}")
                    SurveyRegisterScopeMode.SPECIFIC_DATE -> if (selectedDate.isNotBlank()) add("এন্ট্রি তারিখ: ${bn(selectedDate)}")
                    SurveyRegisterScopeMode.CONFIRMED -> add("শুধু নিশ্চিতকৃত শিশু")
                    SurveyRegisterScopeMode.ALL -> add("পূর্ণ জরিপ তালিকা")
                }
                if (selectedVillage.isNotBlank()) add("গ্রাম: $selectedVillage")
            }.joinToString("  |  ")
        }
        ChildSurveyRegisterPdfPayload(
            surveyYear = surveyYear,
            items = filteredItems,
            settings = settings,
            subtitleNote = subtitle,
            rowsPerPage = 16,
            padEmptyRowsToFullPage = padFullPage
        )
    }

    val suggestedFileName = remember(surveyYear, scopeMode, selectedDate, todayStr) {
        val tag = when (scopeMode) {
            SurveyRegisterScopeMode.TODAY -> todayStr.replace("/", "-")
            SurveyRegisterScopeMode.SPECIFIC_DATE -> selectedDate.ifBlank { todayStr }.replace("/", "-")
            SurveyRegisterScopeMode.CONFIRMED -> "confirmed"
            SurveyRegisterScopeMode.ALL -> "all"
        }
        "shishu-jorip-$surveyYear-$tag.pdf"
    }

    val totalPages = remember(payload) { ChildSurveyRegisterPdfGen.pageCount(payload) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("শিশু জরিপ ফর্ম PDF ($surveyYear)", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "প্রতিদিনের এন্ট্রি বা সম্পূর্ণ জরিপ ১৩ কলামের নির্ধারিত রেজিস্টার ফর্মে ডাউনলোড ও প্রিন্ট করুন।",
                    fontSize = 12.sp,
                    color = SlateMuted
                )

                Text("তথ্যের পরিসর", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SlateText)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SurveyRegisterScopeMode.entries.forEach { mode ->
                        val isSelected = scopeMode == mode
                        val label = when (mode) {
                            SurveyRegisterScopeMode.TODAY -> "${mode.labelBn} (${bn(todayCount.toString())})"
                            SurveyRegisterScopeMode.ALL -> "${mode.labelBn} (${bn(items.size.toString())})"
                            else -> mode.labelBn
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { scopeMode = mode },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = surveyFilterChipColors(),
                            border = surveyFilterChipBorder(isSelected),
                            modifier = Modifier.testTag("survey_register_scope_${mode.name.lowercase()}")
                        )
                    }
                }

                if (scopeMode == SurveyRegisterScopeMode.SPECIFIC_DATE) {
                    if (availableDates.isEmpty()) {
                        Text("এখনো কোনো নির্দিষ্ট এন্ট্রি তারিখ পাওয়া যায়নি।", fontSize = 12.sp, color = SlateMuted)
                    } else {
                        Text("তারিখ বাছুন", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SlateText)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableDates.forEach { dt ->
                                val isSelected = selectedDate == dt
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedDate = dt },
                                    label = { Text(bn(dt), fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    colors = surveyFilterChipColors(),
                                    border = surveyFilterChipBorder(isSelected)
                                )
                            }
                        }
                    }
                }

                if (villages.isNotEmpty()) {
                    Text("গ্রাম ফিল্টার (ঐচ্ছিক)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SlateText)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val allSel = selectedVillage.isBlank()
                        FilterChip(
                            selected = allSel,
                            onClick = { selectedVillage = "" },
                            label = { Text("সব গ্রাম", fontSize = 11.sp, fontWeight = if (allSel) FontWeight.Bold else FontWeight.Normal) },
                            colors = surveyFilterChipColors(),
                            border = surveyFilterChipBorder(allSel)
                        )
                        villages.forEach { v ->
                            val vSel = selectedVillage == v
                            FilterChip(
                                selected = vSel,
                                onClick = { selectedVillage = if (vSel) "" else v },
                                label = { Text(v, fontSize = 11.sp, fontWeight = if (vSel) FontWeight.Bold else FontWeight.Normal) },
                                colors = surveyFilterChipColors(),
                                border = surveyFilterChipBorder(vSel)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("শিরোনামে স্কুল ও তারিখ দেখান", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                    Switch(checked = includeSubtitle, onCheckedChange = { includeSubtitle = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("পৃষ্ঠায় ১৬ সারি পূর্ণ রাখতে ফাঁকা ঘর রাখুন", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                    Switch(checked = padFullPage, onCheckedChange = { padFullPage = it })
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f))
                ) {
                    Text(
                        if (filteredItems.isEmpty()) {
                            "নির্বাচিত ফিল্টারে কোনো শিশু নেই — ১৬ সারির ফাঁকা জরিপ ফর্ম (১ পৃষ্ঠা) তৈরি হবে।"
                        } else {
                            "তালিকাবদ্ধ শিশু: ${bn(filteredItems.size.toString())} জন • মোট পৃষ্ঠা: ${bn(totalPages.toString())}টি (A4 Landscape)"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealPrimary,
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onPreview(payload, suggestedFileName) },
                        modifier = Modifier.weight(1f).testTag("survey_register_preview_btn")
                    ) {
                        Text("প্রিভিউ", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onPrintPdf(payload, suggestedFileName) },
                        enabled = canExportPdf,
                        modifier = Modifier.weight(1f).testTag("survey_register_print_btn")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("প্রিন্ট", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onExportPdf(payload, suggestedFileName) },
                enabled = canExportPdf,
                modifier = Modifier.testTag("survey_register_download_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("PDF ডাউনলোড")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}

@Composable
fun ChildSurveyRegisterPreviewDialog(
    payload: ChildSurveyRegisterPdfPayload,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit
) {
    val ctx = LocalContext.current
    val totalPages = remember(payload) { ChildSurveyRegisterPdfGen.pageCount(payload) }
    var currentPage by remember { mutableIntStateOf(0) }
    val isDark = AppThemeState.isDark

    val pageBitmap by produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = payload,
        key2 = currentPage,
        key3 = isDark
    ) {
        value = withContext(Dispatchers.Default) {
            ChildSurveyRegisterPdfGen.renderPageBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = currentPage,
                scale = 2.0f,
                darkPreview = isDark
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "জরিপ ফর্ম প্রিভিউ (পৃষ্ঠা ${bn((currentPage + 1).toString())}/${bn(totalPages.toString())})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onExportPdf, modifier = Modifier.testTag("survey_register_preview_export_btn")) {
                            Icon(Icons.Rounded.Download, contentDescription = "PDF ডাউনলোড", tint = TealPrimary)
                        }
                        IconButton(onClick = onPrintPdf, modifier = Modifier.testTag("survey_register_preview_print_btn")) {
                            Icon(Icons.Rounded.Print, contentDescription = "প্রিন্ট", tint = IndigoOffice)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(SlateBg)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = pageBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "শিশু জরিপ ফর্ম পৃষ্ঠা ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("প্রিভিউ তৈরি হচ্ছে...", color = SlateMuted)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (currentPage > 0) currentPage-- },
                        enabled = currentPage > 0
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                        Text("পূর্বের পৃষ্ঠা")
                    }
                    Button(
                        onClick = onExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF ডাউনলোড")
                    }
                    OutlinedButton(
                        onClick = { if (currentPage < totalPages - 1) currentPage++ },
                        enabled = currentPage < totalPages - 1
                    ) {
                        Text("পরের পৃষ্ঠা")
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

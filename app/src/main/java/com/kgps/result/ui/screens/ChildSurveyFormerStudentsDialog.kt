@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AcademicYearSession
import com.kgps.result.ChildSurveyDatabase
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveySmartAssist
import com.kgps.result.LeaverCategory
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.SurveyEducationStatus
import com.kgps.result.SurveyFormerStudent
import com.kgps.result.SurveyGender
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.components.launchStudentDial
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@Composable
fun ChildSurveyFormerStudentsDialog(
    db: ChildSurveyDatabase,
    surveyYear: Int,
    students: List<Student>,
    settings: Settings,
    academicSessions: List<AcademicYearSession>,
    onDismiss: () -> Unit,
    onSaveFormerStudent: (SurveyFormerStudent) -> Unit,
    onDeleteFormerStudent: (SurveyFormerStudent) -> Unit,
    onImportArchivedAlumni: () -> Unit,
    onMoveHoldSurveyChildren: () -> Unit,
    onImportDelimitedText: (String) -> Unit,
    onPickCsvFileForFormer: () -> Unit,
    onExportCsv: () -> Unit,
    onAddSiblingToSurvey: (SurveyFormerStudent) -> Unit
) {
    val ctx = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedYearFilter by remember { mutableStateOf("") }
    var editingFormer by remember { mutableStateOf<Pair<Boolean, SurveyFormerStudent?>?>(null) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var confirmDeleteFormer by remember { mutableStateOf<SurveyFormerStudent?>(null) }

    val fieldSuggestions = remember(db, surveyYear, students, settings, academicSessions) {
        ChildSurveySmartAssist.buildFieldSuggestions(
            db = db,
            surveyYear = surveyYear,
            currentStudents = students,
            currentSettings = settings,
            academicSessions = academicSessions
        )
    }

    val pendingArchiveCount = remember(db.formerStudents, academicSessions, settings) {
        val working = db.formerStudents.toMutableList()
        var cnt = 0
        academicSessions.forEach { sess ->
            val sessSettings = if (sess.settings.school.isNotBlank() || sess.settings.customFields.isNotEmpty()) {
                sess.settings
            } else settings
            sess.archivedLeavers
                .filter { it.category == LeaverCategory.ALUMNI }
                .forEach { leaver ->
                    val hit = ChildSurveyEngine.findMatchingFormerStudent(
                        existing = working,
                        name = leaver.student.name,
                        fatherName = com.kgps.result.StudentProfileHelper.resolveFatherName(leaver.student, sessSettings),
                        birthRegNo = ChildSurveyEngine.resolveStudentBirthRegNo(leaver.student, sessSettings),
                        linkedStudentId = leaver.student.id
                    )
                    if (hit == null) {
                        cnt++
                        working += ChildSurveyEngine.formerStudentFromArchivedLeaver(
                            leaver = leaver,
                            settings = sessSettings,
                            existing = working,
                            fallbackYear = sess.year
                        )
                    }
                }
        }
        cnt
    }

    val holdSurveyChildrenCount = remember(db.children, db.snapshots, surveyYear) {
        val holdIds = db.snapshots
            .filter { it.surveyYear == surveyYear && it.educationStatus == SurveyEducationStatus.HOLD_OR_COMPLETED }
            .mapTo(HashSet()) { it.childId }
        db.children.count { it.id in holdIds }
    }

    val exitYears = remember(db.formerStudents) {
        db.formerStudents
            .mapNotNull { it.exitYear.trim().takeIf { yr -> yr.isNotEmpty() } }
            .distinct()
            .sortedDescending()
    }

    val filteredFormer by remember(db.formerStudents, searchQuery, selectedYearFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val qAscii = fromBn(q)
            db.formerStudents
                .filter { f ->
                    val okYear = selectedYearFilter.isBlank() || f.exitYear.trim() == selectedYearFilter
                    val okQuery = q.isEmpty() ||
                        f.name.lowercase().contains(q) ||
                        f.fatherName.lowercase().contains(q) ||
                        f.motherName.lowercase().contains(q) ||
                        f.village.lowercase().contains(q) ||
                        fromBn(f.mobile).lowercase().contains(qAscii) ||
                        fromBn(f.birthRegNo).lowercase().contains(qAscii) ||
                        fromBn(f.exitYear).lowercase().contains(qAscii) ||
                        f.lastClassLabel.lowercase().contains(q) ||
                        f.currentStatusNote.lowercase().contains(q)
                    okYear && okQuery
                }
                .sortedWith(
                    compareByDescending<SurveyFormerStudent> { fromBn(it.exitYear).filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
                        .thenBy { fromBn(it.lastRollNo).filter { ch -> ch.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE }
                        .thenBy { it.name }
                )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .widthIn(max = 840.dp)
                .heightIn(max = 820.dp),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = IndigoSoft,
                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f))
                            ) {
                                Icon(
                                    Icons.Rounded.HistoryEdu,
                                    contentDescription = null,
                                    tint = IndigoOffice,
                                    modifier = Modifier.padding(7.dp).size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    "প্রাক্তন শিক্ষার্থী (${bn(db.formerStudents.size.toString())} জন)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    "শুধু ডেটা সংরক্ষণ — শিশু জরিপ বা খানা গণনায় যুক্ত হবে না",
                                    fontSize = 11.sp,
                                    color = IndigoOffice,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("survey_former_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }

                // Action Bar + Search
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { editingFormer = Pair(true, null) },
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor(IndigoOffice)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 38.dp).testTag("survey_former_add_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("প্রাক্তন যোগ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { showBulkImportDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 38.dp).testTag("survey_former_import_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Excel / পেস্ট", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        if (pendingArchiveCount > 0) {
                            OutlinedButton(
                                onClick = onImportArchivedAlumni,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 38.dp).testTag("survey_former_import_archive_btn")
                            ) {
                                Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(15.dp), tint = TealPrimary)
                                Spacer(Modifier.width(4.dp))
                                Text("আর্কাইভ থেকে (${bn(pendingArchiveCount.toString())})", fontSize = 11.5.sp, color = TealPrimary)
                            }
                        }

                        if (holdSurveyChildrenCount > 0) {
                            OutlinedButton(
                                onClick = onMoveHoldSurveyChildren,
                                border = BorderStroke(1.dp, AmberNotice.copy(alpha = 0.55f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 38.dp).testTag("survey_former_move_hold_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(15.dp), tint = AmberNotice)
                                Spacer(Modifier.width(4.dp))
                                Text("জরিপের প্রাক্তন সরান (${bn(holdSurveyChildrenCount.toString())})", fontSize = 11.sp, color = AmberNotice)
                            }
                        }

                        if (db.formerStudents.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onExportCsv,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 38.dp).testTag("survey_former_export_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CSV", fontSize = 11.5.sp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "মুছুন", modifier = Modifier.size(16.dp))
                                }
                            }
                        } else null,
                        placeholder = { Text("নাম, পিতা, মাতা, গ্রাম, মোবাইল, সাল...", fontSize = 12.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("survey_former_search_input")
                    )

                    if (exitYears.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedYearFilter.isBlank(),
                                onClick = { selectedYearFilter = "" },
                                label = { Text("সব (${bn(db.formerStudents.size.toString())})", fontSize = 11.sp) },
                                colors = surveyFilterChipColors(IndigoOffice),
                                border = surveyFilterChipBorder(selectedYearFilter.isBlank(), IndigoOffice)
                            )
                            exitYears.forEach { yr ->
                                val isSel = selectedYearFilter == yr
                                val cnt = db.formerStudents.count { it.exitYear.trim() == yr }
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedYearFilter = if (isSel) "" else yr },
                                    label = { Text("${bn(yr)} (${bn(cnt.toString())})", fontSize = 11.sp) },
                                    colors = surveyFilterChipColors(IndigoOffice),
                                    border = surveyFilterChipBorder(isSel, IndigoOffice)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SurveyThemeTokens.cardBorder())

                // List Body
                if (filteredFormer.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .padding(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = IndigoOffice.copy(alpha = 0.7f), modifier = Modifier.size(36.dp))
                            Text(
                                if (db.formerStudents.isEmpty()) {
                                    "এখনো কোনো প্রাক্তন শিক্ষার্থীর ডেটা যোগ করা হয়নি"
                                } else {
                                    "খোঁজার সাথে কোনো প্রাক্তন শিক্ষার্থী মেলেনি"
                                },
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Text(
                                "এখানে যোগ করা প্রাক্তন শিক্ষার্থীরা জরিপ, খানা বা ছক সংখ্যায় গণনা হবে না — কেবল তথ্য সংরক্ষণ ও ভাই/বোন অটো-ফিলের জন্য ব্যবহৃত হবে।",
                                fontSize = 12.sp,
                                color = SlateMuted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(filteredFormer, key = { it.id }) { former ->
                            val parentLine = buildList {
                                if (former.fatherName.isNotBlank()) add("পিতা: ${former.fatherName}")
                                if (former.motherName.isNotBlank()) add("মাতা: ${former.motherName}")
                            }.joinToString(" • ")
                            val infoLine = buildList {
                                if (former.village.isNotBlank()) add("গ্রাম: ${former.village}")
                                if (former.dob.isNotBlank()) add("জন্ম: ${bn(former.dob)}")
                                if (former.birthRegNo.isNotBlank()) add("নিবন্ধন: ${bn(former.birthRegNo)}")
                                if (former.mobile.isNotBlank()) add("মোবাইল: ${bn(former.mobile)}")
                            }.joinToString(" • ")

                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
                                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                                modifier = Modifier.fillMaxWidth().testTag("survey_former_card_${former.id}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            val gIcon = when (former.gender) {
                                                SurveyGender.BOY -> Icons.Rounded.Male to SkyInfo
                                                SurveyGender.GIRL -> Icons.Rounded.Female to RoseDanger
                                                SurveyGender.OTHER, SurveyGender.UNKNOWN -> Icons.Rounded.Person to SlateMuted
                                            }
                                            Icon(gIcon.first, contentDescription = null, tint = gIcon.second, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = former.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (former.lastClassLabel.isNotBlank() || former.exitYear.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = IndigoSoft,
                                                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f))
                                                ) {
                                                    val tagText = buildList {
                                                        if (former.lastClassLabel.isNotBlank()) add(former.lastClassLabel)
                                                        if (former.exitYear.isNotBlank()) add(bn(former.exitYear))
                                                    }.joinToString(" · ")
                                                    Text(
                                                        tagText,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = IndigoOffice,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (former.lastRollNo.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = SurveyThemeTokens.pillSurface(),
                                                    border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
                                                ) {
                                                    Text(
                                                        "রোল ${bn(former.lastRollNo)}",
                                                        fontSize = 10.sp,
                                                        color = SlateMuted,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (parentLine.isNotBlank()) {
                                        Text(
                                            parentLine,
                                            fontSize = 12.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (infoLine.isNotBlank()) {
                                        Text(
                                            infoLine,
                                            fontSize = 11.5.sp,
                                            color = SlateMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (former.currentStatusNote.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SurveyThemeTokens.pillSurface(),
                                            border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                                        ) {
                                            Text(
                                                "অবস্থান/নোট: ${former.currentStatusNote}",
                                                fontSize = 11.sp,
                                                color = SlateText,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            if (former.mobile.isNotBlank()) {
                                                Surface(
                                                    onClick = {
                                                        launchStudentDial(ctx, former.mobile) { msg ->
                                                            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(7.dp),
                                                    color = EmeraldSoft,
                                                    border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.35f)),
                                                    modifier = Modifier.heightIn(min = 28.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Call, contentDescription = "কল", tint = EmeraldGrade, modifier = Modifier.size(12.dp))
                                                        Text("কল", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = EmeraldGrade)
                                                    }
                                                }
                                            }
                                            Surface(
                                                onClick = { onAddSiblingToSurvey(former) },
                                                shape = RoundedCornerShape(7.dp),
                                                color = TealSoft,
                                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                                                modifier = Modifier
                                                    .heightIn(min = 28.dp)
                                                    .testTag("survey_former_add_sibling_${former.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                                                    Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                                                    Text("ভাই/বোন জরিপে", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                                }
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Surface(
                                                onClick = { editingFormer = Pair(true, former) },
                                                shape = RoundedCornerShape(7.dp),
                                                color = IndigoSoft,
                                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.28f)),
                                                modifier = Modifier
                                                    .heightIn(min = 28.dp)
                                                    .testTag("survey_former_edit_${former.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = IndigoOffice, modifier = Modifier.size(12.dp))
                                                    Text("সম্পাদনা", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                                                }
                                            }
                                            Surface(
                                                onClick = { confirmDeleteFormer = former },
                                                shape = RoundedCornerShape(7.dp),
                                                color = RoseBg,
                                                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.32f)),
                                                modifier = Modifier
                                                    .heightIn(min = 28.dp)
                                                    .testTag("survey_former_delete_${former.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(14.dp))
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
    }

    editingFormer?.let { (open, initial) ->
        if (open) {
            ChildSurveyEditFormerStudentDialog(
                initial = initial,
                existingFormer = db.formerStudents,
                defaultExitYear = (surveyYear - 1).toString(),
                fieldSuggestions = fieldSuggestions,
                onDismiss = { editingFormer = null },
                onSave = { saved ->
                    onSaveFormerStudent(saved)
                    editingFormer = null
                }
            )
        }
    }

    if (showBulkImportDialog) {
        ChildSurveyFormerImportDialog(
            defaultExitYear = (surveyYear - 1).toString(),
            onDismiss = { showBulkImportDialog = false },
            onPickCsvFile = {
                showBulkImportDialog = false
                onPickCsvFileForFormer()
            },
            onImportText = { raw ->
                onImportDelimitedText(raw)
                showBulkImportDialog = false
            }
        )
    }

    confirmDeleteFormer?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteFormer = null },
            title = { Text("প্রাক্তন শিক্ষার্থীর তথ্য মুছবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${target.name}\" প্রাক্তন শিক্ষার্থীর তালিকা থেকে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFormerStudent(target)
                        confirmDeleteFormer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFormer = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun ChildSurveyEditFormerStudentDialog(
    initial: SurveyFormerStudent?,
    existingFormer: List<SurveyFormerStudent>,
    defaultExitYear: String,
    fieldSuggestions: com.kgps.result.SurveyFieldSuggestions,
    onDismiss: () -> Unit,
    onSave: (SurveyFormerStudent) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var nameEn by remember(initial) { mutableStateOf(initial?.nameEn.orEmpty()) }
    var fatherName by remember(initial) { mutableStateOf(initial?.fatherName.orEmpty()) }
    var motherName by remember(initial) { mutableStateOf(initial?.motherName.orEmpty()) }
    var gender by remember(initial) { mutableStateOf(initial?.gender ?: SurveyGender.UNKNOWN) }
    var religion by remember(initial) { mutableStateOf(initial?.religion?.ifBlank { "ইসলাম" } ?: "ইসলাম") }
    var dob by remember(initial) { mutableStateOf(initial?.dob.orEmpty()) }
    var birthRegNo by remember(initial) { mutableStateOf(initial?.birthRegNo.orEmpty()) }
    var mobile by remember(initial) { mutableStateOf(initial?.mobile.orEmpty()) }
    var lastClassLabel by remember(initial) { mutableStateOf(initial?.lastClassLabel?.ifBlank { "৫ম" } ?: "৫ম") }
    var exitYear by remember(initial) { mutableStateOf(initial?.exitYear?.ifBlank { defaultExitYear } ?: defaultExitYear) }
    var lastRollNo by remember(initial) { mutableStateOf(initial?.lastRollNo.orEmpty()) }
    var currentStatusNote by remember(initial) { mutableStateOf(initial?.currentStatusNote.orEmpty()) }
    var village by remember(initial) { mutableStateOf(initial?.village.orEmpty()) }
    var post by remember(initial) { mutableStateOf(initial?.post.orEmpty()) }
    var union by remember(initial) { mutableStateOf(initial?.union.orEmpty()) }
    var upazila by remember(initial) { mutableStateOf(initial?.upazila?.ifBlank { fieldSuggestions.defaultUpazila } ?: fieldSuggestions.defaultUpazila) }
    var district by remember(initial) { mutableStateOf(initial?.district?.ifBlank { fieldSuggestions.defaultDistrict } ?: fieldSuggestions.defaultDistrict) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val classOptions = remember { listOf("৫ম", "৪র্থ", "৩য়", "২য়", "১ম", "প্রাক-প্রাথমিক") }
    val religionOptions = remember { listOf("ইসলাম", "হিন্দু", "বৌদ্ধ", "খ্রীষ্টান", "অন্যান্য") }
    val noteOptions = remember { listOf("৫ম সমাপ্ত", "৬ষ্ঠ শ্রেণিতে ভর্তি", "মাধ্যমিক বিদ্যালয়ে অধ্যয়নরত", "মাদ্রাসায় অধ্যয়নরত", "অন্যত্র স্থানান্তরিত") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 760.dp)
                .heightIn(max = 820.dp)
                .imePadding(),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (initial == null) "নতুন প্রাক্তন শিক্ষার্থী যোগ" else "প্রাক্তন শিক্ষার্থীর তথ্য সম্পাদনা",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = SlateText
                            )
                            Text(
                                "জরিপ তালিকায় যুক্ত হবে না — শুধু প্রাক্তন রেকর্ড",
                                fontSize = 11.sp,
                                color = IndigoOffice
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorMsg = null },
                        label = { Text("শিক্ষার্থীর নাম (বাংলা) *") },
                        singleLine = true,
                        isError = errorMsg != null && name.isBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("survey_former_name_input")
                    )

                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text("ইংরেজি নাম (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = fatherName,
                            onValueChange = { fatherName = it },
                            label = { Text("পিতার নাম") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("survey_former_father_input")
                        )
                        OutlinedTextField(
                            value = motherName,
                            onValueChange = { motherName = it },
                            label = { Text("মাতার নাম") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("survey_former_mother_input")
                        )
                    }

                    // Gender & Religion
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(SurveyGender.BOY, SurveyGender.GIRL, SurveyGender.OTHER).forEach { g ->
                            val sel = gender == g
                            FilterChip(
                                selected = sel,
                                onClick = { gender = if (sel) SurveyGender.UNKNOWN else g },
                                leadingIcon = if (sel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                label = { Text(g.labelBn, fontSize = 11.5.sp) },
                                colors = surveyFilterChipColors(IndigoOffice),
                                border = surveyFilterChipBorder(sel, IndigoOffice)
                            )
                        }
                        religionOptions.take(3).forEach { rel ->
                            val sel = religion == rel
                            FilterChip(
                                selected = sel,
                                onClick = { religion = rel },
                                label = { Text(rel, fontSize = 11.sp) },
                                colors = surveyFilterChipColors(TealPrimary),
                                border = surveyFilterChipBorder(sel, TealPrimary)
                            )
                        }
                    }

                    // Last Class, Exit Year, Roll
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SurveySuggestionComboField(
                            value = lastClassLabel,
                            onValueChange = { lastClassLabel = it },
                            label = "শেষ শ্রেণি",
                            suggestions = classOptions,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = exitYear,
                            onValueChange = { exitYear = fromBn(it).filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("বিদায়ের সাল") },
                            placeholder = { Text("যেমন: 2024") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f).testTag("survey_former_exit_year_input")
                        )
                        OutlinedTextField(
                            value = lastRollNo,
                            onValueChange = { lastRollNo = it },
                            label = { Text("শেষ রোল") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }

                    // DOB & BRN & Mobile
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dob,
                            onValueChange = { dob = it },
                            label = { Text("জন্মতারিখ") },
                            placeholder = { Text("dd/MM/yyyy") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it },
                            label = { Text("মোবাইল নম্বর") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("survey_former_mobile_input")
                        )
                    }

                    OutlinedTextField(
                        value = birthRegNo,
                        onValueChange = { birthRegNo = fromBn(it).filter { ch -> ch.isDigit() }.take(17) },
                        label = { Text("জন্মনিবন্ধন নম্বর (১৭ অঙ্ক)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SurveySuggestionComboField(
                            value = village,
                            onValueChange = { nextV ->
                                village = nextV
                                ChildSurveySmartAssist.resolveAddressForVillage(nextV, fieldSuggestions)?.let { prof ->
                                    if (post.isBlank() && prof.post.isNotBlank()) post = prof.post
                                    if (union.isBlank() && prof.union.isNotBlank()) union = prof.union
                                    if (prof.upazila.isNotBlank()) upazila = prof.upazila
                                    if (prof.district.isNotBlank()) district = prof.district
                                }
                            },
                            label = "গ্রাম / মহল্লা",
                            suggestions = fieldSuggestions.villages,
                            fieldTestTag = "survey_former_village_input",
                            modifier = Modifier.weight(1f)
                        )
                        SurveySuggestionComboField(
                            value = post,
                            onValueChange = { post = it },
                            label = "ডাকঘর",
                            suggestions = fieldSuggestions.posts,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SurveySuggestionComboField(
                            value = union,
                            onValueChange = { union = it },
                            label = "ইউনিয়ন",
                            suggestions = fieldSuggestions.unions,
                            modifier = Modifier.weight(1f)
                        )
                        SurveySuggestionComboField(
                            value = upazila,
                            onValueChange = { upazila = it },
                            label = "উপজেলা",
                            suggestions = fieldSuggestions.upazilas,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SurveySuggestionComboField(
                        value = currentStatusNote,
                        onValueChange = { currentStatusNote = it },
                        label = "বর্তমান অবস্থান / মন্তব্য (ঐচ্ছিক)",
                        placeholder = "যেমন: ৬ষ্ঠ শ্রেণি, উচ্চ বিদ্যালয় / ৫ম সমাপ্ত",
                        suggestions = noteOptions,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMsg != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RoseBg,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                errorMsg.orEmpty(),
                                color = RoseDanger,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("বাতিল") }
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            if (cleanName.isEmpty()) {
                                errorMsg = "শিক্ষার্থীর নাম লিখুন"
                                return@Button
                            }
                            val saved = SurveyFormerStudent(
                                id = initial?.id ?: ChildSurveyEngine.generateFormerStudentId(existingFormer),
                                name = cleanName,
                                nameEn = nameEn.trim(),
                                fatherName = fatherName.trim(),
                                fatherEn = initial?.fatherEn.orEmpty(),
                                motherName = motherName.trim(),
                                motherEn = initial?.motherEn.orEmpty(),
                                dob = dob.trim(),
                                birthRegNo = birthRegNo.trim(),
                                gender = gender,
                                specialNeeds = initial?.specialNeeds ?: com.kgps.result.SurveySpecialNeedsType.NONE,
                                religion = religion.trim().ifBlank { "ইসলাম" },
                                village = village.trim(),
                                post = post.trim(),
                                union = union.trim(),
                                upazila = upazila.trim(),
                                district = district.trim(),
                                birthPlace = initial?.birthPlace.orEmpty(),
                                mobile = mobile.trim(),
                                addressNote = initial?.addressNote.orEmpty(),
                                exitYear = exitYear.trim(),
                                lastClassLabel = lastClassLabel.trim().ifBlank { "৫ম" },
                                lastRollNo = lastRollNo.trim(),
                                currentStatusNote = currentStatusNote.trim(),
                                linkedStudentId = initial?.linkedStudentId.orEmpty(),
                                updatedAtMs = System.currentTimeMillis()
                            )
                            onSave(saved)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor(IndigoOffice)),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_former_save_btn")
                    ) {
                        Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildSurveyFormerImportDialog(
    defaultExitYear: String,
    onDismiss: () -> Unit,
    onPickCsvFile: () -> Unit,
    onImportText: (String) -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    val previewRows = remember(rawText) {
        if (rawText.isBlank()) 0 else rawText.lines().count { it.isNotBlank() }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 760.dp)
                .heightIn(max = 740.dp)
                .imePadding(),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("প্রাক্তন শিক্ষার্থী Excel / CSV আমদানি", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = SlateText)
                            Text("জরিপে নয় — শুধু প্রাক্তন শিক্ষার্থী তালিকায় যোগ হবে", fontSize = 11.sp, color = IndigoOffice)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder)
                    ) {
                        Text(
                            "কলাম ফরম্যাট (হেডারসহ বা হেডার ছাড়া): নাম, পিতা, মাতা, জন্মতারিখ, জন্মনিবন্ধন, মোবাইল, গ্রাম, শেষ শ্রেণি, রোল, বিদায়ের সাল (ফাঁকা থাকলে ${bn(defaultExitYear)} বসবে)",
                            fontSize = 11.5.sp,
                            color = SlateText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = onPickCsvFile,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).testTag("survey_former_pick_csv_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ফোন থেকে CSV / TSV ফাইল বেছে নিন")
                    }
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("প্রাক্তন শিক্ষার্থীর তালিকা এখানে পেস্ট করুন") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth().testTag("survey_former_csv_paste_input")
                    )
                    if (previewRows > 0) {
                        Text(
                            "শনাক্তকৃত লাইন: ${bn(previewRows.toString())}টি",
                            fontSize = 12.sp,
                            color = IndigoOffice,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("বাতিল") }
                    Button(
                        onClick = { onImportText(rawText) },
                        enabled = rawText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor(IndigoOffice)),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_former_confirm_import_btn")
                    ) {
                        Text("প্রাক্তন তালিকায় যোগ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

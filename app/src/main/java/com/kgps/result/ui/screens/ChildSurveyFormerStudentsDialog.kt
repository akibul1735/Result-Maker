@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.kgps.result.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.kgps.result.ChildSurveyImportExport
import com.kgps.result.ChildSurveySmartAssist
import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.LeaverCategory
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.SurveyEducationStatus
import com.kgps.result.SurveyFormerImportOutcome
import com.kgps.result.SurveyFormerStudent
import com.kgps.result.SurveyGender
import com.kgps.result.SurveySpecialNeedsType
import com.kgps.result.backup.XlsxImporter
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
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
    onDeleteFormerStudents: (List<SurveyFormerStudent>) -> Unit,
    onImportArchivedAlumni: () -> Unit,
    onMoveHoldSurveyChildren: () -> Unit = {},
    onImportFormerOutcome: (SurveyFormerImportOutcome) -> Unit,
    onExportCsv: () -> Unit,
    onAddSiblingToSurvey: (SurveyFormerStudent) -> Unit,
    overAgeSurveyCount: Int = 0,
    onMoveOverAgeToFormer: () -> Unit = {},
    onRestoreFormerToSurvey: (SurveyFormerStudent) -> Unit = {},
    onRestoreManyFormerToSurvey: (List<SurveyFormerStudent>) -> Unit = {}
) {
    val ctx = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedYearFilter by remember { mutableStateOf("") }
    var onlyPartialFilter by remember { mutableStateOf(false) }
    var editingFormer by remember { mutableStateOf<Pair<Boolean, SurveyFormerStudent?>?>(null) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var showFormerMenu by remember { mutableStateOf(false) }
    var selectedFormerIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var biometricDeleteTargets by remember { mutableStateOf<List<SurveyFormerStudent>>(emptyList()) }

    val validFormerIds = remember(db.formerStudents) {
        db.formerStudents.map { it.id }.toSet()
    }
    val activeSelectedIds = remember(selectedFormerIds, validFormerIds) {
        selectedFormerIds.intersect(validFormerIds)
    }
    val selectionActive = activeSelectedIds.isNotEmpty()

    fun toggleFormerSelection(id: String) {
        selectedFormerIds = if (id in selectedFormerIds) {
            selectedFormerIds - id
        } else {
            selectedFormerIds + id
        }
    }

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
        ChildSurveyEngine.countPendingArchivedAlumni(
            formerStudents = db.formerStudents,
            academicSessions = academicSessions,
            settings = settings
        )
    }

    val exitYearCounts = remember(db.formerStudents) {
        db.formerStudents
            .mapNotNull { it.exitYear.trim().takeIf { yr -> yr.isNotEmpty() } }
            .groupingBy { it }
            .eachCount()
    }
    val exitYears = remember(exitYearCounts) {
        exitYearCounts.keys.sortedDescending()
    }

    val partialCount = remember(db.formerStudents) {
        db.formerStudents.count { ChildSurveyEngine.isFormerStudentPartial(it) }
    }

    val filteredFormer by remember(db.formerStudents, searchQuery, selectedYearFilter, onlyPartialFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val qAscii = fromBn(q)
            db.formerStudents
                .filter { f ->
                    val okYear = selectedYearFilter.isBlank() || f.exitYear.trim() == selectedYearFilter
                    val okPartial = !onlyPartialFilter || ChildSurveyEngine.isFormerStudentPartial(f)
                    val okQuery = q.isEmpty() ||
                        f.name.lowercase().contains(q) ||
                        f.nameEn.lowercase().contains(q) ||
                        f.fatherName.lowercase().contains(q) ||
                        f.fatherEn.lowercase().contains(q) ||
                        f.motherName.lowercase().contains(q) ||
                        f.motherEn.lowercase().contains(q) ||
                        f.village.lowercase().contains(q) ||
                        f.post.lowercase().contains(q) ||
                        f.union.lowercase().contains(q) ||
                        f.addressNote.lowercase().contains(q) ||
                        fromBn(f.mobile).lowercase().contains(qAscii) ||
                        fromBn(f.birthRegNo).lowercase().contains(qAscii) ||
                        fromBn(f.exitYear).lowercase().contains(qAscii) ||
                        f.lastClassLabel.lowercase().contains(q) ||
                        f.currentStatusNote.lowercase().contains(q)
                    okYear && okPartial && okQuery
                }
                .sortedWith(
                    compareByDescending<SurveyFormerStudent> { fromBn(it.exitYear).filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
                        .thenBy { fromBn(it.lastRollNo).filter { ch -> ch.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE }
                        .thenBy { it.name }
                )
        }
    }

    Dialog(
        onDismissRequest = {
            if (selectionActive) {
                selectedFormerIds = emptySet()
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler {
            if (selectionActive) {
                selectedFormerIds = emptySet()
            } else {
                onDismiss()
            }
        }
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
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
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
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "সার্চ ও প্রি-ফিল · লং-প্রেস করে একাধিক বাছাই",
                                    fontSize = 11.sp,
                                    color = IndigoOffice,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { editingFormer = Pair(true, null) },
                                colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor(IndigoOffice)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("survey_former_add_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("যোগ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Box {
                                IconButton(
                                    onClick = { showFormerMenu = true },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("survey_former_menu_btn")
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "মেনু", tint = SlateText)
                                }
                                DropdownMenu(
                                    expanded = showFormerMenu,
                                    onDismissRequest = { showFormerMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("প্রাক্তন শিক্ষার্থী ইমপোর্ট (Excel/পেস্ট)") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            showFormerMenu = false
                                            showBulkImportDialog = true
                                        },
                                        modifier = Modifier.testTag("survey_former_import_btn")
                                    )
                                    if (pendingArchiveCount > 0) {
                                        DropdownMenuItem(
                                            text = { Text("আর্কাইভ থেকে আনুন (${bn(pendingArchiveCount.toString())})") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Archive, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showFormerMenu = false
                                                onImportArchivedAlumni()
                                            },
                                            modifier = Modifier.testTag("survey_former_import_archive_btn")
                                        )
                                    }
                                    if (db.formerStudents.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("CSV এক্সপোর্ট") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Download, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showFormerMenu = false
                                                onExportCsv()
                                            },
                                            modifier = Modifier.testTag("survey_former_export_btn")
                                        )
                                    }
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
                }

                // Contextual Multi-Select Bar (shown ONLY on long-press selection)
                AnimatedVisibility(visible = selectionActive) {
                    val filteredIds = filteredFormer.map { it.id }.toSet()
                    val allFilteredSelected = filteredIds.isNotEmpty() && filteredIds.all { it in activeSelectedIds }
                    Surface(
                        color = RoseBg,
                        border = BorderStroke(0.5.dp, RoseDanger.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { selectedFormerIds = emptySet() },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("survey_former_clear_selection_btn")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "বাছাই বাতিল", tint = RoseDanger)
                                    }
                                    Text(
                                        text = "${bn(activeSelectedIds.size.toString())} জন নির্বাচিত",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = RoseDanger
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        selectedFormerIds = if (allFilteredSelected) {
                                            activeSelectedIds - filteredIds
                                        } else {
                                            activeSelectedIds + filteredIds
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("survey_former_select_all_btn")
                                ) {
                                    Icon(Icons.Rounded.SelectAll, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (allFilteredSelected) "সব ছাড়ুন" else "সব বাছুন",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RoseDanger
                                    )
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val targets = db.formerStudents.filter { it.id in activeSelectedIds }
                                        if (targets.isNotEmpty()) {
                                            onRestoreManyFormerToSurvey(targets)
                                            selectedFormerIds = emptySet()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("survey_former_multi_restore_btn")
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = "নির্বাচিতদের জরিপে ফেরান", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("জরিপে ফেরান", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        biometricDeleteTargets = db.formerStudents.filter { it.id in activeSelectedIds }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("survey_former_multi_delete_btn")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "নির্বাচিত মুছুন", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("মুছুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Search & Filters
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {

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
                        placeholder = { Text("নাম, পিতা, মাতা, গ্রাম, মোবাইল, সেশন...", fontSize = 12.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("survey_former_search_input")
                    )

                    if (exitYears.isNotEmpty() || partialCount > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedYearFilter.isBlank() && !onlyPartialFilter,
                                onClick = {
                                    selectedYearFilter = ""
                                    onlyPartialFilter = false
                                },
                                label = { Text("সব (${bn(db.formerStudents.size.toString())})", fontSize = 11.sp) },
                                colors = surveyFilterChipColors(IndigoOffice),
                                border = surveyFilterChipBorder(selectedYearFilter.isBlank() && !onlyPartialFilter, IndigoOffice)
                            )
                            if (partialCount > 0) {
                                FilterChip(
                                    selected = onlyPartialFilter,
                                    onClick = { onlyPartialFilter = !onlyPartialFilter },
                                    label = { Text("আংশিক তথ্য (${bn(partialCount.toString())})", fontSize = 11.sp) },
                                    colors = surveyFilterChipColors(AmberNotice),
                                    border = surveyFilterChipBorder(onlyPartialFilter, AmberNotice),
                                    modifier = Modifier.testTag("survey_former_partial_filter_chip")
                                )
                            }
                            exitYears.forEach { yr ->
                                val isSel = selectedYearFilter == yr
                                val cnt = exitYearCounts[yr] ?: 0
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedYearFilter = if (isSel) "" else yr },
                                    label = { Text("সেশন ${bn(yr)} (${bn(cnt.toString())})", fontSize = 11.sp) },
                                    colors = surveyFilterChipColors(IndigoOffice),
                                    border = surveyFilterChipBorder(isSel, IndigoOffice)
                                )
                            }
                        }
                    }

                    if (overAgeSurveyCount > 0) {
                        Surface(
                            onClick = onMoveOverAgeToFormer,
                            shape = RoundedCornerShape(10.dp),
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 42.dp)
                                .testTag("survey_former_move_overage_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.DriveFileMove,
                                    contentDescription = null,
                                    tint = AmberNotice,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "${bn(surveyYear.toString())} জরিপে বয়সসীমা পার হওয়া ${bn(overAgeSurveyCount.toString())} জনকে প্রাক্তনে নিন",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberNotice,
                                    modifier = Modifier.weight(1f)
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
                                "এখানে থাকা প্রাক্তন শিক্ষার্থীরা জরিপ বা ছক সংখ্যায় গণনা হবে না (সার্চ ও ভাই/বোনের তথ্য প্রি-ফিলে কাজে লাগবে)। প্রয়োজন হলে যেকোনো সময় 'জরিপে ফেরান' চাপলে আবার সক্রিয় জরিপ বছরে ফিরে যাবে।",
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
                            val isSelected = former.id in activeSelectedIds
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
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) RoseBg.copy(alpha = 0.55f) else SurveyThemeTokens.cardSurface()
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.7.dp else 1.dp,
                                    color = if (isSelected) RoseDanger else SurveyThemeTokens.cardBorder()
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionActive) {
                                                toggleFormerSelection(former.id)
                                            }
                                        },
                                        onLongClick = {
                                            toggleFormerSelection(former.id)
                                        }
                                    )
                                    .testTag("survey_former_card_${former.id}")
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
                                            if (selectionActive) {
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = if (isSelected) "নির্বাচিত" else "অনির্বাচিত",
                                                    tint = if (isSelected) RoseDanger else SlateMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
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
                                            if (former.specialNeeds.isSpecialNeeds) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = SkyInfo.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        former.specialNeeds.shortBn,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SkyInfo,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (ChildSurveyEngine.isFormerStudentPartial(former)) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = AmberBg,
                                                    border = BorderStroke(1.dp, AmberBorder)
                                                ) {
                                                    Text(
                                                        "আংশিক তথ্য",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = AmberNotice,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (former.lastClassLabel.isNotBlank() || former.exitYear.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = IndigoSoft,
                                                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f))
                                                ) {
                                                    val tagText = buildList {
                                                        if (former.lastClassLabel.isNotBlank()) add(former.lastClassLabel)
                                                        if (former.exitYear.isNotBlank()) add("সেশন ${bn(former.exitYear)}")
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

                                    if (!selectionActive) {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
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
                                                    modifier = Modifier.heightIn(min = 32.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Call, contentDescription = "কল", tint = EmeraldGrade, modifier = Modifier.size(13.dp))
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
                                                    .heightIn(min = 32.dp)
                                                    .testTag("survey_former_add_sibling_${former.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                                                    Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(12.dp))
                                                    Text("ভাই/বোন প্রি-ফিল", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                                }
                                            }
                                            Surface(
                                                onClick = { onRestoreFormerToSurvey(former) },
                                                shape = RoundedCornerShape(7.dp),
                                                color = TealSoft,
                                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .heightIn(min = 32.dp)
                                                    .testTag("survey_former_restore_${former.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Restore, contentDescription = "জরিপে ফেরান", tint = TealPrimary, modifier = Modifier.size(13.dp))
                                                    Text("জরিপে ফেরান", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TealPrimary)
                                                }
                                            }
                                            Surface(
                                                onClick = { editingFormer = Pair(true, former) },
                                                shape = RoundedCornerShape(7.dp),
                                                color = IndigoSoft,
                                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.28f)),
                                                modifier = Modifier
                                                    .heightIn(min = 32.dp)
                                                    .testTag("survey_former_edit_${former.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = IndigoOffice, modifier = Modifier.size(13.dp))
                                                    Text("সম্পাদনা", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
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
                defaultExitYear = "",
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
            db = db,
            defaultExitYear = "",
            targetSurveyYear = surveyYear,
            students = students,
            settings = settings,
            academicSessions = academicSessions,
            onDismiss = { showBulkImportDialog = false },
            onConfirmImport = { outcome ->
                onImportFormerOutcome(outcome)
                showBulkImportDialog = false
            }
        )
    }

    if (biometricDeleteTargets.isNotEmpty()) {
        val count = biometricDeleteTargets.size
        val desc = if (count == 1) {
            "\"${biometricDeleteTargets.first().name}\" প্রাক্তন শিক্ষার্থীর তালিকা থেকে স্থায়ীভাবে মুছে যাবে।"
        } else {
            "নির্বাচিত ${bn(count.toString())} জন প্রাক্তন শিক্ষার্থী তালিকা থেকে স্থায়ীভাবে মুছে যাবে।"
        }
        BiometricDeleteConfirmDialog(
            title = if (count == 1) "প্রাক্তন শিক্ষার্থী মুছে ফেলা" else "${bn(count.toString())} জন প্রাক্তন শিক্ষার্থী মুছে ফেলা",
            description = desc,
            warningDescription = "$desc মুছে ফেলার পর পূর্বাবস্থায় ফেরানো যাবে না।",
            confirmButtonTestTag = "survey_former_biometric_delete_confirm_btn",
            onDismiss = { biometricDeleteTargets = emptyList() },
            onConfirmedDelete = {
                val deletedIds = biometricDeleteTargets.map { it.id }.toSet()
                onDeleteFormerStudents(biometricDeleteTargets)
                selectedFormerIds = selectedFormerIds - deletedIds
                biometricDeleteTargets = emptyList()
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
    var specialNeeds by remember(initial) { mutableStateOf(initial?.specialNeeds ?: SurveySpecialNeedsType.NONE) }
    var religion by remember(initial) { mutableStateOf(initial?.religion?.ifBlank { "ইসলাম" } ?: "ইসলাম") }
    var dob by remember(initial) { mutableStateOf(bn(initial?.dob.orEmpty())) }
    var birthRegNo by remember(initial) { mutableStateOf(bn(initial?.birthRegNo.orEmpty())) }
    var mobile by remember(initial) { mutableStateOf(bn(initial?.mobile.orEmpty())) }
    var lastClassLabel by remember(initial) { mutableStateOf(initial?.lastClassLabel.orEmpty()) }
    var exitYear by remember(initial) { mutableStateOf(bn(initial?.exitYear?.ifBlank { defaultExitYear } ?: defaultExitYear)) }
    var lastRollNo by remember(initial) { mutableStateOf(bn(initial?.lastRollNo.orEmpty())) }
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
                                "শুধু সার্চ ও প্রি-ফিল রেফারেন্স — জরিপ তালিকায় যুক্ত হবে না",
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

                    // Special Needs (CWSN)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "বিশেষ চাহিদা (ঐচ্ছিক)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SurveySpecialNeedsType.entries.forEach { sn ->
                                val sel = specialNeeds == sn
                                FilterChip(
                                    selected = sel,
                                    onClick = { specialNeeds = sn },
                                    leadingIcon = if (sel) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    label = { Text(sn.shortBn, fontSize = 11.5.sp) },
                                    colors = surveyFilterChipColors(if (sn.isSpecialNeeds) SkyInfo else SlateMuted),
                                    border = surveyFilterChipBorder(sel, if (sn.isSpecialNeeds) SkyInfo else SlateMuted)
                                )
                            }
                        }
                    }

                    // Class, Session, Roll
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SurveySuggestionComboField(
                            value = lastClassLabel,
                            onValueChange = { lastClassLabel = it },
                            label = "শ্রেণি (ঐচ্ছিক)",
                            placeholder = "যেমন: ৫ম",
                            suggestions = classOptions,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = exitYear,
                            onValueChange = { exitYear = bn(fromBn(it).filter { ch -> ch.isDigit() || ch == '-' || ch == '/' }.take(12)) },
                            label = { Text("সেশন") },
                            placeholder = { Text("২০২৪ বা ২০২৩-২৪") },
                            singleLine = true,
                            modifier = Modifier.weight(0.95f).testTag("survey_former_exit_year_input")
                        )
                        OutlinedTextField(
                            value = lastRollNo,
                            onValueChange = { lastRollNo = bn(it) },
                            label = { Text("রোল") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    // DOB & BRN & Mobile
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dob,
                            onValueChange = { dob = bn(it) },
                            label = { Text("জন্মতারিখ") },
                            placeholder = { Text("১৫/০৬/২০১৮") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = bn(it) },
                            label = { Text("মোবাইল নম্বর") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("survey_former_mobile_input")
                        )
                    }

                    OutlinedTextField(
                        value = birthRegNo,
                        onValueChange = { birthRegNo = bn(fromBn(it).filter { ch -> ch.isDigit() }.take(17)) },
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
                                dob = fromBn(dob.trim()),
                                birthRegNo = fromBn(birthRegNo.trim()),
                                gender = gender,
                                specialNeeds = specialNeeds,
                                religion = religion.trim().ifBlank { "ইসলাম" },
                                village = village.trim(),
                                post = post.trim(),
                                union = union.trim(),
                                upazila = upazila.trim(),
                                district = district.trim(),
                                birthPlace = initial?.birthPlace.orEmpty(),
                                mobile = fromBn(mobile.trim()),
                                addressNote = initial?.addressNote.orEmpty(),
                                exitYear = fromBn(exitYear.trim()),
                                lastClassLabel = lastClassLabel.trim(),
                                lastRollNo = fromBn(lastRollNo.trim()),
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
fun ChildSurveyFormerImportDialog(
    db: ChildSurveyDatabase,
    defaultExitYear: String = "",
    initialRawText: String = "",
    targetSurveyYear: Int = db.activeYear,
    students: List<Student> = emptyList(),
    settings: Settings = DEFAULT_SETTINGS,
    academicSessions: List<AcademicYearSession> = emptyList(),
    onDismiss: () -> Unit,
    onConfirmImport: (SurveyFormerImportOutcome) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .widthIn(max = 880.dp)
                .heightIn(max = 840.dp)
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
                            Text(
                                "প্রাক্তন শিক্ষার্থী Excel / CSV আমদানি",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = SlateText
                            )
                            Text(
                                "শুধু সার্চ ও প্রি-ফিলের জন্য • সেশন নির্বাচন, শ্রেণি ও আংশিক তথ্য যাচাই",
                                fontSize = 11.sp,
                                color = IndigoOffice
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }

                ChildSurveyFormerImportPanel(
                    db = db,
                    defaultExitYear = defaultExitYear,
                    initialRawText = initialRawText,
                    targetSurveyYear = targetSurveyYear,
                    students = students,
                    settings = settings,
                    academicSessions = academicSessions,
                    modifier = Modifier.weight(1f, fill = false),
                    onDismiss = onDismiss,
                    onConfirmImport = onConfirmImport
                )
            }
        }
    }
}

private data class FormerClassGroupBlock(
    val title: String,
    val rows: List<ChildSurveyImportExport.FormerImportPreviewRow>
)

private data class FormerAsyncPreviewState(
    val preview: ChildSurveyImportExport.FormerImportPlanPreview =
        ChildSurveyImportExport.FormerImportPlanPreview(0, 0, 0, 0, 0, emptyList()),
    val completeClassBlocks: List<FormerClassGroupBlock> = emptyList(),
    val partialClassBlocks: List<FormerClassGroupBlock> = emptyList()
)

private fun resolveUriDisplayName(ctx: android.content.Context, uri: Uri): String {
    return runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx)?.trim().orEmpty() else ""
            } else ""
        }.orEmpty()
    }.getOrDefault("").ifBlank { "স্প্রেডশিট ফাইল" }
}

@Composable
fun ChildSurveyFormerImportPanel(
    db: ChildSurveyDatabase,
    defaultExitYear: String = "",
    initialRawText: String = "",
    targetSurveyYear: Int = db.activeYear,
    students: List<Student> = emptyList(),
    settings: Settings = DEFAULT_SETTINGS,
    academicSessions: List<AcademicYearSession> = emptyList(),
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    onConfirmImport: (SurveyFormerImportOutcome) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pastedText by remember(initialRawText) { mutableStateOf(initialRawText) }
    var fileSourceText by remember { mutableStateOf("") }
    var loadedFileName by remember { mutableStateOf("") }
    val rawText = fileSourceText.ifBlank { pastedText }

    var sessionDefault by remember(defaultExitYear) { mutableStateOf(defaultExitYear) }
    var overrideSessionForAll by remember { mutableStateOf(false) }
    var skipWithinFileDuplicates by remember { mutableStateOf(true) }
    var skipExistingFormerDuplicates by remember { mutableStateOf(true) }
    var skipCurrentActiveDuplicates by remember { mutableStateOf(true) }
    var previewTabMode by remember { mutableIntStateOf(0) }

    var isReadingFile by remember { mutableStateOf(false) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var isPreviewComputing by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var progressProcessed by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }
    var progressPhaseBn by remember { mutableStateOf("") }

    var analysis by remember {
        mutableStateOf(
            ChildSurveyImportExport.FormerImportSheetAnalysis(
                rows = emptyList(),
                delimiterLabel = "CSV",
                hasHeaderRow = false,
                headerRowIndex = 0,
                columnCount = 0,
                columns = emptyList()
            )
        )
    }

    var hasHeaderRow by remember(analysis) { mutableStateOf(analysis.hasHeaderRow) }
    var headerRowIndex by remember(analysis) { mutableIntStateOf(analysis.headerRowIndex) }
    var excludedRowNumbers by remember(rawText, hasHeaderRow, headerRowIndex) {
        mutableStateOf<Set<Int>>(emptySet())
    }
    val columnMappings = remember { mutableStateListOf<ChildSurveyImportExport.FormerImportField>() }
    val columnAutoNotes = remember { mutableStateListOf<String>() }
    val columnHeaders = remember { mutableStateListOf<String>() }
    val columnSamples = remember { mutableStateListOf<List<String>>() }

    var previewState by remember { mutableStateOf(FormerAsyncPreviewState()) }
    val preview = previewState.preview
    val completeClassBlocks = previewState.completeClassBlocks
    val partialClassBlocks = previewState.partialClassBlocks

    val sessionOptions = remember(academicSessions, targetSurveyYear, db.formerStudents) {
        buildList {
            academicSessions.map { it.year.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
            db.formerStudents.map { it.exitYear.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
            (targetSurveyYear downTo targetSurveyYear - 5).forEach { add(it.toString()) }
        }.distinct()
    }

    // Step 1: Parse & analyze raw spreadsheet text off the main thread
    LaunchedEffect(rawText) {
        val emptyAnalysis = ChildSurveyImportExport.FormerImportSheetAnalysis(
            rows = emptyList(),
            delimiterLabel = "CSV",
            hasHeaderRow = false,
            headerRowIndex = 0,
            columnCount = 0,
            columns = emptyList()
        )
        analysis = emptyAnalysis
        previewState = FormerAsyncPreviewState()
        if (rawText.isBlank()) {
            columnMappings.clear()
            columnAutoNotes.clear()
            columnHeaders.clear()
            columnSamples.clear()
            isAnalyzing = false
            return@LaunchedEffect
        }
        isAnalyzing = true
        progressProcessed = 0
        progressTotal = 1
        progressPhaseBn = "ফাইল বিশ্লেষণ ও কলাম শনাক্ত হচ্ছে..."
        if (fileSourceText.isBlank() && pastedText.length > 200) {
            delay(120)
        }
        val analyzed = ChildSurveyImportExport.analyzeFormerStudentDelimitedTextAsync(rawText) { done, total, phase ->
            progressProcessed = done
            progressTotal = total
            progressPhaseBn = phase
        }
        analysis = analyzed
        isAnalyzing = false
    }

    // Step 2: Re-analyze header & column samples off main thread when header options change
    LaunchedEffect(analysis, hasHeaderRow, headerRowIndex) {
        if (analysis.rows.isEmpty()) {
            columnMappings.clear()
            columnAutoNotes.clear()
            columnHeaders.clear()
            columnSamples.clear()
            return@LaunchedEffect
        }
        val reanalyzed = withContext(Dispatchers.Default) {
            ChildSurveyImportExport.reanalyzeFormerColumns(
                rows = analysis.rows,
                hasHeaderRow = hasHeaderRow,
                headerRowIndex = headerRowIndex
            )
        }
        columnMappings.clear()
        columnAutoNotes.clear()
        columnHeaders.clear()
        columnSamples.clear()
        reanalyzed.forEach { col ->
            columnMappings.add(col.detectedField)
            columnAutoNotes.add(col.autoConfidenceNote)
            columnHeaders.add(col.headerText)
            columnSamples.add(col.sampleValues)
        }
    }

    val currentMappingsList = columnMappings.toList()
    val hasNameColumn = currentMappingsList.any {
        it == ChildSurveyImportExport.FormerImportField.NAME ||
            it == ChildSurveyImportExport.FormerImportField.NAME_EN
    }
    val hasSessionColumnInSheet = currentMappingsList.any {
        it == ChildSurveyImportExport.FormerImportField.EXIT_YEAR
    }

    // Step 3: Build full duplicate-checked preview & class groups step-by-step off the main thread
    LaunchedEffect(
        db,
        analysis.rows,
        hasHeaderRow,
        headerRowIndex,
        currentMappingsList,
        sessionDefault,
        overrideSessionForAll,
        targetSurveyYear,
        students,
        settings,
        skipWithinFileDuplicates,
        skipExistingFormerDuplicates,
        skipCurrentActiveDuplicates,
        excludedRowNumbers
    ) {
        if (analysis.rows.isEmpty() || currentMappingsList.isEmpty() || !hasNameColumn) {
            previewState = FormerAsyncPreviewState()
            isPreviewComputing = false
            return@LaunchedEffect
        }
        isPreviewComputing = true
        progressProcessed = 0
        progressTotal = analysis.rows.size
        progressPhaseBn = "ধাপে ধাপে ডুপ্লিকেট ও শ্রেণি যাচাই হচ্ছে..."
        // Brief debounce when typing session or rapidly flipping switches on large sheets
        if (analysis.rows.size > 80) {
            delay(80)
        }
        val computedPreview = ChildSurveyImportExport.previewFormerStudentsImportAsync(
            db = db,
            rows = analysis.rows,
            hasHeaderRow = hasHeaderRow,
            headerRowIndex = headerRowIndex,
            columnMappings = currentMappingsList,
            defaultExitYear = sessionDefault,
            defaultClassLabel = "",
            sampleLimit = Int.MAX_VALUE,
            targetSurveyYear = targetSurveyYear,
            students = students,
            settings = settings,
            skipWithinFileDuplicates = skipWithinFileDuplicates,
            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
            excludedRowNumbers = excludedRowNumbers,
            overrideExitYear = overrideSessionForAll,
            onProgress = { done, total, phase ->
                progressProcessed = done
                progressTotal = total
                progressPhaseBn = phase
            }
        )
        val (completeBlocks, partialBlocks) = withContext(Dispatchers.Default) {
            val complete = computedPreview.readyRows.filter { !it.isPartial }
                .groupBy { it.record.lastClassLabel.trim().ifBlank { "শ্রেণি অনির্ধারিত" } }
                .entries
                .sortedWith(
                    compareBy<Map.Entry<String, List<ChildSurveyImportExport.FormerImportPreviewRow>>> {
                        if (it.key == "শ্রেণি অনির্ধারিত") Int.MAX_VALUE
                        else ChildSurveyEngine.normalizeClassRank(it.key) ?: (Int.MAX_VALUE - 1)
                    }.thenBy { it.key }
                )
                .map { (cls, list) -> FormerClassGroupBlock(title = cls, rows = list) }

            val partial = computedPreview.readyRows.filter { it.isPartial }
                .groupBy { it.record.lastClassLabel.trim().ifBlank { "শ্রেণি নেই" } }
                .entries
                .sortedWith(
                    compareBy<Map.Entry<String, List<ChildSurveyImportExport.FormerImportPreviewRow>>> {
                        if (it.key == "শ্রেণি নেই") Int.MAX_VALUE
                        else ChildSurveyEngine.normalizeClassRank(it.key) ?: (Int.MAX_VALUE - 1)
                    }.thenBy { it.key }
                )
                .map { (cls, list) -> FormerClassGroupBlock(title = cls, rows = list) }
            complete to partial
        }
        previewState = FormerAsyncPreviewState(
            preview = computedPreview,
            completeClassBlocks = completeBlocks,
            partialClassBlocks = partialBlocks
        )
        isPreviewComputing = false
    }

    LaunchedEffect(preview.excludedRows.size, preview.skippedRows.size) {
        if (previewTabMode == 1 && preview.excludedRows.isEmpty()) previewTabMode = 0
        if (previewTabMode == 2 && preview.skippedRows.isEmpty()) previewTabMode = 0
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isReadingFile = true
            progressProcessed = 0
            progressTotal = 1
            progressPhaseBn = "Excel / CSV ফাইল পড়া হচ্ছে..."
            val displayName = withContext(Dispatchers.IO) { resolveUriDisplayName(ctx, uri) }
            val result = withContext(Dispatchers.IO) {
                XlsxImporter.readSpreadsheetAsText(ctx.contentResolver, uri)
            }
            isReadingFile = false
            result
                .onSuccess { loaded ->
                    if (loaded.length > 4000 || loaded.count { it == '\n' } > 60) {
                        fileSourceText = loaded
                        loadedFileName = displayName
                        pastedText = ""
                    } else {
                        fileSourceText = ""
                        loadedFileName = ""
                        pastedText = loaded
                    }
                    Toast.makeText(ctx, "ফাইল লোড হয়েছে — সেশন ও তালিকা যাচাই হচ্ছে", Toast.LENGTH_SHORT).show()
                }
                .onFailure { err ->
                    Toast.makeText(ctx, "ফাইল পড়া যায়নি: ${err.message ?: "ত্রুটি"}", Toast.LENGTH_LONG).show()
                }
        }
    }

    val isBusy = isReadingFile || isAnalyzing || isPreviewComputing || isImporting

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "intro_and_input") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = IndigoSoft.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = IndigoOffice,
                                modifier = Modifier.size(18.dp).padding(top = 1.dp)
                            )
                            Text(
                                "এই তথ্য শুধু সার্চ ও প্রি-ফিলের জন্য ব্যবহৃত হবে (জরিপ বা ছকে যুক্ত হবে না)। নাম, পিতা, মাতা ও গ্রাম মিলে গেলে স্বয়ংক্রিয়ভাবে ডুপ্লিকেট ধরা পড়বে; বড় ফাইলও ব্যাকগ্রাউন্ডে ধাপে ধাপে প্রসেস হবে।",
                                fontSize = 11.5.sp,
                                color = SlateText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "text/csv",
                                        "text/tab-separated-values",
                                        "text/comma-separated-values",
                                        "text/*",
                                        "*/*"
                                    )
                                )
                            },
                            enabled = !isReadingFile && !isImporting,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_former_pick_csv_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isReadingFile) "ফাইল পড়া হচ্ছে..." else "Excel (.xlsx) / CSV / TSV বেছে নিন",
                                fontSize = 12.sp
                            )
                        }
                        if (rawText.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    fileSourceText = ""
                                    loadedFileName = ""
                                    pastedText = ""
                                },
                                enabled = !isImporting,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("মুছুন", fontSize = 12.sp)
                            }
                        }
                    }

                    if (fileSourceText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSoft.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().testTag("survey_former_loaded_file_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "ফাইল লোড হয়েছে: ${loadedFileName.ifBlank { "স্প্রেডশিট" }}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGrade,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (analysis.rows.isNotEmpty()) {
                                            "মোট ${bn(analysis.rows.size.toString())} সারি (${analysis.delimiterLabel}) — দ্রুত প্রসেসিংয়ের জন্য মেমোরিতে লোড আছে"
                                        } else {
                                            "ফাইলের সারি পড়া হচ্ছে..."
                                        },
                                        fontSize = 11.sp,
                                        color = SlateText
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = pastedText,
                            onValueChange = { next ->
                                pastedText = next
                            },
                            label = { Text("এক্সেল / শিট / CSV থেকে কপি করে এখানে পেস্ট করুন") },
                            placeholder = { Text("উদাহরণ: নাম, পিতা, মাতা, গ্রাম, শ্রেণি, বিশেষ চাহিদা\nরফিকুল ইসলাম, মোঃ করিম, সালমা, কটুরাকান্দি, ৫ম, সহনশীল") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth().testTag("survey_former_csv_paste_input")
                        )
                    }

                    if (isBusy) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IndigoSoft.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().testTag("survey_former_progress_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    progressPhaseBn.ifBlank { "ধাপে ধাপে প্রসেস হচ্ছে..." },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IndigoOffice
                                )
                                if (progressTotal > 1 && progressProcessed > 0) {
                                    LinearProgressIndicator(
                                        progress = { (progressProcessed.toFloat() / progressTotal.toFloat()).coerceIn(0f, 1f) },
                                        color = IndigoOffice,
                                        trackColor = SurveyThemeTokens.cardSurface(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = IndigoOffice,
                                        trackColor = SurveyThemeTokens.cardSurface(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Session Selector (which session this data belongs to — no exit year)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurveyThemeTokens.cardSurface(),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                "তথ্যের সেশন (এই তথ্য কোন সেশনের ছিল)",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText
                            )
                            OutlinedTextField(
                                value = bn(sessionDefault),
                                onValueChange = {
                                    sessionDefault = fromBn(it).filter { ch -> ch.isDigit() || ch == '-' || ch == '/' }.take(12)
                                },
                                label = { Text("সেশন (ঐচ্ছিক, যেমন: ২০২৪ বা ২০২৩-২৪)") },
                                placeholder = { Text("যে সেশন অনুযায়ী তথ্য ছিল") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("survey_former_session_input")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                sessionOptions.forEach { sessOpt ->
                                    val sel = sessionDefault == sessOpt
                                    FilterChip(
                                        selected = sel,
                                        onClick = { sessionDefault = if (sel) "" else sessOpt },
                                        leadingIcon = if (sel) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        label = { Text("সেশন ${bn(sessOpt)}", fontSize = 11.sp) },
                                        colors = surveyFilterChipColors(IndigoOffice),
                                        border = surveyFilterChipBorder(sel, IndigoOffice)
                                    )
                                }
                            }
                            if (sessionDefault.isNotBlank() && hasSessionColumnInSheet) {
                                FormerDuplicateToggleRow(
                                    title = "সব সারিতে সেশন '${bn(sessionDefault)}' বসান",
                                    subtitle = "চালু করলে ফাইলের সেশন কলামের বদলে উপরের নির্বাচিত সেশন সব সারিতে প্রযোজ্য হবে",
                                    checked = overrideSessionForAll,
                                    onCheckedChange = { overrideSessionForAll = it },
                                    testTag = "survey_former_override_session_switch"
                                )
                            }
                        }
                    }
                }
            }

            if (analysis.rows.isNotEmpty()) {
                item(key = "header_and_mapping") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurveyThemeTokens.cardSurface(),
                            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "হেডার সারি ও ফরম্যাট (${analysis.delimiterLabel})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = SlateText
                                        )
                                        Text(
                                            if (hasHeaderRow) {
                                                "সারি ${bn((headerRowIndex + 1).toString())}-কে হেডার ধরা হয়েছে (${bn(analysis.rows.size.toString())} সারি)"
                                            } else {
                                                "হেডার ছাড়া ডেটা (${bn(analysis.rows.size.toString())} সারি) — তথ্য দেখে কলাম শনাক্ত হয়েছে"
                                            },
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("হেডার আছে", fontSize = 11.5.sp, color = SlateText)
                                        Switch(
                                            checked = hasHeaderRow,
                                            onCheckedChange = { checked ->
                                                hasHeaderRow = checked
                                                if (checked && headerRowIndex >= analysis.rows.size) {
                                                    headerRowIndex = 0
                                                }
                                            },
                                            modifier = Modifier.testTag("survey_former_has_header_switch")
                                        )
                                    }
                                }

                                if (hasHeaderRow && analysis.rows.size >= 2) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("হেডার সারি:", fontSize = 11.sp, color = SlateMuted)
                                        val candidateHeaderRows = minOf(4, analysis.rows.lastIndex + 1)
                                        for (rIdx in 0 until candidateHeaderRows) {
                                            val sel = headerRowIndex == rIdx
                                            FilterChip(
                                                selected = sel,
                                                onClick = { headerRowIndex = rIdx },
                                                label = { Text("সারি ${bn((rIdx + 1).toString())}", fontSize = 11.sp) },
                                                colors = surveyFilterChipColors(IndigoOffice),
                                                border = surveyFilterChipBorder(sel, IndigoOffice)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Auto-Detected & Manual Column Mapping Cards
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "কলাম হেডার ম্যাপিং (${bn(columnMappings.size.toString())}টি কলাম)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = SlateText
                                )
                                TextButton(
                                    onClick = {
                                        val reset = ChildSurveyImportExport.reanalyzeFormerColumns(
                                            rows = analysis.rows,
                                            hasHeaderRow = hasHeaderRow,
                                            headerRowIndex = headerRowIndex
                                        )
                                        columnMappings.clear()
                                        columnAutoNotes.clear()
                                        reset.forEach {
                                            columnMappings.add(it.detectedField)
                                            columnAutoNotes.add(it.autoConfidenceNote)
                                        }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                ) {
                                    Text("অটো-ডিটেক্ট রিসেট", fontSize = 11.sp)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                columnMappings.forEachIndexed { colIdx, selectedField ->
                                    var menuExpanded by remember(colIdx) { mutableStateOf(false) }
                                    val isIgnored = selectedField == ChildSurveyImportExport.FormerImportField.IGNORE
                                    val hdrLabel = columnHeaders.getOrNull(colIdx).orEmpty()
                                    val samples = columnSamples.getOrNull(colIdx).orEmpty()
                                    val noteText = columnAutoNotes.getOrNull(colIdx).orEmpty()
                                    val accent = if (isIgnored) SlateMuted else IndigoOffice

                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isIgnored) SurveyThemeTokens.pillSurface() else SurveyThemeTokens.cardSurface()
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isIgnored) SurveyThemeTokens.cardBorder() else IndigoOffice.copy(alpha = 0.38f)
                                        ),
                                        modifier = Modifier.width(178.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(9.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "কলাম ${bn((colIdx + 1).toString())}",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                                if (hdrLabel.isNotBlank()) {
                                                    Text(
                                                        hdrLabel,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = SlateText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 105.dp)
                                                    )
                                                }
                                            }

                                            Box {
                                                Surface(
                                                    onClick = { menuExpanded = true },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isIgnored) SurveyThemeTokens.cardSurface() else IndigoSoft,
                                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .testTag("survey_former_col_map_btn_$colIdx")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            selectedField.labelBn,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isIgnored) SlateMuted else IndigoOffice,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Icon(
                                                            Icons.Rounded.ArrowDropDown,
                                                            contentDescription = "কলাম হেডার পরিবর্তন করুন",
                                                            tint = accent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }

                                                DropdownMenu(
                                                    expanded = menuExpanded,
                                                    onDismissRequest = { menuExpanded = false },
                                                    modifier = Modifier.heightIn(max = 320.dp)
                                                ) {
                                                    ChildSurveyImportExport.FormerImportField.entries.forEach { field ->
                                                        val isChosen = field == selectedField
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    field.labelBn,
                                                                    fontSize = 12.5.sp,
                                                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                                                    color = if (isChosen) IndigoOffice else SlateText
                                                                )
                                                            },
                                                            leadingIcon = if (isChosen) {
                                                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp)) }
                                                            } else null,
                                                            onClick = {
                                                                columnMappings[colIdx] = field
                                                                if (colIdx < columnAutoNotes.size) {
                                                                    columnAutoNotes[colIdx] = "ম্যানুয়ালি নির্ধারিত"
                                                                }
                                                                menuExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }

                                            if (noteText.isNotBlank()) {
                                                Text(
                                                    noteText,
                                                    fontSize = 9.5.sp,
                                                    color = SlateMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            val sampleSummary = if (samples.isEmpty()) "(নমুনা নেই)" else samples.joinToString(" · ")
                                            Text(
                                                sampleSummary,
                                                fontSize = 10.5.sp,
                                                color = SlateMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!hasNameColumn) {
                    item(key = "missing_name_warning") {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = RoseBg,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "কমপক্ষে একটি কলামে 'শিক্ষার্থীর নাম' বা 'নাম (ইংরেজি)' নির্বাচন করুন।",
                                fontSize = 11.5.sp,
                                color = RoseDanger,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    item(key = "duplicate_toggles_and_summary") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SurveyThemeTokens.cardSurface(),
                                border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "ডুপ্লিকেট ফিল্টারিং (নাম + পিতা + মাতা + গ্রামসহ ম্যাচিং)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateText
                                    )
                                    FormerDuplicateToggleRow(
                                        title = "ফাইলের ভেতরের ডুপ্লিকেট বাদ দিন",
                                        subtitle = "একই Excel/CSV ফাইলে একই শিক্ষার্থী একাধিকবার থাকলে প্রথমটি রেখে বাকিগুলো বাদ যাবে",
                                        checked = skipWithinFileDuplicates,
                                        onCheckedChange = { skipWithinFileDuplicates = it },
                                        testTag = "survey_former_skip_within_dup_switch"
                                    )
                                    FormerDuplicateToggleRow(
                                        title = "বর্তমান শিক্ষার্থী ও সক্রিয় জরিপ থেকে বাদ দিন",
                                        subtitle = "বর্তমান বিদ্যালয়ে বা চলমান জরিপে (হোল্ড ছাড়া) ইতোমধ্যে থাকা শিক্ষার্থী বাদ যাবে",
                                        checked = skipCurrentActiveDuplicates,
                                        onCheckedChange = { skipCurrentActiveDuplicates = it },
                                        testTag = "survey_former_skip_current_dup_switch"
                                    )
                                    FormerDuplicateToggleRow(
                                        title = "আগেই থাকা প্রাক্তন তালিকা থেকে বাদ দিন",
                                        subtitle = if (skipExistingFormerDuplicates) {
                                            "আগে সংরক্ষিত প্রাক্তন তালিকায় মিলে গেলে বাদ যাবে"
                                        } else {
                                            "বন্ধ রাখলে আগেই থাকা রেকর্ডের ফাঁকা তথ্য আপডেট/পূরণ হবে"
                                        },
                                        checked = skipExistingFormerDuplicates,
                                        onCheckedChange = { skipExistingFormerDuplicates = it },
                                        testTag = "survey_former_skip_existing_dup_switch"
                                    )
                                }
                            }

                            // Summary Banner + Section Filter Chips
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TealSoft.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        buildString {
                                            append("ডিটেক্টকৃত তালিকা: নতুন ${bn(preview.readyNewCount.toString())} জন")
                                            if (preview.readyUpdateCount > 0) {
                                                append(" • আপডেট ${bn(preview.readyUpdateCount.toString())} জন")
                                            }
                                            if (preview.partialCount > 0) {
                                                append(" • আংশিক ${bn(preview.partialCount.toString())} জন")
                                            }
                                            if (preview.skippedExcludedCount > 0) {
                                                append(" • বাদ ${bn(preview.skippedExcludedCount.toString())} জন")
                                            }
                                            if (preview.totalSkippedDuplicatesCount > 0) {
                                                append(" • ডুপ্লিকেট ${bn(preview.totalSkippedDuplicatesCount.toString())} জন")
                                            }
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilterChip(
                                            selected = previewTabMode == 0,
                                            onClick = { previewTabMode = 0 },
                                            label = { Text("প্রস্তুত (${bn(preview.readyRows.size.toString())})", fontSize = 11.sp) },
                                            colors = surveyFilterChipColors(TealPrimary),
                                            border = surveyFilterChipBorder(previewTabMode == 0, TealPrimary),
                                            modifier = Modifier.testTag("survey_former_preview_tab_ready")
                                        )
                                        if (preview.excludedRows.isNotEmpty()) {
                                            FilterChip(
                                                selected = previewTabMode == 1,
                                                onClick = { previewTabMode = 1 },
                                                label = { Text("বাদ দেওয়া (${bn(preview.excludedRows.size.toString())})", fontSize = 11.sp) },
                                                colors = surveyFilterChipColors(RoseDanger),
                                                border = surveyFilterChipBorder(previewTabMode == 1, RoseDanger),
                                                modifier = Modifier.testTag("survey_former_preview_tab_excluded")
                                            )
                                        }
                                        if (preview.skippedRows.isNotEmpty()) {
                                            FilterChip(
                                                selected = previewTabMode == 2,
                                                onClick = { previewTabMode = 2 },
                                                label = { Text("ডুপ্লিকেট (${bn(preview.skippedRows.size.toString())})", fontSize = 11.sp) },
                                                colors = surveyFilterChipColors(AmberNotice),
                                                border = surveyFilterChipBorder(previewTabMode == 2, AmberNotice),
                                                modifier = Modifier.testTag("survey_former_preview_tab_duplicates")
                                            )
                                        }
                                    }

                                    if (preview.totalSkippedDuplicatesCount > 0) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (preview.skippedWithinFileDuplicateCount > 0) {
                                                FormerPreviewCountBadge(
                                                    text = "ফাইলে ডুপ্লিকেট ${bn(preview.skippedWithinFileDuplicateCount.toString())}",
                                                    bgColor = AmberBg,
                                                    borderColor = AmberBorder,
                                                    textColor = AmberNotice
                                                )
                                            }
                                            if (preview.skippedCurrentActiveDuplicateCount > 0) {
                                                FormerPreviewCountBadge(
                                                    text = "বর্তমান/জরিপে ${bn(preview.skippedCurrentActiveDuplicateCount.toString())}",
                                                    bgColor = RoseBg,
                                                    borderColor = RoseDanger.copy(alpha = 0.45f),
                                                    textColor = RoseDanger
                                                )
                                            }
                                            if (preview.skippedExistingFormerDuplicateCount > 0) {
                                                FormerPreviewCountBadge(
                                                    text = "আগেই প্রাক্তন ${bn(preview.skippedExistingFormerDuplicateCount.toString())}",
                                                    bgColor = IndigoSoft,
                                                    borderColor = IndigoOffice.copy(alpha = 0.35f),
                                                    textColor = IndigoOffice
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when (previewTabMode) {
                        0 -> {
                            if (preview.readyRows.isEmpty()) {
                                item(key = "empty_ready_msg") {
                                    Text(
                                        "আমদানি করার মতো কোনো শিক্ষার্থী নেই (সবগুলো ডুপ্লিকেট বা বাদ দেওয়া হয়েছে)।",
                                        fontSize = 11.5.sp,
                                        color = AmberNotice,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            } else {
                                if (completeClassBlocks.isNotEmpty()) {
                                    item(key = "complete_section_banner") {
                                        Text(
                                            "পূর্ণ তথ্য — শ্রেণি অনুসারে (${bn(completeClassBlocks.sumOf { it.rows.size }.toString())} জন)",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                    }
                                    completeClassBlocks.forEach { grp ->
                                        item(key = "complete_hdr_${grp.title}") {
                                            FormerPreviewGroupHeader(
                                                title = grp.title,
                                                count = grp.rows.size,
                                                isPartialSection = false
                                            )
                                        }
                                        items(grp.rows, key = { "ready_c_${it.sourceRowNumber}" }) { row ->
                                            FormerDetectedStudentRowCard(
                                                row = row,
                                                isExcluded = false,
                                                onToggleExclude = {
                                                    excludedRowNumbers = excludedRowNumbers + row.sourceRowNumber
                                                }
                                            )
                                        }
                                    }
                                }

                                if (partialClassBlocks.isNotEmpty()) {
                                    item(key = "partial_section_banner") {
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = AmberBg,
                                            border = BorderStroke(1.dp, AmberBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                "আংশিক তথ্য — শ্রেণি অনুসারে (${bn(partialClassBlocks.sumOf { it.rows.size }.toString())} জন)",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AmberNotice,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                    partialClassBlocks.forEach { grp ->
                                        item(key = "partial_hdr_${grp.title}") {
                                            FormerPreviewGroupHeader(
                                                title = "আংশিক তথ্য • ${grp.title}",
                                                count = grp.rows.size,
                                                isPartialSection = true
                                            )
                                        }
                                        items(grp.rows, key = { "ready_p_${it.sourceRowNumber}" }) { row ->
                                            FormerDetectedStudentRowCard(
                                                row = row,
                                                isExcluded = false,
                                                onToggleExclude = {
                                                    excludedRowNumbers = excludedRowNumbers + row.sourceRowNumber
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            item(key = "excluded_restore_all") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "আপনার বাদ দেওয়া শিক্ষার্থী (${bn(preview.excludedRows.size.toString())} জন)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoseDanger
                                    )
                                    TextButton(
                                        onClick = { excludedRowNumbers = emptySet() },
                                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                                    ) {
                                        Text("সব ফিরিয়ে নিন", fontSize = 11.5.sp)
                                    }
                                }
                            }
                            items(preview.excludedRows, key = { "excl_${it.sourceRowNumber}" }) { row ->
                                FormerDetectedStudentRowCard(
                                    row = row,
                                    isExcluded = true,
                                    onToggleExclude = {
                                        excludedRowNumbers = excludedRowNumbers - row.sourceRowNumber
                                    }
                                )
                            }
                        }
                        else -> {
                            item(key = "skipped_dup_header") {
                                Text(
                                    "স্বয়ংক্রিয়ভাবে বাদ পড়া ডুপ্লিকেট (${bn(preview.skippedRows.size.toString())} জন)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberNotice
                                )
                            }
                            items(preview.skippedRows, key = { "dup_${it.sourceRowNumber}" }) { sample ->
                                val r = sample.record
                                val (badgeText, badgeBg, badgeColor) = when (sample.status) {
                                    ChildSurveyImportExport.FormerImportRowStatus.SKIP_WITHIN_FILE_DUPLICATE ->
                                        Triple("ফাইলে ডুপ্লিকেট", AmberBg, AmberNotice)
                                    ChildSurveyImportExport.FormerImportRowStatus.SKIP_CURRENT_ACTIVE_DUPLICATE ->
                                        Triple("বর্তমান/জরিপ", RoseBg, RoseDanger)
                                    ChildSurveyImportExport.FormerImportRowStatus.SKIP_EXISTING_FORMER_DUPLICATE ->
                                        Triple("আগেই প্রাক্তন", IndigoSoft, IndigoOffice)
                                    else -> Triple("বাদ", AmberBg, AmberNotice)
                                }
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = SurveyThemeTokens.cardSurface(),
                                    border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f).padding(end = 6.dp)) {
                                            Text(
                                                "সারি ${bn(sample.sourceRowNumber.toString())}: ${r.name}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (sample.duplicateReasonBn.isNotBlank()) {
                                                Text(
                                                    sample.duplicateReasonBn,
                                                    fontSize = 10.5.sp,
                                                    color = SlateMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = badgeBg
                                        ) {
                                            Text(
                                                badgeText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = SurveyThemeTokens.cardBorder())
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            TextButton(
                onClick = onDismiss,
                enabled = !isImporting,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("বাতিল")
            }
            Button(
                onClick = {
                    if (isImporting) return@Button
                    scope.launch {
                        isImporting = true
                        progressProcessed = 0
                        progressTotal = analysis.rows.size
                        progressPhaseBn = "ধাপে ধাপে প্রাক্তন তালিকায় সংরক্ষণ হচ্ছে..."
                        val outcome = ChildSurveyImportExport.importFormerStudentsWithMappingAsync(
                            db = db,
                            rows = analysis.rows,
                            hasHeaderRow = hasHeaderRow,
                            headerRowIndex = headerRowIndex,
                            columnMappings = columnMappings.toList(),
                            defaultExitYear = sessionDefault,
                            defaultClassLabel = "",
                            targetSurveyYear = targetSurveyYear,
                            students = students,
                            settings = settings,
                            skipWithinFileDuplicates = skipWithinFileDuplicates,
                            skipExistingFormerDuplicates = skipExistingFormerDuplicates,
                            skipCurrentActiveDuplicates = skipCurrentActiveDuplicates,
                            excludedRowNumbers = excludedRowNumbers,
                            overrideExitYear = overrideSessionForAll,
                            onProgress = { done, total, phase ->
                                progressProcessed = done
                                progressTotal = total
                                progressPhaseBn = phase
                            }
                        )
                        isImporting = false
                        onConfirmImport(outcome)
                    }
                },
                enabled = !isBusy && rawText.isNotBlank() && hasNameColumn && (preview.readyNewCount + preview.readyUpdateCount) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor(IndigoOffice)),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_former_confirm_import_btn")
            ) {
                Text(
                    when {
                        isImporting -> "প্রসেস হচ্ছে..."
                        (preview.readyNewCount + preview.readyUpdateCount) > 0 ->
                            "প্রাক্তন তালিকায় যোগ (${bn((preview.readyNewCount + preview.readyUpdateCount).toString())})"
                        else -> "প্রাক্তন তালিকায় যোগ করুন"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FormerPreviewGroupHeader(
    title: String,
    count: Int,
    isPartialSection: Boolean
) {
    val bg = if (isPartialSection) AmberBg.copy(alpha = 0.7f) else IndigoSoft.copy(alpha = 0.75f)
    val border = if (isPartialSection) AmberBorder else IndigoOffice.copy(alpha = 0.25f)
    val fg = if (isPartialSection) AmberNotice else IndigoOffice
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)
            Text("${bn(count.toString())} জন", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}

@Composable
private fun FormerDetectedStudentRowCard(
    row: ChildSurveyImportExport.FormerImportPreviewRow,
    isExcluded: Boolean,
    onToggleExclude: () -> Unit
) {
    val r = row.record
    val parentLine = buildList {
        if (r.fatherName.isNotBlank()) add("পিতা: ${r.fatherName}")
        if (r.motherName.isNotBlank()) add("মাতা: ${r.motherName}")
    }.joinToString(" • ")
    val detailsLine = buildList {
        if (r.village.isNotBlank()) add("গ্রাম: ${r.village}")
        if (r.mobile.isNotBlank()) add("মোবাইল: ${bn(r.mobile)}")
        if (r.dob.isNotBlank()) add("জন্ম: ${bn(r.dob)}")
        if (r.lastRollNo.isNotBlank()) add("রোল: ${bn(r.lastRollNo)}")
    }.joinToString(" • ")

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isExcluded) RoseBg.copy(alpha = 0.45f) else SurveyThemeTokens.cardSurface(),
        border = BorderStroke(
            1.dp,
            when {
                isExcluded -> RoseDanger.copy(alpha = 0.35f)
                row.isPartial -> AmberBorder
                else -> SurveyThemeTokens.cardBorder()
            }
        ),
        modifier = Modifier.fillMaxWidth().testTag("survey_former_preview_row_${row.sourceRowNumber}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "#${bn(row.sourceRowNumber.toString())} ${r.name}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (r.specialNeeds.isSpecialNeeds) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = SkyInfo.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = SkyInfo, modifier = Modifier.size(11.dp))
                                Text(r.specialNeeds.shortBn, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = SkyInfo)
                            }
                        }
                    }
                    if (!isExcluded) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (row.isUpdate) IndigoSoft else EmeraldSoft
                        ) {
                            Text(
                                if (row.isUpdate) "আপডেট" else "নতুন",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (row.isUpdate) IndigoOffice else EmeraldGrade,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (r.lastClassLabel.isNotBlank() || r.exitYear.isNotBlank()) {
                    Text(
                        buildList {
                            if (r.lastClassLabel.isNotBlank()) add("শ্রেণি: ${r.lastClassLabel}")
                            if (r.exitYear.isNotBlank()) add("সেশন: ${bn(r.exitYear)}")
                        }.joinToString(" • "),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IndigoOffice
                    )
                }
                if (parentLine.isNotBlank()) {
                    Text(
                        parentLine,
                        fontSize = 11.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (detailsLine.isNotBlank()) {
                    Text(
                        detailsLine,
                        fontSize = 10.5.sp,
                        color = SlateMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (row.isPartial && row.missingSummary.isNotEmpty()) {
                    Text(
                        "অসম্পূর্ণ: ${row.missingSummary.joinToString(", ")}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = AmberNotice
                    )
                }
            }

            Surface(
                onClick = onToggleExclude,
                shape = RoundedCornerShape(8.dp),
                color = if (isExcluded) EmeraldSoft else RoseBg,
                border = BorderStroke(1.dp, if (isExcluded) EmeraldGrade.copy(alpha = 0.4f) else RoseDanger.copy(alpha = 0.35f)),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                    .testTag("survey_former_row_toggle_${row.sourceRowNumber}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        if (isExcluded) Icons.Rounded.Restore else Icons.Rounded.Close,
                        contentDescription = if (isExcluded) "ফিরিয়ে নিন" else "বাদ দিন",
                        tint = if (isExcluded) EmeraldGrade else RoseDanger,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        if (isExcluded) "ফিরান" else "বাদ দিন",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isExcluded) EmeraldGrade else RoseDanger
                    )
                }
            }
        }
    }
}

@Composable
private fun FormerDuplicateToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateText
            )
            Text(
                subtitle,
                fontSize = 10.sp,
                color = SlateMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun FormerPreviewCountBadge(
    text: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AcademicYearSession
import com.kgps.result.ChildSurveyAgeReportPdfGen
import com.kgps.result.ChildSurveyAgeReportPdfPayload
import com.kgps.result.ChildSurveyDatabase
import com.kgps.result.ChildSurveyEngine
import com.kgps.result.ChildSurveyHouseholdPdfGen
import com.kgps.result.ChildSurveyHouseholdPdfPayload
import com.kgps.result.ChildSurveyPdfGen
import com.kgps.result.ChildSurveyPdfPayload
import com.kgps.result.ChildSurveyRegisterPdfGen
import com.kgps.result.ChildSurveyRegisterPdfPayload
import com.kgps.result.CustomFieldDef
import com.kgps.result.DEFAULT_DISTRICT
import com.kgps.result.DEFAULT_SETTINGS
import com.kgps.result.DEFAULT_UPAZILA
import com.kgps.result.DocPreviewTheme
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.SurveyAgeReportColumnKind
import com.kgps.result.SurveyAgeReportExternalMode
import com.kgps.result.SurveyAgeReportFooterMode
import com.kgps.result.SurveyAgeReportLayoutConfig
import com.kgps.result.SurveyAgeReportOutOfSchoolMode
import com.kgps.result.SurveyAgeReportTemplatePreset
import com.kgps.result.SurveyAgeReportTotalPosition
import com.kgps.result.SurveyEnrollmentSource
import com.kgps.result.SurveyExternalInstitutionCategory
import com.kgps.result.SurveyFormerImportOutcome
import com.kgps.result.SurveyHousehold
import com.kgps.result.SurveyHouseholdBlockFieldMode
import com.kgps.result.SurveyHouseholdPdfLayoutMode
import com.kgps.result.SurveyHouseholdSerialOrder
import com.kgps.result.SurveyHouseholdSerialStyle
import com.kgps.result.SurveyHouseholdSummary
import com.kgps.result.SurveyResolvedItem
import com.kgps.result.SurveyStudentMatchSuggestion
import com.kgps.result.SurveyYearConfig
import com.kgps.result.bn
import com.kgps.result.fromBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ChildSurveyHouseholdDialog(
    initialHousehold: SurveyHousehold?,
    onDismiss: () -> Unit,
    onSave: (SurveyHousehold) -> Unit
) {
    var houseNo by remember { mutableStateOf(bn(initialHousehold?.houseNo.orEmpty())) }
    var headName by remember { mutableStateOf(initialHousehold?.headName.orEmpty()) }
    var village by remember { mutableStateOf(initialHousehold?.village.orEmpty()) }
    var union by remember { mutableStateOf(initialHousehold?.union.orEmpty()) }
    var mobile by remember { mutableStateOf(bn(initialHousehold?.mobile.orEmpty())) }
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
                .fillMaxWidth(0.97f)
                .widthIn(max = 820.dp)
                .heightIn(max = 760.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(color = SurveyThemeTokens.headerSurface()) {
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
                            onValueChange = { mobile = bn(it) },
                            label = { Text("মোবাইল নম্বর") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = houseNo,
                            onValueChange = { houseNo = bn(it) },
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
                    if (initialHousehold == null) {
                        Text(
                            text = "কোনো শিক্ষার্থী ছাড়া খানা থাকবে না — পরবর্তী ধাপে কমপক্ষে ১ জন শিশু যোগ করলে খানাটি সংরক্ষিত হবে।",
                            fontSize = 11.5.sp,
                            color = TealDark
                        )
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
                                houseNo = fromBn(houseNo.trim()),
                                headName = headName.trim(),
                                village = village.trim(),
                                union = union.trim(),
                                upazila = initialHousehold?.upazila ?: DEFAULT_UPAZILA,
                                district = initialHousehold?.district ?: DEFAULT_DISTRICT,
                                mobile = fromBn(mobile.trim()),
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
                        Text(
                            if (initialHousehold == null) "পরবর্তী: শিশু যোগ" else "সংরক্ষণ করুন",
                            fontWeight = FontWeight.Bold
                        )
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
    onAddUnlistedStudent: (Student, SurveyEnrollmentSource) -> Unit,
    onOpenGuide: (() -> Unit)? = null
) {
    var innerTab by remember { mutableIntStateOf(0) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.98f)
                .widthIn(max = 920.dp)
                .fillMaxHeight(0.94f),
            shape = RoundedCornerShape(18.dp),
            color = SurveyThemeTokens.cardTonalSurface(),
            border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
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
                            "বর্তমান শিক্ষার্থীর সাথে মিল (শুধু জরিপ)",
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (onOpenGuide != null) {
                            OutlinedButton(
                                onClick = onOpenGuide,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_match_guide_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = "নির্দেশিকা",
                                    tint = IndigoOffice,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("নির্দেশিকা", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = IndigoOffice)
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                        }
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
                                        "জরিপ: ${sg.snapshot?.classLabel?.ifBlank { "-" } ?: "-"} (রোল ${sg.snapshot?.rollNo?.takeIf { it.isNotBlank() }?.let(::bn) ?: "-"})  ->  স্কুল: ${sg.studentClassLabel} (রোল ${bn(sg.student.roll.toString())}), বয়স: ${sg.studentAgeYears?.let { "${bn(it.toString())}+" } ?: "—"}",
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
                                    Text("গ্রাম: ${st.village.ifBlank { "-" }} | মোবাইল: ${st.mobile.takeIf { it.isNotBlank() }?.let(::bn) ?: "-"}", fontSize = 12.sp, color = SlateMuted)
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
    db: ChildSurveyDatabase,
    targetYear: Int,
    students: List<Student> = emptyList(),
    settings: Settings = DEFAULT_SETTINGS,
    academicSessions: List<AcademicYearSession> = emptyList(),
    onDismiss: () -> Unit,
    onPickCsvFile: () -> Unit,
    onImportText: (String) -> Unit,
    onImportFormerOutcome: ((SurveyFormerImportOutcome) -> Unit)? = null
) {
    var importAsFormer by remember { mutableStateOf(false) }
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
                .widthIn(max = 840.dp)
                .heightIn(max = 820.dp)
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
                                if (importAsFormer) "প্রাক্তন শিক্ষার্থী Excel / CSV আমদানি" else "এক্সেল / CSV জরিপ তথ্য আমদানি",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = SlateText
                            )
                            Text(
                                if (importAsFormer) "জরিপে নয় — আংশিক তথ্যও আমদানি ও হেডার ম্যাপিং করা যাবে"
                                else "টার্গেট জরিপ বছর: ${bn(targetYear.toString())}",
                                fontSize = 11.sp,
                                color = if (importAsFormer) IndigoOffice else TealDark
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }
                if (onImportFormerOutcome != null) {
                    TabRow(selectedTabIndex = if (importAsFormer) 1 else 0) {
                        Tab(
                            selected = !importAsFormer,
                            onClick = { importAsFormer = false },
                            text = { Text("জরিপের শিশু (${bn(targetYear.toString())})", fontSize = 12.sp) }
                        )
                        Tab(
                            selected = importAsFormer,
                            onClick = { importAsFormer = true },
                            text = { Text("প্রাক্তন (জরিপ নয়)", fontSize = 12.sp) },
                            modifier = Modifier.testTag("survey_import_mode_former_tab")
                        )
                    }
                }
                if (importAsFormer && onImportFormerOutcome != null) {
                    ChildSurveyFormerImportPanel(
                        db = db,
                        defaultExitYear = "",
                        targetSurveyYear = targetYear,
                        students = students,
                        settings = settings,
                        academicSessions = academicSessions,
                        modifier = Modifier.weight(1f, fill = false),
                        onDismiss = onDismiss,
                        onConfirmImport = onImportFormerOutcome
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "এক্সেল বা গুগল শিট থেকে কপি করা সারি (Unique ID, শ্রেণি, রোল, নাম, পিতা, মাতা, জন্মতারিখ, মোবাইল, গ্রাম, শিক্ষাবর্ষ, লিঙ্গ, বিশেষ চাহিদা) সরাসরি নিচে পেস্ট করুন অথবা Excel/CSV ফাইল নির্বাচন করুন।",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                        OutlinedButton(
                            onClick = onPickCsvFile,
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("survey_pick_csv_btn")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ফোন থেকে Excel / CSV / TSV ফাইল বেছে নিন")
                        }
                        OutlinedTextField(
                            value = rawText,
                            onValueChange = { rawText = it },
                            label = { Text("এখানে পেস্ট করুন (টার্গেট বছর: ${bn(targetYear.toString())})") },
                            minLines = 5,
                            maxLines = 9,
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
                    HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("বাতিল") }
                        Button(
                            onClick = { onImportText(rawText) },
                            enabled = rawText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = surveySelectedFillColor(TealPrimary)
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_confirm_import_btn")
                        ) {
                            Text(
                                "আমদানি করুন",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp)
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
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("নতুন জরিপ বছর শুরু (Rollover)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateText)
                        IconButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                        }
                    }
                }
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "পূর্ববর্তী বছরের সকল শিশু (নিজ বিদ্যালয়, অন্য বিদ্যালয় ও অভর্তি/ঝরে পড়া সবাই) নতুন বছরে স্বয়ংক্রিয়ভাবে কপি হবে এবং নির্ধারিত তারিখ অনুযায়ী নতুন বয়স+ গণনা হবে।",
                        fontSize = 12.sp,
                        color = SlateMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = bn(sourceYear.toString()),
                            onValueChange = { fromBn(it).filter { c -> c.isDigit() }.toIntOrNull()?.let { y -> sourceYear = y } },
                            label = { Text("কোন বছর থেকে") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                        OutlinedTextField(
                            value = bn(targetYear.toString()),
                            onValueChange = { fromBn(it).filter { c -> c.isDigit() }.toIntOrNull()?.let { y -> targetYear = y } },
                            label = { Text("নতুন বছর") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        "${bn(sourceYear.toString())} সালে মোট ${bn(sourceCount.toString())} জন শিশুর রেকর্ড পাওয়া গেছে।",
                        fontSize = 12.sp,
                        color = TealDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("বাতিল") }
                    Button(
                        onClick = { onConfirmRollover(sourceYear, targetYear) },
                        enabled = sourceYear != targetYear && targetYear in 2015..2050,
                        colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_confirm_rollover_btn")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("চালু করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private enum class SurveyConfigGroupPage(val titleBn: String) {
    MENU("জরিপ সেটিংস"),
    SCHOOL_AND_IDENTITY("বিদ্যালয় ও জরিপ পরিচয়"),
    AGE_AND_ADMISSION("বয়স ও অভর্তি নীতিমালা"),
    AREA_AND_INSTITUTIONS("জরিপ এলাকা ও প্রতিষ্ঠান"),
    HOUSEHOLD_SERIAL("খানার সিরিয়াল বিন্যাস"),
    CUSTOM_FIELDS("কাস্টম ডাটাবেস ফিল্ড")
}

@Composable
fun ChildSurveyYearConfigDialog(
    initialConfig: SurveyYearConfig,
    availableVillages: List<String> = emptyList(),
    knownExternalInstitutions: List<String> = emptyList(),
    defaultSchoolName: String = "",
    onDismiss: () -> Unit,
    onSave: (SurveyYearConfig) -> Unit
) {
    var activePage by remember { mutableStateOf(SurveyConfigGroupPage.MENU) }
    var cutoff by remember { mutableStateOf(bn(initialConfig.ageCutoffDate)) }
    var ownSchool by remember {
        mutableStateOf(initialConfig.ownSchoolName.ifBlank { defaultSchoolName.trim() })
    }
    var emisCode by remember { mutableStateOf(bn(initialConfig.emisCode)) }
    var admissionAgesText by remember {
        mutableStateOf(initialConfig.effectiveAdmissionAges().joinToString(", ") { bn(it.toString()) })
    }
    var cluster by remember { mutableStateOf(initialConfig.clusterName) }
    var upazila by remember { mutableStateOf(initialConfig.upazilaName) }
    var district by remember { mutableStateOf(initialConfig.districtName) }
    var hmName by remember { mutableStateOf(initialConfig.headmasterName) }
    var villagesText by remember { mutableStateOf(initialConfig.catchmentVillages.joinToString(", ")) }
    var customFields by remember { mutableStateOf(initialConfig.customFields) }
    var newCustomFieldLabel by remember { mutableStateOf("") }
    var householdSerialStyle by remember { mutableStateOf(initialConfig.householdSerialStyle) }
    var householdSerialPrefix by remember { mutableStateOf(initialConfig.householdSerialPrefix) }
    var householdSerialOrder by remember { mutableStateOf(initialConfig.householdSerialOrder) }
    var householdSerialStartText by remember { mutableStateOf(bn(initialConfig.householdSerialStart.coerceIn(1, 99999).toString())) }
    var householdSerialUseEnglishDigits by remember { mutableStateOf(initialConfig.householdSerialUseEnglishDigits) }
    var extInstCategories by remember { mutableStateOf(initialConfig.externalInstitutionCategories) }
    var newExternalInstName by remember { mutableStateOf("") }

    val allKnownExternalInstitutions = remember(knownExternalInstitutions, extInstCategories) {
        val seen = linkedMapOf<String, String>()
        (knownExternalInstitutions + extInstCategories.keys).forEach { raw ->
            val clean = raw.trim().replace(Regex("\\s+"), " ")
            val key = ChildSurveyEngine.normalizeInstitutionKey(clean)
            if (key.isNotEmpty() && key !in seen) {
                seen[key] = clean
            }
        }
        seen.values.toList()
    }

    val parsedSerialStart = remember(householdSerialStartText) {
        fromBn(householdSerialStartText).filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 99999) ?: 1
    }
    val serialPreviewText = remember(
        householdSerialStyle,
        householdSerialPrefix,
        householdSerialOrder,
        parsedSerialStart,
        householdSerialUseEnglishDigits
    ) {
        val previewCfg = initialConfig.copy(
            householdSerialStyle = householdSerialStyle,
            householdSerialPrefix = householdSerialPrefix,
            householdSerialOrder = householdSerialOrder,
            householdSerialStart = parsedSerialStart,
            householdSerialUseEnglishDigits = householdSerialUseEnglishDigits
        )
        (0..2).joinToString(", ") { offset ->
            ChildSurveyEngine.formatHouseholdSerial(previewCfg, parsedSerialStart + offset)
        }
    }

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

    fun submitSave() {
        val vList = villagesText.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val agesToSave = parsedAdmissionAges.ifEmpty { SurveyYearConfig.DEFAULT_ADMISSION_AGES }
        onSave(
            initialConfig.copy(
                ageCutoffDate = fromBn(cutoff.trim()).ifBlank { "31/12/${initialConfig.surveyYear - 1}" },
                ownSchoolName = ownSchool.trim(),
                emisCode = fromBn(emisCode.trim()),
                targetAdmissionAges = agesToSave,
                clusterName = cluster.trim(),
                upazilaName = upazila.trim().ifBlank { DEFAULT_UPAZILA },
                districtName = district.trim().ifBlank { DEFAULT_DISTRICT },
                headmasterName = hmName.trim(),
                catchmentVillages = vList,
                customFields = customFields,
                householdSerialStyle = householdSerialStyle,
                householdSerialPrefix = householdSerialPrefix.trim(),
                householdSerialOrder = householdSerialOrder,
                householdSerialStart = parsedSerialStart,
                householdSerialUseEnglishDigits = householdSerialUseEnglishDigits,
                externalInstitutionCategories = extInstCategories
            )
        )
    }

    Dialog(
        onDismissRequest = {
            if (activePage != SurveyConfigGroupPage.MENU) {
                activePage = SurveyConfigGroupPage.MENU
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler {
            if (activePage != SurveyConfigGroupPage.MENU) {
                activePage = SurveyConfigGroupPage.MENU
            } else {
                onDismiss()
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("survey_settings_fullscreen_surface"),
            color = chromeSettingsCanvasColor()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Full-width Chrome-style Header Bar
                Surface(
                    color = chromeSettingsCanvasColor(),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (activePage != SurveyConfigGroupPage.MENU) {
                                    activePage = SurveyConfigGroupPage.MENU
                                } else {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("survey_settings_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (activePage != SurveyConfigGroupPage.MENU) "গ্রুপ মেনুতে ফিরুন" else "বন্ধ করুন",
                                tint = SlateText
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (activePage != SurveyConfigGroupPage.MENU) {
                                Text(
                                    text = "জরিপ সেটিংস (${bn(initialConfig.surveyYear.toString())})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (activePage == SurveyConfigGroupPage.MENU) {
                                    "জরিপ সেটিংস (${bn(initialConfig.surveyYear.toString())})"
                                } else {
                                    activePage.titleBn
                                },
                                fontSize = if (activePage == SurveyConfigGroupPage.MENU) 19.sp else 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (activePage != SurveyConfigGroupPage.MENU) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                            }
                        }
                    }
                }

                // Quick group chips strip when inside a subpage for fast switching
                if (activePage != SurveyConfigGroupPage.MENU) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { activePage = SurveyConfigGroupPage.MENU },
                            label = { Text("সব গ্রুপ", fontSize = 11.sp) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(13.dp))
                            },
                            colors = surveyFilterChipColors(TealPrimary),
                            border = surveyFilterChipBorder(false, TealPrimary),
                            modifier = Modifier.testTag("survey_settings_all_groups_chip")
                        )
                        SurveyConfigGroupPage.entries
                            .filter { it != SurveyConfigGroupPage.MENU }
                            .forEach { pg ->
                                val isCur = activePage == pg
                                FilterChip(
                                    selected = isCur,
                                    onClick = { activePage = pg },
                                    label = { Text(pg.titleBn, fontSize = 11.sp) },
                                    colors = surveyFilterChipColors(IndigoOffice),
                                    border = surveyFilterChipBorder(isCur, IndigoOffice)
                                )
                            }
                    }
                }

                // Body (full width)
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isWide = maxWidth >= 520.dp
                    AnimatedContent(
                        targetState = activePage,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "survey_settings_group_nav",
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (page) {
                                SurveyConfigGroupPage.MENU -> {
                                    ChromeSectionTitle(
                                        title = "মৌলিক তথ্য ও নীতিমালা",
                                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                    )
                                    ChromePreferenceGroup {
                                        val identitySub = buildList {
                                            if (ownSchool.isNotBlank()) add(ownSchool.trim())
                                            if (emisCode.isNotBlank()) add("EMIS: ${bn(emisCode.trim())}")
                                            if (upazila.isNotBlank()) add(upazila.trim())
                                        }.joinToString(" · ").ifBlank { "বিদ্যালয়ের নাম, EMIS ও অবস্থান নির্ধারণ করুন" }
                                        ChromePreferenceRow(
                                            title = SurveyConfigGroupPage.SCHOOL_AND_IDENTITY.titleBn,
                                            subtitle = identitySub,
                                            icon = Icons.Rounded.School,
                                            iconTint = TealPrimary,
                                            badgeText = if (ownSchool.isNotBlank()) "সেট" else "খালি",
                                            testTag = "survey_settings_group_identity",
                                            onClick = { activePage = SurveyConfigGroupPage.SCHOOL_AND_IDENTITY }
                                        )
                                        ChromeRowDivider()
                                        val ageSub = "ভিত্তি: ${bn(cutoff.ifBlank { "৩১/১২/${initialConfig.surveyYear - 1}" })} · অভর্তি বয়স: ${
                                            parsedAdmissionAges.joinToString(", ") { bn(it.toString()) }.ifBlank { "৪, ৫, ৬" }
                                        }"
                                        ChromePreferenceRow(
                                            title = SurveyConfigGroupPage.AGE_AND_ADMISSION.titleBn,
                                            subtitle = ageSub,
                                            icon = Icons.Rounded.CalendarMonth,
                                            iconTint = EmeraldGrade,
                                            badgeText = "${bn(parsedAdmissionAges.size.toString())} বয়স",
                                            badgeColor = EmeraldGrade,
                                            badgeContainerColor = EmeraldGrade.copy(alpha = 0.12f),
                                            testTag = "survey_settings_group_age",
                                            onClick = { activePage = SurveyConfigGroupPage.AGE_AND_ADMISSION }
                                        )
                                    }

                                    ChromeSectionTitle(
                                        title = "জরিপ এলাকা, প্রতিষ্ঠান ও সিরিয়াল",
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                    )
                                    ChromePreferenceGroup {
                                        val areaSub = buildList {
                                            if (selectedVillageSet.isNotEmpty()) {
                                                add("গ্রাম: ${selectedVillageSet.take(3).joinToString(", ")}")
                                            }
                                            if (allKnownExternalInstitutions.isNotEmpty()) {
                                                add("প্রতিষ্ঠান: ${bn(allKnownExternalInstitutions.size.toString())}টি")
                                            }
                                        }.joinToString(" · ").ifBlank { "ক্যাচমেন্ট গ্রাম ও বহিরাগত প্রতিষ্ঠানের ধরন" }
                                        ChromePreferenceRow(
                                            title = SurveyConfigGroupPage.AREA_AND_INSTITUTIONS.titleBn,
                                            subtitle = areaSub,
                                            icon = Icons.Rounded.Home,
                                            iconTint = IndigoOffice,
                                            badgeText = "${bn(selectedVillageSet.size.toString())} গ্রাম",
                                            badgeColor = IndigoOffice,
                                            badgeContainerColor = IndigoSoft,
                                            testTag = "survey_settings_group_area",
                                            onClick = { activePage = SurveyConfigGroupPage.AREA_AND_INSTITUTIONS }
                                        )
                                        ChromeRowDivider()
                                        ChromePreferenceRow(
                                            title = SurveyConfigGroupPage.HOUSEHOLD_SERIAL.titleBn,
                                            subtitle = "${householdSerialStyle.labelBn} · নমুনা: $serialPreviewText",
                                            icon = Icons.Rounded.Tune,
                                            iconTint = IndigoOffice,
                                            badgeText = serialPreviewText.substringBefore(",").trim(),
                                            badgeColor = IndigoOffice,
                                            badgeContainerColor = IndigoSoft,
                                            testTag = "survey_settings_group_serial",
                                            onClick = { activePage = SurveyConfigGroupPage.HOUSEHOLD_SERIAL }
                                        )
                                    }

                                    ChromeSectionTitle(
                                        title = "অতিরিক্ত ফিল্ড",
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                    )
                                    ChromePreferenceGroup {
                                        val customSub = if (customFields.isEmpty()) {
                                            "এন্ট্রি ফর্মের গ্রুপ ৪-এ দেখানোর জন্য নিজস্ব ফিল্ড তৈরি করুন"
                                        } else {
                                            customFields.joinToString(", ") { it.label }
                                        }
                                        ChromePreferenceRow(
                                            title = SurveyConfigGroupPage.CUSTOM_FIELDS.titleBn,
                                            subtitle = customSub,
                                            icon = Icons.Rounded.Description,
                                            iconTint = TealDark,
                                            badgeText = "${bn(customFields.size.toString())}টি",
                                            testTag = "survey_settings_group_custom",
                                            onClick = { activePage = SurveyConfigGroupPage.CUSTOM_FIELDS }
                                        )
                                    }
                                }

                                SurveyConfigGroupPage.SCHOOL_AND_IDENTITY -> {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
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
                                            OutlinedTextField(
                                                value = emisCode,
                                                onValueChange = { emisCode = bn(it) },
                                                label = { Text("বিদ্যালয়ের EMIS কোড (ছক-খ ও রিপোর্টে)") },
                                                placeholder = { Text("যেমন: ৯০১০৫০১০১০১") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("survey_config_emis_input")
                                            )
                                            Text(
                                                "এন্ট্রি ফর্মে এই নামটি পূরণ হলে 'নিজ বিদ্যালয়' এবং অন্য বিদ্যালয় হলে 'অন্য বিদ্যালয়' হিসেবে অটো-নির্বাচিত হবে।",
                                                fontSize = 11.5.sp,
                                                color = SlateMuted
                                            )
                                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.35f))
                                            OutlinedTextField(
                                                value = hmName,
                                                onValueChange = { hmName = it },
                                                label = { Text("প্রধান শিক্ষকের নাম (PDF স্বাক্ষরে)") },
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
                                        }
                                    }
                                }

                                SurveyConfigGroupPage.AGE_AND_ADMISSION -> {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = cutoff,
                                                onValueChange = { cutoff = bn(it) },
                                                label = { Text("বয়স গণনার ভিত্তি তারিখ (যেমন ৩১/১২/২০২৫)") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = admissionAgesText,
                                                onValueChange = { admissionAgesText = bn(it) },
                                                label = { Text("অভর্তি বয়স নির্ধারণ (যেমন: ৪, ৫, ৬)") },
                                                placeholder = { Text("৪, ৫, ৬") },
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
                                                            admissionAgesText = next.joinToString(", ") { bn(it.toString()) }
                                                        },
                                                        label = { Text("${bn(ageOpt.toString())} বছর", fontSize = 11.5.sp) },
                                                        leadingIcon = if (isSelected) {
                                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                                        } else null,
                                                        colors = surveyFilterChipColors(TealPrimary),
                                                        border = surveyFilterChipBorder(isSelected, TealPrimary)
                                                    )
                                                }
                                            }
                                            Text(
                                                "কোনো প্রতিষ্ঠানে ভর্তি না থাকলে উপরের বয়সগুলোতে 'অভর্তি' এবং নির্ধারিত বয়সের বাইরে 'ঝরে পড়া' অটো সিলেক্ট হবে।",
                                                fontSize = 11.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                    }
                                }

                                SurveyConfigGroupPage.AREA_AND_INSTITUTIONS -> {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("জরিপ এলাকার গ্রাম (ক্যাচমেন্ট এরিয়া)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TealDark)
                                            OutlinedTextField(
                                                value = villagesText,
                                                onValueChange = { villagesText = it },
                                                label = { Text("জরিপ এলাকার গ্রামসমূহ (কমা দিয়ে)") },
                                                placeholder = { Text("যেমন: কটুরাকান্দি, বিলমান্দলা") },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                "এখানে থাকা গ্রামগুলোর শিশু অটোমেটিক 'জরিপ এলাকার ভেতরে' ও অন্য গ্রামের শিশু 'জরিপ এলাকার বাহিরে' হিসেবে চিহ্নিত হবে।",
                                                fontSize = 11.5.sp,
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
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                "জরিপকৃত প্রতিষ্ঠানের ধরন (বয়সভিত্তিক রিপোর্ট)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = IndigoOffice
                                            )
                                            Text(
                                                "কিন্ডারগার্টেন, মাদ্রাসা, অন্য সপ্রাবি, এনজিও, মাধ্যমিক/উচ্চতর ও অন্যান্য প্রতিষ্ঠান অটো-ডিটেক্ট হয়। চাইলে প্রতিটি প্রতিষ্ঠান নির্দিষ্ট ধরনে সেট করতে পারেন।",
                                                fontSize = 11.5.sp,
                                                color = SlateMuted
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = newExternalInstName,
                                                    onValueChange = { newExternalInstName = it },
                                                    label = { Text("প্রতিষ্ঠানের নাম যোগ করুন") },
                                                    placeholder = { Text("যেমন: আল-আমিন একাডেমি") },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("survey_new_ext_inst_input")
                                                )
                                                Button(
                                                    onClick = {
                                                        val clean = newExternalInstName.trim().replace(Regex("\\s+"), " ")
                                                        if (clean.isNotEmpty()) {
                                                            val normKey = ChildSurveyEngine.normalizeInstitutionKey(clean)
                                                            val filtered = extInstCategories.filterKeys {
                                                                ChildSurveyEngine.normalizeInstitutionKey(it) != normKey
                                                            }
                                                            val autoCat = ChildSurveyEngine.autoDetectExternalInstitutionCategory(clean)
                                                            extInstCategories = filtered + (clean to autoCat)
                                                            newExternalInstName = ""
                                                        }
                                                    },
                                                    enabled = newExternalInstName.trim().isNotEmpty(),
                                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .testTag("survey_add_ext_inst_btn")
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("যোগ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            if (allKnownExternalInstitutions.isEmpty()) {
                                                Text(
                                                    "জরিপে কোনো বহিরাগত প্রতিষ্ঠানের নাম এন্ট্রি হলে বা উপরে নাম যোগ করলে এখানে অটো-ডিটেক্ট ও পরিবর্তনের অপশন দেখাবে।",
                                                    fontSize = 11.5.sp,
                                                    color = SlateMuted
                                                )
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    allKnownExternalInstitutions.forEach { instName ->
                                                        val normKey = ChildSurveyEngine.normalizeInstitutionKey(instName)
                                                        val autoCat = ChildSurveyEngine.autoDetectExternalInstitutionCategory(instName)
                                                        val overrideCat = extInstCategories.entries
                                                            .firstOrNull { ChildSurveyEngine.normalizeInstitutionKey(it.key) == normKey }
                                                            ?.value
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = SurveyThemeTokens.pillSurface(),
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (overrideCat != null) IndigoOffice.copy(alpha = 0.35f) else SurveyThemeTokens.cardBorder()
                                                            ),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.fillMaxWidth().padding(9.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Text(
                                                                        instName,
                                                                        fontSize = 12.5.sp,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = SlateText,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f)
                                                                    )
                                                                    Text(
                                                                        "অটো: ${autoCat.labelBn}",
                                                                        fontSize = 10.5.sp,
                                                                        color = TealDark,
                                                                        fontWeight = FontWeight.Medium
                                                                    )
                                                                }
                                                                FlowRow(
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    val isAuto = overrideCat == null
                                                                    FilterChip(
                                                                        selected = isAuto,
                                                                        onClick = {
                                                                            extInstCategories = extInstCategories.filterKeys {
                                                                                ChildSurveyEngine.normalizeInstitutionKey(it) != normKey
                                                                            }
                                                                        },
                                                                        label = { Text("অটো (${autoCat.shortBn})", fontSize = 11.sp) },
                                                                        leadingIcon = if (isAuto) {
                                                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                                        } else null,
                                                                        colors = surveyFilterChipColors(TealPrimary),
                                                                        border = surveyFilterChipBorder(isAuto, TealPrimary)
                                                                    )
                                                                    SurveyExternalInstitutionCategory.entries.forEach { cat ->
                                                                        val sel = overrideCat == cat
                                                                        FilterChip(
                                                                            selected = sel,
                                                                            onClick = {
                                                                                val cleaned = extInstCategories.filterKeys {
                                                                                    ChildSurveyEngine.normalizeInstitutionKey(it) != normKey
                                                                                }
                                                                                extInstCategories = cleaned + (instName to cat)
                                                                            },
                                                                            label = { Text(cat.labelBn, fontSize = 11.sp) },
                                                                            leadingIcon = if (sel) {
                                                                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                                            } else null,
                                                                            colors = surveyFilterChipColors(IndigoOffice),
                                                                            border = surveyFilterChipBorder(sel, IndigoOffice)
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
                                }

                                SurveyConfigGroupPage.HOUSEHOLD_SERIAL -> {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "লাইভ নমুনা প্রিভিউ",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = IndigoOffice
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = IndigoSoft,
                                                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.28f)),
                                                    modifier = Modifier.testTag("survey_serial_preview_pill")
                                                ) {
                                                    Text(
                                                        text = "নমুনা: $serialPreviewText",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = IndigoOffice,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            Text("সিরিয়ালের ধরন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                SurveyHouseholdSerialStyle.entries.forEach { style ->
                                                    val isSelected = householdSerialStyle == style
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = { householdSerialStyle = style },
                                                        label = { Text(style.labelBn, fontSize = 11.5.sp) },
                                                        leadingIcon = if (isSelected) {
                                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                        } else null,
                                                        colors = surveyFilterChipColors(IndigoOffice),
                                                        border = surveyFilterChipBorder(isSelected, IndigoOffice),
                                                        modifier = Modifier.testTag("survey_serial_style_${style.id}")
                                                    )
                                                }
                                            }

                                            if (householdSerialStyle == SurveyHouseholdSerialStyle.CUSTOM_PREFIX) {
                                                OutlinedTextField(
                                                    value = householdSerialPrefix,
                                                    onValueChange = { householdSerialPrefix = it },
                                                    label = { Text("নিজস্ব প্রিফিক্স (যেমন: খ-, H-, ওয়ার্ড ১-)") },
                                                    placeholder = { Text("খানা-") },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("survey_serial_custom_prefix_input")
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = householdSerialStartText,
                                                    onValueChange = { raw ->
                                                        householdSerialStartText = bn(fromBn(raw).filter { it.isDigit() }.take(5))
                                                    },
                                                    label = { Text("শুরুর সংখ্যা") },
                                                    placeholder = { Text("১") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier
                                                        .weight(0.9f)
                                                        .testTag("survey_serial_start_input")
                                                )
                                                Row(
                                                    modifier = Modifier.weight(1.3f),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    FilterChip(
                                                        selected = !householdSerialUseEnglishDigits,
                                                        onClick = { householdSerialUseEnglishDigits = false },
                                                        label = { Text("বাংলা (০১)", fontSize = 11.sp) },
                                                        leadingIcon = if (!householdSerialUseEnglishDigits) {
                                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                        } else null,
                                                        colors = surveyFilterChipColors(IndigoOffice),
                                                        border = surveyFilterChipBorder(!householdSerialUseEnglishDigits, IndigoOffice),
                                                        modifier = Modifier.testTag("survey_serial_digits_bn")
                                                    )
                                                    FilterChip(
                                                        selected = householdSerialUseEnglishDigits,
                                                        onClick = { householdSerialUseEnglishDigits = true },
                                                        label = { Text("English (01)", fontSize = 11.sp) },
                                                        leadingIcon = if (householdSerialUseEnglishDigits) {
                                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                        } else null,
                                                        colors = surveyFilterChipColors(IndigoOffice),
                                                        border = surveyFilterChipBorder(householdSerialUseEnglishDigits, IndigoOffice),
                                                        modifier = Modifier.testTag("survey_serial_digits_en")
                                                    )
                                                }
                                            }

                                            Text("সিরিয়ালের ক্রম (কোন হিসাবে সাজবে)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                SurveyHouseholdSerialOrder.entries.forEach { order ->
                                                    val isSelected = householdSerialOrder == order
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = { householdSerialOrder = order },
                                                        label = { Text(order.labelBn, fontSize = 11.5.sp) },
                                                        leadingIcon = if (isSelected) {
                                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                        } else null,
                                                        colors = surveyFilterChipColors(TealPrimary),
                                                        border = surveyFilterChipBorder(isSelected, TealPrimary),
                                                        modifier = Modifier.testTag("survey_serial_order_${order.id}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                SurveyConfigGroupPage.CUSTOM_FIELDS -> {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                "কাস্টম ফিল্ড তৈরি (এন্ট্রি ফর্মের গ্রুপ ৪-এ দেখাবে)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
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
                                                    fontSize = 11.5.sp,
                                                    color = SlateMuted
                                                )
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    customFields.forEach { cf ->
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = SurveyThemeTokens.pillSurface(),
                                                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text(
                                                                    cf.label,
                                                                    fontSize = 13.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = SlateText,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                IconButton(
                                                                    onClick = { customFields = customFields.filterNot { it.key == cf.key } },
                                                                    modifier = Modifier.size(48.dp)
                                                                ) {
                                                                    Icon(
                                                                        Icons.Rounded.DeleteOutline,
                                                                        contentDescription = "${cf.label} মুছুন",
                                                                        tint = RoseDanger,
                                                                        modifier = Modifier.size(19.dp)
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
                            }
                            if (isWide) {
                                Spacer(Modifier.size(4.dp))
                            }
                        }
                    }
                }

                // Bottom Bar
                Surface(
                    color = SurveyThemeTokens.headerSurface(),
                    border = BorderStroke(0.5.dp, SurveyThemeTokens.cardBorder()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                if (activePage != SurveyConfigGroupPage.MENU) {
                                    activePage = SurveyConfigGroupPage.MENU
                                } else {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(if (activePage != SurveyConfigGroupPage.MENU) "গ্রুপ মেনু" else "বাতিল")
                        }
                        Button(
                            onClick = { submitSave() },
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_save_config_btn")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChildSurveyPdfPreviewDialog(
    payload: ChildSurveyPdfPayload,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEmailPdf: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val totalPages = remember(payload) { ChildSurveyPdfGen.pageCount(payload) }
    val isDark = AppThemeState.isDark

    SurveyFullscreenPdfPreviewShell(
        titlePrefix = "সরকারি ছক PDF",
        totalPages = totalPages,
        pageWidthPt = ChildSurveyPdfGen.PAGE_W.toFloat(),
        pageHeightPt = ChildSurveyPdfGen.PAGE_H.toFloat(),
        renderKey = Triple(payload, isDark, totalPages),
        renderBasePage = { pageIdx, scale ->
            ChildSurveyPdfGen.renderPageBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                scale = scale,
                darkPreview = isDark
            )
        },
        renderRegionPage = { pageIdx, u0, v0, u1, v1, scale ->
            ChildSurveyPdfGen.renderPageRegionBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                srcLeftNorm = u0,
                srcTopNorm = v0,
                srcRightNorm = u1,
                srcBottomNorm = v1,
                scale = scale,
                darkPreview = isDark
            )
        },
        exportTag = "survey_preview_export_btn",
        printTag = "survey_preview_print_btn",
        emailTag = "survey_preview_email_btn",
        onDismiss = onDismiss,
        onExportPdf = onExportPdf,
        onPrintPdf = onPrintPdf,
        onEmailPdf = onEmailPdf
    )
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
    onPrintPdf: (ChildSurveyRegisterPdfPayload, String) -> Unit,
    onEmailPdf: (ChildSurveyRegisterPdfPayload, String) -> Unit = { _, _ -> }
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .widthIn(max = 820.dp)
                .heightIn(max = 820.dp)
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
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("শিশু জরিপ ফর্ম PDF (${bn(surveyYear.toString())})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateText)
                            Text("১৩ কলামের নির্ধারিত রেজিস্টার ফর্ম • A4 Landscape", fontSize = 11.sp, color = TealDark)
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

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurveyThemeTokens.cardSurface(),
                        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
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
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurveyThemeTokens.headerSubSurface(),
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
                            color = TealDark,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }
                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onPreview(payload, suggestedFileName) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp).testTag("survey_register_preview_btn")
                        ) {
                            Text("প্রিভিউ", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onPrintPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp).testTag("survey_register_print_btn")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("প্রিন্ট", fontSize = 12.sp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onEmailPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            border = BorderStroke(1.dp, if (canExportPdf) TealPrimary else SlateOutline),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp).testTag("survey_register_email_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ইমেইল", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { onExportPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                            modifier = Modifier.weight(1.1f).defaultMinSize(minHeight = 46.dp).testTag("survey_register_download_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ডাউনলোড", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChildSurveyRegisterPreviewDialog(
    payload: ChildSurveyRegisterPdfPayload,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEmailPdf: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val totalPages = remember(payload) { ChildSurveyRegisterPdfGen.pageCount(payload) }
    val isDark = AppThemeState.isDark

    SurveyFullscreenPdfPreviewShell(
        titlePrefix = "১৩ কলাম জরিপ ফর্ম",
        totalPages = totalPages,
        pageWidthPt = ChildSurveyRegisterPdfGen.PAGE_W.toFloat(),
        pageHeightPt = ChildSurveyRegisterPdfGen.PAGE_H.toFloat(),
        renderKey = Triple(payload, isDark, totalPages),
        renderBasePage = { pageIdx, scale ->
            ChildSurveyRegisterPdfGen.renderPageBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                scale = scale,
                darkPreview = isDark
            )
        },
        renderRegionPage = { pageIdx, u0, v0, u1, v1, scale ->
            ChildSurveyRegisterPdfGen.renderPageRegionBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                srcLeftNorm = u0,
                srcTopNorm = v0,
                srcRightNorm = u1,
                srcBottomNorm = v1,
                scale = scale,
                darkPreview = isDark
            )
        },
        exportTag = "survey_register_preview_export_btn",
        printTag = "survey_register_preview_print_btn",
        emailTag = "survey_register_preview_email_btn",
        onDismiss = onDismiss,
        onExportPdf = onExportPdf,
        onPrintPdf = onPrintPdf,
        onEmailPdf = onEmailPdf
    )
}

@Composable
fun ChildSurveyHouseholdPdfOptionsDialog(
    surveyYear: Int,
    households: List<SurveyHouseholdSummary>,
    settings: Settings,
    config: SurveyYearConfig,
    canExportPdf: Boolean,
    onDismiss: () -> Unit,
    onPreview: (ChildSurveyHouseholdPdfPayload, String) -> Unit,
    onExportPdf: (ChildSurveyHouseholdPdfPayload, String) -> Unit,
    onPrintPdf: (ChildSurveyHouseholdPdfPayload, String) -> Unit,
    onEmailPdf: (ChildSurveyHouseholdPdfPayload, String) -> Unit = { _, _ -> }
) {
    var layoutMode by remember { mutableStateOf(SurveyHouseholdPdfLayoutMode.COMPACT) }
    var blockFieldMode by remember { mutableStateOf(SurveyHouseholdBlockFieldMode.VILLAGE_NAME) }
    var customBlockLabel by remember { mutableStateOf("") }
    var addExtraBlankRow by remember { mutableStateOf(false) }
    var includeHeadmasterName by remember { mutableStateOf(config.headmasterName.isNotBlank()) }

    val villages = remember(households) {
        households.mapNotNull { it.household.village.trim().takeIf { v -> v.isNotEmpty() } }.distinct().sorted()
    }
    var selectedVillage by remember { mutableStateOf("") }
    var selectSpecificHouseholds by remember { mutableStateOf(false) }
    var selectedHouseholdIds by remember(households) {
        mutableStateOf(households.map { it.household.id }.toSet())
    }

    val villageFiltered = remember(households, selectedVillage) {
        households.filter { sum ->
            selectedVillage.isBlank() || sum.household.village.trim().equals(selectedVillage, ignoreCase = true)
        }
    }
    val finalHouseholds = remember(villageFiltered, selectSpecificHouseholds, selectedHouseholdIds) {
        if (!selectSpecificHouseholds) {
            villageFiltered
        } else {
            villageFiltered.filter { it.household.id in selectedHouseholdIds }
        }
    }

    val payload = remember(
        surveyYear,
        finalHouseholds,
        settings,
        config,
        layoutMode,
        blockFieldMode,
        customBlockLabel,
        addExtraBlankRow,
        includeHeadmasterName,
        selectedVillage
    ) {
        val subNote = buildList {
            if (selectedVillage.isNotBlank()) add("গ্রাম: $selectedVillage")
            if (blockFieldMode == SurveyHouseholdBlockFieldMode.CUSTOM_OR_BLANK && customBlockLabel.isNotBlank()) {
                add("ব্লক: ${customBlockLabel.trim()}")
            }
        }.joinToString(" · ")

        ChildSurveyHouseholdPdfPayload(
            surveyYear = surveyYear,
            households = finalHouseholds,
            settings = settings,
            config = config,
            layoutMode = layoutMode,
            blockFieldMode = blockFieldMode,
            customBlockLabel = customBlockLabel,
            addExtraBlankRowPerHousehold = addExtraBlankRow,
            includeHeadmasterNameInSignature = includeHeadmasterName,
            subtitleNote = subNote
        )
    }

    val totalChildren = remember(finalHouseholds) { finalHouseholds.sumOf { it.items.size } }
    val totalPages = remember(payload) { ChildSurveyHouseholdPdfGen.pageCount(payload) }
    val suggestedFileName = remember(surveyYear, layoutMode, selectedVillage) {
        val vSlug = selectedVillage.trim().takeIf { it.isNotEmpty() }?.replace(Regex("\\s+"), "-") ?: "all"
        "khana-jorip-$surveyYear-${layoutMode.id}-$vSlug.pdf"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .widthIn(max = 820.dp)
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
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("খানা-ভিত্তিক শিশু জরিপ ছক (${bn(surveyYear.toString())})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateText)
                            Text("নমুনা ২, ৩ ও ৪ • ${if (layoutMode.isLandscape) "A4 Landscape" else "A4 Portrait"}", fontSize = 11.sp, color = TealDark)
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
                    Text("ছকের ধরন বাছুন", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SlateText)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SurveyHouseholdPdfLayoutMode.entries.forEach { mode ->
                            val isSelected = layoutMode == mode
                            Surface(
                                onClick = { layoutMode = mode },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) TealSoft else SurveyThemeTokens.cardSurface(),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) TealPrimary else SurveyThemeTokens.cardBorder()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("survey_hh_layout_${mode.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            mode.labelBn,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) TealDark else SlateText
                                        )
                                        Text(mode.shortDescBn, fontSize = 11.sp, color = SlateMuted)
                                    }
                                }
                            }
                        }
                    }

                    Text("ব্লক / গ্রামের ঘর সেটিংস", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SlateText)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SurveyHouseholdBlockFieldMode.entries.forEach { bMode ->
                            val isSelected = blockFieldMode == bMode
                            FilterChip(
                                selected = isSelected,
                                onClick = { blockFieldMode = bMode },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                label = { Text(bMode.labelBn, fontSize = 11.5.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = surveyFilterChipColors(),
                                border = surveyFilterChipBorder(isSelected),
                                modifier = Modifier.testTag("survey_hh_block_mode_${bMode.id}")
                            )
                        }
                    }
                    if (blockFieldMode != SurveyHouseholdBlockFieldMode.VILLAGE_NAME) {
                        OutlinedTextField(
                            value = customBlockLabel,
                            onValueChange = { customBlockLabel = it },
                            label = {
                                Text(
                                    if (blockFieldMode == SurveyHouseholdBlockFieldMode.VILLAGE_AS_BLOCK) {
                                        "সকল খানার জন্য অভিন্ন ব্লক নাম (ফাঁকা রাখলে গ্রামের নাম)"
                                    } else {
                                        "ব্লকের নাম (ফাঁকা রাখলে হাতে লেখার খালি ঘর থাকবে)"
                                    },
                                    fontSize = 12.sp
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("survey_hh_custom_block_input")
                        )
                    }

                    if (villages.isNotEmpty()) {
                        Text("গ্রাম অনুযায়ী ফিল্টার", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SlateText)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val allV = selectedVillage.isBlank()
                            FilterChip(
                                selected = allV,
                                onClick = { selectedVillage = "" },
                                label = { Text("সব গ্রাম (${bn(households.size.toString())})", fontSize = 11.sp, fontWeight = if (allV) FontWeight.Bold else FontWeight.Normal) },
                                colors = surveyFilterChipColors(),
                                border = surveyFilterChipBorder(allV)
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

                    if (villageFiltered.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !selectSpecificHouseholds,
                                onClick = { selectSpecificHouseholds = false },
                                label = { Text("সব খানা (${bn(villageFiltered.size.toString())}টি)", fontSize = 11.5.sp) },
                                colors = surveyFilterChipColors(),
                                border = surveyFilterChipBorder(!selectSpecificHouseholds)
                            )
                            FilterChip(
                                selected = selectSpecificHouseholds,
                                onClick = { selectSpecificHouseholds = true },
                                label = { Text("নির্দিষ্ট খানা বাছুন", fontSize = 11.5.sp) },
                                colors = surveyFilterChipColors(),
                                border = surveyFilterChipBorder(selectSpecificHouseholds)
                            )
                        }
                        if (selectSpecificHouseholds) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 170.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                villageFiltered.forEach { sum ->
                                    val checked = sum.household.id in selectedHouseholdIds
                                    Surface(
                                        onClick = {
                                            selectedHouseholdIds = if (checked) {
                                                selectedHouseholdIds - sum.household.id
                                            } else {
                                                selectedHouseholdIds + sum.household.id
                                            }
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (checked) TealSoft.copy(alpha = 0.7f) else SurveyThemeTokens.cardSurface(),
                                        border = BorderStroke(1.dp, if (checked) TealPrimary else SurveyThemeTokens.cardBorder()),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "${sum.serialLabel.ifBlank { bn(sum.serialNumber.toString()) }} · ${sum.household.headName.ifBlank { "খানা" }} (নং ${bn(sum.household.houseNo.ifBlank { "-" })})",
                                                fontSize = 12.sp,
                                                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                                                color = SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("${bn(sum.items.size.toString())} শিশু", fontSize = 11.sp, color = TealDark)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurveyThemeTokens.cardSurface(),
                        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder())
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("প্রতি খানায় +১টি অতিরিক্ত ফাঁকা সারি রাখুন", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                Switch(checked = addExtraBlankRow, onCheckedChange = { addExtraBlankRow = it })
                            }
                            if (config.headmasterName.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("স্বাক্ষরে প্রধান শিক্ষকের নাম দেখান", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                    Switch(checked = includeHeadmasterName, onCheckedChange = { includeHeadmasterName = it })
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurveyThemeTokens.headerSubSurface(),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            if (finalHouseholds.isEmpty()) {
                                "কোনো খানা নির্বাচিত নেই — ১ পৃষ্ঠার ফাঁকা খানা ছক তৈরি হবে।"
                            } else {
                                "নির্বাচিত খানা: ${bn(finalHouseholds.size.toString())}টি • মোট শিশু: ${bn(totalChildren.toString())} জন • পৃষ্ঠা: ${bn(totalPages.toString())}টি (${if (layoutMode.isLandscape) "A4 Landscape" else "A4 Portrait"})"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onPreview(payload, suggestedFileName) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp).testTag("survey_hh_pdf_preview_btn")
                        ) {
                            Text("প্রিভিউ", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onPrintPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp).testTag("survey_hh_pdf_print_btn")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("প্রিন্ট", fontSize = 12.sp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onEmailPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            border = BorderStroke(1.dp, if (canExportPdf) TealPrimary else SlateOutline),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp).testTag("survey_hh_pdf_email_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ইমেইল", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { onExportPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                            modifier = Modifier.weight(1.1f).defaultMinSize(minHeight = 46.dp).testTag("survey_hh_pdf_download_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ডাউনলোড", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChildSurveyHouseholdPreviewDialog(
    payload: ChildSurveyHouseholdPdfPayload,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEmailPdf: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val totalPages = remember(payload) { ChildSurveyHouseholdPdfGen.pageCount(payload) }
    val pageW = remember(payload) { ChildSurveyHouseholdPdfGen.pageWidth(payload).toFloat() }
    val pageH = remember(payload) { ChildSurveyHouseholdPdfGen.pageHeight(payload).toFloat() }
    val isDark = AppThemeState.isDark

    SurveyFullscreenPdfPreviewShell(
        titlePrefix = "খানা ছক (${payload.layoutMode.labelBn})",
        totalPages = totalPages,
        pageWidthPt = pageW,
        pageHeightPt = pageH,
        renderKey = Triple(payload, isDark, totalPages),
        renderBasePage = { pageIdx, scale ->
            ChildSurveyHouseholdPdfGen.renderPageBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                scale = scale,
                darkPreview = isDark
            )
        },
        renderRegionPage = { pageIdx, u0, v0, u1, v1, scale ->
            ChildSurveyHouseholdPdfGen.renderPageRegionBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                srcLeftNorm = u0,
                srcTopNorm = v0,
                srcRightNorm = u1,
                srcBottomNorm = v1,
                scale = scale,
                darkPreview = isDark
            )
        },
        exportTag = "survey_hh_preview_export_btn",
        printTag = "survey_hh_preview_print_btn",
        emailTag = "survey_hh_preview_email_btn",
        onDismiss = onDismiss,
        onExportPdf = onExportPdf,
        onPrintPdf = onPrintPdf,
        onEmailPdf = onEmailPdf
    )
}

private data class SurveyDetailPatch(
    val bitmap: ImageBitmap,
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float
)

private fun clampSurveyPreviewPanOffset(pan: Offset, scale: Float, viewport: IntSize): Offset {
    if (scale <= 1.01f || viewport.width <= 0 || viewport.height <= 0) return Offset.Zero
    val maxX = ((viewport.width * scale) - viewport.width) / 2f + viewport.width * 0.2f
    val maxY = ((viewport.height * scale) - viewport.height) / 2f + viewport.height * 0.2f
    return Offset(
        x = pan.x.coerceIn(-maxX, maxX),
        y = pan.y.coerceIn(-maxY, maxY)
    )
}

@Composable
internal fun SurveyFullscreenPdfPreviewShell(
    titlePrefix: String,
    totalPages: Int,
    pageWidthPt: Float,
    pageHeightPt: Float,
    renderKey: Any,
    renderBasePage: suspend (pageIdx: Int, scale: Float) -> android.graphics.Bitmap,
    renderRegionPage: suspend (pageIdx: Int, u0: Float, v0: Float, u1: Float, v1: Float, scale: Float) -> android.graphics.Bitmap?,
    exportTag: String,
    printTag: String,
    emailTag: String = "",
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEmailPdf: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val safeTotal = totalPages.coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { safeTotal })
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(pagerState.currentPage) {
        zoomScale = 1f
        panOffset = Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            color = Color(0xFF0B1220),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = zoomScale <= 1.05f,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 58.dp, bottom = 54.dp, start = 4.dp, end = 4.dp)
                        .testTag("survey_fullscreen_pdf_pager")
                ) { pageIdx ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onSizeChanged { viewportSize = it }
                            .pointerInput(pageIdx) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoomScale > 1.05f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            zoomScale = 2.5f
                                        }
                                    }
                                )
                            }
                            .pointerInput(pageIdx) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val pointerCount = event.changes.count { it.pressed }
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        if (pointerCount >= 2 || zoomScale > 1.02f) {
                                            val nextScale = (zoomScale * zoomChange).coerceIn(1f, 6.0f)
                                            zoomScale = nextScale
                                            panOffset = if (nextScale <= 1.01f) {
                                                Offset.Zero
                                            } else {
                                                clampSurveyPreviewPanOffset(panOffset + panChange, nextScale, viewportSize)
                                            }
                                            if (pointerCount >= 2 || abs(zoomChange - 1f) > 0.01f || zoomScale > 1.02f) {
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CrispZoomableSurveyPdfPage(
                            pageIndex = pageIdx,
                            pageWidthPt = pageWidthPt,
                            pageHeightPt = pageHeightPt,
                            renderKey = renderKey,
                            renderBasePage = renderBasePage,
                            renderRegionPage = renderRegionPage,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            isActivePage = pagerState.currentPage == pageIdx
                        )
                    }
                }

                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        val hintSuffix = if (safeTotal > 1) " • সোয়াইপ ও জুম" else " • ডাবল-ট্যাপ/পিঞ্চ জুম"
                        Text(
                            text = "$titlePrefix • পৃষ্ঠা ${bn((pagerState.currentPage + 1).toString())}/${bn(safeTotal.toString())}$hintSuffix",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val next = (zoomScale - 0.5f).coerceIn(1f, 6f)
                                        zoomScale = next
                                        if (next <= 1.01f) panOffset = Offset.Zero
                                    },
                                    enabled = zoomScale > 1.02f,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ZoomOut, contentDescription = "জুম আউট", tint = Color.White, modifier = Modifier.size(17.dp))
                                }
                                Surface(
                                    onClick = {
                                        if (zoomScale > 1.05f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            zoomScale = 2.5f
                                        }
                                    },
                                    color = Color.Transparent
                                ) {
                                    Text(
                                        text = "${bn((zoomScale * 100f).roundToInt().toString())}%",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        zoomScale = (zoomScale + 0.6f).coerceIn(1f, 6f)
                                    },
                                    enabled = zoomScale < 5.95f,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = "জুম ইন", tint = Color.White, modifier = Modifier.size(17.dp))
                                }
                            }
                        }

                        IconButton(
                            onClick = onPrintPdf,
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                                .testTag(printTag)
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = "প্রিন্ট", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        if (onEmailPdf != null) {
                            IconButton(
                                onClick = onEmailPdf,
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                                    .let { m -> if (emailTag.isNotEmpty()) m.testTag(emailTag) else m }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "শেয়ার / ইমেইল", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                                .testTag("survey_preview_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                // Bottom Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                    }
                                },
                                enabled = pagerState.currentPage > 0,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "পূর্বের পৃষ্ঠা", tint = Color.White)
                            }
                            Text(
                                "${bn((pagerState.currentPage + 1).toString())}/${bn(safeTotal.toString())}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(safeTotal - 1))
                                    }
                                },
                                enabled = pagerState.currentPage < safeTotal - 1,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের পৃষ্ঠা", tint = Color.White)
                            }
                        }
                    }

                    Button(
                        onClick = onExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag(exportTag)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF তৈরি ও সেভ", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CrispZoomableSurveyPdfPage(
    pageIndex: Int,
    pageWidthPt: Float,
    pageHeightPt: Float,
    renderKey: Any,
    renderBasePage: suspend (pageIdx: Int, scale: Float) -> android.graphics.Bitmap,
    renderRegionPage: suspend (pageIdx: Int, u0: Float, v0: Float, u1: Float, v1: Float, scale: Float) -> android.graphics.Bitmap?,
    zoomScale: Float,
    panOffset: Offset,
    isActivePage: Boolean
) {
    val aspect = (pageWidthPt / pageHeightPt).coerceAtLeast(0.5f)
    val baseRenderScale = remember(pageWidthPt, pageHeightPt) {
        (3400f / maxOf(pageWidthPt, pageHeightPt)).coerceIn(3.2f, 4.0f)
    }
    val isDarkPreview = AppThemeState.isDark

    val baseBmp by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = renderKey,
        key2 = pageIndex,
        key3 = isDarkPreview
    ) {
        value = withContext(Dispatchers.Default) {
            renderBasePage(pageIndex, baseRenderScale).asImageBitmap()
        }
    }
    var detailPatch by remember(renderKey, pageIndex, isDarkPreview) {
        mutableStateOf<SurveyDetailPatch?>(null)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(
                scaleX = zoomScale,
                scaleY = zoomScale,
                translationX = panOffset.x,
                translationY = panOffset.y,
                transformOrigin = TransformOrigin.Center
            ),
        contentAlignment = Alignment.Center
    ) {
        val availW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val availH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val availableRatio = availW / availH
        val isWidthConstrained = availableRatio <= aspect
        val paperW = if (isWidthConstrained) availW else availH * aspect
        val paperH = if (isWidthConstrained) availW / aspect else availH
        val paperLeft = (availW - paperW) / 2f
        val paperTop = (availH - paperH) / 2f

        LaunchedEffect(
            isActivePage,
            zoomScale,
            panOffset,
            availW,
            availH,
            paperW,
            paperH,
            renderKey,
            pageIndex,
            isDarkPreview
        ) {
            if (!isActivePage || zoomScale <= 1.08f || paperW <= 1f || paperH <= 1f) {
                detailPatch = null
                return@LaunchedEffect
            }
            val baseFitScale = (paperW / pageWidthPt).coerceAtLeast(0.5f)
            val targetScale = (baseFitScale * zoomScale * 1.6f).coerceIn(baseRenderScale + 0.5f, 12.0f)
            if (targetScale <= baseRenderScale + 0.25f) {
                detailPatch = null
                return@LaunchedEffect
            }
            delay(40L)

            val pivotX = availW / 2f
            val pivotY = availH / 2f
            val rawU0 = (((0f - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
            val rawU1 = (((availW - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
            val rawV0 = (((0f - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
            val rawV1 = (((availH - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
            if (rawU1 - rawU0 < 0.01f || rawV1 - rawV0 < 0.01f) {
                detailPatch = null
                return@LaunchedEffect
            }

            val padU = (rawU1 - rawU0) * 0.14f
            val padV = (rawV1 - rawV0) * 0.14f
            val mu0 = (rawU0 - padU).coerceIn(0f, 1f)
            val mu1 = (rawU1 + padU).coerceIn(0f, 1f)
            val mv0 = (rawV0 - padV).coerceIn(0f, 1f)
            val mv1 = (rawV1 + padV).coerceIn(0f, 1f)

            val rendered = withContext(Dispatchers.Default) {
                renderRegionPage(pageIndex, mu0, mv0, mu1, mv1, targetScale)?.asImageBitmap()
            }
            detailPatch = rendered?.let {
                SurveyDetailPatch(bitmap = it, u0 = mu0, v0 = mv0, u1 = mu1, v1 = mv1)
            }
        }

        val paperModifier = if (!isWidthConstrained) {
            Modifier.fillMaxHeight().aspectRatio(aspect)
        } else {
            Modifier.fillMaxWidth().aspectRatio(aspect)
        }

        Surface(
            color = if (isDarkPreview) Color(DocPreviewTheme.DARK_PAPER_BG) else Color.White,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
            shadowElevation = 6.dp,
            shape = RoundedCornerShape(6.dp),
            modifier = paperModifier
        ) {
            val loaded = baseBmp
            if (loaded != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width.roundToInt().coerceAtLeast(1)
                    val ch = size.height.roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = loaded,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(cw, ch),
                        filterQuality = FilterQuality.High
                    )
                    val patch = if (isActivePage && zoomScale > 1.08f) detailPatch else null
                    if (patch != null) {
                        val dstLeft = (patch.u0 * size.width).roundToInt()
                        val dstTop = (patch.v0 * size.height).roundToInt()
                        val dstRight = (patch.u1 * size.width).roundToInt()
                        val dstBottom = (patch.v1 * size.height).roundToInt()
                        val dw = (dstRight - dstLeft).coerceAtLeast(1)
                        val dh = (dstBottom - dstTop).coerceAtLeast(1)
                        drawImage(
                            image = patch.bitmap,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(dw, dh),
                            filterQuality = FilterQuality.High
                        )
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealPrimary, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}

@Composable
fun ChildSurveyAgeReportPdfOptionsDialog(
    surveyYear: Int,
    items: List<SurveyResolvedItem>,
    households: List<SurveyHouseholdSummary>,
    settings: Settings,
    config: SurveyYearConfig,
    canExportPdf: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    onPreview: (ChildSurveyAgeReportPdfPayload, String) -> Unit,
    onExportPdf: (ChildSurveyAgeReportPdfPayload, String) -> Unit,
    onPrintPdf: (ChildSurveyAgeReportPdfPayload, String) -> Unit,
    onEmailPdf: (ChildSurveyAgeReportPdfPayload, String) -> Unit = { _, _ -> }
) {
    val ctx = LocalContext.current
    val initialEmis = remember(ctx, config.emisCode) {
        config.emisCode.trim().ifBlank {
            runCatching {
                MonthlyReturnLocalStore.loadAllSavedReports(ctx)
                    .lastOrNull { it.meta.emisCode.isNotBlank() }
                    ?.meta?.emisCode?.trim().orEmpty()
            }.getOrDefault("")
        }
    }
    val villages = remember(items, households) {
        (items.map { it.child.village } + households.map { it.household.village })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }
    var selectedVillage by remember { mutableStateOf("") }
    var layout by remember(initialEmis) {
        mutableStateOf(SurveyAgeReportLayoutConfig.classicDefault(emisCode = initialEmis))
    }
    var includeYearInTitle by remember { mutableStateOf(false) }
    var includeInstitutionSummaryPage by remember { mutableStateOf(true) }
    var showCustomColumnPanel by remember { mutableStateOf(false) }

    fun updateCustomLayout(transform: SurveyAgeReportLayoutConfig.() -> SurveyAgeReportLayoutConfig) {
        layout = layout.transform().copy(preset = SurveyAgeReportTemplatePreset.CUSTOM)
        showCustomColumnPanel = true
    }

    val report = remember(surveyYear, items, households, config, selectedVillage, layout.catchmentOnly) {
        ChildSurveyEngine.buildAgeWiseSurveyReport(
            surveyYear = surveyYear,
            items = items,
            householdSummaries = households,
            config = config,
            villageFilter = selectedVillage,
            catchmentOnly = layout.catchmentOnly
        )
    }

    val resolvedColumns = remember(layout) { layout.resolveColumns() }
    val hasUncoveredBuckets = remember(layout) { layout.hasUncoveredBucketsWithoutFallback() }

    val payload = remember(report, settings, layout, includeYearInTitle, includeInstitutionSummaryPage) {
        ChildSurveyAgeReportPdfPayload(
            report = report,
            settings = settings,
            layout = layout,
            includeYearInTitle = includeYearInTitle,
            includeInstitutionSummaryPage = includeInstitutionSummaryPage,
            includeSignatureFooter = layout.footerMode != SurveyAgeReportFooterMode.NONE
        )
    }

    val suggestedFileName = remember(surveyYear, selectedVillage, layout.preset) {
        val vSuffix = selectedVillage.trim().takeIf { it.isNotEmpty() }?.replace(Regex("\\s+"), "_")?.let { "_$it" }.orEmpty()
        val pSuffix = when (layout.preset) {
            SurveyAgeReportTemplatePreset.CLASSIC -> ""
            SurveyAgeReportTemplatePreset.UNIFIED_FORM_KHA -> "_Form_Kha"
            SurveyAgeReportTemplatePreset.CUSTOM -> "_Custom"
        }
        "Child_Survey_Age_Report_${surveyYear}${pSuffix}$vSuffix.pdf"
    }
    val totalPages = remember(payload) { ChildSurveyAgeReportPdfGen.pageCount(payload) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 640.dp)
                .heightIn(max = 820.dp)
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
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "বয়সভিত্তিক জরিপ ছক (${bn(surveyYear.toString())})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = SlateText
                            )
                            Text(
                                "০+ থেকে ১৪+ বছর • ${layout.preset.labelBn} • লোগোমুক্ত পূর্ণ পৃষ্ঠা",
                                fontSize = 11.sp,
                                color = TealDark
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Live summary card matching active columns
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurveyThemeTokens.headerSubSurface(),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val boyLabel = if (layout.useBalokBalikaLabels) "বালক" else "ছেলে"
                            val girlLabel = if (layout.useBalokBalikaLabels) "বালিকা" else "মেয়ে"
                            Text(
                                "মোট খানা: ${bn(report.totalHouseholds.toString())} • মোট শিশু: ${bn(report.totalChildren.toString())} ($boyLabel ${bn(report.totalBoys.toString())}, $girlLabel ${bn(report.totalGirls.toString())}) • ঝরে পড়া: ${bn(report.dropoutTotal.toString())}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                            val colValues = report.totalRow.resolveColumnValues(resolvedColumns)
                            val summaryCols = resolvedColumns.zip(colValues)
                                .filter { (col, _) -> col.kind != SurveyAgeReportColumnKind.TOTAL_SURVEYED }
                                .joinToString(" • ") { (col, bg) ->
                                    val shortTitle = col.titleBn
                                        .replace("অত্র সরকারি প্রাথমিক বিদ্যালয়ে ভর্তিকৃত", "অত্র সপ্রাবি")
                                        .replace("অন্যান্য সপ্রাবি/কেজি/মাদ্রাসা/এনজিও স্কুলে ভর্তিকৃত", "অন্য সপ্রাবি/কেজি/মাদ্রাসা/এনজিও")
                                        .replace("মাধ্যমিক বা উচ্চতর শ্রেণিতে অধ্যয়নরত", "মাধ্যমিক/উচ্চতর")
                                        .replace("বিদ্যালয় বহির্ভূত / ঝরে পড়া শিশু", "বহির্ভূত/ঝরে পড়া")
                                        .replace("বিশেষ চাহিদা সম্পন্ন শিশু (মোটের মধ্যে)", "বিশেষ চাহিদা")
                                    "$shortTitle ${bn(bg.total.toString())}"
                                }
                            if (summaryCols.isNotBlank()) {
                                Text(
                                    summaryCols,
                                    fontSize = 11.sp,
                                    color = SlateText
                                )
                            }
                            if (report.outsideCatchmentCount > 0) {
                                Text(
                                    if (layout.catchmentOnly) {
                                        "ক্যাচমেন্টের বাইরে থেকে আগত ${bn(report.outsideCatchmentCount.toString())} জন শিক্ষার্থী বাদ দেওয়া হয়েছে।"
                                    } else {
                                        "ক্যাচমেন্টের বাইরে থেকে আগত ${bn(report.outsideCatchmentCount.toString())} জন শিক্ষার্থীসহ হিসাব দেখানো হচ্ছে।"
                                    },
                                    fontSize = 10.5.sp,
                                    color = IndigoOffice,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // 2. Template Preset Selector
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurveyThemeTokens.cardSurface(),
                        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "ছকের ধরন (ফরম্যাট বাছাই)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = IndigoOffice
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SurveyAgeReportTemplatePreset.entries.forEach { presetOption ->
                                    val isSel = layout.preset == presetOption
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            val keptEmis = layout.emisCode
                                            val keptCatchment = layout.catchmentOnly
                                            layout = when (presetOption) {
                                                SurveyAgeReportTemplatePreset.CLASSIC -> {
                                                    showCustomColumnPanel = false
                                                    SurveyAgeReportLayoutConfig.classicDefault(emisCode = keptEmis)
                                                        .copy(catchmentOnly = keptCatchment)
                                                }
                                                SurveyAgeReportTemplatePreset.UNIFIED_FORM_KHA -> {
                                                    showCustomColumnPanel = false
                                                    SurveyAgeReportLayoutConfig.unifiedFormKha(emisCode = keptEmis)
                                                        .copy(catchmentOnly = keptCatchment)
                                                }
                                                SurveyAgeReportTemplatePreset.CUSTOM -> {
                                                    showCustomColumnPanel = true
                                                    layout.copy(preset = SurveyAgeReportTemplatePreset.CUSTOM)
                                                }
                                            }
                                        },
                                        label = { Text(presetOption.labelBn, fontSize = 11.5.sp) },
                                        leadingIcon = if (isSel) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        colors = surveyFilterChipColors(IndigoOffice),
                                        border = surveyFilterChipBorder(isSel, IndigoOffice),
                                        modifier = Modifier.testTag("survey_age_preset_${presetOption.id}")
                                    )
                                }
                            }
                            Text(
                                layout.preset.descBn,
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }

                    // 3. Universal Column System (Expandable or open in Custom mode)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurveyThemeTokens.cardSurface(),
                        border = BorderStroke(
                            1.dp,
                            if (showCustomColumnPanel || layout.preset == SurveyAgeReportTemplatePreset.CUSTOM) {
                                TealPrimary.copy(alpha = 0.45f)
                            } else {
                                SurveyThemeTokens.cardBorder()
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "কলাম একত্র বা আলাদা করুন (${bn(resolvedColumns.size.toString())}টি কলাম)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = TealDark
                                    )
                                    Text(
                                        "প্রয়োজনমতো কলাম কমান-বাড়ান • কোনো শিক্ষার্থী বাদ যাবে না",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }
                                IconButton(
                                    onClick = { showCustomColumnPanel = !showCustomColumnPanel },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("survey_age_toggle_custom_columns_btn")
                                ) {
                                    Icon(
                                        imageVector = if (showCustomColumnPanel) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showCustomColumnPanel) "কলাম অপশন লুকান" else "কলাম অপশন দেখুন",
                                        tint = TealDark
                                    )
                                }
                            }

                            // Active column preview strip
                            FlowRow(
                                modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                resolvedColumns.forEachIndexed { idx, col ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = SurveyThemeTokens.pillSurface(),
                                        border = BorderStroke(0.8.dp, TealPrimary.copy(alpha = 0.30f))
                                    ) {
                                        Text(
                                            text = "${bn((idx + 1).toString())}. ${col.titleBn}",
                                            fontSize = 10.sp,
                                            color = SlateText,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (showCustomColumnPanel) {
                                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("'মোট' কলামের অবস্থান", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        SurveyAgeReportTotalPosition.entries.forEach { pos ->
                                            val sel = layout.totalPosition == pos
                                            FilterChip(
                                                selected = sel,
                                                onClick = { updateCustomLayout { copy(totalPosition = pos) } },
                                                label = { Text(pos.labelBn, fontSize = 11.sp) },
                                                leadingIcon = if (sel) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                colors = surveyFilterChipColors(TealPrimary),
                                                border = surveyFilterChipBorder(sel, TealPrimary),
                                                modifier = Modifier.testTag("survey_age_total_pos_${pos.name.lowercase()}")
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("নিজ বিদ্যালয়ে ভর্তিকৃত আলাদা কলাম রাখুন", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = layout.showOwnSchool,
                                            onCheckedChange = { checked -> updateCustomLayout { copy(showOwnSchool = checked) } },
                                            modifier = Modifier.testTag("survey_age_own_school_switch")
                                        )
                                    }

                                    Text("অন্যান্য বিদ্যালয় ও বেসরকারি প্রতিষ্ঠান", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        SurveyAgeReportExternalMode.entries.forEach { mode ->
                                            val sel = layout.externalMode == mode
                                            FilterChip(
                                                selected = sel,
                                                onClick = { updateCustomLayout { copy(externalMode = mode) } },
                                                label = { Text(mode.labelBn, fontSize = 11.sp) },
                                                leadingIcon = if (sel) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                colors = surveyFilterChipColors(IndigoOffice),
                                                border = surveyFilterChipBorder(sel, IndigoOffice),
                                                modifier = Modifier.testTag("survey_age_ext_mode_${mode.name.lowercase()}")
                                            )
                                        }
                                    }

                                    if (layout.externalMode == SurveyAgeReportExternalMode.PRIVATE_MERGED) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("অন্য সরকারি প্রাথমিক বিদ্যালয় (সপ্রাবি) আলাদা দেখান", fontSize = 11.5.sp, color = SlateText, modifier = Modifier.weight(1f))
                                            Switch(
                                                checked = layout.showOtherGovtPrimarySeparate,
                                                onCheckedChange = { checked -> updateCustomLayout { copy(showOtherGovtPrimarySeparate = checked) } }
                                            )
                                        }
                                    } else if (layout.externalMode == SurveyAgeReportExternalMode.SPLIT_SELECTED) {
                                        Text("যে প্রতিষ্ঠানগুলো আলাদা কলামে থাকবে (বাকিগুলো 'অন্যান্য'-তে যাবে):", fontSize = 10.5.sp, color = SlateMuted)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            FilterChip(
                                                selected = layout.showOtherGovtPrimarySeparate,
                                                onClick = { updateCustomLayout { copy(showOtherGovtPrimarySeparate = !showOtherGovtPrimarySeparate) } },
                                                label = { Text("অন্য সপ্রাবি", fontSize = 11.sp) },
                                                leadingIcon = if (layout.showOtherGovtPrimarySeparate) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                colors = surveyFilterChipColors(TealPrimary),
                                                border = surveyFilterChipBorder(layout.showOtherGovtPrimarySeparate, TealPrimary),
                                                modifier = Modifier.testTag("survey_age_split_other_gps")
                                            )
                                            FilterChip(
                                                selected = layout.showKindergartenSeparate,
                                                onClick = { updateCustomLayout { copy(showKindergartenSeparate = !showKindergartenSeparate) } },
                                                label = { Text("কিন্ডারগার্টেন", fontSize = 11.sp) },
                                                leadingIcon = if (layout.showKindergartenSeparate) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                colors = surveyFilterChipColors(TealPrimary),
                                                border = surveyFilterChipBorder(layout.showKindergartenSeparate, TealPrimary),
                                                modifier = Modifier.testTag("survey_age_split_kg")
                                            )
                                            FilterChip(
                                                selected = layout.showMadrasaSeparate,
                                                onClick = { updateCustomLayout { copy(showMadrasaSeparate = !showMadrasaSeparate) } },
                                                label = { Text("মাদ্রাসা", fontSize = 11.sp) },
                                                leadingIcon = if (layout.showMadrasaSeparate) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                colors = surveyFilterChipColors(TealPrimary),
                                                border = surveyFilterChipBorder(layout.showMadrasaSeparate, TealPrimary),
                                                modifier = Modifier.testTag("survey_age_split_madrasa")
                                            )
                                            FilterChip(
                                                selected = layout.showNgoSeparate,
                                                onClick = { updateCustomLayout { copy(showNgoSeparate = !showNgoSeparate) } },
                                                label = { Text("এনজিও স্কুল", fontSize = 11.sp) },
                                                leadingIcon = if (layout.showNgoSeparate) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                colors = surveyFilterChipColors(TealPrimary),
                                                border = surveyFilterChipBorder(layout.showNgoSeparate, TealPrimary),
                                                modifier = Modifier.testTag("survey_age_split_ngo")
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("মাধ্যমিক বা উচ্চতর শ্রেণি আলাদা কলাম", fontSize = 12.sp, color = SlateText)
                                            Text("উচ্চ বিদ্যালয় ও ৬ষ্ঠ+ শ্রেণি অটো-ডিটেক্ট হবে", fontSize = 10.5.sp, color = SlateMuted)
                                        }
                                        Switch(
                                            checked = layout.showSecondarySeparate,
                                            onCheckedChange = { checked -> updateCustomLayout { copy(showSecondarySeparate = checked) } },
                                            modifier = Modifier.testTag("survey_age_secondary_switch")
                                        )
                                    }

                                    Text("বিদ্যালয় বহির্ভূত ও ঝরে পড়া", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        SurveyAgeReportOutOfSchoolMode.entries.forEach { oos ->
                                            val sel = layout.outOfSchoolMode == oos
                                            FilterChip(
                                                selected = sel,
                                                onClick = { updateCustomLayout { copy(outOfSchoolMode = oos) } },
                                                label = { Text(oos.labelBn, fontSize = 11.sp) },
                                                leadingIcon = if (sel) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                colors = surveyFilterChipColors(IndigoOffice),
                                                border = surveyFilterChipBorder(sel, IndigoOffice),
                                                modifier = Modifier.testTag("survey_age_oos_mode_${oos.name.lowercase()}")
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("বিশেষ চাহিদা সম্পন্ন শিশু (মোটের মধ্যে) কলাম", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = layout.showSpecialNeedsColumn,
                                            onCheckedChange = { checked -> updateCustomLayout { copy(showSpecialNeedsColumn = checked) } },
                                            modifier = Modifier.testTag("survey_age_special_needs_switch")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("'অন্যান্য' কলাম রাখুন (কোনো শিশু বাদ না পড়ার সুরক্ষা)", fontSize = 12.sp, color = SlateText)
                                            if (hasUncoveredBuckets) {
                                                Text(
                                                    "কিছু ধরন আলাদা কলামে না থাকায় 'অন্যান্য' স্বয়ংক্রিয়ভাবে চালু রাখা হয়েছে।",
                                                    fontSize = 10.5.sp,
                                                    color = EmeraldGrade
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = layout.showFallbackOtherColumn || hasUncoveredBuckets,
                                            enabled = !hasUncoveredBuckets,
                                            onCheckedChange = { checked -> updateCustomLayout { copy(showFallbackOtherColumn = checked) } },
                                            modifier = Modifier.testTag("survey_age_fallback_other_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Village filter (optional)
                    if (villages.isNotEmpty()) {
                        Text("গ্রাম ফিল্টার (ঐচ্ছিক)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SlateText)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val allSel = selectedVillage.isBlank()
                            FilterChip(
                                selected = allSel,
                                onClick = { selectedVillage = "" },
                                label = { Text("সব গ্রাম", fontSize = 11.5.sp) },
                                leadingIcon = if (allSel) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                } else null,
                                colors = surveyFilterChipColors(TealPrimary),
                                border = surveyFilterChipBorder(allSel, TealPrimary)
                            )
                            villages.forEach { v ->
                                val vSel = selectedVillage == v
                                FilterChip(
                                    selected = vSel,
                                    onClick = { selectedVillage = if (vSel) "" else v },
                                    label = { Text(v, fontSize = 11.5.sp) },
                                    leadingIcon = if (vSel) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                    } else null,
                                    colors = surveyFilterChipColors(TealPrimary),
                                    border = surveyFilterChipBorder(vSel, TealPrimary)
                                )
                            }
                        }
                    }

                    // 5. Scope, EMIS & Formatting options (no logo option)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurveyThemeTokens.cardSurface(),
                        border = BorderStroke(1.dp, SurveyThemeTokens.cardBorder()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = bn(layout.emisCode),
                                onValueChange = { layout = layout.copy(emisCode = fromBn(it)) },
                                label = { Text("EMIS কোড (হেডারে দেখাবে)") },
                                placeholder = { Text("যেমন: ৯০১০৫০১০১০১") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("survey_age_emis_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("শুধু ক্যাচমেন্ট এলাকার শিশু হিসাব করুন", fontSize = 12.sp, color = SlateText)
                                    Text(
                                        "বন্ধ রাখলে ক্যাচমেন্টের বাইরে থেকে স্কুলে আসা শিশুও যোগ হবে",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }
                                Switch(
                                    checked = layout.catchmentOnly,
                                    onCheckedChange = { layout = layout.copy(catchmentOnly = it) },
                                    modifier = Modifier.testTag("survey_age_catchment_only_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("বালক / বালিকা / মোট শিরোনাম ব্যবহার করুন", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = layout.useBalokBalikaLabels,
                                    onCheckedChange = { layout = layout.copy(useBalokBalikaLabels = it) },
                                    modifier = Modifier.testTag("survey_age_balok_balika_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("৪+ ও ৫+ সারিতে '(প্রাক-প্রাথ.)' ও 'বছর' দেখান", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = layout.showPrePrimaryAgeHint && layout.showYearSuffixOnAgeRows,
                                    onCheckedChange = { checked ->
                                        layout = layout.copy(
                                            showPrePrimaryAgeHint = checked,
                                            showYearSuffixOnAgeRows = checked
                                        )
                                    },
                                    modifier = Modifier.testTag("survey_age_preprimary_hint_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("শিরোনামে জরিপ সাল দেখান", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                Switch(checked = includeYearInTitle, onCheckedChange = { includeYearInTitle = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("২য় পৃষ্ঠায় প্রতিষ্ঠানভিত্তিক শ্রেণিবিন্যাস যুক্ত করুন", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                                Switch(checked = includeInstitutionSummaryPage, onCheckedChange = { includeInstitutionSummaryPage = it })
                            }
                            Text("নিচের স্বাক্ষর ফুটার", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SurveyAgeReportFooterMode.entries.forEach { fMode ->
                                    val sel = layout.footerMode == fMode
                                    FilterChip(
                                        selected = sel,
                                        onClick = { layout = layout.copy(footerMode = fMode) },
                                        label = { Text(fMode.labelBn, fontSize = 11.sp) },
                                        leadingIcon = if (sel) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                        } else null,
                                        colors = surveyFilterChipColors(TealPrimary),
                                        border = surveyFilterChipBorder(sel, TealPrimary),
                                        modifier = Modifier.testTag("survey_age_footer_${fMode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    // 6. Institution detection settings card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurveyThemeTokens.cardSurface(),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "বহিরাগত প্রতিষ্ঠান: ${bn(report.externalInstitutionStats.size.toString())}টি শনাক্ত",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoOffice
                                )
                                Text(
                                    "অন্য সপ্রাবি, কেজি, মাদ্রাসা, এনজিও বা মাধ্যমিক অটো-ডিটেক্ট পরিবর্তন করতে সেটিংসে যান।",
                                    fontSize = 11.sp,
                                    color = SlateMuted
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenSettings,
                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("survey_age_report_open_settings_btn")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(15.dp), tint = IndigoOffice)
                                Spacer(Modifier.width(4.dp))
                                Text("ধরন সেটিংস", fontSize = 11.5.sp, color = IndigoOffice)
                            }
                        }
                    }

                    Text(
                        "মোট পৃষ্ঠা: ${bn(totalPages.toString())}টি (A4 Landscape • পূর্ণ জায়গায় সাজানো • জুম ও সোয়াইপ করা যাবে)",
                        fontSize = 11.5.sp,
                        color = SlateMuted
                    )
                }

                HorizontalDivider(color = SurveyThemeTokens.cardBorder())
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onPreview(payload, suggestedFileName) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("survey_age_pdf_preview_btn")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("প্রিভিউ", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onPrintPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("survey_age_pdf_print_btn")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("প্রিন্ট", fontSize = 12.sp)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onEmailPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            border = BorderStroke(1.dp, if (canExportPdf) TealPrimary else SlateOutline),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("survey_age_pdf_email_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("শেয়ার / ইমেইল", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { onExportPdf(payload, suggestedFileName) },
                            enabled = canExportPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = surveySelectedFillColor()),
                            modifier = Modifier.weight(1.1f).defaultMinSize(minHeight = 48.dp).testTag("survey_age_pdf_download_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ডাউনলোড", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChildSurveyAgeReportPreviewDialog(
    payload: ChildSurveyAgeReportPdfPayload,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onEmailPdf: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val totalPages = remember(payload) { ChildSurveyAgeReportPdfGen.pageCount(payload) }
    val isDark = AppThemeState.isDark

    SurveyFullscreenPdfPreviewShell(
        titlePrefix = "বয়সভিত্তিক জরিপ রিপোর্ট (${bn(payload.report.surveyYear.toString())})",
        totalPages = totalPages,
        pageWidthPt = ChildSurveyAgeReportPdfGen.PAGE_W.toFloat(),
        pageHeightPt = ChildSurveyAgeReportPdfGen.PAGE_H.toFloat(),
        renderKey = Triple(payload, isDark, totalPages),
        renderBasePage = { pageIdx, scale ->
            ChildSurveyAgeReportPdfGen.renderPageBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                scale = scale,
                darkPreview = isDark
            )
        },
        renderRegionPage = { pageIdx, u0, v0, u1, v1, scale ->
            ChildSurveyAgeReportPdfGen.renderPageRegionBitmap(
                ctx = ctx,
                payload = payload,
                pageIndex = pageIdx,
                srcLeftNorm = u0,
                srcTopNorm = v0,
                srcRightNorm = u1,
                srcBottomNorm = v1,
                scale = scale,
                darkPreview = isDark
            )
        },
        exportTag = "survey_age_preview_export_btn",
        printTag = "survey_age_preview_print_btn",
        emailTag = "survey_age_preview_email_btn",
        onDismiss = onDismiss,
        onExportPdf = onExportPdf,
        onPrintPdf = onPrintPdf,
        onEmailPdf = onEmailPdf
    )
}

@Composable
fun ChildSurveyHoldChildrenDialog(
    surveyYear: Int,
    holdItems: List<SurveyResolvedItem>,
    onDismiss: () -> Unit,
    onEditItem: (SurveyResolvedItem) -> Unit,
    onMoveOneToFormer: (SurveyResolvedItem) -> Unit,
    onMoveAllToFormer: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var confirmMoveAll by remember { mutableStateOf(false) }
    val filtered = remember(holdItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val qAscii = fromBn(q)
        if (q.isEmpty()) {
            holdItems
        } else {
            holdItems.filter { item ->
                item.child.name.lowercase().contains(q) ||
                    item.child.fatherName.lowercase().contains(q) ||
                    item.child.motherName.lowercase().contains(q) ||
                    item.child.village.lowercase().contains(q) ||
                    fromBn(item.child.mobile).lowercase().contains(qAscii) ||
                    item.snapshot.classLabel.lowercase().contains(q) ||
                    item.snapshot.remarks.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 780.dp)
                .heightIn(max = 820.dp)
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
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Archive, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(22.dp))
                            Column {
                                Text(
                                    "ভাসমান / হোল্ড তালিকা (${bn(holdItems.size.toString())} জন)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    "জরিপ বছর ${bn(surveyYear.toString())} • শ্রেণি থেকে সরিয়ে সংরক্ষিত তথ্য",
                                    fontSize = 11.sp,
                                    color = SlateMuted
                                )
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
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "ভাসমান (হোল্ড): হদিস না পাওয়া বা যোগাযোগ বিচ্ছিন্ন শিক্ষার্থীকে শ্রেণি ও সক্রিয় জরিপ থেকে সরিয়ে ডেটা সংরক্ষণের জন্য এখানে রাখা হয়। পরে হদিস পাওয়া গেলে পুনরায় সক্রিয় করতে পারবেন অথবা প্রাক্তন তালিকায় স্থানান্তর করতে পারবেন।",
                            fontSize = 11.5.sp,
                            color = AmberNotice,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("ভাসমান তালিকায় খুঁজুন (নাম, পিতা, মাতা, গ্রাম, মোবাইল)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "খোঁজা মুছুন")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("survey_hold_search_input")
                    )

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (holdItems.isEmpty()) {
                                    "এই বছরে কোনো ভাসমান / হোল্ড শিক্ষার্থী নেই"
                                } else {
                                    "খোঁজার সাথে কোনো ভাসমান শিক্ষার্থী মেলেনি"
                                },
                                fontSize = 13.sp,
                                color = SlateMuted,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.child.id }) { item ->
                                val cls = item.snapshot.classLabel.trim()
                                val isPlaceholderHold = cls.isEmpty() ||
                                    cls.equals("hold", ignoreCase = true) ||
                                    cls.contains("ভাসমান") ||
                                    cls.contains("হোল্ড")
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = SurveyThemeTokens.cardSurface()),
                                    border = BorderStroke(1.dp, AmberBorder.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("survey_hold_card_${item.child.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                item.child.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = SlateText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = AmberBg,
                                                border = BorderStroke(0.8.dp, AmberBorder)
                                            ) {
                                                Text(
                                                    "ভাসমান (হোল্ড)",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AmberNotice,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        val parentLine = buildList {
                                            if (item.child.fatherName.isNotBlank()) add("পিতা: ${item.child.fatherName}")
                                            if (item.child.motherName.isNotBlank()) add("মাতা: ${item.child.motherName}")
                                        }.joinToString(" • ")
                                        if (parentLine.isNotBlank()) {
                                            Text(parentLine, fontSize = 11.5.sp, color = SlateText)
                                        }
                                        val metaLine = buildList {
                                            if (item.child.village.isNotBlank()) add("গ্রাম: ${item.child.village}")
                                            if (item.child.mobile.isNotBlank()) add("মোবাইল: ${bn(item.child.mobile)}")
                                            if (!isPlaceholderHold) add("শেষ শ্রেণি: $cls")
                                        }.joinToString(" • ")
                                        if (metaLine.isNotBlank()) {
                                            Text(metaLine, fontSize = 11.sp, color = SlateMuted)
                                        }
                                        if (item.snapshot.remarks.isNotBlank()) {
                                            Text(
                                                "নোট: ${item.snapshot.remarks.trim()}",
                                                fontSize = 11.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onEditItem(item) },
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("survey_hold_edit_${item.child.id}")
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("সম্পাদনা / সক্রিয়", fontSize = 11.5.sp)
                                            }
                                            Button(
                                                onClick = { onMoveOneToFormer(item) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = IndigoOffice,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("survey_hold_move_former_${item.child.id}")
                                            ) {
                                                Icon(Icons.Rounded.HistoryEdu, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("প্রাক্তন তালিকায় নিন", fontSize = 11.5.sp)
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (holdItems.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { confirmMoveAll = true },
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("survey_hold_move_all_former_btn")
                        ) {
                            Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("সবাইকে প্রাক্তনে নিন", fontSize = 12.sp, color = IndigoOffice)
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("বন্ধ করুন")
                    }
                }
            }
        }
    }

    if (confirmMoveAll) {
        AlertDialog(
            onDismissRequest = { confirmMoveAll = false },
            title = { Text("সবাইকে প্রাক্তন তালিকায় নেবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "মোট ${bn(holdItems.size.toString())} জন ভাসমান / হোল্ড শিক্ষার্থীকে জরিপ থেকে সরিয়ে প্রাক্তন তালিকায় সংরক্ষণ করা হবে। এতে তাদের তথ্য হারিয়ে যাবে না এবং পরে সার্চ ও প্রি-ফিলের কাজে পাওয়া যাবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmMoveAll = false
                        onMoveAllToFormer()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice, contentColor = Color.White),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("নিশ্চিত করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmMoveAll = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("বাতিল")
                }
            }
        )
    }
}



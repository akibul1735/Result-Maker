@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.ArchivedStudentRecord
import com.kgps.result.photo.PassportPhotoPrefsStore
import kotlin.math.roundToInt
import com.kgps.result.LeaverCategory
import com.kgps.result.PROMO_STATUS_NEW
import com.kgps.result.PROMO_STATUS_PROMOTED
import com.kgps.result.PROMO_STATUS_REPEATER
import com.kgps.result.RankedStudentResult
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentAuditHelper
import com.kgps.result.StudentProfileDisplay
import com.kgps.result.StudentProfileHelper
import com.kgps.result.X_KEY_PROMO_PREV_CLS
import com.kgps.result.X_KEY_PROMO_PREV_ROLL
import com.kgps.result.X_KEY_PROMO_PREV_YEAR
import com.kgps.result.X_KEY_PROMO_STATUS
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.countNamed
import com.kgps.result.cloud.StudentSyncMeta
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fmt
import com.kgps.result.fromBn
import com.kgps.result.isSpecialNeeds
import com.kgps.result.isSubTermAbsent
import com.kgps.result.ordinalBn
import com.kgps.result.roundMark
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
import com.kgps.result.total
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.ReligionEmblemBadge
import com.kgps.result.ui.components.SpecialNeedsBadge
import com.kgps.result.ui.components.StudentPhotoAvatar
import com.kgps.result.ui.components.StudentPhotoManagerDialog
import com.kgps.result.ui.components.TreeBranchItem
import com.kgps.result.ui.components.WhatsAppBubbleIcon
import com.kgps.result.ui.components.launchStudentDial
import com.kgps.result.ui.components.launchStudentEmail
import com.kgps.result.ui.components.launchStudentWhatsApp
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
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import kotlinx.coroutines.launch

@Composable
fun RosterScreen(
    students: List<Student>,
    settings: Settings,
    cls: Int,
    permissions: TeacherPermissions,
    syncMeta: Map<String, StudentSyncMeta> = emptyMap(),
    hasOverlayFab: Boolean = false,
    viewedYear: String = settings.year,
    isViewingArchivedYear: Boolean = false,
    isYearEditLocked: Boolean = false,
    isArchivedYearUnlocked: Boolean = false,
    hasPromotionHistoryInYear: Boolean = false,
    allLeaversAcrossYears: List<ArchivedStudentRecord> = emptyList(),
    onRequestUnlockYear: () -> Unit = {},
    onRelockYear: () -> Unit = {},
    onSelectClass: (Int) -> Unit,
    onOpenStudent: (Student) -> Unit,
    onNewStudentInClass: (Int) -> Unit,
    onDeleteStudent: ((String) -> Unit)? = null,
    onPreviewStudent: ((Student) -> Unit)? = null,
    onSaveClassRolls: ((Int, Map<String, Int>, () -> Unit) -> Unit)? = null,
    onMarkStudentLeaver: ((Student, String) -> Unit)? = null,
    onRestoreLeaver: ((ArchivedStudentRecord, Int) -> Unit)? = null,
    onOpenBirthCertScan: (() -> Unit)? = null,
    onOpenCsvImport: (() -> Unit)? = null,
    onOpenBasicImport: (() -> Unit)? = null,
    onBatchEdit: (() -> Unit)? = null,
    onShowMessage: (String) -> Unit = {}
) {
    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val visibleClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds)
    }
    val hasUnassignedStudents = remember(students, permissions.canManageStudents) {
        permissions.canManageStudents && students.any { it.cls <= 0 }
    }
    val rosterClasses = remember(visibleClasses, hasUnassignedStudents) {
        if (hasUnassignedStudents) visibleClasses + 0 else visibleClasses
    }

    var query by remember { mutableStateOf("") }
    var expandedClass by remember(rosterClasses) {
        mutableStateOf<Int?>(null)
    }
    var expandedStudentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteStudent by remember { mutableStateOf<Student?>(null) }
    var pendingLeaverStudent by remember { mutableStateOf<Student?>(null) }
    var pendingRestoreLeaver by remember { mutableStateOf<ArchivedStudentRecord?>(null) }
    var photoTargetStudent by remember { mutableStateOf<Student?>(null) }
    var rollManagerTargetClass by remember { mutableStateOf<Int?>(null) }
    var toolsMenuExpanded by remember { mutableStateOf(false) }
    var showAlumniSection by remember { mutableStateOf(false) }
    var showTransferredSection by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val q = query.trim().lowercase()
    val qDigits = fromBn(q)
    val alumniLeavers = remember(allLeaversAcrossYears, q, qDigits) {
        allLeaversAcrossYears.filter { rec ->
            rec.category == LeaverCategory.ALUMNI && (
                q.isEmpty() ||
                    rec.student.name.lowercase().contains(q) ||
                    rec.student.mobile.lowercase().contains(q) ||
                    rec.exitYear.lowercase().contains(q) ||
                    (qDigits.isNotEmpty() && rec.finalRoll.toString().contains(qDigits))
                )
        }
    }
    val transferredLeavers = remember(allLeaversAcrossYears, q, qDigits) {
        allLeaversAcrossYears.filter { rec ->
            rec.category == LeaverCategory.TRANSFERRED && (
                q.isEmpty() ||
                    rec.student.name.lowercase().contains(q) ||
                    rec.student.mobile.lowercase().contains(q) ||
                    rec.exitYear.lowercase().contains(q) ||
                    (qDigits.isNotEmpty() && rec.finalRoll.toString().contains(qDigits))
                )
        }
    }

    var showBottomClassBar by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        var prevIdx = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        var accumulatedDelta = 0
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (idx, offset) ->
                if (idx == 0 && offset <= 10) {
                    showBottomClassBar = true
                    accumulatedDelta = 0
                } else if (idx != prevIdx) {
                    showBottomClassBar = idx < prevIdx
                    accumulatedDelta = 0
                } else {
                    val delta = offset - prevOffset
                    accumulatedDelta = if ((accumulatedDelta > 0 && delta > 0) || (accumulatedDelta < 0 && delta < 0)) {
                        accumulatedDelta + delta
                    } else {
                        delta
                    }
                    if (accumulatedDelta > 24) {
                        showBottomClassBar = false
                        accumulatedDelta = 0
                    } else if (accumulatedDelta < -24) {
                        showBottomClassBar = true
                        accumulatedDelta = 0
                    }
                }
                prevIdx = idx
                prevOffset = offset
            }
    }
    LaunchedEffect(expandedClass, q) {
        showBottomClassBar = true
    }

    val rosterDataState = produceState<RosterComputedData?>(
        initialValue = null,
        students,
        rosterClasses,
        settings,
        q,
        qDigits
    ) {
        value = withContext(Dispatchers.Default) {
            buildRosterComputedData(
                students = students,
                rosterClasses = rosterClasses,
                settings = settings,
                q = q,
                qDigits = qDigits
            )
        }
    }
    val rosterData = rosterDataState.value ?: remember(rosterClasses) {
        if (students.size <= 120) {
            buildRosterComputedData(
                students = students,
                rosterClasses = rosterClasses,
                settings = settings,
                q = q,
                qDigits = qDigits
            )
        } else {
            RosterComputedData(
                studentsByClass = emptyMap(),
                matchingByClass = emptyMap(),
                rankMapByClass = emptyMap(),
                termRankMapsByClass = emptyMap(),
                rolllessCountByClass = emptyMap(),
                displayedClasses = rosterClasses
            )
        }
    }
    val studentsByClass = rosterData.studentsByClass
    val matchingByClass = rosterData.matchingByClass
    val rankMapByClass = rosterData.rankMapByClass
    val termRankMapsByClass = rosterData.termRankMapsByClass
    val rolllessCountByClass = rosterData.rolllessCountByClass
    val displayedClasses = rosterData.displayedClasses

    val flatEntriesAndIndex = remember(
        displayedClasses,
        studentsByClass,
        matchingByClass,
        rankMapByClass,
        rolllessCountByClass,
        expandedClass,
        q,
        settings,
        permissions.canManageStudents,
        onSaveClassRolls
    ) {
        val entries = ArrayList<RosterFlatEntry>(displayedClasses.size + 64)
        val headerIdxByClass = HashMap<Int, Int>(displayedClasses.size)
        displayedClasses.forEach { c ->
            val allInClass = studentsByClass[c].orEmpty()
            val matching = matchingByClass[c].orEmpty()
            val rolllessCount = rolllessCountByClass[c] ?: 0
            val teacherName = settings.teachers[c].orEmpty().ifBlank { "অনির্ধারিত" }
            val isExpanded = if (q.isNotEmpty()) matching.isNotEmpty() else (expandedClass == c)

            headerIdxByClass[c] = entries.size
            entries += RosterFlatEntry.ClassHeader(
                cls = c,
                allCount = allInClass.countNamed(),
                rolllessCount = rolllessCount,
                teacherName = teacherName,
                expanded = isExpanded
            )

            if (isExpanded) {
                val hasActionRow = permissions.canManageStudents && c > 0
                if (hasActionRow) {
                    entries += RosterFlatEntry.ClassActions(
                        cls = c,
                        hasStudents = allInClass.isNotEmpty(),
                        rolllessCount = rolllessCount,
                        canShowRollBtn = onSaveClassRolls != null && allInClass.isNotEmpty()
                    )
                }
                if (matching.isEmpty()) {
                    entries += RosterFlatEntry.EmptyClass(cls = c)
                } else {
                    val rankMap = rankMapByClass[c].orEmpty()
                    val termMaps = termRankMapsByClass[c].orEmpty()
                    matching.forEachIndexed { idx, s ->
                        val perTerm = buildMap<Int, RankedStudentResult> {
                            (1..3).forEach { t ->
                                termMaps[t]?.get(s.id)?.let { put(t, it) }
                            }
                        }
                        entries += RosterFlatEntry.StudentRow(
                            cls = c,
                            student = s,
                            ranked = rankMap[s.id],
                            termRankedMap = perTerm,
                            isLast = idx == matching.lastIndex
                        )
                    }
                }
            }
        }
        entries to headerIdxByClass
    }
    val flatEntries = flatEntriesAndIndex.first
    val headerIndexByClass = flatEntriesAndIndex.second

    val hasTools = permissions.canManageStudents &&
        (onOpenBirthCertScan != null || onBatchEdit != null || onOpenCsvImport != null || onOpenBasicImport != null)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 880.dp).fillMaxSize()) {
            if (visibleClasses.isEmpty()) {
                Spacer(Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(32.dp))
                        Text(
                            "অ্যাডমিন এখনো আপনাকে কোনো শ্রেণি নির্ধারণ করেননি",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = SlateText
                        )
                        Text(
                            "বিদ্যালয়ের অ্যাডমিন সেটিংস থেকে আপনার শ্রেণির অনুমতি চালু করলে এখানে শিক্ষার্থীর তালিকা দেখাবে।",
                            fontSize = 12.sp,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                return@Column
            }

            if (isViewingArchivedYear) {
                Surface(
                    color = if (isYearEditLocked) AmberBg else RoseBg,
                    border = BorderStroke(
                        1.dp,
                        if (isYearEditLocked) AmberBorder else RoseDanger.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .testTag("roster_archived_year_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isYearEditLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = "শিক্ষাবর্ষ নিরাপত্তা অবস্থা",
                            tint = if (isYearEditLocked) AmberNotice else RoseDanger,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isYearEditLocked) {
                                    "${bn(viewedYear)} শিক্ষাবর্ষ (লকড · শুধু পঠনযোগ্য)"
                                } else {
                                    "${bn(viewedYear)} সাময়িকভাবে আনলক রয়েছে"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isYearEditLocked) AmberNotice else RoseDanger
                            )
                            Text(
                                text = if (isYearEditLocked) {
                                    "সম্পাদনা করতে ২-স্তরের ফিঙ্গারপ্রিন্ট ও কোড দিয়ে আনলক করুন।"
                                } else {
                                    "কাজ শেষে লক করুন — অ্যাপ ছাড়লে স্বয়ংক্রিয়ভাবে লক হবে।"
                                },
                                fontSize = 10.sp,
                                color = SlateMuted
                            )
                        }
                        if (isYearEditLocked) {
                            OutlinedButton(
                                onClick = onRequestUnlockYear,
                                border = BorderStroke(1.dp, AmberNotice),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("roster_unlock_year_btn")
                            ) {
                                Text("আনলক", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AmberNotice)
                            }
                        } else if (isArchivedYearUnlocked) {
                            Button(
                                onClick = onRelockYear,
                                colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("roster_relock_year_btn")
                            ) {
                                Text("লক করুন", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Search bar + right-side Tools button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            "নাম, রোল, অভিভাবক বা মোবাইল খুঁজুন...",
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "অনুসন্ধান") },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "মুছুন")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("roster_search_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (hasTools) {
                    Box {
                        OutlinedButton(
                            onClick = {
                                if (isYearEditLocked) onRequestUnlockYear()
                                else toolsMenuExpanded = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("roster_tools_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "টুলস",
                                tint = TealPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "টুলস",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                maxLines = 1
                            )
                        }

                        DropdownMenu(
                            expanded = toolsMenuExpanded,
                            onDismissRequest = { toolsMenuExpanded = false }
                        ) {
                            if (onOpenBirthCertScan != null) {
                                DropdownMenuItem(
                                    text = { Text("জন্ম নিবন্ধন স্ক্যান") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = SkyInfo)
                                    },
                                    onClick = {
                                        toolsMenuExpanded = false
                                        onOpenBirthCertScan()
                                    },
                                    modifier = Modifier.testTag("roster_birth_cert_scan_btn")
                                )
                            }
                            if (onBatchEdit != null) {
                                DropdownMenuItem(
                                    text = { Text("ব্যাচ আপডেট") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = TealDark)
                                    },
                                    onClick = {
                                        toolsMenuExpanded = false
                                        onBatchEdit()
                                    },
                                    modifier = Modifier.testTag("roster_batch_edit_btn")
                                )
                            }
                            if (onOpenCsvImport != null) {
                                DropdownMenuItem(
                                    text = { Text("CSV ইমপোর্ট") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = IndigoOffice)
                                    },
                                    onClick = {
                                        toolsMenuExpanded = false
                                        onOpenCsvImport()
                                    },
                                    modifier = Modifier.testTag("roster_csv_import_btn")
                                )
                            }
                            if (onOpenBasicImport != null) {
                                DropdownMenuItem(
                                    text = { Text("বেসিক ইমপোর্ট") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = EmeraldGrade)
                                    },
                                    onClick = {
                                        toolsMenuExpanded = false
                                        onOpenBasicImport()
                                    },
                                    modifier = Modifier.testTag("roster_basic_import_btn")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    contentPadding = PaddingValues(bottom = 86.dp)
                ) {
                    items(
                        items = flatEntries,
                        key = { it.key },
                        contentType = { it.contentType }
                    ) { entry ->
                        when (entry) {
                            is RosterFlatEntry.ClassHeader -> {
                                val c = entry.cls
                                val title = if (c <= 0) "অনির্ধারিত শ্রেণি" else "${classNameBn(c, settings)} শ্রেণি"
                                val subtitle = if (c <= 0) {
                                    "জন্ম নিবন্ধন স্ক্যান / শ্রেণিহীন শিক্ষার্থী"
                                } else if (entry.rolllessCount > 0) {
                                    "শ্রেণি শিক্ষক: ${entry.teacherName} · রোলহীন ${bn(entry.rolllessCount.toString())} জন"
                                } else {
                                    "শ্রেণি শিক্ষক: ${entry.teacherName}"
                                }
                                RosterClassHeaderCard(
                                    title = title,
                                    subtitle = subtitle,
                                    badgeText = "${bn(entry.allCount.toString())} জন",
                                    expanded = entry.expanded,
                                    headerTestTag = "roster_class_node_$c",
                                    onToggle = {
                                        if (c > 0) onSelectClass(c)
                                        expandedClass = if (expandedClass == c) null else c
                                    },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(150),
                                        fadeOutSpec = tween(120)
                                    )
                                )
                                if (!entry.expanded) {
                                    Spacer(Modifier.height(8.dp))
                                }
                            }

                            is RosterFlatEntry.ClassActions -> {
                                val c = entry.cls
                                RosterExpandedRowWrapper(
                                    isLastInGroup = false,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(150),
                                        fadeOutSpec = tween(120)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 7.dp, end = 7.dp, top = 6.dp, bottom = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (isYearEditLocked) onRequestUnlockYear()
                                                else onNewStudentInClass(c)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("roster_class_add_$c"),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f))
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "নতুন শিক্ষার্থী",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TealPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (entry.canShowRollBtn) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (isYearEditLocked) onRequestUnlockYear()
                                                    else rollManagerTargetClass = c
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("roster_class_rolls_$c"),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (entry.rolllessCount > 0) AmberNotice.copy(alpha = 0.65f) else TealPrimary.copy(alpha = 0.45f)
                                                )
                                            ) {
                                                Icon(
                                                    Icons.Rounded.FormatListNumbered,
                                                    contentDescription = null,
                                                    tint = if (entry.rolllessCount > 0) AmberNotice else TealPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (entry.rolllessCount > 0) {
                                                        "রোল দিন (${bn(entry.rolllessCount.toString())})"
                                                    } else {
                                                        "রোল পরিবর্তন"
                                                    },
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (entry.rolllessCount > 0) AmberNotice else TealDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            is RosterFlatEntry.EmptyClass -> {
                                val c = entry.cls
                                RosterExpandedRowWrapper(
                                    isLastInGroup = true,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(150),
                                        fadeOutSpec = tween(120)
                                    )
                                ) {
                                    Box(Modifier.padding(start = 5.dp, end = 7.dp, top = 4.dp, bottom = 8.dp)) {
                                        TreeBranchItem(isLast = true) {
                                            Surface(
                                                color = SlateBg,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, SlateOutline),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.PersonOutline,
                                                            contentDescription = null,
                                                            tint = SlateMuted,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            "এই শ্রেণিতে কোনো শিক্ষার্থী নেই",
                                                            fontSize = 12.sp,
                                                            color = SlateMuted
                                                        )
                                                    }
                                                    if (permissions.canManageStudents) {
                                                        TextButton(onClick = { onNewStudentInClass(c) }) {
                                                            Text("+ যোগ করুন", fontSize = 12.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }

                            is RosterFlatEntry.StudentRow -> {
                                val s = entry.student
                                val isDeckExpanded = s.id in expandedStudentIds
                                RosterExpandedRowWrapper(
                                    isLastInGroup = entry.isLast,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(150),
                                        fadeOutSpec = tween(120)
                                    )
                                ) {
                                    Box(
                                        Modifier.padding(
                                            start = 5.dp,
                                            end = 7.dp,
                                            top = 3.dp,
                                            bottom = if (entry.isLast) 8.dp else 3.dp
                                        )
                                    ) {
                                        TreeBranchItem(isLast = entry.isLast) {
                                            StudentDeckCard(
                                                student = s,
                                                settings = settings,
                                                syncMeta = syncMeta[s.id],
                                                ranked = entry.ranked,
                                                termRankedMap = entry.termRankedMap,
                                                expanded = isDeckExpanded,
                                                canManage = permissions.canManageStudents && permissions.canAccessClass(s.cls) && !isYearEditLocked,
                                                canExportPdf = permissions.canExportPdf,
                                                showPromoStatusPill = hasPromotionHistoryInYear || s.x.containsKey(X_KEY_PROMO_STATUS),
                                                onToggleExpand = {
                                                    expandedStudentIds = if (isDeckExpanded) {
                                                        expandedStudentIds - s.id
                                                    } else {
                                                        expandedStudentIds + s.id
                                                    }
                                                },
                                                onOpenPhoto = { photoTargetStudent = s },
                                                onOpenEditor = { onOpenStudent(s) },
                                                onPreview = onPreviewStudent?.let { cb -> { cb(s) } },
                                                onRequestMarkLeaver = if (onMarkStudentLeaver != null) {
                                                    { pendingLeaverStudent = s }
                                                } else null,
                                                onRequestDelete = onDeleteStudent?.let {
                                                    { pendingDeleteStudent = s }
                                                },
                                                onShowMessage = onShowMessage
                                            )
                                        }
                                    }
                                }
                                if (entry.isLast) {
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                        }
                    }

                    if (alumniLeavers.isNotEmpty()) {
                        val alumniExpanded = if (q.isNotEmpty()) true else showAlumniSection
                        item(key = "leaver_alumni_header", contentType = "leaver_header") {
                            LeaverArchiveHeaderCard(
                                title = "প্রাক্তন শিক্ষার্থীরা (৫ম সমাপ্ত)",
                                count = alumniLeavers.size,
                                expanded = alumniExpanded,
                                accentBg = IndigoSoft,
                                accentFg = IndigoOffice,
                                testTag = "roster_alumni_header",
                                onToggle = { showAlumniSection = !showAlumniSection }
                            )
                            Spacer(Modifier.height(if (alumniExpanded) 6.dp else 8.dp))
                        }
                        if (alumniExpanded) {
                            items(
                                items = alumniLeavers,
                                key = { "alumni_${it.student.id}_${it.exitYear}" },
                                contentType = { "leaver_card" }
                            ) { rec ->
                                ArchivedLeaverCard(
                                    record = rec,
                                    settings = settings,
                                    canRestore = permissions.canManageStudents && !isYearEditLocked && onRestoreLeaver != null,
                                    onRestoreClick = { pendingRestoreLeaver = rec }
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }

                    if (transferredLeavers.isNotEmpty()) {
                        val transferredExpanded = if (q.isNotEmpty()) true else showTransferredSection
                        item(key = "leaver_transferred_header", contentType = "leaver_header") {
                            LeaverArchiveHeaderCard(
                                title = "অন্যত্র / বিদ্যালয় ত্যাগ",
                                count = transferredLeavers.size,
                                expanded = transferredExpanded,
                                accentBg = AmberBg,
                                accentFg = AmberNotice,
                                testTag = "roster_transferred_header",
                                onToggle = { showTransferredSection = !showTransferredSection }
                            )
                            Spacer(Modifier.height(if (transferredExpanded) 6.dp else 8.dp))
                        }
                        if (transferredExpanded) {
                            items(
                                items = transferredLeavers,
                                key = { "transferred_${it.student.id}_${it.exitYear}" },
                                contentType = { "leaver_card" }
                            ) { rec ->
                                ArchivedLeaverCard(
                                    record = rec,
                                    settings = settings,
                                    canRestore = permissions.canManageStudents && !isYearEditLocked && onRestoreLeaver != null,
                                    onRestoreClick = { pendingRestoreLeaver = rec }
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }

                // Compact Bottom Class Tab Bar (auto-hides on scroll down, shows on scroll up)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showBottomClassBar && rosterClasses.isNotEmpty(),
                    enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(
                            start = 2.dp,
                            end = if (hasOverlayFab) 72.dp else 2.dp,
                            bottom = 4.dp
                        )
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, SlateOutline),
                        shadowElevation = 4.dp,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("roster_class_switcher_row")
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(rosterClasses, key = { "chip_$it" }) { c ->
                                val cnt = studentsByClass[c]?.countNamed() ?: 0
                                val isSelected = q.isEmpty() && expandedClass == c
                                Surface(
                                    onClick = {
                                        if (q.isNotEmpty()) {
                                            query = ""
                                            expandedClass = c
                                            if (c > 0) onSelectClass(c)
                                            val idx = rosterClasses.indexOf(c)
                                            if (idx >= 0) {
                                                coroutineScope.launch { listState.animateScrollToItem(idx) }
                                            }
                                        } else if (expandedClass == c) {
                                            expandedClass = null
                                        } else {
                                            expandedClass = c
                                            if (c > 0) onSelectClass(c)
                                            val idx = headerIndexByClass[c] ?: rosterClasses.indexOf(c)
                                            if (idx >= 0) {
                                                coroutineScope.launch { listState.animateScrollToItem(idx) }
                                            }
                                        }
                                    },
                                    color = if (isSelected) TealContainer else SlateBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) TealPrimary else SlateOutline
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("roster_chip_cls_$c")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${classShortBn(c, settings)} (${bn(cnt.toString())})",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) TealDark else SlateText,
                                            maxLines = 1
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "গুটিয়ে নিন",
                                                tint = TealDark,
                                                modifier = Modifier.size(14.dp)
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

    pendingDeleteStudent?.let { target ->
        val rollLabel = if (target.roll <= 0) "রোল বিহীন" else "রোল ${bn(target.roll.toString())}"
        val displayName = target.name.ifBlank { rollLabel }
        val clsName = if (target.cls <= 0) "অনির্ধারিত শ্রেণি" else "${classNameBn(target.cls, settings)} শ্রেণি"
        BiometricDeleteConfirmDialog(
            title = "শিক্ষার্থী মুছবেন?",
            description = "$clsName-এর \"$displayName\" ($rollLabel)-এর সমস্ত নম্বর, উপস্থিতি ও তথ্য স্থায়ীভাবে মুছে যাবে।",
            warningDescription = "$clsName-এর $displayName-কে স্থায়ীভাবে মুছতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "roster_confirm_delete_btn",
            onDismiss = { pendingDeleteStudent = null },
            onConfirmedDelete = {
                onDeleteStudent?.invoke(target.id)
                expandedStudentIds = expandedStudentIds - target.id
            }
        )
    }

    rollManagerTargetClass?.let { targetCls ->
        val classStudents = students.filter { it.cls == targetCls }
        BulkRollManagerDialog(
            cls = targetCls,
            classStudents = classStudents,
            settings = settings,
            syncMeta = syncMeta,
            requireFingerprintConfirmation = hasPromotionHistoryInYear,
            onDismiss = { rollManagerTargetClass = null },
            onSave = { draftRolls, onDone ->
                if (onSaveClassRolls != null) {
                    onSaveClassRolls(targetCls, draftRolls, onDone)
                } else {
                    onDone()
                }
            }
        )
    }

    pendingLeaverStudent?.let { target ->
        val isAlumniExit = target.cls == 5
        val categoryLabel = if (isAlumniExit) "প্রাক্তন (৫ম শ্রেণি সমাপ্ত)" else "অন্যত্র (বিদ্যালয় ত্যাগ)"
        var exitNote by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingLeaverStudent = null },
            title = {
                Text(
                    text = if (isAlumniExit) "প্রাক্তন তালিকায় স্থানান্তর" else "অন্যত্র / বিদায় তালিকাভুক্ত করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${target.name.ifBlank { "শিক্ষার্থী" }} (${if (target.cls <= 0) "অনির্ধারিত" else classNameBn(target.cls, settings)}, রোল ${bn(target.roll.toString())})-কে '$categoryLabel' তালিকায় সরানো হবে।",
                        fontSize = 12.sp,
                        color = SlateText
                    )
                    OutlinedTextField(
                        value = exitNote,
                        onValueChange = { exitNote = it },
                        label = { Text("মন্তব্য / কারণ (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("roster_leaver_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetStudent = target
                        val note = exitNote.trim()
                        pendingLeaverStudent = null
                        onMarkStudentLeaver?.invoke(targetStudent, note)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isAlumniExit) IndigoOffice else AmberNotice),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("roster_confirm_leaver_btn")
                ) {
                    Text(if (isAlumniExit) "প্রাক্তন করুন" else "অন্যত্র তালিকাভুক্ত করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLeaverStudent = null }) { Text("বাতিল") }
            }
        )
    }

    pendingRestoreLeaver?.let { record ->
        val allowedClasses = remember(visibleClasses) { visibleClasses.ifEmpty { activeClassIds(settings) } }
        var restoreTargetCls by remember(record.student.id) {
            mutableStateOf(
                if (record.sourceCls in allowedClasses) record.sourceCls
                else allowedClasses.firstOrNull() ?: 1
            )
        }
        AlertDialog(
            onDismissRequest = { pendingRestoreLeaver = null },
            title = {
                Text("শিক্ষার্থীকে শ্রেণিতে ফিরিয়ে আনুন", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${record.student.name.ifBlank { "শিক্ষার্থী" }} (${record.category.labelBn}, ${bn(record.exitYear)}) কোন শ্রেণিতে ফিরে যাবে তা বাছাই করুন:",
                        fontSize = 12.sp,
                        color = SlateText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allowedClasses.forEach { c ->
                            val selected = restoreTargetCls == c
                            FilterChip(
                                selected = selected,
                                onClick = { restoreTargetCls = c },
                                label = { Text(classShortBn(c, settings), fontSize = 11.sp) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rec = record
                        val target = restoreTargetCls
                        pendingRestoreLeaver = null
                        onRestoreLeaver?.invoke(rec, target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("roster_confirm_restore_leaver_btn")
                ) {
                    Text("শ্রেণিতে ফিরিয়ে নিন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreLeaver = null }) { Text("বাতিল") }
            }
        )
    }

    photoTargetStudent?.let { target ->
        val canEditPhoto = permissions.canManageStudents && permissions.canAccessClass(target.cls) && !isYearEditLocked
        StudentPhotoManagerDialog(
            studentId = target.id,
            studentName = target.name,
            canEditPhoto = canEditPhoto,
            onDismiss = { photoTargetStudent = null },
            onMessage = onShowMessage
        )
    }
}

@Composable
private fun StudentDeckCard(
    student: Student,
    settings: Settings,
    syncMeta: StudentSyncMeta?,
    ranked: RankedStudentResult?,
    termRankedMap: Map<Int, RankedStudentResult> = emptyMap(),
    expanded: Boolean,
    canManage: Boolean,
    canExportPdf: Boolean,
    showPromoStatusPill: Boolean = false,
    onToggleExpand: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenEditor: () -> Unit,
    onPreview: (() -> Unit)?,
    onRequestMarkLeaver: (() -> Unit)? = null,
    onRequestDelete: (() -> Unit)?,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val eval = ranked?.eval
    val hasData = eval?.hasAnyData == true
    val hasFail = eval != null && eval.hasAnyData && !eval.allSubjectsPassed
    val profile = remember(student, settings) {
        StudentProfileHelper.resolveProfile(student, settings)
    }
    val ageInfo = remember(profile.dob, settings.year, settings.resultRules.ageBaseDate) {
        StudentProfileHelper.calculateStudentAge(profile.dob, settings)
    }
    val isGirl = remember(student, settings) {
        StudentProfileHelper.isStudentGirl(student, settings)
    }
    val gradeBg = when {
        !hasData -> SlateSurfaceVariant
        hasFail || eval?.grade == "D" -> RoseBg
        eval?.grade == "A" || eval?.grade == "B" -> TealSoft
        else -> AmberBg
    }
    val gradeFg = when {
        !hasData -> SlateMuted
        hasFail || eval?.grade == "D" -> RoseDanger
        eval?.grade == "A" || eval?.grade == "B" -> EmeraldGrade
        else -> AmberNotice
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "deck_chevron"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_card_${student.id}")
            .clickable(onClick = onToggleExpand),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (expanded) 2.5.dp else 1.2.dp
        ),
        border = BorderStroke(
            width = if (expanded) 1.35.dp else 1.dp,
            color = if (expanded) {
                TealPrimary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.82f)
            }
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = if (expanded) 9.dp else 0.dp)
        ) {
                // 1. Profile Header: Photo + [Roll + Name, DOB, secondary chips] + [Age, Grade/%, Merit]
                val promoPillSpec = if (showPromoStatusPill) {
                    val promoStatus = student.x[X_KEY_PROMO_STATUS]?.trim()?.uppercase().orEmpty()
                    when (promoStatus) {
                        PROMO_STATUS_PROMOTED -> Triple("উত্তীর্ণ", EmeraldSoft, EmeraldGrade)
                        PROMO_STATUS_REPEATER -> Triple("রিপিটার", AmberBg, AmberNotice)
                        PROMO_STATUS_NEW -> Triple("নতুন", SkySoft, SkyInfo)
                        else -> null
                    }
                } else null
                val hasSecondaryBadges = student.religion.isNotBlank() ||
                    student.isSpecialNeeds ||
                    promoPillSpec != null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val cardContext = LocalContext.current
                    remember(cardContext) { PassportPhotoPrefsStore.load(cardContext) }
                    val passportPhotoSize by PassportPhotoPrefsStore.sizeFlow.collectAsStateWithLifecycle()
                    val avatarWidthDp = 62f
                    val avatarHeightDp = (avatarWidthDp / passportPhotoSize.aspect).roundToInt().dp

                    StudentPhotoAvatar(
                        studentId = student.id,
                        studentName = student.name,
                        width = avatarWidthDp.dp,
                        height = avatarHeightDp,
                        cornerRadius = 10.dp,
                        contentScale = ContentScale.Fit,
                        onClick = onOpenPhoto,
                        modifier = Modifier.testTag("student_card_photo_${student.id}")
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = when {
                                    isGirl -> RoseDanger
                                    hasData -> TealContainer
                                    else -> SlateSurfaceVariant
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (student.roll <= 0) "—" else bn(student.roll.toString().padStart(2, '0')),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isGirl -> Color.White
                                        hasData -> TealDark
                                        else -> SlateText
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 2.dp)
                                )
                            }

                            Text(
                                text = student.name.ifBlank { "(নাম নেই)" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cake,
                                contentDescription = "জন্মতারিখ",
                                tint = SlateMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "জন্ম: ${if (profile.dob.isNotBlank()) bn(profile.dob) else "—"}",
                                fontSize = 11.sp,
                                color = if (profile.dob.isNotBlank()) SlateText else SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (hasSecondaryBadges) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (student.religion.isNotBlank()) {
                                    ReligionEmblemBadge(religion = student.religion, compact = true)
                                }

                                if (student.isSpecialNeeds) {
                                    SpecialNeedsBadge(compact = true)
                                }

                                promoPillSpec?.let { (label, bg, fg) ->
                                    Surface(
                                        color = bg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Age stacked above Grade & Percentage pill, Merit rank at bottom on far right
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (ageInfo != null) {
                            Surface(
                                color = SkySoft,
                                border = BorderStroke(0.8.dp, SkyInfo.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("student_card_age_${student.id}")
                            ) {
                                Text(
                                    text = ageInfo.compactPlusBn,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkyInfo,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Surface(
                            color = gradeBg,
                            border = BorderStroke(0.8.dp, gradeFg.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = if (hasData) {
                                    "${eval!!.grade} · ${fmt(eval.pct)}%"
                                } else {
                                    "নম্বর নেই"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = gradeFg,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }

                        if (ranked != null && ranked.rank > 0) {
                            val rankText = if (ranked.isJointRank) {
                                "মেধাক্রম: যৌথ ${ordinalBn(ranked.rank)}"
                            } else {
                                "মেধাক্রম: ${ordinalBn(ranked.rank)}"
                            }
                            Surface(
                                color = TealSoft,
                                border = BorderStroke(0.9.dp, TealPrimary.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.testTag("student_card_merit_${student.id}")
                            ) {
                                Text(
                                    text = rankText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.5.dp, vertical = 2.5.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // 2. Compact 2-Column Upfront Box (Father, Mother, Village, Mobile)
                Surface(
                    color = SlateBg,
                    border = BorderStroke(0.8.dp, SlateOutline.copy(alpha = 0.9f)),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardInfoFieldItem(
                                icon = Icons.Rounded.Person,
                                label = "পিতা",
                                value = profile.fatherName.ifBlank { "—" },
                                iconTint = TealPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            CardInfoFieldItem(
                                icon = Icons.Rounded.PersonOutline,
                                label = "মাতা",
                                value = profile.motherName.ifBlank { "—" },
                                iconTint = IndigoOffice,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardInfoFieldItem(
                                icon = Icons.Rounded.LocationOn,
                                label = "গ্রাম",
                                value = profile.village.ifBlank { "—" },
                                iconTint = SlateMuted,
                                modifier = Modifier.weight(1f)
                            )
                            CardInfoFieldItem(
                                icon = Icons.Rounded.Call,
                                label = "মোবাইল",
                                value = if (profile.mobile.isNotBlank()) bn(profile.mobile) else "—",
                                iconTint = if (profile.mobile.isNotBlank()) TealDark else SlateMuted,
                                valueColor = if (profile.mobile.isNotBlank()) TealDark else SlateMuted,
                                valueBold = profile.mobile.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3. Compact Action Strip: Left = tight Email, WhatsApp, Call icons | Right = বিস্তারিত toggle
                val shareMessage = remember(student, settings, eval, ranked) {
                    StudentProfileHelper.buildStudentShareMessage(student, settings, eval, ranked)
                }
                val hasPhone = StudentProfileHelper.normalizeDialNumber(profile.mobile).isNotBlank()
                val clsShort = if (student.cls <= 0) "অনির্ধারিত" else "${classShortBn(student.cls, settings)} শ্রেণি"
                val emailSubject = "${student.name.ifBlank { "শিক্ষার্থী" }} ($clsShort) - শিক্ষার্থীর তথ্য"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tight left-aligned icon buttons (42.dp × 32.dp visual pill inside 48.dp × 48.dp touch target)
                    Row(
                        modifier = Modifier.offset(x = (-3).dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DeckIconOnlyActionButton(
                            bg = SkySoft,
                            borderColor = SkyInfo.copy(alpha = 0.40f),
                            testTag = "student_card_email_${student.id}",
                            onClick = {
                                launchStudentEmail(
                                    context = context,
                                    subject = emailSubject,
                                    body = shareMessage,
                                    onFeedback = onShowMessage
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = "ইমেইলে তথ্য পাঠান",
                                tint = SkyInfo,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        DeckIconOnlyActionButton(
                            bg = EmeraldSoft,
                            borderColor = EmeraldGrade.copy(alpha = 0.45f),
                            testTag = "student_card_whatsapp_${student.id}",
                            onClick = {
                                launchStudentWhatsApp(
                                    context = context,
                                    message = shareMessage,
                                    onFeedback = onShowMessage
                                )
                            }
                        ) {
                            WhatsAppBubbleIcon(tint = EmeraldGrade, size = 17.dp)
                        }

                        DeckIconOnlyActionButton(
                            bg = if (hasPhone) TealSoft else SlateSurfaceVariant,
                            borderColor = if (hasPhone) TealPrimary.copy(alpha = 0.45f) else SlateOutline,
                            testTag = "student_card_call_${student.id}",
                            onClick = { launchStudentDial(context, profile.mobile, onShowMessage) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "শিক্ষার্থীর নম্বরে কল করুন",
                                tint = if (hasPhone) TealDark else SlateMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Compact বিস্তারিত toggle button aligned on the right side
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("student_card_details_${student.id}")
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 26.dp),
                                onClick = onToggleExpand
                            ),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .widthIn(min = 92.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (expanded) TealPrimary else MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 1.dp,
                                    color = if (expanded) TealPrimary else TealPrimary.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (expanded) "সংক্ষিপ্ত" else "বিস্তারিত",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (expanded) Color.White else TealPrimary
                            )
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (expanded) "বিস্তারিত বন্ধ করুন" else "বিস্তারিত দেখুন",
                                tint = if (expanded) Color.White else TealPrimary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }

                // 4. Expanded Detail View (Only non-duplicated data)
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    StudentDeckExpandedDetail(
                        student = student,
                        profile = profile,
                        ageInfo = ageInfo,
                        settings = settings,
                        syncMeta = syncMeta,
                        eval = eval,
                        ranked = ranked,
                        termRankedMap = termRankedMap,
                        canManage = canManage,
                        canExportPdf = canExportPdf,
                        onOpenEditor = onOpenEditor,
                        onPreview = onPreview,
                        onRequestMarkLeaver = onRequestMarkLeaver,
                        onRequestDelete = onRequestDelete
                    )
                }
        }
    }
}

@Composable
private fun DeckIconOnlyActionButton(
    bg: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 22.dp),
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(42.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
        ) {
            iconContent()
        }
    }
}

@Composable
private fun CardInfoFieldItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    iconTint: Color,
    valueColor: Color = SlateText,
    valueBold: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "$label: $value",
            fontSize = 11.sp,
            fontWeight = if (valueBold) FontWeight.SemiBold else FontWeight.Normal,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudentDeckExpandedDetail(
    student: Student,
    profile: StudentProfileDisplay,
    ageInfo: com.kgps.result.StudentAgeInfo?,
    settings: Settings,
    syncMeta: StudentSyncMeta?,
    eval: com.kgps.result.StudentEvalSummary?,
    ranked: RankedStudentResult? = null,
    termRankedMap: Map<Int, RankedStudentResult> = emptyMap(),
    canManage: Boolean,
    canExportPdf: Boolean,
    onOpenEditor: () -> Unit,
    onPreview: (() -> Unit)?,
    onRequestMarkLeaver: (() -> Unit)? = null,
    onRequestDelete: (() -> Unit)?
) {
    val subjects = remember(student.cls, student.religion, settings.customClasses) {
        subjectsFor(student.cls, student.religion, settings)
    }
    val maxTotal = remember(subjects) { subjects.sumOf { it.max } }

    // Only remaining info NOT already displayed on card front
    val remainingAddress = remember(student.union, student.post, student.upazila, student.district) {
        listOfNotNull(
            student.union.trim().takeIf { it.isNotEmpty() }?.let { "ইউনিয়ন: $it" },
            student.post.trim().takeIf { it.isNotEmpty() }?.let { "ডাকঘর: $it" },
            student.upazila.trim().takeIf { it.isNotEmpty() }?.let { "উপজেলা: $it" },
            student.district.trim().takeIf { it.isNotEmpty() }?.let { "জেলা: $it" }
        ).joinToString(" · ")
    }

    val remainingCustomLines = remember(settings.customFields, student.x) {
        settings.customFields
            .filterNot { StudentProfileHelper.isHandledProfileCustomField(it) }
            .mapNotNull { cf ->
                val v = student.x[cf.key]?.trim().orEmpty()
                if (v.isNotEmpty()) "${cf.label}: $v" else null
            }
    }

    val termRemarks = remember(student.x) {
        (1..3).mapNotNull { t ->
            student.x["REM_$t"]?.trim()?.takeIf { it.isNotEmpty() }?.let { t to it }
        }
    }

    val hasExtraIdentityBlock = ageInfo != null ||
        profile.email.isNotBlank() ||
        remainingAddress.isNotBlank() ||
        remainingCustomLines.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(color = SlateOutline)

        if (hasExtraIdentityBlock) {
            Surface(
                color = SlateBg,
                border = BorderStroke(0.8.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("roster_deck_extra_info_${student.id}")
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (ageInfo != null) {
                        Text(
                            text = "বিস্তারিত বয়স (${ageInfo.baseDateDisplayBn} অনুযায়ী): ${ageInfo.detailedBn}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark
                        )
                    }
                    if (profile.email.isNotBlank()) {
                        Text(
                            text = "ইমেইল: ${profile.email}",
                            fontSize = 11.sp,
                            color = SkyInfo,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (remainingAddress.isNotBlank()) {
                        Text(
                            text = remainingAddress,
                            fontSize = 11.sp,
                            color = SlateText,
                            lineHeight = 15.sp
                        )
                    }
                    if (remainingCustomLines.isNotEmpty()) {
                        Text(
                            text = remainingCustomLines.joinToString(" · "),
                            fontSize = 11.sp,
                            color = SlateMuted,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Term-by-Term Snapshot (1st, 2nd, 3rd)
        Text(
            text = "প্রান্তিকভিত্তিক ফলাফল ও উপস্থিতি",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = SlateText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..3).forEach { term ->
                val hasMarks = subjects.any { sub ->
                    student.m.keys.any { it.startsWith("${sub.key}_${term}_") } ||
                        student.isSubTermAbsent(sub, term)
                }
                val precision = settings.resultRules.markDecimalPrecision
                val termTotal = if (hasMarks) roundMark(subjects.sumOf { student.total(it, term, precision) }, precision) else 0.0
                val days = student.x["DAYS_$term"].orEmpty().trim()
                val pres = student.x["PRES_$term"].orEmpty().trim()
                val traits = listOf("ACT_$term", "DISC_$term", "COND_$term")
                    .mapNotNull { k -> student.x[k]?.trim()?.takeIf { it.isNotEmpty() } }

                Surface(
                    color = SlateBg,
                    border = BorderStroke(0.8.dp, SlateOutline),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = termNameBn(term),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark
                        )
                        Text(
                            text = if (hasMarks) "${fmt(termTotal, precision)}/${bn(maxTotal.toString())}" else "নম্বর নেই",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasMarks) SlateText else SlateMuted
                        )
                        val tRanked = termRankedMap[term]
                        if (hasMarks && tRanked != null && tRanked.rank > 0) {
                            Surface(
                                color = TealSoft,
                                border = BorderStroke(0.6.dp, TealPrimary.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(5.dp),
                                modifier = Modifier.testTag("roster_term_merit_${student.id}_$term")
                            ) {
                                Text(
                                    text = if (tRanked.isJointRank) {
                                        "মেধাক্রম: যৌথ ${ordinalBn(tRanked.rank)}"
                                    } else {
                                        "মেধাক্রম: ${ordinalBn(tRanked.rank)}"
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                        if (hasMarks && settings.resultRules.showTermPassFailInDashboard) {
                            val termPf = ResultRulesEngine.termPassFailBreakdown(
                                student = student,
                                rules = settings.resultRules,
                                activeTerms = listOf(term),
                                settings = settings
                            ).firstOrNull()
                            if (termPf != null) {
                                Text(
                                    text = ResultRulesEngine.formatTermPassFailItem(
                                        summary = termPf,
                                        format = settings.resultRules.termPassFailFormat
                                    ),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (termPf.failedCount > 0) RoseDanger else EmeraldGrade,
                                    modifier = Modifier.testTag("roster_term_pf_${student.id}_$term")
                                )
                            }
                        }
                        if (days.isNotBlank() && pres.isNotBlank()) {
                            Text(
                                text = "উপস্থিতি: ${bn(pres)}/${bn(days)}",
                                fontSize = 9.5.sp,
                                color = SlateMuted
                            )
                        }
                        if (traits.isNotEmpty()) {
                            Text(
                                text = "গুণ: ${traits.joinToString("/")}",
                                fontSize = 9.5.sp,
                                color = TealPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Per-Term Remarks Section
        Surface(
            color = SlateBg,
            border = BorderStroke(0.8.dp, SlateOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("roster_term_remarks_${student.id}")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "প্রান্তিকভিত্তিক মন্তব্য",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateText
                )
                if (termRemarks.isEmpty()) {
                    Text(
                        text = "কোনো প্রান্তিক মন্তব্য সংরক্ষিত হয়নি",
                        fontSize = 10.5.sp,
                        color = SlateMuted
                    )
                } else {
                    termRemarks.forEach { (term, rem) ->
                        Text(
                            text = "${termNameBn(term)}: $rem",
                            fontSize = 10.5.sp,
                            color = TealDark,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 14.5.sp
                        )
                    }
                }
            }
        }

        // Subject-wise Breakdown with 4 Tabs: ১ম প্রান্তিক, ২য়, ৩য়, চূড়ান্ত
        if (eval?.hasAnyData == true) {
            var selectedSubjectTab by remember(student.id) { mutableStateOf(0) } // 0 = চূড়ান্ত (গড়), 1..3 = term
            val subjectTabs = remember {
                listOf(
                    1 to "১ম প্রান্তিক",
                    2 to "২য়",
                    3 to "৩য়",
                    0 to "চূড়ান্ত"
                )
            }
            val precision = settings.resultRules.markDecimalPrecision
            val selectedEval = if (selectedSubjectTab in 1..3) termRankedMap[selectedSubjectTab]?.eval else eval
            val selectedRanked = if (selectedSubjectTab in 1..3) termRankedMap[selectedSubjectTab] else ranked
            val tabHasMarks = if (selectedSubjectTab in 1..3) {
                subjects.any { sub ->
                    student.m.keys.any { it.startsWith("${sub.key}_${selectedSubjectTab}_") } ||
                        student.isSubTermAbsent(sub, selectedSubjectTab)
                }
            } else {
                eval.hasAnyData
            }
            val sectionTitle = when (selectedSubjectTab) {
                1 -> "১ম প্রান্তিক বিষয়ভিত্তিক নম্বর"
                2 -> "২য় প্রান্তিক বিষয়ভিত্তিক নম্বর"
                3 -> "৩য় প্রান্তিক বিষয়ভিত্তিক নম্বর"
                else -> "চূড়ান্ত বিষয়ভিত্তিক গড় নম্বর"
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = sectionTitle,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    if (tabHasMarks && selectedRanked != null && selectedRanked.rank > 0) {
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(0.7.dp, TealPrimary.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (selectedRanked.isJointRank) {
                                    "মেধাক্রম: যৌথ ${ordinalBn(selectedRanked.rank)}"
                                } else {
                                    "মেধাক্রম: ${ordinalBn(selectedRanked.rank)}"
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // 4 compact tab chips with 48.dp touch targets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("roster_subject_tabs_${student.id}"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    subjectTabs.forEach { (tabKey, tabLabel) ->
                        val isSelected = selectedSubjectTab == tabKey
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("roster_subject_tab_${student.id}_$tabKey")
                                .clickable { selectedSubjectTab = tabKey }
                        ) {
                            Surface(
                                color = if (isSelected) TealPrimary else SlateBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.8.dp,
                                    color = if (isSelected) TealPrimary else SlateOutline
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tabLabel,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else SlateText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                if (!tabHasMarks) {
                    Text(
                        text = "${termNameBn(selectedSubjectTab)}-এ এখনো কোনো নম্বর এন্ট্রি হয়নি",
                        fontSize = 10.5.sp,
                        color = SlateMuted,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        subjects.forEach { sub ->
                            val shortTitle = sub.bn.substringBefore(" (").let {
                                when {
                                    it.startsWith("ধর্মশিক্ষা") -> "ধর্ম"
                                    it.startsWith("সামাজিক বিজ্ঞান") -> "স.বিজ্ঞান"
                                    it.startsWith("বাংলাদেশ ও বিশ্বপরিচয়") -> "বাওবি"
                                    it.startsWith("শারীরিক") -> "শারীরিক"
                                    else -> it
                                }
                            }
                            val score = if (selectedSubjectTab in 1..3) {
                                student.total(sub, selectedSubjectTab, precision)
                            } else {
                                val activeTerms = eval.activeTerms
                                if (activeTerms.isNotEmpty()) {
                                    ResultRulesEngine.subjectAvg(student, sub, activeTerms, precision)
                                } else 0.0
                            }
                            val isFailed = if (selectedSubjectTab in 1..3) {
                                selectedEval?.failedSubjectKeys?.contains(sub.key) == true
                            } else {
                                sub.key in eval.failedSubjectKeys
                            }
                            val isAbsent = if (selectedSubjectTab in 1..3) {
                                student.isSubTermAbsent(sub, selectedSubjectTab)
                            } else {
                                sub.key in eval.absentSubjectKeys
                            }
                            Surface(
                                color = if (isFailed || isAbsent) RoseBg else SlateBg,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isFailed || isAbsent) RoseDanger.copy(alpha = 0.5f) else SlateOutline
                                ),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(
                                    text = "$shortTitle: ${fmt(score, precision)}/${bn(sub.max.toString())}" +
                                        if (isAbsent) " (অনু)" else if (isFailed) "*" else "",
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isFailed || isAbsent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isFailed || isAbsent) RoseDanger else SlateText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hidden-by-default Others Info (Admission Date, Admission Timestamp & Edit Timestamp)
        var showOthersInfo by remember(student.id) { mutableStateOf(false) }
        val audit = remember(student, syncMeta) {
            StudentAuditHelper.resolveDisplay(student, syncMeta)
        }
        Surface(
            color = SlateBg,
            border = BorderStroke(0.8.dp, SlateOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("roster_deck_other_info_${student.id}")
                .clickable { showOthersInfo = !showOthersInfo }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = SlateMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "অন্যান্য তথ্য",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText
                        )
                    }
                    Icon(
                        imageVector = if (showOthersInfo) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (showOthersInfo) "অন্যান্য তথ্য লুকান" else "অন্যান্য তথ্য দেখুন",
                        tint = SlateMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                AnimatedVisibility(visible = showOthersInfo) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "ভর্তির তারিখ: ${audit.admissionDateBn.ifBlank { "রেকর্ড নেই" }}",
                            fontSize = 10.5.sp,
                            color = SlateText
                        )
                        Text(
                            text = "ভর্তির টাইমস্ট্যাম্প: ${audit.admissionTimestampBn.ifBlank { "রেকর্ড নেই" }}",
                            fontSize = 10.5.sp,
                            color = SlateMuted
                        )
                        val editLine = if (audit.editTimestampBn.isNotBlank()) {
                            if (audit.lastEditorName.isNotBlank()) {
                                "${audit.editTimestampBn} (${audit.lastEditorName})"
                            } else {
                                audit.editTimestampBn
                            }
                        } else {
                            "এখনো এডিট করা হয়নি"
                        }
                        Text(
                            text = "সর্বশেষ এডিট: $editLine",
                            fontSize = 10.5.sp,
                            color = if (audit.editTimestampBn.isNotBlank()) TealDark else SlateMuted
                        )
                    }
                }
            }
        }

        // Action Row
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenEditor,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("roster_deck_edit_${student.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (canManage) "সম্পাদনা / পূর্ণ তথ্য" else "পূর্ণ তথ্য দেখুন",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                if (canExportPdf && onPreview != null) {
                    OutlinedButton(
                        onClick = onPreview,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("roster_deck_preview_${student.id}")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("প্রিভিউ", fontSize = 11.5.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (canManage && (onRequestMarkLeaver != null || onRequestDelete != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onRequestMarkLeaver != null) {
                        val isFifth = student.cls == 5
                        OutlinedButton(
                            onClick = onRequestMarkLeaver,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(
                                1.dp,
                                (if (isFifth) IndigoOffice else AmberNotice).copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("roster_deck_leaver_${student.id}")
                        ) {
                            Icon(
                                imageVector = if (isFifth) Icons.Rounded.School else Icons.AutoMirrored.Rounded.ExitToApp,
                                contentDescription = null,
                                tint = if (isFifth) IndigoOffice else AmberNotice,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isFifth) "প্রাক্তন করুন" else "অন্যত্র / বিদায়",
                                fontSize = 11.5.sp,
                                color = if (isFifth) IndigoOffice else AmberNotice,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (onRequestDelete != null) {
                        OutlinedButton(
                            onClick = onRequestDelete,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("roster_deck_delete_${student.id}")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("মুছুন", fontSize = 11.5.sp, color = RoseDanger, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaverArchiveHeaderCard(
    title: String,
    count: Int,
    expanded: Boolean,
    accentBg: Color,
    accentFg: Color,
    testTag: String,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        color = accentBg,
        border = BorderStroke(1.dp, accentFg.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.School, contentDescription = null, tint = accentFg, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = accentFg,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "${bn(count.toString())} জন",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentFg,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "গুটিয়ে নিন" else "বিস্তারিত দেখুন",
                tint = accentFg,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ArchivedLeaverCard(
    record: ArchivedStudentRecord,
    settings: Settings,
    canRestore: Boolean,
    onRestoreClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.82f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roster_leaver_card_${record.student.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            StudentPhotoAvatar(
                studentId = record.student.id,
                studentName = record.student.name,
                size = 42.dp,
                cornerRadius = 9.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = record.student.name.ifBlank { "(নাম নেই)" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${record.category.labelBn} · শিক্ষাবর্ষ ${bn(record.exitYear)} · ${if (record.sourceCls <= 0) "অনির্ধারিত" else classShortBn(record.sourceCls, settings)} (রোল ${bn(record.finalRoll.toString())})",
                    fontSize = 10.5.sp,
                    color = SlateMuted
                )
                if (record.note.isNotBlank()) {
                    Text(
                        text = "মন্তব্য: ${record.note}",
                        fontSize = 10.5.sp,
                        color = TealDark
                    )
                }
            }
            if (canRestore) {
                OutlinedButton(
                    onClick = onRestoreClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("roster_restore_leaver_${record.student.id}")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("ফিরিয়ে নিন", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                }
            }
        }
    }
}

private data class RosterComputedData(
    val studentsByClass: Map<Int, List<Student>>,
    val matchingByClass: Map<Int, List<Student>>,
    val rankMapByClass: Map<Int, Map<String, RankedStudentResult>>,
    val termRankMapsByClass: Map<Int, Map<Int, Map<String, RankedStudentResult>>>,
    val rolllessCountByClass: Map<Int, Int>,
    val displayedClasses: List<Int>
)

private sealed interface RosterFlatEntry {
    val key: String
    val contentType: String

    data class ClassHeader(
        val cls: Int,
        val allCount: Int,
        val rolllessCount: Int,
        val teacherName: String,
        val expanded: Boolean
    ) : RosterFlatEntry {
        override val key: String = "hdr_$cls"
        override val contentType: String = "class_header"
    }

    data class ClassActions(
        val cls: Int,
        val hasStudents: Boolean,
        val rolllessCount: Int,
        val canShowRollBtn: Boolean
    ) : RosterFlatEntry {
        override val key: String = "act_$cls"
        override val contentType: String = "class_actions"
    }

    data class EmptyClass(
        val cls: Int
    ) : RosterFlatEntry {
        override val key: String = "empty_$cls"
        override val contentType: String = "class_empty"
    }

    data class StudentRow(
        val cls: Int,
        val student: Student,
        val ranked: RankedStudentResult?,
        val termRankedMap: Map<Int, RankedStudentResult> = emptyMap(),
        val isLast: Boolean
    ) : RosterFlatEntry {
        override val key: String = "stu_${cls}_${student.id}"
        override val contentType: String = "student_deck"
    }
}

private fun buildRosterComputedData(
    students: List<Student>,
    rosterClasses: List<Int>,
    settings: Settings,
    q: String,
    qDigits: String
): RosterComputedData {
    val grouped = HashMap<Int, MutableList<Student>>(rosterClasses.size)
    rosterClasses.forEach { grouped[it] = ArrayList() }
    val hasZeroBucket = grouped.containsKey(0)
    students.forEach { st ->
        val targetBucket = if (st.cls <= 0) {
            if (hasZeroBucket) grouped[0] else null
        } else {
            grouped[st.cls]
        }
        targetBucket?.add(st)
    }

    val comparator = compareBy<Student> { it.roll <= 0 }.thenBy { it.roll }.thenBy { it.name }
    val studentsByClass = HashMap<Int, List<Student>>(rosterClasses.size)
    val rolllessCountByClass = HashMap<Int, Int>(rosterClasses.size)
    val rankMapByClass = HashMap<Int, Map<String, RankedStudentResult>>(rosterClasses.size)
    val termRankMapsByClass = HashMap<Int, Map<Int, Map<String, RankedStudentResult>>>(rosterClasses.size)
    val matchingByClass = HashMap<Int, List<Student>>(rosterClasses.size)

    rosterClasses.forEach { c ->
        val list = grouped[c]?.sortedWith(comparator).orEmpty()
        studentsByClass[c] = list
        rolllessCountByClass[c] = list.count { it.roll <= 0 }
        rankMapByClass[c] = ResultRulesEngine.rankMapForClass(list, settings.resultRules, scopedTerm = 0, settings = settings)
        val perTerm = HashMap<Int, Map<String, RankedStudentResult>>(3)
        (1..3).forEach { t ->
            perTerm[t] = ResultRulesEngine.rankMapForClass(list, settings.resultRules, scopedTerm = t, settings = settings)
        }
        termRankMapsByClass[c] = perTerm
        matchingByClass[c] = if (q.isEmpty()) {
            list
        } else {
            list.filter {
                val rollStr = if (it.roll <= 0) "" else it.roll.toString()
                val prof = StudentProfileHelper.resolveProfile(it, settings)
                it.name.lowercase().contains(q) ||
                    (qDigits.isNotEmpty() && rollStr.isNotEmpty() && rollStr.contains(qDigits)) ||
                    (rollStr.isNotEmpty() && bn(rollStr).contains(q)) ||
                    prof.fatherName.lowercase().contains(q) ||
                    prof.motherName.lowercase().contains(q) ||
                    prof.dob.lowercase().contains(q) ||
                    prof.email.lowercase().contains(q) ||
                    it.mobile.lowercase().contains(q) ||
                    it.village.lowercase().contains(q)
            }
        }
    }

    val displayedClasses = if (q.isEmpty()) {
        rosterClasses
    } else {
        rosterClasses.filter { matchingByClass[it].orEmpty().isNotEmpty() }
    }

    return RosterComputedData(
        studentsByClass = studentsByClass,
        matchingByClass = matchingByClass,
        rankMapByClass = rankMapByClass,
        termRankMapsByClass = termRankMapsByClass,
        rolllessCountByClass = rolllessCountByClass,
        displayedClasses = displayedClasses
    )
}

@Composable
private fun RosterClassHeaderCard(
    title: String,
    subtitle: String,
    badgeText: String,
    expanded: Boolean,
    headerTestTag: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "roster_tree_chevron"
    )
    val shape = if (expanded) {
        RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    } else {
        RoundedCornerShape(12.dp)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = shape,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) TealPrimary.copy(alpha = 0.45f) else SlateOutline
        )
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag(headerTestTag)
                    .clickable(onClick = onToggle)
                    .background(if (expanded) TealSoft.copy(alpha = 0.45f) else Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (expanded) TealContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = if (expanded) TealDark else SlateMuted,
                        modifier = Modifier.padding(6.dp).size(16.dp)
                    )
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = TealSoft,
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        maxLines = 1
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "গুটিয়ে রাখুন" else "বিস্তারিত খুলুন",
                    tint = SlateMuted,
                    modifier = Modifier.size(20.dp).rotate(rotation)
                )
            }
            if (expanded) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun RosterExpandedRowWrapper(
    isLastInGroup: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val borderColor = TealPrimary.copy(alpha = 0.45f)
    val shape = if (isLastInGroup) {
        RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
    } else {
        RoundedCornerShape(0.dp)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shape)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val half = stroke / 2f
                drawLine(borderColor, Offset(half, 0f), Offset(half, size.height), stroke)
                drawLine(borderColor, Offset(size.width - half, 0f), Offset(size.width - half, size.height), stroke)
                if (isLastInGroup) {
                    drawLine(borderColor, Offset(0f, size.height - half), Offset(size.width, size.height - half), stroke)
                }
            }
    ) {
        content()
    }
}

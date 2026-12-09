@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.RankedStudentResult
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentAuditHelper
import com.kgps.result.StudentProfileHelper
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.StudentSyncMeta
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fmt
import com.kgps.result.fromBn
import com.kgps.result.isSpecialNeeds
import com.kgps.result.isSubTermAbsent
import com.kgps.result.ordinalBn
import com.kgps.result.subjectsFor
import com.kgps.result.termNameBn
import com.kgps.result.total
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.FloatingGroupStickyBar
import com.kgps.result.ui.components.ReligionEmblemBadge
import com.kgps.result.ui.components.SpecialNeedsBadge
import com.kgps.result.ui.components.StudentPhotoAvatar
import com.kgps.result.ui.components.StudentPhotoManagerDialog
import com.kgps.result.ui.components.TreeBranchItem
import com.kgps.result.ui.components.TreeGroupCard
import com.kgps.result.ui.components.WhatsAppBubbleIcon
import com.kgps.result.ui.components.launchStudentDial
import com.kgps.result.ui.components.launchStudentEmail
import com.kgps.result.ui.components.launchStudentWhatsApp
import com.kgps.result.ui.theme.AmberBg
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
    onSelectClass: (Int) -> Unit,
    onOpenStudent: (Student) -> Unit,
    onNewStudentInClass: (Int) -> Unit,
    onDeleteStudent: ((String) -> Unit)? = null,
    onPreviewStudent: ((Student) -> Unit)? = null,
    onSaveClassRolls: ((Int, Map<String, Int>, () -> Unit) -> Unit)? = null,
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
    var photoTargetStudent by remember { mutableStateOf<Student?>(null) }
    var rollManagerTargetClass by remember { mutableStateOf<Int?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val q = query.trim().lowercase()
    val qDigits = fromBn(q)

    val studentsByClass = remember(students, rosterClasses) {
        rosterClasses.associateWith { c ->
            students
                .filter { if (c == 0) it.cls <= 0 else it.cls == c }
                .sortedWith(compareBy<Student> { it.roll <= 0 }.thenBy { it.roll }.thenBy { it.name })
        }
    }
    val matchingByClass = remember(studentsByClass, settings, q, qDigits) {
        studentsByClass.mapValues { (_, list) ->
            if (q.isEmpty()) list
            else list.filter {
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
    val displayedClasses = remember(rosterClasses, matchingByClass, q) {
        if (q.isEmpty()) rosterClasses
        else rosterClasses.filter { matchingByClass[it].orEmpty().isNotEmpty() }
    }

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

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("নাম, রোল, অভিভাবক বা মোবাইল খুঁজুন...", fontSize = 13.sp) },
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
                    .fillMaxWidth()
                    .testTag("roster_search_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.height(6.dp))

            // Option খ: One-tap class switcher chips (no scrolling back up needed)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("roster_class_switcher_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(rosterClasses, key = { "chip_$it" }) { c ->
                    val cnt = studentsByClass[c]?.size ?: 0
                    val isSelected = q.isEmpty() && expandedClass == c
                    FilterChip(
                        selected = isSelected,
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
                                val idx = rosterClasses.indexOf(c)
                                if (idx >= 0) {
                                    coroutineScope.launch { listState.animateScrollToItem(idx) }
                                }
                            }
                        },
                        label = {
                            Text(
                                text = "${classShortBn(c, settings)} (${bn(cnt.toString())})",
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "গুটিয়ে নিন",
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else null,
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(isSelected),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("roster_chip_cls_$c")
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (permissions.canManageStudents &&
                (onOpenBirthCertScan != null || onBatchEdit != null || onOpenCsvImport != null || onOpenBasicImport != null)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 6.dp)
                        .testTag("roster_quick_tools_strip"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onOpenBirthCertScan != null) {
                        RosterQuickToolPill(
                            label = "জন্ম নিবন্ধন স্ক্যান",
                            icon = Icons.Rounded.QrCodeScanner,
                            tint = SkyInfo,
                            bg = SkySoft,
                            testTag = "roster_birth_cert_scan_btn",
                            onClick = onOpenBirthCertScan
                        )
                    }
                    if (onBatchEdit != null) {
                        RosterQuickToolPill(
                            label = "ব্যাচ আপডেট",
                            icon = Icons.Rounded.EditNote,
                            tint = TealDark,
                            bg = TealSoft,
                            testTag = "roster_batch_edit_btn",
                            onClick = onBatchEdit
                        )
                    }
                    if (onOpenCsvImport != null) {
                        RosterQuickToolPill(
                            label = "CSV ইমপোর্ট",
                            icon = Icons.Rounded.UploadFile,
                            tint = IndigoOffice,
                            bg = IndigoSoft,
                            testTag = "roster_csv_import_btn",
                            onClick = onOpenCsvImport
                        )
                    }
                    if (onOpenBasicImport != null) {
                        RosterQuickToolPill(
                            label = "বেসিক ইমপোর্ট",
                            icon = Icons.Rounded.Badge,
                            tint = EmeraldGrade,
                            bg = EmeraldSoft,
                            testTag = "roster_basic_import_btn",
                            onClick = onOpenBasicImport
                        )
                    }
                }
            }

            val density = LocalDensity.current
            val headerHideThresholdPx = with(density) { 48.dp.roundToPx() }
            val minRemainingPx = with(density) { 64.dp.roundToPx() }
            val floatingStickyClass by remember(q, expandedClass, headerHideThresholdPx, minRemainingPx) {
                derivedStateOf {
                    val visible = listState.layoutInfo.visibleItemsInfo
                    visible.firstOrNull { info ->
                        val clsId = info.key as? Int ?: return@firstOrNull false
                        val isOpen = if (q.isNotEmpty()) true else (expandedClass == clsId)
                        isOpen &&
                            info.offset < -headerHideThresholdPx &&
                            (info.offset + info.size) > minRemainingPx
                    }?.key as? Int
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(displayedClasses, key = { it }) { c ->
                        val allInClass = studentsByClass[c].orEmpty()
                        val matching = matchingByClass[c].orEmpty()
                        val rankMap = remember(allInClass, settings) {
                            ResultRulesEngine.rankMapForClass(allInClass, settings.resultRules, settings = settings)
                        }

                        val teacherName = settings.teachers[c].orEmpty().ifBlank { "অনির্ধারিত" }
                        val rolllessCount = remember(allInClass) { allInClass.count { it.roll <= 0 } }
                        val isExpanded = if (q.isNotEmpty()) matching.isNotEmpty() else (expandedClass == c)

                        TreeGroupCard(
                            title = if (c <= 0) "অনির্ধারিত শ্রেণি" else "${classNameBn(c, settings)} শ্রেণি",
                            subtitle = if (c <= 0) {
                                "জন্ম নিবন্ধন স্ক্যান / শ্রেণিহীন শিক্ষার্থী"
                            } else if (rolllessCount > 0) {
                                "শ্রেণি শিক্ষক: $teacherName · রোলহীন ${bn(rolllessCount.toString())} জন"
                            } else {
                                "শ্রেণি শিক্ষক: $teacherName"
                            },
                            badgeText = "${bn(allInClass.size.toString())} জন",
                            badgeColor = TealPrimary,
                            badgeContainerColor = TealSoft,
                            icon = Icons.Rounded.FolderOpen,
                            expanded = isExpanded,
                            headerTestTag = "roster_class_node_$c",
                            onToggle = {
                                if (c > 0) onSelectClass(c)
                                expandedClass = if (expandedClass == c) null else c
                            }
                        ) {
                        if (permissions.canManageStudents && c > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onNewStudentInClass(c) },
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
                                if (onSaveClassRolls != null && allInClass.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { rollManagerTargetClass = c },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("roster_class_rolls_$c"),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (rolllessCount > 0) AmberNotice.copy(alpha = 0.65f) else TealPrimary.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Icon(
                                            Icons.Rounded.FormatListNumbered,
                                            contentDescription = null,
                                            tint = if (rolllessCount > 0) AmberNotice else TealPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (rolllessCount > 0) {
                                                "রোল দিন (${bn(rolllessCount.toString())})"
                                            } else {
                                                "রোল পরিবর্তন"
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (rolllessCount > 0) AmberNotice else TealDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (matching.isEmpty()) {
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
                        } else {
                            matching.forEachIndexed { sIdx, s ->
                                val isLast = sIdx == matching.lastIndex
                                val isDeckExpanded = s.id in expandedStudentIds
                                val ranked = rankMap[s.id]

                                TreeBranchItem(isLast = isLast) {
                                    StudentDeckCard(
                                        student = s,
                                        settings = settings,
                                        syncMeta = syncMeta[s.id],
                                        ranked = ranked,
                                        expanded = isDeckExpanded,
                                        canManage = permissions.canManageStudents && permissions.canAccessClass(s.cls),
                                        canExportPdf = permissions.canExportPdf,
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
                                        onRequestDelete = onDeleteStudent?.let {
                                            { pendingDeleteStudent = s }
                                        },
                                        onShowMessage = onShowMessage
                                    )
                                }
                            }
                        }
                    }
                }
                }

                // Option ক: Smart floating header only when expanded group's real header scrolls off top
                val stickyCls = floatingStickyClass
                val stickyCount = stickyCls?.let { studentsByClass[it]?.size ?: 0 } ?: 0
                FloatingGroupStickyBar(
                    visible = stickyCls != null,
                    title = if (stickyCls != null) "${classNameBn(stickyCls, settings)} শ্রেণি" else "",
                    badgeText = if (stickyCls != null) "${bn(stickyCount.toString())} জন" else null,
                    icon = Icons.Rounded.FolderOpen,
                    actionLabel = if (q.isNotEmpty()) "শ্রেণির শুরুতে" else "বন্ধ করুন",
                    testTag = "roster_floating_group_bar",
                    onAction = {
                        val target = stickyCls ?: return@FloatingGroupStickyBar
                        val targetIdx = displayedClasses.indexOf(target)
                        if (q.isEmpty()) {
                            expandedClass = null
                        }
                        if (targetIdx >= 0) {
                            coroutineScope.launch {
                                listState.animateScrollToItem(targetIdx)
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                )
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

    photoTargetStudent?.let { target ->
        val canEditPhoto = permissions.canManageStudents && permissions.canAccessClass(target.cls)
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
    expanded: Boolean,
    canManage: Boolean,
    canExportPdf: Boolean,
    onToggleExpand: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenEditor: () -> Unit,
    onPreview: (() -> Unit)?,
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
    val accentColor = when {
        !hasData -> SlateOutline
        !eval!!.isPromoted || hasFail -> RoseDanger
        eval.grade == "A" || eval.grade == "B" -> EmeraldGrade
        else -> TealPrimary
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
            containerColor = if (expanded) Color.White else SlateBg
        ),
        border = BorderStroke(
            width = if (expanded) 1.3.dp else 1.dp,
            color = if (expanded) TealPrimary.copy(alpha = 0.55f) else SlateOutline
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left vertical status accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // 1. Profile Header: Photo + Name + Grade/Result Pill + Roll/Religion/Special/Merit + DOB
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    StudentPhotoAvatar(
                        studentId = student.id,
                        studentName = student.name,
                        size = 56.dp,
                        cornerRadius = 11.dp,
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
                            Text(
                                text = student.name.ifBlank { "(নাম নেই)" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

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
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    maxLines = 1
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = if (hasData) TealContainer else SlateSurfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (student.roll <= 0) "রোলহীন" else "রোল ${bn(student.roll.toString().padStart(2, '0'))}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasData) TealDark else SlateText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            if (student.religion.isNotBlank()) {
                                ReligionEmblemBadge(religion = student.religion, compact = true)
                            }

                            if (student.isSpecialNeeds) {
                                SpecialNeedsBadge(compact = true)
                            }

                            if (ranked != null && ranked.rank > 0) {
                                val rankText = if (ranked.isJointRank) {
                                    "যৌথ ${ordinalBn(ranked.rank)}"
                                } else {
                                    "মেধা ${ordinalBn(ranked.rank)}"
                                }
                                Surface(
                                    color = TealSoft,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = rankText,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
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
                    }
                }

                // 2. Compact 2-Column Info Box (Father, Mother, Village, Mobile, Email)
                Surface(
                    color = Color.White,
                    border = BorderStroke(0.8.dp, SlateOutline),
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
                        if (profile.email.isNotBlank()) {
                            CardInfoFieldItem(
                                icon = Icons.Rounded.Email,
                                label = "ইমেইল",
                                value = profile.email,
                                iconTint = SkyInfo,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3. Direct Action Row: Call, Email, WhatsApp (All Info), Details Toggle
                val shareMessage = remember(student, settings, eval, ranked) {
                    StudentProfileHelper.buildStudentShareMessage(student, settings, eval, ranked)
                }
                val hasPhone = StudentProfileHelper.normalizeDialNumber(profile.mobile).isNotBlank()
                val clsShort = if (student.cls <= 0) "অনির্ধারিত" else "${classShortBn(student.cls, settings)} শ্রেণি"
                val emailSubject = "${student.name.ifBlank { "শিক্ষার্থী" }} ($clsShort) - শিক্ষার্থীর তথ্য"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DeckQuickActionTile(
                        label = "কল",
                        bg = if (hasPhone) TealSoft else SlateSurfaceVariant,
                        borderColor = if (hasPhone) TealPrimary.copy(alpha = 0.35f) else SlateOutline,
                        fgColor = if (hasPhone) TealDark else SlateMuted,
                        testTag = "student_card_call_${student.id}",
                        onClick = { launchStudentDial(context, profile.mobile, onShowMessage) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "কল করুন",
                            tint = if (hasPhone) TealDark else SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DeckQuickActionTile(
                        label = "ইমেইল",
                        bg = SkySoft,
                        borderColor = SkyInfo.copy(alpha = 0.35f),
                        fgColor = SkyInfo,
                        testTag = "student_card_email_${student.id}",
                        onClick = {
                            launchStudentEmail(
                                context = context,
                                email = profile.email,
                                subject = emailSubject,
                                body = shareMessage,
                                onFeedback = onShowMessage
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = "ইমেইল পাঠান",
                            tint = SkyInfo,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DeckQuickActionTile(
                        label = "WhatsApp",
                        bg = EmeraldSoft,
                        borderColor = EmeraldGrade.copy(alpha = 0.40f),
                        fgColor = EmeraldGrade,
                        testTag = "student_card_whatsapp_${student.id}",
                        onClick = {
                            launchStudentWhatsApp(
                                context = context,
                                mobile = profile.mobile,
                                message = shareMessage,
                                onFeedback = onShowMessage
                            )
                        },
                        modifier = Modifier.weight(1.1f)
                    ) {
                        WhatsAppBubbleIcon(tint = EmeraldGrade, size = 16.dp)
                    }

                    DeckQuickActionTile(
                        label = if (expanded) "সংক্ষিপ্ত" else "বিস্তারিত",
                        bg = if (expanded) TealPrimary else Color.White,
                        borderColor = if (expanded) TealPrimary else TealPrimary.copy(alpha = 0.45f),
                        fgColor = if (expanded) Color.White else TealPrimary,
                        testTag = "student_card_details_${student.id}",
                        onClick = onToggleExpand,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "বিস্তারিত বন্ধ করুন" else "বিস্তারিত দেখুন",
                            tint = if (expanded) Color.White else TealPrimary,
                            modifier = Modifier
                                .size(17.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }

                // 4. Expanded Detail View (Revealed on Tap)
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    StudentDeckExpandedDetail(
                        student = student,
                        settings = settings,
                        syncMeta = syncMeta,
                        eval = eval,
                        canManage = canManage,
                        canExportPdf = canExportPdf,
                        onOpenEditor = onOpenEditor,
                        onPreview = onPreview,
                        onRequestDelete = onRequestDelete
                    )
                }
            }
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
private fun DeckQuickActionTile(
    label: String,
    bg: Color,
    borderColor: Color,
    fgColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        color = bg,
        border = BorderStroke(0.9.dp, borderColor),
        shape = RoundedCornerShape(9.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            iconContent()
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudentDeckExpandedDetail(
    student: Student,
    settings: Settings,
    syncMeta: StudentSyncMeta?,
    eval: com.kgps.result.StudentEvalSummary?,
    canManage: Boolean,
    canExportPdf: Boolean,
    onOpenEditor: () -> Unit,
    onPreview: (() -> Unit)?,
    onRequestDelete: (() -> Unit)?
) {
    val subjects = remember(student.cls, student.religion, settings.customClasses) {
        subjectsFor(student.cls, student.religion, settings)
    }
    val maxTotal = remember(subjects) { subjects.sumOf { it.max } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(color = SlateOutline)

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
                val termTotal = if (hasMarks) subjects.sumOf { student.total(it, term) } else 0.0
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
                            text = if (hasMarks) "${fmt(termTotal)}/${bn(maxTotal.toString())}" else "নম্বর নেই",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasMarks) SlateText else SlateMuted
                        )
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

        // Subject-wise Breakdown
        if (eval?.hasAnyData == true) {
            Text(
                text = "বিষয়ভিত্তিক গড় নম্বর",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = SlateText
            )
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
                    val activeTerms = eval.activeTerms
                    val avgScore = if (activeTerms.isNotEmpty()) {
                        ResultRulesEngine.subjectAvg(student, sub, activeTerms)
                    } else 0.0
                    val isFailed = sub.key in eval.failedSubjectKeys
                    val isAbsent = sub.key in eval.absentSubjectKeys
                    Surface(
                        color = if (isFailed || isAbsent) RoseBg else SlateBg,
                        border = BorderStroke(
                            0.8.dp,
                            if (isFailed || isAbsent) RoseDanger.copy(alpha = 0.5f) else SlateOutline
                        ),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = "$shortTitle: ${fmt(avgScore)}/${bn(sub.max.toString())}" +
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

        // Address, Custom Fields & Latest Remark
        val fullAddress = listOfNotNull(
            student.village.takeIf { it.isNotBlank() }?.let { "গ্রাম: $it" },
            student.union.takeIf { it.isNotBlank() }?.let { "ইউনিয়ন: $it" },
            student.post.takeIf { it.isNotBlank() }?.let { "ডাকঘর: $it" },
            student.upazila.takeIf { it.isNotBlank() }?.let { "উপজেলা: $it" },
            student.district.takeIf { it.isNotBlank() }?.let { "জেলা: $it" }
        ).joinToString(" · ")

        val customLines = settings.customFields.mapNotNull { cf ->
            val v = student.x[cf.key]?.trim().orEmpty()
            if (v.isNotEmpty()) "${cf.label}: $v" else null
        }

        val latestRemark = listOf(3, 2, 1)
            .firstNotNullOfOrNull { t ->
                student.x["REM_$t"]?.trim()?.takeIf { it.isNotEmpty() }?.let { t to it }
            }

        if (fullAddress.isNotBlank() || customLines.isNotEmpty() || latestRemark != null) {
            Surface(
                color = SlateBg,
                border = BorderStroke(0.8.dp, SlateOutline),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (fullAddress.isNotBlank()) {
                        Text(text = fullAddress, fontSize = 11.sp, color = SlateText, lineHeight = 15.sp)
                    }
                    if (customLines.isNotEmpty()) {
                        Text(
                            text = customLines.joinToString(" · "),
                            fontSize = 11.sp,
                            color = SlateMuted,
                            lineHeight = 15.sp
                        )
                    }
                    if (latestRemark != null) {
                        Text(
                            text = "${termNameBn(latestRemark.first)} মন্তব্য: ${latestRemark.second}",
                            fontSize = 11.sp,
                            color = TealDark,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 15.sp
                        )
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
                Text("সম্পাদনা / পূর্ণ তথ্য", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

            if (canManage && onRequestDelete != null) {
                OutlinedButton(
                    onClick = onRequestDelete,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.55f)),
                    modifier = Modifier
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

@Composable
private fun RosterQuickToolPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .heightIn(min = 36.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

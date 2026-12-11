package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ActivityChangeLogEntry
import com.kgps.result.ActivityChangeLogStore
import com.kgps.result.ChangeLogSource
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentAuditHelper
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fromBn
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private enum class HistorySourceFilter(val labelBn: String, val testTag: String) {
    ALL("সব", "history_filter_all"),
    SCAN("স্ক্যান", "history_filter_scan"),
    CSV("স্মার্ট CSV", "history_filter_csv"),
    EDIT("এডিট", "history_filter_edit"),
    RESTORE("রিস্টোর", "history_filter_restore")
}

private enum class ProtectedLogAction {
    RESTORE,
    EDIT
}

@Composable
internal fun DashboardChangeHistoryTab(
    entries: List<ActivityChangeLogEntry>,
    students: List<Student>,
    settings: Settings,
    onRestoreEntry: (ActivityChangeLogEntry) -> Unit,
    onEditEntryValue: (ActivityChangeLogEntry, String, (String?) -> Unit) -> Unit,
    onOpenStudent: (Student) -> Unit,
    rawImportRecords: List<com.kgps.result.backup.RawImportRecord> = emptyList(),
    rawImportDriveStatus: com.kgps.result.backup.RawImportDriveStatus = com.kgps.result.backup.RawImportDriveStatus(),
    onSyncRawImportBackup: () -> Unit = {},
    onDeleteRawImportRecord: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showRawArchive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(HistorySourceFilter.ALL) }
    var visibleLimit by remember { mutableIntStateOf(20) }

    var authErrorBanner by remember { mutableStateOf<String?>(null) }
    var unavailableAuthInfo by remember { mutableStateOf<Pair<BiometricAvailability, String>?>(null) }
    var editingEntry by remember { mutableStateOf<ActivityChangeLogEntry?>(null) }
    var editDraftValue by remember { mutableStateOf("") }
    var editErrorBn by remember { mutableStateOf<String?>(null) }

    val studentsById = remember(students) { students.associateBy { it.id } }

    fun findStudentFor(entry: ActivityChangeLogEntry): Student? {
        if (entry.studentId.isNotBlank()) {
            studentsById[entry.studentId]?.let { return it }
        }
        if (entry.cls > 0 && entry.roll > 0) {
            return students.firstOrNull { it.cls == entry.cls && it.roll == entry.roll }
        }
        return null
    }

    fun currentDisplayValueFor(student: Student, entry: ActivityChangeLogEntry): String = when (entry.fieldType) {
        "standard" -> when (entry.fieldKey) {
            "name" -> student.name
            "roll" -> if (student.roll > 0) student.roll.toString() else ""
            "cls" -> classNameBn(student.cls, settings)
            "guardian" -> student.guardian
            "village" -> student.village
            "union" -> student.union
            "post" -> student.post
            "upazila" -> student.upazila
            "district" -> student.district
            "mobile" -> student.mobile
            "religion" -> student.religion
            else -> entry.newValue
        }
        "mark" -> ActivityChangeLogStore.formatMarkForLog(student.m[entry.fieldKey])
        "absent" -> ActivityChangeLogStore.formatAbsentForLog(student.x[entry.fieldKey])
        "text" -> student.x[entry.fieldKey].orEmpty()
        else -> entry.newValue
    }

    fun requestAuthenticatedAction(entry: ActivityChangeLogEntry, action: ProtectedLogAction) {
        authErrorBanner = null
        val title = if (action == ProtectedLogAction.RESTORE) {
            "আগের মানে ফেরাতে যাচাই করুন"
        } else {
            "লগ থেকে সম্পাদনার জন্য যাচাই করুন"
        }
        val studentTag = buildString {
            if (entry.studentName.isNotBlank()) append(entry.studentName) else append("রোল ${bn(entry.roll.toString())}")
            if (entry.cls > 0) append(" (${classNameBn(entry.cls, settings)})")
        }
        val subtitle = "$studentTag · ${entry.fieldLabelBn}"
        val warning = if (action == ProtectedLogAction.RESTORE) {
            "আগের মান \"${entry.oldValue.ifBlank { "ফাঁকা" }}\" পুনরুদ্ধার করতে ফিঙ্গারপ্রিন্ট বা ডিভাইস লক নিশ্চিত করুন।"
        } else {
            "\"${entry.fieldLabelBn}\" মান পুনরায় সম্পাদনা করতে ফিঙ্গারপ্রিন্ট বা ডিভাইস লক নিশ্চিত করুন।"
        }

        BiometricResetAuthenticator.authenticateWithFingerprint(
            context = context,
            titleBn = title,
            subtitleBn = subtitle,
            warningDescriptionBn = warning,
            useDeviceCredentialFallback = true
        ) { result ->
            when (result) {
                BiometricVerificationResult.Verified -> {
                    when (action) {
                        ProtectedLogAction.RESTORE -> onRestoreEntry(entry)
                        ProtectedLogAction.EDIT -> {
                            val target = findStudentFor(entry)
                            editDraftValue = if (target != null) currentDisplayValueFor(target, entry) else entry.newValue
                            editErrorBn = null
                            editingEntry = entry
                        }
                    }
                }
                BiometricVerificationResult.Cancelled -> Unit
                is BiometricVerificationResult.FailedAttempt -> {
                    authErrorBanner = result.messageBn
                }
                is BiometricVerificationResult.Error -> {
                    authErrorBanner = result.messageBn
                }
                is BiometricVerificationResult.Unavailable -> {
                    unavailableAuthInfo = result.availability to result.messageBn
                }
            }
        }
    }

    val filteredEntries = remember(entries, activeFilter, searchQuery, settings) {
        val q = searchQuery.trim()
        val qEn = fromBn(q).lowercase()
        entries.filter { e ->
            val matchSource = when (activeFilter) {
                HistorySourceFilter.ALL -> true
                HistorySourceFilter.SCAN -> e.source == ChangeLogSource.SCAN_PREVIEW || e.source == ChangeLogSource.AI_IMPORT
                HistorySourceFilter.CSV -> e.source == ChangeLogSource.CSV_PREVIEW || e.source == ChangeLogSource.CSV_IMPORT
                HistorySourceFilter.EDIT -> e.source == ChangeLogSource.MANUAL_EDIT || e.source == ChangeLogSource.BATCH_EDIT || e.source == ChangeLogSource.LOG_EDIT
                HistorySourceFilter.RESTORE -> e.source == ChangeLogSource.LOG_RESTORE || e.source == ChangeLogSource.UNDO
            }
            if (!matchSource) return@filter false
            if (q.isEmpty()) return@filter true
            e.studentName.contains(q, ignoreCase = true) ||
                e.roll.toString().contains(qEn) ||
                bn(e.roll.toString()).contains(q) ||
                e.fieldLabelBn.contains(q, ignoreCase = true) ||
                e.source.labelBn.contains(q, ignoreCase = true) ||
                e.oldValue.contains(q, ignoreCase = true) ||
                e.newValue.contains(q, ignoreCase = true) ||
                (e.cls > 0 && classNameBn(e.cls, settings).contains(q, ignoreCase = true))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sub-tab switcher: Change Log vs Read-only Raw Import Copy
        Surface(
            color = SlateSurfaceVariant,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { showRawArchive = false },
                    color = if (!showRawArchive) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (!showRawArchive) 1.dp else 0.dp,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("history_subtab_changes")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(
                            text = "পরিবর্তন (${bn(entries.size.toString())})",
                            fontSize = 11.5.sp,
                            fontWeight = if (!showRawArchive) FontWeight.Bold else FontWeight.Medium,
                            color = if (!showRawArchive) TealDark else SlateMuted
                        )
                    }
                }
                Surface(
                    onClick = { showRawArchive = true },
                    color = if (showRawArchive) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (showRawArchive) 1.dp else 0.dp,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("history_subtab_raw_archive")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(
                            text = "কাঁচা ইমপোর্ট (${bn(rawImportRecords.size.toString())})",
                            fontSize = 11.5.sp,
                            fontWeight = if (showRawArchive) FontWeight.Bold else FontWeight.Medium,
                            color = if (showRawArchive) TealDark else SlateMuted
                        )
                    }
                }
            }
        }

        if (showRawArchive) {
            RawImportArchiveBody(
                records = rawImportRecords,
                status = rawImportDriveStatus,
                onSyncNow = onSyncRawImportBackup,
                onDeleteRecord = onDeleteRawImportRecord,
                onAuthError = { authErrorBanner = it },
                onAuthUnavailable = { avail, msg -> unavailableAuthInfo = avail to msg }
            )
        }

        if (!showRawArchive) {
        // Security header strip
        Surface(
            color = TealSoft.copy(alpha = 0.65f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(TealPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "পরিবর্তনের ইতিহাস",
                        tint = TealDark,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "পরিবর্তনের ইতিহাস (${bn(entries.size.toString())}টি)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark
                    )
                    Text(
                        text = "রিস্টোর বা পুনরায় সম্পাদনা ফিঙ্গারপ্রিন্ট / ডিভাইস লকে সুরক্ষিত",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = "ফিঙ্গারপ্রিন্ট সুরক্ষিত",
                    tint = TealPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (authErrorBanner != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = authErrorBanner.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { authErrorBanner = null }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "সতর্কতা বন্ধ করুন",
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Search box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                visibleLimit = 20
            },
            placeholder = {
                Text("নাম, রোল, বিষয় বা মান খুঁজুন...", fontSize = 12.5.sp)
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "লগ খুঁজুন",
                    tint = SlateMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "খোঁজা মুছুন",
                            tint = SlateMuted
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input")
        )

        // Source filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HistorySourceFilter.entries.forEach { filter ->
                val selected = activeFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = {
                        activeFilter = filter
                        visibleLimit = 20
                    },
                    label = {
                        Text(
                            text = filter.labelBn,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TealSoft,
                        selectedLabelColor = TealDark
                    ),
                    modifier = Modifier.testTag(filter.testTag)
                )
            }
        }

        if (filteredEntries.isEmpty()) {
            Surface(
                color = SlateSurfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HistoryToggleOff,
                        contentDescription = null,
                        tint = SlateMuted,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = if (entries.isEmpty()) "এখনও কোনো পরিবর্তনের লগ নেই" else "ফিল্টারের সাথে মিলে এমন কোনো লগ নেই",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText
                    )
                    Text(
                        text = "স্ক্যান প্রিভিউ, স্মার্ট CSV ইমপোর্ট বা যেকোনো নম্বর/তথ্য পরিবর্তন করলেই এখানে স্বয়ংক্রিয়ভাবে সংরক্ষিত হবে।",
                        fontSize = 11.5.sp,
                        color = SlateMuted
                    )
                }
            }
        } else {
            val shown = filteredEntries.take(visibleLimit)
            shown.forEach { entry ->
                val targetStudent = findStudentFor(entry)
                val canRestore = when (entry.fieldType) {
                    "student_removed" -> !entry.deletedStudentJson.isNullOrEmpty()
                    else -> targetStudent != null
                }
                val canInlineEdit = targetStudent != null &&
                    entry.fieldType in setOf("standard", "mark", "text", "absent")

                ChangeHistoryEntryCard(
                    entry = entry,
                    settings = settings,
                    canRestore = canRestore,
                    canInlineEdit = canInlineEdit,
                    onRestoreClick = { requestAuthenticatedAction(entry, ProtectedLogAction.RESTORE) },
                    onEditClick = { requestAuthenticatedAction(entry, ProtectedLogAction.EDIT) }
                )
            }

            if (filteredEntries.size > visibleLimit) {
                val remaining = filteredEntries.size - visibleLimit
                OutlinedButton(
                    onClick = { visibleLimit += 25 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("history_load_more_button")
                ) {
                    Text(
                        text = "আরও দেখুন (${bn(remaining.toString())}টি বাকি)",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        }
    }

    // Inline authenticated edit dialog
    val activeEdit = editingEntry
    if (activeEdit != null) {
        val targetStudent = findStudentFor(activeEdit)
        AlertDialog(
            onDismissRequest = {
                editingEntry = null
                editErrorBn = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = TealPrimary
                )
            },
            title = {
                Text(
                    text = "${activeEdit.fieldLabelBn} সম্পাদনা",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val who = buildString {
                        append(activeEdit.studentName.ifBlank { "রোল ${bn(activeEdit.roll.toString())}" })
                        if (activeEdit.cls > 0) append(" · ${classNameBn(activeEdit.cls, settings)}")
                        if (activeEdit.roll > 0) append(" · রোল ${bn(activeEdit.roll.toString())}")
                    }
                    Text(who, fontSize = 12.5.sp, color = SlateMuted)
                    if (activeEdit.fieldType == "mark") {
                        Text(
                            text = "সংখ্যা লিখুন; অনুপস্থিত হলে A বা Ab এবং ফাঁকা করতে - বা খালি রাখুন।",
                            fontSize = 11.5.sp,
                            color = TealDark
                        )
                    }
                    OutlinedTextField(
                        value = editDraftValue,
                        onValueChange = {
                            editDraftValue = it
                            editErrorBn = null
                        },
                        label = { Text("নতুন মান") },
                        singleLine = activeEdit.fieldKey.startsWith("REM_").not(),
                        isError = editErrorBn != null,
                        supportingText = editErrorBn?.let { err -> { Text(err) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_edit_value_input")
                    )
                    if (targetStudent != null) {
                        TextButton(
                            onClick = {
                                editingEntry = null
                                editErrorBn = null
                                onOpenStudent(targetStudent)
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.testTag("history_open_student_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("শিক্ষার্থীর পূর্ণ প্রোফাইল খুলুন", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditEntryValue(activeEdit, editDraftValue) { err ->
                            if (err == null) {
                                editingEntry = null
                                editErrorBn = null
                            } else {
                                editErrorBn = err
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.testTag("history_edit_save_button")
                ) {
                    Text("সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingEntry = null
                        editErrorBn = null
                    }
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Biometric / device lock unavailable dialog
    val unavail = unavailableAuthInfo
    if (unavail != null) {
        val (availability, msg) = unavail
        AlertDialog(
            onDismissRequest = { unavailableAuthInfo = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = AmberNotice
                )
            },
            title = {
                Text(
                    text = "নিরাপত্তা যাচাই চালু নেই",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "$msg\n\nনিরাপত্তার জন্য যাচাই ছাড়া রিস্টোর বা লগ সম্পাদনা করা যাবে না।",
                    fontSize = 13.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                if (availability == BiometricAvailability.NONE_ENROLLED) {
                    Button(
                        onClick = {
                            unavailableAuthInfo = null
                            BiometricResetAuthenticator.openBiometricEnrollSettings(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text("সেটিংসে যান")
                    }
                } else {
                    Button(
                        onClick = { unavailableAuthInfo = null },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text("ঠিক আছে")
                    }
                }
            },
            dismissButton = {
                if (availability == BiometricAvailability.NONE_ENROLLED) {
                    TextButton(onClick = { unavailableAuthInfo = null }) {
                        Text("বন্ধ করুন")
                    }
                }
            }
        )
    }
}

@Composable
private fun ChangeHistoryEntryCard(
    entry: ActivityChangeLogEntry,
    settings: Settings,
    canRestore: Boolean,
    canInlineEdit: Boolean,
    onRestoreClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val sourceAccent = when (entry.source) {
        ChangeLogSource.SCAN_PREVIEW, ChangeLogSource.AI_IMPORT -> IndigoOffice
        ChangeLogSource.CSV_PREVIEW, ChangeLogSource.CSV_IMPORT -> SkyInfo
        ChangeLogSource.LOG_RESTORE, ChangeLogSource.UNDO -> EmeraldGrade
        ChangeLogSource.BATCH_EDIT, ChangeLogSource.LOG_EDIT -> AmberNotice
        ChangeLogSource.MANUAL_EDIT, ChangeLogSource.DATA_CHANGE -> TealPrimary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top row: Student identity + source pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = buildString {
                            if (entry.roll > 0) append("রোল ${bn(entry.roll.toString())} · ")
                            append(entry.studentName.ifBlank { "অজানা শিক্ষার্থী" })
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (entry.cls > 0) {
                        Surface(
                            color = SlateSurfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = classNameBn(entry.cls, settings),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = SlateMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = sourceAccent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = entry.source.labelBn,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sourceAccent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Field label + timestamp + status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.fieldLabelBn.ifBlank { entry.fieldKey },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = StudentAuditHelper.formatDateTimeBn(entry.timestampMs),
                    fontSize = 10.5.sp,
                    color = SlateMuted
                )
            }

            // Old value -> New value diff bar
            Surface(
                color = SlateSurfaceVariant.copy(alpha = 0.62f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiffValueColumn(
                        label = "আগে",
                        value = entry.oldValue.ifBlank { "ফাঁকা" },
                        isEmpty = entry.oldValue.isBlank(),
                        valueColor = MaterialTheme.colorScheme.error.copy(alpha = 0.88f),
                        strikeThrough = entry.oldValue.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "পরিবর্তিত হয়ে",
                        tint = SlateMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    DiffValueColumn(
                        label = "নতুন",
                        value = entry.newValue.ifBlank { "ফাঁকা" },
                        isEmpty = entry.newValue.isBlank(),
                        valueColor = EmeraldGrade,
                        strikeThrough = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (entry.restoredAtMs != null) {
                Surface(
                    color = EmeraldGrade.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldGrade,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "রিস্টোর হয়েছে · ${StudentAuditHelper.formatDateTimeBn(entry.restoredAtMs)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmeraldGrade
                        )
                    }
                }
            } else if (entry.isPreviewOnly && !canRestore) {
                Surface(
                    color = AmberBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "প্রিভিউ পরিবর্তন — ইমপোর্ট করার পর এখান থেকে রিস্টোর বা এডিট করা যাবে",
                        fontSize = 10.5.sp,
                        color = AmberNotice,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (canRestore || canInlineEdit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canRestore) {
                        OutlinedButton(
                            onClick = onRestoreClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("history_restore_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = "আগের মান রিস্টোর করুন",
                                tint = TealDark,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "আগের মান",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                maxLines = 1
                            )
                        }
                    }
                    if (canInlineEdit) {
                        FilledTonalButton(
                            onClick = onEditClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = TealSoft,
                                contentColor = TealDark
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("history_edit_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "পুনরায় সম্পাদনা করুন",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "সম্পাদনা",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiffValueColumn(
    label: String,
    value: String,
    isEmpty: Boolean,
    valueColor: Color,
    strikeThrough: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = SlateMuted
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = if (isEmpty) FontWeight.Normal else FontWeight.SemiBold,
            color = if (isEmpty) SlateMuted else valueColor,
            textDecoration = if (strikeThrough) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

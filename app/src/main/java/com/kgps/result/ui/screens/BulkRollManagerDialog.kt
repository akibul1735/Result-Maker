@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.kgps.result.RollAssignmentPlanner
import com.kgps.result.RollChangeDraftRow
import com.kgps.result.RollChangeStatus
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.StudentSyncMeta
import com.kgps.result.fromBn
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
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
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
fun BulkRollManagerDialog(
    initialClass: Int,
    allStudents: List<Student>,
    visibleClasses: List<Int>,
    settings: Settings,
    syncMeta: Map<String, StudentSyncMeta>,
    requireFingerprintConfirmation: Boolean = false,
    onDismiss: () -> Unit,
    onSavePlan: (List<RollChangeDraftRow>, () -> Unit) -> Unit
) {
    val ctx = LocalContext.current
    val classOptions = remember(visibleClasses, settings.customClasses) {
        visibleClasses.ifEmpty { activeClassIds(settings) }
    }
    var selectedCls by remember(classOptions, initialClass) {
        mutableIntStateOf(
            if (initialClass in classOptions) initialClass else (classOptions.firstOrNull() ?: 1)
        )
    }
    // false = source class list (decide promotion/repeater/transferred/hold), true = next target roll order preview
    var showTargetOrderPreview by remember { mutableStateOf(false) }

    val initialRows = remember(allStudents, settings, syncMeta) {
        RollAssignmentPlanner.buildInitialDraftRows(
            allStudents = allStudents,
            settings = settings,
            syncMeta = syncMeta
        )
    }
    var draftRows by remember(initialRows) { mutableStateOf(initialRows) }
    var editingStudentId by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var fingerprintError by remember { mutableStateOf<String?>(null) }

    val updateRow: (String, (RollChangeDraftRow) -> RollChangeDraftRow) -> Unit = { studentId, transform ->
        val next = draftRows.map { row ->
            if (row.student.id == studentId) transform(row) else row
        }
        draftRows = RollAssignmentPlanner.recomputeSuggestedRolls(next, clearManualOverrides = false)
    }

    val duplicateByTarget = remember(draftRows) {
        RollAssignmentPlanner.findTargetClassDuplicateRolls(draftRows)
    }
    val hasAnyDuplicates = duplicateByTarget.isNotEmpty()
    val changedCount = remember(draftRows) { draftRows.count { it.isModified } }

    val classRowsSource = remember(draftRows, selectedCls) {
        draftRows.filter { it.sourceCls == selectedCls }
            .sortedWith(
                compareBy<RollChangeDraftRow>(
                    { it.student.roll <= 0 },
                    { if (it.student.roll > 0) it.student.roll else Int.MAX_VALUE },
                    { it.student.name.trim() }
                )
            )
    }
    val classRowsTargetPreview = remember(draftRows, selectedCls) {
        val active = draftRows.filter { it.status.assignsNewActiveRoll && it.targetCls == selectedCls }
        val sortedActive = RollAssignmentPlanner.sortTargetClassCohort(active)
        val heldHere = draftRows.filter { !it.status.assignsNewActiveRoll && it.sourceCls == selectedCls }
            .sortedBy { it.student.roll.takeIf { r -> r > 0 } ?: Int.MAX_VALUE }
        sortedActive + heldHere
    }
    val displayedRows = if (showTargetOrderPreview) classRowsTargetPreview else classRowsSource

    val promotedCnt = classRowsSource.count { it.status == RollChangeStatus.PROMOTED }
    val repeaterCnt = classRowsSource.count { it.status == RollChangeStatus.REPEATER }
    val newCnt = classRowsSource.count { it.status == RollChangeStatus.NEW }
    val holdCnt = classRowsSource.count { it.status == RollChangeStatus.HOLD }
    val transferredCnt = classRowsSource.count { it.status == RollChangeStatus.TRANSFERRED }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 680.dp)
                .heightIn(max = 760.dp)
                .imePadding()
                .testTag("bulk_roll_manager_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, SlateOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = TealSoft, shape = RoundedCornerShape(10.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.FormatListNumbered,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "রোল পরিবর্তন ও শ্রেণি বিন্যাস",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${classNameBn(selectedCls, settings)}: প্রমোশন ${bn(promotedCnt.toString())} · রিপিটার ${bn(repeaterCnt.toString())} · নতুন ${bn(newCnt.toString())} · অন্যত্র ${bn(transferredCnt.toString())} · Hold ${bn(holdCnt.toString())}",
                            fontSize = 10.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { if (!saving) onDismiss() },
                        modifier = Modifier.testTag("roll_manager_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                // Rule Note Banner (clear, concise, non-deletable guarantee)
                Surface(
                    color = SkySoft.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = SkyInfo,
                            modifier = Modifier.padding(top = 1.dp).size(15.dp)
                        )
                        Text(
                            text = "ক্রম: ১) প্রমোশন (ফাইনাল মেধাক্রম) → ২) রিপিটার (প্রমোশনকৃতদের পরে সিরিয়াল) → ৩) নতুন ভর্তি (ভর্তির তারিখ/সময়: আগে আসলে আগে)। কোনো রোল ডিলিট হবে না — সব তথ্য এডিটযোগ্য।",
                            fontSize = 10.5.sp,
                            lineHeight = 14.5.sp,
                            color = SlateText
                        )
                    }
                }

                // Class Selector Row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(classOptions, key = { "roll_cls_$it" }) { c ->
                        val count = draftRows.count { it.sourceCls == c }
                        val selected = selectedCls == c
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCls = c },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("roll_cls_chip_$c"),
                            label = {
                                Text(
                                    text = "${classShortBn(c, settings)} (${bn(count.toString())})",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }

                // View Mode Toggle + Rule Auto-Sort Action Bar (NO A-Z button, NO Delete button)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !showTargetOrderPreview,
                        onClick = { showTargetOrderPreview = false },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(!showTargetOrderPreview),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("roll_view_source_chip"),
                        label = { Text("বর্তমান শ্রেণি", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = showTargetOrderPreview,
                        onClick = { showTargetOrderPreview = true },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(showTargetOrderPreview),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("roll_view_target_chip"),
                        label = { Text("নতুন রোলের ক্রম", fontSize = 11.sp) }
                    )
                    OutlinedButton(
                        onClick = {
                            draftRows = RollAssignmentPlanner.recomputeSuggestedRolls(
                                rows = draftRows,
                                clearManualOverrides = true
                            )
                        },
                        enabled = !saving && draftRows.isNotEmpty(),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("roll_auto_rule_btn")
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "নিয়ম অনুযায়ী সাজান",
                            fontSize = 11.sp,
                            color = TealDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (changedCount > 0) {
                        TextButton(
                            onClick = { draftRows = initialRows },
                            enabled = !saving,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("roll_reset_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = AmberNotice,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("আগের অবস্থায়", fontSize = 11.sp, color = AmberNotice)
                        }
                    }
                }

                // Duplicate Roll Alert (per target class)
                if (hasAnyDuplicates) {
                    val dupSummary = duplicateByTarget.entries.joinToString(" | ") { (clsId, dupMap) ->
                        val rolls = dupMap.keys.sorted().joinToString(", ") { bn(it.toString()) }
                        "${classNameBn(clsId, settings)}: $rolls"
                    }
                    Surface(
                        color = RoseBg,
                        border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = RoseDanger,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "ডুপ্লিকেট রোল ($dupSummary) — একই শ্রেণিতে দুজনের রোল এক রাখা যাবে না।",
                                fontSize = 11.sp,
                                color = RoseDanger,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Student List
                if (displayedRows.isEmpty()) {
                    Surface(
                        color = SlateBg,
                        border = BorderStroke(1.dp, SlateOutline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${classNameBn(selectedCls, settings)} শ্রেণিতে কোনো শিক্ষার্থী নেই",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Text(
                                text = "অন্য শ্রেণি বাছুন অথবা 'নতুন রোলের ক্রম' ট্যাব দেখুন।",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 390.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(displayedRows, key = { it.student.id }) { row ->
                            val isDup = row.status.assignsNewActiveRoll &&
                                row.targetCls != null &&
                                row.effectiveRoll > 0 &&
                                (duplicateByTarget[row.targetCls]?.containsKey(row.effectiveRoll) == true)

                            RollChangeStudentCard(
                                row = row,
                                settings = settings,
                                isDuplicate = isDup,
                                saving = saving,
                                onSelectStatus = { nextStatus ->
                                    updateRow(row.student.id) { cur ->
                                        cur.copy(
                                            status = nextStatus,
                                            targetCls = RollAssignmentPlanner.defaultTargetClassForStatus(
                                                cur.sourceCls,
                                                nextStatus,
                                                settings
                                            ),
                                            manualRollOverride = null
                                        )
                                    }
                                },
                                onManualRollChange = { newRoll ->
                                    updateRow(row.student.id) { cur ->
                                        cur.copy(manualRollOverride = newRoll)
                                    }
                                },
                                onOpenEdit = { editingStudentId = row.student.id }
                            )
                        }
                    }
                }

                if (requireFingerprintConfirmation) {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = AmberNotice,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "প্রমোশন-পরবর্তী রোল পরিবর্তনে সংরক্ষণের সময় ফিঙ্গারপ্রিন্ট যাচাই লাগবে।",
                                fontSize = 10.5.sp,
                                color = AmberNotice,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                fingerprintError?.let { err ->
                    Text(
                        text = err,
                        fontSize = 11.sp,
                        color = RoseDanger,
                        fontWeight = FontWeight.Medium
                    )
                }

                HorizontalDivider(color = SlateOutline)

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (changedCount > 0) {
                            "${bn(changedCount.toString())} জনের তথ্য পরিবর্তিত"
                        } else {
                            "কোনো পরিবর্তন নেই"
                        },
                        fontSize = 11.5.sp,
                        color = if (changedCount > 0) TealDark else SlateMuted,
                        fontWeight = if (changedCount > 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !saving,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("বাতিল", fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = {
                                if (changedCount > 0 && !hasAnyDuplicates && !saving) {
                                    val doCommit = {
                                        saving = true
                                        onSavePlan(draftRows) {
                                            saving = false
                                            onDismiss()
                                        }
                                    }
                                    if (!requireFingerprintConfirmation) {
                                        doCommit()
                                    } else {
                                        fingerprintError = null
                                        val avail = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
                                        val hasFallback = BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)
                                        if (avail != BiometricAvailability.READY && !hasFallback) {
                                            doCommit()
                                        } else {
                                            val useFallback = avail != BiometricAvailability.READY && hasFallback
                                            BiometricResetAuthenticator.authenticateWithFingerprint(
                                                context = ctx,
                                                titleBn = "রোল পরিবর্তন নিশ্চিত করুন",
                                                subtitleBn = "রোল ও শ্রেণি বিন্যাস আপডেট",
                                                warningDescriptionBn = "প্রমোশনকৃত শ্রেণির রোল পরিবর্তন করতে ফিঙ্গারপ্রিন্ট দিয়ে নিশ্চিত করুন।",
                                                useDeviceCredentialFallback = useFallback
                                            ) { res ->
                                                when (res) {
                                                    BiometricVerificationResult.Verified -> doCommit()
                                                    BiometricVerificationResult.Cancelled -> {
                                                        fingerprintError = "ফিঙ্গারপ্রিন্ট বাতিল করা হয়েছে — রোল সংরক্ষণ হয়নি।"
                                                    }
                                                    is BiometricVerificationResult.FailedAttempt -> fingerprintError = res.messageBn
                                                    is BiometricVerificationResult.Error -> fingerprintError = res.messageBn
                                                    is BiometricVerificationResult.Unavailable -> fingerprintError = res.messageBn
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = changedCount > 0 && !hasAnyDuplicates && !saving,
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("roll_manager_save_btn")
                        ) {
                            if (saving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            } else if (requireFingerprintConfirmation) {
                                Icon(
                                    Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(
                                text = if (changedCount > 0) "সংরক্ষণ (${bn(changedCount.toString())})" else "সংরক্ষণ",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    editingStudentId?.let { editId ->
        val targetRow = draftRows.firstOrNull { it.student.id == editId }
        if (targetRow != null) {
            RollChangeStudentEditDialog(
                row = targetRow,
                settings = settings,
                onDismiss = { editingStudentId = null },
                onApply = { nextStatus, nextTargetCls, manualRoll, serial, admDate, note ->
                    updateRow(editId) { cur ->
                        val nextAdmMillis = RollAssignmentPlanner.parseAdmissionSortMillis(
                            student = cur.student,
                            syncMeta = syncMeta[cur.student.id],
                            explicitDateOverride = admDate
                        )
                        cur.copy(
                            status = nextStatus,
                            targetCls = nextTargetCls,
                            manualRollOverride = manualRoll,
                            repeaterSerial = serial,
                            admissionDate = admDate,
                            admissionSortMillis = nextAdmMillis,
                            note = note
                        )
                    }
                    editingStudentId = null
                }
            )
        } else {
            editingStudentId = null
        }
    }
}

@Composable
private fun RollChangeStudentCard(
    row: RollChangeDraftRow,
    settings: Settings,
    isDuplicate: Boolean,
    saving: Boolean,
    onSelectStatus: (RollChangeStatus) -> Unit,
    onManualRollChange: (Int?) -> Unit,
    onOpenEdit: () -> Unit
) {
    val (statusBg, statusFg) = when (row.status) {
        RollChangeStatus.PROMOTED -> EmeraldSoft to EmeraldGrade
        RollChangeStatus.REPEATER -> AmberBg to AmberNotice
        RollChangeStatus.NEW -> SkySoft to SkyInfo
        RollChangeStatus.TRANSFERRED -> IndigoSoft to IndigoOffice
        RollChangeStatus.HOLD -> RoseBg to RoseDanger
    }

    val cardBg = when {
        isDuplicate -> RoseBg
        row.isModified -> TealSoft.copy(alpha = 0.42f)
        else -> SlateBg
    }
    val cardBorder = when {
        isDuplicate -> RoseDanger.copy(alpha = 0.65f)
        row.isModified -> TealPrimary.copy(alpha = 0.55f)
        else -> SlateOutline
    }

    val noteText = remember(row, settings) {
        RollAssignmentPlanner.buildShortRuleNoteBn(row, settings)
    }

    var localRollText by remember(row.student.id, row.effectiveRoll, row.status) {
        mutableStateOf(
            if (row.status.assignsNewActiveRoll && row.targetCls != null && row.targetCls > 0 && row.effectiveRoll > 0) {
                row.effectiveRoll.toString()
            } else {
                ""
            }
        )
    }

    Surface(
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roll_student_card_${row.student.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top Row: Student Identity (Left) + New Roll & Edit Button (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = row.student.name.ifBlank { "(নাম নেই)" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, SlateOutline),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            val srcLabel = if (row.sourceCls > 0) classShortBn(row.sourceCls, settings) else "—"
                            val oldRoll = if (row.student.roll > 0) bn(row.student.roll.toString()) else "রোলহীন"
                            Text(
                                text = "$srcLabel · আগে: $oldRoll",
                                fontSize = 9.5.sp,
                                color = SlateMuted,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = row.status.labelBn,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                        if (row.finalMeritRank > 0) {
                            Surface(
                                color = TealContainer,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = "মেধা: ${bn(row.finalMeritRank.toString())}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                }

                // Right side: New Roll box (no clear/delete button!) + Edit button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (row.status.assignsNewActiveRoll && row.targetCls != null && row.targetCls > 0) {
                        OutlinedTextField(
                            value = localRollText,
                            onValueChange = { raw ->
                                val digits = fromBn(raw).filter { it.isDigit() }.take(4)
                                localRollText = digits
                                val parsed = digits.toIntOrNull()?.takeIf { it > 0 }
                                onManualRollChange(parsed)
                            },
                            singleLine = true,
                            enabled = !saving,
                            isError = isDuplicate,
                            label = { Text("নতুন রোল", fontSize = 9.5.sp, maxLines = 1) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(84.dp)
                                .testTag("roll_input_${row.student.id}"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, SlateOutline),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (row.student.roll > 0) "সংরক্ষিত\nরোল ${bn(row.student.roll.toString())}" else "তথ্য\nসংরক্ষিত",
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                color = SlateMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenEdit,
                        enabled = !saving,
                        modifier = Modifier.testTag("roll_edit_btn_${row.student.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "তথ্য এডিট করুন",
                            tint = TealDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quick Status Decision Row (প্রমোশন / রিপিটার / অন্যত্র / Hold, plus নতুন when applicable)
            val quickStatuses = remember(row.status) {
                buildList {
                    add(RollChangeStatus.PROMOTED)
                    add(RollChangeStatus.REPEATER)
                    if (row.status == RollChangeStatus.NEW || row.student.roll <= 0) {
                        add(RollChangeStatus.NEW)
                    }
                    add(RollChangeStatus.TRANSFERRED)
                    add(RollChangeStatus.HOLD)
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickStatuses.forEach { stOption ->
                    val selected = row.status == stOption
                    val (bg, fg) = when (stOption) {
                        RollChangeStatus.PROMOTED -> EmeraldSoft to EmeraldGrade
                        RollChangeStatus.REPEATER -> AmberBg to AmberNotice
                        RollChangeStatus.NEW -> SkySoft to SkyInfo
                        RollChangeStatus.TRANSFERRED -> IndigoSoft to IndigoOffice
                        RollChangeStatus.HOLD -> RoseBg to RoseDanger
                    }
                    Surface(
                        color = if (selected) bg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 0.9.dp,
                            color = if (selected) fg.copy(alpha = 0.75f) else SlateOutline
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(enabled = !saving) { onSelectStatus(stOption) }
                            .testTag("roll_status_${row.student.id}_${stOption.code}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stOption.shortBn,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) fg else SlateText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Short helper note explaining why this roll/status applies
            Text(
                text = if (isDuplicate) {
                    "রোল ${bn(row.effectiveRoll.toString())} ডুপ্লিকেট হয়েছে — অন্য রোল দিন"
                } else {
                    noteText
                },
                fontSize = 10.5.sp,
                color = if (isDuplicate) RoseDanger else SlateMuted,
                fontWeight = if (isDuplicate) FontWeight.SemiBold else FontWeight.Normal,
                lineHeight = 14.sp
            )
        }
    }
}

@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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

@Composable
fun BulkRollManagerDialog(
    initialClass: Int,
    allStudents: List<Student>,
    visibleClasses: List<Int>,
    settings: Settings,
    syncMeta: Map<String, StudentSyncMeta>,
    requireFingerprintConfirmation: Boolean = false,
    onDismiss: () -> Unit,
    onSavePlan: (List<RollChangeDraftRow>, () -> Unit) -> Unit,
    onSaveSingleRow: (RollChangeDraftRow, (Boolean) -> Unit) -> Unit = { _, done -> done(false) }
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
    var showTargetOrderPreview by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<RollChangeStatus?>(null) }
    var showFullRuleNote by remember { mutableStateOf(false) }

    // Freeze initial snapshot for the dialog session so saving one student never wipes unsaved edits on others
    val initialRows = remember {
        RollAssignmentPlanner.buildInitialDraftRows(
            allStudents = allStudents,
            settings = settings,
            syncMeta = syncMeta
        )
    }
    var draftRows by remember { mutableStateOf(initialRows) }
    var savedStudentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var savingStudentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editingStudentId by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var fingerprintError by remember { mutableStateOf<String?>(null) }

    val updateRow: (String, (RollChangeDraftRow) -> RollChangeDraftRow) -> Unit = { studentId, transform ->
        savedStudentIds = savedStudentIds - studentId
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
    val baseRows = if (showTargetOrderPreview) classRowsTargetPreview else classRowsSource
    val displayedRows = remember(baseRows, statusFilter) {
        if (statusFilter == null) baseRows else baseRows.filter { it.status == statusFilter }
    }

    val runWithOptionalFingerprint: (String, () -> Unit) -> Unit = { subtitle, action ->
        if (!requireFingerprintConfirmation) {
            action()
        } else {
            fingerprintError = null
            val avail = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
            val hasFallback = BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)
            if (avail != BiometricAvailability.READY && !hasFallback) {
                action()
            } else {
                val useFallback = avail != BiometricAvailability.READY && hasFallback
                BiometricResetAuthenticator.authenticateWithFingerprint(
                    context = ctx,
                    titleBn = "রোল পরিবর্তন নিশ্চিত করুন",
                    subtitleBn = subtitle,
                    warningDescriptionBn = "প্রমোশনকৃত শ্রেণির রোল পরিবর্তন করতে ফিঙ্গারপ্রিন্ট দিয়ে নিশ্চিত করুন।",
                    useDeviceCredentialFallback = useFallback
                ) { res ->
                    when (res) {
                        BiometricVerificationResult.Verified -> action()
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

    val saveSingleStudentRow: (RollChangeDraftRow) -> Unit = { row ->
        val isDup = row.status.assignsNewActiveRoll &&
            row.targetCls != null &&
            row.effectiveRoll > 0 &&
            (duplicateByTarget[row.targetCls]?.containsKey(row.effectiveRoll) == true)
        if (isDup) {
            fingerprintError = "রোল ${bn(row.effectiveRoll.toString())} ডুপ্লিকেট — আগে ঠিক করুন।"
        } else if (row.student.id !in savingStudentIds && !saving) {
            runWithOptionalFingerprint("${row.student.name.ifBlank { "শিক্ষার্থী" }}-এর রোল সংরক্ষণ") {
                savingStudentIds = savingStudentIds + row.student.id
                onSaveSingleRow(row) { success ->
                    savingStudentIds = savingStudentIds - row.student.id
                    if (success) {
                        val appliedCls = if (row.status.assignsNewActiveRoll && row.targetCls != null && row.targetCls > 0) {
                            row.targetCls
                        } else {
                            row.student.cls
                        }
                        val appliedRoll = if (row.status.assignsNewActiveRoll && row.targetCls != null && row.targetCls > 0 && row.effectiveRoll > 0) {
                            row.effectiveRoll
                        } else {
                            row.student.roll
                        }
                        draftRows = draftRows.map { cur ->
                            if (cur.student.id != row.student.id) {
                                cur
                            } else {
                                val updatedSt = cur.student.copy(cls = appliedCls, roll = appliedRoll)
                                cur.copy(
                                    student = updatedSt,
                                    initialStatus = cur.status,
                                    initialTargetCls = cur.targetCls,
                                    initialNote = cur.note,
                                    initialAdmissionDate = cur.admissionDate
                                )
                            }
                        }
                        savedStudentIds = savedStudentIds + row.student.id
                        fingerprintError = null
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!saving && savingStudentIds.isEmpty()) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .testTag("bulk_roll_manager_dialog"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, SlateOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Compact Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(color = TealSoft, shape = RoundedCornerShape(8.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.FormatListNumbered,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "রোল পরিবর্তন ও শ্রেণি বিন্যাস",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${classNameBn(selectedCls, settings)} · দেখানো হচ্ছে ${bn(displayedRows.size.toString())}/${bn(baseRows.size.toString())} জন · সেভড ${bn(savedStudentIds.size.toString())}",
                                fontSize = 10.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { if (!saving && savingStudentIds.isEmpty()) onDismiss() },
                            modifier = Modifier.testTag("roll_manager_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Ultra-compact expandable Rule Note Strip
                    Surface(
                        color = SkySoft.copy(alpha = 0.65f),
                        border = BorderStroke(0.8.dp, SkyInfo.copy(alpha = 0.28f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFullRuleNote = !showFullRuleNote }
                            .testTag("roll_rule_note_toggle")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = SkyInfo, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "ক্রম: প্রমোশন (মেধা) → রিপিটার (সিরিয়াল) → নতুন (তারিখ) · টিক মার্কে সাথে সাথে সেভ",
                                    fontSize = 9.8.sp,
                                    color = SlateText,
                                    maxLines = if (showFullRuleNote) 3 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            AnimatedVisibility(visible = showFullRuleNote) {
                                Text(
                                    text = "১) প্রমোশনকৃতরা ফাইনাল মেধাক্রম অনুযায়ী, ২) রিপিটাররা তাদের পরে সিরিয়াল অনুযায়ী, ৩) নতুন ভর্তি শিক্ষার্থীরা ভর্তির তারিখ/সময় অনুযায়ী (আগে আসলে আগে) রোল পাবে। কোনো রোল ডিলিট হবে না।",
                                    fontSize = 9.5.sp,
                                    lineHeight = 13.sp,
                                    color = SlateMuted,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }

                    // Row 1: Compact Class Tabs
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(classOptions, key = { "roll_cls_$it" }) { c ->
                            val count = draftRows.count {
                                if (showTargetOrderPreview) {
                                    (it.status.assignsNewActiveRoll && it.targetCls == c) ||
                                        (!it.status.assignsNewActiveRoll && it.sourceCls == c)
                                } else {
                                    it.sourceCls == c
                                }
                            }
                            val selected = selectedCls == c
                            CompactPillChip(
                                label = "${classShortBn(c, settings)} (${bn(count.toString())})",
                                selected = selected,
                                activeBg = TealContainer,
                                activeFg = TealDark,
                                testTag = "roll_cls_chip_$c",
                                onClick = { selectedCls = c }
                            )
                        }
                    }

                    // Row 2: Status Filter Chips (সব / প্রমোশন / রিপিটার / নতুন / অন্যত্র / Hold)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "filter_all") {
                            CompactPillChip(
                                label = "সব (${bn(baseRows.size.toString())})",
                                selected = statusFilter == null,
                                activeBg = TealSoft,
                                activeFg = TealDark,
                                testTag = "roll_status_filter_all",
                                onClick = { statusFilter = null }
                            )
                        }
                        items(RollChangeStatus.entries, key = { "filter_${it.code}" }) { st ->
                            val cnt = baseRows.count { it.status == st }
                            val (bg, fg) = rollStatusColors(st)
                            CompactPillChip(
                                label = "${st.shortBn} (${bn(cnt.toString())})",
                                selected = statusFilter == st,
                                activeBg = bg,
                                activeFg = fg,
                                testTag = "roll_status_filter_${st.code}",
                                onClick = { statusFilter = if (statusFilter == st) null else st }
                            )
                        }
                    }

                    // Row 3: View Toggle + Rule Auto-Sort + Reset (single compact row)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "view_source") {
                            CompactPillChip(
                                label = "বর্তমান শ্রেণি",
                                selected = !showTargetOrderPreview,
                                activeBg = IndigoSoft,
                                activeFg = IndigoOffice,
                                testTag = "roll_view_source_chip",
                                onClick = { showTargetOrderPreview = false }
                            )
                        }
                        item(key = "view_target") {
                            CompactPillChip(
                                label = "নতুন রোলের ক্রম",
                                selected = showTargetOrderPreview,
                                activeBg = IndigoSoft,
                                activeFg = IndigoOffice,
                                testTag = "roll_view_target_chip",
                                onClick = { showTargetOrderPreview = true }
                            )
                        }
                        item(key = "auto_rule") {
                            Surface(
                                color = TealSoft.copy(alpha = 0.7f),
                                border = BorderStroke(0.9.dp, TealPrimary.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = !saving && draftRows.isNotEmpty()) {
                                        savedStudentIds = emptySet()
                                        draftRows = RollAssignmentPlanner.recomputeSuggestedRolls(
                                            rows = draftRows,
                                            clearManualOverrides = true
                                        )
                                    }
                                    .testTag("roll_auto_rule_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(13.dp))
                                    Text("নিয়ম অনুযায়ী সাজান", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                }
                            }
                        }
                        if (changedCount > 0) {
                            item(key = "reset") {
                                Surface(
                                    color = AmberBg,
                                    border = BorderStroke(0.9.dp, AmberBorder),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(enabled = !saving) {
                                            savedStudentIds = emptySet()
                                            draftRows = initialRows
                                        }
                                        .testTag("roll_reset_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(13.dp))
                                        Text("রিসেট", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = AmberNotice)
                                    }
                                }
                            }
                        }
                    }

                    if (hasAnyDuplicates) {
                        val dupSummary = duplicateByTarget.entries.joinToString(" | ") { (clsId, dupMap) ->
                            val rolls = dupMap.keys.sorted().joinToString(", ") { bn(it.toString()) }
                            "${classNameBn(clsId, settings)}: $rolls"
                        }
                        Surface(
                            color = RoseBg,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "ডুপ্লিকেট রোল ($dupSummary) — একই শ্রেণিতে দুজনের রোল এক হতে পারবে না।",
                                    fontSize = 10.5.sp,
                                    color = RoseDanger,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))

                    // Full-Height Student List
                    if (displayedRows.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (statusFilter != null) {
                                        "${classNameBn(selectedCls, settings)} শ্রেণিতে '${statusFilter!!.labelBn}' তালিকায় কেউ নেই"
                                    } else {
                                        "${classNameBn(selectedCls, settings)} শ্রেণিতে কোনো শিক্ষার্থী নেই"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateText
                                )
                                if (statusFilter != null) {
                                    TextButton(onClick = { statusFilter = null }) {
                                        Text("সব শিক্ষার্থী দেখান", fontSize = 11.5.sp, color = TealPrimary)
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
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
                                    isSaved = row.student.id in savedStudentIds && !row.isModified,
                                    isRowSaving = row.student.id in savingStudentIds,
                                    savingAll = saving,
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
                                    onOpenEdit = { editingStudentId = row.student.id },
                                    onTickSave = { saveSingleStudentRow(row) }
                                )
                            }
                        }
                    }

                    if (requireFingerprintConfirmation) {
                        Surface(
                            color = AmberBg,
                            border = BorderStroke(0.8.dp, AmberBorder),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "প্রমোশন-পরবর্তী রোল সংরক্ষণে ফিঙ্গারপ্রিন্ট যাচাই লাগবে।",
                                    fontSize = 10.sp,
                                    color = AmberNotice
                                )
                            }
                        }
                    }
                    fingerprintError?.let { err ->
                        Text(text = err, fontSize = 10.5.sp, color = RoseDanger, fontWeight = FontWeight.Medium)
                    }

                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f))

                    // Slim Sticky Footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (changedCount > 0) {
                                "${bn(changedCount.toString())} জন অসংরক্ষিত"
                            } else {
                                "সব তথ্য সংরক্ষিত"
                            },
                            fontSize = 11.sp,
                            color = if (changedCount > 0) TealDark else EmeraldGrade,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onDismiss,
                                enabled = !saving && savingStudentIds.isEmpty(),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("বন্ধ", fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    if (changedCount > 0 && !hasAnyDuplicates && !saving) {
                                        runWithOptionalFingerprint("সকল রোল ও শ্রেণি বিন্যাস সংরক্ষণ") {
                                            saving = true
                                            onSavePlan(draftRows) {
                                                saving = false
                                                onDismiss()
                                            }
                                        }
                                    }
                                },
                                enabled = changedCount > 0 && !hasAnyDuplicates && !saving && savingStudentIds.isEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("roll_manager_save_btn")
                            ) {
                                if (saving) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                } else if (requireFingerprintConfirmation) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (changedCount > 0) "সব সংরক্ষণ (${bn(changedCount.toString())})" else "সংরক্ষিত",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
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

private fun rollStatusColors(status: RollChangeStatus): Pair<Color, Color> = when (status) {
    RollChangeStatus.PROMOTED -> EmeraldSoft to EmeraldGrade
    RollChangeStatus.REPEATER -> AmberBg to AmberNotice
    RollChangeStatus.NEW -> SkySoft to SkyInfo
    RollChangeStatus.TRANSFERRED -> IndigoSoft to IndigoOffice
    RollChangeStatus.HOLD -> RoseBg to RoseDanger
}

@Composable
private fun CompactPillChip(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) activeBg else SlateBg,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 0.8.dp,
            color = if (selected) activeFg.copy(alpha = 0.72f) else SlateOutline
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeFg else SlateText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun RollChangeStudentCard(
    row: RollChangeDraftRow,
    settings: Settings,
    isDuplicate: Boolean,
    isSaved: Boolean,
    isRowSaving: Boolean,
    savingAll: Boolean,
    onSelectStatus: (RollChangeStatus) -> Unit,
    onManualRollChange: (Int?) -> Unit,
    onOpenEdit: () -> Unit,
    onTickSave: () -> Unit
) {
    val (statusBg, statusFg) = rollStatusColors(row.status)
    val cardBg = when {
        isDuplicate -> RoseBg
        isSaved -> EmeraldSoft.copy(alpha = 0.35f)
        row.isModified -> TealSoft.copy(alpha = 0.38f)
        else -> SlateBg
    }
    val cardBorder = when {
        isDuplicate -> RoseDanger.copy(alpha = 0.65f)
        isSaved -> EmeraldGrade.copy(alpha = 0.5f)
        row.isModified -> TealPrimary.copy(alpha = 0.52f)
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
    val targetClsLabel = when {
        !row.status.assignsNewActiveRoll -> if (row.sourceCls > 0) "${classShortBn(row.sourceCls, settings)} (স্থির)" else "স্থির"
        row.targetCls == null && row.status == RollChangeStatus.PROMOTED && row.sourceCls == 5 -> "প্রাক্তন"
        row.targetCls != null && row.targetCls > 0 -> "${classShortBn(row.targetCls, settings)} শ্রেণি"
        else -> "অনির্ধারিত"
    }

    Surface(
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roll_student_card_${row.student.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Top Row: Student info (Left) | Target Class directly ABOVE New Roll (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = row.student.name.ifBlank { "(নাম নেই)" },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val srcLabel = if (row.sourceCls > 0) classShortBn(row.sourceCls, settings) else "—"
                        val oldRoll = if (row.student.roll > 0) bn(row.student.roll.toString()) else "রোলহীন"
                        Text(
                            text = "$srcLabel · আগে: $oldRoll",
                            fontSize = 9.5.sp,
                            color = SlateMuted
                        )
                        Surface(color = statusBg, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = row.status.shortBn,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        if (row.finalMeritRank > 0) {
                            Surface(color = TealContainer, shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "মেধা ${bn(row.finalMeritRank.toString())}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isDuplicate) {
                            "রোল ${bn(row.effectiveRoll.toString())} ডুপ্লিকেট!"
                        } else {
                            noteText
                        },
                        fontSize = 9.6.sp,
                        lineHeight = 12.5.sp,
                        color = if (isDuplicate) RoseDanger else SlateMuted,
                        fontWeight = if (isDuplicate) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right Top: Target Class label RIGHT ABOVE New Roll box
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        color = if (row.status.assignsNewActiveRoll) IndigoSoft else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            0.7.dp,
                            if (row.status.assignsNewActiveRoll) IndigoOffice.copy(alpha = 0.4f) else SlateOutline
                        ),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .clickable(enabled = !savingAll && !isRowSaving) { onOpenEdit() }
                            .testTag("roll_target_class_badge_${row.student.id}")
                    ) {
                        Text(
                            text = targetClsLabel,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (row.status.assignsNewActiveRoll) IndigoOffice else SlateMuted,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                    if (row.status.assignsNewActiveRoll && row.targetCls != null && row.targetCls > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isDuplicate) RoseDanger else TealPrimary.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.width(66.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "নতুন রোল",
                                    fontSize = 8.sp,
                                    color = SlateMuted,
                                    lineHeight = 9.sp
                                )
                                BasicTextField(
                                    value = localRollText,
                                    onValueChange = { raw ->
                                        val digits = fromBn(raw).filter { it.isDigit() }.take(4)
                                        localRollText = digits
                                        onManualRollChange(digits.toIntOrNull()?.takeIf { it > 0 })
                                    },
                                    singleLine = true,
                                    enabled = !savingAll && !isRowSaving,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TextStyle(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDuplicate) RoseDanger else SlateText,
                                        textAlign = TextAlign.Center
                                    ),
                                    cursorBrush = SolidColor(TealPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("roll_input_${row.student.id}")
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, SlateOutline),
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.width(66.dp)
                        ) {
                            Text(
                                text = if (row.student.roll > 0) "রোল ${bn(row.student.roll.toString())}" else "—",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Row: Quick Status Chips (Left) | Edit + Tick Save Button (Bottom-Right corner!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    quickStatuses.forEach { stOption ->
                        val selected = row.status == stOption
                        val (bg, fg) = rollStatusColors(stOption)
                        Surface(
                            color = if (selected) bg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.2.dp else 0.7.dp,
                                color = if (selected) fg.copy(alpha = 0.75f) else SlateOutline
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = !savingAll && !isRowSaving) { onSelectStatus(stOption) }
                                .testTag("roll_status_${row.student.id}_${stOption.code}")
                        ) {
                            Text(
                                text = stOption.shortBn,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) fg else SlateText,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Edit button
                IconButton(
                    onClick = onOpenEdit,
                    enabled = !savingAll && !isRowSaving,
                    modifier = Modifier.testTag("roll_edit_btn_${row.student.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "তথ্য এডিট করুন",
                        tint = TealDark,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Bottom-Right Tick Mark Save Button (instant per-student save!)
                Surface(
                    color = when {
                        isSaved -> EmeraldSoft
                        isDuplicate -> RoseBg
                        else -> TealPrimary
                    },
                    shape = CircleShape,
                    border = if (isSaved) BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.5f)) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clickable(enabled = !savingAll && !isRowSaving && !isDuplicate) { onTickSave() }
                        .testTag("roll_tick_save_btn_${row.student.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isRowSaving -> CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            isSaved -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "সংরক্ষিত",
                                tint = EmeraldGrade,
                                modifier = Modifier.size(19.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "এই শিক্ষার্থীর রোল সংরক্ষণ করুন",
                                tint = if (isDuplicate) RoseDanger else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

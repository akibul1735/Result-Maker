package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AcademicYearEngine
import com.kgps.result.PromotionDraftRow
import com.kgps.result.PromotionOutcome
import com.kgps.result.PromotionPresetMode
import com.kgps.result.RollOrderSequence
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.fmt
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicYearPromotionDialog(
    sourceYear: String,
    students: List<Student>,
    settings: Settings,
    onDismiss: () -> Unit,
    onCommitPromotion: (targetYear: String, draftRows: List<PromotionDraftRow>, rollSequence: RollOrderSequence) -> Unit
) {
    val ctx = LocalContext.current
    var targetYear by remember(sourceYear) {
        mutableStateOf(AcademicYearEngine.suggestNextAcademicYear(sourceYear))
    }
    var presetMode by remember { mutableStateOf(PromotionPresetMode.BY_RESULT) }
    var rollSequence by remember(settings.resultRules.rollOrderSequence) {
        mutableStateOf(settings.resultRules.rollOrderSequence)
    }
    var draftRows by remember(students, settings) {
        mutableStateOf(
            AcademicYearEngine.buildPromotionDraft(
                students = students,
                settings = settings,
                mode = PromotionPresetMode.BY_RESULT,
                rollOrderSequence = settings.resultRules.rollOrderSequence
            )
        )
    }
    var expandedClasses by remember {
        mutableStateOf(activeClassIds(settings).toSet())
    }
    var statusErrorMsg by remember { mutableStateOf<String?>(null) }

    val availableClasses = remember(settings, students) {
        (activeClassIds(settings) + students.map { it.cls }.filter { it > 0 }).distinct().sorted()
    }
    val rowsByClass = remember(draftRows) {
        draftRows.groupBy { it.sourceCls }
    }

    val promotedCount = remember(draftRows) { draftRows.count { it.selectedOutcome == PromotionOutcome.PROMOTED } }
    val repeaterCount = remember(draftRows) { draftRows.count { it.selectedOutcome == PromotionOutcome.REPEATER } }
    val alumniCount = remember(draftRows) { draftRows.count { it.selectedOutcome == PromotionOutcome.ALUMNI } }
    val transferredCount = remember(draftRows) { draftRows.count { it.selectedOutcome == PromotionOutcome.TRANSFERRED } }

    val isSameAsSource = remember(targetYear, sourceYear) {
        AcademicYearEngine.isSameYear(targetYear, sourceYear)
    }
    val canProceed = targetYear.trim().isNotBlank() && !isSameAsSource && draftRows.isNotEmpty()

    fun updateDraftOutcome(studentId: String, outcome: PromotionOutcome, targetCls: Int?) {
        val next = draftRows.map { row ->
            if (row.student.id == studentId) {
                row.copy(
                    selectedOutcome = outcome,
                    selectedTargetCls = if (outcome.isLeavingSchool) null else targetCls,
                    manualRollOverride = if (outcome.isLeavingSchool) null else row.manualRollOverride
                )
            } else row
        }
        draftRows = AcademicYearEngine.recomputePreviewRolls(next, rollSequence, settings)
    }

    fun updateDraftManualRoll(studentId: String, rawText: String) {
        val parsed = fromBn(rawText).filter { it.isDigit() }.toIntOrNull()?.takeIf { it > 0 }
        val next = draftRows.map { row ->
            if (row.student.id == studentId) row.copy(manualRollOverride = parsed) else row
        }
        draftRows = AcademicYearEngine.recomputePreviewRolls(next, rollSequence, settings)
    }

    fun handleExecuteWithFingerprint() {
        if (!canProceed) {
            statusErrorMsg = if (isSameAsSource) "নতুন শিক্ষাবর্ষ বর্তমান বছরের থেকে ভিন্ন হতে হবে" else "সঠিক শিক্ষাবর্ষ লিখুন"
            return
        }
        val availability = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
        val hasFallback = BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)
        if (availability != BiometricAvailability.READY && !hasFallback) {
            onCommitPromotion(targetYear.trim(), draftRows, rollSequence)
            return
        }
        val useFallback = availability != BiometricAvailability.READY && hasFallback
        BiometricResetAuthenticator.authenticateWithFingerprint(
            context = ctx,
            titleBn = "১-ক্লিক প্রমোশন নিশ্চিত করুন",
            subtitleBn = "${bn(sourceYear)} → ${bn(targetYear)}",
            warningDescriptionBn = "প্রমোশন সম্পন্ন হলে '${bn(sourceYear)}' আর্কাইভ হয়ে নতুন শিক্ষাবর্ষ '${bn(targetYear)}' চালু হবে।",
            useDeviceCredentialFallback = useFallback
        ) { res ->
            when (res) {
                BiometricVerificationResult.Verified -> {
                    statusErrorMsg = null
                    onCommitPromotion(targetYear.trim(), draftRows, rollSequence)
                }
                BiometricVerificationResult.Cancelled -> {
                    statusErrorMsg = "ফিঙ্গারপ্রিন্ট বাতিল হওয়ায় প্রমোশন সম্পন্ন হয়নি।"
                }
                is BiometricVerificationResult.FailedAttempt -> statusErrorMsg = res.messageBn
                is BiometricVerificationResult.Error -> statusErrorMsg = res.messageBn
                is BiometricVerificationResult.Unavailable -> statusErrorMsg = res.messageBn
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SlateBg,
            modifier = Modifier.fillMaxSize()
        ) {
            Scaffold(
                containerColor = SlateBg,
                topBar = {
                    Surface(
                        color = TealPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "১-ক্লিক প্রমোশন ও রোল বিন্যাস",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp
                                )
                                Text(
                                    text = "বর্তমান শিক্ষাবর্ষ: ${bn(sourceYear)} · প্রমোশন পরবর্তী রোল অটো-হিসাব",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("promo_wizard_close_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                            }
                        }
                    }
                },
                bottomBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            statusErrorMsg?.let { err ->
                                Text(
                                    text = err,
                                    fontSize = 11.5.sp,
                                    color = RoseDanger,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("বাতিল")
                                }
                                Button(
                                    onClick = ::handleExecuteWithFingerprint,
                                    enabled = canProceed,
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("promo_wizard_commit_btn")
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "ফিঙ্গারপ্রিন্ট দিয়ে ${bn(targetYear)} প্রমোশন সম্পন্ন করুন",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Configuration Card
                    item(key = "promo_config") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, TealContainer),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = targetYear,
                                    onValueChange = { targetYear = it },
                                    label = { Text("নতুন সক্রিয় শিক্ষাবর্ষ") },
                                    singleLine = true,
                                    isError = isSameAsSource || targetYear.isBlank(),
                                    supportingText = if (isSameAsSource) {
                                        { Text("বর্তমান শিক্ষাবর্ষ (${bn(sourceYear)}) থেকে ভিন্ন বছর দিন", color = RoseDanger) }
                                    } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("promo_wizard_target_year_input")
                                )

                                Text(
                                    text = "দ্রুত প্রিসেট (১-ক্লিক বাছাই):",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = SlateText
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = presetMode == PromotionPresetMode.BY_RESULT,
                                        onClick = {
                                            presetMode = PromotionPresetMode.BY_RESULT
                                            draftRows = AcademicYearEngine.applyPresetToDraft(
                                                rows = draftRows,
                                                settings = settings,
                                                mode = PromotionPresetMode.BY_RESULT,
                                                rollOrderSequence = rollSequence
                                            )
                                        },
                                        label = { Text("ফলাফল অনুযায়ী (পাস -> উত্তীর্ণ)", fontSize = 11.5.sp) },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(presetMode == PromotionPresetMode.BY_RESULT),
                                        modifier = Modifier.testTag("promo_preset_by_result")
                                    )
                                    FilterChip(
                                        selected = presetMode == PromotionPresetMode.PROMOTE_ALL,
                                        onClick = {
                                            presetMode = PromotionPresetMode.PROMOTE_ALL
                                            draftRows = AcademicYearEngine.applyPresetToDraft(
                                                rows = draftRows,
                                                settings = settings,
                                                mode = PromotionPresetMode.PROMOTE_ALL,
                                                rollOrderSequence = rollSequence
                                            )
                                        },
                                        label = { Text("সবাইকে উত্তীর্ণ করুন (৫ম -> প্রাক্তন)", fontSize = 11.5.sp) },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(presetMode == PromotionPresetMode.PROMOTE_ALL),
                                        modifier = Modifier.testTag("promo_preset_promote_all")
                                    )
                                }

                                Text(
                                    text = "নতুন রোল বিন্যাসের ক্রম:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = SlateText
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RollOrderSequence.entries.forEach { seq ->
                                        val selected = rollSequence == seq
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                rollSequence = seq
                                                draftRows = AcademicYearEngine.recomputePreviewRolls(draftRows, seq, settings)
                                            },
                                            label = { Text(seq.shortLabelBn, fontSize = 11.sp) },
                                            colors = appFilterChipColors(),
                                            border = appFilterChipBorder(selected),
                                            modifier = Modifier.testTag("promo_roll_seq_${seq.id}")
                                        )
                                    }
                                }
                                Text(
                                    text = rollSequence.descriptionBn,
                                    fontSize = 10.5.sp,
                                    color = SlateMuted
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PromoStatBadge("উত্তীর্ণ: ${bn(promotedCount.toString())}", EmeraldSoft, EmeraldGrade)
                                    PromoStatBadge("রিপিটার: ${bn(repeaterCount.toString())}", AmberBg, AmberNotice)
                                    PromoStatBadge("প্রাক্তন (৫ম): ${bn(alumniCount.toString())}", IndigoSoft, IndigoOffice)
                                    PromoStatBadge("অন্যত্র: ${bn(transferredCount.toString())}", RoseBg, RoseDanger)
                                }
                            }
                        }
                    }

                    // Class Groups
                    availableClasses.forEach { srcCls ->
                        val clsRows = rowsByClass[srcCls].orEmpty()
                        if (clsRows.isNotEmpty()) {
                            val isExp = srcCls in expandedClasses
                            item(key = "promo_cls_hdr_$srcCls") {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedClasses = if (isExp) expandedClasses - srcCls else expandedClasses + srcCls
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.School, contentDescription = null, tint = TealDark, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "${classNameBn(srcCls, settings)} (${bn(clsRows.size.toString())} জন)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = SlateText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = if (isExp) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = SlateMuted
                                            )
                                        }
                                        AnimatedVisibility(visible = isExp) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                                                clsRows.forEach { row ->
                                                    PromotionStudentRowCard(
                                                        row = row,
                                                        settings = settings,
                                                        onSelectOutcome = { outcome, targetCls ->
                                                            updateDraftOutcome(row.student.id, outcome, targetCls)
                                                        },
                                                        onEditRoll = { raw ->
                                                            updateDraftManualRoll(row.student.id, raw)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (draftRows.isEmpty()) {
                        item(key = "promo_empty") {
                            Text(
                                text = "প্রমোশন করার মতো কোনো শিক্ষার্থী নেই।",
                                fontSize = 13.sp,
                                color = SlateMuted,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoStatBadge(
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PromotionStudentRowCard(
    row: PromotionDraftRow,
    settings: Settings,
    onSelectOutcome: (PromotionOutcome, Int?) -> Unit,
    onEditRoll: (String) -> Unit
) {
    val st = row.student
    val nextStdCls = remember(row.sourceCls, settings) {
        AcademicYearEngine.nextStandardClassAfter(row.sourceCls, settings)
    }
    val exitOutcome = remember(row.sourceCls) {
        AcademicYearEngine.leaverOutcomeForSourceClass(row.sourceCls)
    }

    Surface(
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("promo_row_${st.id}")
    ) {
        Column(
            modifier = Modifier.padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${if (st.roll > 0) "রোল ${bn(st.roll.toString())} · " else ""}${st.name.ifBlank { "নামহীন" }}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val evalLine = buildString {
                        if (row.eval.hasAnyData) {
                            append("গড় ${fmt(row.eval.pct)}%")
                            if (row.meritRank > 0) {
                                append(" · মেধাক্রম ${bn(row.meritRank.toString())}")
                                if (row.isJointRank) append(" (যৌথ)")
                            }
                            append(if (row.eval.isPromoted) " · পাস" else " · অনুত্তীর্ণ")
                        } else {
                            append("ফলাফল এন্ট্রি নেই")
                        }
                    }
                    Text(
                        text = evalLine,
                        fontSize = 10.5.sp,
                        color = if (row.eval.hasAnyData && !row.eval.isPromoted) RoseDanger else SlateMuted
                    )
                }

                if (!row.selectedOutcome.isLeavingSchool && row.selectedTargetCls != null) {
                    OutlinedTextField(
                        value = row.manualRollOverride?.toString() ?: row.previewNewRoll?.toString() ?: "",
                        onValueChange = onEditRoll,
                        label = { Text("নতুন রোল", fontSize = 9.5.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .width(86.dp)
                            .testTag("promo_roll_input_${st.id}")
                    )
                } else {
                    Surface(
                        color = if (row.selectedOutcome == PromotionOutcome.ALUMNI) IndigoSoft else RoseBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = row.selectedOutcome.labelBn,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (row.selectedOutcome == PromotionOutcome.ALUMNI) IndigoOffice else RoseDanger,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (row.sourceCls != 5 && nextStdCls != null) {
                    val selected = row.selectedOutcome == PromotionOutcome.PROMOTED
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectOutcome(PromotionOutcome.PROMOTED, nextStdCls) },
                        label = {
                            Text("উত্তীর্ণ (${classNameBn(nextStdCls, settings)})", fontSize = 10.5.sp)
                        },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected),
                        modifier = Modifier.testTag("promo_opt_promote_${st.id}")
                    )
                }
                val isRepeater = row.selectedOutcome == PromotionOutcome.REPEATER
                FilterChip(
                    selected = isRepeater,
                    onClick = { onSelectOutcome(PromotionOutcome.REPEATER, row.sourceCls) },
                    label = { Text("রিপিটার", fontSize = 10.5.sp) },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isRepeater),
                    modifier = Modifier.testTag("promo_opt_repeater_${st.id}")
                )
                val isExit = row.selectedOutcome == exitOutcome
                FilterChip(
                    selected = isExit,
                    onClick = { onSelectOutcome(exitOutcome, null) },
                    label = {
                        Text(
                            if (row.sourceCls == 5) "প্রাক্তন (৫ম সমাপ্ত)" else "অন্যত্র (বিদ্যালয় ত্যাগ)",
                            fontSize = 10.5.sp
                        )
                    },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(isExit),
                    modifier = Modifier.testTag("promo_opt_exit_${st.id}")
                )
            }
        }
    }
}

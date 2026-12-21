package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.LedgerEngine
import com.kgps.result.LinkedTeacherOption
import com.kgps.result.SharedBillMemberRow
import com.kgps.result.SharedBillMonth
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import kotlin.math.abs

@Composable
internal fun SharedBillMemberEditDialog(
    member: SharedBillMemberRow,
    unitLabel: String,
    linkedMobile: String,
    reminderMessage: String,
    onSave: (SharedBillMemberRow) -> Unit,
    onDelete: (SharedBillMemberRow) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var name by remember(member.id) { mutableStateOf(member.name) }
    var prevIsDue by remember(member.id) { mutableStateOf(member.prevBalanceMinor < 0L) }
    var prevText by remember(member.id) {
        mutableStateOf(
            if (member.prevBalanceMinor == 0L) "" else LedgerEngine.formatAmountRaw(abs(member.prevBalanceMinor))
        )
    }
    var paidIsRefund by remember(member.id) { mutableStateOf(member.paidMinor < 0L) }
    var paidText by remember(member.id) {
        mutableStateOf(
            if (member.paidMinor == 0L) "" else LedgerEngine.formatAmountRaw(abs(member.paidMinor))
        )
    }
    var shareText by remember(member.id) {
        mutableStateOf(if (member.shareMinor == 0L) "" else LedgerEngine.formatAmountRaw(member.shareMinor))
    }

    val rawPrev = LedgerEngine.parseMoneyMinor(prevText)
    val prevMinor = when {
        rawPrev < 0L -> rawPrev
        prevIsDue -> -rawPrev
        else -> rawPrev
    }
    val rawPaid = LedgerEngine.parseMoneyMinor(paidText)
    val paidMinor = when {
        rawPaid < 0L -> rawPaid
        paidIsRefund -> -rawPaid
        else -> rawPaid
    }
    val shareMinor = LedgerEngine.parseMoneyMinor(shareText)
    val previewNew = prevMinor + paidMinor - shareMinor
    val fullPayNeeded = shareMinor - prevMinor

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "সদস্যের হিসাব সম্পাদনা",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TealDark
                )
                IconButton(
                    onClick = { onDelete(member) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("shared_bill_member_delete_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "সদস্য মুছুন", tint = RoseDanger)
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("সদস্যের নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_bill_member_name_input")
                )

                // Previous balance with friendly বাকি / অগ্রিম toggle (no minus sign guesswork)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "আগের মাসের জের (না থাকলে ফাঁকা রাখুন)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = prevIsDue,
                            onClick = { prevIsDue = true },
                            label = { Text("বাকি ছিল", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = SlateText,
                                selectedContainerColor = RoseDanger,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = prevIsDue,
                                borderColor = SlateOutline,
                                selectedBorderColor = RoseDanger
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shared_bill_prev_due_chip")
                        )
                        FilterChip(
                            selected = !prevIsDue,
                            onClick = { prevIsDue = false },
                            label = { Text("অগ্রিম ছিল", fontSize = 12.sp) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = !prevIsDue),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shared_bill_prev_advance_chip")
                        )
                    }
                    OutlinedTextField(
                        value = prevText,
                        onValueChange = { input ->
                            val trimmed = input.trimStart()
                            if (trimmed.startsWith("-")) {
                                prevIsDue = true
                                prevText = trimmed.removePrefix("-")
                            } else {
                                prevText = input
                            }
                        },
                        label = {
                            Text(if (prevIsDue) "আগের বাকি ($unitLabel)" else "আগের অগ্রিম ($unitLabel)")
                        },
                        placeholder = { Text("যেমন: 60") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shared_bill_prev_amount_input")
                    )
                }

                // Current month payment with friendly জমা / ফেরত বা সমন্বয় toggle
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "এই মাসের লেনদেন",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = !paidIsRefund,
                            onClick = { paidIsRefund = false },
                            label = { Text("জমা দিয়েছেন", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = SlateText,
                                selectedContainerColor = EmeraldGrade,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = !paidIsRefund,
                                borderColor = SlateOutline,
                                selectedBorderColor = EmeraldGrade
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shared_bill_paid_deposit_chip")
                        )
                        FilterChip(
                            selected = paidIsRefund,
                            onClick = { paidIsRefund = true },
                            label = { Text("ফেরত / সমন্বয়", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = SlateText,
                                selectedContainerColor = RoseDanger,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = paidIsRefund,
                                borderColor = SlateOutline,
                                selectedBorderColor = RoseDanger
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shared_bill_paid_refund_chip")
                        )
                    }
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { input ->
                            val trimmed = input.trimStart()
                            if (trimmed.startsWith("-")) {
                                paidIsRefund = true
                                paidText = trimmed.removePrefix("-")
                            } else {
                                paidText = input
                            }
                        },
                        label = {
                            Text(if (paidIsRefund) "ফেরত বা বিয়োগ ($unitLabel)" else "জমা দিয়েছেন ($unitLabel)")
                        },
                        placeholder = { Text("যেমন: 100 বা 50+70") },
                        supportingText = {
                            Text(
                                if (paidIsRefund) "হিসাব থেকে বিয়োগ করতে এখানে পরিমাণ লিখুন"
                                else "একাধিক কিস্তিতে দিলে 50+70 এর মতো লিখতে পারেন",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shared_bill_paid_amount_input")
                    )
                }

                OutlinedTextField(
                    value = shareText,
                    onValueChange = { shareText = it },
                    label = { Text("এই মাসের ভাগ ($unitLabel)") },
                    placeholder = { Text("যেমন: 60") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_bill_share_amount_input")
                )

                if (fullPayNeeded > 0L) {
                    OutlinedButton(
                        onClick = {
                            paidIsRefund = false
                            paidText = LedgerEngine.formatAmountRaw(fullPayNeeded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("shared_bill_quick_full_pay_button")
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldGrade,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "পূর্ণ পরিশোধ (${LedgerEngine.formatMoneyBn(fullPayNeeded, unitLabel)}) বসান",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                val statusLabel = when {
                    previewNew < 0L -> "বাকি থাকবে"
                    previewNew == 0L -> "সম্পূর্ণ পরিশোধিত"
                    else -> "অগ্রিম জমা থাকবে"
                }
                val statusBg = when {
                    previewNew < 0L -> RoseBg
                    previewNew > 0L -> EmeraldSoft
                    else -> TealSoft
                }
                val statusColor = when {
                    previewNew < 0L -> RoseDanger
                    previewNew > 0L -> EmeraldGrade
                    else -> TealDark
                }
                Surface(
                    color = statusBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "নতুন অবস্থা: $statusLabel",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                        Text(
                            LedgerEngine.formatMoneyBn(abs(previewNew), unitLabel),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (linkedMobile.isNotBlank()) {
                        OutlinedButton(
                            onClick = { openDialer(ctx, linkedMobile) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shared_bill_member_call_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "কল", tint = EmeraldGrade, modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(
                            onClick = { openSmsComposer(ctx, linkedMobile, reminderMessage) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shared_bill_member_sms_button")
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = "SMS", tint = TealPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = { openWhatsAppOrShare(ctx, linkedMobile, reminderMessage) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("shared_bill_member_reminder_button")
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = "রিমাইন্ডার", tint = EmeraldGrade, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("বার্তা", fontSize = 12.sp)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        member.copy(
                            name = name.trim().ifBlank { member.name },
                            prevBalanceMinor = prevMinor,
                            paidMinor = paidMinor,
                            shareMinor = shareMinor
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shared_bill_member_save_button")
            ) { Text("সেভ করুন") }
        }
    )
}

@Composable
internal fun SharedBillSplitDialog(
    month: SharedBillMonth,
    unitLabel: String,
    onApplySplit: (totalBillMinor: Long, payerName: String, payerPersonId: String, updatedRows: List<SharedBillMemberRow>) -> Unit,
    onDismiss: () -> Unit
) {
    var totalText by remember {
        mutableStateOf(
            when {
                month.totalBillMinor > 0L -> LedgerEngine.formatAmountRaw(month.totalBillMinor)
                month.totalShareMinor > 0L -> LedgerEngine.formatAmountRaw(month.totalShareMinor)
                else -> ""
            }
        )
    }
    var selectedPayerRow by remember {
        mutableStateOf(
            month.rows.firstOrNull { it.personId.isNotBlank() && it.personId == month.payerPersonId }
                ?: month.rows.firstOrNull { it.name.equals(month.payerName, ignoreCase = true) }
                ?: month.rows.firstOrNull()
        )
    }
    var useCustomPayerShare by remember { mutableStateOf(true) }
    var payerShareText by remember {
        mutableStateOf(
            selectedPayerRow?.shareMinor?.takeIf { it > 0L }?.let { LedgerEngine.formatAmountRaw(it) } ?: ""
        )
    }

    val totalMinor = LedgerEngine.parseMoneyMinor(totalText)
    val customPayerMinor = if (useCustomPayerShare && payerShareText.isNotBlank()) LedgerEngine.parseMoneyMinor(payerShareText) else null
    val previewRows = remember(month.rows, totalMinor, selectedPayerRow, customPayerMinor) {
        LedgerEngine.splitSharedBill(month.rows, totalMinor, selectedPayerRow?.id, customPayerMinor)
    }
    val otherSampleShare = previewRows.firstOrNull { it.id != selectedPayerRow?.id }?.shareMinor ?: 0L
    val payerPreviewShare = previewRows.firstOrNull { it.id == selectedPayerRow?.id }?.shareMinor ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "বিল ভাগ করুন",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = TealDark
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    "মোট বিল লিখুন—সবার মাঝে সমানভাবে বা বিলদাতার আলাদা ভাগ রেখে অটোমেটিক হিসাব বসে যাবে।",
                    fontSize = 12.sp,
                    color = SlateMuted
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { totalText = it },
                    label = { Text("মোট বিল ($unitLabel)") },
                    placeholder = { Text("যেমন: 500 বা 350+150") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_bill_split_total_input")
                )
                if (month.rows.isNotEmpty()) {
                    LedgerSelectDropdown(
                        label = "যিনি বিল দিয়েছেন (বিলদাতা)",
                        options = month.rows,
                        selectedOption = selectedPayerRow,
                        optionLabel = { it.name },
                        onSelect = { selectedPayerRow = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "বিলদাতার ভাগ আলাদা / বেশি রাখুন",
                        fontSize = 12.5.sp,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = useCustomPayerShare,
                        onCheckedChange = { useCustomPayerShare = it },
                        modifier = Modifier.testTag("shared_bill_custom_payer_switch")
                    )
                }
                if (useCustomPayerShare) {
                    OutlinedTextField(
                        value = payerShareText,
                        onValueChange = { payerShareText = it },
                        label = { Text("${selectedPayerRow?.name ?: "বিলদাতা"}-এর ভাগ ($unitLabel)") },
                        placeholder = { Text("যেমন: 80") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shared_bill_payer_share_input")
                    )
                }
                if (totalMinor > 0L && month.rows.isNotEmpty()) {
                    val othersCount = (month.rows.size - 1).coerceAtLeast(0)
                    val summaryLine = if (othersCount > 0 && selectedPayerRow != null) {
                        "মোট ${LedgerEngine.formatMoneyBn(totalMinor, unitLabel)}: ${selectedPayerRow?.name} ${LedgerEngine.formatMoneyBn(payerPreviewShare, unitLabel)} এবং বাকি ${LedgerEngine.toBnDigits(othersCount.toString())} জন প্রত্যেকে ${LedgerEngine.formatMoneyBn(otherSampleShare, unitLabel)}"
                    } else {
                        "মোট ${LedgerEngine.formatMoneyBn(totalMinor, unitLabel)} প্রত্যেকের ভাগে ${LedgerEngine.formatMoneyBn(payerPreviewShare, unitLabel)}"
                    }
                    Surface(
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "ভাগের সহজ হিসাব",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                            Text(
                                summaryLine,
                                fontSize = 12.5.sp,
                                color = SlateText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                enabled = totalMinor > 0L && month.rows.isNotEmpty(),
                onClick = {
                    val pName = selectedPayerRow?.name ?: month.payerName
                    val pId = selectedPayerRow?.personId ?: month.payerPersonId
                    onApplySplit(totalMinor, pName, pId, previewRows)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shared_bill_apply_split_button")
            ) { Text("সবার মাঝে বসান") }
        }
    )
}

@Composable
internal fun SharedBillMonthSettingsDialog(
    month: SharedBillMonth,
    unitLabel: String,
    allTeachersAndStaff: List<LinkedTeacherOption>,
    onSave: (SharedBillMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var monthLabel by remember(month.id) { mutableStateOf(month.monthLabel) }
    var dateLabel by remember(month.id) { mutableStateOf(month.dateLabel) }
    var payerName by remember(month.id) { mutableStateOf(month.payerName) }
    var autoSettle by remember(month.id) { mutableStateOf(month.autoSettleToCollected) }
    var manualSettledText by remember(month.id) {
        mutableStateOf(LedgerEngine.formatAmountRaw(month.effectiveSettledToPayerMinor))
    }
    var note by remember(month.id) { mutableStateOf(month.note) }

    val payerSuggestions = remember(allTeachersAndStaff, month.rows) {
        (listOf("হেড ম্যাডাম") + month.rows.map { it.name } + allTeachersAndStaff.map { it.name }).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "মাস ও বিলদাতার হিসাব",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = TealDark
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                LedgerEditableDropdown(
                    label = "মাসের নাম",
                    value = monthLabel,
                    options = LedgerEngine.BANGLA_MONTHS,
                    onValueChange = { monthLabel = it },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("তারিখ (ঐচ্ছিক, যেমন 9/9/26)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LedgerEditableDropdown(
                    label = "যিনি বিল দিয়েছেন (বিলদাতা)",
                    value = payerName,
                    options = payerSuggestions,
                    onValueChange = { payerName = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "আদায়ের সব টাকাই বিলদাতাকে দেওয়া",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = autoSettle,
                            onCheckedChange = { autoSettle = it },
                            modifier = Modifier.testTag("shared_bill_auto_settle_switch")
                        )
                    }
                    Text(
                        "চালু থাকলে সদস্যদের কাছ থেকে যা আদায় হবে, তা স্বয়ংক্রিয়ভাবে বিলদাতাকে পরিশোধিত ধরা হবে।",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
                if (!autoSettle) {
                    OutlinedTextField(
                        value = manualSettledText,
                        onValueChange = { manualSettledText = it },
                        label = { Text("বিলদাতাকে দেওয়া হয়েছে ($unitLabel)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shared_bill_manual_settled_input")
                    )
                    if (month.totalPaidMinor > 0L) {
                        OutlinedButton(
                            onClick = { manualSettledText = LedgerEngine.formatAmountRaw(month.totalPaidMinor) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("shared_bill_settle_all_button")
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                "সব দেওয়া হয়েছে (${LedgerEngine.formatMoneyBn(month.totalPaidMinor, unitLabel)})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    val rem = month.totalPaidMinor - LedgerEngine.parseMoneyMinor(manualSettledText)
                    val remBg = when {
                        rem > 0L -> RoseBg
                        rem < 0L -> EmeraldSoft
                        else -> TealSoft
                    }
                    val remColor = when {
                        rem > 0L -> RoseDanger
                        rem < 0L -> EmeraldGrade
                        else -> TealDark
                    }
                    val remText = when {
                        rem > 0L -> "আদায় থেকে আরও দেওয়া বাকি: ${LedgerEngine.formatMoneyBn(rem, unitLabel)}"
                        rem < 0L -> "অতিরিক্ত দেওয়া হয়েছে: ${LedgerEngine.formatMoneyBn(abs(rem), unitLabel)}"
                        else -> "বিলদাতার হিসাব সম্পূর্ণ পরিশোধিত"
                    }
                    Surface(
                        color = remBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, remColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            remText,
                            fontSize = 12.sp,
                            color = remColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("মন্তব্য / বিল বিবরণ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val matched = allTeachersAndStaff.firstOrNull { it.name.equals(payerName.trim(), ignoreCase = true) }
                    onSave(
                        month.copy(
                            monthLabel = monthLabel.trim().ifBlank { month.monthLabel },
                            dateLabel = dateLabel.trim(),
                            payerName = payerName.trim().ifBlank { "হেড ম্যাডাম" },
                            payerPersonId = matched?.id ?: month.payerPersonId,
                            autoSettleToCollected = autoSettle,
                            settledToPayerMinor = if (autoSettle) month.totalPaidMinor else LedgerEngine.parseMoneyMinor(manualSettledText),
                            note = note.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shared_bill_month_settings_save_button")
            ) { Text("সেভ করুন") }
        }
    )
}

@Composable
internal fun SharedBillAddMemberDialog(
    existingNamesLower: Set<String>,
    allTeachersAndStaff: List<LinkedTeacherOption>,
    unitLabel: String,
    onAddMembers: (List<SharedBillMemberRow>) -> Unit,
    onDismiss: () -> Unit
) {
    val available = remember(allTeachersAndStaff, existingNamesLower) {
        allTeachersAndStaff.filter { it.name.trim().lowercase() !in existingNamesLower }
    }
    var customName by remember { mutableStateOf("") }
    var defaultShareText by remember { mutableStateOf("") }
    var pickedPerson by remember { mutableStateOf<LinkedTeacherOption?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "সদস্য যোগ করুন",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = TealDark
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (available.isNotEmpty()) {
                    LedgerSelectDropdown(
                        label = "শিক্ষক / কর্মচারী তালিকা থেকে",
                        options = available,
                        selectedOption = pickedPerson,
                        optionLabel = { "${it.name} (${it.designation})" },
                        onSelect = {
                            pickedPerson = it
                            customName = it.name
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = customName,
                    onValueChange = {
                        customName = it
                        if (pickedPerson != null && pickedPerson?.name != it) pickedPerson = null
                    },
                    label = { Text("অথবা নতুন নাম লিখুন") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_bill_add_member_name_input")
                )
                OutlinedTextField(
                    value = defaultShareText,
                    onValueChange = { defaultShareText = it },
                    label = { Text("মাসিক ভাগ ($unitLabel, ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_bill_add_member_share_input")
                )
                if (available.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val share = LedgerEngine.parseMoneyMinor(defaultShareText)
                            onAddMembers(available.map { SharedBillMemberRow(personId = it.id, name = it.name, shareMinor = share) })
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("shared_bill_add_all_members_button")
                    ) {
                        Text(
                            "সবাইকে একসাথে যোগ (${LedgerEngine.toBnDigits(available.size.toString())} জন)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                enabled = customName.isNotBlank(),
                onClick = {
                    val share = LedgerEngine.parseMoneyMinor(defaultShareText)
                    onAddMembers(
                        listOf(
                            SharedBillMemberRow(
                                personId = pickedPerson?.id.orEmpty(),
                                name = customName.trim(),
                                shareMinor = share
                            )
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shared_bill_add_member_confirm_button")
            ) { Text("যোগ করুন") }
        }
    )
}

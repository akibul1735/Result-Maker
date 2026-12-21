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
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.LedgerEngine
import com.kgps.result.LinkedTeacherOption
import com.kgps.result.SharedBillMemberRow
import com.kgps.result.SharedBillMonth
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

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
    var prevText by remember(member.id) { mutableStateOf(if (member.prevBalanceMinor == 0L) "0" else LedgerEngine.formatAmountRaw(member.prevBalanceMinor)) }
    var paidText by remember(member.id) { mutableStateOf(if (member.paidMinor == 0L) "" else LedgerEngine.formatAmountRaw(member.paidMinor)) }
    var shareText by remember(member.id) { mutableStateOf(if (member.shareMinor == 0L) "" else LedgerEngine.formatAmountRaw(member.shareMinor)) }

    val prevMinor = LedgerEngine.parseMoneyMinor(prevText)
    val paidMinor = LedgerEngine.parseMoneyMinor(paidText)
    val shareMinor = LedgerEngine.parseMoneyMinor(shareText)
    val previewNew = prevMinor + paidMinor - shareMinor
    val fullPayNeeded = shareMinor - prevMinor

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("সদস্যের হিসাব সম্পাদনা", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TealDark)
                IconButton(onClick = { onDelete(member) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "সদস্য মুছুন", tint = RoseDanger)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prevText,
                    onValueChange = { prevText = it },
                    label = { Text("আগের ব্যালান্স (বাকি হলে -60)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paidText,
                    onValueChange = { paidText = it },
                    label = { Text("এই মাসে দিয়েছি (ঋণাত্মকও লেখা যাবে)") },
                    placeholder = { Text("যেমন: 100, -360 বা 50+70") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shareText,
                    onValueChange = { shareText = it },
                    label = { Text("এই মাসের ভাগ ($unitLabel)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )
                if (fullPayNeeded > 0L) {
                    OutlinedButton(
                        onClick = { paidText = LedgerEngine.formatAmountRaw(fullPayNeeded) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("পূর্ণ পরিশোধ (${LedgerEngine.formatMoneyBn(fullPayNeeded, unitLabel)}) বসান", fontSize = 11.5.sp)
                    }
                }
                Surface(
                    color = if (previewNew < 0L) RoseBg else TealSoft,
                    border = BorderStroke(1.dp, if (previewNew < 0L) RoseDanger.copy(alpha = 0.4f) else TealPrimary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("নতুন ব্যালান্স:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = if (previewNew < 0L) RoseDanger else TealDark)
                        Text(
                            LedgerEngine.formatMoneyBn(previewNew, unitLabel),
                            fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (previewNew < 0L) RoseDanger else TealDark
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    if (linkedMobile.isNotBlank()) {
                        OutlinedButton(onClick = { openDialer(ctx, linkedMobile) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                            Icon(Icons.Rounded.Call, contentDescription = "কল", tint = EmeraldGrade, modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(onClick = { openSmsComposer(ctx, linkedMobile, reminderMessage) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                            Icon(Icons.Rounded.Sms, contentDescription = "SMS", tint = TealPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedButton(onClick = { openWhatsAppOrShare(ctx, linkedMobile, reminderMessage) }, modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                        Icon(Icons.Rounded.Chat, contentDescription = "রিমাইন্ডার", tint = EmeraldGrade, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("বার্তা", fontSize = 11.sp)
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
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
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) { Text("আপডেট") }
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
        title = { Text("বিল ভাগ করুন (সমান বা কম/বেশি)", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = TealDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { totalText = it },
                    label = { Text("মোট বিল ($unitLabel)") },
                    placeholder = { Text("যেমন: 500 বা 350+150") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (month.rows.isNotEmpty()) {
                    LedgerSelectDropdown(
                        label = "যিনি বিল পে করেছেন (বিলদাতা)",
                        options = month.rows,
                        selectedOption = selectedPayerRow,
                        optionLabel = { it.name },
                        onSelect = { selectedPayerRow = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("বিলদাতার আলাদা/বেশি ভাগ রাখুন", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                    Switch(checked = useCustomPayerShare, onCheckedChange = { useCustomPayerShare = it })
                }
                if (useCustomPayerShare) {
                    OutlinedTextField(
                        value = payerShareText,
                        onValueChange = { payerShareText = it },
                        label = { Text("${selectedPayerRow?.name ?: "বিলদাতা"}-এর ভাগ ($unitLabel)") },
                        placeholder = { Text("যেমন: 80") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (totalMinor > 0L && month.rows.isNotEmpty()) {
                    Surface(
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("ভাগের প্রিভিউ:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TealDark)
                            selectedPayerRow?.let {
                                Text("${it.name}: ${LedgerEngine.formatMoneyBn(payerPreviewShare, unitLabel)}", fontSize = 12.5.sp, color = TealDark, fontWeight = FontWeight.SemiBold)
                            }
                            if (month.rows.size > 1) {
                                Text(
                                    "বাকি ${LedgerEngine.toBnDigits((month.rows.size - 1).toString())} জন প্রত্যেকে: ${LedgerEngine.formatMoneyBn(otherSampleShare, unitLabel)}",
                                    fontSize = 12.5.sp, color = SlateText
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        confirmButton = {
            Button(
                enabled = totalMinor > 0L && month.rows.isNotEmpty(),
                onClick = {
                    val pName = selectedPayerRow?.name ?: month.payerName
                    val pId = selectedPayerRow?.personId ?: month.payerPersonId
                    onApplySplit(totalMinor, pName, pId, previewRows)
                }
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
    var manualSettledText by remember(month.id) { mutableStateOf(LedgerEngine.formatAmountRaw(month.effectiveSettledToPayerMinor)) }
    var note by remember(month.id) { mutableStateOf(month.note) }

    val payerSuggestions = remember(allTeachersAndStaff, month.rows) {
        (listOf("হেড ম্যাডাম") + month.rows.map { it.name } + allTeachersAndStaff.map { it.name }).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মাস ও To ${month.payerName} সেটিংস", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = TealDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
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
                    label = "বিলদাতা (To … যিনি বিল পে করেছেন)",
                    value = payerName,
                    options = payerSuggestions,
                    onValueChange = { payerName = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("মোট আদায় = বিলদাতাকে পরিশোধিত", fontSize = 12.sp, color = SlateText, modifier = Modifier.weight(1f))
                    Switch(checked = autoSettle, onCheckedChange = { autoSettle = it })
                }
                if (!autoSettle) {
                    OutlinedTextField(
                        value = manualSettledText,
                        onValueChange = { manualSettledText = it },
                        label = { Text("বিলদাতাকে দেওয়া হয়েছে ($unitLabel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val rem = month.totalPaidMinor - LedgerEngine.parseMoneyMinor(manualSettledText)
                    Text("দেয়া বাকি থাকবে: ${LedgerEngine.formatMoneyBn(rem, unitLabel)}", fontSize = 11.5.sp, color = if (rem != 0L) RoseDanger else EmeraldGrade, fontWeight = FontWeight.SemiBold)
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
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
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
                }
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
        title = { Text("সদস্য যোগ করুন", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TealDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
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
                    label = { Text("অথবা কাস্টম নাম লিখুন") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = defaultShareText,
                    onValueChange = { defaultShareText = it },
                    label = { Text("মাসিক ভাগ ($unitLabel, ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (available.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val share = LedgerEngine.parseMoneyMinor(defaultShareText)
                            onAddMembers(available.map { SharedBillMemberRow(personId = it.id, name = it.name, shareMinor = share) })
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                    ) {
                        Text("সবাইকে একসাথে যোগ (${LedgerEngine.toBnDigits(available.size.toString())} জন)", fontSize = 12.sp)
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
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
                }
            ) { Text("যোগ করুন") }
        }
    )
}

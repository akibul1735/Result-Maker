package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerEntry
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerInstallment
import com.kgps.result.LedgerTemplates
import com.kgps.result.LinkedTeacherOption
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.classNameBn
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerClassPopulateDialog(
    book: LedgerBook,
    students: List<Student>,
    settings: Settings,
    onPopulate: (List<LedgerEntry>) -> Unit,
    onDismiss: () -> Unit
) {
    val classIds = remember(settings.customClasses) { activeClassIds(settings) }
    var selectedCls by remember { mutableStateOf(classIds.firstOrNull() ?: 1) }
    var feeText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(book.categories.firstOrNull().orEmpty()) }
    val existingStudentIds = remember(book.entries, book.studentFieldId) {
        book.entries.mapNotNull { it.values[book.studentFieldId]?.takeIf { s -> s.isNotBlank() } }.toSet()
    }
    val matchingStudents = remember(students, selectedCls, existingStudentIds) {
        students.filter { it.cls == selectedCls && it.id !in existingStudentIds }.sortedBy { it.roll }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("শ্রেণি অনুযায়ী শিক্ষার্থী যোগ করুন", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("শ্রেণি নির্বাচন করুন:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    classIds.forEach { cid ->
                        FilterChip(
                            selected = selectedCls == cid,
                            onClick = { selectedCls = cid },
                            label = { Text(classNameBn(cid, settings), fontSize = 11.5.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it },
                    label = { Text("নির্ধারিত ফি (${book.unitLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (book.categories.isNotEmpty()) {
                    Text("ফি-এর ধরন:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        book.categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                Text(
                    "নতুন যোগ হবে: ${LedgerEngine.toBnDigits(matchingStudents.size.toString())} জন শিক্ষার্থী (আগে যুক্ত থাকা বাদে)",
                    fontSize = 12.sp,
                    color = TealDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        confirmButton = {
            Button(
                onClick = {
                    val today = LedgerTemplates.todayIso()
                    val entries = matchingStudents.map { st ->
                        val map = linkedMapOf<String, String>()
                        if (book.dateFieldId.isNotBlank()) map[book.dateFieldId] = today
                        if (book.studentFieldId.isNotBlank()) map[book.studentFieldId] = st.id
                        if (book.categoryFieldId.isNotBlank() && selectedCategory.isNotBlank()) map[book.categoryFieldId] = selectedCategory
                        val feeField = book.fields.firstOrNull { it.type == LedgerFieldType.MONEY && it.id != "discount" }
                        if (feeField != null && feeText.isNotBlank()) {
                            map[feeField.id] = LedgerEngine.formatAmountRaw(LedgerEngine.parseMoneyMinor(feeText))
                        }
                        LedgerEntry(values = map)
                    }
                    onPopulate(entries)
                },
                enabled = matchingStudents.isNotEmpty()
            ) { Text("সবাইকে যোগ করুন") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerTeacherStaffPopulateDialog(
    book: LedgerBook,
    allPeople: List<LinkedTeacherOption>,
    onPopulate: (List<LedgerEntry>) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(0) } // 0=সবাই, 1=শিক্ষক, 2=কর্মচারী/কর্মকর্তা
    var defaultQty by remember { mutableStateOf("1") }
    var defaultRate by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(book.categories.firstOrNull().orEmpty()) }
    val targetFieldId = book.teacherFieldId.ifBlank { book.staffFieldId }
        .ifBlank { book.fields.firstOrNull { it.type == LedgerFieldType.TEACHER || it.type == LedgerFieldType.STAFF }?.id.orEmpty() }
    val existingIds = remember(book.entries, targetFieldId) {
        book.entries.mapNotNull { it.values[targetFieldId]?.takeIf { s -> s.isNotBlank() } }.toSet()
    }
    val matches = remember(allPeople, mode, existingIds) {
        allPeople.filter { p ->
            p.id !in existingIds && when (mode) {
                1 -> !p.isStaffOrOfficial
                2 -> p.isStaffOrOfficial
                else -> true
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("শিক্ষক ও কর্মচারী এক-ট্যাপে যোগ করুন", fontSize = 15.5.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("সবাই") })
                    FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("শিক্ষক") })
                    FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("কর্মচারী/কর্মকর্তা") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = defaultQty,
                        onValueChange = { defaultQty = it },
                        label = { Text("দিন/সংখ্যা") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = defaultRate,
                        onValueChange = { defaultRate = it },
                        label = { Text("হার (${book.unitLabel})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.1f)
                    )
                }
                if (book.categories.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        book.categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                Text(
                    "নতুন যোগ হবে: ${LedgerEngine.toBnDigits(matches.size.toString())} জন",
                    fontSize = 12.sp,
                    color = TealDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        confirmButton = {
            Button(
                onClick = {
                    val today = LedgerTemplates.todayIso()
                    val qtyField = book.fields.firstOrNull { it.type == LedgerFieldType.NUMBER }
                    val rateField = book.fields.firstOrNull { it.type == LedgerFieldType.MONEY }
                    val entries = matches.map { p ->
                        val map = linkedMapOf<String, String>()
                        if (book.dateFieldId.isNotBlank()) map[book.dateFieldId] = today
                        if (targetFieldId.isNotBlank()) map[targetFieldId] = p.id
                        if (book.categoryFieldId.isNotBlank() && selectedCategory.isNotBlank()) map[book.categoryFieldId] = selectedCategory
                        if (qtyField != null && defaultQty.isNotBlank()) map[qtyField.id] = defaultQty
                        if (rateField != null && defaultRate.isNotBlank()) map[rateField.id] = LedgerEngine.formatAmountRaw(LedgerEngine.parseMoneyMinor(defaultRate))
                        LedgerEntry(values = map)
                    }
                    onPopulate(entries)
                },
                enabled = matches.isNotEmpty()
            ) { Text("সবাইকে যোগ করুন") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerQuickPaymentDialog(
    personName: String,
    dueMinor: Long,
    unitLabel: String,
    onConfirmPayment: (LedgerInstallment) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf(if (dueMinor > 0L) LedgerEngine.formatAmountRaw(dueMinor) else "") }
    var method by remember { mutableStateOf("নগদ") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LedgerTemplates.todayIso()) }

    val methods = remember { listOf("নগদ", "বিকাশ", "নগদ (Nagad)", "ব্যাংক") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("দ্রুত জমা নিন", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = TealSoft, border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(personName.ifBlank { "এন্ট্রি" }, fontWeight = FontWeight.Bold, color = TealDark, fontSize = 13.sp)
                        if (dueMinor > 0L) {
                            Text("বর্তমান বাকি: ${LedgerEngine.formatMoneyBn(dueMinor, unitLabel)}", fontSize = 12.sp, color = TealDark)
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("জমার পরিমাণ ($unitLabel)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    methods.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m, fontSize = 11.sp) })
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("তারিখ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("মন্তব্য / রসিদ নং") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        confirmButton = {
            Button(
                onClick = {
                    val amt = LedgerEngine.parseMoneyMinor(amountText)
                    if (amt > 0L) {
                        onConfirmPayment(LedgerInstallment(date = date.ifBlank { LedgerTemplates.todayIso() }, amountMinor = amt, method = method, note = note.trim()))
                    }
                },
                enabled = LedgerEngine.parseMoneyMinor(amountText) > 0L
            ) { Text("জমা রেকর্ড করুন") }
        }
    )
}

@Composable
fun LedgerYearRolloverDialog(
    sourceBook: LedgerBook,
    closingBalanceMinor: Long,
    onConfirmRollover: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val guessedNext = remember(sourceBook.academicYear) {
        val n = LedgerEngine.normalizeDigits(sourceBook.academicYear).toIntOrNull()
        if (n != null) LedgerEngine.toBnDigits((n + 1).toString()) else "${sourceBook.academicYear}+১"
    }
    var nextYear by remember { mutableStateOf(guessedNext) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন বছরে জের নিয়ে যান", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "বর্তমান সমাপনী জের ${LedgerEngine.formatMoneyBn(closingBalanceMinor, sourceBook.unitLabel)} নতুন বছরের বইয়ে 'প্রারম্ভিক জের' হিসেবে যোগ হবে। সব কলাম ও খাত হুবহু কপি হবে।",
                    fontSize = 12.5.sp
                )
                OutlinedTextField(
                    value = nextYear,
                    onValueChange = { nextYear = it.take(12) },
                    label = { Text("নতুন শিক্ষাবর্ষ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        confirmButton = {
            Button(onClick = { if (nextYear.isNotBlank()) onConfirmRollover(nextYear.trim()) }) {
                Text("নতুন বই তৈরি করুন")
            }
        }
    )
}

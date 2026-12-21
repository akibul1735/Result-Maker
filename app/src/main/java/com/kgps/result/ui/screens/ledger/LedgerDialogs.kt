package com.kgps.result.ui.screens.ledger

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerEntry
import com.kgps.result.LedgerFieldDef
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerSummaryMode
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.LedgerTemplates
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.classNameBn
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerTemplatePickerDialog(
    defaultYear: String,
    onCreate: (LedgerBook) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedKind by remember { mutableStateOf(LedgerTemplateKind.SLIP_CASHBOOK) }
    var customTitle by remember { mutableStateOf(LedgerTemplateKind.SLIP_CASHBOOK.titleBn) }
    var openingText by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("৳") }
    var academicYear by remember { mutableStateOf(defaultYear.ifBlank { "২০২৬" }) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp)
                .testTag("ledger_template_picker_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("নতুন হিসাব-বই তৈরি করুন", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TealDark)
                        Text("টেমপ্লেট বেছে নিন — পরে কলাম ও ফর্মুলা বদলাতে পারবেন", fontSize = 11.5.sp, color = SlateMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgerTemplateKind.entries.forEach { kind ->
                        val palette = ledgerAccentFor(kind.accentKey)
                        val selected = selectedKind == kind
                        Surface(
                            onClick = {
                                selectedKind = kind
                                customTitle = kind.titleBn
                                unitLabel = if (kind == LedgerTemplateKind.INVENTORY_STOCK) "টি" else "৳"
                            },
                            color = if (selected) palette.softBg else SlateBg,
                            border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) palette.accent else SlateOutline),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ledger_template_${kind.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.surface else palette.softBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = ledgerIconFor(kind),
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.padding(9.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(kind.titleBn, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SlateText)
                                        Surface(
                                            color = palette.softBg,
                                            border = BorderStroke(1.dp, palette.border),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                kind.badgeBn,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.accent,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(kind.subtitleBn, fontSize = 11.sp, color = SlateMuted, lineHeight = 14.5.sp)
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("হিসাব-বইয়ের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ledger_new_book_title_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = openingText,
                            onValueChange = { openingText = it },
                            label = { Text("প্রারম্ভিক জের ($unitLabel)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = unitLabel,
                            onValueChange = { unitLabel = it.take(8) },
                            label = { Text("একক") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                        OutlinedTextField(
                            value = academicYear,
                            onValueChange = { academicYear = it.take(10) },
                            label = { Text("বছর") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("বাতিল") }
                    Button(
                        onClick = {
                            val book = LedgerTemplates.createBookFromTemplate(
                                kind = selectedKind,
                                customTitle = customTitle,
                                academicYear = academicYear.ifBlank { defaultYear.ifBlank { "২০২৬" } },
                                openingBalanceMinor = LedgerEngine.parseMoneyMinor(openingText),
                                unitLabelOverride = unitLabel
                            )
                            onCreate(book)
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("ledger_create_book_confirm_btn")
                    ) { Text("বই তৈরি করুন") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerEntryEditorDialog(
    book: LedgerBook,
    existingEntry: LedgerEntry?,
    students: List<Student>,
    settings: Settings,
    onSave: (LedgerEntry) -> Unit,
    onDelete: ((LedgerEntry) -> Unit)? = null,
    onAddCategory: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val values = remember(book.id, existingEntry?.id) {
        mutableStateMapOf<String, String>().apply {
            if (existingEntry != null) {
                putAll(existingEntry.values)
            } else if (book.dateFieldId.isNotBlank()) {
                put(book.dateFieldId, LedgerTemplates.todayIso())
            }
        }
    }
    var newCategoryInput by remember { mutableStateOf("") }
    var showStudentMenuFor by remember { mutableStateOf<String?>(null) }
    var studentQuery by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val previewEntry = LedgerEntry(id = existingEntry?.id ?: "preview", values = values.toMap())
    val formulaPreviews = remember(values.toMap(), book.fields) {
        val vars = linkedMapOf<String, Double>()
        book.fields.forEach { f ->
            if (f.type != LedgerFieldType.FORMULA && f.type.isNumericForFormula) {
                vars[f.id] = if (f.type.isMoneyLike) {
                    LedgerEngine.minorToDouble(LedgerEngine.parseMoneyMinor(values[f.id]))
                } else {
                    LedgerEngine.parseNumberDouble(values[f.id])
                }
            }
        }
        val out = linkedMapOf<String, Double>()
        repeat(2) {
            book.fields.filter { it.type == LedgerFieldType.FORMULA }.forEach { ff ->
                val v = LedgerEngine.evaluateFormula(ff.formulaExpr, vars)
                out[ff.id] = v
                vars[ff.id] = v
            }
        }
        out
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 740.dp)
                .testTag("ledger_entry_editor_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (existingEntry == null) "নতুন এন্ট্রি যোগ করুন" else "এন্ট্রি সম্পাদনা",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TealDark
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    book.visibleFields.forEach { field ->
                        when (field.type) {
                            LedgerFieldType.FORMULA -> {
                                val valNum = formulaPreviews[field.id] ?: 0.0
                                Surface(
                                    color = TealSoft,
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.Functions, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                                            Text("${field.label} (স্বয়ংক্রিয়)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                        }
                                        Text(
                                            LedgerEngine.formatNumberBn(valNum, isMoney = field.isMoneyFormatted, unitLabel = book.unitLabel, suffix = field.suffix),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                    }
                                }
                            }

                            LedgerFieldType.DATE -> {
                                val current = values[field.id].orEmpty()
                                OutlinedTextField(
                                    value = current,
                                    onValueChange = { values[field.id] = it },
                                    label = { Text(field.label) },
                                    placeholder = { Text("YYYY-MM-DD") },
                                    singleLine = true,
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                val cal = Calendar.getInstance()
                                                DatePickerDialog(
                                                    ctx,
                                                    { _, y, m, d ->
                                                        values[field.id] = "%04d-%02d-%02d".format(y, m + 1, d)
                                                    },
                                                    cal.get(Calendar.YEAR),
                                                    cal.get(Calendar.MONTH),
                                                    cal.get(Calendar.DAY_OF_MONTH)
                                                ).show()
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            LedgerFieldType.CATEGORY -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(field.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        book.categories.forEach { cat ->
                                            val sel = values[field.id] == cat
                                            FilterChip(
                                                selected = sel,
                                                onClick = { values[field.id] = if (sel) "" else cat },
                                                label = { Text(cat, fontSize = 11.5.sp) }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = newCategoryInput,
                                            onValueChange = { newCategoryInput = it },
                                            placeholder = { Text("নতুন খাত লিখুন…", fontSize = 12.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val clean = newCategoryInput.trim()
                                                if (clean.isNotBlank()) {
                                                    onAddCategory(clean)
                                                    values[field.id] = clean
                                                    newCategoryInput = ""
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("যোগ") }
                                    }
                                }
                            }

                            LedgerFieldType.BOOLEAN -> {
                                Surface(
                                    color = SlateBg,
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(field.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = SlateText)
                                        Switch(
                                            checked = values[field.id] == "true",
                                            onCheckedChange = { values[field.id] = if (it) "true" else "false" }
                                        )
                                    }
                                }
                            }

                            LedgerFieldType.STUDENT -> {
                                val selectedSt = students.firstOrNull { it.id == values[field.id] }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            studentQuery = ""
                                            showStudentMenuFor = field.id
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(8.dp))
                                        Text(
                                            text = selectedSt?.let {
                                                "${it.name} (রোল ${LedgerEngine.toBnDigits(it.roll.toString())}, ${classNameBn(it.cls, settings)})"
                                            } ?: "${field.label} নির্বাচন করুন",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (showStudentMenuFor == field.id) {
                                        Surface(
                                            color = SlateBg,
                                            border = BorderStroke(1.dp, SlateOutline),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedTextField(
                                                    value = studentQuery,
                                                    onValueChange = { studentQuery = it },
                                                    placeholder = { Text("নাম বা রোল খুঁজুন…") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                val matches = remember(students, studentQuery) {
                                                    val q = studentQuery.trim().lowercase()
                                                    students.filter {
                                                        q.isBlank() || it.name.lowercase().contains(q) || it.roll.toString().contains(LedgerEngine.normalizeDigits(q))
                                                    }.sortedWith(compareBy({ it.cls }, { it.roll })).take(12)
                                                }
                                                matches.forEach { st ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 44.dp)
                                                            .clickable {
                                                                values[field.id] = st.id
                                                                showStudentMenuFor = null
                                                            }
                                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            "${st.name} · রোল ${LedgerEngine.toBnDigits(st.roll.toString())} (${classNameBn(st.cls, settings)})",
                                                            fontSize = 12.5.sp,
                                                            color = SlateText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            LedgerFieldType.NUMBER, LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE -> {
                                OutlinedTextField(
                                    value = values[field.id].orEmpty(),
                                    onValueChange = { values[field.id] = it },
                                    label = { Text(field.label) },
                                    placeholder = { Text(field.hintLabel()) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            LedgerFieldType.TEXT -> {
                                OutlinedTextField(
                                    value = values[field.id].orEmpty(),
                                    onValueChange = { values[field.id] = it },
                                    label = { Text(field.label) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    errorMsg?.let {
                        Text(it, color = RoseDanger, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (existingEntry != null && onDelete != null) {
                        OutlinedButton(
                            onClick = { onDelete(existingEntry) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger),
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_delete_entry_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            val missing = book.visibleFields.firstOrNull {
                                it.required && it.type != LedgerFieldType.FORMULA && values[it.id].isNullOrBlank()
                            }
                            if (missing != null) {
                                errorMsg = "অনুগ্রহ করে '${missing.label}' পূরণ করুন"
                                return@Button
                            }
                            onSave(
                                previewEntry.copy(
                                    createdAtMs = existingEntry?.createdAtMs ?: System.currentTimeMillis(),
                                    updatedAtMs = System.currentTimeMillis()
                                )
                            )
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("ledger_save_entry_btn")
                    ) { Text(if (existingEntry == null) "সংরক্ষণ" else "আপডেট") }
                }
            }
        }
    }
}

private fun LedgerFieldDef.hintLabel(): String = when (type) {
    LedgerFieldType.INCOME -> "যোগ হবে (+)"
    LedgerFieldType.EXPENSE -> "বাদ যাবে (−)"
    else -> "০"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerColumnsEditorDialog(
    book: LedgerBook,
    onSaveBook: (LedgerBook) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(book.title) }
    var openingText by remember { mutableStateOf(if (book.openingBalanceMinor == 0L) "" else LedgerEngine.formatAmountRaw(book.openingBalanceMinor)) }
    var unitLabel by remember { mutableStateOf(book.unitLabel) }
    var balanceMode by remember { mutableStateOf(book.balanceMode) }
    var fields by remember { mutableStateOf(book.fields) }
    var categories by remember { mutableStateOf(book.categories) }
    var newCategory by remember { mutableStateOf("") }

    var showAddField by remember { mutableStateOf(false) }
    var newFieldLabel by remember { mutableStateOf("") }
    var newFieldType by remember { mutableStateOf(LedgerFieldType.TEXT) }
    var newFieldFormula by remember { mutableStateOf("") }
    var newFieldMoneyFmt by remember { mutableStateOf(true) }
    var formulaError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .heightIn(max = 760.dp)
                .testTag("ledger_columns_editor_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("কলাম, ফর্মুলা ও বই সেটিংস", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TealDark)
                        Text("পুরোনো ডেটা নষ্ট না করে কলাম লুকানো বা নতুন কলাম যোগ করুন", fontSize = 11.sp, color = SlateMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("বইয়ের নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = openingText,
                            onValueChange = { openingText = it },
                            label = { Text("প্রারম্ভিক জের") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = unitLabel,
                            onValueChange = { unitLabel = it.take(8) },
                            label = { Text("একক") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    Text("চলমান জের মোড", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LedgerBalanceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = balanceMode == mode,
                                onClick = { balanceMode = mode },
                                label = { Text(mode.labelBn, fontSize = 11.sp) }
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("কলামসমূহ (${LedgerEngine.toBnDigits(fields.size.toString())})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TealDark)
                        OutlinedButton(
                            onClick = {
                                newFieldLabel = ""
                                newFieldType = LedgerFieldType.NUMBER
                                newFieldFormula = ""
                                formulaError = null
                                showAddField = !showAddField
                            },
                            modifier = Modifier.heightIn(min = 42.dp).testTag("ledger_add_column_toggle_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("নতুন কলাম", fontSize = 11.5.sp)
                        }
                    }

                    if (showAddField) {
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newFieldLabel,
                                    onValueChange = { newFieldLabel = it },
                                    label = { Text("নতুন কলামের নাম") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LedgerFieldType.entries.forEach { t ->
                                        FilterChip(
                                            selected = newFieldType == t,
                                            onClick = { newFieldType = t },
                                            label = { Text(t.labelBn, fontSize = 10.5.sp) }
                                        )
                                    }
                                }
                                if (newFieldType == LedgerFieldType.FORMULA) {
                                    Text("ফর্মুলা বানাতে নিচের কলাম ও চিহ্নে ট্যাপ করুন:", fontSize = 11.sp, color = TealDark, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        fields.filter { it.type.isNumericForFormula }.forEach { rf ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { newFieldFormula += "{${rf.id}}" },
                                                label = { Text(rf.label, fontSize = 10.5.sp) }
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf("+", "-", "*", "/", "(", ")").forEach { op ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { newFieldFormula += " $op " },
                                                label = { Text(op, fontWeight = FontWeight.Bold) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = newFieldFormula,
                                        onValueChange = {
                                            newFieldFormula = it
                                            formulaError = null
                                        },
                                        label = { Text("ফর্মুলা এক্সপ্রেশন") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("টাকা / একক হিসেবে দেখাবে", fontSize = 12.sp, color = SlateText)
                                        Switch(checked = newFieldMoneyFmt, onCheckedChange = { newFieldMoneyFmt = it })
                                    }
                                    formulaError?.let { Text(it, color = RoseDanger, fontSize = 11.sp) }
                                }
                                Button(
                                    onClick = {
                                        val lbl = newFieldLabel.trim()
                                        if (lbl.isBlank()) return@Button
                                        if (newFieldType == LedgerFieldType.FORMULA) {
                                            val err = LedgerEngine.validateFormula(newFieldFormula, fields.map { it.id }.toSet())
                                            if (err != null) {
                                                formulaError = err
                                                return@Button
                                            }
                                        }
                                        val fId = "c_${System.currentTimeMillis().toString(36).takeLast(5)}_${fields.size}"
                                        val sumMode = when (newFieldType) {
                                            LedgerFieldType.NUMBER, LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE, LedgerFieldType.FORMULA -> LedgerSummaryMode.SUM
                                            LedgerFieldType.BOOLEAN -> LedgerSummaryMode.COUNT_TRUE
                                            else -> LedgerSummaryMode.NONE
                                        }
                                        fields = fields + LedgerFieldDef(
                                            id = fId,
                                            label = lbl,
                                            type = newFieldType,
                                            formulaExpr = if (newFieldType == LedgerFieldType.FORMULA) newFieldFormula.trim() else "",
                                            summaryMode = sumMode,
                                            isMoneyFormatted = newFieldType.isMoneyLike || (newFieldType == LedgerFieldType.FORMULA && newFieldMoneyFmt)
                                        )
                                        showAddField = false
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                ) { Text("কলাম যুক্ত করুন") }
                            }
                        }
                    }

                    fields.forEachIndexed { idx, field ->
                        Surface(
                            color = SlateBg,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        field.label,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = if (field.hidden) SlateMuted else SlateText
                                    )
                                    Text(
                                        buildString {
                                            append(field.type.labelBn)
                                            if (field.type == LedgerFieldType.FORMULA) append(" · ${field.formulaExpr}")
                                            if (field.hidden) append(" · লুকানো")
                                        },
                                        fontSize = 10.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val m = fields.toMutableList()
                                            val item = m.removeAt(idx)
                                            m.add(idx - 1, item)
                                            fields = m
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx < fields.lastIndex) {
                                            val m = fields.toMutableList()
                                            val item = m.removeAt(idx)
                                            m.add(idx + 1, item)
                                            fields = m
                                        }
                                    },
                                    enabled = idx < fields.lastIndex,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        fields = fields.map { if (it.id == field.id) it.copy(hidden = !it.hidden) else it }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        if (field.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (field.hidden) "দেখান" else "লুকান",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Text("খাতসমূহ (Categories)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TealDark)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = true,
                                onClick = { categories = categories.filterNot { it == cat } },
                                label = { Text("$cat ×", fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCategory,
                            onValueChange = { newCategory = it },
                            placeholder = { Text("নতুন খাত যোগ করুন") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val clean = newCategory.trim()
                                if (clean.isNotBlank() && clean !in categories) {
                                    categories = categories + clean
                                    newCategory = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("যোগ") }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("বাতিল") }
                    Button(
                        onClick = {
                            onSaveBook(
                                book.copy(
                                    title = title.trim().ifBlank { book.title },
                                    unitLabel = unitLabel.trim().ifBlank { "৳" },
                                    openingBalanceMinor = LedgerEngine.parseMoneyMinor(openingText),
                                    balanceMode = balanceMode,
                                    fields = fields,
                                    categories = categories,
                                    updatedAtMs = System.currentTimeMillis()
                                )
                            )
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("ledger_save_columns_btn")
                    ) { Text("সেভ করুন") }
                }
            }
        }
    }
}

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
        students.filter { it.cls == selectedCls && it.id !in existingStudentIds }
            .sortedBy { it.roll }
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

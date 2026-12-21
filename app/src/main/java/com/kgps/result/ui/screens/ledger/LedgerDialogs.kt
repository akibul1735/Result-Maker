package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerFieldDef
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerStaffMember
import com.kgps.result.LedgerSummaryMode
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.LedgerTemplates
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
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
                            modifier = Modifier.fillMaxWidth().testTag("ledger_template_${kind.id}")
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
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("বাতিল") }
                    Button(
                        onClick = {
                            onCreate(
                                LedgerTemplates.createBookFromTemplate(
                                    kind = selectedKind,
                                    customTitle = customTitle,
                                    academicYear = academicYear.ifBlank { defaultYear.ifBlank { "২০২৬" } },
                                    openingBalanceMinor = LedgerEngine.parseMoneyMinor(openingText),
                                    unitLabelOverride = unitLabel
                                )
                            )
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("ledger_create_book_confirm_btn")
                    ) { Text("বই তৈরি করুন") }
                }
            }
        }
    }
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

    var editingFieldId by remember { mutableStateOf<String?>(null) } // "__NEW__" for adding
    var fieldLabelDraft by remember { mutableStateOf("") }
    var fieldTypeDraft by remember { mutableStateOf(LedgerFieldType.TEXT) }
    var fieldFormulaDraft by remember { mutableStateOf("") }
    var fieldMoneyFmtDraft by remember { mutableStateOf(true) }
    var fieldSummaryDraft by remember { mutableStateOf(LedgerSummaryMode.NONE) }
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
                        Text("বিদ্যমান কলামের নাম/ফর্মুলা এডিট, লুকানো বা নতুন কলাম যোগ করুন", fontSize = 11.sp, color = SlateMuted)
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
                                editingFieldId = "__NEW__"
                                fieldLabelDraft = ""
                                fieldTypeDraft = LedgerFieldType.NUMBER
                                fieldFormulaDraft = ""
                                fieldMoneyFmtDraft = true
                                fieldSummaryDraft = LedgerSummaryMode.SUM
                                formulaError = null
                            },
                            modifier = Modifier.heightIn(min = 42.dp).testTag("ledger_add_column_toggle_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("নতুন কলাম", fontSize = 11.5.sp)
                        }
                    }

                    if (editingFieldId != null) {
                        val isNew = editingFieldId == "__NEW__"
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (isNew) "নতুন কলাম যোগ" else "কলাম সম্পাদনা", fontWeight = FontWeight.Bold, color = TealDark, fontSize = 13.sp)
                                    IconButton(onClick = { editingFieldId = null }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", modifier = Modifier.size(18.dp))
                                    }
                                }
                                OutlinedTextField(
                                    value = fieldLabelDraft,
                                    onValueChange = { fieldLabelDraft = it },
                                    label = { Text("কলামের নাম") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (isNew) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        LedgerFieldType.entries.forEach { t ->
                                            FilterChip(
                                                selected = fieldTypeDraft == t,
                                                onClick = {
                                                    fieldTypeDraft = t
                                                    fieldSummaryDraft = when (t) {
                                                        LedgerFieldType.NUMBER, LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE, LedgerFieldType.FORMULA -> LedgerSummaryMode.SUM
                                                        LedgerFieldType.BOOLEAN -> LedgerSummaryMode.COUNT_TRUE
                                                        else -> LedgerSummaryMode.NONE
                                                    }
                                                },
                                                label = { Text(t.labelBn, fontSize = 10.5.sp) }
                                            )
                                        }
                                    }
                                }
                                if (fieldTypeDraft == LedgerFieldType.FORMULA) {
                                    Text("ফর্মুলা বানাতে নিচের কলাম ও চিহ্নে ট্যাপ করুন:", fontSize = 11.sp, color = TealDark, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        fields.filter { it.type.isNumericForFormula && it.id != editingFieldId }.forEach { rf ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { fieldFormulaDraft += "{${rf.id}}" },
                                                label = { Text(rf.label, fontSize = 10.5.sp) }
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf("+", "-", "*", "/", "(", ")", "max(", "min(", "round(").forEach { op ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { fieldFormulaDraft += if (op.endsWith("(")) op else " $op " },
                                                label = { Text(op, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = fieldFormulaDraft,
                                        onValueChange = { fieldFormulaDraft = it; formulaError = null },
                                        label = { Text("ফর্মুলা এক্সপ্রেশন") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("টাকা / একক হিসেবে দেখাবে", fontSize = 12.sp, color = SlateText)
                                        Switch(checked = fieldMoneyFmtDraft, onCheckedChange = { fieldMoneyFmtDraft = it })
                                    }
                                }
                                Text("নিচের মোট সারিতে:", fontSize = 11.sp, color = SlateMuted)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    LedgerSummaryMode.entries.forEach { sm ->
                                        FilterChip(
                                            selected = fieldSummaryDraft == sm,
                                            onClick = { fieldSummaryDraft = sm },
                                            label = { Text(sm.labelBn, fontSize = 10.5.sp) }
                                        )
                                    }
                                }
                                formulaError?.let { Text(it, color = RoseDanger, fontSize = 11.sp) }
                                Button(
                                    onClick = {
                                        val lbl = fieldLabelDraft.trim()
                                        if (lbl.isBlank()) return@Button
                                        val validIds = fields.map { it.id }.filter { it != editingFieldId }.toSet()
                                        if (fieldTypeDraft == LedgerFieldType.FORMULA) {
                                            val err = LedgerEngine.validateFormula(fieldFormulaDraft, validIds)
                                            if (err != null) {
                                                formulaError = err
                                                return@Button
                                            }
                                        }
                                        fields = if (isNew) {
                                            val fId = "c_${System.currentTimeMillis().toString(36).takeLast(5)}_${fields.size}"
                                            fields + LedgerFieldDef(
                                                id = fId,
                                                label = lbl,
                                                type = fieldTypeDraft,
                                                formulaExpr = if (fieldTypeDraft == LedgerFieldType.FORMULA) fieldFormulaDraft.trim() else "",
                                                summaryMode = fieldSummaryDraft,
                                                isMoneyFormatted = fieldTypeDraft.isMoneyLike || (fieldTypeDraft == LedgerFieldType.FORMULA && fieldMoneyFmtDraft)
                                            )
                                        } else {
                                            fields.map {
                                                if (it.id == editingFieldId) {
                                                    it.copy(
                                                        label = lbl,
                                                        formulaExpr = if (it.type == LedgerFieldType.FORMULA) fieldFormulaDraft.trim() else it.formulaExpr,
                                                        summaryMode = fieldSummaryDraft,
                                                        isMoneyFormatted = if (it.type == LedgerFieldType.FORMULA) fieldMoneyFmtDraft else it.isMoneyFormatted
                                                    )
                                                } else it
                                            }
                                        }
                                        editingFieldId = null
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                                ) { Text(if (isNew) "কলাম যুক্ত করুন" else "পরিবর্তন সেভ করুন") }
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
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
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
                                        editingFieldId = field.id
                                        fieldLabelDraft = field.label
                                        fieldTypeDraft = field.type
                                        fieldFormulaDraft = field.formulaExpr
                                        fieldMoneyFmtDraft = field.isMoneyFormatted
                                        fieldSummaryDraft = field.summaryMode
                                        formulaError = null
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.Edit, contentDescription = "এডিট", modifier = Modifier.size(17.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val m = fields.toMutableList()
                                            m.add(idx - 1, m.removeAt(idx))
                                            fields = m
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(17.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx < fields.lastIndex) {
                                            val m = fields.toMutableList()
                                            m.add(idx + 1, m.removeAt(idx))
                                            fields = m
                                        }
                                    },
                                    enabled = idx < fields.lastIndex,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(17.dp)) }
                                IconButton(
                                    onClick = {
                                        fields = fields.map { if (it.id == field.id) it.copy(hidden = !it.hidden) else it }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        if (field.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (field.hidden) "দেখান" else "লুকান",
                                        modifier = Modifier.size(17.dp)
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

/**
 * কর্মচারী ও কর্মকর্তা ব্যবস্থাপনা ডায়ালগ (দপ্তরি, আয়া, নৈশপ্রহরী, হিসাব সহকারী, সভাপতি, ঠিকাদার ইত্যাদি)।
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerStaffDirectoryDialog(
    staffMembers: List<LedgerStaffMember>,
    onSaveStaffList: (List<LedgerStaffMember>) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("অফিস সহায়ক") }
    var mobile by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val designationPresets = remember {
        listOf("দপ্তরি", "আয়া", "নৈশপ্রহরী", "অফিস সহায়ক", "হিসাব সহকারী", "সভাপতি", "কমিটি সদস্য", "অতিথি শিক্ষক", "ঠিকাদার")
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
                .testTag("ledger_staff_directory_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("কর্মচারী ও কর্মকর্তা তালিকা", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TealDark)
                        Text("বেতন/ভাতা, বিল ও রসিদে সহজে লিংক ও কল/SMS করতে পারবেন", fontSize = 11.sp, color = SlateMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = TealSoft,
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    if (editingId == null) "নতুন কর্মচারী / কর্মকর্তা যোগ করুন" else "তথ্য সম্পাদনা",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TealDark
                                )
                            }
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("পূর্ণ নাম *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("ledger_staff_name_input")
                            )
                            OutlinedTextField(
                                value = designation,
                                onValueChange = { designation = it },
                                label = { Text("পদবি / ধরন") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                designationPresets.forEach { preset ->
                                    FilterChip(
                                        selected = designation == preset,
                                        onClick = { designation = preset },
                                        label = { Text(preset, fontSize = 10.5.sp) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = mobile,
                                    onValueChange = { mobile = it },
                                    label = { Text("মোবাইল") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    label = { Text("মন্তব্য / বিভাগ") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (editingId != null) {
                                    OutlinedButton(
                                        onClick = {
                                            editingId = null; name = ""; designation = "অফিস সহায়ক"; mobile = ""; note = ""
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                                    ) { Text("বাতিল") }
                                }
                                Button(
                                    onClick = {
                                        val cleanName = name.trim()
                                        if (cleanName.isBlank()) return@Button
                                        val updated = if (editingId == null) {
                                            listOf(
                                                LedgerStaffMember(
                                                    name = cleanName,
                                                    designation = designation.trim().ifBlank { "অফিস সহায়ক" },
                                                    mobile = mobile.trim(),
                                                    note = note.trim()
                                                )
                                            ) + staffMembers
                                        } else {
                                            staffMembers.map {
                                                if (it.id == editingId) it.copy(
                                                    name = cleanName,
                                                    designation = designation.trim().ifBlank { "অফিস সহায়ক" },
                                                    mobile = mobile.trim(),
                                                    note = note.trim()
                                                ) else it
                                            }
                                        }
                                        onSaveStaffList(updated)
                                        editingId = null; name = ""; designation = "অফিস সহায়ক"; mobile = ""; note = ""
                                    },
                                    enabled = name.isNotBlank(),
                                    modifier = Modifier.weight(1.3f).heightIn(min = 46.dp).testTag("ledger_save_staff_btn")
                                ) { Text(if (editingId == null) "তালিকায় যোগ করুন" else "আপডেট করুন") }
                            }
                        }
                    }

                    Text(
                        "সংরক্ষিত কর্মচারী ও কর্মকর্তা (${LedgerEngine.toBnDigits(staffMembers.size.toString())})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = SlateText
                    )
                    if (staffMembers.isEmpty()) {
                        Text("এখনো কোনো কর্মচারী বা কর্মকর্তা যোগ করা হয়নি", fontSize = 12.sp, color = SlateMuted)
                    } else {
                        staffMembers.forEach { member ->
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
                                        Text(member.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SlateText)
                                        Text(
                                            listOfNotNull(
                                                member.designation.takeIf { it.isNotBlank() },
                                                member.mobile.takeIf { it.isNotBlank() }?.let { LedgerEngine.toBnDigits(it) },
                                                member.note.takeIf { it.isNotBlank() }
                                            ).joinToString(" · "),
                                            fontSize = 11.sp,
                                            color = SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (member.mobile.isNotBlank()) {
                                        IconButton(
                                            onClick = { openDialer(ctx, member.mobile) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Icon(Icons.Rounded.Call, contentDescription = "কল করুন", tint = TealPrimary, modifier = Modifier.size(18.dp)) }
                                    }
                                    IconButton(
                                        onClick = {
                                            editingId = member.id
                                            name = member.name
                                            designation = member.designation
                                            mobile = member.mobile
                                            note = member.note
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) { Icon(Icons.Rounded.Edit, contentDescription = "এডিট", modifier = Modifier.size(18.dp)) }
                                    IconButton(
                                        onClick = { onSaveStaffList(staffMembers.filterNot { it.id == member.id }) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

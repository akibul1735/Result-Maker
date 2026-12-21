package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.EvaluatedLedgerRow
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerEntry
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerLocalStore
import com.kgps.result.LedgerPdfGen
import com.kgps.result.LedgerSummaryMode
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerBookDetailScreen(
    book: LedgerBook,
    students: List<Student>,
    settings: Settings,
    onUpdateBook: (LedgerBook) -> Unit,
    onDuplicateBook: (LedgerBook) -> Unit,
    onDeleteBook: (LedgerBook) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = ledgerAccentFor(book.accentKey)

    var selectedTab by remember { mutableIntStateOf(0) } // 0=কার্ড, 1=টেবিল, 2=সারাংশ
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var onlyUnpaidFilter by remember { mutableStateOf(false) }

    var menuOpen by remember { mutableStateOf(false) }
    var showColumnsDialog by remember { mutableStateOf(false) }
    var showClassPopulate by remember { mutableStateOf(false) }
    var showDeleteBookBiometric by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var creatingEntry by remember { mutableStateOf(false) }

    val studentsById = remember(students) { students.associateBy { it.id } }
    val allRows = remember(book) { LedgerEngine.evaluateRows(book) }
    val summary = remember(book, allRows) { LedgerEngine.summarizeBook(book, allRows) }

    val filteredRows = remember(allRows, searchQuery, selectedCategory, onlyUnpaidFilter, book, studentsById) {
        val q = searchQuery.trim().lowercase()
        allRows.filter { row ->
            if (onlyUnpaidFilter && !row.isUnpaid) return@filter false
            if (selectedCategory != null && book.categoryFieldId.isNotBlank()) {
                if (row.entry.values[book.categoryFieldId] != selectedCategory) return@filter false
            }
            if (q.isNotBlank()) {
                val hit = row.entry.values.values.any { v -> v.lowercase().contains(q) } ||
                    (book.studentFieldId.isNotBlank() && studentsById[row.entry.values[book.studentFieldId]]?.name?.lowercase()?.contains(q) == true)
                if (!hit) return@filter false
            }
            true
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SlateBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // শীর্ষ হেডার
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_detail_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    book.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (book.locked) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "লকড", tint = AmberNotice, modifier = Modifier.size(15.dp))
                                }
                            }
                            Text(
                                "${book.templateKind.shortTitleBn} · ${book.academicYear} · ${LedgerEngine.toBnDigits(summary.entryCount.toString())} এন্ট্রি",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                        IconButton(
                            onClick = { showColumnsDialog = true },
                            enabled = !book.locked,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_edit_columns_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "কলাম ও ফর্মুলা", tint = if (book.locked) SlateMuted else TealPrimary)
                        }
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_book_menu_btn")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "মেনু")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("PDF প্রিন্ট / শেয়ার") },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = TealPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.generateBookPdf(ctx, book, students, settings)
                                            }
                                            LedgerPdfGen.shareFile(ctx, file, "application/pdf", "${book.title} PDF")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("CSV / Excel এক্সপোর্ট") },
                                    leadingIcon = { Icon(Icons.Rounded.TableView, contentDescription = null, tint = EmeraldGrade) },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            val csv = withContext(Dispatchers.Default) {
                                                LedgerEngine.exportBookToCsv(book, students, settings)
                                            }
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.writeExportFile(ctx, book.title, "csv", csv)
                                            }
                                            LedgerPdfGen.shareFile(ctx, file, "text/csv", "${book.title} CSV")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("JSON ব্যাকআপ শেয়ার") },
                                    leadingIcon = { Icon(Icons.Rounded.DataObject, contentDescription = null, tint = SlateText) },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            val json = LedgerLocalStore.exportBookBackupJson(book)
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.writeExportFile(ctx, "${book.title}_backup", "json", json)
                                            }
                                            LedgerPdfGen.shareFile(ctx, file, "application/json", "হিসাব-বই ব্যাকআপ")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("নতুন কপি (Duplicate)") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onDuplicateBook(book)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (book.locked) "আনলক করুন" else "ভুল এডিট ঠেকাতে লক") },
                                    leadingIcon = { Icon(if (book.locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onUpdateBook(book.copy(locked = !book.locked, updatedAtMs = System.currentTimeMillis()))
                                        onShowMessage(if (!book.locked) "বইটি লক করা হয়েছে" else "বইটি আনলক হয়েছে")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (book.archived) "আর্কাইভ থেকে ফেরান" else "আর্কাইভ করুন") },
                                    leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onUpdateBook(book.copy(archived = !book.archived, updatedAtMs = System.currentTimeMillis()))
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("বইটি স্থায়ীভাবে মুছুন", color = RoseDanger) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = RoseDanger) },
                                    onClick = {
                                        menuOpen = false
                                        showDeleteBookBiometric = true
                                    }
                                )
                            }
                        }
                    }

                    // KPI সারাংশ সারি
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (book.balanceMode != LedgerBalanceMode.NONE) {
                            item { KpiPill("প্রারম্ভিক", LedgerEngine.formatMoneyBn(summary.openingBalanceMinor, book.unitLabel), SlateMuted, SlateBg) }
                        }
                        if (book.incomeFieldId.isNotBlank() || summary.totalIncomeMinor > 0L) {
                            item {
                                KpiPill(
                                    if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "মোট গ্রহণ" else "মোট জমা",
                                    LedgerEngine.formatMoneyBn(summary.totalIncomeMinor, book.unitLabel),
                                    EmeraldGrade, TealSoft
                                )
                            }
                        }
                        if (book.expenseFieldId.isNotBlank() || summary.totalExpenseMinor > 0L) {
                            item {
                                KpiPill(
                                    if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "মোট বিতরণ" else "মোট খরচ",
                                    LedgerEngine.formatMoneyBn(summary.totalExpenseMinor, book.unitLabel),
                                    RoseDanger, RoseBg
                                )
                            }
                        }
                        if (book.balanceMode != LedgerBalanceMode.NONE) {
                            item {
                                KpiPill(
                                    if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "বর্তমান স্টক" else "বর্তমান জের",
                                    LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel),
                                    if (summary.closingBalanceMinor < 0L) RoseDanger else palette.accent,
                                    if (summary.closingBalanceMinor < 0L) RoseBg else palette.softBg
                                )
                            }
                        }
                        if (book.dueFormulaFieldId.isNotBlank()) {
                            item {
                                KpiPill(
                                    "বাকি (${LedgerEngine.toBnDigits(summary.unpaidCount.toString())} জন)",
                                    LedgerEngine.formatMoneyBn(summary.totalDueMinor, book.unitLabel),
                                    AmberNotice, AmberBg
                                )
                            }
                        }
                    }

                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("কার্ড", fontSize = 12.5.sp) })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("টেবিল", fontSize = 12.5.sp) })
                        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("সারাংশ", fontSize = 12.5.sp) })
                    }
                }
            }

            if (selectedTab != 2) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("বিবরণ, নাম বা ভাউচার খুঁজুন…", fontSize = 12.5.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        if (book.studentFieldId.isNotBlank() && !book.locked) {
                            OutlinedButton(
                                onClick = { showClassPopulate = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_bulk_add_class_btn")
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("শ্রেণি", fontSize = 11.5.sp)
                            }
                        }
                    }
                    if (book.categories.isNotEmpty() || book.dueFormulaFieldId.isNotBlank() || book.paidFieldId.isNotBlank()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (book.dueFormulaFieldId.isNotBlank() || book.paidFieldId.isNotBlank()) {
                                item {
                                    FilterChip(
                                        selected = onlyUnpaidFilter,
                                        onClick = { onlyUnpaidFilter = !onlyUnpaidFilter },
                                        label = { Text("শুধু বাকি", fontSize = 11.sp) }
                                    )
                                }
                            }
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("সব খাত", fontSize = 11.sp) }
                                )
                            }
                            items(book.categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(cat, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> LedgerCardListView(
                    book = book,
                    rows = filteredRows,
                    studentsById = studentsById,
                    settings = settings,
                    onClickEntry = { if (!book.locked) editingEntry = it.entry }
                )
                1 -> LedgerTableView(
                    book = book,
                    rows = filteredRows,
                    studentsById = studentsById,
                    settings = settings,
                    onClickEntry = { if (!book.locked) editingEntry = it.entry }
                )
                2 -> LedgerSummaryBreakdownView(book = book, summary = summary)
            }
        }

        if (!book.locked) {
            ExtendedFloatingActionButton(
                onClick = { creatingEntry = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("নতুন এন্ট্রি") },
                containerColor = TealPrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("ledger_add_entry_fab")
            )
        }
    }

    if (creatingEntry || editingEntry != null) {
        LedgerEntryEditorDialog(
            book = book,
            existingEntry = editingEntry,
            students = students,
            settings = settings,
            onAddCategory = { newCat ->
                if (newCat !in book.categories) {
                    onUpdateBook(book.copy(categories = book.categories + newCat, updatedAtMs = System.currentTimeMillis()))
                }
            },
            onSave = { saved ->
                val updatedEntries = if (editingEntry == null) {
                    book.entries + saved
                } else {
                    book.entries.map { if (it.id == saved.id) saved else it }
                }
                onUpdateBook(book.copy(entries = updatedEntries, updatedAtMs = System.currentTimeMillis()))
                creatingEntry = false
                editingEntry = null
            },
            onDelete = { toDel ->
                onUpdateBook(book.copy(entries = book.entries.filterNot { it.id == toDel.id }, updatedAtMs = System.currentTimeMillis()))
                editingEntry = null
                onShowMessage("এন্ট্রি মুছে ফেলা হয়েছে")
            },
            onDismiss = {
                creatingEntry = false
                editingEntry = null
            }
        )
    }

    if (showColumnsDialog) {
        LedgerColumnsEditorDialog(
            book = book,
            onSaveBook = { updated ->
                onUpdateBook(updated)
                showColumnsDialog = false
                onShowMessage("কলাম ও সেটিংস আপডেট হয়েছে")
            },
            onDismiss = { showColumnsDialog = false }
        )
    }

    if (showClassPopulate) {
        LedgerClassPopulateDialog(
            book = book,
            students = students,
            settings = settings,
            onPopulate = { newEntries ->
                onUpdateBook(book.copy(entries = book.entries + newEntries, updatedAtMs = System.currentTimeMillis()))
                showClassPopulate = false
                onShowMessage("${LedgerEngine.toBnDigits(newEntries.size.toString())} জন শিক্ষার্থী যোগ হয়েছে")
            },
            onDismiss = { showClassPopulate = false }
        )
    }

    if (showDeleteBookBiometric) {
        BiometricDeleteConfirmDialog(
            title = "হিসাব-বই স্থায়ীভাবে মুছবেন?",
            description = "'${book.title}' এবং এর ভেতরের ${LedgerEngine.toBnDigits(book.entries.size.toString())}টি এন্ট্রি স্থায়ীভাবে মুছে যাবে।",
            confirmButtonTestTag = "ledger_confirm_delete_book_btn",
            onDismiss = { showDeleteBookBiometric = false },
            onConfirmedDelete = {
                showDeleteBookBiometric = false
                onDeleteBook(book)
            }
        )
    }
}

@Composable
private fun KpiPill(label: String, value: String, fg: Color, bg: Color) {
    Surface(
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, fontSize = 9.5.sp, color = fg.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
            Text(value, fontSize = 12.5.sp, color = fg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LedgerCardListView(
    book: LedgerBook,
    rows: List<EvaluatedLedgerRow>,
    studentsById: Map<String, Student>,
    settings: Settings,
    onClickEntry: (EvaluatedLedgerRow) -> Unit
) {
    if (rows.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(ledgerIconFor(book.templateKind), contentDescription = null, tint = SlateMuted.copy(alpha = 0.45f), modifier = Modifier.size(48.dp))
                Text("কোনো এন্ট্রি এখনো নেই", fontWeight = FontWeight.Bold, color = SlateText)
                Text("নিচের '+ নতুন এন্ট্রি' বাটনে ট্যাপ করে হিসাব শুরু করুন", fontSize = 12.sp, color = SlateMuted, textAlign = TextAlign.Center)
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(rows, key = { it.entry.id }) { row ->
            val titleField = book.fields.firstOrNull { it.id == book.primaryTitleFieldId } ?: book.visibleFields.firstOrNull()
            val titleTxt = titleField?.let { LedgerEngine.formatCellDisplay(book, it, row, studentsById, settings) } ?: "এন্ট্রি"
            val dateTxt = if (book.dateFieldId.isNotBlank()) row.entry.values[book.dateFieldId].orEmpty() else ""
            val catTxt = if (book.categoryFieldId.isNotBlank()) row.entry.values[book.categoryFieldId].orEmpty() else ""

            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (row.isUnpaid) AmberBorder else SlateOutline),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable { onClickEntry(row) }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(titleTxt, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (dateTxt.isNotBlank() || catTxt.isNotBlank()) {
                                Text(
                                    listOfNotNull(
                                        dateTxt.takeIf { it.isNotBlank() }?.let { LedgerEngine.toBnDigits(it) },
                                        catTxt.takeIf { it.isNotBlank() }
                                    ).joinToString(" · "),
                                    fontSize = 11.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (row.incomeMinor > 0L) {
                                Text("+${LedgerEngine.formatMoneyBn(row.incomeMinor, book.unitLabel)}", color = EmeraldGrade, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                            if (row.expenseMinor > 0L) {
                                Text("−${LedgerEngine.formatMoneyBn(row.expenseMinor, book.unitLabel)}", color = RoseDanger, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                            if (book.balanceMode != LedgerBalanceMode.NONE) {
                                Text(
                                    "জের ${LedgerEngine.formatMoneyBn(row.runningBalanceMinor, book.unitLabel)}",
                                    fontSize = 10.sp,
                                    color = TealDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    val extraFields = book.visibleFields.filter {
                        it.showInCard && it.id != book.primaryTitleFieldId && it.id != book.dateFieldId &&
                            it.id != book.categoryFieldId && it.id != book.incomeFieldId && it.id != book.expenseFieldId
                    }
                    if (extraFields.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            extraFields.take(3).forEach { ef ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ef.label, fontSize = 9.5.sp, color = SlateMuted, maxLines = 1)
                                    Text(
                                        LedgerEngine.formatCellDisplay(book, ef, row, studentsById, settings),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (ef.type == LedgerFieldType.FORMULA) TealDark else SlateText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerTableView(
    book: LedgerBook,
    rows: List<EvaluatedLedgerRow>,
    studentsById: Map<String, Student>,
    settings: Settings,
    onClickEntry: (EvaluatedLedgerRow) -> Unit
) {
    val fields = book.visibleFields
    val showBalance = book.balanceMode != LedgerBalanceMode.NONE
    val summary = remember(book, rows) { LedgerEngine.summarizeBook(book, rows) }
    val hScroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().horizontalScroll(hScroll).padding(horizontal = 12.dp, vertical = 4.dp)) {
        // হেডার
        Row(
            modifier = Modifier.clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)).background(TealPrimary).padding(vertical = 8.dp)
        ) {
            TableCell("ক্র.", 44.dp, Color.White, FontWeight.Bold, TextAlign.Center)
            fields.forEach { f ->
                val w = if (f.type == LedgerFieldType.TEXT || f.type == LedgerFieldType.STUDENT) 150.dp else 96.dp
                TableCell(f.label, w, Color.White, FontWeight.Bold, if (f.type.isNumericForFormula) TextAlign.End else TextAlign.Start)
            }
            if (showBalance) {
                TableCell(if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "চলমান স্টক" else "চলমান জের", 104.dp, Color.White, FontWeight.Bold, TextAlign.End)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 84.dp)) {
            itemsIndexed(rows, key = { _, r -> r.entry.id }) { idx, row ->
                Row(
                    modifier = Modifier
                        .background(if (idx % 2 == 0) MaterialTheme.colorScheme.surface else SlateBg)
                        .clickable { onClickEntry(row) }
                        .padding(vertical = 8.dp)
                ) {
                    TableCell(LedgerEngine.toBnDigits((idx + 1).toString()), 44.dp, SlateMuted, FontWeight.Medium, TextAlign.Center)
                    fields.forEach { f ->
                        val w = if (f.type == LedgerFieldType.TEXT || f.type == LedgerFieldType.STUDENT) 150.dp else 96.dp
                        val txt = LedgerEngine.formatCellDisplay(book, f, row, studentsById, settings)
                        val clr = when (f.type) {
                            LedgerFieldType.INCOME -> EmeraldGrade
                            LedgerFieldType.EXPENSE -> RoseDanger
                            LedgerFieldType.FORMULA -> TealDark
                            else -> SlateText
                        }
                        TableCell(txt, w, clr, if (f.type == LedgerFieldType.FORMULA) FontWeight.SemiBold else FontWeight.Normal, if (f.type.isNumericForFormula) TextAlign.End else TextAlign.Start)
                    }
                    if (showBalance) {
                        TableCell(LedgerEngine.formatMoneyBn(row.runningBalanceMinor, book.unitLabel), 104.dp, TealDark, FontWeight.Bold, TextAlign.End)
                    }
                }
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
            }

            item {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)).background(TealSoft).padding(vertical = 9.dp)
                ) {
                    TableCell("মোট", 44.dp, TealDark, FontWeight.Bold, TextAlign.Center)
                    fields.forEach { f ->
                        val w = if (f.type == LedgerFieldType.TEXT || f.type == LedgerFieldType.STUDENT) 150.dp else 96.dp
                        val sumTxt = when (f.summaryMode) {
                            LedgerSummaryMode.SUM -> LedgerEngine.formatNumberBn(summary.fieldTotals[f.id] ?: 0.0, isMoney = f.isMoneyFormatted, unitLabel = book.unitLabel, suffix = f.suffix)
                            LedgerSummaryMode.COUNT_TRUE -> "${LedgerEngine.toBnDigits((summary.fieldTrueCounts[f.id] ?: 0).toString())}টি"
                            else -> ""
                        }
                        TableCell(sumTxt, w, TealDark, FontWeight.Bold, TextAlign.End)
                    }
                    if (showBalance) {
                        TableCell(LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel), 104.dp, TealDark, FontWeight.Bold, TextAlign.End)
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCell(text: String, width: androidx.compose.ui.unit.Dp, color: Color, weight: FontWeight, align: TextAlign) {
    Text(
        text = text,
        color = color,
        fontWeight = weight,
        fontSize = 11.5.sp,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 6.dp)
    )
}

@Composable
private fun LedgerSummaryBreakdownView(book: LedgerBook, summary: com.kgps.result.LedgerBookSummary) {
    val maxCatTotal = (summary.categoryBreakdown.maxOfOrNull { it.totalMinor } ?: 1L).coerceAtLeast(1L)
    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("খাতভিত্তিক ব্রেকডাউন", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TealDark)
                    if (summary.categoryBreakdown.isEmpty()) {
                        Text("এখনো কোনো ডেটা নেই", fontSize = 12.sp, color = SlateMuted)
                    } else {
                        summary.categoryBreakdown.forEach { item ->
                            val frac = (item.totalMinor.toFloat() / maxCatTotal.toFloat()).coerceIn(0.03f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${item.category} (${LedgerEngine.toBnDigits(item.count.toString())})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    Text(LedgerEngine.formatMoneyBn(item.totalMinor, book.unitLabel), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(SlateBg)) {
                                    Box(modifier = Modifier.fillMaxWidth(frac).height(8.dp).clip(RoundedCornerShape(4.dp)).background(TealPrimary))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val sumFields = book.visibleFields.filter { it.summaryMode != LedgerSummaryMode.NONE }
            if (sumFields.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("কলামভিত্তিক মোট হিসাব", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TealDark)
                        sumFields.forEach { f ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(f.label, fontSize = 12.5.sp, color = SlateText)
                                val valStr = when (f.summaryMode) {
                                    LedgerSummaryMode.SUM -> LedgerEngine.formatNumberBn(summary.fieldTotals[f.id] ?: 0.0, isMoney = f.isMoneyFormatted, unitLabel = book.unitLabel, suffix = f.suffix)
                                    LedgerSummaryMode.AVG -> LedgerEngine.formatNumberBn(summary.fieldAverages[f.id] ?: 0.0, isMoney = f.isMoneyFormatted, unitLabel = book.unitLabel, suffix = f.suffix)
                                    LedgerSummaryMode.COUNT_TRUE -> "${LedgerEngine.toBnDigits((summary.fieldTrueCounts[f.id] ?: 0).toString())} টি"
                                    else -> "—"
                                }
                                Text(valStr, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                            }
                        }
                    }
                }
            }
        }
    }
}

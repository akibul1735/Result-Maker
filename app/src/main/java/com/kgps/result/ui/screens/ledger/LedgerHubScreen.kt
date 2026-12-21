package com.kgps.result.ui.screens.ledger

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerDatabase
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerLocalStore
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import java.util.UUID

/**
 * ব্যক্তিগত ইউনিভার্সাল স্কুল হিসাব খাতা — রুট কন্টেইনার।
 * শুধু ব্যবহারকারীর নিজের অ্যাকাউন্টে লোকাল অ্যাটমিক ফাইলে সংরক্ষিত থাকে।
 */
@Composable
fun LedgerRootScreen(
    ownerId: String,
    students: List<Student>,
    settings: Settings,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    var db by remember(ownerId) { mutableStateOf(LedgerLocalStore.load(ctx, ownerId)) }
    var activeBookId by remember { mutableStateOf<String?>(null) }

    val saveDb: (LedgerDatabase) -> Unit = { next ->
        db = LedgerLocalStore.save(ctx, ownerId, next)
    }

    val activeBook = remember(db, activeBookId) {
        activeBookId?.let { id -> db.books.firstOrNull { it.id == id } }
    }

    BackHandler(enabled = activeBook != null) {
        activeBookId = null
    }

    if (activeBook != null) {
        LedgerBookDetailScreen(
            book = activeBook,
            students = students,
            settings = settings,
            onUpdateBook = { updated ->
                saveDb(db.copy(books = db.books.map { if (it.id == updated.id) updated else it }))
            },
            onDuplicateBook = { src ->
                val copy = src.copy(
                    id = "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                    title = "${src.title} (কপি)",
                    entries = emptyList(),
                    locked = false,
                    archived = false,
                    createdAtMs = System.currentTimeMillis(),
                    updatedAtMs = System.currentTimeMillis()
                )
                saveDb(db.copy(books = listOf(copy) + db.books))
                activeBookId = copy.id
                onShowMessage("নতুন কপি তৈরি হয়েছে (খালি এন্ট্রিসহ)")
            },
            onDeleteBook = { target ->
                saveDb(db.copy(books = db.books.filterNot { it.id == target.id }))
                activeBookId = null
                onShowMessage("'${target.title}' মুছে ফেলা হয়েছে")
            },
            onShowMessage = onShowMessage,
            onBack = { activeBookId = null }
        )
    } else {
        LedgerHubScreen(
            db = db,
            defaultYear = settings.year.ifBlank { "২০২৬" },
            onCreateBook = { newBook ->
                saveDb(db.copy(books = listOf(newBook) + db.books))
                activeBookId = newBook.id
                onShowMessage("'${newBook.title}' তৈরি হয়েছে")
            },
            onImportBook = { imported ->
                saveDb(db.copy(books = listOf(imported) + db.books))
                activeBookId = imported.id
                onShowMessage("'${imported.title}' ইমপোর্ট হয়েছে")
            },
            onOpenBook = { activeBookId = it.id },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun LedgerHubScreen(
    db: LedgerDatabase,
    defaultYear: String,
    onCreateBook: (LedgerBook) -> Unit,
    onImportBook: (LedgerBook) -> Unit,
    onOpenBook: (LedgerBook) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(0) } // 0=চালু, 1=সব, 2=আর্কাইভ
    var showTemplatePicker by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("ফাইল পড়া যায়নি")
            val imported = LedgerLocalStore.importBookBackupJson(raw)
                ?: error("সঠিক হিসাব-বই ব্যাকআপ ফাইল নয়")
            onImportBook(imported)
        }.onFailure { e ->
            onShowMessage(e.localizedMessage ?: "ইমপোর্ট ব্যর্থ হয়েছে")
        }
    }

    val moneyBooks = remember(db.books) {
        db.books.filter { !it.archived && it.unitLabel == "৳" && it.balanceMode == LedgerBalanceMode.MONEY_FLOW }
    }
    val combinedBalance = remember(moneyBooks) {
        moneyBooks.sumOf { LedgerEngine.summarizeBook(it).closingBalanceMinor }
    }
    val activeCount = remember(db.books) { db.books.count { !it.archived } }

    val visibleBooks = remember(db.books, searchQuery, filterMode) {
        val q = searchQuery.trim().lowercase()
        db.books.filter { b ->
            val modeOk = when (filterMode) {
                0 -> !b.archived
                2 -> b.archived
                else -> true
            }
            val queryOk = q.isBlank() || b.title.lowercase().contains(q) || b.templateKind.titleBn.lowercase().contains(q)
            modeOk && queryOk
        }.sortedByDescending { it.updatedAtMs }
    }

    Box(modifier = Modifier.fillMaxSize().background(SlateBg), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 920.dp).fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // হিরো সারাংশ কার্ড
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(HeroTealGradientColors), RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("ব্যক্তিগত হিসাব খাতা", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text("শুধু আপনার ফোনে", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            Text(
                                LedgerEngine.formatMoneyBn(combinedBalance, "৳"),
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "সক্রিয় ক্যাশবুক জের · মোট চালু হিসাব-বই: ${LedgerEngine.toBnDigits(activeCount.toString())}টি",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                // সার্চ ও ইমপোর্ট
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("হিসাব-বই খুঁজুন…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(52.dp).testTag("ledger_import_json_btn")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = "ব্যাকআপ ইমপোর্ট", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // ফিল্টার চিপ
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text("চালু (${LedgerEngine.toBnDigits(activeCount.toString())})") }) }
                        item { FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("সব (${LedgerEngine.toBnDigits(db.books.size.toString())})") }) }
                        item { FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text("আর্কাইভ (${LedgerEngine.toBnDigits(db.books.count { it.archived }.toString())})") }) }
                    }
                }

                if (visibleBooks.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("এখনো কোনো হিসাব-বই তৈরি করা হয়নি", fontWeight = FontWeight.Bold, color = SlateText)
                                Text(
                                    "স্লিপ ক্যাশবুক, শিক্ষার্থী ফি আদায়, বাজেট বনাম খরচ, স্টক রেজিস্টার বা সম্পূর্ণ কাস্টম হিসাব-বই বানাতে নিচের বাটনে ট্যাপ করুন।",
                                    fontSize = 12.sp,
                                    color = SlateMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(visibleBooks, key = { it.id }) { book ->
                        val summary = remember(book) { LedgerEngine.summarizeBook(book) }
                        val palette = ledgerAccentFor(book.accentKey)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, SlateOutline),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBook(book) }
                                .testTag("ledger_book_card_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(color = palette.softBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(46.dp)) {
                                    Icon(
                                        imageVector = ledgerIconFor(book.templateKind),
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.padding(11.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            book.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (book.locked) {
                                            Icon(Icons.Rounded.Lock, contentDescription = "লকড", tint = AmberNotice, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        "${book.templateKind.shortTitleBn} · ${book.academicYear} · ${LedgerEngine.toBnDigits(summary.entryCount.toString())} এন্ট্রি",
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val highlightMinor = when {
                                        book.balanceMode != LedgerBalanceMode.NONE -> summary.closingBalanceMinor
                                        book.dueFormulaFieldId.isNotBlank() -> summary.totalIncomeMinor
                                        summary.totalExpenseMinor > 0L -> summary.totalExpenseMinor
                                        else -> summary.totalIncomeMinor
                                    }
                                    val highlightLabel = when {
                                        book.balanceMode == LedgerBalanceMode.STOCK_FLOW -> "স্টক"
                                        book.balanceMode == LedgerBalanceMode.MONEY_FLOW -> "জের"
                                        book.dueFormulaFieldId.isNotBlank() -> "আদায়"
                                        summary.totalExpenseMinor > 0L -> "মোট ব্যয়"
                                        else -> "মোট"
                                    }
                                    Text(highlightLabel, fontSize = 9.5.sp, color = SlateMuted)
                                    Text(
                                        LedgerEngine.formatMoneyBn(highlightMinor, book.unitLabel),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            highlightMinor < 0L -> RoseDanger
                                            book.balanceMode == LedgerBalanceMode.MONEY_FLOW -> TealDark
                                            else -> EmeraldGrade
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showTemplatePicker = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("নতুন হিসাব-বই") },
            containerColor = TealPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("ledger_new_book_fab")
        )
    }

    if (showTemplatePicker) {
        LedgerTemplatePickerDialog(
            defaultYear = defaultYear,
            onCreate = { created ->
                showTemplatePicker = false
                onCreateBook(created)
            },
            onDismiss = { showTemplatePicker = false }
        )
    }
}

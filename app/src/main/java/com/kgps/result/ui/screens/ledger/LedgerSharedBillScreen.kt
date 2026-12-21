package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerLocalStore
import com.kgps.result.LedgerPdfGen
import com.kgps.result.LedgerTemplates
import com.kgps.result.LinkedTeacherOption
import com.kgps.result.Settings
import com.kgps.result.SharedBillMemberRow
import com.kgps.result.SharedBillMonth
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoSoft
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

/**
 * মাসিক যৌথ বিল ও বণ্টন স্ক্রিন — ঠিক স্প্রেডশিট ছকের মতো:
 * নাম | আগের ব্যালান্স | এই মাসে দিয়েছি | এই মাসের ভাগ | নতুন ব্যালান্স
 * মোট সারি + To <বিলদাতা/হেড ম্যাডাম> | দেয়া বাকি সারি।
 */
@Composable
fun LedgerSharedBillScreen(
    book: LedgerBook,
    settings: Settings,
    allTeachersAndStaff: List<LinkedTeacherOption>,
    onUpdateBook: (LedgerBook) -> Unit,
    onDuplicateBook: (LedgerBook) -> Unit,
    onDeleteBook: (LedgerBook) -> Unit,
    onOpenStaffDirectory: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val months = remember(book.sharedBillMonths) {
        book.sharedBillMonths.ifEmpty {
            listOf(SharedBillMonth(monthLabel = LedgerEngine.currentBanglaMonthName(), dateLabel = LedgerTemplates.todayIso()))
        }
    }
    var monthIdx by remember(book.id, months.size) { mutableIntStateOf(months.lastIndex.coerceAtLeast(0)) }
    val activeMonth = months.getOrElse(monthIdx.coerceIn(0, months.lastIndex)) { months.last() }

    val peopleById = remember(allTeachersAndStaff) { allTeachersAndStaff.associateBy { it.id } }
    val peopleByName = remember(allTeachersAndStaff) { allTeachersAndStaff.associateBy { it.name.trim().lowercase() } }

    var menuOpen by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<SharedBillMemberRow?>(null) }
    var showAddMember by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showMonthSettings by remember { mutableStateOf(false) }
    var showDeleteBiometric by remember { mutableStateOf(false) }

    val updateMonth: (SharedBillMonth) -> Unit = { updated ->
        val nextMonths = if (book.sharedBillMonths.isEmpty()) {
            listOf(updated)
        } else {
            book.sharedBillMonths.mapIndexed { i, m -> if (m.id == updated.id || i == monthIdx) updated else m }
        }
        onUpdateBook(book.copy(sharedBillMonths = nextMonths, updatedAtMs = System.currentTimeMillis()))
    }

    val createNextMonthRollover: () -> Unit = {
        val next = LedgerEngine.rolloverSharedBillNextMonth(activeMonth)
        val nextMonths = book.sharedBillMonths + next
        onUpdateBook(book.copy(sharedBillMonths = nextMonths, updatedAtMs = System.currentTimeMillis()))
        monthIdx = nextMonths.lastIndex
        onShowMessage("${next.monthLabel} মাস তৈরি হয়েছে (আগের জেরসহ)")
    }

    Box(modifier = Modifier.fillMaxSize().background(SlateBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // শীর্ষ বার
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("shared_bill_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(book.title, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (book.locked) Icon(Icons.Rounded.Lock, contentDescription = "লকড", tint = AmberNotice, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                "${activeMonth.monthLabel} · To ${activeMonth.payerName} · ${LedgerEngine.toBnDigits(activeMonth.rows.size.toString())} জন",
                                fontSize = 11.sp, color = SlateMuted
                            )
                        }
                        IconButton(
                            onClick = { showMonthSettings = true },
                            enabled = !book.locked,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "মাস ও বিলদাতা", tint = if (book.locked) SlateMuted else TealPrimary)
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "মেনু")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("PDF প্রিন্ট / শেয়ার (${activeMonth.monthLabel})") },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = TealPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.generateSharedBillPdf(ctx, book, activeMonth, settings)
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
                                            val csv = LedgerEngine.exportSharedBillCsv(book, activeMonth)
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.writeExportFile(ctx, "${book.title}_${activeMonth.monthLabel}", "csv", csv)
                                            }
                                            LedgerPdfGen.shareFile(ctx, file, "text/csv", "${book.title} CSV")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("JSON ব্যাকআপ শেয়ার") },
                                    leadingIcon = { Icon(Icons.Rounded.DataObject, contentDescription = null) },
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
                                    text = { Text("কর্মচারী / কর্মকর্তা তালিকা") },
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = TealPrimary) },
                                    onClick = { menuOpen = false; onOpenStaffDirectory() }
                                )
                                DropdownMenuItem(
                                    text = { Text("নতুন কপি (Duplicate)") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                    onClick = { menuOpen = false; onDuplicateBook(book) }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (book.locked) "আনলক করুন" else "ভুল এডিট ঠেকাতে লক") },
                                    leadingIcon = { Icon(if (book.locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onUpdateBook(book.copy(locked = !book.locked, updatedAtMs = System.currentTimeMillis()))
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
                                    onClick = { menuOpen = false; showDeleteBiometric = true }
                                )
                            }
                        }
                    }

                    // মাস নির্বাচক Dropdown + পরবর্তী মাস (জেরসহ)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { if (monthIdx > 0) monthIdx-- },
                            enabled = monthIdx > 0,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের মাস") }

                        LedgerSelectDropdown(
                            label = "মাস",
                            options = months.indices.toList(),
                            selectedOption = monthIdx.coerceIn(0, months.lastIndex),
                            optionLabel = { i -> "${months[i].monthLabel}${months[i].dateLabel.takeIf { it.isNotBlank() }?.let { " (${LedgerEngine.toBnDigits(it)})" }.orEmpty()}" },
                            onSelect = { monthIdx = it },
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = { if (monthIdx < months.lastIndex) monthIdx++ },
                            enabled = monthIdx < months.lastIndex,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের মাস") }

                        if (!book.locked) {
                            OutlinedButton(
                                onClick = createNextMonthRollover,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("shared_bill_next_month_btn")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("নতুন মাস", fontSize = 11.sp)
                            }
                        }
                    }

                    // KPI পিল সারি
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item { SbKpiPill("মোট দিয়েছি", LedgerEngine.formatMoneyBn(activeMonth.totalPaidMinor, book.unitLabel), EmeraldGrade, TealSoft) }
                        item { SbKpiPill("মোট ভাগ/বিল", LedgerEngine.formatMoneyBn(activeMonth.totalShareMinor, book.unitLabel), TealDark, SlateBg) }
                        item {
                            SbKpiPill(
                                "নতুন ব্যালান্স",
                                LedgerEngine.formatMoneyBn(activeMonth.totalNewBalanceMinor, book.unitLabel),
                                if (activeMonth.totalNewBalanceMinor < 0L) RoseDanger else EmeraldGrade,
                                if (activeMonth.totalNewBalanceMinor < 0L) RoseBg else TealSoft
                            )
                        }
                        item {
                            SbKpiPill(
                                "To ${activeMonth.payerName}",
                                LedgerEngine.formatMoneyBn(activeMonth.effectiveSettledToPayerMinor, book.unitLabel),
                                TealDark, IndigoSoft
                            )
                        }
                        item {
                            SbKpiPill(
                                "দেয়া বাকি",
                                LedgerEngine.formatMoneyBn(activeMonth.remainingToPayerMinor, book.unitLabel),
                                if (activeMonth.remainingToPayerMinor != 0L) AmberNotice else EmeraldGrade,
                                if (activeMonth.remainingToPayerMinor != 0L) AmberBg else TealSoft
                            )
                        }
                    }
                }
            }

            // দ্রুত অ্যাকশন সারি: বিল ভাগ করুন + সদস্য যোগ
            if (!book.locked) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showSplitDialog = true },
                        enabled = activeMonth.rows.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("shared_bill_split_btn")
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("বিল ভাগ করুন", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { showAddMember = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("shared_bill_add_member_btn")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("সদস্য যোগ", fontSize = 12.sp)
                    }
                }
            }

            // স্প্রেডশিট ছকের মতো বোর্ডার্ড টেবিল
            val hScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalScroll(hScroll)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                // মাস শিরোনাম ব্যানার
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .background(TealDark)
                        .width(490.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(activeMonth.monthLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                    if (activeMonth.dateLabel.isNotBlank()) {
                        Text(LedgerEngine.toBnDigits(activeMonth.dateLabel), color = Color.White.copy(alpha = 0.85f), fontSize = 11.5.sp)
                    }
                }
                // টেবিল হেডার
                Row(modifier = Modifier.background(TealPrimary)) {
                    SbCell("নাম", 122.dp, Color.White, FontWeight.Bold, TextAlign.Start)
                    SbCell("আগের ব্যালান্স", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
                    SbCell("এই মাসে দিয়েছি", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
                    SbCell("এই মাসের ভাগ", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
                    SbCell("নতুন ব্যালান্স", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
                }

                LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 28.dp)) {
                    if (activeMonth.rows.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.width(490.dp).padding(vertical = 2.dp)
                            ) {
                                Text(
                                    "এখনো কোনো সদস্য নেই। উপরের 'সদস্য যোগ' বাটনে ট্যাপ করে শিক্ষক, কর্মচারী বা কাস্টম নাম যোগ করুন।",
                                    fontSize = 12.sp, color = SlateMuted, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(activeMonth.rows, key = { _, r -> r.id }) { idx, row ->
                            val isPayer = row.name.equals(activeMonth.payerName, ignoreCase = true) ||
                                (activeMonth.payerPersonId.isNotBlank() && row.personId == activeMonth.payerPersonId)
                            Row(
                                modifier = Modifier
                                    .background(if (idx % 2 == 0) MaterialTheme.colorScheme.surface else SlateBg)
                                    .clickable(enabled = !book.locked) { editingMember = row }
                            ) {
                                SbCell(if (isPayer) "${row.name} ★" else row.name, 122.dp, if (isPayer) TealDark else SlateText, if (isPayer) FontWeight.Bold else FontWeight.Medium, TextAlign.Start)
                                SbCell(LedgerEngine.formatMoneyBn(row.prevBalanceMinor, book.unitLabel), 92.dp, if (row.prevBalanceMinor < 0L) RoseDanger else SlateText, FontWeight.Normal, TextAlign.End)
                                SbCell(if (row.paidMinor == 0L) "" else LedgerEngine.formatMoneyBn(row.paidMinor, book.unitLabel), 92.dp, if (row.paidMinor < 0L) RoseDanger else EmeraldGrade, FontWeight.SemiBold, TextAlign.End)
                                SbCell(if (row.shareMinor == 0L) "" else LedgerEngine.formatMoneyBn(row.shareMinor, book.unitLabel), 92.dp, SlateText, FontWeight.Normal, TextAlign.End)
                                SbCell(LedgerEngine.formatMoneyBn(row.newBalanceMinor, book.unitLabel), 92.dp, if (row.newBalanceMinor < 0L) RoseDanger else TealDark, FontWeight.Bold, TextAlign.End)
                            }
                        }

                        // মোট সারি
                        item {
                            Row(modifier = Modifier.background(TealSoft)) {
                                SbCell("মোট", 214.dp, TealDark, FontWeight.ExtraBold, TextAlign.Center)
                                SbCell(LedgerEngine.formatMoneyBn(activeMonth.totalPaidMinor, book.unitLabel), 92.dp, TealDark, FontWeight.ExtraBold, TextAlign.End)
                                SbCell(LedgerEngine.formatMoneyBn(activeMonth.totalShareMinor, book.unitLabel), 92.dp, TealDark, FontWeight.ExtraBold, TextAlign.End)
                                SbCell(
                                    LedgerEngine.formatMoneyBn(activeMonth.totalNewBalanceMinor, book.unitLabel),
                                    92.dp,
                                    if (activeMonth.totalNewBalanceMinor < 0L) RoseDanger else TealDark,
                                    FontWeight.ExtraBold,
                                    TextAlign.End
                                )
                            }
                        }

                        // To <বিলদাতা/হেড ম্যাডাম> সারি
                        item {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                                    .background(IndigoSoft)
                                    .clickable(enabled = !book.locked) { showMonthSettings = true }
                            ) {
                                SbCell("To ${activeMonth.payerName}", 214.dp, TealDark, FontWeight.ExtraBold, TextAlign.Center)
                                SbCell(LedgerEngine.formatMoneyBn(activeMonth.effectiveSettledToPayerMinor, book.unitLabel), 92.dp, TealDark, FontWeight.ExtraBold, TextAlign.End)
                                SbCell("দেয়া বাকি", 92.dp, SlateText, FontWeight.Bold, TextAlign.Center)
                                SbCell(
                                    LedgerEngine.formatMoneyBn(activeMonth.remainingToPayerMinor, book.unitLabel),
                                    92.dp,
                                    if (activeMonth.remainingToPayerMinor != 0L) AmberNotice else EmeraldGrade,
                                    FontWeight.ExtraBold,
                                    TextAlign.End
                                )
                            }
                        }

                        // কথায় টাকা + নোট
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.width(490.dp).padding(top = 10.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        "মোট আদায় (কথায়): ${LedgerEngine.amountInWordsBn(activeMonth.totalPaidMinor, book.unitLabel)}",
                                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TealDark
                                    )
                                    if (activeMonth.totalMemberDueMinor > 0L) {
                                        Text(
                                            "বাকি আছে: ${LedgerEngine.toBnDigits(activeMonth.unpaidMemberCount.toString())} জন · মোট ${LedgerEngine.formatMoneyBn(activeMonth.totalMemberDueMinor, book.unitLabel)}",
                                            fontSize = 11.5.sp, color = RoseDanger, fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text("★ চিহ্নিত ব্যক্তি এই মাসের বিলদাতা (ট্যাপ করে যেকোনো সারি এডিট করুন)", fontSize = 10.5.sp, color = SlateMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingMember?.let { member ->
        val linked = peopleById[member.personId] ?: peopleByName[member.name.trim().lowercase()]
        val reminder = LedgerEngine.buildSharedBillReminderBn(
            schoolName = settings.school.ifBlank { "বিদ্যালয়" },
            bookTitle = book.title,
            month = activeMonth,
            member = member,
            unitLabel = book.unitLabel
        )
        SharedBillMemberEditDialog(
            member = member,
            unitLabel = book.unitLabel,
            linkedMobile = linked?.mobile.orEmpty(),
            reminderMessage = reminder,
            onSave = { updated ->
                updateMonth(activeMonth.copy(rows = activeMonth.rows.map { if (it.id == updated.id) updated else it }))
                editingMember = null
            },
            onDelete = { toDel ->
                updateMonth(activeMonth.copy(rows = activeMonth.rows.filterNot { it.id == toDel.id }))
                editingMember = null
                onShowMessage("${toDel.name} তালিকা থেকে সরানো হয়েছে")
            },
            onDismiss = { editingMember = null }
        )
    }

    if (showAddMember) {
        SharedBillAddMemberDialog(
            existingNamesLower = activeMonth.rows.map { it.name.trim().lowercase() }.toSet(),
            allTeachersAndStaff = allTeachersAndStaff,
            unitLabel = book.unitLabel,
            onAddMembers = { added ->
                updateMonth(activeMonth.copy(rows = activeMonth.rows + added))
                showAddMember = false
                onShowMessage("${LedgerEngine.toBnDigits(added.size.toString())} জন সদস্য যোগ হয়েছে")
            },
            onDismiss = { showAddMember = false }
        )
    }

    if (showSplitDialog) {
        SharedBillSplitDialog(
            month = activeMonth,
            unitLabel = book.unitLabel,
            onApplySplit = { totalMinor, pName, pId, nextRows ->
                updateMonth(
                    activeMonth.copy(
                        totalBillMinor = totalMinor,
                        payerName = pName,
                        payerPersonId = pId,
                        rows = nextRows
                    )
                )
                showSplitDialog = false
                onShowMessage("সবার মাঝে বিল ভাগ করে বসানো হয়েছে")
            },
            onDismiss = { showSplitDialog = false }
        )
    }

    if (showMonthSettings) {
        SharedBillMonthSettingsDialog(
            month = activeMonth,
            unitLabel = book.unitLabel,
            allTeachersAndStaff = allTeachersAndStaff,
            onSave = { updated ->
                updateMonth(updated)
                showMonthSettings = false
                onShowMessage("মাস ও বিলদাতার তথ্য আপডেট হয়েছে")
            },
            onDismiss = { showMonthSettings = false }
        )
    }

    if (showDeleteBiometric) {
        BiometricDeleteConfirmDialog(
            title = "যৌথ বিল বইটি স্থায়ীভাবে মুছবেন?",
            description = "'${book.title}' এবং এর সব মাসের হিসাব স্থায়ীভাবে মুছে যাবে।",
            confirmButtonTestTag = "shared_bill_confirm_delete_btn",
            onDismiss = { showDeleteBiometric = false },
            onConfirmedDelete = {
                showDeleteBiometric = false
                onDeleteBook(book)
            }
        )
    }
}

@Composable
private fun SbKpiPill(label: String, value: String, fg: Color, bg: Color) {
    Surface(color = bg, border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)), shape = RoundedCornerShape(10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(label, fontSize = 9.5.sp, color = fg.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
            Text(value, fontSize = 12.sp, color = fg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SbCell(text: String, width: Dp, color: Color, weight: FontWeight, align: TextAlign) {
    Box(
        modifier = Modifier
            .width(width)
            .heightIn(min = 42.dp)
            .border(0.5.dp, SlateOutline)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        contentAlignment = when (align) {
            TextAlign.End -> Alignment.CenterEnd
            TextAlign.Center -> Alignment.Center
            else -> Alignment.CenterStart
        }
    ) {
        Text(
            text = text,
            color = color,
            fontWeight = weight,
            fontSize = 12.sp,
            textAlign = align,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

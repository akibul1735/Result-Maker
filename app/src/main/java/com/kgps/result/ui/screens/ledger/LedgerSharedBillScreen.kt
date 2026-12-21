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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.graphics.Brush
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
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.IndigoOffice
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
 * স্মার্ট মাসিক যৌথ বিল ও বণ্টন সিস্টেম:
 * - ডিফল্ট "স্মার্ট কার্ড" ভিউ: যে কেউ এক নজরে বুঝতে পারবে বিল কে দিয়েছেন, কার কত বাকি/পরিশোধিত,
 *   এবং এক ট্যাপে "পূর্ণ জমা" বা রিমাইন্ডার পাঠানো যাবে (Undo সুবিধাসহ)।
 * - ঐচ্ছিক "ছক / টেবিল" ভিউ: স্প্রেডশিট স্টাইলে মোট ও To বিলদাতা সারাংশ একসাথে দেখার জন্য।
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val snackbarHostState = remember { SnackbarHostState() }

    val months = remember(book.sharedBillMonths) {
        book.sharedBillMonths.ifEmpty {
            listOf(SharedBillMonth(monthLabel = LedgerEngine.currentBanglaMonthName(), dateLabel = LedgerTemplates.todayIso()))
        }
    }
    var monthIdx by remember(book.id, months.size) { mutableIntStateOf(months.lastIndex.coerceAtLeast(0)) }
    val activeMonth = months.getOrElse(monthIdx.coerceIn(0, months.lastIndex)) { months.last() }

    var viewTab by remember { mutableIntStateOf(0) } // 0=স্মার্ট কার্ড, 1=ছক / টেবিল
    var memberFilter by remember { mutableIntStateOf(0) } // 0=সবাই, 1=বাকি আছে, 2=পরিশোধিত, 3=অগ্রিম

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

    val markMemberFullPaid: (SharedBillMemberRow) -> Unit = { member ->
        val prevSnapshot = activeMonth
        val needed = member.shareMinor - member.prevBalanceMinor
        val nextRow = member.copy(paidMinor = needed)
        updateMonth(activeMonth.copy(rows = activeMonth.rows.map { if (it.id == member.id) nextRow else it }))
        scope.launch {
            val res = snackbarHostState.showSnackbar(
                message = "${member.name}-এর পূর্ণ জমা (${LedgerEngine.formatMoneyBn(needed, book.unitLabel)}) রেকর্ড হয়েছে",
                actionLabel = "ফিরিয়ে আনুন",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                updateMonth(prevSnapshot)
            }
        }
    }

    val createNextMonthRollover: () -> Unit = {
        val next = LedgerEngine.rolloverSharedBillNextMonth(activeMonth)
        val nextMonths = book.sharedBillMonths + next
        onUpdateBook(book.copy(sharedBillMonths = nextMonths, updatedAtMs = System.currentTimeMillis()))
        monthIdx = nextMonths.lastIndex
        onShowMessage("${next.monthLabel} মাস তৈরি হয়েছে — আগের বাকি জের ও ভাগ স্বয়ংক্রিয়ভাবে চলে এসেছে")
    }

    val filteredMembers = remember(activeMonth.rows, memberFilter) {
        when (memberFilter) {
            1 -> activeMonth.rows.filter { it.newBalanceMinor < 0L }
            2 -> activeMonth.rows.filter { it.newBalanceMinor == 0L }
            3 -> activeMonth.rows.filter { it.newBalanceMinor > 0L }
            else -> activeMonth.rows
        }
    }

    val expectedToCollect = remember(activeMonth) {
        activeMonth.rows.sumOf { (it.shareMinor - it.prevBalanceMinor).coerceAtLeast(0L) }
    }
    val collectProgress = remember(activeMonth, expectedToCollect) {
        if (expectedToCollect <= 0L) {
            if (activeMonth.unpaidMemberCount == 0 && activeMonth.rows.isNotEmpty()) 1f else 0f
        } else {
            (activeMonth.totalPaidMinor.toFloat() / expectedToCollect.toFloat()).coerceIn(0f, 1f)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SlateBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // শীর্ষ অ্যাপ বার
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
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
                                "${activeMonth.monthLabel} · বিলদাতা: ${activeMonth.payerName}",
                                fontSize = 11.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis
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
                                    text = { Text("PDF রিপোর্ট / শেয়ার (${activeMonth.monthLabel})") },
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

                    // মাস নির্বাচক Dropdown + নতুন মাস (জেরসহ)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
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

                    PrimaryTabRow(selectedTabIndex = viewTab) {
                        Tab(selected = viewTab == 0, onClick = { viewTab = 0 }, text = { Text("স্মার্ট কার্ড", fontSize = 12.5.sp) })
                        Tab(selected = viewTab == 1, onClick = { viewTab = 1 }, text = { Text("ছক / টেবিল", fontSize = 12.5.sp) })
                    }
                }
            }

            if (viewTab == 0) {
                // স্মার্ট কার্ড ভিউ — সহজবোধ্য বাংলা সারাংশ + সদস্য কার্ড
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // ১) সহজ ভাষায় হিরো সেটেলমেন্ট কার্ড
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(HeroTealGradientColors), RoundedCornerShape(18.dp))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${activeMonth.monthLabel} মাসের বিল সারাংশ",
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "বিল দিয়েছেন: ${activeMonth.payerName}",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        onClick = { if (!book.locked) showMonthSettings = true },
                                        color = Color.White.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            "হিসাব বদলান",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // ৩টি পরিষ্কার ব্লক (কোনো বিভ্রান্তিকর মাইনাস চিহ্ন নেই!)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HeroStatBox(
                                        label = "এই মাসের বিল",
                                        value = LedgerEngine.formatMoneyBn(activeMonth.totalShareMinor, book.unitLabel),
                                        sub = "${LedgerEngine.toBnDigits(activeMonth.rows.size.toString())} জন সদস্য",
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatBox(
                                        label = "মোট আদায়",
                                        value = LedgerEngine.formatMoneyBn(activeMonth.totalPaidMinor, book.unitLabel),
                                        sub = if (expectedToCollect > 0L) "প্রাপ্য ${LedgerEngine.formatMoneyBn(expectedToCollect, book.unitLabel)}" else "জমা হয়েছে",
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeroStatBox(
                                        label = "সদস্যদের বাকি",
                                        value = LedgerEngine.formatMoneyBn(activeMonth.totalMemberDueMinor, book.unitLabel),
                                        sub = if (activeMonth.unpaidMemberCount == 0 && activeMonth.rows.isNotEmpty()) "সব পরিশোধিত" else "${LedgerEngine.toBnDigits(activeMonth.unpaidMemberCount.toString())} জন বাকি",
                                        highlightWarn = activeMonth.totalMemberDueMinor > 0L,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // আদায়ের অগ্রগতি বার
                                if (activeMonth.rows.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                "আদায়ের অগ্রগতি",
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 10.5.sp
                                            )
                                            Text(
                                                "${LedgerEngine.toBnDigits((collectProgress * 100).toInt().toString())}%",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White.copy(alpha = 0.25f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(collectProgress.coerceAtLeast(0.02f))
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.White)
                                            )
                                        }
                                    }
                                }

                                // বিলদাতার (ম্যাডাম) পাওনা পরিশোধের সহজ বাংলা স্ট্যাটাস
                                val rem = activeMonth.remainingToPayerMinor
                                val statusText = when {
                                    rem == 0L -> "${activeMonth.payerName}-এর হিসাব পরিশোধিত (দেয়া বাকি নেই)"
                                    rem > 0L -> "আদায় থেকে ${activeMonth.payerName}-কে আরও ${LedgerEngine.formatMoneyBn(rem, book.unitLabel)} দেওয়া বাকি"
                                    else -> "${activeMonth.payerName}-কে ${LedgerEngine.formatMoneyBn(-rem, book.unitLabel)} বেশি দেওয়া হয়েছে"
                                }
                                Surface(
                                    color = if (rem == 0L) Color.White.copy(alpha = 0.18f) else AmberBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = !book.locked) { showMonthSettings = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            if (rem == 0L) Icons.Rounded.Verified else Icons.Rounded.HourglassTop,
                                            contentDescription = null,
                                            tint = if (rem == 0L) Color.White else AmberNotice,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            statusText,
                                            color = if (rem == 0L) Color.White else AmberNotice,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ২) দ্রুত অ্যাকশন ও ফিল্টার Dropdown
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!book.locked) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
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
                            if (activeMonth.rows.isNotEmpty()) {
                                val filterOpts = remember(activeMonth.rows) {
                                    val unpaid = activeMonth.rows.count { it.newBalanceMinor < 0L }
                                    val paid = activeMonth.rows.count { it.newBalanceMinor == 0L }
                                    val adv = activeMonth.rows.count { it.newBalanceMinor > 0L }
                                    listOf(
                                        0 to "সব সদস্য (${LedgerEngine.toBnDigits(activeMonth.rows.size.toString())})",
                                        1 to "বাকি আছে (${LedgerEngine.toBnDigits(unpaid.toString())})",
                                        2 to "পরিশোধিত (${LedgerEngine.toBnDigits(paid.toString())})",
                                        3 to "অগ্রিম জমা (${LedgerEngine.toBnDigits(adv.toString())})"
                                    )
                                }
                                LedgerSelectDropdown(
                                    label = "সদস্য ফিল্টার",
                                    options = filterOpts,
                                    selectedOption = filterOpts.firstOrNull { it.first == memberFilter },
                                    optionLabel = { it.second },
                                    onSelect = { memberFilter = it.first },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // ৩) গাইডেড খালি অবস্থা (নতুন ব্যবহারকারীর জন্য ৩টি সহজ ধাপ)
                    if (activeMonth.rows.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("মাত্র ৩ ধাপে হিসাব শুরু করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TealDark)
                                    StepGuideRow("১", "শিক্ষক, কর্মচারী বা কাস্টম নাম দিয়ে সদস্য যোগ করুন।")
                                    StepGuideRow("২", "‘বিল ভাগ করুন’ দিয়ে মোট বিল (যেমন ৫০০) লিখুন — বিলদাতার জন্য আলাদা/বেশি ভাগও রাখা যাবে।")
                                    StepGuideRow("৩", "কে কত দিলেন এক ট্যাপে ‘পূর্ণ জমা’ বা এডিট করে রেকর্ড করুন; পরের মাসে বাকি জের নিজেই চলে যাবে!")
                                    if (!book.locked) {
                                        Button(
                                            onClick = { showAddMember = true },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text("এখনই সদস্য যোগ করুন")
                                        }
                                    }
                                }
                            }
                        }
                    } else if (filteredMembers.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "এই ফিল্টারে কোনো সদস্য নেই।",
                                    color = SlateMuted, fontSize = 12.5.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredMembers, key = { it.id }) { member ->
                            val isPayer = member.name.equals(activeMonth.payerName, ignoreCase = true) ||
                                (activeMonth.payerPersonId.isNotBlank() && member.personId == activeMonth.payerPersonId)
                            val linked = peopleById[member.personId] ?: peopleByName[member.name.trim().lowercase()]
                            SmartMemberCard(
                                member = member,
                                isPayer = isPayer,
                                locked = book.locked,
                                unitLabel = book.unitLabel,
                                linkedMobile = linked?.mobile.orEmpty(),
                                onEdit = { if (!book.locked) editingMember = member },
                                onQuickFullPay = { markMemberFullPaid(member) },
                                onCall = { openDialer(ctx, it) },
                                onRemind = {
                                    val msg = LedgerEngine.buildSharedBillReminderBn(
                                        schoolName = settings.school.ifBlank { "বিদ্যালয়" },
                                        bookTitle = book.title,
                                        month = activeMonth,
                                        member = member,
                                        unitLabel = book.unitLabel
                                    )
                                    openWhatsAppOrShare(ctx, linked?.mobile.orEmpty(), msg)
                                }
                            )
                        }
                    }
                }
            } else {
                // ছক / টেবিল ভিউ (সংক্ষিপ্ত অডিট ও তুলনার জন্য)
                SharedBillTableView(
                    book = book,
                    month = activeMonth,
                    onEditMember = { if (!book.locked) editingMember = it },
                    onEditMonth = { if (!book.locked) showMonthSettings = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
        )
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
private fun HeroStatBox(
    label: String,
    value: String,
    sub: String,
    highlightWarn: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlightWarn) RoseBg.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                label,
                fontSize = 9.5.sp,
                color = if (highlightWarn) RoseDanger else Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                value,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlightWarn) RoseDanger else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sub,
                fontSize = 9.5.sp,
                color = if (highlightWarn) RoseDanger.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StepGuideRow(num: String, text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier.size(22.dp).clip(CircleShape).background(TealSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(num, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
        }
        Text(text, fontSize = 12.sp, color = SlateText, lineHeight = 17.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SmartMemberCard(
    member: SharedBillMemberRow,
    isPayer: Boolean,
    locked: Boolean,
    unitLabel: String,
    linkedMobile: String,
    onEdit: () -> Unit,
    onQuickFullPay: () -> Unit,
    onCall: (String) -> Unit,
    onRemind: () -> Unit
) {
    val bal = member.newBalanceMinor
    val statusBg = when {
        bal < 0L -> RoseBg
        bal > 0L -> TealSoft
        else -> Color(0xFFECFDF5)
    }
    val statusFg = when {
        bal < 0L -> RoseDanger
        bal > 0L -> TealDark
        else -> EmeraldGrade
    }
    val statusText = when {
        bal < 0L -> "বাকি ${LedgerEngine.formatMoneyBn(-bal, unitLabel)}"
        bal > 0L -> "অগ্রিম ${LedgerEngine.formatMoneyBn(bal, unitLabel)}"
        else -> "পরিশোধিত"
    }

    val prevText = when {
        member.prevBalanceMinor < 0L -> "আগের বাকি ${LedgerEngine.formatMoneyBn(-member.prevBalanceMinor, unitLabel)}"
        member.prevBalanceMinor > 0L -> "আগের জমা ${LedgerEngine.formatMoneyBn(member.prevBalanceMinor, unitLabel)}"
        else -> "আগের বাকি নেই"
    }
    val shareText = "ভাগ ${LedgerEngine.formatMoneyBn(member.shareMinor, unitLabel)}"
    val paidText = when {
        member.paidMinor < 0L -> "সমন্বয়/ফেরত ${LedgerEngine.formatMoneyBn(member.paidMinor, unitLabel)}"
        member.paidMinor == 0L -> "এখনো দেননি"
        else -> "জমা ${LedgerEngine.formatMoneyBn(member.paidMinor, unitLabel)}"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (bal < 0L) RoseDanger.copy(alpha = 0.35f) else SlateOutline),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(enabled = !locked, onClick = onEdit)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isPayer) IndigoSoft else TealSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        member.name.trim().take(1).ifBlank { "?" },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = if (isPayer) IndigoOffice else TealDark
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            member.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPayer) {
                            Surface(color = IndigoSoft, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "বিলদাতা",
                                    fontSize = 9.5.sp, color = IndigoOffice, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        "$prevText  ·  $shareText  ·  $paidText",
                        fontSize = 11.sp,
                        color = SlateMuted,
                        maxLines = 2
                    )
                }
                Surface(color = statusBg, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        statusText,
                        color = statusFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (!locked && (bal < 0L || linkedMobile.isNotBlank())) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (bal < 0L) {
                        Button(
                            onClick = onQuickFullPay,
                            colors = ButtonDefaults.buttonColors(containerColor = TealSoft, contentColor = TealDark),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 42.dp).testTag("shared_bill_quick_pay_${member.id}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("পূর্ণ জমা (${LedgerEngine.formatMoneyBn(-bal, unitLabel)})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onEdit,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(3.dp))
                            Text("আংশিক", fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (linkedMobile.isNotBlank()) {
                        IconButton(onClick = { onCall(linkedMobile) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Call, contentDescription = "কল করুন", tint = EmeraldGrade, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (bal < 0L) {
                        IconButton(onClick = onRemind, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Chat, contentDescription = "রিমাইন্ডার পাঠান", tint = TealPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedBillTableView(
    book: LedgerBook,
    month: SharedBillMonth,
    onEditMember: (SharedBillMemberRow) -> Unit,
    onEditMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(hScroll)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .background(TealDark)
                .width(490.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(month.monthLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            if (month.dateLabel.isNotBlank()) {
                Text(LedgerEngine.toBnDigits(month.dateLabel), color = Color.White.copy(alpha = 0.85f), fontSize = 11.5.sp)
            }
        }
        Row(modifier = Modifier.background(TealPrimary)) {
            SbCell("নাম", 122.dp, Color.White, FontWeight.Bold, TextAlign.Start)
            SbCell("আগের জের", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
            SbCell("দিয়েছেন", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
            SbCell("মাসের ভাগ", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
            SbCell("নতুন অবস্থা", 92.dp, Color.White, FontWeight.Bold, TextAlign.End)
        }
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 28.dp)) {
            itemsIndexed(month.rows, key = { _, r -> r.id }) { idx, row ->
                val isPayer = row.name.equals(month.payerName, ignoreCase = true) ||
                    (month.payerPersonId.isNotBlank() && row.personId == month.payerPersonId)
                Row(
                    modifier = Modifier
                        .background(if (idx % 2 == 0) MaterialTheme.colorScheme.surface else SlateBg)
                        .clickable { onEditMember(row) }
                ) {
                    SbCell(if (isPayer) "${row.name} ★" else row.name, 122.dp, if (isPayer) TealDark else SlateText, if (isPayer) FontWeight.Bold else FontWeight.Medium, TextAlign.Start)
                    SbCell(LedgerEngine.formatMoneyBn(row.prevBalanceMinor, book.unitLabel), 92.dp, if (row.prevBalanceMinor < 0L) RoseDanger else SlateText, FontWeight.Normal, TextAlign.End)
                    SbCell(if (row.paidMinor == 0L) "—" else LedgerEngine.formatMoneyBn(row.paidMinor, book.unitLabel), 92.dp, if (row.paidMinor < 0L) RoseDanger else EmeraldGrade, FontWeight.SemiBold, TextAlign.End)
                    SbCell(if (row.shareMinor == 0L) "—" else LedgerEngine.formatMoneyBn(row.shareMinor, book.unitLabel), 92.dp, SlateText, FontWeight.Normal, TextAlign.End)
                    SbCell(
                        when {
                            row.newBalanceMinor < 0L -> "বাকি ${LedgerEngine.formatMoneyBn(-row.newBalanceMinor, book.unitLabel)}"
                            row.newBalanceMinor > 0L -> "+${LedgerEngine.formatMoneyBn(row.newBalanceMinor, book.unitLabel)}"
                            else -> "শূন্য"
                        },
                        92.dp,
                        if (row.newBalanceMinor < 0L) RoseDanger else EmeraldGrade,
                        FontWeight.Bold,
                        TextAlign.End
                    )
                }
            }
            item {
                Row(modifier = Modifier.background(TealSoft)) {
                    SbCell("মোট", 214.dp, TealDark, FontWeight.ExtraBold, TextAlign.Center)
                    SbCell(LedgerEngine.formatMoneyBn(month.totalPaidMinor, book.unitLabel), 92.dp, TealDark, FontWeight.ExtraBold, TextAlign.End)
                    SbCell(LedgerEngine.formatMoneyBn(month.totalShareMinor, book.unitLabel), 92.dp, TealDark, FontWeight.ExtraBold, TextAlign.End)
                    SbCell(LedgerEngine.formatMoneyBn(month.totalNewBalanceMinor, book.unitLabel), 92.dp, if (month.totalNewBalanceMinor < 0L) RoseDanger else TealDark, FontWeight.ExtraBold, TextAlign.End)
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                        .background(IndigoSoft)
                        .clickable(onClick = onEditMonth)
                ) {
                    SbCell("বিলদাতা: ${month.payerName}", 214.dp, TealDark, FontWeight.ExtraBold, TextAlign.Center)
                    SbCell(LedgerEngine.formatMoneyBn(month.effectiveSettledToPayerMinor, book.unitLabel), 92.dp, TealDark, FontWeight.ExtraBold, TextAlign.End)
                    SbCell("দেয়া বাকি", 92.dp, SlateText, FontWeight.Bold, TextAlign.Center)
                    SbCell(
                        LedgerEngine.formatMoneyBn(month.remainingToPayerMinor, book.unitLabel),
                        92.dp,
                        if (month.remainingToPayerMinor != 0L) AmberNotice else EmeraldGrade,
                        FontWeight.ExtraBold,
                        TextAlign.End
                    )
                }
            }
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
        Text(text = text, color = color, fontWeight = weight, fontSize = 11.5.sp, textAlign = align, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.kgps.result.LedgerStaffMember
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.cloud.SchoolWorkspace
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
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
    activeSchool: SchoolWorkspace? = null,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    var db by remember(ownerId) { mutableStateOf(LedgerLocalStore.load(ctx, ownerId)) }
    var activeBookId by remember { mutableStateOf<String?>(null) }
    var showStaffDirectory by remember { mutableStateOf(false) }

    var appLockEnabled by remember(ownerId) { mutableStateOf(LedgerLocalStore.isAppLockEnabled(ctx, ownerId)) }
    var unlocked by remember(ownerId) { mutableStateOf(!appLockEnabled) }

    val saveDb: (LedgerDatabase) -> Unit = { next ->
        db = LedgerLocalStore.save(ctx, ownerId, next)
    }

    val allTeachersAndStaff = remember(ctx, settings, activeSchool, db.staffMembers) {
        buildUnifiedTeachersAndStaff(ctx, settings, activeSchool, db.staffMembers)
    }

    val activeBook = remember(db, activeBookId) {
        activeBookId?.let { id -> db.books.firstOrNull { it.id == id } }
    }

    BackHandler(enabled = activeBook != null) {
        activeBookId = null
    }

    val requestBiometricUnlock: () -> Unit = {
        BiometricResetAuthenticator.authenticateWithFingerprint(
            context = ctx,
            titleBn = "ব্যক্তিগত হিসাব খাতা আনলক",
            subtitleBn = "খুলতে ফিঙ্গারপ্রিন্ট বা স্ক্রিন লক ব্যবহার করুন",
            warningDescriptionBn = "আপনার ব্যক্তিগত হিসাব খাতা সুরক্ষিত রাখতে যাচাই প্রয়োজন।",
            useDeviceCredentialFallback = true,
            onResult = { res ->
                when (res) {
                    BiometricVerificationResult.Verified -> unlocked = true
                    is BiometricVerificationResult.Unavailable -> {
                        // ডিভাইসে কোনো লক না থাকলে লকটি অকার্যকর না রেখে আনলক করে দিই
                        if (res.availability == BiometricAvailability.NO_HARDWARE || res.availability == BiometricAvailability.NONE_ENROLLED) {
                            unlocked = true
                            onShowMessage(res.messageBn)
                        } else {
                            onShowMessage(res.messageBn)
                        }
                    }
                    is BiometricVerificationResult.Error -> onShowMessage(res.messageBn)
                    is BiometricVerificationResult.FailedAttempt -> onShowMessage(res.messageBn)
                    BiometricVerificationResult.Cancelled -> Unit
                }
            }
        )
    }

    val toggleAppLock: () -> Unit = {
        val target = !appLockEnabled
        val availability = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
        if (availability == BiometricAvailability.READY || BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)) {
            BiometricResetAuthenticator.authenticateWithFingerprint(
                context = ctx,
                titleBn = if (target) "হিসাব খাতা লক চালু করুন" else "হিসাব খাতা লক বন্ধ করুন",
                subtitleBn = "পরিবর্তন নিশ্চিত করতে যাচাই করুন",
                warningDescriptionBn = if (target) "এরপর হিসাব খাতা খুলতে ফিঙ্গারপ্রিন্ট/স্ক্রিন লক লাগবে।" else "লক বন্ধ করলে সরাসরি খোলা যাবে।",
                useDeviceCredentialFallback = true,
                onResult = { res ->
                    if (res == BiometricVerificationResult.Verified) {
                        LedgerLocalStore.setAppLockEnabled(ctx, ownerId, target)
                        appLockEnabled = target
                        unlocked = true
                        onShowMessage(if (target) "বায়োমেট্রিক লক চালু হয়েছে" else "বায়োমেট্রিক লক বন্ধ হয়েছে")
                    } else if (res is BiometricVerificationResult.Error) {
                        onShowMessage(res.messageBn)
                    }
                }
            )
        } else {
            onShowMessage("এই ডিভাইসে ফিঙ্গারপ্রিন্ট বা স্ক্রিন লক সেট করা নেই")
        }
    }

    if (appLockEnabled && !unlocked) {
        Box(
            modifier = Modifier.fillMaxSize().background(SlateBg).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(color = TealPrimary.copy(alpha = 0.12f), shape = RoundedCornerShape(18.dp), modifier = Modifier.size(64.dp)) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = TealPrimary, modifier = Modifier.padding(14.dp))
                    }
                    Text("ব্যক্তিগত হিসাব খাতা লক করা", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateText)
                    Text(
                        "আপনার হিসাব ও রসিদগুলো দেখতে ফিঙ্গারপ্রিন্ট বা ফোনের লক দিয়ে যাচাই করুন।",
                        fontSize = 12.5.sp, color = SlateMuted, textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = requestBiometricUnlock,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ledger_unlock_btn")
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("ফিঙ্গারপ্রিন্ট দিয়ে খুলুন")
                    }
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("ফিরে যান") }
                }
            }
        }
        return
    }

    if (activeBook != null) {
        if (activeBook.templateKind == LedgerTemplateKind.SHARED_BILL) {
            LedgerSharedBillScreen(
                book = activeBook,
                settings = settings,
                allTeachersAndStaff = allTeachersAndStaff,
                onUpdateBook = { updated ->
                    saveDb(db.copy(books = db.books.map { if (it.id == updated.id) updated else it }))
                },
                onDuplicateBook = { src ->
                    val copy = src.copy(
                        id = "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                        title = "${src.title} (কপি)",
                        locked = false,
                        archived = false,
                        createdAtMs = System.currentTimeMillis(),
                        updatedAtMs = System.currentTimeMillis()
                    )
                    saveDb(db.copy(books = listOf(copy) + db.books))
                    activeBookId = copy.id
                    onShowMessage("নতুন কপি তৈরি হয়েছে")
                },
                onDeleteBook = { target ->
                    saveDb(db.copy(books = db.books.filterNot { it.id == target.id }))
                    activeBookId = null
                    onShowMessage("'${target.title}' মুছে ফেলা হয়েছে")
                },
                onOpenStaffDirectory = { showStaffDirectory = true },
                onShowMessage = onShowMessage,
                onBack = { activeBookId = null }
            )
        } else {
            LedgerBookDetailScreen(
                book = activeBook,
                students = students,
                settings = settings,
                allTeachersAndStaff = allTeachersAndStaff,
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
                onRolloverBook = { nextYearBook ->
                    saveDb(db.copy(books = listOf(nextYearBook) + db.books))
                    activeBookId = nextYearBook.id
                    onShowMessage("নতুন বছরের হিসাব-বই তৈরি হয়েছে")
                },
                onDeleteBook = { target ->
                    saveDb(db.copy(books = db.books.filterNot { it.id == target.id }))
                    activeBookId = null
                    onShowMessage("'${target.title}' মুছে ফেলা হয়েছে")
                },
                onOpenStaffDirectory = { showStaffDirectory = true },
                onShowMessage = onShowMessage,
                onBack = { activeBookId = null }
            )
        }
    } else {
        LedgerHubScreen(
            db = db,
            staffCount = db.staffMembers.count { it.active },
            appLockEnabled = appLockEnabled,
            defaultYear = settings.year.ifBlank { "২০২৬" },
            onToggleAppLock = toggleAppLock,
            onOpenStaffDirectory = { showStaffDirectory = true },
            onCreateBook = { newBook ->
                saveDb(db.copy(books = listOf(newBook) + db.books))
                activeBookId = newBook.id
                onShowMessage("'${newBook.title}' তৈরি হয়েছে")
            },
            onImportBundle = { books, staff ->
                val mergedStaff = (db.staffMembers + staff.filter { s -> db.staffMembers.none { it.name.equals(s.name, ignoreCase = true) } })
                saveDb(db.copy(books = books + db.books, staffMembers = mergedStaff))
                if (books.size == 1) activeBookId = books.first().id
                onShowMessage("${LedgerEngine.toBnDigits(books.size.toString())}টি হিসাব-বই ইমপোর্ট হয়েছে")
            },
            onOpenBook = { activeBookId = it.id },
            onShowMessage = onShowMessage
        )
    }

    if (showStaffDirectory) {
        LedgerStaffDirectoryDialog(
            staffMembers = db.staffMembers,
            onSaveStaffList = { nextList: List<LedgerStaffMember> ->
                saveDb(db.copy(staffMembers = nextList))
                onShowMessage("কর্মচারী / কর্মকর্তা তালিকা সংরক্ষিত হয়েছে")
            },
            onDismiss = { showStaffDirectory = false }
        )
    }
}

@Composable
private fun LedgerHubScreen(
    db: LedgerDatabase,
    staffCount: Int,
    appLockEnabled: Boolean,
    defaultYear: String,
    onToggleAppLock: () -> Unit,
    onOpenStaffDirectory: () -> Unit,
    onCreateBook: (LedgerBook) -> Unit,
    onImportBundle: (List<LedgerBook>, List<LedgerStaffMember>) -> Unit,
    onOpenBook: (LedgerBook) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(0) } // 0=চালু, 1=সব, 2=আর্কাইভ
    var showTemplatePicker by remember { mutableStateOf(false) }

    val exportAllLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = LedgerLocalStore.exportFullDatabaseBackupJson(db)
            ctx.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                ?: error("ফাইল সেভ করা যায়নি")
            onShowMessage("সম্পূর্ণ হিসাব খাতা ব্যাকআপ সেভ হয়েছে")
        }.onFailure { e ->
            onShowMessage(e.localizedMessage ?: "ব্যাকআপ সেভ ব্যর্থ হয়েছে")
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("ফাইল পড়া যায়নি")
            val bundle = LedgerLocalStore.importFullBackupBundle(raw)
                ?: error("সঠিক হিসাব খাতা ব্যাকআপ ফাইল নয়")
            onImportBundle(bundle.first, bundle.second)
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
                // হিরো সারাংশ কার্ড + বায়োমেট্রিক লক টগল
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                        Text("শুধু আপনার ফোনে", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                    IconButton(
                                        onClick = onToggleAppLock,
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_app_lock_toggle_btn")
                                    ) {
                                        Icon(
                                            if (appLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = if (appLockEnabled) "লক বন্ধ করুন" else "লক চালু করুন",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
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

                // দ্রুত টুলস: কর্মচারী/কর্মকর্তা তালিকা + পূর্ণ ব্যাকআপ/ইমপোর্ট
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenStaffDirectory,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.25f).heightIn(min = 48.dp).testTag("ledger_open_staff_dir_btn")
                        ) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                "কর্মচারী/কর্মকর্তা (${LedgerEngine.toBnDigits(staffCount.toString())})",
                                fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { exportAllLauncher.launch("kgps_personal_ledger_backup.json") },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_export_all_json_btn")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = "সব ব্যাকআপ সেভ", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(3.dp))
                            Text("সেভ", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_import_json_btn")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = "ব্যাকআপ ইমপোর্ট", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(3.dp))
                            Text("ইমপোর্ট", fontSize = 11.sp)
                        }
                    }
                }

                // সার্চ ও ফিল্টার Dropdown
                item {
                    val filterOpts = remember(activeCount, db.books.size) {
                        listOf(
                            0 to "চালু (${LedgerEngine.toBnDigits(activeCount.toString())})",
                            1 to "সব (${LedgerEngine.toBnDigits(db.books.size.toString())})",
                            2 to "আর্কাইভ (${LedgerEngine.toBnDigits(db.books.count { it.archived }.toString())})"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("হিসাব-বই খুঁজুন…", fontSize = 12.5.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.35f)
                        )
                        LedgerSelectDropdown(
                            label = "দেখান",
                            options = filterOpts,
                            selectedOption = filterOpts.firstOrNull { it.first == filterMode },
                            optionLabel = { it.second },
                            onSelect = { filterMode = it.first },
                            modifier = Modifier.weight(0.95f)
                        )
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
                                    "স্লিপ ক্যাশবুক, শিক্ষার্থী ফি আদায়, বাজেট বনাম খরচ, স্টক রেজিস্টার, শিক্ষক/কর্মচারী বিল বা কাস্টম হিসাব-বই বানাতে নিচের বাটনে ট্যাপ করুন।",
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
                            border = BorderStroke(1.dp, if (summary.lowStockCount > 0) AmberBorder else SlateOutline),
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
                                    val isSharedBill = book.templateKind == LedgerTemplateKind.SHARED_BILL
                                    val latestMonth = if (isSharedBill) book.sharedBillMonths.lastOrNull() else null
                                    val unpaidToShow = if (isSharedBill) latestMonth?.unpaidMemberCount ?: 0 else summary.unpaidCount
                                    Text(
                                        if (isSharedBill) {
                                            "${latestMonth?.monthLabel ?: "যৌথ বিল"} · ${LedgerEngine.toBnDigits((latestMonth?.rows?.size ?: 0).toString())} জন · ${LedgerEngine.toBnDigits(book.sharedBillMonths.size.toString())} মাস"
                                        } else {
                                            "${book.templateKind.shortTitleBn} · ${book.academicYear} · ${LedgerEngine.toBnDigits(summary.entryCount.toString())} এন্ট্রি"
                                        },
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                    if (unpaidToShow > 0 || summary.lowStockCount > 0) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (unpaidToShow > 0) {
                                                Surface(color = AmberBg, border = BorderStroke(1.dp, AmberBorder), shape = RoundedCornerShape(6.dp)) {
                                                    Text(
                                                        "বাকি ${LedgerEngine.toBnDigits(unpaidToShow.toString())} জন",
                                                        fontSize = 9.5.sp, color = AmberNotice, fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (summary.lowStockCount > 0) {
                                                Surface(color = AmberBg, border = BorderStroke(1.dp, AmberBorder), shape = RoundedCornerShape(6.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(11.dp))
                                                        Text("স্টক কম", fontSize = 9.5.sp, color = AmberNotice, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val isSharedBill = book.templateKind == LedgerTemplateKind.SHARED_BILL
                                    val latestMonth = if (isSharedBill) book.sharedBillMonths.lastOrNull() else null
                                    val highlightMinor = when {
                                        isSharedBill -> latestMonth?.totalNewBalanceMinor ?: 0L
                                        book.balanceMode != LedgerBalanceMode.NONE -> summary.closingBalanceMinor
                                        book.dueFormulaFieldId.isNotBlank() -> summary.totalIncomeMinor
                                        summary.totalExpenseMinor > 0L -> summary.totalExpenseMinor
                                        else -> summary.totalIncomeMinor
                                    }
                                    val highlightLabel = when {
                                        isSharedBill -> "ব্যালান্স"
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

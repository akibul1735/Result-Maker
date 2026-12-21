package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.kgps.result.ui.theme.SkyInfo
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.backup.PhotoArchiveFilter
import com.kgps.result.backup.PhotoArchiveItem
import com.kgps.result.backup.PhotoDriveIndex
import com.kgps.result.backup.StudentPhotoDriveSyncManager
import com.kgps.result.bn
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
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
fun PhotoArchiveDialog(
    index: PhotoDriveIndex?,
    loading: Boolean,
    error: String?,
    activeStudentIds: Set<String>,
    onRefresh: () -> Unit,
    onSyncNow: () -> Unit,
    loadThumbnail: suspend (PhotoArchiveItem) -> Bitmap?,
    loadPhotoBytes: suspend (PhotoArchiveItem) -> ByteArray? = { null },
    onMessage: (String) -> Unit = {},
    onSaveToDevice: (PhotoArchiveItem, applyToActiveStudent: Boolean) -> Unit,
    onDeleteFromDrive: (PhotoArchiveItem) -> Unit = {},
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(PhotoArchiveFilter.ALL) }
    var selectedYearKey by remember { mutableStateOf<String?>(null) }
    var selectedCls by remember { mutableStateOf<Int?>(null) }
    var detailItem by remember { mutableStateOf<PhotoArchiveItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<PhotoArchiveItem?>(null) }
    var showBatchDownload by remember { mutableStateOf(false) }

    val availableYears = remember(index) {
        index?.let { StudentPhotoDriveSyncManager.buildArchiveYears(it) }.orEmpty()
    }
    val availableClasses = remember(index, selectedYearKey) {
        index?.let { StudentPhotoDriveSyncManager.buildArchiveClasses(it, selectedYearKey) }.orEmpty()
    }
    val filteredItems = remember(index, selectedYearKey, selectedCls, selectedFilter, searchQuery) {
        index?.let {
            StudentPhotoDriveSyncManager.filterArchiveItems(
                index = it,
                yearKey = selectedYearKey,
                cls = selectedCls,
                filter = selectedFilter,
                query = searchQuery
            )
        }.orEmpty()
    }

    val archivedTotal = remember(index) {
        index?.students?.values?.count { it.archived || it.currentSha256.isBlank() } ?: 0
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SlateBg,
            border = BorderStroke(1.dp, SlateOutline),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp)
                .fillMaxHeight(0.9f)
                .testTag("photo_archive_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TealSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "শিক্ষার্থীর ছবির আর্কাইভ (Drive)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TealDark
                            )
                            Text(
                                text = "একই ছবি শুধু ১ ফোল্ডারে জমা থাকে — সব বছর, শ্রেণি ও প্রাক্তনদের দেখা যায়",
                                fontSize = 11.sp,
                                color = SlateMuted,
                                lineHeight = 14.sp
                            )
                        }
                        IconButton(
                            onClick = { showBatchDownload = true },
                            enabled = !loading && filteredItems.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("photo_archive_batch_download_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = "ব্যাচ ডাউনলোড (ZIP / ফোল্ডার)",
                                tint = if (!loading && filteredItems.isNotEmpty()) TealPrimary else SlateMuted
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = !loading,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("photo_archive_refresh_btn")
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "রিফ্রেশ",
                                    tint = TealPrimary
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("photo_archive_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "বন্ধ করুন",
                                tint = SlateText
                            )
                        }
                    }
                }
                HorizontalDivider(color = SlateOutline)

                // Stats & Filter Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (index != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ArchiveSummaryPill(
                                label = "ট্র্যাকড: ${bn(index.students.size.toString())} জন",
                                bgColor = TealSoft,
                                borderColor = TealPrimary.copy(alpha = 0.35f),
                                textColor = TealDark,
                                modifier = Modifier.weight(1f)
                            )
                            ArchiveSummaryPill(
                                label = "মূল ফাইল: ${bn(index.assetsByHash.size.toString())}টি",
                                bgColor = SkyInfo.copy(alpha = 0.14f),
                                borderColor = SkyInfo.copy(alpha = 0.35f),
                                textColor = SkyInfo,
                                modifier = Modifier.weight(1f)
                            )
                            ArchiveSummaryPill(
                                label = "প্রাক্তন: ${bn(archivedTotal.toString())} জন",
                                bgColor = AmberBg,
                                borderColor = AmberBorder,
                                textColor = AmberNotice,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TealPrimary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "পরিষ্কার করুন")
                                }
                            }
                        },
                        placeholder = { Text("শিক্ষার্থী, অভিভাবক বা রোল লিখুন...", fontSize = 12.5.sp) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_archive_search_input")
                    )

                    // Status filter chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(PhotoArchiveFilter.entries) { f ->
                            val selected = selectedFilter == f
                            FilterChip(
                                selected = selected,
                                onClick = { selectedFilter = f },
                                label = { Text(f.labelBn, fontSize = 11.5.sp) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("photo_archive_status_${f.name.lowercase()}")
                            )
                        }
                    }

                    // Year chips
                    if (availableYears.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                val sel = selectedYearKey == null
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedYearKey = null
                                        selectedCls = null
                                    },
                                    label = { Text("সব শিক্ষাবর্ষ", fontSize = 11.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(sel),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_archive_year_all")
                                )
                            }
                            items(availableYears) { (yKey, yLabel) ->
                                val sel = selectedYearKey == yKey
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedYearKey = if (sel) null else yKey
                                        selectedCls = null
                                    },
                                    label = { Text("শিক্ষাবর্ষ $yLabel", fontSize = 11.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(sel),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_archive_year_$yKey")
                                )
                            }
                        }
                    }

                    // Class chips
                    if (availableClasses.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                val sel = selectedCls == null
                                FilterChip(
                                    selected = sel,
                                    onClick = { selectedCls = null },
                                    label = { Text("সব শ্রেণি", fontSize = 11.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(sel),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_archive_cls_all")
                                )
                            }
                            items(availableClasses) { (clsId, clsLabel) ->
                                val sel = selectedCls == clsId
                                FilterChip(
                                    selected = sel,
                                    onClick = { selectedCls = if (sel) null else clsId },
                                    label = { Text(clsLabel, fontSize = 11.5.sp) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(sel),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_archive_cls_$clsId")
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = SlateOutline)

                // Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        loading && index == null -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = TealPrimary)
                                Text("Google Drive থেকে ছবির আর্কাইভ লোড হচ্ছে...", fontSize = 13.sp, color = SlateText)
                            }
                        }
                        !error.isNullOrBlank() -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = RoseBg,
                                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = error,
                                        color = RoseDanger,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                Button(
                                    onClick = onRefresh,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("আবার চেষ্টা করুন")
                                }
                            }
                        }
                        index == null || index.students.isEmpty() -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = SlateMuted,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Drive আর্কাইভে এখনো কোনো ছবি সিঙ্ক হয়নি",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = SlateText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "শিক্ষার্থীর ছবি তুললে বা যোগ করলে সেটি স্বয়ংক্রিয়ভাবে `Result Maker Backups/student_photos/<শিক্ষাবর্ষ>/<শ্রেণি>` ফোল্ডারে সিঙ্ক হবে।",
                                    fontSize = 12.sp,
                                    color = SlateMuted,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onSyncNow,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_archive_empty_sync_btn")
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("এখনই ছবি Drive-এ সিঙ্ক করুন")
                                }
                            }
                        }
                        filteredItems.isEmpty() -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "এই ফিল্টারে কোনো ছবি পাওয়া যায়নি",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = SlateText
                                )
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedFilter = PhotoArchiveFilter.ALL
                                        selectedYearKey = null
                                        selectedCls = null
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("সব ফিল্টার রিসেট করুন")
                                }
                            }
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 152.dp),
                                contentPadding = PaddingValues(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = filteredItems,
                                    key = { "${it.studentId}_${it.yearKey}_${it.cls}_${it.sha256}" }
                                ) { item ->
                                    PhotoArchiveGridCard(
                                        item = item,
                                        loadThumbnail = loadThumbnail,
                                        onClick = { detailItem = item }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailItem?.let { item ->
        val canApplyToActive = !item.archived && item.studentId in activeStudentIds
        PhotoArchiveDetailDialog(
            item = item,
            canApplyToActive = canApplyToActive,
            loadThumbnail = loadThumbnail,
            onSaveDownload = { onSaveToDevice(item, false) },
            onApplyToStudent = {
                onSaveToDevice(item, true)
                detailItem = null
            },
            onRequestDeleteFromDrive = { pendingDeleteItem = item },
            onDismiss = { detailItem = null }
        )
    }

    pendingDeleteItem?.let { target ->
        BiometricDeleteConfirmDialog(
            title = "ড্রাইভ থেকে ছবি স্থায়ীভাবে মুছবেন?",
            description = "${target.displayName} (রোল ${bn(target.roll.toString())}, ${target.classLabel} - ${target.yearLabel})-এর এই ছবিটি Google Drive সূচি থেকে মুছে যাবে। অন্য কোনো শিক্ষার্থী বা বছরে ব্যবহৃত না হলে ড্রাইভের মূল ফাইলটিও স্থায়ীভাবে মুছে যাবে।",
            warningDescription = "সতর্কতা: এটি স্থায়ীভাবে Google Drive থেকে মুছে ফেলা হবে এবং আর ফিরিয়ে আনা যাবে না।",
            confirmActionLabel = "ডাবল ফিঙ্গারপ্রিন্ট দিয়ে মুছুন",
            confirmButtonTestTag = "photo_archive_confirm_delete_drive_btn",
            onDismiss = { pendingDeleteItem = null },
            onConfirmedDelete = {
                pendingDeleteItem = null
                detailItem = null
                onDeleteFromDrive(target)
            }
        )
    }

    if (showBatchDownload) {
        val exportItems = remember(filteredItems, loadPhotoBytes) {
            filteredItems.map { item ->
                com.kgps.result.photo.ExportableStudentPhoto(
                    key = "${item.studentId}_${item.yearKey}_${item.cls}_${item.sha256}",
                    studentId = item.studentId,
                    name = item.displayName,
                    yearLabel = item.yearLabel,
                    classLabel = item.classLabel,
                    roll = item.roll,
                    archived = item.archived,
                    bytesLoader = { loadPhotoBytes(item) }
                )
            }
        }
        BatchPhotoDownloadDialog(
            items = exportItems,
            title = "আর্কাইভ ছবি ব্যাচ ডাউনলোড",
            onMessage = onMessage,
            onDismiss = { showBatchDownload = false }
        )
    }
}

@Composable
private fun ArchiveSummaryPill(
    label: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PhotoArchiveGridCard(
    item: PhotoArchiveItem,
    loadThumbnail: suspend (PhotoArchiveItem) -> Bitmap?,
    onClick: () -> Unit
) {
    val bmp by produceState<Bitmap?>(initialValue = null, item.sha256, item.asset.driveFileId) {
        value = loadThumbnail(item)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (item.archived) AmberBorder else SlateOutline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("photo_archive_card_${item.studentId}")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SlateBg),
                contentAlignment = Alignment.Center
            ) {
                val curBmp = bmp
                if (curBmp != null && !curBmp.isRecycled) {
                    Image(
                        bitmap = curBmp.asImageBitmap(),
                        contentDescription = "${item.displayName}-এর ছবি",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = SlateMuted.copy(alpha = 0.55f),
                        modifier = Modifier.size(38.dp)
                    )
                }

                Surface(
                    color = if (item.archived) AmberBg.copy(alpha = 0.95f) else TealSoft.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, if (item.archived) AmberBorder else TealPrimary.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                ) {
                    Text(
                        text = if (item.archived) "প্রাক্তন" else "বর্তমান",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.archived) AmberNotice else TealDark,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.displayName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "রোল ${bn(item.roll.toString())} · ${item.classLabel} (${item.yearLabel})",
                    fontSize = 10.5.sp,
                    color = TealDark,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = SlateMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = item.asset.driveFolderLocationLabel.ifBlank { "Drive" },
                        fontSize = 9.5.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoArchiveDetailDialog(
    item: PhotoArchiveItem,
    canApplyToActive: Boolean,
    loadThumbnail: suspend (PhotoArchiveItem) -> Bitmap?,
    onSaveDownload: () -> Unit,
    onApplyToStudent: () -> Unit,
    onRequestDeleteFromDrive: () -> Unit,
    onDismiss: () -> Unit
) {
    val bmp by produceState<Bitmap?>(initialValue = null, item.sha256, item.asset.driveFileId) {
        value = loadThumbnail(item)
    }
    val sizeKb = ((item.asset.sizeBytes.coerceAtLeast(0L) + 512L) / 1024L).coerceAtLeast(1L)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("photo_archive_detail_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TealDark,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SlateBg)
                ) {
                    val curBmp = bmp
                    if (curBmp != null && !curBmp.isRecycled) {
                        Image(
                            bitmap = curBmp.asImageBitmap(),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(color = TealPrimary)
                    }
                }

                Surface(
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "রোল ${bn(item.roll.toString())} · ${item.classLabel} (${item.yearLabel})" +
                                if (item.archived) " · প্রাক্তন / পাস করা" else "",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = if (item.archived) AmberNotice else TealDark
                        )
                        if (item.guardian.isNotBlank()) {
                            Text(
                                text = "অভিভাবক: ${item.guardian}",
                                fontSize = 11.5.sp,
                                color = SlateText
                            )
                        }
                        if (item.historySummary.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "শ্রেণি ইতিহাস: ${item.historySummary}",
                                    fontSize = 11.sp,
                                    color = SlateText,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = EmeraldGrade,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Drive মূল ফোল্ডার: student_photos/${item.asset.driveFolderLocationLabel}/${item.asset.fileName} (${bn(sizeKb.toString())} KB)",
                                fontSize = 10.5.sp,
                                color = SlateMuted,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveDownload,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("photo_archive_save_btn")
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("ফোনে সেভ", fontSize = 12.sp, maxLines = 1)
                    }
                    if (canApplyToActive) {
                        Button(
                            onClick = onApplyToStudent,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .heightIn(min = 48.dp)
                                .testTag("photo_archive_apply_btn")
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("প্রোফাইলে নিন", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onRequestDeleteFromDrive,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("photo_archive_delete_drive_btn")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        "ড্রাইভ থেকে স্থায়ীভাবে মুছুন",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

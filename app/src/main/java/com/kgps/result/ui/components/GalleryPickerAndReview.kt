package com.kgps.result.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ai.ConfirmedImageRecord
import com.kgps.result.ai.ConfirmedImageStore
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GalleryPickerLauncherController(
    private val context: Context,
    private val launchPhotoPickerImpl: () -> Unit,
    private val launchGalleryAppImpl: () -> Unit,
    private val launchBrowseFilesImpl: () -> Unit
) {
    fun launchPhotoPicker() = launchPhotoPickerImpl()
    fun launchActualGalleryApp() = launchGalleryAppImpl()
    fun launchBrowseFiles() = launchBrowseFilesImpl()

    fun showUnavailableToast() {
        runCatching {
            Toast.makeText(context, "গ্যালারি বা ফাইল অ্যাপ খোলা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun extractUrisFromActivityResult(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val out = LinkedHashSet<Uri>()
    data.clipData?.let { clip ->
        for (i in 0 until clip.itemCount) {
            clip.getItemAt(i)?.uri?.let { out.add(it) }
        }
    }
    data.data?.let { out.add(it) }
    return out.toList()
}

@Composable
fun rememberGalleryPickerLauncher(
    maxMultiple: Int = 15,
    allowMultiple: Boolean = true,
    onUrisPicked: (List<Uri>) -> Unit
): GalleryPickerLauncherController {
    val context = LocalContext.current
    val safeMax = maxMultiple.coerceAtLeast(2)

    val multiGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) onUrisPicked(uris.take(safeMax))
    }

    val singleGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onUrisPicked(listOf(uri))
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(safeMax)
    ) { uris ->
        if (uris.isNotEmpty()) onUrisPicked(uris)
    }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUrisPicked(listOf(uri))
    }

    val multiDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onUrisPicked(uris.take(safeMax))
    }

    val singleDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onUrisPicked(listOf(uri))
    }

    val intentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uris = extractUrisFromActivityResult(result.data)
            if (uris.isNotEmpty()) {
                onUrisPicked(if (allowMultiple) uris.take(safeMax) else listOf(uris.first()))
            }
        }
    }

    return remember(context, allowMultiple, safeMax) {
        val launchBrowse: () -> Unit = {
            runCatching {
                if (allowMultiple) {
                    multiDocPicker.launch(arrayOf("image/*"))
                } else {
                    singleDocPicker.launch(arrayOf("image/*"))
                }
            }.onFailure {
                runCatching {
                    val getContent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        type = "image/*"
                        addCategory(Intent.CATEGORY_OPENABLE)
                        if (allowMultiple) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                    intentPickerLauncher.launch(Intent.createChooser(getContent, "ছবি নির্বাচন করুন"))
                }.onFailure {
                    runCatching {
                        Toast.makeText(context, "ফাইল ব্রাউজার খোলা যায়নি", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        val launchPhotoPicker: () -> Unit = {
            // ACTION_GET_CONTENT ("image/*") triggers the Android Photo Picker (Media picker)
            // while keeping the top-right overflow menu's "Browse..." item enabled.
            runCatching {
                if (allowMultiple) {
                    multiGetContentLauncher.launch("image/*")
                } else {
                    singleGetContentLauncher.launch("image/*")
                }
            }.onFailure {
                runCatching {
                    if (allowMultiple) {
                        multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } else {
                        singlePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }.onFailure {
                    launchBrowse()
                }
            }
        }

        val launchGalleryApp: () -> Unit = {
            val pickIntent = Intent(Intent.ACTION_PICK).apply {
                setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
                if (allowMultiple) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }
            val canResolvePick = pickIntent.resolveActivity(context.packageManager) != null
            if (canResolvePick) {
                runCatching {
                    intentPickerLauncher.launch(Intent.createChooser(pickIntent, "গ্যালারি অ্যাপ বাছুন"))
                }.onFailure {
                    launchBrowse()
                }
            } else {
                launchBrowse()
            }
        }

        GalleryPickerLauncherController(
            context = context,
            launchPhotoPickerImpl = launchPhotoPicker,
            launchGalleryAppImpl = launchGalleryApp,
            launchBrowseFilesImpl = launchBrowse
        )
    }
}

@Composable
fun GalleryPickerChoiceMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    controller: GalleryPickerLauncherController
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = {
                Column {
                    Text("গ্যালারি অ্যাপ খুলুন", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Text("আপনার ফোনের গ্যালারি / Photos", fontSize = 10.5.sp, color = SlateMuted)
                }
            },
            leadingIcon = {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TealPrimary)
            },
            onClick = {
                onDismiss()
                controller.launchActualGalleryApp()
            },
            modifier = Modifier.testTag("gallery_menu_actual_app")
        )
        DropdownMenuItem(
            text = {
                Column {
                    Text("ফটো পিকার (দ্রুত বাছাই)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Text("সাম্প্রতিক ছবি ও অ্যালবাম", fontSize = 10.5.sp, color = SlateMuted)
                }
            },
            leadingIcon = {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = TealDark)
            },
            onClick = {
                onDismiss()
                controller.launchPhotoPicker()
            },
            modifier = Modifier.testTag("gallery_menu_photo_picker")
        )
        DropdownMenuItem(
            text = {
                Column {
                    Text("ব্রাউজ / ফাইল ম্যানেজার", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                    Text("অন্যান্য ফোল্ডার ও অ্যাপ (Browse...)", fontSize = 10.5.sp, color = SlateMuted)
                }
            },
            leadingIcon = {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = SlateText)
            },
            onClick = {
                onDismiss()
                controller.launchBrowseFiles()
            },
            modifier = Modifier.testTag("gallery_menu_browse_files")
        )
    }
}

private data class StagedGalleryItem(
    val uri: Uri,
    val key: String,
    val thumbnail: Bitmap? = null,
    val hash: String? = null,
    val confirmedRecord: ConfirmedImageRecord? = null,
    val loaded: Boolean = false
)

@Composable
fun PreAddImageReviewDialog(
    uris: List<Uri>,
    maxSelectable: Int = 15,
    onPickMore: (() -> Unit)? = null,
    onConfirmAdd: (List<Uri>) -> Unit,
    onDismiss: () -> Unit
) {
    if (uris.isEmpty()) return
    val context = LocalContext.current

    val itemsMap = remember(uris) { mutableStateMapOf<String, StagedGalleryItem>() }
    val selectedKeys = remember(uris) { mutableStateMapOf<String, Boolean>() }
    var fullScreenIndex by remember(uris) { mutableStateOf<Int?>(null) }

    val orderedItems = remember(uris, itemsMap.size) {
        uris.mapIndexed { idx, uri ->
            val key = "${idx}_${uri}"
            itemsMap[key] ?: StagedGalleryItem(uri = uri, key = key)
        }
    }

    LaunchedEffect(uris) {
        val limited = uris.take(maxSelectable.coerceAtLeast(1))
        limited.forEachIndexed { idx, uri ->
            val key = "${idx}_${uri}"
            if (!selectedKeys.containsKey(key)) {
                selectedKeys[key] = true
            }
            val (thumb, hash, rec) = withContext(Dispatchers.IO) {
                val decoded = runCatching {
                    VisionImageOptimizer.decodeUriBitmap(context, uri, 520)
                }.getOrNull()
                val h = ConfirmedImageStore.computeUriHash(context, uri)
                val record = ConfirmedImageStore.getRecord(context, h)
                Triple(decoded, h, record)
            }
            itemsMap[key] = StagedGalleryItem(
                uri = uri,
                key = key,
                thumbnail = thumb,
                hash = hash,
                confirmedRecord = rec,
                loaded = true
            )
        }
    }

    val activeItems = orderedItems.take(maxSelectable.coerceAtLeast(1))
    val selectedUris = activeItems.filter { selectedKeys[it.key] != false }.map { it.uri }
    val confirmedSelectedCount = activeItems.count { selectedKeys[it.key] != false && it.confirmedRecord != null }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler {
            if (fullScreenIndex != null) {
                fullScreenIndex = null
            } else {
                onDismiss()
            }
        }

        Surface(
            color = SlateBg,
            modifier = Modifier
                .fillMaxSize()
                .testTag("pre_add_image_review_dialog")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Header
                    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "যুক্ত করার আগে ছবি যাচাই করুন",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "ডান নিচের পূর্ণ-স্ক্রিন বাটনে (⤢) ট্যাপ করে বড় করে দেখুন · নির্বাচিত ${bn(selectedUris.size.toString())}/${bn(activeItems.size.toString())}",
                                        fontSize = 11.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("pre_add_review_close_btn")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                                }
                            }

                            if (confirmedSelectedCount > 0) {
                                Surface(
                                    color = AmberBg,
                                    border = BorderStroke(1.dp, AmberBorder),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = AmberNotice,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${bn(confirmedSelectedCount.toString())}টি ছবি আগেই ডেটা যুক্ত হিসেবে চিহ্নিত আছে — চাইলে বাদ দিতে পারেন",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AmberNotice
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = SlateOutline)
                        }
                    }

                    // Thumbnail grid with per-image fullscreen button at bottom-right
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 108.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        itemsIndexed(activeItems, key = { _, it -> it.key }) { idx, item ->
                            val isSelected = selectedKeys[item.key] != false
                            val confirmed = item.confirmedRecord
                            val borderColor = when {
                                confirmed != null && isSelected -> EmeraldGrade
                                isSelected -> TealPrimary
                                else -> SlateOutline
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                                color = SlateSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.82f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedKeys[item.key] = !isSelected
                                    }
                                    .testTag("pre_add_item_$idx")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val bmp = item.thumbnail
                                    if (bmp != null && !bmp.isRecycled) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "নির্বাচিত ছবি ${bn((idx + 1).toString())}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (!item.loaded) {
                                        CircularProgressIndicator(
                                            color = TealPrimary,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .align(Alignment.Center),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = SlateMuted,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .align(Alignment.Center)
                                        )
                                    }

                                    if (!isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f))
                                        )
                                    }

                                    // Top-left selection circle checkbox
                                    Surface(
                                        color = if (isSelected) TealPrimary else Color.Black.copy(alpha = 0.55f),
                                        border = BorderStroke(1.5.dp, Color.White),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "নির্বাচিত",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Top-right confirmed badge if already added before
                                    if (confirmed != null) {
                                        Surface(
                                            color = EmeraldGrade,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = "আগে যুক্ত",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = "যুক্ত",
                                                    color = Color.White,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // Bottom-left index badge
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(5.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = bn((idx + 1).toString()),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    // Bottom-right per-image Full Screen button (matches Gallery app style)
                                    Surface(
                                        onClick = { fullScreenIndex = idx },
                                        color = Color.Black.copy(alpha = 0.66f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(5.dp)
                                            .size(30.dp)
                                            .testTag("pre_add_fullscreen_btn_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.OpenInFull,
                                                contentDescription = "পূর্ণ স্ক্রিনে দেখুন",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom bar
                    HorizontalDivider(color = SlateOutline)
                    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pre_add_cancel_btn")
                            ) {
                                Text("বাতিল", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (onPickMore != null) {
                                OutlinedButton(
                                    onClick = onPickMore,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pre_add_pick_more_btn")
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "আরও ছবি", modifier = Modifier.size(18.dp))
                                }
                            }
                            Button(
                                onClick = {
                                    if (selectedUris.isNotEmpty()) {
                                        onConfirmAdd(selectedUris)
                                    }
                                },
                                enabled = selectedUris.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pre_add_confirm_btn")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "যুক্ত করুন (${bn(selectedUris.size.toString())}টি)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val openIdx = fullScreenIndex
    if (openIdx != null && activeItems.isNotEmpty()) {
        val pages = remember(activeItems) {
            activeItems.mapIndexed { idx, item ->
                FullScreenImagePage(
                    id = item.key,
                    title = "ছবি ${bn((idx + 1).toString())}/${bn(activeItems.size.toString())}",
                    subtitle = item.confirmedRecord?.let { "আগে যুক্ত হয়েছে: ${it.labelBn}" }
                        ?: if (selectedKeys[item.key] != false) "যুক্ত করার জন্য নির্বাচিত" else "বাদ দেওয়া হয়েছে",
                    previewBitmap = item.thumbnail?.takeIf { !it.isRecycled },
                    versionKey = item.uri,
                    isConfirmedAdded = item.confirmedRecord != null,
                    confirmedNote = item.confirmedRecord?.labelBn,
                    loader = {
                        VisionImageOptimizer.decodeUriBitmap(context, item.uri, 2048)
                    }
                )
            }
        }
        FullScreenImagePagerDialog(
            pages = pages,
            initialPageIndex = openIdx.coerceIn(0, pages.lastIndex),
            onDismiss = { fullScreenIndex = null }
        )
    }
}

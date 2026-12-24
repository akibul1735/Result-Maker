package com.kgps.result.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.StudentPhotoStore
import com.kgps.result.photo.PassportPhotoPrefsStore
import com.kgps.result.StudentProfileHelper
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

// ---------- Contact & Share Intent Launchers ----------

fun launchStudentDial(
    context: Context,
    mobile: String,
    onFeedback: (String) -> Unit
) {
    val clean = StudentProfileHelper.normalizeDialNumber(mobile)
    if (clean.isBlank()) {
        onFeedback("এই শিক্ষার্থীর মোবাইল নম্বর সংরক্ষিত নেই")
        return
    }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        onFeedback("ফোন ডায়ালার অ্যাপ খোলা যায়নি")
    }
}

fun launchStudentEmail(
    context: Context,
    subject: String,
    body: String,
    onFeedback: (String) -> Unit
) {
    val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val startedMailto = runCatching {
        context.startActivity(mailtoIntent)
        true
    }.getOrDefault(false)

    if (!startedMailto) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(fallback, "ইমেইলে তথ্য পাঠান").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }.onFailure {
            onFeedback("ইমেইল অ্যাপ পাওয়া যায়নি")
        }
    }
}

fun launchStudentWhatsApp(
    context: Context,
    message: String,
    onFeedback: (String) -> Unit
) {
    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        val directSend = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(directSend); true }.getOrDefault(false)) {
            return
        }
    }

    val genericShare = Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        },
        "WhatsApp-এ তথ্য পাঠান"
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(genericShare) }.onFailure {
        onFeedback("WhatsApp বা শেয়ার অ্যাপ খোলা যায়নি")
    }
}

// ---------- Religion & Special Needs Visual Badges ----------

@Composable
fun ReligionEmblemBadge(
    religion: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val clean = religion.trim().ifBlank { "ইসলাম" }
    val (bg, border, fg, shortLabel) = when {
        clean.contains("ইসলাম") -> listOf(EmeraldSoft, EmeraldGrade.copy(alpha = 0.35f), EmeraldGrade, "ইসলাম")
        clean.contains("হিন্দু") -> listOf(AmberBg, AmberBorder, AmberNotice, "হিন্দু")
        clean.contains("বৌদ্ধ") -> listOf(IndigoSoft, IndigoOffice.copy(alpha = 0.35f), IndigoOffice, "বৌদ্ধ")
        clean.contains("খ্রীষ্ট") || clean.contains("খ্রিস্ট") -> listOf(SkySoft, SkyInfo.copy(alpha = 0.35f), SkyInfo, "খ্রীষ্ট")
        else -> listOf(SlateSurfaceVariant, SlateOutline, SlateMuted, clean)
    }
    val bgColor = bg as Color
    val borderColor = border as Color
    val fgColor = fg as Color
    val label = shortLabel as String

    Surface(
        color = bgColor,
        border = BorderStroke(0.8.dp, borderColor),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReligionVectorIcon(religion = clean, tint = fgColor, size = 12.dp)
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReligionVectorIcon(
    religion: String,
    tint: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = (w * 0.12f).coerceAtLeast(1.2f)
        when {
            religion.contains("ইসলাম") -> {
                // Crescent arc + small star dot
                val outerR = w * 0.40f
                drawCircle(color = tint, radius = outerR, center = Offset(cx - w * 0.05f, cy))
                drawCircle(
                    color = com.kgps.result.ui.theme.EmeraldSoft,
                    radius = outerR * 0.78f,
                    center = Offset(cx + w * 0.13f, cy - h * 0.04f)
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.11f,
                    center = Offset(cx + w * 0.25f, cy - h * 0.08f)
                )
            }
            religion.contains("হিন্দু") -> {
                // Simple sacred temple / lotus crest + tilak dot
                val roof = Path().apply {
                    moveTo(cx, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.56f)
                    lineTo(w * 0.16f, h * 0.56f)
                    close()
                }
                drawPath(roof, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
                drawLine(
                    color = tint,
                    start = Offset(w * 0.22f, h * 0.78f),
                    end = Offset(w * 0.78f, h * 0.78f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawCircle(color = tint, radius = w * 0.09f, center = Offset(cx, h * 0.42f))
            }
            religion.contains("বৌদ্ধ") -> {
                // Dharma wheel (circle + 8 spokes)
                val r = w * 0.38f
                drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke))
                for (i in 0 until 8) {
                    val rad = Math.toRadians(i * 45.0)
                    drawLine(
                        color = tint,
                        start = Offset(cx, cy),
                        end = Offset(
                            cx + (r * cos(rad)).toFloat(),
                            cy + (r * sin(rad)).toFloat()
                        ),
                        strokeWidth = stroke * 0.75f
                    )
                }
                drawCircle(color = tint, radius = w * 0.10f, center = Offset(cx, cy))
            }
            religion.contains("খ্রীষ্ট") || religion.contains("খ্রিস্ট") -> {
                // Latin cross
                drawLine(
                    color = tint,
                    start = Offset(cx, h * 0.12f),
                    end = Offset(cx, h * 0.88f),
                    strokeWidth = stroke * 1.15f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.22f, h * 0.36f),
                    end = Offset(w * 0.78f, h * 0.36f),
                    strokeWidth = stroke * 1.15f,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                drawCircle(color = tint, radius = w * 0.32f, center = Offset(cx, cy), style = Stroke(width = stroke))
            }
        }
    }
}

@Composable
fun WhatsAppBubbleIcon(
    tint: Color,
    size: Dp = 17.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.47f
        val r = w * 0.37f
        val stroke = (w * 0.11f).coerceAtLeast(1.4f)

        drawCircle(
            color = tint,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = stroke)
        )
        // Speech tail bottom-left
        val tail = Path().apply {
            moveTo(cx - r * 0.65f, cy + r * 0.55f)
            lineTo(w * 0.12f, h * 0.88f)
            lineTo(cx - r * 0.15f, cy + r * 0.86f)
        }
        drawPath(tail, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        // Small handset curve inside bubble
        val phone = Path().apply {
            moveTo(cx - r * 0.32f, cy - r * 0.25f)
            quadraticTo(cx - r * 0.18f, cy + r * 0.25f, cx + r * 0.32f, cy + r * 0.30f)
        }
        drawPath(phone, color = tint, style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round))
    }
}

@Composable
fun SpecialNeedsBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        color = AmberBg,
        border = BorderStroke(0.8.dp, AmberBorder),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AccessibilityNew,
                contentDescription = "বিশেষ চাহিদাসম্পন্ন শিক্ষার্থী",
                tint = AmberNotice,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "বিশেষ",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = AmberNotice,
                maxLines = 1
            )
        }
    }
}

// ---------- Student Avatar & Photo Manager Dialog ----------

@Composable
fun StudentPhotoAvatar(
    studentId: String,
    studentName: String,
    size: Dp = 54.dp,
    width: Dp = size,
    height: Dp = size,
    cornerRadius: Dp = 10.dp,
    contentScale: ContentScale = ContentScale.Crop,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val photoVersion by StudentPhotoStore.photoVersion.collectAsStateWithLifecycle()
    val cachedBitmap = remember(studentId, photoVersion) {
        StudentPhotoStore.peekMemoryCache(studentId)
    }
    val bitmapState = produceState<Bitmap?>(
        initialValue = cachedBitmap,
        studentId,
        photoVersion
    ) {
        if (cachedBitmap != null) {
            value = cachedBitmap
        } else {
            value = withContext(Dispatchers.IO) {
                StudentPhotoStore.loadPhotoBitmap(context, studentId)
            }
        }
    }
    val bitmap = bitmapState.value
    val initial = remember(studentName) {
        val clean = studentName.trim()
        if (clean.isEmpty()) "?" else clean.take(1)
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(if (bitmap != null) Color.White else TealContainer)
            .border(1.dp, if (bitmap != null) TealPrimary.copy(alpha = 0.35f) else SlateOutline, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "${studentName.ifBlank { "শিক্ষার্থী" }}-এর ছবি",
                contentScale = contentScale,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                fontSize = (width.value * 0.40f).sp,
                fontWeight = FontWeight.Bold,
                color = TealDark
            )
        }
    }
}

@Composable
fun StudentPhotoManagerDialog(
    studentId: String,
    studentName: String,
    canEditPhoto: Boolean,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    remember(context) { PassportPhotoPrefsStore.load(context) }
    val photoSize by PassportPhotoPrefsStore.sizeFlow.collectAsStateWithLifecycle()
    val photoVersion by StudentPhotoStore.photoVersion.collectAsStateWithLifecycle()
    val cachedBitmap = remember(studentId, photoVersion) {
        StudentPhotoStore.peekMemoryCache(studentId)
    }
    val currentBitmapState = produceState<Bitmap?>(
        initialValue = cachedBitmap,
        studentId,
        photoVersion
    ) {
        value = cachedBitmap ?: withContext(Dispatchers.IO) {
            StudentPhotoStore.loadPhotoBitmap(context, studentId)
        }
    }
    val currentBitmap = currentBitmapState.value
    val hasMasterPhotoState = produceState(initialValue = false, studentId, photoVersion) {
        value = withContext(Dispatchers.IO) {
            StudentPhotoStore.hasMasterPhoto(context, studentId)
        }
    }
    val hasMasterPhoto = hasMasterPhotoState.value

    var showCameraDialog by remember { mutableStateOf(false) }
    var showFullscreenPhoto by remember { mutableStateOf(false) }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var pendingPassportBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingPassportIsExisting by remember { mutableStateOf(false) }
    var pendingPassportShouldSaveMaster by remember { mutableStateOf(false) }
    var pendingManualCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingManualCropShouldSaveMaster by remember { mutableStateOf(false) }
    var pendingDeletePhoto by remember { mutableStateOf(false) }

    val loadUriForPassport: (Uri) -> Unit = { uri ->
        scope.launch {
            val decoded = try {
                withContext(Dispatchers.IO) {
                    try {
                        VisionImageOptimizer.decodeUriBitmap(context, uri, maxLongestSide = StudentPhotoStore.MAX_MASTER_PX)
                    } catch (_: Throwable) {
                        null
                    }
                }
            } catch (_: Throwable) {
                null
            }
            if (decoded != null && !decoded.isRecycled && decoded.width > 0 && decoded.height > 0) {
                pendingPassportIsExisting = false
                pendingPassportShouldSaveMaster = true
                pendingPassportBitmap = decoded
            } else {
                onMessage("ছবি পড়া যায়নি — অন্য ছবি নির্বাচন করুন")
            }
        }
    }

    // ACTION_GET_CONTENT keeps the Photo Picker 3-dot "Browse..." item enabled.
    val galleryGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) loadUriForPassport(uri) }

    val galleryFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) loadUriForPassport(uri) }

    val docFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) loadUriForPassport(uri) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val uri = data?.data ?: data?.clipData?.let { clip ->
                if (clip.itemCount > 0) clip.getItemAt(0)?.uri else null
            }
            if (uri != null) loadUriForPassport(uri)
        }
    }

    val openGalleryWithBrowse: () -> Unit = {
        runCatching {
            galleryGetContentLauncher.launch("image/*")
        }.onFailure {
            runCatching {
                galleryFallbackPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                runCatching { docFallbackPicker.launch(arrayOf("image/*")) }
                    .onFailure { onMessage("গ্যালারি খোলা যায়নি") }
            }
        }
    }

    val openFileManagerChooser: () -> Unit = {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_LOCAL_ONLY, false)
        }
        runCatching {
            fileChooserLauncher.launch(Intent.createChooser(intent, "ফাইল ম্যানেজার থেকে ছবি বাছুন"))
        }.onFailure {
            runCatching { docFallbackPicker.launch(arrayOf("image/*")) }
                .onFailure { onMessage("ফাইল ম্যানেজার খোলা যায়নি") }
        }
    }

    val hasPhoto = currentBitmap != null && !currentBitmap.isRecycled

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("student_photo_manager_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = studentName.ifBlank { "শিক্ষার্থীর ছবি" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasPhoto) {
                                val masterHint = if (hasMasterPhoto) " · ১০৮০px মাস্টার" else ""
                                "${photoSize.labelBn}$masterHint · বড় করতে ছবিতে ট্যাপ করুন"
                            } else {
                                "এখনো ছবি যুক্ত নেই · ${photoSize.labelBn}"
                            },
                            fontSize = 11.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("student_photo_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                    }
                }

                // Wide Horizontal Body: Photo Left + Actions Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left: Passport-ratio photo preview (tap existing photo for full-screen)
                    Box(
                        modifier = Modifier
                            .width(108.dp)
                            .aspectRatio(photoSize.aspect)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (hasPhoto) SlateSurfaceVariant else TealSoft)
                            .border(1.2.dp, TealPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .then(
                                if (hasPhoto) {
                                    Modifier
                                        .clickable { showFullscreenPhoto = true }
                                        .testTag("student_photo_preview_tap")
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasPhoto && currentBitmap != null) {
                            Image(
                                bitmap = currentBitmap.asImageBitmap(),
                                contentDescription = "${studentName.ifBlank { "শিক্ষার্থী" }}-এর ছবি, বড় করে দেখতে ট্যাপ করুন",
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.48f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(5.dp)
                                    .size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Fullscreen,
                                        contentDescription = "ফুল স্ক্রিন",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(TealContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = studentName.trim().take(1).ifEmpty { "?" },
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )
                                }
                                Text("ছবি নেই", fontSize = 11.sp, color = SlateMuted)
                            }
                        }
                    }

                    // Right: Compact 2x2 action grid + remove link
                    if (canEditPhoto) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showCameraDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_photo_camera_btn")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ক্যামেরা", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = openGalleryWithBrowse,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_photo_gallery_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("গ্যালারি", fontSize = 12.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = openFileManagerChooser,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_photo_file_btn")
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ফাইল", fontSize = 12.sp, color = TealDark, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                                if (hasPhoto && currentBitmap != null) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val master = withContext(Dispatchers.IO) {
                                                    StudentPhotoStore.loadMasterPhotoBitmap(context, studentId)
                                                }
                                                if (master != null) {
                                                    pendingPassportIsExisting = false
                                                    pendingPassportShouldSaveMaster = false
                                                    pendingPassportBitmap = master
                                                } else {
                                                    pendingPassportIsExisting = true
                                                    pendingPassportShouldSaveMaster = false
                                                    pendingPassportBitmap = currentBitmap
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.55f)),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("student_photo_passport_edit_btn")
                                    ) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("সাজান", fontSize = 12.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (hasPhoto) {
                                    TextButton(
                                        onClick = { showDownloadDialog = true },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("student_photo_download_btn")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, tint = TealDark, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ডাউনলোড", fontSize = 12.sp, color = TealDark, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    TextButton(
                                        onClick = { pendingDeletePhoto = true },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("student_photo_remove_btn")
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ছবি সরান", fontSize = 12.sp, color = RoseDanger, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                } else {
                                    Spacer(Modifier.width(1.dp))
                                    TextButton(
                                        onClick = onDismiss,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("ঠিক আছে", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (hasPhoto) "বড় করে দেখতে ছবিতে ট্যাপ করুন, অথবা নিচ থেকে ডাউনলোড করুন।" else "ছবি যুক্ত করার অনুমতি নেই।",
                                fontSize = 12.sp,
                                color = SlateMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasPhoto) {
                                    OutlinedButton(
                                        onClick = { showDownloadDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("student_photo_download_btn")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ডাউনলোড", fontSize = 12.sp, color = TealPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("ঠিক আছে", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullscreenPhoto && hasPhoto && currentBitmap != null) {
        FullscreenStudentPhotoDialog(
            bitmap = currentBitmap,
            studentName = studentName,
            photoSizeLabel = photoSize.labelBn,
            onDownload = {
                showFullscreenPhoto = false
                showDownloadDialog = true
            },
            onDismiss = { showFullscreenPhoto = false }
        )
    }

    if (showDownloadDialog && hasPhoto && currentBitmap != null) {
        val downloadMasterBitmapState = produceState<Bitmap?>(initialValue = null, studentId, photoVersion, showDownloadDialog) {
            value = withContext(Dispatchers.IO) {
                StudentPhotoStore.loadMasterPhotoBitmap(context, studentId)
            }
        }
        PassportPhotoDownloadDialog(
            sourceBitmap = currentBitmap,
            masterSourceBitmap = downloadMasterBitmapState.value,
            studentName = studentName,
            initialSize = photoSize,
            onDismiss = { showDownloadDialog = false },
            onMessage = onMessage
        )
    }

    if (pendingDeletePhoto) {
        val labelName = studentName.ifBlank { "শিক্ষার্থী" }
        BiometricDeleteConfirmDialog(
            title = "শিক্ষার্থীর ছবি মুছবেন?",
            description = "$labelName-এর সংরক্ষিত প্রোফাইল ছবিটি স্থায়ীভাবে মুছে ফেলা হবে।",
            warningDescription = "$labelName-এর প্রোফাইল ছবি মুছে ফেলতে ১ বার ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট দিয়ে মুছুন",
            confirmButtonTestTag = "student_photo_confirm_delete_btn",
            requiredSteps = 1,
            onDismiss = { pendingDeletePhoto = false },
            onConfirmedDelete = {
                StudentPhotoStore.deletePhoto(context, studentId)
                onMessage("শিক্ষার্থীর ছবি মুছে ফেলা হয়েছে")
            }
        )
    }

    if (showCameraDialog) {
        BatchDocumentCameraDialog(
            maxPhotos = 1,
            initialMode = CameraCaptureMode.SINGLE,
            showPassportGuide = true,
            onPhotosCaptured = { uris ->
                showCameraDialog = false
                uris.firstOrNull()?.let { loadUriForPassport(it) }
            },
            onDismiss = { showCameraDialog = false }
        )
    }

    pendingPassportBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }?.let { rawBmp ->
        PassportPhotoEditorDialog(
            rawBitmap = rawBmp,
            studentName = studentName,
            isExistingPhoto = pendingPassportIsExisting,
            onApply = { finalBmp ->
                val saveMaster = pendingPassportShouldSaveMaster
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        try {
                            if (saveMaster) {
                                StudentPhotoStore.saveMasterPhotoBitmap(context, studentId, rawBmp)
                            }
                            StudentPhotoStore.savePhotoBitmap(context, studentId, finalBmp)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    if (saved != null) {
                        onMessage("পাসপোর্ট ছবি সংরক্ষিত হয়েছে")
                    } else {
                        onMessage("ছবি সংরক্ষণ করা যায়নি")
                    }
                    pendingPassportShouldSaveMaster = false
                    pendingPassportBitmap = null
                }
            },
            onOpenManualCrop = {
                pendingManualCropShouldSaveMaster = pendingPassportShouldSaveMaster
                pendingManualCropBitmap = rawBmp
                pendingPassportShouldSaveMaster = false
                pendingPassportBitmap = null
            },
            onDismiss = {
                pendingPassportShouldSaveMaster = false
                pendingPassportBitmap = null
            }
        )
    }

    pendingManualCropBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }?.let { rawBmp ->
        ImageCropDialog(
            bitmap = rawBmp,
            canRestoreOriginal = false,
            initialFilterMode = VisionFilterMode.ORIGINAL,
            autoDetectOnOpen = false,
            titleOverride = "শিক্ষার্থীর ছবি ক্রপ ও সাজান",
            onRestoreOriginal = {},
            onApplyQuadEdit = { rotate90Steps, straightenDeg, cropQuad, filterMode ->
                val saveMaster = pendingManualCropShouldSaveMaster
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        try {
                            if (saveMaster) {
                                StudentPhotoStore.saveMasterPhotoBitmap(context, studentId, rawBmp)
                            }
                            val transformed = VisionImageOptimizer.transformQuadBitmap(
                                src = rawBmp,
                                rotate90Steps = rotate90Steps,
                                straightenDegrees = straightenDeg,
                                cropQuad = cropQuad
                            )
                            val finalBmp = if (filterMode.isEnhanced) {
                                VisionImageOptimizer.enhanceDocumentBitmap(transformed, filterMode)
                            } else {
                                transformed
                            }
                            StudentPhotoStore.savePhotoBitmap(context, studentId, finalBmp)
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    if (saved != null) {
                        onMessage("শিক্ষার্থীর ছবি সংরক্ষিত হয়েছে")
                    } else {
                        onMessage("ছবি সংরক্ষণ করা যায়নি")
                    }
                    pendingManualCropShouldSaveMaster = false
                    pendingManualCropBitmap = null
                }
            },
            onDismiss = {
                pendingManualCropShouldSaveMaster = false
                pendingManualCropBitmap = null
            }
        )
    }
}

@Composable
private fun FullscreenStudentPhotoDialog(
    bitmap: Bitmap,
    studentName: String,
    photoSizeLabel: String,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xEE000000))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("student_photo_fullscreen_dialog")
        ) {
            if (!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "${studentName.ifBlank { "শিক্ষার্থী" }}-এর পূর্ণ আকারের ছবি",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 68.dp)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                offset = if (nextScale <= 1.01f) {
                                    Offset.Zero
                                } else {
                                    val maxX = size.width * (nextScale - 1f) * 0.5f
                                    val maxY = size.height * (nextScale - 1f) * 0.5f
                                    Offset(
                                        x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                        y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                                    )
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = studentName.ifBlank { "শিক্ষার্থীর ছবি" },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "পাসপোর্ট সাইজ · $photoSizeLabel",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp
                    )
                }
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier.testTag("student_photo_fullscreen_download_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "ডাউনলোড করুন", tint = Color.White)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("student_photo_fullscreen_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                }
            }
        }
    }
}


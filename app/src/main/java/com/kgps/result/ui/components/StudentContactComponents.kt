package com.kgps.result.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.StudentPhotoStore
import com.kgps.result.photo.PassportPhotoEngine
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

    var showCameraDialog by remember { mutableStateOf(false) }
    var pendingPassportBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingPassportIsExisting by remember { mutableStateOf(false) }
    var pendingManualCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingDeletePhoto by remember { mutableStateOf(false) }

    val loadUriForPassport: (Uri) -> Unit = { uri ->
        scope.launch {
            val decoded = try {
                withContext(Dispatchers.IO) {
                    try {
                        VisionImageOptimizer.decodeUriBitmap(context, uri, maxLongestSide = 1024)
                    } catch (_: Throwable) {
                        null
                    }
                }
            } catch (_: Throwable) {
                null
            }
            if (decoded != null && !decoded.isRecycled && decoded.width > 0 && decoded.height > 0) {
                pendingPassportIsExisting = false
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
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
                        color = SlateText
                    )
                    Text(
                        text = if (currentBitmap != null) "প্রোফাইল ছবি" else "এখনো কোনো ছবি যুক্ত করা হয়নি",
                        fontSize = 11.5.sp,
                        color = SlateMuted
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(156.dp)
                        .aspectRatio(PassportPhotoEngine.PASSPORT_ASPECT)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (currentBitmap != null) SlateSurfaceVariant else TealSoft)
                        .border(1.2.dp, TealPrimary.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentBitmap != null && !currentBitmap.isRecycled) {
                        Image(
                            bitmap = currentBitmap.asImageBitmap(),
                            contentDescription = "${studentName.ifBlank { "শিক্ষার্থী" }}-এর ছবি",
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(TealContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = studentName.trim().take(1).ifEmpty { "?" },
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealDark
                                )
                            }
                            Text("ছবি নেই", fontSize = 12.sp, color = SlateMuted)
                        }
                    }
                }

                if (canEditPhoto) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCameraDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("student_photo_camera_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ক্যামেরা", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = openGalleryWithBrowse,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("student_photo_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("গ্যালারি", fontSize = 12.5.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold)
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
                            Spacer(Modifier.width(5.dp))
                            Text("ফাইল ম্যানেজার", fontSize = 11.5.sp, color = TealDark, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        if (currentBitmap != null) {
                            OutlinedButton(
                                onClick = {
                                    pendingPassportIsExisting = true
                                    pendingPassportBitmap = currentBitmap
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("student_photo_passport_edit_btn")
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("পাসপোর্ট সাজান", fontSize = 11.5.sp, color = TealPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }

                    if (currentBitmap != null) {
                        TextButton(
                            onClick = { pendingDeletePhoto = true },
                            modifier = Modifier.testTag("student_photo_remove_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ছবি সরান", fontSize = 12.sp, color = RoseDanger)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ঠিক আছে")
            }
        }
    )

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
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        try {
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
                    pendingPassportBitmap = null
                }
            },
            onOpenManualCrop = {
                pendingManualCropBitmap = rawBmp
                pendingPassportBitmap = null
            },
            onDismiss = { pendingPassportBitmap = null }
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
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        try {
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
                    pendingManualCropBitmap = null
                }
            },
            onDismiss = { pendingManualCropBitmap = null }
        )
    }
}

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AdmitCardLocalStore
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.SeatPlanRollOrder
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.TestimonialAssetSlot
import com.kgps.result.TestimonialConfig
import com.kgps.result.TestimonialCustomAssets
import com.kgps.result.TestimonialLocalStore
import com.kgps.result.TestimonialPageSpec
import com.kgps.result.TestimonialPlanner
import com.kgps.result.TestimonialSelectionMode
import com.kgps.result.TestimonialStudentOverride
import com.kgps.result.TestimonialType
import com.kgps.result.activeClassIds
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.components.BatchDocumentCameraDialog
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.CameraCaptureMode
import com.kgps.result.ui.components.ImageCropDialog
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

private data class TestimonialBottomTabItem(
    val index: Int,
    val label: String,
    val panelTitle: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

private val TESTIMONIAL_BOTTOM_TABS = listOf(
    TestimonialBottomTabItem(0, "শ্রেণি ও রোল", "শ্রেণি, রোল ও শিক্ষার্থীর তথ্য", Icons.Rounded.Groups, Icons.Outlined.Groups),
    TestimonialBottomTabItem(1, "তথ্য ও বডি", "ধরন, সিরিয়াল ও বক্তব্য", Icons.Rounded.Description, Icons.Outlined.Description),
    TestimonialBottomTabItem(2, "প্রতিষ্ঠান ও স্বাক্ষর", "প্রতিষ্ঠান, সিল ও স্বাক্ষর", Icons.Rounded.School, Icons.Outlined.School),
    TestimonialBottomTabItem(3, "ডিজাইন ও ফন্ট", "মুড়ি, বর্ডার ও ফন্ট", Icons.Rounded.Tune, Icons.Outlined.Tune)
)

private enum class TestimonialExportAction { PDF, PRINT, EMAIL }

@Composable
fun TestimonialPdfScreen(
    students: List<Student>,
    settings: Settings,
    permissions: TeacherPermissions,
    initialClass: Int,
    onExportPdf: (pages: List<TestimonialPageSpec>, signatureBitmap: Bitmap?, customAssets: TestimonialCustomAssets, fileName: String) -> Unit,
    onPrint: (pages: List<TestimonialPageSpec>, signatureBitmap: Bitmap?, customAssets: TestimonialCustomAssets, jobName: String) -> Unit,
    onEmailPdf: (pages: List<TestimonialPageSpec>, signatureBitmap: Bitmap?, customAssets: TestimonialCustomAssets, fileName: String) -> Unit = { _, _, _, _ -> },
    onSaveStudentProfiles: (updatedStudents: List<Student>, nextSettings: Settings) -> Unit = { _, _ -> },
    isAdmin: Boolean = true,
    onSaveClassTeacher: ((clsId: Int, teacherName: String) -> Unit)? = null,
    signatureVersion: Int = 0,
    onOpenSignatureHub: (Int) -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val allowedClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds)
    }

    val defaultConfig = remember(initialClass, allowedClasses, settings.pdfFont, settings.pdfEnglishFont, settings.year) {
        val defaultCls = when {
            initialClass in allowedClasses -> initialClass
            5 in allowedClasses -> 5
            else -> allowedClasses.firstOrNull() ?: 1
        }
        TestimonialConfig(
            selectedClass = defaultCls,
            selectedClasses = listOf(defaultCls),
            rollOrder = SeatPlanRollOrder.DESCENDING,
            bnFontId = settings.pdfFont.ifBlank { "noto_serif" },
            enFontId = settings.pdfEnglishFont.ifBlank { "times_new_roman" },
            sessionYear = settings.year.ifBlank { "২০২৬" }
        )
    }

    var config by remember {
        val loaded = TestimonialLocalStore.loadActiveConfig(
            ctx = ctx,
            fallback = defaultConfig,
            settings = settings,
            allowedClassIds = allowedClasses
        )
        mutableStateOf(
            loaded.copy(
                selectedClass = loaded.selectedClass.takeIf { it in allowedClasses } ?: defaultConfig.selectedClass,
                selectedClasses = loaded.resolvedSelectedClasses.filter { it in allowedClasses }.ifEmpty { defaultConfig.selectedClasses }
            )
        )
    }
    var overrides by remember { mutableStateOf(TestimonialLocalStore.loadOverrides(ctx)) }
    var signatureBitmap by remember { mutableStateOf(AdmitCardLocalStore.loadSignatureBitmap(ctx)) }
    LaunchedEffect(signatureVersion) {
        signatureBitmap = AdmitCardLocalStore.loadSignatureBitmap(ctx)
    }
    var customAssets by remember { mutableStateOf(TestimonialLocalStore.loadCustomAssets(ctx)) }
    var pendingAssetSlot by remember { mutableStateOf<TestimonialAssetSlot?>(null) }
    var showImageCamera by remember { mutableStateOf(false) }
    var cameraTargetSlot by remember { mutableStateOf<TestimonialAssetSlot?>(null) }
    var pendingImageCropPair by remember { mutableStateOf<Pair<TestimonialAssetSlot?, Bitmap>?>(null) }

    var rollFromText by remember(config.rollFrom) { mutableStateOf(config.rollFrom?.toString().orEmpty()) }
    var rollToText by remember(config.rollTo) { mutableStateOf(config.rollTo?.toString().orEmpty()) }

    val onSwitchTestimonialType: (TestimonialType) -> Unit = { nextType ->
        val switched = TestimonialLocalStore.switchTestimonialType(
            ctx = ctx,
            currentCfg = config,
            nextType = nextType,
            settings = settings,
            allowedClassIds = allowedClasses,
            fallbackRegular = defaultConfig
        )
        val validClasses = switched.resolvedSelectedClasses
            .filter { it in allowedClasses }
            .ifEmpty { defaultConfig.selectedClasses }
        val validPrimary = switched.selectedClass.takeIf { it in validClasses }
            ?: validClasses.first()
        val normalized = switched.copy(
            selectedClass = validPrimary,
            selectedClasses = validClasses
        )
        config = normalized
        rollFromText = normalized.rollFrom?.toString().orEmpty()
        rollToText = normalized.rollTo?.toString().orEmpty()
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var panelOpen by remember { mutableStateOf(false) }
    var panelHeightFraction by remember { mutableFloatStateOf(0.52f) }
    var isCustomPanelHeight by remember { mutableStateOf(false) }
    var previewFullscreen by remember { mutableStateOf(false) }
    var showStudentInfoDialog by remember { mutableStateOf(false) }
    var showBnFontPicker by remember { mutableStateOf(false) }
    var showEnFontPicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var pendingExportAction by remember { mutableStateOf<TestimonialExportAction?>(null) }

    val openCropForImageUri: (TestimonialAssetSlot?, Uri?) -> Unit = { slot, uri ->
        if (uri != null) {
            scope.launch {
                val rawBmp = withContext(Dispatchers.IO) {
                    VisionImageOptimizer.decodeUriBitmap(ctx, uri, maxLongestSide = 2000)
                }
                if (rawBmp != null) {
                    pendingImageCropPair = slot to rawBmp
                } else {
                    Toast.makeText(ctx, "ছবিটি পড়া যায়নি", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val handleImagePicked: (Uri?) -> Unit = { uri ->
        val slot = pendingAssetSlot
        pendingAssetSlot = null
        openCropForImageUri(slot, uri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        handleImagePicked(uri)
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        handleImagePicked(uri)
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        handleImagePicked(uri)
    }

    val launchImageCameraFor: (TestimonialAssetSlot?) -> Unit = { slot ->
        cameraTargetSlot = slot
        showImageCamera = true
    }

    val launchImageGalleryFor: (TestimonialAssetSlot?) -> Unit = { slot ->
        pendingAssetSlot = slot
        runCatching {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            runCatching { galleryPickerLauncher.launch("image/*") }
                .onFailure { docPickerLauncher.launch(arrayOf("image/*")) }
        }
    }

    val launchImageFilesFor: (TestimonialAssetSlot?) -> Unit = { slot ->
        pendingAssetSlot = slot
        docPickerLauncher.launch(arrayOf("image/*"))
    }

    var pendingClearSig by remember { mutableStateOf(false) }
    var pendingClearAssetSlot by remember { mutableStateOf<TestimonialAssetSlot?>(null) }

    val clearCustomAssetSlot: (TestimonialAssetSlot) -> Unit = { slot ->
        pendingClearAssetSlot = slot
    }

    BackHandler(enabled = panelOpen || previewFullscreen) {
        when {
            previewFullscreen -> previewFullscreen = false
            panelOpen -> panelOpen = false
        }
    }

    LaunchedEffect(config) {
        TestimonialLocalStore.saveConfig(ctx, config)
    }

    LaunchedEffect(allowedClasses, settings.customClasses) {
        if (allowedClasses.isNotEmpty()) {
            val validSelected = config.resolvedSelectedClasses.filter { it in allowedClasses }
                .ifEmpty { listOf(allowedClasses.first()) }
            val nextPrimary = config.selectedClass.takeIf { it in validSelected } ?: validSelected.first()
            if (validSelected != config.resolvedSelectedClasses || nextPrimary != config.selectedClass) {
                config = config.copy(selectedClass = nextPrimary, selectedClasses = validSelected)
            }
        }
    }

    val countByClass = remember(students, allowedClasses) {
        allowedClasses.associateWith { c -> students.count { it.cls == c && it.name.isNotBlank() } }
    }

    val allAllowedStudents = remember(students, allowedClasses) {
        students.filter { it.cls in allowedClasses }
            .sortedWith(compareBy({ it.cls }, { it.roll }, { it.name }))
    }

    val previewPages = remember(students, settings, config, overrides, allowedClasses) {
        TestimonialPlanner.buildMultiClassPages(
            students = students,
            settings = settings,
            baseConfig = config,
            selectedClasses = config.resolvedSelectedClasses,
            overrides = overrides,
            allowedClassIds = allowedClasses
        )
    }

    val selectedStudentsForEditor = remember(students, config, allowedClasses, allAllowedStudents) {
        when (config.selectionMode) {
            TestimonialSelectionMode.BLANK_ONLY -> emptyList()
            TestimonialSelectionMode.SINGLE_STUDENT -> {
                val target = allAllowedStudents.firstOrNull { it.id == config.singleStudentId }
                    ?: allAllowedStudents.firstOrNull { it.cls == config.selectedClass }
                    ?: allAllowedStudents.firstOrNull()
                listOfNotNull(target)
            }
            TestimonialSelectionMode.ALL_IN_RANGE -> {
                val selectedSet = config.resolvedSelectedClasses.filter { it in allowedClasses }.toSet()
                val minRoll = config.rollFrom?.coerceAtLeast(1)
                val maxRoll = config.rollTo?.coerceAtLeast(1)
                students.filter { st ->
                    st.cls in selectedSet &&
                        (minRoll == null || st.roll >= minRoll) &&
                        (maxRoll == null || st.roll <= maxRoll)
                }.sortedWith(compareBy({ it.cls }, { it.roll }))
            }
        }
    }

    val missingInfoCount = remember(selectedStudentsForEditor, settings, config, overrides) {
        selectedStudentsForEditor.count { st ->
            val ov = overrides[st.id]
            val f = TestimonialPlanner.resolveFatherName(st, settings, ov)
            val m = TestimonialPlanner.resolveMotherName(st, settings, config.motherFieldKeyHint, ov)
            val d = TestimonialPlanner.resolveDob(st, settings, config.dobFieldKeyHint, config.numeralMode, ov)
            val g = if (config.isCompletionMode) {
                TestimonialPlanner.resolveGuardianName(st, settings, config.guardianFieldKeyHint, ov)
            } else {
                "ok"
            }
            f.isBlank() || m.isBlank() || d.isBlank() || g.isBlank()
        }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { previewPages.size.coerceAtLeast(1) }
    )
    LaunchedEffect(previewPages.size) {
        if (previewPages.isNotEmpty() && pagerState.currentPage >= previewPages.size) {
            pagerState.scrollToPage(previewPages.lastIndex)
        }
    }

    var viewportHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Compact Top Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (previewPages.isNotEmpty()) {
                        Surface(
                            color = TealSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (pagerState.currentPage > 0) {
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                        }
                                    },
                                    enabled = pagerState.currentPage > 0,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "আগের পাতা",
                                        tint = TealDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                val curPage = previewPages.getOrNull(pagerState.currentPage)
                                val pageBadge = buildString {
                                    append("পৃষ্ঠা ${bn((pagerState.currentPage + 1).toString())}/${bn(previewPages.size.toString())}")
                                    if (curPage != null) {
                                        append(" · ${classShortBn(curPage.item.cls, settings)}")
                                    }
                                }
                                Text(
                                    text = pageBadge,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = {
                                        if (pagerState.currentPage < previewPages.lastIndex) {
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                        }
                                    },
                                    enabled = pagerState.currentPage < previewPages.lastIndex,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "পরের পাতা",
                                        tint = TealDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "প্রশংসাপত্র মেকার",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = TealDark
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    IconButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.size(38.dp).testTag("testimonial_reset_btn")
                    ) {
                        Icon(
                            Icons.Rounded.RestartAlt,
                            contentDescription = "ডিফল্ট রিসেট",
                            tint = SlateMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = { pendingExportAction = TestimonialExportAction.PRINT },
                        enabled = previewPages.isNotEmpty(),
                        modifier = Modifier.size(36.dp).testTag("testimonial_print_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Print,
                            contentDescription = "প্রিন্ট করুন",
                            tint = if (previewPages.isNotEmpty()) TealPrimary else SlateMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { pendingExportAction = TestimonialExportAction.EMAIL },
                        enabled = previewPages.isNotEmpty(),
                        modifier = Modifier.size(36.dp).testTag("testimonial_email_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "শেয়ার / ইমেইল করুন",
                            tint = if (previewPages.isNotEmpty()) TealPrimary else SlateMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = { pendingExportAction = TestimonialExportAction.PDF },
                        enabled = previewPages.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp).testTag("testimonial_export_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("PDF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            }

            // 1b. Quick Document Type Bar (প্রত্যয়নপত্র / প্রশংসাপত্র / সমাপ্তি প্রত্যয়নপত্র)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TestimonialType.entries.forEach { docType ->
                        val selected = config.testimonialType == docType
                        Surface(
                            onClick = { onSwitchTestimonialType(docType) },
                            color = if (selected) TealPrimary else TealSoft.copy(alpha = 0.55f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) TealPrimary else SlateOutline.copy(alpha = 0.7f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(if (docType == TestimonialType.PRE_PRIMARY_COMPLETION) 1.32f else 1f)
                                .heightIn(min = 36.dp)
                                .testTag("testimonial_top_type_${docType.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = docType.labelBn,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) Color.White else TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2. Preview Viewport + Floating Overlay Sheet
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { viewportHeightPx = it.height }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (previewPages.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "নির্বাচিত শ্রেণি বা রোল রেঞ্জে কোনো শিক্ষার্থী নেই।",
                                        fontSize = 12.5.sp,
                                        color = SlateMuted
                                    )
                                    OutlinedButton(
                                        onClick = { config = config.copy(extraBlankCount = 1) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.heightIn(min = 38.dp)
                                    ) {
                                        Text("১টি ফাঁকা প্রশংসাপত্র যোগ করুন", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        var previewZoomScale by remember { mutableFloatStateOf(1f) }
                        var previewPanOffset by remember { mutableStateOf(Offset.Zero) }
                        var previewPageBoxSize by remember { mutableStateOf(IntSize.Zero) }
                        LaunchedEffect(pagerState.currentPage) {
                            previewZoomScale = 1f
                            previewPanOffset = Offset.Zero
                        }

                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = previewZoomScale <= 1.02f,
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("testimonial_preview_pager")
                        ) { pageIdx ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds()
                                    .onSizeChanged { previewPageBoxSize = it }
                                    .padding(horizontal = 4.dp)
                                    .pointerInput(pageIdx) {
                                        val touchSlop = viewConfiguration.touchSlop
                                        awaitEachGesture {
                                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                                            var wasMultiTouch = false
                                            var movedBeyondSlop = false
                                            var upTimeMillis = firstDown.uptimeMillis
                                            var lastPointerWasUp = false
                                            do {
                                                val event = awaitPointerEvent()
                                                val pointerCount = event.changes.count { it.pressed }
                                                if (pointerCount >= 2) wasMultiTouch = true
                                                event.changes.firstOrNull { it.id == firstDown.id }?.let { ch ->
                                                    if ((ch.position - firstDown.position).getDistance() > touchSlop) {
                                                        movedBeyondSlop = true
                                                    }
                                                    if (!ch.pressed) {
                                                        upTimeMillis = ch.uptimeMillis
                                                        lastPointerWasUp = true
                                                    }
                                                }
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                if (pointerCount >= 2 || previewZoomScale > 1.02f) {
                                                    val nextScale = (previewZoomScale * zoomChange).coerceIn(1f, 4.5f)
                                                    if (nextScale <= 1.02f) {
                                                        previewZoomScale = 1f
                                                        previewPanOffset = Offset.Zero
                                                    } else {
                                                        previewZoomScale = nextScale
                                                        val w = previewPageBoxSize.width.toFloat().coerceAtLeast(1f)
                                                        val h = previewPageBoxSize.height.toFloat().coerceAtLeast(1f)
                                                        val maxX = (w * (nextScale - 1f)) / 2f + w * 0.25f
                                                        val maxY = (h * (nextScale - 1f)) / 2f + h * 0.35f
                                                        val nextOff = previewPanOffset + panChange
                                                        previewPanOffset = Offset(
                                                            x = nextOff.x.coerceIn(-maxX, maxX),
                                                            y = nextOff.y.coerceIn(-maxY, maxY)
                                                        )
                                                    }
                                                    if (pointerCount >= 2 || abs(zoomChange - 1f) > 0.01f || movedBeyondSlop) {
                                                        event.changes.forEach { it.consume() }
                                                    }
                                                }
                                            } while (event.changes.any { it.pressed })

                                            val tapDuration = upTimeMillis - firstDown.uptimeMillis
                                            if (!wasMultiTouch && !movedBeyondSlop && lastPointerWasUp && tapDuration < 450L) {
                                                previewFullscreen = true
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.TopCenter
                            ) {
                                TestimonialRenderedPage(
                                    ctx = ctx,
                                    page = previewPages[pageIdx],
                                    settings = settings,
                                    students = students,
                                    signatureBitmap = signatureBitmap,
                                    customAssets = customAssets,
                                    renderScale = 2.2f,
                                    signatureVersion = signatureVersion,
                                    pageAlignment = Alignment.TopCenter,
                                    modifier = Modifier.graphicsLayer(
                                        scaleX = previewZoomScale,
                                        scaleY = previewZoomScale,
                                        translationX = previewPanOffset.x,
                                        translationY = previewPanOffset.y
                                    )
                                )
                                if (previewZoomScale > 1.02f) {
                                    Surface(
                                        onClick = {
                                            previewZoomScale = 1f
                                            previewPanOffset = Offset.Zero
                                        },
                                        color = Color(0xCC0F172A),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .testTag("testimonial_zoom_reset_pill")
                                    ) {
                                        Text(
                                            text = "${bn(String.format(Locale.US, "%.1f", previewZoomScale))}× · রিসেট",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (previewPages.size > 1) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                        }
                                    },
                                    enabled = pagerState.currentPage > 0,
                                    modifier = Modifier.size(38.dp).testTag("testimonial_prev_page_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "আগের পাতা",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = "ট্যাপে ফুল স্ক্রিন · ২ আঙুলে জুম · সোয়াইপে পৃষ্ঠা",
                                fontSize = 10.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            if (previewPages.size > 1) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(previewPages.lastIndex))
                                        }
                                    },
                                    enabled = pagerState.currentPage < previewPages.lastIndex,
                                    modifier = Modifier.size(38.dp).testTag("testimonial_next_page_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "পরের পাতা",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { previewFullscreen = true },
                                modifier = Modifier.size(38.dp).testTag("testimonial_fullscreen_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Fullscreen,
                                    contentDescription = "ফুলস্ক্রিন প্রিভিউ",
                                    tint = TealPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                val overlayTargetHeight = if (viewportHeightPx > 0) {
                    val maxHeightDp = ((viewportHeightPx / density.density) * 0.94f).dp.coerceAtLeast(160.dp)
                    with(density) { (viewportHeightPx * panelHeightFraction).toDp() }
                        .coerceIn(150.dp, maxHeightDp)
                } else {
                    340.dp
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = panelOpen,
                    enter = fadeIn(tween(150)) + slideInVertically(tween(220)) { it / 2 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                        shadowElevation = 14.dp,
                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .let { baseMod ->
                                if (isCustomPanelHeight) {
                                    baseMod.height(overlayTargetHeight)
                                } else {
                                    baseMod.heightIn(max = overlayTargetHeight)
                                }
                            }
                            .testTag("testimonial_slide_panel")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(viewportHeightPx) {
                                        detectVerticalDragGestures(
                                            onDragStart = { isCustomPanelHeight = true },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                val denom = if (viewportHeightPx > 0) {
                                                    viewportHeightPx.toFloat()
                                                } else {
                                                    540f
                                                }
                                                panelHeightFraction = (panelHeightFraction - dragAmount / denom)
                                                    .coerceIn(0.18f, 0.94f)
                                            },
                                            onDragEnd = {
                                                if (panelHeightFraction < 0.24f) {
                                                    panelOpen = false
                                                    panelHeightFraction = 0.52f
                                                    isCustomPanelHeight = false
                                                }
                                            },
                                            onDragCancel = {
                                                if (panelHeightFraction < 0.24f) {
                                                    panelOpen = false
                                                    panelHeightFraction = 0.52f
                                                    isCustomPanelHeight = false
                                                }
                                            }
                                        )
                                    }
                                    .padding(top = 6.dp, start = 12.dp, end = 8.dp, bottom = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(4.dp)
                                        .background(SlateOutline, RoundedCornerShape(2.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = TESTIMONIAL_BOTTOM_TABS[activeTab].panelTitle,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                        Text(
                                            text = "উপরে টেনে বড় করুন · নিচে নামিয়ে ছোট করুন",
                                            fontSize = 8.5.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { panelOpen = false },
                                        modifier = Modifier.size(34.dp).testTag("testimonial_panel_close_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "সেটিংস লুকান",
                                            tint = SlateMuted
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))

                            androidx.compose.runtime.key(activeTab) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    when (activeTab) {
                                        0 -> TestimonialClassAndRollTab(
                                            config = config,
                                            settings = settings,
                                            allowedClasses = allowedClasses,
                                            allAllowedStudents = allAllowedStudents,
                                            countByClass = countByClass,
                                            rollFromText = rollFromText,
                                            rollToText = rollToText,
                                            missingInfoCount = missingInfoCount,
                                            selectedStudentsCount = selectedStudentsForEditor.size,
                                            onSelectClasses = { selectedList, primary ->
                                                config = config.copy(
                                                    selectedClasses = selectedList,
                                                    selectedClass = primary
                                                )
                                            },
                                            onUpdateConfig = { config = it },
                                            onRollFromChange = { txt ->
                                                rollFromText = txt
                                                config = config.copy(rollFrom = txt.trim().toIntOrNull())
                                            },
                                            onRollToChange = { txt ->
                                                rollToText = txt
                                                config = config.copy(rollTo = txt.trim().toIntOrNull())
                                            },
                                            onOpenStudentInfoEditor = { showStudentInfoDialog = true }
                                        )
                                        1 -> TestimonialContentAndBodyTab(
                                            config = config,
                                            settings = settings,
                                            onUpdateConfig = { config = it },
                                            onSwitchTestimonialType = onSwitchTestimonialType
                                        )
                                        2 -> TestimonialSchoolAndSignTab(
                                            config = config,
                                            settings = settings,
                                            signatureBitmap = signatureBitmap,
                                            customAssets = customAssets,
                                            isAdmin = isAdmin,
                                            onSaveClassTeacher = onSaveClassTeacher,
                                            onUpdateConfig = { config = it },
                                            onCaptureSignatureFromCamera = { launchImageCameraFor(null) },
                                            onPickSignatureFromGallery = { launchImageGalleryFor(null) },
                                            onPickSignatureFromFiles = { launchImageFilesFor(null) },
                                            onClearSignature = {
                                                pendingClearSig = true
                                            },
                                            onCaptureCustomAssetFromCamera = { slot -> launchImageCameraFor(slot) },
                                            onPickCustomAssetFromGallery = { slot -> launchImageGalleryFor(slot) },
                                            onPickCustomAssetFromFiles = { slot -> launchImageFilesFor(slot) },
                                            onClearCustomAsset = clearCustomAssetSlot,
                                            signatureVersion = signatureVersion,
                                            onOpenSignatureHub = { onOpenSignatureHub(config.selectedClass) }
                                        )
                                        3 -> TestimonialDesignAndFontTab(
                                            config = config,
                                            customAssets = customAssets,
                                            onUpdateConfig = { config = it },
                                            onSelectLayoutTemplate = { nextTpl ->
                                                val switched = TestimonialLocalStore.switchTemplate(
                                                    ctx = ctx,
                                                    currentCfg = config,
                                                    nextTemplate = nextTpl,
                                                    fallback = defaultConfig
                                                )
                                                val validClasses = switched.resolvedSelectedClasses
                                                    .filter { it in allowedClasses }
                                                    .ifEmpty { defaultConfig.selectedClasses }
                                                val validPrimary = switched.selectedClass.takeIf { it in validClasses }
                                                    ?: validClasses.first()
                                                val normalized = switched.copy(
                                                    selectedClass = validPrimary,
                                                    selectedClasses = validClasses
                                                )
                                                config = normalized
                                                rollFromText = normalized.rollFrom?.toString().orEmpty()
                                                rollToText = normalized.rollTo?.toString().orEmpty()
                                            },
                                            onCaptureCustomAssetFromCamera = { slot -> launchImageCameraFor(slot) },
                                            onPickCustomAssetFromGallery = { slot -> launchImageGalleryFor(slot) },
                                            onPickCustomAssetFromFiles = { slot -> launchImageFilesFor(slot) },
                                            onClearCustomAsset = clearCustomAssetSlot,
                                            onOpenBnFontPicker = { showBnFontPicker = true },
                                            onOpenEnFontPicker = { showEnFontPicker = true }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Bottom Tab Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TESTIMONIAL_BOTTOM_TABS.forEach { tab ->
                        val isSel = panelOpen && activeTab == tab.index
                        Surface(
                            onClick = {
                                if (panelOpen && activeTab == tab.index) {
                                    panelOpen = false
                                } else {
                                    activeTab = tab.index
                                    panelOpen = true
                                }
                            },
                            color = if (isSel) TealSoft else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("testimonial_tab_${tab.index}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSel) tab.activeIcon else tab.inactiveIcon,
                                    contentDescription = tab.label,
                                    tint = if (isSel) TealPrimary else SlateMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tab.label,
                                    fontSize = 9.8.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) TealDark else SlateMuted,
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

    if (previewFullscreen && previewPages.isNotEmpty()) {
        TestimonialFullscreenDialog(
            ctx = ctx,
            pages = previewPages,
            initialPageIndex = pagerState.currentPage,
            settings = settings,
            students = students,
            signatureBitmap = signatureBitmap,
            customAssets = customAssets,
            signatureVersion = signatureVersion,
            onPageChanged = { idx ->
                scope.launch { pagerState.scrollToPage(idx) }
            },
            onDismiss = { previewFullscreen = false }
        )
    }

    if (showStudentInfoDialog) {
        TestimonialStudentInfoEditorDialog(
            students = selectedStudentsForEditor,
            settings = settings,
            config = config,
            overrides = overrides,
            canSaveToProfile = permissions.canManageStudents,
            onSaveAll = { updatedMap, saveToProfiles ->
                val merged = overrides.toMutableMap().apply { putAll(updatedMap) }
                overrides = merged
                TestimonialLocalStore.saveOverrides(ctx, merged)
                if (saveToProfiles) {
                    val (updatedStudents, nextSettings) = applyStudentProfileFieldUpdates(
                        students = selectedStudentsForEditor,
                        settings = settings,
                        config = config,
                        updatedMap = updatedMap
                    )
                    if (updatedStudents.isNotEmpty() || nextSettings != settings) {
                        onSaveStudentProfiles(updatedStudents, nextSettings)
                    }
                }
                showStudentInfoDialog = false
                Toast.makeText(ctx, "শিক্ষার্থীদের তথ্য সংরক্ষিত হয়েছে", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showStudentInfoDialog = false }
        )
    }

    if (showBnFontPicker) {
        TestimonialFontPickerDialog(
            title = "বাংলা PDF ফন্ট নির্বাচন",
            fonts = BENGALI_PDF_FONT_LIST,
            selectedId = config.bnFontId,
            onSelect = {
                config = config.copy(bnFontId = it)
                showBnFontPicker = false
            },
            onDismiss = { showBnFontPicker = false }
        )
    }

    if (showEnFontPicker) {
        TestimonialFontPickerDialog(
            title = "ইংরেজি PDF ফন্ট নির্বাচন",
            fonts = ENGLISH_PDF_FONT_LIST,
            selectedId = config.enFontId,
            onSelect = {
                config = config.copy(enFontId = it)
                showEnFontPicker = false
            },
            onDismiss = { showEnFontPicker = false }
        )
    }

    if (showResetConfirm) {
        val activeFamilyLabel = buildString {
            append(if (config.layoutTemplate.isClassic) "ক্লাসিক টেমপ্লেট" else "আধুনিক কর্নার টেমপ্লেট")
            if (config.isCompletionMode) append(" (সমাপ্তি প্রত্যয়নপত্র)")
        }
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("সেটিংস রিসেট করবেন?", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = { Text("$activeFamilyLabel-এর কাস্টম সেটিংস ডিফল্ট অবস্থায় ফিরে যাবে।", fontSize = 12.5.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        TestimonialLocalStore.clearConfig(ctx, config.layoutTemplate, config.isCompletionMode)
                        val resetBase = if (config.isCompletionMode) {
                            TestimonialPlanner.defaultCompletionConfig(defaultConfig, settings, allowedClasses)
                        } else {
                            defaultConfig
                        }
                        config = resetBase.copy(layoutTemplate = config.layoutTemplate)
                        rollFromText = ""
                        rollToText = ""
                        showResetConfirm = false
                        Toast.makeText(ctx, "ডিফল্ট সেটিংস রিসেট হয়েছে", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) { Text("রিসেট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("বাতিল") }
            }
        )
    }

    pendingExportAction?.let { action ->
        val actionTitle = when (action) {
            TestimonialExportAction.PDF -> "PDF সংরক্ষণ"
            TestimonialExportAction.PRINT -> "প্রিন্ট করুন"
            TestimonialExportAction.EMAIL -> "ইমেইল করুন"
        }
        val classSummary = config.resolvedSelectedClasses.joinToString(", ") { classShortBn(it, settings) }
        val scopeSummary = when (config.selectionMode) {
            TestimonialSelectionMode.SINGLE_STUDENT -> {
                val st = selectedStudentsForEditor.firstOrNull()
                if (st != null) {
                    "শিক্ষার্থী: ${st.name} (${classShortBn(st.cls, settings)}, রোল ${bn(st.roll.toString().padStart(2, '0'))})"
                } else {
                    "ধরন: একজন শিক্ষার্থী"
                }
            }
            TestimonialSelectionMode.BLANK_ONLY -> "ধরন: শুধুমাত্র ফাঁকা ফর্ম"
            TestimonialSelectionMode.ALL_IN_RANGE -> "শ্রেণি: $classSummary"
        }
        val fileSlug = when (config.selectionMode) {
            TestimonialSelectionMode.SINGLE_STUDENT -> {
                selectedStudentsForEditor.firstOrNull()?.name?.trim()?.ifBlank { "single" } ?: "single"
            }
            TestimonialSelectionMode.BLANK_ONLY -> "blank"
            TestimonialSelectionMode.ALL_IN_RANGE -> classSummary.replace(", ", "_")
        }
        val cleanBannerTitle = TestimonialPlanner.resolvedBannerTitle(config).replace("\n", " ")
        val itemDesc = buildString {
            append(if (config.isCompletionMode) "সমাপ্তি প্রত্যয়নপত্র" else "প্রশংসাপত্র")
            if (config.showCounterfoil) append(" ও মুড়ি অংশ")
        }
        AlertDialog(
            onDismissRequest = { pendingExportAction = null },
            title = { Text("$actionTitle — $cleanBannerTitle", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "$scopeSummary\nমোট পৃষ্ঠা: ${bn(previewPages.size.toString())}টি (প্রতি পাতায় ১টি করে $itemDesc)",
                    fontSize = 12.5.sp,
                    color = SlateText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingExportAction = null
                        val titleSlug = cleanBannerTitle.replace(Regex("[/\\\\:*?\"<>|\\s]+"), "_")
                        val fileName = "${titleSlug}_${fileSlug}.pdf"
                        when (action) {
                            TestimonialExportAction.PDF -> onExportPdf(previewPages, signatureBitmap, customAssets, fileName)
                            TestimonialExportAction.PRINT -> onPrint(previewPages, signatureBitmap, customAssets, cleanBannerTitle)
                            TestimonialExportAction.EMAIL -> onEmailPdf(previewPages, signatureBitmap, customAssets, fileName)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text(actionTitle)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExportAction = null }) { Text("বাতিল") }
            }
        )
    }

    if (showImageCamera) {
        val targetSlot = cameraTargetSlot
        BatchDocumentCameraDialog(
            maxPhotos = 1,
            initialMode = CameraCaptureMode.SINGLE,
            onPhotosCaptured = { uris ->
                showImageCamera = false
                uris.firstOrNull()?.let { capturedUri ->
                    openCropForImageUri(targetSlot, capturedUri)
                }
            },
            onDismiss = { showImageCamera = false }
        )
    }

    pendingImageCropPair?.let { (slot, rawBmp) ->
        ImageCropDialog(
            bitmap = rawBmp,
            canRestoreOriginal = false,
            initialFilterMode = VisionFilterMode.ORIGINAL,
            autoDetectOnOpen = false,
            titleOverride = if (slot == null) {
                "স্বাক্ষরের ছবি ক্রপ ও সোজা করুন"
            } else {
                "${slot.labelBn} ক্রপ ও সোজা করুন"
            },
            onRestoreOriginal = {},
            onApplyQuadEdit = { rotate90Steps, straightenDeg, cropQuad, filterMode ->
                pendingImageCropPair = null
                scope.launch {
                    val prepared = withContext(Dispatchers.Default) {
                        val transformed = VisionImageOptimizer.transformQuadBitmap(
                            src = rawBmp,
                            rotate90Steps = rotate90Steps,
                            straightenDegrees = straightenDeg,
                            cropQuad = cropQuad
                        )
                        if (filterMode != VisionFilterMode.ORIGINAL) {
                            VisionImageOptimizer.buildFilteredBitmap(
                                src = transformed,
                                filterMode = filterMode,
                                maxLongestSide = 1600
                            )
                        } else {
                            transformed
                        }
                    }
                    if (slot == null) {
                        val loaded = withContext(Dispatchers.IO) {
                            AdmitCardLocalStore.saveSignatureBitmap(ctx, prepared)
                        }
                        if (loaded != null) {
                            signatureBitmap = loaded
                            Toast.makeText(ctx, "স্বাক্ষরের ছবি যুক্ত হয়েছে", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(ctx, "ছবিটি সংরক্ষণ করা যায়নি", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val loaded = withContext(Dispatchers.IO) {
                            TestimonialLocalStore.saveCustomAssetFromBitmap(ctx, slot, prepared)
                        }
                        if (loaded != null) {
                            customAssets = customAssets.withUpdated(slot, loaded)
                            Toast.makeText(ctx, "${slot.labelBn} যুক্ত হয়েছে", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(ctx, "ছবিটি সংরক্ষণ করা যায়নি", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            onDismiss = { pendingImageCropPair = null }
        )
    }

    if (pendingClearSig) {
        BiometricDeleteConfirmDialog(
            title = "স্বাক্ষরের ছবি মুছবেন?",
            description = "প্রশংসাপত্রের জন্য সংরক্ষিত প্রধান শিক্ষকের স্বাক্ষরের ছবিটি মুছে ফেলা হবে।",
            warningDescription = "স্বাক্ষরের ছবি মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmButtonTestTag = "testimonial_confirm_clear_sig_btn",
            onDismiss = { pendingClearSig = false },
            onConfirmedDelete = {
                AdmitCardLocalStore.clearSignature(ctx)
                signatureBitmap = null
                Toast.makeText(ctx, "স্বাক্ষরের ছবি মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
            }
        )
    }

    pendingClearAssetSlot?.let { slot ->
        BiometricDeleteConfirmDialog(
            title = "${slot.labelBn} মুছবেন?",
            description = "সংরক্ষিত কাস্টম ${slot.labelBn} ছবিটি মুছে ফেলা হবে।",
            warningDescription = "${slot.labelBn} মুছে ফেলতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
            confirmButtonTestTag = "testimonial_confirm_clear_asset_btn",
            onDismiss = { pendingClearAssetSlot = null },
            onConfirmedDelete = {
                TestimonialLocalStore.clearCustomAsset(ctx, slot)
                customAssets = customAssets.withUpdated(slot, null)
                Toast.makeText(ctx, "${slot.labelBn} মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

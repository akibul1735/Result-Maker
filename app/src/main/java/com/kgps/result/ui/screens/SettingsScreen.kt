package com.kgps.result.ui.screens

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.BENGALI_APP_FONT_LIST
import com.kgps.result.photo.PassportPhotoPrefsStore
import com.kgps.result.photo.PassportPhotoSize
import com.kgps.result.BENGALI_PDF_FONT_LIST
import com.kgps.result.CsvHeaderStyle
import com.kgps.result.CustomClassDef
import com.kgps.result.CustomFieldDef
import com.kgps.result.DEFAULT_FISCAL_YEAR_START_MONTH
import com.kgps.result.DPE_LOGO_LIST
import com.kgps.result.ENGLISH_APP_FONT_LIST
import com.kgps.result.ENGLISH_PDF_FONT_LIST
import com.kgps.result.AcademicYearEngine
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.MultiYearWorkspaceState
import com.kgps.result.PdfGen
import com.kgps.result.RETURN_MONTH_NAMES_BN
import com.kgps.result.Repo
import com.kgps.result.Settings
import com.kgps.result.SettingsFocusRequest
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.StudentIdConfig
import com.kgps.result.StudentIdGenerator
import com.kgps.result.StudentIdPrefsStore
import com.kgps.result.StudentProfileHelper
import com.kgps.result.activeClassIds
import com.kgps.result.activeSchoolClasses
import com.kgps.result.fiscalYearRangeLabelBn
import com.kgps.result.prePrimaryClassIdFor
import com.kgps.result.sortClassIds
import com.kgps.result.trueCustomClasses
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ai.DiscoveredGeminiModel
import com.kgps.result.ai.GeminiQuotaTracker
import com.kgps.result.ai.ModelRateUsageSnapshot
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.backup.BackupFileRetentionMode
import com.kgps.result.backup.BackupScheduleConfig
import com.kgps.result.backup.BackupSystemKind
import com.kgps.result.backup.CsvBackupFormat
import com.kgps.result.backup.DriveBackupFile
import com.kgps.result.backup.LocalBackupEntry
import com.kgps.result.backup.PhotoArchiveItem
import com.kgps.result.backup.PhotoDriveIndex
import com.kgps.result.backup.TopSyncBadgeState
import com.kgps.result.backup.XlsxExporter
import com.kgps.result.backup.XlsxImporter
import com.kgps.result.backup.resolveTopSyncBadgeInfo
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.DataResetCategory
import com.kgps.result.DataResetRequest
import com.kgps.result.cloud.JoinRequestItem
import com.kgps.result.cloud.MemberRole
import com.kgps.result.cloud.SchoolMemberProfile
import com.kgps.result.cloud.SchoolWorkspace
import com.kgps.result.cloud.SheetTemplateCache
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.components.AddCustomClassDialog
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.DataResetDialog
import com.kgps.result.ui.components.FloatingGroupStickyBar
import com.kgps.result.ui.components.PhotoArchiveDialog
import com.kgps.result.ui.components.TeacherPermissionsEditorDialog
import com.kgps.result.ui.components.TrackedGroupBox
import com.kgps.result.ui.components.TrackedGroupInfo
import com.kgps.result.ui.components.TwoTierArchiveYearConfirmDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appComposeFontFamily
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors
import com.kgps.result.ui.theme.buildMixedScriptAnnotatedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Suppress("UNUSED_PARAMETER")
@Composable
private fun TreeBranchItem(
    isLast: Boolean = false,
    content: @Composable () -> Unit
) {
    content()
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    students: List<Student>,
    settings: Settings,
    currentUserId: String,
    activeSchool: SchoolWorkspace?,
    permissions: TeacherPermissions,
    joinRequests: List<JoinRequestItem>,
    backupStatus: AutoBackupStatus,
    driveFiles: List<DriveBackupFile>,
    driveFilesLoading: Boolean,
    geminiApiKey: String,
    geminiOrderedModels: List<String> = emptyList(),
    geminiAvailableModels: List<DiscoveredGeminiModel>,
    geminiCustomModels: List<String>,
    geminiNewModelIds: Set<String>,
    geminiRefreshingModels: Boolean,
    geminiModelsError: String?,
    geminiTesting: Boolean,
    geminiTestStatus: String?,
    geminiTestSuccess: Boolean?,
    appFontId: String = "system",
    appEnglishFontId: String = "system",
    appThemeMode: com.kgps.result.ui.theme.AppThemeMode = com.kgps.result.ui.theme.AppThemeMode.SYSTEM,
    onSelectAppFont: (String) -> Unit = {},
    onSelectAppEnglishFont: (String) -> Unit = {},
    onSelectAppThemeMode: (com.kgps.result.ui.theme.AppThemeMode) -> Unit = {},
    onUpdateSettings: (Settings) -> Unit,
    onUpdateResultRules: (com.kgps.result.ResultEvaluationRules) -> Unit = { next ->
        onUpdateSettings(settings.copy(resultRules = next))
    },
    multiYearState: MultiYearWorkspaceState = MultiYearWorkspaceState(),
    isViewingArchivedYear: Boolean = false,
    isYearEditLocked: Boolean = false,
    onSelectAcademicYear: (String) -> Unit = {},
    onSwitchOrCreateActiveYear: (String, Boolean) -> Unit = { _, _ -> },
    onOpenPromotionWizard: () -> Unit = {},
    onRequestUnlockYear: () -> Unit = {},
    onRelockYear: () -> Unit = {},
    onAddCustomField: (String) -> Boolean,
    onRemoveCustomField: (String) -> Unit,
    onRecoverOrphanToMother: (String) -> Unit = {},
    onRestoreOrphanCustomField: (String, String) -> Unit = { _, _ -> },
    onAddCustomClass: (String, String, Int) -> Boolean = { _, _, _ -> false },
    onRemoveCustomClass: (Int) -> Unit = {},
    onOpenCsvImport: (String) -> Unit,
    onOpenBasicImport: () -> Unit = {},
    onRestoreBackupJson: (String) -> Unit,
    onBuildBackupJson: (() -> String)? = null,
    onExportAllPdf: () -> Unit,
    onEmailAllPdf: () -> Unit = {},
    onResetSampleData: () -> Unit,
    onClearAllStudents: () -> Unit,
    onExecuteDataReset: (DataResetRequest) -> Unit,
    onRegenerateJoinCode: () -> Unit,
    onApproveJoinRequest: (JoinRequestItem, TeacherPermissions) -> Unit,
    onRejectJoinRequest: (String) -> Unit,
    onUpdateMemberPermissions: (String, TeacherPermissions) -> Unit,
    onUpdateMemberRole: (String, MemberRole) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveSchool: () -> Unit,
    onToggleLocalAutoBackup: (Boolean) -> Unit,
    onSetLocalBackupFolder: (Uri?) -> Unit,
    onToggleDriveSync: (Boolean) -> Unit = {},
    onSelectDriveSyncIdleDelaySec: (Int) -> Unit = {},
    onSyncDriveNow: () -> Unit = {},
    onRestoreAllFromDrive: () -> Unit = {},
    photoArchiveOpen: Boolean = false,
    photoArchiveLoading: Boolean = false,
    photoArchiveError: String? = null,
    photoArchiveIndex: PhotoDriveIndex? = null,
    onTogglePhotoSync: (Boolean) -> Unit = {},
    onSyncPhotosNow: () -> Unit = {},
    onImportPhotosFromDrive: () -> Unit = {},
    onOpenPhotoArchive: () -> Unit = {},
    rawImportDriveStatus: com.kgps.result.backup.RawImportDriveStatus = com.kgps.result.backup.RawImportDriveStatus(),
    onSelectRawImportRetentionDays: (Int) -> Unit = {},
    onSyncRawImportBackup: () -> Unit = {},
    onRefreshPhotoArchive: () -> Unit = {},
    onClosePhotoArchive: () -> Unit = {},
    onLoadPhotoArchiveThumbnail: suspend (PhotoArchiveItem) -> android.graphics.Bitmap? = { null },
    onLoadPhotoArchiveBytes: suspend (PhotoArchiveItem) -> ByteArray? = { null },
    onSaveArchivedPhotoToDevice: (PhotoArchiveItem, Boolean) -> Unit = { _, _ -> },
    onDeletePhotoFromDrive: (PhotoArchiveItem) -> Unit = {},
    onToggleDriveAutoBackup: (Boolean) -> Unit,
    onToggleSecondaryDriveBackup: (Boolean) -> Unit = {},
    onSelectSecondaryDriveAccount: (String) -> Unit = {},
    onBackupSecondaryDriveNow: () -> Unit = {},
    onToggleCsvAutoBackup: (Boolean) -> Unit,
    onSetCsvBackupFolder: (Uri?) -> Unit,
    onSelectCsvHeaderStyle: (CsvHeaderStyle) -> Unit,
    onSelectCsvBackupFormat: (CsvBackupFormat) -> Unit,
    onUpdateBackupSchedule: (BackupSystemKind, BackupScheduleConfig) -> Unit,
    onUpdateBackupRetentionMode: (BackupSystemKind, BackupFileRetentionMode) -> Unit = { _, _ -> },
    onBackupNowAll: () -> Unit,
    onBackupLocalNow: () -> Unit,
    onBackupDriveNow: () -> Unit,
    onBackupCsvNow: (CsvBackupFormat?) -> Unit,
    onRestoreLocalSnapshot: (String) -> Unit,
    onLoadDriveBackups: () -> Unit,
    onRestoreFromDriveFile: (String) -> Unit,
    onSaveGeminiConfig: (String) -> Unit,
    onTestGeminiConnection: (String) -> Unit,
    onRefreshGeminiModels: (String) -> Unit,
    onToggleOrderedGeminiModel: (String) -> Unit = {},
    onSetOrderedGeminiModelSlot: (Int, String?) -> Unit = { _, _ -> },
    onMoveOrderedGeminiModel: (Int, Int) -> Unit = { _, _ -> },
    onAddCustomGeminiModel: (String) -> Unit = {},
    onRemoveCustomGeminiModel: (String) -> Unit,
    onClearGeminiApiKey: () -> Unit,
    geminiUsageByModel: Map<String, ModelRateUsageSnapshot> = emptyMap(),
    onSetGeminiModelRpmLimit: (String, Int?) -> Unit = { _, _ -> },
    geminiScanDelaySec: Int = GeminiQuotaTracker.DEFAULT_SCAN_DELAY_SEC,
    onSetGeminiScanDelaySec: (Int) -> Unit = {},
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    signatureVersion: Int = 0,
    focusRequest: SettingsFocusRequest? = null,
    onConsumeFocusRequest: () -> Unit = {},
    onSignatureChanged: () -> Unit = {},
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    remember(ctx) { PassportPhotoPrefsStore.load(ctx) }
    val activePassportSize by PassportPhotoPrefsStore.sizeFlow.collectAsStateWithLifecycle()
    remember(ctx) { StudentIdPrefsStore.load(ctx) }
    val activeStudentIdConfig by StudentIdPrefsStore.configFlow.collectAsStateWithLifecycle()
    val studentIdPreview = remember(activeStudentIdConfig, settings.year, settings.customClasses) {
        StudentIdGenerator.preview(
            config = activeStudentIdConfig,
            yearRaw = settings.year.ifBlank { "২০২৬" },
            cls = 5,
            roll = 3,
            prePrimaryClassId = prePrimaryClassIdFor(settings.customClasses)
        )
    }
    val clipboard = LocalClipboardManager.current
    val showCollaborationUi = activeSchool != null && activeSchool.joinCode != "LOCAL"
    val isAdmin = activeSchool?.isAdmin(currentUserId) ?: true
    val isOwner = activeSchool?.ownerUid == currentUserId

    var s by remember(settings) { mutableStateOf(settings) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var expandedGroupKey by remember { mutableStateOf<String?>(null) }
    var dangerOptionsRevealed by remember { mutableStateOf(false) }
    var browseLockEnabled by remember { mutableStateOf(false) }
    var pendingScrollGroupKey by remember { mutableStateOf<String?>(null) }
    var focusedRuleGroupRequest by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var appFontScriptTab by remember { mutableStateOf("bn") }
    var pdfFontScriptTab by remember { mutableStateOf("bn") }
    var searchOpen by remember { mutableStateOf(false) }
    var settingsSearchQuery by remember { mutableStateOf("") }
    val onBrowseLockedTap: () -> Unit = {
        onShowMessage("ভুল চাপ লক চালু আছে — পরিবর্তন করতে উপরে আনলক করুন")
    }
    var highlightedSigClassId by remember { mutableStateOf<Int?>(null) }
    val jumpToSettingsTarget: (Int, String, Int?) -> Unit = { tab, rawGroupKey, focusClassId ->
        searchOpen = false
        settingsSearchQuery = ""
        val key = rawGroupKey.trim().lowercase()
        val isRulesTarget = tab == 1 || key == "rules" || key.startsWith("rules_") ||
            key in setOf("pass", "core", "core_subjects", "merit", "attendance", "attendance_term", "attendance_terms", "guidelines")
        if (isRulesTarget) {
            selectedTab = 1
            val normalizedRule = when (val stripped = key.removePrefix("rules_")) {
                "core" -> "core_subjects"
                "attendance", "attendance_terms" -> "attendance_term"
                "", "rules" -> ""
                else -> stripped
            }
            if (normalizedRule.isNotEmpty()) {
                focusedRuleGroupRequest = normalizedRule to System.currentTimeMillis()
                pendingScrollGroupKey = normalizedRule
            } else {
                pendingScrollGroupKey = null
            }
        } else {
            selectedTab = 0
            val resolvedKey = when (key) {
                "classes", "teachers", "signatures" -> "signatures"
                "app_font_en" -> {
                    appFontScriptTab = "en"
                    "app_font"
                }
                "app_font", "app_font_bn", "fonts", "fonts_menu" -> {
                    appFontScriptTab = "bn"
                    "app_font"
                }
                "pdf_font_en" -> {
                    pdfFontScriptTab = "en"
                    "font"
                }
                "font", "pdf_font", "pdf_font_bn" -> {
                    pdfFontScriptTab = "bn"
                    "font"
                }
                "reports", "reports_menu" -> "mark_precision"
                "ai", "ai_models", "aiproxy" -> "aiproxy"
                "" -> null
                else -> key
            }
            expandedGroupKey = resolvedKey
            pendingScrollGroupKey = resolvedKey
        }
        highlightedSigClassId = focusClassId
    }
    val jumpToChromePage: (SettingsChromePage) -> Unit = { page ->
        when {
            page == SettingsChromePage.RULES -> jumpToSettingsTarget(1, "rules", null)
            page.ruleGroupKey != null -> jumpToSettingsTarget(1, page.ruleGroupKey, null)
            page == SettingsChromePage.THEME -> jumpToSettingsTarget(0, "theme", null)
            page == SettingsChromePage.FONTS_MENU || page == SettingsChromePage.APP_FONT_BN -> jumpToSettingsTarget(0, "app_font_bn", null)
            page == SettingsChromePage.APP_FONT_EN -> jumpToSettingsTarget(0, "app_font_en", null)
            page == SettingsChromePage.PDF_FONT_BN -> jumpToSettingsTarget(0, "pdf_font_bn", null)
            page == SettingsChromePage.PDF_FONT_EN -> jumpToSettingsTarget(0, "pdf_font_en", null)
            page == SettingsChromePage.REPORTS_MENU -> jumpToSettingsTarget(0, "mark_precision", null)
            page.groupKey != null -> jumpToSettingsTarget(0, page.groupKey, null)
            else -> {
                searchOpen = false
                settingsSearchQuery = ""
                selectedTab = 0
                expandedGroupKey = null
            }
        }
    }
    BackHandler {
        when {
            searchOpen -> {
                searchOpen = false
                settingsSearchQuery = ""
            }
            selectedTab == 1 -> selectedTab = 0
            else -> onBack()
        }
    }
    var newFieldLabel by remember { mutableStateOf("") }
    var apiKeyInput by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelSearchQuery by remember { mutableStateOf("") }
    var showAllLiveModels by remember { mutableStateOf(false) }

    var showDataResetWizard by remember { mutableStateOf(false) }
    var dataResetInitialCategory by remember { mutableStateOf<DataResetCategory?>(null) }
    var askRegenerateCode by remember { mutableStateOf(false) }
    var askLeaveSchool by remember { mutableStateOf(false) }
    var askSignOut by remember { mutableStateOf(false) }
    var pendingRemoveField by remember { mutableStateOf<CustomFieldDef?>(null) }
    var showAddCustomClassDialog by remember { mutableStateOf(false) }
    var pendingRemoveCustomClass by remember { mutableStateOf<CustomClassDef?>(null) }
    var pendingRemoveMember by remember { mutableStateOf<SchoolMemberProfile?>(null) }
    var pendingApproveRequest by remember { mutableStateOf<JoinRequestItem?>(null) }
    var pendingEditMember by remember { mutableStateOf<SchoolMemberProfile?>(null) }

    var showLocalSnapshotsDialog by remember { mutableStateOf(false) }
    var showCsvSnapshotsDialog by remember { mutableStateOf(false) }
    var showInstantExportDialog by remember { mutableStateOf(false) }
    var showDriveBackupsDialog by remember { mutableStateOf(false) }
    var confirmLocalRestore by remember { mutableStateOf<LocalBackupEntry?>(null) }
    var confirmDriveRestore by remember { mutableStateOf<DriveBackupFile?>(null) }
    var pendingManualJsonRestore by remember { mutableStateOf<String?>(null) }

    var pendingCsvExportCls by remember { mutableStateOf<Int?>(null) }
    var pendingCsvTemplateCls by remember { mutableStateOf(1) }
    var fiscalStartMonth by remember { mutableIntStateOf(MonthlyReturnLocalStore.loadFiscalYearStartMonth(ctx)) }
    var showAgeBaseDatePicker by remember { mutableStateOf(false) }
    var showSwitchYearSetupDialog by remember { mutableStateOf(false) }
    var pendingArchiveSwitchRequest by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val secondaryDriveAccountLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim().orEmpty()
            if (email.isNotBlank()) {
                onSelectSecondaryDriveAccount(email)
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                val availableIds = activeClassIds(settings)
                val allowed = permissions.effectiveClasses(availableIds).ifEmpty { availableIds }
                val target = pendingCsvExportCls
                val listToExport = if (target == null) students.filter { it.cls in allowed } else students
                ctx.contentResolver.openOutputStream(uri)?.use {
                    it.write(
                        Repo.toCsv(
                            list = listToExport,
                            customFields = settings.customFields,
                            style = backupStatus.csvHeaderStyle,
                            targetCls = target,
                            settings = settings
                        ).toByteArray(Charsets.UTF_8)
                    )
                }
                val msg = if (target == null) {
                    "১টি CSV ফাইলে সকল শ্রেণির ডাটা সংরক্ষিত হয়েছে"
                } else {
                    "${classNameBn(target, settings)} শ্রেণির CSV ফাইল সংরক্ষিত হয়েছে"
                }
                onShowMessage(msg)
            } catch (e: Exception) {
                onShowMessage("CSV তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val csvTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                val hdr = Repo.toCsvTemplate(
                    customFields = settings.customFields,
                    style = backupStatus.csvHeaderStyle,
                    targetCls = pendingCsvTemplateCls
                )
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(hdr.toByteArray(Charsets.UTF_8)) }
                onShowMessage("${classNameBn(pendingCsvTemplateCls, settings)} শ্রেণির খালি CSV টেমপ্লেট তৈরি হয়েছে")
            } catch (e: Exception) {
                onShowMessage("টেমপ্লেট তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val xlsxExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            try {
                val availableIds = sortClassIds(activeClassIds(settings) + students.map { it.cls }.filter { it in 1..20 }, settings)
                val allowed = permissions.effectiveClasses(availableIds).ifEmpty { availableIds }
                val bytes = XlsxExporter.exportAllClassesWorkbook(
                    students = students.filter { it.cls in allowed },
                    customFields = settings.customFields,
                    style = backupStatus.csvHeaderStyle,
                    classes = allowed,
                    settings = settings,
                    monthlyReturns = MonthlyReturnLocalStore.loadAllSavedReports(ctx),
                    fiscalStartMonth = MonthlyReturnLocalStore.loadFiscalYearStartMonth(ctx),
                    attendanceMonths = com.kgps.result.AttendanceLocalStore.loadAllSavedMonths(ctx)
                )
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                onShowMessage("প্রতিটি শ্রেণি আলাদা ট্যাবে Excel (.xlsx) সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                onShowMessage("Excel ফাইল তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val csvZipExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            try {
                val availableIds = sortClassIds(activeClassIds(settings) + students.map { it.cls }.filter { it in 1..20 }, settings)
                val allowed = permissions.effectiveClasses(availableIds).ifEmpty { availableIds }
                val bytes = Repo.toPerClassCsvZip(
                    list = students.filter { it.cls in allowed },
                    customFields = settings.customFields,
                    style = backupStatus.csvHeaderStyle,
                    classes = allowed,
                    settings = settings
                )
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                onShowMessage("প্রতিটি শ্রেণির আলাদা CSV (ZIP) সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                onShowMessage("ZIP ফাইল তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val csvFilePickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            XlsxImporter.readSpreadsheetAsText(ctx.contentResolver, uri)
                .onSuccess { txt -> onOpenCsvImport(txt) }
                .onFailure { e -> onShowMessage("ফাইল পড়া যায়নি: ${e.message ?: "ত্রুটি"}") }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                val fullJson = onBuildBackupJson?.invoke() ?: Repo.toFullJson(
                    ctx = ctx,
                    list = students,
                    st = settings,
                    reportPrefs = Repo.loadReportBackupPrefs(ctx),
                    sheetTemplates = SheetTemplateCache(ctx).getAll(),
                    includeBinaryAssets = true
                )
                ctx.contentResolver.openOutputStream(uri)?.use {
                    it.write(fullJson.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("JSON ব্যাকআপ সংরক্ষিত হয়েছে")
            } catch (e: Exception) {
                onShowMessage("ব্যাকআপ তৈরি হয়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val txt = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?.removePrefix("\uFEFF") ?: ""
                if (txt.isNotBlank()) pendingManualJsonRestore = txt
            } catch (e: Exception) {
                onShowMessage("ফাইল পড়া যায়নি: ${e.message ?: "ত্রুটি"}")
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            onSetLocalBackupFolder(uri)
        }
    }

    val csvFolderPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            onSetCsvBackupFolder(uri)
        }
    }

    val activeAppBnFontLabel = BENGALI_APP_FONT_LIST.find { it.id == appFontId }?.labelBn?.substringBefore(" (") ?: appFontId
    val activeAppEnFontLabel = ENGLISH_APP_FONT_LIST.find { it.id == appEnglishFontId }?.labelBn?.substringBefore(" (") ?: appEnglishFontId
    val activeAppFontLabel = "বাংলা: $activeAppBnFontLabel · ইংরেজি: $activeAppEnFontLabel"
    val activePdfBnFontLabel = BENGALI_PDF_FONT_LIST.find { it.id == s.pdfFont }?.labelBn?.substringBefore(" (") ?: s.pdfFont
    val activePdfEnFontLabel = ENGLISH_PDF_FONT_LIST.find { it.id == s.pdfEnglishFont }?.labelBn?.substringBefore(" (") ?: s.pdfEnglishFont
    val activeFontLabel = "বাংলা: $activePdfBnFontLabel · ইংরেজি: $activePdfEnFontLabel"
    val activeLogoLabel = DPE_LOGO_LIST.find { it.id == s.dpeLogo }?.labelBn?.substringBefore(" (") ?: s.dpeLogo

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var contentRootY by remember { mutableFloatStateOf(0f) }
    val trackedGroups = remember { mutableStateMapOf<String, TrackedGroupInfo>() }

    val density = LocalDensity.current
    val headerHideThresholdPx = with(density) { 48.dp.toPx() }
    val minBodyRemainingPx = with(density) { 64.dp.toPx() }
    val activeStickyGroup by remember(headerHideThresholdPx, minBodyRemainingPx) {
        derivedStateOf {
            val scrollY = scrollState.value.toFloat()
            trackedGroups.values
                .filter { it.expanded && it.heightPx > headerHideThresholdPx + minBodyRemainingPx }
                .filter { g ->
                    val relTop = g.topInContent - scrollY
                    val relHeaderBottom = relTop + headerHideThresholdPx
                    val relBottom = relTop + g.heightPx
                    relHeaderBottom < 0f && relBottom > minBodyRemainingPx
                }
                .maxByOrNull { it.topInContent }
        }
    }

    LaunchedEffect(selectedTab) {
        trackedGroups.clear()
        scrollState.scrollTo(0)
    }

    LaunchedEffect(expandedGroupKey) {
        if (expandedGroupKey != "danger") {
            dangerOptionsRevealed = false
        }
    }

    LaunchedEffect(pendingScrollGroupKey, selectedTab) {
        val targetKey = pendingScrollGroupKey ?: return@LaunchedEffect
        delay(120L)
        val info = trackedGroups[targetKey] ?: trackedGroups["rules_$targetKey"]
        if (info != null) {
            val scrollTarget = (info.topInContent - with(density) { 8.dp.toPx() })
                .roundToInt()
                .coerceAtLeast(0)
            scrollState.animateScrollTo(scrollTarget)
        }
        pendingScrollGroupKey = null
    }

    LaunchedEffect(focusRequest) {
        val req = focusRequest ?: return@LaunchedEffect
        jumpToSettingsTarget(req.tabIndex, req.groupKey, req.focusClassId)
        onConsumeFocusRequest()
    }

    val allClassesList = remember(s.customClasses) { activeSchoolClasses(s) }
    val teacherProfileCount = remember(signatureVersion) { SignatureHubStore.loadTeacherProfiles(ctx).size }
    val hmSigReady = remember(signatureVersion) { SignatureHubStore.hasHeadmasterSignature(ctx) }
    val ctSigCount = remember(signatureVersion, allClassesList) {
        val activeIds = allClassesList.map { it.id }.toSet()
        SignatureHubStore.configuredClassSignatureIds(ctx).count { it in activeIds }
    }
    val customClassCount = trueCustomClasses(s.customClasses).size
    val customSuffix = if (customClassCount > 0) {
        " (+${bn(customClassCount.toString())} নতুন)"
    } else {
        ""
    }
    val syncHeaderBadge = remember(backupStatus) { resolveTopSyncBadgeInfo(backupStatus) }
    val thirdFmt = if (backupStatus.csvBackupFormat == CsvBackupFormat.CSV) "CSV" else "Excel"

    val syncBadgeBg = if (syncHeaderBadge.state == TopSyncBadgeState.PENDING || syncHeaderBadge.state == TopSyncBadgeState.NOT_SYNCED) {
        AmberBg
    } else if (syncHeaderBadge.state == TopSyncBadgeState.ERROR) {
        RoseBg
    } else if (syncHeaderBadge.state == TopSyncBadgeState.DISABLED) {
        SlateBg
    } else {
        TealSoft
    }
    val syncBadgeTextColor = when (syncHeaderBadge.state) {
        TopSyncBadgeState.ERROR -> RoseDanger
        TopSyncBadgeState.PENDING, TopSyncBadgeState.NOT_SYNCED -> AmberNotice
        TopSyncBadgeState.DISABLED -> SlateMuted
        else -> TealDark
    }

    val aiSubtitle = when {
        geminiApiKey.isBlank() -> "API Key যুক্ত করা হয়নি"
        geminiOrderedModels.isEmpty() -> "API Key সংরক্ষিত · মডেল নির্বাচন বাকি"
        else -> "${geminiOrderedModels.first()} · মোট ${bn(geminiOrderedModels.size.toString())}/৩টি"
    }
    val aiBadgeText = when {
        geminiApiKey.isBlank() -> "বাকি"
        geminiOrderedModels.isEmpty() -> "মডেল বাকি"
        else -> "প্রস্তুত (${bn(geminiOrderedModels.size.toString())})"
    }
    val aiBadgeColor = if (geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty()) EmeraldGrade else AmberNotice
    val aiBadgeBg = if (geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty()) TealSoft else AmberBg

    val signaturesSubtitle = buildString {
        if (teacherProfileCount > 0) {
            append("${bn(teacherProfileCount.toString())} জন শিক্ষক · ")
        }
        append("${bn(allClassesList.size.toString())}টি শ্রেণি$customSuffix · প্রধান: ${if (hmSigReady) "✓" else "খালি"} · স্বাক্ষর: ${bn(ctSigCount.toString())}/${bn(allClassesList.size.toString())}")
    }
    val customFieldsSubtitle = if (s.customFields.isEmpty()) "কোনো অতিরিক্ত ফিল্ড নেই" else "বর্তমান ${bn(s.customFields.size.toString())}টি অতিরিক্ত ফিল্ড"
    val backupSubtitle = "মডুলার: ${if (backupStatus.driveSyncEnabled) "চালু" else "বন্ধ"} · পূর্ণ: ${if (backupStatus.driveEnabled) "চালু" else "বন্ধ"} · $thirdFmt"

    val searchableSettings = listOf(
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.SCHOOL),
            titleBn = "বিদ্যালয় ও শিক্ষাবর্ষ",
            subtitleBn = "${s.school.ifBlank { "নাম সেট করুন" }} · ${bn(s.year)}",
            sectionLabelBn = "সাধারণ",
            keywords = "school name year eiin upazila district headmaster বিদ্যালয় নাম শিক্ষাবর্ষ উপজেলা জেলা প্রধান শিক্ষক",
            icon = Icons.Rounded.School,
            testTag = "settings_search_school"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.COLLAB),
            titleBn = "আমন্ত্রণ কোড ও যোগদান অনুরোধ",
            subtitleBn = activeSchool?.let { "কোড: ${it.joinCode}" }.orEmpty(),
            sectionLabelBn = "সাধারণ",
            keywords = "invite join code request team qr আমন্ত্রণ কোড যোগদান অনুরোধ শিক্ষক",
            icon = Icons.Rounded.QrCode2,
            badgeText = if (joinRequests.isNotEmpty() && isAdmin) "${bn(joinRequests.size.toString())} অনুরোধ" else null,
            badgeColor = AmberNotice,
            badgeContainerColor = AmberBg,
            testTag = "settings_search_collab",
            visible = showCollaborationUi && activeSchool != null
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.MEMBERS),
            titleBn = "সদস্য তালিকা ও অনুমতি",
            subtitleBn = activeSchool?.let { "${bn(it.members.size.toString())} জন শিক্ষক যুক্ত আছেন" }.orEmpty(),
            sectionLabelBn = "সাধারণ",
            keywords = "members role permission admin teacher সদস্য শিক্ষক অনুমতি অ্যাডমিন",
            icon = Icons.Rounded.AdminPanelSettings,
            testTag = "settings_search_members",
            visible = showCollaborationUi && activeSchool != null
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.SIGNATURES),
            titleBn = "শ্রেণি, শিক্ষক ও স্বাক্ষর হাব",
            subtitleBn = signaturesSubtitle,
            sectionLabelBn = "সাধারণ",
            keywords = "class teacher signature headmaster custom class শ্রেণি শিক্ষক স্বাক্ষর সই",
            icon = Icons.Rounded.Badge,
            testTag = "settings_search_signatures"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES),
            titleBn = "ফলাফল ও পাস-ফেল শর্তাবলী",
            subtitleBn = "গ্রেডিং, পাস নম্বর, অনুপস্থিত ও র‍্যাংকিং নীতিমালা",
            sectionLabelBn = "সাধারণ",
            keywords = "rules pass fail grade gpa ranking merit absent শর্তাবলী পাস ফেইল গ্রেড মেধাক্রম",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_PASS),
            titleBn = "পাশ নম্বর ও অনুপস্থিতি",
            subtitleBn = "বিষয়ভিত্তিক ${com.kgps.result.fmt(s.resultRules.regularPassPct)}% পাশ ও অনুপস্থিত নির্দেশক",
            sectionLabelBn = "ফলাফল ও পাস-ফেল শর্তাবলী",
            keywords = "pass percentage fail indicator absent special needs পাশ নম্বর ফেল অনুপস্থিত",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules_pass"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_CORE_SUBJECTS),
            titleBn = "মূল বিষয়ভিত্তিক ফলাফল",
            subtitleBn = if (s.resultRules.coreSubjectsOnlyEnabled) "শুধু মূল বিষয় চালু" else "সব বিষয় বিবেচ্য",
            sectionLabelBn = "ফলাফল ও পাস-ফেল শর্তাবলী",
            keywords = "core subjects custom evaluation marks মূল বিষয় কাস্টম নম্বর",
            icon = Icons.Rounded.Tune,
            testTag = "settings_search_rules_core"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_MERIT),
            titleBn = "উত্তীর্ণ ও মেধাক্রম বিন্যাস",
            subtitleBn = "উত্তীর্ণ শর্ত, অনুত্তীর্ণ ক্রম ও যৌথ মেধাক্রম",
            sectionLabelBn = "ফলাফল ও পাস-ফেল শর্তাবলী",
            keywords = "merit promotion rank joint tie breaker উত্তীর্ণ মেধাক্রম যৌথ রোল",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules_merit"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_ATTENDANCE_TERM),
            titleBn = "উপস্থিতি, প্রান্তিক গড় ও দশমিক",
            subtitleBn = "দশমিক: ${s.resultRules.markDecimalPrecision.shortLabelBn} · উপস্থিতি ${if (s.resultRules.attendanceRuleEnabled) "অন" else "অফ"}",
            sectionLabelBn = "ফলাফল ও পাস-ফেল শর্তাবলী",
            keywords = "attendance term average decimal উপস্থিতি প্রান্তিক গড় দশমিক",
            icon = Icons.Rounded.CalendarMonth,
            testTag = "settings_search_rules_attendance"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.RULES, SettingsChromePage.RULES_GUIDELINES),
            titleBn = "সরকারি মূল্যায়ন নির্দেশিকা",
            subtitleBn = "মূল্যায়ন ধারা ও শর্ত প্রয়োগ নিয়ন্ত্রণ",
            sectionLabelBn = "ফলাফল ও পাস-ফেল শর্তাবলী",
            keywords = "govt guideline policy instruction সরকারি নির্দেশিকা নীতিমালা",
            icon = Icons.Rounded.Gavel,
            testTag = "settings_search_rules_guidelines"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.THEME),
            titleBn = "অ্যাপের থিম",
            subtitleBn = "${appThemeMode.labelBn} · ${appThemeMode.descriptionBn}",
            sectionLabelBn = "প্রদর্শনী ও ফন্ট",
            keywords = "theme dark night light day system mode থিম নাইট ডে ডার্ক লাইট",
            icon = if (com.kgps.result.ui.theme.AppThemeState.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
            testTag = "settings_search_theme"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.APP_FONT_BN),
            titleBn = "অ্যাপের বাংলা ফন্ট",
            subtitleBn = activeAppBnFontLabel,
            sectionLabelBn = "ফন্ট ব্যবস্থাপনা",
            keywords = "app font ui bangla text ফন্ট বাংলা লেখা মেনু",
            icon = Icons.Rounded.TextFields,
            testTag = "settings_search_app_font_bn"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.APP_FONT_EN),
            titleBn = "অ্যাপের ইংরেজি ফন্ট",
            subtitleBn = activeAppEnFontLabel,
            sectionLabelBn = "ফন্ট ব্যবস্থাপনা",
            keywords = "app font ui english text number ফন্ট ইংরেজি সংখ্যা",
            icon = Icons.Rounded.TextFields,
            testTag = "settings_search_app_font_en"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.PDF_FONT_BN),
            titleBn = "PDF বাংলা ফন্ট",
            subtitleBn = activePdfBnFontLabel,
            sectionLabelBn = "ফন্ট ব্যবস্থাপনা",
            keywords = "pdf report font print bangla progress card blank sheet পিডিএফ বাংলা ফন্ট রিপোর্ট প্রিন্ট",
            icon = Icons.Rounded.FontDownload,
            testTag = "settings_search_pdf_font_bn"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.FONTS_MENU, SettingsChromePage.PDF_FONT_EN),
            titleBn = "PDF ইংরেজি ফন্ট",
            subtitleBn = activePdfEnFontLabel,
            sectionLabelBn = "ফন্ট ব্যবস্থাপনা",
            keywords = "pdf report font print english progress card blank sheet পিডিএফ ইংরেজি ফন্ট রিপোর্ট প্রিন্ট",
            icon = Icons.Rounded.FontDownload,
            testTag = "settings_search_pdf_font_en"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.MARK_PRECISION),
            titleBn = "নম্বর ও ফলাফলের দশমিক ঘর",
            subtitleBn = "সক্রিয়: ${s.resultRules.markDecimalPrecision.labelBn}",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "decimal precision round fraction mark দশমিক রাউন্ড নম্বর ভগ্নাংশ",
            icon = Icons.Rounded.Tune,
            testTag = "settings_search_mark_precision"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.PASSPORT_PHOTO_SIZE),
            titleBn = "পাসপোর্ট ছবির সাইজ",
            subtitleBn = "সক্রিয়: ${activePassportSize.labelBn}",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "passport photo size 35x45 45x55 3545 4555 পাসপোর্ট ছবি সাইজ মাপ",
            icon = Icons.Rounded.Badge,
            testTag = "settings_search_passport_photo_size"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.STUDENT_ID_FORMAT),
            titleBn = "শিক্ষার্থী আইডি কম্বিনেশন",
            subtitleBn = "উদাহরণ: $studentIdPreview (${activeStudentIdConfig.pattern})",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "student id format pattern combination auto generate ২৬৫০৩ শিক্ষার্থী আইডি কম্বিনেশন অটো",
            icon = Icons.Rounded.Badge,
            testTag = "settings_search_student_id_format"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.LOGO),
            titleBn = "প্রাথমিক শিক্ষা অধিদপ্তর লোগো",
            subtitleBn = "সক্রিয়: $activeLogoLabel",
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "dpe logo cover watermark লোগো প্রাথমিক শিক্ষা অধিদপ্তর কভার",
            icon = Icons.Rounded.Image,
            testTag = "settings_search_logo"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.REPORTS_MENU, SettingsChromePage.CUSTOM_FIELDS),
            titleBn = "কাস্টম ডাটাবেস ফিল্ড",
            subtitleBn = customFieldsSubtitle,
            sectionLabelBn = "রিপোর্ট, প্রিন্ট ও ফর্ম",
            keywords = "custom field form database column কাস্টম ফিল্ড ফর্ম ডাটাবেস",
            icon = Icons.Rounded.Description,
            testTag = "settings_search_custom_fields"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.BACKUP),
            titleBn = "অটো ব্যাকআপ ও সিঙ্ক",
            subtitleBn = backupSubtitle,
            sectionLabelBn = "ডাটা ও ব্যাকআপ",
            keywords = "backup sync google drive local photo archive retention raw scan csv excel ব্যাকআপ সিঙ্ক ড্রাইভ লোকাল",
            icon = Icons.Rounded.Backup,
            badgeText = syncHeaderBadge.labelBn,
            badgeColor = syncBadgeTextColor,
            badgeContainerColor = syncBadgeBg,
            testTag = "settings_search_backup"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.CSV_JSON),
            titleBn = "PDF, CSV ও JSON ডাটা",
            subtitleBn = "মোট ${bn(students.size.toString())} জন শিক্ষার্থীর ফাইল",
            sectionLabelBn = "ডাটা ও ব্যাকআপ",
            keywords = "export import pdf csv json file backup restore ইমপোর্ট এক্সপোর্ট ফাইল",
            icon = Icons.Rounded.UploadFile,
            testTag = "settings_search_csv_json"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.DANGER),
            titleBn = "ডাটা রিসেট ও মুছে ফেলা",
            subtitleBn = "শ্রেণি, বিষয়, বেসিক তথ্য বা সম্পূর্ণ ডাটা রিসেট",
            sectionLabelBn = "ডাটা ও ব্যাকআপ",
            keywords = "reset delete clear wipe danger fingerprint রিসেট মুছে ফেলা ডিলিট",
            icon = Icons.Rounded.WarningAmber,
            iconTint = RoseDanger,
            titleColor = RoseDanger,
            testTag = "settings_search_danger",
            visible = isAdmin
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.AI_MODELS),
            titleBn = "Gemini AI ও মডেল",
            subtitleBn = aiSubtitle,
            sectionLabelBn = "AI ও অ্যাকাউন্ট",
            keywords = "gemini ai api key model scanner rpm delay এআই মডেল এপিআই স্ক্যানার",
            icon = Icons.Rounded.AutoAwesome,
            badgeText = aiBadgeText,
            badgeColor = aiBadgeColor,
            badgeContainerColor = aiBadgeBg,
            testTag = "settings_search_aiproxy"
        ),
        ChromeSettingsSearchItem(
            pageStack = listOf(SettingsChromePage.ROOT, SettingsChromePage.ACCOUNT),
            titleBn = "অ্যাকাউন্ট ও অ্যাপ তথ্য",
            subtitleBn = if (showCollaborationUi) "সাইন আউট, বিদ্যালয় ত্যাগ ও সংস্করণ ১.০.০" else "সাইন আউট ও সংস্করণ ১.০.০",
            sectionLabelBn = "AI ও অ্যাকাউন্ট",
            keywords = "account sign out logout leave school version about অ্যাকাউন্ট সাইন আউট সংস্করণ ভার্সন",
            icon = Icons.Rounded.AccountCircle,
            testTag = "settings_search_account"
        )
    )

    @Composable
    fun SettingsTrackedGroup(
        groupKey: String,
        title: String,
        subtitle: String? = null,
        badgeText: String? = null,
        badgeColor: Color = TealDark,
        badgeContainerColor: Color = TealSoft,
        icon: ImageVector,
        headerTestTag: String,
        isDanger: Boolean = false,
        content: @Composable ColumnScope.() -> Unit
    ) {
        val expanded = expandedGroupKey == groupKey
        TrackedGroupBox(
            key = groupKey,
            title = title,
            badgeText = badgeText,
            icon = icon,
            expanded = expanded,
            contentRootY = { contentRootY },
            trackedGroups = trackedGroups,
            onCollapse = {
                if (expandedGroupKey == groupKey) {
                    expandedGroupKey = null
                }
            }
        ) {
            ModernAccordionCard(
                title = title,
                subtitle = subtitle,
                badgeText = badgeText,
                badgeColor = badgeColor,
                badgeContainerColor = badgeContainerColor,
                icon = icon,
                isDanger = isDanger,
                expanded = expanded,
                isScrolling = { scrollState.isScrollInProgress },
                headerTestTag = headerTestTag,
                onToggle = {
                    expandedGroupKey = if (expanded) null else groupKey
                }
            ) {
                BrowseLockShield(
                    locked = browseLockEnabled,
                    onBlockedTap = onBrowseLockedTap,
                    onUnlock = { browseLockEnabled = false }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }

    ChromeSettingsThemedColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(chromeSettingsCanvasColor())
            .imePadding()
    ) {
        ChromeSettingsTopBar(
            title = "সেটিংস",
            parentBreadcrumb = null,
            canNavigateBack = false,
            searchOpen = searchOpen,
            searchQuery = settingsSearchQuery,
            onNavigateUp = { if (selectedTab == 1) selectedTab = 0 else onBack() },
            onToggleSearch = { open ->
                searchOpen = open
                if (!open) settingsSearchQuery = ""
            },
            onSearchQueryChange = { settingsSearchQuery = it }
        )

        if (!searchOpen) {
            SettingsSegmentedTabBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        val y = coords.positionInRoot().y
                        if (abs(y - contentRootY) > 0.5f) {
                            contentRootY = y
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
        Column(
            Modifier
                .widthIn(max = 1040.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (searchOpen && settingsSearchQuery.isNotBlank()) {
                    val matches = filterChromeSettingsItems(searchableSettings, settingsSearchQuery)
                    if (matches.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(26.dp),
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "“$settingsSearchQuery” এর সাথে কোনো সেটিংস মেলেনি",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SlateText
                                )
                                Text(
                                    text = "অন্য শব্দ যেমন ফন্ট, থিম, ব্যাকআপ, লোগো বা শর্তাবলী লিখে খুঁজুন",
                                    fontSize = 12.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                    } else {
                        ChromeSectionTitle("খোঁজার ফলাফল (${bn(matches.size.toString())})")
                        ChromePreferenceGroup {
                            matches.forEachIndexed { idx, item ->
                                if (idx > 0) ChromeRowDivider()
                                ChromePreferenceRow(
                                    title = item.titleBn,
                                    subtitle = "${item.sectionLabelBn} · ${item.subtitleBn}",
                                    icon = item.icon,
                                    iconTint = item.iconTint,
                                    titleColor = item.titleColor,
                                    badgeText = item.badgeText,
                                    badgeColor = item.badgeColor,
                                    badgeContainerColor = item.badgeContainerColor,
                                    testTag = item.testTag,
                                    onClick = { jumpToChromePage(item.pageStack.last()) }
                                )
                            }
                        }
                    }
            } else if (selectedTab == 1) {
                SettingsBrowseSafetyBar(
                    browseLockEnabled = browseLockEnabled,
                    hasExpandedCard = trackedGroups.values.any { it.expanded },
                    onToggleBrowseLock = { browseLockEnabled = !browseLockEnabled },
                    onCollapseAll = {
                        trackedGroups.values.toList().forEach { info ->
                            if (info.expanded) info.onCollapse()
                        }
                    }
                )
                SettingsRulesTab(
                    rules = settings.resultRules,
                    isAdmin = isAdmin,
                    onUpdateRules = { nextRules ->
                        s = s.copy(resultRules = nextRules)
                        onUpdateResultRules(nextRules)
                    },
                    onShowMessage = onShowMessage,
                    contentRootY = { contentRootY },
                    trackedGroups = trackedGroups,
                    isScrolling = { scrollState.isScrollInProgress },
                    browseLocked = browseLockEnabled,
                    onBlockedTap = onBrowseLockedTap,
                    onUnlockBrowseLock = { browseLockEnabled = false },
                    focusedGroupRequest = focusedRuleGroupRequest
                )
            } else {
                SettingsOverviewCard(
                    schoolName = s.school,
                    year = s.year,
                    studentCount = students.size,
                    activeSchool = activeSchool,
                    currentUserId = currentUserId,
                    isGeminiConfigured = geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty(),
                    geminiModel = geminiOrderedModels.firstOrNull().orEmpty()
                )

                if (!isAdmin) {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "আপনি এই বিদ্যালয়ে \"শিক্ষক\" ভূমিকায় যুক্ত আছেন। আপনার ডেটা অ্যাক্সেস ও সেটিংস বিদ্যালয়ের অ্যাডমিন নির্ধারণ করেন।",
                                fontSize = 12.sp,
                                color = AmberNotice,
                                lineHeight = 17.sp
                            )
                            Text(
                                text = "বর্তমান অনুমতি: ${permissions.summaryBn()}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                        }
                    }
                }

                SettingsBrowseSafetyBar(
                    browseLockEnabled = browseLockEnabled,
                    hasExpandedCard = expandedGroupKey != null,
                    onToggleBrowseLock = { browseLockEnabled = !browseLockEnabled },
                    onCollapseAll = { expandedGroupKey = null }
                )

                SettingsModernCategoryHeader(
                    title = if (showCollaborationUi) "সাধারণ ও শিক্ষক দল" else "সাধারণ",
                    icon = Icons.Rounded.School
                )

            SettingsTrackedGroup(
                groupKey = "school",
                title = "বিদ্যালয় ও শিক্ষাবর্ষ",
                subtitle = s.school.ifBlank { "বিদ্যালয়ের নাম ও ঠিকানা" },
                badgeText = bn(s.year),
                icon = Icons.Rounded.School,
                headerTestTag = "settings_group_school"
            ) {
                TreeBranchItem(isLast = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChromeTextField(
                            value = s.school,
                            onValueChange = { if (isAdmin) s = s.copy(school = it) },
                            enabled = isAdmin,
                            label = { Text("বিদ্যালয়ের নাম") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_school_input")
                        )
                        ChromeTextField(
                            value = s.schoolAddress,
                            onValueChange = { if (isAdmin) s = s.copy(schoolAddress = it) },
                            enabled = isAdmin,
                            label = { Text("বিদ্যালয়ের ঠিকানা (ফ্রন্ট ও ব্যাক কভারে মুদ্রিত হবে)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_address_input")
                        )
                        if (isAdmin && (s.school != settings.school || s.schoolAddress != settings.schoolAddress)) {
                            Button(
                                onClick = {
                                    onUpdateSettings(s)
                                    onShowMessage("বিদ্যালয়ের তথ্য সংরক্ষিত হয়েছে")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().testTag("settings_save_school_btn")
                            ) {
                                Text("বিদ্যালয়ের তথ্য সংরক্ষণ করুন")
                            }
                        }

                        Spacer(Modifier.height(2.dp))
                        SettingsAcademicYearCard(
                            viewedYear = s.year,
                            multiYearState = multiYearState,
                            isAdmin = isAdmin,
                            isViewingArchivedYear = isViewingArchivedYear,
                            isYearEditLocked = isYearEditLocked,
                            onSelectAcademicYear = onSelectAcademicYear,
                            onRequestUnlockYear = onRequestUnlockYear,
                            onRelockYear = onRelockYear,
                            onOpenSwitchYearSetup = { showSwitchYearSetupDialog = true },
                            onOpenPromotionWizard = onOpenPromotionWizard
                        )

                        Spacer(Modifier.height(4.dp))
                        val effectiveAgeBaseDate = remember(s) {
                            StudentProfileHelper.resolveEffectiveAgeBaseDate(s)
                        }
                        val isCustomAgeBaseDate = remember(s.resultRules.ageBaseDate) {
                            StudentProfileHelper.parseDateTriple(s.resultRules.ageBaseDate) != null
                        }
                        val academicYearNum = remember(s.year) {
                            StudentProfileHelper.resolveAcademicYearNumber(s)
                        }
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_age_base_date_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cake,
                                        contentDescription = null,
                                        tint = TealDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "বয়স গণনার বেস তারিখ",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealDark
                                        )
                                        Text(
                                            text = "বর্তমান বেস তারিখ: ${effectiveAgeBaseDate.toBnDdMmYyyy()} " +
                                                if (isCustomAgeBaseDate) "(নির্ধারিত)" else "(স্বয়ংক্রিয়: ১ জানুয়ারি)",
                                            fontSize = 11.sp,
                                            color = SlateText
                                        )
                                    }
                                }
                                Text(
                                    text = "এই তারিখের উপর ভিত্তি করে শিক্ষার্থী কার্ডে ৪+, ৫+... এবং বিস্তারিতে পূর্ণ বয়স (বছর/মাস/দিন) দেখাবে।",
                                    fontSize = 10.5.sp,
                                    color = SlateMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalButton(
                                        onClick = { showAgeBaseDatePicker = true },
                                        enabled = isAdmin,
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_pick_age_base_date_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = TealDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.size(5.dp))
                                        Text("তারিখ বাছাই", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    FilterChip(
                                        selected = !isCustomAgeBaseDate,
                                        enabled = isAdmin,
                                        onClick = {
                                            val updatedRules = s.resultRules.copy(ageBaseDate = "")
                                            s = s.copy(resultRules = updatedRules)
                                            onUpdateResultRules(updatedRules)
                                            val autoDate = StudentProfileHelper.resolveEffectiveAgeBaseDate(s)
                                            onShowMessage("বেস তারিখ স্বয়ংক্রিয় (${autoDate.toBnDdMmYyyy()}) করা হয়েছে")
                                        },
                                        label = {
                                            Text(
                                                "১ জানু ${bn(academicYearNum.toString())}",
                                                fontSize = 10.5.sp
                                            )
                                        },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(!isCustomAgeBaseDate),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_age_base_jan1_btn")
                                    )
                                    val todayDate = remember { StudentProfileHelper.todayLocalDate() }
                                    val todaySelected = isCustomAgeBaseDate &&
                                        effectiveAgeBaseDate == todayDate
                                    FilterChip(
                                        selected = todaySelected,
                                        enabled = isAdmin,
                                        onClick = {
                                            val pickedStr = todayDate.toAsciiDdMmYyyy()
                                            val updatedRules = s.resultRules.copy(ageBaseDate = pickedStr)
                                            s = s.copy(resultRules = updatedRules)
                                            onUpdateResultRules(updatedRules)
                                            onShowMessage("বেস তারিখ আজকের তারিখ (${todayDate.toBnDdMmYyyy()}) নির্ধারিত হয়েছে")
                                        },
                                        label = { Text("আজ", fontSize = 10.5.sp) },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(todaySelected),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_age_base_today_btn")
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "মাসিক রিটার্নের সরকারি অর্থবছর",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealDark
                                        )
                                        Text(
                                            "বর্তমান হিসাব: ${fiscalYearRangeLabelBn(fiscalStartMonth)} (নৈমিত্তিক ছুটি ও বছর হিসাব)",
                                            fontSize = 10.5.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    if (fiscalStartMonth != DEFAULT_FISCAL_YEAR_START_MONTH) {
                                        TextButton(
                                            onClick = {
                                                fiscalStartMonth = DEFAULT_FISCAL_YEAR_START_MONTH
                                                MonthlyReturnLocalStore.saveFiscalYearStartMonth(ctx, DEFAULT_FISCAL_YEAR_START_MONTH)
                                                onShowMessage("সরকারি বছর নির্ধারিত হয়েছে: ${fiscalYearRangeLabelBn(DEFAULT_FISCAL_YEAR_START_MONTH)}")
                                            },
                                            modifier = Modifier.testTag("settings_fiscal_reset_july_btn")
                                        ) {
                                            Text("জুলাই–জুন", fontSize = 11.sp)
                                        }
                                    }
                                }
                                CompactOptionDropdown(
                                    label = "অর্থবছরের শুরু মাস",
                                    valueText = "${RETURN_MONTH_NAMES_BN[(fiscalStartMonth - 1).coerceIn(0, 11)]} (${fiscalYearRangeLabelBn(fiscalStartMonth)})",
                                    options = (1..12).toList(),
                                    isSelected = { fiscalStartMonth == it },
                                    optionLabel = { monthNum ->
                                        "${RETURN_MONTH_NAMES_BN[monthNum - 1]} (${fiscalYearRangeLabelBn(monthNum)})"
                                    },
                                    onSelect = { monthNum ->
                                        fiscalStartMonth = monthNum
                                        MonthlyReturnLocalStore.saveFiscalYearStartMonth(ctx, monthNum)
                                        onShowMessage("অর্থবছরের শুরু মাস: ${fiscalYearRangeLabelBn(monthNum)}")
                                    },
                                    testTag = "settings_fiscal_year_dropdown",
                                    optionTestTag = { monthNum -> "settings_fiscal_month_$monthNum" }
                                )
                            }
                        }
                    }
                }
            }

            if (showCollaborationUi && activeSchool != null) {
                SettingsTrackedGroup(
                    groupKey = "collab",
                    title = "আমন্ত্রণ কোড ও যোগদান অনুরোধ",
                    subtitle = if (joinRequests.isNotEmpty() && isAdmin) {
                        "কোড: ${activeSchool.joinCode} · নতুন অনুরোধ অপেক্ষমাণ"
                    } else {
                        "কোড: ${activeSchool.joinCode}"
                    },
                    badgeText = if (joinRequests.isNotEmpty() && isAdmin) "${bn(joinRequests.size.toString())} অনুরোধ" else "কোড",
                    badgeColor = if (joinRequests.isNotEmpty() && isAdmin) AmberNotice else TealPrimary,
                    badgeContainerColor = if (joinRequests.isNotEmpty() && isAdmin) AmberBg else TealSoft,
                    icon = Icons.Rounded.QrCode2,
                    headerTestTag = "settings_group_collab"
                ) {
                    TreeBranchItem(isLast = !(isAdmin && joinRequests.isNotEmpty())) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("আমন্ত্রণ কোড (অন্য শিক্ষককে দিন)", fontSize = 11.5.sp, color = SlateMuted)
                                        Text(
                                            activeSchool.joinCode,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark,
                                            letterSpacing = 2.sp,
                                            modifier = Modifier.testTag("settings_join_code_text")
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(activeSchool.joinCode))
                                            onShowMessage("স্কুল কোড কপি হয়েছে: ${activeSchool.joinCode}")
                                        },
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("settings_copy_code_btn")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("কপি", fontSize = 12.sp)
                                    }
                                    if (isAdmin) {
                                        IconButton(
                                            onClick = { askRegenerateCode = true },
                                            modifier = Modifier.size(44.dp).testTag("settings_regen_code_btn")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "নতুন কোড তৈরি করুন", tint = TealPrimary)
                                        }
                                    }
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text("অ্যাডমিন অনুমোদন: সর্বদা চালু", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = TealDark)
                                    Text(
                                        "নতুন শিক্ষক কোড পাঠানোর পর অ্যাডমিন তার শ্রেণি ও বিষয়ের অনুমতি নির্ধারণ করে অনুমোদন করবেন। একজন ব্যবহারকারী একটিমাত্র বিদ্যালয়ে যুক্ত থাকতে পারবেন।",
                                        fontSize = 11.sp,
                                        color = SlateMuted,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    if (isAdmin && joinRequests.isNotEmpty()) {
                        TreeBranchItem(isLast = true) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "অপেক্ষমান যোগদানের অনুরোধ (${bn(joinRequests.size.toString())})",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = AmberNotice
                                )
                                joinRequests.forEach { req ->
                                    Surface(
                                        color = AmberBg,
                                        border = BorderStroke(1.dp, AmberBorder),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column {
                                                Text(req.displayName.ifBlank { "শিক্ষক" }, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                if (req.email.isNotBlank()) {
                                                    Text(req.email, fontSize = 11.sp, color = SlateMuted)
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onRejectJoinRequest(req.uid) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    shape = RoundedCornerShape(50),
                                                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("বাতিল", fontSize = 11.5.sp, color = RoseDanger) }
                                                Button(
                                                    onClick = { pendingApproveRequest = req },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1.4f)
                                                ) { Text("অনুমোদন ও অ্যাক্সেস দিন", fontSize = 11.5.sp) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsTrackedGroup(
                    groupKey = "members",
                    title = "সদস্য তালিকা ও অনুমতি",
                    subtitle = "${bn(activeSchool.members.size.toString())} জন শিক্ষক যুক্ত আছেন",
                    badgeText = if (isOwner) "প্রতিষ্ঠাতা" else activeSchool.roleOf(currentUserId).labelBn,
                    icon = Icons.Rounded.AdminPanelSettings,
                    headerTestTag = "settings_group_members"
                ) {
                    TreeBranchItem(isLast = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeSchool.members.forEach { member ->
                                val memberIsOwner = member.uid == activeSchool.ownerUid
                                val isSelf = member.uid == currentUserId
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = null,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = member.name.ifBlank { "শিক্ষক" } + if (isSelf) " (আপনি)" else "",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (member.email.isNotBlank()) {
                                                    Text(member.email, fontSize = 11.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Surface(
                                                color = if (member.role == MemberRole.ADMIN) TealContainer else MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (memberIsOwner) "প্রতিষ্ঠাতা" else member.role.labelBn,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (member.role == MemberRole.ADMIN) TealDark else SlateMuted,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = if (member.role == MemberRole.ADMIN) "অ্যাক্সেস: পূর্ণ অ্যাডমিন অ্যাক্সেস" else "অ্যাক্সেস: ${member.permissions.summaryBn()}",
                                            fontSize = 11.sp,
                                            color = if (member.role == MemberRole.ADMIN) TealDark else SlateMuted
                                        )

                                        if (isAdmin && !memberIsOwner && !isSelf) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (member.role == MemberRole.TEACHER) {
                                                    FilledTonalButton(
                                                        onClick = { pendingEditMember = member },
                                                        shape = RoundedCornerShape(50),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(Modifier.size(4.dp))
                                                        Text("অ্যাক্সেস / অনুমতি", fontSize = 11.sp)
                                                    }
                                                }
                                                val nextRole = if (member.role == MemberRole.ADMIN) MemberRole.TEACHER else MemberRole.ADMIN
                                                TextButton(
                                                    onClick = { onUpdateMemberRole(member.uid, nextRole) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        if (nextRole == MemberRole.ADMIN) "অ্যাডমিন বানান" else "শিক্ষক বানান",
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { pendingRemoveMember = member },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(Icons.Rounded.PersonRemove, contentDescription = "সদস্য অপসারণ", tint = RoseDanger, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsTrackedGroup(
                groupKey = "signatures",
                title = "শিক্ষক, শ্রেণি ও স্বাক্ষর হাব",
                subtitle = signaturesSubtitle,
                badgeText = if (teacherProfileCount > 0) {
                    "${bn(teacherProfileCount.toString())} শিক্ষক"
                } else {
                    "${bn(allClassesList.size.toString())} শ্রেণি"
                },
                icon = Icons.Rounded.Badge,
                headerTestTag = "settings_group_signatures"
            ) {
                TreeBranchItem(isLast = true) {
                    SettingsSignatureHubContent(
                        students = students,
                        settings = s,
                        isAdmin = isAdmin,
                        signatureVersion = signatureVersion,
                        highlightedClassId = highlightedSigClassId,
                        onUpdateSettings = { next ->
                            s = next
                            onUpdateSettings(next)
                        },
                        onRequestAddCustomClass = { showAddCustomClassDialog = true },
                        onRequestRemoveCustomClass = { cc -> pendingRemoveCustomClass = cc },
                        onSignatureChanged = onSignatureChanged,
                        onShowMessage = onShowMessage
                    )
                }
            }

            SettingsModernCategoryHeader(
                title = "থিম ও ফন্ট",
                icon = Icons.Rounded.FontDownload
            )

            SettingsTrackedGroup(
                groupKey = "theme",
                title = "অ্যাপের থিম",
                subtitle = appThemeMode.descriptionBn,
                badgeText = appThemeMode.labelBn,
                icon = if (com.kgps.result.ui.theme.AppThemeState.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                headerTestTag = "settings_group_theme"
            ) {
                val themeOptions = listOf(
                    com.kgps.result.ui.theme.AppThemeMode.SYSTEM to "settings_theme_mode_system",
                    com.kgps.result.ui.theme.AppThemeMode.LIGHT to "settings_theme_mode_light",
                    com.kgps.result.ui.theme.AppThemeMode.DARK to "settings_theme_mode_dark"
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        themeOptions.forEachIndexed { idx, (modeOption, modeTag) ->
                            if (idx > 0) ChromeRadioDivider()
                            ChromeRadioOptionRow(
                                title = modeOption.labelBn,
                                subtitle = modeOption.descriptionBn,
                                selected = appThemeMode == modeOption,
                                testTag = modeTag,
                                onClick = { onSelectAppThemeMode(modeOption) }
                            )
                        }
                    }
                }
            }

            val activeAppBnFamily = remember(appFontId) { appComposeFontFamily(appFontId) }
            val activeAppEnFamily = remember(appEnglishFontId) { appComposeFontFamily(appEnglishFontId) }

            SettingsTrackedGroup(
                groupKey = "app_font",
                title = "ভাগ ১: অ্যাপসের নিজস্ব ফন্ট",
                subtitle = "অ্যাপের লেখা ও মেনু · $activeAppFontLabel",
                badgeText = "অ্যাপ UI",
                icon = Icons.Rounded.TextFields,
                headerTestTag = "settings_group_app_font"
            ) {
                TreeBranchItem(isLast = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "বাংলার জন্য আলাদা বাংলা ফন্ট এবং ইংরেজি/সংখ্যা/কোডের জন্য আলাদা ইংরেজি ফন্ট নির্বাচন করুন — একই স্ক্রিনে উভয় ফন্ট একসাথে প্রযোজ্য হবে।",
                            fontSize = 11.5.sp,
                            color = SlateMuted
                        )
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    "লাইভ মিশ্র প্রিভিউ (অ্যাপ UI): বাংলা = $activeAppBnFontLabel · ইংরেজি = $activeAppEnFontLabel",
                                    fontSize = 10.5.sp,
                                    color = TealDark,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = buildMixedScriptAnnotatedString(
                                        "শ্রেণি: Class 3 · রোল 01 — মিতু (GPA A+ 2026)",
                                        bnFamily = activeAppBnFamily,
                                        enFamily = activeAppEnFamily
                                    ),
                                    fontSize = 13.sp,
                                    color = SlateText
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = appFontScriptTab == "bn",
                                onClick = { appFontScriptTab = "bn" },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(appFontScriptTab == "bn"),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_app_font_tab_bn"),
                                label = {
                                    Text(
                                        "বাংলা ফন্ট",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                            FilterChip(
                                selected = appFontScriptTab == "en",
                                onClick = { appFontScriptTab = "en" },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(appFontScriptTab == "en"),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_app_font_tab_en"),
                                label = {
                                    Text(
                                        "ইংরেজি ফন্ট",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }

                        val activeAppList = if (appFontScriptTab == "bn") BENGALI_APP_FONT_LIST else ENGLISH_APP_FONT_LIST
                        val selectedAppFontForTab = if (appFontScriptTab == "bn") appFontId else appEnglishFontId
                        activeAppList.forEach { font ->
                            val selected = selectedAppFontForTab == font.id
                            val sampleFamily = remember(font.id) {
                                appComposeFontFamily(font.id)
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_app_font_${font.id}")
                                    .clickable {
                                        if (appFontScriptTab == "bn") {
                                            onSelectAppFont(font.id)
                                        } else {
                                            onSelectAppEnglishFont(font.id)
                                        }
                                    },
                                color = if (selected) TealContainer.copy(alpha = 0.65f) else SlateBg,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = {
                                            if (appFontScriptTab == "bn") {
                                                onSelectAppFont(font.id)
                                            } else {
                                                onSelectAppEnglishFont(font.id)
                                            }
                                        }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(font.labelBn, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(font.descriptionBn, fontSize = 11.sp, color = SlateMuted)
                                        Text(
                                            if (appFontScriptTab == "en") {
                                                "Result Maker Dashboard · Class 1–5 · Roll 01 (2026)"
                                            } else {
                                                "ড্যাশবোর্ড, শ্রেণি ও শিক্ষার্থী তালিকা — ২০২৬"
                                            },
                                            fontSize = 12.5.sp,
                                            fontFamily = sampleFamily,
                                            color = SlateText,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val activePdfBnFamily = remember(s.pdfFont) {
                FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, s.pdfFont, false)))
            }
            val activePdfEnFamily = remember(s.pdfEnglishFont) {
                FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, s.pdfEnglishFont, false)))
            }

            SettingsTrackedGroup(
                groupKey = "font",
                title = "ভাগ ২: রিপোর্ট ও অন্যান্য PDF ফন্ট",
                subtitle = "প্রগতি প্রতিবেদন ও ফাঁকা শিট · $activeFontLabel",
                badgeText = "PDF ফন্ট",
                icon = Icons.Rounded.FontDownload,
                headerTestTag = "settings_group_font"
            ) {
                TreeBranchItem(isLast = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isAdmin) {
                                "একই ডকুমেন্ট বা ফাঁকা শিটে বাংলা অংশ নির্বাচিত বাংলা ফন্টে এবং ইংরেজি অক্ষর/সংখ্যা/রেফারেন্স কোড নির্বাচিত ইংরেজি ফন্টে মুদ্রিত হবে।"
                            } else {
                                "একই ডকুমেন্ট বা ফাঁকা শিটে বাংলা ও ইংরেজি উভয় ফন্ট একসাথে কাজ করবে (নিজের ডিভাইসের PDF ফন্ট পরিবর্তন করতে পারবেন)।"
                            },
                            fontSize = 11.5.sp,
                            color = SlateMuted
                        )
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    "লাইভ মিশ্র প্রিভিউ (PDF): বাংলা = $activePdfBnFontLabel · ইংরেজি = $activePdfEnFontLabel",
                                    fontSize = 10.5.sp,
                                    color = TealDark,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = buildMixedScriptAnnotatedString(
                                        "ফাঁকা শিট / Progress Report · Roll 05 · REF:C3-BAN · Grade A+",
                                        bnFamily = activePdfBnFamily,
                                        enFamily = activePdfEnFamily
                                    ),
                                    fontSize = 13.sp,
                                    color = SlateText
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = pdfFontScriptTab == "bn",
                                onClick = { pdfFontScriptTab = "bn" },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(pdfFontScriptTab == "bn"),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_pdf_font_tab_bn"),
                                label = {
                                    Text(
                                        "বাংলা ফন্ট (PDF)",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                            FilterChip(
                                selected = pdfFontScriptTab == "en",
                                onClick = { pdfFontScriptTab = "en" },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(pdfFontScriptTab == "en"),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_pdf_font_tab_en"),
                                label = {
                                    Text(
                                        "ইংরেজি ফন্ট (PDF)",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }

                        val activePdfList = if (pdfFontScriptTab == "bn") BENGALI_PDF_FONT_LIST else ENGLISH_PDF_FONT_LIST
                        val selectedPdfFontForTab = if (pdfFontScriptTab == "bn") s.pdfFont else s.pdfEnglishFont
                        activePdfList.forEach { font ->
                            val selected = selectedPdfFontForTab == font.id
                            val sampleFamily = remember(font.id) {
                                FontFamily(androidx.compose.ui.text.font.Typeface(PdfGen.resolveTypeface(ctx, font.id, false)))
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_font_${font.id}")
                                    .clickable {
                                        val next = if (pdfFontScriptTab == "bn") {
                                            s.copy(pdfFont = font.id)
                                        } else {
                                            s.copy(pdfEnglishFont = font.id)
                                        }
                                        s = next
                                        onUpdateSettings(next)
                                    },
                                color = if (selected) TealContainer.copy(alpha = 0.65f) else SlateBg,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = {
                                            val next = if (pdfFontScriptTab == "bn") {
                                                s.copy(pdfFont = font.id)
                                            } else {
                                                s.copy(pdfEnglishFont = font.id)
                                            }
                                            s = next
                                            onUpdateSettings(next)
                                        }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(font.labelBn, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(font.descriptionBn, fontSize = 11.sp, color = SlateMuted)
                                        Text(
                                            if (pdfFontScriptTab == "en") {
                                                "Progress Report Card & Blank Sheet · Class V (2026)"
                                            } else {
                                                "শিখন অগ্রগতি প্রতিবেদন ও নম্বরপত্র — ২০২৬"
                                            },
                                            fontSize = 12.5.sp,
                                            fontFamily = sampleFamily,
                                            color = SlateText,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsModernCategoryHeader(
                title = "রিপোর্ট, প্রিন্ট ও ফর্ম",
                icon = Icons.Rounded.Description
            )

            SettingsTrackedGroup(
                groupKey = "mark_precision",
                title = "নম্বর ও ফলাফলের দশমিক ঘর",
                subtitle = "সক্রিয়: ${s.resultRules.markDecimalPrecision.labelBn}",
                badgeText = s.resultRules.markDecimalPrecision.shortLabelBn,
                icon = Icons.Rounded.Tune,
                headerTestTag = "settings_group_mark_precision"
            ) {
                TreeBranchItem(isLast = true) {
                    MarkDecimalPrecisionSelectorBody(
                        selectedPrecision = s.resultRules.markDecimalPrecision,
                        enabled = isAdmin,
                        onSelect = { prec ->
                            val nextRules = s.resultRules.copy(markDecimalPrecision = prec)
                            s = s.copy(resultRules = nextRules)
                            onUpdateResultRules(nextRules)
                            onShowMessage("নম্বর হিসাবের দশমিক ঘর '${prec.labelBn}' নির্ধারিত হয়েছে")
                        }
                    )
                }
            }

            SettingsTrackedGroup(
                groupKey = "passport_photo_size",
                title = "পাসপোর্ট ছবির সাইজ",
                subtitle = "সক্রিয়: ${activePassportSize.labelBn} · ${activePassportSize.subtitleBn}",
                badgeText = activePassportSize.labelBn,
                icon = Icons.Rounded.Badge,
                headerTestTag = "settings_group_passport_photo_size"
            ) {
                TreeBranchItem(isLast = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PassportPhotoSize.entries.forEach { sizeOption ->
                            val selected = activePassportSize == sizeOption
                            Surface(
                                color = if (selected) TealContainer.copy(alpha = 0.65f) else SlateBg,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) TealPrimary else SlateOutline
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 76.dp)
                                    .testTag("settings_passport_size_${sizeOption.id}")
                                    .clickable {
                                        PassportPhotoPrefsStore.setSize(ctx, sizeOption)
                                        onShowMessage("পাসপোর্ট ছবির সাইজ '${sizeOption.labelBn}' নির্ধারিত হয়েছে")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Proportional mini portrait ratio preview box
                                    val frameH = 44.dp
                                    val frameW = (44f * sizeOption.aspect).dp
                                    Box(
                                        modifier = Modifier
                                            .size(width = frameW, height = frameH)
                                            .background(
                                                color = if (selected) TealPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .border(
                                                width = 1.4.dp,
                                                color = if (selected) TealPrimary else SlateMuted,
                                                shape = RoundedCornerShape(4.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = TealDark,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = sizeOption.labelBn,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) TealDark else SlateText,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = sizeOption.subtitleBn,
                                            fontSize = 10.sp,
                                            color = SlateMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsTrackedGroup(
                groupKey = "student_id_format",
                title = "শিক্ষার্থী আইডি কম্বিনেশন",
                subtitle = "উদাহরণ: $studentIdPreview · প্যাটার্ন: ${activeStudentIdConfig.pattern}",
                badgeText = studentIdPreview,
                icon = Icons.Rounded.Badge,
                headerTestTag = "settings_group_student_id_format"
            ) {
                TreeBranchItem(isLast = true) {
                    var patternDraft by remember(activeStudentIdConfig.pattern) {
                        mutableStateOf(activeStudentIdConfig.pattern)
                    }
                    val draftConfig = StudentIdConfig(
                        pattern = patternDraft,
                        useBanglaDigits = activeStudentIdConfig.useBanglaDigits
                    )
                    val livePreview = StudentIdGenerator.preview(
                        config = draftConfig,
                        yearRaw = s.year.ifBlank { "২০২৬" },
                        cls = 5,
                        roll = 3,
                        prePrimaryClassId = prePrimaryClassIdFor(s.customClasses)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = TealSoft,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("প্রিভিউ (${s.year.ifBlank { "২০২৬" }} · পঞ্চম · রোল ০৩)", fontSize = 11.sp, color = SlateMuted)
                                    Text(
                                        text = livePreview.ifBlank { "—" },
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        modifier = Modifier.testTag("settings_student_id_preview")
                                    )
                                }
                                Text(
                                    text = if (activeStudentIdConfig.useBanglaDigits) "বাংলা" else "English",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TealPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChromeTextField(
                                value = patternDraft,
                                onValueChange = { patternDraft = it },
                                label = { Text("আইডি ফরম্যাট কম্বিনেশন") },
                                placeholder = { Text("{YY}{C}{RR}") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_student_id_pattern_input")
                            )
                            Button(
                                onClick = {
                                    StudentIdPrefsStore.update(ctx, draftConfig)
                                    onShowMessage("আইডি ফরম্যাট সংরক্ষিত: $livePreview")
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_student_id_save_btn")
                            ) {
                                Text("সংরক্ষণ", fontSize = 12.sp)
                            }
                        }

                        Text("দ্রুত প্রিসেট:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StudentIdGenerator.PRESETS.forEach { preset ->
                                val selected = StudentIdGenerator.normalizedPattern(patternDraft) == preset.pattern
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        patternDraft = preset.pattern
                                        val nextCfg = activeStudentIdConfig.copy(pattern = preset.pattern)
                                        StudentIdPrefsStore.update(ctx, nextCfg)
                                        val pv = StudentIdGenerator.preview(
                                            config = nextCfg,
                                            yearRaw = s.year.ifBlank { "২০২৬" },
                                            cls = 5,
                                            roll = 3,
                                            prePrimaryClassId = prePrimaryClassIdFor(s.customClasses)
                                        )
                                        onShowMessage("আইডি প্রিসেট নির্ধারিত: $pv")
                                    },
                                    label = { Text(preset.labelBn, fontSize = 11.5.sp) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_student_id_preset_${preset.pattern.replace("{", "").replace("}", "")}")
                                )
                            }
                        }

                        Text("টোকেন যোগ করুন (ট্যাপ করলে প্যাটার্নে যুক্ত হবে):", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StudentIdGenerator.TOKENS.forEach { (tok, desc) ->
                                AssistChip(
                                    onClick = { patternDraft += tok },
                                    label = { Text("$tok · $desc", fontSize = 10.5.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("বাংলা সংখ্যায় আইডি", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("বন্ধ থাকলে ইংরেজি সংখ্যা (যেমন: 26503) তৈরি হবে", fontSize = 10.5.sp, color = SlateMuted)
                            }
                            Switch(
                                checked = activeStudentIdConfig.useBanglaDigits,
                                onCheckedChange = { useBn ->
                                    val nextCfg = StudentIdConfig(
                                        pattern = StudentIdGenerator.normalizedPattern(patternDraft),
                                        useBanglaDigits = useBn
                                    )
                                    StudentIdPrefsStore.update(ctx, nextCfg)
                                },
                                modifier = Modifier.testTag("settings_student_id_bangla_switch")
                            )
                        }
                    }
                }
            }

            SettingsTrackedGroup(
                groupKey = "logo",
                title = "প্রাথমিক শিক্ষা অধিদপ্তর লোগো",
                subtitle = "সক্রিয়: $activeLogoLabel",
                badgeText = "কভার",
                icon = Icons.Rounded.Image,
                headerTestTag = "settings_group_logo"
            ) {
                TreeBranchItem(isLast = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DPE_LOGO_LIST.forEach { logo ->
                            val selected = s.dpeLogo == logo.id
                            val thumbBmp = remember(logo.id) { PdfGen.resolveLogoBitmap(ctx, logo.id) }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_logo_${logo.id}")
                                    .clickable(enabled = isAdmin) {
                                        val next = s.copy(dpeLogo = logo.id)
                                        s = next
                                        onUpdateSettings(next)
                                    },
                                color = if (selected) TealContainer.copy(alpha = 0.65f) else SlateBg,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) TealPrimary else SlateOutline),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        enabled = isAdmin,
                                        onClick = {
                                            val next = s.copy(dpeLogo = logo.id)
                                            s = next
                                            onUpdateSettings(next)
                                        }
                                    )
                                    if (thumbBmp != null) {
                                        Image(
                                            bitmap = thumbBmp.asImageBitmap(),
                                            contentDescription = logo.labelBn,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(logo.labelBn, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(logo.descriptionBn, fontSize = 11.sp, color = SlateMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsTrackedGroup(
                groupKey = "custom_fields",
                title = "কাস্টম ডাটাবেস ফিল্ড",
                subtitle = if (s.customFields.isEmpty()) "কোনো অতিরিক্ত ফিল্ড নেই" else "বর্তমান ${bn(s.customFields.size.toString())}টি অতিরিক্ত ফিল্ড",
                badgeText = "${bn(s.customFields.size.toString())}টি",
                icon = Icons.Rounded.Tune,
                headerTestTag = "settings_group_custom_fields"
            ) {
                TreeBranchItem(isLast = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = TealSoft.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "প্রয়োজনীয় ফিল্ডসমূহ (পিতার নাম, মাতার নাম, জন্মতারিখ, জন্ম নিবন্ধন নম্বর, লিঙ্গ, ইমেইল, ভর্তির তারিখ, শিক্ষার্থী আইডি ও শিক্ষাবর্ষ) এখন স্থায়ী মেইন ফিল্ড। কাস্টম ফিল্ড মুছলেও এগুলো কখনো মুছে বা লুকিয়ে যাবে না।",
                                fontSize = 11.sp,
                                color = TealDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        val orphanSummaries = remember(students, s.customFields) {
                            StudentProfileHelper.findOrphanCustomFieldSummaries(students, s)
                        }
                        if (isAdmin && orphanSummaries.isNotEmpty()) {
                            Surface(
                                color = AmberBg,
                                border = BorderStroke(1.dp, AmberBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_orphan_recovery_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "মুছে ফেলা ফিল্ডের সংরক্ষিত তথ্য পাওয়া গেছে (${bn(orphanSummaries.size.toString())}টি)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberNotice
                                    )
                                    Text(
                                        text = "নমুনা দেখে একবার 'মাতার নাম হিসেবে ফিরান' চাপলেই সকল শিক্ষার্থীর তথ্য স্থায়ীভাবে মেইন ফিল্ডে চলে আসবে এবং এই বার্তাটি আর দেখাবে না।",
                                        fontSize = 10.5.sp,
                                        color = SlateText
                                    )
                                    orphanSummaries.forEach { info ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = if (info.looksLikeMotherName) {
                                                        "মাতার নাম (সম্ভাব্য) · ${bn(info.count.toString())} জন শিক্ষার্থী"
                                                    } else {
                                                        "ফিল্ড কী: ${info.key} · ${bn(info.count.toString())} জন শিক্ষার্থী"
                                                    },
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (info.looksLikeMotherName) TealDark else SlateText
                                                )
                                                if (info.samples.isNotEmpty()) {
                                                    Text(
                                                        text = "নমুনা: ${info.samples.joinToString(", ")}",
                                                        fontSize = 10.5.sp,
                                                        color = SlateMuted,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Button(
                                                        onClick = { onRecoverOrphanToMother(info.key) },
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("settings_recover_mother_${info.key}")
                                                    ) {
                                                        Text("মাতার নাম হিসেবে ফিরান", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            val defaultLabel = if (info.looksLikeMotherName) "মাতার নাম" else info.key
                                                            onRestoreOrphanCustomField(info.key, defaultLabel)
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("settings_restore_cf_${info.key}")
                                                    ) {
                                                        Text("কাস্টম ফিরান", fontSize = 11.sp, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (isAdmin) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ChromeTextField(
                                    value = newFieldLabel,
                                    onValueChange = { newFieldLabel = it },
                                    placeholder = { Text("যেমন: রক্তের গ্রুপ", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("settings_new_custom_field_input")
                                )
                                Button(
                                    onClick = {
                                        if (onAddCustomField(newFieldLabel)) newFieldLabel = ""
                                    },
                                    enabled = newFieldLabel.isNotBlank(),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("settings_add_custom_field_btn")
                                ) { Text("+ যোগ", fontSize = 12.sp) }
                            }
                        }
                        if (s.customFields.isEmpty()) {
                            Text("এখনো কোনো কাস্টম ফিল্ড নেই।", fontSize = 12.sp, color = SlateMuted)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                s.customFields.forEach { cf: CustomFieldDef ->
                                    AssistChip(
                                        onClick = { if (isAdmin) pendingRemoveField = cf },
                                        label = { Text(cf.label, fontSize = 12.sp) },
                                        trailingIcon = if (isAdmin) {
                                            {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "${cf.label} মুছুন",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        modifier = Modifier.testTag("settings_remove_field_${cf.key}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsModernCategoryHeader(
                title = "ডাটা ও ব্যাকআপ",
                icon = Icons.Rounded.Backup
            )

            SettingsTrackedGroup(
                groupKey = "backup",
                title = "অটো ব্যাকআপ ও সিঙ্ক",
                subtitle = backupSubtitle,
                badgeText = syncHeaderBadge.labelBn,
                badgeColor = syncBadgeTextColor,
                badgeContainerColor = syncBadgeBg,
                icon = Icons.Rounded.Backup,
                headerTestTag = "settings_group_backup"
            ) {
                        SettingsAutoBackupContent(
                            backupStatus = backupStatus,
                            onBackupNowAll = onBackupNowAll,
                            onBackupLocalNow = onBackupLocalNow,
                            onToggleDriveSync = onToggleDriveSync,
                            onSelectDriveSyncIdleDelaySec = onSelectDriveSyncIdleDelaySec,
                            onSyncDriveNow = onSyncDriveNow,
                            onRestoreAllFromDrive = onRestoreAllFromDrive,
                            onTogglePhotoSync = onTogglePhotoSync,
                            onSyncPhotosNow = onSyncPhotosNow,
                            onImportPhotosFromDrive = onImportPhotosFromDrive,
                            onOpenPhotoArchive = onOpenPhotoArchive,
                            rawImportDriveStatus = rawImportDriveStatus,
                            onSelectRawImportRetentionDays = onSelectRawImportRetentionDays,
                            onSyncRawImportBackup = onSyncRawImportBackup,
                            onBackupDriveNow = onBackupDriveNow,
                            onToggleSecondaryDriveBackup = onToggleSecondaryDriveBackup,
                            onPickSecondaryDriveEmail = {
                                @Suppress("DEPRECATION")
                                val intent = AccountManager.newChooseAccountIntent(
                                    null,
                                    null,
                                    arrayOf("com.google"),
                                    null,
                                    null,
                                    null,
                                    null
                                )
                                secondaryDriveAccountLauncher.launch(intent)
                            },
                            onClearSecondaryDriveEmail = { onSelectSecondaryDriveAccount("") },
                            onBackupSecondaryDriveNow = onBackupSecondaryDriveNow,
                            onBackupCsvNow = { showInstantExportDialog = true },
                            onToggleLocalAutoBackup = onToggleLocalAutoBackup,
                            onPickLocalFolder = { folderPickerLauncher.launch(null) },
                            onShowLocalSnapshots = { showLocalSnapshotsDialog = true },
                            onToggleDriveAutoBackup = onToggleDriveAutoBackup,
                            onShowDriveBackups = {
                                onLoadDriveBackups()
                                showDriveBackupsDialog = true
                            },
                            onToggleCsvAutoBackup = onToggleCsvAutoBackup,
                            onPickCsvFolder = { csvFolderPickerLauncher.launch(null) },
                            onShowCsvSnapshots = { showCsvSnapshotsDialog = true },
                            onSelectCsvHeaderStyle = onSelectCsvHeaderStyle,
                            onSelectCsvBackupFormat = onSelectCsvBackupFormat,
                            onUpdateBackupSchedule = onUpdateBackupSchedule,
                            onUpdateBackupRetentionMode = onUpdateBackupRetentionMode,
                            formatTime = ::formatTimeBn
                        )
            }

            SettingsTrackedGroup(
                groupKey = "csv_json",
                title = "PDF, CSV ও JSON ডাটা",
                subtitle = "মোট ${bn(students.size.toString())} জন শিক্ষার্থীর ফাইল",
                badgeText = "ফাইল",
                icon = Icons.Rounded.UploadFile,
                headerTestTag = "settings_group_csv_json"
            ) {
                val allClsIds = remember(s.customClasses) { activeClassIds(s) }
                val countByClass = remember(students, allClsIds) {
                    allClsIds.associateWith { c -> students.count { it.cls == c && it.name.isNotBlank() } }
                }
                SettingsCsvJsonContent(
                    permissions = permissions,
                    isAdmin = isAdmin,
                    availableClassIds = allClsIds,
                    studentCountByClass = countByClass,
                    csvHeaderStyle = backupStatus.csvHeaderStyle,
                    onSelectCsvHeaderStyle = onSelectCsvHeaderStyle,
                    onInstantCsvExport = { showInstantExportDialog = true },
                    onExportAllPdf = onExportAllPdf,
                    onEmailAllPdf = onEmailAllPdf,
                    onExportAllCsvSingleFile = {
                        pendingCsvExportCls = null
                        csvExportLauncher.launch("ResultMaker_AllClasses.csv")
                    },
                    onExportExcelMultiTab = { xlsxExportLauncher.launch("ResultMaker_AllClasses.xlsx") },
                    onExportCsvForClass = { c ->
                        pendingCsvExportCls = c
                        csvExportLauncher.launch("students_class_$c.csv")
                    },
                    onExportCsvTemplateForClass = { c ->
                        pendingCsvTemplateCls = c
                        csvTemplateLauncher.launch("template_class_$c.csv")
                    },
                    onExportPerClassCsvZip = { csvZipExportLauncher.launch("students_per_class_csv.zip") },
                    onOpenSmartCsvImport = { onOpenCsvImport("") },
                    onOpenBasicStudentImport = onOpenBasicImport,
                    onPickCsvFile = { csvFilePickLauncher.launch(arrayOf("*/*")) },
                    onExportJson = { jsonExportLauncher.launch("result_maker_backup.json") },
                    onRestoreJsonFile = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) }
                )
            }

            if (isAdmin) {
                SettingsTrackedGroup(
                    groupKey = "danger",
                    title = "ডাটা রিসেট ও মুছে ফেলা",
                    subtitle = "শ্রেণি, বিষয়, বেসিক তথ্য বা সম্পূর্ণ ডাটা রিসেট (ফিঙ্গারপ্রিন্ট সুরক্ষিত)",
                    badgeText = "সতর্কতা",
                    badgeColor = RoseDanger,
                    badgeContainerColor = RoseBg,
                    icon = Icons.Rounded.WarningAmber,
                    headerTestTag = "settings_group_danger",
                    isDanger = true
                ) {
                    DangerZoneRevealGuard(
                        unlocked = dangerOptionsRevealed,
                        onUnlock = { dangerOptionsRevealed = true },
                        onLock = { dangerOptionsRevealed = false }
                    ) {
                    TreeBranchItem(isLast = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "সতর্কতা: যেকোনো রিসেট বা মুছে ফেলার আগে সতর্কবার্তা দেখানো হবে এবং ডিভাইসের ফিঙ্গারপ্রিন্ট সেন্সর যাচাই করা বাধ্যতামূলক।",
                                fontSize = 11.5.sp,
                                color = RoseDanger,
                                lineHeight = 16.sp
                            )
                            Button(
                                onClick = {
                                    dataResetInitialCategory = null
                                    showDataResetWizard = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_step_reset_btn")
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("ধাপে ধাপে ডাটা রিসেট (শ্রেণি, বিষয়, বেসিক তথ্য)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                FilledTonalButton(
                                    onClick = {
                                        dataResetInitialCategory = DataResetCategory.SAMPLE_DATA
                                        showDataResetWizard = true
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_reset_sample_btn"),
                                    shape = RoundedCornerShape(50)
                                ) { Text("নমুনা রিসেট", fontSize = 12.sp) }
                                Button(
                                    onClick = {
                                        dataResetInitialCategory = DataResetCategory.ALL_STUDENTS
                                        showDataResetWizard = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_clear_all_btn"),
                                    shape = RoundedCornerShape(50)
                                ) { Text("সব মুছুন", fontSize = 12.sp) }
                            }
                        }
                    }
                    }
                }
            }

            SettingsModernCategoryHeader(
                title = "AI ও অ্যাকাউন্ট",
                icon = Icons.Rounded.AutoAwesome
            )

            SettingsTrackedGroup(
                groupKey = "aiproxy",
                title = "Gemini AI ও মডেল",
                subtitle = when {
                    geminiApiKey.isBlank() -> "Google AI Studio থেকে নিজস্ব API Key যুক্ত করুন"
                    geminiOrderedModels.isEmpty() -> "API Key সংরক্ষিত · লাইভ মডেল আনুন ও ৩টি বাছুন"
                    else -> "১ম: ${geminiOrderedModels.first()} · মোট ${bn(geminiOrderedModels.size.toString())}/৩টি"
                },
                badgeText = when {
                    geminiApiKey.isBlank() -> "সেটআপ বাকি"
                    geminiOrderedModels.isEmpty() -> "মডেল বাকি"
                    else -> "প্রস্তুত (${bn(geminiOrderedModels.size.toString())})"
                },
                badgeColor = if (geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty()) EmeraldGrade else AmberNotice,
                badgeContainerColor = if (geminiApiKey.isNotBlank() && geminiOrderedModels.isNotEmpty()) TealSoft else AmberBg,
                icon = Icons.Rounded.AutoAwesome,
                headerTestTag = "settings_group_aiproxy"
            ) {
                SettingsGeminiAiContent(
                    apiKeyInput = apiKeyInput,
                    onApiKeyChange = { apiKeyInput = it },
                    showApiKey = showApiKey,
                    onToggleShowApiKey = { showApiKey = !showApiKey },
                    modelSearchQuery = modelSearchQuery,
                    onModelSearchChange = { modelSearchQuery = it },
                    showAllLiveModels = showAllLiveModels,
                    onToggleShowAllLiveModels = { showAllLiveModels = !showAllLiveModels },
                    geminiApiKey = geminiApiKey,
                    geminiOrderedModels = geminiOrderedModels,
                    geminiAvailableModels = geminiAvailableModels,
                    geminiCustomModels = geminiCustomModels,
                    geminiNewModelIds = geminiNewModelIds,
                    geminiRefreshingModels = geminiRefreshingModels,
                    geminiModelsError = geminiModelsError,
                    geminiTesting = geminiTesting,
                    geminiTestStatus = geminiTestStatus,
                    geminiTestSuccess = geminiTestSuccess,
                    onSaveGeminiConfig = onSaveGeminiConfig,
                    onTestGeminiConnection = onTestGeminiConnection,
                    onRefreshGeminiModels = onRefreshGeminiModels,
                    onToggleOrderedModel = onToggleOrderedGeminiModel,
                    onSetOrderedModelSlot = onSetOrderedGeminiModelSlot,
                    onMoveOrderedModelSlot = onMoveOrderedGeminiModel,
                    onAddCustomGeminiModel = onAddCustomGeminiModel,
                    onRemoveCustomGeminiModel = onRemoveCustomGeminiModel,
                    onClearGeminiApiKey = {
                        apiKeyInput = ""
                        onClearGeminiApiKey()
                    },
                    geminiUsageByModel = geminiUsageByModel,
                    onSetGeminiModelRpmLimit = onSetGeminiModelRpmLimit,
                    geminiScanDelaySec = geminiScanDelaySec,
                    onSetGeminiScanDelaySec = onSetGeminiScanDelaySec
                )
            }

            SettingsTrackedGroup(
                groupKey = "account",
                title = "অ্যাকাউন্ট ও অ্যাপ তথ্য",
                subtitle = if (showCollaborationUi) "সাইন আউট, বিদ্যালয় ত্যাগ ও সংস্করণ" else "সাইন আউট ও অ্যাপ সংস্করণ",
                badgeText = "১.০.০",
                icon = Icons.Rounded.AccountCircle,
                headerTestTag = "settings_group_account"
            ) {
                TreeBranchItem(isLast = false) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showCollaborationUi && activeSchool != null && !isOwner) {
                            OutlinedButton(
                                onClick = { askLeaveSchool = true },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("settings_leave_school_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoseDanger)
                                Spacer(Modifier.size(6.dp))
                                Text("এই বিদ্যালয় ত্যাগ করুন (অন্য বিদ্যালয়ে যুক্ত হতে)", fontSize = 12.sp, color = RoseDanger)
                            }
                        }
                        OutlinedButton(
                            onClick = { askSignOut = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoseDanger)
                            Spacer(Modifier.size(4.dp))
                            Text("সাইন আউট", fontSize = 12.sp, color = RoseDanger)
                        }
                    }
                }

                TreeBranchItem(isLast = true) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("অ্যাপ্লিকেশন তথ্য", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = SlateText)
                            Text("অ্যাপ আইডি: com.kgps.result · ভার্সন: 1.0.0", fontSize = 11.5.sp, color = SlateMuted)
                            Text("ফরম্যাট: NCTB প্রাথমিক বিদ্যালয় (১ম–৫ম ও কাস্টম শ্রেণি) A4 Landscape ভাঁজযোগ্য বুকলেট", fontSize = 11.5.sp, color = SlateMuted)
                        }
                    }
                }
            }
            }

            Spacer(Modifier.height(12.dp))
        }
            }
        }

        // Floating collapse bar shown whenever an expanded accordion header scrolls off-screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            FloatingGroupStickyBar(
                visible = !searchOpen && activeStickyGroup != null,
                title = activeStickyGroup?.title.orEmpty(),
                badgeText = activeStickyGroup?.badgeText,
                icon = activeStickyGroup?.icon,
                actionLabel = "বন্ধ করুন",
                testTag = "settings_floating_group_bar",
                onAction = {
                    val target = activeStickyGroup ?: return@FloatingGroupStickyBar
                    target.onCollapse()
                    val scrollTarget = (target.topInContent - with(density) { 10.dp.toPx() })
                        .roundToInt()
                        .coerceAtLeast(0)
                    coroutineScope.launch {
                        scrollState.animateScrollTo(scrollTarget)
                    }
                },
                modifier = Modifier.widthIn(max = 1040.dp)
            )
        }
        }
    }

    // Dialog: Approve Join Request + Assign Granular Permissions
    pendingApproveRequest?.let { req ->
        TeacherPermissionsEditorDialog(
            title = "শিক্ষক অনুমোদন ও অনুমতি নির্ধারণ",
            teacherLabel = "${req.displayName.ifBlank { "শিক্ষক" }} (${req.email})",
            initialPermissions = TeacherPermissions.fullAccess(),
            confirmButtonText = "অনুমোদন করুন",
            availableClasses = activeSchoolClasses(s),
            onDismiss = { pendingApproveRequest = null },
            onConfirm = { chosenPerm ->
                onApproveJoinRequest(req, chosenPerm)
                pendingApproveRequest = null
            }
        )
    }

    // Dialog: Edit Existing Teacher's Granular Permissions
    pendingEditMember?.let { member ->
        TeacherPermissionsEditorDialog(
            title = "শিক্ষকের ডেটা অ্যাক্সেস পরিবর্তন",
            teacherLabel = "${member.name.ifBlank { "শিক্ষক" }} (${member.email})",
            initialPermissions = member.permissions,
            confirmButtonText = "সংরক্ষণ করুন",
            availableClasses = activeSchoolClasses(s),
            onDismiss = { pendingEditMember = null },
            onConfirm = { chosenPerm ->
                onUpdateMemberPermissions(member.uid, chosenPerm)
                pendingEditMember = null
            }
        )
    }

    // Dialog: Local Backup Snapshots List
    if (showLocalSnapshotsDialog) {
        AlertDialog(
            onDismissRequest = { showLocalSnapshotsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("লোকাল অটো ব্যাকআপ স্ন্যাপশট") },
            text = {
                if (backupStatus.localSnapshots.isEmpty()) {
                    Text("এখনো কোনো লোকাল ব্যাকআপ ফাইল তৈরি হয়নি।", fontSize = 13.sp, color = SlateMuted)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        backupStatus.localSnapshots.forEach { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isAdmin) {
                                        showLocalSnapshotsDialog = false
                                        confirmLocalRestore = entry
                                    }
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.fileName, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(
                                            "${formatTimeBn(entry.modifiedMs)} · ${bn((entry.sizeBytes / 1024).coerceAtLeast(1).toString())} KB",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    if (isAdmin) {
                                        Text("রিস্টোর", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                    }
                                }
                            }
                        }
                        if (!isAdmin) {
                            Text("নোট: ব্যাকআপ রিস্টোর শুধুমাত্র অ্যাডমিন করতে পারবেন।", fontSize = 11.sp, color = AmberNotice)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLocalSnapshotsDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    // Dialog: Ask CSV vs Excel on Instant Export
    if (showInstantExportDialog) {
        AlertDialog(
            onDismissRequest = { showInstantExportDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("তাৎক্ষণিক এক্সপোর্ট — ফরম্যাট বেছে নিন", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "আপনি কোন ধরনের ১টি ফাইল হিসেবে সকল শ্রেণির তথ্য এক্সপোর্ট করতে চান?",
                        fontSize = 12.sp,
                        color = SlateMuted
                    )
                    CsvBackupFormat.entries.forEach { fmt ->
                        val isPreferred = backupStatus.csvBackupFormat == fmt
                        Surface(
                            color = if (isPreferred) TealSoft else SlateBg,
                            border = BorderStroke(if (isPreferred) 1.5.dp else 1.dp, if (isPreferred) TealPrimary else SlateOutline),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("instant_export_choice_${fmt.id}")
                                .clickable {
                                    showInstantExportDialog = false
                                    onBackupCsvNow(fmt)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = fmt.labelBn,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TealDark
                                )
                                Text(
                                    text = fmt.descBn,
                                    fontSize = 11.sp,
                                    color = SlateMuted,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstantExportDialog = false }) { Text("বাতিল") }
            },
            confirmButton = {}
        )
    }

    // Dialog: CSV / Excel Auto Backup Files List (Share / Open in Excel/Sheets)
    if (showCsvSnapshotsDialog) {
        AlertDialog(
            onDismissRequest = { showCsvSnapshotsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("CSV ও Excel অটো ব্যাকআপ ফাইল") },
            text = {
                if (backupStatus.csvSnapshots.isEmpty()) {
                    Text("এখনো কোনো CSV বা Excel অটো ব্যাকআপ ফাইল তৈরি হয়নি।", fontSize = 13.sp, color = SlateMuted)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        backupStatus.csvSnapshots.forEach { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        runCatching {
                                            val fileUri = FileProvider.getUriForFile(
                                                ctx,
                                                "${ctx.packageName}.fileprovider",
                                                File(entry.path)
                                            )
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = if (entry.fileName.endsWith(".xlsx", ignoreCase = true)) {
                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                                } else {
                                                    "text/csv"
                                                }
                                                putExtra(Intent.EXTRA_STREAM, fileUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            ctx.startActivity(Intent.createChooser(shareIntent, entry.fileName))
                                        }.onFailure { err ->
                                            onShowMessage(err.localizedMessage ?: "ফাইল খোলা যায়নি")
                                        }
                                    }
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.fileName, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(
                                            "${formatTimeBn(entry.modifiedMs)} · ${bn((entry.sizeBytes / 1024).coerceAtLeast(1).toString())} KB",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    Text("শেয়ার / খুলুন", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCsvSnapshotsDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    // Dialog: Google Drive Backups List
    if (showDriveBackupsDialog) {
        AlertDialog(
            onDismissRequest = { showDriveBackupsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp),
            title = { Text("Google Drive ব্যাকআপ ফাইল") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (driveFilesLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Google Drive থেকে তালিকা আনা হচ্ছে...", fontSize = 12.5.sp, color = SlateMuted)
                        }
                    } else if (driveFiles.isEmpty()) {
                        Text("\"Result Maker Backups\" ফোল্ডারে এখনো কোনো ব্যাকআপ ফাইল পাওয়া যায়নি।", fontSize = 12.5.sp, color = SlateMuted)
                    } else {
                        driveFiles.forEach { file ->
                            Surface(
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isAdmin) {
                                        showDriveBackupsDialog = false
                                        confirmDriveRestore = file
                                    }
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(file.name, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text(
                                            "${file.modifiedTime.take(16).replace('T', ' ')} · ${bn((file.sizeBytes / 1024).coerceAtLeast(1).toString())} KB",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    if (isAdmin) {
                                        Text("রিস্টোর", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealPrimary)
                                    }
                                }
                            }
                        }
                        if (!isAdmin) {
                            Text("নোট: Google Drive থেকে রিস্টোর শুধুমাত্র অ্যাডমিন করতে পারবেন।", fontSize = 11.sp, color = AmberNotice)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDriveBackupsDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    // Confirm Dialogs before Restoring (Mutating Firestore)
    confirmLocalRestore?.let { entry ->
        AlertDialog(
            onDismissRequest = { confirmLocalRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp),
            title = { Text("লোকাল ব্যাকআপ রিস্টোর করবেন?") },
            text = { Text("\"${entry.fileName}\" থেকে ডাটা রিস্টোর করলে বিদ্যালয়ের বর্তমান সকল শিক্ষার্থী ও সেটিংস প্রতিস্থাপিত হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreLocalSnapshot(entry.path)
                        confirmLocalRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("হ্যাঁ, রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmLocalRestore = null }) { Text("বাতিল") }
            }
        )
    }

    confirmDriveRestore?.let { file ->
        AlertDialog(
            onDismissRequest = { confirmDriveRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp),
            title = { Text("Google Drive থেকে রিস্টোর করবেন?") },
            text = { Text("Drive-এর \"${file.name}\" ফাইল থেকে ডাটা আনলে বিদ্যালয়ের বর্তমান সকল শিক্ষার্থী ও সেটিংস প্রতিস্থাপিত হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreFromDriveFile(file.id)
                        confirmDriveRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("হ্যাঁ, রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDriveRestore = null }) { Text("বাতিল") }
            }
        )
    }

    pendingManualJsonRestore?.let { jsonText ->
        AlertDialog(
            onDismissRequest = { pendingManualJsonRestore = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp),
            title = { Text("ফাইল থেকে ব্যাকআপ রিস্টোর করবেন?") },
            text = { Text("নির্বাচিত JSON ফাইল থেকে রিস্টোর করলে বিদ্যালয়ের বর্তমান সকল শিক্ষার্থী ও সেটিংস প্রতিস্থাপিত হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackupJson(jsonText)
                        pendingManualJsonRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger)
                ) { Text("হ্যাঁ, রিস্টোর করুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingManualJsonRestore = null }) { Text("বাতিল") }
            }
        )
    }

    if (showDataResetWizard) {
        DataResetDialog(
            students = students,
            settings = settings,
            initialCategory = dataResetInitialCategory,
            onDismiss = { showDataResetWizard = false },
            onConfirmReset = { req ->
                when (req.category) {
                    DataResetCategory.SAMPLE_DATA -> onResetSampleData()
                    DataResetCategory.ALL_STUDENTS -> onClearAllStudents()
                    else -> onExecuteDataReset(req)
                }
            }
        )
    }

    if (askRegenerateCode) {
        AlertDialog(
            onDismissRequest = { askRegenerateCode = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = { Text("নতুন স্কুল কোড তৈরি করবেন?") },
            text = { Text("নতুন কোড তৈরি করলে পুরোনো কোড (${activeSchool?.joinCode.orEmpty()}) সাথে সাথে বাতিল হয়ে যাবে।") },
            confirmButton = {
                Button(
                    onClick = { askRegenerateCode = false; onRegenerateJoinCode() },
                    modifier = Modifier.testTag("settings_confirm_regen_code_btn")
                ) { Text("নতুন কোড তৈরি করুন") }
            },
            dismissButton = {
                TextButton(onClick = { askRegenerateCode = false }) { Text("বাতিল") }
            }
        )
    }

    if (askLeaveSchool) {
        AlertDialog(
            onDismissRequest = { askLeaveSchool = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = { Text("বিদ্যালয় ত্যাগ করবেন?") },
            text = { Text("আপনি \"${activeSchool?.settings?.school.orEmpty()}\" থেকে বের হয়ে যাবেন। এরপর নতুন বিদ্যালয় তৈরি করতে বা অন্য বিদ্যালয়ে কোড দিয়ে যোগদানের অনুরোধ পাঠাতে পারবেন।") },
            confirmButton = {
                Button(
                    onClick = { askLeaveSchool = false; onLeaveSchool() },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.testTag("settings_confirm_leave_school_btn")
                ) { Text("হ্যাঁ, ত্যাগ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { askLeaveSchool = false }) { Text("বাতিল") }
            }
        )
    }

    if (askSignOut) {
        AlertDialog(
            onDismissRequest = { askSignOut = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = { Text("সাইন আউট করবেন?") },
            text = { Text("আপনার সকল ডেটা ক্লাউডে নিরাপদ থাকবে। পুনরায় Google দিয়ে সাইন-ইন করলে সব ফিরে পাবেন।") },
            confirmButton = {
                Button(
                    onClick = { askSignOut = false; onSignOut() },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.testTag("settings_confirm_signout_btn")
                ) { Text("হ্যাঁ, সাইন আউট") }
            },
            dismissButton = {
                TextButton(onClick = { askSignOut = false }) { Text("বাতিল") }
            }
        )
    }

    pendingRemoveField?.let { field ->
        BiometricDeleteConfirmDialog(
            title = "কাস্টম ফিল্ড মুছবেন?",
            description = "\"${field.label}\" কাস্টম ফিল্ডটি তালিকা থেকে মুছে ফেলা হবে।",
            warningDescription = "\"${field.label}\" কাস্টম ফিল্ডটি মুছে ফেলতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "settings_confirm_remove_field_btn",
            onDismiss = { pendingRemoveField = null },
            onConfirmedDelete = { onRemoveCustomField(field.key) }
        )
    }

    pendingRemoveMember?.let { member ->
        val memberLabel = member.name.ifBlank { member.email }
        BiometricDeleteConfirmDialog(
            title = "সদস্য অপসারণ করবেন?",
            description = "\"$memberLabel\"-কে এই বিদ্যালয় থেকে অপসারণ করলে তিনি আর তথ্য দেখতে বা সম্পাদনা করতে পারবেন না।",
            warningDescription = "\"$memberLabel\"-কে বিদ্যালয় থেকে অপসারণ করতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে অপসারণ করুন",
            confirmButtonTestTag = "settings_confirm_remove_member_btn",
            onDismiss = { pendingRemoveMember = null },
            onConfirmedDelete = { onRemoveMember(member.uid) }
        )
    }

    if (showAddCustomClassDialog) {
        AddCustomClassDialog(
            settings = s,
            onDismiss = { showAddCustomClassDialog = false },
            onConfirm = { nameBn, shortBn, tier ->
                onAddCustomClass(nameBn, shortBn, tier)
            }
        )
    }

    pendingRemoveCustomClass?.let { cc ->
        val stuCount = students.count { it.cls == cc.id && it.name.isNotBlank() }
        val desc = if (stuCount > 0) {
            "এই শ্রেণির নামের তালিকা সরানো হবে। বর্তমানে থাকা ${bn(stuCount.toString())} জন শিক্ষার্থীর ডাটা মুছে যাবে না।"
        } else {
            "\"${cc.nameBn}\" শ্রেণিটি শ্রেণির তালিকা থেকে সরানো হবে।"
        }
        BiometricDeleteConfirmDialog(
            title = "\"${cc.nameBn}\" শ্রেণি মুছবেন?",
            description = desc,
            warningDescription = "\"${cc.nameBn}\" শ্রেণিটি মুছে ফেলতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "settings_confirm_remove_class_btn",
            onDismiss = { pendingRemoveCustomClass = null },
            onConfirmedDelete = { onRemoveCustomClass(cc.id) }
        )
    }

    if (showAgeBaseDatePicker) {
        val currentBase = remember(s) {
            StudentProfileHelper.resolveEffectiveAgeBaseDate(s)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentBase.toUtcMidnightMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showAgeBaseDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMillis = datePickerState.selectedDateMillis
                        if (pickedMillis != null) {
                            val pickedDate = StudentProfileHelper.utcPickerMillisToDate(pickedMillis)
                            val updatedRules = s.resultRules.copy(ageBaseDate = pickedDate.toAsciiDdMmYyyy())
                            s = s.copy(resultRules = updatedRules)
                            onUpdateResultRules(updatedRules)
                            onShowMessage("বয়স গণনার বেস তারিখ নির্ধারিত হয়েছে: ${pickedDate.toBnDdMmYyyy()}")
                        }
                        showAgeBaseDatePicker = false
                    },
                    modifier = Modifier.testTag("settings_confirm_age_base_date_btn")
                ) {
                    Text("নিশ্চিত করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAgeBaseDatePicker = false }) {
                    Text("বাতিল")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (photoArchiveOpen) {
        val activeIds = remember(students) { students.map { it.id }.toSet() }
        PhotoArchiveDialog(
            index = photoArchiveIndex,
            loading = photoArchiveLoading,
            error = photoArchiveError,
            activeStudentIds = activeIds,
            onRefresh = onRefreshPhotoArchive,
            onSyncNow = {
                onClosePhotoArchive()
                onSyncPhotosNow()
            },
            loadThumbnail = onLoadPhotoArchiveThumbnail,
            loadPhotoBytes = onLoadPhotoArchiveBytes,
            onMessage = onShowMessage,
            onSaveToDevice = onSaveArchivedPhotoToDevice,
            onDeleteFromDrive = onDeletePhotoFromDrive,
            onDismiss = onClosePhotoArchive
        )
    }

    if (showSwitchYearSetupDialog) {
        val sourceActiveYear = multiYearState.currentAcademicYear.ifBlank { s.year }.ifBlank { "২০২৬" }
        SwitchActiveAcademicYearSetupDialog(
            sourceActiveYear = sourceActiveYear,
            multiYearState = multiYearState,
            onDismiss = { showSwitchYearSetupDialog = false },
            onProceedToConfirmArchive = { targetNewYear, carryStudents ->
                showSwitchYearSetupDialog = false
                pendingArchiveSwitchRequest = targetNewYear to carryStudents
            }
        )
    }

    pendingArchiveSwitchRequest?.let { (targetNewYear, carryStudents) ->
        val sourceActiveYear = multiYearState.currentAcademicYear.ifBlank { s.year }.ifBlank { "২০২৬" }
        TwoTierArchiveYearConfirmDialog(
            sourceYearToArchive = sourceActiveYear,
            targetNewActiveYear = targetNewYear,
            carryStudents = carryStudents,
            onDismiss = { pendingArchiveSwitchRequest = null },
            onConfirmedArchiveAndSwitch = {
                pendingArchiveSwitchRequest = null
                onSwitchOrCreateActiveYear(targetNewYear, carryStudents)
            }
        )
    }
}

private fun formatTimeBn(millis: Long): String {
    if (millis <= 0L) return ""
    val formatted = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
    return bn(formatted)
}
